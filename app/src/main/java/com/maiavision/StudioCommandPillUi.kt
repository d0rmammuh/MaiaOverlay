package com.maiavision

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import kotlinx.coroutines.flow.StateFlow
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import com.maiavision.assets.MaiaModelSlot
import com.maiavision.assets.MaiaSlotStatus
import com.maiavision.chess.BoardInsights
import com.maiavision.chess.BoardInsightsAnalyzer
import com.maiavision.chess.KingSafetyLevel
import com.maiavision.chess.WdlProbs
import com.maiavision.engine.MaiaDiagnosticsSnapshot

// Shared dock card width so BotQuickBar and MaiaCommandPillV2 always align 1:1.
internal val CommandDockCardWidth = 340.dp

/**
 * Maia Vision v19.0 — Neon Glass Floating Command Bar (Command Pill v2).
 *
 * Matches the custom sleek 3-tier Neon Cyan-to-Purple Glass HUD layout:
 * - Row 1: [● Live/Mode] | [Knight + Maia ELO / Engine Active] | [Chip + 23M / Model] | [Bars + 0.0 / Eval]
 * - Row 2: [Green Chip] ON: maia3-23m.fp32.onnx (87MB)                              [>]
 * - Row 3: [Glowing Eye Pill] | [⇅] [↻] [📊] [🎛] [⌄]  (clean rounded pills, zero overlap)
 */
