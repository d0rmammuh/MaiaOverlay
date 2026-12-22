package com.maiaoverlay.overlay

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.SystemClock
import android.util.DisplayMetrics
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import com.maiaoverlay.chess.Color as ChessColor
import com.maiaoverlay.data.OverlayPreferences
import com.maiaoverlay.data.SpeedPreset
import com.maiaoverlay.engine.AnalysisResult
import kotlin.math.abs

interface FloatingBubbleCallbacks {
    fun onTogglePause()
    fun onFlipBoard()
    fun onSwitchTurn()
    fun onForceSyncFen()
    fun onAutoDetectBoard()
    fun onSpeedPresetSelected(preset: SpeedPreset)
    fun onEloChanged(elo1: Int, elo2: Int)
    fun onArrowVisibilityChanged(
        showMaia1: Boolean,
        showMaia2: Boolean,
        showStockfish: Boolean,
        showEvalBar: Boolean,
        showThreatArrow: Boolean,
        showHangingPieces: Boolean,
        stealthDotMode: Boolean
    )
    fun onCopyPgn()
    fun onShowReviewSummary()
    fun onRecalibrate()
    fun onResetGame()
    fun onStopOverlay()
}

/**
 * Draggable edge-snapping live HUD pill + fully draggable v3.0 control panel featuring:
 * - Opening book badge & Blunder alert indicator
 * - Speed preset pills (Auto / Bullet / Blitz / Rapid)
 * - Stealth Mini-Dot & Hanging Piece toggles
 * - Game Review & Copy PGN buttons
 */
