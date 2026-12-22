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
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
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
    INACCURACY("?!", "Risky", "#F7C631"),
    MISTAKE("?", "Weak", "#E6912C"),
    BLUNDER("??", "Blunder", "#CA3431")
}

private data class LiveMoveBadge(
    val targetSquare: Square,
    val tier: MoveBadgeTier,
    val deltaPawns: Float?
)

private data class PreMovePreviewItem(
    val uci: String,
    val tier: MoveBadgeTier,
    val evalLabel: String
)

private data class WebHudUiState(
    val prefs: OverlayPreferences = OverlayPreferences(),
    val site: String = "Chess.com",
    val turnLabel: String = "W",
    val turnSource: String = "",
    val evalScore: String = "0.0",
    val whiteWinPct: Int = 50,
    val accuracyPct: Int = 0,
    val moveCount: Int = 0,
    val openingName: String = "Starting Position",
    val arrowsEnabled: Boolean = true,
    val myTurnOnly: Boolean = false,
    val showMultiPv: Boolean = true,
    val showMoveBadges: Boolean = true,
    val manualTurnOverride: com.maiaoverlay.chess.Color? = null,
    val isFlipped: Boolean = false,
    val isPanelOpen: Boolean = false,
    val lastBadge: LiveMoveBadge? = null,
    val preMovePreviews: List<PreMovePreviewItem> = emptyList()
)

/**
 * MaiaOverlay v13.1 — Material 3 Floating Side Dock + Pre-Move Classification Preview.
 *
 * Fixes status-bar overlap by removing the cramped top bar and moving all controls to a
 * sleek, Material 3 floating side dock & glass customization drawer with 44dp+ touch targets.
 * Displays move quality previews (★ Best, ✓ Good, ?! Risky) BEFORE you move as well as
 * colorful post-move badges and an always-visible Chess.com/Lichess animated Evaluation Bar.
 */
class WebChessActivity : ComponentActivity() {

    private lateinit var prefsRepo: PreferencesRepository
    private lateinit var modelManager: ModelManager
    private lateinit var engineCoordinator: EngineCoordinator
    private val gameReview = GameReviewTracker()

    private lateinit var webView: WebView
    private lateinit var arrowCanvas: WebBoardArrowView

    private var hudState by mutableStateOf(WebHudUiState())

    @Volatile
    private var currentPrefs: OverlayPreferences = OverlayPreferences()
    private var lastBoard: ChessBoard? = null
    private var lastAnalysis: AnalysisResult = AnalysisResult()
    private var lastFen: String = ""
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

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Respect system status & navigation bar insets so nothing overlaps the clock or battery!
        WindowCompat.setDecorFitsSystemWindows(window, true)
        @Suppress("DEPRECATION")
        window.statusBarColor = Color.parseColor("#0B1120")

        prefsRepo = PreferencesRepository(applicationContext)
        modelManager = ModelManager(applicationContext)
        engineCoordinator = EngineCoordinator(applicationContext, modelManager, lifecycleScope)

        val startUrl = intent.getStringExtra(EXTRA_START_URL) ?: URL_CHESS_COM

