package com.maiaoverlay.overlay

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import com.maiaoverlay.chess.ChessBoard
import com.maiaoverlay.chess.Move
import com.maiaoverlay.engine.AnalysisResult
import com.maiaoverlay.engine.EngineMoveRecommendation
import com.maiaoverlay.engine.EngineSource
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Full-screen transparent, non-touchable Canvas overlay that renders simultaneous
 * move arrows for Maia ELO 1 (Green), Maia ELO 2 (Orange), and Stockfish (Blue).
 *
 * Smart Overlap Handling:
 * When 2 or 3 engines recommend the exact same move, parallel arrow shafts are offset
 * perpendicularly and a combined multi-color pill badge is drawn at the destination
 * square so no recommendation is obscured.
 */
class ArrowOverlayView(context: Context) : View(context) {

    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var isAttached = false

    private var boardRect: Rect = Rect(60, 360, 1020, 1320)
    private var isFlipped: Boolean = false
    private var arrowOpacity: Float = 0.85f
    private var showMaia1: Boolean = true
    private var showMaia2: Boolean = true
    private var showStockfish: Boolean = true
    private var showEvalTags: Boolean = true
    private var analysisResult: AnalysisResult = AnalysisResult()

    private val shaftPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        color = Color.argb(140, 10, 14, 22)
    }

    private val badgeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.argb(215, 15, 23, 42)
    }

    private val badgeBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
        color = Color.argb(180, 148, 163, 184)
    }

    private val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    }

    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val arrowHeadPath = Path()
    private val badgeRect = RectF()

    fun attach() {
        if (isAttached) return
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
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
        windowManager.addView(this, params)
        isAttached = true
    }

    fun detach() {
        if (!isAttached) return
        try {
            windowManager.removeView(this)
        } catch (_: Exception) {
        }
        isAttached = false
    }

    fun updateState(
        boardRect: Rect,
        isFlipped: Boolean,
        arrowOpacity: Float,
        showMaia1: Boolean,
        showMaia2: Boolean,
        showStockfish: Boolean,
        showEvalTags: Boolean,
        analysisResult: AnalysisResult
    ) {
        this.boardRect = Rect(boardRect)
        this.isFlipped = isFlipped
        this.arrowOpacity = arrowOpacity.coerceIn(0.2f, 1.0f)
        this.showMaia1 = showMaia1
        this.showMaia2 = showMaia2
        this.showStockfish = showStockfish
        this.showEvalTags = showEvalTags
        this.analysisResult = analysisResult
        postInvalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (boardRect.width() < 64 || boardRect.height() < 64) return

        val recs = analysisResult.activeRecommendations(showMaia1, showMaia2, showStockfish)
        if (recs.isEmpty()) return

        val sqW = boardRect.width() / 8f
        val sqH = boardRect.height() / 8f
        val minSq = minOf(sqW, sqH)

        // Group recommendations by exact (from, to) move for smart overlap handling
        val grouped = recs.groupBy { it.move.from.index to it.move.to.index }

        for ((_, group) in grouped) {
            val count = group.size
            val baseMove = group.first().move
            val (startX, startY) = squareCenter(baseMove.from.index, sqW, sqH)
            val (endX, endY) = squareCenter(baseMove.to.index, sqW, sqH)

            val dx = endX - startX
            val dy = endY - startY
            val dist = hypot(dx, dy)
            if (dist < 1f) continue

            // Unit perpendicular vector for parallel offset when multiple engines agree
            val perpX = -dy / dist
            val perpY = dx / dist
            val parallelGap = minSq * 0.14f

            group.forEachIndexed { idx, rec ->
                val shiftFactor = when (count) {
                    1 -> 0f
                    2 -> if (idx == 0) -0.5f else 0.5f
                    else -> (idx - 1).toFloat() // -1, 0, +1
                }
                val ox = perpX * shiftFactor * parallelGap
                val oy = perpY * shiftFactor * parallelGap

                drawSingleArrow(
                    canvas = canvas,
                    startX = startX + ox,
                    startY = startY + oy,
                    endX = endX + ox,
                    endY = endY + oy,
                    color = colorForEngine(rec.source),
                    squareSize = minSq,
                    isGrouped = count > 1
                )
            }

            if (showEvalTags) {
                drawDestinationBadge(
                    canvas = canvas,
                    centerX = endX,
                    centerY = endY,
                    squareSize = minSq,
                    recs = group
                )
            }
        }
    }

    private fun drawSingleArrow(
        canvas: Canvas,
        startX: Float,
        startY: Float,
        endX: Float,
        endY: Float,
        color: Int,
        squareSize: Float,
        isGrouped: Boolean
    ) {
        val angle = atan2((endY - startY).toDouble(), (endX - startX).toDouble())
        val cosA = cos(angle).toFloat()
        val sinA = sin(angle).toFloat()

        val headLength = squareSize * if (isGrouped) 0.30f else 0.36f
        val headHalfWidth = squareSize * if (isGrouped) 0.16f else 0.21f
        val shaftWidth = squareSize * if (isGrouped) 0.10f else 0.14f

        // Start slightly offset from center so origin piece stays visible
        val insetStart = squareSize * 0.14f
        val sx = startX + cosA * insetStart
        val sy = startY + sinA * insetStart

        // Stop shaft right at the base of the arrowhead
        val shaftEndX = endX - cosA * (headLength * 0.85f)
        val shaftEndY = endY - sinA * (headLength * 0.85f)

        val alphaInt = (arrowOpacity * 255).toInt().coerceIn(45, 255)
        val themedColor = Color.argb(
            alphaInt,
            Color.red(color),
            Color.green(color),
            Color.blue(color)
        )

        // Subtle dark halo for contrast on both light and dark squares
        outlinePaint.strokeWidth = shaftWidth + 3.5f
        outlinePaint.alpha = (alphaInt * 0.55f).toInt()
        canvas.drawLine(sx, sy, shaftEndX, shaftEndY, outlinePaint)

        shaftPaint.color = themedColor
        shaftPaint.strokeWidth = shaftWidth
        canvas.drawLine(sx, sy, shaftEndX, shaftEndY, shaftPaint)

        // Triangular arrowhead
        val baseCenterX = endX - cosA * headLength
        val baseCenterY = endY - sinA * headLength
        val leftX = baseCenterX - sinA * headHalfWidth
        val leftY = baseCenterY + cosA * headHalfWidth
        val rightX = baseCenterX + sinA * headHalfWidth
        val rightY = baseCenterY - cosA * headHalfWidth

        arrowHeadPath.reset()
        arrowHeadPath.moveTo(endX, endY)
        arrowHeadPath.lineTo(leftX, leftY)
        arrowHeadPath.lineTo(rightX, rightY)
        arrowHeadPath.close()

        headPaint.color = themedColor
        canvas.drawPath(arrowHeadPath, headPaint)
    }

    /**
     * Renders a compact single- or multi-engine pill badge near the destination square.
     */
    private fun drawDestinationBadge(
        canvas: Canvas,
        centerX: Float,
        centerY: Float,
        squareSize: Float,
        recs: List<EngineMoveRecommendation>
    ) {
        val textSizePx = (squareSize * 0.21f).coerceIn(22f, 34f)
        badgeTextPaint.textSize = textSizePx

        val dotRadius = textSizePx * 0.27f
        val itemGap = textSizePx * 0.45f
        val dotTextGap = textSizePx * 0.24f
        val padH = textSizePx * 0.42f
        val padV = textSizePx * 0.24f

        var contentWidth = 0f
        recs.forEachIndexed { idx, rec ->
            contentWidth += dotRadius * 2f + dotTextGap + badgeTextPaint.measureText(rec.tagText)
            if (idx < recs.lastIndex) contentWidth += itemGap
        }

        val pillW = contentWidth + padH * 2f
        val pillH = textSizePx + padV * 2f

        // Place badge slightly above destination center, clamped inside boardRect
        val rawLeft = centerX - pillW / 2f
        val rawTop = centerY - squareSize * 0.44f - pillH / 2f
        val clampedLeft = rawLeft.coerceIn(boardRect.left + 4f, (boardRect.right - pillW - 4f).coerceAtLeast(boardRect.left + 4f))
        val clampedTop = rawTop.coerceIn(boardRect.top + 4f, (boardRect.bottom - pillH - 4f).coerceAtLeast(boardRect.top + 4f))

        badgeRect.set(clampedLeft, clampedTop, clampedLeft + pillW, clampedTop + pillH)
        val cornerR = pillH / 2f

        val alphaScale = arrowOpacity.coerceIn(0.45f, 1.0f)
        badgeBgPaint.alpha = (220 * alphaScale).toInt()
        badgeBorderPaint.alpha = (180 * alphaScale).toInt()
        badgeTextPaint.alpha = (255 * alphaScale).toInt()

        canvas.drawRoundRect(badgeRect, cornerR, cornerR, badgeBgPaint)
        canvas.drawRoundRect(badgeRect, cornerR, cornerR, badgeBorderPaint)

        var cursorX = clampedLeft + padH
        val fm = badgeTextPaint.fontMetrics
        val baselineY = badgeRect.centerY() - (fm.ascent + fm.descent) / 2f

        recs.forEachIndexed { idx, rec ->
            dotPaint.color = colorForEngine(rec.source)
            dotPaint.alpha = (255 * alphaScale).toInt()
            canvas.drawCircle(cursorX + dotRadius, badgeRect.centerY(), dotRadius, dotPaint)
            cursorX += dotRadius * 2f + dotTextGap

            canvas.drawText(rec.tagText, cursorX, baselineY, badgeTextPaint)
            cursorX += badgeTextPaint.measureText(rec.tagText)
            if (idx < recs.lastIndex) cursorX += itemGap
        }
    }

    private fun squareCenter(squareIndex: Int, sqW: Float, sqH: Float): Pair<Float, Float> {
        val (row, col) = ChessBoard.squareToVisualRowCol(
            com.maiaoverlay.chess.Square(squareIndex),
            isFlipped
        )
        val cx = boardRect.left + (col + 0.5f) * sqW
        val cy = boardRect.top + (row + 0.5f) * sqH
        return cx to cy
    }

    private fun colorForEngine(source: EngineSource): Int = when (source) {
        EngineSource.MAIA_ELO_1 -> COLOR_MAIA_1
        EngineSource.MAIA_ELO_2 -> COLOR_MAIA_2
        EngineSource.STOCKFISH -> COLOR_STOCKFISH
    }

    companion object {
        val COLOR_MAIA_1: Int = Color.parseColor("#22C55E")   // Vivid Green
        val COLOR_MAIA_2: Int = Color.parseColor("#F97316")   // Vivid Orange
        val COLOR_STOCKFISH: Int = Color.parseColor("#3B82F6") // Vivid Blue
    }
}
