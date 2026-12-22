package com.maiaoverlay.capture

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.graphics.Rect
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.Image
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.SystemClock
import android.util.DisplayMetrics
import android.util.Log
import android.view.WindowManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/**
 * Captures the screen via MediaProjection -> VirtualDisplay -> ImageReader (RGBA_8888),
 * handles Portrait <-> Landscape rotation dynamically, supports full-screen snapshots
 * for Auto-Detect Board, and applies MSE frame-diffing + 250ms stability debounce.
 */
class ScreenCaptureManager(
    private val context: Context,
    private val scope: CoroutineScope,
    private val onStableBoardFrame: suspend (Bitmap) -> Unit,
    private val onProjectionStopped: () -> Unit
) : AutoCloseable {

    private val projectionManager =
        context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
    private val windowManager =
        context.getSystemService(Context.WINDOW_SERVICE) as WindowManager

    private val readerLock = Any()
    private val frameCacheLock = Any()
    private var cachedFullFrame: Bitmap? = null
    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null
    private var handlerThread: HandlerThread? = null
    private var imageHandler: Handler? = null
    private var pollingJob: Job? = null

    @Volatile
    private var boardRect: Rect = Rect(60, 360, 1020, 1320)

    @Volatile
    private var pollingIntervalMs: Long = 350L

    private val isPaused = AtomicBoolean(false)
    private val forceEmitNext = AtomicBoolean(false)
    private val cleanCaptureActive = AtomicBoolean(false)

    private var lastEmittedSignature: IntArray? = null
    private var pendingSignature: IntArray? = null
    private var pendingFirstSeenMs: Long = 0L
    private val lastProcessedAt = AtomicLong(0L)

    @Volatile
    private var screenWidth: Int = 1080

    @Volatile
    private var screenHeight: Int = 2400

    @Volatile
    private var screenDensityDpi: Int = DisplayMetrics.DENSITY_DEFAULT

    private val projectionCallback = object : MediaProjection.Callback() {
        override fun onStop() {
            Log.i(TAG, "MediaProjection stopped by system/user")
            stopCapture()
            onProjectionStopped()
        }
    }

    fun startCapture(resultCode: Int, data: Intent, initialRect: Rect, intervalMs: Long): Boolean {
        stopCapture()
        boardRect = Rect(initialRect)
        pollingIntervalMs = intervalMs.coerceIn(120L, 2000L)

        refreshDisplayMetrics()

        val projection = try {
            projectionManager.getMediaProjection(resultCode, data)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to obtain MediaProjection", e)
            return false
        } ?: return false

        val thread = HandlerThread("MaiaScreenCapture").apply { start() }
        val handler = Handler(thread.looper)

        projection.registerCallback(projectionCallback, handler)

        val reader = ImageReader.newInstance(
            screenWidth,
            screenHeight,
            PixelFormat.RGBA_8888,
            2
        )

        val display = projection.createVirtualDisplay(
            "MaiaOverlayCapture",
            screenWidth,
            screenHeight,
            screenDensityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            reader.surface,
            null,
            handler
        )

        synchronized(readerLock) {
            mediaProjection = projection
            handlerThread = thread
            imageHandler = handler
            imageReader = reader
            virtualDisplay = display
        }

        synchronized(frameCacheLock) {
            cachedFullFrame?.let { if (!it.isRecycled) it.recycle() }
            cachedFullFrame = null
        }
        resetDebounceState()
        startPollingLoop()
        Log.i(TAG, "Screen capture started (${screenWidth}x${screenHeight} @ ${screenDensityDpi}dpi)")
        return true
    }

    /**
     * Dynamically resizes ImageReader & VirtualDisplay when the tablet/phone rotates
     * between Portrait and Landscape without tearing down MediaProjection.
     */
    fun handleOrientationChange(): Boolean {
        val prevW = screenWidth
        val prevH = screenHeight
        refreshDisplayMetrics()
        if (screenWidth == prevW && screenHeight == prevH) return false

        synchronized(readerLock) {
            val display = virtualDisplay ?: return false
            val oldReader = imageReader
            val newReader = ImageReader.newInstance(
                screenWidth,
                screenHeight,
                PixelFormat.RGBA_8888,
                2
            )
            display.resize(screenWidth, screenHeight, screenDensityDpi)
            display.surface = newReader.surface
            imageReader = newReader
            try {
                oldReader?.close()
            } catch (_: Exception) {
            }
        }
        resetDebounceState()
        forceEmitNext.set(true)
        Log.i(TAG, "VirtualDisplay resized after rotation -> ${screenWidth}x${screenHeight}")
        return true
    }

    /**
     * Captures a single full-screen Bitmap for One-Tap Auto-Detect Board.
     * Caller MUST recycle the returned Bitmap.
     */
    fun captureFullScreenBitmap(): Bitmap? {
        val fresh = acquireFreshFullBitmapFromReader()
        synchronized(frameCacheLock) {
            if (fresh != null) {
                val old = cachedFullFrame
                cachedFullFrame = fresh
                if (old != null && !old.isRecycled) old.recycle()
            }
            val cached = cachedFullFrame
            return if (cached != null && !cached.isRecycled) {
                cached.copy(Bitmap.Config.ARGB_8888, false)
            } else {
                null
            }
        }
    }

    private fun acquireFreshFullBitmapFromReader(): Bitmap? {
        synchronized(readerLock) {
            val reader = imageReader ?: return null
            val image = try {
                reader.acquireLatestImage()
            } catch (_: Exception) {
                null
            } ?: return null

            return image.use { img ->
                val plane = img.planes.firstOrNull() ?: return null
                val pixelStride = plane.pixelStride
                val rowStride = plane.rowStride
                val rowPadding = rowStride - pixelStride * img.width
                val fullWidth = img.width + rowPadding / pixelStride

                val padded = Bitmap.createBitmap(fullWidth, img.height, Bitmap.Config.ARGB_8888)
                try {
                    padded.copyPixelsFromBuffer(plane.buffer)
                    if (fullWidth == img.width) {
                        padded.copy(Bitmap.Config.ARGB_8888, false)
                    } else {
                        Bitmap.createBitmap(padded, 0, 0, img.width, img.height)
                    }
                } finally {
                    padded.recycle()
                }
            }
        }
    }

    fun updateBoardRect(newRect: Rect) {
        boardRect = Rect(newRect)
        resetDebounceState()
        forceEmitNext.set(true)
    }

    fun updatePollingInterval(intervalMs: Long) {
        pollingIntervalMs = intervalMs.coerceIn(120L, 2000L)
    }

    fun setPaused(paused: Boolean) {
        isPaused.set(paused)
        if (!paused) {
            resetDebounceState()
            forceEmitNext.set(true)
        }
    }

    fun setCleanCaptureActive(active: Boolean) {
        cleanCaptureActive.set(active)
    }

    fun requestImmediateFrame() {
        forceEmitNext.set(true)
    }

    fun resetDebounceState() {
        lastEmittedSignature = null
        pendingSignature = null
        pendingFirstSeenMs = 0L
    }

    private fun startPollingLoop() {
        pollingJob?.cancel()
        pollingJob = scope.launch(Dispatchers.Default) {
            while (isActive) {
                val loopDelay = if (pendingSignature != null) {
                    DEBOUNCE_CHECK_INTERVAL_MS
                } else {
                    pollingIntervalMs
                }
                delay(loopDelay)

                if (isPaused.get() || cleanCaptureActive.get()) continue

                val cropped = try {
                    acquireCroppedBoardBitmap()
                } catch (e: Exception) {
                    Log.w(TAG, "Frame acquisition skipped: ${e.message}")
                    null
                } ?: continue

                var handedOff = false
                try {
                    val now = SystemClock.elapsedRealtime()
                    val signature = computeDownsampledSignature(cropped)
                    val force = forceEmitNext.getAndSet(false)

                    if (force) {
                        lastEmittedSignature = signature
                        pendingSignature = null
                        pendingFirstSeenMs = 0L
                        lastProcessedAt.set(now)
                        handedOff = true
                        onStableBoardFrame(cropped)
                        continue
                    }

                    val emittedSig = lastEmittedSignature
                    if (emittedSig == null) {
                        if (pendingSignature == null) {
                            pendingSignature = signature
                            pendingFirstSeenMs = now
                        } else if (computeMse(pendingSignature!!, signature) <= STABLE_MSE_THRESHOLD) {
                            if (now - pendingFirstSeenMs >= STABILITY_DEBOUNCE_MS) {
                                lastEmittedSignature = signature
                                pendingSignature = null
                                lastProcessedAt.set(now)
                                handedOff = true
                                onStableBoardFrame(cropped)
                            }
                        } else {
                            pendingSignature = signature
                            pendingFirstSeenMs = now
                        }
                        continue
                    }

                    val diffFromEmitted = computeMse(emittedSig, signature)
                    if (diffFromEmitted < CHANGE_MSE_THRESHOLD) {
                        pendingSignature = null
                        // Gentle 1200ms heartbeat so downstream trackers never starve on a static board
                        if (now - lastProcessedAt.get() >= 1200L) {
                            lastProcessedAt.set(now)
                            handedOff = true
                            onStableBoardFrame(cropped)
                        }
                        continue
                    }

                    val pending = pendingSignature
                    if (pending == null || computeMse(pending, signature) > STABLE_MSE_THRESHOLD) {
                        pendingSignature = signature
                        pendingFirstSeenMs = now
                    } else if (now - pendingFirstSeenMs >= STABILITY_DEBOUNCE_MS) {
                        lastEmittedSignature = signature
                        pendingSignature = null
                        lastProcessedAt.set(now)
                        handedOff = true
                        onStableBoardFrame(cropped)
                    }
                } finally {
                    if (!handedOff && !cropped.isRecycled) {
                        cropped.recycle()
                    }
                }
            }
        }
    }

    private fun acquireCroppedBoardBitmap(): Bitmap? {
        val fullBitmap = captureFullScreenBitmap() ?: return null
        return try {
            val rect = boardRect
            val cropLeft = rect.left.coerceIn(0, fullBitmap.width - 1)
            val cropTop = rect.top.coerceIn(0, fullBitmap.height - 1)
            val cropRight = rect.right.coerceIn(cropLeft + 1, fullBitmap.width)
            val cropBottom = rect.bottom.coerceIn(cropTop + 1, fullBitmap.height)
            val cropW = cropRight - cropLeft
            val cropH = cropBottom - cropTop
            if (cropW < 32 || cropH < 32) null
            else Bitmap.createBitmap(fullBitmap, cropLeft, cropTop, cropW, cropH)
        } finally {
            if (!fullBitmap.isRecycled) fullBitmap.recycle()
        }
    }

    private fun computeDownsampledSignature(bitmap: Bitmap): IntArray {
        val scaled = Bitmap.createScaledBitmap(bitmap, SIG_SIZE, SIG_SIZE, false)
        val pixels = IntArray(SIG_SIZE * SIG_SIZE)
        return try {
            scaled.getPixels(pixels, 0, SIG_SIZE, 0, 0, SIG_SIZE, SIG_SIZE)
            IntArray(pixels.size) { i ->
                val p = pixels[i]
                (((p ushr 16) and 0xFF) * 77 + ((p ushr 8) and 0xFF) * 150 + (p and 0xFF) * 29) ushr 8
            }
        } finally {
            scaled.recycle()
        }
    }

    private fun computeMse(a: IntArray, b: IntArray): Double {
        var sumSq = 0L
        val len = minOf(a.size, b.size)
        for (i in 0 until len) {
            val d = (a[i] - b[i]).toLong()
            sumSq += d * d
        }
        return sumSq.toDouble() / len.coerceAtLeast(1)
    }

    private fun refreshDisplayMetrics() {
        screenDensityDpi = context.resources.displayMetrics.densityDpi
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = windowManager.currentWindowMetrics.bounds
            screenWidth = bounds.width().coerceAtLeast(1)
            screenHeight = bounds.height().coerceAtLeast(1)
        } else {
            @Suppress("DEPRECATION")
            val dm = DisplayMetrics()
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay.getRealMetrics(dm)
            screenWidth = dm.widthPixels.coerceAtLeast(1)
            screenHeight = dm.heightPixels.coerceAtLeast(1)
        }
    }

    fun stopCapture() {
        pollingJob?.cancel()
        pollingJob = null

        synchronized(readerLock) {
            try {
                virtualDisplay?.release()
            } catch (_: Exception) {
            }
            virtualDisplay = null

            try {
                imageReader?.close()
            } catch (_: Exception) {
            }
            imageReader = null

            try {
                mediaProjection?.unregisterCallback(projectionCallback)
                mediaProjection?.stop()
            } catch (_: Exception) {
            }
            mediaProjection = null

            try {
                handlerThread?.quitSafely()
            } catch (_: Exception) {
            }
            handlerThread = null
            imageHandler = null
        }
        resetDebounceState()
    }

    override fun close() {
        stopCapture()
    }

    companion object {
        private const val TAG = "ScreenCaptureManager"
        private const val SIG_SIZE = 32
        private const val STABILITY_DEBOUNCE_MS = 130L
        private const val DEBOUNCE_CHECK_INTERVAL_MS = 65L
        private const val CHANGE_MSE_THRESHOLD = 16.0
        private const val STABLE_MSE_THRESHOLD = 6.0
    }
}
