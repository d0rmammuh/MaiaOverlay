package com.maiavision

import android.graphics.Color
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.ViewSidebar
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import kotlinx.coroutines.flow.StateFlow
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maiavision.assets.MaiaModelSlot
import com.maiavision.assets.MaiaSlotStatus
import com.maiavision.data.BotEngineStyle
import com.maiavision.data.BotPlayMode
import com.maiavision.data.OverlayPreferences
import com.maiavision.data.PremoveMode
import com.maiavision.data.KeepScreenOnMode
import com.maiavision.data.SpeedPreset
import com.maiavision.engine.MaiaDiagnosticsSnapshot
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.Color as ComposeColor

// ═══════════════════════════════════════════════════════════════════════════════
// MAIA VISION v22.0 — MINIMAL PROFESSIONAL DARK DESIGN SYSTEM
// Background: #0B1020 | Surface: #131B2B | Primary: #24C5DE | Secondary: #A855F7
// ═══════════════════════════════════════════════════════════════════════════════

/** Single source of truth for Studio colors and sizes (shared by all three UI files). */
internal object MvColors {
    val Background = ComposeColor(0xFF0B1020)
    val CardSurface = ComposeColor(0xFF131B2B)
    val ElevatedSurface = ComposeColor(0xFF1A2438)
    val SubtleBorder = ComposeColor(0xFF23304A)
    val Divider = ComposeColor(0xFF1E2940)
    val PrimaryCyan = ComposeColor(0xFF24C5DE)
    val SecondaryPurple = ComposeColor(0xFFA855F7)
    val SuccessGreen = ComposeColor(0xFF10B981)
    val WarningYellow = ComposeColor(0xFFF59E0B)
    val DangerRed = ComposeColor(0xFFEF4444)
    val TextPrimary = ComposeColor(0xFFF8FAFC)
    val TextSecondary = ComposeColor(0xFF9FAEC4)
    val TextMuted = ComposeColor(0xFF7C8BA5)
}

internal object MvDimens {
    val CardRadius = 14.dp
    val ControlRadius = 10.dp
    val ChipRadius = 6.dp
    val ControlHeight = 40.dp
    val CardPadding = 12.dp
    val Gap = 8.dp
}

@Composable
internal fun MvCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(MvDimens.CardPadding),
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(MvDimens.CardRadius)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MvColors.CardSurface)
            .border(1.dp, MvColors.SubtleBorder, shape)
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(MvDimens.Gap),
        content = content
    )
}

@Composable
internal fun MvBadge(text: String, color: ComposeColor, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .height(22.dp)
            .clip(RoundedCornerShape(MvDimens.ChipRadius))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = color, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
    }
}

private enum class ProSubScreen {
    MAIN,
    MODEL_MANAGER,
    ROOT_TURBO
}

private data class ColorPickerTarget(
    val title: String,
    val currentHex: String,
    val onSelect: (String) -> Unit
)

@Composable
internal fun ProSettingsDrawer(
    state: WebHudUiState,
    isDockedPanel: Boolean,
    isCompactSheet: Boolean,
    clockFlow: StateFlow<BotClockUiState>,
    delayProgressFlow: StateFlow<Float>,
    onToggleLanguage: () -> Unit,
    onResetDockOffset: () -> Unit,
    onBack: () -> Unit,
    onTogglePanel: () -> Unit,
    onOpenChangelog: () -> Unit,
    onLoadSite: (String) -> Unit,
    onOpenReview: () -> Unit,
    onCopyPgn: () -> Unit,
    onToggleMyTurn: () -> Unit,
    onToggleTurnOverride: () -> Unit,
    onApplyOppAutoElo: () -> Unit,
    onToggleAutoMatchElo: () -> Unit,
    onSelectOppEloOffset: (Int) -> Unit,
    onSelectSpeed: (SpeedPreset) -> Unit,
    onElo1Change: (Int) -> Unit,
    onElo2Change: (Int) -> Unit,
    onEloCommit: () -> Unit,
    onOpacityChange: (Float) -> Unit,
    onOpacityCommit: () -> Unit,
    onTogglePref: ((OverlayPreferences) -> OverlayPreferences) -> Unit,
    onToggleArrows: () -> Unit,
    onToggleMultiPv: () -> Unit,
    onToggleTactics: () -> Unit,
    onTogglePassedPawns: () -> Unit,
    onToggleMoveBadges: () -> Unit,
    onToggleOnBoardTelemetryHud: () -> Unit,
    onToggleSoundAlerts: () -> Unit,
    onToggleAdBlock: () -> Unit,
    onToggleZenMode: () -> Unit,
    onToggleDockedPanel: () -> Unit,
    onToggleAutoSwitchModel: () -> Unit,
    onActivateSlot: (MaiaModelSlot) -> Unit,
    onDownloadSlot: (MaiaModelSlot) -> Unit,
    onCancelDownload: () -> Unit,
    onImportSlot: (MaiaModelSlot) -> Unit,
    onDeleteSlot: (MaiaModelSlot) -> Unit,
    onRunMaiaSelfTest: () -> Unit,
    onToggleRootAntiKillRam: () -> Unit,
    onToggleRootCpuBoost: () -> Unit,
    onToggleRootRefresh144: () -> Unit,
    onSelectNeonTheme: (StudioNeonTheme) -> Unit,
    onUpdatePalette: (ArrowColorPalette) -> Unit,
    onCheckAppUpdate: () -> Unit,
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    onToggleBot: () -> Unit,
    onToggleBotPause: () -> Unit,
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
    var activeSubScreen by remember { mutableStateOf(ProSubScreen.MAIN) }
    LaunchedEffect(selectedTab) {
        if (activeSubScreen != ProSubScreen.MAIN) {
            activeSubScreen = ProSubScreen.MAIN
        }
    }
    var activeColorPicker by remember { mutableStateOf<ColorPickerTarget?>(null) }
    var pendingDeleteSlot by remember { mutableStateOf<MaiaModelSlot?>(null) }

    val drawerShape = when {
        isCompactSheet -> RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
        isDockedPanel -> RoundedCornerShape(topStart = 18.dp, bottomStart = 18.dp)
        else -> RoundedCornerShape(16.dp)
    }

    BoxWithConstraints {
        val isWideTabletSheet = !isCompactSheet && !isDockedPanel && maxWidth >= 620.dp
        val drawerBaseMod = when {
            isCompactSheet -> Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.78f)
            isDockedPanel -> Modifier
                .width(348.dp)
                .fillMaxHeight()
            else -> Modifier
                .widthIn(min = 304.dp, max = if (isWideTabletSheet) 680.dp else 368.dp)
                .padding(bottom = 58.dp)
        }

        Box(
            modifier = drawerBaseMod
                .clip(drawerShape)
                .background(MvColors.Background.copy(alpha = 0.98f))
                .border(1.dp, MvColors.SubtleBorder, drawerShape)
        ) {
            Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding().imePadding()) {
                if (isCompactSheet) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MvColors.Background)
                            .padding(top = 7.dp, bottom = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 38.dp, height = 4.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(MvColors.TextMuted)
                        )
                    }
                }
                // ── STICKY HEADER & TABS ──
                AnimatedContent(
                    targetState = activeSubScreen,
                    transitionSpec = { fadeIn(tween(150)).togetherWith(fadeOut(tween(120))) },
                    label = "proStickyHeader"
                ) { sub ->
                    when (sub) {
                        ProSubScreen.MAIN -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MvColors.Background)
                                    .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // App header: every control shares a 32dp height
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ProIconAction(Icons.AutoMirrored.Rounded.ArrowBack, "Back", onClick = onBack)
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_maia_vision_logo),
                                        contentDescription = "Maia Vision",
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(MvDimens.ControlRadius))
                                    )
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { onOpenChangelog() }
                                    ) {
                                        Text(
                                            text = "Maia Vision",
                                            color = MvColors.TextPrimary,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                        val tc = if (state.detectedTimeControl.isNotEmpty()) " · ${state.detectedTimeControl}" else ""
                                        Text(
                                            text = "v${BuildConfig.VERSION_NAME} · ${state.site} · ${state.turnLabel}$tc",
                                            color = MvColors.TextSecondary,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .height(32.dp)
                                            .widthIn(min = 44.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MvColors.CardSurface)
                                            .clickable { onToggleLanguage() }
                                            .padding(horizontal = 7.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (state.uiLanguageBn) "EN" else "বাংলা",
                                            color = MvColors.PrimaryCyan,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                    }
                                    ProIconAction(Icons.Rounded.Close, "Close", onClick = onTogglePanel)
                                }

                                // Sticky tab bar
                                ProTabBar(
                                    selectedTab = selectedTab,
                                    onSelect = { onSelectTab(it) },
                                    botTabBadge = state.prefs.bulletTurboMode || state.botEnabled
                                )
                            }
                        }

                        ProSubScreen.MODEL_MANAGER -> {
                            ProSubScreenTopBar(
                                title = "Model Manager",
                                subtitle = "Maia-3 ONNX Slots",
                                statusText = "${state.slotStatuses.count { it.isInstalled }}/3 Slots",
                                statusColor = MvColors.PrimaryCyan,
                                onBack = { activeSubScreen = ProSubScreen.MAIN },
                                onClose = onTogglePanel
                            )
                        }

                        ProSubScreen.ROOT_TURBO -> {
                            val rootLabel = when (state.rootAvailable) {
                                true -> "Root Active"
                                false -> "Root Unavailable"
                                null -> "Checking..."
                            }
                            val rootCol = when (state.rootAvailable) {
                                true -> MvColors.SuccessGreen
                                false -> MvColors.TextMuted
                                null -> MvColors.WarningYellow
                            }
                            ProSubScreenTopBar(
                                title = "Root Turbo",
                                subtitle = "Performance Optimization",
                                statusText = rootLabel,
                                statusColor = rootCol,
                                onBack = { activeSubScreen = ProSubScreen.MAIN },
                                onClose = onTogglePanel
                            )
                        }
                    }
                }

                HorizontalDivider(color = MvColors.Divider, thickness = 1.dp)

                // ── SCROLLABLE BODY ──
                val scrollState = rememberScrollState()
                AnimatedContent(
                    targetState = activeSubScreen,
                    transitionSpec = {
                        if (targetState != ProSubScreen.MAIN) {
                            (slideInHorizontally(tween(180)) { it / 3 } + fadeIn(tween(160)))
                                .togetherWith(slideOutHorizontally(tween(150)) { -it / 4 } + fadeOut(tween(120)))
                        } else {
                            (slideInHorizontally(tween(180)) { -it / 3 } + fadeIn(tween(160)))
                                .togetherWith(slideOutHorizontally(tween(150)) { it / 4 } + fadeOut(tween(120)))
                        }
                    },
                    label = "proScreenNav"
                ) { sub ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(scrollState)
                            .padding(horizontal = 12.dp, vertical = 12.dp)
                            .padding(bottom = if (isCompactSheet) 24.dp else 0.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        when (sub) {
                            ProSubScreen.MAIN -> {
                                AnimatedContent(
                                    targetState = selectedTab,
                                    transitionSpec = { fadeIn(tween(160)).togetherWith(fadeOut(tween(120))) },
                                    label = "proTabFade"
                                ) { tab ->
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        when (tab) {
                                            0 -> ProPlayTab(
                                                state = state,
                                                onToggleAutoMatchElo = onToggleAutoMatchElo,
                                                onSelectOppEloOffset = onSelectOppEloOffset,
                                                onApplyOppAutoElo = onApplyOppAutoElo,
                                                onSelectSpeed = onSelectSpeed,
                                                onToggleMyTurn = onToggleMyTurn,
                                                onToggleTurnOverride = onToggleTurnOverride,
                                                onLoadSite = onLoadSite,
                                                onOpenReview = onOpenReview,
                                                onCopyPgn = onCopyPgn
                                            )

                                            1 -> ProEngineTab(
                                                state = state,
                                                useTwoColumns = isWideTabletSheet,
                                                onTogglePref = onTogglePref,
                                                onElo1Change = onElo1Change,
                                                onElo2Change = onElo2Change,
                                                onEloCommit = onEloCommit,
                                                onOpenModelManager = { activeSubScreen = ProSubScreen.MODEL_MANAGER },
                                                onOpenRootTurbo = { activeSubScreen = ProSubScreen.ROOT_TURBO }
                                            )

                                            2 -> ProBotTab(
                                                state = state,
                                                clockFlow = clockFlow,
                                                delayProgressFlow = delayProgressFlow,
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
                                                onResetBotSettings = onResetBotSettings,
                                                onElo1Change = onElo1Change,
                                                onEloCommit = onEloCommit,
                                                onTogglePref = onTogglePref
                                            )

                                            else -> ProDisplayTab(
                                                state = state,
                                                useTwoColumns = isWideTabletSheet,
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
                                                onOpacityChange = onOpacityChange,
                                                onOpacityCommit = onOpacityCommit,
                                                onSelectNeonTheme = onSelectNeonTheme,
                                                onPickArrowColor = { activeColorPicker = it },
                                                onUpdatePalette = onUpdatePalette,
                                                onCheckAppUpdate = onCheckAppUpdate,
                                                onResetDockOffset = onResetDockOffset
                                            )
                                        }
                                    }
                                }
                            }

                            ProSubScreen.MODEL_MANAGER -> {
                                ProModelManagerScreen(
                                    activeSlot = state.activeSlot,
                                    slotStatuses = state.slotStatuses,
                                    autoSwitchByTc = state.autoSwitchModelByTc,
                                    downloadingSlot = state.downloadingSlot,
                                    downloadProgressPct = state.downloadProgressPct,
                                    downloadProgressLabel = state.downloadProgressLabel,
                                    isSwitchingModel = state.isSwitchingModel,
                                    diagnostics = state.maiaDiagnostics,
                                    isTestingMaia = state.isTestingMaia,
                                    onToggleAutoSwitch = onToggleAutoSwitchModel,
                                    onActivateSlot = onActivateSlot,
                                    onDownloadSlot = onDownloadSlot,
                                    onCancelDownload = onCancelDownload,
                                    onImportSlot = onImportSlot,
                                    onRequestDeleteSlot = { pendingDeleteSlot = it },
                                    onRunSelfTest = onRunMaiaSelfTest
                                )
                            }

                            ProSubScreen.ROOT_TURBO -> {
                                ProRootTurboScreen(
                                    rootAvailable = state.rootAvailable,
                                    antiKillRam = state.rootAntiKillRam,
                                    cpuBoost = state.rootCpuBoost,
                                    refresh144 = state.rootRefresh144,
                                    onToggleAntiKill = onToggleRootAntiKillRam,
                                    onToggleCpuBoost = onToggleRootCpuBoost,
                                    onToggleRefresh144 = onToggleRootRefresh144
                                )
                            }
                        }

                        // Minimal Footer
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenChangelog() }
                                .padding(top = 2.dp, bottom = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Maia Vision v${BuildConfig.VERSION_NAME} · Made by @Dormammuh · What's New",
                                color = MvColors.TextMuted,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }
    }

    // Collapsed Arrow Color Picker Dialog
    activeColorPicker?.let { target ->
        ProColorPickerDialog(
            title = target.title,
            selectedHex = target.currentHex,
            onSelect = { hex ->
                target.onSelect(hex)
                activeColorPicker = null
            },
            onDismiss = { activeColorPicker = null }
        )
    }

    // Delete Model Confirmation Dialog
    pendingDeleteSlot?.let { slot ->
        AlertDialog(
            onDismissRequest = { pendingDeleteSlot = null },
            containerColor = MvColors.CardSurface,
            titleContentColor = MvColors.TextPrimary,
            textContentColor = MvColors.TextSecondary,
            title = { Text("Delete ${slot.title}?", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = { Text("Remove ${slot.fileName} from device storage? You can re-download or import it anytime.", fontSize = 12.5.sp) },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteSlot(slot)
                    pendingDeleteSlot = null
                }) {
                    Text("Delete", color = MvColors.DangerRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteSlot = null }) {
                    Text("Cancel", color = MvColors.TextSecondary)
                }
            }
        )
    }
}

