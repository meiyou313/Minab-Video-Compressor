package com.pocketbrake.app.ui.screens

import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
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
import androidx.compose.material3.RangeSlider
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
import com.pocketbrake.app.model.TargetFramerate
import com.pocketbrake.app.model.TargetResolution
import com.pocketbrake.app.model.VideoCodec
import com.pocketbrake.app.model.VideoInfo
import com.pocketbrake.app.ui.components.AnimatedRollingText
import com.pocketbrake.app.ui.components.GlassStudioCard
import com.pocketbrake.app.ui.components.GradientPillButton
import com.pocketbrake.app.ui.components.MorphingEngineToggle
import com.pocketbrake.app.ui.components.SectionHeader
import com.pocketbrake.app.ui.i18n.LocalAppStrings
import com.pocketbrake.app.ui.theme.LocalPocketColors
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

sealed class Preview5sState {
    data object Hidden : Preview5sState()
    data object Loading : Preview5sState()
    data class Ready(val file: File, val sampleSizeMb: Float) : Preview5sState()
    data class Error(val message: String) : Preview5sState()
}

/**
 * Studio screen (v0.1.0 redesign): preview hero, preset / resolution /
 * quality cards, and one expandable Advanced card — same controls, same
 * callbacks, same estimate math (`HandBrakeCommandBuilder.estimate()`).
 * The slider still maps 0–100% compression onto the existing RF 16–32 range.
 */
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
    val colors = LocalPocketColors.current
    val strings = LocalAppStrings.current
    val primaryVideo = videos.firstOrNull()

    var showTrim by remember { mutableStateOf(false) }
    var advExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = null,
                        tint = colors.textPrimary
                    )
                }
                Text(
                    text = strings.studioTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary
                )
            }

            if (videos.size > 1) {
                Text(
                    text = strings.queueCountLabel(videos.size),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(end = 12.dp)
                )
            }
        }

        if (isProbing || primaryVideo == null) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(color = colors.gradientStart)
                    Text(
                        text = strings.probingVideo,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                }
            }
        } else {
            val estimate = remember(primaryVideo, config) {
                HandBrakeCommandBuilder.estimate(primaryVideo, config)
            }
            val isHw = config.engine == CompressionEngine.HARDWARE_MEDIACODEC
            val compressionPct = ((config.rf - 16) * 100 / 16).coerceIn(0, 100)

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Preview hero + file line + trim
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color.Black),
                            contentAlignment = Alignment.Center
                        ) {
                            if (primaryVideo.thumbnail != null) {
                                Image(
                                    bitmap = primaryVideo.thumbnail.asImageBitmap(),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Movie,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.6f),
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = primaryVideo.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${formatMb(estimate.effectiveSourceMb)} • ${primaryVideo.resolutionBadge} • ${primaryVideo.fps.roundToInt()} fps • ${primaryVideo.videoCodec}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            val trimActive = showTrim || config.trimStartMs > 0L || config.trimEndMs != null
                            TextButton(onClick = { showTrim = !showTrim }) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCut,
                                        contentDescription = null,
                                        tint = if (trimActive) colors.gradientStart else colors.textPrimary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = strings.trimLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (trimActive) colors.gradientStart else colors.textPrimary
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(visible = showTrim) {
                            GlassStudioCard {
                                val totalMs = primaryVideo.durationMs.coerceAtLeast(2000L).toFloat()
                                val curStart = config.trimStartMs.toFloat().coerceIn(0f, totalMs - 1000f)
                                val curEnd = (config.trimEndMs?.toFloat() ?: totalMs).coerceIn(curStart + 1000f, totalMs)
                                Column(modifier = Modifier.padding(top = 4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${strings.trimStart}: ${formatClockMs(curStart.toLong())}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textSecondary
                                        )
                                        Text(
                                            text = "${strings.trimClipLen} ${formatClockMs((curEnd - curStart).toLong())}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.gradientStart
                                        )
                                        Text(
                                            text = "${strings.trimEnd}: ${formatClockMs(curEnd.toLong())}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textSecondary
                                        )
                                    }
                                    RangeSlider(
                                        value = curStart..curEnd,
                                        valueRange = 0f..totalMs,
                                        onValueChange = { range ->
                                            val s = range.start.toLong().coerceAtLeast(0L)
                                            val e = range.endInclusive.toLong().coerceAtLeast(s + 1000L)
                                            onUpdateConfig(
                                                config.copy(
                                                    trimStartMs = s,
                                                    trimEndMs = if (e >= primaryVideo.durationMs - 400L) null else e
                                                )
                                            )
                                        },
                                        colors = SliderDefaults.colors(
                                            thumbColor = colors.gradientStart,
                                            activeTrackColor = colors.gradientStart,
                                            inactiveTrackColor = colors.glassCardAlt
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                // Presets card
                item {
                    GlassStudioCard {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SectionHeader(title = strings.presetSection)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    CompressionPreset.ARCHIVE,
                                    CompressionPreset.BALANCED,
                                    CompressionPreset.SOCIAL
                                ).forEach { preset ->
                                    PresetChip(
                                        title = strings.presetTitle[preset] ?: preset.name,
                                        sub = strings.presetSub[preset] ?: "",
                                        selected = config.preset == preset,
                                        onClick = { onSelectPreset(preset) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            TextButton(
                                onClick = { onSelectPreset(CompressionPreset.TARGET_SIZE) },
                                modifier = Modifier.align(Alignment.Start)
                            ) {
                                Text(
                                    text = strings.presetTitle[CompressionPreset.TARGET_SIZE]
                                        ?: CompressionPreset.TARGET_SIZE.name,
                                    color = if (config.preset == CompressionPreset.TARGET_SIZE) {
                                        colors.gradientStart
                                    } else {
                                        colors.textSecondary
                                    }
                                )
                            }
                        }
                    }
                }

                // Resolution card
                item {
                    GlassStudioCard {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SectionHeader(title = strings.resolutionLabel)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TargetResolution.entries.forEach { res ->
                                    SelectableChip(
                                        text = strings.resLabel[res] ?: res.name,
                                        selected = config.resolution == res,
                                        onClick = { onUpdateConfig(config.copy(resolution = res)) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                // Quality card (slider / target-size + live estimate)
                item {
                    GlassStudioCard {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (config.preset == CompressionPreset.TARGET_SIZE) {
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
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.textPrimary,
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
                                        modifier = Modifier.width(104.dp)
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(10, 25, 50, 100).forEach { mb ->
                                        SelectableChip(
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
                                    color = colors.textSecondary
                                )
                                if (estimate.targetVideoBitrateKbps < 600) {
                                    Text(
                                        text = strings.targetTightWarn,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.warning
                                    )
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = strings.balanceTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = "$compressionPct%",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colors.gradientStart
                                    )
                                }
                                Slider(
                                    value = compressionPct.toFloat(),
                                    valueRange = 0f..100f,
                                    steps = 99,
                                    onValueChange = { v ->
                                        val newRf = (16 + (v / 100f * 16f).roundToInt()).coerceIn(16, 32)
                                        onUpdateConfig(config.copy(rf = newRf))
                                    },
                                    colors = SliderDefaults.colors(
                                        thumbColor = colors.gradientStart,
                                        activeTrackColor = colors.gradientStart,
                                        inactiveTrackColor = colors.glassCardAlt
                                    )
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = strings.higherQuality,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textSecondary
                                    )
                                    Text(
                                        text = strings.smallerFile,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textSecondary
                                    )
                                }
                            }

                            HorizontalDivider(color = colors.glassBorder)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings.estimatedOut,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textSecondary
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        AnimatedRollingText(
                                            text = "~${formatMb(estimate.estimatedOutputMb)}",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                            color = colors.textPrimary
                                        )
                                        Text(
                                            text = "(-${estimate.savingsPercent}%)",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = colors.success
                                        )
                                    }
                                    Text(
                                        text = "${strings.estimatedTime}: ${formatEtaDuration(estimate.estimatedTimeSec)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                }

                                TextButton(onClick = onRun5sTest) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Preview,
                                            contentDescription = null,
                                            tint = colors.gradientStart,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = strings.test5sBtn,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.gradientStart
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Advanced card
                item {
                    GlassStudioCard {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { advExpanded = !advExpanded }
                                    .padding(vertical = 4.dp),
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
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Text(
                                        text = strings.advancedTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.textPrimary
                                    )
                                }
                                Icon(
                                    imageVector = if (advExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = null,
                                    tint = colors.textSecondary
                                )
                            }

                            AnimatedVisibility(
                                visible = advExpanded,
                                enter = fadeIn() + expandVertically(),
                                exit = fadeOut() + shrinkVertically()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    HorizontalDivider(color = colors.glassBorder.copy(alpha = 0.5f))

                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = strings.engineSection,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.textSecondary
                                        )
                                        MorphingEngineToggle(
                                            selectedEngine = config.engine,
                                            onSelect = { eng -> onUpdateConfig(config.copy(engine = eng)) }
                                        )
                                        Text(
                                            text = if (isHw) strings.engineHardwareHint else strings.engineSoftwareHint,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (isHw) colors.gradientStart else colors.textSecondary
                                        )
                                    }

                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = strings.codecLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.textSecondary
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            VideoCodec.entries.forEach { codec ->
                                                val label = if (codec == VideoCodec.H264) {
                                                    "${codec.label} (${strings.defaultTag})"
                                                } else {
                                                    codec.label
                                                }
                                                SelectableChip(
                                                    text = label,
                                                    selected = config.codec == codec,
                                                    onClick = { onUpdateConfig(config.copy(codec = codec)) },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                        if (config.codec == VideoCodec.H265) {
                                            Text(strings.hevcHint, style = MaterialTheme.typography.bodySmall, color = colors.warning)
                                        } else if (config.codec == VideoCodec.AV1) {
                                            Text(strings.av1Hint, style = MaterialTheme.typography.bodySmall, color = colors.warning)
                                        }
                                    }

                                    Column {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(strings.rfLabel, style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                                            Text("RF ${config.rf}", style = MaterialTheme.typography.labelLarge, color = colors.gradientStart)
                                        }
                                        Slider(
                                            value = config.rf.toFloat(),
                                            valueRange = 16f..32f,
                                            steps = 15,
                                            onValueChange = { v -> onUpdateConfig(config.copy(rf = v.roundToInt().coerceIn(16, 32))) },
                                            colors = SliderDefaults.colors(
                                                thumbColor = colors.gradientStart,
                                                activeTrackColor = colors.gradientStart,
                                                inactiveTrackColor = colors.glassCardAlt
                                            )
                                        )
                                    }

                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(strings.speedLabel, style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                                        if (isHw) {
                                            Text(strings.hwSpeedManaged, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                        } else {
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                EncoderSpeed.entries.forEach { sp ->
                                                    SelectableChip(
                                                        text = sp.label,
                                                        selected = config.speed == sp,
                                                        onClick = { onUpdateConfig(config.copy(speed = sp)) },
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(strings.framerateLabel, style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            TargetFramerate.entries.forEach { fps ->
                                                SelectableChip(
                                                    text = strings.fpsLabel[fps] ?: fps.name,
                                                    selected = config.framerate == fps,
                                                    onClick = { onUpdateConfig(config.copy(framerate = fps)) },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                    }

                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(strings.audioLabel, style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            AudioMode.entries.forEach { mode ->
                                                SelectableChip(
                                                    text = strings.audioLabelMap[mode] ?: mode.name,
                                                    selected = config.audioMode == mode,
                                                    onClick = { onUpdateConfig(config.copy(audioMode = mode)) }
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = strings.autoCropLabel,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.textPrimary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Switch(
                                            checked = config.autoCrop,
                                            onCheckedChange = { onUpdateConfig(config.copy(autoCrop = it)) }
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = strings.fastStartLabel,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.textPrimary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Switch(
                                            checked = config.fastStart,
                                            onCheckedChange = { onUpdateConfig(config.copy(fastStart = it)) }
                                        )
                                    }

                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = strings.commandPreviewLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textSecondary
                                        )
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = colors.glassCardAlt,
                                                border = BorderStroke(1.dp, colors.glassBorder)
                                            ) {
                                                Text(
                                                    text = HandBrakeCommandBuilder.formatDisplayCommand(primaryVideo, config),
                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                        fontFamily = FontFamily.Monospace
                                                    ),
                                                    color = colors.gradientStart,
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
                }

                item { Spacer(modifier = Modifier.height(6.dp)) }
            }

            // Sticky bottom CTA
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.glassCard)
            ) {
                HorizontalDivider(color = colors.glassBorder)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    GradientPillButton(
                        text = if (videos.size > 1) strings.startQueueCompression(videos.size) else strings.startCompression,
                        icon = Icons.Rounded.PlayArrow,
                        isHardwareAccent = isHw,
                        onClick = onStartCompression,
                        modifier = Modifier.fillMaxWidth(),
                        height = 56.dp
                    )
                }
            }
        }
    }

    // 5-Second Real Sample Preview Dialog (unchanged logic)
    when (previewState) {
        Preview5sState.Hidden -> Unit
        Preview5sState.Loading -> {
            AlertDialog(
                onDismissRequest = onDismiss5sTest,
                containerColor = colors.glassCard,
                title = { Text(strings.test5sBtn, color = colors.textPrimary) },
                text = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        CircularProgressIndicator(color = colors.gradientStart, modifier = Modifier.size(28.dp))
                        Text(strings.test5sRendering, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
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
                containerColor = colors.glassCard,
                title = { Text(strings.errorTitle, color = colors.error) },
                text = { Text(previewState.message, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary) },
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
                containerColor = colors.glassCard,
                title = { Text(strings.test5sReadyTitle, color = colors.textPrimary, style = MaterialTheme.typography.titleMedium) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .clip(RoundedCornerShape(14.dp))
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
                            color = colors.textSecondary
                        )
                        Text(
                            text = "${strings.test5sSizeLabel}: ${formatMb(previewState.sampleSizeMb)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.success
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        onDismiss5sTest()
                        onStartCompression()
                    }) {
                        Text(strings.test5sUseAndStart, color = colors.gradientStart, fontWeight = FontWeight.Bold)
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
private fun PresetChip(
    title: String,
    sub: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalPocketColors.current
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) colors.gradientStart.copy(alpha = 0.12f) else colors.glassCardAlt,
        border = if (selected) BorderStroke(1.dp, colors.gradientStart) else null
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = if (selected) colors.gradientStart else colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SelectableChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalPocketColors.current
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) colors.gradientStart.copy(alpha = 0.12f) else colors.glassCardAlt,
        border = if (selected) BorderStroke(1.dp, colors.gradientStart) else null
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) colors.gradientStart else colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

fun formatClockMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val m = totalSec / 60L
    val s = totalSec % 60L
    return String.format(Locale.US, "%02d:%02d", m, s)
}

fun formatEtaDuration(seconds: Int): String {
    val s = seconds.coerceAtLeast(0)
    val m = s / 60
    val rem = s % 60
    return if (m > 0) "${m}m ${rem}s" else "${rem}s"
}
