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
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.InputDevice
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.ViewConfiguration
import android.view.ViewGroup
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
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.sizeIn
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
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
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
import com.maiavision.chess.TrackedBoardResolver
import com.maiavision.chess.OpeningTrapAlert
import com.maiavision.chess.OpeningTrapBook
import com.maiavision.chess.PieceType
import com.maiavision.chess.Square
import com.maiavision.chess.TacticalMotif
import com.maiavision.chess.TacticalMotifType
import com.maiavision.chess.TacticalScanner
import com.maiavision.data.BotEngineStyle
import com.maiavision.data.BotPlayMode
import com.maiavision.data.OverlayPreferences
import com.maiavision.data.PreferencesRepository
import com.maiavision.data.KeepScreenOnMode
import com.maiavision.data.PremoveMode
import com.maiavision.data.SpeedPreset
import com.maiavision.engine.AnalysisResult
import com.maiavision.engine.EngineCoordinator
import com.maiavision.engine.EngineMoveRecommendation
import com.maiavision.engine.EngineSource
import com.maiavision.engine.MaiaDiagnosticsSnapshot
import com.maiavision.engine.RootTurboManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.launch
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin



internal data class ArrowColorPalette(
    val maia1Hex: String = "#10B981",     // Vibrant Emerald (Maia #1)
    val maia2Hex: String = "#F59E0B",     // Warm Amber Gold (Maia #2 / Alt #2)
    val maia3Hex: String = "#A855F7",     // Electric Violet (Maia #3 / Alt #3)
    val threatHex: String = "#EF4444"     // Crimson Red (Opponent Threat)
)

internal val PRESET_ARROW_SWATCHES = listOf(
    "#10B981", // Emerald
    "#38BDF8", // Sky Blue
    "#F59E0B", // Amber Gold
    "#A855F7", // Violet
    "#EF4444", // Crimson
    "#EC4899", // Pink
    "#2DD4BF", // Teal
    "#84CC16"  // Lime
)

