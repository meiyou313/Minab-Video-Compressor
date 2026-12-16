package com.pocketbrake.app.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketbrake.app.engine.ImageStudioEngine
import com.pocketbrake.app.engine.MediaStoreOutputManager
import com.pocketbrake.app.model.AspectCropPreset
import com.pocketbrake.app.model.FreeformCropRect
import com.pocketbrake.app.model.ImageBatchResult
import com.pocketbrake.app.model.ImageOutputFormat
import com.pocketbrake.app.model.ImageResizePreset
import com.pocketbrake.app.model.ImageStudioTab
import com.pocketbrake.app.model.PickedImageInfo
import com.pocketbrake.app.model.WatermarkFont
import com.pocketbrake.app.ui.components.ConfirmResetDialog
import com.pocketbrake.app.ui.components.EditorialPrimaryButton
import com.pocketbrake.app.ui.components.EditorialSecondaryButton
import com.pocketbrake.app.ui.components.TactileChip
import com.pocketbrake.app.ui.components.TickedValueSlider
import com.pocketbrake.app.ui.components.formatBytesReadable
import com.pocketbrake.app.ui.components.ltrIsolate
import com.pocketbrake.app.ui.i18n.LocalAppStrings
import com.pocketbrake.app.ui.theme.LocalMinabColors
import com.pocketbrake.app.ui.theme.MinabMono
import com.pocketbrake.app.ui.theme.MinabRadius
import com.pocketbrake.app.ui.theme.MinabSpace
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun ImageStudioScreen(
    initialTab: ImageStudioTab,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalMinabColors.current
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    val engine = remember { ImageStudioEngine(context.applicationContext) }
    val outputManager = remember { MediaStoreOutputManager(context.applicationContext) }

    val screenTitle = when (initialTab) {
        ImageStudioTab.COMPRESS -> strings.v3.toolImageCompressTitle
        ImageStudioTab.RESIZE_CROP -> strings.v3.toolImageResizeTitle
        ImageStudioTab.WATERMARK -> strings.v3.toolImageWatermarkTitle
        ImageStudioTab.SLIDESHOW -> strings.v3.toolSlideshowTitle
    }

    var images by remember { mutableStateOf<List<PickedImageInfo>>(emptyList()) }
    var previewBmp by remember { mutableStateOf<Bitmap?>(null) }
    var afterPreviewBmp by remember { mutableStateOf<Bitmap?>(null) }

    // Complementary optional section toggles (OFF by default!) (#9 & #10)
    var enableResizeInCompress by remember { mutableStateOf(false) }
    var enableCompressInResize by remember { mutableStateOf(false) }

    // Compress options
    var outFormat by remember { mutableStateOf(ImageOutputFormat.JPG) }
    var quality by remember { mutableIntStateOf(80) }
    var targetKbEnabled by remember { mutableStateOf(false) }
    var targetKbText by remember { mutableStateOf("200") }
    var stripExif by remember { mutableStateOf(true) }

    // Resize / crop options
    var resizePreset by remember { mutableStateOf(ImageResizePreset.ORIGINAL) }
    var customWText by remember { mutableStateOf("1280") }
    var customHText by remember { mutableStateOf("") }
    var aspectCrop by remember { mutableStateOf(AspectCropPreset.NONE) }
    var freeformCrop by remember { mutableStateOf(FreeformCropRect()) }
    var useFreeform by remember { mutableStateOf(false) }

    // Watermark options
    var wmText by remember { mutableStateOf("") }
    var wmFont by remember { mutableStateOf(WatermarkFont.MODERN) }
    var wmLogoUri by remember { mutableStateOf<Uri?>(null) }
    var wmX by remember { mutableFloatStateOf(0.85f) }
    var wmY by remember { mutableFloatStateOf(0.88f) }
    var wmOpacity by remember { mutableFloatStateOf(0.75f) }

    // Slideshow options
    var secPerPhoto by remember { mutableFloatStateOf(2.5f) }
    var slideAspect by remember { mutableStateOf(AspectCropPreset.R16_9) }
    var slideCrossfade by remember { mutableStateOf(true) }
    var slideMusicUri by remember { mutableStateOf<Uri?>(null) }

    var isBusy by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var statusLabel by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var batchResult by remember { mutableStateOf<ImageBatchResult?>(null) }
    var slideshowUri by remember { mutableStateOf<Uri?>(null) }
    var showDeleteOutputDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }

    val multiPhotoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = 30)
    ) { uris ->
        if (uris.isNotEmpty()) {
            batchResult = null
            slideshowUri = null
            afterPreviewBmp = null
            errorMsg = null
            scope.launch {
                val infos = uris.mapNotNull { u -> runCatching { engine.inspectImage(u) }.getOrNull() }
                images = infos
                previewBmp = infos.firstOrNull()?.let { runCatching { engine.decodeOrientedBitmap(it.uri, 1080) }.getOrNull() }
            }
        }
    }

    val logoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) wmLogoUri = uri }

    val musicPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) slideMusicUri = uri }

    LaunchedEffect(batchResult?.firstOutputUri) {
        val outUri = batchResult?.firstOutputUri
        afterPreviewBmp = if (outUri != null) {
            runCatching { engine.decodeOrientedBitmap(outUri, 1080) }.getOrNull()
        } else {
            null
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
                IconButton(onClick = { showResetDialog = true }) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = strings.resetDefaultsBtn, tint = colors.danger, modifier = Modifier.size(20.dp))
                }
            }
        }
        HorizontalDivider(color = colors.border)

        val imageScroll = rememberScrollState()
        val imgCollapseFrac = (imageScroll.value / 240f).coerceIn(0f, 1f)
        val pinnedImgHeight = (184f - 58f * imgCollapseFrac).dp

        // Pinned Collapsing Image Preview Header (stays visible while scrolling!)
        if (previewBmp != null && initialTab != ImageStudioTab.SLIDESHOW) {
            val bmp = previewBmp!!
            val aspect = (bmp.width.toFloat() / bmp.height.coerceAtLeast(1)).coerceIn(0.5f, 2f)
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
                                    .pointerInput(wmX, wmY) {
                                        detectDragGestures { change, drag ->
                                            change.consume()
                                            wmX = (wmX + drag.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0.05f, 0.95f)
                                            wmY = (wmY + drag.y / size.height.toFloat().coerceAtLeast(1f)).coerceIn(0.08f, 0.92f)
                                        }
                                    }
                            ) {
                                val bw = constraints.maxWidth
                                val bh = constraints.maxHeight
                                Image(bmp.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
                                if (wmText.isNotBlank() || wmLogoUri != null) {
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = Color.Black.copy(alpha = 0.45f),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f)),
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .offset {
                                                IntOffset(
                                                    ((bw - 70).coerceAtLeast(4) * wmX).roundToInt(),
                                                    ((bh - 24).coerceAtLeast(4) * wmY).roundToInt()
                                                )
                                            }
                                            .alpha(wmOpacity.coerceIn(0.2f, 1f))
                                    ) {
                                        Text(
                                            text = wmText.ifBlank { "LOGO" },
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    else -> {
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
                            ) {
                                val bw = constraints.maxWidth
                                val bh = constraints.maxHeight
                                val density = LocalDensity.current
                                Image(bmp.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
                                val showCropFrame = (initialTab == ImageStudioTab.RESIZE_CROP || enableResizeInCompress) &&
                                    (useFreeform || aspectCrop != AspectCropPreset.NONE)
                                if (showCropFrame && useFreeform) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .offset { IntOffset((bw * freeformCrop.left).roundToInt(), (bh * freeformCrop.top).roundToInt()) }
                                            .size(
                                                width = with(density) { (bw * freeformCrop.widthFraction).toDp() },
                                                height = with(density) { (bh * freeformCrop.heightFraction).toDp() }
                                            )
                                            .border(2.dp, colors.success, RoundedCornerShape(2.dp))
                                    )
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
                .padding(horizontal = MinabSpace.Lg, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Photo Picker Card
            Surface(
                shape = RoundedCornerShape(MinabRadius.Card),
                color = colors.surface,
                border = BorderStroke(1.dp, if (images.isNotEmpty()) colors.accent.copy(alpha = 0.45f) else colors.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(MinabRadius.Card))
                    .clickable {
                        multiPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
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
                            val totalBytes = images.sumOf { it.sizeBytes }
                            val first = images.first()
                            Text(
                                text = ltrIsolate("${first.width}×${first.height} · ${formatBytesReadable(totalBytes)}"),
                                style = MinabMono.bodySmall,
                                color = colors.inkSecondary
                            )
                        }
                    }
                    if (images.isNotEmpty()) {
                        IconButton(
                            onClick = { images = emptyList(); previewBmp = null; afterPreviewBmp = null; batchResult = null; slideshowUri = null },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = null, tint = colors.inkMuted, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            if (images.isNotEmpty()) {
                when (initialTab) {
                    ImageStudioTab.COMPRESS -> {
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
                            onStripExifChange = { stripExif = it }
                        )

                        // Optional Resize & Crop toggle (OFF by default!) (#9)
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
                                    Switch(checked = enableResizeInCompress, onCheckedChange = { enableResizeInCompress = it })
                                }
                                AnimatedVisibility(visible = enableResizeInCompress) {
                                    ResizeCropControlsBlock(
                                        previewBmp = null,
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
                                        onFreeformChange = { freeformCrop = it }
                                    )
                                }
                            }
                        }

                        // Pixel-exact Before / After Split-Screen is shown in the pinned header above
                    }

                    ImageStudioTab.RESIZE_CROP -> {
                        ResizeCropControlsBlock(
                            previewBmp = null,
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
                            onFreeformChange = { freeformCrop = it }
                        )

                        // Optional Compress & Convert Format toggle (OFF by default!) (#10)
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
                                    Switch(checked = enableCompressInResize, onCheckedChange = { enableCompressInResize = it })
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
                                        onStripExifChange = { stripExif = it }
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
                            placeholder = { Text(strings.watermarkTextHint) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TactileChip(strings.watermarkPickImage, wmLogoUri != null, { logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, Modifier.weight(1f))
                            if (wmText.isNotBlank() || wmLogoUri != null) {
                                TactileChip(strings.watermarkClear, false, { wmText = ""; wmLogoUri = null })
                            }
                        }
                        if (wmText.isNotBlank()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                WatermarkFont.entries.forEach { wf ->
                                    TactileChip(wf.label, wmFont == wf, { wmFont = wf }, Modifier.weight(1f), height = 30.dp)
                                }
                            }
                        }
                        Text("Opacity: ${(wmOpacity * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                        TickedValueSlider(
                            value = wmOpacity,
                            valueRange = 0.2f..1f,
                            ticks = listOf(0.25f, 0.5f, 0.75f, 1f),
                            onValueChange = { wmOpacity = it }
                        )
                    }

                    ImageStudioTab.SLIDESHOW -> {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(strings.v3.secondsPerPhotoLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                            Text(ltrIsolate(String.format(Locale.US, "%.1fs", secPerPhoto)), style = MinabMono.label, color = colors.accent)
                        }
                        TickedValueSlider(
                            value = secPerPhoto,
                            valueRange = 1.0f..8.0f,
                            ticks = listOf(1.5f, 2.5f, 3.5f, 5.0f, 7.0f),
                            onValueChange = { secPerPhoto = (it * 2f).roundToInt() / 2f }
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(AspectCropPreset.R16_9, AspectCropPreset.R9_16, AspectCropPreset.R1_1).forEach { asp ->
                                TactileChip(ltrIsolate(asp.label), slideAspect == asp, { slideAspect = asp }, Modifier.weight(1f))
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(strings.v3.crossfadeLabel, style = MaterialTheme.typography.bodyMedium, color = colors.ink)
                            Switch(checked = slideCrossfade, onCheckedChange = { slideCrossfade = it })
                        }
                        TactileChip(
                            text = if (slideMusicUri != null) "Music Selected ✓" else strings.v3.optionalMusicBtn,
                            selected = slideMusicUri != null,
                            onClick = { musicPicker.launch(arrayOf("audio/*")) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        images.forEachIndexed { idx, img ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.surfaceSubtle)
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(ltrIsolate("${idx + 1}. ${img.displayName}"), style = MaterialTheme.typography.labelSmall, color = colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                IconButton(
                                    onClick = {
                                        if (idx > 0) {
                                            val m = images.toMutableList()
                                            m.add(idx - 1, m.removeAt(idx))
                                            images = m
                                        }
                                    },
                                    enabled = idx > 0,
                                    modifier = Modifier.size(28.dp)
                                ) { Icon(Icons.Rounded.ArrowUpward, contentDescription = null, modifier = Modifier.size(15.dp)) }
                                IconButton(
                                    onClick = {
                                        if (idx < images.lastIndex) {
                                            val m = images.toMutableList()
                                            m.add(idx + 1, m.removeAt(idx))
                                            images = m
                                        }
                                    },
                                    enabled = idx < images.lastIndex,
                                    modifier = Modifier.size(28.dp)
                                ) { Icon(Icons.Rounded.ArrowDownward, contentDescription = null, modifier = Modifier.size(15.dp)) }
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
                                onClick = { context.startActivity(outputManager.createShareMultipleIntent(res.savedUris, res.outputMimeType)) },
                                modifier = Modifier.weight(1f),
                                height = 42.dp
                            )
                        }
                    }
                }
            }

            slideshowUri?.let { uri ->
                Surface(
                    shape = RoundedCornerShape(MinabRadius.Card),
                    color = colors.success.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, colors.success.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Slideshow MP4 saved to Movies/MinabVideoCompressor", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = colors.success)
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
                                text = strings.shareBtn,
                                icon = Icons.Rounded.Share,
                                onClick = { context.startActivity(outputManager.createShareIntent(uri, "video/mp4")) },
                                modifier = Modifier.weight(1f),
                                height = 42.dp
                            )
                        }
                    }
                }
            }
        }

        Surface(color = colors.surface, border = BorderStroke(1.dp, colors.border)) {
            Box(modifier = Modifier.fillMaxWidth().padding(horizontal = MinabSpace.Lg, vertical = MinabSpace.Md)) {
                EditorialPrimaryButton(
                    text = strings.v3.startProcessBtn,
                    icon = Icons.Rounded.PlayArrow,
                    enabled = images.isNotEmpty() && !isBusy,
                    onClick = {
                        isBusy = true
                        progress = 0f
                        errorMsg = null
                        slideshowUri = null
                        scope.launch {
                            runCatching {
                                if (initialTab == ImageStudioTab.SLIDESHOW) {
                                    slideshowUri = engine.createSlideshowVideo(
                                        images = images,
                                        musicUri = slideMusicUri,
                                        secondsPerPhoto = secPerPhoto,
                                        aspectPreset = slideAspect,
                                        crossfadeEnabled = slideCrossfade,
                                        onProgress = { p, lbl -> progress = p; statusLabel = lbl }
                                    )
                                } else {
                                    val applyCompress = initialTab == ImageStudioTab.COMPRESS || enableCompressInResize
                                    val applyResize = initialTab == ImageStudioTab.RESIZE_CROP || enableResizeInCompress
                                    batchResult = engine.processBatchImages(
                                        images = images,
                                        format = if (applyCompress) outFormat else ImageOutputFormat.JPG,
                                        quality = if (applyCompress) quality else 95,
                                        targetKb = if (applyCompress && targetKbEnabled) targetKbText.toIntOrNull()?.coerceIn(15, 20000) else null,
                                        resizePreset = if (applyResize) resizePreset else ImageResizePreset.ORIGINAL,
                                        customW = if (applyResize) customWText.toIntOrNull() else null,
                                        customH = if (applyResize) customHText.toIntOrNull() else null,
                                        aspectCrop = if (applyResize && !useFreeform) aspectCrop else AspectCropPreset.NONE,
                                        freeformCrop = if (applyResize && useFreeform) freeformCrop else FreeformCropRect(),
                                        watermarkText = if (initialTab == ImageStudioTab.WATERMARK) wmText else "",
                                        watermarkFont = wmFont,
                                        watermarkImageUri = if (initialTab == ImageStudioTab.WATERMARK) wmLogoUri else null,
                                        wmX = wmX,
                                        wmY = wmY,
                                        wmOpacity = wmOpacity,
                                        onProgress = { p, lbl -> progress = p; statusLabel = lbl }
                                    )
                                }
                            }.onSuccess {
                                Toast.makeText(context, "Saved successfully", Toast.LENGTH_SHORT).show()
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

    if (showDeleteOutputDialog && (batchResult != null || slideshowUri != null)) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showDeleteOutputDialog = false },
            containerColor = colors.surface,
            title = { Text(strings.v3.deleteOutputDialogTitle, color = colors.ink) },
            text = { Text(strings.v3.deleteOutputDialogBody, style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary) },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    val uris = buildList {
                        batchResult?.savedUris?.let { addAll(it) }
                        slideshowUri?.let { add(it) }
                    }
                    showDeleteOutputDialog = false
                    uris.forEach { outputManager.deleteOutputFile(it) }
                    batchResult = null
                    afterPreviewBmp = null
                    slideshowUri = null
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
                wmX = 0.85f
                wmY = 0.88f
                wmOpacity = 0.75f
                secPerPhoto = 2.5f
                slideAspect = AspectCropPreset.R16_9
                slideCrossfade = true
                slideMusicUri = null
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
    onStripExifChange: (Boolean) -> Unit
) {
    val colors = LocalMinabColors.current
    val strings = LocalAppStrings.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(strings.formatLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ImageOutputFormat.entries.forEach { fmt ->
                TactileChip(fmt.label, outFormat == fmt, { onFormatChange(fmt) }, Modifier.weight(1f))
            }
        }
        if (outFormat != ImageOutputFormat.PNG) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.v3.targetKbToggle, style = MaterialTheme.typography.bodyMedium, color = colors.ink)
                Switch(checked = targetKbEnabled, onCheckedChange = onTargetKbEnabledChange)
            }
            if (targetKbEnabled) {
                OutlinedTextField(
                    value = targetKbText,
                    onValueChange = { onTargetKbTextChange(it.filter(Char::isDigit).take(5)) },
                    label = { Text(strings.v3.targetKbLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                TickedValueSlider(
                    value = (targetKbText.toFloatOrNull() ?: 200f).coerceIn(50f, 2000f),
                    valueRange = 50f..2000f,
                    ticks = listOf(100f, 200f, 500f, 1000f, 1500f, 2000f),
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
                    onValueChange = { onQualityChange(it.roundToInt().coerceIn(10, 100)) }
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(strings.v3.stripExifLabel, style = MaterialTheme.typography.bodyMedium, color = colors.ink, modifier = Modifier.weight(1f))
            Switch(checked = stripExif, onCheckedChange = onStripExifChange)
        }
    }
}

@Composable
private fun ResizeCropControlsBlock(
    previewBmp: Bitmap?,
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
    onFreeformChange: (FreeformCropRect) -> Unit
) {
    val colors = LocalMinabColors.current
    val strings = LocalAppStrings.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (previewBmp != null && (useFreeform || aspectCrop != AspectCropPreset.NONE)) {
            val aspect = (previewBmp.width.toFloat() / previewBmp.height.coerceAtLeast(1)).coerceIn(0.5f, 2f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(175.dp)
                    .clip(RoundedCornerShape(MinabRadius.Control))
                    .background(Color(0xFF101216)),
                contentAlignment = Alignment.Center
            ) {
                BoxWithConstraints(
                    modifier = (if (aspect < 1f) Modifier.fillMaxHeight().aspectRatio(aspect) else Modifier.fillMaxWidth().aspectRatio(aspect))
                        .clipToBounds()
                ) {
                    val bw = constraints.maxWidth
                    val bh = constraints.maxHeight
                    val density = LocalDensity.current
                    Image(previewBmp.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
                    if (useFreeform) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .offset { IntOffset((bw * freeformCrop.left).roundToInt(), (bh * freeformCrop.top).roundToInt()) }
                                .size(
                                    width = with(density) { (bw * freeformCrop.widthFraction).toDp() },
                                    height = with(density) { (bh * freeformCrop.heightFraction).toDp() }
                                )
                                .border(2.dp, colors.success, RoundedCornerShape(2.dp))
                        )
                    }
                }
            }
        }
        Text(strings.v3.resizePresetLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            listOf(ImageResizePreset.ORIGINAL, ImageResizePreset.P1920, ImageResizePreset.P1280).forEach { rp ->
                TactileChip(ltrIsolate(rp.label), resizePreset == rp, { onResizePresetChange(rp) }, Modifier.weight(1f), height = 30.dp)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            listOf(ImageResizePreset.P800, ImageResizePreset.HALF, ImageResizePreset.CUSTOM).forEach { rp ->
                TactileChip(ltrIsolate(rp.label), resizePreset == rp, { onResizePresetChange(rp) }, Modifier.weight(1f), height = 30.dp)
            }
        }
        if (resizePreset == ImageResizePreset.CUSTOM) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = customWText,
                    onValueChange = { onCustomWChange(it.filter(Char::isDigit).take(5)) },
                    label = { Text(strings.v3.customWidthLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = customHText,
                    onValueChange = { onCustomHChange(it.filter(Char::isDigit).take(5)) },
                    label = { Text(strings.v3.customHeightLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Text(strings.aspectCropLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            AspectCropPreset.entries.forEach { asp ->
                TactileChip(ltrIsolate(asp.label), !useFreeform && aspectCrop == asp, { onUseFreeformChange(false); onAspectChange(asp) }, Modifier.weight(1f), height = 28.dp)
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(strings.v3.freeformCropLabel, style = MaterialTheme.typography.bodyMedium, color = colors.ink)
            Switch(checked = useFreeform, onCheckedChange = { onUseFreeformChange(it); if (!it) onFreeformChange(FreeformCropRect()) })
        }
        if (useFreeform) {
            TextButton(onClick = { onFreeformChange(FreeformCropRect()) }) { Text("Reset Crop", color = colors.danger) }
            Slider(value = freeformCrop.left, valueRange = 0f..(freeformCrop.right - 0.15f).coerceAtLeast(0.05f), onValueChange = { onFreeformChange(freeformCrop.copy(left = it)) })
            Slider(value = freeformCrop.right, valueRange = (freeformCrop.left + 0.15f).coerceAtMost(0.95f)..1f, onValueChange = { onFreeformChange(freeformCrop.copy(right = it)) })
            Slider(value = freeformCrop.top, valueRange = 0f..(freeformCrop.bottom - 0.15f).coerceAtLeast(0.05f), onValueChange = { onFreeformChange(freeformCrop.copy(top = it)) })
            Slider(value = freeformCrop.bottom, valueRange = (freeformCrop.top + 0.15f).coerceAtMost(0.95f)..1f, onValueChange = { onFreeformChange(freeformCrop.copy(bottom = it)) })
        }
    }
}

/**
 * Pixel-exact Before/After split-screen comparison using drawWithContent + clipRect on
 * identical fillMaxSize() ContentScale.Fit layers with pinch-to-zoom and drag handle (#14).
 */
@Composable
private fun ImageSplitCompareBox(
    beforeBmp: Bitmap,
    afterBmp: Bitmap,
    beforeBytes: Long,
    afterBytes: Long,
    height: androidx.compose.ui.unit.Dp = 250.dp
) {
    val colors = LocalMinabColors.current
    val strings = LocalAppStrings.current
    var splitFraction by remember { mutableFloatStateOf(0.5f) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
            // Bottom layer: AFTER (compressed)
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
            // Top layer: BEFORE (original) clipped precisely at splitFraction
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
            // Vertical split divider & centered handle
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
                    .offset { IntOffset((wPx * splitFraction).roundToInt() - 28, 0) }
                    .size(28.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.CompareArrows, contentDescription = null, tint = Color(0xFF101216), modifier = Modifier.size(16.dp))
                }
            }
            // BEFORE / AFTER badges
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = Color.Black.copy(alpha = 0.68f),
                modifier = Modifier.align(Alignment.TopStart).padding(8.dp)
            ) {
                Text(
                    text = ltrIsolate("BEFORE · ${formatBytesReadable(beforeBytes)}"),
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
                    text = ltrIsolate("AFTER · ${formatBytesReadable(afterBytes)}"),
                    style = MinabMono.bodySmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}