// ═══════════════════════════════════════════════════════════════════════════════
// TAB 0: PLAY — Match & Game Controls
// ═══════════════════════════════════════════════════════════════════════════════

@Composable
private fun ProPlayTab(
    state: WebHudUiState,
    onToggleAutoMatchElo: () -> Unit,
    onSelectOppEloOffset: (Int) -> Unit,
    onApplyOppAutoElo: () -> Unit,
    onSelectSpeed: (SpeedPreset) -> Unit,
    onToggleMyTurn: () -> Unit,
    onToggleTurnOverride: () -> Unit,
    onLoadSite: (String) -> Unit,
    onOpenReview: () -> Unit,
    onCopyPgn: () -> Unit
) {
    // 1. Game status (opening book line lives in the same card)
    MvCard {
        ProStatusRow(
            icon = Icons.Rounded.GpsFixed,
            tint = MvColors.PrimaryCyan,
            title = state.openingName,
            subtitle = if (state.moveCount >= 2) {
                "Live Accuracy: ${state.accuracyPct}% · ${state.moveCount} moves"
            } else {
                "Ready for live move tracking"
            },
            trailing = {
                Box(Modifier.size(8.dp).clip(CircleShape).background(MvColors.SuccessGreen))
            }
        )
        if (state.openingBookStrip != null) {
            HorizontalDivider(color = MvColors.Divider, thickness = 1.dp)
            Text(state.openingBookStrip, color = MvColors.SuccessGreen, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        }
    }

    // 2. Platform + pace + turn
    ProSectionCard(heading = "Game Setup") {
        ProMiniLabel("Platform")
        ProSegmentedControl(
            options = listOf("Chess.com", "Lichess"),
            selectedIndex = if (state.site == "Lichess") 1 else 0,
            onSelect = { idx ->
                onLoadSite(if (idx == 0) WebChessActivity.URL_CHESS_COM else WebChessActivity.URL_LICHESS)
            }
        )
        ProMiniLabel("Speed Profile")
        val presets = SpeedPreset.entries
        ProSegmentedControl(
            options = presets.map { it.shortLabel },
            selectedIndex = presets.indexOf(state.prefs.speedPreset).coerceAtLeast(0),
            onSelect = { onSelectSpeed(presets[it]) }
        )
        ProMiniLabel("Turn Control")
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ProTogglePill(
                label = if (state.myTurnOnly) "My Turn: ON" else "My Turn: OFF",
                active = state.myTurnOnly,
                modifier = Modifier.weight(1f),
                onClick = onToggleMyTurn
            )
            val turnText = when (state.manualTurnOverride) {
                com.maiavision.chess.Color.WHITE -> "Turn: White*"
                com.maiavision.chess.Color.BLACK -> "Turn: Black*"
                null -> "Turn: Auto"
            }
            ProTogglePill(
                label = turnText,
                active = state.manualTurnOverride != null,
                modifier = Modifier.weight(1f),
                onClick = onToggleTurnOverride
            )
        }
    }

    // 3. Opponent strength
    ProSectionCard(heading = "Opponent") {
        val oppLabel = if (state.opponentRating != null) {
            "Auto-Match Opp ELO (${state.opponentRating} +${state.oppEloOffset})"
        } else {
            "Auto-Match Opp ELO (+${state.oppEloOffset})"
        }
        ProSettingRow(
            title = oppLabel,
            description = "Match opponent strength automatically",
            icon = Icons.Rounded.EmojiEvents,
            iconTint = MvColors.WarningYellow,
            checked = state.autoMatchOppElo,
            onToggle = onToggleAutoMatchElo
        )
        AnimatedVisibility(visible = state.autoMatchOppElo) {
            val offsets = listOf(0, 50, 100, 200, 300, 400)
            ProSegmentedControl(
                options = offsets.map { "+$it" },
                selectedIndex = offsets.indexOf(state.oppEloOffset).coerceAtLeast(0),
                onSelect = { onSelectOppEloOffset(offsets[it]) }
            )
        }
        if (state.opponentRating != null) {
            ProButton(
                label = "Apply Opponent ELO (${state.opponentRating} +${state.oppEloOffset})",
                modifier = Modifier.fillMaxWidth(),
                onClick = onApplyOppAutoElo
            )
        }
    }

    // 4. Equal action buttons
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ProButton("Review", Modifier.weight(1f), icon = Icons.Rounded.BarChart, onClick = onOpenReview)
        ProButton("Copy PGN", Modifier.weight(1f), icon = Icons.Rounded.ContentCopy, accent = MvColors.TextPrimary, onClick = onCopyPgn)
    }
}

// ═══════════════════════════════════════════════════════════════════════════════
// TAB 1: ENGINE — 5 Logical Groups + 2 Dedicated Navigation Cards
// ═══════════════════════════════════════════════════════════════════════════════