        val rootContainer = FrameLayout(this).apply {
            setBackgroundColor(Color.parseColor("#0B1120"))
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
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

        val composeHud = ComposeView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            setContent {
                MaterialTheme(
                    colorScheme = darkColorScheme(
                        primary = ComposeColor(0xFF38BDF8),
                        secondary = ComposeColor(0xFF34D399),
                        surface = ComposeColor(0xFF0F172A),
                        background = ComposeColor(0xFF0B1120)
                    )
                ) {
                    WebStudioHudOverlay(
                        state = hudState,
                        onBack = { finish() },
                        onLoadSite = { url -> resetStateAndLoad(url) },
                        onToggleArrows = {
                            val next = !hudState.arrowsEnabled
                            hudState = hudState.copy(arrowsEnabled = next)
                            updateArrowCanvasVisibility()
                        },
                        onTogglePanel = {
                            hudState = hudState.copy(isPanelOpen = !hudState.isPanelOpen)
                        },
                        onSelectSpeed = { selectSpeedPreset(it) },
                        onToggleTurnOverride = { cycleTurnOverride() },
                        onToggleMyTurn = {
                            hudState = hudState.copy(myTurnOnly = !hudState.myTurnOnly)
                            updateArrowCanvasVisibility()
                        },
                        onToggleFlip = {
                            val nf = !hudState.isFlipped
                            lastPlayerIsWhite = !nf
                            hudState = hudState.copy(isFlipped = nf)
                            arrowCanvas.updateFlip(nf)
                            updateArrowCanvasVisibility()
                        },
                        onForceSync = {
                            lastFen = ""
                            hudState = hudState.copy(manualTurnOverride = null)
                            injectDomObserverJs()
                            webView.evaluateJavascript("if (window.__maiaForceTick) window.__maiaForceTick();", null)
                        },
                        onElo1Change = { elo ->
                            currentPrefs = currentPrefs.copy(maiaElo1 = elo)
                            hudState = hudState.copy(prefs = currentPrefs)
                        },
                        onElo2Change = { elo ->
                            currentPrefs = currentPrefs.copy(maiaElo2 = elo)
                            hudState = hudState.copy(prefs = currentPrefs)
                        },
                        onEloCommit = { saveElosAndReanalyze() },
                        onDepthChange = { depth ->
                            currentPrefs = currentPrefs.copy(stockfishDepth = depth)
                            hudState = hudState.copy(prefs = currentPrefs)
                        },
                        onDepthCommit = { saveDepthAndReanalyze() },
                        onOpacityChange = { op ->
                            currentPrefs = currentPrefs.copy(arrowOpacity = op)
                            hudState = hudState.copy(prefs = currentPrefs)
                            pushCanvasState()
                        },
                        onOpacityCommit = {
                            lifecycleScope.launch { prefsRepo.setArrowOpacity(currentPrefs.arrowOpacity) }
                        },
                        onTogglePref = { updater ->
                            currentPrefs = updater(currentPrefs)
                            hudState = hudState.copy(prefs = currentPrefs)
                            persistVisibilityAndRedraw()
                        },
                        onToggleMultiPv = {
                            hudState = hudState.copy(showMultiPv = !hudState.showMultiPv)
                            pushCanvasState()
                        },
                        onToggleMoveBadges = {
                            hudState = hudState.copy(showMoveBadges = !hudState.showMoveBadges)
                            pushCanvasState()
                        },
                        onShowReview = { showReviewToast() },
                        onCopyPgn = { copyPgnToClipboard() }
                    )
                }
            }
        }

        rootContainer.addView(webView)
        rootContainer.addView(arrowCanvas)
        rootContainer.addView(composeHud)
        setContentView(rootContainer)

        lifecycleScope.launch {
            currentPrefs = prefsRepo.preferencesFlow.first()
            hudState = hudState.copy(prefs = currentPrefs)
            modelManager.refreshStatus()
            engineCoordinator.initializeEngines()
        }

        lifecycleScope.launch {
            engineCoordinator.analysisResult.collect { res ->
                lastAnalysis = res
                handleIncomingEvaluation(res)
                pushCanvasState()
                updateHudFromAnalysis(res)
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
        } else if (prevEvalWhiteCp == null) {
            prevEvalWhiteCp = newCp
        }
    }

    private fun buildPreMovePreviews(res: AnalysisResult): List<PreMovePreviewItem> {
        val list = ArrayList<PreMovePreviewItem>(3)
        val bestSf = res.stockfish
        val sideWhite = lastBoard?.sideToMove != com.maiaoverlay.chess.Color.BLACK
        val bestCp = bestSf?.centipawns

        if (bestSf != null) {
            list.add(
                PreMovePreviewItem(
                    uci = bestSf.move.toUci(),
                    tier = MoveBadgeTier.BEST,
                    evalLabel = bestSf.tagText
                )
            )
        }
        res.altStockfishMoves.forEach { alt ->
            val altCp = alt.centipawns
            val tier = if (bestCp != null && altCp != null) {
                val diff = if (sideWhite) (bestCp - altCp) else (altCp - bestCp)
                when {
                    diff <= 45 -> MoveBadgeTier.GOOD
                    diff <= 120 -> MoveBadgeTier.INACCURACY
                    else -> MoveBadgeTier.MISTAKE
                }
            } else {
                MoveBadgeTier.GOOD
            }
            list.add(PreMovePreviewItem(alt.move.toUci(), tier, alt.tagText))
        }
        if (list.isEmpty()) {
            res.maia1?.let {
                list.add(PreMovePreviewItem(it.move.toUci(), MoveBadgeTier.GOOD, it.tagText))
            }
        }
        return list.take(3)
    }

    private fun updateHudFromAnalysis(res: AnalysisResult) {
        val summary = gameReview.summary()
        val previews = buildPreMovePreviews(res)
        hudState = hudState.copy(
            evalScore = formatEvalText(res),
            whiteWinPct = computeWhiteWinPct(res.evalWhiteCp, res.evalWhiteMate),
            accuracyPct = summary.estimatedAccuracyPct,
            moveCount = summary.moveCount,
            lastBadge = activeMoveBadge,
            preMovePreviews = previews
        )
    }

