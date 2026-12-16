package com.pocketbrake.app.ui.screens

import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Preview
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.pocketbrake.app.engine.HandBrakeCommandBuilder
import com.pocketbrake.app.model.AspectCropPreset
import com.pocketbrake.app.model.AudioCodecChoice
import com.pocketbrake.app.model.AudioMode
import com.pocketbrake.app.model.AudioSampleRate
import com.pocketbrake.app.model.BlurBoxConfig
import com.pocketbrake.app.model.ColorFilterPreset
import com.pocketbrake.app.model.CompressionConfig
import com.pocketbrake.app.model.CompressionEngine
import com.pocketbrake.app.model.CompressionEstimate
import com.pocketbrake.app.model.CompressionPreset
import com.pocketbrake.app.model.DenoiseLevel
import com.pocketbrake.app.model.EncoderProfile
import com.pocketbrake.app.model.EncoderSpeed
import com.pocketbrake.app.model.EncoderTune
import com.pocketbrake.app.model.FramerateMode
import com.pocketbrake.app.model.FreeformCropRect
import com.pocketbrake.app.model.OutputContainer
import com.pocketbrake.app.model.OutputMode
import com.pocketbrake.app.model.SavedUserPreset
import com.pocketbrake.app.model.SubtitleMode
import com.pocketbrake.app.model.TargetFramerate
import com.pocketbrake.app.model.VideoCodec
import com.pocketbrake.app.model.VideoInfo
import com.pocketbrake.app.model.VideoRotation
import com.pocketbrake.app.model.WatermarkFont
import com.pocketbrake.app.model.WatermarkPosition
import com.pocketbrake.app.ui.components.ConfirmResetDialog
import com.pocketbrake.app.ui.components.EditorialPrimaryButton
import com.pocketbrake.app.ui.components.EditorialSecondaryButton
import com.pocketbrake.app.ui.components.EditorialSegmentedControl
import com.pocketbrake.app.ui.components.SegmentOption
import com.pocketbrake.app.ui.components.TactileChip
import com.pocketbrake.app.ui.components.formatClockMs
import com.pocketbrake.app.ui.components.formatEtaDuration
import com.pocketbrake.app.ui.components.formatMb
import com.pocketbrake.app.ui.components.formatPercentDelta
import com.pocketbrake.app.ui.components.ltrIsolate
import com.pocketbrake.app.ui.i18n.LocalAppStrings
import com.pocketbrake.app.ui.theme.LocalMinabColors
import com.pocketbrake.app.ui.theme.MinabMono
import com.pocketbrake.app.ui.theme.MinabRadius
import com.pocketbrake.app.ui.theme.MinabSpace
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudioProSheetContent(
    primaryVideo: VideoInfo,
    videoCount: Int,
    config: CompressionConfig,
    initialSnapshot: CompressionConfig,
    savedPresets: List<SavedUserPreset>,
    estimate: CompressionEstimate,
    onUpdateConfig: (CompressionConfig) -> Unit,
    onSelectPreset: (CompressionPreset) -> Unit,
    onReset: () -> Unit,
    onDiscardAndClose: () -> Unit,
    onApplyAndClose: () -> Unit,
    onSaveCustomPreset: (String) -> Unit,
    onDeleteCustomPreset: (String) -> Unit,
    onPickSrtFile: () -> Unit,
    onPickWatermarkImage: () -> Unit,
    onRun5sTest: () -> Unit,
    onCompressNow: () -> Unit,
    initialTab: Int = 0,
    onPickCustomAudio: () -> Unit = {}
) {
    val colors = LocalMinabColors.current
    val strings = LocalAppStrings.current
    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    var showSavePresetDialog by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }
    var showEngineCommand by remember { mutableStateOf(false) }
    var previewSpeedPlayer by remember { mutableStateOf(false) }
    var audioSheetWarn by remember(primaryVideo.uri) { mutableStateOf<String?>(null) }
    var sampleRateWarn by remember(primaryVideo.uri) { mutableStateOf<String?>(null) }
    var editFreeformCrop by remember { mutableStateOf(config.freeformCrop.isActive) }
    var blurDragEndMode by remember { mutableStateOf(false) }

    val hasChanges = config != initialSnapshot
    val isHw = config.engine == CompressionEngine.HARDWARE_MEDIACODEC &&
        !HandBrakeCommandBuilder.requiresSoftwareEngine(config, primaryVideo)

    // Item #13: System back & top-left back share the same guarded dismissal (prevents accidental close)
    BackHandler(enabled = true) {
        previewSpeedPlayer = false
        if (hasChanges) showDiscardDialog = true else onApplyAndClose()
    }

    val consumeSheetScroll = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                // Consume remaining vertical delta so hitting top/bottom never shakes or drags the sheet.
                return Offset(0f, available.y)
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                return Velocity(0f, available.y)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.92f)
            .nestedScroll(consumeSheetScroll)
            .navigationBarsPadding()
    ) {
        // Req #11: Clean Top Bar with Back / Save / single-line Reset
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                IconButton(onClick = {
                    previewSpeedPlayer = false
                    if (hasChanges) showDiscardDialog = true else onApplyAndClose()
                }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = colors.ink)
                }
                Text(
                    text = strings.advancedSheetTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { showSavePresetDialog = true }) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = strings.savePresetBtn, tint = colors.accent, modifier = Modifier.size(20.dp))
                }
                TextButton(onClick = { showResetDialog = true }) {
                    Text(
                        text = strings.resetDefaultsBtn,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.inkSecondary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        // Item #12: Distinct, high-contrast 3-tab switch with icons
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surfaceSubtle.copy(alpha = 0.55f))
                .padding(horizontal = MinabSpace.Lg, vertical = 8.dp)
        ) {
            EditorialSegmentedControl(
                options = listOf(
                    SegmentOption(0, strings.tabHandBrake, Icons.Rounded.Tune, colors.accent),
                    SegmentOption(1, strings.tabEditFilters, Icons.Rounded.AutoFixHigh, colors.accent),
                    SegmentOption(2, strings.tabAudioOutput, Icons.Rounded.GraphicEq, colors.accent)
                ),
                selected = activeTab,
                onSelect = { activeTab = it },
                useAccentFill = true,
                height = 42.dp,
                compact = true
            )
        }
        HorizontalDivider(color = colors.borderStrong, thickness = 1.dp)

        // Unified pinned live preview for Edit & Filters tab (keeps all edits visible without scrolling back up)
        if (activeTab == 1 && primaryVideo.thumbnail != null) {
            val combinedColorMatrix = remember(
                config.grayscale,
                config.hdrToSdr,
                config.sharpen,
                config.brightness,
                config.contrast,
                config.saturation,
                config.colorPreset
            ) {
                val presetSat = when (config.colorPreset) {
                    ColorFilterPreset.VINTAGE -> 0.85f
                    ColorFilterPreset.CINEMA -> 0.88f
                    else -> 1f
                }
                val presetContrast = when (config.colorPreset) {
                    ColorFilterPreset.VINTAGE -> 0.95f
                    ColorFilterPreset.CINEMA -> 1.10f
                    else -> 1f
                }
                val sat = if (config.grayscale) 0f else config.saturation * presetSat * (if (config.hdrToSdr) 1.12f else 1f)
                val m = ColorMatrix().apply { setToSaturation(sat) }
                val c = config.contrast * presetContrast * (if (config.hdrToSdr) 1.08f else if (config.sharpen) 1.07f else 1f)
                val b = config.brightness * 255f + (if (config.colorPreset == ColorFilterPreset.CINEMA) -5f else 0f)
                val t = (1f - c) * 127.5f + b
                if (abs(c - 1f) > 0.005f || abs(b) > 0.5f) {
                    m.timesAssign(
                        ColorMatrix(
                            floatArrayOf(
                                c, 0f, 0f, 0f, t,
                                0f, c, 0f, 0f, t,
                                0f, 0f, c, 0f, t,
                                0f, 0f, 0f, 1f, 0f
                            )
                        )
                    )
                }
                when (config.colorPreset) {
                    ColorFilterPreset.WARM -> m.timesAssign(
                        ColorMatrix(floatArrayOf(1.08f, 0f, 0f, 0f, 6f, 0f, 1.01f, 0f, 0f, 2f, 0f, 0f, 0.90f, 0f, -6f, 0f, 0f, 0f, 1f, 0f))
                    )
                    ColorFilterPreset.COOL -> m.timesAssign(
                        ColorMatrix(floatArrayOf(0.92f, 0f, 0f, 0f, -5f, 0f, 1.01f, 0f, 0f, 2f, 0f, 0f, 1.10f, 0f, 7f, 0f, 0f, 0f, 1f, 0f))
                    )
                    ColorFilterPreset.VINTAGE -> m.timesAssign(
                        ColorMatrix(floatArrayOf(1.05f, 0.14f, 0.04f, 0f, 8f, 0.06f, 0.96f, 0.05f, 0f, 4f, 0.04f, 0.08f, 0.78f, 0f, -4f, 0f, 0f, 0f, 1f, 0f))
                    )
                    ColorFilterPreset.CINEMA -> m.timesAssign(
                        ColorMatrix(floatArrayOf(1.04f, 0f, 0f, 0f, 3f, 0f, 1.0f, 0f, 0f, 0f, 0f, 0f, 1.06f, 0f, 4f, 0f, 0f, 0f, 1f, 0f))
                    )
                    ColorFilterPreset.NONE -> Unit
                }
                m
            }
            val hasWatermark = config.watermarkText.isNotBlank() || !config.watermarkImageUriString.isNullOrBlank()
            val srcAspect = (primaryVideo.width.toFloat() / primaryVideo.height.coerceAtLeast(1)).coerceIn(0.42f, 2.2f)
            val activeTags = buildList {
                if (config.freeformCrop.isActive) add("Crop")
                else if (config.aspectCrop != AspectCropPreset.NONE) add(if (config.blurBackgroundFit) "${config.aspectCrop.label} Blur" else config.aspectCrop.label)
                if (config.rotation != VideoRotation.R0) add("${config.rotation.degrees}°")
                if (config.flipHorizontal) add("FlipH")
                if (config.flipVertical) add("FlipV")
                if (config.stabilizeVideo) add("Stab")
                if (config.blurBox.enabled) add("Blur")
                if (config.vignette) add("Vig")
                if (config.colorPreset != ColorFilterPreset.NONE) add(config.colorPreset.label)
                if (config.denoise != DenoiseLevel.OFF) add(config.denoise.name)
                if (config.sharpen) add("Sharpen")
                if (config.grayscale) add("B&W")
                if (config.hdrToSdr) add("SDR")
                if (hasWatermark) add("WM")
            }.joinToString(" · ")

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surface)
                    .padding(horizontal = MinabSpace.Lg, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.filterPreviewLabel, style = MaterialTheme.typography.labelSmall, color = colors.accent)
                    if (activeTags.isNotEmpty()) {
                        Text(
                            text = ltrIsolate(activeTags),
                            style = MinabMono.bodySmall.copy(fontSize = 10.sp),
                            color = colors.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else if (hasWatermark) {
                        Text(strings.watermarkDragHint, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = colors.inkSecondary)
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(RoundedCornerShape(MinabRadius.Control))
                        .background(Color(0xFF0A0B0D)),
                    contentAlignment = Alignment.Center
                ) {
                    val stageModifier = if (srcAspect < 1f) {
                        Modifier.fillMaxHeight().aspectRatio(srcAspect)
                    } else {
                        Modifier.fillMaxWidth().aspectRatio(srcAspect)
                    }
                    BoxWithConstraints(
                        modifier = stageModifier
                            .clipToBounds()
                            .let { mod ->
                                if (config.blurBox.enabled) {
                                    mod.pointerInput(config.blurBox, blurDragEndMode) {
                                        detectDragGestures { change, dragAmount ->
                                            change.consume()
                                            val w = size.width.toFloat().coerceAtLeast(1f)
                                            val h = size.height.toFloat().coerceAtLeast(1f)
                                            val bb = config.blurBox
                                            val maxX = (1f - bb.w).coerceAtLeast(0.05f)
                                            val maxY = (1f - bb.h).coerceAtLeast(0.05f)
                                            val nextBb = if (blurDragEndMode && bb.keyframeEnabled) {
                                                bb.copy(
                                                    endX = (bb.endX + dragAmount.x / w).coerceIn(0f, maxX),
                                                    endY = (bb.endY + dragAmount.y / h).coerceIn(0f, maxY)
                                                )
                                            } else {
                                                bb.copy(
                                                    x = (bb.x + dragAmount.x / w).coerceIn(0f, maxX),
                                                    y = (bb.y + dragAmount.y / h).coerceIn(0f, maxY)
                                                )
                                            }
                                            onUpdateConfig(config.copy(blurBox = nextBb))
                                        }
                                    }
                                } else if (hasWatermark) {
                                    mod.pointerInput(config.watermarkPosX, config.watermarkPosY) {
                                        detectDragGestures { change, dragAmount ->
                                            change.consume()
                                            val w = size.width.toFloat().coerceAtLeast(1f)
                                            val h = size.height.toFloat().coerceAtLeast(1f)
                                            val nx = (config.watermarkPosX + dragAmount.x / w).coerceIn(0.05f, 0.95f)
                                            val ny = (config.watermarkPosY + dragAmount.y / h).coerceIn(0.08f, 0.92f)
                                            onUpdateConfig(config.copy(watermarkPosX = nx, watermarkPosY = ny))
                                        }
                                    }
                                } else {
                                    mod
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        val boxW = constraints.maxWidth
                        val boxH = constraints.maxHeight
                        Image(
                            bitmap = primaryVideo.thumbnail.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            colorFilter = ColorFilter.colorMatrix(combinedColorMatrix),
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    rotationZ = config.rotation.degrees.toFloat()
                                    scaleX = if (config.flipHorizontal) -1f else 1f
                                    scaleY = if (config.flipVertical) -1f else 1f
                                }
                        )

                        if (config.vignette) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.radialGradient(
                                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.58f))
                                        )
                                    )
                            )
                        }

                        if (config.aspectCrop != AspectCropPreset.NONE && !config.freeformCrop.isActive) {
                            val targetRatio = config.aspectCrop.ratio ?: srcAspect
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = if (config.blurBackgroundFit) 0.44f else 0.56f))
                            )
                            val cropBoxModifier = if (targetRatio >= srcAspect) {
                                Modifier.fillMaxWidth().aspectRatio(targetRatio)
                            } else {
                                Modifier.fillMaxHeight().aspectRatio(targetRatio)
                            }
                            Box(
                                modifier = cropBoxModifier
                                    .clip(RoundedCornerShape(3.dp))
                                    .border(2.dp, if (config.blurBackgroundFit) colors.success else colors.accent, RoundedCornerShape(3.dp))
                            ) {
                                Image(
                                    bitmap = primaryVideo.thumbnail.asImageBitmap(),
                                    contentDescription = null,
                                    contentScale = if (config.blurBackgroundFit) ContentScale.Fit else ContentScale.Crop,
                                    colorFilter = ColorFilter.colorMatrix(combinedColorMatrix),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(if (config.blurBackgroundFit) Color(0x5522262C) else Color.Transparent)
                                        .graphicsLayer {
                                            rotationZ = config.rotation.degrees.toFloat()
                                            scaleX = if (config.flipHorizontal) -1f else 1f
                                            scaleY = if (config.flipVertical) -1f else 1f
                                        }
                                )
                                Text(
                                    text = ltrIsolate(if (config.blurBackgroundFit) "${config.aspectCrop.label} Blur" else config.aspectCrop.label),
                                    style = MinabMono.bodySmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(3.dp)
                                        .background((if (config.blurBackgroundFit) colors.success else colors.accent).copy(alpha = 0.88f), RoundedCornerShape(3.dp))
                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        }

                        // #11 Interactive Freeform Manual Crop frame + corner handles
                        if (editFreeformCrop || config.freeformCrop.isActive) {
                            val fc = config.freeformCrop
                            val fLeft = (boxW * fc.left).roundToInt()
                            val fTop = (boxH * fc.top).roundToInt()
                            val fW = (boxW * fc.widthFraction).roundToInt().coerceAtLeast(24)
                            val fH = (boxH * fc.heightFraction).roundToInt().coerceAtLeast(24)
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .offset { IntOffset(fLeft, fTop) }
                                    .size(
                                        width = with(androidx.compose.ui.platform.LocalDensity.current) { fW.toDp() },
                                        height = with(androidx.compose.ui.platform.LocalDensity.current) { fH.toDp() }
                                    )
                                    .border(2.dp, colors.success, RoundedCornerShape(2.dp))
                            )
                        }

                        // #5 Interactive Blur Area / Privacy Box preview (+ Start -> End Keyframe trajectory)
                        if (config.blurBox.enabled) {
                            val bb = config.blurBox
                            val density = androidx.compose.ui.platform.LocalDensity.current
                            if (bb.keyframeEnabled) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    drawLine(
                                        color = Color(0xFF22C55E),
                                        start = Offset((bb.x + bb.w / 2f) * size.width, (bb.y + bb.h / 2f) * size.height),
                                        end = Offset((bb.endX + bb.w / 2f) * size.width, (bb.endY + bb.h / 2f) * size.height),
                                        strokeWidth = 2.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .offset { IntOffset((boxW * bb.endX).roundToInt(), (boxH * bb.endY).roundToInt()) }
                                        .size(
                                            width = with(density) { (boxW * bb.w).toDp() },
                                            height = with(density) { (boxH * bb.h).toDp() }
                                        )
                                        .background(Color(0x4422C55E), RoundedCornerShape(4.dp))
                                        .border(1.5.dp, Color(0xFF22C55E), RoundedCornerShape(4.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("END", style = MinabMono.bodySmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold), color = Color.White)
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .offset { IntOffset((boxW * bb.x).roundToInt(), (boxH * bb.y).roundToInt()) }
                                    .size(
                                        width = with(density) { (boxW * bb.w).toDp() },
                                        height = with(density) { (boxH * bb.h).toDp() }
                                    )
                                    .background(Color.White.copy(alpha = 0.28f), RoundedCornerShape(4.dp))
                                    .border(1.5.dp, colors.accent, RoundedCornerShape(4.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (bb.keyframeEnabled) "START" else "BLUR",
                                    style = MinabMono.bodySmall.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                        }

                        if (hasWatermark) {
                            val previewFontFamily = when (config.watermarkFont) {
                                WatermarkFont.MODERN -> FontFamily.SansSerif
                                WatermarkFont.CLASSIC -> FontFamily.Serif
                                WatermarkFont.MONO -> FontFamily.Monospace
                                WatermarkFont.EDITORIAL -> FontFamily.Serif
                                WatermarkFont.PERSIAN -> FontFamily.SansSerif
                            }
                            val previewFontStyle = if (config.watermarkFont == WatermarkFont.EDITORIAL) FontStyle.Italic else FontStyle.Normal
                            val wmLabel = config.watermarkText.ifBlank { "IMG" }
                            Surface(
                                shape = RoundedCornerShape(5.dp),
                                color = Color.Black.copy(alpha = (config.watermarkOpacity * 0.45f).coerceIn(0.15f, 0.7f)),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.48f)),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .offset {
                                        IntOffset(
                                            ((boxW - 76).coerceAtLeast(4) * config.watermarkPosX).roundToInt(),
                                            ((boxH - 26).coerceAtLeast(4) * config.watermarkPosY).roundToInt()
                                        )
                                    }
                                    .alpha(config.watermarkOpacity.coerceIn(0.25f, 1f))
                            ) {
                                Text(
                                    text = wmLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = previewFontFamily,
                                        fontStyle = previewFontStyle,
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
                if (hasWatermark) {
                    Text(
                        text = strings.watermarkDragHint,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = colors.inkMuted
                    )
                }
            }
            HorizontalDivider(color = colors.border)
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = MinabSpace.Lg, vertical = MinabSpace.Md),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            when (activeTab) {
                0 -> {
                    // --- TAB 1: HANDBRAKE & QUALITY ---
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(strings.engineSection, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                        EditorialSegmentedControl(
                            options = listOf(
                                SegmentOption(CompressionEngine.SOFTWARE_FFMPEG, strings.engineSoftware, Icons.Rounded.AutoAwesome, colors.accent),
                                SegmentOption(CompressionEngine.HARDWARE_MEDIACODEC, strings.engineHardware, Icons.Rounded.Bolt, colors.hardwareAccent)
                            ),
                            selected = config.engine,
                            onSelect = { onUpdateConfig(config.copy(engine = it)) },
                            height = 40.dp
                        )
                        Text(
                            text = if (config.engine == CompressionEngine.HARDWARE_MEDIACODEC) strings.engineHardwareHint else strings.engineSoftwareHint,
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
                                    // Only toggle preset mode — never overwrite user's resolution/codec/audio!
                                    onUpdateConfig(
                                        config.copy(
                                            preset = if (checked) CompressionPreset.TARGET_SIZE else CompressionPreset.BALANCED
                                        )
                                    )
                                }
                            )
                        }

                        if (isTargetSize) {
                            var targetText by remember(config.targetSizeMb) { mutableStateOf(config.targetSizeMb.toString()) }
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
                            Text(strings.targetBitrateHint(estimate.targetVideoBitrateKbps), style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
                            SheetSwitchRow(strings.twoPassLabel, config.twoPass) { onUpdateConfig(config.copy(twoPass = it)) }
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
                                    TactileChip(sp.label, config.speed == sp, { onUpdateConfig(config.copy(speed = sp)) }, Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    // Item #19: Compact single-row Encoder Tune pills
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(strings.tuneLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(
                                EncoderTune.NONE to "Default",
                                EncoderTune.FILM to "Film",
                                EncoderTune.ANIMATION to "Anim",
                                EncoderTune.GRAIN to "Grain",
                                EncoderTune.FAST_DECODE to "Fast"
                            ).forEach { (tune, shortLbl) ->
                                val isSel = config.tune == tune
                                Surface(
                                    shape = RoundedCornerShape(MinabRadius.Control),
                                    color = if (isSel) colors.accent else colors.surfaceSubtle,
                                    border = BorderStroke(1.dp, if (isSel) colors.accent else colors.border),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(30.dp)
                                        .clip(RoundedCornerShape(MinabRadius.Control))
                                        .clickable { onUpdateConfig(config.copy(tune = tune)) }
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().padding(horizontal = 2.dp)) {
                                        Text(
                                            text = shortLbl,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.5.sp,
                                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (isSel) Color.White else colors.ink,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (config.codec == VideoCodec.H264) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(strings.profileLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                EncoderProfile.entries.forEach { prof ->
                                    TactileChip(prof.label, config.encoderProfile == prof, { onUpdateConfig(config.copy(encoderProfile = prof)) }, Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    // Item #9: Dynamic Framerate options matching source video FPS
                    val dynamicFpsList = remember(primaryVideo.fps) {
                        HandBrakeCommandBuilder.availableFramerates(primaryVideo)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(strings.framerateLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            dynamicFpsList.forEach { fps ->
                                val lbl = if (fps == TargetFramerate.VFR_ORIGINAL) {
                                    "${strings.fpsLabel[fps] ?: "Source"} (${primaryVideo.fps.roundToInt()})"
                                } else {
                                    strings.fpsLabel[fps] ?: fps.name
                                }
                                TactileChip(
                                    text = ltrIsolate(lbl),
                                    selected = config.framerate == fps,
                                    onClick = { onUpdateConfig(config.copy(framerate = fps)) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    SheetSwitchRow(strings.cfrLabel, config.framerateMode == FramerateMode.CFR) { cfr ->
                        onUpdateConfig(config.copy(framerateMode = if (cfr) FramerateMode.CFR else FramerateMode.VFR))
                    }

                    if (config.codec == VideoCodec.H265 || config.codec == VideoCodec.AV1) {
                        SheetSwitchRow(strings.tenBitLabel, config.tenBitColor) { onUpdateConfig(config.copy(tenBitColor = it)) }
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

                    // Item #11: Engine Command collapsed by default behind clickable header
                    Surface(
                        shape = RoundedCornerShape(MinabRadius.Control),
                        color = colors.surfaceSubtle,
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(MinabRadius.Control))
                            .clickable { showEngineCommand = !showEngineCommand }
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = strings.commandPreviewLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.inkSecondary
                                )
                                Icon(
                                    imageVector = if (showEngineCommand) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = colors.inkSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            AnimatedVisibility(
                                visible = showEngineCommand,
                                enter = fadeIn() + expandVertically(),
                                exit = fadeOut() + shrinkVertically()
                            ) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Column {
                                        HorizontalDivider(color = colors.border)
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
                    }
                }

                1 -> {
                    // --- TAB 2: EDIT & FILTERS (with Custom Speed Slider + Live Speed Preview Player!) ---
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(strings.outputModeLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutputMode.entries.filter { it != OutputMode.MERGE_VIDEOS || videoCount > 1 }.forEach { mode ->
                                TactileChip(
                                    text = strings.outputModeNames[mode] ?: mode.name,
                                    selected = config.outputMode == mode,
                                    onClick = { onUpdateConfig(config.copy(outputMode = mode)) }
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = colors.border)

                    // Playback Speed: Custom Slider (0.5x..4.0x step 0.05) + +/- 0.1x + Live Duration + Preview Player (Req #15)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val origClipMs = ((config.trimEndMs ?: primaryVideo.durationMs) - config.trimStartMs).coerceAtLeast(1000L)
                        val newDurMs = (origClipMs / config.speedMultiplier.coerceIn(0.5f, 4f)).toLong()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(strings.speedMultLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                            Text(
                                text = ltrIsolate("${String.format(Locale.US, "%.2f×", config.speedMultiplier)}  (${formatClockMs(origClipMs)} → ${formatClockMs(newDurMs)})"),
                                style = MinabMono.label,
                                color = colors.accent
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = colors.surfaceSubtle,
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        val next = ((config.speedMultiplier - 0.1f) * 20f).roundToInt() / 20f
                                        onUpdateConfig(config.copy(speedMultiplier = next.coerceIn(0.5f, 4f)))
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Remove, contentDescription = null, tint = colors.ink, modifier = Modifier.size(16.dp))
                                }
                            }
                            Slider(
                                value = config.speedMultiplier,
                                valueRange = 0.5f..4.0f,
                                onValueChange = { raw ->
                                    val snapped = (raw * 20f).roundToInt() / 20f
                                    onUpdateConfig(config.copy(speedMultiplier = snapped.coerceIn(0.5f, 4f)))
                                },
                                colors = SliderDefaults.colors(thumbColor = colors.accent, activeTrackColor = colors.accent),
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = CircleShape,
                                color = colors.surfaceSubtle,
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        val next = ((config.speedMultiplier + 0.1f) * 20f).roundToInt() / 20f
                                        onUpdateConfig(config.copy(speedMultiplier = next.coerceIn(0.5f, 4f)))
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, tint = colors.ink, modifier = Modifier.size(16.dp))
                                }
                            }
                        }

                        // Fixed crisp speed chip labels ("0.5×", "1×", "1.1×", "1.25×", "1.5×", "2×")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            listOf(
                                0.5f to "0.5×",
                                1.0f to "1×",
                                1.1f to "1.1×",
                                1.25f to "1.25×",
                                1.5f to "1.5×",
                                2.0f to "2×"
                            ).forEach { (spd, lbl) ->
                                val isSel = abs(config.speedMultiplier - spd) < 0.03f
                                Surface(
                                    shape = RoundedCornerShape(MinabRadius.Control),
                                    color = if (isSel) colors.accent else colors.surfaceSubtle,
                                    border = BorderStroke(1.dp, if (isSel) colors.accent else colors.border),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(30.dp)
                                        .clip(RoundedCornerShape(MinabRadius.Control))
                                        .clickable { onUpdateConfig(config.copy(speedMultiplier = spd)) }
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().padding(horizontal = 2.dp)) {
                                        Text(
                                            text = ltrIsolate(lbl),
                                            style = MinabMono.bodySmall.copy(
                                                fontSize = 10.5.sp,
                                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (isSel) Color.White else colors.ink,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }

                        if (primaryVideo.uri != null) {
                            EditorialSecondaryButton(
                                text = if (previewSpeedPlayer) strings.stopPreviewBtn else "${strings.previewSpeedBtn} (${String.format(Locale.US, "%.2fx", config.speedMultiplier)})",
                                icon = if (previewSpeedPlayer) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                textColor = colors.accent,
                                borderColor = colors.accent.copy(alpha = 0.4f),
                                containerColor = colors.accentSoft,
                                onClick = { previewSpeedPlayer = !previewSpeedPlayer },
                                modifier = Modifier.fillMaxWidth(),
                                height = 40.dp
                            )

                            AnimatedVisibility(visible = previewSpeedPlayer) {
                                val context = LocalContext.current
                                val speedExo = remember(primaryVideo.uri) {
                                    ExoPlayer.Builder(context).build().apply {
                                        setMediaItem(MediaItem.fromUri(primaryVideo.uri))
                                        repeatMode = ExoPlayer.REPEAT_MODE_ONE
                                        prepare()
                                        playWhenReady = true
                                    }
                                }
                                LaunchedEffect(speedExo, config.speedMultiplier) {
                                    speedExo.setPlaybackSpeed(config.speedMultiplier.coerceIn(0.5f, 4f))
                                }
                                DisposableEffect(speedExo) { onDispose { speedExo.release() } }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(150.dp)
                                        .clip(RoundedCornerShape(MinabRadius.Control))
                                        .background(Color.Black)
                                ) {
                                    AndroidView(
                                        factory = { ctx ->
                                            PlayerView(ctx).apply {
                                                player = speedExo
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
                            }
                        }
                    }

                    HorizontalDivider(color = colors.border)

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(strings.aspectCropLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AspectCropPreset.entries.forEach { aspect ->
                                TactileChip(ltrIsolate(aspect.label), config.aspectCrop == aspect, { onUpdateConfig(config.copy(aspectCrop = aspect)) }, Modifier.weight(1f))
                            }
                        }
                        if (config.aspectCrop != AspectCropPreset.NONE) {
                            EditorialSegmentedControl(
                                options = listOf(
                                    SegmentOption(false, strings.v3.aspectModeCrop),
                                    SegmentOption(true, strings.v3.aspectModeBlurFill)
                                ),
                                selected = config.blurBackgroundFit,
                                onSelect = { onUpdateConfig(config.copy(blurBackgroundFit = it)) },
                                useAccentFill = true,
                                height = 34.dp,
                                compact = true
                            )
                        }
                    }

                    // #11 Freeform Manual Crop Sliders
                    Surface(
                        shape = RoundedCornerShape(MinabRadius.Control),
                        color = colors.surfaceSubtle.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(strings.v3.freeformCropLabel, style = MaterialTheme.typography.labelMedium, color = colors.ink)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    if (config.freeformCrop.isActive) {
                                        TextButton(onClick = { onUpdateConfig(config.copy(freeformCrop = FreeformCropRect())) }) {
                                            Text("Reset", style = MaterialTheme.typography.labelSmall, color = colors.danger)
                                        }
                                    }
                                    Switch(
                                        checked = editFreeformCrop || config.freeformCrop.isActive,
                                        onCheckedChange = { on ->
                                            editFreeformCrop = on
                                            if (!on) onUpdateConfig(config.copy(freeformCrop = FreeformCropRect()))
                                        }
                                    )
                                }
                            }
                            if (editFreeformCrop || config.freeformCrop.isActive) {
                                val fc = config.freeformCrop
                                CompactFilterSlider("Left", "${(fc.left * 100).roundToInt()}%", fc.left, 0f..(fc.right - 0.15f).coerceAtLeast(0.05f)) {
                                    onUpdateConfig(config.copy(freeformCrop = fc.copy(left = it)))
                                }
                                CompactFilterSlider("Right", "${(fc.right * 100).roundToInt()}%", fc.right, (fc.left + 0.15f).coerceAtMost(0.95f)..1f) {
                                    onUpdateConfig(config.copy(freeformCrop = fc.copy(right = it)))
                                }
                                CompactFilterSlider("Top", "${(fc.top * 100).roundToInt()}%", fc.top, 0f..(fc.bottom - 0.15f).coerceAtLeast(0.05f)) {
                                    onUpdateConfig(config.copy(freeformCrop = fc.copy(top = it)))
                                }
                                CompactFilterSlider("Bottom", "${(fc.bottom * 100).roundToInt()}%", fc.bottom, (fc.top + 0.15f).coerceAtMost(0.95f)..1f) {
                                    onUpdateConfig(config.copy(freeformCrop = fc.copy(bottom = it)))
                                }
                            }
                        }
                    }

                    // #5 Blur Area / Privacy Box
                    Surface(
                        shape = RoundedCornerShape(MinabRadius.Control),
                        color = colors.surfaceSubtle.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            SheetSwitchRow(strings.v3.blurAreaLabel, config.blurBox.enabled) { on ->
                                onUpdateConfig(config.copy(blurBox = config.blurBox.copy(enabled = on)))
                            }
                            if (config.blurBox.enabled) {
                                val bb = config.blurBox
                                CompactFilterSlider("Width", "${(bb.w * 100).roundToInt()}%", bb.w, 0.10f..0.75f) {
                                    onUpdateConfig(config.copy(blurBox = bb.copy(w = it, x = bb.x.coerceAtMost(1f - it), endX = bb.endX.coerceAtMost(1f - it))))
                                }
                                CompactFilterSlider("Height", "${(bb.h * 100).roundToInt()}%", bb.h, 0.10f..0.75f) {
                                    onUpdateConfig(config.copy(blurBox = bb.copy(h = it, y = bb.y.coerceAtMost(1f - it), endY = bb.endY.coerceAtMost(1f - it))))
                                }
                                CompactFilterSlider(strings.v3.blurStrengthLabel, "${bb.strength}", bb.strength.toFloat(), 6f..36f) {
                                    onUpdateConfig(config.copy(blurBox = bb.copy(strength = it.roundToInt())))
                                }
                                SheetSwitchRow(strings.v3.blurKeyframeToggle, bb.keyframeEnabled) { kf ->
                                    blurDragEndMode = false
                                    onUpdateConfig(config.copy(blurBox = bb.copy(keyframeEnabled = kf)))
                                }
                                if (bb.keyframeEnabled) {
                                    EditorialSegmentedControl(
                                        options = listOf(
                                            SegmentOption(false, strings.v3.blurStartLabel),
                                            SegmentOption(true, strings.v3.blurEndLabel)
                                        ),
                                        selected = blurDragEndMode,
                                        onSelect = { blurDragEndMode = it },
                                        useAccentFill = true,
                                        height = 32.dp,
                                        compact = true
                                    )
                                }
                            }
                        }
                    }

                    SheetSwitchRow(strings.autoCropLabel, config.autoCrop) { onUpdateConfig(config.copy(autoCrop = it)) }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(strings.rotateLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            VideoRotation.entries.forEach { rot ->
                                TactileChip(ltrIsolate("${rot.degrees}°"), config.rotation == rot, { onUpdateConfig(config.copy(rotation = rot)) }, Modifier.weight(1f))
                            }
                        }
                    }

                    SheetSwitchRow(strings.flipLabel, config.flipHorizontal) { onUpdateConfig(config.copy(flipHorizontal = it)) }
                    SheetSwitchRow(strings.v3.flipVerticalLabel, config.flipVertical) { onUpdateConfig(config.copy(flipVertical = it)) }
                    SheetSwitchRow(strings.v3.stabilizeVideoLabel, config.stabilizeVideo) { onUpdateConfig(config.copy(stabilizeVideo = it)) }
                    SheetSwitchRow(strings.v3.vignetteLabel, config.vignette) { onUpdateConfig(config.copy(vignette = it)) }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(strings.v3.fadeInOutLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(0f to "Off", 0.5f to "0.5s", 1.0f to "1.0s", 2.0f to "2.0s").forEach { (sec, lbl) ->
                                TactileChip(ltrIsolate(lbl), abs(config.fadeInOutSec - sec) < 0.05f, { onUpdateConfig(config.copy(fadeInOutSec = sec)) }, Modifier.weight(1f))
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(strings.denoiseLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            DenoiseLevel.entries.forEach { dn ->
                                TactileChip(strings.denoiseNames[dn] ?: dn.name, config.denoise == dn, { onUpdateConfig(config.copy(denoise = dn)) }, Modifier.weight(1f))
                            }
                        }
                    }

                    SheetSwitchRow(strings.sharpenLabel, config.sharpen) { onUpdateConfig(config.copy(sharpen = it)) }
                    SheetSwitchRow(strings.deinterlaceLabel, config.deinterlace) { onUpdateConfig(config.copy(deinterlace = it)) }
                    SheetSwitchRow(strings.grayscaleLabel, config.grayscale) { onUpdateConfig(config.copy(grayscale = it)) }
                    SheetSwitchRow(strings.hdrToSdrLabel, config.hdrToSdr) { onUpdateConfig(config.copy(hdrToSdr = it)) }

                    // Item #10: Compact Color & Tone Controls + Presets (live result shown in pinned preview above)
                    Surface(
                        shape = RoundedCornerShape(MinabRadius.Control),
                        color = colors.surfaceSubtle.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(strings.v3.colorPresetLabel, style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                ColorFilterPreset.entries.forEach { cp ->
                                    TactileChip(
                                        text = cp.label,
                                        selected = config.colorPreset == cp,
                                        onClick = { onUpdateConfig(config.copy(colorPreset = cp)) },
                                        modifier = Modifier.weight(1f),
                                        height = 28.dp
                                    )
                                }
                            }
                            Text(strings.colorPreviewLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                            CompactFilterSlider(strings.brightnessLabel, String.format(Locale.US, "%+.2f", config.brightness), config.brightness, -0.35f..0.35f) {
                                onUpdateConfig(config.copy(brightness = it))
                            }
                            CompactFilterSlider(strings.contrastLabel, String.format(Locale.US, "%.2f", config.contrast), config.contrast, 0.7f..1.4f) {
                                onUpdateConfig(config.copy(contrast = it))
                            }
                            CompactFilterSlider(strings.saturationLabel, String.format(Locale.US, "%.2f", config.saturation), config.saturation, 0f..1.6f) {
                                onUpdateConfig(config.copy(saturation = it))
                            }
                        }
                    }

                    HorizontalDivider(color = colors.border)

                    // Item #11: Watermark with Live Draggable Preview + Multi-Font + Exact X/Y Placement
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
                            TactileChip(strings.watermarkPickImage, !config.watermarkImageUriString.isNullOrBlank(), onPickWatermarkImage, Modifier.weight(1f))
                            if (config.watermarkText.isNotBlank() || !config.watermarkImageUriString.isNullOrBlank()) {
                                TactileChip(strings.watermarkClear, false, { onUpdateConfig(config.copy(watermarkText = "", watermarkImageUriString = null)) })
                            }
                        }

                        if (config.watermarkText.isNotBlank() || !config.watermarkImageUriString.isNullOrBlank()) {
                            if (config.watermarkText.isNotBlank()) {
                                Text(strings.watermarkFontLabel, style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    WatermarkFont.entries.forEach { wf ->
                                        TactileChip(
                                            text = wf.label,
                                            selected = config.watermarkFont == wf,
                                            onClick = { onUpdateConfig(config.copy(watermarkFont = wf)) },
                                            modifier = Modifier.weight(1f),
                                            height = 30.dp
                                        )
                                    }
                                }
                            }

                            CompactFilterSlider(
                                label = "Opacity",
                                valueText = "${(config.watermarkOpacity * 100f).roundToInt()}%",
                                value = config.watermarkOpacity,
                                range = 0.2f..1.0f
                            ) { onUpdateConfig(config.copy(watermarkOpacity = it)) }

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                WatermarkPosition.entries.forEach { pos ->
                                    val isNear = abs(config.watermarkPosX - pos.normX) < 0.06f && abs(config.watermarkPosY - pos.normY) < 0.06f
                                    TactileChip(
                                        text = pos.label,
                                        selected = isNear,
                                        onClick = {
                                            onUpdateConfig(
                                                config.copy(
                                                    watermarkPosition = pos,
                                                    watermarkPosX = pos.normX,
                                                    watermarkPosY = pos.normY
                                                )
                                            )
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                else -> {
                    // --- TAB 3: AUDIO, SUBTITLES & PRIVACY ---
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(strings.audioLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            listOf(
                                AudioMode.COPY to "Original",
                                AudioMode.AAC_64 to "64k",
                                AudioMode.AAC_96 to "96k",
                                AudioMode.AAC_128 to "128k",
                                AudioMode.AAC_192 to "192k"
                            ).forEach { (mode, lbl) ->
                                val allowed = HandBrakeCommandBuilder.isAudioBitrateAllowed(mode, primaryVideo.audioBitrateKbps)
                                val isSel = config.audioMode == mode
                                Surface(
                                    shape = RoundedCornerShape(MinabRadius.Control),
                                    color = if (isSel) colors.accent else colors.surfaceSubtle,
                                    border = BorderStroke(1.dp, if (isSel) colors.accent else colors.border),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(34.dp)
                                        .alpha(if (allowed) 1f else 0.42f)
                                        .clip(RoundedCornerShape(MinabRadius.Control))
                                        .clickable {
                                            if (allowed) {
                                                audioSheetWarn = null
                                                onUpdateConfig(config.copy(audioMode = mode))
                                            } else {
                                                audioSheetWarn = strings.audioUpscaleBlockedMsg
                                            }
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                        Text(
                                            text = ltrIsolate(lbl),
                                            style = MinabMono.bodySmall.copy(fontSize = 11.sp, fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium),
                                            color = if (isSel) Color.White else colors.ink,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                        TactileChip(
                            text = strings.audioLabelMap[AudioMode.MUTE] ?: "Mute",
                            selected = config.audioMode == AudioMode.MUTE,
                            onClick = { onUpdateConfig(config.copy(audioMode = AudioMode.MUTE)) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (!audioSheetWarn.isNullOrBlank()) {
                            Text(audioSheetWarn.orEmpty(), style = MaterialTheme.typography.labelSmall, color = colors.warning)
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(strings.audioCodecLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AudioCodecChoice.entries.forEach { ac ->
                                TactileChip(ac.label, config.audioCodec == ac, { onUpdateConfig(config.copy(audioCodec = ac)) }, Modifier.weight(1f))
                            }
                        }
                    }

                    // Item #12: Dynamic Sample Rate (dims rates strictly higher than source sample rate)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(strings.audioSampleRateLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(
                                AudioSampleRate.AUTO to "Auto",
                                AudioSampleRate.HZ_22050 to "22k",
                                AudioSampleRate.HZ_32000 to "32k",
                                AudioSampleRate.HZ_44100 to "44.1k",
                                AudioSampleRate.HZ_48000 to "48k"
                            ).forEach { (sr, lbl) ->
                                val allowed = HandBrakeCommandBuilder.isSampleRateAllowed(sr, primaryVideo.audioSampleRateHz)
                                val isSel = config.audioSampleRate == sr
                                Surface(
                                    shape = RoundedCornerShape(MinabRadius.Control),
                                    color = if (isSel) colors.accent else colors.surfaceSubtle,
                                    border = BorderStroke(1.dp, if (isSel) colors.accent else colors.border),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(32.dp)
                                        .alpha(if (allowed) 1f else 0.42f)
                                        .clip(RoundedCornerShape(MinabRadius.Control))
                                        .clickable {
                                            if (allowed) {
                                                sampleRateWarn = null
                                                onUpdateConfig(config.copy(audioSampleRate = sr))
                                            } else {
                                                sampleRateWarn = strings.sampleRateBlockedMsg
                                            }
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                        Text(
                                            text = ltrIsolate(lbl),
                                            style = MinabMono.bodySmall.copy(fontSize = 10.5.sp, fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium),
                                            color = if (isSel) Color.White else colors.ink,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                        if (!sampleRateWarn.isNullOrBlank()) {
                            Text(sampleRateWarn.orEmpty(), style = MaterialTheme.typography.labelSmall, color = colors.warning)
                        }
                    }

                    if (primaryVideo.audioTrackCount > 1) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(strings.audioTrackLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                for (i in 0 until primaryVideo.audioTrackCount.coerceAtMost(4)) {
                                    TactileChip(ltrIsolate("#${i + 1}"), config.audioTrackIndex == i, { onUpdateConfig(config.copy(audioTrackIndex = i)) }, Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    SheetSwitchRow(strings.audioMonoLabel, config.audioMono) { onUpdateConfig(config.copy(audioMono = it)) }
                    SheetSwitchRow(strings.audioNormalizeLabel, config.audioNormalize) { onUpdateConfig(config.copy(audioNormalize = it)) }
                    SheetSwitchRow(strings.v3.audioDenoiseLabel, config.audioDenoise) { onUpdateConfig(config.copy(audioDenoise = it)) }

                    // #6 Replace or Mix Background Music
                    Surface(
                        shape = RoundedCornerShape(MinabRadius.Control),
                        color = colors.surfaceSubtle.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(strings.v3.bgMusicLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                TactileChip(
                                    text = if (config.customAudioUriString.isNullOrBlank()) strings.v3.pickMusicBtn else config.customAudioName.ifBlank { "Audio Selected" },
                                    selected = !config.customAudioUriString.isNullOrBlank(),
                                    onClick = onPickCustomAudio,
                                    modifier = Modifier.weight(1f)
                                )
                                if (!config.customAudioUriString.isNullOrBlank()) {
                                    TactileChip(
                                        text = strings.watermarkClear,
                                        selected = false,
                                        onClick = { onUpdateConfig(config.copy(customAudioUriString = null, customAudioName = "")) }
                                    )
                                }
                            }
                            if (!config.customAudioUriString.isNullOrBlank()) {
                                EditorialSegmentedControl(
                                    options = listOf(
                                        SegmentOption(true, strings.v3.musicModeReplace),
                                        SegmentOption(false, strings.v3.musicModeMix)
                                    ),
                                    selected = config.customAudioReplace,
                                    onSelect = { onUpdateConfig(config.copy(customAudioReplace = it)) },
                                    useAccentFill = true,
                                    height = 32.dp,
                                    compact = true
                                )
                                if (!config.customAudioReplace) {
                                    CompactFilterSlider(strings.v3.origVolLabel, "${(config.originalAudioVolume * 100).roundToInt()}%", config.originalAudioVolume, 0f..1.5f) {
                                        onUpdateConfig(config.copy(originalAudioVolume = it))
                                    }
                                }
                                CompactFilterSlider(strings.v3.musicVolLabel, "${(config.musicAudioVolume * 100).roundToInt()}%", config.musicAudioVolume, 0.1f..1.5f) {
                                    onUpdateConfig(config.copy(musicAudioVolume = it))
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = colors.border)

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(strings.subtitleLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TactileChip(strings.subtitleKeep, config.subtitleMode == SubtitleMode.COPY, { onUpdateConfig(config.copy(subtitleMode = SubtitleMode.COPY)) }, Modifier.weight(1f))
                            TactileChip(strings.subtitleNone, config.subtitleMode == SubtitleMode.NONE, { onUpdateConfig(config.copy(subtitleMode = SubtitleMode.NONE)) }, Modifier.weight(1f))
                            TactileChip(strings.subtitlePickSrt, config.subtitleMode == SubtitleMode.BURN_SRT, onPickSrtFile, Modifier.weight(1f))
                        }
                        if (primaryVideo.subtitleTrackCount > 0) {
                            EditorialSecondaryButton(
                                text = "${strings.v3.extractSubtitlesBtn} (${primaryVideo.subtitleTrackCount})",
                                onClick = {
                                    onUpdateConfig(config.copy(outputMode = OutputMode.EXTRACT_SUBTITLES))
                                    previewSpeedPlayer = false
                                    onCompressNow()
                                },
                                modifier = Modifier.fillMaxWidth(),
                                height = 38.dp
                            )
                        }
                    }

                    HorizontalDivider(color = colors.border)

                    SheetSwitchRow(strings.keepChaptersLabel, config.keepChapters) { onUpdateConfig(config.copy(keepChapters = it)) }
                    SheetSwitchRow(strings.stripMetadataLabel, config.stripMetadata) { onUpdateConfig(config.copy(stripMetadata = it)) }
                    SheetSwitchRow(
                        label = strings.fastStartLabel,
                        checked = config.fastStart && (config.container == OutputContainer.MP4 || config.container == OutputContainer.MOV),
                        enabled = config.container == OutputContainer.MP4 || config.container == OutputContainer.MOV,
                        onCheckedChange = { onUpdateConfig(config.copy(fastStart = it)) }
                    )
                }
            }
        }

        // Req #14: Sticky Live Size Readout + Apply + Compress Bottom Bar inside Pro Sheet!
        Surface(
            color = colors.surface,
            border = BorderStroke(1.dp, colors.border)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MinabSpace.Lg, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = ltrIsolate("${formatMb(estimate.effectiveSourceMb)} → ~${formatMb(estimate.estimatedOutputMb)}"),
                        style = MinabMono.metric,
                        color = colors.ink
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (estimate.savingsPercent > 0) {
                            Surface(shape = RoundedCornerShape(MinabRadius.Micro), color = colors.success.copy(alpha = 0.14f)) {
                                Text(
                                    text = formatPercentDelta(estimate.savingsPercent),
                                    style = MinabMono.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = colors.success,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = ltrIsolate("~${formatEtaDuration(estimate.estimatedTimeSec)}"),
                            style = MinabMono.bodySmall,
                            color = colors.inkSecondary
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EditorialSecondaryButton(
                        text = strings.applyChangesBtn,
                        icon = Icons.Rounded.Check,
                        onClick = {
                            previewSpeedPlayer = false
                            onApplyAndClose()
                        },
                        modifier = Modifier.weight(0.9f),
                        height = 46.dp
                    )
                    EditorialPrimaryButton(
                        text = strings.startCompression,
                        icon = Icons.Rounded.PlayArrow,
                        accentOverride = if (isHw) colors.hardwareAccent else colors.accent,
                        onClick = {
                            previewSpeedPlayer = false
                            onCompressNow()
                        },
                        modifier = Modifier.weight(1.3f),
                        height = 46.dp
                    )
                }
            }
        }
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            containerColor = colors.surface,
            title = { Text(strings.discardChangesTitle, color = colors.ink) },
            text = { Text(strings.discardChangesBody, style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    showDiscardDialog = false
                    onApplyAndClose()
                }) { Text(strings.applyChangesBtn, color = colors.accent, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = {
                    showDiscardDialog = false
                    onDiscardAndClose()
                }) { Text(strings.discardChangesBtn, color = colors.danger) }
            }
        )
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
                ) { Text(strings.savePresetBtn, color = colors.accent, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showSavePresetDialog = false }) { Text(strings.close, color = colors.ink) }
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
                onReset()
            }
        )
    }
}

@Composable
private fun SheetSwitchRow(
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
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (enabled) colors.ink else colors.inkMuted,
            modifier = Modifier.weight(1f)
        )
        Switch(checked = checked, enabled = enabled, onCheckedChange = onCheckedChange)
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
    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
            Text(ltrIsolate(valueText), style = MinabMono.bodySmall.copy(fontSize = 11.sp), color = colors.accent)
        }
        Slider(
            value = value,
            valueRange = range,
            onValueChange = onValueChange,
            colors = SliderDefaults.colors(
                thumbColor = colors.accent,
                activeTrackColor = colors.accent,
                inactiveTrackColor = colors.surface
            ),
            modifier = Modifier.height(28.dp)
        )
    }
}
