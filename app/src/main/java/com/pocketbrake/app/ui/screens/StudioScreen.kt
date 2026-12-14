package com.pocketbrake.app.ui.screens

import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CallMerge
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.pocketbrake.app.engine.HandBrakeCommandBuilder
import com.pocketbrake.app.model.AudioMode
import com.pocketbrake.app.model.CompressionConfig
import com.pocketbrake.app.model.CompressionEngine
import com.pocketbrake.app.model.CompressionPreset
import com.pocketbrake.app.model.OutputContainer
import com.pocketbrake.app.model.OutputMode
import com.pocketbrake.app.model.ResolutionChoice
import com.pocketbrake.app.model.ResolutionTierState
import com.pocketbrake.app.model.SavedUserPreset
import com.pocketbrake.app.model.TargetResolution
import com.pocketbrake.app.model.VideoCodec
import com.pocketbrake.app.model.VideoInfo
import com.pocketbrake.app.ui.components.AnimatedRollingText
import com.pocketbrake.app.ui.components.EditorialPrimaryButton
import com.pocketbrake.app.ui.components.EditorialSegmentedControl
import com.pocketbrake.app.ui.components.EditorialSkeletonBlock
import com.pocketbrake.app.ui.components.FilmstripTrimTimeline
import com.pocketbrake.app.ui.components.SegmentOption
import com.pocketbrake.app.ui.components.TactileChip
import com.pocketbrake.app.ui.components.formatClockMs
import com.pocketbrake.app.ui.components.formatEtaDuration
import com.pocketbrake.app.ui.components.formatMb
import com.pocketbrake.app.ui.components.formatPercentDelta
import com.pocketbrake.app.ui.components.ltrIsolate
import com.pocketbrake.app.ui.i18n.LocalAppStrings
import com.pocketbrake.app.ui.theme.LocalMinabColors
import com.pocketbrake.app.ui.theme.MinabMono
import com.pocketbrake.app.ui.theme.MinabMotion
import com.pocketbrake.app.ui.theme.MinabRadius
import com.pocketbrake.app.ui.theme.MinabSpace
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

