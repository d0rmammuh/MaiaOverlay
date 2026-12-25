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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maiavision.assets.MaiaModelSlot
import com.maiavision.assets.MaiaSlotStatus
import com.maiavision.chess.BoardInsights
import com.maiavision.chess.BoardInsightsAnalyzer
import com.maiavision.chess.KingSafetyLevel
import com.maiavision.chess.WdlProbs
import com.maiavision.engine.MaiaDiagnosticsSnapshot

// Shared dock card width so BotQuickBar and MaiaCommandPillV2 always align 1:1.
internal val CommandDockCardWidth = 366.dp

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
    pureStockfishMode: Boolean,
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
    onTogglePureStockfish: () -> Unit,
    onToggleArrows: () -> Unit,
    onToggleFlip: () -> Unit,
    onForceSync: () -> Unit,
    onOpenReview: () -> Unit,
    onTogglePanel: () -> Unit
) {
    var isCollapsed by remember { mutableStateOf(false) }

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
        pureStockfishMode -> Color(0xFF38BDF8)
        onnxLoaded -> Color(0xFF10F58A)
        else -> Color(0xFFEF4444)
    }

    val engineTitle = if (pureStockfishMode) "Stockfish" else "Maia $maiaElo1"
    val engineSub = when {
        isSwitchingModel -> "⚡ Switching..."
        pureStockfishMode -> "⚡ SF Active"
        onnxLoaded -> "⚡ Engine Active"
        else -> "⚠ No ONNX"
    }
    val engineSubColor = when {
        isSwitchingModel -> Color(0xFFFBBF24)
        pureStockfishMode -> Color(0xFF38BDF8)
        onnxLoaded -> Color(0xFF10F58A)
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
        else -> "No ONNX loaded"
    }
    val activeOnnxSizeTag = if (onnxLoaded && maiaDiagnostics.fileSizeBytes > 0L) {
        String.format("(%.0fMB)", maiaDiagnostics.fileSizeBytes / (1024.0 * 1024.0))
    } else ""

    AnimatedContent(
        targetState = isCollapsed,
        transitionSpec = { fadeIn(tween(180)).togetherWith(fadeOut(tween(140))) },
        label = "commandPillCollapse"
    ) { collapsed ->
        if (collapsed) {
            // Sleek Mini Orb mode
            Surface(
                shape = RoundedCornerShape(99.dp),
                color = Color(0xEE091224),
                border = BorderStroke(
                    1.3.dp,
                    Brush.horizontalGradient(listOf(Color(0xFF00D4FF), Color(0xFFA855F7)))
                ),
                shadowElevation = 14.dp,
                modifier = Modifier.clickable {
                    onWakeDock()
                    isCollapsed = false
                }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(liveDotColor)
                    )
                    Text(
                        text = if (pureStockfishMode) "SF" else (activeSlot?.shortTag ?: "Maia"),
                        color = Color.White,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = evalScore,
                        color = Color(0xFF38BDF8),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        } else {
            // v22.0 Minimal Professional Floating Engine Dashboard (Deep Navy #0B1020 + Subtle Cyan/Purple Border)
            val cardShape = RoundedCornerShape(16.dp)
            Surface(
                shape = cardShape,
                color = Color.Transparent,
                border = BorderStroke(
                    1.dp,
                    Brush.horizontalGradient(
                        listOf(
                            Color(0xFF24C5DE).copy(alpha = 0.48f),
                            Color(0xFFA855F7).copy(alpha = 0.45f)
                        )
                    )
                ),
                shadowElevation = 16.dp
            ) {
                Column(
                    modifier = Modifier
                        .width(CommandDockCardWidth)
                        .background(Color(0xF60B1020))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    // TIER 1: Compact Status Header ([● LIVE] ... [ENGINE ACTIVE]) + Engine Identity & Metrics
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .background(Color(0xFF131B2B))
                                .border(0.8.dp, Color(0xFF23304A), RoundedCornerShape(99.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(liveDotColor)
                            )
                            Text(
                                text = gameModeLabel.uppercase(),
                                color = Color(0xFFF8FAFC),
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp,
                                maxLines = 1
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .background(engineSubColor.copy(alpha = 0.14f))
                                .border(0.8.dp, engineSubColor.copy(alpha = 0.38f), RoundedCornerShape(99.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = engineSub.replace("⚡ ", "").uppercase(),
                                color = engineSubColor,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.4.sp,
                                maxLines = 1
                            )
                        }
                    }

                    // Engine Identity (Left) + Equal Compact Metrics: Model | Eval (Right)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1.25f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onWakeDock()
                                    onTogglePureStockfish()
                                }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_maia_vision_logo),
                                contentDescription = "Maia Vision",
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(9.dp))
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    text = engineTitle,
                                    color = Color(0xFFF8FAFC),
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (pureStockfishMode) "Stockfish Engine" else "Primary Engine",
                                    color = Color(0xFF94A3B8),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }

                        // Compact Metric 1: Model Slot (1-tap cycles slots)
                        Column(
                            modifier = Modifier
                                .weight(0.75f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF131B2B))
                                .border(0.8.dp, Color(0xFF23304A), RoundedCornerShape(10.dp))
                                .clickable {
                                    onWakeDock()
                                    onCycleSlot()
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = slotValueText,
                                color = Color(0xFFF8FAFC),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Text(
                                text = slotSubText,
                                color = Color(0xFF94A3B8),
                                fontSize = 9.5.sp,
                                maxLines = 1
                            )
                        }

                        // Compact Metric 2: Live Eval
                        Column(
                            modifier = Modifier
                                .weight(0.75f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF131B2B))
                                .border(0.8.dp, Color(0xFF23304A), RoundedCornerShape(10.dp))
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = evalScore,
                                color = Color(0xFF24C5DE),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Text(
                                text = "Eval",
                                color = Color(0xFF94A3B8),
                                fontSize = 9.5.sp,
                                maxLines = 1
                            )
                        }
                    }

                    // TIER 2: Single-Line Compact Active Model Row (taps open Studio Panel)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF131B2B))
                            .border(0.8.dp, Color(0xFF23304A), RoundedCornerShape(10.dp))
                            .clickable {
                                onWakeDock()
                                onTogglePanel()
                            }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (onnxLoaded) Color(0xFF10B981) else Color(0xFFEF4444))
                        )
                        Text(
                            text = "MODEL",
                            color = Color(0xFF64748B),
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.4.sp
                        )
                        Text(
                            text = activeOnnxFileName,
                            color = Color(0xFFF1F5F9),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (activeOnnxSizeTag.isNotEmpty()) {
                            Text(
                                text = activeOnnxSizeTag,
                                color = Color(0xFF94A3B8),
                                fontSize = 10.sp,
                                maxLines = 1
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Open Studio",
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    // TIER 3: 6 Equal Compact Icon + Label Action Buttons (56dp height, 19dp icon, 10.5sp label)
                    Text(
                        text = "ENGINE ACTIONS",
                        color = Color(0xFF64748B),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        CommandActionPill(
                            label = "Arrows",
                            icon = if (arrowsEnabled) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                            active = arrowsEnabled,
                            activeColor = Color(0xFF24C5DE),
                            modifier = Modifier.weight(1f),
                            onClick = { onWakeDock(); onToggleArrows() }
                        )
                        CommandActionPill(
                            label = "Flip",
                            icon = Icons.Rounded.SwapVert,
                            active = manualFlipOverride != null,
                            activeColor = Color(0xFF24C5DE),
                            modifier = Modifier.weight(1f),
                            onClick = { onWakeDock(); onToggleFlip() }
                        )
                        CommandActionPill(
                            label = "Refresh",
                            icon = Icons.Rounded.Refresh,
                            active = false,
                            activeColor = Color(0xFF24C5DE),
                            modifier = Modifier.weight(1f),
                            onClick = { onWakeDock(); onForceSync() }
                        )
                        CommandActionPill(
                            label = "Review",
                            icon = Icons.Rounded.BarChart,
                            active = isReviewOpen,
                            activeColor = Color(0xFFF59E0B),
                            modifier = Modifier.weight(1f),
                            onClick = { onWakeDock(); onOpenReview() }
                        )
                        CommandActionPill(
                            label = "Controls",
                            icon = Icons.Rounded.Tune,
                            active = isPanelOpen,
                            activeColor = Color(0xFFA855F7),
                            modifier = Modifier.weight(1f),
                            onClick = { onWakeDock(); onTogglePanel() }
                        )
                        CommandActionPill(
                            label = "Hide",
                            icon = Icons.Rounded.KeyboardArrowDown,
                            active = false,
                            activeColor = Color(0xFF94A3B8),
                            modifier = Modifier.weight(1f),
                            onClick = { onWakeDock(); isCollapsed = true }
                        )
                    }
                }
            }
        }
    }
}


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
    // v22.3 Compact collapsible Bot pill: tiny one-row tab by default (like the
    // adjacent move cards) so ON/OFF is one tap. Tap the chevron to expand details.
    val clockState by clockFlow.collectAsState()
    val progress by delayProgressFlow.collectAsState()
    val clockMs = clockState.ownMs
    var expanded by rememberSaveable { mutableStateOf(false) }
    val accent = when {
        !enabled -> Color(0xFF64748B)
        paused -> Color(0xFFF59E0B)
        status == "ERROR" -> Color(0xFFEF4444)
        else -> Color(0xFF10B981)
    }
    val shape = if (expanded) RoundedCornerShape(15.dp) else RoundedCornerShape(50)
    Column(
        modifier = modifier
            .width(CommandDockCardWidth)
            .clip(shape)
            .background(Color(0xF2141D2E))
            .border(1.dp, accent.copy(alpha = if (enabled) 0.65f else 0.35f), shape)
            .padding(horizontal = if (expanded) 10.dp else 8.dp, vertical = if (expanded) 6.dp else 4.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onToggleBot() }
                    .padding(vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
                Text(
                    text = when {
                        !enabled -> if (uiLanguageBn) "বট বন্ধ" else "BOT OFF"
                        paused -> if (uiLanguageBn) "বট বিরতি" else "BOT PAUSED"
                        else -> {
                            val phaseLabel = when (status) {
                                "ANALYZING" -> if (uiLanguageBn) "বিশ্লেষণ" else "ANALYZING"
                                "READY" -> if (uiLanguageBn) "প্রস্তুত" else "READY"
                                "MOVING" -> if (uiLanguageBn) "চাল পাঠাচ্ছে" else "MOVING"
                                else -> status
                            }
                            if (uiLanguageBn) "বট চালু • $phaseLabel" else "BOT ON  \u2022  $phaseLabel"
                        }
                    },
                    color = if (enabled) Color(0xFFF8FAFC) else Color(0xFFCBD5E1),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!expanded && enabled && progress in 0.001f..0.999f) {
                    LinearProgressIndicator(
                        progress = { progress.coerceIn(0f, 1f) },
                        modifier = Modifier.width(28.dp).height(3.dp).clip(RoundedCornerShape(2.dp)),
                        color = Color(0xFF24C5DE),
                        trackColor = Color(0xFF1E293B)
                    )
                }
            }

            if (clockMs > 0L) {
                Text(
                    text = formatPillClockMs(clockMs),
                    color = if (clockMs < 15000L) Color(0xFFF87171) else Color(0xFF24C5DE),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }

            Spacer(modifier = Modifier.width(4.dp))

            if (enabled) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(Color(0xFFF59E0B).copy(alpha = 0.14f))
                        .clickable { onTogglePause() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (paused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                        contentDescription = if (paused) "Resume bot" else "Pause bot",
                        tint = Color(0xFFFBBF24),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Color(0xFF1A2438))
                    .clickable { onOpenSettings() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "Bot settings",
                    tint = Color(0xFF24C5DE),
                    modifier = Modifier.size(18.dp)
                )
            }

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Color(0xFF1A2438))
                    .clickable { expanded = !expanded },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                    contentDescription = if (expanded) "Collapse bot panel" else "Expand bot panel",
                    tint = Color(0xFF94A3B8),
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        if (expanded) {
            Text(
                text = detail,
                color = Color(0xFF94A3B8),
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (lastMoveMs >= 0L) {
                Text(
                    text = "Last response: ${lastMoveMs} ms",
                    color = Color(0xFF24C5DE),
                    fontSize = 10.5.sp,
                    maxLines = 1
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = configLabel,
                    color = Color(0xFF94A3B8),
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = if (uiLanguageBn) { if (enabled) "বন্ধ করতে বট চাপুন" else "চালু করতে বট চাপুন" } else if (enabled) "Tap BOT ON to stop" else "Tap BOT OFF to start",
                    color = if (enabled) accent else Color(0xFF64748B),
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
            if (enabled && progress in 0.001f..0.999f) {
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)),
                    color = Color(0xFF24C5DE),
                    trackColor = Color(0xFF1E293B)
                )
            }
        }
    }
}

