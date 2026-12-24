package com.maiavision

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maiavision.engine.MaiaDiagnosticsSnapshot
import kotlin.math.roundToInt

internal enum class StudioNeonTheme(
    val label: String,
    val primaryHex: Long,
    val secondaryHex: Long,
    val surfaceTintHex: Long
) {
    COSMIC_NEON("Cosmic", 0xFF22D3EE, 0xFF8B5CF6, 0xFF0A0F24),
    CYBER_TEAL("Teal", 0xFF2DD4BF, 0xFF0EA5E9, 0xFF071620),
    ROYAL_VIOLET("Violet", 0xFFA855F7, 0xFFEC4899, 0xFF140B24),
    AZURE_PULSE("Azure", 0xFF38BDF8, 0xFF3B82F6, 0xFF091426),
    OBSIDIAN_STEALTH("Obsidian", 0xFF94A3B8, 0xFF10B981, 0xFF0B111C);

    val primary: Color get() = Color(primaryHex)
    val secondary: Color get() = Color(secondaryHex)
    val surfaceTint: Color get() = Color(surfaceTintHex)

    companion object {
        fun fromName(name: String?): StudioNeonTheme =
            entries.firstOrNull { it.name == name } ?: COSMIC_NEON
    }
}

internal enum class OnnxBannerKind {
    NONE,
    SUCCESS,
    ERROR
}

internal data class OnnxBannerState(
    val kind: OnnxBannerKind = OnnxBannerKind.NONE,
    val message: String = "",
    val tick: Long = 0L
)

/**
 * Minimal Glassmorphism card with subtle diagonal light reflection sweep and neon edge sheen.
 */
@Composable
internal fun NeonGlassCard(
    theme: StudioNeonTheme,
    modifier: Modifier = Modifier,
    accentBorder: Color? = null,
    cornerRadius: Dp = 16.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 11.dp, vertical = 9.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "glassReflection")
    val sweep by infinite.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "reflectionSweep"
    )

    val shape = RoundedCornerShape(cornerRadius)
    val borderBrush = if (accentBorder != null) {
        Brush.linearGradient(
            listOf(
                accentBorder.copy(alpha = 0.85f),
                accentBorder.copy(alpha = 0.32f),
                accentBorder.copy(alpha = 0.65f)
            )
        )
    } else {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.19f),
                theme.primary.copy(alpha = 0.24f),
                theme.secondary.copy(alpha = 0.20f),
                Color.White.copy(alpha = 0.06f)
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(
                        Color(0xE60F172F),
                        Color(0xE00A1022),
                        Color(0xE60C1327)
                    )
                )
            )
            .drawBehind {
                // Subtle animated light reflection across top-left to bottom-right
                val cx = size.width * sweep
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.045f),
                            theme.primary.copy(alpha = 0.04f),
                            Color.Transparent
                        ),
                        start = Offset(cx - size.width * 0.45f, 0f),
                        end = Offset(cx + size.width * 0.25f, size.height)
                    ),
                    cornerRadius = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx())
                )
            }
            .border(1.dp, borderBrush, shape)
            .padding(contentPadding)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            content = content
        )
    }
}

/**
 * Glowing Cyan-to-Violet Knight emblem for Maia Studio header.
 */