    private fun pushCanvasState() {
        arrowCanvas.updateVisualState(
            res = lastAnalysis,
            p = currentPrefs,
            multiPv = hudState.showMultiPv,
            moveBadge = if (hudState.showMoveBadges) activeMoveBadge else null,
            hanging = hangingSquares,
            sideIsWhite = lastBoard?.sideToMove != com.maiaoverlay.chess.Color.BLACK
        )
    }

    private fun resetStateAndLoad(url: String) {
        lastFen = ""
        lastBoard = null
        lastOpeningName = null
        lastMoveToSquare = null
        activeMoveBadge = null
        prevEvalWhiteCp = null
        pendingBadgeEval = false
        hangingSquares = emptySet()
        historyBuffer.clear()
        gameReview.reset()
        hudState = hudState.copy(
            manualTurnOverride = null,
            openingName = "Starting Position",
            lastBadge = null,
            preMovePreviews = emptyList(),
            moveCount = 0,
            accuracyPct = 0,
            evalScore = "0.0",
            whiteWinPct = 50,
            isPanelOpen = false
        )
        webView.loadUrl(url)
    }

    private fun cycleTurnOverride() {
        val currentSide = lastBoard?.sideToMove ?: com.maiaoverlay.chess.Color.WHITE
        val next = if (hudState.manualTurnOverride == null) {
            if (currentSide == com.maiaoverlay.chess.Color.WHITE) com.maiaoverlay.chess.Color.BLACK else com.maiaoverlay.chess.Color.WHITE
        } else {
            null
        }
        hudState = hudState.copy(manualTurnOverride = next)
        val base = lastBoard ?: return
        val effective = next?.let { base.withSideToMove(it) } ?: base
        lastBoard = effective
        hangingSquares = TacticalScanner.findHangingOpponentSquares(effective)
        updateArrowCanvasVisibility()
        pushCanvasState()
        engineCoordinator.analyzePosition(effective, historyBuffer.toList(), currentPrefs)
    }

    private fun selectSpeedPreset(preset: SpeedPreset) {
        currentPrefs = currentPrefs.copy(
            speedPreset = preset,
            stockfishDepth = if (preset == SpeedPreset.AUTO) currentPrefs.stockfishDepth else preset.sfDepth,
            stockfishMoveTimeMs = if (preset == SpeedPreset.AUTO) currentPrefs.stockfishMoveTimeMs else preset.sfMoveTimeMs
        )
        hudState = hudState.copy(prefs = currentPrefs)
        lifecycleScope.launch { prefsRepo.setSpeedPreset(preset) }
        reanalyzeCurrentPosition()
    }

    private fun saveElosAndReanalyze() {
        lifecycleScope.launch { prefsRepo.setMaiaElos(currentPrefs.maiaElo1, currentPrefs.maiaElo2) }
        reanalyzeCurrentPosition()
    }

    private fun saveDepthAndReanalyze() {
        lifecycleScope.launch {
            prefsRepo.setStockfishConfig(
                depth = currentPrefs.stockfishDepth,
                moveTimeMs = currentPrefs.stockfishMoveTimeMs,
                useMoveTime = currentPrefs.useStockfishMoveTime
            )
        }
        reanalyzeCurrentPosition()
    }

    private fun persistVisibilityAndRedraw() {
        pushCanvasState()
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

    private fun showReviewToast() {
        val s = gameReview.summary()
        Toast.makeText(
            this,
            "Accuracy: ${s.estimatedAccuracyPct}% (${s.moveCount} moves • ★${s.best} ✓${s.good} ?!${s.inaccuracy} ?${s.mistake} ??${s.blunder})",
            Toast.LENGTH_LONG
        ).show()
    }

    private fun copyPgnToClipboard() {
        val pgn = gameReview.exportPgn()
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("MaiaOverlay PGN", pgn))
        Toast.makeText(this, "PGN copied (${gameReview.getUciMoves().size} moves)", Toast.LENGTH_SHORT).show()
    }

    private fun updateArrowCanvasVisibility() {
        val board = lastBoard
        val isMyTurn = if (!hudState.myTurnOnly || board == null) {
            true
        } else {
            val wantColor = if (lastPlayerIsWhite) com.maiaoverlay.chess.Color.WHITE else com.maiaoverlay.chess.Color.BLACK
            board.sideToMove == wantColor
        }
        arrowCanvas.visibility = if (hudState.arrowsEnabled && isMyTurn) View.VISIBLE else View.INVISIBLE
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
                    lastPlayerIsWhite = playerIsWhite
                    arrowCanvas.updateGeometry(boardRect, flipped)
                    if (hudState.isFlipped != flipped) {
                        hudState = hudState.copy(isFlipped = flipped)
                    }
                }

