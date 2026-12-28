package com.pocketbrake.app.ui.screens

import android.graphics.Bitmap
import android.graphics.Rect
import android.net.Uri
import android.view.TextureView
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer
import com.pocketbrake.app.model.CompressionEngine
import com.pocketbrake.app.model.CompressionRecord
import com.pocketbrake.app.model.OutputMode
import com.pocketbrake.app.ui.components.CheckmarkDrawIcon
import com.pocketbrake.app.ui.components.EditorialPrimaryButton
import com.pocketbrake.app.ui.components.EditorialSecondaryButton
import com.pocketbrake.app.ui.components.formatBytesReadable
import com.pocketbrake.app.ui.components.formatClockMs
import com.pocketbrake.app.ui.components.formatEtaDuration
import com.pocketbrake.app.ui.components.formatPercentDelta
import com.pocketbrake.app.ui.components.formatSizeArrow
import com.pocketbrake.app.ui.components.ltrIsolate
import com.pocketbrake.app.ui.i18n.LocalAppStrings
import com.pocketbrake.app.ui.theme.LocalMinabColors
import com.pocketbrake.app.ui.theme.MinabMono
import com.pocketbrake.app.ui.theme.MinabMotion
import com.pocketbrake.app.ui.theme.MinabRadius
import com.pocketbrake.app.ui.theme.MinabSpace
import com.pocketbrake.app.ui.theme.rememberReducedMotion
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong

