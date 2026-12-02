package com.pocketbrake.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.InfiniteRepeatableSpec
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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

/**
 * Shared "Studio" components (v0.1.0 redesign).
 *
 * Public composable names and signatures are unchanged so existing screens
 * keep compiling; the rendering is gradient-led again: real gradient
 * buttons, a slow-drifting aurora background, a gradient progress ring,
 * and a theme picker with live palette swatches.
 */
@Composable
fun AuroraMeshBackground(
    isHardwareMode: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val colors = LocalPocketColors.current
    val transition = rememberInfiniteTransition(label = "aurora")
    val drift1 by transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(16000), RepeatMode.Reverse),
        label = "drift1"
    )
    val drift2 by transition.animateFloat(
        initialValue = 1f, targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(21000), RepeatMode.Reverse),
        label = "drift2"
    )
    val orbColors = listOf(colors.orbPrimary, colors.orbSecondary, colors.orbTertiary)
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.backgroundBase)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val alpha = if (colors.isDark) 0.10f else 0.07f
            drawCircle(
                color = orbColors[0].copy(alpha = alpha),
                radius = w * 0.55f,
                center = Offset(w * (0.15f + 0.25f * drift1), h * 0.06f)
            )
            drawCircle(
                color = orbColors[1].copy(alpha = alpha),
                radius = w * 0.48f,
                center = Offset(w * (0.85f - 0.2f * drift2), h * (0.35f + 0.1f * drift1))
            )
            drawCircle(
                color = orbColors[2].copy(alpha = alpha * 0.8f),
                radius = w * 0.42f,
                center = Offset(w * (0.3f + 0.3f * drift2), h * 0.85f)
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
    val shape = RoundedCornerShape(20.dp)
    val border = if (highlightBorder) {
        BorderStroke(1.dp, colors.gradientStart.copy(alpha = 0.6f))
    } else {
        BorderStroke(1.dp, colors.glassBorder)
    }

    Surface(
        modifier = modifier
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = colors.glassCard,
        border = border,
        tonalElevation = 0.dp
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
        targetValue = if (pressed && enabled) 0.97f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "btn_scale"
    )
    val shape = RoundedCornerShape(16.dp)
    val brush = if (isHardwareAccent) colors.hardwareBrush else colors.primaryBrush

    Box(
        modifier = modifier
            .scale(scale)
            .height(height)
            .clip(shape)
            .background(if (enabled) brush else SolidColor(colors.glassCardAlt))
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
            .height(52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.glassCardAlt)
            .border(1.dp, colors.glassBorder, RoundedCornerShape(14.dp))
            .padding(4.dp)
    ) {
        val halfWidth = maxWidth / 2
        val thumbOffset by animateDpAsState(
            targetValue = if (isSw) 0.dp else halfWidth,
            animationSpec = tween(200, easing = FastOutSlowInEasing),
            label = "engine_thumb"
        )

        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .width(halfWidth)
                .fillMaxHeight()
                .clip(RoundedCornerShape(10.dp))
                .background(if (isSw) colors.primaryBrush else colors.hardwareBrush)
        )

        Row(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(10.dp))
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
                    .clip(RoundedCornerShape(10.dp))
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
    val brush = if (isHardware) colors.hardwareBrush else colors.primaryBrush

    Box(
        modifier = modifier.size(ringSize),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 8.dp.toPx()
            val inset = strokePx / 2f + 2.dp.toPx()
            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
            val topLeft = Offset(inset, inset)

            drawArc(
                color = colors.glassBorder,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            val sweep = (smoothProgress * 360f).coerceAtLeast(if (smoothProgress > 0f) 4f else 0f)
            if (sweep > 0f) {
                drawArc(
                    brush = brush,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }

        val pct = (smoothProgress * 100f).toInt().coerceIn(0, 100)
        Text(
            text = "$pct%",
            style = MaterialTheme.typography.displaySmall.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = 34.sp
            ),
            color = colors.textPrimary
        )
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
    // Kept (no-op) so the call site signature stays valid.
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
                            color = if (selected) colors.gradientStart.copy(alpha = 0.12f) else colors.glassCardAlt,
                            border = BorderStroke(
                                1.dp,
                                if (selected) colors.gradientStart else colors.glassBorder
                            )
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(vertical = 11.dp, horizontal = 8.dp)
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = colors.gradientStart,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = strings.appearanceNames[mode] ?: mode.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) colors.gradientStart else colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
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
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AppThemePalette.entries.forEach { pal ->
                        val selected = currentPalette == pal
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectPalette(pal) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) colors.gradientStart.copy(alpha = 0.12f) else colors.glassCardAlt,
                            border = BorderStroke(
                                1.dp,
                                if (selected) colors.gradientStart else colors.glassBorder
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 11.dp, horizontal = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                PaletteDot(palette = pal)
                                Text(
                                    text = strings.paletteNames[pal] ?: pal.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) colors.gradientStart else colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

@Composable
fun PaletteDot(palette: AppThemePalette, modifier: Modifier = Modifier) {
    val brush = when (palette) {
        AppThemePalette.AURORA -> androidx.compose.ui.graphics.Brush.linearGradient(
            listOf(Color(0xFF8B5CF6), Color(0xFF22D3EE))
        )
        AppThemePalette.SUNSET -> androidx.compose.ui.graphics.Brush.linearGradient(
            listOf(Color(0xFFF59E0B), Color(0xFFF43F5E))
        )
        AppThemePalette.EMERALD -> androidx.compose.ui.graphics.Brush.linearGradient(
            listOf(Color(0xFF10B981), Color(0xFF22D3EE))
        )
        AppThemePalette.DYNAMIC -> androidx.compose.ui.graphics.Brush.linearGradient(
            listOf(Color(0xFF7C4DFF), Color(0xFF00BCD4), Color(0xFFFF4081))
        )
    }
    Box(
        modifier = modifier
            .size(28.dp)
            .clip(androidx.compose.foundation.shape.CircleShape)
            .background(brush)
    )
}
