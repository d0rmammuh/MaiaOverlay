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
import androidx.compose.ui.draw.clip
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
import com.maiavision.data.SpeedPreset
import com.maiavision.engine.MaiaDiagnosticsSnapshot
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.Color as ComposeColor

// ═══════════════════════════════════════════════════════════════════════════════
// MAIA VISION v22.0 — MINIMAL PROFESSIONAL DARK DESIGN SYSTEM
// Background: #0B1020 | Surface: #131B2B | Primary: #24C5DE | Secondary: #A855F7
// ═══════════════════════════════════════════════════════════════════════════════

private object ProColors {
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
    val TextSecondary = ComposeColor(0xFF94A3B8)
    val TextMuted = ComposeColor(0xFF94A3B8)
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
    onDepthChange: (Int) -> Unit,
    onDepthCommit: () -> Unit,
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
    onTogglePureStockfish: () -> Unit,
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
        if (selectedTab == 2 && activeSubScreen != ProSubScreen.MAIN) {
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
                .fillMaxHeight(0.68f)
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
                .background(ProColors.Background.copy(alpha = 0.98f))
                .border(1.dp, ProColors.SubtleBorder, drawerShape)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (isCompactSheet) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(ProColors.Background)
                            .padding(top = 7.dp, bottom = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 38.dp, height = 4.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(ProColors.TextMuted)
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
                                    .background(ProColors.Background)
                                    .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Compact App Header (Logo 36dp, Title 18sp, Subtitle 11sp)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    IconButton(onClick = onBack, modifier = Modifier.size(40.dp)) {
                                        Icon(
                                            Icons.AutoMirrored.Rounded.ArrowBack,
                                            contentDescription = "Back",
                                            tint = ProColors.TextSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_maia_vision_logo),
                                        contentDescription = "Maia Vision",
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { onOpenChangelog() }
                                    ) {
                                        Text(
                                            text = "Maia Vision",
                                            color = ProColors.TextPrimary,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                        val tc = if (state.detectedTimeControl.isNotEmpty()) " · ${state.detectedTimeControl}" else ""
                                        Text(
                                            text = "v${BuildConfig.VERSION_NAME} · ${state.site} · ${state.turnLabel}$tc",
                                            color = ProColors.TextSecondary,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .height(40.dp)
                                            .widthIn(min = 48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(ProColors.CardSurface)
                                            .clickable { onToggleLanguage() }
                                            .padding(horizontal = 7.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (state.uiLanguageBn) "EN" else "বাংলা",
                                            color = ProColors.PrimaryCyan,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                    }
                                    IconButton(onClick = onTogglePanel, modifier = Modifier.size(40.dp)) {
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = "Close",
                                            tint = ProColors.TextSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                // Sticky 3-Tab Bar (44dp height, Cyan active state)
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
                                statusColor = ProColors.PrimaryCyan,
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
                                true -> ProColors.SuccessGreen
                                false -> ProColors.TextMuted
                                null -> ProColors.WarningYellow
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

                HorizontalDivider(color = ProColors.Divider, thickness = 1.dp)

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
                            .padding(horizontal = 14.dp, vertical = 12.dp)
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
                                                onDepthChange = onDepthChange,
                                                onDepthCommit = onDepthCommit,
                                                onTogglePureStockfish = onTogglePureStockfish,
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
                                                onEloCommit = onEloCommit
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
                                color = ProColors.TextMuted,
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
            containerColor = ProColors.CardSurface,
            titleContentColor = ProColors.TextPrimary,
            textContentColor = ProColors.TextSecondary,
            title = { Text("Delete ${slot.title}?", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = { Text("Remove ${slot.fileName} from device storage? You can re-download or import it anytime.", fontSize = 12.5.sp) },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteSlot(slot)
                    pendingDeleteSlot = null
                }) {
                    Text("Delete", color = ProColors.DangerRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteSlot = null }) {
                    Text("Cancel", color = ProColors.TextSecondary)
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
    // 1. Compact Starting Position Status Row
    ProSectionCard(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ProIconBadge(Icons.Rounded.GpsFixed, ProColors.PrimaryCyan)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = state.openingName,
                    color = ProColors.TextPrimary,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val statusText = if (state.moveCount >= 2) {
                    "Live Accuracy: ${state.accuracyPct}% · ${state.moveCount} moves"
                } else {
                    "Ready for live move tracking"
                }
                Text(
                    text = statusText,
                    color = ProColors.TextSecondary,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(ProColors.SuccessGreen)
            )
        }
    }

    if (state.openingBookStrip != null) {
        ProSectionCard(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)) {
            Text(
                text = state.openingBookStrip,
                color = ProColors.SuccessGreen,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }

    // 2. Opponent Settings
    ProSectionCard(heading = "Opponent Settings") {
        val oppLabel = if (state.opponentRating != null) {
            "Auto-Match Opp ELO (${state.opponentRating} +${state.oppEloOffset})"
        } else {
            "Auto-Match Opp ELO (+${state.oppEloOffset})"
        }
        ProSettingRow(
            title = oppLabel,
            description = "Match opponent strength automatically",
            icon = Icons.Rounded.EmojiEvents,
            iconTint = ProColors.WarningYellow,
            checked = state.autoMatchOppElo,
            onToggle = onToggleAutoMatchElo
        )
        AnimatedVisibility(visible = state.autoMatchOppElo) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ProSegmentedControl(
                    options = listOf("+0", "+50", "+100", "+200", "+300", "+400"),
                    selectedIndex = listOf(0, 50, 100, 200, 300, 400).indexOf(state.oppEloOffset).coerceAtLeast(0),
                    onSelect = { idx ->
                        onSelectOppEloOffset(listOf(0, 50, 100, 200, 300, 400)[idx])
                    }
                )
            }
        }
        if (state.opponentRating != null) {
            OutlinedButton(
                onClick = onApplyOppAutoElo,
                modifier = Modifier.fillMaxWidth().height(36.dp),
                shape = RoundedCornerShape(10.dp),
                border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
                    brush = SolidColor(ProColors.PrimaryCyan.copy(alpha = 0.5f))
                ),
                contentPadding = PaddingValues(horizontal = 10.dp)
            ) {
                Text(
                    text = "Apply Opponent ELO (${state.opponentRating} +${state.oppEloOffset})",
                    color = ProColors.PrimaryCyan,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }

    // 3. Game Configuration (Speed Profile + Turn Control)
    ProSectionCard(heading = "Game Configuration") {
        Text("Speed Profile", color = ProColors.TextSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
        val presets = SpeedPreset.entries
        ProSegmentedControl(
            options = presets.map { it.shortLabel },
            selectedIndex = presets.indexOf(state.prefs.speedPreset).coerceAtLeast(0),
            onSelect = { onSelectSpeed(presets[it]) }
        )

        Spacer(Modifier.height(4.dp))
        Text("Turn Control", color = ProColors.TextSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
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

    // 4. Platform Selector
    ProSectionCard(heading = "Platform") {
        ProSegmentedControl(
            options = listOf("Chess.com", "Lichess"),
            selectedIndex = if (state.site == "Lichess") 1 else 0,
            onSelect = { idx ->
                onLoadSite(if (idx == 0) WebChessActivity.URL_CHESS_COM else WebChessActivity.URL_LICHESS)
            }
        )
    }

    // 5. Review & Copy PGN Equal Action Buttons
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        FilledTonalButton(
            onClick = onOpenReview,
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = ProColors.PrimaryCyan.copy(alpha = 0.20f),
                contentColor = ProColors.PrimaryCyan
            ),
            modifier = Modifier.weight(1f).height(38.dp),
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 10.dp)
        ) {
            Icon(Icons.Rounded.BarChart, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Review", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
        }
        OutlinedButton(
            onClick = onCopyPgn,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = ProColors.TextPrimary),
            border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(brush = SolidColor(ProColors.SubtleBorder)),
            modifier = Modifier.weight(1f).height(38.dp),
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 10.dp)
        ) {
            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(6.dp))
            Text("Copy PGN", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
        }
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
    onDepthChange: (Int) -> Unit,
    onDepthCommit: () -> Unit,
    onTogglePureStockfish: () -> Unit,
    onOpenModelManager: () -> Unit,
    onOpenRootTurbo: () -> Unit
) {
    var showPresetsInfo by remember { mutableStateOf(false) }

    // A. Active Engine Compact Status Card
    ProSectionCard(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(ProColors.SuccessGreen)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (state.pureStockfishMode) "Stockfish Only" else "Maia (Primary)",
                    color = ProColors.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${state.activeSlot?.title ?: "No Model"} · ${state.engineStatusLabel}",
                    color = ProColors.TextSecondary,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(ProColors.SuccessGreen.copy(alpha = 0.14f))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text("ACTIVE", color = ProColors.SuccessGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
    }

    // B. Quick Engine Presets
    ProSectionCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Quick Presets", color = ProColors.TextPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
            IconButton(onClick = { showPresetsInfo = !showPresetsInfo }, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Rounded.Info, contentDescription = "Preset Info", tint = ProColors.TextSecondary, modifier = Modifier.size(16.dp))
            }
        }
        val isBulletSafe = state.prefs.blunderShieldEnabled && state.prefs.maiaLookaheadCandidates <= 3 && state.prefs.maiaLookaheadPolicyPct >= 72 && state.prefs.showStockfish
        val isPureMaia = !state.prefs.showStockfish && state.prefs.maiaLookaheadPolicyPct >= 75
        val selectedPresetIdx = when {
            isPureMaia -> 2
            isBulletSafe -> 0
            else -> 1
        }
        ProSegmentedControl(
            options = listOf("Bullet Safe", "Balanced", "Pure Maia"),
            selectedIndex = selectedPresetIdx,
            onSelect = { idx ->
                when (idx) {
                    0 -> onTogglePref {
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
                    1 -> onTogglePref {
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
                    else -> onTogglePref {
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
            }
        )
        AnimatedVisibility(visible = showPresetsInfo) {
            Text(
                text = "Bullet Safe: 3-move lookahead, 75% Policy, Depth 12 + Blunder Shield.\nBalanced: 4-move lookahead, 70% Policy, Depth 15.\nPure Maia: 80% Policy, hides Stockfish arrow.",
                color = ProColors.TextSecondary,
                fontSize = 11.sp,
                lineHeight = 15.sp
            )
        }
    }

    // C & D: Maia Strength + Stockfish Configuration (Responsive 2-Column on wide tablets)
    ProResponsivePair(
        useTwoColumns = useTwoColumns,
        first = {
            // C. Maia Strength (Primary & Secondary ELO in ONE card)
            ProSectionCard(heading = "Maia Strength") {
                ProCompactSlider(
                    label = "Maia Primary ELO",
                    value = state.prefs.maiaElo1,
                    minValue = 600,
                    maxValue = 2600,
                    step = 50,
                    onValueChange = onElo1Change,
                    onFinished = onEloCommit
                )
                HorizontalDivider(color = ProColors.Divider, thickness = 1.dp)
                ProCompactSlider(
                    label = "Maia Secondary ELO",
                    value = state.prefs.maiaElo2,
                    minValue = 600,
                    maxValue = 2600,
                    step = 50,
                    accent = ProColors.SecondaryPurple,
                    onValueChange = onElo2Change,
                    onFinished = onEloCommit
                )
            }
        },
        second = {
            // D. Stockfish Configuration (ONE card)
            ProSectionCard(heading = "Stockfish Configuration") {
                ProCompactSlider(
                    label = "Stockfish Depth",
                    value = state.prefs.stockfishDepth,
                    minValue = 6,
                    maxValue = 24,
                    step = 1,
                    infoNote = "Higher depth searches deeper tactics but takes slightly longer in Bullet.",
                    onValueChange = onDepthChange,
                    onFinished = onDepthCommit
                )
                HorizontalDivider(color = ProColors.Divider, thickness = 1.dp)
                ProSettingRow(
                    title = "Stockfish Full Strength",
                    description = "Uncapped Skill Level 20 (~3650+)",
                    icon = Icons.Rounded.Bolt,
                    iconTint = ProColors.PrimaryCyan,
                    checked = state.prefs.stockfishFullStrength,
                    onToggle = { onTogglePref { it.copy(stockfishFullStrength = !it.stockfishFullStrength) } }
                )
                AnimatedVisibility(visible = !state.prefs.stockfishFullStrength) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        HorizontalDivider(color = ProColors.Divider, thickness = 1.dp)
                        ProCompactSlider(
                            label = "Stockfish Custom ELO",
                            value = state.prefs.stockfishCustomElo,
                            minValue = 1320,
                            maxValue = 3190,
                            step = 50,
                            infoNote = "Caps UCI_Elo between 1320 and 3190.",
                            onValueChange = { v -> onTogglePref { it.copy(stockfishCustomElo = v) } },
                            onFinished = {}
                        )
                    }
                }
            }
        }
    )

    // E. Maia Behaviour & Advanced Intelligence
    ProSectionCard(heading = "Maia Behaviour") {
        ProSettingRow(
            title = "Maia Pro Opponent Lock",
            description = "Assume equal opponent ELO for solid play",
            icon = Icons.Rounded.VerifiedUser,
            iconTint = ProColors.PrimaryCyan,
            checked = state.prefs.maiaProOpponentLock,
            guide = SettingGuideInfo(
                howItWorks = "নিজের আর প্রতিপক্ষের ELO সমান ধরে Maia-র সবচেয়ে সলিড চাল বাছাই করে।",
                bestSetting = "ON রাখুন (বিশেষ করে ১৮০০+ প্রতিপক্ষের বিরুদ্ধে)।",
                avoidSetting = "প্রতিপক্ষের রেটিং অনুযায়ী ট্র্যাপ স্টাইল চাইলে OFF রাখতে পারেন।"
            ),
            onToggle = { onTogglePref { it.copy(maiaProOpponentLock = !it.maiaProOpponentLock) } }
        )
        HorizontalDivider(color = ProColors.Divider, thickness = 1.dp)
        ProSettingRow(
            title = "Maia-3 Human Lookahead",
            description = "2-ply opponent-reply check before ranking",
            icon = Icons.Rounded.AutoAwesome,
            iconTint = ProColors.SecondaryPurple,
            checked = state.prefs.maiaHumanLookahead,
            guide = SettingGuideInfo(
                howItWorks = "Maia-র শীর্ষ চালগুলোর বিরুদ্ধে প্রতিপক্ষের জবাব ২ ধাপ এগিয়ে যাচাই করে।",
                bestSetting = "Blitz/Rapid-এ ON রাখুন; <20s বুলেট স্ক্র্যাম্বলে অটো ০-প্লাই হয়ে যায়।",
                avoidSetting = "একদম ইনস্ট্যান্ট ০-প্লাই চাল চাইলে OFF রাখতে পারেন।"
            ),
            onToggle = { onTogglePref { it.copy(maiaHumanLookahead = !it.maiaHumanLookahead) } }
        )
        AnimatedVisibility(visible = state.prefs.maiaHumanLookahead) {
            Column(
                modifier = Modifier.padding(top = 6.dp, bottom = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ProCompactSlider(
                    label = "Lookahead Candidates",
                    value = state.prefs.maiaLookaheadCandidates,
                    minValue = 2,
                    maxValue = 5,
                    step = 1,
                    infoNote = "2–3 = faster for Bullet, 4–5 = deeper verification.",
                    onValueChange = { v -> onTogglePref { it.copy(maiaLookaheadCandidates = v) } },
                    onFinished = {}
                )
                ProCompactSlider(
                    label = "Policy Intuition %",
                    value = state.prefs.maiaLookaheadPolicyPct,
                    minValue = 55,
                    maxValue = 85,
                    step = 5,
                    valueSuffix = "%",
                    accent = ProColors.SecondaryPurple,
                    infoNote = "Higher % trusts Maia's natural human intuition (recommended 70–75%).",
                    onValueChange = { v -> onTogglePref { it.copy(maiaLookaheadPolicyPct = v) } },
                    onFinished = {}
                )
            }
        }
        HorizontalDivider(color = ProColors.Divider, thickness = 1.dp)
        ProSettingRow(
            title = "Tactical Blunder Shield",
            description = "Net-SEE, Endgame Guard & Always-1-Safe",
            icon = Icons.Rounded.Shield,
            iconTint = ProColors.SuccessGreen,
            checked = state.prefs.blunderShieldEnabled,
            guide = SettingGuideInfo(
                howItWorks = "পিস হ্যাং, Mate-in-1 ও বড় ট্যাকটিকাল ড্রপ ধরলে লাল Don't Play দেখায় এবং সেফ চালকে #1 করে।",
                bestSetting = "সবসময় ON রাখুন — এন্ডগেমে অটোমেটিক আরও টাইট হয়ে যায়।",
                avoidSetting = "কোনো সতর্কতা ছাড়া পিওর Maia দেখতে চাইলে OFF রাখুন।"
            ),
            onToggle = { onTogglePref { it.copy(blunderShieldEnabled = !it.blunderShieldEnabled) } }
        )
        HorizontalDivider(color = ProColors.Divider, thickness = 1.dp)
        ProSettingRow(
            title = "Stockfish Only Mode",
            description = "Hide Maia arrows & use pure Stockfish",
            icon = Icons.Rounded.Memory,
            iconTint = ProColors.SecondaryPurple,
            checked = state.pureStockfishMode,
            onToggle = onTogglePureStockfish
        )
    }

    // F & G: Dedicated Screen Navigation Cards (Model Manager & Root Turbo)
    val installedCount = state.slotStatuses.count { it.isInstalled }
    ProResponsivePair(
        useTwoColumns = useTwoColumns,
        first = {
            ProNavCard(
                title = "Maia-3 Model Manager",
                subtitle = "$installedCount Models · ${state.activeSlot?.shortTag ?: "None"} Active · Auto-Switch ${if (state.autoSwitchModelByTc) "ON" else "OFF"}",
                actionLabel = "MANAGE MODELS",
                icon = Icons.Rounded.Psychology,
                iconTint = ProColors.PrimaryCyan,
                badgeText = "$installedCount/3",
                badgeColor = ProColors.PrimaryCyan,
                onClick = onOpenModelManager
            )
        },
        second = {
            val rootActive = state.rootAvailable == true
            val tweaksOn = listOf(state.rootAntiKillRam, state.rootCpuBoost, state.rootRefresh144).count { it }
            ProNavCard(
                title = "Root Turbo",
                subtitle = "$tweaksOn/3 Performance Tweaks · Manage Settings",
                actionLabel = "PERFORMANCE SETTINGS",
                icon = Icons.Rounded.Bolt,
                iconTint = ProColors.WarningYellow,
                badgeText = if (rootActive) "Root Active" else "Unavailable",
                badgeColor = if (rootActive) ProColors.SuccessGreen else ProColors.TextMuted,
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

    // Model Storage Summary Card
    ProSectionCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("Model Storage", color = ProColors.TextSecondary, fontSize = 11.5.sp)
                Text("$installedCount Models Installed", color = ProColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text("${activeSlot?.title ?: "No model"} currently active", color = ProColors.PrimaryCyan, fontSize = 11.5.sp)
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(ProColors.PrimaryCyan.copy(alpha = 0.14f))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text("$installedCount/3 Slots", color = ProColors.PrimaryCyan, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            }
        }
        HorizontalDivider(color = ProColors.Divider, thickness = 1.dp)
        ProSettingRow(
            title = "Auto-Switch by Time Control",
            description = "Bullet · 5M / Blitz · 23M / Rapid · 79M",
            icon = Icons.Rounded.Speed,
            iconTint = ProColors.PrimaryCyan,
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
                    color = ProColors.PrimaryCyan,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                TextButton(onClick = onCancelDownload, contentPadding = PaddingValues(horizontal = 8.dp)) {
                    Text("Cancel", color = ProColors.DangerRed, fontSize = 11.5.sp)
                }
            }
            LinearProgressIndicator(
                progress = { (downloadProgressPct / 100f).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(4.dp)),
                color = ProColors.PrimaryCyan,
                trackColor = ProColors.ElevatedSurface
            )
            if (downloadProgressLabel.isNotBlank()) {
                Text(downloadProgressLabel, color = ProColors.TextSecondary, fontSize = 11.sp)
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

            if (idx > 0) HorizontalDivider(color = ProColors.Divider, thickness = 1.dp)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val slotTint = when (slot) {
                    MaiaModelSlot.FAST -> ProColors.WarningYellow
                    MaiaModelSlot.BALANCED -> ProColors.PrimaryCyan
                    MaiaModelSlot.PRO -> ProColors.SecondaryPurple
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
                            color = ProColors.TextPrimary,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isActive) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(ProColors.SuccessGreen.copy(alpha = 0.16f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text("ACTIVE", color = ProColors.SuccessGreen, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Text(
                        text = "${slot.recommendedTc} · $sizeText",
                        color = ProColors.TextSecondary,
                        fontSize = 11.5.sp
                    )
                    Text(
                        text = fileText,
                        color = ProColors.TextMuted,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Action: Active has NO Use button; Installed inactive has Use; Missing has Download
                if (!isActive) {
                    if (isInstalled) {
                        FilledTonalButton(
                            onClick = { onActivateSlot(slot) },
                            enabled = !isSwitchingModel,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = ProColors.PrimaryCyan.copy(alpha = 0.18f),
                                contentColor = ProColors.PrimaryCyan
                            ),
                            modifier = Modifier.height(32.dp),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp)
                        ) {
                            Text("Use", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        FilledTonalButton(
                            onClick = { onDownloadSlot(slot) },
                            enabled = downloadingSlot == null,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = ProColors.ElevatedSurface,
                                contentColor = ProColors.TextPrimary
                            ),
                            modifier = Modifier.height(32.dp),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp)
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Get", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                // More Menu (File Access & Delete)
                Box {
                    IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "More", tint = ProColors.TextSecondary, modifier = Modifier.size(18.dp))
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = ProColors.ElevatedSurface
                    ) {
                        DropdownMenuItem(
                            text = { Text("Import Local ONNX", color = ProColors.TextPrimary, fontSize = 12.5.sp) },
                            leadingIcon = { Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = ProColors.PrimaryCyan, modifier = Modifier.size(16.dp)) },
                            onClick = {
                                menuExpanded = false
                                onImportSlot(slot)
                            }
                        )
                        if (isInstalled) {
                            DropdownMenuItem(
                                text = { Text("Delete Model", color = ProColors.DangerRed, fontSize = 12.5.sp) },
                                leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null, tint = ProColors.DangerRed, modifier = Modifier.size(16.dp)) },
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

    // Live Self-Test Outlined Action Button + Inline Result
    ProSectionCard {
        OutlinedButton(
            onClick = onRunSelfTest,
            enabled = !isTestingMaia,
            modifier = Modifier.fillMaxWidth().height(38.dp),
            shape = RoundedCornerShape(10.dp),
            border = ButtonDefaults.outlinedButtonBorder(enabled = !isTestingMaia).copy(
                brush = SolidColor(ProColors.PrimaryCyan.copy(alpha = 0.6f))
            )
        ) {
            if (isTestingMaia) {
                CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp, color = ProColors.PrimaryCyan)
                Spacer(Modifier.width(8.dp))
                Text("Running Live Self-Test...", color = ProColors.PrimaryCyan, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
            } else {
                Icon(Icons.Rounded.Speed, contentDescription = null, tint = ProColors.PrimaryCyan, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Run Live Self-Test", color = ProColors.PrimaryCyan, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        if (diagnostics.isLoaded || diagnostics.lastError != null) {
            val diagColor = if (diagnostics.lastError != null) ProColors.DangerRed else ProColors.SuccessGreen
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
            iconTint = ProColors.SuccessGreen,
            checked = antiKillRam,
            guide = SettingGuideInfo(
                howItWorks = "Root (su) দিয়ে প্রসেসের oom_score_adj = -500 সেট করে যাতে Android ব্যাকগ্রাউন্ডে 79M মডেল কিল না করে।",
                bestSetting = "Root থাকলে ON রাখুন।",
                avoidSetting = "নন-রুট ডিভাইসে এটি সেফলি কোনো কাজ করে না।"
            ),
            onToggle = onToggleAntiKill
        )
        HorizontalDivider(color = ProColors.Divider, thickness = 1.dp)
        ProSettingRow(
            title = "Prime-Core CPU Boost",
            description = "Pin ONNX threads to performance cores",
            icon = Icons.Rounded.Memory,
            iconTint = ProColors.PrimaryCyan,
            checked = cpuBoost,
            guide = SettingGuideInfo(
                howItWorks = "taskset + renice -n -10 দিয়ে ONNX থ্রেডগুলোকে হাই-পারফরম্যান্স কোরে চালায়।",
                bestSetting = "বুলেট গেমে দ্রুত ইনফারেন্সের জন্য ON রাখুন।",
                avoidSetting = "ব্যাটারি সেভ করতে চাইলে OFF রাখতে পারেন।"
            ),
            onToggle = onToggleCpuBoost
        )
        HorizontalDivider(color = ProColors.Divider, thickness = 1.dp)
        ProSettingRow(
            title = "144Hz Refresh Rate Lock",
            description = "Lock max display FPS while playing",
            icon = Icons.Rounded.Bolt,
            iconTint = ProColors.WarningYellow,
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
        ProSectionCard(contentPadding = PaddingValues(12.dp)) {
            Text(
                text = "Root Unavailable — KernelSU / Magisk su permission not detected. All other Maia Vision features work normally without root.",
                color = ProColors.TextSecondary,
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

    // B & C: Board Overlays + Board Appearance
    ProResponsivePair(
        useTwoColumns = useTwoColumns,
        first = {
            // B. Board Overlays (6 compact rows in ONE container — zero rainbow borders)
            ProSectionCard(heading = "Board Overlays") {
                ProSettingRow(
                    title = "Full Board Arrows",
                    description = if (state.prefs.stealthDotMode) "Stealth Dots active" else "Full Maia + Stockfish arrows",
                    icon = Icons.Rounded.Visibility,
                    iconTint = ProColors.PrimaryCyan,
                    checked = !state.prefs.stealthDotMode,
                    onToggle = {
                        if (!state.arrowsEnabled) onToggleArrows()
                        onTogglePref { it.copy(stealthDotMode = !it.stealthDotMode, showMaia1 = true, showMaia2 = true) }
                    }
                )
                HorizontalDivider(color = ProColors.Divider, thickness = 1.dp)
                ProSettingRow(
                    title = "Top-3 Candidate Arrows",
                    description = "Show all 3 Maia candidates on board",
                    icon = Icons.Rounded.Star,
                    iconTint = ProColors.SecondaryPurple,
                    checked = state.showMultiPv,
                    onToggle = onToggleMultiPv
                )
                HorizontalDivider(color = ProColors.Divider, thickness = 1.dp)
                val tacticsOn = state.showTactics || state.prefs.showThreatArrow || state.prefs.showHangingPieces || state.showPassedPawns
                ProSettingRow(
                    title = "Board Tactics & Threats",
                    description = "Forks, pins, threats & hanging pieces",
                    icon = Icons.Rounded.Warning,
                    iconTint = ProColors.WarningYellow,
                    checked = tacticsOn,
                    onToggle = {
                        val next = !tacticsOn
                        onTogglePref { it.copy(showThreatArrow = next, showHangingPieces = next) }
                        if (state.showTactics != next) onToggleTactics()
                        if (state.showPassedPawns != next) onTogglePassedPawns()
                    }
                )
                HorizontalDivider(color = ProColors.Divider, thickness = 1.dp)
                val evalOn = state.prefs.showEvalBar || state.prefs.showEvalTags || state.showMoveBadges
                ProSettingRow(
                    title = "Eval Bar & Move Badges",
                    description = "Glass eval bar, rating pills & badges",
                    icon = Icons.Rounded.BarChart,
                    iconTint = ProColors.PrimaryCyan,
                    checked = evalOn,
                    onToggle = {
                        val next = !evalOn
                        onTogglePref { it.copy(showEvalBar = next, showEvalTags = next) }
                        if (state.showMoveBadges != next) onToggleMoveBadges()
                    }
                )
                HorizontalDivider(color = ProColors.Divider, thickness = 1.dp)
                ProSettingRow(
                    title = "King Safety on Board",
                    description = "Safe / Open / Risk badges on King",
                    icon = Icons.Rounded.Shield,
                    iconTint = ProColors.SuccessGreen,
                    checked = state.showOnBoardTelemetryHud,
                    onToggle = onToggleOnBoardTelemetryHud
                )
                HorizontalDivider(color = ProColors.Divider, thickness = 1.dp)
                ProSettingRow(
                    title = "Show Stockfish Best Line",
                    description = "4th animated Stockfish arrow on board",
                    icon = Icons.Rounded.Memory,
                    iconTint = ProColors.PrimaryCyan,
                    checked = state.prefs.showStockfish,
                    onToggle = { onTogglePref { it.copy(showStockfish = !it.showStockfish) } }
                )
            }
        },
        second = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // C. Board Appearance (Theme Swatches + Arrow Opacity)
                ProSectionCard(heading = "Board Appearance") {
                    Text("Theme & Style", color = ProColors.TextSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StudioNeonTheme.entries.forEach { t ->
                            val selected = state.neonTheme == t
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(t.primary)
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) ComposeColor.White else ProColors.SubtleBorder,
                                        shape = CircleShape
                                    )
                                    .clickable { onSelectNeonTheme(t) },
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = ProColors.Background, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = ProColors.Divider, thickness = 1.dp)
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

                // D. Custom Arrow Colors (Collapsed! 5 compact rows -> Tap opens 8-color picker dialog)
                ProSectionCard(heading = "Custom Arrow Colors") {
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
                        ColorPickerTarget("Stockfish Best", state.palette.stockfishHex) { hex ->
                            onUpdatePalette(state.palette.copy(stockfishHex = hex))
                        },
                        ColorPickerTarget("Threat Arrow", state.palette.threatHex) { hex ->
                            onUpdatePalette(state.palette.copy(threatHex = hex))
                        }
                    )
                    categories.forEachIndexed { idx, item ->
                        if (idx > 0) HorizontalDivider(color = ProColors.Divider, thickness = 1.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 46.dp)
                                .clickable { onPickArrowColor(item) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = item.title,
                                color = ProColors.TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(ComposeColor(Color.parseColor(item.currentHex)))
                                        .border(1.5.dp, ComposeColor.White.copy(alpha = 0.65f), CircleShape)
                                )
                                Icon(
                                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = ProColors.TextMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    )

    // E & F: Sound & Interaction + Focus & Interface
    ProResponsivePair(
        useTwoColumns = useTwoColumns,
        first = {
            ProSectionCard(heading = "Sound & Interaction") {
                ProSettingRow(
                    title = "Sound & Haptic Alerts",
                    description = "Micro-tones & vibration on Blunder & Mate",
                    icon = Icons.Rounded.VolumeUp,
                    iconTint = ProColors.WarningYellow,
                    checked = state.soundAlertsEnabled,
                    onToggle = onToggleSoundAlerts
                )
            }
        },
        second = {
            ProSectionCard(heading = "Focus & Interface") {
                ProSettingRow(
                    title = "Zen Board Mode",
                    description = "Clean distraction-free board UI",
                    icon = Icons.Rounded.Eco,
                    iconTint = ProColors.SuccessGreen,
                    checked = state.zenMode,
                    onToggle = onToggleZenMode
                )
                HorizontalDivider(color = ProColors.Divider, thickness = 1.dp)
                ProSettingRow(
                    title = "Tablet Docked Side-Panel",
                    description = "Dock Studio flush to right edge",
                    icon = Icons.Rounded.ViewSidebar,
                    iconTint = ProColors.PrimaryCyan,
                    checked = state.dockedPanelMode,
                    onToggle = onToggleDockedPanel
                )
                HorizontalDivider(color = ProColors.Divider, thickness = 1.dp)
                ProSettingRow(
                    title = "Built-in Ad Blocker",
                    description = "Block ads inside Chess Studio",
                    icon = Icons.Rounded.Block,
                    iconTint = ProColors.SecondaryPurple,
                    checked = state.adBlockEnabled,
                    onToggle = onToggleAdBlock
                )
            }
        }
    )

    ProSectionCard(heading = "Floating Dock Position") {
        Text(
            text = "Dock স্ক্রিনের বাইরে গেলে বা অবস্থান ফেরাতে চাইলে — Reset dock to bottom-right.",
            color = ProColors.TextSecondary,
            fontSize = 11.5.sp,
            lineHeight = 16.sp
        )
        OutlinedButton(
            onClick = onResetDockOffset,
            modifier = Modifier.fillMaxWidth().height(44.dp),
            shape = RoundedCornerShape(10.dp)
        ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = ProColors.PrimaryCyan, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(8.dp))
            Text("Reset Dock Position", color = ProColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }

    // Compact Update Check Button
    OutlinedButton(
        onClick = onCheckAppUpdate,
        modifier = Modifier.fillMaxWidth().height(38.dp),
        shape = RoundedCornerShape(10.dp),
        border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(brush = SolidColor(ProColors.SubtleBorder))
    ) {
        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = ProColors.TextSecondary, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(6.dp))
        Text("Check for App Update (GitHub)", color = ProColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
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
            .background(ProColors.CardSurface)
            .border(1.dp, ProColors.SubtleBorder, shape)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
                .clickable { onExpandedChange(!expanded) }
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, contentDescription = null, tint = ProColors.PrimaryCyan, modifier = Modifier.size(18.dp))
            Text(heading, color = ProColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Icon(
                imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                contentDescription = if (expanded) "Collapse" else "Expand",
                tint = ProColors.TextSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
        if (expanded) {
            HorizontalDivider(color = ProColors.Divider, thickness = 1.dp)
            Column(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp),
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
    onEloCommit: () -> Unit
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
        !state.botEnabled -> ProColors.TextMuted
        state.botPaused || state.botStatus == "PAUSED" -> ProColors.WarningYellow
        state.botStatus == "ERROR" -> ProColors.DangerRed
        state.botStatus == "MOVING" -> ProColors.PrimaryCyan
        else -> ProColors.SuccessGreen
    }

    // 1. Always-visible Quick Controls (keeps primary controls short and readable).
    ProSectionCard(heading = if (bn) "দ্রুত নিয়ন্ত্রণ (Quick Controls)" else "Quick Controls") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when {
                        !state.botEnabled -> if (bn) "বট বন্ধ" else "Bot is OFF"
                        state.botPaused -> if (bn) "বট বিরতি দিয়েছে" else "Bot is paused"
                        else -> if (bn) "বট চলছে" else "Bot is running"
                    },
                    color = ProColors.TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = state.botStatusDetail,
                    color = ProColors.TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(statusColor.copy(alpha = 0.15f)).padding(horizontal = 9.dp, vertical = 6.dp)
            ) {
                Text(
                    text = when {
                        state.botPaused -> "PAUSED"
                        state.botStatus == "ANALYZING" && bn -> "বিশ্লেষণ"
                        state.botStatus == "MOVING" && bn -> "চাল দিচ্ছে"
                        state.botStatus == "WAITING" && bn -> "অপেক্ষা"
                        else -> state.botStatus
                    },
                    color = statusColor,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (state.botEnabled && botProgress > 0.001f) {
            LinearProgressIndicator(
                progress = { botProgress.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(3.dp)),
                color = ProColors.PrimaryCyan,
                trackColor = ProColors.ElevatedSurface
            )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(ProColors.ElevatedSurface).padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.Schedule, contentDescription = null, tint = ProColors.TextSecondary, modifier = Modifier.size(15.dp))
                Text(
                    text = (if (bn) "সময় " else "Clock ") + formatBotClockMs(myClockMs),
                    color = if (myClockMs in 1..15000L) ProColors.WarningYellow else ProColors.TextSecondary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
            Row(
                modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(ProColors.ElevatedSurface).padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = ProColors.PrimaryCyan, modifier = Modifier.size(15.dp))
                Text(
                    text = (if (bn) "চাল " else "Move ") + if (state.botLastResponseMs >= 0L) "${state.botLastResponseMs} ms" else "—",
                    color = ProColors.PrimaryCyan,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }

        // Human Enhance / engine mode clarity badge
        val modeBadge = when {
            state.prefs.botEngineStyle == BotEngineStyle.STOCKFISH -> "Engine Mode: Stockfish Max"
            state.prefs.botEngineStyle == BotEngineStyle.MAIA_HUMAN || !state.prefs.botHumanEnhance -> "Human Mode: Maia-led (Policy + Value)"
            else -> "Human Mode: Maia-led (Stockfish Guard)"
        }
        Row(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(ProColors.SuccessGreen.copy(alpha = 0.10f)).padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Icon(Icons.Rounded.Shield, contentDescription = null, tint = ProColors.SuccessGreen, modifier = Modifier.size(16.dp))
            Text(modeBadge, color = ProColors.SuccessGreen, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }

        Box(
            modifier = Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(12.dp)).background(if (state.botEnabled) ProColors.DangerRed else ProColors.SuccessGreen).clickable { onToggleBot() },
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(if (state.botEnabled) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, contentDescription = null, tint = ComposeColor.White, modifier = Modifier.size(20.dp))
                Text(
                    text = if (state.botEnabled) { if (bn) "বট বন্ধ করুন" else "STOP BOT" } else { if (bn) "বট চালু করুন" else "START BOT" },
                    color = ComposeColor.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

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
            color = ProColors.TextMuted,
            fontSize = 11.5.sp,
            lineHeight = 15.sp
        )

        HorizontalDivider(color = ProColors.Divider, thickness = 1.dp)
        Text(if (bn) "ইঞ্জিন স্টাইল" else "Engine Style", color = ProColors.TextSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
        ProSegmentedControl(
            options = listOf("Hybrid", "Maia", "Stockfish"),
            selectedIndex = BotEngineStyle.entries.indexOf(state.prefs.botEngineStyle).coerceAtLeast(0),
            onSelect = { idx -> BotEngineStyle.entries.getOrNull(idx)?.let(onSelectBotEngineStyle) }
        )
        Text(
            text = when {
                state.prefs.botEngineStyle == BotEngineStyle.MAIA_HUMAN -> if (bn) "Maia Pure: Stockfish কখনো চাল বেছে নেবে না।" else "Maia Pure: Stockfish never selects a move for this style."
                state.prefs.botEngineStyle == BotEngineStyle.HYBRID -> if (bn) "Maia মানুষী চাল + প্রয়োজনে Stockfish/Blunder গার্ড।" else "Maia human candidates with Stockfish/Blunder safety guard."
                else -> "Stockfish Max picks the engine's strongest move."
            },
            color = ProColors.TextSecondary,
            fontSize = 11.5.sp,
            lineHeight = 15.sp
        )
        Text(if (bn) "চাল চালানোর দিক" else "Bot Play Mode", color = ProColors.TextSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
        ProSegmentedControl(
            options = listOf("My Side", "White", "Black", "Both"),
            selectedIndex = BotPlayMode.entries.indexOf(state.prefs.botPlayMode).coerceAtLeast(0),
            onSelect = { idx -> BotPlayMode.entries.getOrNull(idx)?.let(onSelectBotPlayMode) }
        )
        ProSettingRow(
            title = if (bn) "Bullet Turbo" else "Bullet Turbo Mode",
            description = if (bn) "দ্রুত Maia-first চাল, ছোট বিরতি ও অ্যানিমেশনবিহীন মুভ।" else "Fast Maia-first moves, short base delay and instant move animation.",
            icon = Icons.Rounded.Bolt,
            iconTint = ProColors.WarningYellow,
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
    }

    // Profiles are visible immediately: one-tap built-in presets and user-saved presets.
    ProSectionCard(heading = if (bn) "বট প্রিসেট (Profiles)" else "Bot Profiles") {
        Text(
            text = if (bn) "এক ট্যাপে পুরো সেটিংস বদলান; নিচের কাস্টম প্রিসেটও সেভ করতে পারেন।" else "One tap applies a full bot setup. Save your current settings as a custom profile too.",
            color = ProColors.TextSecondary,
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
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) ProColors.PrimaryCyan.copy(alpha = 0.18f) else ProColors.Background)
                            .border(1.dp, if (active) ProColors.PrimaryCyan else ProColors.SubtleBorder, RoundedCornerShape(10.dp))
                            .clickable { onApplyBotPreset(spec.id) }
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = spec.title,
                            color = if (active) ProColors.PrimaryCyan else ProColors.TextPrimary,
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
                    modifier = Modifier.fillMaxWidth().heightIn(min = 42.dp).clip(RoundedCornerShape(8.dp)).background(ProColors.Background).padding(start = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(spec.title, color = ProColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    TextButton(onClick = { onApplyBotPreset(spec.id) }) {
                        Text(if (bn) "বসান" else "Apply", color = ProColors.PrimaryCyan, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = { onDeleteCustomBotPreset(spec.id) }, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete preset", tint = ProColors.DangerRed, modifier = Modifier.size(17.dp))
                    }
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = customPresetName,
                onValueChange = { customPresetName = it.take(28) },
                singleLine = true,
                label = { Text(if (bn) "প্রিসেটের নাম" else "Custom name", fontSize = 11.sp) },
                modifier = Modifier.weight(1f)
            )
            FilledTonalButton(
                onClick = {
                    if (customPresetName.isNotBlank()) {
                        onSaveCustomBotPreset(customPresetName)
                        customPresetName = ""
                    }
                },
                modifier = Modifier.height(48.dp),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(if (bn) "সেভ" else "Save", color = ProColors.PrimaryCyan, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
    }

    // 2. Collapsed by default: safety & human style options.
    CollapsibleProSection(
        heading = if (bn) "সেফটি ও মানুষী স্টাইল (Safety & Human)" else "Safety & Human Style",
        icon = Icons.Rounded.Shield,
        expanded = safetyOpen,
        onExpandedChange = { safetyOpen = it }
    ) {
        if (state.prefs.botEngineStyle != BotEngineStyle.STOCKFISH) {
            ProCompactSlider(
                label = "Maia Strength (ELO)",
                value = state.prefs.maiaElo1,
                minValue = 600,
                maxValue = 2600,
                step = 50,
                accent = ProColors.SecondaryPurple,
                onValueChange = onElo1Change,
                onFinished = onEloCommit
            )
            HorizontalDivider(color = ProColors.Divider, thickness = 1.dp)
        }
        ProSettingRow(
            title = "Blunder Guard",
            description = if (bn) "তালিকাভুক্ত ভুল চাল বাদ দিয়ে নিরাপদ বিকল্প বেছে নেয়।" else "Rejects flagged moves when a safe engine alternative exists.",
            icon = Icons.Rounded.Shield,
            iconTint = ProColors.SuccessGreen,
            checked = state.prefs.botBlunderGuard,
            onToggle = onToggleBotBlunderGuard
        )
        HorizontalDivider(color = ProColors.Divider, thickness = 1.dp)
        ProSettingRow(
            title = "Human Variation",
            description = if (bn) "শীর্ষ Maia ক্যান্ডিডেট থেকে সামান্য বৈচিত্র্য রাখে।" else "Varies among top Maia candidates and humanizes delay.",
            icon = Icons.Rounded.Psychology,
            iconTint = ProColors.SecondaryPurple,
            checked = state.prefs.botHumanVariation,
            onToggle = onToggleBotHumanVariation
        )
        HorizontalDivider(color = ProColors.Divider, thickness = 1.dp)
        ProSettingRow(
            title = "Maia Human Enhance",
            description = if (bn) "Maia Policy ও Value চাল বেছে নেয়; Stockfish কেবল গার্ড।" else "Maia Policy + Value choose human plans; Stockfish acts only as guard.",
            icon = Icons.Rounded.AutoAwesome,
            iconTint = ProColors.PrimaryCyan,
            checked = state.prefs.botHumanEnhance,
            onToggle = onToggleBotHumanEnhance
        )
        HorizontalDivider(color = ProColors.Divider, thickness = 1.dp)
        ProSettingRow(
            title = if (bn) "ওপেনিং বুক (প্রথম ১২ প্লাই)" else "Opening Book Fast-Path",
            description = if (bn) "প্রথম ১২ প্লাই <৫ms বিল্ট-ইন ECO বুক থেকে তাৎক্ষণিক চাল।" else "Preloaded ECO book picks first 12 plies in <5ms without engine wait.",
            icon = Icons.Rounded.EmojiEvents,
            iconTint = ProColors.WarningYellow,
            checked = state.prefs.botOpeningBookEnabled,
            onToggle = onToggleBotOpeningBook
        )
        HorizontalDivider(color = ProColors.Divider, thickness = 1.dp)
        ProSettingRow(
            title = if (bn) "স্মার্ট মানুষী টাইমিং" else "Smart Human Timing",
            description = if (bn) "সহজ রিক্যাপচারে দ্রুত, জটিল বা কঠিন পজিশনে বেশি সময় ভাবে।" else "Quick recaptures in 30–60ms and more thought on complex positions.",
            icon = Icons.Rounded.Schedule,
            iconTint = ProColors.PrimaryCyan,
            checked = state.prefs.botHumanTimeManagement,
            onToggle = onToggleBotHumanTimeManagement
        )
        HorizontalDivider(color = ProColors.Divider, thickness = 1.dp)
        ProSettingRow(
            title = "No-Animation Instant Move",
            description = if (bn) "চাল পাঠানোর সময় ১৫০–২০০ms বাঁচায়।" else "Saves 150–200ms per move by skipping slide animation.",
            icon = Icons.Rounded.Speed,
            iconTint = ProColors.PrimaryCyan,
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
            iconTint = ProColors.WarningYellow,
            checked = state.prefs.botAutoStartNewGame,
            onToggle = onToggleBotAutoStartNewGame
        )
        HorizontalDivider(color = ProColors.Divider, thickness = 1.dp)
        OutlinedButton(
            onClick = onResetBotSettings,
            modifier = Modifier.fillMaxWidth().height(44.dp),
            shape = RoundedCornerShape(10.dp)
        ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = ProColors.PrimaryCyan, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(8.dp))
            Text(if (bn) "বট সেটিংস ডিফল্টে ফেরান" else "Reset Bot Settings to Default", color = ProColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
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
                color = ProColors.TextMuted,
                fontSize = 11.5.sp
            )
        } else {
            state.botRecentMoves.asReversed().forEach { entry ->
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(ProColors.PrimaryCyan))
                    Text(entry, color = ProColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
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
            .clip(RoundedCornerShape(12.dp))
            .background(ProColors.CardSurface)
            .border(1.dp, ProColors.SubtleBorder, RoundedCornerShape(12.dp))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        tabs.forEach { (label, icon, idx) ->
            val selected = selectedTab == idx
            val bg by animateColorAsState(
                targetValue = if (selected) ProColors.PrimaryCyan.copy(alpha = 0.18f) else ComposeColor.Transparent,
                animationSpec = tween(160),
                label = "tabBg"
            )
            val borderCol by animateColorAsState(
                targetValue = if (selected) ProColors.PrimaryCyan.copy(alpha = 0.70f) else ComposeColor.Transparent,
                animationSpec = tween(160),
                label = "tabBorder"
            )
            val contentCol by animateColorAsState(
                targetValue = if (selected) ProColors.PrimaryCyan else ProColors.TextSecondary,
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
                Icon(icon, contentDescription = null, tint = contentCol, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    text = label,
                    color = if (selected) ProColors.TextPrimary else contentCol,
                    fontSize = 11.5.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                )
                if (idx == 2 && botTabBadge) {
                    Spacer(Modifier.width(3.dp))
                    Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(ProColors.WarningYellow))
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
            .background(ProColors.Background)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        IconButton(onClick = onBack, modifier = Modifier.size(34.dp)) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = ProColors.PrimaryCyan, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = ProColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = ProColors.TextSecondary, fontSize = 11.sp)
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(statusColor.copy(alpha = 0.14f))
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Text(statusText, color = statusColor, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
        }
        IconButton(onClick = onClose, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Rounded.Close, contentDescription = "Close", tint = ProColors.TextSecondary, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun ProSectionCard(
    heading: String? = null,
    contentPadding: PaddingValues = PaddingValues(13.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(ProColors.CardSurface)
            .border(1.dp, ProColors.SubtleBorder, shape)
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (heading != null) {
            Text(
                text = heading,
                color = ProColors.TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 2.dp)
            )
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
            .size(30.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(tint.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun ProSwitch(
    checked: Boolean,
    onToggle: () -> Unit
) {
    val trackColor by animateColorAsState(
        targetValue = if (checked) ProColors.PrimaryCyan else ComposeColor(0xFF28354E),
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
                .heightIn(min = 52.dp)
                .clickable { onToggle() }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ProIconBadge(icon, iconTint)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = ProColors.TextPrimary,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (description.isNotBlank()) {
                    Text(
                        text = description,
                        color = ProColors.TextSecondary,
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (guide != null) {
                IconButton(onClick = { showGuide = !showGuide }, modifier = Modifier.size(28.dp)) {
                    Icon(
                        Icons.Rounded.Info,
                        contentDescription = "Info",
                        tint = if (showGuide) ProColors.PrimaryCyan else ProColors.TextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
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
                        .background(ProColors.ElevatedSurface)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(guide.howItWorks, color = ProColors.TextPrimary, fontSize = 11.sp, lineHeight = 15.sp)
                    Text("Best: ${guide.bestSetting}", color = ProColors.SuccessGreen, fontSize = 11.sp, lineHeight = 15.sp)
                    Text("Avoid: ${guide.avoidSetting}", color = ProColors.WarningYellow, fontSize = 11.sp, lineHeight = 15.sp)
                    if (!guide.redNote.isNullOrBlank()) {
                        Text("Note: ${guide.redNote}", color = ProColors.DangerRed, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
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
    accent: ComposeColor = ProColors.PrimaryCyan,
    infoNote: String? = null,
    onValueChange: (Int) -> Unit,
    onFinished: () -> Unit
) {
    var showInfo by remember { mutableStateOf(false) }
    var showDirectInput by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(label, color = ProColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                if (infoNote != null) {
                    IconButton(onClick = { showInfo = !showInfo }, modifier = Modifier.size(22.dp)) {
                        Icon(Icons.Rounded.Info, contentDescription = "Info", tint = ProColors.TextMuted, modifier = Modifier.size(14.dp))
                    }
                }
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(7.dp))
                    .background(accent.copy(alpha = 0.14f))
                    .clickable { showDirectInput = true }
                    .padding(horizontal = 8.dp, vertical = 2.dp)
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
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(ProColors.ElevatedSurface)
                    .border(1.dp, ProColors.SubtleBorder, CircleShape)
                    .clickable {
                        val next = (value - step).coerceIn(minValue, maxValue)
                        if (next != value) {
                            onValueChange(next)
                            onFinished()
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Text("−", color = ProColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }

            Slider(
                value = value.toFloat().coerceIn(minValue.toFloat(), maxValue.toFloat()),
                onValueChange = { raw ->
                    val snapped = (((raw - minValue) / step).roundToInt() * step + minValue).coerceIn(minValue, maxValue)
                    if (snapped != value) onValueChange(snapped)
                },
                onValueChangeFinished = onFinished,
                valueRange = minValue.toFloat()..maxValue.toFloat(),
                modifier = Modifier.weight(1f).height(26.dp),
                colors = SliderDefaults.colors(
                    thumbColor = accent,
                    activeTrackColor = accent,
                    inactiveTrackColor = ProColors.ElevatedSurface
                )
            )

            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(ProColors.ElevatedSurface)
                    .border(1.dp, ProColors.SubtleBorder, CircleShape)
                    .clickable {
                        val next = (value + step).coerceIn(minValue, maxValue)
                        if (next != value) {
                            onValueChange(next)
                            onFinished()
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Text("+", color = ProColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }

        if (infoNote != null) {
            AnimatedVisibility(visible = showInfo) {
                Text(infoNote, color = ProColors.TextSecondary, fontSize = 11.sp, lineHeight = 14.sp)
            }
        }
    }

    if (showDirectInput) {
        var inputText by remember(value) { mutableStateOf(value.toString()) }
        AlertDialog(
            onDismissRequest = { showDirectInput = false },
            containerColor = ProColors.CardSurface,
            title = { Text(label, color = ProColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold) },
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
                    Text("Apply", color = ProColors.PrimaryCyan, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDirectInput = false }) {
                    Text("Cancel", color = ProColors.TextSecondary)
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
            .height(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(ProColors.Background)
            .border(1.dp, ProColors.SubtleBorder, RoundedCornerShape(10.dp))
            .padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        options.forEachIndexed { idx, label ->
            val selected = idx == selectedIndex
            val bg by animateColorAsState(
                targetValue = if (selected) ProColors.PrimaryCyan else ComposeColor.Transparent,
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
                    color = if (selected) ProColors.Background else ProColors.TextSecondary,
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
    val shape = RoundedCornerShape(10.dp)
    val tint = if (active) ProColors.PrimaryCyan else ProColors.TextSecondary
    Box(
        modifier = modifier
            .height(42.dp)
            .clip(shape)
            .background(if (active) ProColors.PrimaryCyan.copy(alpha = 0.18f) else ProColors.Background)
            .border(
                1.dp,
                if (active) ProColors.PrimaryCyan.copy(alpha = 0.7f) else ProColors.SubtleBorder,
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
    actionLabel: String,
    icon: ImageVector,
    iconTint: ComposeColor,
    badgeText: String,
    badgeColor: ComposeColor,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(ProColors.CardSurface)
            .border(1.dp, ProColors.SubtleBorder, shape)
            .clickable { onClick() }
            .padding(13.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ProIconBadge(icon, iconTint)
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = ProColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = ProColors.TextSecondary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(7.dp))
                    .background(badgeColor.copy(alpha = 0.14f))
                    .padding(horizontal = 7.dp, vertical = 3.dp)
            ) {
                Text(badgeText, color = badgeColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End
        ) {
            Text(actionLabel, color = ProColors.PrimaryCyan, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = ProColors.PrimaryCyan, modifier = Modifier.size(16.dp))
        }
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
        containerColor = ProColors.CardSurface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Palette, contentDescription = null, tint = ProColors.PrimaryCyan, modifier = Modifier.size(18.dp))
                Text(title, color = ProColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Select an arrow color:", color = ProColors.TextSecondary, fontSize = 12.sp)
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
                                        color = if (isSelected) ComposeColor.White else ProColors.SubtleBorder,
                                        shape = CircleShape
                                    )
                                    .clickable { onSelect(hex) },
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = ProColors.Background, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", color = ProColors.PrimaryCyan, fontWeight = FontWeight.SemiBold)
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