@Composable
private fun ProEngineTab(
    state: WebHudUiState,
    useTwoColumns: Boolean,
    onTogglePref: ((OverlayPreferences) -> OverlayPreferences) -> Unit,
    onElo1Change: (Int) -> Unit,
    onElo2Change: (Int) -> Unit,
    onEloCommit: () -> Unit,
    onOpenModelManager: () -> Unit,
    onOpenRootTurbo: () -> Unit
) {
    var showPresetsInfo by remember { mutableStateOf(false) }

    MvCard {
        ProStatusRow(
            icon = Icons.Rounded.Psychology,
            tint = if (state.maiaDiagnostics.isLoaded) MvColors.SuccessGreen else MvColors.WarningYellow,
            title = "Maia Neural Engine",
            subtitle = "${state.activeSlot?.title ?: "No Model"} · ${state.engineStatusLabel}",
            trailing = { MvBadge("ONLY ENGINE", MvColors.SuccessGreen) }
        )
    }

    ProSectionCard(
        heading = "Quick Presets",
        headerAction = {
            ProIconAction(
                Icons.Rounded.Info,
                "Preset Info",
                tint = if (showPresetsInfo) MvColors.PrimaryCyan else MvColors.TextSecondary,
                onClick = { showPresetsInfo = !showPresetsInfo }
            )
        }
    ) {
        val selectedPresetIdx = when {
            state.prefs.maiaLookaheadCandidates <= 3 && state.prefs.maiaLookaheadPolicyPct >= 75 -> 0
            state.prefs.maiaLookaheadCandidates >= 5 && state.prefs.maiaLookaheadPolicyPct <= 65 -> 2
            else -> 1
        }
        ProSegmentedControl(
            options = listOf("Bullet Fast", "Balanced", "Deep Human"),
            selectedIndex = selectedPresetIdx,
            onSelect = { idx ->
                when (idx) {
                    0 -> onTogglePref {
                        it.copy(
                            blunderShieldEnabled = true,
                            maiaProOpponentLock = true,
                            maiaHumanLookahead = true,
                            maiaLookaheadCandidates = 3,
                            maiaLookaheadPolicyPct = 78,
                            maiaValueScoring = true
                        )
                    }
                    1 -> onTogglePref {
                        it.copy(
                            blunderShieldEnabled = true,
                            maiaProOpponentLock = true,
                            maiaHumanLookahead = true,
                            maiaLookaheadCandidates = 4,
                            maiaLookaheadPolicyPct = 70,
                            maiaValueScoring = true
                        )
                    }
                    else -> onTogglePref {
                        it.copy(
                            blunderShieldEnabled = true,
                            maiaProOpponentLock = true,
                            maiaHumanLookahead = true,
                            maiaLookaheadCandidates = 5,
                            maiaLookaheadPolicyPct = 60,
                            maiaValueScoring = true
                        )
                    }
                }
            }
        )
        AnimatedVisibility(visible = showPresetsInfo) {
            Text(
                text = "Bullet Fast: 3 candidates, 78% Policy, faster turnaround.\nBalanced: 4 candidates, 70% Policy for everyday play.\nDeep Human: 5 candidates, 60% Policy for deeper Value lookahead. Changes apply immediately to the current position.",
                color = MvColors.TextSecondary,
                fontSize = 11.5.sp,
                lineHeight = 16.sp
            )
        }
    }

    ProResponsivePair(
        useTwoColumns = useTwoColumns,
        first = {
            ProSectionCard(heading = "Maia Strength") {
                ProCompactSlider(
                    label = "Maia Primary ELO",
                    value = state.prefs.maiaElo1,
                    minValue = 600,
                    maxValue = 2600,
                    step = 50,
                    infoNote = "Primary human playing strength and Maia Policy profile.",
                    onValueChange = onElo1Change,
                    onFinished = onEloCommit
                )
                HorizontalDivider(color = MvColors.Divider, thickness = 1.dp)
                ProCompactSlider(
                    label = "Maia Secondary ELO",
                    value = state.prefs.maiaElo2,
                    minValue = 600,
                    maxValue = 2600,
                    step = 50,
                    accent = MvColors.SecondaryPurple,
                    infoNote = "Second Maia perspective used for diversity and consensus.",
                    onValueChange = onElo2Change,
                    onFinished = onEloCommit
                )
            }
        },
        second = {
            ProSectionCard(heading = "Human Lookahead Tuning") {
                ProCompactSlider(
                    label = "Lookahead Candidates",
                    value = state.prefs.maiaLookaheadCandidates,
                    minValue = 2,
                    maxValue = 5,
                    step = 1,
                    infoNote = "2–3 candidates for faster replies; 4–5 checks more Maia options.",
                    onValueChange = { v -> onTogglePref { it.copy(maiaLookaheadCandidates = v) } },
                    onFinished = {}
                )
                HorizontalDivider(color = MvColors.Divider, thickness = 1.dp)
                ProCompactSlider(
                    label = "Policy Intuition %",
                    value = state.prefs.maiaLookaheadPolicyPct,
                    minValue = 55,
                    maxValue = 85,
                    step = 5,
                    valueSuffix = "%",
                    accent = MvColors.SecondaryPurple,
                    infoNote = "Higher % trusts natural Maia moves; lower % leans on Maia Value head.",
                    onValueChange = { v -> onTogglePref { it.copy(maiaLookaheadPolicyPct = v) } },
                    onFinished = {}
                )
            }
        }
    )

    ProSectionCard(heading = "Maia Behaviour") {
        ProSettingRow(
            title = "Maia Pro Opponent Lock",
            description = "Assume equal opponent ELO for solid play",
            icon = Icons.Rounded.VerifiedUser,
            iconTint = MvColors.PrimaryCyan,
            checked = state.prefs.maiaProOpponentLock,
            guide = SettingGuideInfo(
                howItWorks = "নিজের আর প্রতিপক্ষের ELO সমান ধরে Maia-র সবচেয়ে সলিড চাল বাছাই করে।",
                bestSetting = "ON রাখুন (বিশেষ করে ১৮০০+ প্রতিপক্ষের বিরুদ্ধে)।",
                avoidSetting = "প্রতিপক্ষের রেটিং অনুযায়ী ট্র্যাপ স্টাইল চাইলে OFF রাখতে পারেন।"
            ),
            onToggle = { onTogglePref { it.copy(maiaProOpponentLock = !it.maiaProOpponentLock) } }
        )
        HorizontalDivider(color = MvColors.Divider, thickness = 1.dp)
        ProSettingRow(
            title = "Maia-3 Human Lookahead",
            description = "2-ply opponent-reply check before ranking (skips only under 20s scramble)",
            icon = Icons.Rounded.AutoAwesome,
            iconTint = MvColors.SecondaryPurple,
            checked = state.prefs.maiaHumanLookahead,
            guide = SettingGuideInfo(
                howItWorks = "Maia-র শীর্ষ চালগুলোর বিরুদ্ধে প্রতিপক্ষের জবাব ২ ধাপ এগিয়ে Maia Value দিয়ে যাচাই করে।",
                bestSetting = "Blitz/Rapid ও স্বাভাবিক Bullet ঘড়িতে ON রাখুন।",
                avoidSetting = "১২-০ ধাপের instant policy চাইলে বা খুব কম ঘড়িতে OFF করুন।"
            ),
            onToggle = { onTogglePref { it.copy(maiaHumanLookahead = !it.maiaHumanLookahead) } }
        )
        HorizontalDivider(color = MvColors.Divider, thickness = 1.dp)
        ProSettingRow(
            title = "Maia Value Candidate Scoring",
            description = "Value-head eval labels and win-probability scores per candidate",
            icon = Icons.Rounded.BarChart,
            iconTint = MvColors.PrimaryCyan,
            checked = state.prefs.maiaValueScoring,
            onToggle = { onTogglePref { it.copy(maiaValueScoring = !it.maiaValueScoring) } }
        )
        HorizontalDivider(color = MvColors.Divider, thickness = 1.dp)
        ProSettingRow(
            title = "Tactical Blunder Shield",
            description = "Maia Value-drop guard plus exact mate-in-1 and hanging-piece checks",
            icon = Icons.Rounded.Shield,
            iconTint = MvColors.SuccessGreen,
            checked = state.prefs.blunderShieldEnabled,
            guide = SettingGuideInfo(
                howItWorks = "Maia Value-তে বড় পড়তি, পিস হ্যাং বা Mate-in-1 ধরলে লাল সতর্কতা দেখায় এবং নিরাপদ Maia চালকে #1 করে।",
                bestSetting = "সাধারণ খেলায় ON রাখুন — এন্ডগেমে অটোমেটিক আরও স্পষ্ট থ্রেশহোল্ড ব্যবহার করে।",
                avoidSetting = "সতর্কতা ছাড়া অপরিবর্তিত Maia ranking দেখতে চাইলে OFF করুন।"
            ),
            onToggle = { onTogglePref { it.copy(blunderShieldEnabled = !it.blunderShieldEnabled) } }
        )
    }

    val installedCount = state.slotStatuses.count { it.isInstalled }
    ProResponsivePair(
        useTwoColumns = useTwoColumns,
        first = {
            ProNavCard(
                title = "Maia-3 Model Manager",
                subtitle = "${state.activeSlot?.shortTag ?: "None"} active · Auto-Switch ${if (state.autoSwitchModelByTc) "ON" else "OFF"}",
                icon = Icons.Rounded.Psychology,
                iconTint = MvColors.PrimaryCyan,
                badgeText = "$installedCount/3",
                badgeColor = MvColors.PrimaryCyan,
                onClick = onOpenModelManager
            )
        },
        second = {
            val rootActive = state.rootAvailable == true
            val tweaksOn = listOf(state.rootAntiKillRam, state.rootCpuBoost, state.rootRefresh144).count { it }
            ProNavCard(
                title = "Root Turbo",
                subtitle = "$tweaksOn/3 performance tweaks on",
                icon = Icons.Rounded.Bolt,
                iconTint = MvColors.WarningYellow,
                badgeText = if (rootActive) "Root Active" else "Unavailable",
                badgeColor = if (rootActive) MvColors.SuccessGreen else MvColors.TextMuted,
                onClick = onOpenRootTurbo
            )
        }
    )
}

// ═══════════════════════════════════════════════════════════════════════════════
// DEDICATED SCREEN 1: MAIA-3 MODEL MANAGER
// ═══════════════════════════════════════════════════════════════════════════════

