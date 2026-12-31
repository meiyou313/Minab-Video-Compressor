package com.pocketbrake.app.ui.screens

import android.Manifest
import android.content.Intent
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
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
import com.pocketbrake.app.model.AudioVideoQuality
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
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun AudioStudioScreen(
    initialTab: AudioStudioTab,
    initialUris: List<Uri>,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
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
    val emptyToolSubtitle = when (initialTab) {
        AudioStudioTab.COMPRESS -> strings.v3.toolAudioCompressSub
        AudioStudioTab.EDIT_MERGE -> strings.v3.toolAudioEditSub
        AudioStudioTab.AUTO_SPLIT -> strings.v3.toolAudioSplitSub
        AudioStudioTab.AUDIO_TO_VIDEO -> strings.v3.toolAudioToVideoSub
    }

    var clips by remember { mutableStateOf<List<AudioClipInfo>>(emptyList()) }
    var appendOnPick by remember { mutableStateOf(false) }
    var coverImageUri by remember { mutableStateOf<Uri?>(null) }
    var showSourceSheet by remember { mutableStateOf(false) }
    var didAutoPrompt by remember { mutableStateOf(false) }
    var showLibraryDialog by remember { mutableStateOf(false) }
    var showDisabledSrHint by remember { mutableStateOf(false) }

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
    var partsCountText by remember { mutableStateOf("3") }
    var chunkSecText by remember { mutableStateOf("60") }
    var maxMbText by remember { mutableStateOf("5") }
    var splitKeepOriginal by remember { mutableStateOf(true) }

    // Audio + Image -> MP4 options
    var visualStyle by remember { mutableStateOf(AudioVisualStyle.LIVE_WAVEFORM) }
    var videoAspect by remember { mutableStateOf(AspectCropPreset.R16_9) }
    var videoQuality by remember { mutableStateOf(AudioVideoQuality.BALANCED) }

    var isBusy by remember { mutableStateOf(false) }
    var progressState by remember { mutableStateOf(AudioProgressUpdate(0f, "", 0, 0)) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var jobResult by remember { mutableStateOf<AudioJobResult?>(null) }
    var showDeleteOutputDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }

    val loadAudioUris: (List<Uri>) -> Unit = { uris ->
        if (uris.isNotEmpty()) {
            errorMsg = null
            jobResult = null
            val shouldAppend = appendOnPick && clips.isNotEmpty() && allowMultiple
            appendOnPick = false
            scope.launch {
                val probed = uris.mapNotNull { u -> runCatching { engine.probeAudio(u) }.getOrNull() }
                if (probed.isNotEmpty()) {
                    if (shouldAppend) {
                        val existing = clips.map { it.uri.toString() }.toSet()
                        val added = probed.filterNot { it.uri.toString() in existing }
                        clips = clips + added
                    } else {
                        clips = probed
                        trimStartSec = 0f
                        trimEndSec = null
                        val first = probed.first()
                        bitrateKbps = AudioStudioEngine.smartDefaultAudioBitrateKbps(first.bitrateKbps)
                        sampleRateHz = null
                        showDisabledSrHint = false
                    }
                }
            }
        }
    }

    // Load initialUris picked from Tools tab, or auto-open Choose Source if entered empty
    LaunchedEffect(initialUris) {
        if (initialUris.isNotEmpty()) {
            didAutoPrompt = true
            loadAudioUris(initialUris)
        } else if (clips.isEmpty() && !didAutoPrompt) {
            didAutoPrompt = true
            showSourceSheet = true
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
    var isSeekingPreview by remember(primaryClip?.uri) { mutableStateOf(false) }
    var previewPosMs by remember(primaryClip?.uri) { mutableLongStateOf(0L) }
    var previewDurMs by remember(primaryClip?.uri) { mutableLongStateOf(primaryClip?.durationMs ?: 0L) }

    val isSingleTrimMode = initialTab == AudioStudioTab.EDIT_MERGE && clips.size == 1 && primaryClip != null
    val effTrimStartMs = if (isSingleTrimMode) {
        (trimStartSec * 1000f).toLong().coerceIn(0L, (previewDurMs - 500L).coerceAtLeast(0L))
    } else 0L
    val effTrimEndMs = if (isSingleTrimMode) {
        ((trimEndSec ?: (previewDurMs / 1000f)) * 1000f).toLong()
            .coerceIn(effTrimStartMs + 500L, previewDurMs.coerceAtLeast(1000L))
    } else {
        previewDurMs.coerceAtLeast(1000L)
    }

    // Decode compact preview bitmap for Audio + Image -> MP4 card
    val coverBitmap = remember(coverImageUri) {
        coverImageUri?.let { uri ->
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    val bytes = stream.readBytes()
                    android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                    var sample = 1
                    val maxSide = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
                    while (maxSide / sample > 640) sample *= 2
                    android.graphics.BitmapFactory.decodeByteArray(
                        bytes, 0, bytes.size,
                        android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }
                    )
                }
            }.getOrNull()
        }
    }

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
    LaunchedEffect(previewExo, isPlayingPreview, effTrimStartMs, effTrimEndMs, fadeSec, boostDb, normalize) {
        if (previewExo != null && isPlayingPreview) {
            while (isPlayingPreview) {
                if (!isSeekingPreview) {
                    val pos = previewExo.currentPosition.coerceAtLeast(0L)
                    previewPosMs = pos
                    if (previewExo.duration > 0L) previewDurMs = previewExo.duration

                    if (pos >= effTrimEndMs || (!previewExo.isPlaying && previewExo.playbackState == ExoPlayer.STATE_ENDED)) {
                        previewExo.pause()
                        previewExo.seekTo(effTrimStartMs)
                        previewPosMs = effTrimStartMs
                        isPlayingPreview = false
                        liveAudioFx.setVolumeScale(previewExo, boostDb, normalize, 1f)
                        break
                    }

                    // Live Fade In / Out envelope during Edit preview (video feedback 03:20)
                    if (initialTab == AudioStudioTab.EDIT_MERGE && fadeSec > 0.05f) {
                        val fadeMs = (fadeSec * 1000f).coerceAtMost(((effTrimEndMs - effTrimStartMs) / 2f).coerceAtLeast(1f))
                        val fromStart = (pos - effTrimStartMs).coerceAtLeast(0L).toFloat()
                        val toEnd = (effTrimEndMs - pos).coerceAtLeast(0L).toFloat()
                        val fadeMult = min(1f, min(fromStart / fadeMs, toEnd / fadeMs)).coerceIn(0f, 1f)
                        liveAudioFx.setVolumeScale(previewExo, boostDb, normalize, fadeMult)
                    } else {
                        liveAudioFx.setVolumeScale(previewExo, boostDb, normalize, 1f)
                    }
                }
                delay(50L)
            }
        }
    }
    DisposableEffect(previewExo) {
        onDispose {
            liveAudioFx.release()
            previewExo?.release()
        }
    }

    // Live Output Estimation (accurate for trim, speed, format, WAV/FLAC, sample rate, mono, split & Audio->MP4)
    val totalInBytes = clips.sumOf { it.sizeBytes }
    val effRawDurMs = if (isSingleTrimMode) {
        (effTrimEndMs - effTrimStartMs).coerceAtLeast(1000L)
    } else {
        clips.sumOf { it.durationMs }.coerceAtLeast(1000L)
    }
    val effSpeedDurMs = (effRawDurMs / speedMult.coerceIn(0.5f, 3.5f)).toLong().coerceAtLeast(1000L)
    val effSampleRate = sampleRateHz ?: primaryClip?.sampleRateHz ?: 44100
    val effChannels = if (mono) 1 else (primaryClip?.channels ?: 2)

    val liveEstBytes: Long = remember(primaryClip, clips, initialTab, effSpeedDurMs, bitrateKbps, outFormat, totalInBytes, effSampleRate, effChannels, visualStyle, videoQuality) {
        if (primaryClip == null) 0L
        else when (initialTab) {
            AudioStudioTab.COMPRESS, AudioStudioTab.EDIT_MERGE -> {
                AudioStudioEngine.estimateAudioOutputBytes(
                    durationMs = effSpeedDurMs,
                    bitrateKbps = bitrateKbps,
                    format = outFormat,
                    sourceBytes = totalInBytes,
                    sampleRateHz = effSampleRate,
                    channels = effChannels
                )
            }
            AudioStudioTab.AUTO_SPLIT -> {
                if (splitKeepOriginal) primaryClip.sizeBytes
                else AudioStudioEngine.estimateAudioOutputBytes(
                    durationMs = primaryClip.durationMs,
                    bitrateKbps = bitrateKbps,
                    format = outFormat,
                    sourceBytes = primaryClip.sizeBytes,
                    sampleRateHz = effSampleRate,
                    channels = effChannels
                )
            }
            AudioStudioTab.AUDIO_TO_VIDEO -> {
                AudioStudioEngine.estimateAudioVideoOutputBytes(
                    durationMs = primaryClip.durationMs,
                    audioBitrateKbps = primaryClip.bitrateKbps,
                    visualStyle = visualStyle,
                    quality = videoQuality
                )
            }
        }
    }
    val liveEstPct = if (totalInBytes > 0L && liveEstBytes in 1L until totalInBytes) {
        ((1f - liveEstBytes.toFloat() / totalInBytes) * 100f).roundToInt()
    } else 0

    // Split preview calculation (shared between card & Start button)
    val splitPreviewSegs = remember(primaryClip, splitMode, partsCount, chunkSecText, maxMbText, splitKeepOriginal, bitrateKbps, outFormat, effSampleRate, effChannels) {
        if (primaryClip == null || initialTab != AudioStudioTab.AUTO_SPLIT) emptyList()
        else {
            val estTotalForSplit = if (splitKeepOriginal) primaryClip.sizeBytes else liveEstBytes
            AudioStudioEngine.computeAudioSplitSegments(
                totalDurationSec = (primaryClip.durationMs / 1000f).coerceAtLeast(2f),
                mode = splitMode,
                partsCount = partsCount,
                chunkDurationSec = chunkSecText.toIntOrNull() ?: 60,
                maxSizeMb = maxMbText.toFloatOrNull() ?: 5f,
                effectiveBitrateKbps = if (splitKeepOriginal) primaryClip.bitrateKbps else bitrateKbps,
                sourceBytes = estTotalForSplit
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Dedicated single-tool Top Bar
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
                IconButton(enabled = !isBusy, onClick = { showResetDialog = true }) {
                    Icon(
                        Icons.Rounded.RestartAlt,
                        contentDescription = strings.resetDefaultsBtn,
                        tint = if (isBusy) colors.inkMuted else colors.danger,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        HorizontalDivider(color = colors.border)

        // Pinned Live ExoPlayer Audio Preview Bar (respects Trim start/end + live FX + accurate seekbar!)
        if (primaryClip != null && previewExo != null) {
            val activeFx = buildList {
                if (abs(speedMult - 1f) >= 0.02f) add("Speed " + String.format(Locale.US, "%.2f×", speedMult))
                if (abs(boostDb) >= 0.5f) add("Gain " + String.format(Locale.US, "%+.0f dB", boostDb))
                if (normalize) add("Normalize")
                if (denoise) add("Denoise")
                if (initialTab == AudioStudioTab.EDIT_MERGE && fadeSec > 0.05f) add(String.format(Locale.US, "Fade %.1fs", fadeSec))
            }
            val sliderMin = if (isSingleTrimMode) effTrimStartMs.toFloat() else 0f
            val sliderMax = (if (isSingleTrimMode) effTrimEndMs else previewDurMs).coerceAtLeast(sliderMin.toLong() + 100L).toFloat()
            val clampedPos = previewPosMs.toFloat().coerceIn(sliderMin, sliderMax)
            Surface(
                color = colors.surfaceSubtle.copy(alpha = 0.90f),
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = MinabSpace.Lg, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (isBusy) colors.inkMuted else colors.accent,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .clickable(enabled = !isBusy) {
                                    if (isPlayingPreview) {
                                        previewExo.pause()
                                        isPlayingPreview = false
                                    } else {
                                        if (previewPosMs < effTrimStartMs || previewPosMs >= effTrimEndMs - 150L) {
                                            previewExo.seekTo(effTrimStartMs)
                                            previewPosMs = effTrimStartMs
                                        }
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
                            value = clampedPos,
                            valueRange = sliderMin..sliderMax,
                            enabled = !isBusy,
                            onValueChange = { pos ->
                                isSeekingPreview = true
                                previewPosMs = pos.toLong().coerceIn(sliderMin.toLong(), sliderMax.toLong())
                            },
                            onValueChangeFinished = {
                                previewExo.seekTo(previewPosMs)
                                isSeekingPreview = false
                            },
                            colors = SliderDefaults.colors(
                                thumbColor = colors.accent,
                                activeTrackColor = colors.accent,
                                inactiveTrackColor = colors.borderStrong.copy(alpha = 0.65f)
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = ltrIsolate("${formatClockMs(clampedPos.toLong())}/${formatClockMs(sliderMax.toLong())}"),
                            style = MinabMono.bodySmall.copy(fontSize = 9.5.sp),
                            color = colors.inkSecondary
                        )
                    }
                    if (activeFx.isNotEmpty() || (isSingleTrimMode && (effTrimStartMs > 200L || effTrimEndMs < previewDurMs - 500L))) {
                        val lineParts = buildList {
                            if (isSingleTrimMode && (effTrimStartMs > 200L || effTrimEndMs < previewDurMs - 500L)) {
                                add("Trim ${formatClockMs(effTrimStartMs)}–${formatClockMs(effTrimEndMs)}")
                            }
                            addAll(activeFx)
                        }
                        Text(
                            text = ltrIsolate(lineParts.joinToString(" · ")),
                            style = MinabMono.bodySmall.copy(fontSize = 9.5.sp),
                            color = colors.accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Scrollable controls area (dimmed and locked while processing so B02 can never confuse user)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = MinabSpace.Lg, vertical = 12.dp)
                .alpha(if (isBusy) 0.58f else 1f),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (isBusy) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colors.accentSoft,
                    border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = colors.accent, modifier = Modifier.size(13.dp))
                        Text(strings.v3.controlsLockedHint, style = MaterialTheme.typography.labelSmall, color = colors.accent)
                    }
                }
            }

            // Audio Picker / Rich Metadata Card
            Surface(
                shape = RoundedCornerShape(MinabRadius.Card),
                color = colors.surface,
                border = BorderStroke(1.dp, if (clips.isNotEmpty()) colors.accent.copy(alpha = 0.45f) else colors.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(MinabRadius.Card))
                    .clickable(enabled = !isBusy) {
                        appendOnPick = false
                        showSourceSheet = true
                    }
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
                            } else {
                                Text(
                                    text = emptyToolSubtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.inkSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (clips.isNotEmpty()) {
                            IconButton(
                                enabled = !isBusy,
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

                    // Live Estimated Output Size Strip (Compress, Edit & Audio->MP4!)
                    if (primaryClip != null && initialTab != AudioStudioTab.AUTO_SPLIT && liveEstBytes > 0L) {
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
                                    text = ltrIsolate("~${formatBytesReadable(liveEstBytes)}" + if (liveEstPct > 0) "  (-$liveEstPct%)" else ""),
                                    style = MinabMono.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (liveEstPct > 0) colors.success else colors.accent
                                )
                            }
                        }
                    }
                }
            }

            if (primaryClip != null) {
                val maxBr = AudioStudioEngine.maxAllowedAudioBitrateKbps(primaryClip.bitrateKbps).toFloat()
                val srcKhzLabel = String.format(Locale.US, "%.1fk", primaryClip.sampleRateHz / 1000f)

                when (initialTab) {
                    AudioStudioTab.COMPRESS -> {
                        AudioFormatSection(outFormat, enabled = !isBusy) { outFormat = it }
                        if (outFormat.lossless) {
                            Text(
                                text = strings.v3.losslessFormatNote,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.inkSecondary
                            )
                        } else {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(strings.bitrateLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                                Text(ltrIsolate("$bitrateKbps kbps"), style = MinabMono.label, color = colors.accent)
                            }
                            TickedValueSlider(
                                value = bitrateKbps.toFloat().coerceIn(16f, maxBr),
                                valueRange = 16f..maxBr,
                                ticks = AudioStudioEngine.BITRATE_TICKS,
                                enabled = !isBusy,
                                onValueChange = { bitrateKbps = it.roundToInt().coerceIn(16, maxBr.roundToInt()) }
                            )
                        }
                        Text(strings.audioSampleRateLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            listOf(null to "Auto ($srcKhzLabel)", 22050 to "22k", 44100 to "44.1k", 48000 to "48k").forEach { (hz, lbl) ->
                                val allowed = hz == null || hz <= primaryClip.sampleRateHz + 500
                                TactileChip(
                                    text = ltrIsolate(lbl),
                                    selected = sampleRateHz == hz,
                                    onClick = {
                                        if (!isBusy) {
                                            if (allowed) {
                                                sampleRateHz = hz
                                                showDisabledSrHint = false
                                            } else {
                                                showDisabledSrHint = true
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(if (hz == null) 1.55f else 0.9f)
                                        .alpha(if (allowed) 1f else 0.42f),
                                    height = 30.dp
                                )
                            }
                        }
                        if (showDisabledSrHint) {
                            Text(
                                text = strings.v3.sampleRateDisabledHint,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.accent
                            )
                        }
                        AudioSwitchRow(strings.audioMonoLabel, mono, enabled = !isBusy) { mono = it }

                        // Integrated Quick Audio Tools (Denoise, Boost, Speed, Normalize + inline Reset!)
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
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        if (showQuickTools && !isBusy && (denoise || normalize || abs(boostDb) >= 0.5f || abs(speedMult - 1f) >= 0.02f)) {
                                            Text(
                                                text = strings.v3.resetConfirmBtn,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = colors.danger,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .clickable { showResetDialog = true }
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        Icon(
                                            imageVector = if (showQuickTools) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                            contentDescription = null,
                                            tint = colors.inkSecondary
                                        )
                                    }
                                }
                                AnimatedVisibility(visible = showQuickTools) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        AudioSwitchRow(strings.v3.audioDenoiseLabel, denoise, enabled = !isBusy) { denoise = it }
                                        AudioSwitchRow(strings.audioNormalizeLabel, normalize, enabled = !isBusy) { normalize = it }
                                        SliderHeaderRow(
                                            label = strings.v3.volumeBoostLabel,
                                            valueLabel = String.format(Locale.US, "%+.0f dB", boostDb),
                                            onTapReset = if (!isBusy && abs(boostDb) >= 0.5f) ({ boostDb = 0f }) else null
                                        )
                                        TickedValueSlider(
                                            value = boostDb,
                                            valueRange = -6f..18f,
                                            ticks = listOf(-6f, 0f, 3f, 6f, 12f, 18f),
                                            enabled = !isBusy,
                                            onValueChange = { boostDb = it.roundToInt().toFloat() }
                                        )
                                        if (boostDb > 6f && !normalize) {
                                            Text(strings.v3.highGainLimiterHint, style = MaterialTheme.typography.labelSmall, color = colors.accent)
                                        }
                                        SliderHeaderRow(
                                            label = strings.speedMultLabel,
                                            valueLabel = String.format(Locale.US, "%.2f×", speedMult),
                                            onTapReset = if (!isBusy && abs(speedMult - 1f) >= 0.02f) ({ speedMult = 1f }) else null
                                        )
                                        TickedValueSlider(
                                            value = speedMult,
                                            valueRange = 0.5f..3.0f,
                                            ticks = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f, 3.0f),
                                            enabled = !isBusy,
                                            onValueChange = { speedMult = (it * 20f).roundToInt() / 20f }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    AudioStudioTab.EDIT_MERGE -> {
                        AudioFormatSection(outFormat, enabled = !isBusy) { outFormat = it }
                        if (outFormat.lossless) {
                            Text(strings.v3.losslessFormatNote, style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                        } else {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(strings.bitrateLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                                Text(ltrIsolate("$bitrateKbps kbps"), style = MinabMono.label, color = colors.accent)
                            }
                            TickedValueSlider(
                                value = bitrateKbps.toFloat().coerceIn(16f, maxBr),
                                valueRange = 16f..maxBr,
                                ticks = AudioStudioEngine.BITRATE_TICKS,
                                enabled = !isBusy,
                                onValueChange = { bitrateKbps = it.roundToInt().coerceIn(16, maxBr.roundToInt()) }
                            )
                        }
                        if (clips.size == 1) {
                            val durSec = (primaryClip.durationMs / 1000f).coerceAtLeast(2f)
                            val curEnd = (trimEndSec ?: durSec).coerceIn(trimStartSec + 1f, durSec)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "${strings.trimLabel}: ${ltrIsolate("${formatClockMs((trimStartSec * 1000).toLong())} → ${formatClockMs((curEnd * 1000).toLong())}")}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.inkSecondary
                                )
                                if (!isBusy && (trimStartSec > 0.2f || curEnd < durSec - 0.5f)) {
                                    Text(
                                        text = strings.v3.resetConfirmBtn,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = colors.danger,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable { showResetDialog = true }
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            RangeSlider(
                                value = trimStartSec..curEnd,
                                valueRange = 0f..durSec,
                                enabled = !isBusy,
                                onValueChange = { range ->
                                    val startChanged = abs(range.start - trimStartSec) > 0.05f
                                    trimStartSec = range.start
                                    trimEndSec = range.endInclusive.coerceAtLeast(range.start + 1f)
                                    if (startChanged && previewExo != null) {
                                        val ms = (range.start * 1000f).toLong().coerceAtLeast(0L)
                                        previewExo.seekTo(ms)
                                        previewPosMs = ms
                                    }
                                },
                                colors = SliderDefaults.colors(thumbColor = colors.accent, activeTrackColor = colors.accent)
                            )
                        } else {
                            // Clear Multi-File Merge Queue with Add, Remove, Reorder, Duration & Note (B12)
                            Surface(
                                shape = RoundedCornerShape(MinabRadius.Control),
                                color = colors.surfaceSubtle.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, colors.border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${strings.v3.audioMergeQueueLabel} (${clips.size} · ${formatClockMs(clips.sumOf { it.durationMs })})",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = colors.ink
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = colors.accentSoft,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable(enabled = !isBusy) {
                                                    appendOnPick = true
                                                    showSourceSheet = true
                                                }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(Icons.Rounded.Add, contentDescription = null, tint = colors.accent, modifier = Modifier.size(13.dp))
                                                Text("Add", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = colors.accent)
                                            }
                                        }
                                    }
                                    clips.forEachIndexed { idx, cl ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(colors.surface)
                                                .padding(horizontal = 8.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    ltrIsolate("${idx + 1}. ${cl.displayName}"),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = colors.ink,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    ltrIsolate("${formatClockMs(cl.durationMs)} · ${formatBytesReadable(cl.sizeBytes)}"),
                                                    style = MinabMono.bodySmall.copy(fontSize = 9.5.sp),
                                                    color = colors.inkSecondary
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    if (idx > 0) {
                                                        val m = clips.toMutableList()
                                                        m.add(idx - 1, m.removeAt(idx))
                                                        clips = m
                                                    }
                                                },
                                                enabled = !isBusy && idx > 0,
                                                modifier = Modifier.size(26.dp)
                                            ) { Icon(Icons.Rounded.ArrowUpward, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                            IconButton(
                                                onClick = {
                                                    if (idx < clips.lastIndex) {
                                                        val m = clips.toMutableList()
                                                        m.add(idx + 1, m.removeAt(idx))
                                                        clips = m
                                                    }
                                                },
                                                enabled = !isBusy && idx < clips.lastIndex,
                                                modifier = Modifier.size(26.dp)
                                            ) { Icon(Icons.Rounded.ArrowDownward, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                            IconButton(
                                                onClick = {
                                                    clips = clips.toMutableList().also { it.removeAt(idx) }
                                                },
                                                enabled = !isBusy && clips.size > 1,
                                                modifier = Modifier.size(26.dp)
                                            ) { Icon(Icons.Rounded.Close, contentDescription = null, tint = colors.danger, modifier = Modifier.size(14.dp)) }
                                        }
                                    }
                                    Text(strings.v3.audioMergeNote, style = MaterialTheme.typography.labelSmall, color = colors.inkMuted)
                                }
                            }
                        }
                        SliderHeaderRow(
                            label = strings.speedMultLabel,
                            valueLabel = String.format(Locale.US, "%.2f×", speedMult),
                            onTapReset = if (!isBusy && abs(speedMult - 1f) >= 0.02f) ({ speedMult = 1f }) else null
                        )
                        TickedValueSlider(
                            value = speedMult,
                            valueRange = 0.5f..3.0f,
                            ticks = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f, 3.0f),
                            enabled = !isBusy,
                            onValueChange = { speedMult = (it * 20f).roundToInt() / 20f }
                        )
                        SliderHeaderRow(
                            label = strings.v3.volumeBoostLabel,
                            valueLabel = String.format(Locale.US, "%+.0f dB", boostDb),
                            onTapReset = if (!isBusy && abs(boostDb) >= 0.5f) ({ boostDb = 0f }) else null
                        )
                        TickedValueSlider(
                            value = boostDb,
                            valueRange = -6f..18f,
                            ticks = listOf(-6f, 0f, 3f, 6f, 12f, 18f),
                            enabled = !isBusy,
                            onValueChange = { boostDb = it.roundToInt().toFloat() }
                        )
                        if (boostDb > 6f && !normalize) {
                            Text(strings.v3.highGainLimiterHint, style = MaterialTheme.typography.labelSmall, color = colors.accent)
                        }
                        SliderHeaderRow(
                            label = strings.v3.fadeInOutLabel,
                            valueLabel = String.format(Locale.US, "%.1fs", fadeSec),
                            onTapReset = if (!isBusy && fadeSec > 0.05f) ({ fadeSec = 0f }) else null
                        )
                        TickedValueSlider(
                            value = fadeSec,
                            valueRange = 0f..3.0f,
                            ticks = listOf(0f, 0.5f, 1.0f, 1.5f, 2.0f, 3.0f),
                            enabled = !isBusy,
                            onValueChange = { fadeSec = (it * 2f).roundToInt() / 2f }
                        )
                        AudioSwitchRow(strings.audioNormalizeLabel, normalize, enabled = !isBusy) { normalize = it }
                        AudioSwitchRow(strings.v3.audioDenoiseLabel, denoise, enabled = !isBusy) { denoise = it }
                    }

                    AudioStudioTab.AUTO_SPLIT -> {
                        EditorialSegmentedControl(
                            options = listOf(
                                SegmentOption(AudioSplitMode.EQUAL_PARTS, strings.v3.splitByParts),
                                SegmentOption(AudioSplitMode.BY_DURATION, strings.v3.splitByDuration),
                                SegmentOption(AudioSplitMode.BY_MAX_MB, strings.v3.splitBySize)
                            ),
                            selected = splitMode,
                            onSelect = { if (!isBusy) splitMode = it },
                            useAccentFill = true,
                            height = 36.dp,
                            compact = true
                        )

                        when (splitMode) {
                            AudioSplitMode.EQUAL_PARTS -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedTextField(
                                        value = partsCountText,
                                        onValueChange = { raw ->
                                            val clean = raw.filter(Char::isDigit).take(2)
                                            partsCountText = clean
                                            clean.toIntOrNull()?.takeIf { it in 2..50 }?.let { partsCount = it }
                                        },
                                        enabled = !isBusy,
                                        label = { Text(strings.v3.partsCountLabel) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                                        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                                        singleLine = true,
                                        modifier = Modifier.width(120.dp)
                                    )
                                    Text(
                                        text = ltrIsolate("2–50"),
                                        style = MinabMono.bodySmall,
                                        color = colors.inkMuted
                                    )
                                }
                                TickedValueSlider(
                                    value = partsCount.toFloat().coerceIn(2f, 20f),
                                    valueRange = 2f..20f,
                                    ticks = listOf(2f, 3f, 4f, 5f, 6f, 8f, 10f, 12f, 16f, 20f),
                                    enabled = !isBusy,
                                    onValueChange = {
                                        val v = it.roundToInt().coerceIn(2, 20)
                                        partsCount = v
                                        partsCountText = v.toString()
                                    }
                                )
                            }
                            AudioSplitMode.BY_DURATION -> {
                                OutlinedTextField(
                                    value = chunkSecText,
                                    onValueChange = { chunkSecText = it.filter(Char::isDigit).take(5) },
                                    enabled = !isBusy,
                                    label = { Text(strings.v3.chunkDurationLabel) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                TickedValueSlider(
                                    value = (chunkSecText.toFloatOrNull() ?: 60f).coerceIn(10f, 600f),
                                    valueRange = 10f..600f,
                                    ticks = listOf(30f, 60f, 120f, 180f, 300f, 600f),
                                    enabled = !isBusy,
                                    onValueChange = { chunkSecText = it.roundToInt().toString() }
                                )
                            }
                            AudioSplitMode.BY_MAX_MB -> {
                                OutlinedTextField(
                                    value = maxMbText,
                                    onValueChange = { maxMbText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(5) },
                                    enabled = !isBusy,
                                    label = { Text(strings.v3.maxSizeMbLabel) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                TickedValueSlider(
                                    value = (maxMbText.toFloatOrNull() ?: 5f).coerceIn(1f, 50f),
                                    valueRange = 1f..50f,
                                    ticks = listOf(2f, 5f, 10f, 15f, 20f, 30f, 50f),
                                    enabled = !isBusy,
                                    onValueChange = { maxMbText = it.roundToInt().toString() }
                                )
                            }
                        }

                        AudioSwitchRow("Keep original codec (Instant)", splitKeepOriginal, enabled = !isBusy) { splitKeepOriginal = it }
                        if (!splitKeepOriginal) {
                            AudioFormatSection(outFormat, enabled = !isBusy) { outFormat = it }
                            if (!outFormat.lossless) {
                                TickedValueSlider(
                                    value = bitrateKbps.toFloat().coerceIn(16f, maxBr),
                                    valueRange = 16f..maxBr,
                                    ticks = AudioStudioEngine.BITRATE_TICKS,
                                    enabled = !isBusy,
                                    onValueChange = { bitrateKbps = it.roundToInt().coerceIn(16, maxBr.roundToInt()) }
                                )
                            }
                        }

                        if (splitPreviewSegs.isNotEmpty()) {
                            val totalForSplit = if (splitKeepOriginal) primaryClip.sizeBytes else liveEstBytes
                            val estPerPartBytes = totalForSplit / splitPreviewSegs.size.coerceAtLeast(1)
                            val firstDur = splitPreviewSegs.first().durationSec
                            val lastDur = splitPreviewSegs.last().durationSec
                            val summaryText = if (abs(firstDur - lastDur) > 2f) {
                                "${splitPreviewSegs.size} part(s) · ~${String.format(Locale.US, "%.1fs", firstDur)} (last ~${String.format(Locale.US, "%.1fs", lastDur)}) · ~${formatBytesReadable(estPerPartBytes)}/part"
                            } else {
                                "${splitPreviewSegs.size} part(s) · ~${String.format(Locale.US, "%.1fs", firstDur)} · ~${formatBytesReadable(estPerPartBytes)} each"
                            }
                            Surface(
                                shape = RoundedCornerShape(MinabRadius.Control),
                                color = colors.accentSoft,
                                border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = ltrIsolate(summaryText),
                                    style = MinabMono.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = colors.accent,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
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
                                .clickable(enabled = !isBusy) {
                                    coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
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

                        // Compact Live Aspect + Cover + Visual Style Preview Card (B06)
                        val previewRatio = when (videoAspect) {
                            AspectCropPreset.R9_16 -> 9f / 16f
                            AspectCropPreset.R1_1 -> 1f
                            else -> 16f / 9f
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(164.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .aspectRatio(previewRatio)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF1A1A1E)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (coverBitmap != null) {
                                    Image(
                                        bitmap = coverBitmap.asImageBitmap(),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize().alpha(0.32f)
                                    )
                                    Image(
                                        bitmap = coverBitmap.asImageBitmap(),
                                        contentDescription = null,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(Icons.Rounded.Image, contentDescription = null, tint = Color.White.copy(alpha = 0.45f), modifier = Modifier.size(32.dp))
                                }
                                if (visualStyle == AudioVisualStyle.LIVE_WAVEFORM) {
                                    Row(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .fillMaxWidth()
                                            .background(Color.Black.copy(alpha = 0.25f))
                                            .padding(horizontal = 8.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(20.dp))
                                    }
                                } else if (visualStyle == AudioVisualStyle.KEN_BURNS_ZOOM) {
                                    Surface(
                                        color = Color.Black.copy(alpha = 0.52f),
                                        shape = RoundedCornerShape(4.dp),
                                        modifier = Modifier.align(Alignment.TopEnd).padding(6.dp)
                                    ) {
                                        Text("Zoom", style = MinabMono.bodySmall.copy(fontSize = 8.5.sp), color = Color.White, modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp))
                                    }
                                }
                            }
                        }

                        EditorialSegmentedControl(
                            options = listOf(
                                SegmentOption(AudioVisualStyle.STATIC_COVER, strings.v3.visualStatic),
                                SegmentOption(AudioVisualStyle.KEN_BURNS_ZOOM, strings.v3.visualKenBurns),
                                SegmentOption(AudioVisualStyle.LIVE_WAVEFORM, strings.v3.visualWaveform)
                            ),
                            selected = visualStyle,
                            onSelect = { if (!isBusy) visualStyle = it },
                            useAccentFill = true,
                            height = 34.dp,
                            compact = true
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(AspectCropPreset.R16_9, AspectCropPreset.R9_16, AspectCropPreset.R1_1).forEach { asp ->
                                TactileChip(
                                    ltrIsolate(asp.label),
                                    videoAspect == asp,
                                    { if (!isBusy) videoAspect = asp },
                                    Modifier.weight(1f),
                                    height = 32.dp
                                )
                            }
                        }

                        Text(strings.v3.audioVideoQualityLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                        EditorialSegmentedControl(
                            options = AudioVideoQuality.entries.map { q ->
                                SegmentOption(q, "${q.label} (${q.maxShortSide}p)")
                            },
                            selected = videoQuality,
                            onSelect = { if (!isBusy) videoQuality = it },
                            useAccentFill = true,
                            height = 34.dp,
                            compact = true
                        )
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
                        if (res.appliedSpecSummary.isNotBlank()) {
                            Text(
                                text = ltrIsolate(res.appliedSpecSummary),
                                style = MinabMono.bodySmall.copy(fontSize = 10.sp),
                                color = colors.inkSecondary
                            )
                        }
                        Text(res.savedFolderLabel, style = MaterialTheme.typography.labelSmall, color = colors.inkMuted)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            EditorialSecondaryButton(
                                text = strings.v3.openOutputBtn,
                                icon = Icons.AutoMirrored.Rounded.OpenInNew,
                                onClick = {
                                    res.savedUris.firstOrNull()?.let { uri ->
                                        runCatching {
                                            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                                                setDataAndType(uri, res.mimeType)
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            context.startActivity(Intent.createChooser(viewIntent, null))
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                height = 40.dp
                            )
                            EditorialSecondaryButton(
                                text = if (res.savedUris.size > 1) strings.v3.shareAllBtn else strings.shareBtn,
                                icon = Icons.Rounded.Share,
                                onClick = { context.startActivity(outputManager.createShareMultipleIntent(res.savedUris, res.mimeType)) },
                                modifier = Modifier.weight(1f),
                                height = 40.dp
                            )
                            Surface(
                                shape = RoundedCornerShape(MinabRadius.Control),
                                color = colors.danger.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, colors.danger.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(MinabRadius.Control))
                                    .clickable { showDeleteOutputDialog = true }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = strings.v3.deleteShortBtn,
                                        tint = colors.danger,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = strings.v3.deleteShortBtn,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = colors.danger,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // STICKY / PINNED Live Progress Card (always visible regardless of scroll position!)
        if (isBusy) {
            Surface(
                color = colors.accentSoft,
                border = BorderStroke(1.5.dp, colors.accent.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = MinabSpace.Lg, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            text = progressState.label.ifBlank { strings.processingTitle },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = ltrIsolate("${(progressState.fraction * 100).roundToInt()}%"),
                            style = MinabMono.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.accent
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progressState.fraction.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(CircleShape),
                        color = colors.accent,
                        trackColor = colors.surface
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

        val canStart = clips.isNotEmpty() && !isBusy && (initialTab != AudioStudioTab.AUDIO_TO_VIDEO || coverImageUri != null)
        val startButtonText = when {
            isBusy -> strings.cancelBtn
            clips.isEmpty() -> strings.v3.pickFileFirstHint
            initialTab == AudioStudioTab.AUDIO_TO_VIDEO && coverImageUri == null -> strings.v3.pickCoverImageBtn
            initialTab == AudioStudioTab.AUTO_SPLIT && splitPreviewSegs.isNotEmpty() -> {
                "${strings.v3.startProcessBtn} · ${splitPreviewSegs.size} parts"
            }
            liveEstBytes > 0L -> "${strings.v3.startProcessBtn} · ~${formatBytesReadable(liveEstBytes)}"
            else -> strings.v3.startProcessBtn
        }

        Surface(color = colors.surface, border = BorderStroke(1.dp, colors.border)) {
            Box(modifier = Modifier.fillMaxWidth().padding(horizontal = MinabSpace.Lg, vertical = MinabSpace.Md)) {
                EditorialPrimaryButton(
                    text = startButtonText,
                    icon = if (isBusy) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                    enabled = isBusy || canStart,
                    accentOverride = if (isBusy) colors.danger else colors.accent,
                    onClick = {
                        focusManager.clearFocus()
                        if (isBusy) {
                            engine.cancel()
                            isBusy = false
                            return@EditorialPrimaryButton
                        }
                        if (clips.isEmpty()) {
                            showSourceSheet = true
                            return@EditorialPrimaryButton
                        }
                        // Snapshot ALL parameters immutably at the moment Start is pressed (B02)
                        val snapClips = clips.toList()
                        val snapFormat = outFormat
                        val snapBitrate = bitrateKbps
                        val snapSr = sampleRateHz
                        val snapMono = mono
                        val snapDenoise = denoise
                        val snapSpeed = speedMult
                        val snapBoost = boostDb
                        val snapNormalize = normalize
                        val snapTrimStart = trimStartSec
                        val snapTrimEnd = trimEndSec
                        val snapFade = fadeSec
                        val snapSplitMode = splitMode
                        val snapParts = partsCount
                        val snapChunkSec = chunkSecText.toIntOrNull() ?: 60
                        val snapMaxMb = maxMbText.toFloatOrNull() ?: 5f
                        val snapSplitKeepOrig = splitKeepOriginal
                        val snapCover = coverImageUri
                        val snapAspect = videoAspect
                        val snapVisual = visualStyle
                        val snapQuality = videoQuality

                        previewExo?.pause()
                        isPlayingPreview = false
                        isBusy = true
                        progressState = AudioProgressUpdate(0f, snapClips.first().displayName, 0, 0)
                        errorMsg = null
                        jobResult = null
                        scope.launch {
                            runCatching {
                                when (initialTab) {
                                    AudioStudioTab.COMPRESS -> engine.compressOrConvertBatch(
                                        clips = snapClips,
                                        format = snapFormat,
                                        bitrateKbps = snapBitrate,
                                        sampleRateHz = snapSr,
                                        mono = snapMono,
                                        denoise = snapDenoise,
                                        speedMultiplier = snapSpeed,
                                        volumeBoostDb = snapBoost,
                                        normalize = snapNormalize,
                                        onProgress = { progressState = it }
                                    )
                                    AudioStudioTab.EDIT_MERGE -> engine.editOrMergeAudio(
                                        clips = snapClips,
                                        format = snapFormat,
                                        bitrateKbps = snapBitrate,
                                        trimStartSec = snapTrimStart,
                                        trimEndSec = snapTrimEnd,
                                        fadeInOutSec = snapFade,
                                        speedMultiplier = snapSpeed,
                                        volumeBoostDb = snapBoost,
                                        normalize = snapNormalize,
                                        denoise = snapDenoise,
                                        onProgress = { progressState = it }
                                    )
                                    AudioStudioTab.AUTO_SPLIT -> engine.splitAudio(
                                        clip = snapClips.first(),
                                        mode = snapSplitMode,
                                        partsCount = snapParts,
                                        chunkDurationSec = snapChunkSec,
                                        maxSizeMb = snapMaxMb,
                                        outputFormat = snapFormat,
                                        bitrateKbps = snapBitrate,
                                        keepOriginalCodec = snapSplitKeepOrig,
                                        onProgress = { progressState = it }
                                    )
                                    AudioStudioTab.AUDIO_TO_VIDEO -> engine.createAudioImageVideo(
                                        audioClip = snapClips.first(),
                                        imageUri = snapCover!!,
                                        aspectPreset = snapAspect,
                                        visualStyle = snapVisual,
                                        quality = snapQuality,
                                        onProgress = { progressState = it }
                                    )
                                }
                            }.onSuccess { res ->
                                // No redundant Toast that obscures Share / Delete buttons! (B11)
                                jobResult = res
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
            onDismiss = {
                showSourceSheet = false
                appendOnPick = false
            },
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
            onDismiss = {
                showLibraryDialog = false
                appendOnPick = false
            },
            onSelected = { loadAudioUris(it) }
        )
    }

    if (showDeleteOutputDialog && jobResult != null) {
        AlertDialog(
            onDismissRequest = { showDeleteOutputDialog = false },
            containerColor = colors.surface,
            title = { Text(strings.v3.deleteOutputDialogTitle, color = colors.ink) },
            text = { Text(strings.v3.deleteOutputDialogBody, style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary) },
            confirmButton = {
                TextButton(onClick = {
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
                TextButton(onClick = { showDeleteOutputDialog = false }) {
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
                showDisabledSrHint = false
                trimStartSec = 0f
                trimEndSec = null
                speedMult = 1f
                boostDb = 0f
                fadeSec = 0f
                normalize = false
                splitMode = AudioSplitMode.EQUAL_PARTS
                partsCount = 3
                partsCountText = "3"
                chunkSecText = "60"
                maxMbText = "5"
                splitKeepOriginal = true
                visualStyle = AudioVisualStyle.LIVE_WAVEFORM
                videoAspect = AspectCropPreset.R16_9
                videoQuality = AudioVideoQuality.BALANCED
            }
        )
    }
}

@Composable
private fun SliderHeaderRow(
    label: String,
    valueLabel: String,
    onTapReset: (() -> Unit)?
) {
    val colors = LocalMinabColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
        Text(
            text = ltrIsolate(valueLabel),
            style = MinabMono.bodySmall.copy(fontWeight = FontWeight.Bold),
            color = colors.accent,
            modifier = if (onTapReset != null) {
                Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onTapReset)
                    .padding(horizontal = 5.dp, vertical = 1.dp)
            } else Modifier
        )
    }
}

@Composable
private fun AudioFormatSection(
    selected: AudioOutputFormat,
    enabled: Boolean = true,
    onSelect: (AudioOutputFormat) -> Unit
) {
    val colors = LocalMinabColors.current
    val strings = LocalAppStrings.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(strings.formatLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
        // Horizontally scrollable chips so "Opus" never clips to "Op..." at any width or font scale (B09)
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(end = 4.dp)
        ) {
            items(AudioOutputFormat.entries) { fmt ->
                TactileChip(
                    text = fmt.label,
                    selected = selected == fmt,
                    onClick = { if (enabled) onSelect(fmt) },
                    height = 30.dp
                )
            }
        }
    }
}

@Composable
private fun AudioSwitchRow(
    label: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LocalMinabColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = colors.ink, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
    }
}
