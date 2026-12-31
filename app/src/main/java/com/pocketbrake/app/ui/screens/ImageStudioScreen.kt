package com.pocketbrake.app.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoLibrary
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.pocketbrake.app.engine.AudioStudioEngine
import com.pocketbrake.app.engine.ImageStudioEngine
import com.pocketbrake.app.engine.MediaStoreOutputManager
import com.pocketbrake.app.engine.SlideshowOutput
import com.pocketbrake.app.engine.SlideshowProgress
import com.pocketbrake.app.model.AspectCropPreset
import com.pocketbrake.app.model.AudioClipInfo
import com.pocketbrake.app.model.AudioVisualStyle
import com.pocketbrake.app.model.FreeformCropRect
import com.pocketbrake.app.model.ImageBatchResult
import com.pocketbrake.app.model.ImageItemConvertConfig
import com.pocketbrake.app.model.ImageOutputFormat
import com.pocketbrake.app.model.ImageResizePreset
import com.pocketbrake.app.model.ImageStudioTab
import com.pocketbrake.app.model.PickedImageInfo
import com.pocketbrake.app.model.SlideshowCompressionOptions
import com.pocketbrake.app.model.VideoCodec
import com.pocketbrake.app.model.WatermarkFont
import com.pocketbrake.app.ui.components.AudioSourceChoiceSheet
import com.pocketbrake.app.ui.components.ConfirmResetDialog
import com.pocketbrake.app.ui.components.DeviceMusicLibraryDialog
import com.pocketbrake.app.ui.components.EditorialPrimaryButton
import com.pocketbrake.app.ui.components.EditorialSecondaryButton
import com.pocketbrake.app.ui.components.TactileChip
import com.pocketbrake.app.ui.components.TickedValueSlider
import com.pocketbrake.app.ui.components.formatBytesReadable
import com.pocketbrake.app.ui.components.formatEtaDuration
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

private enum class CropDragHandle { NONE, MOVE, LEFT, RIGHT, TOP, BOTTOM, TL, TR, BL, BR }