@Suppress("UNUSED_PARAMETER")
@Composable
fun ResultScreen(
    record: CompressionRecord,
    comparisonFrames: Pair<Bitmap?, Bitmap?>,
    comparisonFraction: Float,
    onSelectComparisonFraction: (Float) -> Unit,
    onShare: () -> Unit,
    onDeleteOutput: () -> Unit,
    onDone: () -> Unit
) {
    val colors = LocalMinabColors.current
    val strings = LocalAppStrings.current
    val reducedMotion = rememberReducedMotion()

    var showDeleteDialog by remember { mutableStateOf(false) }

    // Understated count-up celebration (500ms EaseOutExpo)
    val animT = remember(record.id) { Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(record.id) {
        if (!reducedMotion) {
            animT.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = MinabMotion.SLOW, easing = MinabMotion.EaseOutExpo)
            )
        }
    }

    val animatedPercent = (record.savingsPercent * animT.value).roundToInt()
    val animatedSavedBytes = (record.savedBytes * animT.value).toLong()
    val targetRatio = (record.compressedBytes.toFloat() / record.originalBytes.coerceAtLeast(1L)).coerceIn(0.05f, 1f)
    val animatedBarFraction = 1f - (1f - targetRatio) * animT.value

    val lowerName = record.fileName.lowercase(Locale.US)
    val isImageOnly = record.outputMimeType.startsWith("image/") ||
        lowerName.endsWith(".jpg") || lowerName.endsWith(".jpeg") ||
        lowerName.endsWith(".png") || lowerName.endsWith(".webp")
    val isAudioOnly = !isImageOnly && (
        record.outputMimeType.startsWith("audio/") ||
            record.outputMode == OutputMode.EXTRACT_AUDIO_MP3 ||
            record.outputMode == OutputMode.EXTRACT_AUDIO_M4A ||
            lowerName.endsWith(".mp3") || lowerName.endsWith(".m4a") ||
            lowerName.endsWith(".opus") || lowerName.endsWith(".wav") ||
            lowerName.endsWith(".ogg") || lowerName.endsWith(".flac")
        )
    val hasDualSourceCompare = !isAudioOnly && !isImageOnly &&
        !record.disableSplitCompare &&
        record.outputMode != OutputMode.LOSSLESS_TRIM &&
        record.outputMode != OutputMode.MERGE_VIDEOS &&
        !record.originalDeleted &&
        record.sourceUriString.isNotBlank() &&
        record.outputUriString.isNotBlank()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Minimal Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onDone) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = null,
                    tint = colors.ink
                )
            }
            Text(
                text = strings.resultTitle,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = ltrIsolate(record.fileName),
                style = MinabMono.bodySmall,
                color = colors.inkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .padding(end = 10.dp)
                    .width(140.dp)
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            if (isImageOnly) {
                val context = LocalContext.current
                val imgBmp by produceState<Bitmap?>(initialValue = null, key1 = record.outputUriString) {
                    value = runCatching {
                        com.pocketbrake.app.engine.ImageStudioEngine(context.applicationContext)
                            .decodeOrientedBitmap(Uri.parse(record.outputUriString), 1440)
                    }.getOrNull()
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(290.dp)
                        .background(Color(0xFF0A0B0D)),
                    contentAlignment = Alignment.Center
                ) {
                    val bmp = imgBmp
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = record.fileName,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text(
                            text = ltrIsolate(record.fileName),
                            style = MinabMono.bodySmall,
                            color = Color.White.copy(alpha = 0.7f)
                        )
                    }
                }
            } else if (isAudioOnly) {
                AudioABCompareStage(
                    originalUriString = record.sourceUriString,
                    outputUriString = record.outputUriString,
                    speedMultiplier = record.speedMultiplier,
                    hasOriginal = !record.originalDeleted && record.sourceUriString.isNotBlank(),
                    originalLabel = strings.v3.audioCompareOriginal,
                    outputLabel = strings.v3.audioCompareOutput,
                    hint = strings.v3.audioCompareHint
                )
            } else if (record.outputMode == OutputMode.FREEFORM_CROP && hasDualSourceCompare) {
                CropSideBySideCompareStage(
                    originalUriString = record.sourceUriString,
                    outputUriString = record.outputUriString,
                    originalLabel = strings.v3.cropCompareOriginal,
                    croppedLabel = strings.v3.cropCompareCropped
                )
            } else {
                // Item #21: Unified Live-Playing Video Split Compare (disabled for Trim/Merge!)
                LiveVideoSplitCompareStage(
                    originalUriString = record.sourceUriString,
                    outputUriString = record.outputUriString,
                    speedMultiplier = record.speedMultiplier,
                    hasDualCompare = hasDualSourceCompare,
                    originalLabel = strings.splitOriginalTag,
                    compressedLabel = strings.splitCompressedTag,
                    pinchHint = strings.pinchZoomHint,
                    resetZoomLabel = strings.resetZoomLabel
                )
            }

            HorizontalDivider(color = colors.border)

            // Item #22: Refined, Compact Savings & Technical Specs Summary
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MinabSpace.Lg, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CheckmarkDrawIcon(color = colors.success, size = 24.dp)
                        Text(
                            text = formatPercentDelta(animatedPercent),
                            style = MinabMono.metric.copy(fontSize = 26.sp, fontWeight = FontWeight.Bold),
                            color = colors.success
                        )
                        Text(
                            text = strings.freedLabel(formatBytesReadable(animatedSavedBytes)),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Text(
                        text = formatSizeArrow(record.originalMb, record.compressedMb),
                        style = MinabMono.bodySmall.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                        color = colors.ink
                    )
                }

                // Compact Proportion Bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(colors.borderStrong)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedBarFraction)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(colors.accent)
                    )
                }

                // Compact 4-column Metadata Strip
                Surface(
                    shape = RoundedCornerShape(MinabRadius.Control),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CompactMetaCell(
                            label = strings.metaEngine,
                            value = if (record.engine == CompressionEngine.SOFTWARE_FFMPEG) "HandBrake" else "MediaCodec",
                            modifier = Modifier.weight(1.1f)
                        )
                        VerticalDivider(color = colors.border, modifier = Modifier.fillMaxHeight())
                        CompactMetaCell(
                            label = strings.metaCodec,
                            value = ltrIsolate("${record.codec.label}·${record.outputContainer.label}"),
                            modifier = Modifier.weight(1.05f)
                        )
                        VerticalDivider(color = colors.border, modifier = Modifier.fillMaxHeight())
                        CompactMetaCell(
                            label = strings.metaResolution,
                            value = ltrIsolate(record.resolutionLabel),
                            modifier = Modifier.weight(0.8f)
                        )
                        VerticalDivider(color = colors.border, modifier = Modifier.fillMaxHeight())
                        CompactMetaCell(
                            label = strings.metaTime,
                            value = formatEtaDuration((record.elapsedMs / 1000L).toInt().coerceAtLeast(1)),
                            modifier = Modifier.weight(0.75f)
                        )
                    }
                }

                Text(
                    text = strings.savedFolderNote,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = colors.inkMuted
                )
            }
        }

        // Item #17 & #22: Small Trash Icon left of Share + Sleek Share + Vibrant Green Done
        Surface(
            color = colors.surface,
            border = BorderStroke(1.dp, colors.border)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MinabSpace.Lg, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(MinabRadius.Control),
                        color = colors.danger.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, colors.danger.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(MinabRadius.Control))
                            .clickable { showDeleteDialog = true }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = strings.v3.deleteOutputConfirmBtn,
                                tint = colors.danger,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    EditorialSecondaryButton(
                        text = strings.shareBtn,
                        icon = Icons.Rounded.Share,
                        onClick = onShare,
                        modifier = Modifier.weight(0.9f),
                        height = 50.dp
                    )
                    EditorialPrimaryButton(
                        text = strings.doneBtn,
                        icon = Icons.Rounded.DoneAll,
                        accentOverride = colors.success,
                        onClick = onDone,
                        modifier = Modifier.weight(1.35f),
                        height = 50.dp
                    )
                }

                if (record.originalDeleted) {
                    Text(
                        text = strings.origDeletedDone,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.success,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = colors.surface,
            title = { Text(strings.v3.deleteOutputDialogTitle, color = colors.ink) },
            text = { Text(strings.v3.deleteOutputDialogBody, style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    onDeleteOutput()
                }) {
                    Text(strings.v3.deleteOutputConfirmBtn, color = colors.danger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(strings.v3.deleteOutputCancelBtn, color = colors.ink)
                }
            }
        )
    }
}

