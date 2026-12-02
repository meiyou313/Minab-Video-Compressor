package com.pocketbrake.app.ui.screens

import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Preview
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.pocketbrake.app.engine.HandBrakeCommandBuilder
import com.pocketbrake.app.model.AudioMode
import com.pocketbrake.app.model.CompressionConfig
import com.pocketbrake.app.model.CompressionEngine
import com.pocketbrake.app.model.CompressionPreset
import com.pocketbrake.app.model.EncoderSpeed
import com.pocketbrake.app.model.OutputContainer
import com.pocketbrake.app.model.TargetFramerate
import com.pocketbrake.app.model.TargetResolution
import com.pocketbrake.app.model.VideoCodec
import com.pocketbrake.app.model.VideoInfo
import com.pocketbrake.app.ui.components.AnimatedRollingText
import com.pocketbrake.app.ui.components.EditorialCard
import com.pocketbrake.app.ui.components.EditorialPrimaryButton
import com.pocketbrake.app.ui.components.EditorialSecondaryButton
import com.pocketbrake.app.ui.components.EditorialSegmentedControl
import com.pocketbrake.app.ui.components.EditorialSkeletonBlock
import com.pocketbrake.app.ui.components.FilmstripTrimTimeline
import com.pocketbrake.app.ui.components.SegmentOption
import com.pocketbrake.app.ui.components.TactileChip
import com.pocketbrake.app.ui.components.formatClockMs
import com.pocketbrake.app.ui.components.formatEtaDuration
import com.pocketbrake.app.ui.components.formatMb
import com.pocketbrake.app.ui.i18n.LocalAppStrings
import com.pocketbrake.app.ui.theme.LocalMinabColors
import com.pocketbrake.app.ui.theme.MinabMono
import com.pocketbrake.app.ui.theme.MinabMotion
import com.pocketbrake.app.ui.theme.MinabRadius
import com.pocketbrake.app.ui.theme.MinabSpace
import java.io.File
import kotlin.math.roundToInt