@Composable
private fun ProModelManagerScreen(
    activeSlot: MaiaModelSlot?,
    slotStatuses: List<MaiaSlotStatus>,
    autoSwitchByTc: Boolean,
    downloadingSlot: MaiaModelSlot?,
    downloadProgressPct: Int,
    downloadProgressLabel: String,
    isSwitchingModel: Boolean,
    diagnostics: MaiaDiagnosticsSnapshot,
    isTestingMaia: Boolean,
    onToggleAutoSwitch: () -> Unit,
    onActivateSlot: (MaiaModelSlot) -> Unit,
    onDownloadSlot: (MaiaModelSlot) -> Unit,
    onCancelDownload: () -> Unit,
    onImportSlot: (MaiaModelSlot) -> Unit,
    onRequestDeleteSlot: (MaiaModelSlot) -> Unit,
    onRunSelfTest: () -> Unit
) {
    val installedCount = slotStatuses.count { it.isInstalled }

    // Model Storage Summary Card (slot count is already shown in the top bar)
    ProSectionCard {
        ProStatusRow(
            icon = Icons.Rounded.Memory,
            tint = MvColors.PrimaryCyan,
            title = "$installedCount Models Installed",
            subtitle = "${activeSlot?.title ?: "No model"} currently active"
        )
        HorizontalDivider(color = MvColors.Divider, thickness = 1.dp)
        ProSettingRow(
            title = "Auto-Switch by Time Control",
            description = "Bullet · 5M / Blitz · 23M / Rapid · 79M",
            icon = Icons.Rounded.Speed,
            iconTint = MvColors.PrimaryCyan,
            checked = autoSwitchByTc,
            onToggle = onToggleAutoSwitch
        )
    }

    // Active Download Progress Banner
    if (downloadingSlot != null) {
        ProSectionCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Downloading ${downloadingSlot.title} ($downloadProgressPct%)",
                    color = MvColors.PrimaryCyan,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                TextButton(onClick = onCancelDownload, contentPadding = PaddingValues(horizontal = 8.dp)) {
                    Text("Cancel", color = MvColors.DangerRed, fontSize = 11.5.sp)
                }
            }
            LinearProgressIndicator(
                progress = { (downloadProgressPct / 100f).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(4.dp)),
                color = MvColors.PrimaryCyan,
                trackColor = MvColors.ElevatedSurface
            )
            if (downloadProgressLabel.isNotBlank()) {
                Text(downloadProgressLabel, color = MvColors.TextSecondary, fontSize = 11.sp)
            }
        }
    }

    // Installed Models List
    ProSectionCard(heading = "Installed Models") {
        MaiaModelSlot.entries.forEachIndexed { idx, slot ->
            val status = slotStatuses.firstOrNull { it.slot == slot }
            val isInstalled = status?.isInstalled == true
            val isActive = activeSlot == slot && isInstalled
            val sizeText = status?.sizeLabel ?: "~${slot.approxSizeMb} MB"
            val fileText = status?.fileName?.ifBlank { slot.fileName } ?: slot.fileName
            var menuExpanded by remember(slot) { mutableStateOf(false) }

            if (idx > 0) HorizontalDivider(color = MvColors.Divider, thickness = 1.dp)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val slotTint = when (slot) {
                    MaiaModelSlot.FAST -> MvColors.WarningYellow
                    MaiaModelSlot.BALANCED -> MvColors.PrimaryCyan
                    MaiaModelSlot.PRO -> MvColors.SecondaryPurple
                }
                ProIconBadge(
                    icon = when (slot) {
                        MaiaModelSlot.FAST -> Icons.Rounded.Bolt
                        MaiaModelSlot.BALANCED -> Icons.Rounded.Tune
                        MaiaModelSlot.PRO -> Icons.Rounded.Psychology
                    },
                    tint = slotTint
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = slot.title,
                            color = MvColors.TextPrimary,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "${slot.recommendedTc} · $sizeText",
                        color = MvColors.TextSecondary,
                        fontSize = 11.5.sp
                    )
                    Text(
                        text = fileText,
                        color = MvColors.TextMuted,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Fixed-width action column keeps every row aligned
                Box(modifier = Modifier.width(60.dp), contentAlignment = Alignment.CenterEnd) {
                    when {
                        isActive -> MvBadge("ACTIVE", MvColors.SuccessGreen)
                        isInstalled -> ProButton(
                            label = "Use",
                            modifier = Modifier.fillMaxWidth(),
                            height = 32.dp,
                            enabled = !isSwitchingModel,
                            onClick = { onActivateSlot(slot) }
                        )
                        else -> ProButton(
                            label = "Get",
                            modifier = Modifier.fillMaxWidth(),
                            height = 32.dp,
                            accent = MvColors.TextPrimary,
                            enabled = downloadingSlot == null,
                            onClick = { onDownloadSlot(slot) }
                        )
                    }
                }

                // More Menu (File Access & Delete)
                Box {
                    IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "More", tint = MvColors.TextSecondary, modifier = Modifier.size(18.dp))
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = MvColors.ElevatedSurface
                    ) {
                        DropdownMenuItem(
                            text = { Text("Import Local ONNX", color = MvColors.TextPrimary, fontSize = 12.5.sp) },
                            leadingIcon = { Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = MvColors.PrimaryCyan, modifier = Modifier.size(16.dp)) },
                            onClick = {
                                menuExpanded = false
                                onImportSlot(slot)
                            }
                        )
                        if (isInstalled) {
                            DropdownMenuItem(
                                text = { Text("Delete Model", color = MvColors.DangerRed, fontSize = 12.5.sp) },
                                leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null, tint = MvColors.DangerRed, modifier = Modifier.size(16.dp)) },
                                onClick = {
                                    menuExpanded = false
                                    onRequestDeleteSlot(slot)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    ProButton(
        label = if (isTestingMaia) "Running Live Self-Test..." else "Run Live Self-Test",
        modifier = Modifier.fillMaxWidth(),
        icon = Icons.Rounded.Speed,
        enabled = !isTestingMaia,
        onClick = onRunSelfTest
    )

    if (diagnostics.isLoaded || diagnostics.lastError != null) {
        val diagColor = if (diagnostics.lastError != null) MvColors.DangerRed else MvColors.SuccessGreen
        val summary = if (diagnostics.lastError != null) {
            "Error: ${diagnostics.lastError}"
        } else {
            "${diagnostics.healthStatus} · ${diagnostics.tokenShape} · ${diagnostics.lastInferenceMs}ms · Top: ${diagnostics.lastTopMove.ifBlank { "Ready" }}"
        }
        Text(
            text = summary,
            color = diagColor,
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace
        )
    }
}

// ═══════════════════════════════════════════════════════════════════════════════
// DEDICATED SCREEN 2: ROOT TURBO — Performance Optimization
// ═══════════════════════════════════════════════════════════════════════════════

@Composable
private fun ProRootTurboScreen(
    rootAvailable: Boolean?,
    antiKillRam: Boolean,
    cpuBoost: Boolean,
    refresh144: Boolean,
    onToggleAntiKill: () -> Unit,
    onToggleCpuBoost: () -> Unit,
    onToggleRefresh144: () -> Unit
) {
    ProSectionCard(heading = "Performance Optimization") {
        ProSettingRow(
            title = "Anti-Kill RAM Lock",
            description = "Keep ONNX model alive in RAM",
            icon = Icons.Rounded.Security,
            iconTint = MvColors.SuccessGreen,
            checked = antiKillRam,
            guide = SettingGuideInfo(
                howItWorks = "Root (su) দিয়ে প্রসেসের oom_score_adj = -500 সেট করে যাতে Android ব্যাকগ্রাউন্ডে 79M মডেল কিল না করে।",
                bestSetting = "Root থাকলে ON রাখুন।",
                avoidSetting = "নন-রুট ডিভাইসে এটি সেফলি কোনো কাজ করে না।"
            ),
            onToggle = onToggleAntiKill
        )
        HorizontalDivider(color = MvColors.Divider, thickness = 1.dp)
        ProSettingRow(
            title = "Prime-Core CPU Boost",
            description = "Pin ONNX threads to performance cores",
            icon = Icons.Rounded.Memory,
            iconTint = MvColors.PrimaryCyan,
            checked = cpuBoost,
            guide = SettingGuideInfo(
                howItWorks = "taskset + renice -n -10 দিয়ে ONNX থ্রেডগুলোকে হাই-পারফরম্যান্স কোরে চালায়।",
                bestSetting = "বুলেট গেমে দ্রুত ইনফারেন্সের জন্য ON রাখুন।",
                avoidSetting = "ব্যাটারি সেভ করতে চাইলে OFF রাখতে পারেন।"
            ),
            onToggle = onToggleCpuBoost
        )
        HorizontalDivider(color = MvColors.Divider, thickness = 1.dp)
        ProSettingRow(
            title = "144Hz Refresh Rate Lock",
            description = "Lock max display FPS while playing",
            icon = Icons.Rounded.Bolt,
            iconTint = MvColors.WarningYellow,
            checked = refresh144,
            guide = SettingGuideInfo(
                howItWorks = "গেম চলাকালীন ডিসপ্লে 144Hz-এ লক রাখে এবং অ্যাপ থেকে বের হলে অটোমেটিক রিস্টোর করে।",
                bestSetting = "OnePlus Pad 4-এ স্মুথ অ্যারো অ্যানিমেশনের জন্য ON রাখুন।",
                avoidSetting = "ব্যাটারি বাঁচাতে চাইলে OFF রাখুন।"
            ),
            onToggle = onToggleRefresh144
        )
    }

    if (rootAvailable == false) {
        MvCard {
            Text(
                text = "Root Unavailable — KernelSU / Magisk su permission not detected. All other Maia Vision features work normally without root.",
                color = MvColors.TextSecondary,
                fontSize = 11.5.sp
            )
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════════════
// TAB 2: DISPLAY — 6 Clean Sections
// ═══════════════════════════════════════════════════════════════════════════════

@Composable
private fun ProDisplayTab(
    state: WebHudUiState,
    useTwoColumns: Boolean,
    onTogglePref: ((OverlayPreferences) -> OverlayPreferences) -> Unit,
    onToggleArrows: () -> Unit,
    onToggleMultiPv: () -> Unit,
    onToggleTactics: () -> Unit,
    onTogglePassedPawns: () -> Unit,
    onToggleMoveBadges: () -> Unit,
    onToggleOnBoardTelemetryHud: () -> Unit,
    onToggleSoundAlerts: () -> Unit,
    onToggleAdBlock: () -> Unit,
    onToggleZenMode: () -> Unit,
    onToggleDockedPanel: () -> Unit,
    onOpacityChange: (Float) -> Unit,
    onOpacityCommit: () -> Unit,
    onSelectNeonTheme: (StudioNeonTheme) -> Unit,
    onPickArrowColor: (ColorPickerTarget) -> Unit,
    onUpdatePalette: (ArrowColorPalette) -> Unit,
    onCheckAppUpdate: () -> Unit,
    onResetDockOffset: () -> Unit
) {
    // A. Display Preset
    ProSectionCard(heading = "Display Preset") {
        val isStealth = state.prefs.stealthDotMode
        val isMinimal = !state.prefs.stealthDotMode && !state.showTactics && !state.prefs.showThreatArrow && !state.showOnBoardTelemetryHud
        val presetIdx = when {
            isStealth -> 2
            isMinimal -> 0
            else -> 1
        }
        ProSegmentedControl(
            options = listOf("Minimal", "Pro", "Stealth"),
            selectedIndex = presetIdx,
            onSelect = { idx ->
                when (idx) {
                    0 -> {
                        if (!state.arrowsEnabled) onToggleArrows()
                        if (!state.showMultiPv) onToggleMultiPv()
                        onTogglePref { it.copy(stealthDotMode = false, showMaia1 = true, showMaia2 = true, showThreatArrow = false, showHangingPieces = false, showEvalBar = true, showEvalTags = true) }
                        if (state.showTactics) onToggleTactics()
                        if (state.showPassedPawns) onTogglePassedPawns()
                        if (state.showOnBoardTelemetryHud) onToggleOnBoardTelemetryHud()
                    }
                    1 -> {
                        if (!state.arrowsEnabled) onToggleArrows()
                        if (!state.showMultiPv) onToggleMultiPv()
                        onTogglePref { it.copy(stealthDotMode = false, showMaia1 = true, showMaia2 = true, showThreatArrow = true, showHangingPieces = true, showEvalBar = true, showEvalTags = true) }
                        if (!state.showTactics) onToggleTactics()
                        if (!state.showPassedPawns) onTogglePassedPawns()
                        if (!state.showMoveBadges) onToggleMoveBadges()
                        if (!state.showOnBoardTelemetryHud) onToggleOnBoardTelemetryHud()
                    }
                    else -> {
                        if (!state.arrowsEnabled) onToggleArrows()
                        onTogglePref { it.copy(stealthDotMode = true, showThreatArrow = false, showEvalTags = false) }
                        if (state.showTactics) onToggleTactics()
                    }
                }
            }
        )
    }

    ProResponsivePair(
        useTwoColumns = useTwoColumns,
        first = {
            ProSectionCard(heading = "Board Overlays") {
                ProMiniLabel("Arrows")
                ProSettingRow(
                    title = "Full Board Arrows",
                    description = if (state.prefs.stealthDotMode) "Stealth Dots active" else "Full Maia candidate arrows",
                    icon = Icons.Rounded.Visibility,
                    iconTint = MvColors.PrimaryCyan,
                    checked = !state.prefs.stealthDotMode,
                    onToggle = {
                        if (!state.arrowsEnabled) onToggleArrows()
                        onTogglePref { it.copy(stealthDotMode = !it.stealthDotMode, showMaia1 = true, showMaia2 = true) }
                    }
                )
                ProRowDivider()
                ProSettingRow(
                    title = "Top-3 Candidate Arrows",
                    description = "Show all 3 Maia candidates on board",
                    icon = Icons.Rounded.Star,
                    iconTint = MvColors.SecondaryPurple,
                    checked = state.showMultiPv,
                    onToggle = onToggleMultiPv
                )
                ProRowDivider()
                ProSettingRow(
                    title = "Primary Maia Arrows",
                    description = "Show Primary ELO Maia candidates",
                    icon = Icons.Rounded.Psychology,
                    iconTint = MvColors.PrimaryCyan,
                    checked = state.prefs.showMaia1,
                    onToggle = { onTogglePref { it.copy(showMaia1 = !it.showMaia1) } }
                )
                ProRowDivider()
                ProSettingRow(
                    title = "Secondary Maia Arrows",
                    description = "Include Secondary ELO Maia candidates",
                    icon = Icons.Rounded.Psychology,
                    iconTint = MvColors.SecondaryPurple,
                    checked = state.prefs.showMaia2,
                    onToggle = { onTogglePref { it.copy(showMaia2 = !it.showMaia2) } }
                )
                HorizontalDivider(color = MvColors.Divider, thickness = 1.dp)
                ProMiniLabel("Board markers")
                val tacticsOn = state.showTactics || state.prefs.showThreatArrow || state.prefs.showHangingPieces || state.showPassedPawns
                ProSettingRow(
                    title = "Board Tactics & Threats",
                    description = "Forks, pins, threats & hanging pieces",
                    icon = Icons.Rounded.Warning,
                    iconTint = MvColors.WarningYellow,
                    checked = tacticsOn,
                    onToggle = {
                        val next = !tacticsOn
                        onTogglePref { it.copy(showThreatArrow = next, showHangingPieces = next) }
                        if (state.showTactics != next) onToggleTactics()
                        if (state.showPassedPawns != next) onTogglePassedPawns()
                    }
                )
                ProRowDivider()
                val evalOn = state.prefs.showEvalBar || state.prefs.showEvalTags || state.showMoveBadges
                ProSettingRow(
                    title = "Eval Bar & Move Badges",
                    description = "Glass eval bar, rating pills & badges",
                    icon = Icons.Rounded.BarChart,
                    iconTint = MvColors.PrimaryCyan,
                    checked = evalOn,
                    onToggle = {
                        val next = !evalOn
                        onTogglePref { it.copy(showEvalBar = next, showEvalTags = next) }
                        if (state.showMoveBadges != next) onToggleMoveBadges()
                    }
                )
                ProRowDivider()
                ProSettingRow(
                    title = "King Safety on Board",
                    description = "Safe / Open / Risk badges on King",
                    icon = Icons.Rounded.Shield,
                    iconTint = MvColors.SuccessGreen,
                    checked = state.showOnBoardTelemetryHud,
                    onToggle = onToggleOnBoardTelemetryHud
                )
            }
        },
        second = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ProSectionCard(heading = "Board Appearance") {
                    ProMiniLabel("Theme & Style")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StudioNeonTheme.entries.forEach { t ->
                            val selected = state.neonTheme == t
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(t.primary)
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) ComposeColor.White else MvColors.SubtleBorder,
                                        shape = CircleShape
                                    )
                                    .clickable { onSelectNeonTheme(t) },
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = MvColors.Background, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                    ProCompactSlider(
                        label = "Arrow Opacity",
                        value = (state.prefs.arrowOpacity * 100f).roundToInt().coerceIn(45, 100),
                        minValue = 45,
                        maxValue = 100,
                        step = 5,
                        valueSuffix = "%",
                        onValueChange = { pct -> onOpacityChange(pct / 100f) },
                        onFinished = onOpacityCommit
                    )
                }

                // Arrow colors as an even 2 x 2 grid
                ProSectionCard(heading = "Arrow Colors") {
                    val categories = listOf(
                        ColorPickerTarget("Maia #1 (Human)", state.palette.maia1Hex) { hex ->
                            onUpdatePalette(state.palette.copy(maia1Hex = hex))
                        },
                        ColorPickerTarget("Maia #2 / Alt #2", state.palette.maia2Hex) { hex ->
                            onUpdatePalette(state.palette.copy(maia2Hex = hex))
                        },
                        ColorPickerTarget("Maia #3 / Alt #3", state.palette.maia3Hex) { hex ->
                            onUpdatePalette(state.palette.copy(maia3Hex = hex))
                        },
                        ColorPickerTarget("Threat Arrow", state.palette.threatHex) { hex ->
                            onUpdatePalette(state.palette.copy(threatHex = hex))
                        }
                    )
                    categories.chunked(2).forEach { pair ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { item ->
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(MvDimens.ControlHeight)
                                        .clip(RoundedCornerShape(MvDimens.ControlRadius))
                                        .background(MvColors.ElevatedSurface)
                                        .clickable { onPickArrowColor(item) }
                                        .padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(ComposeColor(Color.parseColor(item.currentHex)))
                                            .border(1.dp, ComposeColor.White.copy(alpha = 0.65f), CircleShape)
                                    )
                                    Text(
                                        text = item.title,
                                        color = MvColors.TextPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    )

    ProSectionCard(heading = "Interface & Sound") {
        ProSettingRow(
            title = "Sound & Haptic Alerts",
            description = "Micro-tones & vibration on Blunder & Mate",
            icon = Icons.Rounded.VolumeUp,
            iconTint = MvColors.WarningYellow,
            checked = state.soundAlertsEnabled,
            onToggle = onToggleSoundAlerts
        )
        ProRowDivider()
        ProSettingRow(
            title = "Zen Board Mode",
            description = "Clean distraction-free board UI",
            icon = Icons.Rounded.Eco,
            iconTint = MvColors.SuccessGreen,
            checked = state.zenMode,
            onToggle = onToggleZenMode
        )
        ProRowDivider()
        ProSettingRow(
            title = "Tablet Docked Side-Panel",
            description = "Dock Studio flush to right edge",
            icon = Icons.Rounded.ViewSidebar,
            iconTint = MvColors.PrimaryCyan,
            checked = state.dockedPanelMode,
            onToggle = onToggleDockedPanel
        )
        ProRowDivider()
        ProSettingRow(
            title = "Built-in Ad Blocker",
            description = "Block ads inside Chess Studio",
            icon = Icons.Rounded.Block,
            iconTint = MvColors.SecondaryPurple,
            checked = state.adBlockEnabled,
            onToggle = onToggleAdBlock
        )
    }

    ProSectionCard(heading = "Maintenance") {
        ProButton(
            label = "Reset Dock Position",
            modifier = Modifier.fillMaxWidth(),
            icon = Icons.Rounded.Refresh,
            accent = MvColors.TextPrimary,
            onClick = onResetDockOffset
        )
        Text(
            text = "Dock স্ক্রিনের বাইরে গেলে bottom-right-এ ফিরিয়ে আনে।",
            color = MvColors.TextSecondary,
            fontSize = 11.sp
        )
        ProButton(
            label = "Check for App Update (GitHub)",
            modifier = Modifier.fillMaxWidth(),
            icon = Icons.Rounded.Download,
            accent = MvColors.TextPrimary,
            onClick = onCheckAppUpdate
        )
    }
}

private fun formatBotClockMs(ms: Long): String {
    if (ms <= 0L) return "—"
    if (ms < 10000L) return String.format(java.util.Locale.US, "%.1fs", ms / 1000.0)
    val totalSec = (ms + 500L) / 1000L
    return "${totalSec / 60}:${(totalSec % 60).toString().padStart(2, '0')}"
}

@Composable
private fun CollapsibleProSection(
    heading: String,
    icon: ImageVector,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MvColors.CardSurface)
            .border(1.dp, MvColors.SubtleBorder, shape)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
                .clickable { onExpandedChange(!expanded) }
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MvColors.PrimaryCyan, modifier = Modifier.size(18.dp))
            Text(heading, color = MvColors.TextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Icon(
                imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                contentDescription = if (expanded) "Collapse" else "Expand",
                tint = MvColors.TextSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
        if (expanded) {
            HorizontalDivider(color = MvColors.Divider, thickness = 1.dp)
            Column(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(MvDimens.Gap),
                content = content
            )
        }
    }
}

@Composable
private fun ProBotTab(
    state: WebHudUiState,
    clockFlow: StateFlow<BotClockUiState>,
    delayProgressFlow: StateFlow<Float>,
    onToggleBot: () -> Unit,
    onToggleBotPause: () -> Unit,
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
    onResetBotSettings: () -> Unit,
    onElo1Change: (Int) -> Unit,
    onEloCommit: () -> Unit,
    onTogglePref: ((OverlayPreferences) -> OverlayPreferences) -> Unit
) {
    val clockState by clockFlow.collectAsState()
    val botProgress by delayProgressFlow.collectAsState()
    val myClockMs = clockState.ownMs
    val bn = state.uiLanguageBn
    var safetyOpen by remember { mutableStateOf(false) }
    var sessionOpen by remember { mutableStateOf(false) }
    var activityOpen by remember { mutableStateOf(false) }
    var customPresetName by remember { mutableStateOf("") }

    val statusColor = when {
        !state.botEnabled -> MvColors.TextMuted
        state.botPaused || state.botStatus == "PAUSED" -> MvColors.WarningYellow
        state.botStatus == "ERROR" -> MvColors.DangerRed
        state.botStatus == "MOVING" -> MvColors.PrimaryCyan
        else -> MvColors.SuccessGreen
    }

    // 1. Live control: status, timing and the primary actions
    MvCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when {
                        !state.botEnabled -> if (bn) "বট বন্ধ" else "Bot is OFF"
                        state.botPaused -> if (bn) "বট বিরতি দিয়েছে" else "Bot is paused"
                        else -> if (bn) "বট চলছে" else "Bot is running"
                    },
                    color = MvColors.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = state.botStatusDetail,
                    color = MvColors.TextSecondary,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
            MvBadge(
                    text = when {
                        state.botPaused -> "PAUSED"
                        state.botStatus == "ANALYZING" && bn -> "বিশ্লেষণ"
                        state.botStatus == "MOVING" && bn -> "চাল দিচ্ছে"
                        state.botStatus == "WAITING" && bn -> "অপেক্ষা"
                        else -> state.botStatus
                    },
                color = statusColor
            )
        }

        if (state.botEnabled && botProgress > 0.001f) {
            LinearProgressIndicator(
                progress = { botProgress.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(4.dp)),
                color = MvColors.PrimaryCyan,
                trackColor = MvColors.ElevatedSurface
            )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ProStat(
                label = if (bn) "সময়" else "Clock",
                value = formatBotClockMs(myClockMs),
                valueColor = if (myClockMs in 1..15000L) MvColors.WarningYellow else MvColors.TextPrimary,
                modifier = Modifier.weight(1f)
            )
            ProStat(
                label = if (bn) "চাল" else "Last move",
                value = if (state.botLastResponseMs >= 0L) "${state.botLastResponseMs} ms" else "—",
                valueColor = MvColors.PrimaryCyan,
                modifier = Modifier.weight(1f)
            )
        }

        ProButton(
            label = if (state.botEnabled) { if (bn) "বট বন্ধ করুন" else "Stop Bot" } else { if (bn) "বট চালু করুন" else "Start Bot" },
            modifier = Modifier.fillMaxWidth(),
            icon = if (state.botEnabled) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
            accent = if (state.botEnabled) MvColors.DangerRed else MvColors.SuccessGreen,
            solid = true,
            height = 44.dp,
            onClick = onToggleBot
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ProTogglePill(
                label = when {
                    !state.botEnabled -> if (bn) "শুরু ও খেলুন" else "Start & Play"
                    state.botPaused -> if (bn) "আবার শুরু" else "Resume"
                    else -> if (bn) "বিরতি" else "Pause"
                },
                icon = if (state.botEnabled && !state.botPaused) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                active = state.botEnabled && !state.botPaused,
                modifier = Modifier.weight(1f),
                onClick = onToggleBotPause
            )
            ProTogglePill(
                label = if (bn) "সেরা চাল দাও" else "Best Move Now",
                icon = Icons.Rounded.Bolt,
                active = false,
                modifier = Modifier.weight(1f),
                onClick = onPlayBestMoveNow
            )
        }
        Text(
            text = if (bn) "Best Move Now সম্পূর্ণ অ্যানালাইসিসের অপেক্ষা করে; অর্ধেক ফলে কোনো চাল বসায় না।" else "One-shot waits for complete, matching-position analysis and never sends a blind fallback.",
            color = MvColors.TextMuted,
            fontSize = 11.5.sp,
            lineHeight = 15.sp
        )

        Text(
            text = if (bn) "Best Move Now সম্পূর্ণ অ্যানালাইসিসের অপেক্ষা করে; অর্ধেক ফলে কোনো চাল বসায় না।" else "Best Move Now waits for complete analysis and never sends a blind fallback.",
            color = MvColors.TextMuted,
            fontSize = 10.5.sp,
            lineHeight = 14.sp
        )
    }

    // 2. How the bot plays
    ProSectionCard(heading = if (bn) "খেলার ধরন" else "Playing Style") {
        val modeBadge = when {
            !state.prefs.botHumanEnhance -> "Maia Pure Policy Mode"
            state.prefs.botEngineStyle == BotEngineStyle.MAIA_HUMAN -> "Maia Human · Policy-led"
            state.prefs.botEngineStyle == BotEngineStyle.MAIA_VALUE -> "Maia Value · Value-led"
            else -> "Maia Balanced · Policy + Value"
        }
        Text(modeBadge, color = MvColors.SuccessGreen, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        ProMiniLabel(if (bn) "ইঞ্জিন স্টাইল" else "Engine Style")
        ProSegmentedControl(
            options = listOf("Balanced", "Human", "Value"),
            selectedIndex = BotEngineStyle.entries.indexOf(state.prefs.botEngineStyle).coerceAtLeast(0),
            onSelect = { idx -> BotEngineStyle.entries.getOrNull(idx)?.let(onSelectBotEngineStyle) }
        )
        Text(
            text = when (state.prefs.botEngineStyle) {
                BotEngineStyle.MAIA_HUMAN -> if (bn) "Maia Human: প্রাকৃতিক Maia Policy-কে অগ্রাধিকার দেয়।" else "Maia Human: prioritizes natural Maia Policy moves."
                BotEngineStyle.MAIA_VALUE -> if (bn) "Maia Value: Maia Value head-এর মূল্যায়ন বেশি ওজন পায়।" else "Maia Value: gives more weight to Maia Value-head scores."
                BotEngineStyle.MAIA_BALANCED -> if (bn) "Maia Balanced: Policy ও Value সমান ভারসাম্যে চাল বেছে নেয়।" else "Maia Balanced: blends Maia Policy and Value evenly."
            },
            color = MvColors.TextSecondary,
            fontSize = 11.5.sp,
            lineHeight = 15.sp
        )
        ProMiniLabel(if (bn) "চাল চালানোর দিক" else "Bot Play Mode")
        ProSegmentedControl(
            options = listOf("My Side", "White", "Black", "Both"),
            selectedIndex = BotPlayMode.entries.indexOf(state.prefs.botPlayMode).coerceAtLeast(0),
            onSelect = { idx -> BotPlayMode.entries.getOrNull(idx)?.let(onSelectBotPlayMode) }
        )
        ProSettingRow(
            title = if (bn) "Bullet Turbo" else "Bullet Turbo Mode",
            description = if (bn) "দ্রুত Maia-first চাল, ছোট বিরতি ও অ্যানিমেশনবিহীন মুভ।" else "Fast Maia-first moves, short base delay and instant move animation.",
            icon = Icons.Rounded.Bolt,
            iconTint = MvColors.WarningYellow,
            checked = state.prefs.bulletTurboMode,
            onToggle = onToggleBulletTurbo
        )
        ProCompactSlider(
            label = if (bn) "মূল চাল-বিরতি (Base Delay)" else "Base Move Delay",
            value = state.prefs.botMoveDelayMs,
            minValue = 50,
            maxValue = 5000,
            step = 50,
            valueSuffix = " ms",
            infoNote = if (bn) "কম ঘড়িতে স্বয়ংক্রিয়ভাবে কমে; Smart Timing পজিশন অনুযায়ী বিরতি ঠিক করে।" else "Scales down automatically on low clock; Smart Timing adapts to position complexity.",
            onValueChange = onBotDelayChange,
            onFinished = onBotDelayCommit
        )

        HorizontalDivider(color = MvColors.Divider, thickness = 1.dp)
        ProMiniLabel(if (bn) "স্ক্রিন অন রাখুন (Keep Screen On)" else "Keep Screen On")
        ProSegmentedControl(
            options = listOf("Off", "Bot Active", "On Page"),
            selectedIndex = KeepScreenOnMode.entries.indexOf(state.prefs.keepScreenOnMode).coerceAtLeast(0),
            onSelect = { idx ->
                KeepScreenOnMode.entries.getOrNull(idx)?.let { mode ->
                    onTogglePref { it.copy(keepScreenOnMode = mode) }
                }
            }
        )
        Text(
            text = if (bn) "Bot Active: বট চললে স্ক্রিন অফ হবে না। অ্যাপ ছেড়ে গেলে বট আগের নিয়মে pause থাকে।"
                else "Bot Active keeps the display awake during bot play. Leaving the app still pauses the bot for safety.",
            color = MvColors.TextSecondary,
            fontSize = 10.5.sp,
            lineHeight = 14.sp
        )
    }

    // Premove card: Smart Auto (Maia prediction) and Manual (native site premove via touch drag).
    ProSectionCard(heading = if (bn) "প্রিমুভ — কালো অ্যারো (Premove)" else "Premove — Black Arrow") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(15.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(ComposeColor(0xFF000000))
                    .border(1.5.dp, ComposeColor.White, RoundedCornerShape(3.dp))
            )
            Text(
                text = if (bn) "অ্যারো রঙ: কালো (Black)" else "Premove arrow color: Solid Black",
                color = MvColors.TextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        ProSegmentedControl(
            options = listOf("Off", "Smart", "Manual"),
            selectedIndex = PremoveMode.entries.indexOf(state.prefs.premoveMode).coerceAtLeast(0),
            onSelect = { idx ->
                PremoveMode.entries.getOrNull(idx)?.let { mode ->
                    onTogglePref { it.copy(premoveMode = mode) }
                }
            }
        )
        Text(
            text = state.premoveStatus,
            color = if (state.premoveArmed || state.premovePreparing) MvColors.SuccessGreen else MvColors.TextSecondary,
            fontSize = 11.5.sp,
            lineHeight = 16.sp
        )
        if (state.premovePlanSummary.isNotBlank()) {
            Text(
                text = state.premovePlanSummary,
                color = MvColors.PrimaryCyan,
                fontSize = 11.sp,
                lineHeight = 15.sp
            )
        }
        if (!state.arrowsEnabled && (state.premoveArmed || state.premovePreparing)) {
            Text(
                text = if (bn) "Board arrows বন্ধ থাকায় কালো প্রিমুভ অ্যারো লুকানো আছে।" else "Board arrows are OFF — enable arrows to see the black premove arrow.",
                color = MvColors.WarningYellow,
                fontSize = 11.sp
            )
        }

        when (state.prefs.premoveMode) {
            PremoveMode.OFF -> Text(
                text = if (bn) "প্রিমুভ বন্ধ। Smart চাইলে Maia প্রতিপক্ষের সম্ভাব্য চালের উত্তর আগে তৈরি করবে; Manual চাইলে আপনি নিজে চাল কিউ করবেন।"
                    else "Premove is off. Smart pre-computes Maia replies to likely opponent moves; Manual queues a move you choose.",
                color = MvColors.TextMuted,
                fontSize = 11.sp,
                lineHeight = 15.sp
            )

            PremoveMode.SMART -> {
                Text(
                    text = if (bn) "প্রতিপক্ষের পালায় চালু হলে Maia সম্ভাব্য চাল অনুমান করে আমাদের জবাব আগে সাজায়। অনুমান মিললেই চাল বসে; অন্য চাল হলে অবিলম্বে বাতিল হয়ে নতুন analysis হয়।"
                        else "Arms on opponent turns: Maia predicts opponent replies and prepares our response. It fires only on an exact matching position; a surprise move cancels it.",
                    color = MvColors.TextSecondary,
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
                ProCompactSlider(
                    label = "Max Opponent Predictions",
                    value = state.prefs.premoveMaxPredictions,
                    minValue = 1,
                    maxValue = 3,
                    step = 1,
                    onValueChange = { v -> onTogglePref { it.copy(premoveMaxPredictions = v) } },
                    onFinished = {}
                )
                ProCompactSlider(
                    label = "Min Trigger Confidence",
                    value = state.prefs.premoveMinConfidencePct,
                    minValue = 5,
                    maxValue = 50,
                    step = 5,
                    valueSuffix = "%",
                    accent = MvColors.SecondaryPurple,
                    infoNote = "At least the top predicted reply is prepared; this threshold allows extra backup triggers.",
                    onValueChange = { v -> onTogglePref { it.copy(premoveMinConfidencePct = v) } },
                    onFinished = {}
                )
                ProCompactSlider(
                    label = "Premove Response Delay",
                    value = state.prefs.premoveResponseDelayMs,
                    minValue = 0,
                    maxValue = 800,
                    step = 20,
                    valueSuffix = " ms",
                    onValueChange = { v -> onTogglePref { it.copy(premoveResponseDelayMs = v) } },
                    onFinished = {}
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ProButton(
                        label = if (bn) "এখন প্রস্তুত করুন" else "Prepare Now",
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.Bolt,
                        accent = MvColors.PrimaryCyan,
                        solid = true,
                        onClick = state.onPrepareSmartPremove
                    )
                    ProButton(
                        label = if (bn) "বাতিল" else "Cancel Premove",
                        modifier = Modifier.weight(1f),
                        accent = MvColors.DangerRed,
                        enabled = state.premoveArmed || state.premovePreparing,
                        onClick = state.onCancelPremove
                    )
                }
            }

            PremoveMode.MANUAL -> {
                var manualInput by remember { mutableStateOf("") }
                LaunchedEffect(state.premoveSuggestions.firstOrNull()?.uci) {
                    if (manualInput.isBlank()) manualInput = state.premoveSuggestions.firstOrNull()?.uci ?: ""
                }
                Text(
                    text = if (bn) "আপনার চাল লিখুন বা Maia suggestion বেছে নিন। প্রতিপক্ষের পালায় Arm করলে সাইটের নিজস্ব premove কিউতে touch-drag পাঠায়।"
                        else "Pick a Maia suggestion or type UCI/SAN. Arming on the opponent's turn sends a native premove drag to the site.",
                    color = MvColors.TextSecondary,
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
                if (state.premoveSuggestions.isNotEmpty()) {
                    Text(if (bn) "Maia আমার পরবর্তী চালের পরামর্শ:" else "Maia suggestions for our next move:", color = MvColors.TextMuted, fontSize = 11.sp)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        state.premoveSuggestions.take(3).forEach { item ->
                            ProButton(
                                label = "${item.sanMove} (${item.evalLabel})",
                                modifier = Modifier.weight(1f),
                                accent = if (manualInput == item.uci) MvColors.SuccessGreen else MvColors.PrimaryCyan,
                                onClick = { manualInput = item.uci }
                            )
                        }
                    }
                } else {
                    Text(
                        text = if (bn) "প্রতিপক্ষের পালায় এলে Maia suggestion এখানে দেখাবে।" else "Maia suggestions appear here during the opponent's turn.",
                        color = MvColors.TextMuted,
                        fontSize = 11.sp
                    )
                }
                BasicTextField(
                    value = manualInput,
                    onValueChange = { manualInput = it.take(16) },
                    singleLine = true,
                    textStyle = TextStyle(color = MvColors.TextPrimary, fontSize = 13.sp),
                    cursorBrush = SolidColor(MvColors.PrimaryCyan),
                    modifier = Modifier.fillMaxWidth().height(MvDimens.ControlHeight),
                    decorationBox = { inner ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(MvDimens.ControlRadius))
                                .background(MvColors.Background)
                                .border(1.dp, MvColors.SubtleBorder, RoundedCornerShape(MvDimens.ControlRadius))
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (manualInput.isEmpty()) {
                                Text("Move (e.g. g1f3 / Nf3)", color = MvColors.TextMuted, fontSize = 12.sp)
                            }
                            inner()
                        }
                    }
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ProButton(
                        label = if (bn) "প্রিমুভ আর্ম করুন" else "Arm Premove",
                        modifier = Modifier.weight(1.25f),
                        icon = Icons.Rounded.PlayArrow,
                        accent = MvColors.PrimaryCyan,
                        solid = true,
                        onClick = { state.onArmManualPremove(manualInput) }
                    )
                    ProButton(
                        label = if (bn) "বাতিল" else "Cancel",
                        modifier = Modifier.weight(1f),
                        accent = MvColors.DangerRed,
                        enabled = state.premoveArmed || state.premoveStatus.contains("cancel", ignoreCase = true) || state.prefs.premoveMode == PremoveMode.MANUAL,
                        onClick = state.onCancelPremove
                    )
                }
            }
        }
    }

    // Profiles are visible immediately: one-tap built-in presets and user-saved presets.
    ProSectionCard(heading = if (bn) "বট প্রিসেট (Profiles)" else "Bot Profiles") {
        Text(
            text = if (bn) "এক ট্যাপে পুরো সেটিংস বদলান; নিচের কাস্টম প্রিসেটও সেভ করতে পারেন।" else "One tap applies a full bot setup. Save your current settings as a custom profile too.",
            color = MvColors.TextSecondary,
            fontSize = 11.5.sp,
            lineHeight = 16.sp
        )
        BotProfiles.builtIns.chunked(2).forEach { pair ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { spec ->
                    val active = state.activeBotPresetId == spec.id
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) MvColors.PrimaryCyan.copy(alpha = 0.18f) else MvColors.Background)
                            .border(1.dp, if (active) MvColors.PrimaryCyan else MvColors.SubtleBorder, RoundedCornerShape(10.dp))
                            .clickable { onApplyBotPreset(spec.id) }
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = spec.title,
                            color = if (active) MvColors.PrimaryCyan else MvColors.TextPrimary,
                            fontSize = 11.5.sp,
                            lineHeight = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }

        if (state.customBotProfiles.isNotEmpty()) {
            state.customBotProfiles.forEach { spec ->
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 42.dp).clip(RoundedCornerShape(8.dp)).background(MvColors.Background).padding(start = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(spec.title, color = MvColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    TextButton(onClick = { onApplyBotPreset(spec.id) }) {
                        Text(if (bn) "বসান" else "Apply", color = MvColors.PrimaryCyan, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = { onDeleteCustomBotPreset(spec.id) }, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete preset", tint = MvColors.DangerRed, modifier = Modifier.size(17.dp))
                    }
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            BasicTextField(
                value = customPresetName,
                onValueChange = { customPresetName = it.take(28) },
                singleLine = true,
                textStyle = TextStyle(color = MvColors.TextPrimary, fontSize = 12.sp),
                cursorBrush = SolidColor(MvColors.PrimaryCyan),
                modifier = Modifier.weight(1f).height(MvDimens.ControlHeight),
                decorationBox = { inner ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(MvDimens.ControlRadius))
                            .background(MvColors.Background)
                            .border(1.dp, MvColors.SubtleBorder, RoundedCornerShape(MvDimens.ControlRadius))
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (customPresetName.isEmpty()) {
                            Text(if (bn) "প্রিসেটের নাম" else "Custom name", color = MvColors.TextMuted, fontSize = 12.sp)
                        }
                        inner()
                    }
                }
            )
            ProButton(
                label = if (bn) "সেভ" else "Save",
                modifier = Modifier.width(72.dp),
                onClick = {
                    if (customPresetName.isNotBlank()) {
                        onSaveCustomBotPreset(customPresetName)
                        customPresetName = ""
                    }
                }
            )
        }
    }

    // 2. Collapsed by default: safety & human style options.
    CollapsibleProSection(
        heading = if (bn) "সেফটি ও মানুষী স্টাইল (Safety & Human)" else "Safety & Human Style",
        icon = Icons.Rounded.Shield,
        expanded = safetyOpen,
        onExpandedChange = { safetyOpen = it }
    ) {
        ProCompactSlider(
            label = "Maia Strength (ELO)",
            value = state.prefs.maiaElo1,
            minValue = 600,
            maxValue = 2600,
            step = 50,
            accent = MvColors.SecondaryPurple,
            onValueChange = onElo1Change,
            onFinished = onEloCommit
        )
        HorizontalDivider(color = MvColors.Divider, thickness = 1.dp)
        ProSettingRow(
            title = "Blunder Guard",
            description = if (bn) "তালিকাভুক্ত ভুল চাল বাদ দিয়ে নিরাপদ বিকল্প বেছে নেয়।" else "Rejects flagged moves when a safe engine alternative exists.",
            icon = Icons.Rounded.Shield,
            iconTint = MvColors.SuccessGreen,
            checked = state.prefs.botBlunderGuard,
            onToggle = onToggleBotBlunderGuard
        )
        HorizontalDivider(color = MvColors.Divider, thickness = 1.dp)
        ProSettingRow(
            title = "Human Variation",
            description = if (bn) "শীর্ষ Maia ক্যান্ডিডেট থেকে সামান্য বৈচিত্র্য রাখে।" else "Varies among top Maia candidates and humanizes delay.",
            icon = Icons.Rounded.Psychology,
            iconTint = MvColors.SecondaryPurple,
            checked = state.prefs.botHumanVariation,
            onToggle = onToggleBotHumanVariation
        )
        HorizontalDivider(color = MvColors.Divider, thickness = 1.dp)
        ProSettingRow(
            title = "Maia Human Enhance",
            description = if (bn) "Maia Policy ও Value score একসাথে চাল বেছে নেয়; OFF করলে শুধু Policy।" else "Combines Maia Policy + Value scores; OFF uses pure Policy order.",
            icon = Icons.Rounded.AutoAwesome,
            iconTint = MvColors.PrimaryCyan,
            checked = state.prefs.botHumanEnhance,
            onToggle = onToggleBotHumanEnhance
        )
        HorizontalDivider(color = MvColors.Divider, thickness = 1.dp)
        ProSettingRow(
            title = if (bn) "ওপেনিং বুক (প্রথম ১২ প্লাই)" else "Opening Book Fast-Path",
            description = if (bn) "প্রথম ১২ প্লাই <৫ms বিল্ট-ইন ECO বুক থেকে তাৎক্ষণিক চাল।" else "Preloaded ECO book picks first 12 plies in <5ms without engine wait.",
            icon = Icons.Rounded.EmojiEvents,
            iconTint = MvColors.WarningYellow,
            checked = state.prefs.botOpeningBookEnabled,
            onToggle = onToggleBotOpeningBook
        )
        HorizontalDivider(color = MvColors.Divider, thickness = 1.dp)
        ProSettingRow(
            title = if (bn) "স্মার্ট মানুষী টাইমিং" else "Smart Human Timing",
            description = if (bn) "ঘড়ি ও পজিশন অনুযায়ী বিরতি; OFF করলে নির্ধারিত Base Delay-ই থাকে।" else "Clock and position aware pacing; OFF keeps your exact Base Delay.",
            icon = Icons.Rounded.Schedule,
            iconTint = MvColors.PrimaryCyan,
            checked = state.prefs.botHumanTimeManagement,
            onToggle = onToggleBotHumanTimeManagement
        )
        HorizontalDivider(color = MvColors.Divider, thickness = 1.dp)
        ProSettingRow(
            title = "No-Animation Instant Move",
            description = if (bn) "চাল পাঠানোর সময় ১৫০–২০০ms বাঁচায়।" else "Saves 150–200ms per move by skipping slide animation.",
            icon = Icons.Rounded.Speed,
            iconTint = MvColors.PrimaryCyan,
            checked = state.prefs.botInstantMoveAnim,
            onToggle = onToggleBotInstantAnim
        )
    }

    // 3. Collapsed session safety + default reset.
    CollapsibleProSection(
        heading = if (bn) "সেশন সেফটি (Session Safety)" else "Session Safety",
        icon = Icons.Rounded.VerifiedUser,
        expanded = sessionOpen,
        onExpandedChange = { sessionOpen = it }
    ) {
        ProSettingRow(
            title = "Auto-Play Next Game",
            description = if (bn) "নতুন গেমে বট স্বয়ংক্রিয়ভাবে না চালিয়ে বিরতি দেয়।" else "Off by default: pauses on a new game until you press Resume.",
            icon = Icons.Rounded.Refresh,
            iconTint = MvColors.WarningYellow,
            checked = state.prefs.botAutoStartNewGame,
            onToggle = onToggleBotAutoStartNewGame
        )
        HorizontalDivider(color = MvColors.Divider, thickness = 1.dp)
        ProButton(
            label = if (bn) "বট সেটিংস ডিফল্টে ফেরান" else "Reset Bot Settings to Default",
            modifier = Modifier.fillMaxWidth(),
            icon = Icons.Rounded.Refresh,
            accent = MvColors.TextPrimary,
            onClick = onResetBotSettings
        )
    }

    // 4. Activity feed hidden inside a collapsed section on phones.
    CollapsibleProSection(
        heading = if (bn) "সাম্প্রতিক বট কার্যক্রম" else "Recent Bot Activity",
        icon = Icons.Rounded.BarChart,
        expanded = activityOpen,
        onExpandedChange = { activityOpen = it }
    ) {
        if (state.botRecentMoves.isEmpty()) {
            Text(
                text = if (bn) "এই সেশনে এখনো কোনো চাল দেওয়া হয়নি।" else "No bot moves executed yet in this session.",
                color = MvColors.TextMuted,
                fontSize = 11.5.sp
            )
        } else {
            state.botRecentMoves.asReversed().forEach { entry ->
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(MvColors.PrimaryCyan))
                    Text(entry, color = MvColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════════════
// GLOBAL REUSABLE COMPONENT SYSTEM (Section 8 Rules)
// ═══════════════════════════════════════════════════════════════════════════════

@Composable
private fun ProTabBar(
    selectedTab: Int,
    onSelect: (Int) -> Unit,
    botTabBadge: Boolean = false
) {
    val tabs = listOf(
        Triple("Play", Icons.Rounded.PlayArrow, 0),
        Triple("Engine", Icons.Rounded.Settings, 1),
        Triple("Bot", Icons.Rounded.Psychology, 2),
        Triple("Display", Icons.Rounded.Tv, 3)
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MvColors.CardSurface)
            .border(1.dp, MvColors.SubtleBorder, RoundedCornerShape(14.dp))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        tabs.forEach { (label, icon, idx) ->
            val selected = selectedTab == idx
            val bg by animateColorAsState(
                targetValue = if (selected) MvColors.PrimaryCyan.copy(alpha = 0.18f) else ComposeColor.Transparent,
                animationSpec = tween(160),
                label = "tabBg"
            )
            val borderCol by animateColorAsState(
                targetValue = if (selected) MvColors.PrimaryCyan.copy(alpha = 0.70f) else ComposeColor.Transparent,
                animationSpec = tween(160),
                label = "tabBorder"
            )
            val contentCol by animateColorAsState(
                targetValue = if (selected) MvColors.PrimaryCyan else MvColors.TextSecondary,
                animationSpec = tween(160),
                label = "tabFg"
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(9.dp))
                    .background(bg)
                    .border(1.dp, borderCol, RoundedCornerShape(9.dp))
                    .clickable { onSelect(idx) },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(icon, contentDescription = null, tint = contentCol, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    text = label,
                    color = if (selected) MvColors.TextPrimary else contentCol,
                    fontSize = 11.5.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                )
                if (idx == 2 && botTabBadge) {
                    Spacer(Modifier.width(3.dp))
                    Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(MvColors.WarningYellow))
                }
            }
        }
    }
}

@Composable
private fun ProSubScreenTopBar(
    title: String,
    subtitle: String,
    statusText: String,
    statusColor: ComposeColor,
    onBack: () -> Unit,
    onClose: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MvColors.Background)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ProIconAction(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = MvColors.PrimaryCyan, onClick = onBack)
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = MvColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = MvColors.TextSecondary, fontSize = 11.sp)
        }
        MvBadge(statusText, statusColor)
        ProIconAction(Icons.Rounded.Close, "Close", onClick = onClose)
    }
}

@Composable
private fun ProSectionCard(
    heading: String? = null,
    headerAction: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    MvCard {
        if (heading != null) {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = heading,
                    color = MvColors.TextPrimary,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                headerAction?.invoke()
            }
        }
        content()
    }
}