@Composable
internal fun LiveVideoSplitCompareStage(
    originalUriString: String,
    outputUriString: String,
    speedMultiplier: Float,
    hasDualCompare: Boolean,
    originalLabel: String,
    compressedLabel: String,
    pinchHint: String,
    resetZoomLabel: String
) {
    val colors = LocalMinabColors.current
    val context = LocalContext.current
    val density = LocalDensity.current

    var splitFraction by remember(outputUriString) { mutableFloatStateOf(0.5f) }
    var zoom by remember(outputUriString) { mutableFloatStateOf(1f) }
    var panX by remember(outputUriString) { mutableFloatStateOf(0f) }
    var panY by remember(outputUriString) { mutableFloatStateOf(0f) }

    var isPlaying by remember(outputUriString) { mutableStateOf(false) }
    var isMuted by remember(outputUriString) { mutableStateOf(false) }
    var positionMs by remember(outputUriString) { mutableLongStateOf(0L) }
    var durationMs by remember(outputUriString) { mutableLongStateOf(0L) }
    var videoAspect by remember(outputUriString) { mutableFloatStateOf(16f / 9f) }

    var compReady by remember(outputUriString) { mutableStateOf(false) }
    var origReady by remember(outputUriString) { mutableStateOf(false) }
    var origAvailable by remember(originalUriString, hasDualCompare) { mutableStateOf(hasDualCompare) }
    var initialSyncDone by remember(outputUriString) { mutableStateOf(false) }
    var effectiveSpeed by remember(outputUriString, speedMultiplier) { mutableFloatStateOf(speedMultiplier.coerceIn(0.5f, 4f)) }
    var lastHardSeekMs by remember(outputUriString) { mutableLongStateOf(0L) }
    var syncedWhilePaused by remember(outputUriString) { mutableStateOf(false) }

    val activeDualCompare = hasDualCompare && origAvailable

    val compPlayer = remember(outputUriString) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(Uri.parse(outputUriString)))
            repeatMode = Player.REPEAT_MODE_ONE
            prepare()
            playWhenReady = false
        }
    }

    val origPlayer = remember(originalUriString, activeDualCompare) {
        if (activeDualCompare) {
            ExoPlayer.Builder(context).build().apply {
                setMediaItem(MediaItem.fromUri(Uri.parse(originalUriString)))
                repeatMode = Player.REPEAT_MODE_ONE
                volume = 0f // Audio comes only from output player
                prepare()
                playWhenReady = false
            }
        } else {
            null
        }
    }

    DisposableEffect(compPlayer) {
        val listener = object : Player.Listener {
            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    val par = if (videoSize.pixelWidthHeightRatio > 0f) videoSize.pixelWidthHeightRatio else 1f
                    videoAspect = ((videoSize.width * par) / videoSize.height.toFloat()).coerceIn(0.40f, 2.2f)
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    compReady = true
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }
        }
        compPlayer.addListener(listener)
        onDispose {
            compPlayer.removeListener(listener)
            compPlayer.release()
        }
    }

    DisposableEffect(origPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    origReady = true
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                // Gracefully collapse to single full-width player instead of showing a black left half
                origAvailable = false
                origReady = false
            }
        }
        origPlayer?.addListener(listener)
        onDispose {
            origPlayer?.removeListener(listener)
            origPlayer?.release()
        }
    }

    // Start both players in tight lockstep once ready + match original speed to output speed!
    LaunchedEffect(compReady, origReady, activeDualCompare) {
        if (!initialSyncDone && compReady && (!activeDualCompare || origReady)) {
            initialSyncDone = true
            // Only apply explicit playback speed override; never infer speed from origDur/compDur
            // (older merged videos store clip #1 as sourceUriString and must not slow it down).
            val resolvedSpeed = if (abs(speedMultiplier - 1f) >= 0.02f) {
                speedMultiplier.coerceIn(0.5f, 4f)
            } else {
                1f
            }
            effectiveSpeed = resolvedSpeed
            compPlayer.seekTo(0L)
            origPlayer?.let { orig ->
                orig.setPlaybackSpeed(resolvedSpeed)
                orig.seekTo(0L)
                orig.playWhenReady = true
            }
            compPlayer.playWhenReady = true
        }
    }

    LaunchedEffect(isMuted, compPlayer) {
        compPlayer.volume = if (isMuted) 0f else 1f
    }

    // Smooth lockstep sync loop using micro speed nudging instead of thrashing keyframe seeks
    LaunchedEffect(compPlayer, origPlayer, activeDualCompare, effectiveSpeed) {
        while (true) {
            val dur = compPlayer.duration.coerceAtLeast(0L)
            val pos = compPlayer.currentPosition.coerceAtLeast(0L)
            durationMs = dur
            positionMs = pos
            if (activeDualCompare && origPlayer != null && origReady && compReady) {
                if (origPlayer.playWhenReady != compPlayer.playWhenReady) {
                    origPlayer.playWhenReady = compPlayer.playWhenReady
                }
                val origDur = origPlayer.duration.coerceAtLeast(0L)
                val targetOrigPos = (pos * effectiveSpeed).roundToLong()
                    .let { if (origDur > 0L) it.coerceIn(0L, (origDur - 20L).coerceAtLeast(0L)) else it }
                val signedDrift = targetOrigPos - origPlayer.currentPosition
                val absDrift = abs(signedDrift)
                if (!compPlayer.isPlaying) {
                    origPlayer.setPlaybackSpeed(effectiveSpeed)
                    if (!syncedWhilePaused && absDrift > 25L && dur > 0L) {
                        origPlayer.seekTo(targetOrigPos)
                        syncedWhilePaused = true
                    }
                } else {
                    syncedWhilePaused = false
                    if (origPlayer.playbackState != Player.STATE_BUFFERING && dur > 0L) {
                        when {
                            absDrift <= 35L -> {
                                origPlayer.setPlaybackSpeed(effectiveSpeed)
                            }
                            absDrift in 36L..480L -> {
                                val factor = if (signedDrift > 0L) 1.07f else 0.93f
                                origPlayer.setPlaybackSpeed((effectiveSpeed * factor).coerceIn(0.45f, 4.2f))
                            }
                            else -> {
                                val now = System.currentTimeMillis()
                                if (now - lastHardSeekMs >= 750L) {
                                    lastHardSeekMs = now
                                    origPlayer.setPlaybackSpeed(effectiveSpeed)
                                    origPlayer.seekTo(targetOrigPos)
                                }
                            }
                        }
                    }
                }
            }
            delay(80L)
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        // Video Viewport (supports both live playback + live split divider drag + 2-finger pinch zoom!)
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 210.dp, max = 330.dp)
                .background(Color(0xFF0A0B0D)),
            contentAlignment = Alignment.Center
        ) {
            val stageW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
            val stageH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
            val handleHitPx = with(density) { 42.dp.toPx() }

            val frameModifier = if (videoAspect < 1f) {
                Modifier
                    .fillMaxHeight()
                    .aspectRatio(videoAspect)
            } else {
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(videoAspect)
            }

            Box(
                modifier = frameModifier
                    .clipToBounds()
                    .pointerInput(activeDualCompare) {
                        detectTapGestures(
                            onDoubleTap = {
                                if (zoom > 1.05f) {
                                    zoom = 1f
                                    panX = 0f
                                    panY = 0f
                                } else {
                                    zoom = 2f
                                }
                            },
                            onTap = {
                                val nextPlay = !compPlayer.playWhenReady
                                syncedWhilePaused = false
                                compPlayer.playWhenReady = nextPlay
                                origPlayer?.playWhenReady = nextPlay
                            }
                        )
                    }
                    .pointerInput(activeDualCompare, stageW, stageH) {
                        awaitEachGesture {
                            val firstDown = awaitFirstDown(requireUnconsumed = false)
                            val dividerX = size.width * splitFraction
                            val startedNearHandle = activeDualCompare && abs(firstDown.position.x - dividerX) <= handleHitPx
                            do {
                                val event = awaitPointerEvent()
                                val pressedCount = event.changes.count { it.pressed }
                                if (pressedCount >= 2) {
                                    // 2-finger pinch-to-zoom & pan on live video
                                    val zoomDelta = event.calculateZoom()
                                    val panDelta = event.calculatePan()
                                    val newZoom = (zoom * zoomDelta).coerceIn(1f, 4f)
                                    zoom = newZoom
                                    if (newZoom <= 1.02f) {
                                        zoom = 1f
                                        panX = 0f
                                        panY = 0f
                                    } else {
                                        val maxPanX = ((size.width * (newZoom - 1f)) / 2f).coerceAtLeast(0f)
                                        val maxPanY = ((size.height * (newZoom - 1f)) / 2f).coerceAtLeast(0f)
                                        panX = (panX + panDelta.x).coerceIn(-maxPanX, maxPanX)
                                        panY = (panY + panDelta.y).coerceIn(-maxPanY, maxPanY)
                                    }
                                    event.changes.forEach { it.consume() }
                                } else if (pressedCount == 1) {
                                    val ch = event.changes.first()
                                    val dx = ch.position.x - ch.previousPosition.x
                                    val dy = ch.position.y - ch.previousPosition.y
                                    if (abs(dx) > 0.5f || abs(dy) > 0.5f) {
                                        if (activeDualCompare && (startedNearHandle || zoom <= 1.05f)) {
                                            splitFraction = (ch.position.x / size.width.toFloat().coerceAtLeast(1f))
                                                .coerceIn(0.04f, 0.96f)
                                            ch.consume()
                                        } else if (zoom > 1.05f) {
                                            val maxPanX = ((size.width * (zoom - 1f)) / 2f).coerceAtLeast(0f)
                                            val maxPanY = ((size.height * (zoom - 1f)) / 2f).coerceAtLeast(0f)
                                            panX = (panX + dx).coerceIn(-maxPanX, maxPanX)
                                            panY = (panY + dy).coerceIn(-maxPanY, maxPanY)
                                            ch.consume()
                                        }
                                    }
                                }
                            } while (event.changes.any { it.pressed })
                        }
                    }
            ) {
                if (activeDualCompare && origPlayer != null && origReady) {
                    // Layer 1 (Base): Original video inside stationary FrameLayout (exact coordinate match with Layer 2)
                    AndroidView(
                        factory = { ctx ->
                            FrameLayout(ctx).apply {
                                layoutParams = FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                val tv = TextureView(ctx).apply {
                                    layoutParams = FrameLayout.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT
                                    )
                                }
                                addView(tv)
                                origPlayer.setVideoTextureView(tv)
                                addOnLayoutChangeListener { _, left, top, right, bottom, _, _, _, _ ->
                                    val w = right - left
                                    val h = bottom - top
                                    if (w > 0 && h > 0) {
                                        tv.pivotX = w / 2f
                                        tv.pivotY = h / 2f
                                    }
                                }
                            }
                        },
                        update = { container ->
                            val tv = container.getChildAt(0) as? TextureView
                            val w = container.width
                            val h = container.height
                            if (tv != null) {
                                if (w > 0 && h > 0) {
                                    tv.pivotX = w / 2f
                                    tv.pivotY = h / 2f
                                }
                                tv.scaleX = zoom
                                tv.scaleY = zoom
                                tv.translationX = panX
                                tv.translationY = panY
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )

                    // Layer 2 (Top right clipped region): Compressed output TextureView
                    AndroidView(
                        factory = { ctx ->
                            val container = FrameLayout(ctx).apply {
                                layoutParams = FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                val tv = TextureView(ctx).apply {
                                    layoutParams = FrameLayout.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT
                                    )
                                }
                                addView(tv)
                                compPlayer.setVideoTextureView(tv)
                                addOnLayoutChangeListener { v, left, top, right, bottom, _, _, _, _ ->
                                    val w = right - left
                                    val h = bottom - top
                                    if (w > 0 && h > 0) {
                                        tv.pivotX = w / 2f
                                        tv.pivotY = h / 2f
                                        val splitPx = (w * splitFraction).toInt().coerceIn(0, w)
                                        v.clipBounds = Rect(splitPx, 0, w, h)
                                    }
                                }
                            }
                            container
                        },
                        update = { container ->
                            val tv = container.getChildAt(0) as? TextureView
                            val w = container.width
                            val h = container.height
                            if (tv != null) {
                                if (w > 0 && h > 0) {
                                    tv.pivotX = w / 2f
                                    tv.pivotY = h / 2f
                                }
                                tv.scaleX = zoom
                                tv.scaleY = zoom
                                tv.translationX = panX
                                tv.translationY = panY
                            }
                            if (w > 0 && h > 0) {
                                val splitPx = (w * splitFraction).toInt().coerceIn(0, w)
                                container.clipBounds = Rect(splitPx, 0, w, h)
                                container.invalidate()
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )

                    // Sleek 1dp Vertical Divider + Compact Handle over the live playing videos
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val boxW = constraints.maxWidth
                        val dividerPx = (boxW * splitFraction).roundToInt()

                        Box(
                            modifier = Modifier
                                .offset { IntOffset(dividerPx, 0) }
                                .width(1.dp)
                                .fillMaxHeight()
                                .background(Color.White.copy(alpha = 0.72f))
                        )

                        Surface(
                            shape = CircleShape,
                            color = colors.accent,
                            border = BorderStroke(1.25.dp, Color.White),
                            shadowElevation = 3.dp,
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .offset {
                                    val halfPx = with(density) { 12.dp.toPx().roundToInt() }
                                    IntOffset((dividerPx - halfPx).coerceIn(0, (boxW - halfPx * 2).coerceAtLeast(0)), 0)
                                }
                                .size(24.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.CompareArrows,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }

                    // Corner Micro Labels
                    Surface(
                        shape = RoundedCornerShape(MinabRadius.Micro),
                        color = Color.Black.copy(alpha = 0.62f),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = originalLabel,
                            style = MinabMono.bodySmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(MinabRadius.Micro),
                        color = colors.accent.copy(alpha = 0.86f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = compressedLabel,
                            style = MinabMono.bodySmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                } else {
                    // Single video / audio fallback TextureView with pinch-to-zoom
                    AndroidView(
                        factory = { ctx ->
                            TextureView(ctx).apply {
                                layoutParams = FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                compPlayer.setVideoTextureView(this)
                            }
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = zoom
                                scaleY = zoom
                                translationX = panX
                                translationY = panY
                            }
                    )
                }
            }

            // Zoom Pill Overlay when zoomed > 1.05x
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
            ) {
                androidx.compose.animation.AnimatedVisibility(visible = zoom > 1.05f) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                zoom = 1f
                                panX = 0f
                                panY = 0f
                            }
                    ) {
                        Text(
                            text = ltrIsolate("${String.format(Locale.US, "%.1f×", zoom)} · $resetZoomLabel"),
                            style = MinabMono.bodySmall.copy(fontSize = 10.5.sp),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // Sleek Synchronized Playback & Scrub Controls
        Surface(color = colors.surface) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MinabSpace.Lg, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colors.accentSoft,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .clickable {
                                val nextPlay = !compPlayer.playWhenReady
                                syncedWhilePaused = false
                                compPlayer.playWhenReady = nextPlay
                                origPlayer?.playWhenReady = nextPlay
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    val maxSlider = durationMs.coerceAtLeast(1000L).toFloat()
                    Slider(
                        value = positionMs.toFloat().coerceIn(0f, maxSlider),
                        valueRange = 0f..maxSlider,
                        onValueChange = { target ->
                            val tgtMs = target.toLong()
                            positionMs = tgtMs
                            syncedWhilePaused = false
                            lastHardSeekMs = System.currentTimeMillis()
                            compPlayer.seekTo(tgtMs)
                            origPlayer?.seekTo((tgtMs * effectiveSpeed).roundToLong())
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = colors.accent,
                            activeTrackColor = colors.accent,
                            inactiveTrackColor = colors.surfaceSubtle
                        ),
                        modifier = Modifier.weight(1f)
                    )

                    Text(
                        text = ltrIsolate("${formatClockMs(positionMs)}/${formatClockMs(durationMs)}"),
                        style = MinabMono.bodySmall.copy(fontSize = 10.5.sp),
                        color = colors.inkSecondary
                    )

                    IconButton(
                        onClick = { isMuted = !isMuted },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = if (isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                            contentDescription = null,
                            tint = if (isMuted) colors.danger else colors.inkSecondary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }

                if (activeDualCompare) {
                    Text(
                        text = pinchHint,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                        color = colors.inkMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun AudioABCompareStage(
    originalUriString: String,
    outputUriString: String,
    speedMultiplier: Float,
    hasOriginal: Boolean,
    originalLabel: String,
    outputLabel: String,
    hint: String
) {
    val context = LocalContext.current
    val colors = LocalMinabColors.current
    val effectiveSpeed = speedMultiplier.coerceIn(0.5f, 4f)

    val outPlayer = remember(outputUriString) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(Uri.parse(outputUriString)))
            repeatMode = Player.REPEAT_MODE_ALL
            prepare()
        }
    }
    val origPlayer = remember(originalUriString, hasOriginal, effectiveSpeed) {
        if (hasOriginal) {
            ExoPlayer.Builder(context).build().apply {
                setMediaItem(MediaItem.fromUri(Uri.parse(originalUriString)))
                setPlaybackSpeed(effectiveSpeed)
                repeatMode = Player.REPEAT_MODE_ALL
                prepare()
            }
        } else null
    }
    var listenOutput by remember { mutableStateOf(true) }
    var isPlaying by remember { mutableStateOf(false) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(1000L) }

    LaunchedEffect(listenOutput, outPlayer, origPlayer) {
        outPlayer.volume = if (listenOutput || origPlayer == null) 1f else 0f
        origPlayer?.volume = if (!listenOutput) 1f else 0f
    }

    LaunchedEffect(outPlayer, origPlayer) {
        while (true) {
            isPlaying = outPlayer.isPlaying
            val dur = outPlayer.duration
            if (dur > 0L) durationMs = dur
            positionMs = outPlayer.currentPosition.coerceAtLeast(0L)
            if (origPlayer != null && isPlaying) {
                val expectedOrigMs = (positionMs * effectiveSpeed).roundToLong()
                if (abs(origPlayer.currentPosition - expectedOrigMs) > 220L) {
                    origPlayer.seekTo(expectedOrigMs)
                }
            }
            delay(120L)
        }
    }

    DisposableEffect(outPlayer, origPlayer) {
        onDispose {
            outPlayer.release()
            origPlayer?.release()
        }
    }

    Surface(
        color = colors.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = MinabSpace.Lg, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(colors.accentSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = colors.accent, modifier = Modifier.size(32.dp))
            }

            if (hasOriginal) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(50))
                        .background(colors.surfaceSubtle)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(false to originalLabel, true to outputLabel).forEach { (isOut, lbl) ->
                        val active = listenOutput == isOut
                        Surface(
                            shape = CircleShape,
                            color = if (active) colors.accent else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(CircleShape)
                                .clickable { listenOutput = isOut }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = lbl,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (active) Color.White else colors.inkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                Text(
                    text = hint,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkMuted
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = colors.accent,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable {
                            val next = !outPlayer.playWhenReady
                            outPlayer.playWhenReady = next
                            origPlayer?.playWhenReady = next
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Slider(
                    value = positionMs.toFloat().coerceIn(0f, durationMs.coerceAtLeast(1000L).toFloat()),
                    valueRange = 0f..durationMs.coerceAtLeast(1000L).toFloat(),
                    onValueChange = { pos ->
                        val ms = pos.toLong()
                        positionMs = ms
                        outPlayer.seekTo(ms)
                        origPlayer?.seekTo((ms * effectiveSpeed).roundToLong())
                    },
                    colors = SliderDefaults.colors(thumbColor = colors.accent, activeTrackColor = colors.accent),
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = ltrIsolate("${formatClockMs(positionMs)}/${formatClockMs(durationMs)}"),
                    style = MinabMono.bodySmall.copy(fontSize = 10.5.sp),
                    color = colors.inkSecondary
                )
            }
        }
    }
}

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
private fun CropSideBySideCompareStage(
    originalUriString: String,
    outputUriString: String,
    originalLabel: String,
    croppedLabel: String
) {
    val context = LocalContext.current
    val colors = LocalMinabColors.current

    var isPlaying by remember(outputUriString) { mutableStateOf(false) }
    var isMuted by remember(outputUriString) { mutableStateOf(false) }
    var positionMs by remember(outputUriString) { mutableLongStateOf(0L) }
    var durationMs by remember(outputUriString) { mutableLongStateOf(1000L) }
    var origAvailable by remember(originalUriString) { mutableStateOf(originalUriString.isNotBlank()) }
    var origReady by remember(originalUriString) { mutableStateOf(false) }
    var compReady by remember(outputUriString) { mutableStateOf(false) }
    var initialStarted by remember(outputUriString) { mutableStateOf(false) }

    val compPlayer = remember(outputUriString) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(Uri.parse(outputUriString)))
            repeatMode = Player.REPEAT_MODE_ONE
            prepare()
        }
    }
    val origPlayer = remember(originalUriString, origAvailable) {
        if (origAvailable) {
            ExoPlayer.Builder(context).build().apply {
                setMediaItem(MediaItem.fromUri(Uri.parse(originalUriString)))
                repeatMode = Player.REPEAT_MODE_ONE
                volume = 0f
                prepare()
            }
        } else null
    }

    DisposableEffect(compPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) compReady = true
            }
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }
        }
        compPlayer.addListener(listener)
        onDispose {
            compPlayer.removeListener(listener)
            compPlayer.release()
        }
    }

    DisposableEffect(origPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) origReady = true
            }
            override fun onPlayerError(error: PlaybackException) {
                origAvailable = false
                origReady = false
            }
        }
        origPlayer?.addListener(listener)
        onDispose {
            origPlayer?.removeListener(listener)
            origPlayer?.release()
        }
    }

    LaunchedEffect(compReady, origReady, origAvailable) {
        if (!initialStarted && compReady && (!origAvailable || origReady)) {
            initialStarted = true
            compPlayer.seekTo(0L)
            origPlayer?.seekTo(0L)
            origPlayer?.playWhenReady = true
            compPlayer.playWhenReady = true
        }
    }

    LaunchedEffect(isMuted, compPlayer) {
        compPlayer.volume = if (isMuted) 0f else 1f
    }

    LaunchedEffect(compPlayer, origPlayer, origAvailable) {
        while (true) {
            val dur = compPlayer.duration.coerceAtLeast(1000L)
            val pos = compPlayer.currentPosition.coerceAtLeast(0L)
            durationMs = dur
            positionMs = pos
            if (origAvailable && origPlayer != null && origReady && compReady) {
                if (origPlayer.playWhenReady != compPlayer.playWhenReady) {
                    origPlayer.playWhenReady = compPlayer.playWhenReady
                }
                if (compPlayer.isPlaying && abs(origPlayer.currentPosition - pos) > 250L) {
                    origPlayer.seekTo(pos)
                }
            }
            delay(100L)
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(238.dp)
                .background(Color(0xFF0A0B0D)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (origAvailable && origPlayer != null) {
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    AndroidView(
                        factory = { ctx ->
                            androidx.media3.ui.PlayerView(ctx).apply {
                                player = origPlayer
                                useController = false
                                resizeMode = androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT
                                layoutParams = FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                    Surface(
                        shape = RoundedCornerShape(MinabRadius.Micro),
                        color = Color.Black.copy(alpha = 0.68f),
                        modifier = Modifier.align(Alignment.TopStart).padding(8.dp)
                    ) {
                        Text(
                            text = originalLabel,
                            style = MinabMono.bodySmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Box(modifier = Modifier.width(1.5.dp).fillMaxHeight().background(Color.White.copy(alpha = 0.55f)))
            }

            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                AndroidView(
                    factory = { ctx ->
                        androidx.media3.ui.PlayerView(ctx).apply {
                            player = compPlayer
                            useController = false
                            resizeMode = androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT
                            layoutParams = FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    shape = RoundedCornerShape(MinabRadius.Micro),
                    color = colors.success.copy(alpha = 0.88f),
                    modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
                ) {
                    Text(
                        text = croppedLabel,
                        style = MinabMono.bodySmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }

        Surface(color = colors.surface) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MinabSpace.Lg, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = colors.accentSoft,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .clickable {
                            val nextPlay = !compPlayer.playWhenReady
                            compPlayer.playWhenReady = nextPlay
                            origPlayer?.playWhenReady = nextPlay
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                val maxSlider = durationMs.coerceAtLeast(1000L).toFloat()
                Slider(
                    value = positionMs.toFloat().coerceIn(0f, maxSlider),
                    valueRange = 0f..maxSlider,
                    onValueChange = { target ->
                        val tgtMs = target.toLong()
                        positionMs = tgtMs
                        compPlayer.seekTo(tgtMs)
                        origPlayer?.seekTo(tgtMs)
                    },
                    colors = SliderDefaults.colors(thumbColor = colors.accent, activeTrackColor = colors.accent),
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = ltrIsolate("${formatClockMs(positionMs)}/${formatClockMs(durationMs)}"),
                    style = MinabMono.bodySmall.copy(fontSize = 10.5.sp),
                    color = colors.inkSecondary
                )
                IconButton(
                    onClick = { isMuted = !isMuted },
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = if (isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                        contentDescription = null,
                        tint = if (isMuted) colors.danger else colors.inkSecondary,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactMetaCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalMinabColors.current
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = colors.inkSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MinabMono.bodySmall.copy(fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold),
            color = colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
