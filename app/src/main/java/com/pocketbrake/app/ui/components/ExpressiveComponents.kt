package com.pocketbrake.app.ui.components

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.LruCache
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketbrake.app.R
import com.pocketbrake.app.model.AppIconStyle
import com.pocketbrake.app.model.CutRange
import com.pocketbrake.app.ui.i18n.LocalAppStrings
import androidx.compose.ui.res.painterResource
import com.pocketbrake.app.ui.theme.LocalAppIconStyle
import com.pocketbrake.app.ui.theme.LocalMinabColors
import com.pocketbrake.app.ui.theme.MinabMono
import com.pocketbrake.app.ui.theme.MinabMotion
import com.pocketbrake.app.ui.theme.MinabRadius
import com.pocketbrake.app.ui.theme.rememberReducedMotion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun MinabBrandMark(
    modifier: Modifier = Modifier,
    containerSize: Dp = 36.dp
) {
    val iconStyle = LocalAppIconStyle.current
    val resId = if (iconStyle == AppIconStyle.CLASSIC_BIRD) R.drawable.ic_minab_bird_classic else R.drawable.ic_minab_bird
    Image(
        painter = painterResource(id = resId),
        contentDescription = "Minab Video Compressor",
        contentScale = ContentScale.Fit,
        modifier = modifier.size(containerSize)
    )
}

@Composable
fun SectionOverline(
    text: String,
    modifier: Modifier = Modifier,
    trailing: String? = null,
    trailingColor: Color? = null
) {
    val colors = LocalMinabColors.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = colors.inkSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (!trailing.isNullOrBlank()) {
            Text(
                text = trailing,
                style = MinabMono.bodySmall,
                color = trailingColor ?: colors.inkSecondary,
                maxLines = 1
            )
        }
    }
}

private object ThumbnailMemoryCache {
    val cache = LruCache<String, Bitmap>(24)
}

@Composable
fun rememberVideoThumbnail(
    primaryUri: String,
    fallbackUri: String? = null
): Bitmap? {
    val context = LocalContext.current
    val cacheKey = remember(primaryUri, fallbackUri) { "$primaryUri|$fallbackUri" }
    val thumb by produceState<Bitmap?>(
        initialValue = ThumbnailMemoryCache.cache.get(cacheKey),
        key1 = cacheKey
    ) {
        if (value != null) return@produceState
        val decoded = withContext(Dispatchers.IO) {
            val candidates = listOfNotNull(
                primaryUri.takeIf { it.isNotBlank() },
                fallbackUri?.takeIf { it.isNotBlank() && it != primaryUri }
            )
            var result: Bitmap? = null
            for (uriStr in candidates) {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(context, Uri.parse(uriStr))
                    val durMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                        ?.toLongOrNull() ?: 0L
                    val timeUs = ((durMs.coerceAtLeast(1000L) * 1000L) * 0.25f).toLong()
                    val raw = retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                        ?: retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    if (raw != null) {
                        val minSide = minOf(raw.width, raw.height).coerceAtLeast(1)
                        val x = ((raw.width - minSide) / 2).coerceAtLeast(0)
                        val y = ((raw.height - minSide) / 2).coerceAtLeast(0)
                        val square = if (raw.width == minSide && raw.height == minSide) {
                            raw
                        } else {
                            Bitmap.createBitmap(raw, x, y, minSide, minSide).also {
                                if (it != raw) raw.recycle()
                            }
                        }
                        result = if (square.width != 160 || square.height != 160) {
                            Bitmap.createScaledBitmap(square, 160, 160, true).also {
                                if (it != square) square.recycle()
                            }
                        } else {
                            square
                        }
                        break
                    }
                } catch (_: Throwable) {
                    // Fallback to next URI candidate cleanly
                } finally {
                    runCatching { retriever.release() }
                }
            }
            result
        }
        if (decoded != null) {
            ThumbnailMemoryCache.cache.put(cacheKey, decoded)
            value = decoded
        }
    }
    return thumb
}

@Composable
fun MinabCanvas(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val colors = LocalMinabColors.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        content()
    }
}

