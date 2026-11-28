package com.pocketbrake.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketbrake.app.model.AppAppearance
import com.pocketbrake.app.model.AppThemePalette
import com.pocketbrake.app.model.CompressionEngine
import com.pocketbrake.app.ui.i18n.LocalAppStrings
import com.pocketbrake.app.ui.theme.LocalPocketColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun AuroraMeshBackground(
    isHardwareMode: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val colors = LocalPocketColors.current
    val inf = rememberInfiniteTransition(label = "aurora_mesh")
    val drift1 by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(9000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "drift1"
    )
    val drift2 by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(12000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "drift2"
    )

    val activeOrb1 by animateColorAsState(
        targetValue = if (isHardwareMode) colors.hardwareStart else colors.orbPrimary,
        animationSpec = tween(550),
        label = "orb1_mode"
    )
    val activeOrb2 by animateColorAsState(
        targetValue = if (isHardwareMode) colors.hardwareEnd else colors.orbSecondary,
        animationSpec = tween(550),
        label = "orb2_mode"
    )

    val orbAlpha = if (colors.isDark) 0.24f else 0.16f

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.backgroundBase)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            val c1 = Offset(w * (0.18f + 0.18f * drift1), h * (0.12f + 0.08f * drift2))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(activeOrb1.copy(alpha = orbAlpha), Color.Transparent),
                    center = c1,
                    radius = w * 0.72f
                ),
                radius = w * 0.72f,
                center = c1
            )

            val c2 = Offset(w * (0.85f - 0.16f * drift2), h * (0.36f + 0.12f * drift1))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(activeOrb2.copy(alpha = orbAlpha * 0.9f), Color.Transparent),
                    center = c2,
                    radius = w * 0.65f
                ),
                radius = w * 0.65f,
                center = c2
            )

            val c3 = Offset(w * (0.35f + 0.25f * drift2), h * (0.86f - 0.08f * drift1))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(colors.orbTertiary.copy(alpha = orbAlpha * 0.75f), Color.Transparent),
                    center = c3,
                    radius = w * 0.68f
                ),
                radius = w * 0.68f,
                center = c3
            )
        }
        content()
    }
}

