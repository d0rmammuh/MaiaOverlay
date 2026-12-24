package com.maiavision

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Shader
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Region
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import android.view.InputDevice
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebViewClient
import androidx.activity.result.contract.ActivityResultContracts
import java.io.ByteArrayInputStream
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.ViewSidebar
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WarningAmber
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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.graphics.Path as ComposePath
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import java.util.EnumMap
import androidx.lifecycle.lifecycleScope
import com.maiavision.assets.MaiaModelSlot
import com.maiavision.assets.MaiaSlotStatus
import com.maiavision.assets.ModelManager
import com.maiavision.assets.ModelType
import com.maiavision.chess.BoardInsights
import com.maiavision.chess.BoardInsightsAnalyzer
import com.maiavision.chess.KingSafetyLevel
import com.maiavision.chess.ChessBoard
import com.maiavision.chess.PassedPawnInfo
import com.maiavision.chess.WdlProbs
import com.maiavision.chess.GameReviewSummary
import com.maiavision.chess.GameReviewTracker
import com.maiavision.chess.Move
import com.maiavision.chess.MoveClassification
import com.maiavision.chess.MoveGenerator
import com.maiavision.chess.HangingPieceInfo
import com.maiavision.chess.ImmediateThreat
import com.maiavision.chess.OpeningBook
import com.maiavision.chess.OpeningTrapAlert
import com.maiavision.chess.OpeningTrapBook
import com.maiavision.chess.PieceType
import com.maiavision.chess.Square
import com.maiavision.chess.TacticalMotif
import com.maiavision.chess.TacticalMotifType
import com.maiavision.chess.TacticalScanner
import com.maiavision.data.OverlayPreferences
import com.maiavision.data.PreferencesRepository
import com.maiavision.data.SpeedPreset
import com.maiavision.engine.AnalysisResult
import com.maiavision.engine.EngineCoordinator
import com.maiavision.engine.EngineMoveRecommendation
import com.maiavision.engine.EngineSource
import com.maiavision.engine.MaiaDiagnosticsSnapshot
import com.maiavision.engine.RootTurboManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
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



private data class ArrowColorPalette(
    val maia1Hex: String = "#10B981",     // Vibrant Emerald (Maia #1)
    val maia2Hex: String = "#F59E0B",     // Warm Amber Gold (Maia #2 / Alt #2)
    val maia3Hex: String = "#A855F7",     // Electric Violet (Maia #3 / Alt #3)
    val stockfishHex: String = "#38BDF8", // Bright Sky Blue (Stockfish Best)
    val threatHex: String = "#EF4444"     // Crimson Red (Opponent Threat)
)

private val PRESET_ARROW_SWATCHES = listOf(
    "#10B981", // Emerald
    "#38BDF8", // Sky Blue
    "#F59E0B", // Amber Gold
    "#A855F7", // Violet
    "#EF4444", // Crimson
    "#EC4899", // Pink
    "#2DD4BF", // Teal
    "#84CC16"  // Lime
)

private enum class MoveBadgeTier(
    val symbol: String,
    val label: String,
    val colorHex: String,
    val drawableRes: Int
) {
    BRILLIANT("!!", "Brilliant", "#26C2A3", R.drawable.ic_move_brilliant),
    GREAT("!", "Great", "#749BBF", R.drawable.ic_move_great),
    BEST("★", "Best", "#5BA829", R.drawable.ic_move_best),
    EXCELLENT("✓✓", "Excellent", "#6EAF20", R.drawable.ic_move_excellent),
    GOOD("✓", "Good", "#73A45A", R.drawable.ic_move_good),
    BOOK("📖", "Book", "#C49A2A", R.drawable.ic_move_book),
    INACCURACY("?!", "Inaccuracy", "#E8BA02", R.drawable.ic_move_inaccuracy),
    MISTAKE("?", "Mistake", "#E5820D", R.drawable.ic_move_mistake),
    MISS("×", "Miss", "#D45959", R.drawable.ic_move_miss),
    BLUNDER("??", "Blunder", "#CF3120", R.drawable.ic_move_blunder);

    companion object {
        fun fromClassification(c: MoveClassification): MoveBadgeTier = when (c) {
            MoveClassification.BRILLIANT -> BRILLIANT
            MoveClassification.GREAT -> GREAT
            MoveClassification.BEST -> BEST
            MoveClassification.EXCELLENT -> EXCELLENT
            MoveClassification.GOOD -> GOOD
            MoveClassification.BOOK -> BOOK
            MoveClassification.INACCURACY -> INACCURACY
            MoveClassification.MISTAKE -> MISTAKE
            MoveClassification.MISS -> MISS
            MoveClassification.BLUNDER -> BLUNDER
        }
    }
}

private data class LiveMoveBadge(
    val targetSquare: Square,
    val tier: MoveBadgeTier,
    val deltaPawns: Float? = null
)

private data class PreMovePreviewItem(
    val uci: String,
    val tier: MoveBadgeTier,
    val evalLabel: String,
    val accentHex: String = tier.colorHex,
    val ratingBadge: String = "",
    val sanMove: String = uci,
    val probFraction: Float = 0.35f,
    val isStockfish: Boolean = false,
    val isBlunder: Boolean = false,
    val blunderReason: String? = null,
    val isConsensus: Boolean = false,
    val matchesSf: Boolean = false,
    val isRecommendedSafe: Boolean = false
)

private data class WebHudUiState(
    val prefs: OverlayPreferences = OverlayPreferences(),
    val pureStockfishMode: Boolean = false,
    val site: String = "Chess.com",
    val turnLabel: String = "W",
    val turnSource: String = "",
    val detectedTimeControl: String = "",
    val opponentRating: Int? = null,
    val evalScore: String = "0.0",
    val whiteWinPct: Int = 50,
    val accuracyPct: Int = 0,
    val moveCount: Int = 0,
    val openingName: String = "Starting Position",
    val mateBanner: String? = null,
    val safetyGuardNote: String? = null,
    val arrowsEnabled: Boolean = true,
    val myTurnOnly: Boolean = true,
    val showMultiPv: Boolean = true,
    val showMoveBadges: Boolean = true,
    val showTactics: Boolean = true,
    val manualTurnOverride: com.maiavision.chess.Color? = null,
    val manualFlipOverride: Boolean? = null,
    val isFlipped: Boolean = false,
    val isPanelOpen: Boolean = false,
    val isReviewOpen: Boolean = false,
    val reviewSummary: GameReviewSummary = GameReviewSummary(0, 0, 0, 0, 0, 0, 100, null, null),
    val lastBadge: LiveMoveBadge? = null,
    val preMovePreviews: List<PreMovePreviewItem> = emptyList(),
    val engineStatusLabel: String = "SF MultiPV-3",
    val palette: ArrowColorPalette = ArrowColorPalette(),
    val adBlockEnabled: Boolean = true,
    val zenMode: Boolean = false,
    val continuationLine: String? = null,
    val autoMatchOppElo: Boolean = true,
    val oppEloOffset: Int = 100,
    val opponentBlunderBanner: String? = null,
    val openingBookStrip: String? = null,
    val isPuzzleMode: Boolean = false,
    val savedDockX: Float = 0f,
    val savedDockY: Float = 0f,
    val savedTelemetryX: Float = 0f,
    val savedTelemetryY: Float = 0f,
    val maiaDiagnostics: MaiaDiagnosticsSnapshot = MaiaDiagnosticsSnapshot(),
    val isImportingMaia: Boolean = false,
    val isTestingMaia: Boolean = false,
    val onnxBanner: OnnxBannerState = OnnxBannerState(),
    val neonTheme: StudioNeonTheme = StudioNeonTheme.COSMIC_NEON,
    val boardInsights: BoardInsights = BoardInsights(),
    val wdlProbs: WdlProbs = WdlProbs(),
    val humanEngineSplitNote: String? = null,
    val soundAlertsEnabled: Boolean = true,
    val showPassedPawns: Boolean = true,
    val dockedPanelMode: Boolean = false,
    val isChangelogOpen: Boolean = false,
    val activeSlot: MaiaModelSlot? = null,
    val slotStatuses: List<MaiaSlotStatus> = emptyList(),
    val autoSwitchModelByTc: Boolean = true,
    val downloadingSlot: MaiaModelSlot? = null,
    val downloadProgressPct: Int = 0,
    val downloadProgressLabel: String = "",
    val showOnBoardTelemetryHud: Boolean = true,
    val isSwitchingModel: Boolean = false,
    val rootAvailable: Boolean? = null,
    val rootAntiKillRam: Boolean = false,
    val rootCpuBoost: Boolean = false,
    val rootRefresh144: Boolean = false,
    val boardLeftPx: Int = 0,
    val boardTopPx: Int = 0,
    val boardRightPx: Int = 0,
    val boardBottomPx: Int = 0
)

