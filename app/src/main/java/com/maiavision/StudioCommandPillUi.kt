package com.maiavision

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FolderOpen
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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maiavision.assets.MaiaModelSlot
import com.maiavision.assets.MaiaSlotStatus
import com.maiavision.engine.MaiaDiagnosticsSnapshot

/**
 * Maia Vision v19.0 — Redesigned 2-Row Frosted Neon Glass Floating Command Bar (Command Pill v2).
 *
 * Shows at a glance (without ever opening Settings):
 * - Active Game Mode / Time Control (Bullet / Blitz / Rapid / Puzzle)
 * - Active Engine Mode (Maia ELO <-> SF Only, 1-tap toggle)
 * - Active ONNX File & Slot (e.g. `⚖️ 23M • maia3-23m.fp32.onnx • 52ms`, 1-tap slot cycle)
 * - Live Eval Score
 * - Quick actions: Arrows, Flip, Sync, Review, Studio, Collapse to Mini Orb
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
        isPuzzleMode -> "🧩 Puzzle"
        detectedTimeControl.contains("Bullet", ignoreCase = true) -> "⚡ Bullet"
        detectedTimeControl.contains("Blitz", ignoreCase = true) -> "🔥 Blitz"
        detectedTimeControl.contains("Rapid", ignoreCase = true) -> "♟ Rapid"
        detectedTimeControl.isNotEmpty() -> "♟ $detectedTimeControl"
        else -> "♟ Live"
    }

    val onnxLoaded = maiaDiagnostics.isLoaded
    val onnxDotColor = when {
        isSwitchingModel -> Color(0xFFFBBF24)
        pureStockfishMode -> Color(0xFF38BDF8)
        onnxLoaded -> Color(0xFF10B981)
        else -> Color(0xFFEF4444)
    }

    val activeSlotBadge = when {
        isSwitchingModel -> "⏳ Loading..."
        activeSlot != null && onnxLoaded -> {
            val ms = if (maiaDiagnostics.lastInferenceMs > 0L) " ${maiaDiagnostics.lastInferenceMs}ms" else ""
            "${activeSlot.badgeEmoji} ${activeSlot.shortTag}$ms"
        }
        onnxLoaded -> "🧠 ONNX"
        else -> "⚠ No ONNX"
    }

    val activeOnnxFileText = when {
        isSwitchingModel -> "Switching ONNX slot..."
        onnxLoaded && maiaDiagnostics.fileName.isNotEmpty() -> {
            val sizeMb = if (maiaDiagnostics.fileSizeBytes > 0L) {
                String.format(" (%.0fMB)", maiaDiagnostics.fileSizeBytes / (1024.0 * 1024.0))
            } else ""
            "ON: ${maiaDiagnostics.fileName}$sizeMb"
        }
        else -> "ONNX: Off • Tap Engine to download"
    }

    AnimatedContent(
        targetState = isCollapsed,
        transitionSpec = { fadeIn(tween(180)).togetherWith(fadeOut(tween(140))) },
        label = "commandPillCollapse"
    ) { collapsed ->
        if (collapsed) {
            // Sleek Mini Orb mode
            Surface(
                shape = RoundedCornerShape(99.dp),
                color = Color(0xEE0B1224),
                border = BorderStroke(
                    1.2.dp,
                    Brush.horizontalGradient(listOf(theme.primary.copy(alpha = 0.85f), theme.secondary.copy(alpha = 0.85f)))
                ),
                shadowElevation = 14.dp,
                modifier = Modifier.clickable {
                    onWakeDock()
                    isCollapsed = false
                }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(onnxDotColor)
                    )
                    Text(
                        text = if (pureStockfishMode) "SF" else (activeSlot?.shortTag ?: "Maia"),
                        color = Color.White,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = evalScore,
                        color = theme.primary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        } else {
            // Expanded 2-Row Frosted Neon Glass Command Pill v2
            val shape = RoundedCornerShape(22.dp)
            Surface(
                shape = shape,
                color = Color.Transparent,
                border = BorderStroke(
                    1.2.dp,
                    Brush.linearGradient(
                        listOf(
                            theme.primary.copy(alpha = 0.72f),
                            theme.secondary.copy(alpha = 0.55f),
                            Color.White.copy(alpha = 0.16f)
                        )
                    )
                ),
                shadowElevation = 18.dp
            ) {
                Column(
                    modifier = Modifier
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xF010192E), Color(0xF5070C1A))
                            )
                        )
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    // ROW 1: Always-Visible Mode + Engine + Active ONNX Slot + Eval
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        // Game Mode / Time Control Pill
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = Color.White.copy(alpha = 0.08f),
                            border = BorderStroke(0.7.dp, Color.White.copy(alpha = 0.16f))
                        ) {
                            Text(
                                text = gameModeLabel,
                                color = Color(0xFFE2E8F0),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }

                        // 1-Tap Engine Mode Pill (Maia ELO <-> SF Only)
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = if (pureStockfishMode) Color(0x2E38BDF8) else Color(0x2810B981),
                            border = BorderStroke(
                                0.8.dp,
                                if (pureStockfishMode) Color(0xFF38BDF8) else Color(0xFF10B981)
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .clickable {
                                    onWakeDock()
                                    onTogglePureStockfish()
                                }
                        ) {
                            Text(
                                text = if (pureStockfishMode) "SF Only" else "Maia $maiaElo1",
                                color = if (pureStockfishMode) Color(0xFF7DD3FC) else Color(0xFF6EE7B7),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }

                        // 1-Tap Active ONNX Slot Switcher Pill
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = theme.primary.copy(alpha = 0.14f),
                            border = BorderStroke(0.8.dp, theme.primary.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .clickable {
                                    onWakeDock()
                                    onCycleSlot()
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(onnxDotColor)
                                )
                                Text(
                                    text = activeSlotBadge,
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // Crisp Eval Score
                        Text(
                            text = evalScore,
                            color = theme.primary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(start = 2.dp)
                        )
                    }

                    // Active ONNX Filename Indicator Strip (Always visible without opening Settings)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Memory,
                            contentDescription = null,
                            tint = if (onnxLoaded) Color(0xFF34D399) else Color(0xFF94A3B8),
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = activeOnnxFileText,
                            color = if (onnxLoaded) Color(0xFF94A3B8) else Color(0xFFFCA5A5),
                            fontSize = 9.5.sp,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // ROW 2: Quick Action Icon Row
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        PillIconBtn(
                            active = arrowsEnabled,
                            activeBg = Color(0x2E10B981),
                            tint = if (arrowsEnabled) Color(0xFF34D399) else Color(0xFF64748B),
                            onClick = { onWakeDock(); onToggleArrows() }
                        ) {
                            Icon(
                                imageVector = if (arrowsEnabled) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                contentDescription = "Toggle Arrows",
                                tint = if (arrowsEnabled) Color(0xFF34D399) else Color(0xFF64748B),
                                modifier = Modifier.size(17.dp)
                            )
                        }

                        PillIconBtn(
                            active = manualFlipOverride != null,
                            activeBg = Color(0x2E38BDF8),
                            tint = if (manualFlipOverride != null) Color(0xFF38BDF8) else Color(0xFFCBD5E1),
                            onClick = { onWakeDock(); onToggleFlip() }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapVert,
                                contentDescription = "Flip Board",
                                tint = if (manualFlipOverride != null) Color(0xFF38BDF8) else Color(0xFFCBD5E1),
                                modifier = Modifier.size(17.dp)
                            )
                        }

                        PillIconBtn(
                            active = false,
                            activeBg = Color.Transparent,
                            tint = Color(0xFFCBD5E1),
                            onClick = { onWakeDock(); onForceSync() }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Force Sync",
                                tint = Color(0xFFCBD5E1),
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        PillIconBtn(
                            active = isReviewOpen,
                            activeBg = Color(0x2EF59E0B),
                            tint = if (isReviewOpen) Color(0xFFFBBF24) else Color(0xFFCBD5E1),
                            onClick = { onWakeDock(); onOpenReview() }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Assessment,
                                contentDescription = "Game Review",
                                tint = if (isReviewOpen) Color(0xFFFBBF24) else Color(0xFFCBD5E1),
                                modifier = Modifier.size(17.dp)
                            )
                        }

                        PillIconBtn(
                            active = isPanelOpen,
                            activeBg = theme.primary.copy(alpha = 0.24f),
                            tint = if (isPanelOpen) theme.primary else Color(0xFFE2E8F0),
                            onClick = { onWakeDock(); onTogglePanel() }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "Studio Panel",
                                tint = if (isPanelOpen) theme.primary else Color(0xFFE2E8F0),
                                modifier = Modifier.size(17.dp)
                            )
                        }

                        Spacer(Modifier.width(2.dp))

                        PillIconBtn(
                            active = false,
                            activeBg = Color.White.copy(alpha = 0.06f),
                            tint = Color(0xFF94A3B8),
                            onClick = { onWakeDock(); isCollapsed = true }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ExpandMore,
                                contentDescription = "Collapse Pill",
                                tint = Color(0xFF94A3B8),
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PillIconBtn(
    active: Boolean,
    activeBg: Color,
    tint: Color,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(if (active) activeBg else Color.White.copy(alpha = 0.05f))
            .border(
                width = if (active) 0.9.dp else 0.6.dp,
                color = if (active) tint.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.10f),
                shape = CircleShape
            )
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
        // Header + Auto-Switch Toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = theme.primary, modifier = Modifier.size(18.dp))
                Column {
                    Text("Maia-3 Multi-Model (3 Slots)", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                    val activeText = if (diagnostics.isLoaded) {
                        "ON: ${diagnostics.fileName} • ${diagnostics.threadCount}T • ${diagnostics.avgInferenceMs}ms"
                    } else {
                        "No ONNX active • Download or Import below"
                    }
                    Text(
                        text = activeText,
                        color = if (diagnostics.isLoaded) Color(0xFF34D399) else Color(0xFFFCA5A5),
                        fontSize = 9.5.sp,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Auto-Switch by Time Control Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color.White.copy(alpha = 0.04f))
                .clickable { onToggleAutoSwitch() }
                .padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Auto-Switch by Time Control", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text("Bullet → 5M • Blitz → 23M • Rapid → 79M", color = Color(0xFF94A3B8), fontSize = 9.5.sp)
            }
            Switch(
                checked = autoSwitchByTc,
                onCheckedChange = { onToggleAutoSwitch() },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = theme.primary
                )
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

        // Self-Test / Live Diagnostics button
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = Color.White.copy(alpha = 0.06f),
            border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.14f)),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable(enabled = diagnostics.isLoaded && !isTestingMaia) { onRunSelfTest() }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Rounded.Speed, contentDescription = null, tint = theme.primary, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (isTestingMaia) "Running Benchmark..." else "Run Live Self-Test (${diagnostics.tokenShape})",
                    color = Color.White,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