@Composable
internal fun NeonKnightBadge(
    theme: StudioNeonTheme,
    modifier: Modifier = Modifier,
    size: Dp = 32.dp
) {
    val infinite = rememberInfiniteTransition(label = "knightGlow")
    val pulse by infinite.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "knightPulse"
    )

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(10.dp))
            .background(
                Brush.radialGradient(
                    listOf(
                        theme.primary.copy(alpha = 0.28f * pulse),
                        theme.secondary.copy(alpha = 0.14f * pulse),
                        Color.Transparent
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size * 0.78f)) {
            val w = this.size.width
            val h = this.size.height
            val knight = Path().apply {
                moveTo(w * 0.22f, h * 0.90f)
                lineTo(w * 0.80f, h * 0.90f)
                lineTo(w * 0.76f, h * 0.77f)
                cubicTo(w * 0.78f, h * 0.56f, w * 0.74f, h * 0.30f, w * 0.56f, h * 0.16f)
                lineTo(w * 0.51f, h * 0.08f)
                lineTo(w * 0.42f, h * 0.18f)
                cubicTo(w * 0.30f, h * 0.24f, w * 0.19f, h * 0.38f, w * 0.20f, h * 0.49f)
                lineTo(w * 0.31f, h * 0.52f)
                lineTo(w * 0.43f, h * 0.44f)
                cubicTo(w * 0.46f, h * 0.54f, w * 0.35f, h * 0.66f, w * 0.24f, h * 0.77f)
                close()
            }
            val grad = Brush.linearGradient(
                colors = listOf(theme.primary, theme.secondary),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            )
            drawPath(
                path = knight,
                brush = grad
            )
            drawPath(
                path = knight,
                color = Color.White.copy(alpha = 0.55f * pulse),
                style = Stroke(width = 1.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }
}

/**
 * 3-Tab Segmented Bar (Play | Engine | Display) with glowing gradient active pill.
 */
@Composable
internal fun NeonSegmentedTabs(
    selectedTab: Int,
    theme: StudioNeonTheme,
    onSelect: (Int) -> Unit
) {
    val tabs = listOf(
        "Play" to Icons.Rounded.PlayArrow,
        "Engine" to Icons.Rounded.Settings,
        "Display" to Icons.Rounded.Tv
    )
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xCC0B1024),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            tabs.forEachIndexed { idx, (title, icon) ->
                val active = selectedTab == idx
                val shape = RoundedCornerShape(13.dp)
                val textColor by animateColorAsState(
                    targetValue = if (active) Color.White else Color(0xFF94A3B8),
                    animationSpec = tween(220),
                    label = "tabTextColor"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(shape)
                        .then(
                            if (active) {
                                Modifier
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                theme.primary.copy(alpha = 0.68f),
                                                Color(0xCC0284C7),
                                                theme.secondary.copy(alpha = 0.45f)
                                            )
                                        )
                                    )
                                    .border(
                                        width = 1.2.dp,
                                        brush = Brush.horizontalGradient(
                                            listOf(Color(0xFF67E8F9), theme.primary, Color(0xFF818CF8))
                                        ),
                                        shape = shape
                                    )
                            } else {
                                Modifier.background(Color.Transparent)
                            }
                        )
                        .clickable { onSelect(idx) }
                        .padding(vertical = 7.dp, horizontal = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = title,
                            tint = if (active) Color.White else Color(0xFF94A3B8),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = title,
                            color = textColor,
                            fontSize = 11.5.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/**
 * Spring-animated neon toggle pill matching the minimal glassmorphism mockup.
 */
@Composable
internal fun NeonSpringSwitch(
    checked: Boolean,
    theme: StudioNeonTheme,
    onToggle: () -> Unit
) {
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 2.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "switchThumb"
    )
    val trackAlpha by animateColorAsState(
        targetValue = if (checked) theme.primary else Color(0xFF1E293B),
        animationSpec = tween(220),
        label = "switchTrack"
    )
    val trackBrush = if (checked) {
        Brush.horizontalGradient(listOf(Color(0xFF06B6D4), Color(0xFF22D3EE)))
    } else {
        Brush.horizontalGradient(listOf(Color(0xFF1A233A), Color(0xFF24304B)))
    }

    Box(
        modifier = Modifier
            .width(44.dp)
            .height(24.dp)
            .clip(CircleShape)
            .background(trackBrush)
            .border(
                width = 1.dp,
                color = if (checked) trackAlpha.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.14f),
                shape = CircleShape
            )
            .clickable { onToggle() }
            .padding(vertical = 2.dp)
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(20.dp)
                .clip(CircleShape)
                .background(if (checked) Color.White else Color(0xFFCBD5E1))
        )
    }
}

/**
 * Glass row with colorful glowing icon, title, optional subtitle, and spring neon toggle.
 */
internal data class SettingGuideInfo(
    val howItWorks: String,
    val bestSetting: String,
    val avoidSetting: String,
    val redNote: String? = null
)