/**
 * Maia Vision v16.1 — Humanized Pro Edition.
 *
 * 1) Maia-First Humanized Engine: Human (Maia Top-3 + Silent Stockfish Blunder Guard), Balanced, & Engine modes + Auto ELO (Opp +100).
 * 2) Tactical & Endgame Intelligence: Pure-Kotlin Fork/Pin badges + Forced Mate (M1-M4) banner.
 * 3) Auto-Dim & Draggable Material 3 Floating Dock (zero status-bar overlap).
 * 4) Auto Time-Control Detection (Bullet / Blitz / Rapid from live Chess.com & Lichess clocks).
 * 5) In-App Mini Game Review Card with White vs Black Accuracy % and Canvas Eval Graph.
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
    private var lastMovedByColor: com.maiavision.chess.Color = com.maiavision.chess.Color.WHITE
    private var lastMoveWasSacrifice: Boolean = false
    private var lastMoveWasBook: Boolean = false
    private var lastMoveMatchedBest: Boolean = false
    private var lastMoveSecondBestGapPct: Float = 0f
    private var pendingBadgeFen: String = ""
    private var prevBestMoveUci: String? = null
    private var prevSecondBestGapPct: Float = 0f
    private var arrowPalette: ArrowColorPalette = ArrowColorPalette()
    @Volatile private var adBlockEnabled: Boolean = true
    @Volatile private var zenMode: Boolean = false
    @Volatile private var autoMatchOppElo: Boolean = true
    @Volatile private var oppEloOffset: Int = 100
    private var lastAutoMatchedOppRating: Int? = null
    private var lastBackPressMs: Long = 0L
    private var lastGameUrlKey: String = ""
    private var lastOpeningExplorerFen: String = ""
    private var lowClockAlerted: Boolean = false
    private var gameInitialClockSec: Int = 0
    @Volatile private var userCustomizedSfDepth: Boolean = false
    private var lastMateAlertFen: String = ""
    private var lastDangerAlertFen: String = ""
    @Volatile private var soundAlertsEnabled: Boolean = true
    @Volatile private var showPassedPawns: Boolean = true
    @Volatile private var dockedPanelMode: Boolean = false
    @Volatile private var autoSwitchModelByTc: Boolean = true
    @Volatile private var manualSlotPinnedThisGame: Boolean = false
    @Volatile private var showOnBoardTelemetryHud: Boolean = true
    @Volatile private var rootAntiKillRam: Boolean = false
    @Volatile private var rootCpuBoost: Boolean = false
    @Volatile private var rootRefresh144: Boolean = false
    private var preferredMaiaSlot: MaiaModelSlot = MaiaModelSlot.BALANCED
    private var pendingImportSlot: MaiaModelSlot = MaiaModelSlot.BALANCED
    private var modelDownloadJob: Job? = null
    private var lastPlayedUci: String? = null
    private var lastBestBeforeMove: String? = null
    private val arrowMoveHandler = Handler(Looper.getMainLooper())
    private val arrowMoveCallbackToken = Any()
    private var lastArrowMoveAtMs: Long = 0L
    @Volatile private var lastSiteBoardFlipped: Boolean = false

    private val maiaModelPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val targetSlot = pendingImportSlot
            hudState = hudState.copy(
                isImportingMaia = true,
                isSwitchingModel = true,
                onnxBanner = OnnxBannerState()
            )
            lifecycleScope.launch {
                val res = modelManager.importSlotFromUri(uri, targetSlot)
                if (res.isSuccess) {
                    val (loadedSlot, maiaOk) = engineCoordinator.switchMaiaSlot(targetSlot, forceReload = true)
                    val diag = if (maiaOk) {
                        engineCoordinator.runMaiaSelfTest(currentPrefs.maiaElo1)
                    } else {
                        engineCoordinator.getMaiaDiagnostics()
                    }
                    val slots = modelManager.getAllSlotStatuses()
                    runOnUiThread {
                        val okWorking = maiaOk && diag.lastError == null
                        if (loadedSlot != null) {
                            preferredMaiaSlot = loadedSlot
                            getSharedPreferences("maia_studio_lite", Context.MODE_PRIVATE).edit()
                                .putString("preferred_maia_slot", loadedSlot.slotKey).apply()
                        }
                        hudState = hudState.copy(
                            isImportingMaia = false,
                            isSwitchingModel = false,
                            activeSlot = loadedSlot,
                            slotStatuses = slots,
                            maiaDiagnostics = diag,
                            onnxBanner = if (okWorking) {
                                OnnxBannerState(
                                    kind = OnnxBannerKind.SUCCESS,
                                    message = "${targetSlot.title} loaded (${diag.lastInferenceMs}ms • ${diag.fileName})",
                                    tick = System.currentTimeMillis()
                                )
                            } else {
                                OnnxBannerState(
                                    kind = OnnxBannerKind.ERROR,
                                    message = diag.lastError ?: "Imported file failed ONNX session validation",
                                    tick = System.currentTimeMillis()
                                )
                            }
                        )
                        updateHudFromAnalysis(lastAnalysis)
                        if (okWorking) reanalyzeCurrentPosition()
                    }
                } else {
                    val errMsg = res.exceptionOrNull()?.message ?: "Failed to read selected .onnx file"
                    runOnUiThread {
                        hudState = hudState.copy(
                            isImportingMaia = false,
                            isSwitchingModel = false,
                            slotStatuses = modelManager.getAllSlotStatuses(),
                            maiaDiagnostics = engineCoordinator.getMaiaDiagnostics(),
                            onnxBanner = OnnxBannerState(
                                kind = OnnxBannerKind.ERROR,
                                message = "Import failed: $errMsg",
                                tick = System.currentTimeMillis()
                            )
                        )
                    }
                }
            }
        }
    }
    private var pendingBadgeEval: Boolean = false
    private var prevEvalWhiteCp: Int? = null
    private var activeMoveBadge: LiveMoveBadge? = null
    private var hangingPieces: List<HangingPieceInfo> = emptyList()
    private var dangerPieces: List<HangingPieceInfo> = emptyList()
    private var immediateThreat: ImmediateThreat? = null
    private var activeOpeningTrap: OpeningTrapAlert? = null
    private var tacticalMotifs: List<TacticalMotif> = emptyList()

    private val historyBuffer = ArrayDeque<ChessBoard>()

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, true)
        @Suppress("DEPRECATION")
        window.statusBarColor = Color.parseColor("#0B1120")

        prefsRepo = PreferencesRepository(applicationContext)
        val studioSp = getSharedPreferences("maia_studio_lite", Context.MODE_PRIVATE)
        adBlockEnabled = studioSp.getBoolean("ad_block", true)
        zenMode = studioSp.getBoolean("zen_mode", false)
        autoMatchOppElo = studioSp.getBoolean("auto_match_elo", true)
        oppEloOffset = studioSp.getInt("opp_elo_offset", 100)
        val savedDockX = studioSp.getFloat("dock_offset_x", 0f)
        val savedDockY = studioSp.getFloat("dock_offset_y", 0f)
        val savedTelemetryX = studioSp.getFloat("telemetry_offset_x", 0f)
        val savedTelemetryY = studioSp.getFloat("telemetry_offset_y", 0f)
        val savedTheme = StudioNeonTheme.fromName(studioSp.getString("studio_neon_theme", null))
        soundAlertsEnabled = studioSp.getBoolean("sound_alerts", true)
        showPassedPawns = studioSp.getBoolean("show_passed_pawns", true)
        dockedPanelMode = studioSp.getBoolean("docked_panel_mode", false)
        autoSwitchModelByTc = studioSp.getBoolean("auto_switch_model_tc", true)
        showOnBoardTelemetryHud = studioSp.getBoolean("show_onboard_telemetry_hud", true)
        rootAntiKillRam = studioSp.getBoolean("root_anti_kill_ram", false)
        rootCpuBoost = studioSp.getBoolean("root_cpu_boost", false)
        rootRefresh144 = studioSp.getBoolean("root_refresh_144", false)
        preferredMaiaSlot = MaiaModelSlot.fromKey(studioSp.getString("preferred_maia_slot", null))
        arrowPalette = loadArrowPalette()
        hudState = hudState.copy(
            palette = arrowPalette,
            adBlockEnabled = adBlockEnabled,
            zenMode = zenMode,
            autoMatchOppElo = autoMatchOppElo,
            oppEloOffset = oppEloOffset,
            savedDockX = savedDockX,
            savedDockY = savedDockY,
            savedTelemetryX = savedTelemetryX,
            savedTelemetryY = savedTelemetryY,
            neonTheme = savedTheme,
            soundAlertsEnabled = soundAlertsEnabled,
            showPassedPawns = showPassedPawns,
            dockedPanelMode = dockedPanelMode,
            autoSwitchModelByTc = autoSwitchModelByTc,
            showOnBoardTelemetryHud = showOnBoardTelemetryHud,
            rootAntiKillRam = rootAntiKillRam,
            rootCpuBoost = rootCpuBoost,
            rootRefresh144 = rootRefresh144
        )
        lifecycleScope.launch(Dispatchers.IO) {
            val hasRoot = RootTurboManager.checkRootAvailable()
            runOnUiThread { hudState = hudState.copy(rootAvailable = hasRoot) }
            if (hasRoot) {
                if (rootAntiKillRam) RootTurboManager.applyAntiKillRamLock(true)
                if (rootCpuBoost) RootTurboManager.applyCpuPerformanceBoost(true)
                if (rootRefresh144) RootTurboManager.applyRefreshRate144Lock(true)
            }
        }
        modelManager = ModelManager(applicationContext)
        engineCoordinator = EngineCoordinator(applicationContext, modelManager, lifecycleScope)
        val savedUrl = studioSp.getString("last_url", URL_CHESS_COM) ?: URL_CHESS_COM
        val startUrl = intent.getStringExtra(EXTRA_START_URL) ?: savedUrl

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
                override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): WebResourceResponse? {
                    if (adBlockEnabled) {
                        val host = request?.url?.host?.lowercase() ?: ""
                        val full = request?.url?.toString()?.lowercase() ?: ""
                        if (isAdUrl(host, full)) {
                            return WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
                        }
                    }
                    return super.shouldInterceptRequest(view, request)
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    handleUrlContextChange(url)
                    injectDomObserverJs()
                    injectCleanCssJs()
                }

                override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                    super.doUpdateVisitedHistory(view, url, isReload)
                    handleUrlContextChange(url)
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
            onArrowTap = { move -> performMoveFromArrow(move) }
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
                            hudState = hudState.copy(isPanelOpen = !hudState.isPanelOpen, isReviewOpen = false)
                        },
                        onTogglePureStockfish = {
                            hudState = hudState.copy(pureStockfishMode = !hudState.pureStockfishMode)
                            updateHudFromAnalysis(lastAnalysis)
                            pushCanvasState()
                        },
                        onToggleAutoMatchElo = { toggleAutoMatchElo() },
                        onSelectOppEloOffset = { offset -> setOppEloOffset(offset) },
                        onApplyOppAutoElo = { applyOpponentAutoElo() },
                        onSelectSpeed = { selectSpeedPreset(it) },
                        onToggleTurnOverride = { cycleTurnOverride() },
                        onToggleMyTurn = {
                            hudState = hudState.copy(myTurnOnly = !hudState.myTurnOnly)
                            updateArrowCanvasVisibility()
                        },
                        onToggleFlip = {
                            val nf = !hudState.isFlipped
                            lastPlayerIsWhite = !nf
                            hudState = hudState.copy(isFlipped = nf, manualFlipOverride = nf)
                            arrowCanvas.updateFlip(nf)
                            updateArrowCanvasVisibility()
                            Toast.makeText(
                                this@WebChessActivity,
                                if (nf) "Board Flipped: Black Bottom (Locked)" else "Board Flipped: White Bottom (Locked)",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        onForceSync = {
                            lastFen = ""
                            hudState = hudState.copy(manualTurnOverride = null, manualFlipOverride = null)
                            injectDomObserverJs()
                            webView.evaluateJavascript("window.__maiaPrevGrid = null; if (window.__maiaForceTick) window.__maiaForceTick();", null)
                            Toast.makeText(
                                this@WebChessActivity,
                                "Board Synced • Auto-Orientation Restored",
                                Toast.LENGTH_SHORT
                            ).show()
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
                        onToggleTactics = {
                            hudState = hudState.copy(showTactics = !hudState.showTactics)
                            pushCanvasState()
                        },
                        onOpenReview = {
                            hudState = hudState.copy(
                                isReviewOpen = true,
                                isPanelOpen = false,
                                reviewSummary = gameReview.summary()
                            )
                        },
                        onCloseReview = {
                            hudState = hudState.copy(isReviewOpen = false)
                        },
                        onJumpToPly = { plyIdx ->
                            jumpToMoveOnWebSite(plyIdx)
                        },
                        onCopyPgn = { copyPgnToClipboard() },
                        onUpdatePalette = { updated -> updateArrowPalette(updated) },
                        onToggleAdBlock = { toggleAdBlock() },
                        onToggleZenMode = { toggleZenMode() },
                        onImportMaiaModel = { maiaModelPicker.launch(arrayOf("*/*")) },
                        onRemoveMaiaModel = { removeMaiaModel() },
                        onRunMaiaSelfTest = { runMaiaSelfTest() },
                        onDismissOnnxBanner = { hudState = hudState.copy(onnxBanner = OnnxBannerState()) },
                        onSelectNeonTheme = { selectNeonTheme(it) },
                        onSaveDockOffset = { dx, dy -> saveDockOffset(dx, dy) },
                        onSaveTelemetryOffset = { dx, dy -> saveTelemetryOffset(dx, dy) },
                        onCheckAppUpdate = { checkForGitHubUpdate() },
                        onToggleSoundAlerts = { toggleSoundAlerts() },
                        onTogglePassedPawns = { togglePassedPawns() },
                        onToggleDockedPanel = { toggleDockedPanel() },
                        onOpenChangelog = {
                            hudState = hudState.copy(isChangelogOpen = true, isPanelOpen = false)
                        },
                        onCloseChangelog = {
                            hudState = hudState.copy(isChangelogOpen = false)
                        },
                        onCycleSlot = { cycleNextInstalledSlot() },
                        onActivateSlot = { slot -> switchToSlot(slot) },
                        onDownloadSlot = { slot -> downloadSlotModel(slot) },
                        onCancelDownload = { cancelSlotDownload() },
                        onImportSlot = { slot ->
                            pendingImportSlot = slot
                            maiaModelPicker.launch(arrayOf("*/*"))
                        },
                        onDeleteSlot = { slot -> deleteSlotModel(slot) },
                        onToggleAutoSwitchModel = { toggleAutoSwitchModelByTc() },
                        onToggleOnBoardTelemetryHud = { toggleOnBoardTelemetryHud() },
                        onToggleRootAntiKillRam = { toggleRootAntiKillRam() },
                        onToggleRootCpuBoost = { toggleRootCpuBoost() },
                        onToggleRootRefresh144 = { toggleRootRefresh144() }
                    )
                }
            }
        }

        // Accidental Back-Gesture Guard during active live games
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (hudState.isChangelogOpen) {
                    hudState = hudState.copy(isChangelogOpen = false)
                    return
                }
                if (hudState.isReviewOpen) {
                    hudState = hudState.copy(isReviewOpen = false)
                    return
                }
                if (hudState.isPanelOpen) {
                    hudState = hudState.copy(isPanelOpen = false)
                    return
                }
                val inLiveGame = !hudState.isPuzzleMode && hudState.reviewSummary.moveCount >= 2
                if (inLiveGame) {
                    val now = System.currentTimeMillis()
                    if (now - lastBackPressMs > 2000L) {
                        lastBackPressMs = now
                        Toast.makeText(this@WebChessActivity, "Press back again to leave live game", Toast.LENGTH_SHORT).show()
                        return
                    }
                }
                if (webView.canGoBack()) {
                    webView.goBack()
                } else {
                    finish()
                }
            }
        })

        rootContainer.addView(webView)
        rootContainer.addView(arrowCanvas)
        rootContainer.addView(composeHud)
        setContentView(rootContainer)

        lifecycleScope.launch {
            currentPrefs = prefsRepo.preferencesFlow.first()
            val preSlots = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                modelManager.refreshStatus()
                modelManager.getAllSlotStatuses()
            }
            val hasAnyInstalled = preSlots.any { it.isInstalled }
            hudState = hudState.copy(
                prefs = currentPrefs,
                slotStatuses = preSlots,
                isSwitchingModel = hasAnyInstalled
            )
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                engineCoordinator.initializeEngines(preferredMaiaSlot)
            }
            val diag = engineCoordinator.getMaiaDiagnostics()
            val slots = modelManager.getAllSlotStatuses()
            runOnUiThread {
                hudState = hudState.copy(
                    maiaDiagnostics = diag,
                    activeSlot = engineCoordinator.activeModelSlot,
                    slotStatuses = slots,
                    isSwitchingModel = false
                )
                updateHudFromAnalysis(lastAnalysis)
            }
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

    private fun applyOpponentAutoElo(silent: Boolean = false) {
        val opp = hudState.opponentRating ?: return
        val elo1 = (((opp + oppEloOffset) / 50) * 50).coerceIn(600, 2600)
        val elo2 = (((opp + oppEloOffset + 150) / 50) * 50).coerceIn(600, 2600)
        currentPrefs = currentPrefs.copy(maiaElo1 = elo1, maiaElo2 = elo2)
        hudState = hudState.copy(prefs = currentPrefs)
        saveElosAndReanalyze()
        if (!silent) {
            Toast.makeText(this, "Auto ELO (+$oppEloOffset): Maia $elo1 / $elo2", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setOppEloOffset(offset: Int) {
        oppEloOffset = offset.coerceIn(0, 500)
        getSharedPreferences("maia_studio_lite", Context.MODE_PRIVATE).edit()
            .putInt("opp_elo_offset", oppEloOffset).apply()
        hudState = hudState.copy(oppEloOffset = oppEloOffset)
        if (autoMatchOppElo && hudState.opponentRating != null) {
            applyOpponentAutoElo(silent = true)
        }
    }

    private fun loadArrowPalette(): ArrowColorPalette {
        val sp = getSharedPreferences("maia_arrow_palette", Context.MODE_PRIVATE)
        return ArrowColorPalette(
            maia1Hex = sp.getString("maia1", "#10B981") ?: "#10B981",
            maia2Hex = sp.getString("maia2", "#F59E0B") ?: "#F59E0B",
            maia3Hex = sp.getString("maia3", "#A855F7") ?: "#A855F7",
            stockfishHex = sp.getString("sf", "#38BDF8") ?: "#38BDF8",
            threatHex = sp.getString("threat", "#EF4444") ?: "#EF4444"
        )
    }

    private fun updateArrowPalette(updated: ArrowColorPalette) {
        arrowPalette = updated
        getSharedPreferences("maia_arrow_palette", Context.MODE_PRIVATE).edit()
            .putString("maia1", updated.maia1Hex)
            .putString("maia2", updated.maia2Hex)
            .putString("maia3", updated.maia3Hex)
            .putString("sf", updated.stockfishHex)
            .putString("threat", updated.threatHex)
            .apply()
        hudState = hudState.copy(palette = updated)
        pushCanvasState()
    }

    private fun handleIncomingEvaluation(res: AnalysisResult) {
        if (res.isAnalyzing) return
        val newCp = when {
            res.evalWhiteMate != null -> if (res.evalWhiteMate!! > 0) 1500 else -1500
            res.evalWhiteCp != null -> res.evalWhiteCp!!
            else -> return
        }

        if (pendingBadgeEval && lastMoveToSquare != null && (pendingBadgeFen.isEmpty() || res.fen == pendingBadgeFen)) {
            pendingBadgeEval = false
            prevEvalWhiteCp = newCp

            val cls = gameReview.classifyAndRecordMove(
                newEvalWhiteCp = newCp,
                movedBy = lastMovedByColor,
                isBookMove = lastMoveWasBook,
                matchedEngineBest = lastMoveMatchedBest,
                wasMaterialSacrifice = lastMoveWasSacrifice,
                secondBestWinGapPct = lastMoveSecondBestGapPct,
                playedUci = lastPlayedUci,
                bestUci = lastBestBeforeMove
            )
            val tier = MoveBadgeTier.fromClassification(cls)

            activeMoveBadge = LiveMoveBadge(
                targetSquare = lastMoveToSquare!!,
                tier = tier,
                deltaPawns = gameReview.lastDeltaPawns
            )

            val playerColor = if (lastPlayerIsWhite) com.maiavision.chess.Color.WHITE else com.maiavision.chess.Color.BLACK
            val oppJustBlundered = (cls == MoveClassification.BLUNDER) && (lastMovedByColor != playerColor)
            if (oppJustBlundered) {
                hudState = hudState.copy(opponentBlunderBanner = "⚡ Opp Blundered! Punish now")
                if (currentPrefs.blunderVibrationEnabled) triggerDoubleTapHaptic()
                playMicroAlert(2)
            } else {
                if (hudState.opponentBlunderBanner != null) {
                    hudState = hudState.copy(opponentBlunderBanner = null)
                }
                if (cls == MoveClassification.BLUNDER && currentPrefs.blunderVibrationEnabled) {
                    triggerBlunderHaptic()
                }
            }
        } else if (prevEvalWhiteCp == null) {
            prevEvalWhiteCp = newCp
        }

        if (res.fen == lastFen) {
            prevBestMoveUci = res.stockfish?.move?.toUci()
            val bestCp = res.evalWhiteCp
            val altCp = res.altStockfishMoves.firstOrNull()?.centipawns
            prevSecondBestGapPct = if (bestCp != null && altCp != null) {
                abs(gameReview.whiteWinProbability(bestCp) - gameReview.whiteWinProbability(altCp))
            } else {
                0f
            }
        }
    }

    private fun buildPreMovePreviews(res: AnalysisResult): Pair<List<PreMovePreviewItem>, String?> {
        val list = ArrayList<PreMovePreviewItem>(4)
        val board = lastBoard
        val bestSf = res.stockfish
        val sideWhite = board?.sideToMove != com.maiavision.chess.Color.BLACK
        val bestCp = bestSf?.centipawns
        var safetyNote: String? = null

        fun formatMoveSan(mv: Move): String = if (board != null) BoardInsightsAnalyzer.moveToSan(board, mv) else mv.toUci()

        if (!hudState.pureStockfishMode && res.maiaTopMoves.isNotEmpty()) {
            val sfMove = bestSf?.move
            val maiaTop = res.maiaTopMoves.take(3)
            val maia1 = maiaTop.first()
            val maia1San = formatMoveSan(maia1.move)
            val maia1BlunderReason = res.blunderMoves[maia1.move]
            val sfSan = sfMove?.let { formatMoveSan(it) }
            val safeAltMaia = maiaTop.drop(1).firstOrNull { it.move !in res.blunderMoves }
            val safeSuggestion = safeAltMaia?.let { formatMoveSan(it.move) } ?: sfSan

            safetyNote = when {
                res.evalWhiteMate != null && abs(res.evalWhiteMate!!) <= 4 -> "👑 Mate in ${abs(res.evalWhiteMate!!)}"
                maia1BlunderReason != null -> {
                    val altText = if (safeSuggestion != null) " • Safe: $safeSuggestion" else ""
                    "⛔ Don't play $maia1San ($maia1BlunderReason)$altText"
                }
                sfMove != null && maiaTop.any { it.move == sfMove } -> "✓ Safe Human"
                else -> null
            }

            val humanColors = listOf(arrowPalette.maia1Hex, arrowPalette.maia2Hex, arrowPalette.maia3Hex)
            val hasAnyBlunder = maiaTop.any { it.move in res.blunderMoves }
            // v20.3: Auto-promote Safe Human moves above Blunder moves so the player sees the #1 Safe move first!
            val indexedMaia = maiaTop.mapIndexed { origIdx, rec -> origIdx to rec }
            val orderedMaia = indexedMaia.sortedBy { (_, rec) -> if (rec.move in res.blunderMoves) 1 else 0 }
            var promotedSafeAssigned = false
            orderedMaia.forEach { (origIdx, rec) ->
                val san = formatMoveSan(rec.move)
                val blunderReason = res.blunderMoves[rec.move]
                val isBlunder = blunderReason != null
                val matchesSf = sfMove != null && rec.move == sfMove
                val isTopSafe = !isBlunder && !promotedSafeAssigned
                if (isTopSafe) promotedSafeAssigned = true
                val badgeLabel = when {
                    origIdx == 0 -> "${rec.elo ?: currentPrefs.maiaElo1}"
                    origIdx == 1 && rec.elo != null -> "${rec.elo}"
                    else -> "Alt"
                }
                val tier = when {
                    isBlunder -> MoveBadgeTier.BLUNDER
                    matchesSf || (isTopSafe && hasAnyBlunder) -> MoveBadgeTier.BEST
                    origIdx == 0 -> MoveBadgeTier.EXCELLENT
                    else -> MoveBadgeTier.GOOD
                }
                val colHex = when {
                    isBlunder -> "#EF4444"
                    isTopSafe && hasAnyBlunder -> "#10B981"
                    else -> humanColors[origIdx.coerceAtMost(2)]
                }
                val probF = (rec.probability ?: 0.15f).coerceIn(0.05f, 1.0f)
                list.add(
                    PreMovePreviewItem(
                        uci = rec.move.toUci(),
                        tier = tier,
                        evalLabel = rec.tagText,
                        accentHex = colHex,
                        ratingBadge = badgeLabel,
                        sanMove = san,
                        probFraction = probF,
                        isStockfish = false,
                        isBlunder = isBlunder,
                        blunderReason = blunderReason,
                        isConsensus = (origIdx == 0 && res.dualEloAgreedOnTop && !isBlunder),
                        matchesSf = matchesSf,
                        isRecommendedSafe = isTopSafe
                    )
                )
            }

            // 4th Optional Stockfish row (always visible when Stockfish line is enabled!)
            if (currentPrefs.showStockfish && bestSf != null) {
                list.add(
                    PreMovePreviewItem(
                        uci = bestSf.move.toUci(),
                        tier = MoveBadgeTier.BEST,
                        evalLabel = bestSf.tagText,
                        accentHex = arrowPalette.stockfishHex,
                        ratingBadge = "⚡SF",
                        sanMove = formatMoveSan(bestSf.move),
                        probFraction = 1.0f,
                        isStockfish = true
                    )
                )
            }
            return list to safetyNote
        }

        // Pure Stockfish / Fallback Mode previews (SAN + Win% tiers)
        if (bestSf != null) {
            list.add(
                PreMovePreviewItem(
                    uci = bestSf.move.toUci(),
                    tier = MoveBadgeTier.BEST,
                    evalLabel = bestSf.tagText,
                    accentHex = arrowPalette.stockfishHex,
                    ratingBadge = "⚡SF",
                    sanMove = formatMoveSan(bestSf.move),
                    probFraction = 1.0f,
                    isStockfish = true
                )
            )
        }
        val altColors = listOf(arrowPalette.maia2Hex, arrowPalette.maia3Hex)
        res.altStockfishMoves.take(2).forEachIndexed { idx, alt ->
            val altCp = alt.centipawns
            val tier = if (bestCp != null && altCp != null) {
                val w1 = gameReview.whiteWinProbability(bestCp)
                val w2 = gameReview.whiteWinProbability(altCp)
                val loss = if (sideWhite) (w1 - w2) else (w2 - w1)
                when {
                    loss <= 2.0f -> MoveBadgeTier.BEST
                    loss <= 5.0f -> MoveBadgeTier.EXCELLENT
                    loss <= 9.5f -> MoveBadgeTier.GOOD
                    loss <= 16.0f -> MoveBadgeTier.INACCURACY
                    else -> MoveBadgeTier.MISTAKE
                }
            } else {
                MoveBadgeTier.GOOD
            }
            list.add(
                PreMovePreviewItem(
                    uci = alt.move.toUci(),
                    tier = tier,
                    evalLabel = alt.tagText,
                    accentHex = altColors[idx.coerceAtMost(1)],
                    ratingBadge = "SF#${idx + 2}",
                    sanMove = formatMoveSan(alt.move),
                    probFraction = if (idx == 0) 0.65f else 0.40f,
                    isStockfish = true
                )
            )
        }
        return list.take(4) to null
    }

    private fun updateHudFromAnalysis(res: AnalysisResult) {
        val summary = gameReview.summary()
        val (previews, safetyNote) = buildPreMovePreviews(res)
        val mateText = res.evalWhiteMate?.let { m ->
            if (abs(m) <= 5) "👑 Forced Mate in ${abs(m)}" else null
        }
        if (mateText != null && res.fen.isNotEmpty() && res.fen != lastMateAlertFen) {
            lastMateAlertFen = res.fen
            triggerDoubleTapHaptic()
            playMicroAlert(1)
        }
        val pvText = when {
            !hudState.pureStockfishMode && !res.maiaContinuationLine.isNullOrBlank() ->
                "Maia: ${res.maiaContinuationLine}"
            res.pvLine.size >= 2 ->
                "Line: ${res.pvLine.take(3).joinToString(" → ")}"
            else -> null
        }
        val engLabel = when {
            engineCoordinator.isMaiaLoaded && engineCoordinator.isLocalStockfishRunning -> "Maia-3 + SF Line-4"
            engineCoordinator.isMaiaLoaded -> "Maia-3 + Cloud SF"
            engineCoordinator.isLocalStockfishRunning -> "SF MultiPV-3 (Local)"
            else -> "Cloud SF"
        }
        val hasFreshEval = res.evalWhiteCp != null || res.evalWhiteMate != null
        val nextEvalScore = if (hasFreshEval || lastFen.isEmpty()) formatEvalText(res) else hudState.evalScore
        val nextWhiteWinPct = if (hasFreshEval || lastFen.isEmpty()) computeWhiteWinPct(res.evalWhiteCp, res.evalWhiteMate) else hudState.whiteWinPct
        val nextWdl = when {
            res.stockfish != null && hasFreshEval -> BoardInsightsAnalyzer.computeWdl(res.evalWhiteCp, res.evalWhiteMate)
            res.maiaWdl != null -> res.maiaWdl
            hasFreshEval -> BoardInsightsAnalyzer.computeWdl(res.evalWhiteCp, res.evalWhiteMate)
            lastFen.isEmpty() -> WdlProbs()
            else -> hudState.wdlProbs
        }
        val maia1 = res.maiaTopMoves.firstOrNull()
        val sfBest = res.stockfish
        val splitNote = when {
            res.blunderShieldTriggered && res.shieldReason != null ->
                "🛡 Blunder Shield: ${res.shieldReason} (${res.shieldedMaiaMove?.toUci() ?: "Maia"} → ${sfBest?.move?.toUci() ?: "SF"})"
            !hudState.pureStockfishMode && maia1 != null && sfBest != null && maia1.move != sfBest.move ->
                "Human vs Engine Split: Maia ${maia1.move.toUci()} ≠ SF ${sfBest.move.toUci()}"
            else -> null
        }
        hudState = hudState.copy(
            engineStatusLabel = engLabel,
            maiaDiagnostics = engineCoordinator.getMaiaDiagnostics(),
            evalScore = nextEvalScore,
            whiteWinPct = nextWhiteWinPct,
            wdlProbs = nextWdl,
            humanEngineSplitNote = splitNote,
            accuracyPct = summary.estimatedAccuracyPct,
            moveCount = summary.moveCount,
            reviewSummary = summary,
            lastBadge = activeMoveBadge,
            preMovePreviews = previews,
            safetyGuardNote = safetyNote,
            mateBanner = mateText,
            continuationLine = pvText
        )
    }

    private fun pushCanvasState() {
        // Smart Auto-Threat: prefer real Null-Move immediate threat; fall back to Stockfish threat only if it captures our piece
        val board = lastBoard
        val effectiveThreat: ImmediateThreat? = immediateThreat ?: run {
            val sfThreat = lastAnalysis.threatMove
            if (sfThreat != null && board != null) {
                val victim = board.pieceAtIndex(sfThreat.to.index)
                if (victim != null && victim.color == board.sideToMove) {
                    val see = TacticalScanner.computeStaticExchangeGain(board, sfThreat.to, board.sideToMove.opposite())
                    if (see >= 2) ImmediateThreat(sfThreat, see, isMateThreat = false) else null
                } else null
            } else null
        }

        val combinedDanger = if (effectiveThreat != null && dangerPieces.none { it.squareIdx == effectiveThreat.move.to.index }) {
            dangerPieces + HangingPieceInfo(effectiveThreat.move.to.index, effectiveThreat.gainPawns.coerceAtMost(9), true)
        } else {
            dangerPieces
        }

        val trap = activeOpeningTrap
        // On-board alert banner priority: Forced Mate > Opening Trap > Opp Blunder > Human Trap
        val (alertText, alertKind) = when {
            hudState.mateBanner != null -> hudState.mateBanner to 1
            trap != null && trap.isDefense -> "⚠ ${trap.name}: ${trap.hint}" to 4
            trap != null && !trap.isDefense -> "🎯 ${trap.name}: ${trap.hint}" to 5
            hudState.opponentBlunderBanner != null -> hudState.opponentBlunderBanner to 2
            hudState.safetyGuardNote != null && (hudState.safetyGuardNote!!.startsWith("⛔") || hudState.safetyGuardNote!!.startsWith("⚠")) -> hudState.safetyGuardNote to 3
            else -> null to 0
        }
        arrowCanvas.updateVisualState(
            res = lastAnalysis,
            p = currentPrefs,
            pureStockfishMode = hudState.pureStockfishMode,
            multiPv = hudState.showMultiPv,
            moveBadge = if (hudState.showMoveBadges) activeMoveBadge else null,
            hanging = hangingPieces,
            danger = combinedDanger,
            motifs = if (hudState.showTactics) tacticalMotifs else emptyList(),
            sideIsWhite = lastBoard?.sideToMove != com.maiavision.chess.Color.BLACK,
            palette = arrowPalette,
            alertText = alertText,
            alertKind = alertKind,
            immediateThreat = effectiveThreat,
            openingTrap = trap,
            passedPawns = if (hudState.showPassedPawns) hudState.boardInsights.passedPawns else emptyList(),
            wdlProbs = hudState.wdlProbs,
            boardInsights = hudState.boardInsights,
            hasHumanEngineSplit = hudState.humanEngineSplitNote != null,
            showOnBoardTelemetryHud = hudState.showOnBoardTelemetryHud,
            whiteKingSq = lastBoard?.findKing(com.maiavision.chess.Color.WHITE),
            blackKingSq = lastBoard?.findKing(com.maiavision.chess.Color.BLACK)
        )
    }

    private fun resetForNewGame() {
        lastOpeningName = null
        lastMoveToSquare = null
        activeMoveBadge = null
        prevEvalWhiteCp = null
        pendingBadgeEval = false
        hangingPieces = emptyList()
        dangerPieces = emptyList()
        immediateThreat = null
        activeOpeningTrap = null
        tacticalMotifs = emptyList()
        historyBuffer.clear()
        gameReview.reset()
        lastDangerAlertFen = ""
        gameInitialClockSec = 0
        manualSlotPinnedThisGame = false
        arrowCanvas.resetEvalBar()
        hudState = hudState.copy(
            manualFlipOverride = null,
            manualTurnOverride = null,
            openingName = "Starting Position",
            opponentBlunderBanner = null,
            mateBanner = null,
            humanEngineSplitNote = null,
            boardInsights = BoardInsights(),
            wdlProbs = WdlProbs(),
            evalScore = "0.0",
            whiteWinPct = 50,
            reviewSummary = gameReview.summary()
        )
        pushCanvasState()
    }

    private fun resetStateAndLoad(url: String) {
        lastFen = ""
        lastBoard = null
        lastOpeningName = null
        lastMoveToSquare = null
        activeMoveBadge = null
        prevEvalWhiteCp = null
        pendingBadgeEval = false
        hangingPieces = emptyList()
        dangerPieces = emptyList()
        immediateThreat = null
        activeOpeningTrap = null
        tacticalMotifs = emptyList()
        historyBuffer.clear()
        gameReview.reset()
        hudState = hudState.copy(
            manualTurnOverride = null,
            manualFlipOverride = null,
            openingName = "Starting Position",
            lastBadge = null,
            preMovePreviews = emptyList(),
            mateBanner = null,
            safetyGuardNote = null,
            moveCount = 0,
            accuracyPct = 0,
            evalScore = "0.0",
            whiteWinPct = 50,
            boardInsights = BoardInsights(),
            wdlProbs = WdlProbs(),
            humanEngineSplitNote = null,
            isPanelOpen = false,
            isReviewOpen = false,
            isChangelogOpen = false
        )
        arrowCanvas.resetEvalBar()
        lowClockAlerted = false
        lastMateAlertFen = ""
        lastDangerAlertFen = ""
        getSharedPreferences("maia_studio_lite", Context.MODE_PRIVATE).edit().putString("last_url", url).apply()
        webView.loadUrl(url)
    }

    private fun cycleTurnOverride() {
        val currentSide = lastBoard?.sideToMove ?: com.maiavision.chess.Color.WHITE
        val next = if (hudState.manualTurnOverride == null) {
            if (currentSide == com.maiavision.chess.Color.WHITE) com.maiavision.chess.Color.BLACK else com.maiavision.chess.Color.WHITE
        } else {
            null
        }
        hudState = hudState.copy(manualTurnOverride = next)
        val base = lastBoard ?: return
        val effective = next?.let { base.withSideToMove(it) } ?: base
        lastBoard = effective
        hangingPieces = TacticalScanner.findHangingOpponentPieces(effective)
        dangerPieces = TacticalScanner.findDangerFriendlyPieces(effective)
        immediateThreat = TacticalScanner.findImmediateOpponentThreat(effective)
        activeOpeningTrap = OpeningTrapBook.detect(effective, gameReview.summary().moveCount)
        tacticalMotifs = TacticalScanner.findTacticalMotifs(effective)
        updateArrowCanvasVisibility()
        pushCanvasState()
        engineCoordinator.analyzePosition(effective, historyBuffer.toList(), currentPrefs, opponentRating = hudState.opponentRating)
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

    private fun applyAutoTimeControl(clockSec: Int) {
        if (clockSec in 1..20 && !lowClockAlerted) {
            lowClockAlerted = true
            triggerSubtleAlertHaptic()
        } else if (clockSec > 25) {
            lowClockAlerted = false
        }
        if (clockSec <= 0) return

        // Latch initial game time control so Blitz/Rapid never wrongly downgrade mid-game
        if (gameInitialClockSec == 0 || (gameReview.getUciMoves().size <= 2 && clockSec > gameInitialClockSec)) {
            gameInitialClockSec = clockSec
        }
        if (currentPrefs.speedPreset != SpeedPreset.AUTO) return

        val refClock = gameInitialClockSec.coerceAtLeast(clockSec)
        val (tcName, baseDepth, baseMoveMs) = when {
            refClock <= 135 -> Triple("Bullet", 14, 140)
            refClock <= 450 -> Triple("Blitz", 16, 260)
            else -> Triple("Rapid", 20, 550)
        }
        // Automatic Low-Time Scramble Mode (<30s remaining): cap movetime to 110ms so arrows never lag
        val effectiveMoveMs = if (clockSec in 1..30) 110 else baseMoveMs
        val effectiveDepth = if (clockSec in 1..30) 12 else baseDepth
        val displayTc = if (clockSec in 1..30) "$tcName ⚡" else tcName

        val targetDepth = if (userCustomizedSfDepth) currentPrefs.stockfishDepth else effectiveDepth
        if (hudState.detectedTimeControl != displayTc || currentPrefs.stockfishMoveTimeMs != effectiveMoveMs) {
            currentPrefs = currentPrefs.copy(stockfishDepth = targetDepth, stockfishMoveTimeMs = effectiveMoveMs)
            runOnUiThread {
                hudState = hudState.copy(detectedTimeControl = displayTc, prefs = currentPrefs)
            }
            if (autoSwitchModelByTc && !manualSlotPinnedThisGame && gameReview.getUciMoves().size <= 2) {
                val targetSlot = when (tcName) {
                    "Bullet" -> MaiaModelSlot.FAST
                    "Rapid" -> MaiaModelSlot.PRO
                    else -> MaiaModelSlot.BALANCED
                }
                if (engineCoordinator.activeModelSlot != targetSlot && modelManager.getSlotFile(targetSlot) != null) {
                    switchToSlot(targetSlot, silent = true)
                }
            }
        }
    }

    private fun saveElosAndReanalyze() {
        lifecycleScope.launch { prefsRepo.setMaiaElos(currentPrefs.maiaElo1, currentPrefs.maiaElo2) }
        reanalyzeCurrentPosition()
    }

    private fun saveDepthAndReanalyze() {
        userCustomizedSfDepth = true
        currentPrefs = currentPrefs.copy(useStockfishMoveTime = false)
        hudState = hudState.copy(prefs = currentPrefs)
        lifecycleScope.launch {
            prefsRepo.setStockfishConfig(
                depth = currentPrefs.stockfishDepth,
                moveTimeMs = currentPrefs.stockfishMoveTimeMs,
                useMoveTime = false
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
                stealthDotMode = currentPrefs.stealthDotMode,
                blunderShieldEnabled = currentPrefs.blunderShieldEnabled,
                maiaHumanLookahead = currentPrefs.maiaHumanLookahead,
                maiaProOpponentLock = currentPrefs.maiaProOpponentLock,
                maiaLookaheadCandidates = currentPrefs.maiaLookaheadCandidates,
                maiaLookaheadPolicyPct = currentPrefs.maiaLookaheadPolicyPct,
                stockfishFullStrength = currentPrefs.stockfishFullStrength,
                stockfishCustomElo = currentPrefs.stockfishCustomElo
            )
        }
    }

    private fun copyPgnToClipboard() {
        val pgn = gameReview.exportPgn()
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("Maia Vision PGN", pgn))
        Toast.makeText(this, "PGN copied (${gameReview.getUciMoves().size} moves)", Toast.LENGTH_SHORT).show()
    }

    private fun jumpToMoveOnWebSite(plyIndex: Int) {
        val ply1 = plyIndex + 1
        val js = "(function(){ var el = document.querySelector('[data-ply=\"$ply1\"]'); if (el) { el.click(); return 'ok'; } var moves = document.querySelectorAll('l4x kwdb, .tview2 move, rm6 u8t, wc-simple-move-list .node, .move-list .node'); if (moves && moves[$plyIndex]) { moves[$plyIndex].click(); return 'ok'; } return 'none'; })();"
        webView.evaluateJavascript(js) { res ->
            if (res?.contains("ok") == true) {
                hudState = hudState.copy(isReviewOpen = false)
                Toast.makeText(this, "Jumped to move ${(plyIndex / 2) + 1}", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Move list not clickable during live play (use Mini Board preview)", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun performMoveFromArrow(move: Move) {
        val board = lastBoard ?: return
        val now = SystemClock.uptimeMillis()
        if (now - lastArrowMoveAtMs < 450L) return

        val matchingLegalMoves = MoveGenerator.generateLegalMoves(board).filter {
            it.from == move.from && it.to == move.to
        }
        if (matchingLegalMoves.isEmpty()) {
            Toast.makeText(
                this,
                "Move ${move.toUci()} is not available for the current turn",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val promotionChar = when {
            move.promotion != null -> move.promotion.promoChar.toString()
            matchingLegalMoves.first().promotion != null -> "q"
            else -> ""
        }
        lastArrowMoveAtMs = now
        triggerSubtleAlertHaptic()

        val fromAlg = move.from.toAlgebraic()
        val toAlg = move.to.toAlgebraic()
        val js = """
            (function(){
              try {
                var boards = document.querySelectorAll('wc-chess-board, chess-board, [data-cy="board"]');
                var from = '$fromAlg', to = '$toAlg', promo = '$promotionChar';
                for (var i = 0; i < boards.length; i++) {
                  var g = boards[i] && boards[i].game;
                  if (!g || typeof g.move !== 'function' || typeof g.getLegalMoves !== 'function') continue;
                  var legal = g.getLegalMoves() || [];
                  var found = null;
                  for (var j = 0; j < legal.length; j++) {
                    var m = legal[j];
                    if (m.from !== from || m.to !== to) continue;
                    var mp = String(m.promotion || '').toLowerCase();
                    mp = ({queen:'q', rook:'r', bishop:'b', knight:'n'})[mp] || mp;
                    if (!promo || !mp || mp === promo) { found = m; break; }
                  }
                  if (!found) return 'fallback';
                  var payload = Object.assign({}, found, { animate: true, userGenerated: true });
                  if (found.promotion || promo) payload.promotion = promo || 'q';
                  g.move(payload);
                  return 'api-ok';
                }
                return 'fallback';
              } catch (e) { return 'fallback'; }
            })();
        """.trimIndent()

        webView.evaluateJavascript(js) { result ->
            if (result?.trim('"') == "api-ok") {
                arrowMoveHandler.postAtTime(
                    Runnable { afterWebMoveDispatched(promotionChar) },
                    arrowMoveCallbackToken,
                    SystemClock.uptimeMillis() + 180L
                )
            } else {
                performNativeBoardDrag(move, promotionChar)
            }
        }
    }

    private fun performNativeBoardDrag(move: Move, promotionChar: String) {
        val fromPt = arrowCanvas.viewSquareCenter(move.from, lastSiteBoardFlipped)
        val toPt = arrowCanvas.viewSquareCenter(move.to, lastSiteBoardFlipped)
        if (fromPt == null || toPt == null) return

        val sx = fromPt.first
        val sy = fromPt.second
        val ex = toPt.first
        val ey = toPt.second
        val downTime = SystemClock.uptimeMillis()

        dispatchWebTouch(MotionEvent.ACTION_DOWN, sx, sy, downTime)
        for (step in 1..5) {
            val fraction = step / 6f
            arrowMoveHandler.postAtTime(
                Runnable {
                    dispatchWebTouch(
                        MotionEvent.ACTION_MOVE,
                        sx + (ex - sx) * fraction,
                        sy + (ey - sy) * fraction,
                        downTime
                    )
                },
                arrowMoveCallbackToken,
                downTime + step * 20L
            )
        }
        arrowMoveHandler.postAtTime(
            Runnable {
                dispatchWebTouch(MotionEvent.ACTION_UP, ex, ey, downTime)
                arrowMoveHandler.postAtTime(
                    Runnable { afterWebMoveDispatched(promotionChar) },
                    arrowMoveCallbackToken,
                    SystemClock.uptimeMillis() + 180L
                )
            },
            arrowMoveCallbackToken,
            downTime + 130L
        )
    }

    private fun dispatchWebTouch(action: Int, x: Float, y: Float, downTime: Long) {
        val event = MotionEvent.obtain(downTime, SystemClock.uptimeMillis(), action, x, y, 0)
        event.source = InputDevice.SOURCE_TOUCHSCREEN
        try {
            webView.dispatchTouchEvent(event)
        } finally {
            event.recycle()
        }
    }

    private fun afterWebMoveDispatched(promotionChar: String) {
        if (promotionChar.isNotEmpty()) {
            val role = when (promotionChar) {
                "r" -> "rook"
                "b" -> "bishop"
                "n" -> "knight"
                else -> "queen"
            }
            val promoJs = """
                (function(){
                  var piece = document.querySelector('#promotion-choice piece.$role, .promotion-choice piece.$role');
                  if (!piece) return false;
                  var target = piece.closest('square') || piece.parentElement || piece;
                  target.click();
                  return true;
                })();
            """.trimIndent()
            webView.evaluateJavascript(promoJs, null)
        }
        webView.evaluateJavascript(
            "window.__maiaPrevGrid = null; if (window.__maiaForceTick) window.__maiaForceTick();",
            null
        )
    }

    private fun updateArrowCanvasVisibility() {
        val board = lastBoard
        val isMyTurn = if (!hudState.myTurnOnly || board == null) {
            true
        } else {
            val wantColor = if (lastPlayerIsWhite) com.maiavision.chess.Color.WHITE else com.maiavision.chess.Color.BLACK
            board.sideToMove == wantColor
        }
        arrowCanvas.visibility = if (hudState.arrowsEnabled && isMyTurn) View.VISIBLE else View.INVISIBLE
    }

    private fun reanalyzeCurrentPosition() {
        val board = lastBoard ?: return
        engineCoordinator.analyzePosition(board, historyBuffer.toList(), currentPrefs, opponentRating = hudState.opponentRating)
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

    private fun pieceVal(type: PieceType?): Int = when (type) {
        PieceType.PAWN -> 1
        PieceType.KNIGHT, PieceType.BISHOP -> 3
        PieceType.ROOK -> 5
        PieceType.QUEEN -> 9
        else -> 0
    }

    private fun materialScore(board: ChessBoard, color: com.maiavision.chess.Color): Int {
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
    private fun isAdUrl(host: String, fullUrl: String): Boolean {
        val blockedHosts = listOf(
            "doubleclick.net", "googlesyndication.com", "googleadservices.com",
            "pagead2.googlesyndication.com", "adnxs.com", "amazon-adsystem.com",
            "criteo.com", "pubmatic.com", "rubiconproject.com", "taboola.com",
            "outbrain.com", "moatads.com", "scorecardresearch.com", "openx.net",
            "casalemedia.com", "quantserve.com", "ads.chess.com", "adservice.google"
        )
        if (blockedHosts.any { host == it || host.endsWith(".$it") }) return true
        return fullUrl.contains("/pagead/") || fullUrl.contains("prebid") || fullUrl.contains("/adserver/")
    }

    private fun injectCleanCssJs() {
        val hideAdsCss = if (adBlockEnabled) {
            "#board-layout-ad, .board-layout-ad, .sidebar-ad, .ad-banner, " +
                "[class*=\"ad-wrapper\"], [class*=\"ad-slot\"], [class*=\"ad-container\"], " +
                "[data-cy=\"remove-ads\"], a[href*=\"membership/upgrade\"], .upgrade-banner-component, " +
                "iframe[src*=\"doubleclick\"], iframe[src*=\"googlesyndication\"], iframe[id*=\"google_ads\"] " +
                "{ display: none !important; visibility: hidden !important; height: 0 !important; }"
        } else ""
        val zenCss = if (zenMode) {
            " #sb, .nav-menu-area, .base-sidebar, .sidebar-component, " +
                "header#top .site-title-nav, .nav-panel-component " +
                "{ display: none !important; width: 0 !important; }"
        } else ""
        val css = (hideAdsCss + zenCss).replace("'", "\\'")
        val js = "(function(){var el=document.getElementById('maia-clean-style');" +
            "if(!el){el=document.createElement('style');el.id='maia-clean-style';document.head.appendChild(el);}" +
            "el.textContent='" + css + "';})();"
        webView.evaluateJavascript(js, null)
    }

    private fun toggleAdBlock() {
        adBlockEnabled = !adBlockEnabled
        getSharedPreferences("maia_studio_lite", Context.MODE_PRIVATE).edit().putBoolean("ad_block", adBlockEnabled).apply()
        hudState = hudState.copy(adBlockEnabled = adBlockEnabled)
        injectCleanCssJs()
        Toast.makeText(this, if (adBlockEnabled) "Ad Blocker ON" else "Ad Blocker OFF", Toast.LENGTH_SHORT).show()
    }

    private fun toggleZenMode() {
        zenMode = !zenMode
        getSharedPreferences("maia_studio_lite", Context.MODE_PRIVATE).edit().putBoolean("zen_mode", zenMode).apply()
        hudState = hudState.copy(zenMode = zenMode)
        injectCleanCssJs()
    }

    private fun saveDockOffset(dx: Float, dy: Float) {
        getSharedPreferences("maia_studio_lite", Context.MODE_PRIVATE).edit()
            .putFloat("dock_offset_x", dx)
            .putFloat("dock_offset_y", dy)
            .apply()
    }

    private fun saveTelemetryOffset(dx: Float, dy: Float) {
        getSharedPreferences("maia_studio_lite", Context.MODE_PRIVATE).edit()
            .putFloat("telemetry_offset_x", dx)
            .putFloat("telemetry_offset_y", dy)
            .apply()
    }

    private fun selectNeonTheme(theme: StudioNeonTheme) {
        hudState = hudState.copy(neonTheme = theme)
        getSharedPreferences("maia_studio_lite", Context.MODE_PRIVATE).edit()
            .putString("studio_neon_theme", theme.name)
            .apply()
    }

    private fun removeMaiaModel() {
        lifecycleScope.launch {
            engineCoordinator.unloadMaiaModel()
            modelManager.deleteModel(ModelType.MAIA3)
            val diag = engineCoordinator.getMaiaDiagnostics()
            runOnUiThread {
                hudState = hudState.copy(
                    maiaDiagnostics = diag,
                    onnxBanner = OnnxBannerState(
                        kind = OnnxBannerKind.SUCCESS,
                        message = "Maia-3 model removed",
                        tick = System.currentTimeMillis()
                    )
                )
                updateHudFromAnalysis(lastAnalysis)
                pushCanvasState()
            }
        }
    }

    private fun runMaiaSelfTest() {
        if (hudState.isTestingMaia) return
        hudState = hudState.copy(isTestingMaia = true)
        lifecycleScope.launch {
            val diag = engineCoordinator.runMaiaSelfTest(currentPrefs.maiaElo1)
            runOnUiThread {
                val ok = diag.isLoaded && diag.lastError == null && diag.lastTopMove.isNotEmpty()
                hudState = hudState.copy(
                    isTestingMaia = false,
                    maiaDiagnostics = diag,
                    onnxBanner = if (ok) {
                        OnnxBannerState(
                            kind = OnnxBannerKind.SUCCESS,
                            message = "ONNX healthy! Test: ${diag.lastTopMove} (${diag.lastTopProbPct}%) in ${diag.lastInferenceMs}ms",
                            tick = System.currentTimeMillis()
                        )
                    } else {
                        OnnxBannerState(
                            kind = OnnxBannerKind.ERROR,
                            message = diag.lastError ?: "Self-test failed: model returned no move",
                            tick = System.currentTimeMillis()
                        )
                    }
                )
            }
        }
    }

    private fun handleUrlContextChange(url: String?) {
        if (url.isNullOrBlank()) return
        val lower = url.lowercase()
        val puzzle = lower.contains("/puzzles") || lower.contains("/rush") ||
            lower.contains("/analysis") || lower.contains("/training")
        if (hudState.isPuzzleMode != puzzle) {
            hudState = hudState.copy(isPuzzleMode = puzzle)
            if (puzzle) {
                val boostedDepth = maxOf(currentPrefs.stockfishDepth, 18)
                if (boostedDepth != currentPrefs.stockfishDepth) {
                    currentPrefs = currentPrefs.copy(stockfishDepth = boostedDepth)
                    hudState = hudState.copy(prefs = currentPrefs)
                }
            }
        }
        // Auto-reset review when navigating to a brand-new live game ID
        val gameMatch = Regex("""/game/(live|daily)/(\d+)""").find(lower)
        val key = gameMatch?.value ?: ""
        if (key.isNotEmpty() && lastGameUrlKey.isNotEmpty() && key != lastGameUrlKey) {
            resetForNewGame()
        }
        if (key.isNotEmpty()) lastGameUrlKey = key
    }

    private fun checkForGitHubUpdate() {
        Toast.makeText(this, "Checking GitHub Releases...", Toast.LENGTH_SHORT).show()
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val conn = (java.net.URL("https://api.github.com/repos/d0rmammuh/MaiaVision/releases/latest").openConnection() as java.net.HttpURLConnection).apply {
                    connectTimeout = 4000
                    readTimeout = 4000
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "Maia Vision-App")
                }
                if (conn.responseCode == 200) {
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    val json = org.json.JSONObject(body)
                    val tag = json.optString("tag_name", "")
                    val assets = json.optJSONArray("assets")
                    var apkUrl: String? = null
                    if (assets != null) {
                        for (i in 0 until assets.length()) {
                            val a = assets.optJSONObject(i) ?: continue
                            val dl = a.optString("browser_download_url", "")
                            if (dl.endsWith(".apk", ignoreCase = true)) {
                                apkUrl = dl
                                break
                            }
                        }
                    }
                    val targetUrl = apkUrl ?: json.optString("html_url", "https://github.com/d0rmammuh/MaiaVision/releases")
                    runOnUiThread {
                        Toast.makeText(this@WebChessActivity, "Latest: $tag — Opening APK download", Toast.LENGTH_LONG).show()
                        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)))
                    }
                } else {
                    runOnUiThread {
                        Toast.makeText(this@WebChessActivity, "No published release yet — opening Releases page", Toast.LENGTH_SHORT).show()
                        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/d0rmammuh/MaiaVision/releases")))
                    }
                }
            } catch (_: Exception) {
                runOnUiThread {
                    Toast.makeText(this@WebChessActivity, "Could not reach GitHub. Check internet.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun toggleAutoMatchElo() {
        autoMatchOppElo = !autoMatchOppElo
        getSharedPreferences("maia_studio_lite", Context.MODE_PRIVATE).edit().putBoolean("auto_match_elo", autoMatchOppElo).apply()
        hudState = hudState.copy(autoMatchOppElo = autoMatchOppElo)
        if (autoMatchOppElo && hudState.opponentRating != null) {
            lastAutoMatchedOppRating = hudState.opponentRating
            applyOpponentAutoElo(silent = false)
        }
    }

    private fun fetchLiveOpeningBookStrip(fen: String) {
        if (fen == lastOpeningExplorerFen) return
        lastOpeningExplorerFen = fen
        lifecycleScope.launch(Dispatchers.IO) {
            val strip = try {
                val enc = URLEncoder.encode(fen, "UTF-8")
                val url = URL("https://explorer.lichess.ovh/lichess?fen=$enc&speeds=blitz,rapid&ratings=1600,1800,2000&moves=3")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 900
                    readTimeout = 900
                    requestMethod = "GET"
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("User-Agent", "MaiaVision-Android/16.1")
                }
                try {
                    if (conn.responseCode != 200) null
                    else {
                        val body = conn.inputStream.bufferedReader().use { it.readText() }
                        val movesArr = JSONObject(body).optJSONArray("moves")
                        if (movesArr == null || movesArr.length() == 0) null
                        else {
                            val parts = ArrayList<String>(3)
                            for (i in 0 until minOf(movesArr.length(), 3)) {
                                val m = movesArr.getJSONObject(i)
                                val san = m.optString("san", "")
                                val w = m.optInt("white", 0)
                                val d = m.optInt("draws", 0)
                                val b = m.optInt("black", 0)
                                val tot = (w + d + b).coerceAtLeast(1)
                                val winPct = ((w + d * 0.5) * 100.0 / tot).roundToInt()
                                if (san.isNotEmpty()) parts.add("$san $winPct%")
                            }
                            if (parts.isEmpty()) null else "📖 " + parts.joinToString(" • ")
                        }
                    }
                } finally {
                    conn.disconnect()
                }
            } catch (_: Exception) {
                null
            }
            if (fen == lastFen) {
                withContext(Dispatchers.Main) {
                    hudState = hudState.copy(openingBookStrip = strip)
                }
            }
        }
    }

    private fun triggerDoubleTapHaptic() {
        try {
            @Suppress("DEPRECATION")
            val vib = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 45, 70, 55), -1))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(longArrayOf(0, 45, 70, 55), -1)
            }
        } catch (_: Exception) {
        }
    }

    private fun triggerSubtleAlertHaptic() {
        try {
            @Suppress("DEPRECATION")
            val vib = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createOneShot(40L, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(40L)
            }
        } catch (_: Exception) {
        }
    }

    private fun playMicroAlert(kind: Int) {
        if (!soundAlertsEnabled) return
        lifecycleScope.launch(Dispatchers.IO) {
            var tg: ToneGenerator? = null
            try {
                tg = ToneGenerator(AudioManager.STREAM_MUSIC, 38)
                val (tone, durMs) = when (kind) {
                    1 -> ToneGenerator.TONE_PROP_ACK to 120
                    2 -> ToneGenerator.TONE_PROP_BEEP2 to 110
                    else -> ToneGenerator.TONE_PROP_NACK to 85
                }
                tg.startTone(tone, durMs)
                delay(durMs + 90L)
            } catch (_: Exception) {
            } finally {
                try { tg?.release() } catch (_: Exception) {}
            }
        }
    }

    private fun toggleSoundAlerts() {
        soundAlertsEnabled = !soundAlertsEnabled
        getSharedPreferences("maia_studio_lite", Context.MODE_PRIVATE).edit()
            .putBoolean("sound_alerts", soundAlertsEnabled).apply()
        hudState = hudState.copy(soundAlertsEnabled = soundAlertsEnabled)
        if (soundAlertsEnabled) playMicroAlert(1)
    }

    private fun togglePassedPawns() {
        showPassedPawns = !showPassedPawns
        getSharedPreferences("maia_studio_lite", Context.MODE_PRIVATE).edit()
            .putBoolean("show_passed_pawns", showPassedPawns).apply()
        hudState = hudState.copy(showPassedPawns = showPassedPawns)
        pushCanvasState()
    }

    private fun toggleDockedPanel() {
        dockedPanelMode = !dockedPanelMode
        getSharedPreferences("maia_studio_lite", Context.MODE_PRIVATE).edit()
            .putBoolean("docked_panel_mode", dockedPanelMode).apply()
        hudState = hudState.copy(dockedPanelMode = dockedPanelMode)
    }

    private fun toggleAutoSwitchModelByTc() {
        autoSwitchModelByTc = !autoSwitchModelByTc
        getSharedPreferences("maia_studio_lite", Context.MODE_PRIVATE).edit()
            .putBoolean("auto_switch_model_tc", autoSwitchModelByTc).apply()
        hudState = hudState.copy(autoSwitchModelByTc = autoSwitchModelByTc)
    }

    private fun toggleOnBoardTelemetryHud() {
        showOnBoardTelemetryHud = !showOnBoardTelemetryHud
        getSharedPreferences("maia_studio_lite", Context.MODE_PRIVATE).edit()
            .putBoolean("show_onboard_telemetry_hud", showOnBoardTelemetryHud).apply()
        hudState = hudState.copy(showOnBoardTelemetryHud = showOnBoardTelemetryHud)
        pushCanvasState()
    }

    private fun toggleRootAntiKillRam() {
        val next = !rootAntiKillRam
        lifecycleScope.launch(Dispatchers.IO) {
            val hasRoot = RootTurboManager.checkRootAvailable(forceRecheck = hudState.rootAvailable != true)
            if (!hasRoot) {
                runOnUiThread {
                    hudState = hudState.copy(rootAvailable = false, rootAntiKillRam = false)
                    Toast.makeText(this@WebChessActivity, "Root (su) permission not granted", Toast.LENGTH_SHORT).show()
                }
                return@launch
            }
            val ok = RootTurboManager.applyAntiKillRamLock(next)
            if (ok || !next) {
                rootAntiKillRam = next
                getSharedPreferences("maia_studio_lite", Context.MODE_PRIVATE).edit()
                    .putBoolean("root_anti_kill_ram", next).apply()
                runOnUiThread {
                    hudState = hudState.copy(rootAvailable = true, rootAntiKillRam = next)
                    Toast.makeText(
                        this@WebChessActivity,
                        if (next) "Anti-Kill RAM Lock ON (oom_score_adj -500)" else "Anti-Kill RAM Lock OFF",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    private fun toggleRootCpuBoost() {
        val next = !rootCpuBoost
        lifecycleScope.launch(Dispatchers.IO) {
            val hasRoot = RootTurboManager.checkRootAvailable(forceRecheck = hudState.rootAvailable != true)
            if (!hasRoot) {
                runOnUiThread {
                    hudState = hudState.copy(rootAvailable = false, rootCpuBoost = false)
                    Toast.makeText(this@WebChessActivity, "Root (su) permission not granted", Toast.LENGTH_SHORT).show()
                }
                return@launch
            }
            val ok = RootTurboManager.applyCpuPerformanceBoost(next)
            if (ok || !next) {
                rootCpuBoost = next
                getSharedPreferences("maia_studio_lite", Context.MODE_PRIVATE).edit()
                    .putBoolean("root_cpu_boost", next).apply()
                runOnUiThread {
                    hudState = hudState.copy(rootAvailable = true, rootCpuBoost = next)
                    Toast.makeText(
                        this@WebChessActivity,
                        if (next) "Prime-Core CPU Boost ON" else "Prime-Core CPU Boost OFF",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    private fun toggleRootRefresh144() {
        val next = !rootRefresh144
        lifecycleScope.launch(Dispatchers.IO) {
            val hasRoot = RootTurboManager.checkRootAvailable(forceRecheck = hudState.rootAvailable != true)
            if (!hasRoot) {
                runOnUiThread {
                    hudState = hudState.copy(rootAvailable = false, rootRefresh144 = false)
                    Toast.makeText(this@WebChessActivity, "Root (su) permission not granted", Toast.LENGTH_SHORT).show()
                }
                return@launch
            }
            val ok = RootTurboManager.applyRefreshRate144Lock(next)
            if (ok || !next) {
                rootRefresh144 = next
                getSharedPreferences("maia_studio_lite", Context.MODE_PRIVATE).edit()
                    .putBoolean("root_refresh_144", next).apply()
                runOnUiThread {
                    hudState = hudState.copy(rootAvailable = true, rootRefresh144 = next)
                    Toast.makeText(
                        this@WebChessActivity,
                        if (next) "144Hz Refresh Rate Locked (auto-restores on exit)" else "Refresh Rate restored",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    private fun switchToSlot(slot: MaiaModelSlot, silent: Boolean = false) {
        if (hudState.isSwitchingModel) return
        if (!silent) manualSlotPinnedThisGame = true
        hudState = hudState.copy(isSwitchingModel = true)
        lifecycleScope.launch(Dispatchers.IO) {
            val (loadedSlot, targetLoaded) = engineCoordinator.switchMaiaSlot(slot, forceReload = !silent)
            val diag = engineCoordinator.getMaiaDiagnostics()
            val slots = modelManager.getAllSlotStatuses()
            val switchErr = engineCoordinator.lastSlotSwitchError
            runOnUiThread {
                if (loadedSlot != null) {
                    preferredMaiaSlot = loadedSlot
                    getSharedPreferences("maia_studio_lite", Context.MODE_PRIVATE).edit()
                        .putString("preferred_maia_slot", loadedSlot.slotKey).apply()
                }
                hudState = hudState.copy(
                    isSwitchingModel = false,
                    activeSlot = loadedSlot,
                    slotStatuses = slots,
                    maiaDiagnostics = diag
                )
                updateHudFromAnalysis(lastAnalysis)
                if (targetLoaded && loadedSlot != null) {
                    reanalyzeCurrentPosition()
                    if (!silent) {
                        Toast.makeText(
                            this@WebChessActivity,
                            "Active ONNX: ${loadedSlot.badgeEmoji} ${loadedSlot.title} (${diag.fileName})",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                } else if (!silent) {
                    val reason = switchErr ?: if (modelManager.getSlotFile(slot) == null) {
                        "Slot ${slot.title} is not installed yet"
                    } else {
                        "Could not load ${slot.title}"
                    }
                    Toast.makeText(this@WebChessActivity, reason, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun cycleNextInstalledSlot() {
        val installed = modelManager.getAllSlotStatuses().filter { it.isInstalled }.map { it.slot }
        if (installed.isEmpty()) {
            hudState = hudState.copy(isPanelOpen = true)
            Toast.makeText(this, "No ONNX model installed • Download from Engine tab", Toast.LENGTH_SHORT).show()
            return
        }
        if (installed.size == 1) {
            val only = installed.first()
            Toast.makeText(this, "Active ONNX: ${only.badgeEmoji} ${only.fileName}", Toast.LENGTH_SHORT).show()
            return
        }
        val curIdx = installed.indexOf(hudState.activeSlot)
        val next = installed[(curIdx + 1) % installed.size]
        switchToSlot(next)
    }

    private fun downloadSlotModel(slot: MaiaModelSlot) {
        if (hudState.downloadingSlot != null) return
        hudState = hudState.copy(
            downloadingSlot = slot,
            downloadProgressPct = 0,
            downloadProgressLabel = "Connecting to HuggingFace..."
        )
        modelDownloadJob = lifecycleScope.launch {
            val res = modelManager.downloadSlotFromHuggingFace(slot) { dl, total ->
                val pct = if (total > 0L) ((dl * 100L) / total).toInt().coerceIn(0, 100) else 0
                val dlMb = dl / (1024.0 * 1024.0)
                val totMb = total / (1024.0 * 1024.0)
                runOnUiThread {
                    hudState = hudState.copy(
                        downloadProgressPct = pct,
                        downloadProgressLabel = String.format("%.1f / %.0f MB (%d%%)", dlMb, totMb, pct)
                    )
                }
            }
            runOnUiThread {
                hudState = hudState.copy(
                    downloadingSlot = null,
                    downloadProgressPct = 0,
                    downloadProgressLabel = "",
                    slotStatuses = modelManager.getAllSlotStatuses()
                )
                if (res.isSuccess) {
                    switchToSlot(slot)
                } else {
                    val err = res.exceptionOrNull()?.message ?: "Download canceled"
                    Toast.makeText(this@WebChessActivity, "Download failed: $err", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun cancelSlotDownload() {
        modelDownloadJob?.cancel()
        modelDownloadJob = null
        hudState = hudState.copy(
            downloadingSlot = null,
            downloadProgressPct = 0,
            downloadProgressLabel = ""
        )
    }

    private fun deleteSlotModel(slot: MaiaModelSlot) {
        lifecycleScope.launch {
            val wasActive = engineCoordinator.activeModelSlot == slot
            if (wasActive) {
                engineCoordinator.unloadMaiaModel()
            }
            modelManager.deleteSlot(slot)
            if (wasActive) {
                engineCoordinator.switchMaiaSlot(MaiaModelSlot.BALANCED)
            }
            val diag = engineCoordinator.getMaiaDiagnostics()
            val slots = modelManager.getAllSlotStatuses()
            runOnUiThread {
                hudState = hudState.copy(
                    activeSlot = engineCoordinator.activeModelSlot,
                    slotStatuses = slots,
                    maiaDiagnostics = diag
                )
                updateHudFromAnalysis(lastAnalysis)
                Toast.makeText(this@WebChessActivity, "Removed ${slot.title}", Toast.LENGTH_SHORT).show()
            }
        }
    }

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
                lastSiteBoardFlipped = flipped
                val site = obj.optString("site", "Web")
                val turnSrc = obj.optString("turnSrc", "")
                val playerIsWhite = obj.optBoolean("playerWhite", !flipped)
                val clockSec = obj.optInt("clockSec", 0)
                val oppRating = obj.optInt("oppRating", 0).takeIf { it in 400..3500 }

                if (clockSec > 0) applyAutoTimeControl(clockSec)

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
                    val effectiveFlipped = hudState.manualFlipOverride ?: flipped
                    val effectivePlayerWhite = if (hudState.manualFlipOverride != null) !effectiveFlipped else playerIsWhite
                    lastPlayerIsWhite = effectivePlayerWhite
                    arrowCanvas.updateGeometry(boardRect, effectiveFlipped)
                    val rectChanged = hudState.boardLeftPx != boardRect.left ||
                        hudState.boardTopPx != boardRect.top ||
                        hudState.boardRightPx != boardRect.right ||
                        hudState.boardBottomPx != boardRect.bottom
                    if (rectChanged || hudState.isFlipped != effectiveFlipped || (oppRating != null && hudState.opponentRating != oppRating)) {
                        hudState = hudState.copy(
                            isFlipped = effectiveFlipped,
                            opponentRating = oppRating ?: hudState.opponentRating,
                            boardLeftPx = boardRect.left,
                            boardTopPx = boardRect.top,
                            boardRightPx = boardRect.right,
                            boardBottomPx = boardRect.bottom
                        )
                        if (autoMatchOppElo && !hudState.isPuzzleMode && oppRating != null && oppRating != lastAutoMatchedOppRating) {
                            lastAutoMatchedOppRating = oppRating
                            applyOpponentAutoElo(silent = true)
                        }
                    }
                }

                if (fen != lastFen) {
                    val parsedRaw = try {
                        ChessBoard.fromFen(fen)
                    } catch (_: Exception) {
                        null
                    } ?: return

                    if (parsedRaw.findKing(com.maiavision.chess.Color.WHITE) == null ||
                        parsedRaw.findKing(com.maiavision.chess.Color.BLACK) == null
                    ) return

                    val prevBoard = lastBoard
                    val parsed = hudState.manualTurnOverride?.let { parsedRaw.withSideToMove(it) } ?: parsedRaw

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
                        lastMoveMatchedBest = false
                        lastMoveSecondBestGapPct = prevSecondBestGapPct

                        if (moved != null) {
                            val uci = moved.toUci()
                            lastPlayedUci = uci
                            lastBestBeforeMove = prevBestMoveUci
                            gameReview.recordMove(uci)
                            lastMoveMatchedBest = (prevBestMoveUci != null && prevBestMoveUci == uci)
                            val op = OpeningBook.lookup(gameReview.getUciMoves())
                            if (op != null) {
                                lastOpeningName = op
                                if (gameReview.getUciMoves().size <= 12) lastMoveWasBook = true
                            }
                            val movedPiece = parsed.pieceAt(moved.to)
                            val capturedPiece = prevBoard.pieceAt(moved.to)
                            val movedVal = pieceVal(movedPiece?.type)
                            val capturedVal = pieceVal(capturedPiece?.type)
                            val attackedByOpp = parsed.isSquareAttacked(moved.to, parsed.sideToMove)
                            val defendedBySelf = parsed.isSquareAttacked(moved.to, lastMovedByColor)
                            if (movedPiece != null && movedVal >= 3 && attackedByOpp &&
                                !defendedBySelf && (movedVal - capturedVal) >= 2
                            ) {
                                lastMoveWasSacrifice = true
                            }
                        }
                        pendingBadgeFen = fen
                        pendingBadgeEval = lastMoveToSquare != null
                    }

                    if (fen.startsWith("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR") && gameReview.getUciMoves().size >= 2) {
                        runOnUiThread { resetForNewGame() }
                    }
                    lastFen = fen
                    lastBoard = parsed
                    historyBuffer.addLast(parsed)
                    while (historyBuffer.size > 16) historyBuffer.removeFirst()

                    // Engine-First Priority: check Ponder Cache & launch Maia/Stockfish BEFORE tactical scanners!
                    if (legalNow.isNotEmpty()) {
                        engineCoordinator.analyzePosition(parsed, historyBuffer.toList(), currentPrefs, opponentRating = oppRating ?: hudState.opponentRating)
                    } else {
                        engineCoordinator.clearAnalysis()
                    }

                    hangingPieces = TacticalScanner.findHangingOpponentPieces(parsed)
                    dangerPieces = TacticalScanner.findDangerFriendlyPieces(parsed)
                    immediateThreat = TacticalScanner.findImmediateOpponentThreat(parsed)
                    activeOpeningTrap = OpeningTrapBook.detect(parsed, gameReview.summary().moveCount)
                    tacticalMotifs = TacticalScanner.findTacticalMotifs(parsed)
                    val insights = BoardInsightsAnalyzer.analyze(parsed)
                    if (dangerPieces.isNotEmpty() && fen != lastDangerAlertFen) {
                        lastDangerAlertFen = fen
                        if (currentPrefs.blunderVibrationEnabled) triggerSubtleAlertHaptic()
                        playMicroAlert(3)
                    }

                    val turnLabel = if (parsed.sideToMove == com.maiavision.chess.Color.WHITE) "W" else "B"
                    runOnUiThread {
                        hudState = hudState.copy(
                            site = site,
                            turnLabel = turnLabel,
                            turnSource = turnSrc,
                            openingName = lastOpeningName ?: "Live Game",
                            lastBadge = activeMoveBadge,
                            opponentRating = oppRating ?: hudState.opponentRating,
                            boardInsights = insights
                        )
                        updateArrowCanvasVisibility()
                        pushCanvasState()
                    }

                    if (legalNow.isNotEmpty()) {
                        if (gameReview.getUciMoves().size <= 10) {
                            fetchLiveOpeningBookStrip(fen)
                        } else if (hudState.openingBookStrip != null) {
                            runOnUiThread { hudState = hudState.copy(openingBookStrip = null) }
                        }
                    }
                }
            } catch (_: Exception) {
            }
        }
    }

    private fun formatEvalText(res: AnalysisResult): String {
        val mate = res.evalWhiteMate
        if (mate != null) return if (mate > 0) "♔ Mate $mate" else "⚠ -Mate ${abs(mate)}"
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

    override fun onResume() {
        super.onResume()
        if (rootRefresh144 && hudState.rootAvailable == true) {
            lifecycleScope.launch(Dispatchers.IO) {
                RootTurboManager.applyRefreshRate144Lock(true)
            }
        }
    }

    override fun onPause() {
        if (rootRefresh144) {
            kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch {
                RootTurboManager.restoreRefreshRateIfLocked()
            }
        }
        super.onPause()
    }

    override fun onDestroy() {
        arrowMoveHandler.removeCallbacksAndMessages(arrowMoveCallbackToken)
        arrowCanvas.onArrowTap = null
        if (rootRefresh144) {
            kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch {
                RootTurboManager.restoreRefreshRateIfLocked()
            }
        }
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

              function parseClockSeconds(selectors) {
                var maxSec = 0;
                for (var s = 0; s < selectors.length; s++) {
                  var els = document.querySelectorAll(selectors[s]);
                  for (var i = 0; i < els.length; i++) {
                    var txt = (els[i].textContent || '').trim();
                    var m = txt.match(/(\d{1,2}):(\d{2})/);
                    if (m) {
                      var sec = parseInt(m[1], 10) * 60 + parseInt(m[2], 10);
                      if (sec > maxSec) maxSec = sec;
                    }
                  }
                }
                return maxSec;
              }

              function parseOpponentRating(selectors) {
                for (var s = 0; s < selectors.length; s++) {
                  var el = document.querySelector(selectors[s]);
                  if (el) {
                    var m = (el.textContent || '').match(/\b([4-9]\d{2}|[1-3]\d{3})\b/);
                    if (m) return parseInt(m[1], 10);
                  }
                }
                return 0;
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
                if (flat === window.__maiaPrevGrid) return window.__maiaLastSide;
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

              function detectChessComFlipped(board, rect) {
                var sqW = rect.width / 8, sqH = rect.height / 8;
                var root = (board.shadowRoot && board.querySelectorAll('.piece').length === 0) ? board.shadowRoot : board;
                var pieces = root.querySelectorAll('.piece');
                var normalVotes = 0, flippedVotes = 0;
                if (pieces && pieces.length > 0 && sqW > 6 && sqH > 6) {
                  for (var i = 0; i < pieces.length; i++) {
                    var el = pieces[i];
                    var cls = (typeof el.className === 'string') ? el.className : '';
                    var sm = cls.match(/\bsquare-(\d)(\d)\b/);
                    if (!sm) continue;
                    var f = parseInt(sm[1], 10);
                    var r = parseInt(sm[2], 10);
                    if (f < 1 || f > 8 || r < 1 || r > 8) continue;
                    var pr = el.getBoundingClientRect();
                    if (pr.width < 4 || pr.height < 4) continue;
                    var vCol = Math.round(((pr.left + pr.width * 0.5) - rect.left) / sqW - 0.5);
                    var vRow = Math.round(((pr.top + pr.height * 0.5) - rect.top) / sqH - 0.5);
                    var distNormal = Math.abs(vRow - (8 - r)) + Math.abs(vCol - (f - 1));
                    var distFlipped = Math.abs(vRow - (r - 1)) + Math.abs(vCol - (8 - f));
                    if (distFlipped < distNormal) flippedVotes++;
                    else if (distNormal < distFlipped) normalVotes++;
                  }
                }
                if (flippedVotes !== normalVotes) return flippedVotes > normalVotes;

                // Secondary signal: SVG rank coordinate labels ('1' near top = flipped, '8' near top = normal)
                try {
                  var coords = root.querySelectorAll('svg.coordinates text, .coordinates text, text.coordinate-light, text.coordinate-dark');
                  for (var c = 0; c < coords.length; c++) {
                    var t = (coords[c].textContent || '').trim();
                    if (t === '1' || t === '8') {
                      var tr = coords[c].getBoundingClientRect();
                      if (tr.height > 0) {
                        var isTopHalf = (tr.top + tr.height * 0.5) < (rect.top + rect.height * 0.45);
                        if (t === '1' && isTopHalf) return true;
                        if (t === '8' && isTopHalf) return false;
                      }
                    }
                  }
                } catch (e) {}

                // Tertiary signal: DOM class / attribute / board.game options
                if (board.classList.contains('flipped') || board.hasAttribute('flipped') || board.flipped === true) return true;
                try {
                  if (board.game && typeof board.game.getOptions === 'function') {
                    var opts = board.game.getOptions();
                    if (opts && typeof opts.flipped === 'boolean') return opts.flipped;
                  }
                  if (board.game && typeof board.game.getPlayingAs === 'function') {
                    var pa0 = board.game.getPlayingAs();
                    if (pa0 === 2) return true;
                    if (pa0 === 1) return false;
                  }
                } catch (e) {}
                return false;
              }

              function extractChessCom() {
                var board = document.querySelector('wc-chess-board, chess-board, .board');
                if (!board) return null;
                var rect = board.getBoundingClientRect();
                if (rect.width < 80 || rect.height < 80) return null;
                var flipped = detectChessComFlipped(board, rect);
                var playerWhite = !flipped;
                var clockSec = parseClockSeconds(['.clock-component', '[data-cy="clock-time"]', '.clock-time-monospace']);
                var oppRating = parseOpponentRating(['.player-top .user-tagline-rating', '#board-layout-player-top .user-tagline-rating', '.user-tagline-rating']);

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
                        site: 'Chess.com', fen: finalFen, flipped: flipped, playerWhite: playerWhite,
                        turnSrc: 'API', clockSec: clockSec, oppRating: oppRating,
                        vw: window.innerWidth || 0, vh: window.innerHeight || 0,
                        left: rect.left, top: rect.top, right: rect.right, bottom: rect.bottom
                      };
                    }
                  }
                } catch (e) {}

                var pieces = board.querySelectorAll('.piece');
                if (!pieces || pieces.length < 2) return null;

                var grid = Array.from({length:8}, function(){ return Array(8).fill(null); });
                var gridScore = Array.from({length:8}, function(){ return Array(8).fill(-1); });
                pieces.forEach(function(el) {
                  var cls = String(el.className || '');
                  if (cls.indexOf('dragging') >= 0) return;
                  var st = null;
                  try { st = window.getComputedStyle ? window.getComputedStyle(el) : el.style; } catch (e) {}
                  if (st && (st.display === 'none' || st.visibility === 'hidden' || parseFloat(st.opacity || '1') < 0.15)) return;
                  var pm = cls.match(/\b([wb])([pnbrqk])\b/);
                  var sm = cls.match(/\bsquare-(\d)(\d)\b/);
                  if (pm && sm) {
                    var f = parseInt(sm[1], 10) - 1;
                    var r = parseInt(sm[2], 10) - 1;
                    if (f >= 0 && f < 8 && r >= 0 && r < 8) {
                      var inlineStyle = String((el.getAttribute && el.getAttribute('style')) || '');
                      var score = 10;
                      if (cls.indexOf('promotion') >= 0) score += 2;
                      if (inlineStyle.indexOf('transform:') >= 0) score -= 2;
                      if (score >= gridScore[r][f]) {
                        gridScore[r][f] = score;
                        grid[r][f] = pieceChar(pm[1], pm[2]);
                      }
                    }
                  }
                });

                var side = null;
                var src = 'Diff';
                var selNode = document.querySelector('.node.selected, [data-ply].selected');
                if (selNode) {
                  var plyAttr = selNode.getAttribute('data-ply') || (selNode.closest('[data-ply]') && selNode.closest('[data-ply]').getAttribute('data-ply'));
                  if (plyAttr && !isNaN(parseInt(plyAttr, 10))) {
                    side = (parseInt(plyAttr, 10) % 2 === 0) ? 'w' : 'b'; src = 'Ply';
                  } else if (selNode.classList.contains('white')) { side = 'b'; src = 'List'; }
                  else if (selNode.classList.contains('black')) { side = 'w'; src = 'List'; }
                }
                if (!side) {
                  var allNodes = document.querySelectorAll('wc-simple-move-list .node, .move-list .node, [data-ply]');
                  if (allNodes && allNodes.length > 0) {
                    var last = allNodes[allNodes.length - 1];
                    var lp = last.getAttribute('data-ply');
                    if (lp && !isNaN(parseInt(lp, 10))) {
                      side = (parseInt(lp, 10) % 2 === 0) ? 'w' : 'b'; src = 'Ply';
                    } else if (last.classList.contains('white')) { side = 'b'; src = 'List'; }
                    else if (last.classList.contains('black')) { side = 'w'; src = 'List'; }
                  }
                }
                var diffSide = inferTurnFromGridDiff(grid);
                if (!side && diffSide) { side = diffSide; src = 'Diff'; }
                if (!side) { side = window.__maiaLastSide || 'w'; src = window.__maiaLastSrc || 'Init'; }
                window.__maiaLastSide = side;
                window.__maiaLastSrc = src;

                return {
                  site: 'Chess.com', fen: buildFen(grid, side), flipped: flipped, playerWhite: playerWhite,
                  turnSrc: src, clockSec: clockSec, oppRating: oppRating,
                  vw: window.innerWidth || 0, vh: window.innerHeight || 0,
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
                if (!flipped && wrap) {
                  var ranksEl = wrap.querySelector('coords.ranks');
                  if (ranksEl && ranksEl.classList.contains('black')) flipped = true;
                }
                var playerWhite = !flipped;
                var clockSec = parseClockSeconds(['.rclock .time']);
                var oppRating = parseOpponentRating(['.ruser-top rating', '.ruser rating']);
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
                  if (moves && moves.length > 0) { side = (moves.length % 2 === 0) ? 'w' : 'b'; src = 'Ply'; }
                }
                var diffSide = inferTurnFromGridDiff(grid);
                if (!side && diffSide) { side = diffSide; src = 'Diff'; }
                if (!side) { side = window.__maiaLastSide || 'w'; src = window.__maiaLastSrc || 'Init'; }
                window.__maiaLastSide = side;
                window.__maiaLastSrc = src;

                return {
                  site: 'Lichess', fen: buildFen(grid, side), flipped: flipped, playerWhite: playerWhite,
                  turnSrc: src, clockSec: clockSec, oppRating: oppRating,
                  vw: window.innerWidth || 0, vh: window.innerHeight || 0,
                  left: rect.left, top: rect.top, right: rect.right, bottom: rect.bottom
                };
              }

              window.__maiaLastPayloadKey = '';
              function tick(force) {
                try {
                  // v20.2 Mid-Drag Phantom FEN Flicker Filter: skip transient frames while a piece is mid-drag
                  if (force !== true && document.querySelector('.dragging, piece.dragging, .piece.dragging')) {
                    return;
                  }
                  var data = extractChessCom() || extractLichess();
                  if (data && window.MaiaBridge) {
                    var pKey = data.fen + '|' + data.flipped + '|' + Math.round(data.left) + ',' + Math.round(data.top) + ',' + Math.round(data.right) + '|' + data.clockSec + '|' + data.oppRating;
                    if (force === true || pKey !== window.__maiaLastPayloadKey) {
                      window.__maiaLastPayloadKey = pKey;
                      window.MaiaBridge.onBoardState(JSON.stringify(data));
                    }
                  }
                } catch (e) {}
              }

              window.__maiaForceTick = function() { tick(true); };
              setInterval(function() { tick(false); }, 80);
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
    onTogglePureStockfish: () -> Unit,
    onToggleAutoMatchElo: () -> Unit,
    onSelectOppEloOffset: (Int) -> Unit,
    onApplyOppAutoElo: () -> Unit,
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
    onToggleTactics: () -> Unit,
    onOpenReview: () -> Unit,
    onCloseReview: () -> Unit,
    onJumpToPly: (Int) -> Unit,
    onCopyPgn: () -> Unit,
    onUpdatePalette: (ArrowColorPalette) -> Unit,
    onToggleAdBlock: () -> Unit,
    onToggleZenMode: () -> Unit,
    onImportMaiaModel: () -> Unit,
    onRemoveMaiaModel: () -> Unit,
    onRunMaiaSelfTest: () -> Unit,
    onDismissOnnxBanner: () -> Unit,
    onSelectNeonTheme: (StudioNeonTheme) -> Unit,
    onSaveDockOffset: (Float, Float) -> Unit,
    onSaveTelemetryOffset: (Float, Float) -> Unit,
    onCheckAppUpdate: () -> Unit,
    onToggleSoundAlerts: () -> Unit,
    onTogglePassedPawns: () -> Unit,
    onToggleDockedPanel: () -> Unit,
    onOpenChangelog: () -> Unit,
    onCloseChangelog: () -> Unit,
    onCycleSlot: () -> Unit,
    onActivateSlot: (MaiaModelSlot) -> Unit,
    onDownloadSlot: (MaiaModelSlot) -> Unit,
    onCancelDownload: () -> Unit,
    onImportSlot: (MaiaModelSlot) -> Unit,
    onDeleteSlot: (MaiaModelSlot) -> Unit,
    onToggleAutoSwitchModel: () -> Unit,
    onToggleOnBoardTelemetryHud: () -> Unit,
    onToggleRootAntiKillRam: () -> Unit,
    onToggleRootCpuBoost: () -> Unit,
    onToggleRootRefresh144: () -> Unit
) {
    var dockOffsetX by remember { mutableFloatStateOf(state.savedDockX) }
    var dockOffsetY by remember { mutableFloatStateOf(state.savedDockY) }
    var telemetryOffsetX by remember { mutableFloatStateOf(state.savedTelemetryX) }
    var telemetryOffsetY by remember { mutableFloatStateOf(state.savedTelemetryY) }
    var lastInteractionTick by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var isDimmed by remember { mutableStateOf(false) }

    LaunchedEffect(lastInteractionTick, state.isPanelOpen, state.isReviewOpen) {
        isDimmed = false
        if (!state.isPanelOpen && !state.isReviewOpen) {
            delay(5000L)
            isDimmed = true
        }
    }

    val dockAlpha by animateFloatAsState(
        targetValue = if (isDimmed) 0.86f else 1.0f,
        animationSpec = tween(durationMillis = 320),
        label = "dockAlpha"
    )

    fun wakeDock() {
        lastInteractionTick = System.currentTimeMillis()
        isDimmed = false
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // v20.3: Double-Width Jetpack Compose Glass Eval Bar anchored 1:1 to chessboard left edge
        val boardW = state.boardRightPx - state.boardLeftPx
        val boardH = state.boardBottomPx - state.boardTopPx
        if (state.prefs.showEvalBar && state.arrowsEnabled && boardW >= 80 && boardH >= 80) {
            val density = LocalDensity.current
            val barWidthPx = with(density) { 34.dp.roundToPx() }
            val gapPx = with(density) { 7.dp.roundToPx() }
            val barX = if (state.boardLeftPx - barWidthPx - gapPx >= 4) {
                state.boardLeftPx - barWidthPx - gapPx
            } else {
                (state.boardRightPx + gapPx)
            }
            val barHeightDp = with(density) { boardH.toDp() }
            ComposeGlassEvalBar(
                whiteWinPct = state.whiteWinPct,
                evalScore = state.evalScore,
                isFlipped = state.isFlipped,
                modifier = Modifier
                    .offset { IntOffset(barX, state.boardTopPx) }
                    .height(barHeightDp)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(12.dp)
        ) {
        // Draggable Auto-Dim Floating Glass Dock (Bottom-Right default)
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset { IntOffset(dockOffsetX.roundToInt(), dockOffsetY.roundToInt()) }
                .alpha(dockAlpha)
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { wakeDock() },
                        onDragEnd = { onSaveDockOffset(dockOffsetX, dockOffsetY) },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            dockOffsetX += dragAmount.x
                            dockOffsetY += dragAmount.y
                        }
                    )
                },
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            // Critical alerts (Mate, Opp Blunder, Human Trap) now render directly on-board for instant visibility

            // 3-Move Continuation Line Pill
            if (state.continuationLine != null && state.arrowsEnabled && !state.isPanelOpen && !state.isReviewOpen) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ComposeColor(0xDC0B1120),
                    border = BorderStroke(1.dp, ComposeColor(0xFF1E293B))
                ) {
                    Text(
                        text = state.continuationLine,
                        color = ComposeColor(0xFF94A3B8),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            // v20.0 Compact Vertical Pro Move Card (Rating Badge + SAN Move + ⛔ Don't Play Blunder Stop + Optional 4th SF)
            if (state.preMovePreviews.isNotEmpty() && state.arrowsEnabled && !state.isPanelOpen && !state.isReviewOpen) {
                VerticalProMoveCard(
                    rows = state.preMovePreviews.map { item ->
                        ProMoveRowUi(
                            ratingBadge = item.ratingBadge.ifEmpty { "Maia" },
                            sanMove = item.sanMove,
                            evalLabel = item.evalLabel,
                            probFraction = item.probFraction,
                            accentColor = ComposeColor(Color.parseColor(item.accentHex)),
                            isStockfish = item.isStockfish,
                            isBlunder = item.isBlunder,
                            blunderReason = item.blunderReason,
                            isConsensus = item.isConsensus,
                            matchesSf = item.matchesSf,
                            isRecommendedSafe = item.isRecommendedSafe
                        )
                    }
                )
            }

            // Redesigned 2-Row Frosted Neon Glass Command Pill v2 (v19.0)
            MaiaCommandPillV2(
                evalScore = state.evalScore,
                detectedTimeControl = state.detectedTimeControl,
                isPuzzleMode = state.isPuzzleMode,
                pureStockfishMode = state.pureStockfishMode,
                maiaElo1 = state.prefs.maiaElo1,
                activeSlot = state.activeSlot,
                maiaDiagnostics = state.maiaDiagnostics,
                isSwitchingModel = state.isSwitchingModel,
                arrowsEnabled = state.arrowsEnabled,
                isPanelOpen = state.isPanelOpen,
                isReviewOpen = state.isReviewOpen,
                manualFlipOverride = state.manualFlipOverride,
                theme = state.neonTheme,
                onWakeDock = { wakeDock() },
                onCycleSlot = onCycleSlot,
                onTogglePureStockfish = onTogglePureStockfish,
                onToggleArrows = onToggleArrows,
                onToggleFlip = onToggleFlip,
                onForceSync = onForceSync,
                onOpenReview = onOpenReview,
                onTogglePanel = onTogglePanel
            )
        }

        // v17.3 Minimal Glassmorphism + Subtle Neon Studio Drawer
        var selectedTab by remember { mutableIntStateOf(0) }
        val theme = state.neonTheme
        val isTabletWidth = LocalConfiguration.current.screenWidthDp >= 600
        val isDockedPanel = state.dockedPanelMode && isTabletWidth
        AnimatedVisibility(
            visible = state.isPanelOpen,
            enter = slideInHorizontally(initialOffsetX = { it }) + fadeIn(tween(220)),
            exit = slideOutHorizontally(targetOffsetX = { it }) + fadeOut(tween(180)),
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            val drawerShape = if (isDockedPanel) {
                RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp, topEnd = 0.dp, bottomEnd = 0.dp)
            } else {
                RoundedCornerShape(26.dp)
            }
            val drawerBaseMod = if (isDockedPanel) {
                Modifier
                    .width(332.dp)
                    .fillMaxHeight()
            } else {
                Modifier
                    .widthIn(min = 296.dp, max = 338.dp)
                    .padding(bottom = 64.dp)
            }
            Box(
                modifier = drawerBaseMod
                    .clip(drawerShape)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                theme.surfaceTint.copy(alpha = 0.96f),
                                ComposeColor(0xF5070B19),
                                ComposeColor(0xF7090D1F)
                            )
                        )
                    )
                    .border(
                        width = 1.4.dp,
                        brush = Brush.linearGradient(
                            listOf(
                                ComposeColor(0xFF00D4FF),
                                ComposeColor(0xFF3B82F6),
                                ComposeColor(0xFF8B5CF6),
                                ComposeColor(0xFFD946EF)
                            )
                        ),
                        shape = drawerShape
                    )
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(13.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Neon Header with Glowing Knight Emblem
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.size(30.dp)) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = ComposeColor(0xFFCBD5E1),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Image(
                            painter = painterResource(id = R.drawable.ic_maia_vision_logo),
                            contentDescription = "Maia Vision",
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(9.dp))
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onOpenChangelog() }
                        ) {
                            Text(
                                text = "Maia Vision",
                                color = ComposeColor.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            val tc = if (state.detectedTimeControl.isNotEmpty()) " • ${state.detectedTimeControl}" else ""
                            val modeTag = if (state.isPuzzleMode) " • Deep" else ""
                            Text(
                                text = "v20.5 • ${state.site} • ${state.turnLabel}$tc$modeTag",
                                color = theme.primary,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = onTogglePanel, modifier = Modifier.size(30.dp)) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Close",
                                tint = ComposeColor(0xFF94A3B8),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // 3-Tab Neon Segmented Bar (Play | Engine | Display)
                    NeonSegmentedTabs(
                        selectedTab = selectedTab,
                        theme = theme,
                        onSelect = { selectedTab = it }
                    )

                    // Smooth Slide Transition between Tabs
                    AnimatedContent(
                        targetState = selectedTab,
                        transitionSpec = {
                            if (targetState > initialState) {
                                (slideInHorizontally(tween(240)) { it / 3 } + fadeIn(tween(200)))
                                    .togetherWith(slideOutHorizontally(tween(200)) { -it / 3 } + fadeOut(tween(150)))
                            } else {
                                (slideInHorizontally(tween(240)) { -it / 3 } + fadeIn(tween(200)))
                                    .togetherWith(slideOutHorizontally(tween(200)) { it / 3 } + fadeOut(tween(150)))
                            }
                        },
                        label = "studioTabSlide"
                    ) { tab ->
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            when (tab) {
                                0 -> {
                                    // TAB 0: PLAY
                                    NeonGlassCard(theme = theme) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(30.dp)
                                                    .clip(RoundedCornerShape(9.dp))
                                                    .background(theme.primary.copy(alpha = 0.16f))
                                                    .border(1.dp, theme.primary.copy(alpha = 0.4f), RoundedCornerShape(9.dp)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Rounded.GpsFixed, contentDescription = null, tint = theme.primary, modifier = Modifier.size(17.dp))
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = state.openingName,
                                                    color = ComposeColor.White,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                val accText = if (state.moveCount >= 2) {
                                                    "Live Accuracy: ${state.accuracyPct}% • ${state.moveCount} moves"
                                                } else {
                                                    "Ready for live move tracking"
                                                }
                                                Text(
                                                    text = accText,
                                                    color = ComposeColor(0xFF7E8CA6),
                                                    fontSize = 10.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }

                                    if (state.humanEngineSplitNote != null) {
                                        HumanEngineSplitBanner(
                                            splitNote = state.humanEngineSplitNote,
                                            theme = theme
                                        )
                                    }

                                    if (state.openingBookStrip != null) {
                                        NeonGlassCard(
                                            theme = theme,
                                            accentBorder = ComposeColor(0xFF10B981)
                                        ) {
                                            Text(
                                                text = state.openingBookStrip,
                                                color = ComposeColor(0xFF6EE7B7),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }

                                    // Auto-Match Opp ELO Card with Glowing Offset Chips
                                    NeonGlassCard(theme = theme) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { onToggleAutoMatchElo() },
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = ComposeColor(0xFFFBBF24), modifier = Modifier.size(18.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                val oppSub = if (state.opponentRating != null) {
                                                    " (${state.opponentRating} +${state.oppEloOffset})"
                                                } else {
                                                    " (+${state.oppEloOffset})"
                                                }
                                                Text(
                                                    text = "Auto-Match Opp ELO$oppSub",
                                                    color = ComposeColor.White,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "Automatically match opponent strength",
                                                    color = ComposeColor(0xFF7E8CA6),
                                                    fontSize = 9.5.sp
                                                )
                                            }
                                            NeonSpringSwitch(
                                                checked = state.autoMatchOppElo,
                                                theme = theme,
                                                onToggle = onToggleAutoMatchElo
                                            )
                                        }
                                        if (state.autoMatchOppElo) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                listOf(0, 50, 100, 200, 300, 400).forEach { offset ->
                                                    val selected = state.oppEloOffset == offset
                                                    val chipShape = RoundedCornerShape(9.dp)
                                                    Box(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .clip(chipShape)
                                                            .background(
                                                                if (selected) theme.primary.copy(alpha = 0.28f)
                                                                else ComposeColor(0xFF131B33)
                                                            )
                                                            .border(
                                                                1.dp,
                                                                if (selected) theme.primary else ComposeColor.White.copy(alpha = 0.10f),
                                                                chipShape
                                                            )
                                                            .clickable { onSelectOppEloOffset(offset) }
                                                            .padding(vertical = 5.dp),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(
                                                            text = "+$offset",
                                                            color = if (selected) ComposeColor.White else ComposeColor(0xFF94A3B8),
                                                            fontSize = 9.5.sp,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // Speed Profile Glass Card
                                    NeonGlassCard(theme = theme) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(Icons.Rounded.Bolt, contentDescription = null, tint = theme.primary, modifier = Modifier.size(16.dp))
                                            Text("Speed Profile", color = ComposeColor.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            SpeedPreset.entries.forEach { preset ->
                                                val active = state.prefs.speedPreset == preset
                                                val pShape = RoundedCornerShape(10.dp)
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(pShape)
                                                        .background(
                                                            if (active) Brush.horizontalGradient(
                                                                listOf(ComposeColor(0xFF06B6D4), ComposeColor(0xFF00D4FF))
                                                            ) else Brush.horizontalGradient(
                                                                listOf(ComposeColor(0xFF121A32), ComposeColor(0xFF121A32))
                                                            )
                                                        )
                                                        .border(
                                                            if (active) 1.2.dp else 1.dp,
                                                            if (active) ComposeColor(0xFF67E8F9) else ComposeColor.White.copy(alpha = 0.12f),
                                                            pShape
                                                        )
                                                        .clickable { onSelectSpeed(preset) }
                                                        .padding(vertical = 6.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = preset.shortLabel,
                                                        color = if (active) ComposeColor.White else ComposeColor(0xFF94A3B8),
                                                        fontSize = 10.5.sp,
                                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // Quick Controls (Unique controls only; Flip & Sync live on Floating Pill)
                                    NeonGlassCard(theme = theme) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(Icons.Rounded.Bolt, contentDescription = null, tint = theme.primary, modifier = Modifier.size(15.dp))
                                            Text("Turn & Controls", color = ComposeColor.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                            StudioChip(
                                                label = if (state.myTurnOnly) "My Turn: ON" else "My Turn",
                                                active = state.myTurnOnly,
                                                activeColor = theme.primary.copy(alpha = 0.35f),
                                                onClick = onToggleMyTurn
                                            )
                                            val turnText = when (state.manualTurnOverride) {
                                                com.maiavision.chess.Color.WHITE -> "Turn: W*"
                                                com.maiavision.chess.Color.BLACK -> "Turn: B*"
                                                null -> "Turn: Auto"
                                            }
                                            StudioChip(turnText, state.manualTurnOverride != null, theme.primary.copy(alpha = 0.45f), onToggleTurnOverride)
                                        }
                                        if (state.opponentRating != null) {
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                                StudioChip("Match Opp ${state.opponentRating} (+${state.oppEloOffset})", true, ComposeColor(0xFF0D9488), onApplyOppAutoElo)
                                            }
                                        }
                                    }

                                    // Chess.com | Lichess Split Bar
                                    NeonGlassCard(theme = theme, contentPadding = PaddingValues(4.dp)) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            val chessActive = state.site == "Chess.com"
                                            val lichessActive = state.site == "Lichess"
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(11.dp))
                                                    .background(if (chessActive) theme.primary.copy(alpha = 0.24f) else ComposeColor.Transparent)
                                                    .border(
                                                        1.dp,
                                                        if (chessActive) theme.primary.copy(alpha = 0.7f) else ComposeColor.Transparent,
                                                        RoundedCornerShape(11.dp)
                                                    )
                                                    .clickable { onLoadSite(WebChessActivity.URL_CHESS_COM) }
                                                    .padding(vertical = 7.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                                    Icon(Icons.Rounded.Language, contentDescription = null, tint = if (chessActive) theme.primary else ComposeColor(0xFF94A3B8), modifier = Modifier.size(14.dp))
                                                    Text("Chess.com", color = if (chessActive) ComposeColor.White else ComposeColor(0xFF94A3B8), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(11.dp))
                                                    .background(if (lichessActive) theme.secondary.copy(alpha = 0.28f) else ComposeColor.Transparent)
                                                    .border(
                                                        1.dp,
                                                        if (lichessActive) theme.secondary.copy(alpha = 0.75f) else ComposeColor.Transparent,
                                                        RoundedCornerShape(11.dp)
                                                    )
                                                    .clickable { onLoadSite(WebChessActivity.URL_LICHESS) }
                                                    .padding(vertical = 7.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                                    Icon(Icons.Rounded.Star, contentDescription = null, tint = if (lichessActive) theme.secondary else ComposeColor(0xFF94A3B8), modifier = Modifier.size(14.dp))
                                                    Text("Lichess", color = if (lichessActive) ComposeColor.White else ComposeColor(0xFF94A3B8), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }

                                    // Review & Copy PGN Buttons
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                        FilledTonalButton(
                                            onClick = onOpenReview,
                                            colors = ButtonDefaults.filledTonalButtonColors(
                                                containerColor = theme.primary.copy(alpha = 0.25f),
                                                contentColor = ComposeColor.White
                                            ),
                                            modifier = Modifier.weight(1f).height(36.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp)
                                        ) {
                                            Icon(Icons.Rounded.Assessment, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(5.dp))
                                            Text("Review", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                        }
                                        FilledTonalButton(
                                            onClick = onCopyPgn,
                                            colors = ButtonDefaults.filledTonalButtonColors(
                                                containerColor = ComposeColor(0xFF161F3A),
                                                contentColor = ComposeColor(0xFFE2E8F0)
                                            ),
                                            modifier = Modifier.weight(1f).height(36.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp)
                                        ) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(5.dp))
                                            Text("Copy PGN", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }

                                1 -> {
                                    // TAB 1: ENGINE
                                    NeonGlassCard(
                                        theme = theme,
                                        accentBorder = ComposeColor(0xFF10B981).copy(alpha = 0.5f)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(8.dp)
                                                        .clip(CircleShape)
                                                        .background(ComposeColor(0xFF10B981))
                                                )
                                                Column {
                                                    Text("Active Engine", color = ComposeColor.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                    Text(
                                                        text = if (state.pureStockfishMode) "Stockfish Only" else "Maia (Primary)",
                                                        color = ComposeColor(0xFF7E8CA6),
                                                        fontSize = 10.sp
                                                    )
                                                }
                                            }
                                            Surface(
                                                shape = CircleShape,
                                                color = ComposeColor(0xFF132238),
                                                border = BorderStroke(1.dp, theme.primary.copy(alpha = 0.5f))
                                            ) {
                                                Text(
                                                    text = state.engineStatusLabel,
                                                    color = theme.primary,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }

                                    NeonSliderCard(
                                        title = "Maia Primary ELO",
                                        rangeLabel = "(600 - 2600)",
                                        icon = Icons.Rounded.EmojiEvents,
                                        accent = theme.primary,
                                        value = state.prefs.maiaElo1,
                                        minValue = 600,
                                        maxValue = 2600,
                                        step = 50,
                                        theme = theme,
                                        onValueChange = onElo1Change,
                                        onFinished = onEloCommit
                                    )

                                    // v21.0: 3 One-Tap Smart Presets so conflicting sliders never weaken Maia
                                    NeonGlassCard(theme = theme) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ComposeColor(0xFF10B981), modifier = Modifier.size(15.dp))
                                            Text("Quick Engine Presets", color = ComposeColor.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            val isBulletSafe = state.prefs.blunderShieldEnabled && state.prefs.maiaLookaheadCandidates <= 3 && state.prefs.maiaLookaheadPolicyPct >= 72
                                            val isBalanced = state.prefs.blunderShieldEnabled && state.prefs.maiaLookaheadCandidates >= 4 && state.prefs.maiaLookaheadPolicyPct in 65..74
                                            val isPureMaia = !state.prefs.showStockfish && state.prefs.maiaLookaheadPolicyPct >= 75
                                            StudioChip(
                                                label = "Bullet Safe",
                                                active = isBulletSafe,
                                                activeColor = ComposeColor(0xFF10B981).copy(alpha = 0.45f),
                                                onClick = {
                                                    onTogglePref {
                                                        it.copy(
                                                            blunderShieldEnabled = true,
                                                            maiaProOpponentLock = true,
                                                            maiaHumanLookahead = true,
                                                            maiaLookaheadCandidates = 3,
                                                            maiaLookaheadPolicyPct = 75,
                                                            showStockfish = true,
                                                            stockfishDepth = 12
                                                        )
                                                    }
                                                }
                                            )
                                            StudioChip(
                                                label = "Balanced",
                                                active = isBalanced,
                                                activeColor = ComposeColor(0xFF38BDF8).copy(alpha = 0.45f),
                                                onClick = {
                                                    onTogglePref {
                                                        it.copy(
                                                            blunderShieldEnabled = true,
                                                            maiaProOpponentLock = true,
                                                            maiaHumanLookahead = true,
                                                            maiaLookaheadCandidates = 4,
                                                            maiaLookaheadPolicyPct = 70,
                                                            showStockfish = true,
                                                            stockfishDepth = 15
                                                        )
                                                    }
                                                }
                                            )
                                            StudioChip(
                                                label = "Pure Maia",
                                                active = isPureMaia,
                                                activeColor = theme.secondary.copy(alpha = 0.45f),
                                                onClick = {
                                                    onTogglePref {
                                                        it.copy(
                                                            blunderShieldEnabled = true,
                                                            maiaProOpponentLock = true,
                                                            maiaHumanLookahead = true,
                                                            maiaLookaheadCandidates = 3,
                                                            maiaLookaheadPolicyPct = 80,
                                                            showStockfish = false
                                                        )
                                                    }
                                                }
                                            )
                                        }
                                        Text(
                                            text = "Bullet Safe = fast 3-move check + 75% Policy + Blunder Shield. Balanced = 4-move + 70% Policy. Pure Maia = hides SF arrow.",
                                            color = ComposeColor(0xFF94A3B8),
                                            fontSize = 9.5.sp
                                        )
                                    }

                                    NeonSliderCard(
                                        title = "Maia Secondary ELO",
                                        rangeLabel = "(600 - 2600)",
                                        icon = Icons.Rounded.Star,
                                        accent = theme.secondary,
                                        value = state.prefs.maiaElo2,
                                        minValue = 600,
                                        maxValue = 2600,
                                        step = 50,
                                        theme = theme,
                                        onValueChange = onElo2Change,
                                        onFinished = onEloCommit
                                    )

                                    NeonSliderCard(
                                        title = "Stockfish Depth",
                                        rangeLabel = "(6 - 24)",
                                        icon = Icons.Rounded.Speed,
                                        accent = ComposeColor(0xFF38BDF8),
                                        value = state.prefs.stockfishDepth,
                                        minValue = 6,
                                        maxValue = 24,
                                        step = 1,
                                        theme = theme,
                                        onValueChange = onDepthChange,
                                        onFinished = onDepthCommit
                                    )
                                    Text(
                                        text = "Controls how many moves ahead Stockfish searches (higher = stronger, slower).",
                                        color = ComposeColor(0xFF94A3B8),
                                        fontSize = 9.5.sp,
                                        modifier = Modifier.padding(horizontal = 4.dp)
                                    )

                                    NeonGlassCard(theme = theme) {
                                        NeonToggleCard(
                                            title = "Stockfish Full Strength (~3650+)",
                                            subtitle = "No Elo cap (Skill Level 20). Turn OFF to pick custom Elo (1320–3190).",
                                            icon = Icons.Rounded.Bolt,
                                            iconTint = ComposeColor(0xFF38BDF8),
                                            checked = state.prefs.stockfishFullStrength,
                                            theme = theme
                                        ) {
                                            onTogglePref { it.copy(stockfishFullStrength = !it.stockfishFullStrength) }
                                        }
                                        if (!state.prefs.stockfishFullStrength) {
                                            NeonSliderCard(
                                                title = "Stockfish Custom Elo",
                                                rangeLabel = "(1320 - 3190)",
                                                icon = Icons.Rounded.GpsFixed,
                                                accent = ComposeColor(0xFF38BDF8),
                                                value = state.prefs.stockfishCustomElo,
                                                minValue = 1320,
                                                maxValue = 3190,
                                                step = 50,
                                                theme = theme,
                                                onValueChange = { v ->
                                                    onTogglePref { it.copy(stockfishCustomElo = v) }
                                                },
                                                onFinished = {}
                                            )
                                            Text(
                                                text = "Caps Stockfish strength between 1320 and 3190 UCI Elo (above 3190 uses Full Strength).",
                                                color = ComposeColor(0xFF94A3B8),
                                                fontSize = 9.5.sp,
                                                modifier = Modifier.padding(horizontal = 4.dp)
                                            )
                                        }
                                    }

                                    NeonToggleCard(
                                        title = "Show Stockfish Best Line",
                                        subtitle = "4th optional animated Stockfish arrow at your custom strength & depth",
                                        icon = Icons.Rounded.Memory,
                                        iconTint = ComposeColor(0xFF38BDF8),
                                        checked = state.prefs.showStockfish,
                                        theme = theme,
                                        guide = SettingGuideInfo(
                                            howItWorks = "Maia-র ৩টি হিউম্যান অ্যারোর পাশাপাশি ৪র্থ লাইন হিসেবে Stockfish-এর সেরা চাল দেখায়।",
                                            bestSetting = "ON রাখুন — ট্যাকটিকস ও মেট মিস হচ্ছে কি না সাথে সাথে মিলিয়ে নেওয়া যাবে।",
                                            avoidSetting = "পুরোপুরি পিওর হিউম্যান খেলা চাইলে OFF রাখতে পারেন।",
                                            redNote = "শুধু Stockfish লাইন অন্ধভাবে অনুসরণ করলে খেলা রোবটিক মনে হতে পারে।"
                                        )
                                    ) {
                                        onTogglePref { it.copy(showStockfish = !it.showStockfish) }
                                    }

                                    NeonToggleCard(
                                        title = "Maia Pro Opponent Lock",
                                        subtitle = "Always assume equal opponent Elo (e.g. 2500 vs 2500) for solid play",
                                        icon = Icons.Rounded.VerifiedUser,
                                        iconTint = ComposeColor(0xFF10B981),
                                        checked = state.prefs.maiaProOpponentLock,
                                        theme = theme,
                                        guide = SettingGuideInfo(
                                            howItWorks = "প্রতিপক্ষের রেটিং কম (যেমন 1800) হলেও Maia-কে সবসময় self = oppo (যেমন 2500 vs 2500) হিসেবে ইনপুট দেয়।",
                                            bestSetting = "সবসময় ON রাখুন — এতে Maia প্রতিপক্ষকে দুর্বল ভেবে স্লপি বা ঝুঁকিপূর্ণ চাল দেবে না।",
                                            avoidSetting = "OFF রাখলে কম রেটিংয়ের সাথে খেলার সময় Maia সহজ ও হালকা চাল দিতে পারে।"
                                        )
                                    ) {
                                        onTogglePref { it.copy(maiaProOpponentLock = !it.maiaProOpponentLock) }
                                    }

                                    NeonGlassCard(theme = theme) {
                                        NeonToggleCard(
                                            title = "Maia-3 Human Lookahead",
                                            subtitle = "2-ply Maia opponent-reply check before ranking moves (OFF = instant 0-ply)",
                                            icon = Icons.Rounded.AutoAwesome,
                                            iconTint = ComposeColor(0xFF00D4FF),
                                            checked = state.prefs.maiaHumanLookahead,
                                            theme = theme,
                                            guide = SettingGuideInfo(
                                                howItWorks = "Maia-র সেরা ২–৫টি চাল নিজে খেলে প্রতিপক্ষের রিপ্লাই দেখে Value Head দিয়ে রি-র‍্যাঙ্ক করে।",
                                                bestSetting = "Blitz/Rapid-এ ON (Candidates 4–5, Policy 60–70%)। Bullet-এ Candidates 2–3।",
                                                avoidSetting = "Policy 40%-এর নিচে নামালে নয়েজি Value Head ভালো হিউম্যান চাল নষ্ট করতে পারে।",
                                                redNote = "79M মডেলে Candidates = 5 দিলে প্রতি চালে একটু বেশি সময় লাগবে — বুলেটে 23M ভালো।"
                                            )
                                        ) {
                                            onTogglePref { it.copy(maiaHumanLookahead = !it.maiaHumanLookahead) }
                                        }
                                        if (state.prefs.maiaHumanLookahead) {
                                            NeonSliderCard(
                                                title = "Lookahead Candidates",
                                                rangeLabel = "(2 - 5)",
                                                icon = Icons.Rounded.AutoAwesome,
                                                accent = ComposeColor(0xFF00D4FF),
                                                value = state.prefs.maiaLookaheadCandidates,
                                                minValue = 2,
                                                maxValue = 5,
                                                step = 1,
                                                theme = theme,
                                                onValueChange = { v ->
                                                    onTogglePref { it.copy(maiaLookaheadCandidates = v) }
                                                },
                                                onFinished = {}
                                            )
                                            Text(
                                                text = "How many top Maia moves to verify 2 plies ahead (5 = stronger, 2–3 = faster for Bullet).",
                                                color = ComposeColor(0xFF94A3B8),
                                                fontSize = 9.5.sp,
                                                modifier = Modifier.padding(horizontal = 4.dp)
                                            )
                                            NeonSliderCard(
                                                title = "Policy Intuition % (Value ${100 - state.prefs.maiaLookaheadPolicyPct}%)",
                                                rangeLabel = "(55% - 85%)",
                                                icon = Icons.Rounded.Tune,
                                                accent = ComposeColor(0xFF10B981),
                                                value = state.prefs.maiaLookaheadPolicyPct,
                                                minValue = 55,
                                                maxValue = 85,
                                                step = 5,
                                                theme = theme,
                                                onValueChange = { v ->
                                                    onTogglePref { it.copy(maiaLookaheadPolicyPct = v) }
                                                },
                                                onFinished = {}
                                            )
                                            Text(
                                                text = "Higher % = trusts Maia's natural human Policy intuition; lower % = trusts Value win-chance more (auto 50/50 in endgames).",
                                                color = ComposeColor(0xFF94A3B8),
                                                fontSize = 9.5.sp,
                                                modifier = Modifier.padding(horizontal = 4.dp)
                                            )
                                        }
                                    }

                                    NeonToggleCard(
                                        title = "Tactical Blunder Shield",
                                        subtitle = "Flags hanging pieces, Mate-in-1 & big drops with red Don't Play alerts",
                                        icon = Icons.Rounded.Shield,
                                        iconTint = ComposeColor(0xFF10B981),
                                        checked = state.prefs.blunderShieldEnabled,
                                        theme = theme,
                                        guide = SettingGuideInfo(
                                            howItWorks = "২ ধাপে কাজ করে: (১) ০ms-এ পিস ঝুলে থাকা ও Mate-in-1 ধরে, (২) Stockfish MultiPV-2 দিয়ে -1.75+ পন ড্রপ হলে ⛔ Don't Play দেখায়।",
                                            bestSetting = "সবসময় ON রাখুন — ১ নম্বর Safe Human মুভ সবসময় সবুজ রঙে ওপরে হাইলাইট হবে।",
                                            avoidSetting = "OFF রাখলে বড় ব্লান্ডার মুভেও কোনো লাল সতর্কতা আসবে না।",
                                            redNote = "Stockfish OFF থাকলেও ১ম ধাপের (পিস ঝোলা ও Mate-in-1) সতর্কতা এখন কাজ করবে!"
                                        )
                                    ) {
                                        onTogglePref { it.copy(blunderShieldEnabled = !it.blunderShieldEnabled) }
                                    }

                                    NeonToggleCard(
                                        title = "Stockfish Only Mode",
                                        subtitle = "Hide Maia arrows & use Stockfish",
                                        icon = Icons.Rounded.GpsFixed,
                                        iconTint = ComposeColor(0xFFA855F7),
                                        checked = state.pureStockfishMode,
                                        theme = theme,
                                        onToggle = onTogglePureStockfish
                                    )

                                    // 3-Slot Multi-Model Hub (Fast 5M / Balanced 23M / Pro 79M)
                                    MultiModelHubCard(
                                        activeSlot = state.activeSlot,
                                        slotStatuses = state.slotStatuses,
                                        autoSwitchByTc = state.autoSwitchModelByTc,
                                        downloadingSlot = state.downloadingSlot,
                                        downloadProgressPct = state.downloadProgressPct,
                                        downloadProgressLabel = state.downloadProgressLabel,
                                        isSwitchingModel = state.isSwitchingModel,
                                        diagnostics = state.maiaDiagnostics,
                                        isTestingMaia = state.isTestingMaia,
                                        theme = theme,
                                        onToggleAutoSwitch = onToggleAutoSwitchModel,
                                        onActivateSlot = onActivateSlot,
                                        onDownloadSlot = onDownloadSlot,
                                        onCancelDownload = onCancelDownload,
                                        onImportSlot = onImportSlot,
                                        onDeleteSlot = onDeleteSlot,
                                        onRunSelfTest = onRunMaiaSelfTest
                                    )

                                    // v20.2 Optional Root Turbo (Su) Engine Card
                                    NeonGlassCard(theme = theme) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Bolt,
                                                    contentDescription = null,
                                                    tint = ComposeColor(0xFFF59E0B),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    "Root Turbo (Su)",
                                                    color = ComposeColor.White,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            val rootColor = when (state.rootAvailable) {
                                                true -> ComposeColor(0xFF10B981)
                                                false -> ComposeColor(0xFF64748B)
                                                null -> ComposeColor(0xFF38BDF8)
                                            }
                                            val rootText = when (state.rootAvailable) {
                                                true -> "Root Active"
                                                false -> "No Root"
                                                null -> "Checking..."
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = rootColor.copy(alpha = 0.16f),
                                                border = BorderStroke(1.dp, rootColor.copy(alpha = 0.45f))
                                            ) {
                                                Text(
                                                    text = rootText,
                                                    color = rootColor,
                                                    fontSize = 9.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "OS-level speedups for rooted devices (safe no-op without su).",
                                            color = ComposeColor(0xFF94A3B8),
                                            fontSize = 10.sp
                                        )
                                        NeonToggleCard(
                                            title = "Anti-Kill RAM Lock",
                                            subtitle = "Keep 79M ONNX alive in RAM (oom_score_adj -500)",
                                            icon = Icons.Rounded.Shield,
                                            iconTint = ComposeColor(0xFF10B981),
                                            checked = state.rootAntiKillRam,
                                            theme = theme,
                                            onToggle = onToggleRootAntiKillRam
                                        )
                                        NeonToggleCard(
                                            title = "Prime-Core CPU Boost",
                                            subtitle = "Pin ONNX threads to upper performance cores + renice -10",
                                            icon = Icons.Rounded.Memory,
                                            iconTint = ComposeColor(0xFF38BDF8),
                                            checked = state.rootCpuBoost,
                                            theme = theme,
                                            onToggle = onToggleRootCpuBoost
                                        )
                                        NeonToggleCard(
                                            title = "144Hz Refresh Rate Lock",
                                            subtitle = "Lock max FPS while playing (auto-restores on exit)",
                                            icon = Icons.Rounded.Speed,
                                            iconTint = ComposeColor(0xFFF59E0B),
                                            checked = state.rootRefresh144,
                                            theme = theme,
                                            onToggle = onToggleRootRefresh144
                                        )
                                    }

                                }

                                else -> {
                                    // TAB 2: DISPLAY (v20.0 Decluttered: 1-Tap Presets + 7 Smart Grouped Controls)
                                    val isStealthPreset = state.prefs.stealthDotMode
                                    val isMinimalPreset = !state.prefs.stealthDotMode && !state.showTactics && !state.prefs.showThreatArrow && !state.showOnBoardTelemetryHud
                                    val isProPreset = !isStealthPreset && !isMinimalPreset

                                    NeonGlassCard(theme = theme) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = theme.primary, modifier = Modifier.size(15.dp))
                                            Text("Display Preset", color = ComposeColor.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            listOf(
                                                Triple<String, Boolean, () -> Unit>("Minimal", isMinimalPreset, {
                                                    if (!state.arrowsEnabled) onToggleArrows()
                                                    if (!state.showMultiPv) onToggleMultiPv()
                                                    onTogglePref { it.copy(stealthDotMode = false, showMaia1 = true, showMaia2 = true, showThreatArrow = false, showHangingPieces = false, showEvalBar = true, showEvalTags = true) }
                                                    if (state.showTactics) onToggleTactics()
                                                    if (state.showPassedPawns) onTogglePassedPawns()
                                                    if (state.showOnBoardTelemetryHud) onToggleOnBoardTelemetryHud()
                                                }),
                                                Triple<String, Boolean, () -> Unit>("Pro", isProPreset, {
                                                    if (!state.arrowsEnabled) onToggleArrows()
                                                    if (!state.showMultiPv) onToggleMultiPv()
                                                    onTogglePref { it.copy(stealthDotMode = false, showMaia1 = true, showMaia2 = true, showThreatArrow = true, showHangingPieces = true, showEvalBar = true, showEvalTags = true) }
                                                    if (!state.showTactics) onToggleTactics()
                                                    if (!state.showPassedPawns) onTogglePassedPawns()
                                                    if (!state.showMoveBadges) onToggleMoveBadges()
                                                    if (!state.showOnBoardTelemetryHud) onToggleOnBoardTelemetryHud()
                                                }),
                                                Triple<String, Boolean, () -> Unit>("Stealth", isStealthPreset, {
                                                    if (!state.arrowsEnabled) onToggleArrows()
                                                    onTogglePref { it.copy(stealthDotMode = true, showThreatArrow = false, showEvalTags = false) }
                                                    if (state.showTactics) onToggleTactics()
                                                })
                                            ).forEach { (label, active, onPick) ->
                                                val pShape = RoundedCornerShape(10.dp)
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(pShape)
                                                        .background(
                                                            if (active) Brush.horizontalGradient(
                                                                listOf(ComposeColor(0xFF06B6D4), ComposeColor(0xFF00D4FF))
                                                            ) else Brush.horizontalGradient(
                                                                listOf(ComposeColor(0xFF121A32), ComposeColor(0xFF121A32))
                                                            )
                                                        )
                                                        .border(
                                                            if (active) 1.2.dp else 1.dp,
                                                            if (active) ComposeColor(0xFF67E8F9) else ComposeColor.White.copy(alpha = 0.12f),
                                                            pShape
                                                        )
                                                        .clickable { onPick() }
                                                        .padding(vertical = 6.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = label,
                                                        color = if (active) ComposeColor.White else ComposeColor(0xFF94A3B8),
                                                        fontSize = 10.5.sp,
                                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // 0) Direct Arrow Visibility Controls (Full Arrows vs Stealth Dots + Top-3 Candidates)
                                    NeonToggleCard(
                                        title = "Full Board Arrows",
                                        subtitle = if (state.prefs.stealthDotMode) "Currently Stealth Dots • Turn ON for full arrows" else "Full Maia + Stockfish arrows (Off = Stealth Dots)",
                                        icon = Icons.Rounded.Visibility,
                                        iconTint = ComposeColor(0xFF00D4FF),
                                        checked = !state.prefs.stealthDotMode,
                                        theme = theme
                                    ) {
                                        if (!state.arrowsEnabled) onToggleArrows()
                                        onTogglePref { it.copy(stealthDotMode = !it.stealthDotMode, showMaia1 = true, showMaia2 = true) }
                                    }

                                    NeonToggleCard(
                                        title = "Top-3 Candidate Arrows",
                                        subtitle = "Show all 3 Maia candidate arrows (Off = #1 only)",
                                        icon = Icons.Rounded.Star,
                                        iconTint = ComposeColor(0xFF818CF8),
                                        checked = state.showMultiPv,
                                        theme = theme,
                                        onToggle = onToggleMultiPv
                                    )

                                    // 1) Grouped: Board Tactics & Threats (Fork/Pin + Threat Arrow + Hanging Rings + Passed Pawns)
                                    val tacticsGroupOn = state.showTactics || state.prefs.showThreatArrow || state.prefs.showHangingPieces || state.showPassedPawns
                                    NeonToggleCard(
                                        title = "Board Tactics & Threats",
                                        subtitle = "Fork/Pin, threats, hanging pieces & passed pawns",
                                        icon = Icons.Rounded.WarningAmber,
                                        iconTint = ComposeColor(0xFFFBBF24),
                                        checked = tacticsGroupOn,
                                        theme = theme
                                    ) {
                                        val next = !tacticsGroupOn
                                        onTogglePref { it.copy(showThreatArrow = next, showHangingPieces = next) }
                                        if (state.showTactics != next) onToggleTactics()
                                        if (state.showPassedPawns != next) onTogglePassedPawns()
                                    }

                                    // 2) Grouped: Eval Bar & Move Badges (Eval Bar + Arrow Labels + Quality Badges)
                                    val evalBadgesGroupOn = state.prefs.showEvalBar || state.prefs.showEvalTags || state.showMoveBadges
                                    NeonToggleCard(
                                        title = "Eval Bar & Move Badges",
                                        subtitle = "Eval bar, rating labels & Brilliant/Blunder icons",
                                        icon = Icons.Rounded.Equalizer,
                                        iconTint = ComposeColor(0xFF38BDF8),
                                        checked = evalBadgesGroupOn,
                                        theme = theme
                                    ) {
                                        val next = !evalBadgesGroupOn
                                        onTogglePref { it.copy(showEvalBar = next, showEvalTags = next) }
                                        if (state.showMoveBadges != next) onToggleMoveBadges()
                                    }

                                    // 3) Smart On-Board King Safety Badges (directly on King squares)
                                    NeonToggleCard(
                                        title = "King Safety on Board",
                                        subtitle = "Smart Safe / Open / Risk badges on King squares",
                                        icon = Icons.Rounded.VerifiedUser,
                                        iconTint = ComposeColor(0xFF22D3EE),
                                        checked = state.showOnBoardTelemetryHud,
                                        theme = theme,
                                        onToggle = onToggleOnBoardTelemetryHud
                                    )

                                    // 4) Smart Sound & Haptic Alerts
                                    NeonToggleCard(
                                        title = "Sound & Haptic Alerts",
                                        subtitle = "Micro-tones & vibration on Blunder, Danger & Mate",
                                        icon = Icons.Rounded.VolumeUp,
                                        iconTint = ComposeColor(0xFFFBBF24),
                                        checked = state.soundAlertsEnabled,
                                        theme = theme,
                                        onToggle = onToggleSoundAlerts
                                    )

                                    // 5) Built-in Ad Blocker (ON/OFF toggle kept per user preference)
                                    NeonToggleCard(
                                        title = "Built-in Ad Blocker",
                                        subtitle = "Block ads inside Chess Studio",
                                        icon = Icons.Rounded.Shield,
                                        iconTint = ComposeColor(0xFFA855F7),
                                        checked = state.adBlockEnabled,
                                        theme = theme,
                                        onToggle = onToggleAdBlock
                                    )

                                    // 6) Zen Board Mode
                                    NeonToggleCard(
                                        title = "Zen Board Mode",
                                        subtitle = "Clean distraction-free board UI",
                                        icon = Icons.Rounded.Eco,
                                        iconTint = ComposeColor(0xFF4ADE80),
                                        checked = state.zenMode,
                                        theme = theme,
                                        onToggle = onToggleZenMode
                                    )

                                    // 7) Tablet Docked Side-Panel
                                    NeonToggleCard(
                                        title = "Tablet Docked Side-Panel",
                                        subtitle = "Dock Studio flush to right edge on wide screens",
                                        icon = Icons.Rounded.ViewSidebar,
                                        iconTint = ComposeColor(0xFF38BDF8),
                                        checked = state.dockedPanelMode,
                                        theme = theme,
                                        onToggle = onToggleDockedPanel
                                    )

                                    NeonSliderCard(
                                        title = "Arrow Opacity",
                                        rangeLabel = "(30% - 100%)",
                                        icon = Icons.Rounded.Visibility,
                                        accent = theme.primary,
                                        value = (state.prefs.arrowOpacity * 100f).roundToInt(),
                                        valueSuffix = "%",
                                        minValue = 30,
                                        maxValue = 100,
                                        step = 5,
                                        theme = theme,
                                        onValueChange = { pct -> onOpacityChange(pct / 100f) },
                                        onFinished = onOpacityCommit
                                    )

                                    // Theme & Style Swatches (matches mockup)
                                    NeonGlassCard(theme = theme) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(Icons.Rounded.Palette, contentDescription = null, tint = ComposeColor(0xFFF472B6), modifier = Modifier.size(16.dp))
                                            Text("Theme & Style", color = ComposeColor.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 3.dp),
                                            horizontalArrangement = Arrangement.SpaceEvenly,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            StudioNeonTheme.entries.forEach { t ->
                                                val selected = state.neonTheme == t
                                                Box(
                                                    modifier = Modifier
                                                        .size(if (selected) 32.dp else 26.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            Brush.linearGradient(listOf(t.primary, t.secondary))
                                                        )
                                                        .border(
                                                            width = if (selected) 2.2.dp else 1.dp,
                                                            color = if (selected) ComposeColor.White else ComposeColor.White.copy(alpha = 0.25f),
                                                            shape = CircleShape
                                                        )
                                                        .clickable { onSelectNeonTheme(t) }
                                                )
                                            }
                                        }
                                    }

                                    // Custom Arrow Colors Glass Card
                                    NeonGlassCard(theme = theme) {
                                        Text("CUSTOM ARROW COLORS", color = ComposeColor(0xFF7E8CA6), fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                                        ArrowColorPickerRow("Maia #1 (Human)", state.palette.maia1Hex) { hex ->
                                            onUpdatePalette(state.palette.copy(maia1Hex = hex))
                                        }
                                        ArrowColorPickerRow("Maia #2 / Alt #2", state.palette.maia2Hex) { hex ->
                                            onUpdatePalette(state.palette.copy(maia2Hex = hex))
                                        }
                                        ArrowColorPickerRow("Maia #3 / Alt #3", state.palette.maia3Hex) { hex ->
                                            onUpdatePalette(state.palette.copy(maia3Hex = hex))
                                        }
                                        ArrowColorPickerRow("Stockfish Best", state.palette.stockfishHex) { hex ->
                                            onUpdatePalette(state.palette.copy(stockfishHex = hex))
                                        }
                                        ArrowColorPickerRow("Threat Arrow", state.palette.threatHex) { hex ->
                                            onUpdatePalette(state.palette.copy(threatHex = hex))
                                        }
                                    }

                                    FilledTonalButton(
                                        onClick = onCheckAppUpdate,
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = ComposeColor(0xFF161F3A),
                                            contentColor = theme.primary
                                        ),
                                        modifier = Modifier.fillMaxWidth().height(36.dp)
                                    ) {
                                        Text("Check for App Update (GitHub)", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    // Creator Signature Footer (Tap for What's New)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onOpenChangelog() }
                            .padding(top = 4.dp, bottom = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Maia Vision v20.5 • Made by @Dormammuh • What's New",
                            color = ComposeColor(0xFF64748B),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        // In-App Responsive Scrollable Liquid Glass Game Review Modal (v18.2)
        AnimatedVisibility(
            visible = state.isReviewOpen,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(180)),
            modifier = Modifier.fillMaxSize()
        ) {
            GameReviewModal(
                summary = state.reviewSummary,
                openingName = state.openingName,
                theme = state.neonTheme,
                isFlipped = state.isFlipped,
                onCopyPgn = onCopyPgn,
                onJumpToPly = onJumpToPly,
                onClose = onCloseReview
            )
        }

        // In-App "What's New" Changelog Modal (v18.5)
        AnimatedVisibility(
            visible = state.isChangelogOpen,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(180)),
            modifier = Modifier.fillMaxSize()
        ) {
            ChangelogModal(
                theme = state.neonTheme,
                onClose = onCloseChangelog
            )
        }
        }
    }
}

@Composable
private fun ArrowColorPickerRow(
    title: String,
    selectedHex: String,
    onSelect: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(title, color = ComposeColor(0xFFCBD5E1), fontSize = 11.sp, fontWeight = FontWeight.Medium)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PRESET_ARROW_SWATCHES.forEach { hex ->
                val isSelected = selectedHex.equals(hex, ignoreCase = true)
                val swatchColor = ComposeColor(Color.parseColor(hex))
                Box(
                    modifier = Modifier
                        .size(if (isSelected) 26.dp else 22.dp)
                        .clip(CircleShape)
                        .background(swatchColor)
                        .clickable { onSelect(hex) },
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(ComposeColor.White)
                        )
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
        modifier = Modifier.height(31.dp)
    )
}

@Composable
private fun StudioToggleRow(
    title: String,
    checked: Boolean,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { onToggle() }
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            color = if (checked) ComposeColor.White else ComposeColor(0xFF94A3B8),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
        Switch(
            checked = checked,
            onCheckedChange = { onToggle() },
            colors = SwitchDefaults.colors(
                checkedThumbColor = ComposeColor.White,
                checkedTrackColor = ComposeColor(0xFF059669),
                uncheckedThumbColor = ComposeColor(0xFF94A3B8),
                uncheckedTrackColor = ComposeColor(0xFF1E293B),
                uncheckedBorderColor = ComposeColor(0xFF334155)
            )
        )
    }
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
        Text(text = label, color = accent, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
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
            modifier = Modifier.height(27.dp)
        )
    }
}

/**
 * Maia Vision v16.1 Pro Canvas:
 * - PlayStyle-aware rendering: Human (Maia Top-3 Emerald/Teal/Mint + Silent Guard), Balanced, & Engine.
 * - Tactical Fork (⚡) & Pin (📌) micro-badges on live board squares.
 * - Chess.com / Lichess animated Evaluation Bar + Post-Move Classification Badges.
 */
private class WebBoardArrowView(context: Context) : View(context) {
    private var boardRect = Rect()
    private var isFlipped = false
    private var analysis = AnalysisResult()
    private var prefs = OverlayPreferences()
    private var pureStockfishMode: Boolean = false
    private var showMultiPv = true
    private var liveBadge: LiveMoveBadge? = null
    private var hangingPieces: List<HangingPieceInfo> = emptyList()
    private var dangerPieces: List<HangingPieceInfo> = emptyList()
    private var immediateThreat: ImmediateThreat? = null
    private var activeOpeningTrap: OpeningTrapAlert? = null
    private var tacticalMotifs: List<TacticalMotif> = emptyList()
    private var sideIsWhite: Boolean = true
    private var palette: ArrowColorPalette = ArrowColorPalette()
    private var boardAlertText: String? = null
    private var boardAlertKind: Int = 0

    var onArrowTap: ((Move) -> Unit)? = null
    private data class RenderedArrow(val move: Move, val path: Path)
    private val renderedArrows = ArrayList<RenderedArrow>()
    private val savedArrowPaths = ArrayList<Path>()
    private val hitTestPath = Path()
    private val hitRegion = Region()
    private val hitClipRegion = Region()
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private var activeArrowMove: Move? = null
    private var arrowDownX = 0f
    private var arrowDownY = 0f

    private var animatedEvalRatio: Float = 0.5f
    private var evalAnimator: ValueAnimator? = null
    private var lastKnownEvalCp: Int? = null
    private var lastKnownEvalMate: Int? = null
    private var passedPawns: List<PassedPawnInfo> = emptyList()
    private var wdlProbs: WdlProbs = WdlProbs()
    private var boardInsights: BoardInsights = BoardInsights()
    private var hasHumanEngineSplit: Boolean = false
    private var showOnBoardTelemetryHud: Boolean = true
    private var whiteKingSquare: Square? = null
    private var blackKingSquare: Square? = null
    private val dashedArrowStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val kingBadgeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val kingBadgeBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.8f
    }
    private val kingBadgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        typeface = Typeface.create("sans-serif", Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }
    private val hudCardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.argb(226, 11, 17, 32)
    }
    private val hudCardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
    }
    private val hudBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val hudTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
    }
    private val passedPawnFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val passedPawnBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val passedPawnChevronPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif", Typeface.BOLD)
    }
    private var dangerPulsePhase: Float = 1.0f
    private var dangerPulseAnimator: ValueAnimator? = null
    private var sfHeadPulsePhase: Float = 0f
    private var sfHeadPulseAnimator: ValueAnimator? = null
    private var badgePopScale: Float = 1.0f
    private var badgePopAnimator: ValueAnimator? = null
    private var badgeRippleProgress: Float = 1.0f
    private var badgeRippleAnimator: ValueAnimator? = null
    private val badgeDrawables = EnumMap<MoveBadgeTier, Drawable>(MoveBadgeTier::class.java).apply {
        MoveBadgeTier.entries.forEach { tier ->
            ContextCompat.getDrawable(context, tier.drawableRes)?.let { put(tier, it) }
        }
    }
    private val badgeShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val badgeRimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.argb(225, 255, 255, 255)
    }
    private val badgeRipplePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val unifiedArrowFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val unifiedArrowShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val unifiedArrowGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.MITER
    }
    private val unifiedArrowRimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.MITER
    }

    private val arrowPath = Path()
    private val headPath = Path()
    private val evalRect = RectF()
    private val squareRect = RectF()
    private val placedTagRects = ArrayList<RectF>(8)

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
    private val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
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
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
    }
    private val moveBadgeFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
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
    private val dangerFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.argb(65, 220, 38, 38)
    }
    private val dangerBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 6f
        strokeCap = Paint.Cap.ROUND
        color = Color.parseColor("#EF4444")
    }
    private val pinLaserPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        pathEffect = DashPathEffect(floatArrayOf(10f, 8f), 0f)
    }
    private val threatGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val threatDashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        pathEffect = DashPathEffect(floatArrayOf(18f, 12f), 0f)
    }
    private val threatCrosshairPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val alertBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val alertBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.5f
    }
    private val alertTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif", Typeface.BOLD)
    }
    private val alertShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.argb(115, 0, 0, 0)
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

    fun resetEvalBar() {
        evalAnimator?.cancel()
        lastKnownEvalCp = null
        lastKnownEvalMate = null
        animatedEvalRatio = 0.5f
        invalidate()
    }

    fun viewSquareCenter(sq: Square, flipped: Boolean): Pair<Float, Float>? {
        if (boardRect.width() < 80 || boardRect.height() < 80) return null
        val (row, col) = ChessBoard.squareToVisualRowCol(sq, flipped)
        return (boardRect.left + (col + 0.5f) * (boardRect.width() / 8f)) to
            (boardRect.top + (row + 0.5f) * (boardRect.height() / 8f))
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (onArrowTap == null || boardRect.width() < 80 || boardRect.height() < 80) return false
        return when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                val hit = findArrowAt(event.x, event.y)
                if (hit != null) {
                    activeArrowMove = hit
                    arrowDownX = event.x
                    arrowDownY = event.y
                    parent?.requestDisallowInterceptTouchEvent(true)
                    true
                } else {
                    false
                }
            }
            MotionEvent.ACTION_MOVE -> activeArrowMove != null
            MotionEvent.ACTION_UP -> {
                val downMove = activeArrowMove
                val movedDistance = hypot(
                    (event.x - arrowDownX).toDouble(),
                    (event.y - arrowDownY).toDouble()
                )
                val isTap = downMove != null && movedDistance <= touchSlop &&
                    findArrowAt(event.x, event.y) == downMove
                activeArrowMove = null
                parent?.requestDisallowInterceptTouchEvent(false)
                if (isTap) onArrowTap?.invoke(downMove!!)
                downMove != null
            }
            MotionEvent.ACTION_CANCEL -> {
                val wasTracking = activeArrowMove != null
                activeArrowMove = null
                parent?.requestDisallowInterceptTouchEvent(false)
                wasTracking
            }
            else -> activeArrowMove != null
        }
    }

    private fun findArrowAt(x: Float, y: Float): Move? {
        if (!boardRect.contains(x.toInt(), y.toInt())) return null
        hitClipRegion.set(
            boardRect.left - 24, boardRect.top - 24,
            boardRect.right + 24, boardRect.bottom + 24
        )
        val pad = (resources.displayMetrics.density * 6f).coerceIn(5f, 12f)
        val probes = arrayOf(
            0f to 0f, pad to 0f, -pad to 0f, 0f to pad, 0f to -pad,
            pad to pad, -pad to pad, pad to -pad, -pad to -pad
        )
        for (i in renderedArrows.indices.reversed()) {
            val candidate = renderedArrows[i]
            for ((dx, dy) in probes) {
                hitTestPath.set(candidate.path)
                hitTestPath.offset(dx, dy)
                hitRegion.setPath(hitTestPath, hitClipRegion)
                if (hitRegion.contains(x.toInt(), y.toInt())) return candidate.move
            }
        }
        return null
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        evalAnimator?.cancel()
        dangerPulseAnimator?.cancel()
        dangerPulseAnimator = null
        sfHeadPulseAnimator?.cancel()
        sfHeadPulseAnimator = null
        badgePopAnimator?.cancel()
        badgePopAnimator = null
        badgeRippleAnimator?.cancel()
        badgeRippleAnimator = null
    }

    fun updateVisualState(
        res: AnalysisResult,
        p: OverlayPreferences,
        pureStockfishMode: Boolean,
        multiPv: Boolean,
        moveBadge: LiveMoveBadge?,
        hanging: List<HangingPieceInfo>,
        danger: List<HangingPieceInfo>,
        motifs: List<TacticalMotif>,
        sideIsWhite: Boolean,
        palette: ArrowColorPalette,
        alertText: String?,
        alertKind: Int,
        immediateThreat: ImmediateThreat? = null,
        openingTrap: OpeningTrapAlert? = null,
        passedPawns: List<PassedPawnInfo> = emptyList(),
        wdlProbs: WdlProbs = WdlProbs(),
        boardInsights: BoardInsights = BoardInsights(),
        hasHumanEngineSplit: Boolean = false,
        showOnBoardTelemetryHud: Boolean = true,
        whiteKingSq: Square? = null,
        blackKingSq: Square? = null
    ) {
        this.palette = palette
        analysis = res
        prefs = p
        this.pureStockfishMode = pureStockfishMode
        showMultiPv = multiPv
        val isNewBadge = moveBadge != null &&
            (liveBadge?.targetSquare != moveBadge.targetSquare || liveBadge?.tier != moveBadge.tier)
        liveBadge = moveBadge
        if (isNewBadge && moveBadge != null) {
            badgePopAnimator?.cancel()
            badgePopScale = 0.25f
            badgePopAnimator = ValueAnimator.ofFloat(0.25f, 1.0f).apply {
                duration = 280L
                interpolator = OvershootInterpolator(2.1f)
                addUpdateListener {
                    badgePopScale = it.animatedValue as Float
                    invalidate()
                }
                start()
            }
            val dramatic = moveBadge.tier == MoveBadgeTier.BRILLIANT ||
                moveBadge.tier == MoveBadgeTier.GREAT ||
                moveBadge.tier == MoveBadgeTier.MISS ||
                moveBadge.tier == MoveBadgeTier.BLUNDER
            badgeRippleAnimator?.cancel()
            if (dramatic) {
                badgeRippleProgress = 0f
                badgeRippleAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
                    duration = 460L
                    interpolator = DecelerateInterpolator()
                    addUpdateListener {
                        badgeRippleProgress = it.animatedValue as Float
                        invalidate()
                    }
                    start()
                }
            } else {
                badgeRippleProgress = 1f
            }
        }
        hangingPieces = hanging
        dangerPieces = danger
        this.immediateThreat = immediateThreat
        this.activeOpeningTrap = openingTrap
        tacticalMotifs = motifs
        this.sideIsWhite = sideIsWhite
        boardAlertText = alertText
        boardAlertKind = alertKind
        this.passedPawns = passedPawns
        this.wdlProbs = wdlProbs
        this.boardInsights = boardInsights
        this.hasHumanEngineSplit = hasHumanEngineSplit
        this.showOnBoardTelemetryHud = showOnBoardTelemetryHud
        this.whiteKingSquare = whiteKingSq
        this.blackKingSquare = blackKingSq

        if (p.showHangingPieces && danger.isNotEmpty()) {
            if (dangerPulseAnimator == null || dangerPulseAnimator?.isRunning != true) {
                dangerPulseAnimator?.cancel()
                dangerPulseAnimator = ValueAnimator.ofFloat(0.38f, 1.0f).apply {
                    duration = 680L
                    repeatMode = ValueAnimator.REVERSE
                    repeatCount = ValueAnimator.INFINITE
                    addUpdateListener {
                        dangerPulsePhase = it.animatedValue as Float
                        invalidate()
                    }
                    start()
                }
            }
        } else {
            dangerPulseAnimator?.cancel()
            dangerPulseAnimator = null
            dangerPulsePhase = 1.0f
        }

        // v20.0: Smooth Stockfish Arrowhead Pulse Animation (runs only while Stockfish arrow is visible)
        val hasAnimatedSfArrow = p.showStockfish && res.stockfish != null && !p.stealthDotMode
        if (hasAnimatedSfArrow) {
            if (sfHeadPulseAnimator == null || sfHeadPulseAnimator?.isRunning != true) {
                sfHeadPulseAnimator?.cancel()
                sfHeadPulseAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
                    duration = 1150L
                    repeatMode = ValueAnimator.RESTART
                    repeatCount = ValueAnimator.INFINITE
                    interpolator = android.view.animation.LinearInterpolator()
                    addUpdateListener {
                        sfHeadPulsePhase = it.animatedValue as Float
                        invalidate()
                    }
                    start()
                }
            }
        } else {
            sfHeadPulseAnimator?.cancel()
            sfHeadPulseAnimator = null
            sfHeadPulsePhase = 0f
        }

        if (res.evalWhiteCp != null || res.evalWhiteMate != null) {
            lastKnownEvalCp = res.evalWhiteCp
            lastKnownEvalMate = res.evalWhiteMate
            val targetRatio = computeWhiteEvalRatio(lastKnownEvalCp, lastKnownEvalMate)
            if (abs(targetRatio - animatedEvalRatio) > 0.004f) {
                evalAnimator?.cancel()
                evalAnimator = ValueAnimator.ofFloat(animatedEvalRatio, targetRatio).apply {
                    duration = 280L
                    interpolator = DecelerateInterpolator()
                    addUpdateListener {
                        animatedEvalRatio = it.animatedValue as Float
                        invalidate()
                    }
                    start()
                }
            }
        }
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        renderedArrows.clear()
        if (boardRect.width() < 80 || boardRect.height() < 80) return
        placedTagRects.clear()

        val sqW = boardRect.width() / 8f
        val sqH = boardRect.height() / 8f
        val sqSize = minOf(sqW, sqH)

        // v20.3: Double-Width Eval Bar is now rendered via Jetpack Compose (ComposeGlassEvalBar) in WebStudioHudOverlay
        // v20.3: Bottom Telemetry Bar removed; Smart King Safety Badges render directly on King squares
        if (passedPawns.isNotEmpty()) drawPassedPawnHighlights(canvas, sqW, sqH)
        // v20.5: Reserve the live move-classification badge corner BEFORE placing King Safety or arrow pills!
        liveBadge?.let { badge ->
            val (bRow, bCol) = ChessBoard.squareToVisualRowCol(badge.targetSquare, isFlipped)
            val bSqLeft = boardRect.left + bCol * sqW
            val bSqTop = boardRect.top + bRow * sqH
            val bSize = (sqSize * 0.48f).coerceIn(30f, 56f)
            val bHalf = bSize / 2f
            val bCx = (bSqLeft + sqW - bHalf * 0.58f).coerceAtMost(width - bHalf - 4f)
            val bCy = (bSqTop + bHalf * 0.58f).coerceAtLeast(bHalf + 4f)
            placedTagRects.add(RectF(bCx - bHalf - 3f, bCy - bHalf - 3f, bCx + bHalf + 3f, bCy + bHalf + 3f))
        }
        if (showOnBoardTelemetryHud) drawSmartKingSafetyBadges(canvas, sqW, sqH)
        if (prefs.showHangingPieces && hangingPieces.isNotEmpty()) drawHangingHighlights(canvas, sqW, sqH)
        if (prefs.showHangingPieces && dangerPieces.isNotEmpty()) drawDangerSquarePulses(canvas, sqW, sqH)
        if (prefs.showThreatArrow && immediateThreat != null && !prefs.stealthDotMode) {
            drawThreatArrow(canvas, immediateThreat!!, sqSize)
        }
        if (activeOpeningTrap != null && !prefs.stealthDotMode) {
            drawOpeningTrapGuide(canvas, activeOpeningTrap!!, sqSize)
        }

        if (!pureStockfishMode && analysis.maiaTopMoves.isNotEmpty()) {
            // Maia-First Humanized Mode: distinct user-customizable colors for M1 / M2 / M3 + SF Star
            val top = if (showMultiPv) analysis.maiaTopMoves.take(3) else analysis.maiaTopMoves.take(1)
            val humanPalette = intArrayOf(
                Color.parseColor(palette.maia1Hex),
                Color.parseColor(palette.maia2Hex),
                Color.parseColor(palette.maia3Hex)
            )
            val sfBest = analysis.stockfish?.move
            fun isRecUnsafe(r: EngineMoveRecommendation): Boolean =
                analysis.blunderMoves[r.move] != null || (analysis.blunderShieldTriggered && analysis.shieldedMaiaMove == r.move)
            val hasAnyBlunder = top.any { isRecUnsafe(it) }
            val bestSafeMove = top.firstOrNull { !isRecUnsafe(it) }?.move
            // v20.3: Draw Blunder arrows FIRST (dimmed + dashed), then Safe Human moves ON TOP so the safe move pops!
            val drawOrder = top.indices.sortedWith(
                compareBy<Int> { if (isRecUnsafe(top[it])) 0 else 1 }
                    .thenByDescending { it }
            )
            for (rank in drawOrder) {
                val rec = top[rank]
                val (tx, ty) = squareCenter(rec.move.to)
                if (prefs.stealthDotMode) {
                    drawStealthDots(canvas, tx, ty, sqSize, listOf(rec))
                    continue
                }
                val isUnsafeMaia = isRecUnsafe(rec)
                val isPromotedSafe = !isUnsafeMaia && rec.move == bestSafeMove
                val alphaScale = when {
                    isUnsafeMaia -> 0.78f
                    isPromotedSafe -> 1.0f
                    rank == 1 -> 0.94f
                    else -> 0.88f
                }
                val widthScale = when {
                    isUnsafeMaia -> 0.68f
                    isPromotedSafe && hasAnyBlunder -> 1.08f
                    rank == 0 -> 1.0f
                    else -> 0.84f
                }
                val arrowCol = when {
                    isUnsafeMaia -> Color.parseColor("#EF4444")
                    isPromotedSafe && hasAnyBlunder -> Color.parseColor("#10B981")
                    else -> humanPalette[rank.coerceAtMost(2)]
                }
                if (isPromotedSafe) {
                    drawSafeMoveGlowingSquares(canvas, rec.move, sqW, sqH, Color.parseColor("#10B981"), strong = true)
                }
                drawCustomArrow(canvas, rec.move, arrowCol, 0f, sqSize, alphaScale, widthScale, dashed = isUnsafeMaia)
                if (prefs.showStockfish && sfBest != null && rec.move == sfBest && !isUnsafeMaia) {
                    drawStockfishHeadAnimation(canvas, rec.move, Color.parseColor(palette.stockfishHex), sqSize, widthScale)
                }
                if (prefs.showEvalTags) {
                    val isSfAgree = sfBest != null && rec.move == sfBest
                    val ratingTag = when {
                        rank == 0 -> "${rec.elo ?: prefs.maiaElo1}"
                        rank == 1 && rec.elo != null -> "${rec.elo}"
                        else -> "Alt"
                    }
                    val tagBody = when {
                        isUnsafeMaia -> "⛔ Don't Play"
                        isPromotedSafe && hasAnyBlunder && isSfAgree -> "✓ Safe ★ $ratingTag"
                        isPromotedSafe && hasAnyBlunder -> "✓ Safe · ${rec.tagText}"
                        isSfAgree -> "★ $ratingTag"
                        else -> "$ratingTag · ${rec.tagText}"
                    }
                    val pillColor = if (isUnsafeMaia) Color.parseColor("#EF4444") else arrowCol
                    drawSingleTagPill(canvas, tx, ty, sqSize, tagBody, pillColor, isSfAgree || (isPromotedSafe && hasAnyBlunder), isUnsafeMaia)
                }
            }
            // Also draw Stockfish Best Move arrow alongside Maia whenever Stockfish line is enabled and differs
            val sfRec = analysis.stockfish
            if (prefs.showStockfish && sfRec != null && top.none { it.move == sfRec.move }) {
                val (stx, sty) = squareCenter(sfRec.move.to)
                if (prefs.stealthDotMode) {
                    drawStealthDots(canvas, stx, sty, sqSize, listOf(sfRec))
                } else {
                    val sfCol = Color.parseColor(palette.stockfishHex)
                    drawCustomArrow(canvas, sfRec.move, sfCol, 0f, sqSize, 0.94f, 0.90f)
                    drawStockfishHeadAnimation(canvas, sfRec.move, sfCol, sqSize, 0.90f)
                    if (prefs.showEvalTags) {
                        drawSingleTagPill(canvas, stx, sty, sqSize, "★ SF ${sfRec.tagText}", sfCol, true, false)
                    }
                }
            }
        } else {
            // Balanced / Engine / Human-fallback Mode: ALWAYS draw Top-3 MultiPV moves when Top-3 is ON
            if (showMultiPv && prefs.showStockfish && !prefs.stealthDotMode) {
                val bestCp = analysis.evalWhiteCp
                analysis.altStockfishMoves.take(2).forEachIndexed { idx, altRec ->
                    val tier = classifyPreMoveAlt(bestCp, altRec.centipawns)
                    drawAlternativeArrow(canvas, altRec, sqSize, idx + 2, tier)
                }
            }

            val recs = analysis.activeRecommendations(
                showMaia1 = prefs.showMaia1,
                showMaia2 = prefs.showMaia2 && !pureStockfishMode,
                showStockfish = prefs.showStockfish
            ).asReversed()

            val grouped = recs.groupBy { "${it.move.from.index}_${it.move.to.index}" }
            for ((_, group) in grouped) {
                val (tx, ty) = squareCenter(group.first().move.to)
                if (prefs.stealthDotMode) {
                    drawStealthDots(canvas, tx, ty, sqSize, group)
                    continue
                }
                val count = group.size
                group.forEachIndexed { idx, rec ->
                    val offset = if (count > 1) (idx - (count - 1) / 2f) * (sqSize * 0.135f) else 0f
                    drawCustomArrow(canvas, rec.move, colorForEngine(rec.source), offset, sqSize, 1.0f, 1.0f)
                }
                if (prefs.showEvalTags) drawPreMoveGroupBadge(canvas, tx, ty, sqSize, group)
            }
        }

        // Tactical Fork / Pin micro-badges
        for (motif in tacticalMotifs) {
            drawTacticalMotifBadge(canvas, motif, sqW, sqH)
        }

        // Post-Move Colorful Classification Badge
        liveBadge?.let { badge ->
            drawMoveClassificationBadge(canvas, badge, sqW, sqH)
        }

        // On-Board Floating Alert Pill (Human Trap / Opponent Blunder / Forced Mate)
        val alertMsg = boardAlertText
        if (alertMsg != null && boardAlertKind > 0) {
            drawBoardAlertPill(canvas, alertMsg, boardAlertKind, sqSize)
        }
    }

    private fun drawTacticalMotifBadge(canvas: Canvas, motif: TacticalMotif, sqW: Float, sqH: Float) {
        if (motif.type == TacticalMotifType.PIN && motif.pinnerSquare != null && motif.anchorSquare != null) {
            val (px, py) = squareCenter(motif.pinnerSquare)
            val (ax, ay) = squareCenter(motif.anchorSquare)
            pinLaserPaint.color = Color.argb(175, 245, 158, 11)
            pinLaserPaint.strokeWidth = (minOf(sqW, sqH) * 0.055f).coerceIn(3f, 6f)
            canvas.drawLine(px, py, ax, ay, pinLaserPaint)
        }
        val (row, col) = ChessBoard.squareToVisualRowCol(motif.square, isFlipped)
        val sqLeft = boardRect.left + col * sqW
        val sqTop = boardRect.top + row * sqH
        val r = (minOf(sqW, sqH) * 0.17f).coerceIn(9f, 17f)
        val cx = sqLeft + r * 0.85f
        val cy = sqTop + r * 0.85f
        moveBadgeFillPaint.color = Color.parseColor("#F59E0B")
        canvas.drawCircle(cx, cy, r, moveBadgeFillPaint)
        canvas.drawCircle(cx, cy, r, moveBadgeRingPaint)
        moveBadgeSymbolPaint.textSize = r * 1.15f
        canvas.drawText(motif.type.symbol, cx, cy + moveBadgeSymbolPaint.textSize * 0.36f, moveBadgeSymbolPaint)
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

    private fun drawMoveClassificationBadge(canvas: Canvas, badge: LiveMoveBadge, sqW: Float, sqH: Float) {
        val (row, col) = ChessBoard.squareToVisualRowCol(badge.targetSquare, isFlipped)
        val sqLeft = boardRect.left + col * sqW
        val sqTop = boardRect.top + row * sqH

        // Larger, ultra-clear badge sizing on the chessboard (~48% of square size)
        val baseSize = (minOf(sqW, sqH) * 0.48f).coerceIn(30f, 56f)
        val halfBase = baseSize / 2f
        val cx = (sqLeft + sqW - halfBase * 0.58f).coerceAtMost(width - halfBase - 4f)
        val cy = (sqTop + halfBase * 0.58f).coerceAtLeast(halfBase + 4f)
        val tierColor = Color.parseColor(badge.tier.colorHex)

        // 1. Expanding shockwave glow ring for Brilliant / Great / Miss / Blunder
        if (badgeRippleProgress < 0.99f) {
            val rippleRadius = halfBase * (0.95f + badgeRippleProgress * 1.15f)
            val rippleAlpha = ((1f - badgeRippleProgress) * 210f).toInt().coerceIn(0, 210)
            badgeRipplePaint.color = Color.argb(rippleAlpha, Color.red(tierColor), Color.green(tierColor), Color.blue(tierColor))
            badgeRipplePaint.strokeWidth = (baseSize * 0.11f * (1f - badgeRippleProgress * 0.5f)).coerceAtLeast(2f)
            canvas.drawCircle(cx, cy, rippleRadius, badgeRipplePaint)
        }

        // 2. Spring Pop-In Scale transform
        val size = baseSize * badgePopScale.coerceAtLeast(0.1f)
        val half = size / 2f
        val cornerR = size * 0.20f

        // 3. Multi-layer soft ambient + drop shadow behind the squircle
        badgeShadowPaint.color = Color.argb(55, 0, 0, 0)
        squareRect.set(cx - half - 3f, cy - half + 2f, cx + half + 3f, cy + half + 8f)
        canvas.drawRoundRect(squareRect, cornerR + 3f, cornerR + 3f, badgeShadowPaint)

        badgeShadowPaint.color = Color.argb(125, 0, 0, 0)
        squareRect.set(cx - half - 1f, cy - half + 2.5f, cx + half + 1f, cy + half + 5f)
        canvas.drawRoundRect(squareRect, cornerR + 1f, cornerR + 1f, badgeShadowPaint)

        // 4. Crisp custom VectorDrawable icon
        val drawable = badgeDrawables[badge.tier]
        if (drawable != null) {
            drawable.setBounds(
                (cx - half).toInt(),
                (cy - half).toInt(),
                (cx + half).toInt(),
                (cy + half).toInt()
            )
            drawable.draw(canvas)
        } else {
            moveBadgeFillPaint.color = tierColor
            squareRect.set(cx - half, cy - half, cx + half, cy + half)
            canvas.drawRoundRect(squareRect, cornerR, cornerR, moveBadgeFillPaint)
        }

        // 5. Subtle luminous outer glass rim so it pops cleanly on both light & dark squares
        badgeRimPaint.strokeWidth = (baseSize * 0.045f).coerceIn(1.5f, 2.8f)
        squareRect.set(cx - half, cy - half, cx + half, cy + half)
        canvas.drawRoundRect(squareRect, cornerR, cornerR, badgeRimPaint)
    }

    private fun drawChessComLichessEvalBar(canvas: Canvas, sqSize: Float) {
        // v18.5: Wider Chess.com-style Eval Bar (28-44px), zero 50/50 flicker, 100% solid fill on forced mate
        val barW = (sqSize * 0.38f).coerceIn(28f, 44f)
        val gap = 6f
        val barLeft = if (boardRect.left - barW - gap >= 4f) {
            boardRect.left - barW - gap
        } else {
            (boardRect.right + gap).coerceAtMost(width - barW - 4f)
        }
        val barTop = boardRect.top.toFloat()
        val barBottom = boardRect.bottom.toFloat()
        val barH = barBottom - barTop
        val corner = 7f

        evalRect.set(barLeft, barTop, barLeft + barW, barBottom)
        canvas.drawRoundRect(evalRect, corner, corner, evalBlackPaint)

        val mateVal = lastKnownEvalMate
        val whiteH = if (mateVal != null) {
            if (mateVal > 0) barH else 0f
        } else {
            (barH * animatedEvalRatio).coerceIn(barW * 0.52f, barH - barW * 0.52f)
        }
        canvas.save()
        val clipPath = Path().apply { addRoundRect(evalRect, corner, corner, Path.Direction.CW) }
        canvas.clipPath(clipPath)
        if (whiteH > 0.5f) {
            if (!isFlipped) {
                canvas.drawRect(barLeft, barBottom - whiteH, barLeft + barW, barBottom, evalWhitePaint)
            } else {
                canvas.drawRect(barLeft, barTop, barLeft + barW, barTop + whiteH, evalWhitePaint)
            }
        }
        val midY = barTop + barH * 0.5f
        canvas.drawLine(barLeft + 2f, midY, barLeft + barW - 2f, midY, evalTickPaint)
        canvas.restore()

        canvas.drawRoundRect(evalRect, corner, corner, evalBorderPaint)

        val scoreLabel = formatBarEvalLabel()
        evalTextPaint.textSize = (barW * 0.36f).coerceIn(10f, 14.5f)
        val whiteBetter = if (mateVal != null) mateVal > 0 else animatedEvalRatio >= 0.5f
        val textOnBottom = (whiteBetter && !isFlipped) || (!whiteBetter && isFlipped)
        evalTextPaint.color = if (whiteBetter) Color.parseColor("#262421") else Color.parseColor("#F8FAFC")
        val textY = if (textOnBottom) barBottom - 9f else barTop + evalTextPaint.textSize + 7f
        canvas.drawText(scoreLabel, barLeft + barW / 2f, textY, evalTextPaint)
    }

    private fun formatBarEvalLabel(): String {
        val mate = lastKnownEvalMate
        if (mate != null) return "M${abs(mate)}"
        val cp = lastKnownEvalCp ?: return "0.0"
        val p = abs(cp) / 100.0
        return if (p >= 10.0) String.format("%.0f", p) else String.format("%.1f", p)
    }

    /**
     * v19.1: Unified, density-scaled (dp) Bottom Telemetry Bar right below the chessboard.
     * Combines Live WDL % Bar (left 44%) + White Material & King Safety (center 28%) +
     * Black Material & King Safety (right 28%) into one crisp, super-readable glass strip.
     */
    private fun drawOnBoardTelemetryHud(canvas: Canvas, sqSize: Float) {
        val bLeft = boardRect.left.toFloat()
        val bRight = boardRect.right.toFloat()
        val bBottom = boardRect.bottom.toFloat()
        val bW = bRight - bLeft
        if (bW < 180f) return

        val dp = resources.displayMetrics.density.coerceAtLeast(1f)
        val barH = (48f * dp).coerceIn(72f, 128f)
        val gap = 8f * dp
        val margin = 6f * dp
        val barTop = if (height - bBottom >= barH + gap + margin) {
            bBottom + gap
        } else {
            (height - barH - margin).coerceAtLeast(bBottom - barH - 4f * dp)
        }
        val barRect = RectF(bLeft, barTop, bRight, barTop + barH)
        val radius = 14f * dp

        // Unified obsidian glass backdrop + Cyan-to-Purple neon border
        hudCardBgPaint.color = Color.argb(238, 9, 15, 34)
        canvas.drawRoundRect(barRect, radius, radius, hudCardBgPaint)

        hudCardBorderPaint.strokeWidth = 1.4f * dp
        hudCardBorderPaint.shader = if (hasHumanEngineSplit) {
            null
        } else {
            LinearGradient(
                barRect.left, barRect.top, barRect.right, barRect.bottom,
                intArrayOf(
                    Color.parseColor("#00D4FF"),
                    Color.parseColor("#3B82F6"),
                    Color.parseColor("#8B5CF6"),
                    Color.parseColor("#D946EF")
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        hudCardBorderPaint.color = if (hasHumanEngineSplit) Color.parseColor("#F59E0B") else Color.WHITE
        canvas.drawRoundRect(barRect, radius, radius, hudCardBorderPaint)
        hudCardBorderPaint.shader = null

        val padX = 12f * dp
        val sec1Right = bLeft + bW * 0.44f
        val sec2Right = bLeft + bW * 0.72f

        // Vertical glass dividers between the 3 sections
        hudBarPaint.color = Color.argb(48, 255, 255, 255)
        val divW = 1.2f * dp
        val divPadY = 9f * dp
        canvas.drawRect(sec1Right - divW * 0.5f, barTop + divPadY, sec1Right + divW * 0.5f, barTop + barH - divPadY, hudBarPaint)
        canvas.drawRect(sec2Right - divW * 0.5f, barTop + divPadY, sec2Right + divW * 0.5f, barTop + barH - divPadY, hudBarPaint)

        // SECTION 1 (Left 44%): Large Live WDL % Bar
        val wdlLeft = bLeft + padX
        val wdlRight = sec1Right - padX
        hudTextPaint.textSize = (12.5f * dp).coerceIn(18f, 34f)
        val wdlLabelY = barTop + barH * 0.43f

        hudTextPaint.textAlign = Paint.Align.LEFT
        hudTextPaint.color = Color.parseColor("#F8FAFC")
        canvas.drawText("W ${wdlProbs.whitePct}%", wdlLeft, wdlLabelY, hudTextPaint)

        hudTextPaint.textAlign = Paint.Align.CENTER
        hudTextPaint.color = if (hasHumanEngineSplit) Color.parseColor("#FBBF24") else Color.parseColor("#94A3B8")
        val centerTxt = if (hasHumanEngineSplit) "⚡Split • D ${wdlProbs.drawPct}%" else "D ${wdlProbs.drawPct}%"
        canvas.drawText(centerTxt, (wdlLeft + wdlRight) * 0.5f, wdlLabelY, hudTextPaint)

        hudTextPaint.textAlign = Paint.Align.RIGHT
        hudTextPaint.color = Color.parseColor("#7DD3FC")
        canvas.drawText("B ${wdlProbs.blackPct}%", wdlRight, wdlLabelY, hudTextPaint)

        val segW = (wdlRight - wdlLeft).coerceAtLeast(48f * dp)
        val segH = 8.5f * dp
        val segTop = barTop + barH * 0.60f
        val segBot = (segTop + segH).coerceAtMost(barTop + barH - 6f * dp)
        val total = (wdlProbs.whitePct + wdlProbs.drawPct + wdlProbs.blackPct).coerceAtLeast(1).toFloat()
        val wEnd = wdlLeft + segW * (wdlProbs.whitePct / total)
        val dEnd = wEnd + segW * (wdlProbs.drawPct / total)

        val segClip = Path().apply {
            addRoundRect(RectF(wdlLeft, segTop, wdlRight, segBot), segH * 0.5f, segH * 0.5f, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(segClip)
        hudBarPaint.color = Color.parseColor("#F1F5F9")
        canvas.drawRect(wdlLeft, segTop, wEnd, segBot, hudBarPaint)
        hudBarPaint.color = Color.parseColor("#64748B")
        canvas.drawRect(wEnd, segTop, dEnd, segBot, hudBarPaint)
        hudBarPaint.color = Color.parseColor("#1E3A5F")
        canvas.drawRect(dEnd, segTop, wdlRight, segBot, hudBarPaint)
        canvas.restore()

        // SECTION 2 (Center 28%): ♔ White Material & King Safety
        drawUnifiedSideSection(
            canvas = canvas,
            isWhiteSide = true,
            secLeft = sec1Right + 8f * dp,
            secRight = sec2Right - 8f * dp,
            barTop = barTop,
            barH = barH,
            dp = dp
        )

        // SECTION 3 (Right 28%): ♚ Black Material & King Safety
        drawUnifiedSideSection(
            canvas = canvas,
            isWhiteSide = false,
            secLeft = sec2Right + 8f * dp,
            secRight = bRight - padX,
            barTop = barTop,
            barH = barH,
            dp = dp
        )
    }

    private fun drawUnifiedSideSection(
        canvas: Canvas,
        isWhiteSide: Boolean,
        secLeft: Float,
        secRight: Float,
        barTop: Float,
        barH: Float,
        dp: Float
    ) {
        val mat = boardInsights.material
        val safety = if (isWhiteSide) boardInsights.whiteKingSafety else boardInsights.blackKingSafety
        val captured = if (isWhiteSide) mat.whiteCaptured else mat.blackCaptured
        val adv = if (isWhiteSide) mat.whiteAdvPawns else -mat.whiteAdvPawns
        val kingIcon = if (isWhiteSide) "♔" else "♚"
        val capGlyphs = captured.take(5).joinToString("") { BoardInsightsAnalyzer.pieceGlyph(it, isWhite = !isWhiteSide) }
        val advStr = if (adv > 0) " +$adv" else ""

        // Right-anchored colored King Safety pill
        val safetyText = "${safety.emoji} ${safety.label}"
        hudTextPaint.textSize = (11.5f * dp).coerceIn(16f, 30f)
        val pillTextW = hudTextPaint.measureText(safetyText)
        val pillPadH = 8f * dp
        val pillW = pillTextW + pillPadH * 2f
        val pillH = (26f * dp).coerceAtMost(barH - 12f * dp)
        val pillTop = barTop + (barH - pillH) * 0.5f
        val pillRect = RectF(secRight - pillW, pillTop, secRight, pillTop + pillH)

        val safetyCol = Color.parseColor(safety.colorHex)
        hudBarPaint.color = Color.argb(46, Color.red(safetyCol), Color.green(safetyCol), Color.blue(safetyCol))
        canvas.drawRoundRect(pillRect, pillH * 0.5f, pillH * 0.5f, hudBarPaint)
        hudCardBorderPaint.strokeWidth = 1.1f * dp
        hudCardBorderPaint.color = Color.argb(200, Color.red(safetyCol), Color.green(safetyCol), Color.blue(safetyCol))
        canvas.drawRoundRect(pillRect, pillH * 0.5f, pillH * 0.5f, hudCardBorderPaint)

        hudTextPaint.textAlign = Paint.Align.CENTER
        hudTextPaint.color = Color.WHITE
        val pillBaseline = pillRect.centerY() + hudTextPaint.textSize * 0.35f
        canvas.drawText(safetyText, pillRect.centerX(), pillBaseline, hudTextPaint)

        // Left-anchored King icon + captured pieces + advantage
        val matRightLimit = pillRect.left - 6f * dp
        if (matRightLimit > secLeft + 16f * dp) {
            val matLabel = if (capGlyphs.isNotEmpty() || advStr.isNotEmpty()) {
                "$kingIcon $capGlyphs$advStr"
            } else {
                "$kingIcon Even"
            }
            hudTextPaint.textSize = (12.5f * dp).coerceIn(17f, 32f)
            hudTextPaint.textAlign = Paint.Align.LEFT
            hudTextPaint.color = if (adv > 0) {
                if (isWhiteSide) Color.parseColor("#34D399") else Color.parseColor("#38BDF8")
            } else {
                Color.parseColor("#E2E8F0")
            }
            val matBaseline = barTop + barH * 0.5f + hudTextPaint.textSize * 0.35f
            canvas.save()
            canvas.clipRect(secLeft, barTop, matRightLimit, barTop + barH)
            canvas.drawText(matLabel, secLeft, matBaseline, hudTextPaint)
            canvas.restore()
        }
    }

    private fun drawSmartKingSafetyBadges(canvas: Canvas, sqW: Float, sqH: Float) {
        val sqSize = minOf(sqW, sqH)
        val kings = listOf(
            whiteKingSquare to boardInsights.whiteKingSafety,
            blackKingSquare to boardInsights.blackKingSafety
        )
        for ((sq, level) in kings) {
            if (sq == null) continue
            val col = if (isFlipped) 7 - sq.file else sq.file
            val row = if (isFlipped) sq.rank else 7 - sq.rank
            val sqLeft = boardRect.left + col * sqW
            val sqTop = boardRect.top + row * sqH
            val sqRight = sqLeft + sqW
            val sqBottom = sqTop + sqH

            val badgeOnSameSquare = liveBadge?.targetSquare == sq
            if (level == KingSafetyLevel.SAFE) {
                // v20.5: Larger crisp emerald shield dot that dodges the move badge corner
                val r = (sqSize * 0.165f).coerceIn(11f, 20f)
                val cx = if (badgeOnSameSquare) sqLeft + r + 3f else sqRight - r - 3f
                val cy = sqTop + r + 3f
                kingBadgeBgPaint.color = Color.argb(228, 16, 185, 129)
                canvas.drawCircle(cx, cy, r, kingBadgeBgPaint)
                kingBadgeBorderPaint.color = Color.argb(235, 255, 255, 255)
                kingBadgeBorderPaint.strokeWidth = 1.8f
                canvas.drawCircle(cx, cy, r, kingBadgeBorderPaint)
                kingBadgeTextPaint.textSize = (r * 1.28f).coerceIn(13f, 23f)
                val fm = kingBadgeTextPaint.fontMetrics
                canvas.drawText("✓", cx, cy - (fm.ascent + fm.descent) / 2f, kingBadgeTextPaint)
                placedTagRects.add(RectF(cx - r - 2f, cy - r - 2f, cx + r + 2f, cy + r + 2f))
            } else {
                // v20.5: Larger crisp Exposed/Risk pill that automatically dodges move badges & registers into placedTagRects!
                val isDanger = level == KingSafetyLevel.DANGER
                if (isDanger) {
                    val pad = (sqSize * 0.04f).coerceIn(2f, 4.5f)
                    kingBadgeBorderPaint.color = Color.argb((150 + 90 * dangerPulsePhase).toInt().coerceIn(0, 255), 239, 68, 68)
                    kingBadgeBorderPaint.strokeWidth = (sqSize * 0.055f).coerceIn(2.6f, 5.0f)
                    canvas.drawRoundRect(
                        sqLeft + pad, sqTop + pad, sqRight - pad, sqBottom - pad,
                        sqSize * 0.12f, sqSize * 0.12f, kingBadgeBorderPaint
                    )
                }
                val label = if (isDanger) "🔥 Risk" else "⚠ Open"
                kingBadgeTextPaint.textSize = (sqSize * 0.21f).coerceIn(14f, 24f)
                val tw = kingBadgeTextPaint.measureText(label)
                val pillW = tw + 16f
                val pillH = (sqSize * 0.30f).coerceIn(21f, 32f)
                val pCandidates = arrayOf(
                    // Try top-left if move badge occupies top-right
                    if (badgeOnSameSquare) floatArrayOf(sqLeft + 2f, sqTop + 2f) else floatArrayOf(sqRight - pillW - 2f, sqTop + 2f),
                    floatArrayOf(sqLeft + 2f, sqTop + 2f),
                    floatArrayOf(sqLeft + 2f, sqBottom - pillH - 2f),
                    floatArrayOf(sqRight - pillW - 2f, sqBottom - pillH - 2f)
                )
                var chosen = RectF()
                for (i in pCandidates.indices) {
                    val l = pCandidates[i][0].coerceIn(boardRect.left + 2f, (boardRect.right - pillW - 2f).coerceAtLeast(boardRect.left + 2f))
                    val t = pCandidates[i][1].coerceIn(boardRect.top + 2f, (boardRect.bottom - pillH - 2f).coerceAtLeast(boardRect.top + 2f))
                    val rct = RectF(l, t, l + pillW, t + pillH)
                    if (i == 0) chosen = rct
                    if (placedTagRects.none { RectF.intersects(it, rct) }) {
                        chosen = rct
                        break
                    }
                }
                kingBadgeBgPaint.color = if (isDanger) Color.argb(242, 220, 38, 38) else Color.argb(238, 217, 119, 6)
                canvas.drawRoundRect(chosen, pillH / 2f, pillH / 2f, kingBadgeBgPaint)
                kingBadgeBorderPaint.color = Color.argb(220, 255, 255, 255)
                kingBadgeBorderPaint.strokeWidth = 1.6f
                canvas.drawRoundRect(chosen, pillH / 2f, pillH / 2f, kingBadgeBorderPaint)
                val fm = kingBadgeTextPaint.fontMetrics
                canvas.drawText(label, chosen.centerX(), chosen.centerY() - (fm.ascent + fm.descent) / 2f, kingBadgeTextPaint)
                placedTagRects.add(chosen)
            }
        }
    }

    private fun drawPassedPawnHighlights(canvas: Canvas, sqW: Float, sqH: Float) {
        val sqSize = minOf(sqW, sqH)
        passedPawnBorderPaint.strokeWidth = (sqSize * 0.045f).coerceIn(2f, 4f)
        passedPawnChevronPaint.textSize = (sqSize * 0.22f).coerceIn(10f, 16f)
        for (pp in passedPawns) {
            val (row, col) = ChessBoard.squareToVisualRowCol(pp.square, isFlipped)
            val left = boardRect.left + col * sqW
            val top = boardRect.top + row * sqH
            val accent = if (pp.isWhite) Color.parseColor("#34D399") else Color.parseColor("#38BDF8")
            passedPawnFillPaint.color = Color.argb(38, Color.red(accent), Color.green(accent), Color.blue(accent))
            passedPawnBorderPaint.color = Color.argb(175, Color.red(accent), Color.green(accent), Color.blue(accent))
            val pad = sqSize * 0.08f
            squareRect.set(left + pad, top + pad, left + sqW - pad, top + sqH - pad)
            canvas.drawRoundRect(squareRect, sqSize * 0.16f, sqSize * 0.16f, passedPawnFillPaint)
            canvas.drawRoundRect(squareRect, sqSize * 0.16f, sqSize * 0.16f, passedPawnBorderPaint)

            // Crisp promotion-direction chevron in top-right corner
            val movingUp = (pp.isWhite && !isFlipped) || (!pp.isWhite && isFlipped)
            passedPawnChevronPaint.color = accent
            canvas.drawText(
                if (movingUp) "▲" else "▼",
                left + sqW * 0.80f,
                top + sqH * 0.28f,
                passedPawnChevronPaint
            )
        }
    }

    private fun drawHangingHighlights(canvas: Canvas, sqW: Float, sqH: Float) {
        val sqSize = minOf(sqW, sqH)
        hangingBorderPaint.color = Color.argb(230, 245, 158, 11)
        hangingBorderPaint.strokeWidth = (sqSize * 0.065f).coerceIn(3.5f, 7f)
        hangingFillPaint.color = Color.argb(38, 245, 158, 11)
        for (item in hangingPieces) {
            val (row, col) = ChessBoard.squareToVisualRowCol(Square(item.squareIdx), isFlipped)
            val cx = boardRect.left + (col + 0.5f) * sqW
            val cy = boardRect.top + (row + 0.5f) * sqH
            val radius = sqSize * 0.43f
            canvas.drawCircle(cx, cy, radius, hangingFillPaint)
            canvas.drawCircle(cx, cy, radius, hangingBorderPaint)

            // Material gain pill (+3, +5, +9) at top-left of free opponent piece
            val gainLabel = "+${item.netGainPawns}"
            val badgeR = (sqSize * 0.165f).coerceIn(9f, 16f)
            val bx = boardRect.left + col * sqW + badgeR * 0.95f
            val by = boardRect.top + row * sqH + badgeR * 0.95f
            moveBadgeFillPaint.color = Color.parseColor("#D97706")
            canvas.drawCircle(bx, by, badgeR, moveBadgeFillPaint)
            canvas.drawCircle(bx, by, badgeR, moveBadgeRingPaint)
            moveBadgeSymbolPaint.textSize = badgeR * 1.05f
            canvas.drawText(gainLabel, bx, by + moveBadgeSymbolPaint.textSize * 0.35f, moveBadgeSymbolPaint)
        }
    }

    private fun drawDangerSquarePulses(canvas: Canvas, sqW: Float, sqH: Float) {
        val sqSize = minOf(sqW, sqH)
        val pad = (sqSize * 0.06f).coerceIn(3.5f, 7f)
        val arm = sqSize * 0.25f
        dangerFillPaint.alpha = (30 + 38 * dangerPulsePhase).toInt().coerceIn(22, 75)
        dangerBorderPaint.alpha = (165 + 90 * dangerPulsePhase).toInt().coerceIn(150, 255)
        dangerBorderPaint.strokeWidth = (sqSize * 0.075f).coerceIn(4.5f, 8.5f)
        for (item in dangerPieces) {
            val (row, col) = ChessBoard.squareToVisualRowCol(Square(item.squareIdx), isFlipped)
            val l = boardRect.left + col * sqW + pad
            val t = boardRect.top + row * sqH + pad
            val r = boardRect.left + (col + 1) * sqW - pad
            val b = boardRect.top + (row + 1) * sqH - pad
            squareRect.set(l, t, r, b)
            canvas.drawRoundRect(squareRect, 10f, 10f, dangerFillPaint)

            // Crisp pulsing crimson corner brackets so the endangered piece stays 100% visible
            canvas.drawLine(l, t, l + arm, t, dangerBorderPaint)
            canvas.drawLine(l, t, l, t + arm, dangerBorderPaint)
            canvas.drawLine(r, t, r - arm, t, dangerBorderPaint)
            canvas.drawLine(r, t, r, t + arm, dangerBorderPaint)
            canvas.drawLine(l, b, l + arm, b, dangerBorderPaint)
            canvas.drawLine(l, b, l, b - arm, dangerBorderPaint)
            canvas.drawLine(r, b, r - arm, b, dangerBorderPaint)
            canvas.drawLine(r, b, r, b - arm, dangerBorderPaint)

            val badgeR = (sqSize * 0.145f).coerceIn(8f, 14f)
            val bx = l + badgeR * 0.72f
            val by = t + badgeR * 0.72f
            moveBadgeFillPaint.color = Color.parseColor("#DC2626")
            canvas.drawCircle(bx, by, badgeR, moveBadgeFillPaint)
            moveBadgeSymbolPaint.textSize = badgeR * 1.15f
            canvas.drawText("!", bx, by + moveBadgeSymbolPaint.textSize * 0.36f, moveBadgeSymbolPaint)
        }
    }

    private fun drawBoardAlertPill(canvas: Canvas, text: String, kind: Int, sqSize: Float) {
        alertTextPaint.textSize = (sqSize * 0.21f).coerceIn(15f, 26f)
        val maxW = boardRect.width() * 0.90f
        var display = text
        while (alertTextPaint.measureText(display) > maxW - sqSize * 0.45f && display.length > 14) {
            display = display.dropLast(2) + "…"
        }
        val tw = alertTextPaint.measureText(display)
        val padH = (sqSize * 0.22f).coerceIn(13f, 24f)
        val padV = (sqSize * 0.105f).coerceIn(7f, 12f)
        val pillW = (tw + padH * 2f).coerceAtMost(maxW)
        val pillH = alertTextPaint.textSize + padV * 2f
        val cx = boardRect.left + boardRect.width() / 2f
        val top = boardRect.top + (sqSize * 0.13f).coerceIn(8f, 17f)
        val rect = RectF(cx - pillW / 2f, top, cx + pillW / 2f, top + pillH)
        val shadowRect = RectF(rect.left, rect.top + 4f, rect.right, rect.bottom + 4f)
        val radius = pillH / 2f

        when (kind) {
            1 -> { // Forced Mate
                alertBgPaint.color = Color.argb(240, 154, 52, 18)
                alertBorderPaint.color = Color.parseColor("#FB923C")
            }
            2 -> { // Opponent Blunder
                alertBgPaint.color = Color.argb(240, 185, 28, 28)
                alertBorderPaint.color = Color.parseColor("#FACC15")
            }
            4 -> { // Opening Trap Defense Warning
                alertBgPaint.color = Color.argb(242, 127, 29, 29)
                alertBorderPaint.color = Color.parseColor("#F87171")
            }
            5 -> { // Opening Trap Attack Opportunity
                alertBgPaint.color = Color.argb(242, 6, 78, 59)
                alertBorderPaint.color = Color.parseColor("#34D399")
            }
            else -> { // Human Trap
                alertBgPaint.color = Color.argb(240, 153, 27, 27)
                alertBorderPaint.color = Color.parseColor("#FCA5A5")
            }
        }
        canvas.drawRoundRect(shadowRect, radius, radius, alertShadowPaint)
        canvas.drawRoundRect(rect, radius, radius, alertBgPaint)
        canvas.drawRoundRect(rect, radius, radius, alertBorderPaint)
        val textY = rect.centerY() + alertTextPaint.textSize * 0.34f
        canvas.drawText(display, cx, textY, alertTextPaint)
    }

    /**
     * Distinct Opponent Threat Arrow (v17.4):
     * Dashed/segmented neon crimson shaft (straight or 90-deg L-shaped Knight),
     * double-chevron warning head (»), and target crosshair (⌖) on the threatened square.
     */
    private fun drawThreatArrow(canvas: Canvas, threat: ImmediateThreat, sqSize: Float) {
        val move = threat.move
        val (sx, sy) = squareCenter(move.from)
        val (ex, ey) = squareCenter(move.to)
        val df = abs(move.to.file - move.from.file)
        val dr = abs(move.to.rank - move.from.rank)
        val isKnight = (df == 1 && dr == 2) || (df == 2 && dr == 1)

        val baseColor = Color.parseColor(palette.threatHex)
        val r = Color.red(baseColor)
        val g = Color.green(baseColor)
        val b = Color.blue(baseColor)
        val mainAlpha = (prefs.arrowOpacity * 225).toInt().coerceIn(110, 240)
        val glowAlpha = (mainAlpha * 0.32f).toInt().coerceIn(35, 95)

        val shaftW = (sqSize * 0.115f).coerceIn(5.5f, 13f)
        threatGlowPaint.color = Color.argb(glowAlpha, r, g, b)
        threatGlowPaint.strokeWidth = shaftW * 2.15f
        threatDashPaint.color = Color.argb(mainAlpha, r, g, b)
        threatDashPaint.strokeWidth = shaftW

        val headLen = (sqSize * 0.25f).coerceIn(13f, 30f)
        val headHalfW = (sqSize * 0.17f).coerceIn(8f, 21f)
        val tipPullBack = sqSize * 0.18f

        val finalCos: Float
        val finalSin: Float
        val tipX: Float
        val tipY: Float

        arrowPath.reset()
        if (isKnight) {
            val elbowX: Float
            val elbowY: Float
            if (dr > df) {
                elbowX = sx; elbowY = ey
            } else {
                elbowX = ex; elbowY = sy
            }
            val startAngle = atan2((elbowY - sy).toDouble(), (elbowX - sx).toDouble())
            val endAngle = atan2((ey - elbowY).toDouble(), (ex - elbowX).toDouble())
            finalCos = cos(endAngle).toFloat()
            finalSin = sin(endAngle).toFloat()
            tipX = ex - finalCos * tipPullBack
            tipY = ey - finalSin * tipPullBack

            arrowPath.moveTo(sx + cos(startAngle).toFloat() * sqSize * 0.22f, sy + sin(startAngle).toFloat() * sqSize * 0.22f)
            arrowPath.lineTo(elbowX, elbowY)
            arrowPath.lineTo(tipX - finalCos * headLen * 0.55f, tipY - finalSin * headLen * 0.55f)
        } else {
            val angle = atan2((ey - sy).toDouble(), (ex - sx).toDouble())
            finalCos = cos(angle).toFloat()
            finalSin = sin(angle).toFloat()
            tipX = ex - finalCos * tipPullBack
            tipY = ey - finalSin * tipPullBack

            arrowPath.moveTo(sx + finalCos * sqSize * 0.22f, sy + finalSin * sqSize * 0.22f)
            arrowPath.lineTo(tipX - finalCos * headLen * 0.55f, tipY - finalSin * headLen * 0.55f)
        }

        // Dashed crimson shaft + subtle outer warning glow
        canvas.drawPath(arrowPath, threatGlowPaint)
        canvas.drawPath(arrowPath, threatDashPaint)

        // Double-chevron warning head (») so it never looks like a normal move arrow
        val chevColor = Color.argb(mainAlpha, r, g, b)
        drawChevronHead(canvas, tipX, tipY, finalCos, finalSin, headLen, headHalfW, chevColor, withShadow = false)
        drawChevronHead(
            canvas,
            tipX - finalCos * (headLen * 0.58f),
            tipY - finalSin * (headLen * 0.58f),
            finalCos,
            finalSin,
            headLen * 0.82f,
            headHalfW * 0.82f,
            Color.argb((mainAlpha * 0.80f).toInt(), r, g, b),
            withShadow = false
        )

        // Target crosshair (⌖) on the threatened square
        val ringR = sqSize * 0.22f
        val tick = sqSize * 0.10f
        threatCrosshairPaint.color = Color.argb(mainAlpha, r, g, b)
        threatCrosshairPaint.strokeWidth = (sqSize * 0.048f).coerceIn(2.5f, 5f)
        canvas.drawCircle(ex, ey, ringR, threatCrosshairPaint)
        canvas.drawLine(ex - ringR - tick, ey, ex - ringR * 0.55f, ey, threatCrosshairPaint)
        canvas.drawLine(ex + ringR * 0.55f, ey, ex + ringR + tick, ey, threatCrosshairPaint)
        canvas.drawLine(ex, ey - ringR - tick, ex, ey - ringR * 0.55f, threatCrosshairPaint)
        canvas.drawLine(ex, ey + ringR * 0.55f, ex, ey + ringR + tick, threatCrosshairPaint)

        // Compact threat tag (M1! or -3)
        if (prefs.showEvalTags) {
            val tag = if (threat.isMateThreat) "⚠ Mate 1!" else "⚠ -${threat.gainPawns}"
            drawSingleTagPill(canvas, ex, ey - sqSize * 0.36f, sqSize, tag, baseColor, false, isDangerFill = true)
        }
    }

    private fun drawOpeningTrapGuide(canvas: Canvas, trap: OpeningTrapAlert, sqSize: Float) {
        // 1. Highlight blunder move to avoid (if any) with crimson ✕ Avoid pill
        trap.avoidMoveUci?.let { uci ->
            val avoidMove = Move.fromUci(uci)
            if (avoidMove != null) {
                val (ax, ay) = squareCenter(avoidMove.to)
                drawSingleTagPill(
                    canvas,
                    ax,
                    ay - sqSize * 0.28f,
                    sqSize,
                    "✕ Avoid $uci",
                    Color.parseColor("#EF4444"),
                    highlightBorder = true,
                    isDangerFill = true
                )
            }
        }
        // 2. Highlight recommended counter or trap move with emerald/cyan pill
        trap.counterMoveUci?.let { uci ->
            val counterMove = Move.fromUci(uci)
            if (counterMove != null) {
                val (cx, cy) = squareCenter(counterMove.to)
                val label = if (trap.isDefense) "✓ Counter $uci" else "🎯 Trap $uci"
                val accent = if (trap.isDefense) Color.parseColor("#22D3EE") else Color.parseColor("#10B981")
                drawSingleTagPill(
                    canvas,
                    cx,
                    cy + sqSize * 0.30f,
                    sqSize,
                    label,
                    accent,
                    highlightBorder = true,
                    isDangerFill = false
                )
            }
        }
    }

    private fun drawAlternativeArrow(
        canvas: Canvas,
        rec: EngineMoveRecommendation,
        sqSize: Float,
        rankIndex: Int,
        tier: MoveBadgeTier
    ) {
        val tierColor = Color.parseColor(tier.colorHex)
        val alphaScale = if (rankIndex == 2) 0.62f else 0.44f
        drawCustomArrow(canvas, rec.move, tierColor, 0f, sqSize, alphaScale, 0.72f)
        if (prefs.showEvalTags) {
            val (tx, ty) = squareCenter(rec.move.to)
            drawSingleTagPill(canvas, tx, ty + sqSize * 0.36f, sqSize, "${tier.symbol} ${rec.tagText}", tierColor, false)
        }
    }

    private fun drawSingleTagPill(
        canvas: Canvas,
        tx: Float,
        ty: Float,
        sqSize: Float,
        text: String,
        dotColor: Int,
        highlightBorder: Boolean,
        isDangerFill: Boolean = false
    ) {
        badgeTextPaint.textSize = (sqSize * 0.215f).coerceIn(16f, 27f)
        val tw = badgeTextPaint.measureText(text)
        val padH = sqSize * 0.11f
        val padV = sqSize * 0.07f
        val pillW = tw + padH * 2f
        val pillH = badgeTextPaint.textSize + padV * 2f
        val rect = resolveNonOverlappingTagRect(tx, ty, sqSize, pillW, pillH)
        val cy = rect.centerY()
        val prevBg = badgeBgPaint.color
        if (isDangerFill) badgeBgPaint.color = Color.argb(242, 220, 38, 38)
        canvas.drawRoundRect(rect, pillH / 2f, pillH / 2f, badgeBgPaint)
        badgeBgPaint.color = prevBg
        badgeBorderPaint.color = when {
            isDangerFill -> Color.parseColor("#FCA5A5")
            highlightBorder -> Color.parseColor("#81B64C")
            else -> dotColor
        }
        canvas.drawRoundRect(rect, pillH / 2f, pillH / 2f, badgeBorderPaint)
        badgeTextPaint.color = Color.WHITE
        canvas.drawText(text, rect.left + padH, cy + badgeTextPaint.textSize * 0.34f, badgeTextPaint)
    }

    private fun resolveNonOverlappingTagRect(tx: Float, ty: Float, sqSize: Float, pillW: Float, pillH: Float): RectF {
        val minCx = boardRect.left + pillW / 2f + 3f
        val maxCx = (boardRect.right - pillW / 2f - 3f).coerceAtLeast(minCx)
        val minCy = boardRect.top + pillH / 2f + 3f
        val maxCy = (boardRect.bottom - pillH / 2f - 3f).coerceAtLeast(minCy)

        val candidates = arrayOf(
            floatArrayOf(tx, ty - sqSize * 0.45f),
            floatArrayOf(tx, ty + sqSize * 0.45f),
            floatArrayOf(tx, ty - sqSize * 0.45f - pillH - 4f),
            floatArrayOf(tx, ty + sqSize * 0.45f + pillH + 4f),
            floatArrayOf(tx + sqSize * 0.55f, ty),
            floatArrayOf(tx - sqSize * 0.55f, ty)
        )
        var best = RectF()
        for (idx in candidates.indices) {
            val cx = candidates[idx][0].coerceIn(minCx, maxCx)
            val cy = candidates[idx][1].coerceIn(minCy, maxCy)
            val r = RectF(cx - pillW / 2f, cy - pillH / 2f, cx + pillW / 2f, cy + pillH / 2f)
            if (idx == 0) best = r
            if (placedTagRects.none { RectF.intersects(it, r) }) {
                placedTagRects.add(r)
                return r
            }
        }
        placedTagRects.add(best)
        return best
    }

    private fun colorForEngine(source: EngineSource): Int = when (source) {
        EngineSource.MAIA_ELO_1 -> Color.parseColor(palette.maia1Hex)
        EngineSource.MAIA_ELO_2 -> Color.parseColor(palette.maia2Hex)
        EngineSource.STOCKFISH -> Color.parseColor(palette.stockfishHex)
    }

    private fun squareCenter(sq: Square): Pair<Float, Float> {
        val (row, col) = ChessBoard.squareToVisualRowCol(sq, isFlipped)
        val sqW = boardRect.width() / 8f
        val sqH = boardRect.height() / 8f
        return (boardRect.left + (col + 0.5f) * sqW) to (boardRect.top + (row + 0.5f) * sqH)
    }

    private val sfHeadRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val sfHeadGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val sfHeadFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val sfHeadChevronPath = Path()

    /**
     * v20.0: Animated Stockfish Arrowhead ("মুখটা") —
     * Draws a smooth expanding electric-cyan ripple ring at the arrow tip + a breathing luminous
     * chevron outline hugging the arrowhead so Stockfish's 4th optional move stands out at a glance.
     */
    private fun drawStockfishHeadAnimation(
        canvas: Canvas,
        move: Move,
        baseColor: Int,
        sqSize: Float,
        widthScale: Float
    ) {
        val (fx, fy) = squareCenter(move.from)
        val (tx, ty) = squareCenter(move.to)
        val df = abs(move.to.file - move.from.file)
        val dr = abs(move.to.rank - move.from.rank)
        val isKnight = (df == 1 && dr == 2) || (df == 2 && dr == 1)

        val ux: Float
        val uy: Float
        if (isKnight) {
            val verticalFirst = abs(ty - fy) > abs(tx - fx)
            val cx = if (verticalFirst) fx else tx
            val cy = if (verticalFirst) ty else fy
            val len2 = hypot((tx - cx).toDouble(), (ty - cy).toDouble()).toFloat().coerceAtLeast(1f)
            ux = (tx - cx) / len2
            uy = (ty - cy) / len2
        } else {
            val dist = hypot((tx - fx).toDouble(), (ty - fy).toDouble()).toFloat().coerceAtLeast(1f)
            ux = (tx - fx) / dist
            uy = (ty - fy) / dist
        }
        val nx = -uy
        val ny = ux

        val tipTrim = sqSize * 0.04f
        val tipX = tx - ux * tipTrim
        val tipY = ty - uy * tipTrim

        val phase = sfHeadPulsePhase.coerceIn(0f, 1f)
        val breath = (0.5f + 0.5f * sin(phase * 2.0 * Math.PI).toFloat()).coerceIn(0f, 1f)
        val r = Color.red(baseColor)
        val g = Color.green(baseColor)
        val b = Color.blue(baseColor)

        // 1) Expanding electric ripple ring radiating from the Stockfish arrowhead tip
        val rippleRadius = sqSize * (0.12f + phase * 0.30f)
        val rippleAlpha = ((1f - phase) * 195f).toInt().coerceIn(0, 195)
        sfHeadRingPaint.color = Color.argb(rippleAlpha, r, g, b)
        sfHeadRingPaint.strokeWidth = (sqSize * 0.048f * (1f - phase * 0.45f)).coerceIn(2f, 5.5f)
        canvas.drawCircle(tipX, tipY, rippleRadius, sfHeadRingPaint)

        // 2) Breathing bright white-cyan chevron halo hugging the arrowhead ("মুখ")
        val headLen = (sqSize * 0.35f * widthScale).coerceIn(14f, 44f)
        val headHalfW = (sqSize * 0.26f * widthScale).coerceIn(11f, 34f)
        val hbX = tipX - ux * headLen
        val hbY = tipY - uy * headLen

        sfHeadChevronPath.reset()
        sfHeadChevronPath.moveTo(hbX + nx * headHalfW, hbY + ny * headHalfW)
        sfHeadChevronPath.lineTo(tipX, tipY)
        sfHeadChevronPath.lineTo(hbX - nx * headHalfW, hbY - ny * headHalfW)

        // Soft outer cyan glow
        sfHeadGlowPaint.color = Color.argb((85 + 115 * breath).toInt().coerceIn(60, 210), r, g, b)
        sfHeadGlowPaint.strokeWidth = (sqSize * (0.075f + 0.025f * breath)).coerceIn(4f, 9f)
        canvas.drawPath(sfHeadChevronPath, sfHeadGlowPaint)

        // Crisp inner bright shimmer edge
        sfHeadGlowPaint.color = Color.argb((150 + 100 * breath).toInt().coerceIn(120, 255), 224, 247, 255)
        sfHeadGlowPaint.strokeWidth = (sqSize * 0.032f).coerceIn(2f, 4f)
        canvas.drawPath(sfHeadChevronPath, sfHeadGlowPaint)

        // Tiny glowing beacon dot right at the tip
        sfHeadFillPaint.color = Color.argb((170 + 85 * breath).toInt().coerceIn(140, 255), 240, 253, 255)
        canvas.drawCircle(tipX, tipY, (sqSize * (0.045f + 0.015f * breath)).coerceIn(2.5f, 5.5f), sfHeadFillPaint)
    }

    private fun drawCustomArrow(
        canvas: Canvas,
        move: Move,
        baseColor: Int,
        lateralOffset: Float,
        sqSize: Float,
        alphaScale: Float,
        widthScale: Float,
        dashed: Boolean = false
    ) {
        val (fx, fy) = squareCenter(move.from)
        val (tx, ty) = squareCenter(move.to)
        val dx = tx - fx
        val dy = ty - fy
        val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)
        val perpX = -dy / dist * lateralOffset
        val perpY = dx / dist * lateralOffset

        val alpha = (prefs.arrowOpacity.coerceIn(0.45f, 1f) * 244 * alphaScale).toInt().coerceIn(110, 255)
        val r = Color.red(baseColor)
        val g = Color.green(baseColor)
        val b = Color.blue(baseColor)

        // Chess.com exact proportions: bold flat shaft + wide crisp triangle head
        val shaftW = (sqSize * 0.21f * widthScale).coerceIn(8f, 28f)
        val halfS = shaftW / 2f
        val headLen = (sqSize * 0.35f * widthScale).coerceIn(14f, 44f)
        val headHalfW = (sqSize * 0.26f * widthScale).coerceIn(11f, 34f)
        val startTrim = (sqSize * 0.32f).coerceAtMost(dist * 0.26f)
        val tipTrim = sqSize * 0.04f

        val df = abs(move.to.file - move.from.file)
        val dr = abs(move.to.rank - move.from.rank)
        val isKnight = (df == 1 && dr == 2) || (df == 2 && dr == 1)

        val sx = fx + perpX
        val sy = fy + perpY
        val ex = tx + perpX
        val ey = ty + perpY

        val gradStartX: Float
        val gradStartY: Float
        val gradEndX: Float
        val gradEndY: Float

        arrowPath.reset()
        if (isKnight) {
            // Crisp Chess.com 90-degree L-shaped single unified polygon (2 squares along longer axis, then 1 square)
            val verticalFirst = abs(ey - sy) > abs(ex - sx)
            val cx = if (verticalFirst) sx else ex
            val cy = if (verticalFirst) ey else sy

            val len1 = hypot((cx - sx).toDouble(), (cy - sy).toDouble()).toFloat().coerceAtLeast(1f)
            val u1x = (cx - sx) / len1
            val u1y = (cy - sy) / len1

            val len2 = hypot((ex - cx).toDouble(), (ey - cy).toDouble()).toFloat().coerceAtLeast(1f)
            val u2x = (ex - cx) / len2
            val u2y = (ey - cy) / len2

            val kStartTrim = (sqSize * 0.34f).coerceAtMost(len1 * 0.35f)
            val t1x = sx + u1x * kStartTrim
            val t1y = sy + u1y * kStartTrim

            val tipX = ex - u2x * tipTrim
            val tipY = ey - u2y * tipTrim
            val kHeadLen = headLen.coerceAtMost((len2 - halfS - tipTrim) * 0.85f).coerceAtLeast(10f)
            val hbX = tipX - u2x * kHeadLen
            val hbY = tipY - u2y * kHeadLen

            // 9-point closed L-polygon (outer leg1 -> outer 90° corner -> outer leg2 -> head -> inner leg2 -> inner 90° corner -> inner leg1)
            arrowPath.moveTo(t1x - u2x * halfS, t1y - u2y * halfS)
            arrowPath.lineTo(cx + u1x * halfS - u2x * halfS, cy + u1y * halfS - u2y * halfS)
            arrowPath.lineTo(hbX + u1x * halfS, hbY + u1y * halfS)
            arrowPath.lineTo(hbX + u1x * headHalfW, hbY + u1y * headHalfW)
            arrowPath.lineTo(tipX, tipY)
            arrowPath.lineTo(hbX - u1x * headHalfW, hbY - u1y * headHalfW)
            arrowPath.lineTo(hbX - u1x * halfS, hbY - u1y * halfS)
            arrowPath.lineTo(cx - u1x * halfS + u2x * halfS, cy - u1y * halfS + u2y * halfS)
            arrowPath.lineTo(t1x + u2x * halfS, t1y + u2y * halfS)
            arrowPath.close()

            gradStartX = t1x; gradStartY = t1y
            gradEndX = tipX; gradEndY = tipY
        } else {
            // Single unified flat-tail straight polygon (zero shaft-to-head overlap seam)
            val ux = (ex - sx) / dist
            val uy = (ey - sy) / dist
            val nx = -uy
            val ny = ux

            val x0 = sx + ux * startTrim
            val y0 = sy + uy * startTrim
            val tipX = ex - ux * tipTrim
            val tipY = ey - uy * tipTrim
            val sHeadLen = headLen.coerceAtMost((dist - startTrim - tipTrim) * 0.65f).coerceAtLeast(10f)
            val hbX = tipX - ux * sHeadLen
            val hbY = tipY - uy * sHeadLen

            arrowPath.moveTo(x0 + nx * halfS, y0 + ny * halfS)
            arrowPath.lineTo(hbX + nx * halfS, hbY + ny * halfS)
            arrowPath.lineTo(hbX + nx * headHalfW, hbY + ny * headHalfW)
            arrowPath.lineTo(tipX, tipY)
            arrowPath.lineTo(hbX - nx * headHalfW, hbY - ny * headHalfW)
            arrowPath.lineTo(hbX - nx * halfS, hbY - ny * halfS)
            arrowPath.lineTo(x0 - nx * halfS, y0 - ny * halfS)
            arrowPath.close()

            gradStartX = x0; gradStartY = y0
            gradEndX = tipX; gradEndY = tipY
        }

        if (dashed) {
            // v21.0: Clearer translucent fill + vivid dashed red outline for "Don't Play" blunder arrows
            unifiedArrowFillPaint.shader = null
            unifiedArrowFillPaint.color = Color.argb((alpha * 0.48f).toInt().coerceIn(60, 145), r, g, b)
            canvas.drawPath(arrowPath, unifiedArrowFillPaint)
            dashedArrowStrokePaint.color = Color.argb((alpha * 0.98f).toInt().coerceIn(160, 255), r, g, b)
            dashedArrowStrokePaint.strokeWidth = (sqSize * 0.042f).coerceIn(2.2f, 4.0f)
            val dashOn = (sqSize * 0.14f).coerceIn(8f, 16f)
            val dashOff = (sqSize * 0.10f).coerceIn(6f, 12f)
            dashedArrowStrokePaint.pathEffect = DashPathEffect(floatArrayOf(dashOn, dashOff), 0f)
            canvas.drawPath(arrowPath, dashedArrowStrokePaint)
            dashedArrowStrokePaint.pathEffect = null
            return
        }

        // 1. Subtle soft drop shadow beneath the unified polygon
        unifiedArrowShadowPaint.color = Color.argb((alpha * 0.30f).toInt(), 0, 0, 0)
        canvas.save()
        canvas.translate(0f, (sqSize * 0.042f).coerceIn(2f, 4.5f))
        canvas.drawPath(arrowPath, unifiedArrowShadowPaint)
        canvas.restore()

        // 2. Gentle ambient outer glow matching the arrow color
        unifiedArrowGlowPaint.color = Color.argb((alpha * 0.22f).toInt(), r, g, b)
        unifiedArrowGlowPaint.strokeWidth = (sqSize * 0.06f).coerceIn(3f, 6.5f)
        canvas.drawPath(arrowPath, unifiedArrowGlowPaint)

        // 2b. Subtle dark outer outline so overlapping diagonals stay crisp and never look washed out
        unifiedArrowRimPaint.color = Color.argb((alpha * 0.46f).toInt(), 8, 12, 20)
        unifiedArrowRimPaint.strokeWidth = (sqSize * 0.036f).coerceIn(2.0f, 3.8f)
        canvas.drawPath(arrowPath, unifiedArrowRimPaint)

        // 3. Vivid solid LinearGradient fill (rich saturated tail -> luminous glowing head)
        val tailColor = Color.argb((alpha * 0.94f).toInt(), (r * 0.94f).toInt(), (g * 0.94f).toInt(), (b * 0.94f).toInt())
        val tipR = (r + (255 - r) * 0.16f).toInt().coerceAtMost(255)
        val tipG = (g + (255 - g) * 0.16f).toInt().coerceAtMost(255)
        val tipB = (b + (255 - b) * 0.16f).toInt().coerceAtMost(255)
        val tipColor = Color.argb(alpha, tipR, tipG, tipB)
        unifiedArrowFillPaint.shader = LinearGradient(
            gradStartX, gradStartY, gradEndX, gradEndY,
            tailColor, tipColor, Shader.TileMode.CLAMP
        )
        canvas.drawPath(arrowPath, unifiedArrowFillPaint)
        unifiedArrowFillPaint.shader = null

        // 4. Crisp subtle specular rim highlight
        unifiedArrowRimPaint.color = Color.argb((alpha * 0.44f).toInt(), 255, 255, 255)
        unifiedArrowRimPaint.strokeWidth = 1.5f
        canvas.drawPath(arrowPath, unifiedArrowRimPaint)

        // Keep the exact drawn polygon (in draw order) for precise arrow hit-testing.
        val poolIndex = renderedArrows.size
        val savedPath = if (poolIndex < savedArrowPaths.size) {
            savedArrowPaths[poolIndex]
        } else {
            Path().also { savedArrowPaths.add(it) }
        }
        savedPath.set(arrowPath)
        renderedArrows.add(RenderedArrow(move, savedPath))
    }

    /**
     * v21.0: Draws a glowing rounded square highlight on BOTH the origin and destination squares
     * of the #1 Safe move so the user spots it immediately at a glance alongside the arrow.
     */
    private fun drawSafeMoveGlowingSquares(
        canvas: Canvas,
        move: Move,
        sqW: Float,
        sqH: Float,
        color: Int,
        strong: Boolean
    ) {
        val r = Color.red(color)
        val g = Color.green(color)
        val b = Color.blue(color)
        val corner = (minOf(sqW, sqH) * 0.16f).coerceIn(6f, 16f)
        val targets = listOf(move.from to false, move.to to true)

        for ((sq, isDest) in targets) {
            val (cx, cy) = squareCenter(sq)
            val left = cx - sqW / 2f
            val top = cy - sqH / 2f
            val inset = if (isDest) (minOf(sqW, sqH) * 0.045f) else (minOf(sqW, sqH) * 0.065f)
            val rect = RectF(left + inset, top + inset, left + sqW - inset, top + sqH - inset)

            // Soft tint fill (subtle on origin, slightly clearer on destination)
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                val baseA = if (isDest) (if (strong) 56 else 40) else (if (strong) 34 else 24)
                this.color = Color.argb(baseA, r, g, b)
            }
            canvas.drawRoundRect(rect, corner, corner, fillPaint)

            // Outer ambient glow halo
            val glowStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = (minOf(sqW, sqH) * (if (isDest) 0.11f else 0.075f)).coerceIn(5f, 12f)
                val haloA = if (isDest) (if (strong) 105 else 82) else (if (strong) 72 else 54)
                this.color = Color.argb(haloA, r, g, b)
            }
            canvas.drawRoundRect(rect, corner, corner, glowStroke)

            // Crisp bright inner glowing border
            val coreStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = (minOf(sqW, sqH) * (if (isDest) 0.052f else 0.038f)).coerceIn(2.6f, 5.2f)
                val coreA = if (isDest) 245 else 210
                val brightR = (r + (255 - r) * 0.25f).toInt().coerceAtMost(255)
                val brightG = (g + (255 - g) * 0.25f).toInt().coerceAtMost(255)
                val brightB = (b + (255 - b) * 0.25f).toInt().coerceAtMost(255)
                this.color = Color.argb(coreA, brightR, brightG, brightB)
            }
            canvas.drawRoundRect(rect, corner, corner, coreStroke)

            // Crisp luminous corner brackets on destination square so the target pops instantly in Bullet
            if (isDest) {
                val bLen = (minOf(sqW, sqH) * 0.24f).coerceIn(10f, 24f)
                val bracketPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.ROUND
                    strokeWidth = (minOf(sqW, sqH) * 0.062f).coerceIn(3.2f, 6.2f)
                    this.color = Color.argb(255, 220, 255, 242)
                }
                // Top-left
                canvas.drawLine(rect.left, rect.top + bLen, rect.left, rect.top, bracketPaint)
                canvas.drawLine(rect.left, rect.top, rect.left + bLen, rect.top, bracketPaint)
                // Top-right
                canvas.drawLine(rect.right - bLen, rect.top, rect.right, rect.top, bracketPaint)
                canvas.drawLine(rect.right, rect.top, rect.right, rect.top + bLen, bracketPaint)
                // Bottom-left
                canvas.drawLine(rect.left, rect.bottom - bLen, rect.left, rect.bottom, bracketPaint)
                canvas.drawLine(rect.left, rect.bottom, rect.left + bLen, rect.bottom, bracketPaint)
                // Bottom-right
                canvas.drawLine(rect.right - bLen, rect.bottom, rect.right, rect.bottom, bracketPaint)
                canvas.drawLine(rect.right, rect.bottom, rect.right, rect.bottom - bLen, bracketPaint)
            }
        }
    }

    private fun drawStyledPath(canvas: Canvas, path: Path, shaftW: Float, mainColor: Int, glowColor: Int) {
        shadowPaint.strokeWidth = shaftW + 4f
        canvas.save()
        canvas.translate(0f, 3f)
        canvas.drawPath(path, shadowPaint)
        canvas.restore()

        glowPaint.color = glowColor
        glowPaint.strokeWidth = shaftW + 9f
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
        if (mate != null) return if (mate > 0) 1.0f else 0.0f
        if (cp == null) return 0.5f
        val win = 0.5 + 0.5 * (2.0 / (1.0 + exp(-0.00368208 * cp)) - 1.0)
        return win.toFloat().coerceIn(0.04f, 0.96f)
    }
}
