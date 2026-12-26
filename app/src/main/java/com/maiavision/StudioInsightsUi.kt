package com.maiavision

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maiavision.chess.BoardInsights
import com.maiavision.chess.BoardInsightsAnalyzer
import com.maiavision.chess.KingSafetyLevel
import com.maiavision.chess.WdlProbs

/**
 * Live 3-segment Win / Draw / Loss (WDL %) horizontal probability bar.
 */
@Composable
internal fun LiveWdlBarCard(
    wdl: WdlProbs,
    theme: StudioNeonTheme
) {
    MvCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "W ${wdl.whitePct}%",
                color = Color(0xFFF8FAFC),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Draw ${wdl.drawPct}%",
                color = Color(0xFF94A3B8),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "B ${wdl.blackPct}%",
                color = Color(0xFF7DD3FC),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
        val wWeight = wdl.whitePct.coerceAtLeast(1).toFloat()
        val dWeight = wdl.drawPct.coerceAtLeast(1).toFloat()
        val bWeight = wdl.blackPct.coerceAtLeast(1).toFloat()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(99.dp))
                .border(0.8.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(99.dp))
        ) {
            Box(
                modifier = Modifier
                    .weight(wWeight)
                    .fillMaxHeight()
                    .background(Color(0xFFF1F5F9))
            )
            Box(
                modifier = Modifier
                    .weight(dWeight)
                    .fillMaxHeight()
                    .background(Color(0xFF64748B))
            )
            Box(
                modifier = Modifier
                    .weight(bWeight)
                    .fillMaxHeight()
                    .background(Color(0xFF1E293B))
            )
        }
    }
}

/**
 * Compact Live Material & Captured Pieces + King Safety Card.
 */
