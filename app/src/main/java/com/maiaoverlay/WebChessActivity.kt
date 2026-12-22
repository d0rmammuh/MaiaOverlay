package com.maiaoverlay

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import com.maiaoverlay.assets.ModelManager
import com.maiaoverlay.chess.ChessBoard
import com.maiaoverlay.chess.GameReviewTracker
import com.maiaoverlay.chess.Move
import com.maiaoverlay.chess.MoveGenerator
import com.maiaoverlay.chess.OpeningBook
import com.maiaoverlay.chess.PieceType
import com.maiaoverlay.chess.Square
import com.maiaoverlay.chess.TacticalScanner
import com.maiaoverlay.data.OverlayPreferences
import com.maiaoverlay.data.PreferencesRepository
import com.maiaoverlay.data.SpeedPreset
import com.maiaoverlay.engine.AnalysisResult
import com.maiaoverlay.engine.EngineCoordinator
import com.maiaoverlay.engine.EngineMoveRecommendation
import com.maiaoverlay.engine.EngineSource
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class MoveBadgeTier(
    val symbol: String,
    val label: String,
    val colorHex: String
) {
    BRILLIANT("!!", "Brilliant", "#26C2A3"),
    GREAT("!", "Great", "#38BDF8"),
    BOOK("B", "Book", "#A88865"),
    BEST("★", "Best", "#81B64C"),
    GOOD("✓", "Good", "#96BC4B"),
    INACCURACY("?!", "Inaccuracy", "#F7C631"),
    MISTAKE("?", "Mistake", "#E6912C"),
    BLUNDER("??", "Blunder", "#CA3431")
}

private data class LiveMoveBadge(
    val targetSquare: Square,
    val tier: MoveBadgeTier,
    val deltaPawns: Float?
)

/**
 * MaiaOverlay v13.0 — WebView Pro Edition.
 *
 * Features:
 * - Chess.com / Lichess style animated Evaluation Bar with live Points, Win %, & Options meter.
 * - Colorful Chess.com-style Live Move Classification Badges (!!, !, B, ★, ✓, ?!, ?, ??) on board.
 * - Top-3 Multi-PV arrows (Main + 2 Alternatives), Threat Arrow, & Hanging Piece Rings.
 * - Live ECO Opening Name, Accuracy %, Speed Profiles (Auto/Bullet/Blitz/Rapid), Copy PGN & Review.
 * - Draggable Floating Customization Overlay, Instant Maia ELO 1/2 & SF Depth sliders, 1-tap Fullscreen.
 */
class WebChessActivity : ComponentActivity() {

    private lateinit var prefsRepo: PreferencesRepository
    private lateinit var modelManager: ModelManager
    private lateinit var engineCoordinator: EngineCoordinator
    private val gameReview = GameReviewTracker()

    private lateinit var topBar: LinearLayout
    private lateinit var webContainer: FrameLayout
    private lateinit var webView: WebView
    private lateinit var arrowCanvas: WebBoardArrowView
    private lateinit var statusText: TextView
    private lateinit var evalMeterPill: TextView
    private lateinit var moveBadgePill: TextView
    private lateinit var toggleArrowsBtn: Button

    // Floating overlay panel references
    private lateinit var fabOverlay: TextView
    private lateinit var overlayPanel: LinearLayout
    private lateinit var panelStatusText: TextView
    private lateinit var panelOpeningText: TextView
    private lateinit var elo1Label: TextView
    private lateinit var elo2Label: TextView
    private lateinit var sfDepthLabel: TextView
    private lateinit var opacityLabel: TextView
    private lateinit var elo1Seek: SeekBar
    private lateinit var elo2Seek: SeekBar
    private lateinit var sfDepthSeek: SeekBar
    private lateinit var opacitySeek: SeekBar
    private lateinit var turnOverrideBtn: Button
    private lateinit var myTurnBtn: Button
    private lateinit var flipBtn: Button
    private lateinit var speedBtnAuto: TextView
    private lateinit var speedBtnBullet: TextView
    private lateinit var speedBtnBlitz: TextView
    private lateinit var speedBtnRapid: TextView
    private lateinit var chipM1: TextView
    private lateinit var chipM2: TextView
    private lateinit var chipSF: TextView
    private lateinit var chipMultiPv: TextView
    private lateinit var chipBadge: TextView
    private lateinit var chipThreat: TextView
    private lateinit var chipHang: TextView
    private lateinit var chipEval: TextView
    private lateinit var chipBar: TextView
    private lateinit var chipDots: TextView

    @Volatile
    private var currentPrefs: OverlayPreferences = OverlayPreferences()
    private var arrowsEnabled: Boolean = true
    private var myTurnOnly: Boolean = false
    private var showMultiPv: Boolean = true
    private var showMoveBadges: Boolean = true
    private var isFullscreenBarHidden: Boolean = false
    private var manualTurnOverride: com.maiaoverlay.chess.Color? = null

    private var lastBoard: ChessBoard? = null
    private var lastAnalysis: AnalysisResult = AnalysisResult()
    private var lastFen: String = ""
    private var lastSite: String = "Web"
    private var lastTurnSource: String = ""
    private var lastFlipped: Boolean = false
    private var lastPlayerIsWhite: Boolean = true
    private var lastOpeningName: String? = null
    private var lastMoveToSquare: Square? = null
    private var lastMovedByColor: com.maiaoverlay.chess.Color = com.maiaoverlay.chess.Color.WHITE
    private var lastMoveWasSacrifice: Boolean = false
    private var lastMoveWasBook: Boolean = false
    private var pendingBadgeEval: Boolean = false
    private var prevEvalWhiteCp: Int? = null
    private var activeMoveBadge: LiveMoveBadge? = null
    private var hangingSquares: Set<Int> = emptySet()

    private val historyBuffer = ArrayDeque<ChessBoard>()

    @SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        prefsRepo = PreferencesRepository(applicationContext)
        modelManager = ModelManager(applicationContext)
        engineCoordinator = EngineCoordinator(applicationContext, modelManager, lifecycleScope)