@Composable
internal fun MaiaCommandPillV2(
    evalScore: String,
    detectedTimeControl: String,
    isPuzzleMode: Boolean,
    maiaElo1: Int,
    activeSlot: MaiaModelSlot?,
    maiaDiagnostics: MaiaDiagnosticsSnapshot,
    isSwitchingModel: Boolean,
    arrowsEnabled: Boolean,
    isPanelOpen: Boolean,
    isReviewOpen: Boolean,
    manualFlipOverride: Boolean?,
    theme: StudioNeonTheme,
    onWakeDock: () -> Unit,
    onCycleSlot: () -> Unit,
    onOpenEngineSettings: () -> Unit,
    onToggleArrows: () -> Unit,
    onToggleFlip: () -> Unit,
    onForceSync: () -> Unit,
    onOpenReview: () -> Unit,
    onTogglePanel: () -> Unit
) {
    var isCollapsed by rememberSaveable { mutableStateOf(false) }

    val gameModeLabel = when {
        isPuzzleMode -> "Puzzle"
        detectedTimeControl.contains("Bullet", ignoreCase = true) -> "Bullet"
        detectedTimeControl.contains("Blitz", ignoreCase = true) -> "Blitz"
        detectedTimeControl.contains("Rapid", ignoreCase = true) -> "Rapid"
        detectedTimeControl.isNotEmpty() -> detectedTimeControl
        else -> "Live"
    }
    val onnxLoaded = maiaDiagnostics.isLoaded
    val liveDotColor = when {
        isSwitchingModel -> Color(0xFFFBBF24)
        onnxLoaded -> Color(0xFF10D98B)
        else -> Color(0xFFF87171)
    }
    val engineStatusText = when {
        isSwitchingModel -> "Switching model"
        onnxLoaded -> "Engine active"
        else -> "Model offline"
    }
    val engineStatusColor = when {
        isSwitchingModel -> Color(0xFFFBBF24)
        onnxLoaded -> Color(0xFF34D399)
        else -> Color(0xFFF87171)
    }
    val slotValueText = when {
        isSwitchingModel -> "..."
        activeSlot != null && onnxLoaded -> activeSlot.shortTag
        onnxLoaded -> "ONNX"
        else -> "OFF"
    }
    val slotSubText = when {
        isSwitchingModel -> "Loading"
        onnxLoaded && maiaDiagnostics.lastInferenceMs > 0L -> "${maiaDiagnostics.lastInferenceMs}ms"
        else -> "Model"
    }
    val activeOnnxFileName = when {
        isSwitchingModel -> "Switching ONNX slot..."
        onnxLoaded && maiaDiagnostics.fileName.isNotEmpty() -> maiaDiagnostics.fileName
        else -> "No ONNX model loaded"
    }
    val activeOnnxSizeTag = if (onnxLoaded && maiaDiagnostics.fileSizeBytes > 0L) {
        String.format("%.0f MB", maiaDiagnostics.fileSizeBytes / (1024.0 * 1024.0))
    } else ""

    AnimatedContent(
        targetState = isCollapsed,
        transitionSpec = { fadeIn(tween(170)).togetherWith(fadeOut(tween(120))) },
        label = "commandPillCollapse"
    ) { collapsed ->
        if (collapsed) {
            // Compact control orb — wrap-content pill aligned to the dock's end.
            Surface(
                shape = CircleShape,
                color = Color(0xF40C1528),
                border = BorderStroke(
                    1.dp,
                    Brush.horizontalGradient(
                        listOf(
                            Color(0xFF24C5DE).copy(alpha = 0.58f),
                            Color(0xFFA855F7).copy(alpha = 0.48f)
                        )
                    )
                ),
                shadowElevation = 10.dp,
                modifier = Modifier.clickable {
                    onWakeDock()
                    isCollapsed = false
                }
            ) {
                Row(
                    modifier = Modifier.height(38.dp).padding(horizontal = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier.size(12.dp).clip(CircleShape).background(liveDotColor.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(Modifier.size(7.dp).clip(CircleShape).background(liveDotColor))
                    }
                    Text(
                        text = activeSlot?.shortTag ?: "Maia",
                        color = MvColors.TextPrimary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                    Box(Modifier.width(1.dp).height(12.dp).background(Color.White.copy(alpha = 0.14f)))
                    Text(
                        text = evalScore,
                        color = Color(0xFF67E8F9),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowUp,
                        contentDescription = "Expand controls",
                        tint = MvColors.TextSecondary,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        } else {
            val cardShape = RoundedCornerShape(22.dp)
            val borderBrush = Brush.horizontalGradient(
                listOf(
                    Color(0xFF24C5DE).copy(alpha = 0.44f),
                    Color(0xFF38BDF8).copy(alpha = 0.18f),
                    Color(0xFFA855F7).copy(alpha = 0.40f)
                )
            )
            Surface(
                shape = cardShape,
                color = Color.Transparent,
                border = BorderStroke(1.dp, borderBrush),
                shadowElevation = 16.dp
            ) {
                Column(
                    modifier = Modifier
                        .width(CommandDockCardWidth)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFA101A2E), Color(0xFC0A1222))
                            )
                        )
                        .padding(horizontal = 12.dp, vertical = 11.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    // Header: engine identity on the left, unified metric capsule on the right.
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.025f))
                                .clickable {
                                    onWakeDock()
                                    onOpenEngineSettings()
                                }
                                .padding(end = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_maia_vision_logo),
                                contentDescription = "Maia Vision",
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(11.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Maia $maiaElo1",
                                    color = MvColors.TextPrimary,
                                    fontSize = 14.5.sp,
                                    lineHeight = 17.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(Modifier.size(5.dp).clip(CircleShape).background(engineStatusColor))
                                    Text(
                                        text = "$gameModeLabel · $engineStatusText",
                                        color = engineStatusColor,
                                        fontSize = 10.sp,
                                        lineHeight = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .height(44.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(Color(0xFF151F33))
                                .border(1.dp, Color(0xFF24314A), RoundedCornerShape(13.dp)),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CompactMetricCell(
                                value = slotValueText,
                                label = slotSubText,
                                valueColor = MvColors.TextPrimary,
                                onClick = { onWakeDock(); onCycleSlot() }
                            )
                            Box(Modifier.width(1.dp).height(24.dp).background(Color(0xFF27344E)))
                            CompactMetricCell(
                                value = evalScore,
                                label = "Eval",
                                valueColor = Color(0xFF67E8F9)
                            )
                        }
                    }

                    // Slim model strip: subtle icon chip, single-line filename, quiet metadata.
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(Color(0xA8121C2F))
                            .border(0.8.dp, Color(0x1F94A3B8), RoundedCornerShape(11.dp))
                            .clickable {
                                onWakeDock()
                                onTogglePanel()
                            }
                            .padding(horizontal = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(21.dp).clip(CircleShape).background(MvColors.PrimaryCyan.copy(alpha = 0.13f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Memory, contentDescription = null, tint = Color(0xFF67E8F9), modifier = Modifier.size(12.dp))
                        }
                        Text(
                            text = activeOnnxFileName,
                            color = Color(0xFFE6EDF7),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (activeOnnxSizeTag.isNotEmpty()) {
                            Text(text = activeOnnxSizeTag, color = MvColors.TextMuted, fontSize = 9.5.sp, maxLines = 1)
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Open Studio",
                            tint = MvColors.TextSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                    }

                    // 2 x 3 control grid: generous touch targets, icon badge + readable label.
                    val actionItems = listOf(
                        CommandActionItem("Arrows", if (arrowsEnabled) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff, arrowsEnabled, Color(0xFF38BDF8)) { onToggleArrows() },
                        CommandActionItem("Flip", Icons.Rounded.SwapVert, manualFlipOverride != null, Color(0xFF60A5FA)) { onToggleFlip() },
                        CommandActionItem("Sync", Icons.Rounded.Refresh, false, Color(0xFF34D399)) { onForceSync() },
                        CommandActionItem("Review", Icons.Rounded.BarChart, isReviewOpen, Color(0xFFF59E0B)) { onOpenReview() },
                        CommandActionItem("Controls", Icons.Rounded.Tune, isPanelOpen, Color(0xFFA855F7)) { onTogglePanel() },
                        CommandActionItem("Hide", Icons.Rounded.KeyboardArrowDown, false, Color(0xFF94A3B8)) { isCollapsed = true }
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        actionItems.chunked(3).forEach { rowItems ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                rowItems.forEach { item ->
                                    CommandActionPill(
                                        label = item.label,
                                        icon = item.icon,
                                        active = item.active,
                                        activeColor = item.accent,
                                        modifier = Modifier.weight(1f),
                                        onClick = { onWakeDock(); item.onClick() }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class CommandActionItem(
    val label: String,
    val icon: ImageVector,
    val active: Boolean,
    val accent: Color,
    val onClick: () -> Unit
)

@Composable
internal fun BotQuickBar(
    enabled: Boolean,
    paused: Boolean,
    status: String,
    detail: String,
    configLabel: String,
    clockFlow: StateFlow<BotClockUiState>,
    delayProgressFlow: StateFlow<Float>,
    uiLanguageBn: Boolean = false,
    onToggleBot: () -> Unit,
    onTogglePause: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    lastMoveMs: Long = -1L
) {
    val clockState by clockFlow.collectAsState()
    val progress by delayProgressFlow.collectAsState()
    val clockMs = clockState.ownMs
    var expanded by rememberSaveable { mutableStateOf(false) }
    val accent = when {
        !enabled -> Color(0xFF94A3B8)
        paused -> Color(0xFFF59E0B)
        status == "ERROR" -> Color(0xFFEF4444)
        else -> Color(0xFF10D98B)
    }
    val phaseText = when (status) {
        "ANALYZING" -> if (uiLanguageBn) "বিশ্লেষণ" else "ANALYZING"
        "READY" -> if (uiLanguageBn) "প্রস্তুত" else "READY"
        "MOVING" -> if (uiLanguageBn) "চাল দিচ্ছে" else "MOVING"
        "WAITING" -> if (uiLanguageBn) "অপেক্ষা" else "WAITING"
        else -> status
    }
    val compactLabel = when {
        !enabled -> if (uiLanguageBn) "বট বন্ধ" else "BOT OFF"
        paused -> if (uiLanguageBn) "বিরতি" else "PAUSED"
        else -> if (uiLanguageBn) "বট চালু" else "BOT ON"
    }
    val expandedLabel = when {
        !enabled -> if (uiLanguageBn) "বট বন্ধ" else "BOT OFF"
        paused -> if (uiLanguageBn) "বট বিরতি" else "BOT PAUSED"
        else -> if (uiLanguageBn) "বট চালু · $phaseText" else "BOT ON · $phaseText"
    }

    if (!expanded) {
        // True wrap-content stadium pill: no forced full-width container.
        Surface(
            shape = CircleShape,
            color = Color(0xF5121D31),
            border = BorderStroke(1.dp, accent.copy(alpha = if (enabled) 0.52f else 0.26f)),
            shadowElevation = 10.dp,
            modifier = modifier.widthIn(max = 288.dp)
        ) {
            Row(
                modifier = Modifier.height(44.dp).padding(start = 6.dp, end = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier
                        .height(34.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = if (enabled) 0.16f else 0.09f))
                        .clickable { onToggleBot() }
                        .padding(horizontal = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PowerSettingsNew,
                        contentDescription = if (enabled) "Turn bot off" else "Turn bot on",
                        tint = if (enabled || paused) accent else Color(0xFFCBD5E1),
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = compactLabel,
                        color = Color(0xFFF1F5F9),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        softWrap = false
                    )
                    if (enabled && progress in 0.001f..0.999f) {
                        LinearProgressIndicator(
                            progress = { progress.coerceIn(0f, 1f) },
                            modifier = Modifier.width(20.dp).height(3.dp).clip(CircleShape),
                            color = Color(0xFF38BDF8),
                            trackColor = Color(0xFF24324B)
                        )
                    }
                }

                if (clockMs > 0L) {
                    Box(
                        modifier = Modifier
                            .height(24.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1A2842))
                            .padding(horizontal = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = formatPillClockMs(clockMs),
                            color = if (clockMs < 15000L) Color(0xFFF87171) else Color(0xFF67E8F9),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }

                BotCircleAction(
                    icon = Icons.Rounded.Settings,
                    description = "Bot settings",
                    tint = if (enabled) Color(0xFF67E8F9) else Color(0xFFCBD5E1),
                    onClick = onOpenSettings
                )
                BotCircleAction(
                    icon = Icons.Rounded.KeyboardArrowDown,
                    description = "Expand bot panel",
                    tint = Color(0xFFCBD5E1),
                    onClick = { expanded = true }
                )
            }
        }
    } else {
        val cardShape = RoundedCornerShape(20.dp)
        Surface(
            shape = cardShape,
            color = Color.Transparent,
            border = BorderStroke(1.dp, accent.copy(alpha = if (enabled) 0.48f else 0.24f)),
            shadowElevation = 12.dp,
            modifier = modifier.width(CommandDockCardWidth)
        ) {
            Column(
                modifier = Modifier
                    .background(Brush.verticalGradient(listOf(Color(0xFA121D32), Color(0xFC0B1425))))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(accent.copy(alpha = 0.14f))
                            .clickable { onToggleBot() }
                            .padding(horizontal = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PowerSettingsNew,
                            contentDescription = null,
                            tint = if (enabled) accent else Color(0xFFCBD5E1),
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = expandedLabel,
                            color = Color(0xFFF8FAFC),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (clockMs > 0L) {
                        Box(
                            modifier = Modifier.height(28.dp).clip(CircleShape).background(Color(0xFF1A2842)).padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = formatPillClockMs(clockMs),
                                color = if (clockMs < 15000L) Color(0xFFF87171) else Color(0xFF67E8F9),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                    if (enabled) {
                        BotCircleAction(
                            icon = if (paused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                            description = if (paused) "Resume bot" else "Pause bot",
                            tint = Color(0xFFFBBF24),
                            diameter = 38.dp,
                            onClick = onTogglePause
                        )
                    }
                    BotCircleAction(
                        icon = Icons.Rounded.Settings,
                        description = "Bot settings",
                        tint = Color(0xFF67E8F9),
                        diameter = 38.dp,
                        onClick = onOpenSettings
                    )
                    BotCircleAction(
                        icon = Icons.Rounded.KeyboardArrowUp,
                        description = "Collapse bot panel",
                        tint = Color(0xFFCBD5E1),
                        diameter = 38.dp,
                        onClick = { expanded = false }
                    )
                }

                if (enabled && progress > 0.001f) {
                    LinearProgressIndicator(
                        progress = { progress.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(3.dp).clip(CircleShape),
                        color = Color(0xFF38BDF8),
                        trackColor = Color(0xFF1E2C44)
                    )
                }

                Text(
                    text = detail,
                    color = Color(0xFFAFC0D8),
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = configLabel,
                        color = MvColors.TextSecondary,
                        fontSize = 10.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (lastMoveMs >= 0L) {
                        Text(
                            text = "${lastMoveMs}ms",
                            color = Color(0xFF67E8F9),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            modifier = Modifier.padding(start = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BotCircleAction(
    icon: ImageVector,
    description: String,
    tint: Color,
    diameter: Dp = 34.dp,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(diameter)
            .clip(CircleShape)
            .background(Color(0xFF1B2840))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(16.dp))
    }
}

private fun formatPillClockMs(ms: Long): String {
    if (ms <= 0L) return "--"
    if (ms < 10000L) return String.format(java.util.Locale.US, "%.1f", ms / 1000.0)
    val totalSec = (ms + 500L) / 1000L
    return "${totalSec / 60}:${(totalSec % 60).toString().padStart(2, '0')}"
}

@Composable
private fun CompactMetricCell(
    value: String,
    label: String,
    valueColor: Color,
    onClick: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .width(57.dp)
            .fillMaxHeight()
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(value, color = valueColor, fontSize = 12.5.sp, lineHeight = 15.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
        Text(label, color = MvColors.TextSecondary, fontSize = 9.5.sp, lineHeight = 11.sp, maxLines = 1)
    }
}

@Composable
private fun CommandActionPill(
    label: String,
    icon: ImageVector,
    active: Boolean,
    activeColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(13.dp)
    Row(
        modifier = modifier
            .height(46.dp)
            .clip(shape)
            .background(if (active) activeColor.copy(alpha = 0.17f) else Color(0xCC121C2F))
            .border(1.dp, if (active) activeColor.copy(alpha = 0.56f) else Color(0xFF1F2C44), shape)
            .clickable { onClick() }
            .padding(horizontal = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(25.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(activeColor.copy(alpha = if (active) 0.22f else 0.11f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) activeColor else Color(0xFFD4DEEA),
                modifier = Modifier.size(15.dp)
            )
        }
        Text(
            text = label,
            color = if (active) Color.White else Color(0xFFD6E0EE),
            fontSize = 10.5.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

/**
 * 3-Slot Multi-Model Hub Card for the Engine Tab (Maia Vision v19.0).
 * Supports 1-tap HuggingFace downloads (5M / 23M / 79M), manual import, active slot switching,
 * Auto-Switch by Time Control, and live ONNX diagnostics.
 */
@Composable
internal fun MultiModelHubCard(
    activeSlot: MaiaModelSlot?,
    slotStatuses: List<MaiaSlotStatus>,
    autoSwitchByTc: Boolean,
    downloadingSlot: MaiaModelSlot?,
    downloadProgressPct: Int,
    downloadProgressLabel: String,
    isSwitchingModel: Boolean,
    diagnostics: MaiaDiagnosticsSnapshot,
    isTestingMaia: Boolean,
    theme: StudioNeonTheme,
    onToggleAutoSwitch: () -> Unit,
    onActivateSlot: (MaiaModelSlot) -> Unit,
    onDownloadSlot: (MaiaModelSlot) -> Unit,
    onCancelDownload: () -> Unit,
    onImportSlot: (MaiaModelSlot) -> Unit,
    onDeleteSlot: (MaiaModelSlot) -> Unit,
    onRunSelfTest: () -> Unit
) {
    MvCard {
        val installedCount = slotStatuses.count { it.isInstalled }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            HubIconTile(Icons.Rounded.Memory, MvColors.PrimaryCyan)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Maia-3 Model Manager",
                    color = MvColors.TextPrimary,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val activeLabel = when {
                    isSwitchingModel -> "Loading ONNX..."
                    diagnostics.isLoaded -> "${diagnostics.threadCount}T · ${diagnostics.fileName}"
                    else -> "No ONNX active"
                }
                Text(
                    text = activeLabel,
                    color = when {
                        isSwitchingModel -> MvColors.WarningYellow
                        diagnostics.isLoaded -> MvColors.SuccessGreen
                        else -> MvColors.DangerRed
                    },
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            MvBadge("$installedCount/3 slots", MvColors.TextSecondary)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(MvDimens.ControlRadius))
                .background(MvColors.Background)
                .clickable { onToggleAutoSwitch() }
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Rounded.Schedule, contentDescription = null, tint = MvColors.TextSecondary, modifier = Modifier.size(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Auto-Switch by Time Control", color = MvColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("Bullet 5M · Blitz 23M · Rapid 79M", color = MvColors.TextSecondary, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            NeonSpringSwitch(checked = autoSwitchByTc, theme = theme, onToggle = onToggleAutoSwitch)
        }

        slotStatuses.forEach { st ->
            val slot = st.slot
            val isActive = activeSlot == slot && diagnostics.isLoaded
            val isDownloading = downloadingSlot == slot
            val borderCol = when {
                isActive -> MvColors.SuccessGreen
                isDownloading -> MvColors.WarningYellow
                else -> MvColors.SubtleBorder
            }
            val (tileIcon, tileTint) = when (slot) {
                MaiaModelSlot.FAST -> Icons.Rounded.Bolt to MvColors.WarningYellow
                MaiaModelSlot.BALANCED -> Icons.Rounded.Balance to MvColors.PrimaryCyan
                MaiaModelSlot.PRO -> Icons.Rounded.Psychology to MvColors.SecondaryPurple
            }
            val rowShape = RoundedCornerShape(MvDimens.ControlRadius)

            // Active state changes only color, so content never shifts sideways
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(rowShape)
                    .background(if (isActive) MvColors.SuccessGreen.copy(alpha = 0.08f) else MvColors.Background)
                    .border(1.dp, borderCol, rowShape)
                    .clickable(enabled = st.isInstalled && !isActive && !isSwitchingModel) { onActivateSlot(slot) }
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HubIconTile(tileIcon, tileTint)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(slot.title, color = MvColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${slot.recommendedTc} · ${st.sizeLabel}", color = MvColors.TextSecondary, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(st.fileName, color = MvColors.TextMuted, fontSize = 10.sp, fontFamily = FontFamily.Monospace, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Box(modifier = Modifier.width(56.dp), contentAlignment = Alignment.CenterEnd) {
                        when {
                            isDownloading -> HubIconButton(Icons.Rounded.Close, "Cancel", MvColors.DangerRed, onCancelDownload)
                            isActive -> MvBadge("ACTIVE", MvColors.SuccessGreen)
                            st.isInstalled -> HubTextButton("Use", MvColors.PrimaryCyan, !isSwitchingModel) { onActivateSlot(slot) }
                            else -> HubTextButton("Get", theme.primary, downloadingSlot == null) { onDownloadSlot(slot) }
                        }
                    }
                    if (!isDownloading) {
                        // Both slots are always reserved so columns line up across rows
                        HubIconButton(Icons.Rounded.FolderOpen, "Import", MvColors.TextSecondary) { onImportSlot(slot) }
                        if (st.isInstalled) {
                            HubIconButton(Icons.Rounded.DeleteOutline, "Delete", MvColors.DangerRed) { onDeleteSlot(slot) }
                        } else {
                            Spacer(Modifier.width(28.dp))
                        }
                    }
                }

                if (isDownloading) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        LinearProgressIndicator(
                            progress = { (downloadProgressPct / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(99.dp)),
                            color = Color(0xFFFBBF24),
                            trackColor = Color.White.copy(alpha = 0.10f)
                        )
                        Text(
                            text = downloadProgressLabel,
                            color = Color(0xFFFDE68A),
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }

        val canTest = diagnostics.isLoaded && !isTestingMaia
        val btnShape = RoundedCornerShape(MvDimens.ControlRadius)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(MvDimens.ControlHeight)
                .clip(btnShape)
                .background(MvColors.PrimaryCyan.copy(alpha = if (canTest) 0.12f else 0.04f))
                .border(1.dp, MvColors.PrimaryCyan.copy(alpha = if (canTest) 0.45f else 0.18f), btnShape)
                .clickable(enabled = canTest) { onRunSelfTest() }
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
        ) {
            val fg = if (canTest || isTestingMaia) MvColors.PrimaryCyan else MvColors.TextMuted
            Icon(Icons.Rounded.Speed, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
            Text(if (isTestingMaia) "Running Benchmark..." else "Run Live Self-Test", color = fg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            if (!isTestingMaia) {
                Text("(${diagnostics.tokenShape})", color = MvColors.TextSecondary, fontSize = 10.sp, maxLines = 1)
            }
        }
    }
}

@Composable
private fun HubIconTile(icon: ImageVector, tint: Color) {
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
private fun HubIconButton(icon: ImageVector, description: String, tint: Color, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(28.dp)) {
        Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun HubTextButton(label: String, accent: Color, enabled: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(MvDimens.ChipRadius)
    Box(
        modifier = Modifier
            .width(56.dp)
            .height(28.dp)
            .clip(shape)
            .background(accent.copy(alpha = 0.14f))
            .border(1.dp, accent.copy(alpha = 0.5f), shape)
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = if (enabled) MvColors.TextPrimary else MvColors.TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}


/**
 * Maia Vision v19.3 — Draggable Unified Bottom Telemetry Bar.
 * Sits cleanly in the dark space below the player's name & clock by default,
 * and can be dragged freely anywhere on screen with persistent position memory.
 */
@Composable
internal fun DraggableTelemetryBar(
    wdlProbs: WdlProbs,
    boardInsights: BoardInsights,
    hasHumanEngineSplit: Boolean,
    modifier: Modifier = Modifier
) {
    val barShape = RoundedCornerShape(14.dp)
    val borderBrush = if (hasHumanEngineSplit) {
        Brush.horizontalGradient(listOf(Color(0xFFF59E0B), Color(0xFFFBBF24)))
    } else {
        Brush.horizontalGradient(
            listOf(
                Color(0xFF00D4FF),
                Color(0xFF3B82F6),
                Color(0xFF8B5CF6),
                Color(0xFFD946EF)
            )
        )
    }

    Surface(
        shape = barShape,
        color = Color(0xEE090F22),
        border = BorderStroke(1.3.dp, borderBrush),
        shadowElevation = 10.dp,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Subtle drag grip handle
            Icon(
                imageVector = Icons.Rounded.DragIndicator,
                contentDescription = "Drag telemetry bar",
                tint = Color(0xFF64748B),
                modifier = Modifier.size(16.dp)
            )

            // Section 1: Live WDL % Bar
            Column(
                modifier = Modifier.width(148.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(if (hasHumanEngineSplit) Color(0xFFFBBF24) else Color(0xFF00D4FF))
                        )
                        Text(
                            text = "W ${wdlProbs.whitePct}%",
                            color = Color(0xFFF8FAFC),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Text(
                        text = if (hasHumanEngineSplit) "⚡D ${wdlProbs.drawPct}%" else "D ${wdlProbs.drawPct}%",
                        color = if (hasHumanEngineSplit) Color(0xFFFBBF24) else Color(0xFF94A3B8),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Text(
                        text = "B ${wdlProbs.blackPct}%",
                        color = Color(0xFF7DD3FC),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                val total = (wdlProbs.whitePct + wdlProbs.drawPct + wdlProbs.blackPct).coerceAtLeast(1).toFloat()
                val wWeight = (wdlProbs.whitePct / total).coerceAtLeast(0.02f)
                val dWeight = (wdlProbs.drawPct / total).coerceAtLeast(0.02f)
                val bWeight = (wdlProbs.blackPct / total).coerceAtLeast(0.02f)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(99.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .weight(wWeight)
                            .height(7.dp)
                            .background(Color(0xFFF1F5F9))
                    )
                    Box(
                        modifier = Modifier
                            .weight(dWeight)
                            .height(7.dp)
                            .background(Color(0xFF64748B))
                    )
                    Box(
                        modifier = Modifier
                            .weight(bWeight)
                            .height(7.dp)
                            .background(Color(0xFF1E3A5F))
                    )
                }
            }

            // Glass Divider
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(26.dp)
                    .background(Color.White.copy(alpha = 0.16f))
            )

            // White and Black stacked, sharing the same columns
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                TelemetrySideCompact(
                    kingGlyph = "♔",
                    advPawns = boardInsights.material.whiteAdvPawns,
                    capturedSymbols = boardInsights.material.whiteCaptured.take(5).joinToString("") { BoardInsightsAnalyzer.pieceGlyph(it, false) },
                    safety = boardInsights.whiteKingSafety
                )
                TelemetrySideCompact(
                    kingGlyph = "♚",
                    advPawns = -boardInsights.material.whiteAdvPawns,
                    capturedSymbols = boardInsights.material.blackCaptured.take(5).joinToString("") { BoardInsightsAnalyzer.pieceGlyph(it, true) },
                    safety = boardInsights.blackKingSafety
                )
            }
        }
    }
}

@Composable
private fun TelemetrySideCompact(
    kingGlyph: String,
    advPawns: Int,
    capturedSymbols: String,
    safety: KingSafetyLevel
) {
    val matText = when {
        advPawns > 0 -> "+$advPawns"
        capturedSymbols.isNotEmpty() -> capturedSymbols.take(5)
        else -> "Even"
    }
    val safetyColor = when (safety) {
        KingSafetyLevel.SAFE -> Color(0xFF10B981)
        KingSafetyLevel.EXPOSED -> Color(0xFFF59E0B)
        KingSafetyLevel.DANGER -> Color(0xFFEF4444)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "$kingGlyph $matText",
            color = if (advPawns > 0) Color(0xFF6EE7B7) else Color(0xFFE2E8F0),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(64.dp)
        )
        Row(
            modifier = Modifier
                .width(68.dp)
                .height(20.dp)
                .clip(RoundedCornerShape(MvDimens.ChipRadius))
                .background(safetyColor.copy(alpha = 0.16f)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
        ) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(safetyColor))
            Text(safety.label, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}


internal data class ProMoveRowUi(
    val ratingBadge: String,
    val sanMove: String,
    val evalLabel: String,
    val probFraction: Float,
    val accentColor: Color,
    val isBlunder: Boolean = false,
    val blunderReason: String? = null,
    val isConsensus: Boolean = false,
    val isTopChoice: Boolean = false,
    val isRecommendedSafe: Boolean = false
)

/**
 * Spacious Maia candidate card aligned with CommandDockCardWidth.
 */
@Composable
internal fun VerticalProMoveCard(
    rows: List<ProMoveRowUi>,
    modifier: Modifier = Modifier
) {
    if (rows.isEmpty()) return
    val cardShape = RoundedCornerShape(20.dp)
    val visibleRows = rows.take(4)
    Surface(
        shape = cardShape,
        color = Color.Transparent,
        border = BorderStroke(
            1.dp,
            Brush.horizontalGradient(
                listOf(
                    Color(0xFF38BDF8).copy(alpha = 0.42f),
                    Color(0xFFA855F7).copy(alpha = 0.34f)
                )
            )
        ),
        shadowElevation = 12.dp,
        modifier = modifier.width(CommandDockCardWidth)
    ) {
        Column(
            modifier = Modifier
                .background(Brush.verticalGradient(listOf(Color(0xF2111B2F), Color(0xF70B1324))))
                .padding(horizontal = 11.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().height(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color(0xFF67E8F9), modifier = Modifier.size(11.dp))
                    Text(
                        text = "Maia Candidates",
                        color = Color(0xFFCBD5E1),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
                Text(
                    text = "Top ${visibleRows.size}",
                    color = MvColors.TextMuted,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
            }

            visibleRows.forEach { row ->
                val rowAccent = if (row.isBlunder) Color(0xFFEF4444) else row.accentColor
                val rowShape = RoundedCornerShape(11.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                        .clip(rowShape)
                        .background(
                            when {
                                row.isBlunder -> Color(0x30EF4444)
                                row.isRecommendedSafe -> Color(0x2610B981)
                                row.isTopChoice -> Color(0x2214B8A6)
                                else -> Color(0xA6142035)
                            }
                        )
                        .border(
                            width = 1.dp,
                            color = when {
                                row.isBlunder -> rowAccent.copy(alpha = 0.48f)
                                row.isRecommendedSafe -> Color(0xFF10B981).copy(alpha = 0.46f)
                                else -> Color(0x1F94A3B8)
                            },
                            shape = rowShape
                        )
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    // Slim left accent bar instead of a heavy outlined box.
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(23.dp)
                            .clip(CircleShape)
                            .background(rowAccent)
                    )

                    Box(
                        modifier = Modifier
                            .width(41.dp)
                            .height(23.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(rowAccent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = row.ratingBadge.replace("⚡", "").trim(),
                            color = if (row.isBlunder) Color(0xFFFCA5A5) else rowAccent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }

                    Text(
                        text = row.sanMove,
                        color = if (row.isBlunder) Color(0xFFFCA5A5) else Color(0xFFF8FAFC),
                        fontSize = 14.sp,
                        lineHeight = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textDecoration = if (row.isBlunder) TextDecoration.LineThrough else TextDecoration.None,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.width(54.dp)
                    )

                    if (row.isBlunder) {
                        Text(
                            text = row.blunderReason ?: "Tactical risk",
                            color = Color(0xFFFDA4AF),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(5.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.08f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(row.probFraction.coerceIn(0.06f, 1.0f))
                                    .height(5.dp)
                                    .clip(CircleShape)
                                    .background(Brush.horizontalGradient(listOf(rowAccent.copy(alpha = 0.65f), rowAccent)))
                            )
                        }
                    }

                    // Fixed-width trailing slot keeps Eval columns aligned on every row.
                    Box(modifier = Modifier.width(95.dp), contentAlignment = Alignment.CenterEnd) {
                        if (row.isBlunder) {
                            Row(
                                modifier = Modifier
                                    .height(22.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFEF4444).copy(alpha = 0.16f))
                                    .padding(horizontal = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = null, tint = Color(0xFFFCA5A5), modifier = Modifier.size(11.dp))
                                Text("Avoid", color = Color(0xFFFCA5A5), fontSize = 9.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = row.evalLabel,
                                    color = if (row.isRecommendedSafe) Color(0xFF6EE7B7) else Color(0xFFE2E8F0),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                when {
                                    row.isRecommendedSafe -> {
                                        Row(
                                            modifier = Modifier
                                                .height(21.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFF10B981).copy(alpha = 0.16f))
                                                .padding(horizontal = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color(0xFF34D399), modifier = Modifier.size(10.dp))
                                            Text("Safe", color = Color(0xFF34D399), fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                        }
                                    }
                                    row.isTopChoice || row.isConsensus -> {
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(rowAccent.copy(alpha = 0.14f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = if (row.isTopChoice) Icons.Rounded.Star else Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                tint = rowAccent,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}


/**
 * Maia Vision v20.3 — Double-Width Jetpack Compose Glass Evaluation Bar.
 * Smoothly animated white/dark-obsidian gradient fill, crisp 0.0 center tick,
 * large bold Eval score (+3.2 / M3), and compact Win% sub-label.
 */
@Composable
internal fun ComposeGlassEvalBar(
    whiteWinPct: Int,
    evalScore: String,
    isFlipped: Boolean,
    modifier: Modifier = Modifier
) {
    val targetWhiteFrac = (whiteWinPct.coerceIn(4, 96) / 100f)
    val animWhiteFrac by animateFloatAsState(
        targetValue = targetWhiteFrac,
        animationSpec = tween(durationMillis = 320),
        label = "evalBarFill"
    )
    val whiteWinning = whiteWinPct >= 50
    val displayWinPct = if (whiteWinning) whiteWinPct else (100 - whiteWinPct)
    val barShape = RoundedCornerShape(10.dp)

    // White occupies bottom when not flipped (normal White-bottom), top when flipped
    val topIsWhite = isFlipped
    val topFrac = if (topIsWhite) animWhiteFrac else (1f - animWhiteFrac)
    val scoreAtTop = (whiteWinning && topIsWhite) || (!whiteWinning && !topIsWhite)
    val scoreColor = if (whiteWinning) Color(0xFF0F172A) else Color(0xFFF8FAFC)
    val pctColor = if (whiteWinning) Color(0xFF334155) else Color(0xFFCBD5E1)

    Surface(
        shape = barShape,
        color = Color(0xFF0F172A),
        border = BorderStroke(
            1.2.dp,
            Brush.verticalGradient(
                listOf(
                    Color(0xFF38BDF8).copy(alpha = 0.55f),
                    Color(0xFF94A3B8).copy(alpha = 0.35f),
                    Color(0xFF8B5CF6).copy(alpha = 0.55f)
                )
            )
        ),
        shadowElevation = 8.dp,
        modifier = modifier.width(34.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                val topWeight = topFrac.coerceIn(0.03f, 0.97f)
                val botWeight = (1f - topWeight).coerceAtLeast(0.03f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(topWeight)
                        .background(
                            if (topIsWhite) {
                                Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFE2E8F0)))
                            } else {
                                Brush.verticalGradient(listOf(Color(0xFF090F1E), Color(0xFF1E293B)))
                            }
                        )
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(botWeight)
                        .background(
                            if (topIsWhite) {
                                Brush.verticalGradient(listOf(Color(0xFF1E293B), Color(0xFF090F1E)))
                            } else {
                                Brush.verticalGradient(listOf(Color(0xFFE2E8F0), Color(0xFFFFFFFF)))
                            }
                        )
                )
            }

            // Crisp 0.0 center balance tick line
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .height(1.5.dp)
                    .background(Color(0xFF00D4FF).copy(alpha = 0.65f))
            )

            // Large, bold Eval score + compact Win% anchored at the winning side's end
            Column(
                modifier = Modifier
                    .align(if (scoreAtTop) Alignment.TopCenter else Alignment.BottomCenter)
                    .padding(vertical = 6.dp, horizontal = 1.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = evalScore,
                    color = scoreColor,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    text = "${displayWinPct}%",
                    color = pctColor,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}