@Composable
internal fun MaterialAndKingSafetyCard(
    insights: BoardInsights,
    theme: StudioNeonTheme
) {
    val mat = insights.material
    val wCapStr = mat.whiteCaptured.take(10).joinToString("") { BoardInsightsAnalyzer.pieceGlyph(it, isWhite = false) }
    val bCapStr = mat.blackCaptured.take(10).joinToString("") { BoardInsightsAnalyzer.pieceGlyph(it, isWhite = true) }

    MvCard {
        // White Row
        Row(
            modifier = Modifier.fillMaxWidth().height(24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text("♔", color = Color.White, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.width(16.dp))
                Text(
                    text = if (wCapStr.isNotEmpty()) wCapStr else "—",
                    color = Color(0xFFCBD5E1),
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (mat.whiteAdvPawns > 0) {
                    Text(
                        text = "+${mat.whiteAdvPawns}",
                        color = Color(0xFF34D399),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
            KingSafetyPill(insights.whiteKingSafety)
        }

        // Black Row
        Row(
            modifier = Modifier.fillMaxWidth().height(24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text("♚", color = Color(0xFF94A3B8), fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.width(16.dp))
                Text(
                    text = if (bCapStr.isNotEmpty()) bCapStr else "—",
                    color = Color(0xFF94A3B8),
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (mat.whiteAdvPawns < 0) {
                    Text(
                        text = "+${-mat.whiteAdvPawns}",
                        color = Color(0xFF38BDF8),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
            KingSafetyPill(insights.blackKingSafety)
        }
    }
}

@Composable
private fun KingSafetyPill(level: KingSafetyLevel) {
    val col = Color(AndroidColor.parseColor(level.colorHex))
    Row(
        modifier = Modifier
            .width(84.dp)
            .height(24.dp)
            .clip(RoundedCornerShape(50))
            .background(col.copy(alpha = 0.13f))
            .border(1.dp, col.copy(alpha = 0.26f), RoundedCornerShape(50)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)
    ) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(col))
        Text(
            text = level.label,
            color = Color(0xFFF8FAFC),
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Displays a Maia Guard or Dual-ELO insight note.
 */
@Composable
internal fun MaiaInsightBanner(
    splitNote: String,
    theme: StudioNeonTheme
) {
    Surface(
        shape = RoundedCornerShape(MvDimens.ControlRadius),
        color = Color(0x22F59E0B),
        border = BorderStroke(1.dp, Color(0x88F59E0B)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Bolt,
                contentDescription = null,
                tint = Color(0xFFFBBF24),
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = splitNote,
                color = Color(0xFFFEF3C7),
                fontSize = 11.sp,
                lineHeight = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Liquid Glass In-App "What's New" Changelog Modal (v18.5).
 */
@Composable
internal fun ChangelogModal(
    theme: StudioNeonTheme,
    onClose: () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xB8030712))
            .pointerInput(Unit) { detectTapGestures(onTap = { onClose() }) },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = shape,
            color = Color.Transparent,
            border = BorderStroke(
                1.dp,
                Brush.linearGradient(listOf(theme.primary.copy(alpha = 0.85f), theme.secondary.copy(alpha = 0.85f)))
            ),
            shadowElevation = 24.dp,
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .pointerInput(Unit) { detectTapGestures { } }
        ) {
            Column(
                modifier = Modifier
                    .background(
                        Brush.verticalGradient(
                            listOf(theme.surfaceTint.copy(alpha = 0.97f), Color(0xFA070B1A))
                        )
                    )
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = theme.primary, modifier = Modifier.size(20.dp))
                        Column {
                            Text("What's New in v${BuildConfig.VERSION_NAME}", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text("Maia Vision • Made by @Dormammuh", color = Color(0xFF94A3B8), fontSize = 10.5.sp)
                        }
                    }
                    IconButton(onClick = onClose, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color(0xFFCBD5E1), modifier = Modifier.size(18.dp))
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ChangelogEntry("v23.5", initiallyOpen = true, details = "Keep Screen On & Smart/Manual Premove: New persistent Keep Screen On modes (Off, While Bot Active default, On Chess Page) prevent Android display timeout during bot play via FLAG_KEEP_SCREEN_ON while still pausing when the app goes to background. Smart Premove uses Maia opponent prediction and Value selection to precompute responses, verifies exact resulting FEN + legal moves and cancels on surprise moves. Manual Premove arms your chosen UCI/SAN or Maia-suggested move through native site touch-drag premove with a dedicated PremoveSession guard so normal auto-play never double-fires. Premove draws a solid BLACK arrow (#000000) with crisp white outline and PREMOVE label on opponent turns, even when My Turn Only is enabled. Added cancel guard and TTL safety tests.")
                    ChangelogEntry("v23.1", details = "Maia-Only Engine & Human Settings Fix: All engine roles now run on Maia Policy + Value — analysis, candidate evaluation, lookahead, threat/continuation line, eval bar and game review. Fixed Human Lookahead live refresh, Policy % balance, Human Enhance cache invalidation, live timer restart on Variation/Timing/Delay changes, fixed Base Delay when Smart Timing is OFF and non-stalling guard fallback. Cleaner Maia-only panels, larger touch targets, always-visible slider notes and taller safe-area bottom sheet.")
                    ChangelogEntry("v23.0", "Stability, Security & Human Bot: Best Move Now waits for complete matching-FEN analysis; exact en-passant/castling FEN reconciliation and main-thread bridge state; BotGameSession state machine; weighted ECO Opening Book fast-path and position-aware human timing; HTTPS-only + SHA-256 model downloads, domain-whitelisted bridge, backup disabled and R8 release builds; compact phone bottom sheet, collapsible groups, Bangla/English toggle and bot-move ring highlight.")
                    ChangelogEntry("v20.5", "Overlap-Free Badges, Instant Blunder Shield & Expandable Guides: Larger tablet-scaled King Safety & Arrow pills that avoid move badges; Mate-in-1 and hanging-piece Don't Play alerts; tap-to-expand guide cards with Best/Avoid tips.")
                    ChangelogEntry("v20.4", "Maia Human Controls & Pro Opponent Lock: Added Maia Pro Opponent Lock, full manual Maia-3 Human Lookahead controls (ON/OFF, 2–5 Candidates, Policy vs Value balance) and clear explanations under every control.")
                    ChangelogEntry("v20.3", "Clean Board UX & Safe Human Promotion: Auto-promotes the #1 Safe Human move above blunders with bright emerald ✓ Safe badges & blunder-free 3-ply Maia Continuation Line; dashed red ⛔ Don't Play blunder arrows; Double-Width Jetpack Compose Glass Eval Bar (34dp) with larger bold score & Win%; removed cluttered bottom telemetry bar and moved Smart King Safety badges (✓ / ⚠ Open / 🔥 Risk) directly onto the King squares.")
                    ChangelogEntry("v20.2", "Maia Turbo & Root Performance: ONNX XNNPACK ARM64 acceleration, silent model pre-warmup, instant Maia Value-head WDL & Eval Bar updates, Maia 3-ply continuation line, Dual-ELO ponder cache and optional Root Turbo controls.")
                    ChangelogEntry("v20.1", "UI & Arrow Restoration Polish: Pixel-faithful Maia-3 Model Manager redesign (glowing icon tiles, active left cyan-emerald bar, dedicated size pill row with zero text squeezing, sleek neon glass Self-Test button); restored Full Board Arrows & Top-3 Candidate toggles in Display tab; fixed Command Pill Eval (+0.2) clipping; auto-hide Move Card when Side Panel is open for zero overlap.")
                    ChangelogEntry("v20.0", "2-Ply Maia-3 Human Lookahead + Endgame Precision; Rating-Separated Vertical Pro Move Card with SAN notation & red strikethrough Don't Play blunder alerts; FP16 23M & 8-Move History 79M model support; decluttered Display Tab with 1-Tap Presets.")
                    ChangelogEntry("v19.2", "Maia Pipeline Overhaul for Bullet, Blitz & Rapid: Blunder Shield guards Maia-3 against tactical drops; exact Maia-3 4352-class promotion index & 8-history ordering fix; predictive ponder cache and Auto Time-Control detection.")
                    ChangelogEntry("v19.1", "Unified Large Bottom Telemetry Bar (density-scaled for high-PPI tablets/phones) combining Live WDL %, White & Black Material + King Safety right below the board; Pro Neon Cyan-to-Purple Side Panel polish with compact sliders, zero duplicate cards/buttons, higher Floating Pill readability (86% dim alpha), and instant startup ONNX auto-activation.")
                    ChangelogEntry("v19.0", "3-Slot Multi-Model Engine (5M Bullet / 23M Blitz / 79M Rapid) with 1-Tap HuggingFace downloads, Mutex single-session swap & Auto-Switch by Time Control; Redesigned 2-Row Floating Command Pill v2 showing live Game Mode, Engine Mode & active ONNX filename without opening Settings; On-Board touch-through Live WDL % Bar + King Safety & Material HUD anchored around the chessboard.")
                    ChangelogEntry("v18.5", "Wider Chess.com-style Eval Bar (zero 50/50 flicker), Live WDL % bar, Material & Captured Pieces counter, King Safety badges, Human vs Engine Split banner, Passed Pawn glow, Micro-Sound + Haptic alerts, Tablet Docked Side-Panel & refreshed README.")
                    ChangelogEntry("v18.3", "Maia-First Ultra-Fast Pipeline: Predictive Ponder Cache (~1-4ms RAM hits), Batched Dual-ELO ONNX [2,64,C], and 100% Offline Bullet Fast-Path.")
                    ChangelogEntry("v18.2", "Scrollable Neon Glass Game Review with Interactive Eval Graph, Tap-to-Filter Move Quality accordion, and In-Modal Mini Chessboard Replay.")
                    ChangelogEntry("v18.1", "Pixel-verified auto board orientation & 1-tap Floating Dock Flip Lock.")
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(MvDimens.ControlRadius))
                        .background(theme.primary.copy(alpha = 0.24f))
                        .border(1.dp, theme.primary.copy(alpha = 0.65f), RoundedCornerShape(MvDimens.ControlRadius))
                        .clickable { onClose() },
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Text("Got it", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ChangelogEntry(version: String, details: String, initiallyOpen: Boolean = false) {
    var open by remember { mutableStateOf(initiallyOpen) }
    val shape = RoundedCornerShape(MvDimens.ControlRadius)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color.White.copy(alpha = 0.045f))
            .border(1.dp, Color.White.copy(alpha = 0.10f), shape)
            .clickable { open = !open }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(version, color = Color(0xFF38BDF8), fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Text(
            text = details,
            color = Color(0xFFCBD5E1),
            fontSize = 11.sp,
            lineHeight = 16.sp,
            maxLines = if (open) Int.MAX_VALUE else 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