sealed class Preview5sState {
    data object Hidden : Preview5sState()
    data object Loading : Preview5sState()
    data class Ready(val file: File, val sampleSizeMb: Float) : Preview5sState()
    data class Error(val message: String) : Preview5sState()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioScreen(
    videos: List<VideoInfo>,
    isProbing: Boolean,
    config: CompressionConfig,
    savedPresets: List<SavedUserPreset>,
    previewState: Preview5sState,
    onBack: () -> Unit,
    onUpdateConfig: (CompressionConfig) -> Unit,
    onSelectPreset: (CompressionPreset) -> Unit,
    onResetConfig: () -> Unit,
    onSaveCustomPreset: (String) -> Unit,
    onDeleteCustomPreset: (String) -> Unit,
    onPickSrtFile: () -> Unit,
    onPickWatermarkImage: () -> Unit,
    onRun5sTest: () -> Unit,
    onDismiss5sTest: () -> Unit,
    onStartCompression: () -> Unit
) {
    val colors = LocalMinabColors.current
    val strings = LocalAppStrings.current
    val primaryVideo = videos.firstOrNull()

    var showTrim by remember { mutableStateOf(false) }
    var showProSheet by remember { mutableStateOf(false) }
    var isInlinePlaying by remember(primaryVideo?.uri) { mutableStateOf(false) }
    var pendingUpscaleResolution by remember { mutableStateOf<TargetResolution?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Clean Reference-Style Top Bar: < filename.mp4
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .padding(horizontal = 6.dp),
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
                    text = primaryVideo?.displayName?.let(::ltrIsolate) ?: strings.studioTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            if (videos.size > 1) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(end = 8.dp)
                ) {
                    val isMerge = config.outputMode == OutputMode.MERGE_VIDEOS
                    Surface(
                        shape = CircleShape,
                        color = if (isMerge) colors.accent else colors.surfaceSubtle,
                        border = BorderStroke(1.dp, if (isMerge) colors.accent else colors.border),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                onUpdateConfig(
                                    config.copy(
                                        outputMode = if (isMerge) OutputMode.COMPRESS_VIDEO else OutputMode.MERGE_VIDEOS
                                    )
                                )
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CallMerge,
                                contentDescription = null,
                                tint = if (isMerge) Color.White else colors.inkSecondary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = strings.outputModeNames[OutputMode.MERGE_VIDEOS] ?: "Merge",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isMerge) Color.White else colors.inkSecondary
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = colors.accentSoft,
                        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.35f))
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
        }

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
                        .padding(horizontal = MinabSpace.Lg),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    EditorialSkeletonBlock(
                        modifier = Modifier.fillMaxWidth(),
                        height = 196.dp,
                        cornerRadius = 18.dp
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
                val resolutionChoices = remember(primaryVideo) {
                    HandBrakeCommandBuilder.availableResolutions(primaryVideo)
                }
                val alreadyCompressed = remember(primaryVideo) {
                    HandBrakeCommandBuilder.isLikelyAlreadyCompressed(primaryVideo)
                }
                val isHw = config.engine == CompressionEngine.HARDWARE_MEDIACODEC &&
                    !HandBrakeCommandBuilder.requiresSoftwareEngine(config)

                val sourceBitrateMbps = if (primaryVideo.bitrateBps > 0L) {
                    String.format(Locale.US, "%.1f Mbps", primaryVideo.bitrateBps / 1_000_000f)
                } else {
                    String.format(Locale.US, "%d kbps", ((primaryVideo.sizeBytes * 8f / primaryVideo.durationSec) / 1000f).roundToInt())
                }
                val afterBitrateStr = if (estimate.targetVideoBitrateKbps >= 1000) {
                    String.format(Locale.US, "~%.1f Mbps", estimate.targetVideoBitrateKbps / 1000f)
                } else {
                    "~${estimate.targetVideoBitrateKbps} kbps"
                }

                Column(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = MinabSpace.Lg, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // 1. Rounded Video Card (inspired by reference screenshot)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(194.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color(0xFF0A0B0D))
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
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Movie,
                                            contentDescription = null,
                                            tint = Color.White.copy(alpha = 0.35f),
                                            modifier = Modifier.size(38.dp)
                                        )
                                    }
                                }

                                if (primaryVideo.uri != null) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color.White.copy(alpha = 0.94f),
                                        shadowElevation = 4.dp,
                                        modifier = Modifier
                                            .align(Alignment.Center)
                                            .size(50.dp)
                                            .clip(CircleShape)
                                            .clickable { isInlinePlaying = true }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.PlayArrow,
                                                contentDescription = null,
                                                tint = Color(0xFF101216),
                                                modifier = Modifier.size(28.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(10.dp)
                            ) {
                                StudioMonoBadge(ltrIsolate(formatClockMs(primaryVideo.durationMs)))
                            }

                            val trimActive = showTrim || config.trimStartMs > 0L || config.trimEndMs != null
                            Surface(
                                shape = CircleShape,
                                color = if (trimActive) colors.accent else Color.Black.copy(alpha = 0.65f),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(10.dp)
                                    .clip(CircleShape)
                                    .clickable { showTrim = !showTrim }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.ContentCut, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                    Text(strings.trimLabel, style = MaterialTheme.typography.labelSmall, color = Color.White)
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = showTrim,
                            enter = fadeIn(tween(MinabMotion.MEDIUM)) + expandVertically(),
                            exit = fadeOut(tween(MinabMotion.FAST)) + shrinkVertically()
                        ) {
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

                        if (alreadyCompressed) {
                            Surface(
                                shape = RoundedCornerShape(MinabRadius.Control),
                                color = colors.warning.copy(alpha = 0.11f),
                                border = BorderStroke(1.dp, colors.warning.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.Info, contentDescription = null, tint = colors.warning, modifier = Modifier.size(16.dp))
                                    Text(strings.alreadyCompressedWarn, style = MaterialTheme.typography.labelSmall, color = colors.warning)
                                }
                            }
                        }

                        // 2. Resolution 3-Column Pill Grid (Requirement #4: Green Optimal + Dimmed Single Upscale + Popup Warning)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = strings.resolutionLabel,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = colors.ink
                                )
                                Text(
                                    text = "${strings.optimalBadge}: •",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.success
                                )
                            }

                            resolutionChoices.chunked(3).forEach { rowChoices ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    rowChoices.forEach { choice ->
                                        ResolutionGridPill(
                                            choice = choice,
                                            label = ltrIsolate(strings.resLabel[choice.resolution] ?: choice.resolution.name),
                                            optimalTag = strings.optimalBadge,
                                            selected = config.resolution == choice.resolution,
                                            onClick = {
                                                if (choice.state == ResolutionTierState.UPSCALE_WARN) {
                                                    pendingUpscaleResolution = choice.resolution
                                                } else {
                                                    onUpdateConfig(
                                                        config.copy(
                                                            resolution = choice.resolution,
                                                            allowUpscale = false
                                                        )
                                                    )
                                                }
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    repeat(3 - rowChoices.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }

                        // 3. Quality / Bitrate Slider + Quick Presets (Reference Screenshot Style)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = strings.bitrateLabel,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = colors.ink
                                    )
                                    Text(
                                        text = ltrIsolate("RF ${config.rf} · $afterBitrateStr"),
                                        style = MinabMono.bodySmall,
                                        color = colors.inkSecondary
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(
                                        CompressionPreset.SOCIAL to strings.presetSmall,
                                        CompressionPreset.BALANCED to strings.presetBalanced,
                                        CompressionPreset.ARCHIVE to strings.presetHighQuality
                                    ).forEach { (preset, label) ->
                                        val sel = config.preset == preset
                                        Surface(
                                            shape = RoundedCornerShape(MinabRadius.Micro),
                                            color = if (sel) colors.accentSoft else colors.surfaceSubtle,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(MinabRadius.Micro))
                                                .clickable {
                                                    val applied = HandBrakeCommandBuilder.applyPreset(config, preset)
                                                    onUpdateConfig(HandBrakeCommandBuilder.clampResolutionForSource(applied, primaryVideo))
                                                }
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (sel) colors.accent else colors.inkSecondary,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = colors.surfaceSubtle,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .clickable(enabled = config.rf > 16) {
                                            onUpdateConfig(config.copy(rf = (config.rf - 1).coerceAtLeast(16)))
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Remove, contentDescription = null, tint = colors.ink, modifier = Modifier.size(16.dp))
                                    }
                                }

                                Slider(
                                    value = config.rf.toFloat(),
                                    valueRange = 16f..32f,
                                    onValueChange = { v ->
                                        onUpdateConfig(config.copy(rf = v.roundToInt().coerceIn(16, 32)))
                                    },
                                    colors = SliderDefaults.colors(
                                        thumbColor = colors.ink,
                                        activeTrackColor = colors.accent,
                                        inactiveTrackColor = colors.surfaceSubtle
                                    ),
                                    modifier = Modifier.weight(1f)
                                )

                                Surface(
                                    shape = CircleShape,
                                    color = colors.surfaceSubtle,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .clickable(enabled = config.rf < 32) {
                                            onUpdateConfig(config.copy(rf = (config.rf + 1).coerceAtMost(32)))
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, tint = colors.ink, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }

                            if (savedPresets.isNotEmpty()) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(savedPresets, key = { it.id }) { p ->
                                        TactileChip(
                                            text = p.name,
                                            selected = false,
                                            onClick = {
                                                onUpdateConfig(
                                                    p.config.copy(
                                                        trimStartMs = config.trimStartMs,
                                                        trimEndMs = config.trimEndMs
                                                    )
                                                )
                                            },
                                            height = 30.dp
                                        )
                                    }
                                }
                            }
                        }

                        // 4. Sound Toggle Row + Dual Side-by-Side Codec / Format Pills (Reference Screenshot Style)
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = colors.inkSecondary, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = strings.soundLabel,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = colors.ink
                                    )
                                    Switch(
                                        checked = config.audioMode != AudioMode.MUTE,
                                        onCheckedChange = { on ->
                                            onUpdateConfig(
                                                config.copy(audioMode = if (on) AudioMode.AAC_128 else AudioMode.MUTE)
                                            )
                                        },
                                        colors = SwitchDefaults.colors(
                                            checkedTrackColor = colors.success,
                                            checkedThumbColor = Color.White
                                        )
                                    )
                                }

                                Text(
                                    text = ltrIsolate(strings.audioLabelMap[config.audioMode] ?: ""),
                                    style = MinabMono.bodySmall,
                                    color = colors.inkSecondary
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Left Dual/Triple Codec Pill: H.264 | H.265 | AV1
                                EditorialSegmentedControl(
                                    options = VideoCodec.entries.map {
                                        SegmentOption(it, if (it == VideoCodec.H265) "HEVC" else it.label)
                                    },
                                    selected = config.codec,
                                    onSelect = { onUpdateConfig(config.copy(codec = it)) },
                                    useAccentFill = true,
                                    height = 38.dp,
                                    modifier = Modifier.weight(1f)
                                )

                                // Right Format Pill: MP4 | MOV | MKV | WebM
                                EditorialSegmentedControl(
                                    options = OutputContainer.entries.map { SegmentOption(it, it.label) },
                                    selected = config.container,
                                    onSelect = { onUpdateConfig(config.copy(container = it)) },
                                    useAccentFill = true,
                                    height = 38.dp,
                                    modifier = Modifier.weight(1.1f)
                                )
                            }
                        }

                        // 5. Before / After Twin Comparison Cards (Reference Screenshot Style)
                        val beforeResText = "${primaryVideo.width}×${primaryVideo.height}"
                        val afterResLabel = if (config.resolution == TargetResolution.ORIGINAL) {
                            beforeResText
                        } else {
                            strings.resLabel[config.resolution] ?: config.resolution.name
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            BeforeAfterSpecCard(
                                title = strings.beforeLabel,
                                resLabel = strings.resolutionLabel,
                                resValue = ltrIsolate(beforeResText),
                                bitrateLabel = strings.bitrateLabel,
                                bitrateValue = ltrIsolate(sourceBitrateMbps),
                                sizeLabel = strings.sizeLabel,
                                sizeValue = formatMb(estimate.effectiveSourceMb),
                                accentTag = null,
                                isAfter = false,
                                modifier = Modifier.weight(1f)
                            )

                            BeforeAfterSpecCard(
                                title = strings.afterLabel,
                                resLabel = strings.resolutionLabel,
                                resValue = ltrIsolate(afterResLabel),
                                bitrateLabel = strings.bitrateLabel,
                                bitrateValue = ltrIsolate(afterBitrateStr),
                                sizeLabel = strings.sizeLabel,
                                sizeValue = ltrIsolate("~${formatMb(estimate.estimatedOutputMb)}"),
                                accentTag = if (estimate.savingsPercent > 0) formatPercentDelta(estimate.savingsPercent) else null,
                                isAfter = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // 6. Pro HandBrake & Edit Tools Row
                        Surface(
                            shape = RoundedCornerShape(MinabRadius.Card),
                            color = colors.surfaceSubtle,
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(MinabRadius.Card))
                                .clickable { showProSheet = true }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Tune, contentDescription = null, tint = colors.accent, modifier = Modifier.size(19.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = strings.proOptionsTitle,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = ltrIsolate("${if (isHw) "HW" else "HandBrake"} · ${config.speed.label} · ${strings.outputModeNames[config.outputMode] ?: ""}"),
                                            style = MinabMono.bodySmall,
                                            color = colors.inkSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.inkSecondary)
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                    }

                    // Bottom Action Bar
                    Surface(
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.border)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = MinabSpace.Lg, vertical = MinabSpace.Md)
                        ) {
                            val ctaLabel = when {
                                config.outputMode != OutputMode.COMPRESS_VIDEO ->
                                    strings.outputModeNames[config.outputMode] ?: strings.startCompression
                                videos.size > 1 ->
                                    "${strings.startQueueCompression(videos.size)} · ${ltrIsolate("~${formatMb(estimate.estimatedOutputMb)}")}"
                                else ->
                                    "${strings.startCompression} · ${ltrIsolate("~${formatMb(estimate.estimatedOutputMb)} · ~${formatEtaDuration(estimate.estimatedTimeSec)}")}"
                            }
                            EditorialPrimaryButton(
                                text = ctaLabel,
                                icon = Icons.Rounded.PlayArrow,
                                accentOverride = if (isHw) colors.hardwareAccent else colors.accent,
                                onClick = {
                                    isInlinePlaying = false
                                    onStartCompression()
                                },
                                modifier = Modifier.fillMaxWidth(),
                                height = 52.dp
                            )
                        }
                    }
                }

                if (showProSheet) {
                    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                    ModalBottomSheet(
                        onDismissRequest = { showProSheet = false },
                        sheetState = sheetState,
                        containerColor = colors.surface,
                        contentColor = colors.ink,
                        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
                    ) {
                        StudioProSheetContent(
                            primaryVideo = primaryVideo,
                            videoCount = videos.size,
                            config = config,
                            savedPresets = savedPresets,
                            targetVideoBitrateKbps = estimate.targetVideoBitrateKbps,
                            onUpdateConfig = onUpdateConfig,
                            onSelectPreset = { preset ->
                                val applied = HandBrakeCommandBuilder.applyPreset(config, preset)
                                onUpdateConfig(HandBrakeCommandBuilder.clampResolutionForSource(applied, primaryVideo))
                            },
                            onReset = onResetConfig,
                            onSaveCustomPreset = onSaveCustomPreset,
                            onDeleteCustomPreset = onDeleteCustomPreset,
                            onPickSrtFile = onPickSrtFile,
                            onPickWatermarkImage = onPickWatermarkImage,
                            onRun5sTest = {
                                isInlinePlaying = false
                                showProSheet = false
                                onRun5sTest()
                            },
                            onClose = { showProSheet = false }
                        )
                    }
                }
            }
        }
    }

    // Requirement #4: Upscale Confirmation Dialog
    val upscaleTarget = pendingUpscaleResolution
    if (upscaleTarget != null) {
        AlertDialog(
            onDismissRequest = { pendingUpscaleResolution = null },
            containerColor = colors.surface,
            icon = {
                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = colors.warning, modifier = Modifier.size(30.dp))
            },
            title = { Text(strings.upscaleDialogTitle, color = colors.ink) },
            text = { Text(strings.upscaleDialogBody, style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    onUpdateConfig(config.copy(resolution = upscaleTarget, allowUpscale = true))
                    pendingUpscaleResolution = null
                }) {
                    Text(strings.upscaleConfirmBtn, color = colors.warning, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingUpscaleResolution = null }) {
                    Text(strings.close, color = colors.ink)
                }
            }
        )
    }

    // 5-Second Preview Dialog
    when (previewState) {
        Preview5sState.Hidden -> Unit
        Preview5sState.Loading -> {
            AlertDialog(
                onDismissRequest = onDismiss5sTest,
                containerColor = colors.surface,
                title = { Text(strings.test5sBtn, color = colors.ink) },
                text = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        CircularProgressIndicator(color = colors.accent, modifier = Modifier.size(26.dp))
                        Text(strings.test5sRendering, style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary)
                    }
                },
                confirmButton = {},
                dismissButton = { TextButton(onClick = onDismiss5sTest) { Text(strings.close) } }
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
            DisposableEffect(exo) { onDispose { exo.release() } }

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
                        Text(strings.test5sReadySub, style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
                        Text("${strings.test5sSizeLabel}: ${formatMb(previewState.sampleSizeMb)}", style = MinabMono.label, color = colors.success)
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        onDismiss5sTest()
                        onStartCompression()
                    }) { Text(strings.test5sUseAndStart, color = colors.accent, fontWeight = FontWeight.Bold) }
                },
                dismissButton = { TextButton(onClick = onDismiss5sTest) { Text(strings.close) } }
            )
        }
    }
}

