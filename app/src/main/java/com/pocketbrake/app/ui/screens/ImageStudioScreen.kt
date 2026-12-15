package com.pocketbrake.app.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhotoLibrary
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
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
import com.pocketbrake.app.ui.components.EditorialPrimaryButton
import com.pocketbrake.app.ui.components.EditorialSecondaryButton
import com.pocketbrake.app.ui.components.EditorialSegmentedControl
import com.pocketbrake.app.ui.components.SegmentOption
import com.pocketbrake.app.ui.components.TactileChip
import com.pocketbrake.app.ui.components.formatBytesReadable
import com.pocketbrake.app.ui.components.ltrIsolate
import com.pocketbrake.app.ui.i18n.LocalAppStrings
import com.pocketbrake.app.ui.theme.LocalMinabColors
import com.pocketbrake.app.ui.theme.MinabMono
import com.pocketbrake.app.ui.theme.MinabRadius
import com.pocketbrake.app.ui.theme.MinabSpace
import kotlinx.coroutines.launch
import kotlin.math.abs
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

    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }
    var images by remember { mutableStateOf<List<PickedImageInfo>>(emptyList()) }
    var previewBmp by remember { mutableStateOf<Bitmap?>(null) }
    var afterPreviewBmp by remember { mutableStateOf<Bitmap?>(null) }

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
    var splitFraction by remember { mutableFloatStateOf(0.5f) }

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
                previewBmp = infos.firstOrNull()?.let { runCatching { engine.decodeOrientedBitmap(it.uri, 960) }.getOrNull() }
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
            runCatching { engine.decodeOrientedBitmap(outUri, 960) }.getOrNull()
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
                text = strings.v3.imageStudioTitle,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.ink
            )
        }

        Box(modifier = Modifier.fillMaxWidth().padding(horizontal = MinabSpace.Lg, vertical = 4.dp)) {
            EditorialSegmentedControl(
                options = listOf(
                    SegmentOption(ImageStudioTab.COMPRESS, strings.v3.imageTabCompress),
                    SegmentOption(ImageStudioTab.RESIZE_CROP, strings.v3.imageTabResize),
                    SegmentOption(ImageStudioTab.WATERMARK, strings.v3.imageTabWatermark),
                    SegmentOption(ImageStudioTab.SLIDESHOW, strings.v3.imageTabSlideshow)
                ),
                selected = activeTab,
                onSelect = {
                    activeTab = it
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
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = colors.accent)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (images.isEmpty()) strings.v3.pickPhotosBtn else "${images.size} photo(s) selected",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.ink
                        )
                        if (images.isNotEmpty()) {
                            val totalBytes = images.sumOf { it.sizeBytes }
                            val first = images.first()
                            Text(
                                text = ltrIsolate("${first.width}×${first.height} · Total ${formatBytesReadable(totalBytes)}"),
                                style = MinabMono.bodySmall,
                                color = colors.inkSecondary
                            )
                        }
                    }
                    if (images.isNotEmpty()) {
                        IconButton(onClick = { images = emptyList(); previewBmp = null; afterPreviewBmp = null; batchResult = null; slideshowUri = null }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = null, tint = colors.inkMuted, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            if (images.isNotEmpty()) {
                when (activeTab) {
                    ImageStudioTab.COMPRESS -> {
                        Text(strings.formatLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ImageOutputFormat.entries.forEach { fmt ->
                                TactileChip(fmt.label, outFormat == fmt, { outFormat = fmt }, Modifier.weight(1f))
                            }
                        }

                        if (outFormat != ImageOutputFormat.PNG) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(strings.v3.targetKbToggle, style = MaterialTheme.typography.bodyMedium, color = colors.ink)
                                Switch(checked = targetKbEnabled, onCheckedChange = { targetKbEnabled = it })
                            }
                            if (targetKbEnabled) {
                                OutlinedTextField(
                                    value = targetKbText,
                                    onValueChange = { targetKbText = it.filter(Char::isDigit).take(5) },
                                    label = { Text(strings.v3.targetKbLabel) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("100", "200", "500", "1000").forEach { kb ->
                                        TactileChip(ltrIsolate("${kb}K"), targetKbText == kb, { targetKbText = kb }, Modifier.weight(1f), height = 30.dp)
                                    }
                                }
                            } else {
                                Text("Quality: $quality%", style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                                Slider(
                                    value = quality.toFloat(),
                                    valueRange = 10f..100f,
                                    onValueChange = { quality = it.roundToInt() },
                                    colors = SliderDefaults.colors(thumbColor = colors.accent, activeTrackColor = colors.accent)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(strings.v3.stripExifLabel, style = MaterialTheme.typography.bodyMedium, color = colors.ink, modifier = Modifier.weight(1f))
                            Switch(checked = stripExif, onCheckedChange = { stripExif = it })
                        }

                        // Before / After Draggable Split Comparison
                        if (previewBmp != null && afterPreviewBmp != null) {
                            val before = previewBmp!!
                            val after = afterPreviewBmp!!
                            Text(strings.splitDragHint, style = MaterialTheme.typography.labelSmall, color = colors.accent)
                            BoxWithConstraints(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(210.dp)
                                    .clip(RoundedCornerShape(MinabRadius.Card))
                                    .background(Color.Black)
                                    .pointerInput(Unit) {
                                        detectHorizontalDragGestures { change, _ ->
                                            change.consume()
                                            splitFraction = (change.position.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0.05f, 0.95f)
                                        }
                                    }
                            ) {
                                val fullW = constraints.maxWidth
                                val boxMaxH = maxHeight
                                val density = LocalDensity.current
                                Image(after.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .size(width = with(density) { (fullW * splitFraction).toDp() }, height = boxMaxH)
                                        .clipToBounds()
                                ) {
                                    Image(
                                        before.asImageBitmap(),
                                        contentDescription = null,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.size(width = with(density) { fullW.toDp() }, height = boxMaxH)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .offset { IntOffset((fullW * splitFraction).roundToInt() - 1, 0) }
                                        .fillMaxHeight()
                                        .size(width = 2.dp, height = boxMaxH)
                                        .background(Color.White)
                                )
                            }
                        }
                    }

                    ImageStudioTab.RESIZE_CROP -> {
                        Text(strings.v3.resizePresetLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            listOf(ImageResizePreset.ORIGINAL, ImageResizePreset.P1920, ImageResizePreset.P1280).forEach { rp ->
                                TactileChip(ltrIsolate(rp.label), resizePreset == rp, { resizePreset = rp }, Modifier.weight(1f), height = 32.dp)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            listOf(ImageResizePreset.P800, ImageResizePreset.HALF, ImageResizePreset.CUSTOM).forEach { rp ->
                                TactileChip(ltrIsolate(rp.label), resizePreset == rp, { resizePreset = rp }, Modifier.weight(1f), height = 32.dp)
                            }
                        }
                        if (resizePreset == ImageResizePreset.CUSTOM) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = customWText,
                                    onValueChange = { customWText = it.filter(Char::isDigit).take(5) },
                                    label = { Text(strings.v3.customWidthLabel) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = customHText,
                                    onValueChange = { customHText = it.filter(Char::isDigit).take(5) },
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
                                TactileChip(ltrIsolate(asp.label), !useFreeform && aspectCrop == asp, { useFreeform = false; aspectCrop = asp }, Modifier.weight(1f), height = 30.dp)
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(strings.v3.freeformCropLabel, style = MaterialTheme.typography.bodyMedium, color = colors.ink)
                            Switch(checked = useFreeform, onCheckedChange = { useFreeform = it; if (!it) freeformCrop = FreeformCropRect() })
                        }
                        if (useFreeform) {
                            TextButton(onClick = { freeformCrop = FreeformCropRect() }) { Text("Reset Crop", color = colors.danger) }
                            Slider(value = freeformCrop.left, valueRange = 0f..(freeformCrop.right - 0.15f).coerceAtLeast(0.05f), onValueChange = { freeformCrop = freeformCrop.copy(left = it) })
                            Slider(value = freeformCrop.right, valueRange = (freeformCrop.left + 0.15f).coerceAtMost(0.95f)..1f, onValueChange = { freeformCrop = freeformCrop.copy(right = it) })
                            Slider(value = freeformCrop.top, valueRange = 0f..(freeformCrop.bottom - 0.15f).coerceAtLeast(0.05f), onValueChange = { freeformCrop = freeformCrop.copy(top = it) })
                            Slider(value = freeformCrop.bottom, valueRange = (freeformCrop.top + 0.15f).coerceAtMost(0.95f)..1f, onValueChange = { freeformCrop = freeformCrop.copy(bottom = it) })
                        }
                    }

                    ImageStudioTab.WATERMARK -> {
                        if (previewBmp != null) {
                            val bmp = previewBmp!!
                            val aspect = (bmp.width.toFloat() / bmp.height.coerceAtLeast(1)).coerceIn(0.5f, 2f)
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
                        Slider(value = wmOpacity, valueRange = 0.2f..1f, onValueChange = { wmOpacity = it }, colors = SliderDefaults.colors(thumbColor = colors.accent, activeTrackColor = colors.accent))
                    }

                    ImageStudioTab.SLIDESHOW -> {
                        Text(strings.v3.secondsPerPhotoLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(1.5f to "1.5s", 2.5f to "2.5s", 3.5f to "3.5s", 5.0f to "5s").forEach { (sec, lbl) ->
                                TactileChip(ltrIsolate(lbl), abs(secPerPhoto - sec) < 0.1f, { secPerPhoto = sec }, Modifier.weight(1f))
                            }
                        }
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
                                            val item = m.removeAt(idx)
                                            m.add(idx - 1, item)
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
                                            val item = m.removeAt(idx)
                                            m.add(idx + 1, item)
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
                        EditorialSecondaryButton(
                            text = if (res.savedUris.size > 1) strings.v3.shareAllBtn else strings.shareBtn,
                            icon = Icons.Rounded.Share,
                            onClick = { context.startActivity(outputManager.createShareMultipleIntent(res.savedUris, res.outputMimeType)) },
                            modifier = Modifier.fillMaxWidth(),
                            height = 42.dp
                        )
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
                        EditorialSecondaryButton(
                            text = strings.shareBtn,
                            icon = Icons.Rounded.Share,
                            onClick = { context.startActivity(outputManager.createShareIntent(uri, "video/mp4")) },
                            modifier = Modifier.fillMaxWidth(),
                            height = 42.dp
                        )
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
                                if (activeTab == ImageStudioTab.SLIDESHOW) {
                                    slideshowUri = engine.createSlideshowVideo(
                                        images = images,
                                        musicUri = slideMusicUri,
                                        secondsPerPhoto = secPerPhoto,
                                        aspectPreset = slideAspect,
                                        crossfadeEnabled = slideCrossfade,
                                        onProgress = { p, lbl -> progress = p; statusLabel = lbl }
                                    )
                                } else {
                                    batchResult = engine.processBatchImages(
                                        images = images,
                                        format = outFormat,
                                        quality = quality,
                                        targetKb = if (targetKbEnabled) targetKbText.toIntOrNull()?.coerceIn(15, 20000) else null,
                                        resizePreset = resizePreset,
                                        customW = customWText.toIntOrNull(),
                                        customH = customHText.toIntOrNull(),
                                        aspectCrop = if (useFreeform) AspectCropPreset.NONE else aspectCrop,
                                        freeformCrop = if (useFreeform) freeformCrop else FreeformCropRect(),
                                        watermarkText = wmText,
                                        watermarkFont = wmFont,
                                        watermarkImageUri = wmLogoUri,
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
}
