package com.maiaoverlay.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.util.DisplayMetrics
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import kotlin.math.hypot
import kotlin.math.min

/**
 * Interactive full-screen calibration overlay with:
 * - One-Tap Auto-Detect button that snaps the 8x8 grid onto any chessboard on screen
 * - Draggable & resizable 1:1 8x8 grid preview with orientation labels
 * - Lock, Flip (W/B), Auto-Detect, and Cancel controls
 */
class BoardCalibrationOverlay(
    private val context: Context,
    private val onAutoDetectRequested: ((Rect?) -> Unit) -> Unit,
    private val onConfirm: (Rect, Boolean) -> Unit,
    private val onCancel: () -> Unit
) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var rootContainer: FrameLayout? = null
    private var canvasView: CalibrationCanvasView? = null
    private var flipButton: Button? = null

    private var isFlipped: Boolean = false
    private var isShowing: Boolean = false

    fun show(initialRect: Rect, initialFlipped: Boolean) {
        if (isShowing) return
        isFlipped = initialFlipped

        val (screenW, screenH) = getScreenDimensions()
        val safeRect = sanitizeSquareRect(initialRect, screenW, screenH)

        val container = FrameLayout(context)
        val gridView = CalibrationCanvasView(context, safeRect, isFlipped)
        canvasView = gridView

        container.addView(
            gridView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        val controls = buildControlBar()
        val controlsParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
        ).apply {
            bottomMargin = dp(40)
        }
        container.addView(controls, controlsParams)

        val windowParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        windowManager.addView(container, windowParams)
        rootContainer = container
        isShowing = true
    }

    fun setVisibleForCapture(visible: Boolean) {
        rootContainer?.visibility = if (visible) View.VISIBLE else View.INVISIBLE
    }

    fun dismiss() {
        if (!isShowing) return
        rootContainer?.let {
            try {
                windowManager.removeView(it)
            } catch (_: Exception) {
            }
        }
        rootContainer = null
        canvasView = null
        flipButton = null
        isShowing = false
    }

    private fun buildControlBar(): LinearLayout {
        val bar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), dp(8), dp(10), dp(8))
            background = GradientDrawable().apply {
                setColor(Color.argb(240, 15, 23, 42))
                cornerRadius = dp(24).toFloat()
                setStroke(dp(1), Color.argb(150, 148, 163, 184))
            }
        }

        val cancelBtn = styledButton("Cancel", Color.parseColor("#475569")) {
            dismiss()
            onCancel()
        }

        val autoBtn = styledButton("Auto-Detect", Color.parseColor("#7C3AED")) {
            onAutoDetectRequested { detected ->
                if (detected != null) {
                    canvasView?.setRect(detected)
                }
            }
        }

        val flipBtn = styledButton(flipLabel(isFlipped), Color.parseColor("#0284C7")) {
            isFlipped = !isFlipped
            flipButton?.text = flipLabel(isFlipped)
            canvasView?.setFlipped(isFlipped)
        }
        flipButton = flipBtn

        val lockBtn = styledButton("Lock", Color.parseColor("#16A34A")) {
            val rect = canvasView?.currentRect() ?: return@styledButton
            dismiss()
            onConfirm(rect, isFlipped)
        }

        bar.addView(cancelBtn)
        bar.addView(spacer(dp(6)))
        bar.addView(autoBtn)
        bar.addView(spacer(dp(6)))
        bar.addView(flipBtn)
        bar.addView(spacer(dp(6)))
        bar.addView(lockBtn)
        return bar
    }

    private fun flipLabel(flipped: Boolean): String = if (flipped) "Black" else "White"

    private fun styledButton(label: String, bgColor: Int, onClick: () -> Unit): Button {
        return Button(context).apply {
            text = label
            setTextColor(Color.WHITE)
            textSize = 12.5f
            isAllCaps = false
            setPadding(dp(12), dp(8), dp(12), dp(8))
            minHeight = 0
            minimumHeight = 0
            background = GradientDrawable().apply {
                setColor(bgColor)
                cornerRadius = dp(18).toFloat()
            }
            setOnClickListener { onClick() }
        }
    }

    private fun spacer(widthPx: Int): View = View(context).apply {
        layoutParams = LinearLayout.LayoutParams(widthPx, 1)
    }

    private fun sanitizeSquareRect(rect: Rect, screenW: Int, screenH: Int): Rect {
        val defaultSize = (min(screenW, screenH) * 0.84f).toInt()
        val size = if (rect.width() in 200..min(screenW, screenH)) rect.width() else defaultSize
        val left = if (rect.width() >= 200) {
            rect.left.coerceIn(0, (screenW - size).coerceAtLeast(0))
        } else {
            (screenW - size) / 2
        }
        val top = if (rect.height() >= 200) {
            rect.top.coerceIn(0, (screenH - size).coerceAtLeast(0))
        } else {
            (screenH - size) / 2
        }
        return Rect(left, top, left + size, top + size)
    }

    private fun getScreenDimensions(): Pair<Int, Int> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = windowManager.currentWindowMetrics.bounds
            bounds.width() to bounds.height()
        } else {
            @Suppress("DEPRECATION")
            val dm = DisplayMetrics()
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay.getRealMetrics(dm)
            dm.widthPixels to dm.heightPixels
        }
    }

    private fun dp(value: Int): Int = (value * context.resources.displayMetrics.density).toInt()

    @SuppressLint("ViewConstructor")
    private class CalibrationCanvasView(
        context: Context,
        initialRect: Rect,
        private var flipped: Boolean
    ) : View(context) {

        private enum class DragMode { NONE, MOVE, RESIZE_TL, RESIZE_TR, RESIZE_BL, RESIZE_BR }

        private val box = RectF(initialRect)
        private var dragMode = DragMode.NONE
        private var lastX = 0f
        private var lastY = 0f

        private val handleRadius = 28f * context.resources.displayMetrics.density
        private val minBoxSize = 180f * context.resources.displayMetrics.density

        private val scrimPaint = Paint().apply {
            color = Color.argb(120, 0, 0, 0)
            style = Paint.Style.FILL
        }
        private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#22C55E")
            style = Paint.Style.STROKE
            strokeWidth = 3f * context.resources.displayMetrics.density
        }
        private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(135, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = 1f * context.resources.displayMetrics.density
        }
        private val handlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#22C55E")
            style = Paint.Style.FILL
        }
        private val handleInnerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        private val coordTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(225, 255, 255, 255)
            textSize = 12f * context.resources.displayMetrics.density
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        private val hintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 13.5f * context.resources.displayMetrics.density
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }

        fun setFlipped(flipped: Boolean) {
            this.flipped = flipped
            invalidate()
        }

        fun setRect(rect: Rect) {
            box.set(rect)
            invalidate()
        }

        fun currentRect(): Rect = Rect(
            box.left.toInt(),
            box.top.toInt(),
            box.right.toInt(),
            box.bottom.toInt()
        )

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)

            canvas.drawRect(0f, 0f, width.toFloat(), box.top, scrimPaint)
            canvas.drawRect(0f, box.bottom, width.toFloat(), height.toFloat(), scrimPaint)
            canvas.drawRect(0f, box.top, box.left, box.bottom, scrimPaint)
            canvas.drawRect(box.right, box.top, width.toFloat(), box.bottom, scrimPaint)

            val step = box.width() / 8f
            for (i in 1..7) {
                val x = box.left + i * step
                val y = box.top + i * step
                canvas.drawLine(x, box.top, x, box.bottom, gridPaint)
                canvas.drawLine(box.left, y, box.right, y, gridPaint)
            }

            canvas.drawRect(box, borderPaint)

            val bottomFiles = if (flipped) "hgfedcba" else "abcdefgh"
            val leftRanks = if (flipped) "12345678" else "87654321"
            for (i in 0..7) {
                canvas.drawText(
                    bottomFiles[i].toString(),
                    box.left + i * step + step * 0.42f,
                    box.bottom - 8f,
                    coordTextPaint
                )
                canvas.drawText(
                    leftRanks[i].toString(),
                    box.left + 8f,
                    box.top + i * step + step * 0.35f,
                    coordTextPaint
                )
            }

            val r = 10f * context.resources.displayMetrics.density
            val corners = arrayOf(
                box.left to box.top,
                box.right to box.top,
                box.left to box.bottom,
                box.right to box.bottom
            )
            for ((cx, cy) in corners) {
                canvas.drawCircle(cx, cy, r, handlePaint)
                canvas.drawCircle(cx, cy, r * 0.45f, handleInnerPaint)
            }

            val hintY = (box.top - 22f).coerceAtLeast(100f)
            canvas.drawText(
                "Tap Auto-Detect or drag corners over chessboard",
                width / 2f,
                hintY,
                hintPaint
            )
        }

        @SuppressLint("ClickableViewAccessibility")
        override fun onTouchEvent(event: MotionEvent): Boolean {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    lastX = event.x
                    lastY = event.y
                    dragMode = detectDragMode(event.x, event.y)
                    return dragMode != DragMode.NONE
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = event.x - lastX
                    val dy = event.y - lastY
                    lastX = event.x
                    lastY = event.y

                    val maxSide = min(width.toFloat(), height.toFloat())
                    when (dragMode) {
                        DragMode.MOVE -> {
                            val newLeft = (box.left + dx).coerceIn(0f, width - box.width())
                            val newTop = (box.top + dy).coerceIn(0f, height - box.height())
                            box.offsetTo(newLeft, newTop)
                        }

                        DragMode.RESIZE_BR -> {
                            val delta = (dx + dy) * 0.5f
                            val newSize = (box.width() + delta)
                                .coerceIn(minBoxSize, min(width - box.left, height - box.top))
                            box.right = box.left + newSize
                            box.bottom = box.top + newSize
                        }

                        DragMode.RESIZE_TL -> {
                            val delta = (-dx - dy) * 0.5f
                            val maxAvail = min(box.right, box.bottom)
                            val newSize = (box.width() + delta).coerceIn(minBoxSize, min(maxSide, maxAvail))
                            box.left = box.right - newSize
                            box.top = box.bottom - newSize
                        }

                        DragMode.RESIZE_TR -> {
                            val delta = (dx - dy) * 0.5f
                            val maxAvail = min(width - box.left, box.bottom)
                            val newSize = (box.width() + delta).coerceIn(minBoxSize, min(maxSide, maxAvail))
                            box.right = box.left + newSize
                            box.top = box.bottom - newSize
                        }

                        DragMode.RESIZE_BL -> {
                            val delta = (-dx + dy) * 0.5f
                            val maxAvail = min(box.right, height - box.top)
                            val newSize = (box.width() + delta).coerceIn(minBoxSize, min(maxSide, maxAvail))
                            box.left = box.right - newSize
                            box.bottom = box.top + newSize
                        }

                        DragMode.NONE -> return false
                    }
                    invalidate()
                    return true
                }

                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    dragMode = DragMode.NONE
                    return true
                }
            }
            return super.onTouchEvent(event)
        }

        private fun detectDragMode(x: Float, y: Float): DragMode {
            if (hypot(x - box.left, y - box.top) <= handleRadius) return DragMode.RESIZE_TL
            if (hypot(x - box.right, y - box.top) <= handleRadius) return DragMode.RESIZE_TR
            if (hypot(x - box.left, y - box.bottom) <= handleRadius) return DragMode.RESIZE_BL
            if (hypot(x - box.right, y - box.bottom) <= handleRadius) return DragMode.RESIZE_BR
            if (box.contains(x, y)) return DragMode.MOVE
            return DragMode.NONE
        }
    }
}
