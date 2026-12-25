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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
    NeonGlassCard(theme = theme) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "W ${wdl.whitePct}%",
                color = Color(0xFFF8FAFC),
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Draw ${wdl.drawPct}%",
                color = Color(0xFF94A3B8),
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "B ${wdl.blackPct}%",
                color = Color(0xFF7DD3FC),
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold
            )
        }
        val wWeight = wdl.whitePct.coerceAtLeast(1).toFloat()
        val dWeight = wdl.drawPct.coerceAtLeast(1).toFloat()
        val bWeight = wdl.blackPct.coerceAtLeast(1).toFloat()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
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

    NeonGlassCard(theme = theme) {
        // White Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text("♔", color = Color.White, fontSize = 13.sp)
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
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text("♚", color = Color(0xFF94A3B8), fontSize = 13.sp)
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
    Surface(
        shape = RoundedCornerShape(99.dp),
        color = col.copy(alpha = 0.14f),
        border = BorderStroke(0.8.dp, col.copy(alpha = 0.48f))
    ) {
        Text(
            text = "${level.emoji} ${level.label}",
            color = Color.White,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}

/**
 * Highlights when Maia-3 (Human intuition) and Stockfish (Engine tactics) disagree on the best move.
 */
@Composable
internal fun HumanEngineSplitBanner(
    splitNote: String,
    theme: StudioNeonTheme
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0x22F59E0B),
        border = BorderStroke(1.dp, Color(0x88F59E0B)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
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
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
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
    val shape = RoundedCornerShape(24.dp)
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
                1.4.dp,
                Brush.linearGradient(listOf(theme.primary.copy(alpha = 0.85f), theme.secondary.copy(alpha = 0.85f)))
            ),
            shadowElevation = 24.dp,
            modifier = Modifier
                .widthIn(min = 310.dp, max = 440.dp)
                .padding(horizontal = 16.dp, vertical = 20.dp)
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
                            Text("What's New in v${BuildConfig.VERSION_NAME}", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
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
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    ChangelogEntry("v23.0", "Critical Stability, Security & Smart Human Bot: Best Move Now waits for complete matching-FEN analysis; exact en-passant/castling FEN reconciliation and main-thread bridge state; verified one-source state machine; weighted ECO Opening Book fast-path (<5ms first 12 plies), position-aware human timing and 4 built-in + custom profiles; HTTPS-only + SHA-256 model downloads, domain-whitelisted bridge, backup disabled, hardened Stockfish auto-restart and R8 release builds; compact phone bottom sheet, collapsible groups, 40dp icon targets, vector icons, Bangla/English toggle, bot-move ring highlight and Reset Dock/Bot Defaults.")
                    ChangelogEntry("v20.5", "Overlap-Free Badges, Instant Blunder Shield & Expandable Guides: Larger tablet-scaled King Safety & Arrow pills that automatically dodge move badges (zero overlap); fixed Blunder Shield so 0ms hanging-piece & Mate-in-1 Don't Play alerts fire IMMEDIATELY even without Stockfish + sharper -1.75cp threshold; removed truncated subtitles and added tap-to-expand (i) guide cards with Best/Avoid tips & red warning notes.")
                    ChangelogEntry("v20.4", "Maia-First Full Potential & Custom Controls: Added Maia Pro Opponent Lock (always feeds self=oppo so Maia never plays sloppy vs lower-rated foes); full manual controls for Maia-3 Human Lookahead (ON/OFF, 2–5 Candidates slider, Policy vs Value % balance slider); background MultiPV=2 blunder check keeps Maia #1 while catching subtle tactical mistakes; Custom Stockfish Full Strength (~3650+) toggle, UCI_Elo slider (1320–3190), Depth slider (6–24), and clear one-line explanations under every control.")
                    ChangelogEntry("v20.3", "Clean Board UX & Safe Human Promotion: Auto-promotes the #1 Safe Human move above blunders with bright emerald ✓ Safe badges & blunder-free 3-ply Maia Continuation Line; dashed red ⛔ Don't Play blunder arrows; Double-Width Jetpack Compose Glass Eval Bar (34dp) with larger bold score & Win%; removed cluttered bottom telemetry bar and moved Smart King Safety badges (✓ / ⚠ Open / 🔥 Risk) directly onto the King squares.")
                    ChangelogEntry("v20.2", "Maia-First Turbo & Root Su Engine: ONNX XNNPACK ARM64 acceleration + silent model pre-warmup (zero move-1 cold lag); Maia-First CPU priority with Stockfish MultiPV=1 in Maia mode (-65% SF CPU); instant 0ms Maia-3 Value Head WDL & Eval Bar updates; Maia-only 3-ply Human Continuation Line (Maia: e4 → c5 (48%) → Nf3); fixed Maia-only Dual-ELO Ponder Cache; Mid-Drag phantom FEN flicker filter; optional Root Turbo (Su) toggles for Anti-Kill RAM Lock, Prime-Core CPU Boost & auto-restoring 144Hz Refresh Lock.")
                    ChangelogEntry("v20.1", "UI & Arrow Restoration Polish: Pixel-faithful Maia-3 Model Manager redesign (glowing icon tiles, active left cyan-emerald bar, dedicated size pill row with zero text squeezing, sleek neon glass Self-Test button); restored Full Board Arrows & Top-3 Candidate toggles in Display tab; fixed Command Pill Eval (+0.2) clipping; auto-hide Move Card when Side Panel is open for zero overlap.")
                    ChangelogEntry("v20.0", "2-Ply Maia-3 Human Lookahead + Endgame Precision; Rating-Separated Vertical Pro Move Card with SAN notation & red strikethrough Don't Play blunder alerts; FP16 23M & 8-Move History 79M model support; decluttered Display Tab with 1-Tap Presets.")
                    ChangelogEntry("v19.2", "Pro Engine Overhaul for Bullet, Blitz & Rapid: Smart Hybrid Blunder-Shield auto-guards Maia-3 against forced mates, hanging pieces & sharp tactics; thread-safe Stockfish UCI with mandatory isready/readyok barrier & 64MB Hash; exact Maia-3 4352-class promotion index & 8-history ordering fix; Local-First MultiPV-3 with non-blocking 500ms Lichess Cloud race (zero 3-5s stalls); safe ponderCache; latched Auto Time-Control + <30s Low-Time Scramble mode.")
                    ChangelogEntry("v19.1", "Unified Large Bottom Telemetry Bar (density-scaled for high-PPI tablets/phones) combining Live WDL %, White & Black Material + King Safety right below the board; Pro Neon Cyan-to-Purple Side Panel polish with compact sliders, zero duplicate cards/buttons, higher Floating Pill readability (86% dim alpha), and instant startup ONNX auto-activation.")
                    ChangelogEntry("v19.0", "3-Slot Multi-Model Engine (5M Bullet / 23M Blitz / 79M Rapid) with 1-Tap HuggingFace downloads, Mutex single-session swap & Auto-Switch by Time Control; Redesigned 2-Row Floating Command Pill v2 showing live Game Mode, Engine Mode & active ONNX filename without opening Settings; On-Board touch-through Live WDL % Bar + King Safety & Material HUD anchored around the chessboard.")
                    ChangelogEntry("v18.5", "Wider Chess.com-style Eval Bar (zero 50/50 flicker), Live WDL % bar, Material & Captured Pieces counter, King Safety badges, Human vs Engine Split banner, Passed Pawn glow, Micro-Sound + Haptic alerts, Tablet Docked Side-Panel & refreshed README.")
                    ChangelogEntry("v18.3", "Maia-First Ultra-Fast Pipeline: Predictive Ponder Cache (~1-4ms RAM hits), Batched Dual-ELO ONNX [2,64,C], and 100% Offline Bullet Fast-Path.")
                    ChangelogEntry("v18.2", "Scrollable Neon Glass Game Review with Interactive Eval Graph, Tap-to-Filter Move Quality accordion, and In-Modal Mini Chessboard Replay.")
                    ChangelogEntry("v18.1", "Pixel-verified auto board orientation & 1-tap Floating Dock Flip Lock.")
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = theme.primary.copy(alpha = 0.24f),
                    border = BorderStroke(1.dp, theme.primary.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onClose() }
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Got it", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ChangelogEntry(version: String, details: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.045f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(version, color = Color(0xFF38BDF8), fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
            Text(details, color = Color(0xFFCBD5E1), fontSize = 11.sp, lineHeight = 15.sp)
        }
    }
}