internal enum class MoveBadgeTier(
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

internal data class LiveMoveBadge(
    val targetSquare: Square,
    val tier: MoveBadgeTier,
    val deltaPawns: Float? = null
)

internal data class PreMovePreviewItem(
    val uci: String,
    val tier: MoveBadgeTier,
    val evalLabel: String,
    val accentHex: String = tier.colorHex,
    val ratingBadge: String = "",
    val sanMove: String = uci,
    val probFraction: Float = 0.35f,
    val isBlunder: Boolean = false,
    val blunderReason: String? = null,
    val isConsensus: Boolean = false,
    val isTopChoice: Boolean = false,
    val isRecommendedSafe: Boolean = false
)


private enum class BotMoveOrigin {
    ARROW_TAP,
    BOT
}

internal data class WebHudUiState(
    val prefs: OverlayPreferences = OverlayPreferences(),
    val botEnabled: Boolean = false,
    val botPaused: Boolean = false,
    val botStatus: String = "OFF",
    val botStatusDetail: String = "Ready to start",
    val botLastMoveUci: String? = null,
    val botLastResponseMs: Long = -1L,
    val botRecentMoves: List<String> = emptyList(),
    val botSettingsRequestTick: Int = 0,
    val premoveStatus: String = "Premove idle",
    val premovePlanSummary: String = "",
    val premoveArmed: Boolean = false,
    val premovePreparing: Boolean = false,
    val premoveSuggestions: List<PreMovePreviewItem> = emptyList(),
    val onArmManualPremove: (String) -> Unit = {},
    val onCancelPremove: () -> Unit = {},
    val onPrepareSmartPremove: () -> Unit = {},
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
    val engineStatusLabel: String = "Maia ONNX",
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
    val maiaInsightNote: String? = null,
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
    val boardBottomPx: Int = 0,
    val uiLanguageBn: Boolean = false,
    val customBotProfiles: List<BotProfileSpec> = emptyList(),
    val activeBotPresetId: String = ""
)

internal data class BotClockUiState(
    val ownMs: Long = -1L,
    val oppMs: Long = -1L
)

private data class BoardBridgePayload(
    val fen: String,
    val flipped: Boolean,
    val site: String,
    val turnSrc: String,
    val playerWhite: Boolean,
    val ownClockMs: Long,
    val oppClockMs: Long,
    val oppRating: Int?,
    val vw: Double,
    val vh: Double,
    val left: Double,
    val top: Double,
    val right: Double,
    val bottom: Double
)

/**
 * Maia Vision v16.1 — Humanized Pro Edition.
 *
 * 1) Maia Neural Engine: Human Policy, Value Evaluation, Lookahead & Dual-ELO modes + Auto ELO (Opp +100).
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

    private var hudState by mutableStateOf(
        WebHudUiState(
            onArmManualPremove = { input -> armManualPremoveFromInput(input) },
            onCancelPremove = { cancelPremoveFromUi() },
            onPrepareSmartPremove = { startSmartPremoveFromUi(userInitiated = true) }
        )
    )

    @Volatile
    private var currentPrefs: OverlayPreferences = OverlayPreferences()
    @Volatile private var lastBoard: ChessBoard? = null
    @Volatile private var lastAnalysis: AnalysisResult = AnalysisResult()
    @Volatile private var lastFen: String = ""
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
    private var isTimeScrambleMode: Boolean = false
    private var gameInitialClockSec: Int = 0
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
    private val webMoveHandler = Handler(Looper.getMainLooper())
    private val webMoveCallbackToken = Any()
    private var lastArrowTapAtMs: Long = 0L
    @Volatile private var lastSiteBoardRect: Rect? = null
    @Volatile private var lastSiteBoardFlipped: Boolean = false
    @Volatile private var lastActualPlayerIsWhite: Boolean = true
    private var botJob: Job? = null
    private var playNowJob: Job? = null
    private val botSession = BotGameSession()
    private val premoveSession = PremoveSession()
    private var smartPremoveJob: Job? = null
    private var premoveDebounceJob: Job? = null
    private var manualSuggestionJob: Job? = null
    private var premoveWatchJob: Job? = null
    private var lastSmartPreparedPositionKey: String? = null
    private var lastSuggestionPositionKey: String? = null
    private var lastPremovePlanSummary: String = ""
    private var lastPremoveUiSignature: String = ""
    private val botClockFlow = MutableStateFlow(BotClockUiState())
    private val botDelayProgressFlow = MutableStateFlow(0f)
    private var rootContainerRef: FrameLayout? = null
    @Volatile private var isDestroyed = false
    private var myClockMs: Long = -1L
    private var lastClockHudUpdateAtMs: Long = 0L
    private var lastHudAnalysisSignature: String = ""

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
        val initialUiLanguageBn = studioSp.getBoolean("ui_language_bn", false)
        val initialCustomProfiles = BotProfiles.loadCustom(studioSp)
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
            rootRefresh144 = rootRefresh144,
            uiLanguageBn = initialUiLanguageBn,
            customBotProfiles = initialCustomProfiles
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
        val startUrl = sanitizeChessUrl(intent.getStringExtra(EXTRA_START_URL) ?: savedUrl)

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
                useWideViewPort = true
                loadWithOverviewMode = true
                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                mediaPlaybackRequiresUserGesture = false
            }
            CookieManager.getInstance().setAcceptCookie(true)
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
            addJavascriptInterface(MaiaJsBridge(), "MaiaBridge")
            webChromeClient = WebChromeClient()
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                    val target = request?.url?.toString() ?: return true
                    if (isAllowedChessUrl(target)) return false
                    handleExternalNavigation(target)
                    return true
                }

                @Deprecated("Deprecated in Java")
                override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
                    val target = url ?: return true
                    if (isAllowedChessUrl(target)) return false
                    handleExternalNavigation(target)
                    return true
                }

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
                    if (!isAllowedChessUrl(url)) {
                        view?.stopLoading()
                        view?.loadUrl(URL_CHESS_COM)
                        return
                    }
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

        rootContainerRef = rootContainer
        arrowCanvas = WebBoardArrowView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            isClickable = false
            isFocusable = false
            onArrowTap = { move ->
                cancelBotTimerOnly()
                executeMoveOnWebBoard(move, BotMoveOrigin.ARROW_TAP)
            }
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
                        clockFlow = botClockFlow,
                        delayProgressFlow = botDelayProgressFlow,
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
                        onToggleAutoMatchElo = { toggleAutoMatchElo() },
                        onSelectOppEloOffset = { offset -> setOppEloOffset(offset) },
                        onApplyOppAutoElo = { applyOpponentAutoElo() },
                        onSelectSpeed = { selectSpeedPreset(it) },
                        onToggleTurnOverride = {
                            if (hudState.botEnabled) pauseBot("Paused: Manual turn override")
                            cycleTurnOverride()
                        },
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
                            botSession.clearDispatchCooldown()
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
                        onOpacityChange = { op ->
                            currentPrefs = currentPrefs.copy(arrowOpacity = op)
                            hudState = hudState.copy(prefs = currentPrefs)
                            pushCanvasState()
                        },
                        onOpacityCommit = {
                            lifecycleScope.launch { prefsRepo.setArrowOpacity(currentPrefs.arrowOpacity) }
                        },
                        onTogglePref = { updater ->
                            val before = currentPrefs
                            val updated = updater(before)
                            currentPrefs = updated
                            hudState = hudState.copy(prefs = updated)
                            persistVisibilityAndRedraw()
                            val keepScreenChanged = before.keepScreenOnMode != updated.keepScreenOnMode
                            val premoveChanged = before.premoveMode != updated.premoveMode ||
                                before.premoveMaxPredictions != updated.premoveMaxPredictions ||
                                before.premoveMinConfidencePct != updated.premoveMinConfidencePct ||
                                before.premoveResponseDelayMs != updated.premoveResponseDelayMs
                            if (keepScreenChanged) {
                                lifecycleScope.launch { prefsRepo.setKeepScreenOnMode(updated.keepScreenOnMode) }
                                applyKeepScreenOn()
                            }
                            if (premoveChanged) {
                                lifecycleScope.launch {
                                    prefsRepo.setPremoveConfig(
                                        updated.premoveMode,
                                        updated.premoveMaxPredictions,
                                        updated.premoveMinConfidencePct,
                                        updated.premoveResponseDelayMs
                                    )
                                }
                                onPremovePreferencesChanged(before, updated)
                            }
                            val engineChanged = before.maiaHumanLookahead != updated.maiaHumanLookahead ||
                                before.maiaProOpponentLock != updated.maiaProOpponentLock ||
                                before.maiaLookaheadCandidates != updated.maiaLookaheadCandidates ||
                                before.maiaLookaheadPolicyPct != updated.maiaLookaheadPolicyPct ||
                                before.maiaValueScoring != updated.maiaValueScoring ||
                                before.blunderShieldEnabled != updated.blunderShieldEnabled
                            if (engineChanged) restartBotTurnWithCurrentSettings(reanalyze = true)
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
                            if (hudState.botEnabled) pauseBot("Paused: Game Review open")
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
                        onToggleLanguage = { toggleUiLanguage() },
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
                        onToggleRootRefresh144 = { toggleRootRefresh144() },
                        onToggleBot = { toggleBotEnabled() },
                        onToggleBotPause = { toggleBotPause() },
                        onOpenBotSettings = { openBotSettings() },
                        onSelectBotPlayMode = { mode ->
                            updateBotPrefs { it.copy(botPlayMode = mode) }
                            restartBotTurnWithCurrentSettings(reanalyze = false)
                        },
                        onSelectBotEngineStyle = { style ->
                            updateBotPrefs { it.copy(botEngineStyle = style) }
                            restartBotTurnWithCurrentSettings(reanalyze = false)
                        },
                        onBotDelayChange = { delayMs ->
                            updateBotPrefs(persist = false) { it.copy(botMoveDelayMs = delayMs) }
                        },
                        onBotDelayCommit = {
                            persistBotPrefs()
                            restartBotTurnWithCurrentSettings(reanalyze = false)
                        },
                        onToggleBotBlunderGuard = {
                            updateBotPrefs { it.copy(botBlunderGuard = !it.botBlunderGuard) }
                            restartBotTurnWithCurrentSettings(reanalyze = true)
                        },
                        onToggleBotHumanVariation = {
                            updateBotPrefs { it.copy(botHumanVariation = !it.botHumanVariation) }
                            restartBotTurnWithCurrentSettings(reanalyze = false)
                        },
                        onToggleBotAutoStartNewGame = {
                            updateBotPrefs { it.copy(botAutoStartNewGame = !it.botAutoStartNewGame) }
                        },
                        onPlayBestMoveNow = { playBestMoveNow() },
                        onToggleBulletTurbo = { toggleBulletTurbo() },
                        onToggleBotHumanEnhance = {
                            updateBotPrefs { it.copy(botHumanEnhance = !it.botHumanEnhance) }
                            restartBotTurnWithCurrentSettings(reanalyze = true)
                        },
                        onToggleBotInstantAnim = {
                            updateBotPrefs { it.copy(botInstantMoveAnim = !it.botInstantMoveAnim) }
                            restartBotTurnWithCurrentSettings(reanalyze = false)
                        },
                        onToggleBotOpeningBook = {
                            updateBotPrefs { it.copy(botOpeningBookEnabled = !it.botOpeningBookEnabled) }
                            restartBotTurnWithCurrentSettings(reanalyze = false)
                        },
                        onToggleBotHumanTimeManagement = {
                            updateBotPrefs { it.copy(botHumanTimeManagement = !it.botHumanTimeManagement) }
                            restartBotTurnWithCurrentSettings(reanalyze = false)
                        },
                        onApplyBotPreset = { presetId -> applyBotPreset(presetId) },
                        onSaveCustomBotPreset = { name -> saveCustomBotPreset(name) },
                        onDeleteCustomBotPreset = { presetId -> deleteCustomBotPreset(presetId) },
                        onResetBotSettings = { resetBotSettingsToDefault() }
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
        applyKeepScreenOn()
        startPremoveWatchLoop()

        lifecycleScope.launch(Dispatchers.Default) { OpeningBook.prewarm() }
        lifecycleScope.launch {
            currentPrefs = prefsRepo.preferencesFlow.first()
            hudState = hudState.copy(prefs = currentPrefs)
            applyKeepScreenOn()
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
                applyKeepScreenOn()
            }
        }

        lifecycleScope.launch {
            engineCoordinator.analysisResult.collect { res ->
                val matchesBoard = res.fen.isEmpty() || res.fen == lastFen
                if (matchesBoard) lastAnalysis = res
                val signature = listOf(
                    res.fen, res.isAnalyzing, res.stageOneReady,
                    res.maiaTopMoves.joinToString(",") { "${it.move.toUci()}:${it.tagText}:${it.centipawns}" },
                    res.maia2?.move?.toUci(), res.evalWhiteCp, res.evalWhiteMate,
                    res.blunderMoves.size, res.maiaMoveWinProbs.hashCode(), res.maiaContinuationLine
                ).joinToString("|")
                if (matchesBoard && signature != lastHudAnalysisSignature) {
                    lastHudAnalysisSignature = signature
                    handleIncomingEvaluation(res)
                    pushCanvasState()
                    updateHudFromAnalysis(res)
                }
                maybeAutoPlay(res)
                if (!res.isAnalyzing) maybeScheduleAutoPremove()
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
            threatHex = sp.getString("threat", "#EF4444") ?: "#EF4444"
        )
    }

    private fun updateArrowPalette(updated: ArrowColorPalette) {
        arrowPalette = updated
        getSharedPreferences("maia_arrow_palette", Context.MODE_PRIVATE).edit()
            .putString("maia1", updated.maia1Hex)
            .putString("maia2", updated.maia2Hex)
            .putString("maia3", updated.maia3Hex)
            .putString("threat", updated.threatHex)
            .apply()
        hudState = hudState.copy(palette = updated)
        pushCanvasState()
    }

    private fun handleIncomingEvaluation(res: AnalysisResult) {
        if (res.isAnalyzing) return
        val mateVal = res.evalWhiteMate
        val cpVal = res.evalWhiteCp
        val newCp = when {
            mateVal != null -> if (mateVal > 0) 1500 else -1500
            cpVal != null -> cpVal
            else -> return
        }

        val targetSq = lastMoveToSquare
        if (pendingBadgeEval && targetSq != null && (pendingBadgeFen.isEmpty() || res.fen == pendingBadgeFen)) {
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
                targetSquare = targetSq,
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
            prevBestMoveUci = res.maiaTopMoves.firstOrNull()?.move?.toUci() ?: res.maia1?.move?.toUci()
            val bestMove = res.maiaTopMoves.firstOrNull()?.move ?: res.maia1?.move
            val altMove = res.maiaTopMoves.drop(1).firstOrNull { it.move != bestMove }?.move
            val bestWhiteCp = bestMove?.let { res.maiaMoveEvalWhiteCp[it] } ?: res.evalWhiteCp
            val altWhiteCp = altMove?.let { res.maiaMoveEvalWhiteCp[it] }
            prevSecondBestGapPct = if (bestWhiteCp != null && altWhiteCp != null) {
                abs(gameReview.whiteWinProbability(bestWhiteCp) - gameReview.whiteWinProbability(altWhiteCp))
            } else {
                0f
            }
        }
    }

    private fun formatCandidateEval(cp: Int?): String? {
        return cp?.let { String.format(java.util.Locale.US, "%+.1f", it / 100.0) }
    }

    private fun buildPreMovePreviews(res: AnalysisResult): Pair<List<PreMovePreviewItem>, String?> {
        val list = ArrayList<PreMovePreviewItem>(3)
        val board = lastBoard
        fun formatMoveSan(mv: Move): String =
            if (board != null) BoardInsightsAnalyzer.moveToSan(board, mv) else mv.toUci()

        val maiaTop = res.maiaTopMoves.take(3)
        if (maiaTop.isEmpty()) return emptyList<PreMovePreviewItem>() to null

        val maia1 = maiaTop.first()
        val maia1BlunderReason = res.blunderMoves[maia1.move]
        val safeAltMaia = maiaTop.drop(1).firstOrNull { it.move !in res.blunderMoves }
        val mateCount = res.evalWhiteMate
        val safetyNote = when {
            mateCount != null && abs(mateCount) <= 4 -> "👑 Mate in ${abs(mateCount)}"
            maia1BlunderReason != null -> {
                val altText = safeAltMaia?.let { " • Safe: ${formatMoveSan(it.move)}" } ?: ""
                "⛔ Avoid ${formatMoveSan(maia1.move)} ($maia1BlunderReason)$altText"
            }
            res.dualEloAgreedOnTop -> "✓ Dual-ELO Consensus"
            else -> null
        }

        val maiaColors = listOf(arrowPalette.maia1Hex, arrowPalette.maia2Hex, arrowPalette.maia3Hex)
        val hasAnyBlunder = maiaTop.any { it.move in res.blunderMoves }
        val ordered = maiaTop.mapIndexed { idx, rec -> idx to rec }
            .sortedBy { (_, rec) -> if (rec.move in res.blunderMoves) 1 else 0 }
        var safeAssigned = false

        for ((origIdx, rec) in ordered) {
            val isBlunder = res.blunderMoves[rec.move] != null
            val isTopSafe = !isBlunder && !safeAssigned
            if (isTopSafe) safeAssigned = true
            val winProb = if (currentPrefs.maiaValueScoring) res.maiaMoveWinProbs[rec.move] else null
            val valueLabel = if (currentPrefs.maiaValueScoring) formatCandidateEval(res.maiaMoveEvalWhiteCp[rec.move]) else null
            val evalLabel = valueLabel ?: rec.tagText
            val barFraction = winProb ?: (rec.probability ?: 0.2f)
            val tier = when {
                isBlunder -> MoveBadgeTier.BLUNDER
                rec.mateIn == 1 -> MoveBadgeTier.BEST
                isTopSafe && hasAnyBlunder -> MoveBadgeTier.BEST
                origIdx == 0 -> MoveBadgeTier.EXCELLENT
                else -> MoveBadgeTier.GOOD
            }
            val colHex = when {
                isBlunder -> "#EF4444"
                isTopSafe && hasAnyBlunder -> "#10B981"
                else -> maiaColors[origIdx.coerceAtMost(2)]
            }
            val badgeLabel = rec.elo?.toString() ?: if (origIdx == 0) currentPrefs.maiaElo1.toString() else "Alt"
            list.add(
                PreMovePreviewItem(
                    uci = rec.move.toUci(),
                    tier = tier,
                    evalLabel = evalLabel,
                    accentHex = colHex,
                    ratingBadge = badgeLabel,
                    sanMove = formatMoveSan(rec.move),
                    probFraction = barFraction.coerceIn(0.05f, 1.0f),
                    isBlunder = isBlunder,
                    blunderReason = res.blunderMoves[rec.move],
                    isConsensus = (origIdx == 0 && res.dualEloAgreedOnTop && !isBlunder),
                    isTopChoice = (!isBlunder && rec.move == maia1.move),
                    isRecommendedSafe = isTopSafe
                )
            )
        }
        return list to safetyNote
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
        val lineText = when {
            !res.maiaContinuationLine.isNullOrBlank() -> "Maia: ${res.maiaContinuationLine}"
            res.pvLine.size >= 2 -> "Maia: ${res.pvLine.take(3).joinToString(" → ")}"
            else -> null
        }
        val engLabel = if (engineCoordinator.isMaiaLoaded) "Maia-3 Neural" else "Maia Model Needed"
        val hasFreshEval = res.evalWhiteCp != null || res.evalWhiteMate != null
        val nextEvalScore = if (hasFreshEval || lastFen.isEmpty()) formatEvalText(res) else hudState.evalScore
        val nextWhiteWinPct = if (hasFreshEval || lastFen.isEmpty()) computeWhiteWinPct(res.evalWhiteCp, res.evalWhiteMate) else hudState.whiteWinPct
        val nextWdl = res.maiaWdl ?: if (hasFreshEval || lastFen.isEmpty()) {
            BoardInsightsAnalyzer.computeWdl(res.evalWhiteCp, res.evalWhiteMate)
        } else {
            hudState.wdlProbs
        }
        val insightNote = when {
            res.blunderShieldTriggered && res.shieldReason != null -> {
                val from = res.shieldedMaiaMove?.toUci() ?: "top"
                val to = res.maia1?.move?.toUci() ?: "safe"
                "Maia Guard: $from → $to (${res.shieldReason})"
            }
            res.dualEloAgreedOnTop && res.maiaTopMoves.isNotEmpty() -> "Dual-ELO Agreed"
            else -> null
        }
        hudState = hudState.copy(
            engineStatusLabel = engLabel,
            maiaDiagnostics = engineCoordinator.getMaiaDiagnostics(),
            evalScore = nextEvalScore,
            whiteWinPct = nextWhiteWinPct,
            wdlProbs = nextWdl,
            maiaInsightNote = insightNote,
            accuracyPct = summary.estimatedAccuracyPct,
            moveCount = summary.moveCount,
            reviewSummary = summary,
            lastBadge = activeMoveBadge,
            preMovePreviews = previews,
            safetyGuardNote = safetyNote,
            mateBanner = mateText,
            continuationLine = lineText
        )
    }

    private fun pushCanvasState() {
        val board = lastBoard
        val maiaThreatCandidate = lastAnalysis.threatMove
        val maiaThreat: ImmediateThreat? = if (immediateThreat == null && board != null && maiaThreatCandidate != null) {
            val topMove = lastAnalysis.maiaTopMoves.firstOrNull { it.move !in lastAnalysis.blunderMoves }?.move
                ?: lastAnalysis.maiaTopMoves.firstOrNull()?.move
            val afterOur = topMove?.let { mv -> runCatching { board.applyMove(mv) }.getOrNull() }
            val threat = maiaThreatCandidate
            if (afterOur != null) {
                val victim = afterOur.pieceAtIndex(threat.to.index)
                val legalReply = MoveGenerator.generateLegalMoves(afterOur).any { it.from == threat.from && it.to == threat.to }
                if (legalReply && victim != null && victim.color == board.sideToMove) {
                    val see = TacticalScanner.computeStaticExchangeGain(afterOur, threat.to, afterOur.sideToMove.opposite())
                    if (see >= 2) ImmediateThreat(threat, see, isMateThreat = false) else null
                } else null
            } else null
        } else null

        val effectiveThreat: ImmediateThreat? = immediateThreat ?: maiaThreat
        val combinedDanger = if (effectiveThreat != null && dangerPieces.none { it.squareIdx == effectiveThreat.move.to.index }) {
            dangerPieces + HangingPieceInfo(effectiveThreat.move.to.index, effectiveThreat.gainPawns.coerceAtMost(9), true)
        } else {
            dangerPieces
        }

        val trap = activeOpeningTrap
        val (alertText, alertKind) = when {
            hudState.mateBanner != null -> hudState.mateBanner to 1
            trap != null && trap.isDefense -> "⚠ ${trap.name}: ${trap.hint}" to 4
            trap != null && !trap.isDefense -> "🎯 ${trap.name}: ${trap.hint}" to 5
            hudState.opponentBlunderBanner != null -> hudState.opponentBlunderBanner to 2
            hudState.safetyGuardNote?.let { it.startsWith("⛔") || it.startsWith("⚠") } == true -> hudState.safetyGuardNote to 3
            else -> null to 0
        }
        arrowCanvas.isTimeScramble = isTimeScrambleMode
        arrowCanvas.updateVisualState(
            res = lastAnalysis,
            p = currentPrefs,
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
            hasMaiaInsight = hudState.maiaInsightNote != null,
            showOnBoardTelemetryHud = hudState.showOnBoardTelemetryHud,
            whiteKingSq = lastBoard?.findKing(com.maiavision.chess.Color.WHITE),
            blackKingSq = lastBoard?.findKing(com.maiavision.chess.Color.BLACK),
            premoveArrow = premoveSession.blackArrowMove()
        )
    }

    private fun resetForNewGame() {
        forceResetPremoveTracking()
        botJob?.cancel()
        botJob = null
        playNowJob?.cancel()
        playNowJob = null
        botSession.cancelPendingTurn()
        botDelayProgressFlow.value = 0f
        if (hudState.botEnabled && !currentPrefs.botAutoStartNewGame) {
            pauseBot("Paused: New game detected")
        }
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
            maiaInsightNote = null,
            boardInsights = BoardInsights(),
            wdlProbs = WdlProbs(),
            evalScore = "0.0",
            whiteWinPct = 50,
            reviewSummary = gameReview.summary()
        )
        syncPremoveUi(force = true)
        pushCanvasState()
    }

    private fun resetStateAndLoad(url: String) {
        forceResetPremoveTracking()
        val safeUrl = sanitizeChessUrl(url)
        if (hudState.botEnabled) pauseBot("Paused: Site changed")
        botSession.clearDispatchCooldown()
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
            maiaInsightNote = null,
            isPanelOpen = false,
            isReviewOpen = false,
            isChangelogOpen = false
        )
        syncPremoveUi(force = true)
        arrowCanvas.resetEvalBar()
        lowClockAlerted = false
        lastMateAlertFen = ""
        lastDangerAlertFen = ""
        getSharedPreferences("maia_studio_lite", Context.MODE_PRIVATE).edit().putString("last_url", safeUrl).apply()
        webView.loadUrl(safeUrl)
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
        lastFen = effective.toFen()
        botSession.invalidateTurn(clearPendingMove = true)
        hangingPieces = TacticalScanner.findHangingOpponentPieces(effective)
        dangerPieces = TacticalScanner.findDangerFriendlyPieces(effective)
        immediateThreat = TacticalScanner.findImmediateOpponentThreat(effective)
        activeOpeningTrap = OpeningTrapBook.detect(effective, gameReview.summary().moveCount)
        tacticalMotifs = TacticalScanner.findTacticalMotifs(effective)
        updateArrowCanvasVisibility()
        pushCanvasState()
        engineCoordinator.analyzePosition(effective, historyBuffer.toList(), analysisPrefsForCurrentMode(), opponentRating = hudState.opponentRating, isTimeScramble = isTimeScrambleMode)
    }

    private fun selectSpeedPreset(preset: SpeedPreset) {
        currentPrefs = currentPrefs.copy(
            speedPreset = preset,
            pollingIntervalMs = if (preset != SpeedPreset.AUTO) preset.pollingMs else currentPrefs.pollingIntervalMs
        )
        hudState = hudState.copy(prefs = currentPrefs)
        lifecycleScope.launch { prefsRepo.setSpeedPreset(preset) }
        reanalyzeCurrentPosition()
    }

    private fun applyAutoTimeControl(clockMs: Long) {
        val clockSec = ((clockMs + 999L) / 1000L).toInt().coerceAtLeast(0)
        val prevScramble = isTimeScrambleMode
        isTimeScrambleMode = clockMs in 1..20000
        if (clockMs in 1..20000 && !lowClockAlerted) {
            lowClockAlerted = true
            triggerSubtleAlertHaptic()
        } else if (clockMs > 25000) {
            lowClockAlerted = false
        }
        if (clockMs <= 0L) return

        if (gameInitialClockSec == 0 || (gameReview.getUciMoves().size <= 2 && clockSec > gameInitialClockSec)) {
            gameInitialClockSec = clockSec
        }

        val refClock = gameInitialClockSec.coerceAtLeast(clockSec)
        val tcName = when {
            refClock <= 135 -> "Bullet"
            refClock <= 450 -> "Blitz"
            else -> "Rapid"
        }
        val displayTc = if (clockMs in 1..30000) "$tcName ⚡" else tcName
        val tcChanged = hudState.detectedTimeControl != displayTc
        if (tcChanged) {
            hudState = hudState.copy(detectedTimeControl = displayTc)
        }

        if (currentPrefs.speedPreset == SpeedPreset.AUTO && (tcChanged || (prevScramble != isTimeScrambleMode && hudState.botEnabled))) {
            val targetSlot = when (tcName) {
                "Bullet" -> MaiaModelSlot.FAST
                "Rapid" -> MaiaModelSlot.PRO
                else -> MaiaModelSlot.BALANCED
            }
            if (autoSwitchModelByTc && !manualSlotPinnedThisGame && gameReview.getUciMoves().size <= 2 &&
                engineCoordinator.activeModelSlot != targetSlot && modelManager.getSlotFile(targetSlot) != null
            ) {
                switchToSlot(targetSlot, silent = true)
            }
        }
        if (prevScramble != isTimeScrambleMode && hudState.botEnabled) {
            reanalyzeCurrentPosition()
        }
    }

    private fun saveElosAndReanalyze() {
        lifecycleScope.launch { prefsRepo.setMaiaElos(currentPrefs.maiaElo1, currentPrefs.maiaElo2) }
        reanalyzeCurrentPosition()
    }

    private var visibilityPrefsSaveJob: Job? = null

    private fun persistVisibilityAndRedraw() {
        pushCanvasState()
        val snapshot = currentPrefs
        visibilityPrefsSaveJob?.cancel()
        visibilityPrefsSaveJob = lifecycleScope.launch {
            prefsRepo.setArrowVisibility(
                showMaia1 = snapshot.showMaia1,
                showMaia2 = snapshot.showMaia2,
                showEvalTags = snapshot.showEvalTags,
                showEvalBar = snapshot.showEvalBar,
                showThreatArrow = snapshot.showThreatArrow,
                showHangingPieces = snapshot.showHangingPieces,
                stealthDotMode = snapshot.stealthDotMode,
                blunderVibrationEnabled = snapshot.blunderVibrationEnabled,
                blunderShieldEnabled = snapshot.blunderShieldEnabled,
                maiaHumanLookahead = snapshot.maiaHumanLookahead,
                maiaProOpponentLock = snapshot.maiaProOpponentLock,
                maiaLookaheadCandidates = snapshot.maiaLookaheadCandidates,
                maiaLookaheadPolicyPct = snapshot.maiaLookaheadPolicyPct,
                maiaValueScoring = snapshot.maiaValueScoring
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
        if (hudState.botEnabled) pauseBot("Paused: Browsing move history")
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

    private fun botUiText(en: String, bn: String): String = if (hudState.uiLanguageBn) bn else en

    private fun executeMoveOnWebBoard(
        move: Move,
        origin: BotMoveOrigin,
        forceNative: Boolean = false
    ): Boolean {
        val board = lastBoard ?: return false
        val positionFen = board.toFen()
        val now = SystemClock.uptimeMillis()
        if (origin == BotMoveOrigin.ARROW_TAP && now - lastArrowTapAtMs < 450L) return false
        if (!botSession.canDispatch(positionFen, now, 350L)) return false

        val matchingLegalMoves = MoveGenerator.generateLegalMoves(board).filter {
            it.from == move.from && it.to == move.to
        }
        if (matchingLegalMoves.isEmpty()) {
            if (origin == BotMoveOrigin.ARROW_TAP) {
                Toast.makeText(this, "Move ${move.toUci()} is not available now", Toast.LENGTH_SHORT).show()
            }
            return false
        }

        val resolvedMove = matchingLegalMoves.firstOrNull { it.promotion == move.promotion }
            ?: matchingLegalMoves.first()
        val promotionChar = resolvedMove.promotion?.promoChar?.toString() ?: ""

        if (origin == BotMoveOrigin.ARROW_TAP) {
            lastArrowTapAtMs = now
            triggerSubtleAlertHaptic()
            botSession.clearPendingMove()
        }
        botSession.recordDispatch(
            positionFen,
            now,
            if (origin == BotMoveOrigin.BOT) resolvedMove.toUci() else null
        )

        if (forceNative) {
            return performNativeBoardDrag(resolvedMove, promotionChar)
        }

        val fromAlg = resolvedMove.from.toAlgebraic()
        val toAlg = resolvedMove.to.toAlgebraic()
        val animateFlag = if (origin == BotMoveOrigin.BOT && (currentPrefs.botInstantMoveAnim || currentPrefs.bulletTurboMode)) "false" else "true"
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
                  var payload = Object.assign({}, found, { animate: $animateFlag, userGenerated: true });
                  if (found.promotion || promo) payload.promotion = promo || 'q';
                  g.move(payload);
                  return 'api-ok';
                }
                return 'fallback';
              } catch (e) { return 'fallback'; }
            })();
        """.trimIndent()

        webView.evaluateJavascript(js) { result ->
            if (isDestroyed) return@evaluateJavascript
            if (result?.trim('"') != "api-ok") {
                performNativeBoardDrag(resolvedMove, promotionChar)
            } else {
                webMoveHandler.postAtTime(
                    Runnable { if (!isDestroyed) afterWebMoveDispatched(promotionChar) },
                    webMoveCallbackToken,
                    SystemClock.uptimeMillis() + 180L
                )
            }
        }
        return true
    }

    private fun performNativeBoardDrag(move: Move, promotionChar: String): Boolean {
        val rect = lastSiteBoardRect ?: return false
        if (rect.width() < 80 || rect.height() < 80) return false
        val sqW = rect.width() / 8f
        val sqH = rect.height() / 8f
        val (fromRow, fromCol) = ChessBoard.squareToVisualRowCol(move.from, lastSiteBoardFlipped)
        val (toRow, toCol) = ChessBoard.squareToVisualRowCol(move.to, lastSiteBoardFlipped)
        val sx = rect.left + (fromCol + 0.5f) * sqW
        val sy = rect.top + (fromRow + 0.5f) * sqH
        val ex = rect.left + (toCol + 0.5f) * sqW
        val ey = rect.top + (toRow + 0.5f) * sqH
        val downTime = SystemClock.uptimeMillis()

        dispatchWebTouch(MotionEvent.ACTION_DOWN, sx, sy, downTime)
        for (step in 1..5) {
            val fraction = step / 6f
            webMoveHandler.postAtTime(
                Runnable {
                    if (!isDestroyed) {
                        dispatchWebTouch(
                            MotionEvent.ACTION_MOVE,
                            sx + (ex - sx) * fraction,
                            sy + (ey - sy) * fraction,
                            downTime
                        )
                    }
                },
                webMoveCallbackToken,
                downTime + step * 20L
            )
        }
        webMoveHandler.postAtTime(
            Runnable {
                if (isDestroyed) return@Runnable
                dispatchWebTouch(MotionEvent.ACTION_UP, ex, ey, downTime)
                webMoveHandler.postAtTime(
                    Runnable { if (!isDestroyed) afterWebMoveDispatched(promotionChar) },
                    webMoveCallbackToken,
                    SystemClock.uptimeMillis() + 180L
                )
            },
            webMoveCallbackToken,
            downTime + 130L
        )
        return true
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
                  var piece = document.querySelector('#promotion-choice piece.$role, .promotion-choice piece.$role, .promotion-choice .$role');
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

    private fun updateBotPrefs(
        persist: Boolean = true,
        markCustom: Boolean = true,
        updater: (OverlayPreferences) -> OverlayPreferences
    ) {
        currentPrefs = updater(currentPrefs)
        hudState = hudState.copy(
            prefs = currentPrefs,
            activeBotPresetId = if (markCustom) "" else hudState.activeBotPresetId
        )
        if (persist) persistBotPrefs()
    }

    private var botPrefsSaveJob: Job? = null

    private fun persistBotPrefs() {
        val snapshot = currentPrefs
        botPrefsSaveJob?.cancel()
        botPrefsSaveJob = lifecycleScope.launch {
            prefsRepo.applyFullBotConfig(snapshot)
        }
    }

    /**
     * Applies Human/Bot setting changes to the live turn immediately instead of leaving an already
     * running delay coroutine or stale cached analysis in control.
     */
    private fun restartBotTurnWithCurrentSettings(reanalyze: Boolean) {
        if (reanalyze && (premoveSession.currentPhase() == PremovePhase.PREPARING || premoveSession.currentPhase() == PremovePhase.ARMED_SMART)) {
            smartPremoveJob?.cancel()
            premoveSession.forceReset()
            lastSmartPreparedPositionKey = null
            lastPremovePlanSummary = ""
            syncPremoveUi(force = true)
        }
        val shouldContinue = hudState.botEnabled && !hudState.botPaused
        playNowJob?.cancel()
        playNowJob = null
        cancelBotTimerOnly()
        if (reanalyze) {
            lastAnalysis = lastAnalysis.copy(isAnalyzing = true)
            reanalyzeCurrentPosition()
        }
        if (shouldContinue) {
            botSession.startTurn(SystemClock.uptimeMillis(), analyzing = true)
            hudState = hudState.copy(
                botStatus = "ANALYZING",
                botStatusDetail = botUiText("Settings applied — updating turn...", "সেটিংস প্রয়োগ হয়েছে — চাল হালনাগাদ হচ্ছে...")
            )
            if (!reanalyze) maybeAutoPlay(lastAnalysis)
        }
    }

    private fun toggleBotEnabled() {
        setBotEnabled(!hudState.botEnabled)
    }

    private fun toggleBulletTurbo() {
        val enabling = !currentPrefs.bulletTurboMode
        if (enabling) {
            updateBotPrefs(markCustom = false) {
                it.copy(
                    bulletTurboMode = true,
                    speedPreset = SpeedPreset.BULLET,
                    pollingIntervalMs = SpeedPreset.BULLET.pollingMs,
                    botMoveDelayMs = minOf(it.botMoveDelayMs, 100),
                    botInstantMoveAnim = true
                )
            }
            hudState = hudState.copy(activeBotPresetId = "bullet_turbo")
            lifecycleScope.launch { prefsRepo.setSpeedPreset(SpeedPreset.BULLET) }
        } else {
            updateBotPrefs { it.copy(bulletTurboMode = false) }
        }
        restartBotTurnWithCurrentSettings(reanalyze = true)
    }

    private fun setBotEnabled(enabled: Boolean) {
        botJob?.cancel()
        botJob = null
        val now = SystemClock.uptimeMillis()
        if (!enabled) {
            premoveSession.forceReset()
            smartPremoveJob?.cancel()
            lastPremovePlanSummary = ""
            botSession.invalidateTurn(clearPendingMove = true)
            botDelayProgressFlow.value = 0f
            hudState = hudState.copy(
                botEnabled = false,
                botPaused = false,
                botStatus = "OFF",
                botStatusDetail = botUiText("Bot stopped", "বট বন্ধ আছে")
            )
            applyKeepScreenOn()
            syncPremoveUi(force = true)
            return
        }
        botSession.startTurn(now, analyzing = true)
        botDelayProgressFlow.value = 0f
        hudState = hudState.copy(
            botEnabled = true,
            botPaused = false,
            botStatus = "ANALYZING",
            botStatusDetail = botUiText("Preparing board and engine...", "বোর্ড ও ইঞ্জিন প্রস্তুত হচ্ছে...")
        )
        applyKeepScreenOn()
        reanalyzeCurrentPosition()
        maybeAutoPlay(lastAnalysis)
    }

    private fun cancelBotTimerOnly() {
        botJob?.cancel()
        botJob = null
        botSession.invalidateTurn(clearPendingMove = false)
        botDelayProgressFlow.value = 0f
    }

    private fun pauseBot(reason: String) {
        botJob?.cancel()
        botJob = null
        smartPremoveJob?.cancel()
        premoveSession.forceReset()
        lastPremovePlanSummary = ""
        botSession.invalidateTurn(clearPendingMove = true)
        botDelayProgressFlow.value = 0f
        if (hudState.botEnabled) {
            hudState = hudState.copy(
                botPaused = true,
                botStatus = "PAUSED",
                botStatusDetail = reason
            )
        }
        applyKeepScreenOn()
        syncPremoveUi(force = true)
    }

    private fun toggleBotPause() {
        if (!hudState.botEnabled) {
            setBotEnabled(true)
            return
        }
        if (hudState.botPaused) {
            botJob?.cancel()
            botJob = null
            botSession.startTurn(SystemClock.uptimeMillis(), analyzing = true)
            botDelayProgressFlow.value = 0f
            hudState = hudState.copy(
                botPaused = false,
                botStatus = "ANALYZING",
                botStatusDetail = botUiText("Resuming...", "আবার শুরু হচ্ছে...")
            )
            applyKeepScreenOn()
            reanalyzeCurrentPosition()
            maybeAutoPlay(lastAnalysis)
        } else {
            pauseBot(botUiText("Paused by user", "ব্যবহারকারী বিরতি দিয়েছেন"))
        }
    }

    private fun openBotSettings() {
        hudState = hudState.copy(
            isPanelOpen = true,
            isReviewOpen = false,
            botSettingsRequestTick = hudState.botSettingsRequestTick + 1
        )
    }

    private fun analysisHasSourceForStyle(board: ChessBoard, res: AnalysisResult): Boolean {
        if (res.fen != board.toFen()) return false
        val legal = MoveGenerator.generateLegalMoves(board)
        fun legalMatch(m: Move?) = m != null && legal.any { it == m || (it.from == m.from && it.to == m.to) }
        return res.maiaTopMoves.any { legalMatch(it.move) } || legalMatch(res.maia1?.move) || legalMatch(res.maia2?.move)
    }

    private fun playBestMoveNow() {
        if (premoveSession.suppressesNormalAutoPlay()) {
            Toast.makeText(this, botUiText("Site premove is still syncing — wait for turn update", "সাইটের প্রিমুভ সিঙ্ক হচ্ছে — অপেক্ষা করুন"), Toast.LENGTH_SHORT).show()
            return
        }
        val board = lastBoard ?: run {
            Toast.makeText(this, botUiText("Board is not ready yet", "বোর্ড এখনো প্রস্তুত নয়"), Toast.LENGTH_SHORT).show()
            return
        }
        val positionKey = board.toFen()
        val now = SystemClock.uptimeMillis()
        if (!botSession.canDispatch(positionKey, now, 2500L)) {
            Toast.makeText(this, botUiText("Previous move is still syncing...", "আগের চালটি এখনো সিঙ্ক হচ্ছে..."), Toast.LENGTH_SHORT).show()
            return
        }
        playNowJob?.cancel()

        fun tryPlayReady(res: AnalysisResult): Boolean {
            val current = lastBoard ?: return false
            if (current.toFen() != positionKey || res.fen != positionKey || res.isAnalyzing) return false
            if (!isBotAnalysisReadyForMove(current, res) || !analysisHasSourceForStyle(current, res)) return false
            val selected = BotMoveSelector.selectMove(
                board = current,
                analysis = res,
                style = currentPrefs.botEngineStyle,
                blunderGuard = currentPrefs.botBlunderGuard,
                humanVariation = false,
                humanEnhance = currentPrefs.botHumanEnhance
            ) ?: return false
            cancelBotTimerOnly()
            val ok = executeMoveOnWebBoard(selected, BotMoveOrigin.BOT, forceNative = false)
            if (ok) {
                botDelayProgressFlow.value = 1f
                hudState = hudState.copy(
                    botStatus = "MOVING",
                    botStatusDetail = botUiText("Sending one-shot ${selected.toUci()}...", "এক-বারের চাল ${selected.toUci()} পাঠানো হচ্ছে...")
                )
            }
            return ok
        }

        if (tryPlayReady(lastAnalysis)) return

        botSession.markAnalyzing()
        hudState = hudState.copy(
            botStatus = if (hudState.botEnabled) "ANALYZING" else hudState.botStatus,
            botStatusDetail = botUiText("Analyzing current position for one-shot move...", "সেরা চালের জন্য বর্তমান পজিশন বিশ্লেষণ হচ্ছে...")
        )
        reanalyzeCurrentPosition()
        Toast.makeText(this, botUiText("Analyzing — move plays automatically when ready", "বিশ্লেষণ শেষে চালটি স্বয়ংক্রিয়ভাবে বসবে"), Toast.LENGTH_SHORT).show()
        playNowJob = lifecycleScope.launch {
            val fresh = withTimeoutOrNull(5000L) {
                engineCoordinator.analysisResult.first { r ->
                    r.fen == positionKey && !r.isAnalyzing && lastBoard?.toFen() == positionKey &&
                        analysisHasSourceForStyle(board, r)
                }
            }
            if (isDestroyed) return@launch
            if (lastBoard?.toFen() != positionKey) {
                Toast.makeText(this@WebChessActivity, botUiText("Position changed — one-shot cancelled", "পজিশন বদলেছে — এক-বারের চাল বাতিল"), Toast.LENGTH_SHORT).show()
                return@launch
            }
            if (fresh == null || !tryPlayReady(fresh)) {
                Toast.makeText(this@WebChessActivity, botUiText("No verified engine result yet — no move sent", "যাচাইকৃত ইঞ্জিন ফল নেই — কোনো চাল পাঠানো হয়নি"), Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun isBotBulletFastMode(): Boolean {
        if (currentPrefs.bulletTurboMode) return true
        if (currentPrefs.speedPreset == SpeedPreset.BULLET) return true
        if (hudState.detectedTimeControl.startsWith("Bullet", ignoreCase = true)) return true
        if (isTimeScrambleMode) return true
        return myClockMs in 1 until 20000
    }

    private fun isBotAnalysisReadyForMove(board: ChessBoard, res: AnalysisResult): Boolean {
        if (res.fen != board.toFen()) return false
        val hasMaiaCandidates = res.maiaTopMoves.isNotEmpty() || res.maia1 != null
        if (!hasMaiaCandidates) return false
        if (!res.isAnalyzing) return true
        return isBotBulletFastMode() && res.stageOneReady
    }

    private fun maybeAutoPlay(res: AnalysisResult) {
        if (premoveSession.suppressesNormalAutoPlay()) return
        if (!hudState.botEnabled || hudState.botPaused || botJob?.isActive == true) return
        if (hudState.manualTurnOverride != null || hudState.isReviewOpen || isFinishing) return
        val board = lastBoard ?: return
        val positionKey = board.toFen()

        if (!BotMoveSelector.isBotTurn(board, currentPrefs.botPlayMode, lastActualPlayerIsWhite)) {
            if (hudState.botStatus != "WAITING") {
                hudState = hudState.copy(
                    botStatus = "WAITING",
                    botStatusDetail = botUiText("Waiting for opponent's move", "প্রতিপক্ষের চালের অপেক্ষা")
                )
            }
            return
        }

        val legalMoves = MoveGenerator.generateLegalMoves(board)
        if (legalMoves.isEmpty()) {
            pauseBot(botUiText("Game finished — no legal moves", "খেলা শেষ — আর কোনো বৈধ চাল নেই"))
            return
        }

        val fastBullet = isBotBulletFastMode()
        val cooldownMs = if (fastBullet) 1100L else 2500L
        if (!botSession.canDispatch(positionKey, SystemClock.uptimeMillis(), cooldownMs)) return

        // Preloaded ECO Opening Book fast path: first 12 plies, <5ms lookup, no engine wait.
        val bookChoice = if (currentPrefs.botOpeningBookEnabled) {
            OpeningBook.selectBookMove(
                uciMoves = gameReview.getUciMoves(),
                board = board,
                legalMoves = legalMoves,
                humanVariation = currentPrefs.botHumanVariation
            )
        } else {
            null
        }

        if (bookChoice != null) {
            val timing = BotHumanTiming.compute(
                baseDelayMs = currentPrefs.botMoveDelayMs,
                clockMs = myClockMs,
                fastBullet = fastBullet,
                humanVariation = currentPrefs.botHumanVariation,
                smartTiming = currentPrefs.botHumanTimeManagement,
                board = board,
                move = bookChoice.move,
                analysis = AnalysisResult(fen = positionKey),
                legalMoveCount = legalMoves.size,
                opponentLastTo = lastMoveToSquare
            )
            startBotMoveJob(
                board = board,
                positionKey = positionKey,
                move = bookChoice.move,
                delayMs = timing.delayMs,
                sourceLabel = botUiText("Book", "ওপেনিং বুক"),
                extraDetail = bookChoice.displayName,
                analysisForLabel = res
            )
            return
        }

        if (!isBotAnalysisReadyForMove(board, res)) {
            botSession.markAnalyzing()
            if (hudState.botStatus != "ANALYZING") {
                hudState = hudState.copy(
                    botStatus = "ANALYZING",
                    botStatusDetail = botUiText("Analyzing position...", "পজিশন বিশ্লেষণ হচ্ছে...")
                )
            }
            return
        }

        val move = BotMoveSelector.selectMove(
            board = board,
            analysis = res,
            style = currentPrefs.botEngineStyle,
            blunderGuard = currentPrefs.botBlunderGuard,
            humanVariation = currentPrefs.botHumanVariation,
            humanEnhance = currentPrefs.botHumanEnhance
        )
        if (move == null) {
            botSession.markAnalyzing()
            hudState = hudState.copy(
                botStatus = "ANALYZING",
                botStatusDetail = botUiText("Waiting for a verified engine candidate...", "যাচাইকৃত ইঞ্জিন ক্যান্ডিডেটের অপেক্ষা...")
            )
            return
        }

        val styleName = when (currentPrefs.botEngineStyle) {
            BotEngineStyle.MAIA_HUMAN -> if (currentPrefs.botHumanEnhance) "Maia Human" else "Maia Policy"
            BotEngineStyle.MAIA_VALUE -> "Maia Value"
            BotEngineStyle.MAIA_BALANCED -> if (currentPrefs.botHumanEnhance) "Maia Balanced" else "Maia Policy"
        }
        val timing = BotHumanTiming.compute(
            baseDelayMs = currentPrefs.botMoveDelayMs,
            clockMs = myClockMs,
            fastBullet = fastBullet,
            humanVariation = currentPrefs.botHumanVariation,
            smartTiming = currentPrefs.botHumanTimeManagement,
            board = board,
            move = move,
            analysis = res,
            legalMoveCount = legalMoves.size,
            opponentLastTo = lastMoveToSquare
        )
        startBotMoveJob(
            board = board,
            positionKey = positionKey,
            move = move,
            delayMs = timing.delayMs,
            sourceLabel = styleName,
            extraDetail = timing.label,
            analysisForLabel = res
        )
    }

    private fun startBotMoveJob(
        board: ChessBoard,
        positionKey: String,
        move: Move,
        delayMs: Long,
        sourceLabel: String,
        extraDetail: String,
        analysisForLabel: AnalysisResult
    ) {
        val generation = botSession.generation()
        if (!botSession.beginDelay(generation, move.toUci())) return
        val safeDelay = delayMs.coerceIn(0L, 5000L)
        val fastBullet = isBotBulletFastMode()
        val san = try { BoardInsightsAnalyzer.moveToSan(board, move) } catch (_: Exception) { move.toUci() }

        botJob = lifecycleScope.launch {
            val secText = String.format(java.util.Locale.US, "%.2f", safeDelay / 1000.0)
            hudState = hudState.copy(
                botStatus = "READY",
                botStatusDetail = botUiText(
                    "Selected $san · $sourceLabel · waiting ${secText}s",
                    "চাল নির্বাচিত: $san · অপেক্ষা ${secText}s"
                )
            )
            botDelayProgressFlow.value = 0f
            if (safeDelay > 0L) {
                var elapsed = 0L
                while (elapsed < safeDelay) {
                    val step = minOf(if (safeDelay <= 150L) safeDelay - elapsed else 50L, safeDelay - elapsed)
                    if (step > 0L) delay(step)
                    elapsed += step
                    if (!isBotSessionValid(generation, positionKey)) return@launch
                    botDelayProgressFlow.value = (elapsed.toFloat() / safeDelay.coerceAtLeast(1L)).coerceIn(0f, 1f)
                    if (safeDelay <= 150L) break
                }
            }
            if (!isBotSessionValid(generation, positionKey) || !botSession.beginDispatch(generation, move.toUci())) return@launch

            var dispatchedAny = false
            for (attempt in 0 until 2) {
                if (!isBotSessionValid(generation, positionKey)) return@launch
                val nativeFirst = attempt == 1
                val dispatched = executeMoveOnWebBoard(move, BotMoveOrigin.BOT, forceNative = nativeFirst)
                if (dispatched) dispatchedAny = true
                botSession.beginConfirm(generation)
                hudState = hudState.copy(
                    botStatus = "MOVING",
                    botStatusDetail = if (attempt == 0) {
                        botUiText("Sending $san to site...", "$san সাইটে পাঠানো হচ্ছে...")
                    } else {
                        botUiText("Confirming $san with direct touch...", "$san সরাসরি টাচ দিয়ে নিশ্চিত করা হচ্ছে...")
                    },
                    botLastMoveUci = move.toUci()
                )
                botDelayProgressFlow.value = 1f

                val budgetMs = when {
                    attempt == 1 -> 700L
                    fastBullet -> 380L
                    else -> 800L
                }
                var waited = 0L
                while (waited < budgetMs) {
                    delay(40L)
                    waited += 40L
                    if (!isBotSessionValid(generation, positionKey)) return@launch
                }
                webView.evaluateJavascript("window.__maiaForceTick && window.__maiaForceTick();", null)
            }

            if (isBotSessionValid(generation, positionKey)) {
                val label = if (dispatchedAny) "site sync" else "touch unavailable"
                botDelayProgressFlow.value = 0f
                hudState = hudState.copy(
                    botRecentMoves = (hudState.botRecentMoves + "✕ ${move.toUci()} ($label)").takeLast(5)
                )
                pauseBot(botUiText("Move not confirmed — tap Resume", "চালটি নিশ্চিত হয়নি — আবার শুরু চাপুন"))
            }
        }
    }

    private fun isBotSessionValid(generation: Long, expectedFen: String): Boolean {
        return !isFinishing && botSession.isValid(
            expectedGeneration = generation,
            expectedFen = expectedFen,
            currentFen = lastBoard?.toFen(),
            enabled = hudState.botEnabled,
            paused = hudState.botPaused,
            manualTurnOverrideActive = hudState.manualTurnOverride != null,
            reviewOpen = hudState.isReviewOpen
        )
    }

    private fun onBotPositionChanged(transitionUci: String?, positionKey: String) {
        val active = hudState.botEnabled && !hudState.botPaused
        val now = SystemClock.uptimeMillis()
        val change = botSession.onPositionChanged(transitionUci, now, active)
        botJob?.cancel()
        botJob = null
        botDelayProgressFlow.value = 0f

        val pEvent = lastBoard?.let { premoveSession.onPositionChanged(it, transitionUci, now, active) } ?: PremoveEvent.NONE
        if (pEvent.type == PremoveEventType.NATIVE_CONFIRMED) {
            pEvent.moveUci?.let { Move.fromUci(it)?.to }?.let { arrowCanvas.showBotMoveHighlight(it) }
        } else if (change.acceptedBotMove) {
            val square = transitionUci?.let { Move.fromUci(it)?.to }
            if (square != null) arrowCanvas.showBotMoveHighlight(square)
        }

        val pending = change.previousPendingMoveUci
        val nextResponseMs = change.nextResponseMs ?: hudState.botLastResponseMs
        val baseRecent = if (change.acceptedBotMove && pending != null) {
            (hudState.botRecentMoves + "✓ $pending (${nextResponseMs}ms)").takeLast(5)
        } else {
            hudState.botRecentMoves
        }
        val updatedRecent = if (pEvent.type == PremoveEventType.NATIVE_CONFIRMED && pEvent.moveUci != null) {
            (baseRecent + "✓ ${pEvent.moveUci} (premove)").takeLast(5)
        } else baseRecent

        if (!hudState.botEnabled || hudState.botPaused) {
            hudState = hudState.copy(
                botRecentMoves = updatedRecent,
                botLastResponseMs = nextResponseMs
            )
            syncPremoveUi(message = if (pEvent.type != PremoveEventType.NONE) pEvent.message.ifBlank { null } else null)
            return
        }

        val board = lastBoard
        val myTurn = board != null && BotMoveSelector.isBotTurn(board, currentPrefs.botPlayMode, lastActualPlayerIsWhite)
        hudState = hudState.copy(
            botStatus = if (myTurn) "ANALYZING" else "WAITING",
            botStatusDetail = when {
                board == null -> botUiText("Waiting for board sync...", "বোর্ড সিঙ্কের অপেক্ষা")
                premoveSession.suppressesNormalAutoPlay() -> botUiText("Site premove pending — guarding turn sync", "সাইটের প্রিমুভ অপেক্ষায় — টার্ন সিঙ্ক হচ্ছে")
                myTurn -> botUiText("Position updated — analyzing...", "পজিশন বদলেছে — বিশ্লেষণ হচ্ছে...")
                else -> botUiText("Waiting for opponent's move", "প্রতিপক্ষের চালের অপেক্ষা")
            },
            botRecentMoves = updatedRecent,
            botLastResponseMs = nextResponseMs
        )

        when (pEvent.type) {
            PremoveEventType.FIRE_SMART -> handlePremoveEvent(pEvent)
            PremoveEventType.NATIVE_CONFIRMED -> {
                syncPremoveUi(message = pEvent.message)
                hudState = hudState.copy(botStatusDetail = pEvent.message)
                pushCanvasState()
            }
            PremoveEventType.NATIVE_EXPIRED_RESUME_BOT -> {
                handlePremoveEvent(pEvent)
            }
            PremoveEventType.CANCELLED_SURPRISE -> {
                syncPremoveUi(message = pEvent.message)
                if (myTurn) maybeAutoPlay(lastAnalysis)
            }
            else -> {
                syncPremoveUi()
                if (myTurn && !premoveSession.suppressesNormalAutoPlay()) maybeAutoPlay(lastAnalysis)
            }
        }
        if (pEvent.type == PremoveEventType.NONE) maybeScheduleAutoPremove()
    }

    private fun updateArrowCanvasVisibility() {
        val board = lastBoard
        val isMyTurn = if (!hudState.myTurnOnly || board == null) {
            true
        } else {
            val wantColor = if (lastPlayerIsWhite) com.maiavision.chess.Color.WHITE else com.maiavision.chess.Color.BLACK
            board.sideToMove == wantColor
        }
        val hasBlackPremoveArrow = premoveSession.blackArrowUci() != null
        // Premove is armed during the opponent's turn; keep the overlay visible for its black arrow.
        arrowCanvas.visibility = if (hudState.arrowsEnabled && (isMyTurn || hasBlackPremoveArrow)) View.VISIBLE else View.INVISIBLE
    }

    private fun botColorForCurrentGame(): com.maiavision.chess.Color? = when (currentPrefs.botPlayMode) {
        BotPlayMode.WHITE -> com.maiavision.chess.Color.WHITE
        BotPlayMode.BLACK -> com.maiavision.chess.Color.BLACK
        BotPlayMode.MY_SIDE -> if (lastActualPlayerIsWhite) com.maiavision.chess.Color.WHITE else com.maiavision.chess.Color.BLACK
        BotPlayMode.BOTH -> null
    }

    private fun canArmPremoveNow(board: ChessBoard?): Boolean {
        val b = board ?: return false
        val ourColor = botColorForCurrentGame() ?: return false
        return hudState.botEnabled && !hudState.botPaused &&
            hudState.manualTurnOverride == null && !hudState.isReviewOpen && !isFinishing &&
            b.sideToMove != ourColor && MoveGenerator.generateLegalMoves(b).isNotEmpty()
    }

    private fun applyKeepScreenOn() {
        if (isDestroyed) return
        val shouldKeep = when (currentPrefs.keepScreenOnMode) {
            KeepScreenOnMode.OFF -> false
            KeepScreenOnMode.WHILE_BOT_ACTIVE -> hudState.botEnabled && !hudState.botPaused
            KeepScreenOnMode.ON_CHESS_PAGE -> !isFinishing
        }
        if (shouldKeep) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        rootContainerRef?.keepScreenOn = shouldKeep
    }

    private fun onPremovePreferencesChanged(before: OverlayPreferences, updated: OverlayPreferences) {
        if (before.premoveMode != updated.premoveMode) {
            smartPremoveJob?.cancel()
            premoveDebounceJob?.cancel()
            premoveSession.forceReset()
            lastSmartPreparedPositionKey = null
            lastSuggestionPositionKey = null
            lastPremovePlanSummary = ""
            syncPremoveUi(force = true)
            when (updated.premoveMode) {
                PremoveMode.SMART -> startSmartPremoveFromUi(userInitiated = false)
                PremoveMode.MANUAL -> loadManualPremoveSuggestions(force = true)
                PremoveMode.OFF -> hudState = hudState.copy(premoveStatus = "Premove off", premovePlanSummary = "", premoveSuggestions = emptyList())
            }
        } else if (before.premoveMaxPredictions != updated.premoveMaxPredictions ||
            before.premoveMinConfidencePct != updated.premoveMinConfidencePct
        ) {
            if (updated.premoveMode == PremoveMode.SMART) {
                smartPremoveJob?.cancel()
                premoveSession.forceReset()
                lastSmartPreparedPositionKey = null
                startSmartPremoveFromUi(userInitiated = false)
            }
        }
    }

    private fun startPremoveWatchLoop() {
        premoveWatchJob?.cancel()
        premoveWatchJob = lifecycleScope.launch {
            while (isActive) {
                delay(120L)
                val grace = if (isBotBulletFastMode()) 650L else 900L
                val event = premoveSession.onTick(
                    board = lastBoard,
                    nowMs = SystemClock.uptimeMillis(),
                    active = hudState.botEnabled && !hudState.botPaused,
                    nativeGraceMs = grace
                )
                if (event.type != PremoveEventType.NONE) handlePremoveEvent(event) else syncPremoveUi()
            }
        }
    }

    private fun syncPremoveUi(message: String? = null, force: Boolean = false) {
        val snap = premoveSession.snapshot()
        if (snap.phase == PremovePhase.IDLE) lastPremovePlanSummary = ""
        val status = message ?: premoveSession.statusText()
        val signature = "${snap.phase}|${snap.blackArrowUci}|${snap.optionCount}|$status|$lastPremovePlanSummary|${hudState.premoveSuggestions.joinToString { it.uci }}"
        if (!force && signature == lastPremoveUiSignature) return
        lastPremoveUiSignature = signature
        hudState = hudState.copy(
            premoveStatus = status,
            premovePlanSummary = lastPremovePlanSummary,
            premoveArmed = snap.phase == PremovePhase.ARMED_SMART || (snap.phase == PremovePhase.SITE_QUEUED && snap.blackArrowUci != null),
            premovePreparing = snap.phase == PremovePhase.PREPARING
        )
        updateArrowCanvasVisibility()
        pushCanvasState()
    }

    private fun forceResetPremoveTracking() {
        smartPremoveJob?.cancel()
        premoveDebounceJob?.cancel()
        manualSuggestionJob?.cancel()
        premoveSession.forceReset()
        lastSmartPreparedPositionKey = null
        lastSuggestionPositionKey = null
        lastPremovePlanSummary = ""
        syncPremoveUi(force = true)
    }

    private fun maybeScheduleAutoPremove() {
        val board = lastBoard ?: return
        val positionKey = PremoveSession.positionKey(board.toFen())
        if (!canArmPremoveNow(board)) {
            if (currentPrefs.premoveMode == PremoveMode.MANUAL && !premoveSession.suppressesNormalAutoPlay() && !hudState.premoveSuggestions.isEmpty()) {
                hudState = hudState.copy(premoveSuggestions = emptyList())
            }
            return
        }
        when (currentPrefs.premoveMode) {
            PremoveMode.SMART -> {
                if (premoveSession.currentPhase() == PremovePhase.IDLE && lastSmartPreparedPositionKey != positionKey) {
                    premoveDebounceJob?.cancel()
                    premoveDebounceJob = lifecycleScope.launch {
                        delay(350L)
                        if (!isDestroyed && currentPrefs.premoveMode == PremoveMode.SMART && premoveSession.currentPhase() == PremovePhase.IDLE) {
                            startSmartPremoveInternal(userInitiated = false)
                        }
                    }
                }
            }
            PremoveMode.MANUAL -> {
                if (lastSuggestionPositionKey != positionKey) loadManualPremoveSuggestions(force = false)
            }
            PremoveMode.OFF -> Unit
        }
    }

    private fun startSmartPremoveFromUi(userInitiated: Boolean) {
        if (userInitiated) lastSmartPreparedPositionKey = null
        startSmartPremoveInternal(userInitiated = userInitiated)
    }

    private fun startSmartPremoveInternal(userInitiated: Boolean) {
        val board = lastBoard
        if (board == null || !engineCoordinator.isMaiaLoaded) {
            if (userInitiated) Toast.makeText(this, "Maia model is not loaded yet", Toast.LENGTH_SHORT).show()
            return
        }
        if (!canArmPremoveNow(board)) {
            if (userInitiated) {
                val msg = if (currentPrefs.botPlayMode == BotPlayMode.BOTH) {
                    "Smart premove is for single-side bot modes, not Bot vs Bot"
                } else if (!hudState.botEnabled || hudState.botPaused) {
                    "Start and resume Bot first to use premove"
                } else {
                    "Smart premove is available during the opponent's turn"
                }
                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
            }
            return
        }
        if (!userInitiated && premoveSession.currentPhase() != PremovePhase.IDLE) return
        val positionKey = PremoveSession.positionKey(board.toFen())
        val token = premoveSession.beginSmartPreparation(board, SystemClock.uptimeMillis())
        if (token < 0L) return
        syncPremoveUi(message = botUiText("Maia is predicting opponent replies and preparing premove...", "Maia প্রতিপক্ষের চাল অনুমান করে প্রিমুভ তৈরি করছে..."), force = true)

        smartPremoveJob = lifecycleScope.launch {
            val options = try {
                engineCoordinator.prepareSmartPremoveOptions(
                    board = board,
                    history = historyBuffer.toList(),
                    prefs = currentPrefs,
                    opponentRating = hudState.opponentRating,
                    ourSideIsWhite = (botColorForCurrentGame() ?: board.sideToMove.opposite()) == com.maiavision.chess.Color.WHITE,
                    maxPredictions = currentPrefs.premoveMaxPredictions,
                    minConfidencePct = currentPrefs.premoveMinConfidencePct
                )
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (t: Throwable) {
                emptyList()
            }
            if (isDestroyed) return@launch
            val current = lastBoard
            if (current == null || PremoveSession.positionKey(current.toFen()) != positionKey || !canArmPremoveNow(current)) {
                premoveSession.forceReset()
                syncPremoveUi(message = "Premove cancelled — position or bot state changed", force = true)
                return@launch
            }
            val armed = premoveSession.armSmart(token, current, options, SystemClock.uptimeMillis())
            if (armed) {
                lastSmartPreparedPositionKey = positionKey
                lastPremovePlanSummary = options.take(3).joinToString("  •  ") {
                    "If ${it.opponentUci} → ${it.responseUci} (${(it.opponentProbability * 100f).toInt().coerceAtLeast(1)}%)"
                }
                syncPremoveUi(force = true)
            } else {
                // Avoid re-running failed preparation on every deferred UI analysis emission for the same FEN.
                lastSmartPreparedPositionKey = positionKey
                syncPremoveUi(message = "Smart premove could not arm — normal bot active", force = true)
            }
        }
    }

    private fun loadManualPremoveSuggestions(force: Boolean) {
        val board = lastBoard ?: return
        val positionKey = PremoveSession.positionKey(board.toFen())
        if (!force && (lastSuggestionPositionKey == positionKey || manualSuggestionJob?.isActive == true)) return
        if (!canArmPremoveNow(board)) {
            hudState = hudState.copy(premoveSuggestions = emptyList())
            return
        }
        manualSuggestionJob?.cancel()
        lastSuggestionPositionKey = positionKey
        val ourColor = botColorForCurrentGame() ?: return
        manualSuggestionJob = lifecycleScope.launch {
            val recs = try {
                engineCoordinator.suggestOurPremoveMoves(
                    board = board,
                    history = historyBuffer.toList(),
                    ourSideIsWhite = ourColor == com.maiavision.chess.Color.WHITE,
                    prefs = currentPrefs,
                    opponentRating = hudState.opponentRating,
                    limit = 3
                )
            } catch (_: Exception) { emptyList() }
            if (isDestroyed) return@launch
            val current = lastBoard
            if (current == null || PremoveSession.positionKey(current.toFen()) != positionKey || currentPrefs.premoveMode != PremoveMode.MANUAL) return@launch
            val ourTurnBoard = if (current.sideToMove == ourColor) current else current.withSideToMove(ourColor)
            val items = recs.map { rec ->
                val san = BoardInsightsAnalyzer.moveToSan(ourTurnBoard, rec.move)
                PreMovePreviewItem(
                    uci = rec.move.toUci(),
                    tier = MoveBadgeTier.GOOD,
                    evalLabel = rec.tagText,
                    accentHex = "#111111",
                    ratingBadge = rec.elo?.toString() ?: currentPrefs.maiaElo1.toString(),
                    sanMove = san,
                    probFraction = (rec.probability ?: 0.2f).coerceIn(0.05f, 1f),
                    isTopChoice = rec.move == recs.firstOrNull()?.move
                )
            }
            hudState = hudState.copy(premoveSuggestions = items)
            syncPremoveUi(force = true)
        }
    }

    private fun armManualPremoveFromInput(input: String) {
        val board = lastBoard ?: run {
            Toast.makeText(this, "Board is not ready yet", Toast.LENGTH_SHORT).show()
            return
        }
        if (!engineCoordinator.isMaiaLoaded) {
            Toast.makeText(this, "Load a Maia ONNX model before premoving", Toast.LENGTH_SHORT).show()
            return
        }
        val ourColor = botColorForCurrentGame()
        if (ourColor == null || !canArmPremoveNow(board)) {
            val msg = if (!hudState.botEnabled || hudState.botPaused) {
                "Start and resume Bot to arm Manual premove"
            } else {
                "Manual premove can be armed only on the opponent's turn"
            }
            Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
            return
        }
        val move = PremoveSession.resolveManualMove(board, ourColor, input)
        if (move == null) {
            Toast.makeText(this, "Invalid move for your side: ${input.ifBlank { "(empty)" }}", Toast.LENGTH_SHORT).show()
            syncPremoveUi(message = "Manual premove invalid: enter legal UCI (e2e4) or SAN (Nf3)", force = true)
            return
        }

        smartPremoveJob?.cancel()
        botJob?.cancel()
        botJob = null
        botDelayProgressFlow.value = 0f

        val promotionChar = move.promotion?.promoChar?.toString() ?: ""
        // Bypass BotGameSession/current-side API checks and send native touch-drag so the site's own premove handles it.
        val sent = performNativeBoardDrag(move, promotionChar)
        if (!sent) {
            Toast.makeText(this, "Board geometry is not ready for premove drag", Toast.LENGTH_SHORT).show()
            return
        }
        val ok = premoveSession.markManualSiteQueued(board, ourColor == com.maiavision.chess.Color.WHITE, move, SystemClock.uptimeMillis())
        if (ok) {
            val san = BoardInsightsAnalyzer.moveToSan(board.withSideToMove(ourColor), move)
            syncPremoveUi(message = "Manual premove armed: $san (${move.toUci()}) · black arrow active", force = true)
            hudState = hudState.copy(botStatusDetail = botUiText("Premove queued on site: $san", "সাইটে প্রিমুভ কিউ হয়েছে: $san"))
            Toast.makeText(this, "Premove armed: $san (black arrow)", Toast.LENGTH_SHORT).show()
        } else {
            syncPremoveUi(message = "Manual premove was not queued (turn changed)", force = true)
        }
    }

    private fun cancelPremoveFromUi() {
        when (premoveSession.currentPhase()) {
            PremovePhase.SITE_QUEUED -> {
                webView.evaluateJavascript(
                    """(function(){
                      try {
                        var b = document.querySelector('wc-chess-board, chess-board');
                        var g = b && b.game;
                        if (g && typeof g.cancelPremove === 'function') { g.cancelPremove(); return 'method'; }
                        if (g && typeof g.clearPremove === 'function') { g.clearPremove(); return 'method'; }
                      } catch (e) {}
                      var btn = document.querySelector('[data-cy="cancel-premove"], .cancel-premove, .premove-cancel');
                      if (btn) { btn.click(); return 'button'; }
                      return 'none';
                    })()""".trimIndent()
                ) { result ->
                    if (isDestroyed) return@evaluateJavascript
                    val cleanResult = result?.trim('"') ?: "none"
                    if (cleanResult == "method" || cleanResult == "button") {
                        premoveSession.confirmSiteCancelCompleted()
                        lastPremovePlanSummary = ""
                        syncPremoveUi(message = "Manual premove cancelled on site", force = true)
                        if (hudState.botEnabled && !hudState.botPaused && lastBoard != null &&
                            BotMoveSelector.isBotTurn(lastBoard!!, currentPrefs.botPlayMode, lastActualPlayerIsWhite)
                        ) restartBotTurnWithCurrentSettings(reanalyze = true)
                    } else {
                        premoveSession.requestSiteCancelGuard()
                        syncPremoveUi(message = "Cancel requested — guarding until opponent move to avoid double move", force = true)
                    }
                }
            }
            else -> {
                smartPremoveJob?.cancel()
                premoveDebounceJob?.cancel()
                premoveSession.forceReset()
                lastSmartPreparedPositionKey = null
                lastPremovePlanSummary = ""
                syncPremoveUi(message = "Premove cancelled by user", force = true)
            }
        }
    }

    private fun handlePremoveEvent(event: PremoveEvent) {
        when (event.type) {
            PremoveEventType.FIRE_SMART -> {
                val board = lastBoard
                val moveUci = event.moveUci
                val mv = moveUci?.let { Move.fromUci(it) }
                if (board == null || mv == null || !hudState.botEnabled || hudState.botPaused ||
                    !BotMoveSelector.isBotTurn(board, currentPrefs.botPlayMode, lastActualPlayerIsWhite)
                ) {
                    syncPremoveUi(message = "Smart premove cancelled before dispatch", force = true)
                    return
                }
                val legal = MoveGenerator.generateLegalMoves(board).firstOrNull { it.toUci() == moveUci }
                    ?: MoveGenerator.generateLegalMoves(board).firstOrNull { it.from == mv.from && it.to == mv.to }
                if (legal == null) {
                    syncPremoveUi(message = "Smart premove skipped — response no longer legal", force = true)
                    if (hudState.botEnabled && !hudState.botPaused) restartBotTurnWithCurrentSettings(reanalyze = true)
                    return
                }
                lastPremovePlanSummary = ""
                syncPremoveUi(message = "Smart premove triggered: ${legal.toUci()}", force = true)
                startBotMoveJob(
                    board = board,
                    positionKey = board.toFen(),
                    move = legal,
                    delayMs = currentPrefs.premoveResponseDelayMs.coerceIn(0, 1000).toLong(),
                    sourceLabel = "Smart Premove",
                    extraDetail = event.message,
                    analysisForLabel = lastAnalysis
                )
            }
            PremoveEventType.NATIVE_CONFIRMED -> {
                syncPremoveUi(message = event.message, force = true)
                hudState = hudState.copy(botStatusDetail = event.message)
            }
            PremoveEventType.NATIVE_EXPIRED_RESUME_BOT -> {
                lastPremovePlanSummary = ""
                syncPremoveUi(message = event.message, force = true)
                if (hudState.botEnabled && !hudState.botPaused) {
                    val board = lastBoard
                    if (board != null && BotMoveSelector.isBotTurn(board, currentPrefs.botPlayMode, lastActualPlayerIsWhite)) {
                        restartBotTurnWithCurrentSettings(reanalyze = true)
                    }
                }
            }
            else -> {
                syncPremoveUi(message = event.message.ifBlank { null }, force = true)
            }
        }
    }

    private fun analysisPrefsForCurrentMode(): OverlayPreferences {
        return if (hudState.botEnabled) {
            currentPrefs.copy(
                blunderShieldEnabled = currentPrefs.blunderShieldEnabled || currentPrefs.botBlunderGuard,
                botActiveForEngine = true,
                bulletBotFastPath = isBotBulletFastMode()
            )
        } else {
            currentPrefs
        }
    }

    private fun reanalyzeCurrentPosition() {
        val board = lastBoard ?: return
        engineCoordinator.analyzePosition(board, historyBuffer.toList(), analysisPrefsForCurrentMode(), opponentRating = hudState.opponentRating, isTimeScramble = isTimeScrambleMode)
    }

    private fun injectDomObserverJs() {
        if (isAllowedChessUrl(webView.url)) {
            webView.evaluateJavascript(DOM_EXTRACTOR_JS, null)
        }
    }

    private fun detectTransitionMove(prev: ChessBoard?, curr: ChessBoard): Move? =
        TrackedBoardResolver.detectTransitionMove(prev, curr)

    private fun samePiecePlacement(a: ChessBoard, b: ChessBoard): Boolean =
        TrackedBoardResolver.samePiecePlacement(a, b)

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
        val container = rootContainerRef
        val density = resources.displayMetrics.density
        val (cx, cy) = if (container != null && container.width > 0 && container.height > 0) {
            DockGeometry.clampOffset(
                dx, dy, container.width, container.height,
                (366f * density).roundToInt(), (280f * density).roundToInt()
            )
        } else {
            dx.coerceIn(-600f, 600f) to dy.coerceIn(-900f, 900f)
        }
        getSharedPreferences("maia_studio_lite", Context.MODE_PRIVATE).edit()
            .putFloat("dock_offset_x", cx)
            .putFloat("dock_offset_y", cy)
            .apply()
        if (hudState.savedDockX != cx || hudState.savedDockY != cy) {
            hudState = hudState.copy(savedDockX = cx, savedDockY = cy)
        }
    }

    private fun toggleUiLanguage() {
        val next = !hudState.uiLanguageBn
        getSharedPreferences("maia_studio_lite", Context.MODE_PRIVATE).edit()
            .putBoolean("ui_language_bn", next).apply()
        hudState = hudState.copy(uiLanguageBn = next)
        if (hudState.botEnabled && !hudState.botPaused) {
            hudState = hudState.copy(
                botStatusDetail = botUiText("Controls updated", "নিয়ন্ত্রণ হালনাগাদ হয়েছে")
            )
        }
    }

    private fun applyBotPreset(presetId: String) {
        val spec = (BotProfiles.builtIns + hudState.customBotProfiles).firstOrNull { it.id == presetId } ?: return
        val speed = when {
            spec.bulletTurbo -> SpeedPreset.BULLET
            spec.id == "bullet_human" -> SpeedPreset.BULLET
            spec.id == "blitz_safe" -> SpeedPreset.BLITZ
            spec.isCustom -> if (spec.bulletTurbo) SpeedPreset.BULLET else currentPrefs.speedPreset
            else -> SpeedPreset.AUTO
        }
        val updated = currentPrefs.copy(
            botPlayMode = spec.playMode,
            botEngineStyle = spec.engineStyle,
            botMoveDelayMs = spec.moveDelayMs,
            botBlunderGuard = spec.blunderGuard,
            botHumanVariation = spec.humanVariation,
            bulletTurboMode = spec.bulletTurbo,
            botHumanEnhance = spec.humanEnhance,
            botInstantMoveAnim = spec.instantAnim,
            botOpeningBookEnabled = spec.openingBook,
            botHumanTimeManagement = spec.humanTimeManagement,
            speedPreset = speed,
            pollingIntervalMs = if (speed != SpeedPreset.AUTO) speed.pollingMs else currentPrefs.pollingIntervalMs
        )
        currentPrefs = updated
        cancelBotTimerOnly()
        hudState = hudState.copy(
            prefs = updated,
            activeBotPresetId = spec.id,
            botStatusDetail = botUiText("Profile applied: ${spec.title}", "প্রোফাইল বসেছে: ${spec.title}")
        )
        lifecycleScope.launch {
            prefsRepo.applyFullBotConfig(updated)
            prefsRepo.setSpeedPreset(speed)
        }
        restartBotTurnWithCurrentSettings(reanalyze = true)
        Toast.makeText(this, "${spec.title} ✓", Toast.LENGTH_SHORT).show()
    }

    private fun saveCustomBotPreset(rawName: String) {
        val clean = rawName.trim().take(28)
        if (clean.isEmpty()) {
            Toast.makeText(this, "Preset name লিখুন / enter a name", Toast.LENGTH_SHORT).show()
            return
        }
        val p = currentPrefs
        val spec = BotProfileSpec(
            id = "custom_${System.currentTimeMillis()}",
            title = clean,
            playMode = p.botPlayMode,
            engineStyle = p.botEngineStyle,
            moveDelayMs = p.botMoveDelayMs,
            blunderGuard = p.botBlunderGuard,
            humanVariation = p.botHumanVariation,
            bulletTurbo = p.bulletTurboMode,
            humanEnhance = p.botHumanEnhance,
            instantAnim = p.botInstantMoveAnim,
            openingBook = p.botOpeningBookEnabled,
            humanTimeManagement = p.botHumanTimeManagement,
            isCustom = true
        )
        val updatedList = (hudState.customBotProfiles.filter { it.title != clean } + spec).takeLast(8)
        val sp = getSharedPreferences("maia_studio_lite", Context.MODE_PRIVATE)
        BotProfiles.saveCustom(sp, updatedList)
        hudState = hudState.copy(customBotProfiles = updatedList, activeBotPresetId = spec.id)
        Toast.makeText(this, "Saved preset: $clean", Toast.LENGTH_SHORT).show()
    }

    private fun deleteCustomBotPreset(presetId: String) {
        val updatedList = hudState.customBotProfiles.filter { it.id != presetId }
        val sp = getSharedPreferences("maia_studio_lite", Context.MODE_PRIVATE)
        BotProfiles.saveCustom(sp, updatedList)
        hudState = hudState.copy(
            customBotProfiles = updatedList,
            activeBotPresetId = if (hudState.activeBotPresetId == presetId) "" else hudState.activeBotPresetId
        )
    }

    private fun resetBotSettingsToDefault() {
        val d = OverlayPreferences()
        val reset = currentPrefs.copy(
            botPlayMode = d.botPlayMode,
            botEngineStyle = d.botEngineStyle,
            botMoveDelayMs = d.botMoveDelayMs,
            botBlunderGuard = d.botBlunderGuard,
            botHumanVariation = d.botHumanVariation,
            botAutoStartNewGame = d.botAutoStartNewGame,
            bulletTurboMode = d.bulletTurboMode,
            botHumanEnhance = d.botHumanEnhance,
            botInstantMoveAnim = d.botInstantMoveAnim,
            botOpeningBookEnabled = d.botOpeningBookEnabled,
            botHumanTimeManagement = d.botHumanTimeManagement,
            maiaHumanLookahead = d.maiaHumanLookahead,
            maiaProOpponentLock = d.maiaProOpponentLock,
            maiaLookaheadCandidates = d.maiaLookaheadCandidates,
            maiaLookaheadPolicyPct = d.maiaLookaheadPolicyPct,
            maiaValueScoring = d.maiaValueScoring,
            blunderShieldEnabled = d.blunderShieldEnabled,
            premoveMode = d.premoveMode,
            premoveMaxPredictions = d.premoveMaxPredictions,
            premoveMinConfidencePct = d.premoveMinConfidencePct,
            premoveResponseDelayMs = d.premoveResponseDelayMs,
            keepScreenOnMode = d.keepScreenOnMode,
            speedPreset = SpeedPreset.AUTO
        )
        currentPrefs = reset
        cancelBotTimerOnly()
        hudState = hudState.copy(
            prefs = reset,
            activeBotPresetId = "",
            botStatusDetail = botUiText("Bot settings reset to defaults", "বট সেটিংস ডিফল্টে ফিরেছে")
        )
        forceResetPremoveTracking()
        applyKeepScreenOn()
        lifecycleScope.launch {
            prefsRepo.applyFullBotConfig(reset)
            prefsRepo.setPremoveConfig(reset.premoveMode, reset.premoveMaxPredictions, reset.premoveMinConfidencePct, reset.premoveResponseDelayMs)
            prefsRepo.setKeepScreenOnMode(reset.keepScreenOnMode)
            prefsRepo.setArrowVisibility(
                blunderShieldEnabled = reset.blunderShieldEnabled,
                maiaHumanLookahead = reset.maiaHumanLookahead,
                maiaProOpponentLock = reset.maiaProOpponentLock,
                maiaLookaheadCandidates = reset.maiaLookaheadCandidates,
                maiaLookaheadPolicyPct = reset.maiaLookaheadPolicyPct,
                maiaValueScoring = reset.maiaValueScoring
            )
            prefsRepo.setSpeedPreset(SpeedPreset.AUTO)
        }
        restartBotTurnWithCurrentSettings(reanalyze = true)
        Toast.makeText(this, botUiText("Bot defaults restored", "বট সেটিংস ডিফল্টে ফিরেছে"), Toast.LENGTH_SHORT).show()
    }

    private fun handleExternalNavigation(targetUrl: String) {
        when {
            targetUrl.startsWith("http://", ignoreCase = true) -> {
                Toast.makeText(this, "Insecure HTTP navigation blocked", Toast.LENGTH_SHORT).show()
            }
            targetUrl.startsWith("https://", ignoreCase = true) -> {
                try {
                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)))
                } catch (_: Exception) {
                    Toast.makeText(this, "External link blocked", Toast.LENGTH_SHORT).show()
                }
            }
        }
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
        if (url.isNullOrBlank() || !isAllowedChessUrl(url)) return
        val lower = url.lowercase()
        val puzzle = lower.contains("/puzzles") || lower.contains("/rush") ||
            lower.contains("/analysis") || lower.contains("/training")
        if (hudState.isPuzzleMode != puzzle) {
            hudState = hudState.copy(isPuzzleMode = puzzle)
            reanalyzeCurrentPosition()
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
            // JavascriptInterface runs on a background thread: parse plain JSON here, then
            // post every board/bot/HUD state mutation to the main looper as one atomic snapshot.
            val payload = try {
                val obj = JSONObject(jsonStr)
                val clockSec = obj.optInt("clockSec", 0)
                val rawClockMs = obj.optDouble("clockMs", -1.0)
                BoardBridgePayload(
                    fen = obj.optString("fen", ""),
                    flipped = obj.optBoolean("flipped", false),
                    site = obj.optString("site", "Web"),
                    turnSrc = obj.optString("turnSrc", ""),
                    playerWhite = obj.optBoolean("playerWhite", true),
                    ownClockMs = when {
                        rawClockMs > 0.0 -> rawClockMs.toLong()
                        clockSec > 0 -> clockSec * 1000L
                        else -> -1L
                    },
                    oppClockMs = obj.optDouble("oppClockMs", -1.0).toLong(),
                    oppRating = obj.optInt("oppRating", 0).takeIf { it in 400..3500 },
                    vw = obj.optDouble("vw", 0.0),
                    vh = obj.optDouble("vh", 0.0),
                    left = obj.optDouble("left", 0.0),
                    top = obj.optDouble("top", 0.0),
                    right = obj.optDouble("right", 0.0),
                    bottom = obj.optDouble("bottom", 0.0)
                )
            } catch (_: Exception) {
                null
            } ?: return
            webMoveHandler.post {
                if (!isDestroyed && isAllowedChessUrl(webView.url)) handleBoardPayload(payload)
            }
        }
    }

    private fun handleBoardPayload(p: BoardBridgePayload) {
        if (!isAllowedChessUrl(webView.url)) return
        val fen = p.fen
        val flipped = p.flipped
        val site = p.site
        val turnSrc = p.turnSrc
        val playerIsWhite = p.playerWhite
        val oppRating = p.oppRating
        val ownClockMs = p.ownClockMs
        val oppClockMsVal = p.oppClockMs

        if (ownClockMs > 0L) {
            myClockMs = ownClockMs
            applyAutoTimeControl(ownClockMs)
            val nowTick = SystemClock.uptimeMillis()
            if (nowTick - lastClockHudUpdateAtMs >= 300L) {
                lastClockHudUpdateAtMs = nowTick
                botClockFlow.value = BotClockUiState(ownClockMs, oppClockMsVal)
            }
        }

        val vw = p.vw
        val vh = p.vh
        val rawLeft = p.left
        val rawTop = p.top
        val rawRight = p.right
        val rawBottom = p.bottom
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
        lastSiteBoardRect = boardRect
        lastSiteBoardFlipped = flipped
        lastActualPlayerIsWhite = playerIsWhite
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

        val parsedRaw = try { ChessBoard.fromFen(fen) } catch (_: Exception) { null } ?: return
        if (parsedRaw.findKing(com.maiavision.chess.Color.WHITE) == null ||
            parsedRaw.findKing(com.maiavision.chess.Color.BLACK) == null
        ) return

        var resetHappened = false
        if (samePiecePlacement(parsedRaw, ChessBoard.startingPosition()) &&
            parsedRaw.sideToMove == com.maiavision.chess.Color.WHITE &&
            gameReview.getUciMoves().size >= 2
        ) {
            resetForNewGame()
            resetHappened = true
        }
        val prevBoard = if (resetHappened) null else lastBoard
        val resolution = TrackedBoardResolver.resolve(prevBoard, parsedRaw, hudState.manualTurnOverride)
        val parsed = resolution.board
        val transitionMove = resolution.transitionMove
        val positionKey = parsed.toFen()

        // Identical tracked position: update only clock/geometry, never touch bot timer or engine.
        if (positionKey == lastFen && prevBoard != null) {
            if (hudState.site != site || hudState.turnLabel != (if (parsed.sideToMove == com.maiavision.chess.Color.WHITE) "W" else "B")) {
                hudState = hudState.copy(
                    site = site,
                    turnLabel = if (parsed.sideToMove == com.maiavision.chess.Color.WHITE) "W" else "B",
                    turnSource = turnSrc
                )
            }
            updateArrowCanvasVisibility()
            return
        }

        val legalNow = MoveGenerator.generateLegalMoves(parsed)
        if (samePiecePlacement(parsed, ChessBoard.startingPosition()) && prevBoard == null) {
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
            lastMovedByColor = parsed.sideToMove.opposite()
            lastMoveToSquare = transitionMove?.to ?: findChangedDestinationSquare(prevBoard, parsed)
            lastMoveWasSacrifice = false
            lastMoveWasBook = false
            lastMoveMatchedBest = false
            lastMoveSecondBestGapPct = prevSecondBestGapPct

            if (transitionMove != null) {
                val uci = transitionMove.toUci()
                lastPlayedUci = uci
                lastBestBeforeMove = prevBestMoveUci
                gameReview.recordMove(uci)
                lastMoveMatchedBest = (prevBestMoveUci != null && prevBestMoveUci == uci)
                val op = OpeningBook.lookup(gameReview.getUciMoves())
                if (op != null) {
                    lastOpeningName = op
                    if (gameReview.getUciMoves().size <= 12) lastMoveWasBook = true
                }
                val movedPiece = parsed.pieceAt(transitionMove.to)
                val capturedPiece = prevBoard.pieceAt(transitionMove.to)
                val movedVal = pieceVal(movedPiece?.type)
                val capturedVal = pieceVal(capturedPiece?.type)
                val attackedByOpp = parsed.isSquareAttacked(transitionMove.to, parsed.sideToMove)
                val defendedBySelf = parsed.isSquareAttacked(transitionMove.to, lastMovedByColor)
                if (movedPiece != null && movedVal >= 3 && attackedByOpp &&
                    !defendedBySelf && (movedVal - capturedVal) >= 2
                ) {
                    lastMoveWasSacrifice = true
                }
            }
            pendingBadgeFen = positionKey
            pendingBadgeEval = lastMoveToSquare != null
        }

        lastFen = positionKey
        lastBoard = parsed
        historyBuffer.addLast(parsed)
        while (historyBuffer.size > 16) historyBuffer.removeFirst()

        // Engine-first priority on the canonical tracked FEN.
        if (legalNow.isNotEmpty()) {
            engineCoordinator.analyzePosition(parsed, historyBuffer.toList(), analysisPrefsForCurrentMode(), opponentRating = oppRating ?: hudState.opponentRating, isTimeScramble = isTimeScrambleMode)
        } else {
            engineCoordinator.clearAnalysis()
        }

        hangingPieces = TacticalScanner.findHangingOpponentPieces(parsed)
        dangerPieces = TacticalScanner.findDangerFriendlyPieces(parsed)
        immediateThreat = TacticalScanner.findImmediateOpponentThreat(parsed)
        activeOpeningTrap = OpeningTrapBook.detect(parsed, gameReview.summary().moveCount)
        tacticalMotifs = TacticalScanner.findTacticalMotifs(parsed)
        val insights = BoardInsightsAnalyzer.analyze(parsed)
        if (dangerPieces.isNotEmpty() && positionKey != lastDangerAlertFen) {
            lastDangerAlertFen = positionKey
            if (currentPrefs.blunderVibrationEnabled) triggerSubtleAlertHaptic()
            playMicroAlert(3)
        }

        hudState = hudState.copy(
            site = site,
            turnLabel = if (parsed.sideToMove == com.maiavision.chess.Color.WHITE) "W" else "B",
            turnSource = turnSrc,
            openingName = lastOpeningName ?: "Live Game",
            lastBadge = activeMoveBadge,
            opponentRating = oppRating ?: hudState.opponentRating,
            boardInsights = insights
        )
        updateArrowCanvasVisibility()
        pushCanvasState()
        onBotPositionChanged(transitionMove?.toUci(), positionKey)

        if (legalNow.isNotEmpty()) {
            if (gameReview.getUciMoves().size <= 10) {
                fetchLiveOpeningBookStrip(positionKey)
            } else if (hudState.openingBookStrip != null) {
                hudState = hudState.copy(openingBookStrip = null)
            }
        }
    }

    private fun formatEvalText(res: AnalysisResult): String {
        val mate = res.evalWhiteMate
        if (mate != null) return if (mate > 0) "♔ Mate $mate" else "⚠ -Mate ${abs(mate)}"
        val cp = res.evalWhiteCp ?: return "0.0"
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
        applyKeepScreenOn()
        if (rootRefresh144 && hudState.rootAvailable == true) {
            lifecycleScope.launch(Dispatchers.IO) {
                RootTurboManager.applyRefreshRate144Lock(true)
            }
        }
    }

    override fun onPause() {
        if (hudState.botEnabled && !hudState.botPaused) {
            pauseBot("Paused: App went to background")
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        if (rootRefresh144) {
            kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch {
                RootTurboManager.restoreRefreshRateIfLocked()
            }
        }
        super.onPause()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) applyKeepScreenOn()
    }

    override fun onDestroy() {
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        premoveWatchJob?.cancel()
        smartPremoveJob?.cancel()
        premoveDebounceJob?.cancel()
        manualSuggestionJob?.cancel()
        premoveSession.forceReset()
        isDestroyed = true
        botJob?.cancel()
        botJob = null
        playNowJob?.cancel()
        playNowJob = null
        botSession.invalidateTurn(clearPendingMove = true)
        webMoveHandler.removeCallbacksAndMessages(webMoveCallbackToken)
        arrowCanvas.onArrowTap = null
        if (rootRefresh144) {
            kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch {
                RootTurboManager.restoreRefreshRateIfLocked()
            }
        }
        engineCoordinator.close()
        // Detach before destroy to avoid native WebView leaks, then remove the bridge.
        try {
            (webView.parent as? ViewGroup)?.removeView(webView)
            webView.removeJavascriptInterface("MaiaBridge")
            webView.stopLoading()
            webView.destroy()
        } catch (_: Exception) {
        }
        rootContainerRef = null
        super.onDestroy()
    }

    companion object {
        private val TRUSTED_CHESS_DOMAINS = listOf("chess.com", "lichess.org")

        private fun isAllowedChessUrl(url: String?): Boolean {
            if (url.isNullOrBlank()) return false
            return try {
                val uri = Uri.parse(url)
                if (!uri.scheme.equals("https", ignoreCase = true)) return false
                val host = uri.host?.lowercase()?.trimEnd('.') ?: return false
                TRUSTED_CHESS_DOMAINS.any { domain -> host == domain || host.endsWith(".$domain") }
            } catch (_: Exception) {
                false
            }
        }

        private fun sanitizeChessUrl(url: String?): String =
            if (isAllowedChessUrl(url)) url!! else URL_CHESS_COM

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

              function parseClockMsFromText(txt) {
                if (!txt) return -1;
                var clean = String(txt).trim().replace(/,/g, '.');
                var m = clean.match(/(\d{1,3}):(\d{2})(?:\.(\d{1,2}))?/);
                if (m) {
                  var frac = m[3] ? (m[3].length === 1 ? parseInt(m[3], 10) * 100 : parseInt(m[3].substring(0, 2), 10) * 10) : 0;
                  return parseInt(m[1], 10) * 60000 + parseInt(m[2], 10) * 1000 + frac;
                }
                // Bullet low-clock decimal format e.g. '14.6' or '9.3'
                var d = clean.match(/(?:^|\s)(\d{1,2})\.(\d)(?:\s|$)/);
                if (d) return parseInt(d[1], 10) * 1000 + parseInt(d[2], 10) * 100;
                return -1;
              }

              function collectClocksMs(selectors, boardRect) {
                var found = [];
                var usedEls = [];
                for (var s = 0; s < selectors.length; s++) {
                  var els = document.querySelectorAll(selectors[s]);
                  for (var i = 0; i < els.length; i++) {
                    var el = els[i];
                    if (usedEls.indexOf(el) >= 0) continue;
                    usedEls.push(el);
                    var r = el.getBoundingClientRect();
                    if (r.width <= 0 || r.height <= 0) continue;
                    // Only clocks horizontally aligned with the main chessboard (ignore sidebar/micro clocks)
                    if (boardRect) {
                      var cx = r.left + r.width * 0.5;
                      if (cx < boardRect.left - 30 || cx > boardRect.right + 30) continue;
                    }
                    var ms = parseClockMsFromText(el.textContent || '');
                    if (ms < 0) continue;
                    found.push({ ms: ms, top: r.top + r.height * 0.5 });
                  }
                }
                found.sort(function(a, b) { return a.top - b.top; });
                return found;
              }

              function resolveOwnAndOppClock(clocks, playerWhite, flipped) {
                if (!clocks || clocks.length === 0) return { own: 0, opp: 0 };
                if (clocks.length === 1) return { own: clocks[0].ms, opp: 0 };
                var topMs = clocks[0].ms;
                var bottomMs = clocks[clocks.length - 1].ms;
                // In live games local player's pieces are at the bottom; map by playingAs + orientation when known.
                var bottomIsMe = !flipped;
                if (typeof playerWhite === 'boolean' && (playerWhite === !flipped || playerWhite !== !flipped)) {
                  bottomIsMe = (playerWhite === !flipped);
                }
                return bottomIsMe ? { own: bottomMs, opp: topMs } : { own: topMs, opp: bottomMs };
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

              function metaFlatFromPlacement(placement) {
                var cells = [];
                for (var i = 0; i < 64; i++) cells.push('.');
                var ranks = String(placement || '').split('/');
                for (var rIdx = 0; rIdx < ranks.length && rIdx < 8; rIdx++) {
                  var r = 7 - rIdx, f = 0;
                  for (var c = 0; c < ranks[rIdx].length; c++) {
                    var ch = ranks[rIdx].charAt(c);
                    if (ch >= '1' && ch <= '8') { f += parseInt(ch, 10); }
                    else { if (f >= 0 && f < 8) cells[r * 8 + f] = ch; f++; }
                  }
                }
                return cells.join('');
              }

              function syncMetaFromApiFen(parts) {
                window.__maiaFenPrevCells = metaFlatFromPlacement(parts[0]);
                window.__maiaFenCastle = parts[2] || '-';
                window.__maiaFenEp = parts[3] || '-';
                window.__maiaFenHalf = parseInt(parts[4] || '0', 10) || 0;
                window.__maiaFenFull = parseInt(parts[5] || '1', 10) || 1;
              }

              function removeCastleChars(rights, fromIdx, toIdx) {
                var out = rights === '-' ? '' : rights;
                function cut(chars) {
                  for (var k = 0; k < chars.length; k++) out = out.split(chars.charAt(k)).join('');
                }
                if (fromIdx === 4 || toIdx === 4) cut('KQ');
                if (fromIdx === 0 || toIdx === 0) cut('Q');
                if (fromIdx === 7 || toIdx === 7) cut('K');
                if (fromIdx === 60 || toIdx === 60) cut('kq');
                if (fromIdx === 56 || toIdx === 56) cut('q');
                if (fromIdx === 63 || toIdx === 63) cut('k');
                return out || '-';
              }

              function pickGridTransition(prev, curr, nextSide) {
                var expectedMover = nextSide === 'w' ? 'b' : 'w';
                var froms = [], tos = [];
                for (var i = 0; i < 64; i++) {
                  if (prev[i] !== '.' && prev[i] !== curr[i]) froms.push(i);
                  if (curr[i] !== '.' && curr[i] !== prev[i]) tos.push(i);
                }
                var best = null, bestScore = -1;
                for (var a = 0; a < froms.length; a++) {
                  var fi = froms[a], piece = prev[fi];
                  var fr = Math.floor(fi / 8), ff = fi % 8;
                  var isWhite = piece === piece.toUpperCase();
                  var colorGroup = isWhite ? 'w' : 'b';
                  for (var b = 0; b < tos.length; b++) {
                    var ti = tos[b], dr = Math.floor(ti / 8) - fr, df = Math.floor(ti % 8) - ff;
                    var adf = Math.abs(df), adr = Math.abs(dr);
                    var score = (colorGroup === expectedMover) ? 30 : 0;
                    var pl = piece.toLowerCase();
                    var ok = false;
                    if (pl === 'p') {
                      var dir = isWhite ? 1 : -1;
                      if (df === 0 && (dr === dir || dr === 2 * dir)) ok = true;
                      if (adf === 1 && dr === dir) ok = true;
                    } else if (pl === 'k') {
                      if ((adf <= 1 && adr <= 1 && (adf + adr) > 0) || (df === 2 || df === -2) && dr === 0) ok = true;
                      if (adr === 0 && adf === 2) score += 50;
                    } else if (pl === 'n') {
                      if ((adf === 1 && adr === 2) || (adf === 2 && adr === 1)) ok = true;
                    } else if (pl === 'b') {
                      if (adf === adr && adf > 0) ok = true;
                    } else if (pl === 'r') {
                      if ((df === 0 && dr !== 0) || (dr === 0 && df !== 0)) ok = true;
                    } else if (pl === 'q') {
                      if (adf === adr && adf > 0 || (df === 0 && dr !== 0) || (dr === 0 && df !== 0)) ok = true;
                    }
                    if (ok && score > bestScore) { bestScore = score; best = { from: fi, to: ti, piece: piece, fr: fr, ff: ff }; }
                  }
                }
                return best;
              }

              function buildFen(grid, side) {
                var ranks = [];
                var cells = [];
                for (var r = 7; r >= 0; r--) {
                  var s = '', empty = 0;
                  for (var f = 0; f < 8; f++) {
                    var p = grid[r][f];
                    cells.push(p || '.');
                    if (!p) { empty++; }
                    else { if (empty > 0) { s += empty; empty = 0; } s += p; }
                  }
                  if (empty > 0) s += empty;
                  ranks.push(s);
                }
                // cells above were pushed rank 7..0; rebuild in canonical r*8+f order.
                var ordered = [];
                for (var rr = 0; rr < 8; rr++) {
                  for (var ff = 0; ff < 8; ff++) ordered.push(grid[rr][ff] || '.');
                }
                var curr = ordered.join('');
                var prev = window.__maiaFenPrevCells || null;
                var castle = window.__maiaFenCastle;
                var ep = window.__maiaFenEp || '-';
                var half = window.__maiaFenHalf || 0;
                var full = window.__maiaFenFull || 1;

                if (castle === null || castle === undefined) {
                  var wk = (grid[0][4]==='K' && grid[0][7]==='R') ? 'K' : '';
                  var wq = (grid[0][4]==='K' && grid[0][0]==='R') ? 'Q' : '';
                  var bk = (grid[7][4]==='k' && grid[7][7]==='r') ? 'k' : '';
                  var bq = (grid[7][4]==='k' && grid[7][0]==='r') ? 'q' : '';
                  castle = (wk+wq+bk+bq) || '-';
                }

                if (prev === null) {
                  ep = '-'; half = 0; full = 1;
                } else if (curr !== prev) {
                  var tr = pickGridTransition(prev, curr, side);
                  if (tr) {
                    castle = removeCastleChars(castle, tr.from, tr.to);
                    ep = (tr.piece.toLowerCase() === 'p' && Math.abs(Math.floor(tr.to / 8) - tr.fr) === 2)
                      ? (String.fromCharCode(97 + tr.ff) + ((tr.fr + Math.floor(tr.to / 8)) / 2 + 1)) : '-';
                    var isCap = prev[tr.to] !== '.' || (tr.piece.toLowerCase() === 'p' && tr.ff !== (tr.to % 8));
                    half = (tr.piece.toLowerCase() === 'p' || isCap) ? 0 : (half + 1);
                    if (tr.piece === tr.piece.toLowerCase()) full++;
                  } else {
                    // Multi-move jump: keep only rights whose king/rook still occupy original squares.
                    var keep = '';
                    if (castle.indexOf('K') >= 0 && curr[4] === 'K' && curr[7] === 'R') keep += 'K';
                    if (castle.indexOf('Q') >= 0 && curr[4] === 'K' && curr[0] === 'R') keep += 'Q';
                    if (castle.indexOf('k') >= 0 && curr[60] === 'k' && curr[63] === 'r') keep += 'k';
                    if (castle.indexOf('q') >= 0 && curr[60] === 'k' && curr[56] === 'r') keep += 'q';
                    castle = keep || '-';
                    ep = '-'; half = 0;
                  }
                }
                window.__maiaFenPrevCells = curr;
                window.__maiaFenCastle = castle;
                window.__maiaFenEp = ep;
                window.__maiaFenHalf = half;
                window.__maiaFenFull = full;
                return ranks.join('/') + ' ' + side + ' ' + castle + ' ' + ep + ' ' + half + ' ' + full;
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
                var clocksInfo = resolveOwnAndOppClock(collectClocksMs(['.clock-component', '[data-cy="clock-time"]', '.clock-time-monospace'], rect), playerWhite, flipped);
                var clockMs = clocksInfo.own;
                var oppClockMs = clocksInfo.opp;
                var clockSec = clockMs > 0 ? Math.ceil(clockMs / 1000) : 0;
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
                      syncMetaFromApiFen(parts);
                      window.__maiaLastSide = parts[1] || 'w';
                      window.__maiaLastSrc = 'API';
                      return {
                        site: 'Chess.com', fen: finalFen, flipped: flipped, playerWhite: playerWhite,
                        turnSrc: 'API', clockSec: clockSec, clockMs: clockMs, oppClockMs: oppClockMs, oppRating: oppRating,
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
                  turnSrc: src, clockSec: clockSec, clockMs: clockMs, oppClockMs: oppClockMs, oppRating: oppRating,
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
                var clocksInfo = resolveOwnAndOppClock(collectClocksMs(['.rclock .time'], rect), playerWhite, flipped);
                var clockMs = clocksInfo.own;
                var oppClockMs = clocksInfo.opp;
                var clockSec = clockMs > 0 ? Math.ceil(clockMs / 1000) : 0;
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
                  turnSrc: src, clockSec: clockSec, clockMs: clockMs, oppClockMs: oppClockMs, oppRating: oppRating,
                  vw: window.innerWidth || 0, vh: window.innerHeight || 0,
                  left: rect.left, top: rect.top, right: rect.right, bottom: rect.bottom
                };
              }

              window.__maiaLastPayloadKey = '';
              var lastTickRunAt = 0;
              var observerTimer = null;
              var rafPending = false;
              function tick(force) {
                lastTickRunAt = Date.now();
                try {
                  // v20.2 Mid-Drag Phantom FEN Flicker Filter: skip transient frames while a piece is mid-drag
                  if (force !== true && document.querySelector('.dragging, piece.dragging, .piece.dragging')) {
                    return;
                  }
                  var data = extractChessCom() || extractLichess();
                  if (data && window.MaiaBridge) {
                    var pKey = data.fen + '|' + data.flipped + '|' + Math.round(data.left) + ',' + Math.round(data.top) + ',' + Math.round(data.right) + '|' + Math.round((data.clockMs || 0) / 250) + '|' + data.oppRating;
                    if (force === true || pKey !== window.__maiaLastPayloadKey) {
                      window.__maiaLastPayloadKey = pKey;
                      window.MaiaBridge.onBoardState(JSON.stringify(data));
                    }
                  }
                } catch (e) {}
              }

              window.__maiaForceTick = function() {
                if (observerTimer !== null) { clearTimeout(observerTimer); observerTimer = null; }
                tick(true);
              };
              // Clock refresh only; board mutations are handled by the coalesced observer below.
              setInterval(function() { tick(false); }, 150);
              function scheduleObservedTick() {
                if (observerTimer !== null || rafPending) return;
                var wait = Math.max(16, 75 - (Date.now() - lastTickRunAt));
                observerTimer = setTimeout(function() {
                  observerTimer = null;
                  if (rafPending) return;
                  rafPending = true;
                  requestAnimationFrame(function() {
                    rafPending = false;
                    tick(false);
                  });
                }, wait);
              }
              var obs = new MutationObserver(function() { scheduleObservedTick(); });
              obs.observe(document.body, { childList: true, subtree: true, attributes: true, attributeFilter: ['class', 'style'] });
              tick(true);
            })();
        """.trimIndent()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WebStudioHudOverlay(
    state: WebHudUiState,
    clockFlow: StateFlow<BotClockUiState>,
    delayProgressFlow: StateFlow<Float>,
    onBack: () -> Unit,
    onLoadSite: (String) -> Unit,
    onToggleArrows: () -> Unit,
    onTogglePanel: () -> Unit,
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
    onToggleLanguage: () -> Unit,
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
    onToggleRootRefresh144: () -> Unit,
    onToggleBot: () -> Unit,
    onToggleBotPause: () -> Unit,
    onOpenBotSettings: () -> Unit,
    onSelectBotPlayMode: (BotPlayMode) -> Unit,
    onSelectBotEngineStyle: (BotEngineStyle) -> Unit,
    onBotDelayChange: (Int) -> Unit,
    onBotDelayCommit: () -> Unit,
    onToggleBotBlunderGuard: () -> Unit,
    onToggleBotHumanVariation: () -> Unit,
    onToggleBotAutoStartNewGame: () -> Unit,
    onPlayBestMoveNow: () -> Unit,
    onToggleBulletTurbo: () -> Unit,
    onToggleBotHumanEnhance: () -> Unit,
    onToggleBotInstantAnim: () -> Unit,
    onToggleBotOpeningBook: () -> Unit,
    onToggleBotHumanTimeManagement: () -> Unit,
    onApplyBotPreset: (String) -> Unit,
    onSaveCustomBotPreset: (String) -> Unit,
    onDeleteCustomBotPreset: (String) -> Unit,
    onResetBotSettings: () -> Unit
) {
    var dockOffsetX by remember { mutableFloatStateOf(state.savedDockX) }
    var dockOffsetY by remember { mutableFloatStateOf(state.savedDockY) }
    var overlaySize by remember { mutableStateOf(IntSize.Zero) }
    var dockSize by remember { mutableStateOf(IntSize.Zero) }
    LaunchedEffect(state.savedDockX, state.savedDockY, overlaySize, dockSize) {
        val (cx, cy) = DockGeometry.clampOffset(
            state.savedDockX, state.savedDockY,
            overlaySize.width, overlaySize.height, dockSize.width, dockSize.height
        )
        dockOffsetX = cx
        dockOffsetY = cy
    }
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

    Box(modifier = Modifier.fillMaxSize().onSizeChanged { overlaySize = it }) {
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
        var selectedSettingsTab by remember { mutableIntStateOf(0) }
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .onSizeChanged { dockSize = it }
                .offset { IntOffset(dockOffsetX.roundToInt(), dockOffsetY.roundToInt()) }
                .alpha(dockAlpha)
                .pointerInput(dockSize, overlaySize) {
                    detectDragGestures(
                        onDragStart = { wakeDock() },
                        onDragEnd = { onSaveDockOffset(dockOffsetX, dockOffsetY) },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            val (nx, ny) = DockGeometry.clampOffset(
                                dockOffsetX + dragAmount.x, dockOffsetY + dragAmount.y,
                                overlaySize.width, overlaySize.height, dockSize.width, dockSize.height
                            )
                            dockOffsetX = nx
                            dockOffsetY = ny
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

            // Compact Maia Candidate Card (Rating Badge + SAN Move + Value / Policy label + Blunder Guard)
            if (state.preMovePreviews.isNotEmpty() && state.arrowsEnabled && !state.isPanelOpen && !state.isReviewOpen) {
                VerticalProMoveCard(
                    rows = state.preMovePreviews.map { item ->
                        ProMoveRowUi(
                            ratingBadge = item.ratingBadge.ifEmpty { "Maia" },
                            sanMove = item.sanMove,
                            evalLabel = item.evalLabel,
                            probFraction = item.probFraction,
                            accentColor = ComposeColor(Color.parseColor(item.accentHex)),
                            isBlunder = item.isBlunder,
                            blunderReason = item.blunderReason,
                            isConsensus = item.isConsensus,
                            isTopChoice = item.isTopChoice,
                            isRecommendedSafe = item.isRecommendedSafe
                        )
                    }
                )
            }

            BotQuickBar(
                enabled = state.botEnabled,
                paused = state.botPaused,
                status = state.botStatus,
                detail = state.botStatusDetail,
                configLabel = "${state.prefs.botEngineStyle.label} · ${state.prefs.botPlayMode.label}",
                clockFlow = clockFlow,
                delayProgressFlow = delayProgressFlow,
                uiLanguageBn = state.uiLanguageBn,
                onToggleBot = onToggleBot,
                onTogglePause = onToggleBotPause,
                onOpenSettings = onOpenBotSettings,
                lastMoveMs = state.botLastResponseMs
            )

            // Redesigned 2-Row Frosted Neon Glass Command Pill v2 (v19.0)
            MaiaCommandPillV2(
                evalScore = state.evalScore,
                detectedTimeControl = state.detectedTimeControl,
                isPuzzleMode = state.isPuzzleMode,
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
                onOpenEngineSettings = {
                    selectedSettingsTab = 1
                    if (!state.isPanelOpen) onTogglePanel()
                },
                onToggleArrows = onToggleArrows,
                onToggleFlip = onToggleFlip,
                onForceSync = onForceSync,
                onOpenReview = onOpenReview,
                onTogglePanel = onTogglePanel
            )
        }

        // v17.3 Minimal Glassmorphism + Subtle Neon Studio Drawer
        LaunchedEffect(state.botSettingsRequestTick) {
            if (state.botSettingsRequestTick > 0) selectedSettingsTab = 2
        }
        val theme = state.neonTheme
        val configuration = LocalConfiguration.current
        val isTabletWidth = configuration.screenWidthDp >= 600
        val isPhonePortrait = !isTabletWidth && configuration.screenHeightDp > configuration.screenWidthDp
        val isDockedPanel = state.dockedPanelMode && isTabletWidth
        AnimatedVisibility(
            visible = state.isPanelOpen,
            enter = if (isPhonePortrait) slideInVertically(initialOffsetY = { it }) + fadeIn(tween(220))
                else slideInHorizontally(initialOffsetX = { it }) + fadeIn(tween(220)),
            exit = if (isPhonePortrait) slideOutVertically(targetOffsetY = { it }) + fadeOut(tween(180))
                else slideOutHorizontally(targetOffsetX = { it }) + fadeOut(tween(180)),
            modifier = if (isPhonePortrait) Modifier.align(Alignment.BottomCenter).fillMaxWidth() else Modifier.align(Alignment.CenterEnd)
        ) {
            ProSettingsDrawer(
                state = state,
                isDockedPanel = isDockedPanel,
                isCompactSheet = isPhonePortrait,
                clockFlow = clockFlow,
                delayProgressFlow = delayProgressFlow,
                onToggleLanguage = onToggleLanguage,
                onResetDockOffset = { onSaveDockOffset(0f, 0f) },
                onBack = onBack,
                onTogglePanel = onTogglePanel,
                onOpenChangelog = onOpenChangelog,
                onLoadSite = onLoadSite,
                onOpenReview = onOpenReview,
                onCopyPgn = onCopyPgn,
                onToggleMyTurn = onToggleMyTurn,
                onToggleTurnOverride = onToggleTurnOverride,
                onApplyOppAutoElo = onApplyOppAutoElo,
                onToggleAutoMatchElo = onToggleAutoMatchElo,
                onSelectOppEloOffset = onSelectOppEloOffset,
                onSelectSpeed = onSelectSpeed,
                onElo1Change = onElo1Change,
                onElo2Change = onElo2Change,
                onEloCommit = onEloCommit,
                onOpacityChange = onOpacityChange,
                onOpacityCommit = onOpacityCommit,
                onTogglePref = onTogglePref,
                onToggleArrows = onToggleArrows,
                onToggleMultiPv = onToggleMultiPv,
                onToggleTactics = onToggleTactics,
                onTogglePassedPawns = onTogglePassedPawns,
                onToggleMoveBadges = onToggleMoveBadges,
                onToggleOnBoardTelemetryHud = onToggleOnBoardTelemetryHud,
                onToggleSoundAlerts = onToggleSoundAlerts,
                onToggleAdBlock = onToggleAdBlock,
                onToggleZenMode = onToggleZenMode,
                onToggleDockedPanel = onToggleDockedPanel,
                onToggleAutoSwitchModel = onToggleAutoSwitchModel,
                onActivateSlot = onActivateSlot,
                onDownloadSlot = onDownloadSlot,
                onCancelDownload = onCancelDownload,
                onImportSlot = onImportSlot,
                onDeleteSlot = onDeleteSlot,
                onRunMaiaSelfTest = onRunMaiaSelfTest,
                onToggleRootAntiKillRam = onToggleRootAntiKillRam,
                onToggleRootCpuBoost = onToggleRootCpuBoost,
                onToggleRootRefresh144 = onToggleRootRefresh144,
                onSelectNeonTheme = onSelectNeonTheme,
                onUpdatePalette = onUpdatePalette,
                onCheckAppUpdate = onCheckAppUpdate,
                selectedTab = selectedSettingsTab,
                onSelectTab = { selectedSettingsTab = it },
                onToggleBot = onToggleBot,
                onToggleBotPause = onToggleBotPause,
                onSelectBotPlayMode = onSelectBotPlayMode,
                onSelectBotEngineStyle = onSelectBotEngineStyle,
                onBotDelayChange = onBotDelayChange,
                onBotDelayCommit = onBotDelayCommit,
                onToggleBotBlunderGuard = onToggleBotBlunderGuard,
                onToggleBotHumanVariation = onToggleBotHumanVariation,
                onToggleBotAutoStartNewGame = onToggleBotAutoStartNewGame,
                onPlayBestMoveNow = onPlayBestMoveNow,
                onToggleBulletTurbo = onToggleBulletTurbo,
                onToggleBotHumanEnhance = onToggleBotHumanEnhance,
                onToggleBotInstantAnim = onToggleBotInstantAnim,
                onToggleBotOpeningBook = onToggleBotOpeningBook,
                onToggleBotHumanTimeManagement = onToggleBotHumanTimeManagement,
                onApplyBotPreset = onApplyBotPreset,
                onSaveCustomBotPreset = onSaveCustomBotPreset,
                onDeleteCustomBotPreset = onDeleteCustomBotPreset,
                onResetBotSettings = onResetBotSettings
            )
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
    private var boardRect = Rect()
    private var isFlipped = false
    private var analysis = AnalysisResult()
    private var premoveArrowMove: Move? = null
    private val premoveWhiteOutlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
        color = Color.argb(235, 255, 255, 255)
    }
    private var prefs = OverlayPreferences()
    private var showMultiPv = true
    var isTimeScramble = false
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

    private var animatedEvalRatio: Float = 0.5f
    private var evalAnimator: ValueAnimator? = null
    private var botHighlightSquare: Square? = null
    private var botHighlightProgress: Float = 0f
    private var botHighlightAnimator: ValueAnimator? = null
    private val botHighlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        color = Color.rgb(52, 211, 153)
    }
    private val botHighlightFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.rgb(34, 197, 94)
    }
    private var lastKnownEvalCp: Int? = null
    private var lastKnownEvalMate: Int? = null
    private var passedPawns: List<PassedPawnInfo> = emptyList()
    private var wdlProbs: WdlProbs = WdlProbs()
    private var boardInsights: BoardInsights = BoardInsights()
    private var hasMaiaInsight: Boolean = false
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
    private val dashedArrowFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val safeSqFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val safeSqGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val safeSqCorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val safeSqBracketPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val safeSqRect = RectF()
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

    fun showBotMoveHighlight(square: Square, durationMs: Long = 360L) {
        botHighlightSquare = square
        botHighlightAnimator?.cancel()
        botHighlightProgress = 0f
        botHighlightAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = durationMs
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                botHighlightProgress = it.animatedValue as Float
                invalidate()
            }
            start()
        }
        invalidate()
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        evalAnimator?.cancel()
        botHighlightAnimator?.cancel()
        dangerPulseAnimator?.cancel()
        dangerPulseAnimator = null
        badgePopAnimator?.cancel()
        badgePopAnimator = null
        badgeRippleAnimator?.cancel()
        badgeRippleAnimator = null
    }

    fun updateVisualState(
        res: AnalysisResult,
        p: OverlayPreferences,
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
        hasMaiaInsight: Boolean = false,
        showOnBoardTelemetryHud: Boolean = true,
        whiteKingSq: Square? = null,
        blackKingSq: Square? = null,
        premoveArrow: Move? = null
    ) {
        this.premoveArrowMove = premoveArrow
        this.palette = palette
        analysis = res
        prefs = p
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
        this.hasMaiaInsight = hasMaiaInsight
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
        botHighlightSquare?.let { sq ->
            if (botHighlightProgress < 1f) {
                val (row, col) = ChessBoard.squareToVisualRowCol(sq, isFlipped)
                val left = boardRect.left + col * sqW
                val top = boardRect.top + row * sqH
                val inset = sqSize * 0.09f
                val alphaScale = (1f - botHighlightProgress).coerceIn(0f, 1f)
                botHighlightFillPaint.alpha = (alphaScale * 58).toInt()
                canvas.drawRoundRect(left + inset, top + inset, left + sqW - inset, top + sqH - inset, sqSize * 0.18f, sqSize * 0.18f, botHighlightFillPaint)
                botHighlightPaint.alpha = (alphaScale * 255).toInt()
                botHighlightPaint.strokeWidth = sqSize * (0.06f + 0.04f * alphaScale)
                canvas.drawRoundRect(left + inset, top + inset, left + sqW - inset, top + sqH - inset, sqSize * 0.18f, sqSize * 0.18f, botHighlightPaint)
            } else {
                botHighlightSquare = null
            }
        }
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
        if (prefs.showThreatArrow && !prefs.stealthDotMode) {
            immediateThreat?.let { drawThreatArrow(canvas, it, sqSize) }
        }
        if (!prefs.stealthDotMode) {
            activeOpeningTrap?.let { drawOpeningTrapGuide(canvas, it, sqSize) }
        }

        val visibleMaia = if (showMultiPv && !isTimeScramble) {
            analysis.activeRecommendations(prefs.showMaia1, prefs.showMaia2).take(3)
        } else {
            analysis.activeRecommendations(prefs.showMaia1, prefs.showMaia2).take(1)
        }
        if (visibleMaia.isNotEmpty()) {
            val humanPalette = intArrayOf(
                Color.parseColor(palette.maia1Hex),
                Color.parseColor(palette.maia2Hex),
                Color.parseColor(palette.maia3Hex)
            )
            fun isRecUnsafe(r: EngineMoveRecommendation): Boolean =
                prefs.blunderShieldEnabled &&
                    (analysis.blunderMoves[r.move] != null || (analysis.blunderShieldTriggered && analysis.shieldedMaiaMove == r.move))

            val hasAnyBlunder = visibleMaia.any { isRecUnsafe(it) }
            val bestSafeMove = visibleMaia.firstOrNull { !isRecUnsafe(it) }?.move
            val drawOrder = visibleMaia.indices.sortedWith(
                compareBy<Int> { if (isRecUnsafe(visibleMaia[it])) 0 else 1 }.thenByDescending { it }
            )

            for (displayIdx in drawOrder) {
                val rec = visibleMaia[displayIdx]
                val originalRank = analysis.maiaTopMoves.indexOfFirst { it.move == rec.move }.coerceAtLeast(0)
                val (tx, ty) = squareCenter(rec.move.to)
                if (prefs.stealthDotMode) {
                    drawStealthDots(canvas, tx, ty, sqSize, listOf(rec))
                    continue
                }
                val isUnsafeMaia = isRecUnsafe(rec)
                val isPromotedSafe = !isUnsafeMaia && rec.move == bestSafeMove
                val alphaScale = when {
                    isUnsafeMaia -> 0.72f
                    isPromotedSafe -> 1.0f
                    displayIdx == 1 -> 0.92f
                    else -> 0.86f
                }
                val widthScale = when {
                    isUnsafeMaia -> 0.66f
                    isPromotedSafe && hasAnyBlunder -> 1.08f
                    displayIdx == 0 -> 1.0f
                    else -> 0.84f
                }
                val arrowCol = when {
                    isUnsafeMaia -> Color.parseColor("#EF4444")
                    isPromotedSafe && hasAnyBlunder -> Color.parseColor("#10B981")
                    else -> humanPalette[originalRank.coerceAtMost(2)]
                }
                if (isPromotedSafe) {
                    drawSafeMoveGlowingSquares(canvas, rec.move, sqW, sqH, Color.parseColor("#10B981"), strong = true)
                }
                drawCustomArrow(canvas, rec.move, arrowCol, 0f, sqSize, alphaScale, widthScale, dashed = isUnsafeMaia)
                if (prefs.showEvalTags) {
                    val ratingTag = when {
                        originalRank == 0 -> "${rec.elo ?: prefs.maiaElo1}"
                        originalRank == 1 && rec.elo != null -> "${rec.elo}"
                        else -> "Alt"
                    }
                    val tagBody = when {
                        isUnsafeMaia -> "⛔ Don't Play"
                        rec.mateIn == 1 -> "★ Mate 1"
                        isPromotedSafe && hasAnyBlunder -> "✓ Safe · ${rec.tagText}"
                        originalRank == 0 && analysis.dualEloAgreedOnTop -> "★ $ratingTag"
                        else -> "$ratingTag · ${rec.tagText}"
                    }
                    val pillColor = if (isUnsafeMaia) Color.parseColor("#EF4444") else arrowCol
                    drawSingleTagPill(
                        canvas, tx, ty, sqSize, tagBody, pillColor,
                        rec.mateIn == 1 || (isPromotedSafe && hasAnyBlunder), isUnsafeMaia
                    )
                }
            }
        }

        premoveArrowMove?.let { drawPremoveBlackArrow(canvas, it, sqSize) }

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
        hudCardBorderPaint.shader = if (hasMaiaInsight) {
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
        hudCardBorderPaint.color = if (hasMaiaInsight) Color.parseColor("#F59E0B") else Color.WHITE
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
        hudTextPaint.color = if (hasMaiaInsight) Color.parseColor("#FBBF24") else Color.parseColor("#94A3B8")
        val centerTxt = if (hasMaiaInsight) "Maia ✦ D ${wdlProbs.drawPct}%" else "D ${wdlProbs.drawPct}%"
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
    }

    private fun squareCenter(sq: Square): Pair<Float, Float> {
        val (row, col) = ChessBoard.squareToVisualRowCol(sq, isFlipped)
        val sqW = boardRect.width() / 8f
        val sqH = boardRect.height() / 8f
        return (boardRect.left + (col + 0.5f) * sqW) to (boardRect.top + (row + 0.5f) * sqH)
    }

    private fun drawPremoveBlackArrow(canvas: Canvas, move: Move, sqSize: Float) {
        val (tx, ty) = squareCenter(move.to)
        // Pure solid black arrow (#000000), crisp white outer edge so it also reads on dark squares.
        drawCustomArrow(
            canvas, move, Color.BLACK, 0f, sqSize, 1.0f, 1.08f,
            dashed = false, solidBlack = true, opaque = true, registerForTap = false
        )

        val text = "PREMOVE ${move.toUci()}"
        badgeTextPaint.textSize = (sqSize * 0.21f).coerceIn(15f, 26f)
        val tw = badgeTextPaint.measureText(text)
        val padH = sqSize * 0.12f
        val padV = sqSize * 0.08f
        val pillW = tw + padH * 2f
        val pillH = badgeTextPaint.textSize + padV * 2f
        val rect = resolveNonOverlappingTagRect(tx, ty, sqSize, pillW, pillH)
        val prevBg = badgeBgPaint.color
        val prevStroke = badgeBorderPaint.strokeWidth
        badgeBgPaint.color = Color.BLACK
        canvas.drawRoundRect(rect, pillH / 2f, pillH / 2f, badgeBgPaint)
        badgeBgPaint.color = prevBg
        badgeBorderPaint.color = Color.WHITE
        badgeBorderPaint.strokeWidth = (resources.displayMetrics.density * 1.3f).coerceIn(1.2f, 3f)
        canvas.drawRoundRect(rect, pillH / 2f, pillH / 2f, badgeBorderPaint)
        badgeBorderPaint.strokeWidth = prevStroke
        badgeTextPaint.color = Color.WHITE
        canvas.drawText(text, rect.left + padH, rect.centerY() + badgeTextPaint.textSize * 0.34f, badgeTextPaint)
    }

    private fun drawCustomArrow(
        canvas: Canvas,
        move: Move,
        baseColor: Int,
        lateralOffset: Float,
        sqSize: Float,
        alphaScale: Float,
        widthScale: Float,
        dashed: Boolean = false,
        solidBlack: Boolean = false,
        opaque: Boolean = false,
        registerForTap: Boolean = true
    ) {
        val (fx, fy) = squareCenter(move.from)
        val (tx, ty) = squareCenter(move.to)
        val dx = tx - fx
        val dy = ty - fy
        val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)
        val perpX = -dy / dist * lateralOffset
        val perpY = dx / dist * lateralOffset

        val alpha = if (opaque) 255 else (prefs.arrowOpacity.coerceIn(0.45f, 1f) * 244 * alphaScale).toInt().coerceIn(110, 255)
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
            // v21.1: Dedicated dashedArrowFillPaint so solid arrow Paint.alpha is NEVER corrupted!
            dashedArrowFillPaint.color = Color.argb((alpha * 0.48f).toInt().coerceIn(60, 145), r, g, b)
            canvas.drawPath(arrowPath, dashedArrowFillPaint)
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
        if (solidBlack) {
            premoveWhiteOutlinePaint.strokeWidth = (sqSize * 0.048f).coerceIn(3f, 5.5f)
            canvas.drawPath(arrowPath, premoveWhiteOutlinePaint)
        }

        // 3. Vivid solid LinearGradient fill (rich saturated tail -> luminous glowing head)
        if (solidBlack) {
            unifiedArrowFillPaint.shader = null
            unifiedArrowFillPaint.alpha = 255
            unifiedArrowFillPaint.color = Color.BLACK
            canvas.drawPath(arrowPath, unifiedArrowFillPaint)
        } else {
            val tailColor = Color.argb((alpha * 0.94f).toInt(), (r * 0.94f).toInt(), (g * 0.94f).toInt(), (b * 0.94f).toInt())
            val tipR = (r + (255 - r) * 0.16f).toInt().coerceAtMost(255)
            val tipG = (g + (255 - g) * 0.16f).toInt().coerceAtMost(255)
            val tipB = (b + (255 - b) * 0.16f).toInt().coerceAtMost(255)
            val tipColor = Color.argb(alpha, tipR, tipG, tipB)
            // Always reset Paint.alpha = 255 before shader so LinearGradient colors render at true full opacity.
            unifiedArrowFillPaint.alpha = 255
            unifiedArrowFillPaint.shader = LinearGradient(
                gradStartX, gradStartY, gradEndX, gradEndY,
                tailColor, tipColor, Shader.TileMode.CLAMP
            )
            canvas.drawPath(arrowPath, unifiedArrowFillPaint)
            unifiedArrowFillPaint.shader = null
        }

        // 4. Crisp subtle specular rim highlight
        unifiedArrowRimPaint.color = Color.argb((alpha * 0.44f).toInt(), 255, 255, 255)
        unifiedArrowRimPaint.strokeWidth = 1.5f
        canvas.drawPath(arrowPath, unifiedArrowRimPaint)

        // Register solid arrows only; premove indicator arrows never dispatch a move on tap.
        if (registerForTap) {
            val poolIndex = renderedArrows.size
            val savedPath = if (poolIndex < savedArrowPaths.size) {
                savedArrowPaths[poolIndex]
            } else {
                Path().also { savedArrowPaths.add(it) }
            }
            savedPath.set(arrowPath)
            renderedArrows.add(RenderedArrow(move, savedPath))
        }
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
        val minSq = minOf(sqW, sqH)
        val corner = (minSq * 0.16f).coerceIn(6f, 16f)
        val brightR = (r + (255 - r) * 0.25f).toInt().coerceAtMost(255)
        val brightG = (g + (255 - g) * 0.25f).toInt().coerceAtMost(255)
        val brightB = (b + (255 - b) * 0.25f).toInt().coerceAtMost(255)

        for (step in 0..1) {
            val isDest = step == 1
            val sq = if (isDest) move.to else move.from
            val (cx, cy) = squareCenter(sq)
            val left = cx - sqW / 2f
            val top = cy - sqH / 2f
            val inset = if (isDest) (minSq * 0.045f) else (minSq * 0.065f)
            safeSqRect.set(left + inset, top + inset, left + sqW - inset, top + sqH - inset)

            // Soft tint fill
            val baseA = if (isDest) (if (strong) 56 else 40) else (if (strong) 34 else 24)
            safeSqFillPaint.color = Color.argb(baseA, r, g, b)
            canvas.drawRoundRect(safeSqRect, corner, corner, safeSqFillPaint)

            // Outer ambient glow halo
            safeSqGlowPaint.strokeWidth = (minSq * (if (isDest) 0.11f else 0.075f)).coerceIn(5f, 12f)
            val haloA = if (isDest) (if (strong) 105 else 82) else (if (strong) 72 else 54)
            safeSqGlowPaint.color = Color.argb(haloA, r, g, b)
            canvas.drawRoundRect(safeSqRect, corner, corner, safeSqGlowPaint)

            // Crisp bright inner glowing border
            safeSqCorePaint.strokeWidth = (minSq * (if (isDest) 0.052f else 0.038f)).coerceIn(2.6f, 5.2f)
            safeSqCorePaint.color = Color.argb(if (isDest) 245 else 210, brightR, brightG, brightB)
            canvas.drawRoundRect(safeSqRect, corner, corner, safeSqCorePaint)

            // Crisp luminous corner brackets on destination square
            if (isDest) {
                val bLen = (minSq * 0.24f).coerceIn(10f, 24f)
                safeSqBracketPaint.strokeWidth = (minSq * 0.062f).coerceIn(3.2f, 6.2f)
                safeSqBracketPaint.color = Color.argb(255, 220, 255, 242)
                canvas.drawLine(safeSqRect.left, safeSqRect.top + bLen, safeSqRect.left, safeSqRect.top, safeSqBracketPaint)
                canvas.drawLine(safeSqRect.left, safeSqRect.top, safeSqRect.left + bLen, safeSqRect.top, safeSqBracketPaint)
                canvas.drawLine(safeSqRect.right - bLen, safeSqRect.top, safeSqRect.right, safeSqRect.top, safeSqBracketPaint)
                canvas.drawLine(safeSqRect.right, safeSqRect.top, safeSqRect.right, safeSqRect.top + bLen, safeSqBracketPaint)
                canvas.drawLine(safeSqRect.left, safeSqRect.bottom - bLen, safeSqRect.left, safeSqRect.bottom, safeSqBracketPaint)
                canvas.drawLine(safeSqRect.left, safeSqRect.bottom, safeSqRect.left + bLen, safeSqRect.bottom, safeSqBracketPaint)
                canvas.drawLine(safeSqRect.right - bLen, safeSqRect.bottom, safeSqRect.right, safeSqRect.bottom, safeSqBracketPaint)
                canvas.drawLine(safeSqRect.right, safeSqRect.bottom, safeSqRect.right, safeSqRect.bottom - bLen, safeSqBracketPaint)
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
        val prefix = ""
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
        badgeBorderPaint.color = Color.argb(190, 71, 85, 105)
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
