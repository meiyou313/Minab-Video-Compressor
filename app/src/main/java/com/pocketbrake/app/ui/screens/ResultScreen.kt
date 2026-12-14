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
import androidx.compose.material.icons.rounded.DoneAll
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer
import com.pocketbrake.app.model.CompressionEngine
import com.pocketbrake.app.model.CompressionRecord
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

@Suppress("UNUSED_PARAMETER")
@Composable
fun ResultScreen(
    record: CompressionRecord,
    comparisonFrames: Pair<Bitmap?, Bitmap?>,
    comparisonFraction: Float,
    onSelectComparisonFraction: (Float) -> Unit,
    onShare: () -> Unit,
    onDeleteOriginal: () -> Unit,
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
    val isAudioOnly = lowerName.endsWith(".mp3") || lowerName.endsWith(".m4a")
    val hasDualSourceCompare = !isAudioOnly &&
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
            // Item #21: Unified Live-Playing Video Split Compare + 2-Finger Pinch-to-Zoom!
            LiveVideoSplitCompareStage(
                originalUriString = record.sourceUriString,
                outputUriString = record.outputUriString,
                hasDualCompare = hasDualSourceCompare,
                originalLabel = strings.splitOriginalTag,
                compressedLabel = strings.splitCompressedTag,
                pinchHint = strings.pinchZoomHint,
                resetZoomLabel = strings.resetZoomLabel
            )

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

        // Item #22: Larger Vibrant Green "Done" + Sleek Secondary "Share"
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
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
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
                        modifier = Modifier.weight(1.45f),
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
                } else {
                    TextButton(
                        onClick = { showDeleteDialog = true },
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text(
                            text = strings.deleteOrigBtn,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.danger
                        )
                    }
                }
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = colors.surface,
            title = { Text(strings.deleteDialogTitle, color = colors.ink) },
            text = { Text(strings.deleteDialogBody, style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    onDeleteOriginal()
                }) {
                    Text(strings.deleteConfirm, color = colors.danger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(strings.deleteCancel, color = colors.ink)
                }
            }
        )
    }
}

@Composable
private fun LiveVideoSplitCompareStage(
    originalUriString: String,
    outputUriString: String,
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

    var isPlaying by remember(outputUriString) { mutableStateOf(true) }
    var isMuted by remember(outputUriString) { mutableStateOf(false) }
    var positionMs by remember(outputUriString) { mutableLongStateOf(0L) }
    var durationMs by remember(outputUriString) { mutableLongStateOf(0L) }
    var videoAspect by remember(outputUriString) { mutableFloatStateOf(16f / 9f) }

    val compPlayer = remember(outputUriString) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(Uri.parse(outputUriString)))
            repeatMode = Player.REPEAT_MODE_ONE
            prepare()
            playWhenReady = true
        }
    }

    val origPlayer = remember(originalUriString, hasDualCompare) {
        if (hasDualCompare) {
            ExoPlayer.Builder(context).build().apply {
                setMediaItem(MediaItem.fromUri(Uri.parse(originalUriString)))
                repeatMode = Player.REPEAT_MODE_ONE
                volume = 0f // Only output plays audio so sound never doubles
                prepare()
                playWhenReady = true
            }
        } else {
            null
        }
    }

    DisposableEffect(compPlayer) {
        val listener = object : Player.Listener {
            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    videoAspect = (videoSize.width.toFloat() / videoSize.height.toFloat()).coerceIn(0.56f, 2.0f)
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
        onDispose {
            origPlayer?.release()
        }
    }

    LaunchedEffect(isMuted, compPlayer) {
        compPlayer.volume = if (isMuted) 0f else 1f
    }

    // Keep timeline scrubber updated and keep original synced closely with output
    LaunchedEffect(compPlayer, origPlayer) {
        while (true) {
            val dur = compPlayer.duration.coerceAtLeast(0L)
            val pos = compPlayer.currentPosition.coerceAtLeast(0L)
            durationMs = dur
            positionMs = pos
            if (origPlayer != null) {
                if (origPlayer.playWhenReady != compPlayer.playWhenReady) {
                    origPlayer.playWhenReady = compPlayer.playWhenReady
                }
                val drift = abs(origPlayer.currentPosition - pos)
                if (drift > 140L && dur > 0L) {
                    origPlayer.seekTo(pos)
                }
            }
            delay(120L)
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
                    .pointerInput(hasDualCompare) {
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
                                compPlayer.playWhenReady = nextPlay
                                origPlayer?.playWhenReady = nextPlay
                            }
                        )
                    }
                    .pointerInput(hasDualCompare, stageW, stageH) {
                        awaitEachGesture {
                            val firstDown = awaitFirstDown(requireUnconsumed = false)
                            val dividerX = size.width * splitFraction
                            val startedNearHandle = hasDualCompare && abs(firstDown.position.x - dividerX) <= handleHitPx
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
                                        if (hasDualCompare && (startedNearHandle || zoom <= 1.05f)) {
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
                if (hasDualCompare && origPlayer != null) {
                    // Layer 1 (Base): Original video TextureView
                    AndroidView(
                        factory = { ctx ->
                            TextureView(ctx).apply {
                                layoutParams = FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                origPlayer.setVideoTextureView(this)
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
                                        val splitPx = (w * splitFraction).toInt().coerceIn(0, w)
                                        v.clipBounds = Rect(splitPx, 0, w, h)
                                    }
                                }
                            }
                            container
                        },
                        update = { container ->
                            val tv = container.getChildAt(0) as? TextureView
                            if (tv != null) {
                                tv.scaleX = zoom
                                tv.scaleY = zoom
                                tv.translationX = panX
                                tv.translationY = panY
                            }
                            val w = container.width
                            val h = container.height
                            if (w > 0 && h > 0) {
                                val splitPx = (w * splitFraction).toInt().coerceIn(0, w)
                                container.clipBounds = Rect(splitPx, 0, w, h)
                                container.invalidate()
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )

                    // Crisp Vertical Divider + Handle over the live playing videos
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val boxW = constraints.maxWidth
                        val dividerPx = (boxW * splitFraction).roundToInt()

                        Box(
                            modifier = Modifier
                                .offset { IntOffset(dividerPx - 1, 0) }
                                .width(2.dp)
                                .fillMaxHeight()
                                .background(Color.White.copy(alpha = 0.92f))
                        )

                        Surface(
                            shape = CircleShape,
                            color = colors.accent,
                            border = BorderStroke(1.5.dp, Color.White),
                            shadowElevation = 4.dp,
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .offset {
                                    val halfPx = with(density) { 15.dp.toPx().roundToInt() }
                                    IntOffset((dividerPx - halfPx).coerceIn(0, (boxW - halfPx * 2).coerceAtLeast(0)), 0)
                                }
                                .size(30.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.CompareArrows,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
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

                if (hasDualCompare) {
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