private fun formatPillClockMs(ms: Long): String {
    if (ms <= 0L) return "--"
    if (ms < 10000L) return String.format(java.util.Locale.US, "%.1f", ms / 1000.0)
    val totalSec = (ms + 500L) / 1000L
    return "${totalSec / 60}:${(totalSec % 60).toString().padStart(2, '0')}"
}

@Composable
private fun PillVerticalDivider(heightDp: Int) {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(heightDp.dp)
            .background(Color.White.copy(alpha = 0.14f))
    )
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
    val shape = RoundedCornerShape(12.dp)
    val fg = if (active) activeColor else Color(0xFFCBD5E1)
    Column(
        modifier = modifier
            .height(56.dp)
            .clip(shape)
            .background(
                if (active) activeColor.copy(alpha = 0.16f) else Color(0xFF131B2B)
            )
            .border(
                width = 1.dp,
                color = if (active) activeColor.copy(alpha = 0.65f) else Color(0xFF23304A),
                shape = shape
            )
            .clickable { onClick() }
            .padding(horizontal = 1.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = fg,
            modifier = Modifier.size(19.dp)
        )
        Text(
            text = label,
            color = if (active) Color(0xFFF8FAFC) else Color(0xFF94A3B8),
            fontSize = if (label.length >= 8) 9.2.sp else 10.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false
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
    NeonGlassCard(theme = theme, accentBorder = Color(0xFF1E3A5F)) {
        // 1) Header: Glowing CPU Squircle | Maia-3 Model Manager + Active: file + [4T] | [3/3 slots]
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF0E1D36))
                    .border(1.dp, Color(0xFF22D3EE).copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Memory,
                    contentDescription = null,
                    tint = Color(0xFF22D3EE),
                    modifier = Modifier.size(19.dp)
                )
            }

            PillVerticalDivider(heightDp = 26)

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Maia-3 Model Manager",
                    color = Color.White,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    val dotColor = when {
                        isSwitchingModel -> Color(0xFFFBBF24)
                        diagnostics.isLoaded -> Color(0xFF10F58A)
                        else -> Color(0xFFF87171)
                    }
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                    val activeLabel = when {
                        isSwitchingModel -> "Loading ONNX..."
                        diagnostics.isLoaded -> "Active: ${diagnostics.fileName}"
                        else -> "No ONNX active"
                    }
                    Text(
                        text = activeLabel,
                        color = Color(0xFF94A3B8),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (diagnostics.isLoaded && !isSwitchingModel) {
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = Color(0x2210B981),
                            border = BorderStroke(0.8.dp, Color(0xFF10B981).copy(alpha = 0.7f))
                        ) {
                            Text(
                                text = "${diagnostics.threadCount}T",
                                color = Color(0xFF34D399),
                                fontSize = 8.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
            }

            val installedCount = slotStatuses.count { it.isInstalled }
            Surface(
                shape = RoundedCornerShape(99.dp),
                color = Color(0xFF111C33),
                border = BorderStroke(0.9.dp, Color(0xFF334155))
            ) {
                Text(
                    text = "$installedCount/3 slots",
                    color = Color(0xFFE2E8F0),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }

        // 2) Auto-Switch by Time Control Row (Clock | Title & Sub | Divider | Emerald Switch)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF0E172A))
                .border(0.9.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(12.dp))
                .clickable { onToggleAutoSwitch() }
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Schedule,
                contentDescription = null,
                tint = Color(0xFF94A3B8),
                modifier = Modifier.size(17.dp)
            )
            PillVerticalDivider(heightDp = 24)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Auto-Switch by Time Control",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Bullet • 5M / Blitz • 23M / Rapid • 79M",
                    color = Color(0xFF94A3B8),
                    fontSize = 8.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            PillVerticalDivider(heightDp = 24)
            NeonSpringSwitch(
                checked = autoSwitchByTc,
                theme = theme,
                onToggle = onToggleAutoSwitch
            )
        }

        // 3) 3 Interactive Slot Cards (Zero-squeeze stacked layout matching reference mockup)
        slotStatuses.forEach { st ->
            val slot = st.slot
            val isActive = activeSlot == slot && diagnostics.isLoaded
            val isDownloading = downloadingSlot == slot
            val borderCol = when {
                isActive -> Color(0xFF14B8A6)
                isDownloading -> Color(0xFFFBBF24)
                st.isInstalled -> Color.White.copy(alpha = 0.14f)
                else -> Color.White.copy(alpha = 0.08f)
            }
            val (tileIcon, tileTint, tileBg) = when (slot) {
                MaiaModelSlot.FAST -> Triple(Icons.Rounded.Bolt, Color(0xFFFBBF24), Color(0x26F59E0B))
                MaiaModelSlot.BALANCED -> Triple(Icons.Rounded.Balance, Color(0xFF22D3EE), Color(0x2406B6D4))
                MaiaModelSlot.PRO -> Triple(Icons.Rounded.Psychology, Color(0xFFF472B6), Color(0x24EC4899))
            }

            Surface(
                shape = RoundedCornerShape(13.dp),
                color = if (isActive) Color(0xFF0A2429) else Color(0xFF0E172A),
                border = BorderStroke(if (isActive) 1.3.dp else 0.9.dp, borderCol),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(13.dp))
                    .clickable(enabled = st.isInstalled && !isActive && !isSwitchingModel) {
                        onActivateSlot(slot)
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                ) {
                    // Glowing cyan-to-emerald left accent bar on Active slot
                    if (isActive) {
                        Box(
                            modifier = Modifier
                                .width(3.5.dp)
                                .fillMaxHeight()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0xFF2DD4BF), Color(0xFF10B981))
                                    )
                                )
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 9.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Left Icon Squircle Tile
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(tileBg)
                                    .border(0.8.dp, tileTint.copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = tileIcon,
                                    contentDescription = null,
                                    tint = tileTint,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            // Center Stacked Metadata (Title+ACTIVE / Size Pill / Monospace Filename)
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = slot.title,
                                        color = Color.White,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (isActive) {
                                        Surface(
                                            shape = RoundedCornerShape(99.dp),
                                            color = Color(0x2B10B981),
                                            border = BorderStroke(0.8.dp, Color(0xFF14B8A6))
                                        ) {
                                            Text(
                                                text = "ACTIVE",
                                                color = Color(0xFF34D399),
                                                fontSize = 7.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }

                                // Dedicated Size Pill Row (never wraps vertically!)
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color.White.copy(alpha = 0.07f),
                                    border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.10f))
                                ) {
                                    Text(
                                        text = "${slot.recommendedTc} • ${st.sizeLabel}",
                                        color = Color(0xFFCBD5E1),
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp)
                                    )
                                }

                                Text(
                                    text = st.fileName,
                                    color = Color(0xFF7E8CA6),
                                    fontSize = 8.5.sp,
                                    fontFamily = FontFamily.Monospace,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            // Right Action Cluster: [▶ Use / ↓ Get] | [📁] [🗑]
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                when {
                                    isDownloading -> {
                                        IconButton(onClick = onCancelDownload, modifier = Modifier.size(26.dp)) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Cancel", tint = Color(0xFFF87171), modifier = Modifier.size(15.dp))
                                        }
                                    }
                                    isActive -> {
                                        // ACTIVE badge is already displayed cleanly beside title
                                    }
                                    st.isInstalled -> {
                                        Surface(
                                            shape = RoundedCornerShape(99.dp),
                                            color = Color(0xFF131D36),
                                            border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.22f)),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(99.dp))
                                                .clickable(enabled = !isSwitchingModel) { onActivateSlot(slot) }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                                                Text(
                                                    text = "Use",
                                                    color = Color.White,
                                                    fontSize = 9.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }
                                    else -> {
                                        Surface(
                                            shape = RoundedCornerShape(99.dp),
                                            color = theme.primary.copy(alpha = 0.22f),
                                            border = BorderStroke(0.9.dp, theme.primary.copy(alpha = 0.65f)),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(99.dp))
                                                .clickable(enabled = downloadingSlot == null) { onDownloadSlot(slot) }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Icon(Icons.Rounded.Download, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                                                Text(
                                                    text = "Get",
                                                    color = Color.White,
                                                    fontSize = 9.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }
                                }

                                if (!isDownloading) {
                                    PillVerticalDivider(heightDp = 20)
                                    IconButton(
                                        onClick = { onImportSlot(slot) },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(Icons.Rounded.FolderOpen, contentDescription = "Import", tint = Color(0xFF94A3B8), modifier = Modifier.size(15.dp))
                                    }
                                    if (st.isInstalled) {
                                        IconButton(
                                            onClick = { onDeleteSlot(slot) },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = Color(0xFFF87171), modifier = Modifier.size(15.dp))
                                        }
                                    }
                                }
                            }
                        }

                        if (isDownloading) {
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                LinearProgressIndicator(
                                    progress = { (downloadProgressPct / 100f).coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(99.dp)),
                                    color = Color(0xFFFBBF24),
                                    trackColor = Color.White.copy(alpha = 0.10f)
                                )
                                Text(
                                    text = downloadProgressLabel,
                                    color = Color(0xFFFDE68A),
                                    fontSize = 9.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4) Sleek Dark Cyan-to-Purple Neon Glass Self-Test Button (reference mockup style)
        val btnShape = RoundedCornerShape(99.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(btnShape)
                .background(
                    if (diagnostics.isLoaded) {
                        Brush.horizontalGradient(
                            listOf(Color(0xFF0A2A42), Color(0xFF1A1E44), Color(0xFF2B1648))
                        )
                    } else {
                        Brush.horizontalGradient(
                            listOf(Color(0xFF1E293B), Color(0xFF1E293B))
                        )
                    }
                )
                .border(
                    width = 1.25.dp,
                    brush = Brush.horizontalGradient(
                        listOf(Color(0xFF22D3EE), Color(0xFF6366F1), Color(0xFFA855F7))
                    ),
                    shape = btnShape
                )
                .clickable(enabled = diagnostics.isLoaded && !isTestingMaia) { onRunSelfTest() }
                .padding(horizontal = 12.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Rounded.Speed, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(7.dp))
                Text(
                    text = if (isTestingMaia) "Running Benchmark..." else "Run Live Self-Test",
                    color = Color.White,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    softWrap = false
                )
                if (!isTestingMaia) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "(${diagnostics.tokenShape})",
                        color = Color(0xFF94A3B8),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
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
            horizontalArrangement = Arrangement.spacedBy(10.dp)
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
                modifier = Modifier.width(176.dp),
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
                        text = if (hasHumanEngineSplit) "⚡Split • D ${wdlProbs.drawPct}%" else "D ${wdlProbs.drawPct}%",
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

            // Section 2: White Material & King Safety
            TelemetrySideCompact(
                kingGlyph = "♔",
                advPawns = boardInsights.material.whiteAdvPawns,
                capturedSymbols = boardInsights.material.whiteCaptured.take(5).joinToString("") { BoardInsightsAnalyzer.pieceGlyph(it, false) },
                safety = boardInsights.whiteKingSafety
            )

            // Glass Divider
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(26.dp)
                    .background(Color.White.copy(alpha = 0.16f))
            )

            // Section 3: Black Material & King Safety
            TelemetrySideCompact(
                kingGlyph = "♚",
                advPawns = -boardInsights.material.whiteAdvPawns,
                capturedSymbols = boardInsights.material.blackCaptured.take(5).joinToString("") { BoardInsightsAnalyzer.pieceGlyph(it, true) },
                safety = boardInsights.blackKingSafety
            )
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
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Text(
            text = "$kingGlyph $matText",
            color = if (advPawns > 0) Color(0xFF6EE7B7) else Color(0xFFE2E8F0),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
        Surface(
            shape = RoundedCornerShape(99.dp),
            color = safetyColor.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, safetyColor.copy(alpha = 0.65f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(safetyColor)
                )
                Text(
                    text = safety.label,
                    color = Color.White,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}


internal data class ProMoveRowUi(
    val ratingBadge: String,
    val sanMove: String,
    val evalLabel: String,
    val probFraction: Float,
    val accentColor: Color,
    val isStockfish: Boolean = false,
    val isBlunder: Boolean = false,
    val blunderReason: String? = null,
    val isConsensus: Boolean = false,
    val matchesSf: Boolean = false,
    val isRecommendedSafe: Boolean = false
)

/**
 * Maia Vision v20.0 — Compact Vertical Pro Move Card.
 * Replaces the wide cluttered horizontal pill strip with crisp rating-badged rows:
 *   [2300]  Qxf4   ████░░  51% ✓
 *   [2550]  Be6    ███░░░  38%
 *   [Alt]   Qc5    ⛔ Don't Play (-3.2)
 *   [⚡SF]  Qxf4           +0.4
 */
@Composable
internal fun VerticalProMoveCard(
    rows: List<ProMoveRowUi>,
    modifier: Modifier = Modifier
) {
    if (rows.isEmpty()) return
    val cardShape = RoundedCornerShape(14.dp)
    Surface(
        shape = cardShape,
        color = Color(0xEC090F22),
        border = BorderStroke(
            1.1.dp,
            Brush.horizontalGradient(
                listOf(
                    Color(0xFF00D4FF).copy(alpha = 0.72f),
                    Color(0xFF8B5CF6).copy(alpha = 0.72f)
                )
            )
        ),
        shadowElevation = 10.dp,
        modifier = modifier.width(268.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            rows.forEach { row ->
                val rowAccent = if (row.isBlunder) Color(0xFFEF4444) else row.accentColor
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            when {
                                row.isBlunder -> Color(0x33EF4444)
                                row.isRecommendedSafe -> Color(0x2A10B981)
                                row.isStockfish -> Color(0x2238BDF8)
                                else -> Color.White.copy(alpha = 0.04f)
                            }
                        )
                        .border(
                            width = if (row.isRecommendedSafe || row.isStockfish || row.isBlunder) 1.1.dp else 0.5.dp,
                            color = when {
                                row.isRecommendedSafe -> Color(0xFF10B981).copy(alpha = 0.80f)
                                row.isStockfish || row.isBlunder -> rowAccent.copy(alpha = 0.65f)
                                else -> Color.White.copy(alpha = 0.07f)
                            },
                            shape = RoundedCornerShape(8.dp)
                        )
                        .padding(horizontal = 7.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    // Clean Rating / Engine Micro-Badge ([2300] / [2550] / [Alt] / [⚡SF])
                    Box(
                        modifier = Modifier
                            .width(46.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(rowAccent.copy(alpha = 0.22f))
                            .border(0.8.dp, rowAccent.copy(alpha = 0.75f), RoundedCornerShape(6.dp))
                            .padding(vertical = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = row.ratingBadge,
                            color = if (row.isBlunder) Color(0xFFFCA5A5) else Color.White,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }

                    // Standard Algebraic Notation move (e.g. Qxf4, Be6, O-O)
                    Text(
                        text = row.sanMove,
                        color = if (row.isBlunder) Color(0xFFFCA5A5) else Color.White,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textDecoration = if (row.isBlunder) TextDecoration.LineThrough else TextDecoration.None,
                        maxLines = 1,
                        modifier = Modifier.width(54.dp)
                    )

                    if (row.isBlunder) {
                        // Unmistakable "Don't Play" red blunder warning
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = "⛔ Don't Play${if (!row.blunderReason.isNullOrBlank()) " (${row.blunderReason})" else ""}",
                            color = Color(0xFFF87171),
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else if (row.isStockfish) {
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = row.evalLabel,
                            color = Color(0xFF7DD3FC),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    } else {
                        // Subtle probability bar + percentage + agreement mark
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(5.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(Color.White.copy(alpha = 0.08f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(row.probFraction.coerceIn(0.08f, 1.0f))
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(rowAccent)
                            )
                        }
                        val mark = when {
                            row.isRecommendedSafe -> " ✓ Safe"
                            row.matchesSf -> " ★"
                            row.isConsensus -> " ✓"
                            else -> ""
                        }
                        Text(
                            text = "${row.evalLabel}$mark",
                            color = when {
                                row.isRecommendedSafe -> Color(0xFF34D399)
                                row.matchesSf -> Color(0xFF67E8F9)
                                else -> Color(0xFFE2E8F0)
                            },
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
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
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}
