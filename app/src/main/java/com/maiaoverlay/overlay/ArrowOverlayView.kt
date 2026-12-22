package com.maiaoverlay.overlay

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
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
import android.view.animation.DecelerateInterpolator
import android.view.animation.PathInterpolator
import com.maiaoverlay.chess.ChessBoard
import com.maiaoverlay.chess.Move
import com.maiaoverlay.chess.Square
import com.maiaoverlay.engine.AnalysisResult
import com.maiaoverlay.engine.EngineMoveRecommendation
import com.maiaoverlay.engine.EngineSource
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Full-screen transparent, non-touchable Canvas overlay (v4.0):
 * - Sleek Chess.com/Lichess-style translucent arrows with soft glow & drop shadow
 * - Smooth curved L-bend arrows for Knight moves
 * - Modern sans-serif-medium frosted pill badges with glowing indicator dots
 * - Animated Evaluation Bar with clean typography
 * - Soft halo highlight for hanging / unprotected pieces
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
    private var showEvalBar: Boolean = true
    private var showThreatArrow: Boolean = false
    private var showHangingPieces: Boolean = true
    private var stealthDotMode: Boolean = false
    private var hangingSquares: Set<Int> = emptySet()
    private var analysisResult: AnalysisResult = AnalysisResult()

    private var arrowAnimProgress: Float = 1f
    private var arrowAnimator: ValueAnimator? = null
    private var lastAnimatedKey: String = ""

    private var evalWhiteRatio: Float = 0.5f
    private var evalBarAnimator: ValueAnimator? = null

    private val uiTypeface: Typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
    private val uiRegularTypeface: Typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)

    private val shaftPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = Color.argb(90, 5, 10, 20)
    }

    private val threatPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        pathEffect = DashPathEffect(floatArrayOf(16f, 12f), 0f)
    }

    private val hangingBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 4.5f
        color = Color.argb(185, 248, 113, 113)
    }

    private val hangingFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.argb(38, 239, 68, 68)
    }

    private val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val headShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.argb(85, 5, 10, 20)
    }

    private val badgeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.argb(228, 10, 15, 28)
    }

    private val badgeBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.8f
        color = Color.argb(120, 203, 213, 225)
    }

    private val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        typeface = uiTypeface
    }

    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val evalDarkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.argb(232, 17, 24, 39)
    }

    private val evalLightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.argb(242, 241, 245, 249)
    }

    private val evalBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.8f
        color = Color.argb(145, 148, 163, 184)
    }

    private val evalTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = uiTypeface
    }

    private val arrowPath = Path()
    private val arrowHeadPath = Path()
    private val badgeRect = RectF()
    private val evalRect = RectF()
    private val squareRect = RectF()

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
        arrowAnimator?.cancel()
        evalBarAnimator?.cancel()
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
        showEvalBar: Boolean,
        showThreatArrow: Boolean,
        showHangingPieces: Boolean,
        stealthDotMode: Boolean,
        hangingSquares: Set<Int>,
        analysisResult: AnalysisResult
    ) {
        this.boardRect = Rect(boardRect)
        this.isFlipped = isFlipped
        this.arrowOpacity = arrowOpacity.coerceIn(0.2f, 1.0f)
        this.showMaia1 = showMaia1
        this.showMaia2 = showMaia2
        this.showStockfish = showStockfish
        this.showEvalTags = showEvalTags
        this.showEvalBar = showEvalBar
        this.showThreatArrow = showThreatArrow
        this.showHangingPieces = showHangingPieces
        this.stealthDotMode = stealthDotMode
        this.hangingSquares = hangingSquares
        this.analysisResult = analysisResult

        val key = "${analysisResult.fen}|${analysisResult.maia1?.move?.toUci()}|" +
            "${analysisResult.maia2?.move?.toUci()}|${analysisResult.stockfish?.move?.toUci()}"
        if (key != lastAnimatedKey) {
            lastAnimatedKey = key
            animateArrowsIn()
        }

        val targetEvalRatio = computeWhiteEvalRatio(analysisResult.evalWhiteCp, analysisResult.evalWhiteMate)
        if (targetEvalRatio != null && abs(targetEvalRatio - evalWhiteRatio) > 0.01f) {
            animateEvalBar(targetEvalRatio)
        }

        postInvalidate()
    }

    private fun animateArrowsIn() {
        post {
            arrowAnimator?.cancel()
            arrowAnimator = ValueAnimator.ofFloat(0.25f, 1f).apply {
                duration = 210L
                interpolator = PathInterpolator(0.4f, 0f, 0.2f, 1f)
                addUpdateListener { anim ->
                    arrowAnimProgress = anim.animatedValue as Float
                    invalidate()
                }
                start()
            }
        }
    }

    private fun animateEvalBar(targetRatio: Float) {
        post {
            evalBarAnimator?.cancel()
            evalBarAnimator = ValueAnimator.ofFloat(evalWhiteRatio, targetRatio).apply {
                duration = 280L
                interpolator = DecelerateInterpolator()
                addUpdateListener { anim ->
                    evalWhiteRatio = anim.animatedValue as Float
                    invalidate()
                }
                start()
            }
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (boardRect.width() < 64 || boardRect.height() < 64) return

        val sqW = boardRect.width() / 8f
        val sqH = boardRect.height() / 8f
        val minSq = minOf(sqW, sqH)

        // 1. Sleek Evaluation Bar
        if (showEvalBar && (analysisResult.evalWhiteCp != null || analysisResult.evalWhiteMate != null)) {
            drawEvaluationBar(canvas, minSq)
        }

        // 2. Soft Hanging / Unprotected Piece highlights
        if (showHangingPieces && hangingSquares.isNotEmpty()) {
            drawHangingHighlights(canvas, sqW, sqH)
        }

        // 3. Optional dashed red Opponent Threat arrow
        if (showThreatArrow && !stealthDotMode) {
            analysisResult.threatMove?.let { threat ->
                drawThreatArrow(canvas, threat, sqW, sqH, minSq)
            }
        }

        // 4. Simultaneous 3-engine recommendations
        val recs = analysisResult.activeRecommendations(showMaia1, showMaia2, showStockfish)
        if (recs.isEmpty()) return

        val grouped = recs.groupBy { it.move.from.index to it.move.to.index }

        for ((_, group) in grouped) {
            val count = group.size
            val baseMove = group.first().move
            val (startX, startY) = squareCenter(baseMove.from.index, sqW, sqH)
            val (endX, endY) = squareCenter(baseMove.to.index, sqW, sqH)

            if (stealthDotMode) {
                drawStealthDots(canvas, endX, endY, minSq, group)
                continue
            }

            val dFile = abs(baseMove.to.file - baseMove.from.file)
            val dRank = abs(baseMove.to.rank - baseMove.from.rank)
            val isKnightMove = (dFile == 1 && dRank == 2) || (dFile == 2 && dRank == 1)

            val dx = endX - startX
            val dy = endY - startY
            val dist = hypot(dx, dy)
            if (dist < 1f) continue

            val perpX = -dy / dist
            val perpY = dx / dist
            val parallelGap = minSq * 0.155f

            val animEndX = startX + dx * arrowAnimProgress
            val animEndY = startY + dy * arrowAnimProgress

            group.forEachIndexed { idx, rec ->
                val shiftFactor = when (count) {
                    1 -> 0f
                    2 -> if (idx == 0) -0.5f else 0.5f
                    else -> (idx - 1).toFloat()
                }
                val ox = perpX * shiftFactor * parallelGap
                val oy = perpY * shiftFactor * parallelGap

                if (isKnightMove && count == 1) {
                    drawCurvedKnightArrow(
                        canvas = canvas,
                        startX = startX,
                        startY = startY,
                        endX = endX,
                        endY = endY,
                        dFile = dFile,
                        color = colorForEngine(rec.source),
                        squareSize = minSq
                    )
                } else {
                    drawSleekStraightArrow(
                        canvas = canvas,
                        startX = startX + ox,
                        startY = startY + oy,
                        endX = animEndX + ox,
                        endY = animEndY + oy,
                        color = colorForEngine(rec.source),
                        squareSize = minSq,
                        isGrouped = count > 1
                    )
                }
            }

            if (showEvalTags && arrowAnimProgress > 0.65f) {
                drawDestinationBadge(canvas, endX, endY, minSq, group)
            }
        }
    }

    private fun drawHangingHighlights(canvas: Canvas, sqW: Float, sqH: Float) {
        val pad = 5f
        for (sqIdx in hangingSquares) {
            val (row, col) = ChessBoard.squareToVisualRowCol(Square(sqIdx), isFlipped)
            val l = boardRect.left + col * sqW + pad
            val t = boardRect.top + row * sqH + pad
            squareRect.set(l, t, l + sqW - pad * 2f, t + sqH - pad * 2f)
            canvas.drawRoundRect(squareRect, 12f, 12f, hangingFillPaint)
            canvas.drawRoundRect(squareRect, 12f, 12f, hangingBorderPaint)
        }
    }

    private fun drawStealthDots(
        canvas: Canvas,
        endX: Float,
        endY: Float,
        squareSize: Float,
        recs: List<EngineMoveRecommendation>
    ) {
        val r = (squareSize * 0.105f).coerceIn(7f, 14f)
        val spacing = r * 2.5f
        val startX = endX - ((recs.size - 1) * spacing) / 2f
        val alpha = (arrowOpacity * 242).toInt().coerceIn(85, 255)
        recs.forEachIndexed { idx, rec ->
            val cx = startX + idx * spacing
            dotPaint.color = Color.argb(alpha, 10, 15, 28)
            canvas.drawCircle(cx, endY, r + 3f, dotPaint)
            val c = colorForEngine(rec.source)
            dotPaint.color = Color.argb(alpha, Color.red(c), Color.green(c), Color.blue(c))
            canvas.drawCircle(cx, endY, r, dotPaint)
        }
    }

    private fun drawEvaluationBar(canvas: Canvas, squareSize: Float) {
        val barW = (squareSize * 0.24f).coerceIn(16f, 28f)
        val gap = 7f
        val barLeft = if (boardRect.left - barW - gap >= 4f) {
            boardRect.left - barW - gap
        } else {
            (boardRect.right + gap).coerceAtMost(width - barW - 4f)
        }
        val barTop = boardRect.top.toFloat()
        val barBottom = boardRect.bottom.toFloat()
        val barH = barBottom - barTop
        val radius = barW / 2f

        evalRect.set(barLeft, barTop, barLeft + barW, barBottom)
        canvas.drawRoundRect(evalRect, radius, radius, evalDarkPaint)

        val whiteH = (barH * evalWhiteRatio).coerceIn(barW, barH - barW)
        if (!isFlipped) {
            evalRect.set(barLeft, barBottom - whiteH, barLeft + barW, barBottom)
        } else {
            evalRect.set(barLeft, barTop, barLeft + barW, barTop + whiteH)
        }
        canvas.drawRoundRect(evalRect, radius, radius, evalLightPaint)

        evalRect.set(barLeft, barTop, barLeft + barW, barBottom)
        canvas.drawRoundRect(evalRect, radius, radius, evalBorderPaint)

        val label = analysisResult.stockfish?.tagText ?: return
        evalTextPaint.textSize = (barW * 0.50f).coerceIn(9.5f, 14f)
        val whiteBetter = evalWhiteRatio >= 0.5f
        val textOnBottom = (whiteBetter && !isFlipped) || (!whiteBetter && isFlipped)
        evalTextPaint.color = if (whiteBetter) Color.parseColor("#0F172A") else Color.WHITE
        val textY = if (textOnBottom) barBottom - 8f else barTop + evalTextPaint.textSize + 6f
        canvas.drawText(label, barLeft + barW / 2f, textY, evalTextPaint)
    }

    private fun drawThreatArrow(
        canvas: Canvas,
        move: Move,
        sqW: Float,
        sqH: Float,
        squareSize: Float
    ) {
        val (sx, sy) = squareCenter(move.from.index, sqW, sqH)
        val (ex, ey) = squareCenter(move.to.index, sqW, sqH)
        val angle = atan2((ey - sy).toDouble(), (ex - sx).toDouble())
        val cosA = cos(angle).toFloat()
        val sinA = sin(angle).toFloat()

        val headLen = squareSize * 0.27f
        val headHalfW = squareSize * 0.14f
        val alpha = (arrowOpacity * 175 * arrowAnimProgress).toInt().coerceIn(35, 185)
        val red = Color.argb(alpha, 248, 113, 113)

        threatPaint.color = red
        threatPaint.strokeWidth = squareSize * 0.075f
        canvas.drawLine(
            sx + cosA * squareSize * 0.16f,
            sy + sinA * squareSize * 0.16f,
            ex - cosA * headLen * 0.8f,
            ey - sinA * headLen * 0.8f,
            threatPaint
        )

        drawChevronHead(canvas, ex, ey, cosA, sinA, headLen, headHalfW, red, withShadow = false)
    }

    private fun drawCurvedKnightArrow(
        canvas: Canvas,
        startX: Float,
        startY: Float,
        endX: Float,
        endY: Float,
        dFile: Int,
        color: Int,
        squareSize: Float
    ) {
        // Control point gives an elegant L-bend rounded curve
        val cx = if (dFile == 1) startX else endX
        val cy = if (dFile == 1) endY else startY

        val alphaInt = (arrowOpacity * 212 * arrowAnimProgress).toInt().coerceIn(40, 225)
        val themedColor = Color.argb(alphaInt, Color.red(color), Color.green(color), Color.blue(color))
        val glowColor = Color.argb((alphaInt * 0.16f).toInt(), Color.red(color), Color.green(color), Color.blue(color))
        val shaftWidth = squareSize * 0.125f

        val angle = atan2((endY - cy).toDouble(), (endX - cx).toDouble())
        val cosA = cos(angle).toFloat()
        val sinA = sin(angle).toFloat()
        val headLen = squareSize * 0.34f
        val headHalfW = squareSize * 0.195f

        val endLineX = endX - cosA * (headLen * 0.75f)
        val endLineY = endY - sinA * (headLen * 0.75f)

        arrowPath.reset()
        arrowPath.moveTo(startX, startY)
        arrowPath.quadTo(cx, cy, endLineX, endLineY)

        // Soft shadow
        shadowPaint.strokeWidth = shaftWidth + 6f
        canvas.save()
        canvas.translate(0f, 3f)
        canvas.drawPath(arrowPath, shadowPaint)
        canvas.restore()

        // Outer neon glow
        glowPaint.color = glowColor
        glowPaint.strokeWidth = shaftWidth + 10f
        canvas.drawPath(arrowPath, glowPaint)

        // Main smooth shaft
        shaftPaint.color = themedColor
        shaftPaint.strokeWidth = shaftWidth
        canvas.drawPath(arrowPath, shaftPaint)

        drawChevronHead(canvas, endX, endY, cosA, sinA, headLen, headHalfW, themedColor, withShadow = true)
    }

    private fun drawSleekStraightArrow(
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

        val headLen = squareSize * if (isGrouped) 0.25f else 0.33f
        val headHalfW = squareSize * if (isGrouped) 0.13f else 0.185f
        val shaftWidth = squareSize * if (isGrouped) 0.072f else 0.112f

        val insetStart = squareSize * 0.15f
        val sx = startX + cosA * insetStart
        val sy = startY + sinA * insetStart
        val shaftEndX = endX - cosA * (headLen * 0.72f)
        val shaftEndY = endY - sinA * (headLen * 0.72f)

        val alphaInt = (arrowOpacity * (if (isGrouped) 195 else 218) * arrowAnimProgress).toInt().coerceIn(40, 228)
        val themedColor = Color.argb(alphaInt, Color.red(color), Color.green(color), Color.blue(color))
        val glowColor = Color.argb((alphaInt * 0.14f).toInt(), Color.red(color), Color.green(color), Color.blue(color))

        // Drop shadow
        if (!isGrouped) {
            shadowPaint.strokeWidth = shaftWidth + 4f
            canvas.drawLine(sx, sy + 2.5f, shaftEndX, shaftEndY + 2.5f, shadowPaint)
        }

        // Subtle halo glow
        glowPaint.color = glowColor
        glowPaint.strokeWidth = shaftWidth + 9f
        canvas.drawLine(sx, sy, shaftEndX, shaftEndY, glowPaint)

        // Crisp main shaft
        shaftPaint.color = themedColor
        shaftPaint.strokeWidth = shaftWidth
        canvas.drawLine(sx, sy, shaftEndX, shaftEndY, shaftPaint)

        drawChevronHead(canvas, endX, endY, cosA, sinA, headLen, headHalfW, themedColor, withShadow = !isGrouped)
    }

    private fun drawChevronHead(
        canvas: Canvas,
        endX: Float,
        endY: Float,
        cosA: Float,
        sinA: Float,
        headLen: Float,
        headHalfW: Float,
        color: Int,
        withShadow: Boolean
    ) {
        val bx = endX - cosA * headLen
        val by = endY - sinA * headLen
        val notchX = endX - cosA * (headLen * 0.72f)
        val notchY = endY - sinA * (headLen * 0.72f)

        val leftX = bx - sinA * headHalfW
        val leftY = by + cosA * headHalfW
        val rightX = bx + sinA * headHalfW
        val rightY = by - cosA * headHalfW

        arrowHeadPath.reset()
        arrowHeadPath.moveTo(endX, endY)
        arrowHeadPath.lineTo(leftX, leftY)
        arrowHeadPath.lineTo(notchX, notchY)
        arrowHeadPath.lineTo(rightX, rightY)
        arrowHeadPath.close()

        if (withShadow) {
            canvas.save()
            canvas.translate(0f, 3f)
            canvas.drawPath(arrowHeadPath, headShadowPaint)
            canvas.restore()
        }
        headPaint.color = color
        canvas.drawPath(arrowHeadPath, headPaint)
    }

    private fun drawDestinationBadge(
        canvas: Canvas,
        centerX: Float,
        centerY: Float,
        squareSize: Float,
        recs: List<EngineMoveRecommendation>
    ) {
        val textSizePx = (squareSize * 0.20f).coerceIn(21f, 32f)
        badgeTextPaint.textSize = textSizePx
        badgeTextPaint.typeface = uiTypeface

        val dotRadius = textSizePx * 0.25f
        val itemGap = textSizePx * 0.48f
        val dotTextGap = textSizePx * 0.24f
        val padH = textSizePx * 0.46f
        val padV = textSizePx * 0.26f

        var contentWidth = 0f
        recs.forEachIndexed { idx, rec ->
            contentWidth += dotRadius * 2f + dotTextGap + badgeTextPaint.measureText(rec.tagText)
            if (idx < recs.lastIndex) contentWidth += itemGap
        }

        val pillW = contentWidth + padH * 2f
        val pillH = textSizePx + padV * 2f

        val rawLeft = centerX - pillW / 2f
        val rawTop = centerY - squareSize * 0.46f - pillH / 2f
        val clampedLeft = rawLeft.coerceIn(
            boardRect.left + 4f,
            (boardRect.right - pillW - 4f).coerceAtLeast(boardRect.left + 4f)
        )
        val clampedTop = rawTop.coerceIn(
            boardRect.top + 4f,
            (boardRect.bottom - pillH - 4f).coerceAtLeast(boardRect.top + 4f)
        )

        badgeRect.set(clampedLeft, clampedTop, clampedLeft + pillW, clampedTop + pillH)
        val cornerR = pillH / 2f

        val alphaScale = (arrowOpacity * arrowAnimProgress).coerceIn(0.45f, 1.0f)
        badgeBgPaint.alpha = (228 * alphaScale).toInt()
        badgeBorderPaint.alpha = (135 * alphaScale).toInt()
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

    private fun computeWhiteEvalRatio(cp: Int?, mate: Int?): Float? {
        if (mate != null) return if (mate > 0) 0.96f else 0.04f
        if (cp != null) {
            val sigmoid = 1.0 / (1.0 + exp(-cp / 400.0))
            return sigmoid.toFloat().coerceIn(0.05f, 0.95f)
        }
        return null
    }

    private fun squareCenter(squareIndex: Int, sqW: Float, sqH: Float): Pair<Float, Float> {
        val (row, col) = ChessBoard.squareToVisualRowCol(Square(squareIndex), isFlipped)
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
        val COLOR_MAIA_1: Int = Color.parseColor("#34D399") // Crisp Emerald Green
        val COLOR_MAIA_2: Int = Color.parseColor("#FB923C") // Warm Vibrant Orange
        val COLOR_STOCKFISH: Int = Color.parseColor("#60A5FA") // Sleek Sky Blue
    }
}
