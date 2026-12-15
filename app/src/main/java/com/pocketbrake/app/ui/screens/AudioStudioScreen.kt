package com.pocketbrake.app.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketbrake.app.engine.AudioJobResult
import com.pocketbrake.app.engine.AudioStudioEngine
import com.pocketbrake.app.engine.MediaStoreOutputManager
import com.pocketbrake.app.model.AspectCropPreset
import com.pocketbrake.app.model.AudioClipInfo
import com.pocketbrake.app.model.AudioOutputFormat
import com.pocketbrake.app.model.AudioSplitMode
import com.pocketbrake.app.model.AudioStudioTab
import com.pocketbrake.app.model.AudioVisualStyle
import com.pocketbrake.app.ui.components.EditorialPrimaryButton
import com.pocketbrake.app.ui.components.EditorialSecondaryButton
import com.pocketbrake.app.ui.components.EditorialSegmentedControl
import com.pocketbrake.app.ui.components.SegmentOption
import com.pocketbrake.app.ui.components.TactileChip
import com.pocketbrake.app.ui.components.formatBytesReadable
import com.pocketbrake.app.ui.components.formatClockMs
import com.pocketbrake.app.ui.components.ltrIsolate
import com.pocketbrake.app.ui.i18n.LocalAppStrings
import com.pocketbrake.app.ui.theme.LocalMinabColors
import com.pocketbrake.app.ui.theme.MinabMono
import com.pocketbrake.app.ui.theme.MinabRadius
import com.pocketbrake.app.ui.theme.MinabSpace
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun AudioStudioScreen(
    initialTab: AudioStudioTab,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalMinabColors.current
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    val engine = remember { AudioStudioEngine(context.applicationContext) }
    val outputManager = remember { MediaStoreOutputManager(context.applicationContext) }

    DisposableEffect(Unit) {
        onDispose { engine.cancel() }
    }

    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }
    var clips by remember { mutableStateOf<List<AudioClipInfo>>(emptyList()) }
    var coverImageUri by remember { mutableStateOf<Uri?>(null) }

    // Compress / format options
    var outFormat by remember { mutableStateOf(AudioOutputFormat.MP3) }
    var bitrateKbps by remember { mutableIntStateOf(128) }
    var mono by remember { mutableStateOf(false) }
    var denoise by remember { mutableStateOf(false) }
    var sampleRateHz by remember { mutableStateOf<Int?>(null) }

    // Edit / merge options
    var trimStartSec by remember { mutableFloatStateOf(0f) }
    var trimEndSec by remember { mutableStateOf<Float?>(null) }
    var speedMult by remember { mutableFloatStateOf(1f) }
    var boostDb by remember { mutableFloatStateOf(0f) }
    var fadeSec by remember { mutableFloatStateOf(0f) }
    var normalize by remember { mutableStateOf(false) }

    // Auto-split options
    var splitMode by remember { mutableStateOf(AudioSplitMode.EQUAL_PARTS) }
    var partsCount by remember { mutableIntStateOf(3) }
    var chunkSecText by remember { mutableStateOf("60") }
    var maxMbText by remember { mutableStateOf("5") }
    var splitKeepOriginal by remember { mutableStateOf(true) }

    // Audio + Image -> MP4 options
    var visualStyle by remember { mutableStateOf(AudioVisualStyle.LIVE_WAVEFORM) }
    var videoAspect by remember { mutableStateOf(AspectCropPreset.R16_9) }

    var isBusy by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var statusLabel by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var jobResult by remember { mutableStateOf<AudioJobResult?>(null) }

    val multiAudioPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            errorMsg = null
            jobResult = null
            scope.launch {
                val probed = uris.mapNotNull { u -> runCatching { engine.probeAudio(u) }.getOrNull() }
                clips = probed
                trimStartSec = 0f
                trimEndSec = null
            }
        }
    }

    val singleAudioPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            errorMsg = null
            jobResult = null
            scope.launch {
                runCatching { engine.probeAudio(uri) }.getOrNull()?.let {
                    clips = listOf(it)
                    trimStartSec = 0f
                    trimEndSec = null
                }
            }
        }
    }

    val coverPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            coverImageUri = uri
            jobResult = null
        }
    }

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
                .height(52.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = colors.ink)
            }
            Text(
                text = strings.v3.audioStudioTitle,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.ink
            )
        }

        // 4-tab switcher
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = MinabSpace.Lg, vertical = 4.dp)
        ) {
            EditorialSegmentedControl(
                options = listOf(
                    SegmentOption(AudioStudioTab.COMPRESS, strings.v3.audioTabCompress),
                    SegmentOption(AudioStudioTab.EDIT_MERGE, strings.v3.audioTabEdit),
                    SegmentOption(AudioStudioTab.AUTO_SPLIT, strings.v3.audioTabSplit),
                    SegmentOption(AudioStudioTab.AUDIO_TO_VIDEO, strings.v3.audioTabVideo)
                ),
                selected = activeTab,
                onSelect = {
                    activeTab = it
                    jobResult = null
                    errorMsg = null
                },
                useAccentFill = true,
                height = 38.dp,
                compact = true
            )
        }
        HorizontalDivider(color = colors.border, modifier = Modifier.padding(top = 6.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = MinabSpace.Lg, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Audio Picker Card
            Surface(
                shape = RoundedCornerShape(MinabRadius.Card),
                color = colors.surface,
                border = BorderStroke(1.dp, if (clips.isNotEmpty()) colors.accent.copy(alpha = 0.45f) else colors.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(MinabRadius.Card))
                    .clickable {
                        if (activeTab == AudioStudioTab.AUTO_SPLIT || activeTab == AudioStudioTab.AUDIO_TO_VIDEO) {
                            singleAudioPicker.launch(arrayOf("audio/*"))
                        } else {
                            multiAudioPicker.launch(arrayOf("audio/*"))
                        }
                    }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.accentSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.AudioFile, contentDescription = null, tint = colors.accent)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (clips.isEmpty()) {
                                if (activeTab == AudioStudioTab.AUTO_SPLIT || activeTab == AudioStudioTab.AUDIO_TO_VIDEO) strings.v3.pickAudioBtn else strings.v3.pickAudioMultiBtn
                            } else if (clips.size == 1) {
                                ltrIsolate(clips.first().displayName)
                            } else {
                                "${clips.size} audio files selected"
                            },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (clips.isNotEmpty()) {
                            val totalMs = clips.sumOf { it.durationMs }
                            val totalSize = clips.sumOf { it.sizeBytes }
                            Text(
                                text = ltrIsolate("${formatClockMs(totalMs)} · ${formatBytesReadable(totalSize)} · ${clips.first().bitrateKbps}k"),
                                style = MinabMono.bodySmall,
                                color = colors.inkSecondary
                            )
                        }
                    }
                    if (clips.isNotEmpty()) {
                        IconButton(onClick = { clips = emptyList(); jobResult = null }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = null, tint = colors.inkMuted, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            if (clips.isNotEmpty()) {
                when (activeTab) {
                    AudioStudioTab.COMPRESS -> {
                        AudioFormatSection(outFormat) { outFormat = it }
                        if (!outFormat.lossless) {
                            Text("${strings.bitrateLabel}: ${bitrateKbps} kbps", style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                listOf(32, 64, 96, 128, 192, 320).forEach { kb ->
                                    TactileChip(ltrIsolate("${kb}k"), bitrateKbps == kb, { bitrateKbps = kb }, Modifier.weight(1f), height = 30.dp)
                                }
                            }
                        }
                        Text(strings.audioSampleRateLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(null to "Auto", 22050 to "22k", 44100 to "44.1k", 48000 to "48k").forEach { (hz, lbl) ->
                                TactileChip(ltrIsolate(lbl), sampleRateHz == hz, { sampleRateHz = hz }, Modifier.weight(1f), height = 30.dp)
                            }
                        }
                        AudioSwitchRow(strings.audioMonoLabel, mono) { mono = it }
                        AudioSwitchRow(strings.v3.audioDenoiseLabel, denoise) { denoise = it }
                    }

                    AudioStudioTab.EDIT_MERGE -> {
                        AudioFormatSection(outFormat) { outFormat = it }
                        if (!outFormat.lossless) {
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                listOf(64, 96, 128, 192, 256).forEach { kb ->
                                    TactileChip(ltrIsolate("${kb}k"), bitrateKbps == kb, { bitrateKbps = kb }, Modifier.weight(1f), height = 30.dp)
                                }
                            }
                        }
                        if (clips.size == 1) {
                            val durSec = (clips.first().durationMs / 1000f).coerceAtLeast(2f)
                            val curEnd = (trimEndSec ?: durSec).coerceIn(trimStartSec + 1f, durSec)
                            Text(
                                text = ltrIsolate("${strings.trimLabel}: ${String.format(Locale.US, "%.1fs → %.1fs", trimStartSec, curEnd)}"),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.inkSecondary
                            )
                            Slider(
                                value = trimStartSec,
                                valueRange = 0f..(curEnd - 1f).coerceAtLeast(0.5f),
                                onValueChange = { trimStartSec = it },
                                colors = SliderDefaults.colors(thumbColor = colors.accent, activeTrackColor = colors.accent)
                            )
                            Slider(
                                value = curEnd,
                                valueRange = (trimStartSec + 1f).coerceAtMost(durSec)..durSec,
                                onValueChange = { trimEndSec = it },
                                colors = SliderDefaults.colors(thumbColor = colors.accent, activeTrackColor = colors.accent)
                            )
                        }
                        Text(
                            text = "${strings.speedMultLabel}: ${ltrIsolate(String.format(Locale.US, "%.2f×", speedMult))}",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.inkSecondary
                        )
                        Slider(
                            value = speedMult,
                            valueRange = 0.5f..3.0f,
                            onValueChange = { speedMult = (it * 20f).roundToInt() / 20f },
                            colors = SliderDefaults.colors(thumbColor = colors.accent, activeTrackColor = colors.accent)
                        )
                        Text(
                            text = "${strings.v3.volumeBoostLabel}: ${ltrIsolate(String.format(Locale.US, "%+.0f dB", boostDb))}",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.inkSecondary
                        )
                        Slider(
                            value = boostDb,
                            valueRange = -6f..18f,
                            onValueChange = { boostDb = it.roundToInt().toFloat() },
                            colors = SliderDefaults.colors(thumbColor = colors.accent, activeTrackColor = colors.accent)
                        )
                        Text(strings.v3.fadeInOutLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(0f to "Off", 0.5f to "0.5s", 1.5f to "1.5s", 3.0f to "3.0s").forEach { (sec, lbl) ->
                                TactileChip(ltrIsolate(lbl), abs(fadeSec - sec) < 0.05f, { fadeSec = sec }, Modifier.weight(1f))
                            }
                        }
                        AudioSwitchRow(strings.audioNormalizeLabel, normalize) { normalize = it }
                        AudioSwitchRow(strings.v3.audioDenoiseLabel, denoise) { denoise = it }
                    }

                    AudioStudioTab.AUTO_SPLIT -> {
                        val primary = clips.first()
                        EditorialSegmentedControl(
                            options = listOf(
                                SegmentOption(AudioSplitMode.EQUAL_PARTS, strings.v3.splitByParts),
                                SegmentOption(AudioSplitMode.BY_DURATION, strings.v3.splitByDuration),
                                SegmentOption(AudioSplitMode.BY_MAX_MB, strings.v3.splitBySize)
                            ),
                            selected = splitMode,
                            onSelect = { splitMode = it },
                            useAccentFill = true,
                            height = 36.dp,
                            compact = true
                        )

                        when (splitMode) {
                            AudioSplitMode.EQUAL_PARTS -> {
                                Text("${strings.v3.partsCountLabel}: $partsCount", style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(2, 3, 4, 5, 6, 8).forEach { n ->
                                        TactileChip("$n", partsCount == n, { partsCount = n }, Modifier.weight(1f), height = 32.dp)
                                    }
                                }
                            }
                            AudioSplitMode.BY_DURATION -> {
                                OutlinedTextField(
                                    value = chunkSecText,
                                    onValueChange = { chunkSecText = it.filter(Char::isDigit).take(5) },
                                    label = { Text(strings.v3.chunkDurationLabel) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("30", "60", "180", "300").forEach { sec ->
                                        TactileChip(ltrIsolate("${sec}s"), chunkSecText == sec, { chunkSecText = sec }, Modifier.weight(1f), height = 30.dp)
                                    }
                                }
                            }
                            AudioSplitMode.BY_MAX_MB -> {
                                OutlinedTextField(
                                    value = maxMbText,
                                    onValueChange = { maxMbText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(5) },
                                    label = { Text(strings.v3.maxSizeMbLabel) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("2", "5", "10", "20").forEach { mb ->
                                        TactileChip(ltrIsolate("${mb}MB"), maxMbText == mb, { maxMbText = mb }, Modifier.weight(1f), height = 30.dp)
                                    }
                                }
                            }
                        }

                        AudioSwitchRow("Keep original codec (Instant)", splitKeepOriginal) { splitKeepOriginal = it }
                        if (!splitKeepOriginal) {
                            AudioFormatSection(outFormat) { outFormat = it }
                            if (!outFormat.lossless) {
                                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    listOf(64, 96, 128, 192).forEach { kb ->
                                        TactileChip(ltrIsolate("${kb}k"), bitrateKbps == kb, { bitrateKbps = kb }, Modifier.weight(1f), height = 30.dp)
                                    }
                                }
                            }
                        }

                        val previewSegs = remember(primary, splitMode, partsCount, chunkSecText, maxMbText, splitKeepOriginal, bitrateKbps) {
                            AudioStudioEngine.computeAudioSplitSegments(
                                totalDurationSec = (primary.durationMs / 1000f).coerceAtLeast(2f),
                                mode = splitMode,
                                partsCount = partsCount,
                                chunkDurationSec = chunkSecText.toIntOrNull() ?: 60,
                                maxSizeMb = maxMbText.toFloatOrNull() ?: 5f,
                                effectiveBitrateKbps = if (splitKeepOriginal) primary.bitrateKbps else bitrateKbps
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(MinabRadius.Control),
                            color = colors.accentSoft,
                            border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Will create ${previewSegs.size} part(s) · ~${String.format(Locale.US, "%.1fs", previewSegs.first().durationSec)} each",
                                style = MinabMono.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.accent,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    AudioStudioTab.AUDIO_TO_VIDEO -> {
                        Surface(
                            shape = RoundedCornerShape(MinabRadius.Card),
                            color = colors.surface,
                            border = BorderStroke(1.dp, if (coverImageUri != null) colors.success.copy(alpha = 0.45f) else colors.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(MinabRadius.Card))
                                .clickable {
                                    coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Rounded.Image, contentDescription = null, tint = if (coverImageUri != null) colors.success else colors.accent)
                                Text(
                                    text = if (coverImageUri != null) "Cover Photo Selected ✓" else strings.v3.pickCoverImageBtn,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.ink
                                )
                            }
                        }

                        EditorialSegmentedControl(
                            options = listOf(
                                SegmentOption(AudioVisualStyle.STATIC_COVER, strings.v3.visualStatic),
                                SegmentOption(AudioVisualStyle.KEN_BURNS_ZOOM, strings.v3.visualKenBurns),
                                SegmentOption(AudioVisualStyle.LIVE_WAVEFORM, strings.v3.visualWaveform)
                            ),
                            selected = visualStyle,
                            onSelect = { visualStyle = it },
                            useAccentFill = true,
                            height = 36.dp,
                            compact = true
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(AspectCropPreset.R16_9, AspectCropPreset.R9_16, AspectCropPreset.R1_1).forEach { asp ->
                                TactileChip(ltrIsolate(asp.label), videoAspect == asp, { videoAspect = asp }, Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            if (isBusy) {
                Surface(
                    shape = RoundedCornerShape(MinabRadius.Card),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(statusLabel.ifBlank { strings.processingTitle }, style = MaterialTheme.typography.labelMedium, color = colors.ink)
                            Text(ltrIsolate("${(progress * 100).roundToInt()}%"), style = MinabMono.bodySmall, color = colors.accent)
                        }
                        LinearProgressIndicator(progress = { progress.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth(), color = colors.accent)
                    }
                }
            }

            errorMsg?.let { err ->
                Surface(
                    shape = RoundedCornerShape(MinabRadius.Control),
                    color = colors.danger.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, colors.danger.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(err, style = MaterialTheme.typography.bodySmall, color = colors.danger, modifier = Modifier.padding(12.dp))
                }
            }

            jobResult?.let { res ->
                Surface(
                    shape = RoundedCornerShape(MinabRadius.Card),
                    color = colors.success.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, colors.success.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = colors.success)
                            Text(
                                text = "${strings.resultTitle} (${res.savedUris.size} file${if (res.savedUris.size > 1) "s" else ""})",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.success
                            )
                        }
                        Text(
                            text = ltrIsolate("${formatBytesReadable(res.totalOriginalBytes)} → ${formatBytesReadable(res.totalOutputBytes)}"),
                            style = MinabMono.metric,
                            color = colors.ink
                        )
                        Text(res.savedFolderLabel, style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                        EditorialSecondaryButton(
                            text = if (res.savedUris.size > 1) strings.v3.shareAllBtn else strings.shareBtn,
                            icon = Icons.Rounded.Share,
                            onClick = {
                                context.startActivity(outputManager.createShareMultipleIntent(res.savedUris, res.mimeType))
                            },
                            modifier = Modifier.fillMaxWidth(),
                            height = 42.dp
                        )
                    }
                }
            }
        }

        // Bottom CTA
        val canStart = clips.isNotEmpty() && !isBusy && (activeTab != AudioStudioTab.AUDIO_TO_VIDEO || coverImageUri != null)
        Surface(color = colors.surface, border = BorderStroke(1.dp, colors.border)) {
            Box(modifier = Modifier.fillMaxWidth().padding(horizontal = MinabSpace.Lg, vertical = MinabSpace.Md)) {
                EditorialPrimaryButton(
                    text = if (isBusy) strings.cancelBtn else strings.v3.startProcessBtn,
                    icon = Icons.Rounded.PlayArrow,
                    enabled = isBusy || canStart,
                    accentOverride = if (isBusy) colors.danger else colors.accent,
                    onClick = {
                        if (isBusy) {
                            engine.cancel()
                            isBusy = false
                            return@EditorialPrimaryButton
                        }
                        isBusy = true
                        progress = 0f
                        errorMsg = null
                        jobResult = null
                        scope.launch {
                            runCatching {
                                when (activeTab) {
                                    AudioStudioTab.COMPRESS -> engine.compressOrConvertBatch(
                                        clips = clips,
                                        format = outFormat,
                                        bitrateKbps = bitrateKbps,
                                        sampleRateHz = sampleRateHz,
                                        mono = mono,
                                        denoise = denoise,
                                        onProgress = { p, lbl -> progress = p; statusLabel = lbl }
                                    )
                                    AudioStudioTab.EDIT_MERGE -> engine.editOrMergeAudio(
                                        clips = clips,
                                        format = outFormat,
                                        bitrateKbps = bitrateKbps,
                                        trimStartSec = trimStartSec,
                                        trimEndSec = trimEndSec,
                                        fadeInOutSec = fadeSec,
                                        speedMultiplier = speedMult,
                                        volumeBoostDb = boostDb,
                                        normalize = normalize,
                                        denoise = denoise,
                                        onProgress = { p, lbl -> progress = p; statusLabel = lbl }
                                    )
                                    AudioStudioTab.AUTO_SPLIT -> engine.splitAudio(
                                        clip = clips.first(),
                                        mode = splitMode,
                                        partsCount = partsCount,
                                        chunkDurationSec = chunkSecText.toIntOrNull() ?: 60,
                                        maxSizeMb = maxMbText.toFloatOrNull() ?: 5f,
                                        outputFormat = outFormat,
                                        bitrateKbps = bitrateKbps,
                                        keepOriginalCodec = splitKeepOriginal,
                                        onProgress = { p, lbl -> progress = p; statusLabel = lbl }
                                    )
                                    AudioStudioTab.AUDIO_TO_VIDEO -> engine.createAudioImageVideo(
                                        audioClip = clips.first(),
                                        imageUri = coverImageUri!!,
                                        aspectPreset = videoAspect,
                                        visualStyle = visualStyle,
                                        onProgress = { p, lbl -> progress = p; statusLabel = lbl }
                                    )
                                }
                            }.onSuccess { res ->
                                jobResult = res
                                Toast.makeText(context, "Saved to ${res.savedFolderLabel}", Toast.LENGTH_SHORT).show()
                            }.onFailure { t ->
                                errorMsg = t.message ?: t.javaClass.simpleName
                            }
                            isBusy = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    height = 50.dp
                )
            }
        }
    }
}

@Composable
private fun AudioFormatSection(
    selected: AudioOutputFormat,
    onSelect: (AudioOutputFormat) -> Unit
) {
    val colors = LocalMinabColors.current
    val strings = LocalAppStrings.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(strings.formatLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            AudioOutputFormat.entries.forEach { fmt ->
                TactileChip(fmt.label, selected == fmt, { onSelect(fmt) }, Modifier.weight(1f), height = 30.dp)
            }
        }
    }
}

@Composable
private fun AudioSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LocalMinabColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = colors.ink, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