                if (fen != lastFen) {
                    val parsedRaw = try {
                        ChessBoard.fromFen(fen)
                    } catch (_: Exception) {
                        null
                    } ?: return

                    val prevBoard = lastBoard
                    val parsed = hudState.manualTurnOverride?.let { parsedRaw.withSideToMove(it) } ?: parsedRaw

                    // Auto-clear on new game or checkmate/stalemate
                    val legalNow = MoveGenerator.generateLegalMoves(parsed)
                    if (samePiecePlacement(parsed, ChessBoard.startingPosition())) {
                        gameReview.reset()
                        lastOpeningName = null
                        activeMoveBadge = null
                        lastMoveToSquare = null
                        prevEvalWhiteCp = 25
                        pendingBadgeEval = false
                    } else if (legalNow.isEmpty()) {
                        activeMoveBadge = null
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
                    hangingSquares = TacticalScanner.findHangingOpponentSquares(parsed)
                    historyBuffer.addLast(parsed)
                    while (historyBuffer.size > 16) historyBuffer.removeFirst()

                    val turnLabel = if (parsed.sideToMove == com.maiaoverlay.chess.Color.WHITE) "W" else "B"
                    runOnUiThread {
                        hudState = hudState.copy(
                            site = site,
                            turnLabel = turnLabel,
                            turnSource = turnSrc,
                            openingName = lastOpeningName ?: "Live Game",
                            lastBadge = activeMoveBadge
                        )
                        updateArrowCanvasVisibility()
                        pushCanvasState()
                    }

                    if (legalNow.isNotEmpty()) {
                        engineCoordinator.analyzePosition(parsed, historyBuffer.toList(), currentPrefs)
                    } else {
                        engineCoordinator.clearAnalysis()
                    }
                }
            } catch (_: Exception) {
            }
        }
    }

    private fun formatEvalText(res: AnalysisResult): String {
        val mate = res.evalWhiteMate
        if (mate != null) return if (mate > 0) "M$mate" else "-M${abs(mate)}"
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
                if (!side && diffSide) { side = diffSide; src = 'Diff'; }
                if (!side) { side = window.__maiaLastSide || 'w'; src = window.__maiaLastSrc || 'Init'; }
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WebStudioHudOverlay(
    state: WebHudUiState,
    onBack: () -> Unit,
    onLoadSite: (String) -> Unit,
    onToggleArrows: () -> Unit,
    onTogglePanel: () -> Unit,
    onSelectSpeed: (SpeedPreset) -> Unit,
    onToggleTurnOverride: () -> Unit,
    onToggleMyTurn: () -> Unit,
    onToggleFlip: () -> Unit,
    onForceSync: () -> Unit,
    onElo1Change: (Int) -> Unit,
    onElo2Change: (Int) -> Unit,
    onEloCommit: () -> Unit,
    onDepthChange: (Int) -> Unit,
    onDepthCommit: () -> Unit,
    onOpacityChange: (Float) -> Unit,
    onOpacityCommit: () -> Unit,
    onTogglePref: ((OverlayPreferences) -> OverlayPreferences) -> Unit,
    onToggleMultiPv: () -> Unit,
    onToggleMoveBadges: () -> Unit,
    onShowReview: () -> Unit,
    onCopyPgn: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(12.dp)
    ) {
        // Sleek Floating Bottom-Right Glass Dock (zero status-bar overlap, large touch targets!)
        Column(
            modifier = Modifier.align(Alignment.BottomEnd),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Pre-Move Preview Strip (shows move quality BEFORE you play!)
            if (state.preMovePreviews.isNotEmpty() && state.arrowsEnabled) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ComposeColor(0xE60F172A),
                    border = BorderStroke(1.dp, ComposeColor(0xFF334155)),
                    shadowElevation = 6.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        state.preMovePreviews.forEach { item ->
                            val badgeColor = ComposeColor(Color.parseColor(item.tier.colorHex))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = badgeColor.copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.7f))
                            ) {
                                Text(
                                    text = "${item.tier.symbol} ${item.uci} ${item.evalLabel}",
                                    color = ComposeColor.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Main Compact Side/Bottom Control Pill
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = ComposeColor(0xEC0F172A),
                border = BorderStroke(1.dp, ComposeColor(0xFF38BDF8).copy(alpha = 0.45f)),
                shadowElevation = 10.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Eval + Win% Meter Button (opens Studio Drawer)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ComposeColor(0xFF1E293B),
                        modifier = Modifier.clickable { onTogglePanel() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (state.turnLabel == "W") ComposeColor(0xFFF8FAFC) else ComposeColor(0xFF64748B))
                            )
                            Text(
                                text = "${state.evalScore} • ${state.whiteWinPct}%",
                                color = ComposeColor(0xFF38BDF8),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Arrows Quick Toggle (large 40dp touch target)
                    IconButton(
                        onClick = onToggleArrows,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(if (state.arrowsEnabled) ComposeColor(0xFF059669) else ComposeColor(0xFF334155))
                    ) {
                        Icon(
                            imageVector = if (state.arrowsEnabled) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                            contentDescription = "Toggle Arrows",
                            tint = ComposeColor.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Studio Customization Drawer Button (large 40dp touch target)
                    IconButton(
                        onClick = onTogglePanel,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(ComposeColor(0xFF6D28D9))
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Maia Studio",
                            tint = ComposeColor.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Modern Material 3 Right-Side Glass Customization Drawer
        AnimatedVisibility(
            visible = state.isPanelOpen,
            enter = slideInHorizontally(initialOffsetX = { it }) + fadeIn(),
            exit = slideOutHorizontally(targetOffsetX = { it }) + fadeOut(),
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = ComposeColor(0xF20F172A),
                border = BorderStroke(1.dp, ComposeColor(0xFF334155)),
                shadowElevation = 14.dp,
                modifier = Modifier
                    .widthIn(min = 286.dp, max = 320.dp)
                    .padding(bottom = 64.dp)
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Drawer Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = ComposeColor.White)
                        }
                        Column(modifier = Modifier.weight(1f).padding(horizontal = 4.dp)) {
                            Text(
                                text = "Maia Studio v13.1",
                                color = ComposeColor.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${state.site} • Turn ${state.turnLabel} ${if (state.turnSource.isNotEmpty()) "(${state.turnSource})" else ""}",
                                color = ComposeColor(0xFF38BDF8),
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = onTogglePanel, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close", tint = ComposeColor(0xFFCBD5E1))
                        }
                    }

                    // Site Switcher + Opening Info
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { onLoadSite(WebChessActivity.URL_CHESS_COM) },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = ComposeColor(0xFF15803D),
                                contentColor = ComposeColor.White
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f).height(36.dp)
                        ) { Text("Chess.com", fontSize = 12.sp, fontWeight = FontWeight.Bold) }

                        FilledTonalButton(
                            onClick = { onLoadSite(WebChessActivity.URL_LICHESS) },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = ComposeColor(0xFF1D4ED8),
                                contentColor = ComposeColor.White
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f).height(36.dp)
                        ) { Text("Lichess", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                    }

                    // Opening & Accuracy Banner
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ComposeColor(0x3314A5E9),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val accText = if (state.moveCount >= 2) " • Acc ${state.accuracyPct}%" else ""
                        Text(
                            text = "${state.openingName}$accText",
                            color = ComposeColor(0xFF7DD3FC),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }

                    // Speed Profile Chips
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SpeedPreset.entries.forEach { preset ->
                            val selected = state.prefs.speedPreset == preset
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectSpeed(preset) },
                                label = { Text(preset.shortLabel, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ComposeColor(0xFF0284C7),
                                    selectedLabelColor = ComposeColor.White
                                ),
                                modifier = Modifier.weight(1f).height(32.dp)
                            )
                        }
                    }

                    // Turn / My Turn / Flip / Sync Quick Row
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val turnText = when (state.manualTurnOverride) {
                            com.maiaoverlay.chess.Color.WHITE -> "Turn: W*"
                            com.maiaoverlay.chess.Color.BLACK -> "Turn: B*"
                            null -> "Turn: Auto"
                        }
                        StudioChip(turnText, state.manualTurnOverride != null, ComposeColor(0xFFB45309), onToggleTurnOverride)
                        StudioChip(if (state.myTurnOnly) "My Turn: ON" else "My Turn", state.myTurnOnly, ComposeColor(0xFF059669), onToggleMyTurn)
                        StudioChip(if (state.isFlipped) "Flip: B" else "Flip: W", state.isFlipped, ComposeColor(0xFF475569), onToggleFlip)
                        StudioChip("Sync", true, ComposeColor(0xFF2563EB), onForceSync)
                    }

                    HorizontalDivider(color = ComposeColor(0xFF1E293B))

                    // Instant Sliders (Material 3)
                    StudioSlider(
                        label = "Maia ELO 1 (Emerald): ${state.prefs.maiaElo1}",
                        accent = ComposeColor(0xFF34D399),
                        value = state.prefs.maiaElo1.toFloat(),
                        range = 600f..2600f,
                        steps = 39,
                        onValueChange = { onElo1Change((it / 50f).roundToInt() * 50) },
                        onFinished = onEloCommit
                    )
                    StudioSlider(
                        label = "Maia ELO 2 (Amber): ${state.prefs.maiaElo2}",
                        accent = ComposeColor(0xFFFB923C),
                        value = state.prefs.maiaElo2.toFloat(),
                        range = 600f..2600f,
                        steps = 39,
                        onValueChange = { onElo2Change((it / 50f).roundToInt() * 50) },
                        onFinished = onEloCommit
                    )
                    StudioSlider(
                        label = "Stockfish Depth (Blue): ${state.prefs.stockfishDepth}",
                        accent = ComposeColor(0xFF60A5FA),
                        value = state.prefs.stockfishDepth.toFloat(),
                        range = 6f..22f,
                        steps = 15,
                        onValueChange = { onDepthChange(it.roundToInt()) },
                        onFinished = onDepthCommit
                    )
                    StudioSlider(
                        label = "Arrow Opacity: ${(state.prefs.arrowOpacity * 100f).roundToInt()}%",
                        accent = ComposeColor(0xFFCBD5E1),
                        value = state.prefs.arrowOpacity,
                        range = 0.30f..1.0f,
                        steps = 0,
                        onValueChange = onOpacityChange,
                        onFinished = onOpacityCommit
                    )

                    HorizontalDivider(color = ComposeColor(0xFF1E293B))

                    // Visual Feature Toggles
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StudioChip("M1", state.prefs.showMaia1, ComposeColor(0xFF059669)) { onTogglePref { it.copy(showMaia1 = !it.showMaia1) } }
                        StudioChip("M2", state.prefs.showMaia2, ComposeColor(0xFFD97706)) { onTogglePref { it.copy(showMaia2 = !it.showMaia2) } }
                        StudioChip("SF", state.prefs.showStockfish, ComposeColor(0xFF2563EB)) { onTogglePref { it.copy(showStockfish = !it.showStockfish) } }
                        StudioChip("Top-3", state.showMultiPv, ComposeColor(0xFF0284C7), onToggleMultiPv)
                        StudioChip("Badges", state.showMoveBadges, ComposeColor(0xFF81B64C), onToggleMoveBadges)
                        StudioChip("Threat", state.prefs.showThreatArrow, ComposeColor(0xFFDC2626)) { onTogglePref { it.copy(showThreatArrow = !it.showThreatArrow) } }
                        StudioChip("Hang", state.prefs.showHangingPieces, ComposeColor(0xFFEA580C)) { onTogglePref { it.copy(showHangingPieces = !it.showHangingPieces) } }
                        StudioChip("Tags", state.prefs.showEvalTags, ComposeColor(0xFF475569)) { onTogglePref { it.copy(showEvalTags = !it.showEvalTags) } }
                        StudioChip("Eval Bar", state.prefs.showEvalBar, ComposeColor(0xFF475569)) { onTogglePref { it.copy(showEvalBar = !it.showEvalBar) } }
                        StudioChip("Dots", state.prefs.stealthDotMode, ComposeColor(0xFF7C3AED)) { onTogglePref { it.copy(stealthDotMode = !it.stealthDotMode) } }
                    }

                    // Review % & Copy PGN Actions
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = onShowReview,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = ComposeColor(0xFF0F766E),
                                contentColor = ComposeColor.White
                            ),
                            modifier = Modifier.weight(1f).height(36.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Review %", fontSize = 12.sp)
                        }
                        FilledTonalButton(
                            onClick = onCopyPgn,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = ComposeColor(0xFF3730A3),
                                contentColor = ComposeColor.White
                            ),
                            modifier = Modifier.weight(1f).height(36.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Copy PGN", fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioChip(
    label: String,
    active: Boolean,
    activeColor: ComposeColor,
    onClick: () -> Unit
) {
    FilterChip(
        selected = active,
        onClick = onClick,
        label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = activeColor,
            selectedLabelColor = ComposeColor.White,
            containerColor = ComposeColor(0xFF1E293B),
            labelColor = ComposeColor(0xFF94A3B8)
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = active,
            borderColor = ComposeColor(0xFF334155),
            selectedBorderColor = ComposeColor.White.copy(alpha = 0.35f)
        ),
        modifier = Modifier.height(32.dp)
    )
}