@Composable
internal fun NeonToggleCard(
    title: String,
    subtitle: String? = null,
    icon: ImageVector,
    iconTint: Color,
    checked: Boolean,
    theme: StudioNeonTheme,
    guide: SettingGuideInfo? = null,
    onToggle: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    NeonGlassCard(
        theme = theme,
        accentBorder = if (checked) iconTint.copy(alpha = 0.42f) else null,
        cornerRadius = 14.dp,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onToggle() },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(iconTint.copy(alpha = 0.16f))
                    .border(1.dp, iconTint.copy(alpha = 0.35f), RoundedCornerShape(9.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(16.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = if (checked) Color.White else Color(0xFFCBD5E1),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        color = Color(0xFF94A3B8),
                        fontSize = 10.sp,
                        lineHeight = 13.sp,
                        maxLines = 3
                    )
                }
            }
            if (guide != null) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(if (expanded) theme.primary.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.08f))
                        .border(
                            0.8.dp,
                            if (expanded) theme.primary.copy(alpha = 0.75f) else Color.White.copy(alpha = 0.20f),
                            CircleShape
                        )
                        .clickable { expanded = !expanded },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = "Details",
                        tint = if (expanded) theme.primary else Color(0xFFCBD5E1),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
            NeonSpringSwitch(checked = checked, theme = theme, onToggle = onToggle)
        }
        if (guide != null && expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xD9050914))
                    .border(0.9.dp, theme.primary.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 9.dp, vertical = 7.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = guide.howItWorks,
                    color = Color(0xFFE2E8F0),
                    fontSize = 10.2.sp,
                    lineHeight = 14.sp
                )
                Text(
                    text = "✓ ভালো সেটিং: ${guide.bestSetting}",
                    color = Color(0xFF34D399),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 13.5.sp
                )
                Text(
                    text = "✕ এড়িয়ে চলুন: ${guide.avoidSetting}",
                    color = Color(0xFFFBBF24),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 13.5.sp
                )
                if (!guide.redNote.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(7.dp))
                            .background(Color(0x33EF4444))
                            .border(0.8.dp, Color(0xAAEF4444), RoundedCornerShape(7.dp))
                            .padding(horizontal = 7.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "⚠ ${guide.redNote}",
                            color = Color(0xFFFCA5A5),
                            fontSize = 9.8.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 13.sp
                        )
                    }
                }
            }
        }
    }
}

/**
 * Minimal glass slider card with live animated value and circular - / + stepper buttons.
 */
@Composable
internal fun NeonSliderCard(
    title: String,
    rangeLabel: String,
    icon: ImageVector,
    accent: Color,
    value: Int,
    valueSuffix: String = "",
    minValue: Int,
    maxValue: Int,
    step: Int,
    theme: StudioNeonTheme,
    onValueChange: (Int) -> Unit,
    onFinished: () -> Unit
) {
    val animatedDisplay by animateIntAsState(
        targetValue = value,
        animationSpec = tween(durationMillis = 150),
        label = "sliderLiveVal"
    )

    NeonGlassCard(
        theme = theme,
        cornerRadius = 15.dp,
        contentPadding = PaddingValues(horizontal = 11.dp, vertical = 8.dp)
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
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                text = "$animatedDisplay$valueSuffix",
                color = Color.White,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = FontFamily.Monospace
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF141D36))
                    .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                    .clickable {
                        val next = (value - step).coerceIn(minValue, maxValue)
                        onValueChange(next)
                        onFinished()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Remove, contentDescription = "Decrease", tint = Color(0xFFE2E8F0), modifier = Modifier.size(14.dp))
            }

            Slider(
                value = value.toFloat().coerceIn(minValue.toFloat(), maxValue.toFloat()),
                onValueChange = { raw ->
                    val snapped = ((raw / step.toFloat()).roundToInt() * step).coerceIn(minValue, maxValue)
                    onValueChange(snapped)
                },
                onValueChangeFinished = onFinished,
                valueRange = minValue.toFloat()..maxValue.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = accent,
                    inactiveTrackColor = Color(0xFF1E293B)
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(24.dp)
            )

            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF141D36))
                    .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                    .clickable {
                        val next = (value + step).coerceIn(minValue, maxValue)
                        onValueChange(next)
                        onFinished()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Increase", tint = Color(0xFFE2E8F0), modifier = Modifier.size(14.dp))
            }
        }
    }
}

/**
 * ONNX Model Status + Live Working Diagnostics Card for the Engine tab.
 * Shows Loaded / Empty / Loading / Error states, Replace & Remove actions,
 * expandable live ONNX runtime diagnostics, Run Live Self-Test, and animated status banners.
 */