        val startUrl = intent.getStringExtra(EXTRA_START_URL) ?: URL_CHESS_COM

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0B1120"))
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        // Compact Top HUD Bar
        topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.parseColor("#0F172A"))
            setPadding(dp(8), dp(5), dp(8), dp(5))
        }

        val backBtn = makePillButton("←", "#334155") { finish() }
        val chessComBtn = makePillButton("Chess", "#15803D") { resetStateAndLoad(URL_CHESS_COM) }
        val lichessBtn = makePillButton("Lichess", "#1D4ED8") { resetStateAndLoad(URL_LICHESS) }

        evalMeterPill = TextView(this).apply {
            text = "0.0 • 50%"
            setTextColor(Color.WHITE)
            textSize = 11.5f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setPadding(dp(8), dp(4), dp(8), dp(4))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#1E293B"))
                cornerRadius = dp(10).toFloat()
                setStroke(dp(1), Color.parseColor("#38BDF8"))
            }
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(dp(4), 0, dp(4), 0) }
            setOnClickListener { toggleOverlayPanel() }
        }

        moveBadgePill = TextView(this).apply {
            text = ""
            setTextColor(Color.WHITE)
            textSize = 11f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setPadding(dp(7), dp(3), dp(7), dp(3))
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(dp(2), 0, dp(4), 0) }
        }

        statusText = TextView(this).apply {
            text = "Pro v13.0"
            setTextColor(Color.parseColor("#CBD5E1"))
            textSize = 11f
            maxLines = 1
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }

        toggleArrowsBtn = makePillButton("ON", "#059669") {
            arrowsEnabled = !arrowsEnabled
            toggleArrowsBtn.text = if (arrowsEnabled) "ON" else "OFF"
            toggleArrowsBtn.background = roundedBg(if (arrowsEnabled) "#059669" else "#475569", 10f)
            updateArrowCanvasVisibility()
        }

        val fullBtn = makePillButton("⛶", "#334155") { toggleFullscreenBar() }
        val tuneBtn = makePillButton("⚙", "#6D28D9") { toggleOverlayPanel() }

        topBar.addView(backBtn)
        topBar.addView(chessComBtn)
        topBar.addView(lichessBtn)
        topBar.addView(evalMeterPill)
        topBar.addView(moveBadgePill)
        topBar.addView(statusText)
        topBar.addView(toggleArrowsBtn)
        topBar.addView(fullBtn)
        topBar.addView(tuneBtn)
        root.addView(
            topBar,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )

        // Main WebView + Transparent Arrow Canvas + Floating Overlay Controls
        webContainer = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        }

        webView = WebView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                databaseEnabled = true
                useWideViewPort = true
                loadWithOverviewMode = true
                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                mediaPlaybackRequiresUserGesture = false
            }
            CookieManager.getInstance().setAcceptCookie(true)
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
            addJavascriptInterface(MaiaJsBridge(), "MaiaBridge")
            webChromeClient = WebChromeClient()
            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    injectDomObserverJs()
                }
            }
        }

        arrowCanvas = WebBoardArrowView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            isClickable = false
            isFocusable = false
        }

        overlayPanel = buildFloatingPanel()
        overlayPanel.visibility = View.GONE

        fabOverlay = buildDraggableFab()

        webContainer.addView(webView)
        webContainer.addView(arrowCanvas)
        webContainer.addView(overlayPanel)
        webContainer.addView(fabOverlay)
        root.addView(webContainer)
        setContentView(root)

        lifecycleScope.launch {
            currentPrefs = prefsRepo.preferencesFlow.first()
            syncPanelFromPrefs()
            modelManager.refreshStatus()
            engineCoordinator.initializeEngines()
        }

        lifecycleScope.launch {
            engineCoordinator.analysisResult.collect { res ->
                lastAnalysis = res
                handleIncomingEvaluation(res)
                pushCanvasState()
                updateMeterPill(res)
            }
        }

        webView.loadUrl(startUrl)
    }

    private fun handleIncomingEvaluation(res: AnalysisResult) {
        if (res.isAnalyzing) return
        val newCp = when {
            res.evalWhiteMate != null -> if (res.evalWhiteMate!! > 0) 1500 else -1500
            res.evalWhiteCp != null -> res.evalWhiteCp!!
            else -> return
        }

        if (pendingBadgeEval && lastMoveToSquare != null) {
            pendingBadgeEval = false
            val prev = prevEvalWhiteCp
            prevEvalWhiteCp = newCp

            val isBlunderByTracker = gameReview.recordEvalAfterMove(newCp, lastMovedByColor)
            val lossCp = if (prev != null) {
                if (lastMovedByColor == com.maiaoverlay.chess.Color.WHITE) (prev - newCp) else (newCp - prev)
            } else {
                0
            }
            val gainCp = -lossCp

            val tier = when {
                lastMoveWasBook -> MoveBadgeTier.BOOK
                lastMoveWasSacrifice && lossCp <= 20 && gainCp >= -10 -> MoveBadgeTier.BRILLIANT
                gainCp >= 160 && lossCp <= 0 -> MoveBadgeTier.GREAT
                lossCp <= 15 -> MoveBadgeTier.BEST
                lossCp <= 55 -> MoveBadgeTier.GOOD
                lossCp <= 120 -> MoveBadgeTier.INACCURACY
                lossCp <= 220 -> MoveBadgeTier.MISTAKE
                else -> MoveBadgeTier.BLUNDER
            }

            activeMoveBadge = LiveMoveBadge(
                targetSquare = lastMoveToSquare!!,
                tier = tier,
                deltaPawns = if (prev != null) (-lossCp / 100f) else null
            )

            if ((tier == MoveBadgeTier.BLUNDER || isBlunderByTracker) && currentPrefs.blunderVibrationEnabled) {
                triggerBlunderHaptic()
            }

            updateMoveBadgePill(activeMoveBadge)
        } else if (prevEvalWhiteCp == null) {
            prevEvalWhiteCp = newCp
        }
    }

    private fun updateMoveBadgePill(badge: LiveMoveBadge?) {
        if (badge == null || !showMoveBadges) {
            moveBadgePill.visibility = View.GONE
            return
        }
        val deltaStr = badge.deltaPawns?.let {
            if (it >= 0f) String.format(" +%.1f", it) else String.format(" %.1f", it)
        } ?: ""
        moveBadgePill.text = "${badge.tier.symbol} ${badge.tier.label}$deltaStr"
        moveBadgePill.background = roundedBg(badge.tier.colorHex, 10f)
        moveBadgePill.visibility = View.VISIBLE
    }

    private fun updateMeterPill(res: AnalysisResult) {
        val scoreStr = formatEvalText(res)
        val winPct = computeWhiteWinPct(res.evalWhiteCp, res.evalWhiteMate)
        val summary = gameReview.summary()
        val accPart = if (summary.moveCount >= 2) " • Acc ${summary.estimatedAccuracyPct}%" else ""
        evalMeterPill.text = "$scoreStr • W $winPct%$accPart"
        fabOverlay.text = if (isFullscreenBarHidden) "⋮⋮ $scoreStr" else "⋮⋮ Maia"
    }

    private fun pushCanvasState() {
        arrowCanvas.updateVisualState(
            res = lastAnalysis,
            p = currentPrefs,
            multiPv = showMultiPv,
            moveBadge = if (showMoveBadges) activeMoveBadge else null,
            hanging = hangingSquares,
            speedLabel = currentPrefs.speedPreset.shortLabel
        )
    }

    private fun resetStateAndLoad(url: String) {
        lastFen = ""
        lastBoard = null
        manualTurnOverride = null
        lastOpeningName = null
        lastMoveToSquare = null
        activeMoveBadge = null
        prevEvalWhiteCp = null
        pendingBadgeEval = false
        hangingSquares = emptySet()
        historyBuffer.clear()
        gameReview.reset()
        moveBadgePill.visibility = View.GONE
        webView.loadUrl(url)
    }

    private fun toggleFullscreenBar() {
        isFullscreenBarHidden = !isFullscreenBarHidden
        topBar.visibility = if (isFullscreenBarHidden) View.GONE else View.VISIBLE
        fabOverlay.text = if (isFullscreenBarHidden) "⋮⋮ ${formatEvalText(lastAnalysis)}" else "⋮⋮ Maia"
    }

    private fun toggleOverlayPanel() {
        overlayPanel.visibility = if (overlayPanel.visibility == View.VISIBLE) View.GONE else View.VISIBLE
        if (overlayPanel.visibility == View.VISIBLE) {
            syncPanelFromPrefs()
        }
    }

    private fun buildDraggableFab(): TextView {
        val fab = TextView(this).apply {
            text = "⋮⋮ Maia"
            setTextColor(Color.WHITE)
            textSize = 12f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(8), dp(12), dp(8))
            elevation = dp(8).toFloat()
            background = GradientDrawable().apply {
                setColor(Color.argb(232, 15, 23, 42))
                cornerRadius = dp(20).toFloat()
                setStroke(dp(1), Color.parseColor("#38BDF8"))
            }
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                gravity = Gravity.BOTTOM or Gravity.END
                setMargins(dp(14), dp(14), dp(14), dp(18))
            }
        }

        var downX = 0f
        var downY = 0f
        var startRawX = 0f
        var startRawY = 0f
        var moved = false

        fab.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = v.x
                    downY = v.y
                    startRawX = event.rawX
                    startRawY = event.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - startRawX
                    val dy = event.rawY - startRawY
                    if (abs(dx) > dp(6) || abs(dy) > dp(6)) moved = true
                    if (moved) {
                        val maxX = (webContainer.width - v.width).coerceAtLeast(0).toFloat()
                        val maxY = (webContainer.height - v.height).coerceAtLeast(0).toFloat()
                        v.x = (downX + dx).coerceIn(0f, maxX)
                        v.y = (downY + dy).coerceIn(0f, maxY)
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) toggleOverlayPanel()
                    true
                }
                else -> false
            }
        }
        return fab
    }

    private fun buildFloatingPanel(): LinearLayout {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(10))
            elevation = dp(12).toFloat()
            background = GradientDrawable().apply {
                setColor(Color.argb(242, 15, 23, 42))
                cornerRadius = dp(16).toFloat()
                setStroke(dp(1), Color.parseColor("#334155"))
            }
            layoutParams = FrameLayout.LayoutParams(dp(286), ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.TOP or Gravity.END
                setMargins(dp(10), dp(10), dp(10), dp(10))
            }
            isClickable = true
        }

        // Header
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val titleCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        val title = TextView(this).apply {
            text = "MaiaOverlay v13.0 Pro"
            setTextColor(Color.WHITE)
            textSize = 13.5f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
        }
        panelStatusText = TextView(this).apply {
            text = "Web Direct-FEN Ready"
            setTextColor(Color.parseColor("#38BDF8"))
            textSize = 10.5f
        }
        titleCol.addView(title)
        titleCol.addView(panelStatusText)

        val fullToggle = TextView(this).apply {
            text = "⛶"
            setTextColor(Color.parseColor("#CBD5E1"))
            textSize = 13f
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(4), dp(8), dp(4))
            background = roundedBg("#1E293B", 10f)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { rightMargin = dp(5) }
            setOnClickListener { toggleFullscreenBar() }
        }

        val closeBtn = TextView(this).apply {
            text = "✕"
            setTextColor(Color.parseColor("#CBD5E1"))
            textSize = 13f
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(4), dp(8), dp(4))
            background = roundedBg("#1E293B", 10f)
            setOnClickListener { overlayPanel.visibility = View.GONE }
        }
        header.addView(titleCol)
        header.addView(fullToggle)
        header.addView(closeBtn)
        card.addView(header)

        // Opening & Live Accuracy Pill
        panelOpeningText = TextView(this).apply {
            text = "Opening: Starting Position"
            setTextColor(Color.parseColor("#7DD3FC"))
            textSize = 10.5f
            setPadding(dp(8), dp(4), dp(8), dp(4))
            background = GradientDrawable().apply {
                setColor(Color.argb(60, 14, 165, 233))
                cornerRadius = dp(8).toFloat()
            }
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(6) }
        }
        card.addView(panelOpeningText)

        val scroll = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(8) }
        }
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        // Speed Profile Row: Auto / Bullet / Blitz / Rapid
        val speedRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(7) }
        }
        speedBtnAuto = makeToggleChip("Auto") { selectSpeedPreset(SpeedPreset.AUTO) }
        speedBtnBullet = makeToggleChip("Bullet") { selectSpeedPreset(SpeedPreset.BULLET) }
        speedBtnBlitz = makeToggleChip("Blitz") { selectSpeedPreset(SpeedPreset.BLITZ) }
        speedBtnRapid = makeToggleChip("Rapid") { selectSpeedPreset(SpeedPreset.RAPID) }
        speedRow.addView(speedBtnAuto, weight1())
        speedRow.addView(speedBtnBullet, weight1())
        speedRow.addView(speedBtnBlitz, weight1())
        speedRow.addView(speedBtnRapid, weight1())
        body.addView(speedRow)

        // Action Buttons Row (Turn / My Turn / Flip / Sync)
        val actionsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(7) }
        }

        turnOverrideBtn = makeCompactActionBtn("Turn: Auto", "#1E293B") {
            val currentSide = lastBoard?.sideToMove ?: com.maiaoverlay.chess.Color.WHITE
            val next = if (manualTurnOverride == null) {
                if (currentSide == com.maiaoverlay.chess.Color.WHITE) com.maiaoverlay.chess.Color.BLACK else com.maiaoverlay.chess.Color.WHITE
            } else {
                null
            }
            manualTurnOverride = next
            applyEffectiveTurnAndReanalyze()
            syncPanelFromPrefs()
        }

        myTurnBtn = makeCompactActionBtn("My Turn: OFF", "#1E293B") {
            myTurnOnly = !myTurnOnly
            updateArrowCanvasVisibility()
            syncPanelFromPrefs()
        }

        flipBtn = makeCompactActionBtn("Flip: W", "#1E293B") {
            lastFlipped = !lastFlipped
            lastPlayerIsWhite = !lastFlipped
            arrowCanvas.updateFlip(lastFlipped)
            updateArrowCanvasVisibility()
            syncPanelFromPrefs()
        }

        val syncBtn = makeCompactActionBtn("Sync", "#2563EB") {
            lastFen = ""
            manualTurnOverride = null
            injectDomObserverJs()
            webView.evaluateJavascript("if (window.__maiaForceTick) window.__maiaForceTick();", null)
        }

        actionsRow.addView(turnOverrideBtn, weight1())
        actionsRow.addView(myTurnBtn, weight1())
        actionsRow.addView(flipBtn, weight1())
        actionsRow.addView(syncBtn, weight1())
        body.addView(actionsRow)

        // Maia ELO 1 Slider (600–2600, step 50)
        elo1Label = makeSliderLabel("Maia ELO 1 (Emerald): 1500", "#34D399")
        elo1Seek = SeekBar(this).apply {
            max = 40
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                    val elo = 600 + progress * 50
                    elo1Label.text = "Maia ELO 1 (Emerald): $elo"
                    if (fromUser) currentPrefs = currentPrefs.copy(maiaElo1 = elo)
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) { saveElosAndReanalyze() }
            })
        }
        body.addView(elo1Label)
        body.addView(elo1Seek)

        // Maia ELO 2 Slider (600–2600, step 50)
        elo2Label = makeSliderLabel("Maia ELO 2 (Amber): 2100", "#FB923C")
        elo2Seek = SeekBar(this).apply {
            max = 40
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                    val elo = 600 + progress * 50
                    elo2Label.text = "Maia ELO 2 (Amber): $elo"
                    if (fromUser) currentPrefs = currentPrefs.copy(maiaElo2 = elo)
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) { saveElosAndReanalyze() }
            })
        }
        body.addView(elo2Label)
        body.addView(elo2Seek)

        // Stockfish Depth Slider (6–22)
        sfDepthLabel = makeSliderLabel("Stockfish Depth (Blue): 14", "#60A5FA")
        sfDepthSeek = SeekBar(this).apply {
            max = 16
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                    val depth = 6 + progress
                    sfDepthLabel.text = "Stockfish Depth (Blue): $depth"
                    if (fromUser) currentPrefs = currentPrefs.copy(stockfishDepth = depth)
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {
                    lifecycleScope.launch {
                        prefsRepo.setStockfishConfig(
                            depth = currentPrefs.stockfishDepth,
                            moveTimeMs = currentPrefs.stockfishMoveTimeMs,
                            useMoveTime = currentPrefs.useStockfishMoveTime
                        )
                    }
                    reanalyzeCurrentPosition()
                }
            })
        }
        body.addView(sfDepthLabel)
        body.addView(sfDepthSeek)

        // Arrow Opacity Slider (30%–100%)
        opacityLabel = makeSliderLabel("Arrow Opacity: 85%", "#CBD5E1")
        opacitySeek = SeekBar(this).apply {
            max = 70
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                    val pct = 30 + progress
                    opacityLabel.text = "Arrow Opacity: $pct%"
                    if (fromUser) {
                        currentPrefs = currentPrefs.copy(arrowOpacity = pct / 100f)
                        pushCanvasState()
                    }
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {
                    lifecycleScope.launch { prefsRepo.setArrowOpacity(currentPrefs.arrowOpacity) }
                }
            })
        }
        body.addView(opacityLabel)
        body.addView(opacitySeek)

        // Visibility Chips Row 1: M1 / M2 / SF / Top-3
        val chipRow1 = makeChipRow(topMarginDp = 8)
        chipM1 = makeToggleChip("M1") {
            currentPrefs = currentPrefs.copy(showMaia1 = !currentPrefs.showMaia1)
            persistVisibilityAndRedraw()
        }
        chipM2 = makeToggleChip("M2") {
            currentPrefs = currentPrefs.copy(showMaia2 = !currentPrefs.showMaia2)
            persistVisibilityAndRedraw()
        }
        chipSF = makeToggleChip("SF") {
            currentPrefs = currentPrefs.copy(showStockfish = !currentPrefs.showStockfish)
            persistVisibilityAndRedraw()
        }
        chipMultiPv = makeToggleChip("Top-3") {
            showMultiPv = !showMultiPv
            pushCanvasState()
            syncPanelFromPrefs()
        }
        chipRow1.addView(chipM1, weight1())
        chipRow1.addView(chipM2, weight1())
        chipRow1.addView(chipSF, weight1())
        chipRow1.addView(chipMultiPv, weight1())
        body.addView(chipRow1)

        // Visibility Chips Row 2: Badges / Threat / Hang
        val chipRow2 = makeChipRow(topMarginDp = 5)
        chipBadge = makeToggleChip("Badges") {
            showMoveBadges = !showMoveBadges
            updateMoveBadgePill(activeMoveBadge)
            pushCanvasState()
            syncPanelFromPrefs()
        }
        chipThreat = makeToggleChip("Threat") {
            currentPrefs = currentPrefs.copy(showThreatArrow = !currentPrefs.showThreatArrow)
            persistVisibilityAndRedraw()
        }
        chipHang = makeToggleChip("Hang") {
            currentPrefs = currentPrefs.copy(showHangingPieces = !currentPrefs.showHangingPieces)
            persistVisibilityAndRedraw()
        }
        chipRow2.addView(chipBadge, weight1())
        chipRow2.addView(chipThreat, weight1())
        chipRow2.addView(chipHang, weight1())
        body.addView(chipRow2)

        // Visibility Chips Row 3: Tags / Eval Bar / Dots
        val chipRow3 = makeChipRow(topMarginDp = 5)
        chipEval = makeToggleChip("Tags") {
            currentPrefs = currentPrefs.copy(showEvalTags = !currentPrefs.showEvalTags)
            persistVisibilityAndRedraw()
        }
        chipBar = makeToggleChip("Eval Bar") {
            currentPrefs = currentPrefs.copy(showEvalBar = !currentPrefs.showEvalBar)
            persistVisibilityAndRedraw()
        }
        chipDots = makeToggleChip("Dots") {
            currentPrefs = currentPrefs.copy(stealthDotMode = !currentPrefs.stealthDotMode)
            persistVisibilityAndRedraw()
        }
        chipRow3.addView(chipEval, weight1())
        chipRow3.addView(chipBar, weight1())
        chipRow3.addView(chipDots, weight1())
        body.addView(chipRow3)

        // Review % & Copy PGN Row
        val footerRow = makeChipRow(topMarginDp = 8)
        val reviewBtn = makeCompactActionBtn("Review %", "#0F766E") {
            val s = gameReview.summary()
            Toast.makeText(
                this,
                "Accuracy: ${s.estimatedAccuracyPct}% (${s.moveCount} moves • ★${s.best} ✓${s.good} ?!${s.inaccuracy} ?${s.mistake} ??${s.blunder})",
                Toast.LENGTH_LONG
            ).show()
        }
        val pgnBtn = makeCompactActionBtn("Copy PGN", "#3730A3") {
            val pgn = gameReview.exportPgn()
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("MaiaOverlay PGN", pgn))
            Toast.makeText(this, "PGN copied (${gameReview.getUciMoves().size} moves)", Toast.LENGTH_SHORT).show()
        }
        footerRow.addView(reviewBtn, weight1())
        footerRow.addView(pgnBtn, weight1())
        body.addView(footerRow)

        scroll.addView(body)
        card.addView(scroll)
        return card
    }

    private fun makeChipRow(topMarginDp: Int): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(topMarginDp) }
    }

    private fun selectSpeedPreset(preset: SpeedPreset) {
        currentPrefs = currentPrefs.copy(
            speedPreset = preset,
            stockfishDepth = if (preset == SpeedPreset.AUTO) currentPrefs.stockfishDepth else preset.sfDepth,
            stockfishMoveTimeMs = if (preset == SpeedPreset.AUTO) currentPrefs.stockfishMoveTimeMs else preset.sfMoveTimeMs
        )
        lifecycleScope.launch { prefsRepo.setSpeedPreset(preset) }
        pushCanvasState()
        syncPanelFromPrefs()
        reanalyzeCurrentPosition()
    }

    private fun saveElosAndReanalyze() {
        lifecycleScope.launch { prefsRepo.setMaiaElos(currentPrefs.maiaElo1, currentPrefs.maiaElo2) }
        reanalyzeCurrentPosition()
    }

    private fun persistVisibilityAndRedraw() {
        pushCanvasState()
        syncPanelFromPrefs()
        lifecycleScope.launch {
            prefsRepo.setArrowVisibility(
                showMaia1 = currentPrefs.showMaia1,
                showMaia2 = currentPrefs.showMaia2,
                showStockfish = currentPrefs.showStockfish,
                showEvalTags = currentPrefs.showEvalTags,
                showEvalBar = currentPrefs.showEvalBar,
                showThreatArrow = currentPrefs.showThreatArrow,
                showHangingPieces = currentPrefs.showHangingPieces,
                stealthDotMode = currentPrefs.stealthDotMode
            )
        }
    }

    private fun syncPanelFromPrefs() {
        val p = currentPrefs
        elo1Seek.progress = ((p.maiaElo1 - 600) / 50).coerceIn(0, 40)
        elo1Label.text = "Maia ELO 1 (Emerald): ${p.maiaElo1}"

        elo2Seek.progress = ((p.maiaElo2 - 600) / 50).coerceIn(0, 40)
        elo2Label.text = "Maia ELO 2 (Amber): ${p.maiaElo2}"

        sfDepthSeek.progress = (p.stockfishDepth - 6).coerceIn(0, 16)
        sfDepthLabel.text = "Stockfish Depth (Blue): ${p.stockfishDepth}"

        val pct = (p.arrowOpacity * 100f).roundToInt().coerceIn(30, 100)
        opacitySeek.progress = pct - 30
        opacityLabel.text = "Arrow Opacity: $pct%"

        styleChip(speedBtnAuto, p.speedPreset == SpeedPreset.AUTO, "#0284C7")
        styleChip(speedBtnBullet, p.speedPreset == SpeedPreset.BULLET, "#DC2626")
        styleChip(speedBtnBlitz, p.speedPreset == SpeedPreset.BLITZ, "#D97706")
        styleChip(speedBtnRapid, p.speedPreset == SpeedPreset.RAPID, "#059669")

        turnOverrideBtn.text = when (manualTurnOverride) {
            com.maiaoverlay.chess.Color.WHITE -> "Turn: W*"
            com.maiaoverlay.chess.Color.BLACK -> "Turn: B*"
            null -> "Turn: Auto"
        }
        turnOverrideBtn.background = roundedBg(if (manualTurnOverride != null) "#B45309" else "#1E293B", 8f)

        myTurnBtn.text = if (myTurnOnly) "My Turn: ON" else "My Turn: OFF"
        myTurnBtn.background = roundedBg(if (myTurnOnly) "#059669" else "#1E293B", 8f)

        flipBtn.text = if (lastFlipped) "Flip: B" else "Flip: W"

        styleChip(chipM1, p.showMaia1, "#059669")
        styleChip(chipM2, p.showMaia2, "#D97706")
        styleChip(chipSF, p.showStockfish, "#2563EB")
        styleChip(chipMultiPv, showMultiPv, "#0284C7")
        styleChip(chipBadge, showMoveBadges, "#81B64C")
        styleChip(chipThreat, p.showThreatArrow, "#DC2626")
        styleChip(chipHang, p.showHangingPieces, "#EA580C")
        styleChip(chipEval, p.showEvalTags, "#475569")
        styleChip(chipBar, p.showEvalBar, "#475569")
        styleChip(chipDots, p.stealthDotMode, "#7C3AED")

        val side = lastBoard?.sideToMove
        val sideStr = when (side) {
            com.maiaoverlay.chess.Color.WHITE -> "W"
            com.maiaoverlay.chess.Color.BLACK -> "B"
            null -> "-"
        }
        val srcStr = if (lastTurnSource.isNotEmpty()) " ($lastTurnSource)" else ""
        panelStatusText.text = "$lastSite • Turn: $sideStr$srcStr • ${p.speedPreset.shortLabel}"

        val s = gameReview.summary()
        val opStr = lastOpeningName ?: "Starting / Custom Position"
        panelOpeningText.text = if (s.moveCount >= 2) "$opStr • Acc ${s.estimatedAccuracyPct}%" else opStr
    }

    private fun styleChip(view: TextView, active: Boolean, activeHex: String) {
        view.background = GradientDrawable().apply {
            setColor(if (active) Color.parseColor(activeHex) else Color.parseColor("#1E293B"))
            cornerRadius = dp(8).toFloat()
            setStroke(dp(1), if (active) Color.parseColor("#94A3B8") else Color.parseColor("#334155"))
        }
        view.setTextColor(if (active) Color.WHITE else Color.parseColor("#94A3B8"))
    }

    private fun updateArrowCanvasVisibility() {
        val board = lastBoard
        val isMyTurn = if (!myTurnOnly || board == null) {
            true
        } else {
            val wantColor = if (lastPlayerIsWhite) com.maiaoverlay.chess.Color.WHITE else com.maiaoverlay.chess.Color.BLACK
            board.sideToMove == wantColor
        }
        arrowCanvas.visibility = if (arrowsEnabled && isMyTurn) View.VISIBLE else View.INVISIBLE
    }

    private fun applyEffectiveTurnAndReanalyze() {
        val base = lastBoard ?: return
        val effective = manualTurnOverride?.let { base.withSideToMove(it) } ?: base
        lastBoard = effective
        hangingSquares = TacticalScanner.findHangingOpponentSquares(effective)
        updateArrowCanvasVisibility()
        pushCanvasState()
        engineCoordinator.analyzePosition(effective, historyBuffer.toList(), currentPrefs)
    }

    private fun reanalyzeCurrentPosition() {
        val board = lastBoard ?: return
        engineCoordinator.analyzePosition(board, historyBuffer.toList(), currentPrefs)
    }

    private fun injectDomObserverJs() {
        webView.evaluateJavascript(DOM_EXTRACTOR_JS, null)
    }

    private fun detectTransitionMove(prev: ChessBoard?, curr: ChessBoard): Move? {
        if (prev == null) return null
        val candidates = MoveGenerator.generateLegalMoves(prev)
        for (mv in candidates) {
            val after = prev.applyMove(mv)
            if (samePiecePlacement(after, curr)) return mv
        }
        return null
    }

    private fun samePiecePlacement(a: ChessBoard, b: ChessBoard): Boolean {
        for (i in 0 until 64) {
            if (a.pieceAtIndex(i) != b.pieceAtIndex(i)) return false
        }
        return true
    }

    private fun findChangedDestinationSquare(prev: ChessBoard?, curr: ChessBoard): Square? {
        if (prev == null) return null
        var candidate: Square? = null
        for (i in 0 until 64) {
            val p0 = prev.pieceAtIndex(i)
            val p1 = curr.pieceAtIndex(i)
            if (p1 != null && p1 != p0) {
                candidate = Square(i)
                if (p1.color == curr.sideToMove.opposite()) return candidate
            }
        }
        return candidate
    }

    private fun materialScore(board: ChessBoard, color: com.maiaoverlay.chess.Color): Int {
        var sum = 0
        for (i in 0 until 64) {
            val p = board.pieceAtIndex(i) ?: continue
            if (p.color != color) continue
            sum += when (p.type) {
                PieceType.PAWN -> 1
                PieceType.KNIGHT, PieceType.BISHOP -> 3
                PieceType.ROOK -> 5
                PieceType.QUEEN -> 9
                PieceType.KING -> 0
            }
        }
        return sum
    }

    @Suppress("DEPRECATION")
    private fun triggerBlunderHaptic() {
        try {
            val vib = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createOneShot(90L, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                vib.vibrate(90L)
            }
        } catch (_: Exception) {
        }
    }

    private inner class MaiaJsBridge {
        @JavascriptInterface
        fun onBoardState(jsonStr: String) {
            try {
                val obj = JSONObject(jsonStr)
                val fen = obj.optString("fen", "")
                val flipped = obj.optBoolean("flipped", false)
                val site = obj.optString("site", "Web")
                val turnSrc = obj.optString("turnSrc", "")
                val playerIsWhite = obj.optBoolean("playerWhite", !flipped)

                val vw = obj.optDouble("vw", 0.0)
                val vh = obj.optDouble("vh", 0.0)
                val rawLeft = obj.optDouble("left", 0.0)
                val rawTop = obj.optDouble("top", 0.0)
                val rawRight = obj.optDouble("right", 0.0)
                val rawBottom = obj.optDouble("bottom", 0.0)

                val wvW = webView.width.toDouble()
                val wvH = webView.height.toDouble()
                val dpr = resources.displayMetrics.density.toDouble()

                val scaleX = if (vw > 50.0 && wvW > 50.0) (wvW / vw) else dpr
                val scaleY = if (vh > 50.0 && wvH > 50.0) (wvH / vh) else dpr

                val left = (rawLeft * scaleX).toInt()
                val top = (rawTop * scaleY).toInt()
                val right = (rawRight * scaleX).toInt()
                val bottom = (rawBottom * scaleY).toInt()

                if (fen.isEmpty() || right - left < 80 || bottom - top < 80) return

                val boardRect = Rect(left, top, right, bottom)
                runOnUiThread {
                    lastFlipped = flipped
                    lastPlayerIsWhite = playerIsWhite
                    arrowCanvas.updateGeometry(boardRect, flipped)
                }

                if (fen != lastFen) {
                    val parsedRaw = try {
                        ChessBoard.fromFen(fen)
                    } catch (_: Exception) {
                        null
                    } ?: return

                    val prevBoard = lastBoard
                    val parsed = manualTurnOverride?.let { parsedRaw.withSideToMove(it) } ?: parsedRaw

                    // Detect new game reset
                    if (samePiecePlacement(parsed, ChessBoard.startingPosition())) {
                        gameReview.reset()
                        lastOpeningName = null
                        activeMoveBadge = null
                        lastMoveToSquare = null
                        prevEvalWhiteCp = 25
                        pendingBadgeEval = false
                    } else if (prevBoard != null && !samePiecePlacement(prevBoard, parsed)) {
                        val moved = detectTransitionMove(prevBoard, parsed)
                        lastMovedByColor = parsed.sideToMove.opposite()
                        lastMoveToSquare = moved?.to ?: findChangedDestinationSquare(prevBoard, parsed)
                        lastMoveWasSacrifice = false
                        lastMoveWasBook = false

                        if (moved != null) {
                            gameReview.recordMove(moved.toUci())
                            val op = OpeningBook.lookup(gameReview.getUciMoves())
                            if (op != null) {
                                lastOpeningName = op
                                if (gameReview.getUciMoves().size <= 10) lastMoveWasBook = true
                            }
                            // Detect potential sacrifice: mover's piece landed on a square attacked by opponent
                            val movedPiece = parsed.pieceAt(moved.to)
                            val beforeMat = materialScore(prevBoard, lastMovedByColor)
                            val afterMat = materialScore(parsed, lastMovedByColor)
                            if (movedPiece != null && movedPiece.type != PieceType.PAWN &&
                                parsed.isSquareAttacked(moved.to, parsed.sideToMove) && afterMat <= beforeMat
                            ) {
                                lastMoveWasSacrifice = true
                            }
                        }
                        pendingBadgeEval = lastMoveToSquare != null
                    }

                    lastFen = fen
                    lastBoard = parsed
                    lastSite = site
                    lastTurnSource = turnSrc
                    hangingSquares = TacticalScanner.findHangingOpponentSquares(parsed)
                    historyBuffer.addLast(parsed)
                    while (historyBuffer.size > 16) historyBuffer.removeFirst()

                    val turnLabel = if (parsed.sideToMove == com.maiaoverlay.chess.Color.WHITE) "W" else "B"
                    val srcBadge = if (turnSrc.isNotEmpty()) "[$turnSrc]" else ""
                    val opShort = lastOpeningName?.substringBefore(" •")?.take(16) ?: ""
                    runOnUiThread {
                        statusText.text = if (opShort.isNotEmpty()) "$site $turnLabel • $opShort" else "$site • $turnLabel $srcBadge"
                        updateArrowCanvasVisibility()
                        pushCanvasState()
                        if (overlayPanel.visibility == View.VISIBLE) {
                            syncPanelFromPrefs()
                        }
                    }

                    engineCoordinator.analyzePosition(parsed, historyBuffer.toList(), currentPrefs)
                }
            } catch (_: Exception) {
            }
        }
    }

    private fun makePillButton(label: String, bgHex: String, onClick: () -> Unit): Button {
        return Button(this).apply {
            text = label
            isAllCaps = false
            textSize = 11f
            setTextColor(Color.WHITE)
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setPadding(dp(8), dp(4), dp(8), dp(4))
            minHeight = dp(30)
            minimumHeight = dp(30)
            minWidth = 0
            minimumWidth = 0
            background = roundedBg(bgHex, 10f)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(dp(2), 0, dp(2), 0)
            }
            setOnClickListener { onClick() }
        }
    }

    private fun makeCompactActionBtn(label: String, bgHex: String, onClick: () -> Unit): Button {
        return Button(this).apply {
            text = label
            isAllCaps = false
            textSize = 9.5f
            setTextColor(Color.WHITE)
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setPadding(dp(3), dp(4), dp(3), dp(4))
            minHeight = dp(30)
            minimumHeight = dp(30)
            minWidth = 0
            minimumWidth = 0
            background = roundedBg(bgHex, 8f)
            setOnClickListener { onClick() }
        }
    }

    private fun makeToggleChip(label: String, onClick: () -> Unit): TextView {
        return TextView(this).apply {
            text = label
            textSize = 10f
            gravity = Gravity.CENTER
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setPadding(dp(4), dp(6), dp(4), dp(6))
            setOnClickListener { onClick() }
        }
    }

    private fun makeSliderLabel(label: String, hex: String): TextView {
        return TextView(this).apply {
            text = label
            setTextColor(Color.parseColor(hex))
            textSize = 10.5f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setPadding(dp(2), dp(6), dp(2), dp(0))
        }
    }

    private fun weight1(): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
            setMargins(dp(2), 0, dp(2), 0)
        }

    private fun roundedBg(hex: String, radiusDp: Float): GradientDrawable =
        GradientDrawable().apply {
            setColor(Color.parseColor(hex))
            cornerRadius = dp(radiusDp.toInt()).toFloat()
        }

    private fun formatEvalText(res: AnalysisResult): String {
        val mate = res.evalWhiteMate
        if (mate != null) {
            return if (mate > 0) "M$mate" else "-M${abs(mate)}"
        }
        val cp = res.evalWhiteCp ?: return res.stockfish?.tagText ?: "0.0"
        val pawns = cp / 100.0
        return if (pawns >= 0) String.format("+%.1f", pawns) else String.format("%.1f", pawns)
    }

    private fun computeWhiteWinPct(cp: Int?, mate: Int?): Int {
        if (mate != null) return if (mate > 0) 99 else 1
        if (cp == null) return 50
        val win = 50.0 + 50.0 * (2.0 / (1.0 + exp(-0.00368208 * cp)) - 1.0)
        return win.roundToInt().coerceIn(1, 99)
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        engineCoordinator.close()
        webView.destroy()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_START_URL = "extra_start_url"
        const val URL_CHESS_COM = "https://www.chess.com/play"
        const val URL_LICHESS = "https://lichess.org"

        fun launch(context: Context, url: String) {
            context.startActivity(Intent(context, WebChessActivity::class.java).apply {
                putExtra(EXTRA_START_URL, url)
            })
        }

        private val DOM_EXTRACTOR_JS = """
            (function() {
              if (window.__maiaDirectFenActive) {
                if (window.__maiaForceTick) window.__maiaForceTick();
                return;
              }
              window.__maiaDirectFenActive = true;
              window.__maiaPrevGrid = null;
              window.__maiaLastSide = 'w';
              window.__maiaLastSrc = 'Init';

              function pieceChar(color, type) {
                var m = { p:'p', n:'n', b:'b', r:'r', q:'q', k:'k', pawn:'p', knight:'n', bishop:'b', rook:'r', queen:'q', king:'k' };
                var ch = m[type] || '';
                return (color === 'w' || color === 'white') ? ch.toUpperCase() : ch;
              }

              function flattenGrid(grid) {
                var out = '';
                for (var r = 7; r >= 0; r--) {
                  for (var f = 0; f < 8; f++) {
                    out += grid[r][f] || '.';
                  }
                }
                return out;
              }

              function buildFen(grid, side) {
                var ranks = [];
                for (var r = 7; r >= 0; r--) {
                  var s = '', empty = 0;
                  for (var f = 0; f < 8; f++) {
                    var p = grid[r][f];
                    if (!p) { empty++; }
                    else { if (empty > 0) { s += empty; empty = 0; } s += p; }
                  }
                  if (empty > 0) s += empty;
                  ranks.push(s);
                }
                var wk = (grid[0][4]==='K' && grid[0][7]==='R') ? 'K' : '';
                var wq = (grid[0][4]==='K' && grid[0][0]==='R') ? 'Q' : '';
                var bk = (grid[7][4]==='k' && grid[7][7]==='r') ? 'k' : '';
                var bq = (grid[7][4]==='k' && grid[7][0]==='r') ? 'q' : '';
                var castling = (wk+wq+bk+bq) || '-';
                return ranks.join('/') + ' ' + side + ' ' + castling + ' - 0 1';
              }

              function inferTurnFromGridDiff(grid) {
                var flat = flattenGrid(grid);
                if (!window.__maiaPrevGrid) {
                  window.__maiaPrevGrid = flat;
                  return null;
                }
                if (flat === window.__maiaPrevGrid) {
                  return window.__maiaLastSide;
                }
                var prev = window.__maiaPrevGrid;
                var disappearedWhite = 0, disappearedBlack = 0;
                var appearedWhite = 0, appearedBlack = 0;
                var diffs = 0;
                for (var i = 0; i < 64; i++) {
                  if (prev[i] !== flat[i]) {
                    diffs++;
                    if (prev[i] !== '.') {
                      if (prev[i] === prev[i].toUpperCase()) disappearedWhite++; else disappearedBlack++;
                    }
                    if (flat[i] !== '.') {
                      if (flat[i] === flat[i].toUpperCase()) appearedWhite++; else appearedBlack++;
                    }
                  }
                }
                window.__maiaPrevGrid = flat;
                if (diffs >= 2 && diffs <= 4) {
                  if (appearedWhite > 0 && appearedBlack === 0) return 'b';
                  if (appearedBlack > 0 && appearedWhite === 0) return 'w';
                  if (disappearedWhite > 0 && disappearedBlack === 0) return 'b';
                  if (disappearedBlack > 0 && disappearedWhite === 0) return 'w';
                }
                return window.__maiaLastSide;
              }

              function extractChessCom() {
                var board = document.querySelector('wc-chess-board, chess-board, .board');
                if (!board) return null;
                var rect = board.getBoundingClientRect();
                if (rect.width < 80 || rect.height < 80) return null;
                var flipped = board.classList.contains('flipped');
                var playerWhite = !flipped;

                try {
                  if (board.game && typeof board.game.getFEN === 'function') {
                    var apiFen = board.game.getFEN();
                    if (apiFen && apiFen.indexOf('/') > 0) {
                      if (typeof board.game.getPlayingAs === 'function') {
                        var pa = board.game.getPlayingAs();
                        if (pa === 1) playerWhite = true;
                        else if (pa === 2) playerWhite = false;
                      }
                      var parts = apiFen.trim().split(/\s+/);
                      if (typeof board.game.getTurn === 'function') {
                        var t = board.game.getTurn();
                        if (t === 1) parts[1] = 'w';
                        else if (t === 2) parts[1] = 'b';
                      }
                      var finalFen = parts.join(' ');
                      window.__maiaLastSide = parts[1] || 'w';
                      window.__maiaLastSrc = 'API';
                      return {
                        site: 'Chess.com',
                        fen: finalFen,
                        flipped: flipped,
                        playerWhite: playerWhite,
                        turnSrc: 'API',
                        vw: window.innerWidth || 0,
                        vh: window.innerHeight || 0,
                        left: rect.left, top: rect.top, right: rect.right, bottom: rect.bottom
                      };
                    }
                  }
                } catch (e) {}

                var pieces = board.querySelectorAll('.piece');
                if (!pieces || pieces.length < 2) return null;

                var grid = Array.from({length:8}, function(){ return Array(8).fill(null); });
                pieces.forEach(function(el) {
                  var cls = el.className || '';
                  var pm = cls.match(/\b([wb])([pnbrqk])\b/);
                  var sm = cls.match(/\bsquare-(\d)(\d)\b/);
                  if (pm && sm) {
                    var f = parseInt(sm[1], 10) - 1;
                    var r = parseInt(sm[2], 10) - 1;
                    if (f >= 0 && f < 8 && r >= 0 && r < 8) {
                      grid[r][f] = pieceChar(pm[1], pm[2]);
                    }
                  }
                });

                var side = null;
                var src = 'Diff';

                var selNode = document.querySelector('.node.selected, [data-ply].selected');
                if (selNode) {
                  var plyAttr = selNode.getAttribute('data-ply') || (selNode.closest('[data-ply]') && selNode.closest('[data-ply]').getAttribute('data-ply'));
                  if (plyAttr) {
                    var ply = parseInt(plyAttr, 10);
                    if (!isNaN(ply)) {
                      side = (ply % 2 === 0) ? 'w' : 'b';
                      src = 'Ply';
                    }
                  } else if (selNode.classList.contains('white')) {
                    side = 'b'; src = 'List';
                  } else if (selNode.classList.contains('black')) {
                    side = 'w'; src = 'List';
                  }
                }
                if (!side) {
                  var allNodes = document.querySelectorAll('wc-simple-move-list .node, .move-list .node, [data-ply]');
                  if (allNodes && allNodes.length > 0) {
                    var last = allNodes[allNodes.length - 1];
                    var lp = last.getAttribute('data-ply');
                    if (lp && !isNaN(parseInt(lp, 10))) {
                      side = (parseInt(lp, 10) % 2 === 0) ? 'w' : 'b';
                      src = 'Ply';
                    } else if (last.classList.contains('white')) {
                      side = 'b'; src = 'List';
                    } else if (last.classList.contains('black')) {
                      side = 'w'; src = 'List';
                    }
                  }
                }

                var diffSide = inferTurnFromGridDiff(grid);
                if (!side && diffSide) {
                  side = diffSide;
                  src = 'Diff';
                }
                if (!side) {
                  side = window.__maiaLastSide || 'w';
                  src = window.__maiaLastSrc || 'Init';
                }
                window.__maiaLastSide = side;
                window.__maiaLastSrc = src;

                return {
                  site: 'Chess.com',
                  fen: buildFen(grid, side),
                  flipped: flipped,
                  playerWhite: playerWhite,
                  turnSrc: src,
                  vw: window.innerWidth || 0,
                  vh: window.innerHeight || 0,
                  left: rect.left, top: rect.top, right: rect.right, bottom: rect.bottom
                };
              }

              function extractLichess() {
                var board = document.querySelector('cg-board');
                if (!board) return null;
                var rect = board.getBoundingClientRect();
                if (rect.width < 80 || rect.height < 80) return null;
                var wrap = board.closest('.cg-wrap');
                var flipped = !!(wrap && wrap.classList.contains('orientation-black'));
                var playerWhite = !flipped;
                var pieces = board.querySelectorAll('piece');
                if (!pieces || pieces.length < 2) return null;

                var sqW = rect.width / 8, sqH = rect.height / 8;
                var grid = Array.from({length:8}, function(){ return Array(8).fill(null); });
                pieces.forEach(function(el) {
                  if (el.classList.contains('ghost')) return;
                  var pr = el.getBoundingClientRect();
                  var col = Math.round((pr.left - rect.left) / sqW);
                  var row = Math.round((pr.top - rect.top) / sqH);
                  if (col < 0 || col > 7 || row < 0 || row > 7) return;
                  var f = flipped ? (7 - col) : col;
                  var r = flipped ? row : (7 - row);
                  var color = el.classList.contains('white') ? 'w' : (el.classList.contains('black') ? 'b' : '');
                  var types = ['pawn','knight','bishop','rook','queen','king'];
                  var type = types.find(function(t){ return el.classList.contains(t); }) || '';
                  if (color && type) grid[r][f] = pieceChar(color, type);
                });

                var side = null;
                var src = 'Diff';

                if (document.querySelector('.rclock-white.running')) { side = 'w'; src = 'Clk'; }
                else if (document.querySelector('.rclock-black.running')) { side = 'b'; src = 'Clk'; }

                if (!side) {
                  var moves = document.querySelectorAll('l4x kwdb, .tview2 move, rm6 u8t');
                  if (moves && moves.length > 0) {
                    side = (moves.length % 2 === 0) ? 'w' : 'b';
                    src = 'Ply';
                  }
                }

                var diffSide = inferTurnFromGridDiff(grid);
                if (!side && diffSide) { side = diffSide; src = 'Diff'; }
                if (!side) { side = window.__maiaLastSide || 'w'; src = window.__maiaLastSrc || 'Init'; }

                window.__maiaLastSide = side;
                window.__maiaLastSrc = src;

                return {
                  site: 'Lichess',
                  fen: buildFen(grid, side),
                  flipped: flipped,
                  playerWhite: playerWhite,
                  turnSrc: src,
                  vw: window.innerWidth || 0,
                  vh: window.innerHeight || 0,
                  left: rect.left, top: rect.top, right: rect.right, bottom: rect.bottom
                };
              }

              function tick() {
                try {
                  var data = extractChessCom() || extractLichess();
                  if (data && window.MaiaBridge) {
                    window.MaiaBridge.onBoardState(JSON.stringify(data));
                  }
                } catch (e) {}
              }

              window.__maiaForceTick = tick;
              setInterval(tick, 200);
              var obs = new MutationObserver(tick);
              obs.observe(document.body, { childList: true, subtree: true, attributes: true, attributeFilter: ['class', 'style'] });
              tick();
            })();
        """.trimIndent()
    }
}