@Composable
fun GlassStudioCard(
    modifier: Modifier = Modifier,
    highlightBorder: Boolean = false,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalPocketColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null) 0.975f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "card_scale"
    )

    val shape = RoundedCornerShape(24.dp)
    val border = if (highlightBorder) {
        BorderStroke(1.3.dp, colors.borderBrush)
    } else {
        BorderStroke(1.dp, colors.glassBorder.copy(alpha = 0.65f))
    }

    Surface(
        modifier = modifier
            .scale(scale)
            .clip(shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick
                    )
                } else {
                    Modifier
                }
            ),
        shape = shape,
        color = colors.glassCard.copy(alpha = if (colors.isDark) 0.88f else 0.96f),
        border = border,
        tonalElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun GradientPillButton(
    text: String,
    icon: ImageVector? = null,
    isHardwareAccent: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 54.dp
) {
    val colors = LocalPocketColors.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.96f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "btn_scale"
    )

    val brush = if (isHardwareAccent) colors.hardwareBrush else colors.primaryBrush
    val shape = RoundedCornerShape(20.dp)

    Box(
        modifier = modifier
            .scale(scale)
            .height(height)
            .clip(shape)
            .background(
                brush = if (enabled) brush else Brush.linearGradient(
                    listOf(colors.glassCardAlt, colors.glassCardAlt)
                )
            )
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 20.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) Color.White else colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun MorphingEngineToggle(
    selectedEngine: CompressionEngine,
    onSelect: (CompressionEngine) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalPocketColors.current
    val strings = LocalAppStrings.current
    val haptic = LocalHapticFeedback.current
    val isSw = selectedEngine == CompressionEngine.SOFTWARE_FFMPEG

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(colors.glassCardAlt)
            .border(1.dp, colors.glassBorder, RoundedCornerShape(18.dp))
            .padding(4.dp)
    ) {
        val halfWidth = maxWidth / 2
        val thumbOffset by animateDpAsState(
            targetValue = if (isSw) 0.dp else halfWidth,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "engine_thumb"
        )

        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .width(halfWidth)
                .fillMaxHeight()
                .clip(RoundedCornerShape(14.dp))
                .background(if (isSw) colors.primaryBrush else colors.hardwareBrush)
        )

        Row(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelect(CompressionEngine.SOFTWARE_FFMPEG)
                    },
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.padding(horizontal = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = if (isSw) Color.White else colors.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = strings.engineSoftware,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSw) Color.White else colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelect(CompressionEngine.HARDWARE_MEDIACODEC)
                    },
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.padding(horizontal = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = if (!isSw) Color.White else colors.textSecondary,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = strings.engineHardware,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (!isSw) Color.White else colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun LiquidProgressRing(
    progressFraction: Float,
    isHardware: Boolean,
    modifier: Modifier = Modifier,
    ringSize: Dp = 220.dp
) {
    val colors = LocalPocketColors.current
    val smoothProgress by animateFloatAsState(
        targetValue = progressFraction.coerceIn(0f, 1f),
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "ring_progress"
    )

    val inf = rememberInfiniteTransition(label = "liquid_wave")
    val wavePhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )
    val glowPulse by inf.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_pulse"
    )

    val arcColors = if (isHardware) {
        listOf(colors.hardwareStart, colors.hardwareEnd, colors.gradientEnd, colors.hardwareStart)
    } else {
        listOf(colors.gradientStart, colors.gradientMid, colors.gradientEnd, colors.gradientStart)
    }

    Box(
        modifier = modifier.size(ringSize),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 13.dp.toPx()
            val inset = strokePx + 6.dp.toPx()
            val arcRectSize = Size(size.width - inset * 2, size.height - inset * 2)
            val topLeft = Offset(inset, inset)
            val center = Offset(size.width / 2f, size.height / 2f)
            val innerRadius = (size.minDimension / 2f) - inset - strokePx * 0.75f

            // Inner glass circle + rising dual sine-wave liquid
            val circlePath = Path().apply {
                addOval(
                    androidx.compose.ui.geometry.Rect(
                        center.x - innerRadius,
                        center.y - innerRadius,
                        center.x + innerRadius,
                        center.y + innerRadius
                    )
                )
            }
            drawCircle(
                color = colors.glassCardAlt.copy(alpha = 0.75f),
                radius = innerRadius,
                center = center
            )

            clipPath(circlePath) {
                val fillY = (center.y + innerRadius) - (innerRadius * 2f * smoothProgress)
                val waveAmp = (6.dp.toPx()) * (1f - smoothProgress * 0.5f)

                val wavePath = Path().apply {
                    moveTo(center.x - innerRadius, center.y + innerRadius)
                    var x = center.x - innerRadius
                    val endX = center.x + innerRadius
                    while (x <= endX) {
                        val normX = (x - (center.x - innerRadius)) / (innerRadius * 2f)
                        val y = fillY + sin(normX * 2f * PI + wavePhase).toFloat() * waveAmp
                        lineTo(x, y)
                        x += 4f
                    }
                    lineTo(endX, center.y + innerRadius)
                    close()
                }
                drawPath(
                    path = wavePath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            arcColors[0].copy(alpha = 0.36f),
                            arcColors[1].copy(alpha = 0.52f)
                        ),
                        startY = fillY,
                        endY = center.y + innerRadius
                    )
                )
            }

            // Track ring
            drawArc(
                color = colors.glassBorder.copy(alpha = 0.45f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcRectSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // Active glowing gradient arc
            val sweep = (smoothProgress * 360f).coerceAtLeast(if (smoothProgress > 0f) 6f else 0f)
            if (sweep > 0f) {
                drawArc(
                    brush = Brush.sweepGradient(colors = arcColors, center = center),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcRectSize,
                    alpha = glowPulse,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val pct = (smoothProgress * 100f).toInt().coerceIn(0, 100)
            AnimatedRollingText(
                text = "$pct%",
                style = MaterialTheme.typography.displaySmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 38.sp
                ),
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            EqualizerBars(isHardware = isHardware)
        }
    }
}

@Composable
private fun EqualizerBars(isHardware: Boolean) {
    val colors = LocalPocketColors.current
    val inf = rememberInfiniteTransition(label = "eq_bars")
    val barColor = if (isHardware) colors.hardwareStart else colors.gradientEnd
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier.height(16.dp)
    ) {
        val phases = listOf(0, 180, 360, 120, 280)
        phases.forEachIndexed { idx, delay ->
            val h by inf.animateFloat(
                initialValue = 0.25f,
                targetValue = 1.0f,
                animationSpec = infiniteRepeatable(
                    animation = tween(520 + idx * 70, delayMillis = delay, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "eq_$idx"
            )
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(14.dp * h)
                    .clip(CircleShape)
                    .background(barColor)
            )
        }
    }
}

@Composable
fun AnimatedRollingText(
    text: String,
    style: androidx.compose.ui.text.TextStyle,
    color: Color,
    modifier: Modifier = Modifier
) {
    AnimatedContent(
        targetState = text,
        transitionSpec = {
            (slideInVertically { it / 2 } + fadeIn(tween(180)))
                .togetherWith(slideOutVertically { -it / 2 } + fadeOut(tween(140)))
        },
        label = "rolling_text",
        modifier = modifier
    ) { value ->
        Text(text = value, style = style, color = color, maxLines = 1)
    }
}

@Composable
fun CelebrationBurstOverlay(modifier: Modifier = Modifier) {
    val colors = LocalPocketColors.current
    val progress = remember { androidx.compose.animation.core.Animatable(0f) }

    LaunchedEffect(Unit) {
        progress.animateTo(1f, animationSpec = tween(1600, easing = FastOutSlowInEasing))
    }

    val particles = remember {
        val rng = Random(42)
        List(28) { idx ->
            val angle = (idx / 28f) * 2f * PI.toFloat() + rng.nextFloat() * 0.2f
            val dist = 0.22f + rng.nextFloat() * 0.32f
            val size = 5f + rng.nextFloat() * 7f
            Triple(angle, dist, size)
        }
    }

    val palette = listOf(
        colors.gradientStart,
        colors.gradientMid,
        colors.gradientEnd,
        colors.success,
        colors.hardwareStart
    )

    val t = progress.value
    if (t < 0.99f) {
        Canvas(modifier = modifier.fillMaxSize()) {
            val origin = Offset(size.width / 2f, size.height * 0.20f)
            val maxR = size.minDimension
            particles.forEachIndexed { i, (angle, dist, pSize) ->
                val r = maxR * dist * t
                val x = origin.x + cos(angle) * r
                val y = origin.y + sin(angle) * r + (t * t * 90f)
                drawCircle(
                    color = palette[i % palette.size].copy(alpha = (1f - t).coerceIn(0f, 1f)),
                    radius = pSize * (1f - t * 0.4f),
                    center = Offset(x, y)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemePickerSheet(
    currentPalette: AppThemePalette,
    currentAppearance: AppAppearance,
    onSelectPalette: (AppThemePalette) -> Unit,
    onSelectAppearance: (AppAppearance) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalPocketColors.current
    val strings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.glassCard,
        contentColor = colors.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = strings.themeSheetTitle,
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = strings.appearanceTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AppAppearance.entries.forEach { mode ->
                        val selected = currentAppearance == mode
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectAppearance(mode) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) colors.gradientStart.copy(alpha = 0.22f) else colors.glassCardAlt,
                            border = BorderStroke(
                                1.2.dp,
                                if (selected) colors.gradientStart else colors.glassBorder
                            )
                        ) {
                            Text(
                                text = strings.appearanceNames[mode] ?: mode.name,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) colors.gradientStart else colors.textPrimary,
                                modifier = Modifier.padding(vertical = 11.dp, horizontal = 8.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = strings.paletteTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary
                )
                AppThemePalette.entries.forEach { pal ->
                    val selected = currentPalette == pal
                    val swatchColors = when (pal) {
                        AppThemePalette.AURORA -> listOf(Color(0xFF8B5CF6), Color(0xFFEC4899), Color(0xFF06B6D4))
                        AppThemePalette.SUNSET -> listOf(Color(0xFFFF5E62), Color(0xFFFF9966), Color(0xFFA855F7))
                        AppThemePalette.EMERALD -> listOf(Color(0xFF10B981), Color(0xFF14B8A6), Color(0xFF84CC16))
                        AppThemePalette.DYNAMIC -> listOf(colors.gradientStart, colors.gradientMid, colors.gradientEnd)
                    }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelectPalette(pal) },
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) colors.gradientStart.copy(alpha = 0.16f) else colors.glassCardAlt,
                        border = BorderStroke(
                            1.2.dp,
                            if (selected) colors.gradientStart else colors.glassBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(swatchColors))
                                )
                                Text(
                                    text = strings.paletteNames[pal] ?: pal.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.textPrimary
                                )
                            }
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = colors.gradientStart,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