sealed class Preview5sState {
    data object Hidden : Preview5sState()
    data object Loading : Preview5sState()
    data class Ready(val file: File, val sampleSizeMb: Float) : Preview5sState()
    data class Error(val message: String) : Preview5sState()
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudioScreen(
    videos: List<VideoInfo>,
    isProbing: Boolean,
    config: CompressionConfig,
    previewState: Preview5sState,
    onBack: () -> Unit,
    onUpdateConfig: (CompressionConfig) -> Unit,
    onSelectPreset: (CompressionPreset) -> Unit,
    onRun5sTest: () -> Unit,
    onDismiss5sTest: () -> Unit,
    onStartCompression: () -> Unit
) {
    val colors = LocalMinabColors.current
    val strings = LocalAppStrings.current
    val primaryVideo = videos.firstOrNull()

    var showTrim by remember { mutableStateOf(false) }
    var advExpanded by remember { mutableStateOf(false) }
    var isInlinePlaying by remember(primaryVideo?.uri) { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Minimal 56dp Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                IconButton(onClick = {
                    isInlinePlaying = false
                    onBack()
                }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = null,
                        tint = colors.ink
                    )
                }
                Text(
                    text = primaryVideo?.displayName ?: strings.studioTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            if (videos.size > 1) {
                Surface(
                    shape = RoundedCornerShape(MinabRadius.Control),
                    color = colors.accentSoft,
                    border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.35f)),
                    modifier = Modifier.padding(end = 8.dp)
                ) {
                    Text(
                        text = strings.queueCountLabel(videos.size),
                        style = MinabMono.bodySmall,
                        color = colors.accent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Smooth morph from probing skeleton into loaded file card
        AnimatedContent(
            targetState = isProbing || primaryVideo == null,
            transitionSpec = {
                fadeIn(tween(MinabMotion.STANDARD, easing = MinabMotion.EaseOutExpo))
                    .togetherWith(fadeOut(tween(MinabMotion.FAST)))
            },
            label = "studio_probe_morph",
            modifier = Modifier.weight(1f)
        ) { loading ->
            if (loading || primaryVideo == null) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = MinabSpace.Lg, vertical = MinabSpace.Sm),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    EditorialSkeletonBlock(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f),
                        height = 200.dp,
                        cornerRadius = MinabRadius.Card
                    )
                    EditorialSkeletonBlock(modifier = Modifier.fillMaxWidth(), height = 84.dp)
                    EditorialSkeletonBlock(modifier = Modifier.fillMaxWidth(), height = 52.dp)
                    Text(
                        text = strings.probingVideo,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary
                    )
                }
            } else {
                val estimate = remember(primaryVideo, config) {
                    HandBrakeCommandBuilder.estimate(primaryVideo, config)
                }
                val isHw = config.engine == CompressionEngine.HARDWARE_MEDIACODEC &&
                    config.container == OutputContainer.MP4

                Column(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = MinabSpace.Lg, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Video File Card (16:9 thumbnail + inline playback + metadata + expandable Trim)
                        item {
                            EditorialCard(contentPadding = PaddingValues(0.dp)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(16f / 9f)
                                        .background(Color.Black)
                                ) {
                                    if (isInlinePlaying && primaryVideo.uri != null) {
                                        val context = LocalContext.current
                                        val inlineExo = remember(primaryVideo.uri) {
                                            ExoPlayer.Builder(context).build().apply {
                                                setMediaItem(MediaItem.fromUri(primaryVideo.uri))
                                                repeatMode = ExoPlayer.REPEAT_MODE_ONE
                                                prepare()
                                                playWhenReady = true
                                            }
                                        }
                                        DisposableEffect(inlineExo) {
                                            onDispose { inlineExo.release() }
                                        }
                                        AndroidView(
                                            factory = { ctx ->
                                                PlayerView(ctx).apply {
                                                    player = inlineExo
                                                    useController = true
                                                    layoutParams = FrameLayout.LayoutParams(
                                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                                        ViewGroup.LayoutParams.MATCH_PARENT
                                                    )
                                                }
                                            },
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        if (primaryVideo.thumbnail != null) {
                                            Image(
                                                bitmap = primaryVideo.thumbnail.asImageBitmap(),
                                                contentDescription = null,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier.fillMaxSize(),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Movie,
                                                    contentDescription = null,
                                                    tint = Color.White.copy(alpha = 0.35f),
                                                    modifier = Modifier.size(40.dp)
                                                )
                                            }
                                        }

                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(
                                                    Brush.verticalGradient(
                                                        colors = listOf(
                                                            Color.Black.copy(alpha = 0.14f),
                                                            Color.Transparent,
                                                            Color.Black.copy(alpha = 0.56f)
                                                        )
                                                    )
                                                )
                                        )

                                        if (primaryVideo.uri != null) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.Center)
                                                    .size(52.dp)
                                                    .clip(CircleShape)
                                                    .background(Color.Black.copy(alpha = 0.56f))
                                                    .border(1.dp, Color.White.copy(alpha = 0.36f), CircleShape)
                                                    .clickable { isInlinePlaying = true },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.PlayArrow,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(28.dp)
                                                )
                                            }
                                        }
                                    }

                                    // Corner mono badges
                                    Row(
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        StudioMonoBadge("${primaryVideo.resolutionBadge} · ${primaryVideo.fps.roundToInt()}fps")
                                        StudioMonoBadge(formatMb(estimate.effectiveSourceMb))
                                    }

                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(10.dp)
                                    ) {
                                        StudioMonoBadge(formatClockMs(primaryVideo.durationMs))
                                    }

                                    val trimActive = showTrim || config.trimStartMs > 0L || config.trimEndMs != null
                                    Surface(
                                        shape = RoundedCornerShape(MinabRadius.Control),
                                        color = if (trimActive) colors.accent else Color.Black.copy(alpha = 0.65f),
                                        border = BorderStroke(
                                            1.dp,
                                            if (trimActive) colors.accent else Color.White.copy(alpha = 0.25f)
                                        ),
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(10.dp)
                                            .clip(RoundedCornerShape(MinabRadius.Control))
                                            .clickable { showTrim = !showTrim }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ContentCut,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = strings.trimLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White
                                            )
                                        }
                                    }
                                }

                                AnimatedVisibility(
                                    visible = showTrim,
                                    enter = fadeIn(tween(MinabMotion.MEDIUM)) + expandVertically(
                                        animationSpec = tween(MinabMotion.STANDARD, easing = MinabMotion.EaseOutExpo)
                                    ),
                                    exit = fadeOut(tween(MinabMotion.FAST)) + shrinkVertically()
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        FilmstripTrimTimeline(
                                            frames = primaryVideo.filmstripFrames,
                                            totalMs = primaryVideo.durationMs,
                                            trimStartMs = config.trimStartMs,
                                            trimEndMs = config.trimEndMs,
                                            onTrimChanged = { start, end ->
                                                onUpdateConfig(config.copy(trimStartMs = start, trimEndMs = end))
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // Calm 3-Tier Preset Selector (Small / Balanced / High Quality) + Live Estimate
                        item {
                            EditorialCard(contentPadding = PaddingValues(14.dp)) {
                                Text(
                                    text = strings.presetSection,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.inkSecondary
                                )
                                Spacer(modifier = Modifier.height(10.dp))

                                val activeTier = when (config.preset) {
                                    CompressionPreset.SOCIAL -> CompressionPreset.SOCIAL
                                    CompressionPreset.ARCHIVE -> CompressionPreset.ARCHIVE
                                    else -> CompressionPreset.BALANCED
                                }
                                EditorialSegmentedControl(
                                    options = listOf(
                                        SegmentOption(CompressionPreset.SOCIAL, strings.presetSmall),
                                        SegmentOption(CompressionPreset.BALANCED, strings.presetBalanced),
                                        SegmentOption(CompressionPreset.ARCHIVE, strings.presetHighQuality)
                                    ),
                                    selected = activeTier,
                                    onSelect = { onSelectPreset(it) },
                                    useAccentFill = true,
                                    height = 42.dp
                                )

                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = strings.presetDesc[config.preset] ?: "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.inkSecondary
                                )

                                Spacer(modifier = Modifier.height(12.dp))
                                HorizontalDivider(color = colors.border)
                                Spacer(modifier = Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${formatMb(estimate.effectiveSourceMb)} →",
                                        style = MinabMono.metric,
                                        color = colors.inkSecondary
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        AnimatedRollingText(
                                            text = "~${formatMb(estimate.estimatedOutputMb)}",
                                            style = MinabMono.metric,
                                            color = colors.ink
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(MinabRadius.Micro),
                                            color = colors.success.copy(alpha = 0.14f)
                                        ) {
                                            Text(
                                                text = "-${estimate.savingsPercent}% · ~${formatEtaDuration(estimate.estimatedTimeSec)}",
                                                style = MinabMono.bodySmall,
                                                color = colors.success,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Collapsed Advanced Panel (Progressive Disclosure)
                        item {
                            EditorialCard(
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.animateContentSize(
                                    animationSpec = tween(MinabMotion.STANDARD, easing = MinabMotion.EaseOutExpo)
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { advExpanded = !advExpanded }
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Tune,
                                            contentDescription = null,
                                            tint = colors.accent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = strings.advancedTitle,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.ink
                                        )
                                    }
                                    Icon(
                                        imageVector = if (advExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = null,
                                        tint = colors.inkSecondary
                                    )
                                }

                                AnimatedVisibility(
                                    visible = advExpanded,
                                    enter = fadeIn(tween(MinabMotion.MEDIUM)),
                                    exit = fadeOut(tween(MinabMotion.FAST))
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                                        verticalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        HorizontalDivider(color = colors.border)

                                        // Processing Engine
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(strings.engineSection, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                                            EditorialSegmentedControl(
                                                options = listOf(
                                                    SegmentOption(
                                                        CompressionEngine.SOFTWARE_FFMPEG,
                                                        strings.engineSoftware,
                                                        Icons.Rounded.AutoAwesome,
                                                        colors.accent
                                                    ),
                                                    SegmentOption(
                                                        CompressionEngine.HARDWARE_MEDIACODEC,
                                                        strings.engineHardware,
                                                        Icons.Rounded.Bolt,
                                                        colors.hardwareAccent
                                                    )
                                                ),
                                                selected = config.engine,
                                                onSelect = { onUpdateConfig(config.copy(engine = it)) },
                                                height = 40.dp
                                            )
                                            Text(
                                                text = if (config.engine == CompressionEngine.HARDWARE_MEDIACODEC) {
                                                    strings.engineHardwareHint
                                                } else {
                                                    strings.engineSoftwareHint
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.inkSecondary
                                            )
                                        }

                                        // Optional Target File Size (MB) Mode
                                        val isTargetSize = config.preset == CompressionPreset.TARGET_SIZE
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = strings.targetSizeToggle,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = colors.ink,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Switch(
                                                    checked = isTargetSize,
                                                    onCheckedChange = { checked ->
                                                        if (checked) {
                                                            onSelectPreset(CompressionPreset.TARGET_SIZE)
                                                        } else {
                                                            onSelectPreset(CompressionPreset.BALANCED)
                                                        }
                                                    }
                                                )
                                            }

                                            if (isTargetSize) {
                                                var targetText by remember(config.targetSizeMb) {
                                                    mutableStateOf(config.targetSizeMb.toString())
                                                }
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(
                                                        text = strings.targetMbLabel,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = colors.inkSecondary,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    OutlinedTextField(
                                                        value = targetText,
                                                        onValueChange = { txt ->
                                                            val clean = txt.filter { it.isDigit() }.take(4)
                                                            targetText = clean
                                                            clean.toIntOrNull()?.takeIf { it >= 1 }?.let { mb ->
                                                                onUpdateConfig(config.copy(targetSizeMb = mb.coerceAtMost(4096)))
                                                            }
                                                        },
                                                        singleLine = true,
                                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                        modifier = Modifier.width(100.dp)
                                                    )
                                                }
                                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    listOf(10, 25, 50, 100).forEach { mb ->
                                                        TactileChip(
                                                            text = "$mb MB",
                                                            selected = config.targetSizeMb == mb,
                                                            onClick = { onUpdateConfig(config.copy(targetSizeMb = mb)) },
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = strings.targetBitrateHint(estimate.targetVideoBitrateKbps),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = colors.inkSecondary
                                                )
                                                if (estimate.targetVideoBitrateKbps < 600) {
                                                    Text(
                                                        text = strings.targetTightWarn,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = colors.warning
                                                    )
                                                }
                                            } else {
                                                // RF Quality Slider
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(strings.rfLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                                                    Text("RF ${config.rf}", style = MinabMono.label, color = colors.accent)
                                                }
                                                Slider(
                                                    value = config.rf.toFloat(),
                                                    valueRange = 16f..32f,
                                                    steps = 15,
                                                    onValueChange = { v ->
                                                        onUpdateConfig(config.copy(rf = v.roundToInt().coerceIn(16, 32)))
                                                    },
                                                    colors = SliderDefaults.colors(
                                                        thumbColor = colors.accent,
                                                        activeTrackColor = colors.accent,
                                                        inactiveTrackColor = colors.surfaceSubtle
                                                    )
                                                )
                                            }
                                        }

                                        // Resolution
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(strings.resolutionLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                TargetResolution.entries.forEach { res ->
                                                    TactileChip(
                                                        text = strings.resLabel[res] ?: res.name,
                                                        selected = config.resolution == res,
                                                        onClick = { onUpdateConfig(config.copy(resolution = res)) }
                                                    )
                                                }
                                            }
                                        }

                                        // Video Codec
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(strings.codecLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                                            EditorialSegmentedControl(
                                                options = VideoCodec.entries.map { SegmentOption(it, it.label) },
                                                selected = config.codec,
                                                onSelect = { onUpdateConfig(config.copy(codec = it)) },
                                                height = 38.dp
                                            )
                                            if (config.codec == VideoCodec.H265) {
                                                Text(strings.hevcHint, style = MaterialTheme.typography.bodySmall, color = colors.warning)
                                            } else if (config.codec == VideoCodec.AV1) {
                                                Text(strings.av1Hint, style = MaterialTheme.typography.bodySmall, color = colors.warning)
                                            }
                                        }

                                        // Output Container
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(strings.formatLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                                            EditorialSegmentedControl(
                                                options = OutputContainer.entries.map { SegmentOption(it, it.label) },
                                                selected = config.container,
                                                onSelect = { onUpdateConfig(config.copy(container = it)) },
                                                height = 38.dp
                                            )
                                        }

                                        // Encoder Speed
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(strings.speedLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                                            if (isHw) {
                                                Text(strings.hwSpeedManaged, style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
                                            } else {
                                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    EncoderSpeed.entries.forEach { sp ->
                                                        TactileChip(
                                                            text = sp.label,
                                                            selected = config.speed == sp,
                                                            onClick = { onUpdateConfig(config.copy(speed = sp)) },
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        // Framerate
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(strings.framerateLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                TargetFramerate.entries.forEach { fps ->
                                                    TactileChip(
                                                        text = strings.fpsLabel[fps] ?: fps.name,
                                                        selected = config.framerate == fps,
                                                        onClick = { onUpdateConfig(config.copy(framerate = fps)) },
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                            }
                                        }

                                        // Audio Mode
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(strings.audioLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                AudioMode.entries.forEach { mode ->
                                                    TactileChip(
                                                        text = strings.audioLabelMap[mode] ?: mode.name,
                                                        selected = config.audioMode == mode,
                                                        onClick = { onUpdateConfig(config.copy(audioMode = mode)) }
                                                    )
                                                }
                                            }
                                        }

                                        // Auto-Crop & FastStart
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = strings.autoCropLabel,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = colors.ink,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Switch(
                                                checked = config.autoCrop,
                                                onCheckedChange = { onUpdateConfig(config.copy(autoCrop = it)) }
                                            )
                                        }

                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = strings.fastStartLabel,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = if (config.container != OutputContainer.MKV) colors.ink else colors.inkMuted,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Switch(
                                                    checked = config.fastStart && config.container != OutputContainer.MKV,
                                                    enabled = config.container != OutputContainer.MKV,
                                                    onCheckedChange = { onUpdateConfig(config.copy(fastStart = it)) }
                                                )
                                            }
                                            if (config.container == OutputContainer.MKV) {
                                                Text(
                                                    text = strings.fastStartMkvNote,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.inkMuted
                                                )
                                            }
                                        }

                                        // 5-Second Real Preview Test
                                        EditorialSecondaryButton(
                                            text = strings.test5sBtn,
                                            icon = Icons.Rounded.Preview,
                                            textColor = colors.accent,
                                            borderColor = colors.accent.copy(alpha = 0.4f),
                                            containerColor = colors.accentSoft,
                                            onClick = {
                                                isInlinePlaying = false
                                                onRun5sTest()
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                            height = 44.dp
                                        )

                                        // Live Command Preview (always LTR)
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(
                                                text = strings.commandPreviewLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.inkSecondary
                                            )
                                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                                Surface(
                                                    shape = RoundedCornerShape(MinabRadius.Control),
                                                    color = colors.surfaceSubtle,
                                                    border = BorderStroke(1.dp, colors.border)
                                                ) {
                                                    Text(
                                                        text = HandBrakeCommandBuilder.formatDisplayCommand(primaryVideo, config),
                                                        style = MinabMono.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                                        color = colors.accent,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(10.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item { Spacer(modifier = Modifier.height(6.dp)) }
                    }

                    // Sticky Single Primary Action Bottom Bar
                    Surface(
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.border)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = MinabSpace.Lg, vertical = MinabSpace.Md),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.estimatedOut,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.inkSecondary
                                )
                                AnimatedRollingText(
                                    text = "~${formatMb(estimate.estimatedOutputMb)}",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = colors.ink
                                )
                                Text(
                                    text = "-${estimate.savingsPercent}% · ~${formatEtaDuration(estimate.estimatedTimeSec)}",
                                    style = MinabMono.bodySmall,
                                    color = colors.success,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            EditorialPrimaryButton(
                                text = if (videos.size > 1) strings.startQueueCompression(videos.size) else strings.startCompression,
                                icon = Icons.Rounded.PlayArrow,
                                accentOverride = if (isHw) colors.hardwareAccent else colors.accent,
                                onClick = {
                                    isInlinePlaying = false
                                    onStartCompression()
                                },
                                modifier = Modifier.weight(1.25f)
                            )
                        }
                    }
                }
            }
        }
    }

    // 5-Second Real Sample Preview Dialog
    when (previewState) {
        Preview5sState.Hidden -> Unit
        Preview5sState.Loading -> {
            AlertDialog(
                onDismissRequest = onDismiss5sTest,
                containerColor = colors.surface,
                title = { Text(strings.test5sBtn, color = colors.ink) },
                text = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        CircularProgressIndicator(color = colors.accent, modifier = Modifier.size(26.dp))
                        Text(strings.test5sRendering, style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary)
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = onDismiss5sTest) { Text(strings.close) }
                }
            )
        }
        is Preview5sState.Error -> {
            AlertDialog(
                onDismissRequest = onDismiss5sTest,
                containerColor = colors.surface,
                title = { Text(strings.errorTitle, color = colors.danger) },
                text = { Text(previewState.message, style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary) },
                confirmButton = { TextButton(onClick = onDismiss5sTest) { Text(strings.close) } }
            )
        }
        is Preview5sState.Ready -> {
            val context = LocalContext.current
            val exo = remember(previewState.file.absolutePath) {
                ExoPlayer.Builder(context).build().apply {
                    setMediaItem(MediaItem.fromUri(Uri.fromFile(previewState.file)))
                    repeatMode = ExoPlayer.REPEAT_MODE_ONE
                    prepare()
                    playWhenReady = true
                }
            }
            DisposableEffect(exo) {
                onDispose { exo.release() }
            }

            AlertDialog(
                onDismissRequest = onDismiss5sTest,
                containerColor = colors.surface,
                title = { Text(strings.test5sReadyTitle, color = colors.ink, style = MaterialTheme.typography.titleMedium) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .clip(RoundedCornerShape(MinabRadius.Card))
                                .background(Color.Black)
                        ) {
                            AndroidView(
                                factory = { ctx ->
                                    PlayerView(ctx).apply {
                                        player = exo
                                        useController = true
                                        layoutParams = FrameLayout.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.MATCH_PARENT
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Text(
                            text = strings.test5sReadySub,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary
                        )
                        Text(
                            text = "${strings.test5sSizeLabel}: ${formatMb(previewState.sampleSizeMb)}",
                            style = MinabMono.label,
                            color = colors.success
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        onDismiss5sTest()
                        onStartCompression()
                    }) {
                        Text(strings.test5sUseAndStart, color = colors.accent, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss5sTest) { Text(strings.close) }
                }
            )
        }
    }
}

@Composable
private fun StudioMonoBadge(text: String) {
    Surface(
        shape = RoundedCornerShape(MinabRadius.Micro),
        color = Color.Black.copy(alpha = 0.65f)
    ) {
        Text(
            text = text,
            style = MinabMono.bodySmall,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}
