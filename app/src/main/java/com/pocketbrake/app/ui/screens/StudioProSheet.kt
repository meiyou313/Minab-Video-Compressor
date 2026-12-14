package com.pocketbrake.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Preview
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.pocketbrake.app.engine.HandBrakeCommandBuilder
import com.pocketbrake.app.model.AspectCropPreset
import com.pocketbrake.app.model.AudioCodecChoice
import com.pocketbrake.app.model.AudioMode
import com.pocketbrake.app.model.AudioSampleRate
import com.pocketbrake.app.model.CompressionConfig
import com.pocketbrake.app.model.CompressionEngine
import com.pocketbrake.app.model.CompressionPreset
import com.pocketbrake.app.model.DenoiseLevel
import com.pocketbrake.app.model.EncoderProfile
import com.pocketbrake.app.model.EncoderSpeed
import com.pocketbrake.app.model.EncoderTune
import com.pocketbrake.app.model.FramerateMode
import com.pocketbrake.app.model.OutputContainer
import com.pocketbrake.app.model.OutputMode
import com.pocketbrake.app.model.SavedUserPreset
import com.pocketbrake.app.model.SubtitleMode
import com.pocketbrake.app.model.TargetFramerate
import com.pocketbrake.app.model.VideoCodec
import com.pocketbrake.app.model.VideoInfo
import com.pocketbrake.app.model.VideoRotation
import com.pocketbrake.app.model.WatermarkPosition
import com.pocketbrake.app.ui.components.EditorialSecondaryButton
import com.pocketbrake.app.ui.components.EditorialSegmentedControl
import com.pocketbrake.app.ui.components.SegmentOption
import com.pocketbrake.app.ui.components.TactileChip
import com.pocketbrake.app.ui.components.ltrIsolate
import com.pocketbrake.app.ui.i18n.LocalAppStrings
import com.pocketbrake.app.ui.theme.LocalMinabColors
import com.pocketbrake.app.ui.theme.MinabMono
import com.pocketbrake.app.ui.theme.MinabRadius
import com.pocketbrake.app.ui.theme.MinabSpace
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudioProSheetContent(
    primaryVideo: VideoInfo,
    videoCount: Int,
    config: CompressionConfig,
    savedPresets: List<SavedUserPreset>,
    targetVideoBitrateKbps: Int,
    onUpdateConfig: (CompressionConfig) -> Unit,
    onSelectPreset: (CompressionPreset) -> Unit,
    onReset: () -> Unit,
    onSaveCustomPreset: (String) -> Unit,
    onDeleteCustomPreset: (String) -> Unit,
    onPickSrtFile: () -> Unit,
    onPickWatermarkImage: () -> Unit,
    onRun5sTest: () -> Unit,
    onClose: () -> Unit
) {
    val colors = LocalMinabColors.current
    val strings = LocalAppStrings.current
    var activeTab by remember { mutableIntStateOf(0) }
    var showSavePresetDialog by remember { mutableStateOf(false) }

    val isHw = config.engine == CompressionEngine.HARDWARE_MEDIACODEC &&
        !HandBrakeCommandBuilder.requiresSoftwareEngine(config)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
    ) {
        // Sticky Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = MinabSpace.Lg, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = strings.advancedSheetTitle,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.ink
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { showSavePresetDialog = true }) {
                    Icon(
                        imageVector = Icons.Rounded.BookmarkAdd,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.savePresetBtn, style = MaterialTheme.typography.labelMedium, color = colors.accent)
                }
                TextButton(onClick = onReset) {
                    Text(strings.resetDefaultsBtn, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, contentDescription = strings.close, tint = colors.inkSecondary)
                }
            }
        }

        // 3-Tab Segmented Switch
        Box(modifier = Modifier.padding(horizontal = MinabSpace.Lg, vertical = 6.dp)) {
            EditorialSegmentedControl(
                options = listOf(
                    SegmentOption(0, strings.tabHandBrake),
                    SegmentOption(1, strings.tabEditFilters),
                    SegmentOption(2, strings.tabAudioOutput)
                ),
                selected = activeTab,
                onSelect = { activeTab = it },
                useAccentFill = true,
                height = 38.dp
            )
        }
        HorizontalDivider(color = colors.border)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = MinabSpace.Lg, vertical = MinabSpace.Md),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            when (activeTab) {
                0 -> {
                    // --- TAB 1: HANDBRAKE & QUALITY ---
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

                    HorizontalDivider(color = colors.border)

                    // Target MB + 2-Pass
                    val isTargetSize = config.preset == CompressionPreset.TARGET_SIZE
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(strings.targetSizeToggle, style = MaterialTheme.typography.bodyMedium, color = colors.ink, modifier = Modifier.weight(1f))
                            Switch(
                                checked = isTargetSize,
                                onCheckedChange = { checked ->
                                    if (checked) onSelectPreset(CompressionPreset.TARGET_SIZE)
                                    else onSelectPreset(CompressionPreset.BALANCED)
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
                                Text(strings.targetMbLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary, modifier = Modifier.weight(1f))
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
                                        text = ltrIsolate("$mb MB"),
                                        selected = config.targetSizeMb == mb,
                                        onClick = { onUpdateConfig(config.copy(targetSizeMb = mb)) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            Text(
                                text = strings.targetBitrateHint(targetVideoBitrateKbps),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkSecondary
                            )
                            SheetSwitchRow(
                                label = strings.twoPassLabel,
                                checked = config.twoPass,
                                onCheckedChange = { onUpdateConfig(config.copy(twoPass = it)) }
                            )
                        }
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

                    // Encoder Tune (HandBrake)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(strings.tuneLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            EncoderTune.entries.forEach { tune ->
                                TactileChip(
                                    text = tune.label,
                                    selected = config.tune == tune,
                                    onClick = { onUpdateConfig(config.copy(tune = tune)) }
                                )
                            }
                        }
                    }

                    // Profile + Framerate + CFR + 10-bit
                    if (config.codec == VideoCodec.H264) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(strings.profileLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                EncoderProfile.entries.forEach { prof ->
                                    TactileChip(
                                        text = prof.label,
                                        selected = config.encoderProfile == prof,
                                        onClick = { onUpdateConfig(config.copy(encoderProfile = prof)) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(strings.framerateLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TargetFramerate.entries.forEach { fps ->
                                TactileChip(
                                    text = ltrIsolate(strings.fpsLabel[fps] ?: fps.name),
                                    selected = config.framerate == fps,
                                    onClick = { onUpdateConfig(config.copy(framerate = fps)) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    SheetSwitchRow(
                        label = strings.cfrLabel,
                        checked = config.framerateMode == FramerateMode.CFR,
                        onCheckedChange = { cfr ->
                            onUpdateConfig(config.copy(framerateMode = if (cfr) FramerateMode.CFR else FramerateMode.VFR))
                        }
                    )

                    if (config.codec == VideoCodec.H265 || config.codec == VideoCodec.AV1) {
                        SheetSwitchRow(
                            label = strings.tenBitLabel,
                            checked = config.tenBitColor,
                            onCheckedChange = { onUpdateConfig(config.copy(tenBitColor = it)) }
                        )
                    }

                    if (savedPresets.isNotEmpty()) {
                        HorizontalDivider(color = colors.border)
                        Text(strings.savedPresetsLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                        savedPresets.forEach { preset ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(MinabRadius.Control))
                                    .clickable {
                                        onUpdateConfig(
                                            preset.config.copy(
                                                trimStartMs = config.trimStartMs,
                                                trimEndMs = config.trimEndMs
                                            )
                                        )
                                    }
                                    .padding(vertical = 6.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(preset.name, style = MaterialTheme.typography.titleSmall, color = colors.ink)
                                    Text(
                                        text = ltrIsolate("${preset.config.codec.label} · RF ${preset.config.rf} · ${strings.resLabel[preset.config.resolution] ?: ""}"),
                                        style = MinabMono.bodySmall,
                                        color = colors.inkSecondary
                                    )
                                }
                                IconButton(onClick = { onDeleteCustomPreset(preset.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = colors.danger, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    EditorialSecondaryButton(
                        text = strings.test5sBtn,
                        icon = Icons.Rounded.Preview,
                        textColor = colors.accent,
                        borderColor = colors.accent.copy(alpha = 0.4f),
                        containerColor = colors.accentSoft,
                        onClick = onRun5sTest,
                        modifier = Modifier.fillMaxWidth(),
                        height = 44.dp
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(strings.commandPreviewLabel, style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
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

                1 -> {
                    // --- TAB 2: EDIT & FILTERS ---
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(strings.outputModeLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutputMode.entries.filter {
                                it != OutputMode.MERGE_VIDEOS || videoCount > 1
                            }.forEach { mode ->
                                TactileChip(
                                    text = strings.outputModeNames[mode] ?: mode.name,
                                    selected = config.outputMode == mode,
                                    onClick = { onUpdateConfig(config.copy(outputMode = mode)) }
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = colors.border)

                    // Aspect Ratio Crop & Auto-Crop
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(strings.aspectCropLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AspectCropPreset.entries.forEach { aspect ->
                                TactileChip(
                                    text = ltrIsolate(aspect.label),
                                    selected = config.aspectCrop == aspect,
                                    onClick = { onUpdateConfig(config.copy(aspectCrop = aspect)) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    SheetSwitchRow(
                        label = strings.autoCropLabel,
                        checked = config.autoCrop,
                        onCheckedChange = { onUpdateConfig(config.copy(autoCrop = it)) }
                    )

                    // Rotate & Flip
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(strings.rotateLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            VideoRotation.entries.forEach { rot ->
                                TactileChip(
                                    text = ltrIsolate("${rot.degrees}°"),
                                    selected = config.rotation == rot,
                                    onClick = { onUpdateConfig(config.copy(rotation = rot)) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    SheetSwitchRow(
                        label = strings.flipLabel,
                        checked = config.flipHorizontal,
                        onCheckedChange = { onUpdateConfig(config.copy(flipHorizontal = it)) }
                    )

                    // Playback Speed
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(strings.speedMultLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                            Text(ltrIsolate(String.format(Locale.US, "%.2g×", config.speedMultiplier)), style = MinabMono.label, color = colors.accent)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(0.5f, 1.0f, 1.5f, 2.0f, 4.0f).forEach { spd ->
                                TactileChip(
                                    text = ltrIsolate(if (spd == 1.0f) "1×" else "${spd}×"),
                                    selected = kotlin.math.abs(config.speedMultiplier - spd) < 0.05f,
                                    onClick = { onUpdateConfig(config.copy(speedMultiplier = spd)) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = colors.border)

                    // Denoise, Sharpen, Deinterlace
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(strings.denoiseLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            DenoiseLevel.entries.forEach { dn ->
                                TactileChip(
                                    text = strings.denoiseNames[dn] ?: dn.name,
                                    selected = config.denoise == dn,
                                    onClick = { onUpdateConfig(config.copy(denoise = dn)) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    SheetSwitchRow(
                        label = strings.sharpenLabel,
                        checked = config.sharpen,
                        onCheckedChange = { onUpdateConfig(config.copy(sharpen = it)) }
                    )
                    SheetSwitchRow(
                        label = strings.deinterlaceLabel,
                        checked = config.deinterlace,
                        onCheckedChange = { onUpdateConfig(config.copy(deinterlace = it)) }
                    )
                    SheetSwitchRow(
                        label = strings.grayscaleLabel,
                        checked = config.grayscale,
                        onCheckedChange = { onUpdateConfig(config.copy(grayscale = it)) }
                    )
                    SheetSwitchRow(
                        label = strings.hdrToSdrLabel,
                        checked = config.hdrToSdr,
                        onCheckedChange = { onUpdateConfig(config.copy(hdrToSdr = it)) }
                    )

                    // Color Sliders: Brightness / Contrast / Saturation
                    CompactFilterSlider(
                        label = strings.brightnessLabel,
                        valueText = String.format(Locale.US, "%+.2f", config.brightness),
                        value = config.brightness,
                        range = -0.35f..0.35f,
                        onValueChange = { onUpdateConfig(config.copy(brightness = it)) }
                    )
                    CompactFilterSlider(
                        label = strings.contrastLabel,
                        valueText = String.format(Locale.US, "%.2f", config.contrast),
                        value = config.contrast,
                        range = 0.7f..1.4f,
                        onValueChange = { onUpdateConfig(config.copy(contrast = it)) }
                    )
                    CompactFilterSlider(
                        label = strings.saturationLabel,
                        valueText = String.format(Locale.US, "%.2f", config.saturation),
                        value = config.saturation,
                        range = 0f..1.6f,
                        onValueChange = { onUpdateConfig(config.copy(saturation = it)) }
                    )

                    HorizontalDivider(color = colors.border)

                    // Watermark (Text or Image Logo)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(strings.watermarkLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                        OutlinedTextField(
                            value = config.watermarkText,
                            onValueChange = { onUpdateConfig(config.copy(watermarkText = it.take(40))) },
                            placeholder = { Text(strings.watermarkTextHint, style = MaterialTheme.typography.bodySmall) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TactileChip(
                                text = strings.watermarkPickImage,
                                selected = !config.watermarkImageUriString.isNullOrBlank(),
                                onClick = onPickWatermarkImage,
                                modifier = Modifier.weight(1f)
                            )
                            if (config.watermarkText.isNotBlank() || !config.watermarkImageUriString.isNullOrBlank()) {
                                TactileChip(
                                    text = strings.watermarkClear,
                                    selected = false,
                                    onClick = { onUpdateConfig(config.copy(watermarkText = "", watermarkImageUriString = null)) }
                                )
                            }
                        }
                        if (config.watermarkText.isNotBlank() || !config.watermarkImageUriString.isNullOrBlank()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                WatermarkPosition.entries.forEach { pos ->
                                    TactileChip(
                                        text = pos.label,
                                        selected = config.watermarkPosition == pos,
                                        onClick = { onUpdateConfig(config.copy(watermarkPosition = pos)) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                else -> {
                    // --- TAB 3: AUDIO, SUBTITLES & PRIVACY OUTPUT ---
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(strings.audioLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(AudioMode.AAC_128, AudioMode.AAC_96, AudioMode.AAC_192).forEach { mode ->
                                TactileChip(
                                    text = ltrIsolate(strings.audioLabelMap[mode] ?: mode.name),
                                    selected = config.audioMode == mode,
                                    onClick = { onUpdateConfig(config.copy(audioMode = mode)) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(AudioMode.COPY, AudioMode.MUTE).forEach { mode ->
                                TactileChip(
                                    text = strings.audioLabelMap[mode] ?: mode.name,
                                    selected = config.audioMode == mode,
                                    onClick = { onUpdateConfig(config.copy(audioMode = mode)) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(strings.audioCodecLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AudioCodecChoice.entries.forEach { ac ->
                                TactileChip(
                                    text = ac.label,
                                    selected = config.audioCodec == ac,
                                    onClick = { onUpdateConfig(config.copy(audioCodec = ac)) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(strings.audioSampleRateLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AudioSampleRate.entries.forEach { sr ->
                                val lbl = when (sr) {
                                    AudioSampleRate.AUTO -> "Auto"
                                    AudioSampleRate.HZ_44100 -> "44.1 kHz"
                                    AudioSampleRate.HZ_48000 -> "48 kHz"
                                }
                                TactileChip(
                                    text = ltrIsolate(lbl),
                                    selected = config.audioSampleRate == sr,
                                    onClick = { onUpdateConfig(config.copy(audioSampleRate = sr)) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    if (primaryVideo.audioTrackCount > 1) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(strings.audioTrackLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                for (i in 0 until primaryVideo.audioTrackCount.coerceAtMost(4)) {
                                    TactileChip(
                                        text = ltrIsolate("#${i + 1}"),
                                        selected = config.audioTrackIndex == i,
                                        onClick = { onUpdateConfig(config.copy(audioTrackIndex = i)) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    SheetSwitchRow(
                        label = strings.audioMonoLabel,
                        checked = config.audioMono,
                        onCheckedChange = { onUpdateConfig(config.copy(audioMono = it)) }
                    )
                    SheetSwitchRow(
                        label = strings.audioNormalizeLabel,
                        checked = config.audioNormalize,
                        onCheckedChange = { onUpdateConfig(config.copy(audioNormalize = it)) }
                    )

                    HorizontalDivider(color = colors.border)

                    // Subtitles
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(strings.subtitleLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TactileChip(
                                text = strings.subtitleNone,
                                selected = config.subtitleMode == SubtitleMode.NONE,
                                onClick = { onUpdateConfig(config.copy(subtitleMode = SubtitleMode.NONE)) },
                                modifier = Modifier.weight(1f)
                            )
                            TactileChip(
                                text = strings.subtitleKeep,
                                selected = config.subtitleMode == SubtitleMode.COPY,
                                onClick = { onUpdateConfig(config.copy(subtitleMode = SubtitleMode.COPY)) },
                                modifier = Modifier.weight(1f)
                            )
                            TactileChip(
                                text = strings.subtitlePickSrt,
                                selected = config.subtitleMode == SubtitleMode.BURN_SRT,
                                onClick = onPickSrtFile,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    HorizontalDivider(color = colors.border)

                    SheetSwitchRow(
                        label = strings.keepChaptersLabel,
                        checked = config.keepChapters,
                        onCheckedChange = { onUpdateConfig(config.copy(keepChapters = it)) }
                    )
                    SheetSwitchRow(
                        label = strings.stripMetadataLabel,
                        checked = config.stripMetadata,
                        onCheckedChange = { onUpdateConfig(config.copy(stripMetadata = it)) }
                    )
                    SheetSwitchRow(
                        label = strings.fastStartLabel,
                        checked = config.fastStart && (config.container == OutputContainer.MP4 || config.container == OutputContainer.MOV),
                        enabled = config.container == OutputContainer.MP4 || config.container == OutputContainer.MOV,
                        onCheckedChange = { onUpdateConfig(config.copy(fastStart = it)) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }

    if (showSavePresetDialog) {
        var presetName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSavePresetDialog = false },
            containerColor = colors.surface,
            title = { Text(strings.savePresetTitle, color = colors.ink) },
            text = {
                OutlinedTextField(
                    value = presetName,
                    onValueChange = { presetName = it.take(30) },
                    placeholder = { Text(strings.presetNameHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    enabled = presetName.isNotBlank(),
                    onClick = {
                        onSaveCustomPreset(presetName.trim())
                        showSavePresetDialog = false
                    }
                ) {
                    Text(strings.savePresetBtn, color = colors.accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSavePresetDialog = false }) {
                    Text(strings.close, color = colors.ink)
                }
            }
        )
    }
}

@Composable
private fun SheetSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true
) {
    val colors = LocalMinabColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (enabled) colors.ink else colors.inkMuted,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun CompactFilterSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    val colors = LocalMinabColors.current
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
            Text(ltrIsolate(valueText), style = MinabMono.bodySmall, color = colors.accent)
        }
        Slider(
            value = value,
            valueRange = range,
            onValueChange = onValueChange,
            colors = SliderDefaults.colors(
                thumbColor = colors.accent,
                activeTrackColor = colors.accent,
                inactiveTrackColor = colors.surfaceSubtle
            )
        )
    }
}