@Composable
private fun StudioSlider(
    label: String,
    accent: ComposeColor,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    onValueChange: (Float) -> Unit,
    onFinished: () -> Unit
) {
    Column {
        Text(
            text = label,
            color = accent,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold
        )
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            onValueChangeFinished = onFinished,
            valueRange = range,
            steps = steps,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = ComposeColor(0xFF1E293B)
            ),
            modifier = Modifier.height(28.dp)
        )
    }
}

/**
 * MaiaOverlay v13.1 Canvas:
 * - Always-visible Chess.com / Lichess animated Evaluation Bar with Points & Center Tick.
 * - Pre-Move Quality Badges on recommended arrows BEFORE you play (★ Best, ✓ Good, ?! Risky).
 * - Post-Move Chess.com-style colored circular badges (!!, !, B, ★, ✓, ?!, ?, ??).
 * - Multi-PV Top-3 Arrows, Threat Arrow, & Hanging Piece Rings.
 */
private class WebBoardArrowView(context: Context) : View(context) {
    private var boardRect = Rect()
    private var isFlipped = false
    private var analysis = AnalysisResult()
    private var prefs = OverlayPreferences()
    private var showMultiPv = true
    private var liveBadge: LiveMoveBadge? = null
    private var hangingSquares: Set<Int> = emptySet()
    private var sideIsWhite: Boolean = true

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
        color = Color.argb(236, 15, 23, 42)
    }
    private val badgeBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
        color = Color.argb(190, 71, 85, 105)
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
        sideIsWhite: Boolean
    ) {
        analysis = res
        prefs = p
        showMultiPv = multiPv
        liveBadge = moveBadge
        hangingSquares = hanging
        this.sideIsWhite = sideIsWhite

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

        // 1. Always-visible Chess.com / Lichess animated Evaluation Bar
        if (prefs.showEvalBar) {
            drawChessComLichessEvalBar(canvas, sqSize)
        }

        // 2. Hanging Piece Rings
        if (prefs.showHangingPieces && hangingSquares.isNotEmpty()) {
            drawHangingHighlights(canvas, sqW, sqH)
        }

        // 3. Opponent Threat Arrow
        if (prefs.showThreatArrow && analysis.threatMove != null && !prefs.stealthDotMode) {
            drawThreatArrow(canvas, analysis.threatMove!!, sqSize)
        }

        // 4. Multi-PV Alternative Arrows (#2, #3) with Pre-Move Quality Tags
        if (showMultiPv && prefs.showStockfish && !prefs.stealthDotMode && analysis.altStockfishMoves.isNotEmpty()) {
            val bestCp = analysis.evalWhiteCp
            analysis.altStockfishMoves.forEachIndexed { idx, altRec ->
                val tier = classifyPreMoveAlt(bestCp, altRec.centipawns)
                drawAlternativeArrow(canvas, altRec, sqSize, idx + 2, tier)
            }
        }

        // 5. Primary Recommendations (Maia 1, Maia 2, Stockfish Best) with Pre-Move Badges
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
                    drawPreMoveGroupBadge(canvas, tx, ty, sqSize, group)
                }
            }
        }

        // 6. Post-Move Colorful Classification Badge on last moved square corner
        liveBadge?.let { badge ->
            drawMoveClassificationBadge(canvas, badge, sqW, sqH)
        }
    }

    private fun classifyPreMoveAlt(bestCp: Int?, altCp: Int?): MoveBadgeTier {
        if (bestCp == null || altCp == null) return MoveBadgeTier.GOOD
        val diff = if (sideIsWhite) (bestCp - altCp) else (altCp - bestCp)
        return when {
            diff <= 45 -> MoveBadgeTier.GOOD
            diff <= 120 -> MoveBadgeTier.INACCURACY
            else -> MoveBadgeTier.MISTAKE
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
        val radius = (minOf(sqW, sqH) * 0.20f).coerceIn(11f, 21f)

        val cx = (sqLeft + sqW - radius * 0.65f).coerceAtMost(width - radius - 2f)
        val cy = (sqTop + radius * 0.65f).coerceAtLeast(radius + 2f)

        dotPaint.color = Color.argb(120, 0, 0, 0)
        canvas.drawCircle(cx, cy + 2.5f, radius + 1.5f, dotPaint)

        moveBadgeFillPaint.color = Color.parseColor(badge.tier.colorHex)
        canvas.drawCircle(cx, cy, radius, moveBadgeFillPaint)
        canvas.drawCircle(cx, cy, radius, moveBadgeRingPaint)

        val sym = badge.tier.symbol
        moveBadgeSymbolPaint.textSize = if (sym.length >= 2) radius * 1.0f else radius * 1.2f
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

        evalRect.set(barLeft, barTop, barLeft + barW, barBottom)
        canvas.drawRoundRect(evalRect, corner, corner, evalBlackPaint)

        val whiteH = (barH * animatedEvalRatio).coerceIn(barW * 0.7f, barH - barW * 0.7f)
        canvas.save()
        val clipPath = Path().apply { addRoundRect(evalRect, corner, corner, Path.Direction.CW) }
        canvas.clipPath(clipPath)
        if (!isFlipped) {
            canvas.drawRect(barLeft, barBottom - whiteH, barLeft + barW, barBottom, evalWhitePaint)
        } else {
            canvas.drawRect(barLeft, barTop, barLeft + barW, barTop + whiteH, evalWhitePaint)
        }
        val midY = barTop + barH * 0.5f
        canvas.drawLine(barLeft + 2f, midY, barLeft + barW - 2f, midY, evalTickPaint)
        canvas.restore()

        canvas.drawRoundRect(evalRect, corner, corner, evalBorderPaint)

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
        rankIndex: Int,
        tier: MoveBadgeTier
    ) {
        val (fx, fy) = squareCenter(rec.move.from)
        val (tx, ty) = squareCenter(rec.move.to)
        val angle = atan2((ty - fy).toDouble(), (tx - fx).toDouble())
        val cosA = cos(angle).toFloat()
        val sinA = sin(angle).toFloat()

        val tierColor = Color.parseColor(tier.colorHex)
        val alpha = if (rankIndex == 2) 135 else 95
        val altColor = Color.argb(alpha, Color.red(tierColor), Color.green(tierColor), Color.blue(tierColor))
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

        if (prefs.showEvalTags) {
            val tag = "${tier.symbol} ${rec.tagText}"
            badgeTextPaint.textSize = (sqSize * 0.17f).coerceIn(13f, 21f)
            val tw = badgeTextPaint.measureText(tag)
            val padH = sqSize * 0.10f
            val padV = sqSize * 0.06f
            val pillW = tw + padH * 2f
            val pillH = badgeTextPaint.textSize + padV * 2f
            val cx = tx.coerceIn(boardRect.left + pillW / 2f + 2f, (boardRect.right - pillW / 2f - 2f).coerceAtLeast(boardRect.left + pillW / 2f))
            val cy = (ty + sqSize * 0.36f).coerceAtMost(boardRect.bottom - pillH / 2f - 2f)
            val rect = RectF(cx - pillW / 2f, cy - pillH / 2f, cx + pillW / 2f, cy + pillH / 2f)
            canvas.drawRoundRect(rect, pillH / 2f, pillH / 2f, badgeBgPaint)
            canvas.drawText(tag, rect.left + padH, cy + badgeTextPaint.textSize * 0.34f, badgeTextPaint)
        }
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

    private fun drawPreMoveGroupBadge(
        canvas: Canvas,
        tx: Float,
        ty: Float,
        sqSize: Float,
        group: List<EngineMoveRecommendation>
    ) {
        val hasSf = group.any { it.source == EngineSource.STOCKFISH }
        val prefix = if (hasSf) "★ " else ""
        badgeTextPaint.textSize = (sqSize * 0.20f).coerceIn(15f, 25f)
        val dotR = (badgeTextPaint.textSize * 0.26f).coerceIn(4f, 7f)
        val itemGap = sqSize * 0.10f
        val dotTextGap = dotR * 1.4f
        val padH = sqSize * 0.14f
        val padV = sqSize * 0.09f

        var contentW = if (prefix.isNotEmpty()) badgeTextPaint.measureText(prefix) else 0f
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
        badgeBorderPaint.color = if (hasSf) Color.parseColor("#81B64C") else Color.argb(190, 71, 85, 105)
        canvas.drawRoundRect(rect, pillH / 2f, pillH / 2f, badgeBorderPaint)

        var x = rect.left + padH
        val textBaseline = cy + badgeTextPaint.textSize * 0.34f
        if (prefix.isNotEmpty()) {
            badgeTextPaint.color = Color.parseColor("#81B64C")
            canvas.drawText(prefix, x, textBaseline, badgeTextPaint)
            x += badgeTextPaint.measureText(prefix)
            badgeTextPaint.color = Color.WHITE
        }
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
        if (mate != null) return if (mate > 0) 0.96f else 0.04f
        if (cp == null) return 0.5f
        val win = 0.5 + 0.5 * (2.0 / (1.0 + exp(-0.00368208 * cp)) - 1.0)
        return win.toFloat().coerceIn(0.04f, 0.96f)
    }
}