@Composable
private fun ProIconBadge(
    icon: ImageVector,
    tint: ComposeColor
) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(RoundedCornerShape(MvDimens.ControlRadius))
            .background(tint.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun ProIconAction(
    icon: ImageVector,
    description: String,
    tint: ComposeColor = MvColors.TextSecondary,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(MvColors.CardSurface)
            .border(1.dp, MvColors.SubtleBorder.copy(alpha = 0.75f), RoundedCornerShape(11.dp))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(17.dp))
    }
}

@Composable
private fun ProButton(
    label: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    accent: ComposeColor = MvColors.PrimaryCyan,
    solid: Boolean = false,
    enabled: Boolean = true,
    height: Dp = MvDimens.ControlHeight,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    val fg = if (solid) ComposeColor.White else accent
    Row(
        modifier = modifier
            .height(height)
            .alpha(if (enabled) 1f else 0.45f)
            .clip(shape)
            .background(if (solid) accent else accent.copy(alpha = 0.12f))
            .border(1.dp, accent.copy(alpha = if (solid) 0.9f else 0.34f), shape)
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(15.dp))
        Text(label, color = fg, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun ProStatusRow(
    icon: ImageVector,
    tint: ComposeColor,
    title: String,
    subtitle: String,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ProIconBadge(icon, tint)
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = MvColors.TextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, color = MvColors.TextSecondary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        trailing?.invoke()
    }
}

@Composable
private fun ProStat(label: String, value: String, valueColor: ComposeColor, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(MvDimens.ControlRadius))
            .background(MvColors.ElevatedSurface)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(label, color = MvColors.TextSecondary, fontSize = 10.sp, maxLines = 1)
        Text(value, color = valueColor, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun ProMiniLabel(text: String) {
    Text(text, color = MvColors.TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
}

/** Divider indented to line up with row titles (32dp icon + 10dp gap). */
@Composable
private fun ProRowDivider() {
    HorizontalDivider(modifier = Modifier.padding(start = 42.dp), color = MvColors.Divider, thickness = 1.dp)
}

@Composable
private fun ProSwitch(
    checked: Boolean,
    onToggle: () -> Unit
) {
    val trackColor by animateColorAsState(
        targetValue = if (checked) MvColors.PrimaryCyan else ComposeColor(0xFF28354E),
        animationSpec = tween(160),
        label = "proSwitchTrack"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 18.dp else 2.dp,
        animationSpec = tween(160),
        label = "proSwitchThumb"
    )
    Box(
        modifier = Modifier
            .size(width = 40.dp, height = 24.dp)
            .clip(CircleShape)
            .background(trackColor)
            .clickable { onToggle() },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(20.dp)
                .clip(CircleShape)
                .background(ComposeColor.White)
        )
    }
}

@Composable
private fun ProSettingRow(
    title: String,
    description: String,
    icon: ImageVector,
    iconTint: ComposeColor,
    checked: Boolean,
    guide: SettingGuideInfo? = null,
    onToggle: () -> Unit
) {
    var showGuide by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 44.dp)
                .clickable { onToggle() }
                .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ProIconBadge(icon, iconTint)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = MvColors.TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    lineHeight = 17.sp,
                    overflow = TextOverflow.Ellipsis
                )
                if (description.isNotBlank()) {
                    Text(
                        text = description,
                        color = MvColors.TextSecondary,
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (guide != null) {
                ProIconAction(
                    Icons.Rounded.Info,
                    "Info",
                    tint = if (showGuide) MvColors.PrimaryCyan else MvColors.TextMuted,
                    onClick = { showGuide = !showGuide }
                )
            }
            ProSwitch(checked = checked, onToggle = onToggle)
        }

        if (guide != null) {
            AnimatedVisibility(
                visible = showGuide,
                enter = expandVertically(tween(150)) + fadeIn(tween(150)),
                exit = shrinkVertically(tween(120)) + fadeOut(tween(100))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 4.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MvColors.ElevatedSurface)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(guide.howItWorks, color = MvColors.TextPrimary, fontSize = 11.sp, lineHeight = 15.sp)
                    Text("Best: ${guide.bestSetting}", color = MvColors.SuccessGreen, fontSize = 11.sp, lineHeight = 15.sp)
                    Text("Avoid: ${guide.avoidSetting}", color = MvColors.WarningYellow, fontSize = 11.sp, lineHeight = 15.sp)
                    if (!guide.redNote.isNullOrBlank()) {
                        Text("Note: ${guide.redNote}", color = MvColors.DangerRed, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ProCompactSlider(
    label: String,
    value: Int,
    minValue: Int,
    maxValue: Int,
    step: Int,
    valueSuffix: String = "",
    accent: ComposeColor = MvColors.PrimaryCyan,
    infoNote: String? = null,
    onValueChange: (Int) -> Unit,
    onFinished: () -> Unit
) {
    var showDirectInput by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(label, color = MvColors.TextPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(7.dp))
                    .background(accent.copy(alpha = 0.14f))
                    .clickable { showDirectInput = true }
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "$value$valueSuffix",
                    color = accent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(MvDimens.ControlRadius))
                    .background(MvColors.ElevatedSurface)
                    .border(1.dp, MvColors.SubtleBorder, RoundedCornerShape(MvDimens.ControlRadius))
                    .clickable {
                        val next = (value - step).coerceIn(minValue, maxValue)
                        if (next != value) {
                            onValueChange(next)
                            onFinished()
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Text("−", color = MvColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }

            Slider(
                value = value.toFloat().coerceIn(minValue.toFloat(), maxValue.toFloat()),
                onValueChange = { raw ->
                    val snapped = (((raw - minValue) / step).roundToInt() * step + minValue).coerceIn(minValue, maxValue)
                    if (snapped != value) onValueChange(snapped)
                },
                onValueChangeFinished = onFinished,
                valueRange = minValue.toFloat()..maxValue.toFloat(),
                modifier = Modifier.weight(1f).height(32.dp),
                colors = SliderDefaults.colors(
                    thumbColor = accent,
                    activeTrackColor = accent,
                    inactiveTrackColor = MvColors.ElevatedSurface
                )
            )

            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(MvDimens.ControlRadius))
                    .background(MvColors.ElevatedSurface)
                    .border(1.dp, MvColors.SubtleBorder, RoundedCornerShape(MvDimens.ControlRadius))
                    .clickable {
                        val next = (value + step).coerceIn(minValue, maxValue)
                        if (next != value) {
                            onValueChange(next)
                            onFinished()
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Text("+", color = MvColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }

        if (infoNote != null) {
            Text(infoNote, color = MvColors.TextMuted, fontSize = 10.5.sp, lineHeight = 14.sp)
        }
    }

    if (showDirectInput) {
        var inputText by remember(value) { mutableStateOf(value.toString()) }
        AlertDialog(
            onDismissRequest = { showDirectInput = false },
            containerColor = MvColors.CardSurface,
            title = { Text(label, color = MvColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { s -> inputText = s.filter { it.isDigit() } },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    label = { Text("$minValue – $maxValue") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    inputText.toIntOrNull()?.let { parsed ->
                        val clamped = parsed.coerceIn(minValue, maxValue)
                        onValueChange(clamped)
                        onFinished()
                    }
                    showDirectInput = false
                }) {
                    Text("Apply", color = MvColors.PrimaryCyan, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDirectInput = false }) {
                    Text("Cancel", color = MvColors.TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun ProSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(MvDimens.ControlHeight)
            .clip(RoundedCornerShape(10.dp))
            .background(MvColors.Background)
            .border(1.dp, MvColors.SubtleBorder, RoundedCornerShape(10.dp))
            .padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        options.forEachIndexed { idx, label ->
            val selected = idx == selectedIndex
            val bg by animateColorAsState(
                targetValue = if (selected) MvColors.PrimaryCyan else ComposeColor.Transparent,
                animationSpec = tween(150),
                label = "segBg"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(8.dp))
                    .background(bg)
                    .clickable { onSelect(idx) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = if (selected) MvColors.Background else MvColors.TextSecondary,
                    fontSize = 11.5.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ProTogglePill(
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    val tint = if (active) MvColors.PrimaryCyan else MvColors.TextSecondary
    Box(
        modifier = modifier
            .height(42.dp)
            .clip(shape)
            .background(if (active) MvColors.PrimaryCyan.copy(alpha = 0.16f) else MvColors.Background)
            .border(
                1.dp,
                if (active) MvColors.PrimaryCyan.copy(alpha = 0.7f) else MvColors.SubtleBorder,
                shape
            )
            .clickable { onClick() }
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            if (icon != null) Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            Text(
                text = label,
                color = tint,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ProNavCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: ComposeColor,
    badgeText: String,
    badgeColor: ComposeColor,
    onClick: () -> Unit
) {
    MvCard(
        modifier = Modifier
            .clip(RoundedCornerShape(MvDimens.CardRadius))
            .clickable { onClick() }
    ) {
        ProStatusRow(
            icon = icon,
            tint = iconTint,
            title = title,
            subtitle = subtitle,
            trailing = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    MvBadge(badgeText, badgeColor)
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = MvColors.TextMuted, modifier = Modifier.size(18.dp))
                }
            }
        )
    }
}

@Composable
private fun ProColorPickerDialog(
    title: String,
    selectedHex: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MvColors.CardSurface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Palette, contentDescription = null, tint = MvColors.PrimaryCyan, modifier = Modifier.size(18.dp))
                Text(title, color = MvColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Select an arrow color:", color = MvColors.TextSecondary, fontSize = 12.sp)
                val rows = PRESET_ARROW_SWATCHES.chunked(4)
                rows.forEach { rowHexes ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        rowHexes.forEach { hex ->
                            val isSelected = selectedHex.equals(hex, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(ComposeColor(Color.parseColor(hex)))
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) ComposeColor.White else MvColors.SubtleBorder,
                                        shape = CircleShape
                                    )
                                    .clickable { onSelect(hex) },
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = MvColors.Background, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", color = MvColors.PrimaryCyan, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@Composable
private fun ProResponsivePair(
    useTwoColumns: Boolean,
    first: @Composable () -> Unit,
    second: @Composable () -> Unit
) {
    if (useTwoColumns) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(modifier = Modifier.weight(1f)) { first() }
            Box(modifier = Modifier.weight(1f)) { second() }
        }
    } else {
        first()
        second()
    }
}