@Composable
internal fun OnnxModelStatusCard(
    diagnostics: MaiaDiagnosticsSnapshot,
    isImporting: Boolean,
    isTesting: Boolean,
    banner: OnnxBannerState,
    theme: StudioNeonTheme,
    onImportOrReplace: () -> Unit,
    onRemove: () -> Unit,
    onRunSelfTest: () -> Unit,
    onDismissBanner: () -> Unit
) {
    var showDetails by remember { mutableStateOf(false) }

    // Red warning horizontal shake animation when an error banner arrives
    val shakeOffset = remember { Animatable(0f) }
    LaunchedEffect(banner.tick, banner.kind) {
        if (banner.kind == OnnxBannerKind.ERROR) {
            shakeOffset.snapTo(0f)
            listOf(-10f, 10f, -7f, 7f, -4f, 4f, 0f).forEach { target ->
                shakeOffset.animateTo(target, animationSpec = tween(42))
            }
        }
    }

    // Green check scale pop animation on success
    val checkScale = remember { Animatable(1f) }
    LaunchedEffect(banner.tick, banner.kind) {
        if (banner.kind == OnnxBannerKind.SUCCESS) {
            checkScale.snapTo(0.6f)
            checkScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "onnxHealthPulse")
    val healthGlow by pulseTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "healthGlow"
    )

    val isError = diagnostics.lastError != null || banner.kind == OnnxBannerKind.ERROR
    val cardAccent = when {
        isError -> Color(0xFFEF4444)
        diagnostics.isLoaded -> Color(0xFF10B981).copy(alpha = 0.72f + 0.25f * healthGlow)
        else -> theme.primary.copy(alpha = 0.50f)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .offset(x = shakeOffset.value.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        NeonGlassCard(
            theme = theme,
            accentBorder = cardAccent,
            cornerRadius = 16.dp,
            contentPadding = PaddingValues(11.dp)
        ) {
            if (isImporting) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(
                        color = theme.primary,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = "Loading Maia-3 (.onnx)...",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Initializing ONNX Runtime session",
                            color = Color(0xFF94A3B8),
                            fontSize = 10.sp
                        )
                    }
                }
            } else if (diagnostics.isLoaded) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(Color(0xFF10B981).copy(alpha = 0.16f))
                            .border(1.dp, Color(0xFF10B981).copy(alpha = 0.55f), RoundedCornerShape(11.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Hub,
                            contentDescription = "ONNX Neural Model",
                            tint = Color(0xFF34D399),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Maia-3 (.onnx)",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val badgeColor = if (isError) Color(0xFFEF4444) else Color(0xFF10B981)
                            val badgeLabel = when {
                                isError -> "Warning"
                                diagnostics.totalInferences > 0 -> "Working • ${diagnostics.lastInferenceMs}ms"
                                else -> "Loaded"
                            }
                            Surface(
                                shape = CircleShape,
                                color = badgeColor.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.6f))
                            ) {
                                Text(
                                    text = badgeLabel,
                                    color = if (isError) Color(0xFFFCA5A5) else Color(0xFF6EE7B7),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp)
                                )
                            }
                        }

                        Text(
                            text = "Path: ${diagnostics.filePath.ifBlank { "models/maia3_5m.onnx" }}",
                            color = Color(0xFF94A3B8),
                            fontSize = 9.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(
                        onClick = { showDetails = !showDetails },
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(if (showDetails) theme.primary.copy(alpha = 0.22f) else Color(0xFF161F3A))
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = "Model Working Details",
                            tint = if (showDetails) theme.primary else Color(0xFFCBD5E1),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Compact live summary strip showing how ONNX is working right now
                val quickStatusLine = when {
                    diagnostics.lastError != null -> "Error: ${diagnostics.lastError}"
                    diagnostics.totalInferences > 0 ->
                        "Runs: ${diagnostics.totalInferences} • Last: ${diagnostics.lastTopMove} (${diagnostics.lastTopProbPct}%) • Avg ${diagnostics.avgInferenceMs}ms"
                    else ->
                        "Ready (${formatModelSizeMb(diagnostics.fileSizeBytes)}) • Tap (i) for live diagnostics"
                }
                Text(
                    text = quickStatusLine,
                    color = if (diagnostics.lastError != null) Color(0xFFFCA5A5) else Color(0xFF93C5FD),
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                // Expandable Live ONNX Working Details Panel
                AnimatedVisibility(
                    visible = showDetails,
                    enter = expandVertically(tween(220)) + fadeIn(tween(180)),
                    exit = shrinkVertically(tween(180)) + fadeOut(tween(150))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0x99070B18))
                            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(12.dp))
                            .padding(9.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (diagnostics.lastError != null) Color(0xFFEF4444)
                                            else Color(0xFF10B981).copy(alpha = healthGlow)
                                        )
                                )
                                Text(
                                    text = "ONNX LIVE DIAGNOSTICS",
                                    color = theme.primary,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Text(
                                text = diagnostics.healthStatus,
                                color = if (diagnostics.lastError != null) Color(0xFFFCA5A5) else Color(0xFF6EE7B7),
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        DiagDetailRow("File", "${diagnostics.fileName} (${formatModelSizeMb(diagnostics.fileSizeBytes)})")
                        DiagDetailRow("Input Tensor", "${diagnostics.tokenInputName} ${diagnostics.tokenShape}")
                        DiagDetailRow("ELO Inputs", diagnostics.eloInputs)
                        DiagDetailRow("Policy Output", diagnostics.policyOutputName)
                        DiagDetailRow("CPU Threads", "${diagnostics.threadCount} threads (ONNX Runtime)")
                        DiagDetailRow(
                            "Inference",
                            if (diagnostics.totalInferences > 0) {
                                "${diagnostics.totalInferences} runs • ${diagnostics.lastInferenceMs}ms (avg ${diagnostics.avgInferenceMs}ms)"
                            } else {
                                "0 runs yet (standby)"
                            }
                        )
                        if (diagnostics.lastTopMove.isNotEmpty()) {
                            DiagDetailRow(
                                "Last Output",
                                "${diagnostics.lastTopMove} (${diagnostics.lastTopProbPct}%) @ ELO ${diagnostics.lastEloUsed}"
                            )
                        }

                        Spacer(Modifier.height(2.dp))

                        FilledTonalButton(
                            onClick = onRunSelfTest,
                            enabled = !isTesting,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = theme.primary.copy(alpha = 0.22f),
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(32.dp)
                        ) {
                            if (isTesting) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Testing ONNX...", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            } else {
                                Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Run Live Self-Test", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Replace & Remove Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    FilledTonalButton(
                        onClick = onImportOrReplace,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = Color(0xFF1A2542),
                            contentColor = Color(0xFF7DD3FC)
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(33.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Replace", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    FilledTonalButton(
                        onClick = onRemove,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = Color(0x33EF4444),
                            contentColor = Color(0xFFFCA5A5)
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(33.dp)
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Remove", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                // Empty / No ONNX Model Loaded State
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF1E293B))
                            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Hub,
                            contentDescription = null,
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "No ONNX model loaded",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Import Maia-3 (.onnx) for local human-like moves",
                            color = Color(0xFF94A3B8),
                            fontSize = 10.sp
                        )
                    }
                }

                Spacer(Modifier.height(2.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    theme.primary.copy(alpha = 0.34f),
                                    theme.secondary.copy(alpha = 0.52f)
                                )
                            )
                        )
                        .border(
                            1.dp,
                            Brush.horizontalGradient(listOf(theme.primary, theme.secondary)),
                            RoundedCornerShape(12.dp)
                        )
                        .clickable { onImportOrReplace() },
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Text(
                            text = "Import Maia-3 (.onnx) Model",
                            color = Color.White,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Animated Success (Green Glow + Check) or Error (Red Warning) Banner
        AnimatedVisibility(
            visible = banner.kind != OnnxBannerKind.NONE && banner.message.isNotEmpty(),
            enter = expandVertically(tween(200)) + fadeIn(tween(180)),
            exit = shrinkVertically(tween(180)) + fadeOut(tween(150))
        ) {
            val isSuccess = banner.kind == OnnxBannerKind.SUCCESS
            val accent = if (isSuccess) Color(0xFF10B981) else Color(0xFFEF4444)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isSuccess) Color(0xE60B2922) else Color(0xE6301016),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.85f)),
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(
                        imageVector = if (isSuccess) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = if (isSuccess) Color(0xFF34D399) else Color(0xFFF87171),
                        modifier = Modifier
                            .size(18.dp)
                            .scale(if (isSuccess) checkScale.value else 1f)
                    )
                    Text(
                        text = banner.message,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Dismiss",
                        tint = Color(0xFF94A3B8),
                        modifier = Modifier
                            .size(15.dp)
                            .clickable { onDismissBanner() }
                    )
                }
            }
        }
    }
}

@Composable
private fun DiagDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = Color(0xFF7E8CA6),
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = value,
            color = Color(0xFFE2E8F0),
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = FontFamily.Monospace,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun formatModelSizeMb(bytes: Long): String {
    if (bytes <= 0L) return "0.0 MB"
    val mb = bytes / (1024.0 * 1024.0)
    return String.format("%.1f MB", mb)
}
