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
 * extracts a cropped Bitmap strictly inside the calibrated chessboard Rect,
 * and applies MSE frame-diffing + 250ms stability debounce so inference runs ONLY
 * when the board changes and settles.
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

    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null
    private var handlerThread: HandlerThread? = null
    private var imageHandler: Handler? = null
    private var pollingJob: Job? = null

    @Volatile
    private var boardRect: Rect = Rect(60, 360, 1020, 1320)

    @Volatile
    private var pollingIntervalMs: Long = 400L

    private val isPaused = AtomicBoolean(false)
    private val forceEmitNext = AtomicBoolean(false)

    // Frame-diffing & 250ms animation debounce state
    private var lastEmittedSignature: IntArray? = null
    private var pendingSignature: IntArray? = null
    private var pendingFirstSeenMs: Long = 0L
    private val lastProcessedAt = AtomicLong(0L)

    private var screenWidth: Int = 1080
    private var screenHeight: Int = 2400
    private var screenDensityDpi: Int = DisplayMetrics.DENSITY_DEFAULT

    private val projectionCallback = object : MediaProjection.Callback() {
        override fun onStop() {
            Log.i(TAG, "MediaProjection stopped by system/user")
            stopCapture()
            onProjectionStopped()
        }
    }

    /**
     * Starts MediaProjection capture.
     * IMPORTANT (Android 14+): OverlayForegroundService MUST call
     * startForeground(..., FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION) BEFORE calling this method.
     */
    fun startCapture(resultCode: Int, data: Intent, initialRect: Rect, intervalMs: Long): Boolean {
        stopCapture()
        boardRect = Rect(initialRect)
        pollingIntervalMs = intervalMs.coerceIn(200L, 2000L)

        refreshDisplayMetrics()

        val projection = try {
            projectionManager.getMediaProjection(resultCode, data)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to obtain MediaProjection", e)
            return false
        } ?: return false

        val thread = HandlerThread("MaiaScreenCapture").apply { start() }
        val handler = Handler(thread.looper)

        // Mandatory on Android 14+ before createVirtualDisplay()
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

        mediaProjection = projection
        handlerThread = thread
        imageHandler = handler
        imageReader = reader
        virtualDisplay = display

        resetDebounceState()
        startPollingLoop()
        Log.i(TAG, "Screen capture started (${screenWidth}x${screenHeight} @ ${screenDensityDpi}dpi)")
        return true
    }

    fun updateBoardRect(newRect: Rect) {
        boardRect = Rect(newRect)
        resetDebounceState()
        forceEmitNext.set(true)
    }

    fun updatePollingInterval(intervalMs: Long) {
        pollingIntervalMs = intervalMs.coerceIn(200L, 2000L)
    }

    fun setPaused(paused: Boolean) {
        isPaused.set(paused)
        if (!paused) {
            resetDebounceState()
            forceEmitNext.set(true)
        }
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
                    // Poll slightly faster while waiting for the 250ms animation debounce window
                    DEBOUNCE_CHECK_INTERVAL_MS
                } else {
                    pollingIntervalMs
                }
                delay(loopDelay)

                if (isPaused.get()) continue
                val reader = imageReader ?: continue

                val cropped = try {
                    acquireCroppedBoardBitmap(reader)
                } catch (e: Exception) {
                    Log.w(TAG, "Frame acquisition skipped: ${e.message}")
                    null
                } ?: continue

                var handedOffToConsumer = false
                try {
                    val now = SystemClock.elapsedRealtime()
                    val signature = computeDownsampledSignature(cropped)
                    val force = forceEmitNext.getAndSet(false)

                    if (force) {
                        lastEmittedSignature = signature
                        pendingSignature = null
                        pendingFirstSeenMs = 0L
                        lastProcessedAt.set(now)
                        handedOffToConsumer = true
                        onStableBoardFrame(cropped)
                        continue
                    }

                    val emittedSig = lastEmittedSignature
                    if (emittedSig == null) {
                        // First frame after start/calibration -> wait for 250ms stability or emit immediately
                        if (pendingSignature == null) {
                            pendingSignature = signature
                            pendingFirstSeenMs = now
                        } else if (computeMse(pendingSignature!!, signature) <= STABLE_MSE_THRESHOLD) {
                            if (now - pendingFirstSeenMs >= STABILITY_DEBOUNCE_MS) {
                                lastEmittedSignature = signature
                                pendingSignature = null
                                lastProcessedAt.set(now)
                                handedOffToConsumer = true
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
                        // Board has not changed from last analyzed frame
                        pendingSignature = null
                        continue
                    }

                    // Board changed -> require stability for STABILITY_DEBOUNCE_MS (250ms)
                    val pending = pendingSignature
                    if (pending == null || computeMse(pending, signature) > STABLE_MSE_THRESHOLD) {
                        // Still animating or piece mid-drag -> reset stability timer
                        pendingSignature = signature
                        pendingFirstSeenMs = now
                    } else if (now - pendingFirstSeenMs >= STABILITY_DEBOUNCE_MS) {
                        // Board settled cleanly!
                        lastEmittedSignature = signature
                        pendingSignature = null
                        lastProcessedAt.set(now)
                        handedOffToConsumer = true
                        onStableBoardFrame(cropped)
                    }
                } finally {
                    if (!handedOffToConsumer && !cropped.isRecycled) {
                        cropped.recycle()
                    }
                }
            }
        }
    }

    /**
     * Safely acquires the latest Image from ImageReader inside `use {}`,
     * copies the row-stride-aligned buffer, and crops strictly to [boardRect].
     */
    private fun acquireCroppedBoardBitmap(reader: ImageReader): Bitmap? {
        val image: Image = reader.acquireLatestImage() ?: return null
        return image.use { img ->
            val plane = img.planes.firstOrNull() ?: return null
            val buffer = plane.buffer
            val pixelStride = plane.pixelStride
            val rowStride = plane.rowStride
            val rowPadding = rowStride - pixelStride * img.width
            val fullWidth = img.width + rowPadding / pixelStride

            val fullBitmap = Bitmap.createBitmap(fullWidth, img.height, Bitmap.Config.ARGB_8888)
            try {
                fullBitmap.copyPixelsFromBuffer(buffer)

                val rect = boardRect
                val cropLeft = rect.left.coerceIn(0, img.width - 1)
                val cropTop = rect.top.coerceIn(0, img.height - 1)
                val cropRight = rect.right.coerceIn(cropLeft + 1, img.width)
                val cropBottom = rect.bottom.coerceIn(cropTop + 1, img.height)
                val cropW = cropRight - cropLeft
                val cropH = cropBottom - cropTop

                if (cropW < 32 || cropH < 32) return null
                Bitmap.createBitmap(fullBitmap, cropLeft, cropTop, cropW, cropH)
            } finally {
                fullBitmap.recycle()
            }
        }
    }

    /**
     * Builds a lightweight 32x32 luma signature (1024 ints) for ultra-fast MSE comparison.
     */
    private fun computeDownsampledSignature(bitmap: Bitmap): IntArray {
        val scaled = Bitmap.createScaledBitmap(bitmap, SIG_SIZE, SIG_SIZE, false)
        val pixels = IntArray(SIG_SIZE * SIG_SIZE)
        return try {
            scaled.getPixels(pixels, 0, SIG_SIZE, 0, 0, SIG_SIZE, SIG_SIZE)
            IntArray(pixels.size) { i ->
                val p = pixels[i]
                val r = (p ushr 16) and 0xFF
                val g = (p ushr 8) and 0xFF
                val b = p and 0xFF
                (r * 77 + g * 150 + b * 29) ushr 8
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
        resetDebounceState()
    }

    override fun close() {
        stopCapture()
    }

    companion object {
        private const val TAG = "ScreenCaptureManager"
        private const val SIG_SIZE = 32
        private const val STABILITY_DEBOUNCE_MS = 250L
        private const val DEBOUNCE_CHECK_INTERVAL_MS = 125L
        private const val CHANGE_MSE_THRESHOLD = 18.0
        private const val STABLE_MSE_THRESHOLD = 6.0
    }
}
