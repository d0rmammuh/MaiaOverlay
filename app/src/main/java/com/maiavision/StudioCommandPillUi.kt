package com.maiavision

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
            // Pixel-Faithful Neon Cyan-to-Purple Glass Command Card
            val cardShape = RoundedCornerShape(18.dp)
            Surface(
                shape = cardShape,
                color = Color.Transparent,
                border = BorderStroke(
                    1.4.dp,
                    Brush.horizontalGradient(
                        listOf(
                            Color(0xFF00D4FF),
                            Color(0xFF3B82F6),
                            Color(0xFF8B5CF6),
                            Color(0xFFD946EF)
                        )
                    )
                ),
                shadowElevation = 20.dp
            ) {
                Column(
                    modifier = Modifier
                        .width(342.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0xF0081428),
                                    Color(0xF20C142B),
                                    Color(0xF0171132)
                                )
                            )
                        )
                        .padding(horizontal = 11.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // ROW 1: [● Live] | [Knight + Maia 2400 / ⚡ Engine Active] | [Chip + 23M / Model] | [Bars + 0.0 / Eval]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        // 1. Live / Game Mode Pill
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .background(Color(0x88101C36))
                                .border(0.8.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(99.dp))
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(liveDotColor)
                                )
                                Text(
                                    text = gameModeLabel,
                                    color = Color(0xFFF1F5F9),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        PillVerticalDivider(heightDp = 24)

                        // 2. Knight Logo + Maia ELO / Engine Active (1-tap toggles Maia <-> SF Only)
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    onWakeDock()
                                    onTogglePureStockfish()
                                }
                                .padding(horizontal = 2.dp, vertical = 1.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_maia_vision_logo),
                                contentDescription = "Maia Vision",
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(RoundedCornerShape(7.dp))
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    text = engineTitle,
                                    color = Color.White,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1
                                )
                                Text(
                                    text = engineSub,
                                    color = engineSubColor,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }

                        PillVerticalDivider(heightDp = 24)

                        // 3. Chip Icon + Active Model Size (23M) / Latency (1-tap cycles slots)
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    onWakeDock()
                                    onCycleSlot()
                                }
                                .padding(horizontal = 2.dp, vertical = 1.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Memory,
                                contentDescription = "Switch Model Slot",
                                tint = Color(0xFFB6C6E3),
                                modifier = Modifier.size(18.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    text = slotValueText,
                                    color = Color.White,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                                Text(
                                    text = slotSubText,
                                    color = Color(0xFF8FA3C7),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }

                        PillVerticalDivider(heightDp = 24)

                        // 4. Bar Chart Icon + Live Eval
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BarChart,
                                contentDescription = "Eval",
                                tint = Color(0xFF60A5FA),
                                modifier = Modifier.size(18.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    text = evalScore,
                                    color = Color.White,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                                Text(
                                    text = "Eval",
                                    color = Color(0xFF8FA3C7),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    // Thin Horizontal Glass Divider
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(0.8.dp)
                            .background(Color.White.copy(alpha = 0.11f))
                    )

                    // ROW 2: [Green Chip] ON: maia3-23m.fp32.onnx (87MB) [>]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                onWakeDock()
                                onTogglePanel()
                            }
                            .padding(horizontal = 2.dp, vertical = 1.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Memory,
                                contentDescription = null,
                                tint = if (onnxLoaded) Color(0xFF10F58A) else Color(0xFFF87171),
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (onnxLoaded) "ON:" else "OFF:",
                                color = Color(0xFF94A3B8),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = activeOnnxFileName,
                                color = Color(0xFFF1F5F9),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (activeOnnxSizeTag.isNotEmpty()) {
                                Text(
                                    text = activeOnnxSizeTag,
                                    color = Color(0xFF94A3B8),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Normal
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Open Studio",
                            tint = Color(0xFFCBD5E1),
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    // Thin Horizontal Glass Divider
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(0.8.dp)
                            .background(Color.White.copy(alpha = 0.11f))
                    )

                    // ROW 3: [Glowing Eye Pill] | [⇅] [↻] [📊] [🎛] [⌄] (Zero-overlap rounded pills)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        // Primary Glowing Cyan Eye Button (Arrows Toggle)
                        val eyeShape = RoundedCornerShape(12.dp)
                        Box(
                            modifier = Modifier
                                .width(52.dp)
                                .height(34.dp)
                                .clip(eyeShape)
                                .background(
                                    if (arrowsEnabled) {
                                        Brush.verticalGradient(
                                            listOf(Color(0x5500B4FF), Color(0x3A2563EB))
                                        )
                                    } else {
                                        Brush.verticalGradient(
                                            listOf(Color(0xAA131C34), Color(0xAA0D1426))
                                        )
                                    }
                                )
                                .border(
                                    width = if (arrowsEnabled) 1.3.dp else 0.8.dp,
                                    color = if (arrowsEnabled) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.14f),
                                    shape = eyeShape
                                )
                                .clickable {
                                    onWakeDock()
                                    onToggleArrows()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (arrowsEnabled) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                contentDescription = "Toggle Arrows",
                                tint = if (arrowsEnabled) Color.White else Color(0xFF64748B),
                                modifier = Modifier.size(19.dp)
                            )
                        }

                        PillVerticalDivider(heightDp = 22)

                        // 5 Clean Equal Rounded-Pill Action Buttons (Zero Overlap!)
                        CommandActionPill(
                            active = manualFlipOverride != null,
                            activeColor = Color(0xFF38BDF8),
                            modifier = Modifier.weight(1f),
                            onClick = { onWakeDock(); onToggleFlip() }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapVert,
                                contentDescription = "Flip Board",
                                tint = if (manualFlipOverride != null) Color(0xFF38BDF8) else Color(0xFFE2E8F0),
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        CommandActionPill(
                            active = false,
                            activeColor = Color(0xFF38BDF8),
                            modifier = Modifier.weight(1f),
                            onClick = { onWakeDock(); onForceSync() }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Force Sync",
                                tint = Color(0xFFE2E8F0),
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        CommandActionPill(
                            active = isReviewOpen,
                            activeColor = Color(0xFFFBBF24),
                            modifier = Modifier.weight(1f),
                            onClick = { onWakeDock(); onOpenReview() }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BarChart,
                                contentDescription = "Game Review",
                                tint = if (isReviewOpen) Color(0xFFFBBF24) else Color(0xFFE2E8F0),
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        CommandActionPill(
                            active = isPanelOpen,
                            activeColor = Color(0xFFA855F7),
                            modifier = Modifier.weight(1f),
                            onClick = { onWakeDock(); onTogglePanel() }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "Studio Panel",
                                tint = if (isPanelOpen) Color(0xFFC084FC) else Color(0xFFE2E8F0),
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        CommandActionPill(
                            active = false,
                            activeColor = Color(0xFF94A3B8),
                            modifier = Modifier.weight(1f),
                            onClick = { onWakeDock(); isCollapsed = true }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Collapse",
                                tint = Color(0xFFCBD5E1),
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }
    }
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
    active: Boolean,
    activeColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .height(34.dp)
            .clip(shape)
            .background(
                if (active) activeColor.copy(alpha = 0.22f) else Color(0x99161E38)
            )
            .border(
                width = if (active) 1.dp else 0.8.dp,
                color = if (active) activeColor.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.12f),
                shape = shape
            )
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        content()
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
    NeonGlassCard(theme = theme, accentBorder = theme.primary.copy(alpha = 0.55f)) {
        // Header (23997.png inspired: Maia-3 Model Manager + 3 slots badge)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(theme.primary.copy(alpha = 0.16f))
                        .border(1.dp, theme.primary.copy(alpha = 0.42f), RoundedCornerShape(9.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Memory, contentDescription = null, tint = theme.primary, modifier = Modifier.size(16.dp))
                }
                Column {
                    Text("Maia-3 Model Manager", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                    val activeText = when {
                        isSwitchingModel -> "Loading Maia-3 ONNX..."
                        diagnostics.isLoaded -> "ON: ${diagnostics.fileName} • ${diagnostics.threadCount}T • ${diagnostics.avgInferenceMs}ms"
                        else -> "No ONNX active • Tap Use or Get"
                    }
                    val statusColor = when {
                        isSwitchingModel -> Color(0xFFFBBF24)
                        diagnostics.isLoaded -> Color(0xFF34D399)
                        else -> Color(0xFFFCA5A5)
                    }
                    Text(
                        text = activeText,
                        color = statusColor,
                        fontSize = 9.5.sp,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            val installedCount = slotStatuses.count { it.isInstalled }
            Surface(
                shape = RoundedCornerShape(99.dp),
                color = Color(0xFF141E38),
                border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.16f))
            ) {
                Text(
                    text = "$installedCount/3 slots",
                    color = Color(0xFFCBD5E1),
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }

        // Auto-Switch by Time Control Row (with NeonSpringSwitch)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(11.dp))
                .background(Color.White.copy(alpha = 0.04f))
                .border(0.8.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(11.dp))
                .clickable { onToggleAutoSwitch() }
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Auto-Switch by Time Control", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                Text("Bullet • 5M / Blitz • 23M / Rapid • 79M", color = Color(0xFF94A3B8), fontSize = 9.5.sp)
            }
            NeonSpringSwitch(
                checked = autoSwitchByTc,
                theme = theme,
                onToggle = onToggleAutoSwitch
            )
        }

        // 3 Interactive Slot Cards
        slotStatuses.forEach { st ->
            val slot = st.slot
            val isActive = activeSlot == slot && diagnostics.isLoaded
            val isDownloading = downloadingSlot == slot
            val borderCol = when {
                isActive -> Color(0xFF10B981)
                isDownloading -> Color(0xFFFBBF24)
                st.isInstalled -> Color.White.copy(alpha = 0.16f)
                else -> Color.White.copy(alpha = 0.08f)
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isActive) Color(0x1E10B981) else Color.White.copy(alpha = 0.035f),
                border = BorderStroke(if (isActive) 1.2.dp else 0.8.dp, borderCol),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = st.isInstalled && !isActive && !isSwitchingModel) {
                        onActivateSlot(slot)
                    }
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = "${slot.badgeEmoji} ${slot.title}",
                                    color = Color.White,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color.White.copy(alpha = 0.08f)
                                ) {
                                    Text(
                                        text = "${slot.recommendedTc} • ${st.sizeLabel}",
                                        color = Color(0xFF94A3B8),
                                        fontSize = 9.sp,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Text(
                                text = st.fileName,
                                color = Color(0xFF64748B),
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            when {
                                isDownloading -> {
                                    IconButton(onClick = onCancelDownload, modifier = Modifier.size(28.dp)) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Cancel", tint = Color(0xFFF87171), modifier = Modifier.size(16.dp))
                                    }
                                }
                                isActive -> {
                                    Surface(
                                        shape = RoundedCornerShape(99.dp),
                                        color = Color(0x2E10B981),
                                        border = BorderStroke(0.8.dp, Color(0xFF10B981))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color(0xFF34D399), modifier = Modifier.size(12.dp))
                                            Text("ON", color = Color(0xFF6EE7B7), fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold)
                                        }
                                    }
                                }
                                st.isInstalled -> {
                                    Surface(
                                        shape = RoundedCornerShape(99.dp),
                                        color = theme.primary.copy(alpha = 0.22f),
                                        border = BorderStroke(0.8.dp, theme.primary.copy(alpha = 0.6f)),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(99.dp))
                                            .clickable(enabled = !isSwitchingModel) { onActivateSlot(slot) }
                                    ) {
                                        Text(
                                            text = "Use",
                                            color = Color.White,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                else -> {
                                    Surface(
                                        shape = RoundedCornerShape(99.dp),
                                        color = theme.primary.copy(alpha = 0.22f),
                                        border = BorderStroke(0.8.dp, theme.primary.copy(alpha = 0.6f)),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(99.dp))
                                            .clickable(enabled = downloadingSlot == null) { onDownloadSlot(slot) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(Icons.Rounded.Download, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                                            Text("Get", color = Color.White, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }

                            if (!isDownloading) {
                                IconButton(
                                    onClick = { onImportSlot(slot) },
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Icon(Icons.Rounded.FolderOpen, contentDescription = "Import", tint = Color(0xFF94A3B8), modifier = Modifier.size(15.dp))
                                }
                                if (st.isInstalled) {
                                    IconButton(
                                        onClick = { onDeleteSlot(slot) },
                                        modifier = Modifier.size(26.dp)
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
                                fontSize = 9.5.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }
        }

        // Sleek Cyan-to-Purple Neon Gradient Self-Test Button (23997.png inspired)
        val btnShape = RoundedCornerShape(99.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(btnShape)
                .background(
                    if (diagnostics.isLoaded) {
                        Brush.horizontalGradient(
                            listOf(Color(0xFF06B6D4), Color(0xFF3B82F6), Color(0xFF8B5CF6))
                        )
                    } else {
                        Brush.horizontalGradient(
                            listOf(Color(0xFF1E293B), Color(0xFF1E293B))
                        )
                    }
                )
                .border(
                    width = 1.dp,
                    brush = Brush.horizontalGradient(
                        listOf(Color(0xFF67E8F9), Color(0xFFA855F7))
                    ),
                    shape = btnShape
                )
                .clickable(enabled = diagnostics.isLoaded && !isTestingMaia) { onRunSelfTest() }
                .padding(horizontal = 12.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Rounded.Speed, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (isTestingMaia) "Running Benchmark..." else "Run Live Self-Test (${diagnostics.tokenShape})",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold
                )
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
    val matchesSf: Boolean = false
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
                                row.isStockfish -> Color(0x2238BDF8)
                                else -> Color.White.copy(alpha = 0.04f)
                            }
                        )
                        .border(
                            width = if (row.isStockfish || row.isBlunder) 1.dp else 0.5.dp,
                            color = if (row.isStockfish || row.isBlunder) rowAccent.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.07f),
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
                            row.matchesSf -> " ★"
                            row.isConsensus -> " ✓"
                            else -> ""
                        }
                        Text(
                            text = "${row.evalLabel}$mark",
                            color = if (row.matchesSf) Color(0xFF67E8F9) else Color(0xFFE2E8F0),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