class FloatingControlBubble(
    private val context: Context,
    private val callbacks: FloatingBubbleCallbacks
) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager

    private var bubbleView: TextView? = null
    private var bubbleParams: WindowManager.LayoutParams? = null
    private var panelView: LinearLayout? = null
    private var panelParams: WindowManager.LayoutParams? = null

    private var savedPanelX: Int = -1
    private var savedPanelY: Int = -1
    private var lastBubbleTapMs: Long = 0L

    private var isBubbleAttached = false
    private var isPanelOpen = false

    private var currentPrefs: OverlayPreferences = OverlayPreferences()
    private var isPaused: Boolean = false
    private var activeTurn: ChessColor = ChessColor.WHITE
    private var lastAnalysis: AnalysisResult = AnalysisResult()
    private var openingName: String? = null
    private var blunderAlertActive: Boolean = false

    private var pauseBtn: Button? = null
    private var flipBtn: Button? = null
    private var turnBtn: Button? = null
    private var openingLabel: TextView? = null
    private var elo1Label: TextView? = null
    private var elo2Label: TextView? = null

    @SuppressLint("ClickableViewAccessibility")
    fun attach(
        prefs: OverlayPreferences,
        paused: Boolean,
        turn: ChessColor,
        analysis: AnalysisResult = AnalysisResult(),
        opening: String? = null
    ) {
        currentPrefs = prefs
        isPaused = paused
        activeTurn = turn
        lastAnalysis = analysis
        openingName = opening
        if (isBubbleAttached) {
            refreshUi()
            return
        }

        val (screenW, _) = getScreenDimensions()
        val bubble = TextView(context).apply {
            text = formatBubbleText()
            setTextColor(Color.WHITE)
            textSize = 12f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(8), dp(12), dp(8))
            background = createBubbleBackground(paused)
            elevation = dp(6).toFloat()
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = screenW - dp(130)
            y = dp(135)
        }

        var startX = 0; var startY = 0
        var downRawX = 0f; var downRawY = 0f
        var moved = false

        bubble.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    startX = params.x; startY = params.y
                    downRawX = event.rawX; downRawY = event.rawY
                    moved = false
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - downRawX).toInt()
                    val dy = (event.rawY - downRawY).toInt()
                    if (abs(dx) > dp(6) || abs(dy) > dp(6)) moved = true
                    params.x = startX + dx
                    params.y = (startY + dy).coerceAtLeast(dp(28))
                    windowManager.updateViewLayout(bubble, params)
                    true
                }

                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        val now = SystemClock.elapsedRealtime()
                        if (now - lastBubbleTapMs < 280L) {
                            lastBubbleTapMs = 0L
                            callbacks.onTogglePause()
                        } else {
                            lastBubbleTapMs = now
                            togglePanel()
                        }
                    } else {
                        snapBubbleToEdge(bubble, params)
                    }
                    true
                }

                else -> false
            }
        }

        windowManager.addView(bubble, params)
        bubbleView = bubble
        bubbleParams = params
        isBubbleAttached = true
    }

    fun updateState(
        prefs: OverlayPreferences,
        paused: Boolean,
        turn: ChessColor,
        analysis: AnalysisResult = lastAnalysis,
        opening: String? = openingName,
        blunderAlert: Boolean = blunderAlertActive
    ) {
        currentPrefs = prefs
        isPaused = paused
        activeTurn = turn
        lastAnalysis = analysis
        openingName = opening
        blunderAlertActive = blunderAlert
        refreshUi()
    }

    fun detach() {
        closePanel()
        if (isBubbleAttached) {
            bubbleView?.let {
                try {
                    windowManager.removeView(it)
                } catch (_: Exception) {
                }
            }
            bubbleView = null
            bubbleParams = null
            isBubbleAttached = false
        }
    }

    private fun togglePanel() {
        if (isPanelOpen) closePanel() else openPanel()
    }

    private fun openPanel() {
        if (isPanelOpen) return
        val (screenW, screenH) = getScreenDimensions()
        val panelW = dp(304)

        val params = WindowManager.LayoutParams(
            panelW,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = if (savedPanelX >= 0) {
                savedPanelX.coerceIn(dp(6), (screenW - panelW - dp(6)).coerceAtLeast(dp(6)))
            } else {
                ((screenW - panelW) / 2).coerceAtLeast(dp(6))
            }
            y = if (savedPanelY >= 0) {
                savedPanelY.coerceIn(dp(28), (screenH - dp(260)).coerceAtLeast(dp(28)))
            } else {
                (screenH / 5).coerceAtLeast(dp(40))
            }
        }

        val panel = buildControlPanel(params)
        windowManager.addView(panel, params)
        panelView = panel
        panelParams = params
        isPanelOpen = true
    }

    fun closePanel() {
        if (!isPanelOpen) return
        panelView?.let {
            try {
                windowManager.removeView(it)
            } catch (_: Exception) {
            }
        }
        panelView = null
        panelParams = null
        pauseBtn = null
        flipBtn = null
        turnBtn = null
        openingLabel = null
        elo1Label = null
        elo2Label = null
        isPanelOpen = false
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun buildControlPanel(params: WindowManager.LayoutParams): LinearLayout {
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(12))
            background = GradientDrawable().apply {
                setColor(Color.argb(242, 15, 23, 42))
                cornerRadius = dp(18).toFloat()
                setStroke(dp(1), Color.argb(150, 100, 116, 139))
            }
        }

        // Draggable Header Bar
        val header = horizontalRow().apply { setPadding(0, dp(2), 0, dp(4)) }
        val title = TextView(context).apply {
            text = "⋮⋮ MaiaOverlay v3.0"
            setTextColor(Color.WHITE)
            textSize = 13.5f
            typeface = Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val closeX = miniButton("✕", Color.parseColor("#334155")) { closePanel() }
        header.addView(title)
        header.addView(closeX)

        var dragStartX = 0; var dragStartY = 0
        var touchDownX = 0f; var touchDownY = 0f
        header.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    dragStartX = params.x; dragStartY = params.y
                    touchDownX = event.rawX; touchDownY = event.rawY
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val (sw, sh) = getScreenDimensions()
                    params.x = (dragStartX + (event.rawX - touchDownX).toInt())
                        .coerceIn(dp(4), (sw - params.width - dp(4)).coerceAtLeast(dp(4)))
                    params.y = (dragStartY + (event.rawY - touchDownY).toInt())
                        .coerceIn(dp(24), (sh - dp(120)).coerceAtLeast(dp(24)))
                    savedPanelX = params.x; savedPanelY = params.y
                    try {
                        windowManager.updateViewLayout(root, params)
                    } catch (_: Exception) {
                    }
                    true
                }

                else -> false
            }
        }
        root.addView(header)

        // Opening Book Badge
        val opLabel = TextView(context).apply {
            text = openingName ?: "Opening: Starting / Unknown"
            setTextColor(Color.parseColor("#38BDF8"))
            textSize = 11f
            setPadding(0, 0, 0, dp(6))
        }
        openingLabel = opLabel
        root.addView(opLabel)

        // Speed Preset Pills: Auto / Bullet / Blitz / Rapid
        val speedRow = horizontalRow()
        SpeedPreset.entries.forEachIndexed { idx, preset ->
            val selected = currentPrefs.speedPreset == preset
            val btn = miniButton(
                preset.shortLabel,
                if (selected) Color.parseColor("#0EA5E9") else Color.parseColor("#1E293B")
            ) {
                callbacks.onSpeedPresetSelected(preset)
                closePanel()
                openPanel()
            }
            speedRow.addView(btn, weightParams())
            if (idx < SpeedPreset.entries.lastIndex) speedRow.addView(hSpacer(dp(4)))
        }
        root.addView(speedRow)
        root.addView(vSpacer(dp(6)))

        // Row 1: Pause/Resume & Auto-Detect
        val row1 = horizontalRow()
        val pBtn = miniButton(if (isPaused) "Resume" else "Pause", Color.parseColor("#0284C7")) {
            callbacks.onTogglePause()
        }
        pauseBtn = pBtn
        val autoBtn = miniButton("Auto-Detect", Color.parseColor("#7C3AED")) {
            closePanel()
            callbacks.onAutoDetectBoard()
        }
        row1.addView(pBtn, weightParams())
        row1.addView(hSpacer(dp(5)))
        row1.addView(autoBtn, weightParams())
        root.addView(row1)
        root.addView(vSpacer(dp(5)))

        // Row 2: Flip, Turn, Sync FEN
        val row2 = horizontalRow()
        val fBtn = miniButton(if (currentPrefs.isBoardFlipped) "Flip: B" else "Flip: W", Color.parseColor("#475569")) {
            callbacks.onFlipBoard()
        }
        flipBtn = fBtn
        val tBtn = miniButton("Turn: ${if (activeTurn == ChessColor.WHITE) "W" else "B"}", Color.parseColor("#475569")) {
            callbacks.onSwitchTurn()
        }
        turnBtn = tBtn
        val syncBtn = miniButton("Sync FEN", Color.parseColor("#6366F1")) {
            callbacks.onForceSyncFen()
        }
        row2.addView(fBtn, weightParams())
        row2.addView(hSpacer(dp(4)))
        row2.addView(tBtn, weightParams())
        row2.addView(hSpacer(dp(4)))
        row2.addView(syncBtn, weightParams())
        root.addView(row2)
        root.addView(vSpacer(dp(6)))

        // Maia ELO Sliders
        val e1Label = TextView(context).apply {
            text = "Maia ELO 1 (Green): ${currentPrefs.maiaElo1}"
            setTextColor(ArrowOverlayView.COLOR_MAIA_1)
            textSize = 11.5f
            typeface = Typeface.DEFAULT_BOLD
        }
        elo1Label = e1Label
        val e1Seek = SeekBar(context).apply {
            max = 40
            progress = ((currentPrefs.maiaElo1 - 600) / 50).coerceIn(0, 40)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                    e1Label.text = "Maia ELO 1 (Green): ${600 + progress * 50}"
                }

                override fun onStartTrackingTouch(sb: SeekBar?) = Unit
                override fun onStopTrackingTouch(sb: SeekBar?) {
                    callbacks.onEloChanged(600 + (sb?.progress ?: 18) * 50, currentPrefs.maiaElo2)
                }
            })
        }
        root.addView(e1Label)
        root.addView(e1Seek)

        val e2Label = TextView(context).apply {
            text = "Maia ELO 2 (Orange): ${currentPrefs.maiaElo2}"
            setTextColor(ArrowOverlayView.COLOR_MAIA_2)
            textSize = 11.5f
            typeface = Typeface.DEFAULT_BOLD
        }
        elo2Label = e2Label
        val e2Seek = SeekBar(context).apply {
            max = 40
            progress = ((currentPrefs.maiaElo2 - 600) / 50).coerceIn(0, 40)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                    e2Label.text = "Maia ELO 2 (Orange): ${600 + progress * 50}"
                }

                override fun onStartTrackingTouch(sb: SeekBar?) = Unit
                override fun onStopTrackingTouch(sb: SeekBar?) {
                    callbacks.onEloChanged(currentPrefs.maiaElo1, 600 + (sb?.progress ?: 30) * 50)
                }
            })
        }
        root.addView(e2Label)
        root.addView(e2Seek)

        // Visibility checkboxes
        val cbMaia1 = styledCheckbox("M1", currentPrefs.showMaia1, ArrowOverlayView.COLOR_MAIA_1)
        val cbMaia2 = styledCheckbox("M2", currentPrefs.showMaia2, ArrowOverlayView.COLOR_MAIA_2)
        val cbSf = styledCheckbox("SF", currentPrefs.showStockfish, ArrowOverlayView.COLOR_STOCKFISH)
        val cbEval = styledCheckbox("Eval", currentPrefs.showEvalBar, Color.parseColor("#E2E8F0"))
        val cbThreat = styledCheckbox("Threat", currentPrefs.showThreatArrow, Color.parseColor("#EF4444"))
        val cbHang = styledCheckbox("Hang", currentPrefs.showHangingPieces, Color.parseColor("#F59E0B"))
        val cbDot = styledCheckbox("Dots", currentPrefs.stealthDotMode, Color.parseColor("#A78BFA"))

        val onToggleChange = { _: View ->
            callbacks.onArrowVisibilityChanged(
                cbMaia1.isChecked,
                cbMaia2.isChecked,
                cbSf.isChecked,
                cbEval.isChecked,
                cbThreat.isChecked,
                cbHang.isChecked,
                cbDot.isChecked
            )
        }
        listOf(cbMaia1, cbMaia2, cbSf, cbEval, cbThreat, cbHang, cbDot).forEach {
            it.setOnClickListener(onToggleChange)
        }

        root.addView(horizontalRow().apply {
            addView(cbMaia1, weightParams())
            addView(cbMaia2, weightParams())
            addView(cbSf, weightParams())
            addView(cbEval, weightParams())
        })
        root.addView(horizontalRow().apply {
            addView(cbThreat, weightParams())
            addView(cbHang, weightParams())
            addView(cbDot, weightParams())
        })
        root.addView(vSpacer(dp(5)))

        // Game Review & Copy PGN row
        val reviewRow = horizontalRow()
        reviewRow.addView(
            miniButton("Review %", Color.parseColor("#0F766E")) { callbacks.onShowReviewSummary() },
            weightParams()
        )
        reviewRow.addView(hSpacer(dp(5)))
        reviewRow.addView(
            miniButton("Copy PGN", Color.parseColor("#4338CA")) { callbacks.onCopyPgn() },
            weightParams()
        )
        root.addView(reviewRow)
        root.addView(vSpacer(dp(5)))

        // Footer: Calibrate, Reset, Stop
        val row3 = horizontalRow()
        row3.addView(miniButton("Calibrate", Color.parseColor("#334155")) {
            closePanel(); callbacks.onRecalibrate()
        }, weightParams())
        row3.addView(hSpacer(dp(5)))
        row3.addView(miniButton("Reset", Color.parseColor("#334155")) {
            callbacks.onResetGame()
        }, weightParams())
        row3.addView(hSpacer(dp(5)))
        row3.addView(miniButton("Stop", Color.parseColor("#DC2626")) {
            closePanel(); callbacks.onStopOverlay()
        }, weightParams())
        root.addView(row3)

        return root
    }

    private fun refreshUi() {
        bubbleView?.post {
            bubbleView?.text = formatBubbleText()
            bubbleView?.background = createBubbleBackground(isPaused)
            pauseBtn?.text = if (isPaused) "Resume" else "Pause"
            flipBtn?.text = if (currentPrefs.isBoardFlipped) "Flip: B" else "Flip: W"
            turnBtn?.text = "Turn: ${if (activeTurn == ChessColor.WHITE) "W" else "B"}"
            openingLabel?.text = openingName ?: "Opening: Starting / Unknown"
            elo1Label?.text = "Maia ELO 1 (Green): ${currentPrefs.maiaElo1}"
            elo2Label?.text = "Maia ELO 2 (Orange): ${currentPrefs.maiaElo2}"
        }
    }

    private fun formatBubbleText(): String {
        if (isPaused) return "⏸ PAUSED"
        if (blunderAlertActive) return "⚠ BLUNDER!"
        val modeIcon = if (lastAnalysis.usedCloud) "☁" else "⚡"
        val turnChar = if (activeTurn == ChessColor.WHITE) "W" else "B"
        val evalTag = lastAnalysis.stockfish?.tagText ?: lastAnalysis.maia1?.tagText
        return if (evalTag != null) "$modeIcon $turnChar • $evalTag" else "$modeIcon ♞ $turnChar"
    }

    private fun createBubbleBackground(paused: Boolean): GradientDrawable {
        val stroke = when {
            paused -> Color.parseColor("#94A3B8")
            blunderAlertActive -> Color.parseColor("#EF4444")
            lastAnalysis.usedCloud -> Color.parseColor("#38BDF8")
            else -> ArrowOverlayView.COLOR_MAIA_1
        }
        return GradientDrawable().apply {
            setColor(if (paused) Color.argb(225, 71, 85, 105) else Color.argb(232, 15, 23, 42))
            cornerRadius = dp(24).toFloat()
            setStroke(dp(2), stroke)
        }
    }

    private fun snapBubbleToEdge(view: View, params: WindowManager.LayoutParams) {
        val (screenW, _) = getScreenDimensions()
        val targetX = if (params.x + view.width / 2 < screenW / 2) dp(8)
        else (screenW - view.width - dp(8)).coerceAtLeast(dp(8))
        ValueAnimator.ofInt(params.x, targetX).apply {
            duration = 180L
            interpolator = DecelerateInterpolator()
            addUpdateListener { anim ->
                if (!isBubbleAttached) return@addUpdateListener
                params.x = anim.animatedValue as Int
                try {
                    windowManager.updateViewLayout(view, params)
                } catch (_: Exception) {
                }
            }
            start()
        }
    }

    private fun styledCheckbox(label: String, checked: Boolean, textColor: Int): CheckBox =
        CheckBox(context).apply {
            text = label
            isChecked = checked
            setTextColor(textColor)
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
        }

    private fun miniButton(label: String, bgColor: Int, onClick: () -> Unit): Button =
        Button(context).apply {
            text = label
            setTextColor(Color.WHITE)
            textSize = 11f
            isAllCaps = false
            setPadding(dp(6), dp(6), dp(6), dp(6))
            minHeight = 0; minimumHeight = 0
            background = GradientDrawable().apply {
                setColor(bgColor)
                cornerRadius = dp(10).toFloat()
            }
            setOnClickListener { onClick() }
        }

    private fun horizontalRow(): LinearLayout = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }

    private fun weightParams(): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)

    private fun vSpacer(heightPx: Int): View = View(context).apply {
        layoutParams = LinearLayout.LayoutParams(1, heightPx)
    }

    private fun hSpacer(widthPx: Int): View = View(context).apply {
        layoutParams = LinearLayout.LayoutParams(widthPx, 1)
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
}