@Composable
private fun ResolutionGridPill(
    choice: ResolutionChoice,
    label: String,
    optimalTag: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalMinabColors.current
    val isOptimal = choice.state == ResolutionTierState.OPTIMAL
    val isUpscale = choice.state == ResolutionTierState.UPSCALE_WARN

    val bg = when {
        selected && isOptimal -> colors.success
        selected -> colors.accent
        isOptimal -> colors.success.copy(alpha = 0.14f)
        isUpscale -> colors.surfaceSubtle
        else -> if (colors.isDark) Color(0xFF1E2026) else Color(0xFF1F2229)
    }

    val fg = when {
        selected -> Color.White
        isOptimal -> colors.success
        isUpscale -> colors.inkSecondary
        else -> Color.White
    }

    val borderStroke = when {
        selected -> null
        isOptimal -> BorderStroke(1.2.dp, colors.success.copy(alpha = 0.7f))
        isUpscale -> BorderStroke(1.dp, colors.borderStrong)
        else -> null
    }

    Surface(
        shape = CircleShape,
        color = bg,
        border = borderStroke,
        modifier = modifier
            .height(44.dp)
            .alpha(if (isUpscale && !selected) 0.50f else 1f)
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (isOptimal) {
                Text(
                    text = optimalTag,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                    color = if (selected) Color.White.copy(alpha = 0.92f) else colors.success,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun BeforeAfterSpecCard(
    title: String,
    resLabel: String,
    resValue: String,
    bitrateLabel: String,
    bitrateValue: String,
    sizeLabel: String,
    sizeValue: String,
    accentTag: String?,
    isAfter: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = LocalMinabColors.current
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = colors.ink,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Surface(
            shape = RoundedCornerShape(MinabRadius.Card),
            color = colors.surface,
            border = BorderStroke(1.dp, if (isAfter) colors.borderStrong else colors.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SpecPair(resLabel, resValue)
                SpecPair(bitrateLabel, bitrateValue)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SpecPair(sizeLabel, sizeValue)
                    if (!accentTag.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(MinabRadius.Micro),
                            color = colors.success.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = accentTag,
                                style = MinabMono.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.success,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpecPair(label: String, value: String) {
    val colors = LocalMinabColors.current
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
        Text(value, style = MinabMono.label, color = colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