@Composable
fun EditorialCard(
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalMinabColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null) 0.985f else 1f,
        animationSpec = MinabMotion.SpringSnappy,
        label = "ed_card_scale"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) colors.accent else colors.border,
        animationSpec = tween(MinabMotion.MEDIUM),
        label = "ed_card_border"
    )
    val shape = RoundedCornerShape(MinabRadius.Card)

    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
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
        color = colors.surface,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
        shadowElevation = 0.dp
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun EditorialPrimaryButton(
    text: String,
    icon: ImageVector? = null,
    accentOverride: Color? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 52.dp
) {
    val colors = LocalMinabColors.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.975f else 1f,
        animationSpec = MinabMotion.SpringSnappy,
        label = "ed_primary_scale"
    )

    val fillColor = if (enabled) (accentOverride ?: colors.accent) else colors.surfaceSubtle
    val shape = RoundedCornerShape(MinabRadius.Card)

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .height(height)
            .clip(shape)
            .background(fillColor)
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
            modifier = Modifier.padding(horizontal = 18.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) Color.White else colors.inkMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) Color.White else colors.inkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun EditorialSecondaryButton(
    text: String,
    icon: ImageVector? = null,
    textColor: Color? = null,
    borderColor: Color? = null,
    containerColor: Color? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 48.dp
) {
    val colors = LocalMinabColors.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.98f else 1f,
        animationSpec = MinabMotion.SpringSnappy,
        label = "ed_sec_scale"
    )
    val shape = RoundedCornerShape(MinabRadius.Card)

    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .height(height)
            .clip(shape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        shape = shape,
        color = containerColor ?: colors.surfaceSubtle,
        border = BorderStroke(1.dp, borderColor ?: colors.border)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 14.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) (textColor ?: colors.ink) else colors.inkMuted,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) (textColor ?: colors.ink) else colors.inkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun BreathingDropZone(
    title: String,
    subtitle: String,
    batchLabel: String,
    onPickSingle: () -> Unit,
    onPickBatch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalMinabColors.current
    val haptic = LocalHapticFeedback.current
    val reducedMotion = rememberReducedMotion()

    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.985f else 1f,
        animationSpec = MinabMotion.SpringSnappy,
        label = "dropzone_press"
    )

    val breathScale = if (reducedMotion) {
        1f
    } else {
        val inf = rememberInfiniteTransition(label = "drop_breath")
        val v by inf.animateFloat(
            initialValue = 1f,
            targetValue = 1.038f,
            animationSpec = infiniteRepeatable(
                animation = tween(3200, easing = MinabMotion.EaseInOut),
                repeatMode = RepeatMode.Reverse
            ),
            label = "aperture_breath"
        )
        v
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                }
                .clip(RoundedCornerShape(MinabRadius.Card))
                .background(colors.surface)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null
                ) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onPickSingle()
                }
        ) {
            // Dashed viewfinder border + crisp corner marks
            Canvas(modifier = Modifier.matchParentSize()) {
                val r = MinabRadius.Card.toPx()
                val strokePx = 1.2.dp.toPx()
                drawRoundRect(
                    color = colors.borderStrong,
                    topLeft = Offset(strokePx / 2, strokePx / 2),
                    size = Size(size.width - strokePx, size.height - strokePx),
                    cornerRadius = CornerRadius(r, r),
                    style = Stroke(
                        width = strokePx,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                    )
                )

                // Viewfinder corner brackets in accent
                val bLen = 14.dp.toPx()
                val pad = 8.dp.toPx()
                val bStroke = 1.75.dp.toPx()
                val cornerColor = colors.accent.copy(alpha = 0.78f)
                // Top-left
                drawLine(cornerColor, Offset(pad, pad + bLen), Offset(pad, pad), bStroke, StrokeCap.Round)
                drawLine(cornerColor, Offset(pad, pad), Offset(pad + bLen, pad), bStroke, StrokeCap.Round)
                // Top-right
                drawLine(cornerColor, Offset(size.width - pad - bLen, pad), Offset(size.width - pad, pad), bStroke, StrokeCap.Round)
                drawLine(cornerColor, Offset(size.width - pad, pad), Offset(size.width - pad, pad + bLen), bStroke, StrokeCap.Round)
                // Bottom-left
                drawLine(cornerColor, Offset(pad, size.height - pad - bLen), Offset(pad, size.height - pad), bStroke, StrokeCap.Round)
                drawLine(cornerColor, Offset(pad, size.height - pad), Offset(pad + bLen, size.height - pad), bStroke, StrokeCap.Round)
                // Bottom-right
                drawLine(cornerColor, Offset(size.width - pad - bLen, size.height - pad), Offset(size.width - pad, size.height - pad), bStroke, StrokeCap.Round)
                drawLine(cornerColor, Offset(size.width - pad, size.height - pad - bLen), Offset(size.width - pad, size.height - pad), bStroke, StrokeCap.Round)
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Custom 1.75dp stroke aperture emblem
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .graphicsLayer {
                            scaleX = breathScale
                            scaleY = breathScale
                        }
                        .clip(RoundedCornerShape(MinabRadius.Control))
                        .background(colors.accentSoft)
                        .border(1.dp, colors.accent.copy(alpha = 0.3f), RoundedCornerShape(MinabRadius.Control)),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(28.dp)) {
                        val s = 1.75.dp.toPx()
                        val w = size.width
                        val h = size.height
                        // Film frame
                        drawRoundRect(
                            color = colors.accent,
                            topLeft = Offset(w * 0.14f, h * 0.18f),
                            size = Size(w * 0.72f, h * 0.64f),
                            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                            style = Stroke(width = s, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                        // Play mark inside
                        val tri = Path().apply {
                            moveTo(w * 0.43f, h * 0.36f)
                            lineTo(w * 0.63f, h * 0.50f)
                            lineTo(w * 0.43f, h * 0.64f)
                            close()
                        }
                        drawPath(tri, color = colors.accent)
                    }
                }

                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.ink,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Separate >=48dp touch target for batch queue
        EditorialSecondaryButton(
            text = batchLabel,
            icon = Icons.Rounded.LibraryAdd,
            textColor = colors.inkSecondary,
            containerColor = colors.surface,
            borderColor = colors.border,
            onClick = onPickBatch,
            modifier = Modifier.fillMaxWidth(),
            height = 48.dp
        )
    }
}

