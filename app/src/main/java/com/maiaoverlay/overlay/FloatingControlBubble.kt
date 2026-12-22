package com.maiaoverlay.overlay

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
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
import kotlin.math.abs

interface FloatingBubbleCallbacks {
    fun onTogglePause()
    fun onFlipBoard()
    fun onSwitchTurn()
    fun onForceSyncFen()
    fun onEloChanged(elo1: Int, elo2: Int)
    fun onArrowVisibilityChanged(showMaia1: Boolean, showMaia2: Boolean, showStockfish: Boolean)
    fun onRecalibrate()
    fun onResetGame()
    fun onStopOverlay()
}

/**
 * Draggable edge-snapping floating pill that expands into a compact translucent
 * control panel for instant in-game adjustments without leaving the chess app.
 */
class FloatingControlBubble(
    private val context: Context,
    private val callbacks: FloatingBubbleCallbacks
) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager

    private var bubbleView: TextView? = null
    private var bubbleParams: WindowManager.LayoutParams? = null
    private var panelView: LinearLayout? = null

    private var isBubbleAttached = false
    private var isPanelOpen = false

    private var currentPrefs: OverlayPreferences = OverlayPreferences()
    private var isPaused: Boolean = false
    private var activeTurn: ChessColor = ChessColor.WHITE

    // Live panel UI references
    private var pauseBtn: Button? = null
    private var flipBtn: Button? = null
    private var turnBtn: Button? = null
    private var elo1Label: TextView? = null
    private var elo2Label: TextView? = null

    @SuppressLint("ClickableViewAccessibility")
    fun attach(prefs: OverlayPreferences, paused: Boolean, turn: ChessColor) {
        currentPrefs = prefs
        isPaused = paused
        activeTurn = turn
        if (isBubbleAttached) {
            refreshUi()
            return
        }

        val (screenW, _) = getScreenDimensions()
        val bubble = TextView(context).apply {
            text = formatBubbleText()
            setTextColor(Color.WHITE)
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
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
            x = screenW - dp(84)
            y = dp(180)
        }

        var startX = 0
        var startY = 0
        var downRawX = 0f
        var downRawY = 0f
        var moved = false

        bubble.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    startX = params.x
                    startY = params.y
                    downRawX = event.rawX
                    downRawY = event.rawY
                    moved = false
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - downRawX).toInt()
                    val dy = (event.rawY - downRawY).toInt()
                    if (abs(dx) > dp(6) || abs(dy) > dp(6)) moved = true
                    params.x = startX + dx
                    params.y = (startY + dy).coerceAtLeast(dp(36))
                    windowManager.updateViewLayout(bubble, params)
                    true
                }

                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        togglePanel()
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

    fun updateState(prefs: OverlayPreferences, paused: Boolean, turn: ChessColor) {
        currentPrefs = prefs
        isPaused = paused
        activeTurn = turn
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
        val panel = buildControlPanel()
        val params = WindowManager.LayoutParams(
            dp(276),
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
        }
        windowManager.addView(panel, params)
        panelView = panel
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
        pauseBtn = null
        flipBtn = null
        turnBtn = null
        elo1Label = null
        elo2Label = null
        isPanelOpen = false
    }

    private fun buildControlPanel(): LinearLayout {
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = GradientDrawable().apply {
                setColor(Color.argb(238, 15, 23, 42))
                cornerRadius = dp(18).toFloat()
                setStroke(dp(1), Color.argb(140, 100, 116, 139))
            }
        }

        // Header row
        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val title = TextView(context).apply {
            text = "MaiaOverlay Controls"
            setTextColor(Color.WHITE)
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val closeX = miniButton("✕", Color.parseColor("#334155")) { closePanel() }
        header.addView(title)
        header.addView(closeX)
        root.addView(header)
        root.addView(vSpacer(dp(8)))

        // Row 1: Pause/Resume & Flip Board
        val row1 = horizontalRow()
        val pBtn = miniButton(if (isPaused) "Resume" else "Pause", Color.parseColor("#0EA5E9")) {
            callbacks.onTogglePause()
        }
        pauseBtn = pBtn
        val fBtn = miniButton(if (currentPrefs.isBoardFlipped) "Flip: Black" else "Flip: White", Color.parseColor("#475569")) {
            callbacks.onFlipBoard()
        }
        flipBtn = fBtn
        row1.addView(pBtn, weightParams())
        row1.addView(hSpacer(dp(6)))
        row1.addView(fBtn, weightParams())
        root.addView(row1)
        root.addView(vSpacer(dp(6)))

        // Row 2: Switch Turn & Force Sync FEN
        val row2 = horizontalRow()
        val tBtn = miniButton("Turn: ${if (activeTurn == ChessColor.WHITE) "White" else "Black"}", Color.parseColor("#475569")) {
            callbacks.onSwitchTurn()
        }
        turnBtn = tBtn
        val syncBtn = miniButton("Force Sync FEN", Color.parseColor("#6366F1")) {
            callbacks.onForceSyncFen()
        }
        row2.addView(tBtn, weightParams())
        row2.addView(hSpacer(dp(6)))
        row2.addView(syncBtn, weightParams())
        root.addView(row2)
        root.addView(vSpacer(dp(10)))

        // Maia ELO 1 slider (600..2600, step 50)
        val e1Label = TextView(context).apply {
            text = "Maia ELO 1 (Green): ${currentPrefs.maiaElo1}"
            setTextColor(ArrowOverlayView.COLOR_MAIA_1)
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
        }
        elo1Label = e1Label
        val e1Seek = SeekBar(context).apply {
            max = 40 // 600 + 40*50 = 2600
            progress = ((currentPrefs.maiaElo1 - 600) / 50).coerceIn(0, 40)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                    val elo = 600 + progress * 50
                    e1Label.text = "Maia ELO 1 (Green): $elo"
                }

                override fun onStartTrackingTouch(sb: SeekBar?) = Unit
                override fun onStopTrackingTouch(sb: SeekBar?) {
                    val elo1 = 600 + (sb?.progress ?: 18) * 50
                    callbacks.onEloChanged(elo1, currentPrefs.maiaElo2)
                }
            })
        }
        root.addView(e1Label)
        root.addView(e1Seek)

        // Maia ELO 2 slider (600..2600, step 50)
        val e2Label = TextView(context).apply {
            text = "Maia ELO 2 (Orange): ${currentPrefs.maiaElo2}"
            setTextColor(ArrowOverlayView.COLOR_MAIA_2)
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
        }
        elo2Label = e2Label
        val e2Seek = SeekBar(context).apply {
            max = 40
            progress = ((currentPrefs.maiaElo2 - 600) / 50).coerceIn(0, 40)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                    val elo = 600 + progress * 50
                    e2Label.text = "Maia ELO 2 (Orange): $elo"
                }

                override fun onStartTrackingTouch(sb: SeekBar?) = Unit
                override fun onStopTrackingTouch(sb: SeekBar?) {
                    val elo2 = 600 + (sb?.progress ?: 30) * 50
                    callbacks.onEloChanged(currentPrefs.maiaElo1, elo2)
                }
            })
        }
        root.addView(e2Label)
        root.addView(e2Seek)
        root.addView(vSpacer(dp(6)))

        // Arrow visibility toggles
        val toggleRow = horizontalRow()
        val cbMaia1 = styledCheckbox("M1", currentPrefs.showMaia1, ArrowOverlayView.COLOR_MAIA_1)
        val cbMaia2 = styledCheckbox("M2", currentPrefs.showMaia2, ArrowOverlayView.COLOR_MAIA_2)
        val cbSf = styledCheckbox("SF", currentPrefs.showStockfish, ArrowOverlayView.COLOR_STOCKFISH)

        val onToggleChange = { _: View ->
            callbacks.onArrowVisibilityChanged(cbMaia1.isChecked, cbMaia2.isChecked, cbSf.isChecked)
        }
        cbMaia1.setOnClickListener(onToggleChange)
        cbMaia2.setOnClickListener(onToggleChange)
        cbSf.setOnClickListener(onToggleChange)

        toggleRow.addView(cbMaia1, weightParams())
        toggleRow.addView(cbMaia2, weightParams())
        toggleRow.addView(cbSf, weightParams())
        root.addView(toggleRow)
        root.addView(vSpacer(dp(8)))

        // Row 3: Recalibrate, Reset, Stop
        val row3 = horizontalRow()
        val calBtn = miniButton("Calibrate", Color.parseColor("#334155")) {
            closePanel()
            callbacks.onRecalibrate()
        }
        val resetBtn = miniButton("Reset", Color.parseColor("#334155")) {
            callbacks.onResetGame()
        }
        val stopBtn = miniButton("Stop", Color.parseColor("#DC2626")) {
            closePanel()
            callbacks.onStopOverlay()
        }
        row3.addView(calBtn, weightParams())
        row3.addView(hSpacer(dp(6)))
        row3.addView(resetBtn, weightParams())
        row3.addView(hSpacer(dp(6)))
        row3.addView(stopBtn, weightParams())
        root.addView(row3)

        return root
    }

    private fun refreshUi() {
        bubbleView?.post {
            bubbleView?.text = formatBubbleText()
            bubbleView?.background = createBubbleBackground(isPaused)
            pauseBtn?.text = if (isPaused) "Resume" else "Pause"
            flipBtn?.text = if (currentPrefs.isBoardFlipped) "Flip: Black" else "Flip: White"
            turnBtn?.text = "Turn: ${if (activeTurn == ChessColor.WHITE) "White" else "Black"}"
            elo1Label?.text = "Maia ELO 1 (Green): ${currentPrefs.maiaElo1}"
            elo2Label?.text = "Maia ELO 2 (Orange): ${currentPrefs.maiaElo2}"
        }
    }

    private fun formatBubbleText(): String {
        val statusDot = if (isPaused) "⏸" else "♞"
        val turnChar = if (activeTurn == ChessColor.WHITE) "W" else "B"
        return "$statusDot $turnChar"
    }

    private fun createBubbleBackground(paused: Boolean): GradientDrawable {
        return GradientDrawable().apply {
            setColor(if (paused) Color.argb(225, 71, 85, 105) else Color.argb(230, 15, 23, 42))
            cornerRadius = dp(24).toFloat()
            setStroke(
                dp(2),
                if (paused) Color.parseColor("#94A3B8") else ArrowOverlayView.COLOR_MAIA_1
            )
        }
    }

    private fun snapBubbleToEdge(view: View, params: WindowManager.LayoutParams) {
        val (screenW, _) = getScreenDimensions()
        val targetX = if (params.x + view.width / 2 < screenW / 2) {
            dp(8)
        } else {
            (screenW - view.width - dp(8)).coerceAtLeast(dp(8))
        }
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

    private fun styledCheckbox(label: String, checked: Boolean, textColor: Int): CheckBox {
        return CheckBox(context).apply {
            text = label
            isChecked = checked
            setTextColor(textColor)
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
        }
    }

    private fun miniButton(label: String, bgColor: Int, onClick: () -> Unit): Button {
        return Button(context).apply {
            text = label
            setTextColor(Color.WHITE)
            textSize = 11.5f
            isAllCaps = false
            setPadding(dp(8), dp(6), dp(8), dp(6))
            minHeight = 0
            minimumHeight = 0
            background = GradientDrawable().apply {
                setColor(bgColor)
                cornerRadius = dp(10).toFloat()
            }
            setOnClickListener { onClick() }
        }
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

    private fun dp(value: Int): Int =
        (value * context.resources.displayMetrics.density).toInt()
}