/**
 * MaiaOverlay v13.0 Pro Canvas:
 * - Authentic Chess.com / Lichess animated Evaluation Bar with Points & Center Balance Tick.
 * - Colorful Chess.com-style Move Classification Badges (!!, !, B, ★, ✓, ?!, ?, ??).
 * - Multi-PV Top-3 Arrows (Main + 2 Alternatives), Threat Arrow, & Hanging Piece Rings.
 */
private class WebBoardArrowView(context: Context) : View(context) {
    private var boardRect = Rect()
    private var isFlipped = false
    private var analysis = AnalysisResult()
    private var prefs = OverlayPreferences()
    private var showMultiPv = true
    private var liveBadge: LiveMoveBadge? = null
    private var hangingSquares: Set<Int> = emptySet()
    private var speedLabel: String = "Auto"

    private var animatedEvalRatio: Float = 0.5f
    private var evalAnimator: ValueAnimator? = null

    private val arrowPath = Path()
    private val headPath = Path()
    private val evalRect = RectF()
    private val squareRect = RectF()

    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = Color.argb(115, 0, 0, 0)
    }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val shaftPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val threatPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        pathEffect = DashPathEffect(floatArrayOf(16f, 10f), 0f)
    }
    private val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val headShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.argb(110, 0, 0, 0)
    }
    private val badgeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.argb(232, 15, 23, 42)
    }
    private val badgeBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
        color = Color.argb(180, 71, 85, 105)
    }
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
    }
    private val moveBadgeFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val moveBadgeRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.WHITE
        strokeWidth = 3f
    }
    private val moveBadgeSymbolPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif", Typeface.BOLD)
    }
    private val hangingBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 4f
        color = Color.argb(200, 251, 146, 60)
    }
    private val hangingFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.argb(45, 239, 68, 68)
    }
    // Authentic Chess.com / Lichess Evaluation Bar Paints
    private val evalBlackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#403D39")
    }
    private val evalWhitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#F0F0EC")
    }
    private val evalBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
        color = Color.parseColor("#262421")
    }
    private val evalTickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
        color = Color.argb(150, 148, 163, 184)
    }
    private val evalTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD)
    }

    fun updateGeometry(rect: Rect, flipped: Boolean) {
        if (boardRect != rect || isFlipped != flipped) {
            boardRect = Rect(rect)
            isFlipped = flipped
            invalidate()
        }
    }

    fun updateFlip(flipped: Boolean) {
        if (isFlipped != flipped) {
            isFlipped = flipped
            invalidate()
        }
    }

    fun updateVisualState(
        res: AnalysisResult,
        p: OverlayPreferences,
        multiPv: Boolean,
        moveBadge: LiveMoveBadge?,
        hanging: Set<Int>,
        speedLabel: String
    ) {
        analysis = res
        prefs = p
        showMultiPv = multiPv
        liveBadge = moveBadge
        hangingSquares = hanging
        this.speedLabel = speedLabel

        val targetRatio = computeWhiteEvalRatio(res.evalWhiteCp, res.evalWhiteMate)
        if (abs(targetRatio - animatedEvalRatio) > 0.005f) {
            evalAnimator?.cancel()
            evalAnimator = ValueAnimator.ofFloat(animatedEvalRatio, targetRatio).apply {
                duration = 260L
                interpolator = DecelerateInterpolator()
                addUpdateListener {
                    animatedEvalRatio = it.animatedValue as Float
                    invalidate()
                }
                start()
            }
        }
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (boardRect.width() < 80 || boardRect.height() < 80) return

        val sqW = boardRect.width() / 8f
        val sqH = boardRect.height() / 8f
        val sqSize = minOf(sqW, sqH)

        // 1. Chess.com / Lichess style Evaluation Bar
        if (prefs.showEvalBar && (analysis.evalWhiteCp != null || analysis.evalWhiteMate != null)) {
            drawChessComLichessEvalBar(canvas, sqSize)
        }

        // 2. Hanging Piece Rings
        if (prefs.showHangingPieces && hangingSquares.isNotEmpty()) {
            drawHangingHighlights(canvas, sqW, sqH)
        }

        // 3. Opponent Threat Arrow (crimson dashed)
        if (prefs.showThreatArrow && analysis.threatMove != null && !prefs.stealthDotMode) {
            drawThreatArrow(canvas, analysis.threatMove!!, sqSize)
        }

        // 4. Multi-PV Alternative Arrows (#2, #3) underneath primary arrows
        if (showMultiPv && prefs.showStockfish && !prefs.stealthDotMode && analysis.altStockfishMoves.isNotEmpty()) {
            analysis.altStockfishMoves.forEachIndexed { idx, altRec ->
                drawAlternativeArrow(canvas, altRec, sqSize, rankIndex = idx + 2)
            }
        }

        // 5. Primary Recommendations (Maia 1, Maia 2, Stockfish Best)
        val recs = analysis.activeRecommendations(
            showMaia1 = prefs.showMaia1,
            showMaia2 = prefs.showMaia2,
            showStockfish = prefs.showStockfish
        ).asReversed()

        if (recs.isNotEmpty()) {
            val grouped = recs.groupBy { "${it.move.from.index}_${it.move.to.index}" }
            for ((_, group) in grouped) {
                val (tx, ty) = squareCenter(group.first().move.to)
                if (prefs.stealthDotMode) {
                    drawStealthDots(canvas, tx, ty, sqSize, group)
                    continue
                }

                val count = group.size
                group.forEachIndexed { idx, rec ->
                    val offset = if (count > 1) {
                        (idx - (count - 1) / 2f) * (sqSize * 0.135f)
                    } else {
                        0f
                    }
                    drawSleekArrow(canvas, rec, offset, sqSize)
                }

                if (prefs.showEvalTags) {
                    drawGroupBadge(canvas, tx, ty, sqSize, group)
                }
            }
        }

        // 6. Colorful Chess.com-style Move Classification Badge on last moved square corner
        liveBadge?.let { badge ->
            drawMoveClassificationBadge(canvas, badge, sqW, sqH)
        }
    }

    private fun drawMoveClassificationBadge(
        canvas: Canvas,
        badge: LiveMoveBadge,
        sqW: Float,
        sqH: Float
    ) {
        val (row, col) = ChessBoard.squareToVisualRowCol(badge.targetSquare, isFlipped)
        val sqLeft = boardRect.left + col * sqW
        val sqTop = boardRect.top + row * sqH
        val radius = (minOf(sqW, sqH) * 0.21f).coerceIn(11f, 22f)

        // Top-right corner of the destination square (Chess.com style)
        val cx = (sqLeft + sqW - radius * 0.65f).coerceAtMost(width - radius - 2f)
        val cy = (sqTop + radius * 0.65f).coerceAtLeast(radius + 2f)

        // Subtle shadow
        dotPaint.color = Color.argb(120, 0, 0, 0)
        canvas.drawCircle(cx, cy + 2.5f, radius + 1.5f, dotPaint)

        // Vibrant tier fill + crisp white border
        moveBadgeFillPaint.color = Color.parseColor(badge.tier.colorHex)
        canvas.drawCircle(cx, cy, radius, moveBadgeFillPaint)
        canvas.drawCircle(cx, cy, radius, moveBadgeRingPaint)

        // Symbol centered inside badge
        val sym = badge.tier.symbol
        moveBadgeSymbolPaint.textSize = if (sym.length >= 2) radius * 1.02f else radius * 1.22f
        val textY = cy + moveBadgeSymbolPaint.textSize * 0.36f
        canvas.drawText(sym, cx, textY, moveBadgeSymbolPaint)
    }

    private fun drawChessComLichessEvalBar(canvas: Canvas, sqSize: Float) {
        val barW = (sqSize * 0.28f).coerceIn(20f, 32f)
        val gap = 6f
        val barLeft = if (boardRect.left - barW - gap >= 4f) {
            boardRect.left - barW - gap
        } else {
            (boardRect.right + gap).coerceAtMost(width - barW - 4f)
        }
        val barTop = boardRect.top.toFloat()
        val barBottom = boardRect.bottom.toFloat()
        val barH = barBottom - barTop
        val corner = 6f

        // Black charcoal background
        evalRect.set(barLeft, barTop, barLeft + barW, barBottom)
        canvas.drawRoundRect(evalRect, corner, corner, evalBlackPaint)

        // White advantage fill (clipped smoothly)
        val whiteH = (barH * animatedEvalRatio).coerceIn(barW * 0.7f, barH - barW * 0.7f)
        canvas.save()
        val clipPath = Path().apply { addRoundRect(evalRect, corner, corner, Path.Direction.CW) }
        canvas.clipPath(clipPath)
        if (!isFlipped) {
            canvas.drawRect(barLeft, barBottom - whiteH, barLeft + barW, barBottom, evalWhitePaint)
        } else {
            canvas.drawRect(barLeft, barTop, barLeft + barW, barTop + whiteH, evalWhitePaint)
        }
        // Center 0.0 equilibrium tick line
        val midY = barTop + barH * 0.5f
        canvas.drawLine(barLeft + 2f, midY, barLeft + barW - 2f, midY, evalTickPaint)
        canvas.restore()

        // Outer border
        canvas.drawRoundRect(evalRect, corner, corner, evalBorderPaint)

        // Score label pinned to winning end (Chess.com / Lichess convention)
        val scoreLabel = formatBarEvalLabel()
        evalTextPaint.textSize = (barW * 0.42f).coerceIn(9f, 13f)
        val whiteBetter = animatedEvalRatio >= 0.5f
        val textOnBottom = (whiteBetter && !isFlipped) || (!whiteBetter && isFlipped)
        evalTextPaint.color = if (whiteBetter) Color.parseColor("#262421") else Color.parseColor("#F8FAFC")
        val textY = if (textOnBottom) barBottom - 8f else barTop + evalTextPaint.textSize + 6f
        canvas.drawText(scoreLabel, barLeft + barW / 2f, textY, evalTextPaint)
    }

    private fun formatBarEvalLabel(): String {
        val mate = analysis.evalWhiteMate
        if (mate != null) return "M${abs(mate)}"
        val cp = analysis.evalWhiteCp ?: return "0.0"
        val p = abs(cp) / 100.0
        return if (p >= 10.0) String.format("%.0f", p) else String.format("%.1f", p)
    }

    private fun drawHangingHighlights(canvas: Canvas, sqW: Float, sqH: Float) {
        val pad = 4f
        for (sqIdx in hangingSquares) {
            val (row, col) = ChessBoard.squareToVisualRowCol(Square(sqIdx), isFlipped)
            val l = boardRect.left + col * sqW + pad
            val t = boardRect.top + row * sqH + pad
            squareRect.set(l, t, l + sqW - pad * 2f, t + sqH - pad * 2f)
            canvas.drawRoundRect(squareRect, 10f, 10f, hangingFillPaint)
            canvas.drawRoundRect(squareRect, 10f, 10f, hangingBorderPaint)
        }
    }

    private fun drawThreatArrow(canvas: Canvas, move: Move, sqSize: Float) {
        val (sx, sy) = squareCenter(move.from)
        val (ex, ey) = squareCenter(move.to)
        val angle = atan2((ey - sy).toDouble(), (ex - sx).toDouble())
        val cosA = cos(angle).toFloat()
        val sinA = sin(angle).toFloat()

        val headLen = (sqSize * 0.28f).coerceIn(13f, 34f)
        val headHalfW = (sqSize * 0.15f).coerceIn(7f, 20f)
        val alpha = (prefs.arrowOpacity * 175).toInt().coerceIn(50, 190)
        val red = Color.argb(alpha, 248, 113, 113)

        threatPaint.color = red
        threatPaint.strokeWidth = (sqSize * 0.08f).coerceIn(4f, 12f)
        canvas.drawLine(
            sx + cosA * sqSize * 0.16f,
            sy + sinA * sqSize * 0.16f,
            ex - cosA * headLen * 0.75f,
            ey - sinA * headLen * 0.75f,
            threatPaint
        )
        drawChevronHead(canvas, ex, ey, cosA, sinA, headLen, headHalfW, red, withShadow = false)
    }

    private fun drawAlternativeArrow(
        canvas: Canvas,
        rec: EngineMoveRecommendation,
        sqSize: Float,
        rankIndex: Int
    ) {
        val (fx, fy) = squareCenter(rec.move.from)
        val (tx, ty) = squareCenter(rec.move.to)
        val angle = atan2((ty - fy).toDouble(), (tx - fx).toDouble())
        val cosA = cos(angle).toFloat()
        val sinA = sin(angle).toFloat()

        val alpha = if (rankIndex == 2) 125 else 85
        val altColor = Color.argb(alpha, 147, 197, 253) // Soft Sky Blue
        val shaftW = (sqSize * 0.082f).coerceIn(4f, 12f)
        val headLen = (sqSize * 0.25f).coerceIn(12f, 30f)
        val headHalfW = (sqSize * 0.14f).coerceIn(7f, 18f)

        shaftPaint.color = altColor
        shaftPaint.strokeWidth = shaftW
        canvas.drawLine(
            fx + cosA * sqSize * 0.15f,
            fy + sinA * sqSize * 0.15f,
            tx - cosA * headLen * 0.7f,
            ty - sinA * headLen * 0.7f,
            shaftPaint
        )
        drawChevronHead(canvas, tx, ty, cosA, sinA, headLen, headHalfW, altColor, withShadow = false)
    }

    private fun colorForEngine(source: EngineSource): Int = when (source) {
        EngineSource.MAIA_ELO_1 -> Color.parseColor("#34D399")
        EngineSource.MAIA_ELO_2 -> Color.parseColor("#FB923C")
        EngineSource.STOCKFISH -> Color.parseColor("#60A5FA")
    }

    private fun squareCenter(sq: Square): Pair<Float, Float> {
        val (row, col) = ChessBoard.squareToVisualRowCol(sq, isFlipped)
        val sqW = boardRect.width() / 8f
        val sqH = boardRect.height() / 8f
        return (boardRect.left + (col + 0.5f) * sqW) to (boardRect.top + (row + 0.5f) * sqH)
    }

    private fun drawSleekArrow(
        canvas: Canvas,
        rec: EngineMoveRecommendation,
        lateralOffset: Float,
        sqSize: Float
    ) {
        val (fx, fy) = squareCenter(rec.move.from)
        val (tx, ty) = squareCenter(rec.move.to)
        val dx = tx - fx
        val dy = ty - fy
        val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)
        val perpX = -dy / dist * lateralOffset
        val perpY = dx / dist * lateralOffset

        val baseColor = colorForEngine(rec.source)
        val alpha = (prefs.arrowOpacity.coerceIn(0.30f, 1f) * 218).toInt().coerceIn(60, 235)
        val mainColor = Color.argb(alpha, Color.red(baseColor), Color.green(baseColor), Color.blue(baseColor))
        val glowColor = Color.argb((alpha * 0.20f).toInt(), Color.red(baseColor), Color.green(baseColor), Color.blue(baseColor))

        val shaftW = (sqSize * 0.12f).coerceIn(6f, 18f)
        val headLen = (sqSize * 0.34f).coerceIn(16f, 44f)
        val headHalfW = (sqSize * 0.195f).coerceIn(9f, 26f)

        val df = abs(rec.move.to.file - rec.move.from.file)
        val dr = abs(rec.move.to.rank - rec.move.from.rank)
        val isKnight = (df == 1 && dr == 2) || (df == 2 && dr == 1)

        val sx = fx + perpX
        val sy = fy + perpY
        val ex = tx + perpX
        val ey = ty + perpY

        if (isKnight) {
            val cx = if (df == 1) sx else ex
            val cy = if (df == 1) ey else sy
            val tipAngle = atan2((ey - cy).toDouble(), (ex - cx).toDouble())
            val cosA = cos(tipAngle).toFloat()
            val sinA = sin(tipAngle).toFloat()
            val endLineX = ex - cosA * (headLen * 0.68f)
            val endLineY = ey - sinA * (headLen * 0.68f)

            arrowPath.reset()
            arrowPath.moveTo(sx, sy)
            arrowPath.quadTo(cx, cy, endLineX, endLineY)

            drawStyledPath(canvas, arrowPath, shaftW, mainColor, glowColor)
            drawChevronHead(canvas, ex, ey, cosA, sinA, headLen, headHalfW, mainColor, withShadow = true)
        } else {
            val angle = atan2((ey - sy).toDouble(), (ex - sx).toDouble())
            val cosA = cos(angle).toFloat()
            val sinA = sin(angle).toFloat()
            val startTrim = (sqSize * 0.14f).coerceAtMost(dist * 0.2f)
            val lineStartX = sx + cosA * startTrim
            val lineStartY = sy + sinA * startTrim
            val lineEndX = ex - cosA * (headLen * 0.68f)
            val lineEndY = ey - sinA * (headLen * 0.68f)

            arrowPath.reset()
            arrowPath.moveTo(lineStartX, lineStartY)
            arrowPath.lineTo(lineEndX, lineEndY)

            drawStyledPath(canvas, arrowPath, shaftW, mainColor, glowColor)
            drawChevronHead(canvas, ex, ey, cosA, sinA, headLen, headHalfW, mainColor, withShadow = true)
        }
    }

    private fun drawStyledPath(
        canvas: Canvas,
        path: Path,
        shaftW: Float,
        mainColor: Int,
        glowColor: Int
    ) {
        shadowPaint.strokeWidth = shaftW + 5f
        canvas.save()
        canvas.translate(0f, 3f)
        canvas.drawPath(path, shadowPaint)
        canvas.restore()

        glowPaint.color = glowColor
        glowPaint.strokeWidth = shaftW + 10f
        canvas.drawPath(path, glowPaint)

        shaftPaint.color = mainColor
        shaftPaint.strokeWidth = shaftW
        canvas.drawPath(path, shaftPaint)
    }

    private fun drawChevronHead(
        canvas: Canvas,
        tipX: Float,
        tipY: Float,
        cosA: Float,
        sinA: Float,
        len: Float,
        halfW: Float,
        color: Int,
        withShadow: Boolean
    ) {
        val bx = tipX - cosA * len
        val by = tipY - sinA * len
        val notchX = tipX - cosA * (len * 0.72f)
        val notchY = tipY - sinA * (len * 0.72f)
        val p1x = bx - sinA * halfW
        val p1y = by + cosA * halfW
        val p2x = bx + sinA * halfW
        val p2y = by - cosA * halfW

        headPath.reset()
        headPath.moveTo(tipX, tipY)
        headPath.lineTo(p1x, p1y)
        headPath.lineTo(notchX, notchY)
        headPath.lineTo(p2x, p2y)
        headPath.close()

        if (withShadow) {
            canvas.save()
            canvas.translate(0f, 3f)
            canvas.drawPath(headPath, headShadowPaint)
            canvas.restore()
        }

        headPaint.color = color
        canvas.drawPath(headPath, headPaint)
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
        val alpha = (prefs.arrowOpacity * 242).toInt().coerceIn(85, 255)
        recs.forEachIndexed { idx, rec ->
            val cx = startX + idx * spacing
            dotPaint.color = Color.argb(alpha, 10, 15, 28)
            canvas.drawCircle(cx, endY, r + 3f, dotPaint)
            val c = colorForEngine(rec.source)
            dotPaint.color = Color.argb(alpha, Color.red(c), Color.green(c), Color.blue(c))
            canvas.drawCircle(cx, endY, r, dotPaint)
        }
    }

    private fun drawGroupBadge(
        canvas: Canvas,
        tx: Float,
        ty: Float,
        sqSize: Float,
        group: List<EngineMoveRecommendation>
    ) {
        badgeTextPaint.textSize = (sqSize * 0.20f).coerceIn(15f, 26f)
        val dotR = (badgeTextPaint.textSize * 0.26f).coerceIn(4f, 7f)
        val itemGap = sqSize * 0.10f
        val dotTextGap = dotR * 1.4f
        val padH = sqSize * 0.14f
        val padV = sqSize * 0.09f

        var contentW = 0f
        group.forEachIndexed { i, rec ->
            contentW += dotR * 2f + dotTextGap + badgeTextPaint.measureText(rec.tagText)
            if (i < group.lastIndex) contentW += itemGap
        }

        val pillW = contentW + padH * 2f
        val pillH = badgeTextPaint.textSize + padV * 2f
        val cx = tx.coerceIn(boardRect.left + pillW / 2f + 2f, (boardRect.right - pillW / 2f - 2f).coerceAtLeast(boardRect.left + pillW / 2f))
        val cy = (ty - sqSize * 0.56f).coerceAtLeast(boardRect.top + pillH / 2f + 2f)

        val rect = RectF(cx - pillW / 2f, cy - pillH / 2f, cx + pillW / 2f, cy + pillH / 2f)
        canvas.drawRoundRect(rect, pillH / 2f, pillH / 2f, badgeBgPaint)
        canvas.drawRoundRect(rect, pillH / 2f, pillH / 2f, badgeBorderPaint)

        var x = rect.left + padH
        val textBaseline = cy + badgeTextPaint.textSize * 0.34f
        group.forEachIndexed { i, rec ->
            dotPaint.color = colorForEngine(rec.source)
            canvas.drawCircle(x + dotR, cy, dotR, dotPaint)
            x += dotR * 2f + dotTextGap
            canvas.drawText(rec.tagText, x, textBaseline, badgeTextPaint)
            x += badgeTextPaint.measureText(rec.tagText)
            if (i < group.lastIndex) x += itemGap
        }
    }

    private fun computeWhiteEvalRatio(cp: Int?, mate: Int?): Float {
        if (mate != null) {
            return if (mate > 0) 0.96f else 0.04f
        }
        if (cp == null) return 0.5f
        // Smooth Lichess/Chess.com logistic win-chance curve
        val win = 0.5 + 0.5 * (2.0 / (1.0 + exp(-0.00368208 * cp)) - 1.0)
        return win.toFloat().coerceIn(0.04f, 0.96f)
    }
}