data class SegmentOption<T>(
    val value: T,
    val label: String,
    val icon: ImageVector? = null,
    val activeTint: Color? = null
)

@Composable
fun <T> EditorialSegmentedControl(
    options: List<SegmentOption<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    useAccentFill: Boolean = true,
    height: Dp = 42.dp,
    compact: Boolean = false
) {
    if (options.isEmpty()) return
    val colors = LocalMinabColors.current
    val haptic = LocalHapticFeedback.current
    val selectedIndex = options.indexOfFirst { it.value == selected }.coerceAtLeast(0)

    val thumbColor by animateColorAsState(
        targetValue = if (useAccentFill) {
            options[selectedIndex].activeTint ?: colors.accent
        } else {
            colors.surface
        },
        animationSpec = tween(MinabMotion.MEDIUM),
        label = "ed_seg_color"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(MinabRadius.Control))
            .background(colors.surfaceSubtle)
            .border(1.dp, colors.border, RoundedCornerShape(MinabRadius.Control))
            .padding(3.dp)
    ) {
        val segWidth = maxWidth / options.size
        val thumbOffset by animateDpAsState(
            targetValue = segWidth * selectedIndex,
            animationSpec = MinabMotion.SpringSettleDp,
            label = "ed_seg_offset"
        )

        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .width(segWidth)
                .fillMaxHeight()
                .clip(RoundedCornerShape(6.dp))
                .background(thumbColor)
                .then(
                    if (!useAccentFill) {
                        Modifier.border(1.dp, colors.borderStrong, RoundedCornerShape(6.dp))
                    } else {
                        Modifier
                    }
                )
        )

        Row(modifier = Modifier.fillMaxSize()) {
            options.forEachIndexed { idx, opt ->
                val isSelected = idx == selectedIndex
                val contentColor = when {
                    isSelected && useAccentFill -> Color.White
                    isSelected -> colors.ink
                    else -> colors.inkSecondary
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            if (!isSelected) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(opt.value)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 5.dp),
                        modifier = Modifier.padding(horizontal = if (compact) 2.dp else 6.dp)
                    ) {
                        if (opt.icon != null) {
                            Icon(
                                imageVector = opt.icon,
                                contentDescription = null,
                                tint = contentColor,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = opt.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = if (compact) 11.sp else 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = contentColor,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Clip
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TactileChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 36.dp
) {
    val colors = LocalMinabColors.current
    val haptic = LocalHapticFeedback.current
    val bg by animateColorAsState(
        targetValue = if (selected) colors.accent else colors.surfaceSubtle,
        animationSpec = tween(MinabMotion.FAST),
        label = "chip_bg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) Color.White else colors.ink,
        animationSpec = tween(MinabMotion.FAST),
        label = "chip_fg"
    )
    val border by animateColorAsState(
        targetValue = if (selected) colors.accent else colors.border,
        animationSpec = tween(MinabMotion.FAST),
        label = "chip_border"
    )

    Box(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(MinabRadius.Control))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(MinabRadius.Control))
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun EditorialSkeletonBlock(
    modifier: Modifier = Modifier,
    height: Dp = 56.dp,
    cornerRadius: Dp = MinabRadius.Card
) {
    val colors = LocalMinabColors.current
    val reducedMotion = rememberReducedMotion()
    val alpha = if (reducedMotion) {
        0.65f
    } else {
        val inf = rememberInfiniteTransition(label = "skeleton_pulse")
        val a by inf.animateFloat(
            initialValue = 0.42f,
            targetValue = 0.85f,
            animationSpec = infiniteRepeatable(
                animation = tween(950, easing = MinabMotion.EaseInOut),
                repeatMode = RepeatMode.Reverse
            ),
            label = "skeleton_alpha"
        )
        a
    }
    Box(
        modifier = modifier
            .height(height)
            .graphicsLayer { this.alpha = alpha }
            .clip(RoundedCornerShape(cornerRadius))
            .background(colors.surfaceSubtle)
    )
}

@Composable
fun CompressionApertureCanvas(
    progressFraction: Float,
    currentFps: Float,
    isHardware: Boolean,
    statusLabel: String,
    etaText: String,
    modifier: Modifier = Modifier,
    ringSize: Dp = 204.dp,
    showBrandIcon: Boolean = false
) {
    val colors = LocalMinabColors.current
    val reducedMotion = rememberReducedMotion()

    val smoothProgress by animateFloatAsState(
        targetValue = progressFraction.coerceIn(0f, 1f),
        animationSpec = tween(MinabMotion.MEDIUM, easing = MinabMotion.EaseOutExpo),
        label = "aperture_progress"
    )
    val arcColor = if (isHardware) colors.hardwareAccent else colors.accent

    val orbitAngle: Float
    val pulseFactor: Float
    if (reducedMotion) {
        orbitAngle = 0f
        pulseFactor = 1f
    } else {
        val inf = rememberInfiniteTransition(label = "aperture_live")
        val rot by inf.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(14000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "aperture_rot"
        )
        val pulse by inf.animateFloat(
            initialValue = 0.96f,
            targetValue = 1.04f,
            animationSpec = infiniteRepeatable(
                animation = tween(1400, easing = MinabMotion.EaseInOut),
                repeatMode = RepeatMode.Reverse
            ),
            label = "aperture_pulse"
        )
        orbitAngle = rot
        pulseFactor = if (currentFps > 0f || smoothProgress > 0f) pulse else 1f
    }

    Box(
        modifier = modifier.size(ringSize),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerR = size.minDimension / 2f - 4.dp.toPx()

            // Outer hairline gauge ticks (24 ticks)
            val tickCount = 24
            for (i in 0 until tickCount) {
                val frac = i.toFloat() / tickCount
                val angleRad = (-90.0 + frac * 360.0) * (PI / 180.0)
                val activeTick = frac <= smoothProgress && smoothProgress > 0f
                val innerTickR = outerR - if (i % 6 == 0) 7.dp.toPx() else 4.dp.toPx()
                val start = Offset(
                    center.x + (cos(angleRad) * innerTickR).toFloat(),
                    center.y + (sin(angleRad) * innerTickR).toFloat()
                )
                val end = Offset(
                    center.x + (cos(angleRad) * outerR).toFloat(),
                    center.y + (sin(angleRad) * outerR).toFloat()
                )
                drawLine(
                    color = if (activeTick) arcColor else colors.borderStrong,
                    start = start,
                    end = end,
                    strokeWidth = if (i % 6 == 0) 1.5.dp.toPx() else 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Main progress track + sweeping arc
            val strokePx = 7.dp.toPx()
            val arcInset = 13.dp.toPx()
            val arcSize = Size(size.width - arcInset * 2, size.height - arcInset * 2)
            val arcTopLeft = Offset(arcInset, arcInset)

            drawCircle(
                color = colors.canvas,
                radius = (size.minDimension / 2f) - arcInset - strokePx * 0.65f,
                center = center
            )

            drawArc(
                color = colors.border,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            val sweep = (smoothProgress * 360f).coerceAtLeast(if (smoothProgress > 0f) 4f else 0f)
            if (sweep > 0f) {
                drawArc(
                    color = arcColor,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }

            // Inner rotating aperture ring reacting to progress
            val innerRingR = ((size.minDimension / 2f) - arcInset - strokePx - 6.dp.toPx()) * pulseFactor
            if (innerRingR > 16f) {
                rotate(degrees = orbitAngle, pivot = center) {
                    drawCircle(
                        color = arcColor.copy(alpha = 0.25f),
                        radius = innerRingR,
                        center = center,
                        style = Stroke(
                            width = 1.25.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                        )
                    )
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            val pct = (smoothProgress * 100f).toInt().coerceIn(0, 100)
            Text(
                text = ltrIsolate("$pct%"),
                style = MinabMono.displayHero.copy(
                    fontSize = 27.sp,
                    lineHeight = 30.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = colors.ink,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (showBrandIcon) {
                    MinabBrandMark(containerSize = 15.dp)
                }
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.5.sp,
                        lineHeight = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = arcColor
                )
            }
            if (etaText.isNotBlank()) {
                Text(
                    text = etaText,
                    style = MinabMono.bodySmall.copy(fontSize = 10.5.sp, lineHeight = 13.sp),
                    color = colors.inkSecondary
                )
            }
        }
    }
}

@Composable
fun CheckmarkDrawIcon(
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    val reducedMotion = rememberReducedMotion()
    val drawProgress = remember { Animatable(if (reducedMotion) 1f else 0f) }

    LaunchedEffect(Unit) {
        if (!reducedMotion) {
            drawProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 420, easing = MinabMotion.EaseOutExpo)
            )
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.35f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size * 0.52f)) {
            val w = this.size.width
            val h = this.size.height
            val checkPath = Path().apply {
                moveTo(w * 0.18f, h * 0.52f)
                lineTo(w * 0.42f, h * 0.76f)
                lineTo(w * 0.84f, h * 0.28f)
            }
            val measure = PathMeasure()
            measure.setPath(checkPath, false)
            val dst = Path()
            measure.getSegment(0f, measure.length * drawProgress.value, dst, true)
            drawPath(
                path = dst,
                color = color,
                style = Stroke(
                    width = 2.4.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
    }
}

@Composable
fun BeforeAfterSplitSlider(
    originalBitmap: Bitmap,
    compressedBitmap: Bitmap,
    originalLabel: String,
    compressedLabel: String,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 0.dp
) {
    val colors = LocalMinabColors.current
    var splitFraction by remember { mutableFloatStateOf(0.5f) }
    var zoomed by remember(originalBitmap, compressedBitmap) { mutableStateOf(false) }

    val zoomScale by animateFloatAsState(
        targetValue = if (zoomed) 2f else 1f,
        animationSpec = tween(MinabMotion.MEDIUM, easing = MinabMotion.EaseOutExpo),
        label = "split_zoom"
    )
    val origAlpha by animateFloatAsState(
        targetValue = if (splitFraction < 0.22f) 0f else 1f,
        animationSpec = tween(MinabMotion.FAST),
        label = "orig_label_alpha"
    )
    val compAlpha by animateFloatAsState(
        targetValue = if (splitFraction > 0.78f) 0f else 1f,
        animationSpec = tween(MinabMotion.FAST),
        label = "comp_label_alpha"
    )

    val aspectRatio = remember(originalBitmap) {
        (originalBitmap.width.toFloat() / originalBitmap.height.coerceAtLeast(1).toFloat())
            .coerceIn(0.85f, 1.78f)
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .aspectRatio(aspectRatio)
                .clip(RoundedCornerShape(cornerRadius))
                .background(Color(0xFF0A0B0D))
                .pointerInput(originalBitmap, compressedBitmap) {
                    detectTapGestures(
                        onDoubleTap = { zoomed = !zoomed }
                    )
                }
                .pointerInput(originalBitmap, compressedBitmap) {
                    detectHorizontalDragGestures { change, dragAmount ->
                        change.consume()
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        splitFraction = (splitFraction + dragAmount / w).coerceIn(0.05f, 0.95f)
                    }
                }
        ) {
            // Left / Base: Original frame
            Image(
                bitmap = originalBitmap.asImageBitmap(),
                contentDescription = originalLabel,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = zoomScale
                        scaleY = zoomScale
                    }
            )

            // Right / Clipped overlay: Compressed frame
            Image(
                bitmap = compressedBitmap.asImageBitmap(),
                contentDescription = compressedLabel,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        val splitX = size.width * splitFraction
                        clipRect(left = splitX) {
                            this@drawWithContent.drawContent()
                        }
                    }
                    .graphicsLayer {
                        scaleX = zoomScale
                        scaleY = zoomScale
                    }
            )

            // Divider line + grip handle
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val handleX = maxWidth * splitFraction
                Box(
                    modifier = Modifier
                        .offset(x = handleX - 1.dp)
                        .width(2.dp)
                        .fillMaxHeight()
                        .background(colors.accent)
                )
                Surface(
                    shape = CircleShape,
                    color = colors.accent,
                    border = BorderStroke(1.5.dp, Color.White),
                    modifier = Modifier
                        .offset(x = handleX - 16.dp, y = maxHeight / 2 - 16.dp)
                        .size(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.CompareArrows,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Corner mono labels (auto-fade when divider gets close)
            Surface(
                shape = RoundedCornerShape(MinabRadius.Micro),
                color = Color.Black.copy(alpha = 0.68f),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .graphicsLayer { alpha = origAlpha }
            ) {
                Text(
                    text = originalLabel,
                    style = MinabMono.bodySmall,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }

            Surface(
                shape = RoundedCornerShape(MinabRadius.Micro),
                color = Color.Black.copy(alpha = 0.68f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .graphicsLayer { alpha = compAlpha }
            ) {
                Text(
                    text = compressedLabel,
                    style = MinabMono.bodySmall,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }

            if (zoomed) {
                Surface(
                    shape = RoundedCornerShape(MinabRadius.Micro),
                    color = colors.accent.copy(alpha = 0.9f),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(10.dp)
                ) {
                    Text(
                        text = ltrIsolate("2× ZOOM"),
                        style = MinabMono.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun FilmstripTrimTimeline(
    frames: List<Bitmap>,
    totalMs: Long,
    trimStartMs: Long,
    trimEndMs: Long?,
    onTrimChanged: (Long, Long?) -> Unit,
    modifier: Modifier = Modifier,
    cutMiddleMode: Boolean = false,
    existingCutRanges: List<CutRange> = emptyList()
) {
    val colors = LocalMinabColors.current
    val strings = LocalAppStrings.current
    val safeTotalMs = totalMs.coerceAtLeast(2000L)
    val totalFloat = safeTotalMs.toFloat()
    val curStart = trimStartMs.toFloat().coerceIn(0f, totalFloat - 1000f)
    val curEnd = (trimEndMs?.toFloat() ?: totalFloat).coerceIn(curStart + 1000f, totalFloat)
    val startRatio = (curStart / totalFloat).coerceIn(0f, 1f)
    val endRatio = (curEnd / totalFloat).coerceIn(startRatio, 1f)
    val selColor = if (cutMiddleMode) colors.danger else colors.accent

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${strings.trimStart}: ${formatClockMs(curStart.toLong())}",
                style = MinabMono.bodySmall,
                color = colors.inkSecondary
            )
            Surface(
                shape = RoundedCornerShape(MinabRadius.Micro),
                color = if (cutMiddleMode) colors.danger.copy(alpha = 0.14f) else colors.accentSoft
            ) {
                Text(
                    text = if (cutMiddleMode) {
                        ltrIsolate("-${formatClockMs((curEnd - curStart).toLong())}")
                    } else {
                        "${strings.trimClipLen} ${formatClockMs((curEnd - curStart).toLong())}"
                    },
                    style = MinabMono.label,
                    color = selColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
            Text(
                text = "${strings.trimEnd}: ${formatClockMs(curEnd.toLong())}",
                style = MinabMono.bodySmall,
                color = colors.inkSecondary
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .clip(RoundedCornerShape(MinabRadius.Control))
                .background(colors.surfaceSubtle)
                .border(1.dp, colors.border, RoundedCornerShape(MinabRadius.Control))
        ) {
            if (frames.isNotEmpty()) {
                Row(modifier = Modifier.fillMaxSize()) {
                    frames.forEach { bmp ->
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                }
            }

            Canvas(modifier = Modifier.fillMaxSize()) {
                val leftX = size.width * startRatio
                val rightX = size.width * endRatio
                if (cutMiddleMode) {
                    existingCutRanges.forEach { cut ->
                        val cL = size.width * (cut.startMs / totalFloat).coerceIn(0f, 1f)
                        val cR = size.width * (cut.endMs / totalFloat).coerceIn(0f, 1f)
                        val cW = (cR - cL).coerceAtLeast(2f)
                        drawRect(colors.danger.copy(alpha = 0.58f), topLeft = Offset(cL, 0f), size = Size(cW, size.height))
                        drawRect(
                            color = colors.danger,
                            topLeft = Offset(cL, 1.dp.toPx()),
                            size = Size(cW, size.height - 2.dp.toPx()),
                            style = Stroke(width = 1.5.dp.toPx())
                        )
                    }
                    val selW = (rightX - leftX).coerceAtLeast(2f)
                    drawRect(colors.danger.copy(alpha = 0.34f), topLeft = Offset(leftX, 0f), size = Size(selW, size.height))
                    drawRect(
                        color = Color.White.copy(alpha = 0.9f),
                        topLeft = Offset(leftX, 1.dp.toPx()),
                        size = Size(selW, size.height - 2.dp.toPx()),
                        style = Stroke(width = 2.dp.toPx())
                    )
                } else {
                    val maskColor = Color.Black.copy(alpha = 0.62f)
                    if (leftX > 0f) {
                        drawRect(maskColor, topLeft = Offset.Zero, size = Size(leftX, size.height))
                    }
                    if (rightX < size.width) {
                        drawRect(maskColor, topLeft = Offset(rightX, 0f), size = Size(size.width - rightX, size.height))
                    }
                    val selW = (rightX - leftX).coerceAtLeast(2f)
                    drawRect(
                        color = colors.accent,
                        topLeft = Offset(leftX, 1.dp.toPx()),
                        size = Size(selW, size.height - 2.dp.toPx()),
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
            }
        }

        RangeSlider(
            value = curStart..curEnd,
            valueRange = 0f..totalFloat,
            onValueChange = { range ->
                val s = range.start.toLong().coerceAtLeast(0L)
                val e = range.endInclusive.toLong().coerceAtLeast(s + 1000L)
                val normalizedEnd = if (e >= safeTotalMs - 400L) null else e
                onTrimChanged(s, normalizedEnd)
            },
            colors = SliderDefaults.colors(
                thumbColor = selColor,
                activeTrackColor = selColor,
                inactiveTrackColor = colors.surfaceSubtle
            )
        )
    }
}

@Composable
fun ErrorShakeContainer(
    triggerKey: Any?,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val reducedMotion = rememberReducedMotion()
    val shakeX = remember { Animatable(0f) }

    LaunchedEffect(triggerKey) {
        if (!reducedMotion && triggerKey != null) {
            val offsets = listOf(-14f, 14f, -10f, 10f, -5f, 4f, 0f)
            offsets.forEach { target ->
                shakeX.animateTo(
                    targetValue = target,
                    animationSpec = tween(durationMillis = 45, easing = LinearEasing)
                )
            }
        }
    }

    Box(
        modifier = modifier.graphicsLayer {
            translationX = shakeX.value
        }
    ) {
        content()
    }
}

@Composable
fun MinabToastBanner(
    visible: Boolean,
    message: String,
    isError: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = LocalMinabColors.current
    val tone = if (isError) colors.danger else colors.success

    AnimatedVisibility(
        visible = visible && message.isNotBlank(),
        enter = fadeIn(tween(MinabMotion.MEDIUM)) + slideInVertically(
            animationSpec = tween(MinabMotion.MEDIUM, easing = MinabMotion.EaseOutExpo)
        ) { -it / 2 },
        exit = fadeOut(tween(MinabMotion.FAST)) + slideOutVertically { -it / 2 },
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(MinabRadius.Control),
            color = tone.copy(alpha = 0.13f),
            border = BorderStroke(1.dp, tone.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = tone,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
            )
        }
    }
}

@Composable
fun AnimatedRollingText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier
) {
    AnimatedContent(
        targetState = text,
        transitionSpec = {
            (slideInVertically(tween(130, easing = MinabMotion.EaseOutExpo)) { it / 3 } +
                fadeIn(tween(110)))
                .togetherWith(
                    slideOutVertically(tween(110)) { -it / 3 } +
                        fadeOut(tween(90))
                )
                .using(SizeTransform(clip = true))
        },
        label = "rolling_text",
        modifier = modifier.clipToBounds()
    ) { value ->
        Text(
            text = value,
            style = style,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

fun ltrIsolate(text: String): String = "\u2066$text\u2069"

fun formatSizeArrow(fromMb: Float, toMb: Float): String {
    val from = if (fromMb >= 100f) String.format(Locale.US, "%.0f MB", fromMb) else String.format(Locale.US, "%.1f MB", fromMb)
    val to = if (toMb >= 100f) String.format(Locale.US, "%.0f MB", toMb) else String.format(Locale.US, "%.1f MB", toMb)
    return ltrIsolate("$from → $to")
}

fun formatPercentDelta(percent: Int): String = ltrIsolate("-${percent.coerceAtLeast(0)}%")

fun formatFpsLabel(fps: Int): String = ltrIsolate("$fps fps")

fun formatBytesReadable(bytes: Long): String {
    val safe = bytes.coerceAtLeast(0L)
    val raw = when {
        safe == 0L -> "0 KB"
        safe < 1024L -> "< 1 KB"
        safe < 1024L * 1024L -> "${kotlin.math.round(safe / 1024f).toInt()} KB"
        safe >= 1024L * 1024L * 1024L -> String.format(Locale.US, "%.2f GB", safe / (1024f * 1024f * 1024f))
        else -> String.format(Locale.US, "%.1f MB", safe / (1024f * 1024f))
    }
    return ltrIsolate(raw)
}

fun formatMb(mb: Float): String {
    val raw = if (mb >= 100f) {
        String.format(Locale.US, "%.0f MB", mb)
    } else {
        String.format(Locale.US, "%.1f MB", mb)
    }
    return ltrIsolate(raw)
}

fun formatClockMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val m = totalSec / 60L
    val s = totalSec % 60L
    return ltrIsolate(String.format(Locale.US, "%02d:%02d", m, s))
}

fun formatEtaDuration(seconds: Int): String {
    val s = seconds.coerceAtLeast(0)
    val m = s / 60
    val rem = s % 60
    val raw = if (m > 0) "${m}m ${rem}s" else "${rem}s"
    return ltrIsolate(raw)
}

@Composable
fun TickedValueSlider(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    ticks: List<Float>,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    snapThresholdFraction: Float = 0.045f,
    enabled: Boolean = true
) {
    val colors = LocalMinabColors.current
    val minV = valueRange.start
    val maxV = valueRange.endInclusive
    val span = (maxV - minV).coerceAtLeast(0.001f)
    val clamped = value.coerceIn(minV, maxV)
    val visibleTicks = remember(ticks, minV, maxV) {
        ticks.filter { it >= minV && it <= maxV }.distinct()
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .padding(horizontal = 10.dp)
        ) {
            val cy = size.height / 2f
            visibleTicks.forEach { t ->
                val frac = ((t - minV) / span).coerceIn(0f, 1f)
                val x = size.width * frac
                val reached = t <= clamped + 0.001f
                drawCircle(
                    color = if (reached) colors.accent else colors.borderStrong,
                    radius = if (reached) 2.7.dp.toPx() else 2.2.dp.toPx(),
                    center = Offset(x, cy)
                )
            }
        }
        Slider(
            value = clamped,
            valueRange = valueRange,
            enabled = enabled,
            onValueChange = { raw ->
                val nearest = visibleTicks.minByOrNull { kotlin.math.abs(it - raw) }
                val snapped = if (nearest != null && kotlin.math.abs(nearest - raw) <= span * snapThresholdFraction) {
                    nearest
                } else {
                    raw
                }
                onValueChange(snapped.coerceIn(minV, maxV))
            },
            colors = SliderDefaults.colors(
                thumbColor = colors.accent,
                activeTrackColor = colors.accent.copy(alpha = 0.85f),
                inactiveTrackColor = colors.borderStrong.copy(alpha = 0.55f)
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun OutputFileNameDialog(
    initialBaseName: String,
    extension: String,
    title: String,
    hint: String,
    confirmLabel: String,
    cancelLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String?) -> Unit
) {
    val colors = LocalMinabColors.current
    var text by remember(initialBaseName) { mutableStateOf(initialBaseName) }
    val cleanExt = extension.trimStart('.').lowercase(Locale.US).ifBlank { "mp4" }

    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.ink
            )
        },
        text = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                androidx.compose.material3.OutlinedTextField(
                    value = text,
                    onValueChange = { raw ->
                        text = raw.replace(Regex("""[/\\:*?"<>|\r\n]"""), "").take(72)
                    },
                    placeholder = { Text(hint, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    singleLine = true,
                    trailingIcon = {
                        if (text.isNotEmpty()) {
                            androidx.compose.material3.IconButton(
                                onClick = { text = "" },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = null,
                                    tint = colors.inkMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(MinabRadius.Control),
                    color = colors.accentSoft,
                    border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = ltrIsolate(".$cleanExt"),
                        style = MinabMono.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.accent,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 10.dp)
                    )
                }
            }
        },
        confirmButton = {
            androidx.compose.material3.Button(
                onClick = { onConfirm(text.trim().takeIf { it.isNotBlank() }) },
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(MinabRadius.Control)
            ) {
                Text(confirmLabel, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            androidx.compose.material3.TextButton(onClick = onDismiss) {
                Text(cancelLabel, color = colors.inkSecondary)
            }
        }
    )
}

@Composable
fun ConfirmResetDialog(
    title: String,
    body: String,
    confirmLabel: String,
    cancelLabel: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val colors = LocalMinabColors.current
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.ink
            )
        },
        text = {
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inkSecondary
            )
        },
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = onConfirm) {
                Text(confirmLabel, color = colors.danger, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            androidx.compose.material3.TextButton(onClick = onDismiss) {
                Text(cancelLabel, color = colors.ink)
            }
        }
    )
}

@Composable
fun SleekUpdateProgressBar(
    fraction: Float,
    modifier: Modifier = Modifier,
    height: Dp = 7.dp
) {
    val isIndeterminate = fraction < 0f
    val clamped = if (isIndeterminate) 0.3f else fraction.coerceIn(0f, 1f)
    val animatedFrac by animateFloatAsState(
        targetValue = clamped,
        animationSpec = tween(durationMillis = 220, easing = MinabMotion.EaseOutExpo),
        label = "upd_prog_frac"
    )
    val inf = rememberInfiniteTransition(label = "upd_sheen")
    val sheenOffset by inf.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "upd_sheen_x"
    )
    val trackColor = Color(0xFF16A34A).copy(alpha = 0.16f)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
    ) {
        val r = CornerRadius(size.height / 2f, size.height / 2f)
        drawRoundRect(color = trackColor, cornerRadius = r)
        if (isIndeterminate) {
            val segW = size.width * 0.30f
            val x = (sheenOffset * size.width - segW / 2f).coerceIn(-segW, size.width)
            drawRoundRect(
                brush = androidx.compose.ui.graphics.Brush.horizontalGradient(
                    colors = listOf(Color(0xFF22C55E), Color(0xFF15803D)),
                    startX = x,
                    endX = x + segW
                ),
                topLeft = Offset(x, 0f),
                size = Size(segW, size.height),
                cornerRadius = r
            )
        } else {
            val fillW = (size.width * animatedFrac).coerceAtLeast(if (clamped > 0f) size.height else 0f)
            if (fillW > 0f) {
                drawRoundRect(
                    brush = androidx.compose.ui.graphics.Brush.horizontalGradient(
                        colors = listOf(Color(0xFF16A34A), Color(0xFF22C55E), Color(0xFF4ADE80)),
                        startX = 0f,
                        endX = fillW.coerceAtLeast(1f)
                    ),
                    size = Size(fillW, size.height),
                    cornerRadius = r
                )
                val sheenX = fillW * sheenOffset
                val sheenW = (fillW * 0.32f).coerceAtLeast(18f)
                clipRect(right = fillW) {
                    drawRoundRect(
                        brush = androidx.compose.ui.graphics.Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.40f), Color.Transparent),
                            startX = sheenX - sheenW / 2f,
                            endX = sheenX + sheenW / 2f
                        ),
                        size = Size(fillW, size.height),
                        cornerRadius = r
                    )
                }
            }
        }
    }
}
