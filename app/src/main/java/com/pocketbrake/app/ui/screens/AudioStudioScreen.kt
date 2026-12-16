package com.pocketbrake.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import com.pocketbrake.app.engine.AudioJobResult
import com.pocketbrake.app.engine.AudioProgressUpdate
import com.pocketbrake.app.engine.AudioStudioEngine
import com.pocketbrake.app.engine.MediaStoreOutputManager
import com.pocketbrake.app.model.AspectCropPreset
import com.pocketbrake.app.model.AudioClipInfo
import com.pocketbrake.app.model.AudioOutputFormat
import com.pocketbrake.app.model.AudioSplitMode
import com.pocketbrake.app.model.AudioStudioTab
import com.pocketbrake.app.model.AudioVisualStyle
import com.pocketbrake.app.ui.components.AudioSourceChoiceSheet
import com.pocketbrake.app.ui.components.ConfirmResetDialog
import com.pocketbrake.app.ui.components.DeviceMusicLibraryDialog
import com.pocketbrake.app.ui.components.EditorialPrimaryButton
import com.pocketbrake.app.ui.components.EditorialSecondaryButton
import com.pocketbrake.app.ui.components.EditorialSegmentedControl
import com.pocketbrake.app.ui.components.LiveAudioPreviewEffects
import com.pocketbrake.app.ui.components.SegmentOption
import com.pocketbrake.app.ui.components.TactileChip
import com.pocketbrake.app.ui.components.TickedValueSlider
import com.pocketbrake.app.ui.components.formatBytesReadable
import com.pocketbrake.app.ui.components.formatClockMs
import com.pocketbrake.app.ui.components.formatEtaDuration
import com.pocketbrake.app.ui.components.ltrIsolate
import com.pocketbrake.app.ui.i18n.LocalAppStrings
import com.pocketbrake.app.ui.theme.LocalMinabColors
import com.pocketbrake.app.ui.theme.MinabMono
import com.pocketbrake.app.ui.theme.MinabRadius
import com.pocketbrake.app.ui.theme.MinabSpace
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.pow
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

    val allowMultiple = initialTab == AudioStudioTab.COMPRESS || initialTab == AudioStudioTab.EDIT_MERGE
    val screenTitle = when (initialTab) {
        AudioStudioTab.COMPRESS -> strings.v3.toolAudioCompressTitle
        AudioStudioTab.EDIT_MERGE -> strings.v3.toolAudioEditTitle
        AudioStudioTab.AUTO_SPLIT -> strings.v3.toolAudioSplitTitle
        AudioStudioTab.AUDIO_TO_VIDEO -> strings.v3.toolAudioToVideoTitle
    }

    var clips by remember { mutableStateOf<List<AudioClipInfo>>(emptyList()) }
    var coverImageUri by remember { mutableStateOf<Uri?>(null) }
    var showSourceSheet by remember { mutableStateOf(false) }
    var showLibraryDialog by remember { mutableStateOf(false) }

    // Compress / format options with smart bitrate default
    var outFormat by remember { mutableStateOf(AudioOutputFormat.MP3) }
    var bitrateKbps by remember { mutableIntStateOf(48) }
    var mono by remember { mutableStateOf(false) }
    var denoise by remember { mutableStateOf(false) }
    var sampleRateHz by remember { mutableStateOf<Int?>(null) }
    var showQuickTools by remember { mutableStateOf(false) }

    // Edit / quick tools options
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
    var progressState by remember { mutableStateOf(AudioProgressUpdate(0f, "", 0, 0)) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var jobResult by remember { mutableStateOf<AudioJobResult?>(null) }
    var showDeleteOutputDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }

    fun loadAudioUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        errorMsg = null
        jobResult = null
        scope.launch {
            val probed = uris.mapNotNull { u -> runCatching { engine.probeAudio(u) }.getOrNull() }
            if (probed.isNotEmpty()) {
                clips = probed
                trimStartSec = 0f
                trimEndSec = null
                val first = probed.first()
                bitrateKbps = AudioStudioEngine.smartDefaultAudioBitrateKbps(first.bitrateKbps)
                sampleRateHz = null
            }
        }
    }

    val multiAudioPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris -> loadAudioUris(uris) }

    val singleAudioPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) loadAudioUris(listOf(uri)) }

    val audioPermName = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    val audioPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) showLibraryDialog = true
        else Toast.makeText(context, strings.v3.permissionAudioNeeded, Toast.LENGTH_SHORT).show()
    }

    val coverPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            coverImageUri = uri
            jobResult = null
        }
    }

    // Live ExoPlayer Audio Preview for first selected clip
    val primaryClip = clips.firstOrNull()
    val previewExo = remember(primaryClip?.uri) {
        if (primaryClip != null) {
            ExoPlayer.Builder(context).build().apply {
                setMediaItem(MediaItem.fromUri(primaryClip.uri))
                prepare()
            }
        } else null
    }
    var isPlayingPreview by remember(primaryClip?.uri) { mutableStateOf(false) }
    var previewPosMs by remember(primaryClip?.uri) { mutableLongStateOf(0L) }
    var previewDurMs by remember(primaryClip?.uri) { mutableLongStateOf(primaryClip?.durationMs ?: 0L) }

    val liveAudioFx = remember(previewExo) { LiveAudioPreviewEffects() }
    LaunchedEffect(previewExo, isPlayingPreview, speedMult, boostDb, normalize, denoise) {
        previewExo?.let { p ->
            liveAudioFx.apply(
                player = p,
                speedMultiplier = speedMult,
                boostDb = boostDb,
                normalize = normalize,
                denoise = denoise
            )
        }
    }
    LaunchedEffect(previewExo, isPlayingPreview) {
        if (previewExo != null && isPlayingPreview) {
            while (isPlayingPreview) {
                previewPosMs = previewExo.currentPosition.coerceAtLeast(0L)
                if (previewExo.duration > 0L) previewDurMs = previewExo.duration
                if (!previewExo.isPlaying && previewExo.playbackState == ExoPlayer.STATE_ENDED) {
                    isPlayingPreview = false
                    previewExo.seekTo(0L)
                    previewPosMs = 0L
                }
                delay(200L)
            }
        }
    }
    DisposableEffect(previewExo) {
        onDispose {
            liveAudioFx.release()
            previewExo?.release()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Dedicated single-tool Top Bar (NO 4-tab bar!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = {
                previewExo?.pause()
                isPlayingPreview = false
                onBack()
            }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = colors.ink)
            }
            Text(
                text = screenTitle,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (primaryClip != null) {
                IconButton(onClick = { showResetDialog = true }) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = strings.resetDefaultsBtn, tint = colors.danger, modifier = Modifier.size(20.dp))
                }
            }
        }
        HorizontalDivider(color = colors.border)

        // Pinned Live ExoPlayer Audio Preview Bar (stays visible while scrolling!)
        if (primaryClip != null && previewExo != null) {
            val activeFx = buildList {
                if (kotlin.math.abs(speedMult - 1f) >= 0.02f) add(String.format(Locale.US, "%.2f×", speedMult))
                if (kotlin.math.abs(boostDb) >= 0.5f) add(String.format(Locale.US, "%+.0fdB", boostDb))
                if (normalize) add("Norm")
                if (denoise) add("Denoise")
            }
            Surface(
                color = colors.surfaceSubtle.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = MinabSpace.Lg, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = colors.accent,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .clickable {
                                    if (isPlayingPreview) {
                                        previewExo.pause()
                                        isPlayingPreview = false
                                    } else {
                                        previewExo.play()
                                        isPlayingPreview = true
                                    }
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isPlayingPreview) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = strings.v3.audioPreviewLabel,
                                    tint = Color.White,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        Slider(
                            value = previewPosMs.toFloat().coerceIn(0f, previewDurMs.coerceAtLeast(1L).toFloat()),
                            valueRange = 0f..previewDurMs.coerceAtLeast(1L).toFloat(),
                            onValueChange = { pos ->
                                previewPosMs = pos.toLong()
                                previewExo.seekTo(previewPosMs)
                            },
                            colors = SliderDefaults.colors(thumbColor = colors.accent, activeTrackColor = colors.accent),
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = ltrIsolate("${formatClockMs(previewPosMs)}/${formatClockMs(previewDurMs)}"),
                            style = MinabMono.bodySmall.copy(fontSize = 10.sp),
                            color = colors.inkSecondary
                        )
                    }
                    if (activeFx.isNotEmpty()) {
                        Text(
                            text = "${strings.v3.livePreviewFxHint}: ${ltrIsolate(activeFx.joinToString(" · "))}",
                            style = MinabMono.bodySmall.copy(fontSize = 9.5.sp),
                            color = colors.accent
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = MinabSpace.Lg, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Audio Picker / Rich Metadata Card (with Album Art, Sample Rate, Codec, Channels & Estimate)
            Surface(
                shape = RoundedCornerShape(MinabRadius.Card),
                color = colors.surface,
                border = BorderStroke(1.dp, if (clips.isNotEmpty()) colors.accent.copy(alpha = 0.45f) else colors.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(MinabRadius.Card))
                    .clickable { showSourceSheet = true }
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.accentSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            val art = primaryClip?.albumArt
                            if (art != null) {
                                Image(
                                    bitmap = art.asImageBitmap(),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(Icons.Rounded.AudioFile, contentDescription = null, tint = colors.accent, modifier = Modifier.size(24.dp))
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = when {
                                    clips.isEmpty() -> if (allowMultiple) strings.v3.pickAudioMultiBtn else strings.v3.pickAudioBtn
                                    clips.size == 1 -> ltrIsolate(clips.first().displayName)
                                    else -> "${clips.size} audio files"
                                },
                                style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                                color = colors.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (primaryClip != null) {
                                val srKhz = String.format(Locale.US, "%.1f kHz", primaryClip.sampleRateHz / 1000f)
                                val chLabel = if (primaryClip.channels == 1) strings.v3.audioChannelsMono else strings.v3.audioChannelsStereo
                                Text(
                                    text = ltrIsolate("${formatClockMs(clips.sumOf { it.durationMs })} · ${formatBytesReadable(clips.sumOf { it.sizeBytes })} · ${primaryClip.bitrateKbps} kbps"),
                                    style = MinabMono.bodySmall.copy(fontSize = 10.5.sp),
                                    color = colors.inkSecondary
                                )
                                Text(
                                    text = ltrIsolate("$srKhz · ${primaryClip.codec.uppercase().ifBlank { "AUDIO" }} · $chLabel"),
                                    style = MinabMono.bodySmall.copy(fontSize = 10.sp),
                                    color = colors.accent
                                )
                            }
                        }
                        if (clips.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    previewExo?.pause()
                                    isPlayingPreview = false
                                    clips = emptyList()
                                    jobResult = null
                                },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = null, tint = colors.inkMuted, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    // Live Estimated Output Size for Compress/Edit modes
                    if (primaryClip != null && (initialTab == AudioStudioTab.COMPRESS || initialTab == AudioStudioTab.EDIT_MERGE)) {
                        val totalInBytes = clips.sumOf { it.sizeBytes }
                        val totalDurMs = (clips.sumOf { it.durationMs } / speedMult.coerceIn(0.5f, 4f)).toLong()
                        val estBytes = AudioStudioEngine.estimateAudioOutputBytes(totalDurMs, bitrateKbps, outFormat.lossless, totalInBytes)
                        val pct = if (totalInBytes > 0L && estBytes < totalInBytes) {
                            ((1f - estBytes.toFloat() / totalInBytes) * 100f).roundToInt()
                        } else 0
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = colors.accentSoft,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(strings.v3.audioEstSizeLabel, style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                                Text(
                                    text = ltrIsolate("~${formatBytesReadable(estBytes)}" + if (pct > 0) "  (-$pct%)" else ""),
                                    style = MinabMono.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (pct > 0) colors.success else colors.accent
                                )
                            }
                        }
                    }
                }
            }

            if (primaryClip != null) {
                val maxBr = AudioStudioEngine.maxAllowedAudioBitrateKbps(primaryClip.bitrateKbps).toFloat()

                when (initialTab) {
                    AudioStudioTab.COMPRESS -> {
                        AudioFormatSection(outFormat) { outFormat = it }
                        if (!outFormat.lossless) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(strings.bitrateLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                                Text(ltrIsolate("$bitrateKbps kbps"), style = MinabMono.label, color = colors.accent)
                            }
                            TickedValueSlider(
                                value = bitrateKbps.toFloat().coerceIn(16f, maxBr),
                                valueRange = 16f..maxBr,
                                ticks = AudioStudioEngine.BITRATE_TICKS,
                                onValueChange = { bitrateKbps = it.roundToInt().coerceIn(16, maxBr.roundToInt()) }
                            )
                        }
                        Text(strings.audioSampleRateLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            listOf(null to "Auto", 22050 to "22k", 44100 to "44.1k", 48000 to "48k").forEach { (hz, lbl) ->
                                val allowed = hz == null || hz <= primaryClip.sampleRateHz + 500
                                TactileChip(
                                    text = ltrIsolate(lbl),
                                    selected = sampleRateHz == hz,
                                    onClick = { if (allowed) sampleRateHz = hz },
                                    modifier = Modifier.weight(1f).alpha(if (allowed) 1f else 0.4f),
                                    height = 30.dp
                                )
                            }
                        }
                        AudioSwitchRow(strings.audioMonoLabel, mono) { mono = it }

                        // Integrated Quick Audio Tools (Denoise, Boost, Speed, Normalize)
                        Surface(
                            shape = RoundedCornerShape(MinabRadius.Control),
                            color = colors.surfaceSubtle.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { showQuickTools = !showQuickTools },
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(strings.v3.quickAudioToolsLabel, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = colors.ink)
                                    Icon(
                                        imageVector = if (showQuickTools) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = null,
                                        tint = colors.inkSecondary
                                    )
                                }
                                AnimatedVisibility(visible = showQuickTools) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        AudioSwitchRow(strings.v3.audioDenoiseLabel, denoise) { denoise = it }
                                        AudioSwitchRow(strings.audioNormalizeLabel, normalize) { normalize = it }
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(strings.v3.volumeBoostLabel, style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                                            Text(ltrIsolate(String.format(Locale.US, "%+.0f dB", boostDb)), style = MinabMono.bodySmall, color = colors.accent)
                                        }
                                        TickedValueSlider(
                                            value = boostDb,
                                            valueRange = -6f..18f,
                                            ticks = listOf(-6f, 0f, 3f, 6f, 12f, 18f),
                                            onValueChange = { boostDb = it.roundToInt().toFloat() }
                                        )
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(strings.speedMultLabel, style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                                            Text(ltrIsolate(String.format(Locale.US, "%.2f×", speedMult)), style = MinabMono.bodySmall, color = colors.accent)
                                        }
                                        TickedValueSlider(
                                            value = speedMult,
                                            valueRange = 0.5f..3.0f,
                                            ticks = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f, 3.0f),
                                            onValueChange = { speedMult = (it * 20f).roundToInt() / 20f }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    AudioStudioTab.EDIT_MERGE -> {
                        AudioFormatSection(outFormat) { outFormat = it }
                        if (!outFormat.lossless) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(strings.bitrateLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                                Text(ltrIsolate("$bitrateKbps kbps"), style = MinabMono.label, color = colors.accent)
                            }
                            TickedValueSlider(
                                value = bitrateKbps.toFloat().coerceIn(16f, maxBr),
                                valueRange = 16f..maxBr,
                                ticks = AudioStudioEngine.BITRATE_TICKS,
                                onValueChange = { bitrateKbps = it.roundToInt().coerceIn(16, maxBr.roundToInt()) }
                            )
                        }
                        if (clips.size == 1) {
                            val durSec = (primaryClip.durationMs / 1000f).coerceAtLeast(2f)
                            val curEnd = (trimEndSec ?: durSec).coerceIn(trimStartSec + 1f, durSec)
                            Text(
                                text = "${strings.trimLabel}: ${ltrIsolate(String.format(Locale.US, "%.1fs → %.1fs", trimStartSec, curEnd))}",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.inkSecondary
                            )
                            RangeSlider(
                                value = trimStartSec..curEnd,
                                valueRange = 0f..durSec,
                                onValueChange = { range ->
                                    trimStartSec = range.start
                                    trimEndSec = range.endInclusive.coerceAtLeast(range.start + 1f)
                                },
                                colors = SliderDefaults.colors(thumbColor = colors.accent, activeTrackColor = colors.accent)
                            )
                        } else {
                            clips.forEachIndexed { idx, cl ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(colors.surfaceSubtle)
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(ltrIsolate("${idx + 1}. ${cl.displayName}"), style = MaterialTheme.typography.labelSmall, color = colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                    IconButton(
                                        onClick = {
                                            if (idx > 0) {
                                                val m = clips.toMutableList()
                                                m.add(idx - 1, m.removeAt(idx))
                                                clips = m
                                            }
                                        },
                                        enabled = idx > 0,
                                        modifier = Modifier.size(28.dp)
                                    ) { Icon(Icons.Rounded.ArrowUpward, contentDescription = null, modifier = Modifier.size(15.dp)) }
                                    IconButton(
                                        onClick = {
                                            if (idx < clips.lastIndex) {
                                                val m = clips.toMutableList()
                                                m.add(idx + 1, m.removeAt(idx))
                                                clips = m
                                            }
                                        },
                                        enabled = idx < clips.lastIndex,
                                        modifier = Modifier.size(28.dp)
                                    ) { Icon(Icons.Rounded.ArrowDownward, contentDescription = null, modifier = Modifier.size(15.dp)) }
                                }
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(strings.speedMultLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                            Text(ltrIsolate(String.format(Locale.US, "%.2f×", speedMult)), style = MinabMono.label, color = colors.accent)
                        }
                        TickedValueSlider(
                            value = speedMult,
                            valueRange = 0.5f..3.0f,
                            ticks = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f, 3.0f),
                            onValueChange = { speedMult = (it * 20f).roundToInt() / 20f }
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(strings.v3.volumeBoostLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                            Text(ltrIsolate(String.format(Locale.US, "%+.0f dB", boostDb)), style = MinabMono.label, color = colors.accent)
                        }
                        TickedValueSlider(
                            value = boostDb,
                            valueRange = -6f..18f,
                            ticks = listOf(-6f, 0f, 3f, 6f, 12f, 18f),
                            onValueChange = { boostDb = it.roundToInt().toFloat() }
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(strings.v3.fadeInOutLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                            Text(ltrIsolate(String.format(Locale.US, "%.1fs", fadeSec)), style = MinabMono.label, color = colors.accent)
                        }
                        TickedValueSlider(
                            value = fadeSec,
                            valueRange = 0f..3.0f,
                            ticks = listOf(0f, 0.5f, 1.0f, 1.5f, 2.0f, 3.0f),
                            onValueChange = { fadeSec = (it * 2f).roundToInt() / 2f }
                        )
                        AudioSwitchRow(strings.audioNormalizeLabel, normalize) { normalize = it }
                        AudioSwitchRow(strings.v3.audioDenoiseLabel, denoise) { denoise = it }
                    }

                    AudioStudioTab.AUTO_SPLIT -> {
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
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(strings.v3.partsCountLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                                    Text("$partsCount", style = MinabMono.label, color = colors.accent)
                                }
                                TickedValueSlider(
                                    value = partsCount.toFloat(),
                                    valueRange = 2f..12f,
                                    ticks = listOf(2f, 3f, 4f, 5f, 6f, 8f, 10f, 12f),
                                    onValueChange = { partsCount = it.roundToInt().coerceIn(2, 12) }
                                )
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
                                TickedValueSlider(
                                    value = (chunkSecText.toFloatOrNull() ?: 60f).coerceIn(10f, 600f),
                                    valueRange = 10f..600f,
                                    ticks = listOf(30f, 60f, 120f, 180f, 300f, 600f),
                                    onValueChange = { chunkSecText = it.roundToInt().toString() }
                                )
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
                                TickedValueSlider(
                                    value = (maxMbText.toFloatOrNull() ?: 5f).coerceIn(1f, 50f),
                                    valueRange = 1f..50f,
                                    ticks = listOf(2f, 5f, 10f, 15f, 20f, 30f, 50f),
                                    onValueChange = { maxMbText = it.roundToInt().toString() }
                                )
                            }
                        }

                        AudioSwitchRow("Keep original codec (Instant)", splitKeepOriginal) { splitKeepOriginal = it }
                        if (!splitKeepOriginal) {
                            AudioFormatSection(outFormat) { outFormat = it }
                            if (!outFormat.lossless) {
                                TickedValueSlider(
                                    value = bitrateKbps.toFloat().coerceIn(16f, maxBr),
                                    valueRange = 16f..maxBr,
                                    ticks = AudioStudioEngine.BITRATE_TICKS,
                                    onValueChange = { bitrateKbps = it.roundToInt().coerceIn(16, maxBr.roundToInt()) }
                                )
                            }
                        }

                        val previewSegs = remember(primaryClip, splitMode, partsCount, chunkSecText, maxMbText, splitKeepOriginal, bitrateKbps) {
                            AudioStudioEngine.computeAudioSplitSegments(
                                totalDurationSec = (primaryClip.durationMs / 1000f).coerceAtLeast(2f),
                                mode = splitMode,
                                partsCount = partsCount,
                                chunkDurationSec = chunkSecText.toIntOrNull() ?: 60,
                                maxSizeMb = maxMbText.toFloatOrNull() ?: 5f,
                                effectiveBitrateKbps = if (splitKeepOriginal) primaryClip.bitrateKbps else bitrateKbps
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(MinabRadius.Control),
                            color = colors.accentSoft,
                            border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = ltrIsolate("${previewSegs.size} part(s) · ~${String.format(Locale.US, "%.1fs", previewSegs.first().durationSec)} each"),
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

            // Live Progress Card with % + Elapsed + ETA (#12)
            if (isBusy) {
                Surface(
                    shape = RoundedCornerShape(MinabRadius.Card),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                text = progressState.label.ifBlank { strings.processingTitle },
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = ltrIsolate("${(progressState.fraction * 100).roundToInt()}%"),
                                style = MinabMono.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.accent
                            )
                        }
                        LinearProgressIndicator(
                            progress = { progressState.fraction.coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                            color = colors.accent
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                text = "${strings.elapsedLabel}: ${formatEtaDuration(progressState.elapsedSec)}",
                                style = MinabMono.bodySmall.copy(fontSize = 10.sp),
                                color = colors.inkSecondary
                            )
                            Text(
                                text = "${strings.etaLabel}: ${if (progressState.etaSec > 0) "~${formatEtaDuration(progressState.etaSec)}" else "--"}",
                                style = MinabMono.bodySmall.copy(fontSize = 10.sp),
                                color = colors.inkSecondary
                            )
                        }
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
                                text = "${strings.resultTitle} (${res.savedUris.size})",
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(MinabRadius.Control),
                                color = colors.danger.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, colors.danger.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(MinabRadius.Control))
                                    .clickable { showDeleteOutputDialog = true }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = strings.v3.deleteOutputConfirmBtn,
                                        tint = colors.danger,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                            EditorialSecondaryButton(
                                text = if (res.savedUris.size > 1) strings.v3.shareAllBtn else strings.shareBtn,
                                icon = Icons.Rounded.Share,
                                onClick = { context.startActivity(outputManager.createShareMultipleIntent(res.savedUris, res.mimeType)) },
                                modifier = Modifier.weight(1f),
                                height = 42.dp
                            )
                        }
                    }
                }
            }
        }

        val canStart = clips.isNotEmpty() && !isBusy && (initialTab != AudioStudioTab.AUDIO_TO_VIDEO || coverImageUri != null)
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
                        previewExo?.pause()
                        isPlayingPreview = false
                        isBusy = true
                        progressState = AudioProgressUpdate(0f, primaryClip?.displayName.orEmpty(), 0, 0)
                        errorMsg = null
                        jobResult = null
                        scope.launch {
                            runCatching {
                                when (initialTab) {
                                    AudioStudioTab.COMPRESS -> engine.compressOrConvertBatch(
                                        clips = clips,
                                        format = outFormat,
                                        bitrateKbps = bitrateKbps,
                                        sampleRateHz = sampleRateHz,
                                        mono = mono,
                                        denoise = denoise,
                                        speedMultiplier = speedMult,
                                        volumeBoostDb = boostDb,
                                        normalize = normalize,
                                        onProgress = { progressState = it }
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
                                        onProgress = { progressState = it }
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
                                        onProgress = { progressState = it }
                                    )
                                    AudioStudioTab.AUDIO_TO_VIDEO -> engine.createAudioImageVideo(
                                        audioClip = clips.first(),
                                        imageUri = coverImageUri!!,
                                        aspectPreset = videoAspect,
                                        visualStyle = visualStyle,
                                        onProgress = { progressState = it }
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

    if (showSourceSheet) {
        AudioSourceChoiceSheet(
            allowMultiple = allowMultiple,
            onDismiss = { showSourceSheet = false },
            onPickFromLibrary = {
                val hasPerm = ContextCompat.checkSelfPermission(context, audioPermName) == PackageManager.PERMISSION_GRANTED
                if (hasPerm) showLibraryDialog = true
                else audioPermLauncher.launch(audioPermName)
            },
            onPickFromFiles = {
                if (allowMultiple) multiAudioPicker.launch(arrayOf("audio/*"))
                else singleAudioPicker.launch(arrayOf("audio/*"))
            }
        )
    }

    if (showLibraryDialog) {
        DeviceMusicLibraryDialog(
            allowMultiple = allowMultiple,
            onDismiss = { showLibraryDialog = false },
            onSelected = { loadAudioUris(it) }
        )
    }

    if (showDeleteOutputDialog && jobResult != null) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showDeleteOutputDialog = false },
            containerColor = colors.surface,
            title = { Text(strings.v3.deleteOutputDialogTitle, color = colors.ink) },
            text = { Text(strings.v3.deleteOutputDialogBody, style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary) },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    val uris = jobResult?.savedUris.orEmpty()
                    showDeleteOutputDialog = false
                    uris.forEach { outputManager.deleteOutputFile(it) }
                    jobResult = null
                    Toast.makeText(context, strings.v3.outputDeletedToast, Toast.LENGTH_SHORT).show()
                }) {
                    Text(strings.v3.deleteOutputConfirmBtn, color = colors.danger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { showDeleteOutputDialog = false }) {
                    Text(strings.v3.deleteOutputCancelBtn, color = colors.ink)
                }
            }
        )
    }

    if (showResetDialog) {
        ConfirmResetDialog(
            title = strings.v3.resetSectionTitle,
            body = strings.v3.resetSectionBody,
            confirmLabel = strings.v3.resetConfirmBtn,
            cancelLabel = strings.cancelBtn,
            onDismiss = { showResetDialog = false },
            onConfirm = {
                showResetDialog = false
                outFormat = AudioOutputFormat.MP3
                bitrateKbps = primaryClip?.let { AudioStudioEngine.smartDefaultAudioBitrateKbps(it.bitrateKbps) } ?: 48
                mono = false
                denoise = false
                sampleRateHz = null
                trimStartSec = 0f
                trimEndSec = null
                speedMult = 1f
                boostDb = 0f
                fadeSec = 0f
                normalize = false
                splitMode = AudioSplitMode.EQUAL_PARTS
                partsCount = 3
                chunkSecText = "60"
                maxMbText = "5"
                splitKeepOriginal = true
                visualStyle = AudioVisualStyle.LIVE_WAVEFORM
                videoAspect = AspectCropPreset.R16_9
            }
        )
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