@OptIn(UnstableApi::class)
@Composable
fun ImageStudioScreen(
    initialTab: ImageStudioTab,
    initialUris: List<Uri>,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val colors = LocalMinabColors.current
    val strings = LocalAppStrings.current
    val v38 = strings.v3.v38
    val scope = rememberCoroutineScope()
    val engine = remember { ImageStudioEngine(context.applicationContext) }
    val audioEngine = remember { AudioStudioEngine(context.applicationContext) }
    val outputManager = remember { MediaStoreOutputManager(context.applicationContext) }

    DisposableEffect(Unit) {
        onDispose { engine.cancel() }
    }

    val screenTitle = when (initialTab) {
        ImageStudioTab.COMPRESS -> strings.v3.toolImageCompressTitle
        ImageStudioTab.CONVERT -> strings.v3.help.toolImageConvertTitle
        ImageStudioTab.RESIZE_CROP -> strings.v3.toolImageResizeTitle
        ImageStudioTab.WATERMARK -> strings.v3.toolImageWatermarkTitle
        ImageStudioTab.SLIDESHOW -> v38.toolMakeSlideshowTitle
    }
    val emptySubtitle = when (initialTab) {
        ImageStudioTab.COMPRESS -> strings.v3.toolImageCompressSub
        ImageStudioTab.CONVERT -> strings.v3.help.toolImageConvertSub
        ImageStudioTab.RESIZE_CROP -> strings.v3.toolImageResizeSub
        ImageStudioTab.WATERMARK -> strings.v3.toolImageWatermarkSub
        ImageStudioTab.SLIDESHOW -> v38.toolMakeSlideshowSub
    }

    var images by remember { mutableStateOf<List<PickedImageInfo>>(emptyList()) }
    var appendPhotosOnPick by remember { mutableStateOf(false) }
    var previewBmp by remember { mutableStateOf<Bitmap?>(null) }
    var afterPreviewBmp by remember { mutableStateOf<Bitmap?>(null) }
    var didAutoPick by remember { mutableStateOf(false) }

    // Complementary optional section toggles (OFF by default)
    var enableResizeInCompress by remember { mutableStateOf(false) }
    var enableCompressInResize by remember { mutableStateOf(false) }
    var enableCompressInConvert by remember { mutableStateOf(false) }

    // Multi-photo Image Converter state (Item 12: null = All, 0..N-1 = individual override)
    var selectedConvertIdx by remember { mutableStateOf<Int?>(null) }
    var perImageConvertOverrides by remember { mutableStateOf<Map<Int, ImageItemConvertConfig>>(emptyMap()) }

    // Compress / shared Convert options
    var outFormat by remember { mutableStateOf(ImageOutputFormat.JPG) }
    var quality by remember { mutableIntStateOf(80) }
    var targetKbEnabled by remember { mutableStateOf(false) }
    var targetKbText by remember { mutableStateOf("200") }
    var stripExif by remember { mutableStateOf(true) }
    var showExifInfoDialog by remember { mutableStateOf(false) }

    // Resize / crop options
    var resizePreset by remember { mutableStateOf(ImageResizePreset.ORIGINAL) }
    var customWText by remember { mutableStateOf("1280") }
    var customHText by remember { mutableStateOf("") }
    var aspectCrop by remember { mutableStateOf(AspectCropPreset.NONE) }
    var freeformCrop by remember { mutableStateOf(FreeformCropRect()) }
    var useFreeform by remember { mutableStateOf(false) }
    var showResetCropDialog by remember { mutableStateOf(false) }

    // Watermark options
    var wmText by remember { mutableStateOf("") }
    var wmFont by remember { mutableStateOf(WatermarkFont.MODERN) }
    var wmLogoUri by remember { mutableStateOf<Uri?>(null) }
    var wmLogoBmp by remember { mutableStateOf<Bitmap?>(null) }
    var wmX by remember { mutableFloatStateOf(0.82f) }
    var wmY by remember { mutableFloatStateOf(0.85f) }
    var wmOpacity by remember { mutableFloatStateOf(0.75f) }
    var wmScale by remember { mutableFloatStateOf(1.0f) }

    // Unified Make Slideshow options (Item 8: multi-photo + multi-audio + visual style + optional compression)
    var secPerPhoto by remember { mutableFloatStateOf(2.5f) }
    var slideMatchAudio by remember { mutableStateOf(false) }
    var slideAspect by remember { mutableStateOf(AspectCropPreset.R16_9) }
    var slideVisualStyle by remember { mutableStateOf(AudioVisualStyle.STATIC_COVER) }
    var slideCrossfade by remember { mutableStateOf(true) }
    var slideMusicTracks by remember { mutableStateOf<List<AudioClipInfo>>(emptyList()) }
    var slideCompression by remember { mutableStateOf(SlideshowCompressionOptions()) }
    var showMusicSourceSheet by remember { mutableStateOf(false) }
    var showMusicLibraryDialog by remember { mutableStateOf(false) }

    var isBusy by remember { mutableStateOf(false) }
    var slideProgress by remember { mutableStateOf(SlideshowProgress(0f, "", 0, 0)) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var batchResult by remember { mutableStateOf<ImageBatchResult?>(null) }
    var slideshowOutput by remember { mutableStateOf<SlideshowOutput?>(null) }
    var showDeleteOutputDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }

    val loadPickedImageUris: (List<Uri>, Boolean) -> Unit = { uris, append ->
        if (uris.isNotEmpty()) {
            batchResult = null
            slideshowOutput = null
            afterPreviewBmp = null
            errorMsg = null
            scope.launch {
                val infos = uris.mapNotNull { u -> runCatching { engine.inspectImage(u) }.getOrNull() }
                if (infos.isNotEmpty()) {
                    if (append && images.isNotEmpty()) {
                        val existing = images.map { it.uri.toString() }.toSet()
                        val added = infos.filterNot { it.uri.toString() in existing }
                        images = images + added
                    } else {
                        images = infos
                        selectedConvertIdx = null
                        perImageConvertOverrides = emptyMap()
                        previewBmp = infos.firstOrNull()?.let { runCatching { engine.decodeOrientedBitmap(it.uri, 1080) }.getOrNull() }
                    }
                }
            }
        }
    }

    val multiPhotoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = 30)
    ) { uris ->
        val append = appendPhotosOnPick
        appendPhotosOnPick = false
        loadPickedImageUris(uris, append)
    }

    val multiDocImagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        val append = appendPhotosOnPick
        appendPhotosOnPick = false
        loadPickedImageUris(uris, append)
    }

    // Item 9: Load URIs picked in-place from Tools tab, or fallback-open picker if entered empty
    LaunchedEffect(initialUris) {
        if (initialUris.isNotEmpty()) {
            didAutoPick = true
            loadPickedImageUris(initialUris, append = false)
        } else if (images.isEmpty() && !didAutoPick) {
            didAutoPick = true
            multiPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
    }

    // Keep preview bitmap in sync when user switches selected image index in multi-photo Convert mode
    LaunchedEffect(selectedConvertIdx, images) {
        if (images.isEmpty()) {
            previewBmp = null
            return@LaunchedEffect
        }
        val idx = (selectedConvertIdx ?: 0).coerceIn(0, images.lastIndex)
        previewBmp = runCatching { engine.decodeOrientedBitmap(images[idx].uri, 1080) }.getOrNull()
    }

    val logoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) wmLogoUri = uri }

    val loadAddedMusicUris: (List<Uri>) -> Unit = { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val probed = uris.mapNotNull { u -> runCatching { audioEngine.probeAudio(u) }.getOrNull() }
                if (probed.isNotEmpty()) {
                    val existing = slideMusicTracks.map { it.uri.toString() }.toSet()
                    val added = probed.filterNot { it.uri.toString() in existing }
                    val updated = slideMusicTracks + added
                    slideMusicTracks = updated
                    if (images.size == 1 && updated.isNotEmpty()) {
                        slideMatchAudio = true
                    }
                }
            }
        }
    }

    val musicDocPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris -> loadAddedMusicUris(uris) }

    val audioPermName = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
    val audioPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) showMusicLibraryDialog = true
        else Toast.makeText(context, strings.v3.permissionAudioNeeded, Toast.LENGTH_SHORT).show()
    }

    LaunchedEffect(wmLogoUri) {
        wmLogoBmp = wmLogoUri?.let { uri -> runCatching { engine.decodeOrientedBitmap(uri, 480) }.getOrNull() }
    }

    LaunchedEffect(batchResult?.firstOutputUri) {
        val outUri = batchResult?.firstOutputUri
        afterPreviewBmp = if (outUri != null) {
            runCatching { engine.decodeOrientedBitmap(outUri, 1080) }.getOrNull()
        } else {
            null
        }
    }

    // Inline ExoPlayer for finished Slideshow MP4 preview (video 04:51-05:05)
    val slideshowPlayer = remember(slideshowOutput?.uri) {
        slideshowOutput?.uri?.let { uri ->
            ExoPlayer.Builder(context).build().apply {
                setMediaItem(MediaItem.fromUri(uri))
                prepare()
            }
        }
    }
    DisposableEffect(slideshowPlayer) {
        onDispose { slideshowPlayer?.release() }
    }

    // Live output estimation (for card strip & Start button)
    val totalInBytes = images.sumOf { it.sizeBytes }
    val totalAudioDurSec = slideMusicTracks.sumOf { it.durationMs } / 1000f
    val applyFormatNow = initialTab == ImageStudioTab.COMPRESS || initialTab == ImageStudioTab.CONVERT || enableCompressInResize
    val applyCompressNow = initialTab == ImageStudioTab.COMPRESS ||
        (initialTab == ImageStudioTab.CONVERT && enableCompressInConvert) ||
        enableCompressInResize
    val applyResizeNow = initialTab == ImageStudioTab.RESIZE_CROP || enableResizeInCompress ||
        (initialTab == ImageStudioTab.CONVERT && resizePreset != ImageResizePreset.ORIGINAL)
    val liveEstBytes: Long = remember(
        images, initialTab, applyFormatNow, applyCompressNow, applyResizeNow, outFormat, quality, targetKbEnabled, targetKbText,
        resizePreset, customWText, customHText, aspectCrop, freeformCrop, useFreeform, perImageConvertOverrides,
        secPerPhoto, slideAspect, slideMusicTracks, slideMatchAudio, slideCompression, slideVisualStyle
    ) {
        if (images.isEmpty()) 0L
        else if (initialTab == ImageStudioTab.SLIDESHOW) {
            ImageStudioEngine.estimateSlideshowOutputBytes(
                photoCount = images.size,
                secondsPerPhoto = secPerPhoto,
                aspectPreset = slideAspect,
                hasMusic = slideMusicTracks.isNotEmpty(),
                matchAudioDuration = slideMatchAudio && slideMusicTracks.isNotEmpty(),
                totalAudioDurationSec = totalAudioDurSec,
                compression = slideCompression,
                visualStyle = slideVisualStyle
            )
        } else {
            images.mapIndexed { idx, img ->
                val ov = if (initialTab == ImageStudioTab.CONVERT) perImageConvertOverrides[idx] else null
                val effFmt = ov?.format ?: (if (applyFormatNow) outFormat else ImageOutputFormat.JPG)
                val effQuality = if (ov != null) (if (ov.compressEnabled) ov.quality else 95) else (if (applyCompressNow) quality else 95)
                val effTargetKb = if (ov != null) (if (ov.compressEnabled && effFmt != ImageOutputFormat.PNG) ov.targetKb else null) else (if (applyCompressNow && targetKbEnabled) targetKbText.toIntOrNull()?.coerceIn(15, 20000) else null)
                val effResize = ov?.resizePreset ?: (if (applyResizeNow) resizePreset else ImageResizePreset.ORIGINAL)
                ImageStudioEngine.estimateImageOutputBytes(
                    srcBytes = img.sizeBytes,
                    srcW = img.width,
                    srcH = img.height,
                    format = effFmt,
                    quality = effQuality,
                    targetKb = effTargetKb,
                    resizePreset = effResize,
                    customW = if (applyResizeNow) customWText.toIntOrNull() else null,
                    customH = if (applyResizeNow) customHText.toIntOrNull() else null,
                    aspectCrop = if (applyResizeNow) aspectCrop else AspectCropPreset.NONE,
                    freeformCrop = if (applyResizeNow) freeformCrop else FreeformCropRect(),
                    useFreeform = applyResizeNow && useFreeform
                )
            }.sum()
        }
    }
    val liveEstPct = if (initialTab != ImageStudioTab.SLIDESHOW && totalInBytes > 0L && liveEstBytes in 1L until totalInBytes) {
        ((1f - liveEstBytes.toFloat() / totalInBytes) * 100f).roundToInt()
    } else 0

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
            IconButton(onClick = onBack) {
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
            if (images.isNotEmpty()) {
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

        val imageScroll = rememberScrollState()
        val imgCollapseFrac = (imageScroll.value / 240f).coerceIn(0f, 1f)
        val pinnedImgHeight = (236f - 82f * imgCollapseFrac).dp

        // Larger Pinned Collapsing Image Preview Header (with live drag-to-crop, aspect mask & real logo watermark!)
        if (previewBmp != null && initialTab != ImageStudioTab.SLIDESHOW) {
            val bmp = previewBmp!!
            val aspect = (bmp.width.toFloat() / bmp.height.coerceAtLeast(1)).coerceIn(0.45f, 2.2f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MinabSpace.Lg, vertical = 6.dp)
            ) {
                when {
                    afterPreviewBmp != null && batchResult != null -> {
                        ImageSplitCompareBox(
                            beforeBmp = bmp,
                            afterBmp = afterPreviewBmp!!,
                            beforeBytes = batchResult!!.firstOriginalBytes,
                            afterBytes = batchResult!!.firstOutputBytes,
                            height = pinnedImgHeight
                        )
                    }
                    initialTab == ImageStudioTab.WATERMARK -> {
                        val currentWmX by rememberUpdatedState(wmX)
                        val currentWmY by rememberUpdatedState(wmY)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(pinnedImgHeight)
                                .clip(RoundedCornerShape(MinabRadius.Control))
                                .background(Color(0xFF101216)),
                            contentAlignment = Alignment.Center
                        ) {
                            BoxWithConstraints(
                                modifier = (if (aspect < 1f) Modifier.fillMaxHeight().aspectRatio(aspect) else Modifier.fillMaxWidth().aspectRatio(aspect))
                                    .clipToBounds()
                                    .pointerInput(Unit) {
                                        // Butter-smooth watermark dragging — never restarts on wmX/wmY updates!
                                        detectDragGestures { change, drag ->
                                            change.consume()
                                            val w = size.width.toFloat().coerceAtLeast(1f)
                                            val h = size.height.toFloat().coerceAtLeast(1f)
                                            wmX = (currentWmX + drag.x / w).coerceIn(0.02f, 0.98f)
                                            wmY = (currentWmY + drag.y / h).coerceIn(0.02f, 0.98f)
                                        }
                                    }
                            ) {
                                val bw = constraints.maxWidth
                                val bh = constraints.maxHeight
                                Image(bmp.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
                                val hasWm = wmText.isNotBlank() || wmLogoBmp != null
                                if (hasWm) {
                                    val density = LocalDensity.current
                                    val badgeMaxW = (bw * 0.65f).roundToInt().coerceAtLeast(48)
                                    val estBadgeW = with(density) { (76.dp.toPx() * wmScale).coerceIn(36f, badgeMaxW.toFloat()).roundToInt() }
                                    val estBadgeH = with(density) { (28.dp.toPx() * wmScale).coerceIn(22f, (bh * 0.45f)).roundToInt() }
                                    Row(
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .offset {
                                                IntOffset(
                                                    ((bw - estBadgeW).coerceAtLeast(4) * wmX).roundToInt(),
                                                    ((bh - estBadgeH).coerceAtLeast(4) * wmY).roundToInt()
                                                )
                                            }
                                            .alpha(wmOpacity.coerceIn(0.2f, 1f)),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        wmLogoBmp?.let { logo ->
                                            Image(
                                                bitmap = logo.asImageBitmap(),
                                                contentDescription = null,
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier
                                                    .size((30f * wmScale).dp.coerceIn(18.dp, 76.dp))
                                                    .clip(RoundedCornerShape(4.dp))
                                            )
                                        }
                                        if (wmText.isNotBlank()) {
                                            Surface(
                                                shape = RoundedCornerShape(4.dp),
                                                color = Color.Black.copy(alpha = 0.48f),
                                                border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.55f))
                                            ) {
                                                Text(
                                                    text = wmText,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontSize = (11f * wmScale).coerceIn(8f, 22f).sp,
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    color = Color.White,
                                                    maxLines = 1,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        val showFreeform = applyResizeNow && useFreeform
                        val showAspectMask = applyResizeNow && !useFreeform && aspectCrop != AspectCropPreset.NONE && aspectCrop.ratio != null
                        val currentCrop by rememberUpdatedState(freeformCrop)

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(pinnedImgHeight)
                                .clip(RoundedCornerShape(MinabRadius.Control))
                                .background(Color(0xFF101216)),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = (if (aspect < 1f) Modifier.fillMaxHeight().aspectRatio(aspect) else Modifier.fillMaxWidth().aspectRatio(aspect))
                                    .clipToBounds()
                                    .then(
                                        if (showFreeform) {
                                            Modifier.pointerInput(Unit) {
                                                var handle = CropDragHandle.NONE
                                                detectDragGestures(
                                                    onDragStart = { start ->
                                                        val w = size.width.toFloat().coerceAtLeast(1f)
                                                        val h = size.height.toFloat().coerceAtLeast(1f)
                                                        val nx = start.x / w
                                                        val ny = start.y / h
                                                        val c = currentCrop
                                                        val tol = 0.11f
                                                        val nearL = abs(nx - c.left) <= tol
                                                        val nearR = abs(nx - c.right) <= tol
                                                        val nearT = abs(ny - c.top) <= tol
                                                        val nearB = abs(ny - c.bottom) <= tol
                                                        handle = when {
                                                            nearL && nearT -> CropDragHandle.TL
                                                            nearR && nearT -> CropDragHandle.TR
                                                            nearL && nearB -> CropDragHandle.BL
                                                            nearR && nearB -> CropDragHandle.BR
                                                            nearL -> CropDragHandle.LEFT
                                                            nearR -> CropDragHandle.RIGHT
                                                            nearT -> CropDragHandle.TOP
                                                            nearB -> CropDragHandle.BOTTOM
                                                            nx in c.left..c.right && ny in c.top..c.bottom -> CropDragHandle.MOVE
                                                            else -> CropDragHandle.NONE
                                                        }
                                                    },
                                                    onDragEnd = { handle = CropDragHandle.NONE },
                                                    onDragCancel = { handle = CropDragHandle.NONE },
                                                    onDrag = { change, drag ->
                                                        if (handle == CropDragHandle.NONE) return@detectDragGestures
                                                        change.consume()
                                                        val w = size.width.toFloat().coerceAtLeast(1f)
                                                        val h = size.height.toFloat().coerceAtLeast(1f)
                                                        val dx = drag.x / w
                                                        val dy = drag.y / h
                                                        val c = currentCrop
                                                        val minSpan = 0.15f
                                                        freeformCrop = when (handle) {
                                                            CropDragHandle.MOVE -> {
                                                                val cw = c.right - c.left
                                                                val ch = c.bottom - c.top
                                                                val nl = (c.left + dx).coerceIn(0f, (1f - cw).coerceAtLeast(0f))
                                                                val nt = (c.top + dy).coerceIn(0f, (1f - ch).coerceAtLeast(0f))
                                                                FreeformCropRect(nl, nt, nl + cw, nt + ch)
                                                            }
                                                            CropDragHandle.LEFT -> c.copy(left = (c.left + dx).coerceIn(0f, c.right - minSpan))
                                                            CropDragHandle.RIGHT -> c.copy(right = (c.right + dx).coerceIn(c.left + minSpan, 1f))
                                                            CropDragHandle.TOP -> c.copy(top = (c.top + dy).coerceIn(0f, c.bottom - minSpan))
                                                            CropDragHandle.BOTTOM -> c.copy(bottom = (c.bottom + dy).coerceIn(c.top + minSpan, 1f))
                                                            CropDragHandle.TL -> c.copy(left = (c.left + dx).coerceIn(0f, c.right - minSpan), top = (c.top + dy).coerceIn(0f, c.bottom - minSpan))
                                                            CropDragHandle.TR -> c.copy(right = (c.right + dx).coerceIn(c.left + minSpan, 1f), top = (c.top + dy).coerceIn(0f, c.bottom - minSpan))
                                                            CropDragHandle.BL -> c.copy(left = (c.left + dx).coerceIn(0f, c.right - minSpan), bottom = (c.bottom + dy).coerceIn(c.top + minSpan, 1f))
                                                            CropDragHandle.BR -> c.copy(right = (c.right + dx).coerceIn(c.left + minSpan, 1f), bottom = (c.bottom + dy).coerceIn(c.top + minSpan, 1f))
                                                            CropDragHandle.NONE -> c
                                                        }
                                                    }
                                                )
                                            }
                                        } else Modifier
                                    )
                            ) {
                                Image(bmp.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())

                                if (showFreeform || showAspectMask) {
                                    val cropRect = if (showFreeform) {
                                        freeformCrop
                                    } else {
                                        val r = aspectCrop.ratio!!
                                        val curR = bmp.width.toFloat() / bmp.height.coerceAtLeast(1)
                                        if (curR > r) {
                                            val wf = (r / curR).coerceIn(0.15f, 1f)
                                            val margin = (1f - wf) / 2f
                                            FreeformCropRect(margin, 0f, 1f - margin, 1f)
                                        } else {
                                            val hf = (curR / r).coerceIn(0.15f, 1f)
                                            val margin = (1f - hf) / 2f
                                            FreeformCropRect(0f, margin, 1f, 1f - margin)
                                        }
                                    }
                                    val frameColor = colors.success
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val l = size.width * cropRect.left
                                        val t = size.height * cropRect.top
                                        val r = size.width * cropRect.right
                                        val b = size.height * cropRect.bottom
                                        val mask = Color.Black.copy(alpha = 0.56f)
                                        drawRect(mask, Offset(0f, 0f), Size(size.width, t))
                                        drawRect(mask, Offset(0f, b), Size(size.width, size.height - b))
                                        drawRect(mask, Offset(0f, t), Size(l, b - t))
                                        drawRect(mask, Offset(r, t), Size(size.width - r, b - t))
                                        drawRect(
                                            color = frameColor,
                                            topLeft = Offset(l, t),
                                            size = Size(r - l, b - t),
                                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
                                        )
                                        if (showFreeform) {
                                            val dotR = 5.5.dp.toPx()
                                            listOf(Offset(l, t), Offset(r, t), Offset(l, b), Offset(r, b)).forEach { pt ->
                                                drawCircle(Color.White, radius = dotR, center = pt)
                                                drawCircle(frameColor, radius = dotR - 1.5.dp.toPx(), center = pt)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(imageScroll)
                .padding(horizontal = MinabSpace.Lg, vertical = 10.dp)
                .alpha(if (isBusy) 0.58f else 1f),
            verticalArrangement = Arrangement.spacedBy(11.dp)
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

            // Photo Picker & Estimate Card
            Surface(
                shape = RoundedCornerShape(MinabRadius.Card),
                color = colors.surface,
                border = BorderStroke(1.dp, if (images.isNotEmpty()) colors.accent.copy(alpha = 0.45f) else colors.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(MinabRadius.Card))
                    .clickable(enabled = !isBusy) {
                        multiPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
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
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = colors.accent)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (images.isEmpty()) strings.v3.pickPhotosBtn else "${images.size} photo(s)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.ink
                            )
                            if (images.isNotEmpty()) {
                                val first = images.first()
                                Text(
                                    text = ltrIsolate("${first.width}×${first.height} · ${formatBytesReadable(totalInBytes)}"),
                                    style = MinabMono.bodySmall,
                                    color = colors.inkSecondary
                                )
                            } else {
                                Text(emptySubtitle, style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary, maxLines = 2)
                            }
                        }
                        if (images.isNotEmpty()) {
                            IconButton(
                                enabled = !isBusy,
                                onClick = { images = emptyList(); previewBmp = null; afterPreviewBmp = null; batchResult = null; slideshowOutput = null },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = null, tint = colors.inkMuted, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    if (images.isNotEmpty() && liveEstBytes > 0L) {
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
                                Text(
                                    text = if (initialTab == ImageStudioTab.SLIDESHOW) strings.v3.slideshowEstLabel else strings.v3.imageEstSizeLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.inkSecondary
                                )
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

            if (images.isNotEmpty()) {
                when (initialTab) {
                    ImageStudioTab.CONVERT -> {
                        val activeSelIdx = selectedConvertIdx
                        val sharedConvertCfg = ImageItemConvertConfig(
                            format = outFormat,
                            compressEnabled = enableCompressInConvert,
                            quality = quality,
                            targetKb = if (targetKbEnabled) targetKbText.toIntOrNull()?.coerceIn(15, 20000) else null,
                            resizePreset = resizePreset
                        )
                        val activeCfg = if (activeSelIdx != null) {
                            perImageConvertOverrides[activeSelIdx] ?: sharedConvertCfg
                        } else sharedConvertCfg
                        val hasCustomOverride = activeSelIdx != null && activeSelIdx in perImageConvertOverrides

                        val updateActiveConvert: (ImageItemConvertConfig) -> Unit = { newCfg ->
                            if (activeSelIdx != null) {
                                perImageConvertOverrides = perImageConvertOverrides + (activeSelIdx to newCfg)
                            } else {
                                outFormat = newCfg.format
                                enableCompressInConvert = newCfg.compressEnabled
                                quality = newCfg.quality
                                targetKbEnabled = newCfg.targetKb != null
                                if (newCfg.targetKb != null) targetKbText = newCfg.targetKb.toString()
                                resizePreset = newCfg.resizePreset
                            }
                        }

                        // Item 12: Multi-photo All / #1 #2 ... switcher strip
                        if (images.size > 1) {
                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                item {
                                    TactileChip(
                                        text = "${v38.convertAllChip} (${images.size})",
                                        selected = activeSelIdx == null,
                                        onClick = { selectedConvertIdx = null },
                                        height = 30.dp
                                    )
                                }
                                items(images.size) { idx ->
                                    val isSel = activeSelIdx == idx
                                    val hasOv = idx in perImageConvertOverrides
                                    Surface(
                                        shape = CircleShape,
                                        color = if (isSel) colors.accent else if (hasOv) colors.accentSoft else colors.surfaceSubtle,
                                        border = BorderStroke(1.dp, if (isSel || hasOv) colors.accent else colors.border),
                                        modifier = Modifier
                                            .height(30.dp)
                                            .clip(CircleShape)
                                            .clickable { selectedConvertIdx = idx }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = ltrIsolate("#${idx + 1}"),
                                                style = MinabMono.bodySmall.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                                                color = if (isSel) Color.White else colors.ink
                                            )
                                            if (hasOv) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(6.dp)
                                                        .clip(CircleShape)
                                                        .background(if (isSel) Color.White else colors.accent)
                                                )
                                            }
                                        }
                                    }
                                }
                                item {
                                    TactileChip(
                                        text = "+",
                                        selected = false,
                                        onClick = {
                                            if (!isBusy) {
                                                appendPhotosOnPick = true
                                                multiPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                            }
                                        },
                                        height = 30.dp
                                    )
                                }
                            }
                            if (activeSelIdx != null) {
                                val selImg = images.getOrNull(activeSelIdx)
                                if (selImg != null) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = ltrIsolate("${selImg.displayName} · ${selImg.width}×${selImg.height} · ${formatBytesReadable(selImg.sizeBytes)}"),
                                            style = MinabMono.bodySmall.copy(fontSize = 10.5.sp),
                                            color = colors.inkSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (hasCustomOverride) {
                                            TextButton(
                                                onClick = { perImageConvertOverrides = perImageConvertOverrides - activeSelIdx },
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                modifier = Modifier.height(26.dp)
                                            ) {
                                                Text(v38.resetToAllBtn, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp, fontWeight = FontWeight.Bold), color = colors.danger)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        TactileChip(
                            text = strings.v3.help.pickFromFilesHeic,
                            selected = false,
                            onClick = {
                                if (!isBusy) {
                                    appendPhotosOnPick = false
                                    multiDocImagePicker.launch(arrayOf("image/*"))
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            height = 34.dp
                        )
                        Text(strings.formatLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(ImageOutputFormat.JPG, ImageOutputFormat.PNG, ImageOutputFormat.WEBP).forEach { fmt ->
                                TactileChip(
                                    text = fmt.label,
                                    selected = activeCfg.format == fmt,
                                    onClick = { if (!isBusy) updateActiveConvert(activeCfg.copy(format = fmt)) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(strings.v3.stripExifLabel, style = MaterialTheme.typography.bodyMedium, color = colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                                IconButton(onClick = { showExifInfoDialog = true }, modifier = Modifier.size(26.dp)) {
                                    Icon(Icons.Rounded.Info, contentDescription = strings.v3.exifInfoTitle, tint = colors.accent, modifier = Modifier.size(16.dp))
                                }
                            }
                            Switch(checked = stripExif, onCheckedChange = { stripExif = it }, enabled = !isBusy)
                        }

                        // Item 11 FIX: Expandable Compress Output card works for ALL formats including PNG!
                        Surface(
                            shape = RoundedCornerShape(MinabRadius.Control),
                            color = colors.surfaceSubtle.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, if (activeCfg.compressEnabled) colors.accent.copy(alpha = 0.45f) else colors.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = !isBusy) {
                                            updateActiveConvert(activeCfg.copy(compressEnabled = !activeCfg.compressEnabled))
                                        },
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = strings.v3.help.optionalCompressInConvert,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = colors.ink,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Switch(
                                        checked = activeCfg.compressEnabled,
                                        onCheckedChange = { updateActiveConvert(activeCfg.copy(compressEnabled = it)) },
                                        enabled = !isBusy
                                    )
                                }
                                AnimatedVisibility(visible = activeCfg.compressEnabled) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (activeCfg.format == ImageOutputFormat.PNG) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = colors.warning.copy(alpha = 0.12f),
                                                border = BorderStroke(1.dp, colors.warning.copy(alpha = 0.40f)),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(modifier = Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                                    Text(v38.pngLosslessNote, style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp), color = colors.ink)
                                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                        TactileChip(v38.switchToWebpBtn, false, { updateActiveConvert(activeCfg.copy(format = ImageOutputFormat.WEBP)) }, Modifier.weight(1f), height = 30.dp)
                                                        TactileChip(v38.switchToJpgBtn, false, { updateActiveConvert(activeCfg.copy(format = ImageOutputFormat.JPG)) }, Modifier.weight(1f), height = 30.dp)
                                                    }
                                                }
                                            }
                                        } else {
                                            val isTargetOn = activeCfg.targetKb != null
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(strings.v3.targetKbToggle, style = MaterialTheme.typography.bodyMedium, color = colors.ink)
                                                Switch(
                                                    checked = isTargetOn,
                                                    onCheckedChange = { on ->
                                                        val kbVal = if (on) (targetKbText.toIntOrNull()?.coerceIn(15, 20000) ?: 200) else null
                                                        updateActiveConvert(activeCfg.copy(targetKb = kbVal))
                                                    },
                                                    enabled = !isBusy
                                                )
                                            }
                                            if (isTargetOn) {
                                                val curKb = activeCfg.targetKb ?: 200
                                                OutlinedTextField(
                                                    value = if (activeSelIdx != null) curKb.toString() else targetKbText,
                                                    onValueChange = { raw ->
                                                        val digits = raw.filter(Char::isDigit).take(5)
                                                        if (activeSelIdx == null) targetKbText = digits
                                                        val parsed = digits.toIntOrNull()?.coerceIn(15, 20000) ?: 200
                                                        updateActiveConvert(activeCfg.copy(targetKb = parsed))
                                                    },
                                                    enabled = !isBusy,
                                                    label = { Text(strings.v3.targetKbLabel) },
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                                                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                                                    singleLine = true,
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                                TickedValueSlider(
                                                    value = curKb.toFloat().coerceIn(50f, 2000f),
                                                    valueRange = 50f..2000f,
                                                    ticks = listOf(100f, 200f, 500f, 1000f, 1500f, 2000f),
                                                    enabled = !isBusy,
                                                    onValueChange = {
                                                        val v = it.roundToInt()
                                                        if (activeSelIdx == null) targetKbText = v.toString()
                                                        updateActiveConvert(activeCfg.copy(targetKb = v))
                                                    }
                                                )
                                            } else {
                                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                    Text("Quality", style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                                                    Text(ltrIsolate("${activeCfg.quality}%"), style = MinabMono.label, color = colors.accent)
                                                }
                                                TickedValueSlider(
                                                    value = activeCfg.quality.toFloat(),
                                                    valueRange = 10f..100f,
                                                    ticks = listOf(25f, 50f, 75f, 85f, 95f),
                                                    enabled = !isBusy,
                                                    onValueChange = { updateActiveConvert(activeCfg.copy(quality = it.roundToInt().coerceIn(10, 100))) }
                                                )
                                            }
                                        }

                                        // Optional Resize chips available for JPG, WebP, AND PNG
                                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                            listOf(ImageResizePreset.ORIGINAL, ImageResizePreset.P1920, ImageResizePreset.P1280, ImageResizePreset.P800).forEach { rp ->
                                                TactileChip(
                                                    text = rp.label,
                                                    selected = activeCfg.resizePreset == rp,
                                                    onClick = { if (!isBusy) updateActiveConvert(activeCfg.copy(resizePreset = rp)) },
                                                    modifier = Modifier.weight(1f),
                                                    height = 29.dp
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    ImageStudioTab.COMPRESS -> {
                        CompressControlsBlock(
                            outFormat = outFormat,
                            onFormatChange = { if (!isBusy) outFormat = it },
                            quality = quality,
                            onQualityChange = { quality = it },
                            targetKbEnabled = targetKbEnabled,
                            onTargetKbEnabledChange = { targetKbEnabled = it },
                            targetKbText = targetKbText,
                            onTargetKbTextChange = { targetKbText = it },
                            stripExif = stripExif,
                            onStripExifChange = { stripExif = it },
                            onShowExifInfo = { showExifInfoDialog = true },
                            enabled = !isBusy
                        )

                        Surface(
                            shape = RoundedCornerShape(MinabRadius.Control),
                            color = colors.surfaceSubtle.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(strings.v3.optionalResizeCropToggle, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = colors.ink, modifier = Modifier.weight(1f))
                                    Switch(checked = enableResizeInCompress, onCheckedChange = { enableResizeInCompress = it }, enabled = !isBusy)
                                }
                                AnimatedVisibility(visible = enableResizeInCompress) {
                                    ResizeCropControlsBlock(
                                        resizePreset = resizePreset,
                                        onResizePresetChange = { resizePreset = it },
                                        customWText = customWText,
                                        onCustomWChange = { customWText = it },
                                        customHText = customHText,
                                        onCustomHChange = { customHText = it },
                                        aspectCrop = aspectCrop,
                                        onAspectChange = { aspectCrop = it },
                                        useFreeform = useFreeform,
                                        onUseFreeformChange = { useFreeform = it },
                                        freeformCrop = freeformCrop,
                                        onFreeformChange = { freeformCrop = it },
                                        onRequestResetCrop = { showResetCropDialog = true },
                                        enabled = !isBusy
                                    )
                                }
                            }
                        }
                    }

                    ImageStudioTab.RESIZE_CROP -> {
                        ResizeCropControlsBlock(
                            resizePreset = resizePreset,
                            onResizePresetChange = { resizePreset = it },
                            customWText = customWText,
                            onCustomWChange = { customWText = it },
                            customHText = customHText,
                            onCustomHChange = { customHText = it },
                            aspectCrop = aspectCrop,
                            onAspectChange = { aspectCrop = it },
                            useFreeform = useFreeform,
                            onUseFreeformChange = { useFreeform = it },
                            freeformCrop = freeformCrop,
                            onFreeformChange = { freeformCrop = it },
                            onRequestResetCrop = { showResetCropDialog = true },
                            enabled = !isBusy
                        )

                        Surface(
                            shape = RoundedCornerShape(MinabRadius.Control),
                            color = colors.surfaceSubtle.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(strings.v3.optionalCompressFormatToggle, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = colors.ink, modifier = Modifier.weight(1f))
                                    Switch(checked = enableCompressInResize, onCheckedChange = { enableCompressInResize = it }, enabled = !isBusy)
                                }
                                AnimatedVisibility(visible = enableCompressInResize) {
                                    CompressControlsBlock(
                                        outFormat = outFormat,
                                        onFormatChange = { outFormat = it },
                                        quality = quality,
                                        onQualityChange = { quality = it },
                                        targetKbEnabled = targetKbEnabled,
                                        onTargetKbEnabledChange = { targetKbEnabled = it },
                                        targetKbText = targetKbText,
                                        onTargetKbTextChange = { targetKbText = it },
                                        stripExif = stripExif,
                                        onStripExifChange = { stripExif = it },
                                        onShowExifInfo = { showExifInfoDialog = true },
                                        enabled = !isBusy
                                    )
                                }
                            }
                        }
                    }

                    ImageStudioTab.WATERMARK -> {
                        if (previewBmp != null) {
                            Text(strings.watermarkDragHint, style = MaterialTheme.typography.labelSmall, color = colors.inkMuted)
                        }
                        OutlinedTextField(
                            value = wmText,
                            onValueChange = { wmText = it.take(40) },
                            enabled = !isBusy,
                            placeholder = { Text(strings.watermarkTextHint) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TactileChip(
                                strings.watermarkPickImage,
                                wmLogoUri != null,
                                { if (!isBusy) logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                Modifier.weight(1f)
                            )
                            if (wmText.isNotBlank() || wmLogoUri != null) {
                                TactileChip(strings.watermarkClear, false, { if (!isBusy) { wmText = ""; wmLogoUri = null } })
                            }
                        }
                        if (wmText.isNotBlank()) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                contentPadding = PaddingValues(end = 4.dp)
                            ) {
                                items(WatermarkFont.entries) { wf ->
                                    TactileChip(wf.label, wmFont == wf, { if (!isBusy) wmFont = wf }, height = 30.dp)
                                }
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(strings.v3.watermarkSizeLabel, style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                            Text(ltrIsolate(String.format(Locale.US, "%.1f×", wmScale)), style = MinabMono.bodySmall.copy(fontWeight = FontWeight.Bold), color = colors.accent)
                        }
                        TickedValueSlider(
                            value = wmScale,
                            valueRange = 0.5f..2.0f,
                            ticks = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f),
                            enabled = !isBusy,
                            onValueChange = { wmScale = (it * 20f).roundToInt() / 20f }
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Opacity", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                            Text(ltrIsolate("${(wmOpacity * 100).roundToInt()}%"), style = MinabMono.bodySmall.copy(fontWeight = FontWeight.Bold), color = colors.accent)
                        }
                        TickedValueSlider(
                            value = wmOpacity,
                            valueRange = 0.2f..1f,
                            ticks = listOf(0.25f, 0.5f, 0.75f, 1f),
                            enabled = !isBusy,
                            onValueChange = { wmOpacity = it }
                        )
                    }

                    ImageStudioTab.SLIDESHOW -> {
                        // Inline Video Player for finished Slideshow MP4! (video 04:51-05:05)
                        slideshowOutput?.let { out ->
                            Surface(
                                shape = RoundedCornerShape(MinabRadius.Card),
                                color = colors.success.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, colors.success.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (slideshowPlayer != null) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(210.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(Color.Black)
                                        ) {
                                            AndroidView(
                                                factory = { ctx ->
                                                    PlayerView(ctx).apply {
                                                        player = slideshowPlayer
                                                        useController = true
                                                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                                                    }
                                                },
                                                update = { pv -> pv.player = slideshowPlayer },
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }
                                    Text(
                                        text = ltrIsolate("${out.fileName} · ${formatBytesReadable(out.sizeBytes)} · ${String.format(Locale.US, "%.1fs", out.durationSec)}"),
                                        style = MinabMono.bodySmall.copy(fontWeight = FontWeight.Bold),
                                        color = colors.success
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        EditorialSecondaryButton(
                                            text = strings.v3.openOutputBtn,
                                            icon = Icons.AutoMirrored.Rounded.OpenInNew,
                                            onClick = {
                                                runCatching {
                                                    val intent = Intent(Intent.ACTION_VIEW).apply {
                                                        setDataAndType(out.uri, "video/mp4")
                                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                    }
                                                    context.startActivity(Intent.createChooser(intent, null))
                                                }
                                            },
                                            modifier = Modifier.weight(1f),
                                            height = 40.dp
                                        )
                                        EditorialSecondaryButton(
                                            text = strings.shareBtn,
                                            icon = Icons.Rounded.Share,
                                            onClick = { context.startActivity(outputManager.createShareIntent(out.uri, "video/mp4")) },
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
                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.v3.deleteShortBtn, tint = colors.danger, modifier = Modifier.size(16.dp))
                                                Text(strings.v3.deleteShortBtn, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = colors.danger)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Duration Mode (Match Audio vs Fixed Per Photo)
                        if (slideMusicTracks.isNotEmpty()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TactileChip(v38.matchAudioDurationChip, slideMatchAudio, { if (!isBusy) slideMatchAudio = true }, Modifier.weight(1f), height = 32.dp)
                                TactileChip(v38.fixedPerPhotoChip, !slideMatchAudio, { if (!isBusy) slideMatchAudio = false }, Modifier.weight(1f), height = 32.dp)
                            }
                        }
                        if (!slideMatchAudio || slideMusicTracks.isEmpty()) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(strings.v3.secondsPerPhotoLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                                Text(ltrIsolate(String.format(Locale.US, "%.1fs", secPerPhoto)), style = MinabMono.label, color = colors.accent)
                            }
                            TickedValueSlider(
                                value = secPerPhoto,
                                valueRange = 1.0f..10.0f,
                                ticks = listOf(1.5f, 2.5f, 3.5f, 5.0f, 7.0f, 10.0f),
                                enabled = !isBusy,
                                onValueChange = { secPerPhoto = (it * 2f).roundToInt() / 2f }
                            )
                        }

                        // Visual Style
                        Text(v38.visualStyleLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TactileChip(v38.styleStaticLabel, slideVisualStyle == AudioVisualStyle.STATIC_COVER, { if (!isBusy) slideVisualStyle = AudioVisualStyle.STATIC_COVER }, Modifier.weight(1f), height = 32.dp)
                            TactileChip(v38.styleZoomLabel, slideVisualStyle == AudioVisualStyle.KEN_BURNS_ZOOM, { if (!isBusy) slideVisualStyle = AudioVisualStyle.KEN_BURNS_ZOOM }, Modifier.weight(1f), height = 32.dp)
                            TactileChip(v38.styleWaveformLabel, slideVisualStyle == AudioVisualStyle.LIVE_WAVEFORM, {
                                if (!isBusy && slideMusicTracks.isNotEmpty()) slideVisualStyle = AudioVisualStyle.LIVE_WAVEFORM
                            }, Modifier.weight(1f), height = 32.dp)
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(AspectCropPreset.R16_9, AspectCropPreset.R9_16, AspectCropPreset.R1_1, AspectCropPreset.R4_5).forEach { asp ->
                                TactileChip(ltrIsolate(asp.label), slideAspect == asp, { if (!isBusy) slideAspect = asp }, Modifier.weight(1f), height = 30.dp)
                            }
                        }

                        if (images.size >= 2) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(strings.v3.crossfadeLabel, style = MaterialTheme.typography.bodyMedium, color = colors.ink)
                                Switch(checked = slideCrossfade, onCheckedChange = { slideCrossfade = it }, enabled = !isBusy)
                            }
                        }

                        // Add Photos + Reorderable Photo List
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("${images.size} photo(s)", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = colors.inkSecondary)
                            TactileChip(v38.addMorePhotosBtn, false, {
                                if (!isBusy) {
                                    appendPhotosOnPick = true
                                    multiPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }
                            }, height = 28.dp)
                        }
                        images.forEachIndexed { idx, img ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.surfaceSubtle)
                                    .padding(horizontal = 10.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(ltrIsolate("${idx + 1}. ${img.displayName}"), style = MaterialTheme.typography.labelSmall, color = colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                IconButton(
                                    onClick = { if (idx > 0) { val m = images.toMutableList(); m.add(idx - 1, m.removeAt(idx)); images = m } },
                                    enabled = !isBusy && idx > 0,
                                    modifier = Modifier.size(26.dp)
                                ) { Icon(Icons.Rounded.ArrowUpward, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                IconButton(
                                    onClick = { if (idx < images.lastIndex) { val m = images.toMutableList(); m.add(idx + 1, m.removeAt(idx)); images = m } },
                                    enabled = !isBusy && idx < images.lastIndex,
                                    modifier = Modifier.size(26.dp)
                                ) { Icon(Icons.Rounded.ArrowDownward, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                IconButton(
                                    onClick = { if (images.size > 1) images = images.filterIndexed { i, _ -> i != idx } },
                                    enabled = !isBusy && images.size > 1,
                                    modifier = Modifier.size(26.dp)
                                ) { Icon(Icons.Rounded.Close, contentDescription = null, tint = colors.danger, modifier = Modifier.size(14.dp)) }
                            }
                        }

                        // Multi-Track Music Section (Item 8)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            val totalDurText = if (slideMusicTracks.isNotEmpty()) " (${formatEtaDuration(totalAudioDurSec.roundToInt())})" else ""
                            Text("${v38.totalMusicLabel}${totalDurText}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = colors.inkSecondary)
                            TactileChip(v38.addMusicTrackBtn, slideMusicTracks.isNotEmpty(), { if (!isBusy) showMusicSourceSheet = true }, height = 28.dp)
                        }
                        slideMusicTracks.forEachIndexed { idx, tr ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.accentSoft.copy(alpha = 0.55f))
                                    .padding(horizontal = 10.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(ltrIsolate("${idx + 1}. ${tr.displayName} · ${formatEtaDuration((tr.durationMs / 1000L).toInt())}"), style = MaterialTheme.typography.labelSmall, color = colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                IconButton(
                                    onClick = { if (idx > 0) { val m = slideMusicTracks.toMutableList(); m.add(idx - 1, m.removeAt(idx)); slideMusicTracks = m } },
                                    enabled = !isBusy && idx > 0,
                                    modifier = Modifier.size(26.dp)
                                ) { Icon(Icons.Rounded.ArrowUpward, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                IconButton(
                                    onClick = { if (idx < slideMusicTracks.lastIndex) { val m = slideMusicTracks.toMutableList(); m.add(idx + 1, m.removeAt(idx)); slideMusicTracks = m } },
                                    enabled = !isBusy && idx < slideMusicTracks.lastIndex,
                                    modifier = Modifier.size(26.dp)
                                ) { Icon(Icons.Rounded.ArrowDownward, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                IconButton(
                                    onClick = {
                                        val next = slideMusicTracks.filterIndexed { i, _ -> i != idx }
                                        slideMusicTracks = next
                                        if (next.isEmpty() && slideVisualStyle == AudioVisualStyle.LIVE_WAVEFORM) {
                                            slideVisualStyle = AudioVisualStyle.STATIC_COVER
                                        }
                                    },
                                    enabled = !isBusy,
                                    modifier = Modifier.size(26.dp)
                                ) { Icon(Icons.Rounded.Close, contentDescription = null, tint = colors.danger, modifier = Modifier.size(14.dp)) }
                            }
                        }

                        // Optional Compression Settings Card (Item 8)
                        Surface(
                            shape = RoundedCornerShape(MinabRadius.Control),
                            color = colors.surfaceSubtle.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, if (slideCompression.enabled) colors.accent.copy(alpha = 0.45f) else colors.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = !isBusy) { slideCompression = slideCompression.copy(enabled = !slideCompression.enabled) },
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(v38.slideshowCompressToggle, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = colors.ink, modifier = Modifier.weight(1f))
                                    Switch(checked = slideCompression.enabled, onCheckedChange = { slideCompression = slideCompression.copy(enabled = it) }, enabled = !isBusy)
                                }
                                AnimatedVisibility(visible = slideCompression.enabled) {
                                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            listOf(480, 720, 1080).forEach { res ->
                                                TactileChip("${res}p", slideCompression.maxShortSide == res, { slideCompression = slideCompression.copy(maxShortSide = res) }, Modifier.weight(1f), height = 29.dp)
                                            }
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            listOf(30 to "Small", 25 to "Balanced", 21 to "High").forEach { (crf, lbl) ->
                                                TactileChip(lbl, slideCompression.crf == crf, { slideCompression = slideCompression.copy(crf = crf) }, Modifier.weight(1f), height = 29.dp)
                                            }
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            TactileChip("H.264", slideCompression.codec == VideoCodec.H264, { slideCompression = slideCompression.copy(codec = VideoCodec.H264) }, Modifier.weight(1f), height = 29.dp)
                                            TactileChip("H.265", slideCompression.codec == VideoCodec.H265, { slideCompression = slideCompression.copy(codec = VideoCodec.H265) }, Modifier.weight(1f), height = 29.dp)
                                        }
                                        if (slideMusicTracks.isNotEmpty()) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                                listOf(64, 96, 128, 192).forEach { kbps ->
                                                    TactileChip("${kbps}k", slideCompression.audioBitrateKbps == kbps, { slideCompression = slideCompression.copy(audioBitrateKbps = kbps) }, Modifier.weight(1f), height = 28.dp)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            errorMsg?.let { err ->
                Surface(shape = RoundedCornerShape(MinabRadius.Control), color = colors.danger.copy(alpha = 0.12f), modifier = Modifier.fillMaxWidth()) {
                    Text(err, style = MaterialTheme.typography.bodySmall, color = colors.danger, modifier = Modifier.padding(12.dp))
                }
            }

            batchResult?.let { res ->
                Surface(
                    shape = RoundedCornerShape(MinabRadius.Card),
                    color = colors.success.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, colors.success.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = colors.success)
                            Text("${res.processedCount} photo(s) saved", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = colors.success)
                        }
                        Text(ltrIsolate("${formatBytesReadable(res.totalOriginalBytes)} → ${formatBytesReadable(res.totalOutputBytes)}"), style = MinabMono.metric, color = colors.ink)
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
                                                setDataAndType(uri, res.outputMimeType)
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
                                onClick = { context.startActivity(outputManager.createShareMultipleIntent(res.savedUris, res.outputMimeType)) },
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
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.v3.deleteShortBtn, tint = colors.danger, modifier = Modifier.size(16.dp))
                                    Text(strings.v3.deleteShortBtn, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = colors.danger)
                                }
                            }
                        }
                    }
                }
            }
        }

        // STICKY / PINNED Live Progress Card above Start/Cancel (video 04:38-04:50)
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
                            text = slideProgress.label.ifBlank { strings.processingTitle },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(ltrIsolate("${(slideProgress.fraction * 100).roundToInt()}%"), style = MinabMono.bodySmall.copy(fontWeight = FontWeight.Bold), color = colors.accent)
                    }
                    LinearProgressIndicator(
                        progress = { slideProgress.fraction.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
                        color = colors.accent,
                        trackColor = colors.surface
                    )
                    if (initialTab == ImageStudioTab.SLIDESHOW) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${strings.elapsedLabel}: ${formatEtaDuration(slideProgress.elapsedSec)}", style = MinabMono.bodySmall.copy(fontSize = 10.sp), color = colors.inkSecondary)
                            Text("${strings.etaLabel}: ${if (slideProgress.etaSec > 0) "~${formatEtaDuration(slideProgress.etaSec)}" else "--"}", style = MinabMono.bodySmall.copy(fontSize = 10.sp), color = colors.inkSecondary)
                        }
                    }
                }
            }
        }

        val startLabel = when {
            isBusy -> strings.cancelBtn
            images.isEmpty() -> strings.v3.pickPhotosBtn
            liveEstBytes > 0L -> "${strings.v3.startProcessBtn} · ~${formatBytesReadable(liveEstBytes)}"
            else -> strings.v3.startProcessBtn
        }

        Surface(color = colors.surface, border = BorderStroke(1.dp, colors.border)) {
            Box(modifier = Modifier.fillMaxWidth().padding(horizontal = MinabSpace.Lg, vertical = MinabSpace.Md)) {
                EditorialPrimaryButton(
                    text = startLabel,
                    icon = if (isBusy) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                    enabled = isBusy || images.isNotEmpty(),
                    accentOverride = if (isBusy) colors.danger else colors.accent,
                    onClick = {
                        focusManager.clearFocus()
                        if (isBusy) {
                            engine.cancel()
                            isBusy = false
                            return@EditorialPrimaryButton
                        }
                        if (images.isEmpty()) {
                            multiPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            return@EditorialPrimaryButton
                        }
                        isBusy = true
                        slideProgress = SlideshowProgress(0f, images.first().displayName, 0, 0)
                        errorMsg = null
                        slideshowOutput = null
                        scope.launch {
                            runCatching {
                                if (initialTab == ImageStudioTab.SLIDESHOW) {
                                    slideshowOutput = engine.createSlideshowVideo(
                                        images = images,
                                        musicUris = slideMusicTracks.map { it.uri },
                                        secondsPerPhoto = secPerPhoto,
                                        matchAudioDuration = slideMatchAudio && slideMusicTracks.isNotEmpty(),
                                        totalAudioDurationSec = totalAudioDurSec,
                                        aspectPreset = slideAspect,
                                        visualStyle = slideVisualStyle,
                                        crossfadeEnabled = slideCrossfade,
                                        compression = slideCompression,
                                        onProgress = { slideProgress = it }
                                    )
                                } else {
                                    batchResult = engine.processBatchImages(
                                        images = images,
                                        format = if (applyFormatNow) outFormat else ImageOutputFormat.JPG,
                                        quality = if (applyCompressNow) quality else 95,
                                        targetKb = if (applyCompressNow && targetKbEnabled) targetKbText.toIntOrNull()?.coerceIn(15, 20000) else null,
                                        resizePreset = if (applyResizeNow) resizePreset else ImageResizePreset.ORIGINAL,
                                        customW = if (applyResizeNow) customWText.toIntOrNull() else null,
                                        customH = if (applyResizeNow) customHText.toIntOrNull() else null,
                                        aspectCrop = if (applyResizeNow && !useFreeform) aspectCrop else AspectCropPreset.NONE,
                                        freeformCrop = if (applyResizeNow && useFreeform) freeformCrop else FreeformCropRect(),
                                        watermarkText = if (initialTab == ImageStudioTab.WATERMARK) wmText else "",
                                        watermarkFont = wmFont,
                                        watermarkImageUri = if (initialTab == ImageStudioTab.WATERMARK) wmLogoUri else null,
                                        wmX = wmX,
                                        wmY = wmY,
                                        wmOpacity = wmOpacity,
                                        wmScale = wmScale,
                                        stripExif = if (applyFormatNow) stripExif else false,
                                        perImageOverrides = if (initialTab == ImageStudioTab.CONVERT) perImageConvertOverrides else emptyMap(),
                                        onProgress = { p, lbl -> slideProgress = SlideshowProgress(p, lbl, 0, 0) }
                                    )
                                }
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

    if (showMusicSourceSheet) {
        AudioSourceChoiceSheet(
            allowMultiple = true,
            onDismiss = { showMusicSourceSheet = false },
            onPickFromLibrary = {
                val hasPerm = ContextCompat.checkSelfPermission(context, audioPermName) == PackageManager.PERMISSION_GRANTED
                if (hasPerm) showMusicLibraryDialog = true
                else audioPermLauncher.launch(audioPermName)
            },
            onPickFromFiles = { musicDocPicker.launch(arrayOf("audio/*")) }
        )
    }

    if (showMusicLibraryDialog) {
        DeviceMusicLibraryDialog(
            allowMultiple = true,
            onDismiss = { showMusicLibraryDialog = false },
            onSelected = { uris -> loadAddedMusicUris(uris) }
        )
    }

    if (showExifInfoDialog) {
        AlertDialog(
            onDismissRequest = { showExifInfoDialog = false },
            containerColor = colors.surface,
            title = { Text(strings.v3.exifInfoTitle, color = colors.ink, fontWeight = FontWeight.Bold) },
            text = { Text(strings.v3.exifInfoBody, style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary) },
            confirmButton = {
                TextButton(onClick = { showExifInfoDialog = false }) {
                    Text(strings.close, color = colors.accent, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showResetCropDialog) {
        ConfirmResetDialog(
            title = strings.v3.resetSectionTitle,
            body = strings.v3.resetSectionBody,
            confirmLabel = strings.v3.resetConfirmBtn,
            cancelLabel = strings.cancelBtn,
            onDismiss = { showResetCropDialog = false },
            onConfirm = {
                showResetCropDialog = false
                freeformCrop = FreeformCropRect()
                aspectCrop = AspectCropPreset.NONE
            }
        )
    }

    if (showDeleteOutputDialog && (batchResult != null || slideshowOutput != null)) {
        AlertDialog(
            onDismissRequest = { showDeleteOutputDialog = false },
            containerColor = colors.surface,
            title = { Text(strings.v3.deleteOutputDialogTitle, color = colors.ink) },
            text = { Text(strings.v3.deleteOutputDialogBody, style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    val uris = buildList {
                        batchResult?.savedUris?.let { addAll(it) }
                        slideshowOutput?.uri?.let { add(it) }
                    }
                    showDeleteOutputDialog = false
                    uris.forEach { outputManager.deleteOutputFile(it) }
                    batchResult = null
                    afterPreviewBmp = null
                    slideshowOutput = null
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
                outFormat = ImageOutputFormat.JPG
                quality = 80
                targetKbEnabled = false
                targetKbText = "200"
                stripExif = true
                resizePreset = ImageResizePreset.ORIGINAL
                customWText = "1280"
                customHText = ""
                aspectCrop = AspectCropPreset.NONE
                freeformCrop = FreeformCropRect()
                useFreeform = false
                wmText = ""
                wmFont = WatermarkFont.MODERN
                wmLogoUri = null
                wmX = 0.82f
                wmY = 0.85f
                wmOpacity = 0.75f
                wmScale = 1.0f
                secPerPhoto = 2.5f
                slideMatchAudio = false
                slideAspect = AspectCropPreset.R16_9
                slideVisualStyle = AudioVisualStyle.STATIC_COVER
                slideCrossfade = true
                slideMusicTracks = emptyList()
                slideCompression = SlideshowCompressionOptions()
                selectedConvertIdx = null
                perImageConvertOverrides = emptyMap()
            }
        )
    }
}

@Composable
private fun CompressControlsBlock(
    outFormat: ImageOutputFormat,
    onFormatChange: (ImageOutputFormat) -> Unit,
    quality: Int,
    onQualityChange: (Int) -> Unit,
    targetKbEnabled: Boolean,
    onTargetKbEnabledChange: (Boolean) -> Unit,
    targetKbText: String,
    onTargetKbTextChange: (String) -> Unit,
    stripExif: Boolean,
    onStripExifChange: (Boolean) -> Unit,
    onShowExifInfo: () -> Unit,
    enabled: Boolean = true
) {
    val colors = LocalMinabColors.current
    val strings = LocalAppStrings.current
    val focusManager = LocalFocusManager.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(strings.formatLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
        // Requested chip order: JPG | PNG | WebP (video 01:30)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(ImageOutputFormat.JPG, ImageOutputFormat.PNG, ImageOutputFormat.WEBP).forEach { fmt ->
                TactileChip(fmt.label, outFormat == fmt, { if (enabled) onFormatChange(fmt) }, Modifier.weight(1f))
            }
        }
        if (outFormat != ImageOutputFormat.PNG) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.v3.targetKbToggle, style = MaterialTheme.typography.bodyMedium, color = colors.ink)
                Switch(checked = targetKbEnabled, onCheckedChange = onTargetKbEnabledChange, enabled = enabled)
            }
            if (targetKbEnabled) {
                OutlinedTextField(
                    value = targetKbText,
                    onValueChange = { onTargetKbTextChange(it.filter(Char::isDigit).take(5)) },
                    enabled = enabled,
                    label = { Text(strings.v3.targetKbLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                TickedValueSlider(
                    value = (targetKbText.toFloatOrNull() ?: 200f).coerceIn(50f, 2000f),
                    valueRange = 50f..2000f,
                    ticks = listOf(100f, 200f, 500f, 1000f, 1500f, 2000f),
                    enabled = enabled,
                    onValueChange = { onTargetKbTextChange(it.roundToInt().toString()) }
                )
            } else {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Quality", style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                    Text(ltrIsolate("$quality%"), style = MinabMono.label, color = colors.accent)
                }
                TickedValueSlider(
                    value = quality.toFloat(),
                    valueRange = 10f..100f,
                    ticks = listOf(25f, 50f, 75f, 85f, 95f),
                    enabled = enabled,
                    onValueChange = { onQualityChange(it.roundToInt().coerceIn(10, 100)) }
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(strings.v3.stripExifLabel, style = MaterialTheme.typography.bodyMedium, color = colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                IconButton(onClick = onShowExifInfo, modifier = Modifier.size(26.dp)) {
                    Icon(Icons.Rounded.Info, contentDescription = strings.v3.exifInfoTitle, tint = colors.accent, modifier = Modifier.size(16.dp))
                }
            }
            Switch(checked = stripExif, onCheckedChange = onStripExifChange, enabled = enabled)
        }
    }
}

@Composable
private fun ResizeCropControlsBlock(
    resizePreset: ImageResizePreset,
    onResizePresetChange: (ImageResizePreset) -> Unit,
    customWText: String,
    onCustomWChange: (String) -> Unit,
    customHText: String,
    onCustomHChange: (String) -> Unit,
    aspectCrop: AspectCropPreset,
    onAspectChange: (AspectCropPreset) -> Unit,
    useFreeform: Boolean,
    onUseFreeformChange: (Boolean) -> Unit,
    freeformCrop: FreeformCropRect,
    onFreeformChange: (FreeformCropRect) -> Unit,
    onRequestResetCrop: () -> Unit,
    enabled: Boolean = true
) {
    val colors = LocalMinabColors.current
    val strings = LocalAppStrings.current
    val focusManager = LocalFocusManager.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(strings.v3.resizePresetLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            listOf(ImageResizePreset.ORIGINAL, ImageResizePreset.P1920, ImageResizePreset.P1280).forEach { rp ->
                TactileChip(ltrIsolate(rp.label), resizePreset == rp, { if (enabled) onResizePresetChange(rp) }, Modifier.weight(1f), height = 30.dp)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            listOf(ImageResizePreset.P800, ImageResizePreset.HALF, ImageResizePreset.CUSTOM).forEach { rp ->
                TactileChip(ltrIsolate(rp.label), resizePreset == rp, { if (enabled) onResizePresetChange(rp) }, Modifier.weight(1f), height = 30.dp)
            }
        }
        if (resizePreset == ImageResizePreset.CUSTOM) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = customWText,
                    onValueChange = { onCustomWChange(it.filter(Char::isDigit).take(5)) },
                    enabled = enabled,
                    label = { Text(strings.v3.customWidthLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = customHText,
                    onValueChange = { onCustomHChange(it.filter(Char::isDigit).take(5)) },
                    enabled = enabled,
                    label = { Text(strings.v3.customHeightLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Text(strings.aspectCropLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            AspectCropPreset.entries.forEach { asp ->
                TactileChip(
                    ltrIsolate(asp.label),
                    !useFreeform && aspectCrop == asp,
                    { if (enabled) { onUseFreeformChange(false); onAspectChange(asp) } },
                    Modifier.weight(1f),
                    height = 28.dp
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(strings.v3.freeformCropLabel, style = MaterialTheme.typography.bodyMedium, color = colors.ink)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (useFreeform && enabled) {
                    IconButton(onClick = onRequestResetCrop, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = strings.v3.resetConfirmBtn, tint = colors.danger, modifier = Modifier.size(18.dp))
                    }
                }
                Switch(
                    checked = useFreeform,
                    enabled = enabled,
                    onCheckedChange = {
                        onUseFreeformChange(it)
                        if (!it) onFreeformChange(FreeformCropRect())
                    }
                )
            }
        }
        if (useFreeform) {
            Text(strings.v3.dragCropHint, style = MaterialTheme.typography.labelSmall, color = colors.inkMuted)
            // Compact 2×2 edge slider grid (video 02:21-03:18)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CompactEdgeSlider(
                    label = strings.v3.cropLeftLabel,
                    value = freeformCrop.left,
                    valueRange = 0f..(freeformCrop.right - 0.15f).coerceAtLeast(0.05f),
                    enabled = enabled,
                    onValueChange = { onFreeformChange(freeformCrop.copy(left = it)) },
                    modifier = Modifier.weight(1f)
                )
                CompactEdgeSlider(
                    label = strings.v3.cropRightLabel,
                    value = freeformCrop.right,
                    valueRange = (freeformCrop.left + 0.15f).coerceAtMost(0.95f)..1f,
                    enabled = enabled,
                    onValueChange = { onFreeformChange(freeformCrop.copy(right = it)) },
                    modifier = Modifier.weight(1f)
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CompactEdgeSlider(
                    label = strings.v3.cropTopLabel,
                    value = freeformCrop.top,
                    valueRange = 0f..(freeformCrop.bottom - 0.15f).coerceAtLeast(0.05f),
                    enabled = enabled,
                    onValueChange = { onFreeformChange(freeformCrop.copy(top = it)) },
                    modifier = Modifier.weight(1f)
                )
                CompactEdgeSlider(
                    label = strings.v3.cropBottomLabel,
                    value = freeformCrop.bottom,
                    valueRange = (freeformCrop.top + 0.15f).coerceAtMost(0.95f)..1f,
                    enabled = enabled,
                    onValueChange = { onFreeformChange(freeformCrop.copy(bottom = it)) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun CompactEdgeSlider(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalMinabColors.current
    Column(modifier = modifier) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = colors.inkSecondary)
            Text(ltrIsolate("${(value * 100).roundToInt()}%"), style = MinabMono.bodySmall.copy(fontSize = 9.5.sp), color = colors.accent)
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            valueRange = valueRange,
            enabled = enabled,
            onValueChange = onValueChange,
            colors = SliderDefaults.colors(
                thumbColor = colors.accent,
                activeTrackColor = colors.accent,
                inactiveTrackColor = colors.borderStrong.copy(alpha = 0.6f)
            ),
            modifier = Modifier.height(26.dp)
        )
    }
}

@Composable
internal fun ImageSplitCompareBox(
    beforeBmp: Bitmap,
    afterBmp: Bitmap,
    beforeBytes: Long,
    afterBytes: Long,
    height: androidx.compose.ui.unit.Dp = 240.dp,
    beforeLabel: String = "BEFORE",
    afterLabel: String = "AFTER"
) {
    val colors = LocalMinabColors.current
    val strings = LocalAppStrings.current
    val density = LocalDensity.current
    var splitFraction by remember { mutableFloatStateOf(0.5f) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }

    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(strings.pinchZoomHint, style = MaterialTheme.typography.labelSmall, color = colors.accent)
            if (zoom > 1.05f) {
                Text(
                    text = strings.resetZoomLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.accent,
                    modifier = Modifier.clickable { zoom = 1f; panX = 0f; panY = 0f }
                )
            }
        }
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .clip(RoundedCornerShape(MinabRadius.Card))
                .background(Color(0xFF0A0B0D))
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, gestureZoom, _ ->
                        zoom = (zoom * gestureZoom).coerceIn(1f, 4f)
                        if (zoom > 1.01f) {
                            val maxPanX = (size.width * (zoom - 1f)) / 2f
                            val maxPanY = (size.height * (zoom - 1f)) / 2f
                            panX = (panX + pan.x).coerceIn(-maxPanX, maxPanX)
                            panY = (panY + pan.y).coerceIn(-maxPanY, maxPanY)
                        } else {
                            panX = 0f
                            panY = 0f
                        }
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        splitFraction = (change.position.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0.05f, 0.95f)
                    }
                }
        ) {
            val wPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
            val halfHandlePx = with(density) { 14.dp.roundToPx() }
            Image(
                bitmap = afterBmp.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = zoom
                        scaleY = zoom
                        translationX = panX
                        translationY = panY
                    }
            )
            Image(
                bitmap = beforeBmp.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        clipRect(right = size.width * splitFraction) {
                            this@drawWithContent.drawContent()
                        }
                    }
                    .graphicsLayer {
                        scaleX = zoom
                        scaleY = zoom
                        translationX = panX
                        translationY = panY
                    }
            )
            Box(
                modifier = Modifier
                    .offset { IntOffset((wPx * splitFraction).roundToInt() - 1, 0) }
                    .fillMaxHeight()
                    .size(width = 2.dp, height = maxHeight)
                    .background(Color.White)
            )
            Surface(
                shape = CircleShape,
                color = Color.White,
                shadowElevation = 4.dp,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset { IntOffset((wPx * splitFraction).roundToInt() - halfHandlePx, 0) }
                    .size(28.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.CompareArrows, contentDescription = null, tint = Color(0xFF101216), modifier = Modifier.size(16.dp))
                }
            }
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = Color.Black.copy(alpha = 0.68f),
                modifier = Modifier.align(Alignment.TopStart).padding(8.dp)
            ) {
                Text(
                    text = ltrIsolate("$beforeLabel · ${formatBytesReadable(beforeBytes)}"),
                    style = MinabMono.bodySmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = colors.success.copy(alpha = 0.85f),
                modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
            ) {
                Text(
                    text = ltrIsolate("$afterLabel · ${formatBytesReadable(afterBytes)}"),
                    style = MinabMono.bodySmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}
