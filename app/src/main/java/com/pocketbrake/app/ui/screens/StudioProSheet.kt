package com.pocketbrake.app.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.view.TextureView
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Preview
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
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
import com.pocketbrake.app.model.CustomAudioTrackMode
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
import com.pocketbrake.app.ui.components.LiveAudioPreviewEffects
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
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

private enum class ProCropHandle { NONE, MOVE, LEFT, RIGHT, TOP, BOTTOM, TL, TR, BL, BR }

@OptIn(UnstableApi::class)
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
    val context = LocalContext.current
    val colors = LocalMinabColors.current
    val strings = LocalAppStrings.current
    val help = strings.v3.help

    // Item #16: Tab order -> 0: Edit & Filters | 1: Audio & Out | 2: Encoder
    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    var showSavePresetDialog by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }
    var showEngineCommand by remember { mutableStateOf(false) }
    var audioSheetWarn by remember(primaryVideo.uri) { mutableStateOf<String?>(null) }
    var sampleRateWarn by remember(primaryVideo.uri) { mutableStateOf<String?>(null) }
    var editFreeformCrop by remember { mutableStateOf(config.freeformCrop.isActive) }
    var blurDragEndMode by remember { mutableStateOf(false) }
    var activeHelp by remember { mutableStateOf<Pair<String, String>?>(null) }
    var pendingResetAction by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }

    val hasChanges = config != initialSnapshot
    val isHw = config.engine == CompressionEngine.HARDWARE_MEDIACODEC &&
        !HandBrakeCommandBuilder.requiresSoftwareEngine(config, primaryVideo)

    // Real unified playable ExoPlayer preview shared across Edit & Filters (0) and Audio & Out (1)!
    val previewExo = remember(primaryVideo.uri) {
        primaryVideo.uri?.let { uri ->
            ExoPlayer.Builder(context).build().apply {
                setMediaItem(MediaItem.fromUri(uri))
                repeatMode = Player.REPEAT_MODE_ONE
                prepare()
            }
        }
    }
    val liveAudioFx = remember(previewExo) { LiveAudioPreviewEffects() }
    var isPreviewPlaying by remember(primaryVideo.uri) { mutableStateOf(false) }
    var isSeekingPreview by remember(primaryVideo.uri) { mutableStateOf(false) }
    var previewPosMs by remember(primaryVideo.uri) { mutableLongStateOf(0L) }
    var previewDurMs by remember(primaryVideo.uri) { mutableLongStateOf(primaryVideo.durationMs.coerceAtLeast(1000L)) }
    var previewFadeBlackAlpha by remember { mutableFloatStateOf(0f) }

    // Apply live playback speed, mute, normalize & voice denoise immediately on preview!
    LaunchedEffect(
        previewExo,
        isPreviewPlaying,
        config.speedMultiplier,
        config.audioMode,
        config.audioNormalize,
        config.audioDenoise
    ) {
        previewExo?.let { p ->
            val isMuted = config.audioMode == AudioMode.MUTE
            if (isMuted) {
                p.volume = 0f
                liveAudioFx.apply(p, config.speedMultiplier, 0f, false, false, 0f)
            } else {
                liveAudioFx.apply(
                    player = p,
                    speedMultiplier = config.speedMultiplier,
                    boostDb = 0f,
                    normalize = config.audioNormalize,
                    denoise = config.audioDenoise,
                    fadeGainMultiplier = 1f
                )
            }
        }
    }

    // Live position & Fade In/Out envelope (updates both audio volume AND visual black fade curtain!)
    LaunchedEffect(previewExo, isPreviewPlaying, config.fadeInOutSec, config.audioMode, config.audioNormalize) {
        if (previewExo != null && isPreviewPlaying) {
            while (isPreviewPlaying) {
                if (!isSeekingPreview) {
                    val pos = previewExo.currentPosition.coerceAtLeast(0L)
                    val dur = if (previewExo.duration > 0L) previewExo.duration else previewDurMs
                    previewPosMs = pos
                    previewDurMs = dur
                    if (config.fadeInOutSec > 0.05f && dur > 500L) {
                        val fadeMs = (config.fadeInOutSec * 1000f).coerceAtMost(dur / 2f)
                        val fromStart = pos.toFloat()
                        val toEnd = (dur - pos).coerceAtLeast(0L).toFloat()
                        val visGain = min(1f, min(fromStart / fadeMs.coerceAtLeast(1f), toEnd / fadeMs.coerceAtLeast(1f))).coerceIn(0f, 1f)
                        previewFadeBlackAlpha = 1f - visGain
                        if (config.audioMode != AudioMode.MUTE) {
                            liveAudioFx.setVolumeScale(previewExo, 0f, config.audioNormalize, visGain)
                        }
                    } else {
                        previewFadeBlackAlpha = 0f
                    }
                }
                delay(50L)
            }
        } else {
            previewFadeBlackAlpha = 0f
        }
    }

    DisposableEffect(previewExo) {
        onDispose {
            liveAudioFx.release()
            previewExo?.release()
        }
    }

    // Pause preview when switching to Encoder tab (2)
    LaunchedEffect(activeTab) {
        if (activeTab == 2 && isPreviewPlaying) {
            previewExo?.pause()
            isPreviewPlaying = false
        }
    }

    // Decode actual watermark logo bitmap so it renders crisply on preview!
    val wmLogoBitmap = remember(config.watermarkImageUriString) {
        config.watermarkImageUriString?.let { uriStr ->
            runCatching {
                context.contentResolver.openInputStream(Uri.parse(uriStr))?.use { stream ->
                    val bytes = stream.readBytes()
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                    var sample = 1
                    val maxSide = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
                    while (maxSide / sample > 360) sample *= 2
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
                }
            }.getOrNull()
        }
    }

    BackHandler(enabled = true) {
        previewExo?.pause()
        isPreviewPlaying = false
        if (hasChanges) showDiscardDialog = true else onApplyAndClose()
    }

    val consumeSheetScroll = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                return Offset(0f, available.y)
            }
            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                return Velocity(0f, available.y)
            }
        }
    }

    val latestConfig by rememberUpdatedState(config)
    val latestBlurEndMode by rememberUpdatedState(blurDragEndMode)
    val latestOnUpdate by rememberUpdatedState(onUpdateConfig)

    fun resetEditTabOnly() {
        onUpdateConfig(
            config.copy(
                outputMode = OutputMode.COMPRESS_VIDEO,
                speedMultiplier = 1f,
                aspectCrop = AspectCropPreset.NONE,
                blurBackgroundFit = false,
                freeformCrop = FreeformCropRect(),
                blurBox = BlurBoxConfig(),
                autoCrop = true,
                rotation = VideoRotation.R0,
                flipHorizontal = false,
                flipVertical = false,
                stabilizeVideo = false,
                vignette = false,
                fadeInOutSec = 0f,
                denoise = DenoiseLevel.OFF,
                sharpen = false,
                deinterlace = false,
                grayscale = false,
                hdrToSdr = false,
                colorPreset = ColorFilterPreset.NONE,
                brightness = 0f,
                contrast = 1f,
                saturation = 1f,
                watermarkText = "",
                watermarkImageUriString = null,
                watermarkOpacity = 0.75f,
                watermarkPosition = WatermarkPosition.BOTTOM_RIGHT,
                watermarkPosX = 0.85f,
                watermarkPosY = 0.88f
            )
        )
        editFreeformCrop = false
        blurDragEndMode = false
    }

    fun resetAudioTabOnly() {
        onUpdateConfig(
            config.copy(
                audioMode = HandBrakeCommandBuilder.recommendedAudioMode(primaryVideo),
                audioCodec = AudioCodecChoice.AAC,
                audioSampleRate = AudioSampleRate.AUTO,
                audioTrackIndex = 0,
                audioMono = false,
                audioNormalize = false,
                audioDenoise = false,
                customAudioUriString = null,
                customAudioName = "",
                customAudioReplace = true,
                originalAudioVolume = 0.55f,
                musicAudioVolume = 0.85f,
                subtitleMode = SubtitleMode.COPY,
                externalSrtUriString = null,
                keepChapters = true,
                stripMetadata = false,
                fastStart = true
            )
        )
        audioSheetWarn = null
        sampleRateWarn = null
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.92f)
            .nestedScroll(consumeSheetScroll)
            .navigationBarsPadding()
    ) {
        // Clean Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(onClick = {
                    previewExo?.pause()
                    isPreviewPlaying = false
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
                TextButton(onClick = {
                    pendingResetAction = strings.resetDefaultsBtn to {
                        onReset()
                        editFreeformCrop = false
                    }
                }) {
                    Text(strings.resetDefaultsBtn, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary, maxLines = 1, softWrap = false)
                }
            }
        }

        // Item #16: Reordered 3 Tabs -> 0: Edit & Filters | 1: Audio & Out | 2: Encoder
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surfaceSubtle.copy(alpha = 0.55f))
                .padding(horizontal = MinabSpace.Lg, vertical = 8.dp)
        ) {
            EditorialSegmentedControl(
                options = listOf(
                    SegmentOption(0, strings.tabEditFilters, Icons.Rounded.AutoFixHigh, colors.accent),
                    SegmentOption(1, strings.tabAudioOutput, Icons.Rounded.GraphicEq, colors.accent),
                    SegmentOption(2, help.tabEncoderTitle, Icons.Rounded.Tune, colors.accent)
                ),
                selected = activeTab,
                onSelect = { activeTab = it },
                useAccentFill = true,
                height = 42.dp,
                compact = true
            )
        }
        HorizontalDivider(color = colors.borderStrong, thickness = 1.dp)

        // Unified Pinned PLAYABLE Video + Audio Preview for Tab 0 (Edit & Filters) & Tab 1 (Audio & Out)!
        if ((activeTab == 0 || activeTab == 1) && (primaryVideo.thumbnail != null || previewExo != null)) {
            val combinedColorMatrix = remember(
                config.grayscale, config.hdrToSdr, config.sharpen,
                config.brightness, config.contrast, config.saturation, config.colorPreset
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
                    ColorFilterPreset.WARM -> m.timesAssign(ColorMatrix(floatArrayOf(1.08f, 0f, 0f, 0f, 6f, 0f, 1.01f, 0f, 0f, 2f, 0f, 0f, 0.90f, 0f, -6f, 0f, 0f, 0f, 1f, 0f)))
                    ColorFilterPreset.COOL -> m.timesAssign(ColorMatrix(floatArrayOf(0.92f, 0f, 0f, 0f, -5f, 0f, 1.01f, 0f, 0f, 2f, 0f, 0f, 1.10f, 0f, 7f, 0f, 0f, 0f, 1f, 0f)))
                    ColorFilterPreset.VINTAGE -> m.timesAssign(ColorMatrix(floatArrayOf(1.05f, 0.14f, 0.04f, 0f, 8f, 0.06f, 0.96f, 0.05f, 0f, 4f, 0.04f, 0.08f, 0.78f, 0f, -4f, 0f, 0f, 0f, 1f, 0f)))
                    ColorFilterPreset.CINEMA -> m.timesAssign(ColorMatrix(floatArrayOf(1.04f, 0f, 0f, 0f, 3f, 0f, 1.0f, 0f, 0f, 0f, 0f, 0f, 1.06f, 0f, 4f, 0f, 0f, 0f, 1f, 0f)))
                    ColorFilterPreset.NONE -> Unit
                }
                m
            }
            val hasWatermark = config.watermarkText.isNotBlank() || !config.watermarkImageUriString.isNullOrBlank()
            val showCropOverlay = activeTab == 0 && (editFreeformCrop || config.freeformCrop.isActive)
            val srcAspect = (primaryVideo.width.toFloat() / primaryVideo.height.coerceAtLeast(1)).coerceIn(0.42f, 2.2f)
            val activeTags = if (activeTab == 0) {
                buildList {
                    if (abs(config.speedMultiplier - 1f) >= 0.02f) add(String.format(Locale.US, "%.2f×", config.speedMultiplier))
                    if (config.freeformCrop.isActive) add("Crop")
                    else if (config.aspectCrop != AspectCropPreset.NONE) add(if (config.blurBackgroundFit) "${config.aspectCrop.label} Blur" else config.aspectCrop.label)
                    if (config.rotation != VideoRotation.R0) add("${config.rotation.degrees}°")
                    if (config.flipHorizontal) add("FlipH")
                    if (config.flipVertical) add("FlipV")
                    if (config.fadeInOutSec > 0.05f) add(String.format(Locale.US, "Fade %.1fs", config.fadeInOutSec))
                    if (config.denoise != DenoiseLevel.OFF) add("Denoise ${config.denoise.name}")
                    if (config.blurBox.enabled) add("Blur")
                    if (config.vignette) add("Vig")
                    if (config.colorPreset != ColorFilterPreset.NONE) add(config.colorPreset.label)
                    if (hasWatermark) add("WM")
                }.joinToString(" · ")
            } else {
                buildList {
                    if (abs(config.speedMultiplier - 1f) >= 0.02f) add("Speed ${String.format(Locale.US, "%.2f×", config.speedMultiplier)}")
                    if (config.audioMode == AudioMode.MUTE) add("Muted")
                    if (config.audioMono) add("Mono")
                    if (config.audioNormalize) add("Normalize")
                    if (config.audioDenoise) add("Voice Denoise")
                    if (!config.customAudioUriString.isNullOrBlank()) add(if (config.customAudioReplace) "Music Replace" else "Music Mix")
                }.joinToString(" · ")
            }

            var stageSize by remember { mutableStateOf(IntSize.Zero) }
            val density = LocalDensity.current

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surface)
                    .padding(horizontal = MinabSpace.Lg, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (activeTab == 0) strings.filterPreviewLabel else strings.v3.audioPreviewLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.accent
                    )
                    if (activeTags.isNotEmpty()) {
                        Text(
                            text = ltrIsolate(activeTags),
                            style = MinabMono.bodySmall.copy(fontSize = 9.5.sp),
                            color = colors.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Live Video Stage (Item 8: 30% more compact height: 166dp -> 116dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(116.dp)
                        .clip(RoundedCornerShape(MinabRadius.Control))
                        .background(Color(0xFF0A0B0D)),
                    contentAlignment = Alignment.Center
                ) {
                    val stageModifier = (if (srcAspect < 1f) Modifier.fillMaxHeight().aspectRatio(srcAspect) else Modifier.fillMaxWidth().aspectRatio(srcAspect))
                        .clipToBounds()
                        .onSizeChanged { stageSize = it }
                        .pointerInput(activeTab) {
                            if (activeTab != 0) return@pointerInput
                            var cropHandle = ProCropHandle.NONE
                            var dragTarget = 0 // 1=crop, 2=blur, 3=watermark
                            detectDragGestures(
                                onDragStart = { start ->
                                    val w = size.width.toFloat().coerceAtLeast(1f)
                                    val h = size.height.toFloat().coerceAtLeast(1f)
                                    val nx = start.x / w
                                    val ny = start.y / h
                                    val cfg = latestConfig

                                    // Smart hit-test: Crop handles -> Blur box -> Watermark (zero gesture restarts!)
                                    if (editFreeformCrop || cfg.freeformCrop.isActive) {
                                        val c = cfg.freeformCrop
                                        val tol = 0.12f
                                        val nearL = abs(nx - c.left) <= tol
                                        val nearR = abs(nx - c.right) <= tol
                                        val nearT = abs(ny - c.top) <= tol
                                        val nearB = abs(ny - c.bottom) <= tol
                                        cropHandle = when {
                                            nearL && nearT -> ProCropHandle.TL
                                            nearR && nearT -> ProCropHandle.TR
                                            nearL && nearB -> ProCropHandle.BL
                                            nearR && nearB -> ProCropHandle.BR
                                            nearL -> ProCropHandle.LEFT
                                            nearR -> ProCropHandle.RIGHT
                                            nearT -> ProCropHandle.TOP
                                            nearB -> ProCropHandle.BOTTOM
                                            nx in c.left..c.right && ny in c.top..c.bottom -> ProCropHandle.MOVE
                                            else -> ProCropHandle.NONE
                                        }
                                        if (cropHandle != ProCropHandle.NONE) {
                                            dragTarget = 1
                                            return@detectDragGestures
                                        }
                                    }
                                    if (cfg.blurBox.enabled) {
                                        val bb = cfg.blurBox
                                        val bx = if (latestBlurEndMode && bb.keyframeEnabled) bb.endX else bb.x
                                        val by = if (latestBlurEndMode && bb.keyframeEnabled) bb.endY else bb.y
                                        if (nx in (bx - 0.08f)..(bx + bb.w + 0.08f) && ny in (by - 0.08f)..(by + bb.h + 0.08f)) {
                                            dragTarget = 2
                                            return@detectDragGestures
                                        }
                                    }
                                    if (cfg.watermarkText.isNotBlank() || !cfg.watermarkImageUriString.isNullOrBlank()) {
                                        dragTarget = 3
                                        return@detectDragGestures
                                    }
                                    dragTarget = 0
                                },
                                onDragEnd = { dragTarget = 0; cropHandle = ProCropHandle.NONE },
                                onDragCancel = { dragTarget = 0; cropHandle = ProCropHandle.NONE },
                                onDrag = { change, drag ->
                                    if (dragTarget == 0) return@detectDragGestures
                                    change.consume()
                                    val w = size.width.toFloat().coerceAtLeast(1f)
                                    val h = size.height.toFloat().coerceAtLeast(1f)
                                    val dx = drag.x / w
                                    val dy = drag.y / h
                                    val cfg = latestConfig
                                    when (dragTarget) {
                                        1 -> {
                                            val c = cfg.freeformCrop
                                            val minSpan = 0.15f
                                            val next = when (cropHandle) {
                                                ProCropHandle.MOVE -> {
                                                    val cw = c.right - c.left
                                                    val ch = c.bottom - c.top
                                                    val nl = (c.left + dx).coerceIn(0f, (1f - cw).coerceAtLeast(0f))
                                                    val nt = (c.top + dy).coerceIn(0f, (1f - ch).coerceAtLeast(0f))
                                                    FreeformCropRect(nl, nt, nl + cw, nt + ch)
                                                }
                                                ProCropHandle.LEFT -> c.copy(left = (c.left + dx).coerceIn(0f, c.right - minSpan))
                                                ProCropHandle.RIGHT -> c.copy(right = (c.right + dx).coerceIn(c.left + minSpan, 1f))
                                                ProCropHandle.TOP -> c.copy(top = (c.top + dy).coerceIn(0f, c.bottom - minSpan))
                                                ProCropHandle.BOTTOM -> c.copy(bottom = (c.bottom + dy).coerceIn(c.top + minSpan, 1f))
                                                ProCropHandle.TL -> c.copy(left = (c.left + dx).coerceIn(0f, c.right - minSpan), top = (c.top + dy).coerceIn(0f, c.bottom - minSpan))
                                                ProCropHandle.TR -> c.copy(right = (c.right + dx).coerceIn(c.left + minSpan, 1f), top = (c.top + dy).coerceIn(0f, c.bottom - minSpan))
                                                ProCropHandle.BL -> c.copy(left = (c.left + dx).coerceIn(0f, c.right - minSpan), bottom = (c.bottom + dy).coerceIn(c.top + minSpan, 1f))
                                                ProCropHandle.BR -> c.copy(right = (c.right + dx).coerceIn(c.left + minSpan, 1f), bottom = (c.bottom + dy).coerceIn(c.top + minSpan, 1f))
                                                ProCropHandle.NONE -> c
                                            }
                                            latestOnUpdate(cfg.copy(freeformCrop = next))
                                        }
                                        2 -> {
                                            val bb = cfg.blurBox
                                            val maxX = (1f - bb.w).coerceAtLeast(0.05f)
                                            val maxY = (1f - bb.h).coerceAtLeast(0.05f)
                                            val nextBb = if (latestBlurEndMode && bb.keyframeEnabled) {
                                                bb.copy(
                                                    endX = (bb.endX + dx).coerceIn(0f, maxX),
                                                    endY = (bb.endY + dy).coerceIn(0f, maxY)
                                                )
                                            } else {
                                                bb.copy(
                                                    x = (bb.x + dx).coerceIn(0f, maxX),
                                                    y = (bb.y + dy).coerceIn(0f, maxY)
                                                )
                                            }
                                            latestOnUpdate(cfg.copy(blurBox = nextBb))
                                        }
                                        3 -> {
                                            val nx = (cfg.watermarkPosX + dx).coerceIn(0.02f, 0.98f)
                                            val ny = (cfg.watermarkPosY + dy).coerceIn(0.02f, 0.98f)
                                            latestOnUpdate(cfg.copy(watermarkPosX = nx, watermarkPosY = ny))
                                        }
                                    }
                                }
                            )
                        }

                    Box(modifier = stageModifier, contentAlignment = Alignment.Center) {
                        val boxW = stageSize.width.coerceAtLeast(1)
                        val boxH = stageSize.height.coerceAtLeast(1)

                        if (previewExo != null) {
                            AndroidView(
                                factory = { ctx ->
                                    TextureView(ctx).apply {
                                        layoutParams = FrameLayout.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.MATCH_PARENT
                                        )
                                        previewExo.setVideoTextureView(this)
                                    }
                                },
                                update = { tv -> previewExo.setVideoTextureView(tv) },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .alpha(if (isPreviewPlaying) 1f else 0f)
                                    .graphicsLayer {
                                        rotationZ = config.rotation.degrees.toFloat()
                                        scaleX = if (config.flipHorizontal) -1f else 1f
                                        scaleY = if (config.flipVertical) -1f else 1f
                                    }
                            )
                        }

                        if (!isPreviewPlaying && primaryVideo.thumbnail != null) {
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
                        }

                        if (activeTab == 0 && config.vignette) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Brush.radialGradient(colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.58f))))
                            )
                        }

                        if (activeTab == 0 && config.aspectCrop != AspectCropPreset.NONE && !config.freeformCrop.isActive) {
                            val targetRatio = config.aspectCrop.ratio ?: srcAspect
                            val cropRect = if (srcAspect > targetRatio) {
                                val wf = (targetRatio / srcAspect).coerceIn(0.15f, 1f)
                                val m = (1f - wf) / 2f
                                FreeformCropRect(m, 0f, 1f - m, 1f)
                            } else {
                                val hf = (srcAspect / targetRatio).coerceIn(0.15f, 1f)
                                val m = (1f - hf) / 2f
                                FreeformCropRect(0f, m, 1f, 1f - m)
                            }
                            val frameCol = if (config.blurBackgroundFit) colors.success else colors.accent
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val l = size.width * cropRect.left
                                val t = size.height * cropRect.top
                                val r = size.width * cropRect.right
                                val b = size.height * cropRect.bottom
                                val mask = Color.Black.copy(alpha = 0.52f)
                                drawRect(mask, Offset(0f, 0f), Size(size.width, t))
                                drawRect(mask, Offset(0f, b), Size(size.width, size.height - b))
                                drawRect(mask, Offset(0f, t), Size(l, b - t))
                                drawRect(mask, Offset(r, t), Size(size.width - r, b - t))
                                drawRect(frameCol, Offset(l, t), Size(r - l, b - t), style = Stroke(width = 2.dp.toPx()))
                            }
                        }

                        if (showCropOverlay) {
                            val fc = config.freeformCrop
                            val frameColor = colors.success
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val l = size.width * fc.left
                                val t = size.height * fc.top
                                val r = size.width * fc.right
                                val b = size.height * fc.bottom
                                val mask = Color.Black.copy(alpha = 0.55f)
                                drawRect(mask, Offset(0f, 0f), Size(size.width, t))
                                drawRect(mask, Offset(0f, b), Size(size.width, size.height - b))
                                drawRect(mask, Offset(0f, t), Size(l, b - t))
                                drawRect(mask, Offset(r, t), Size(size.width - r, b - t))
                                drawRect(frameColor, Offset(l, t), Size(r - l, b - t), style = Stroke(width = 2.dp.toPx()))
                                val dotR = 5.5.dp.toPx()
                                listOf(Offset(l, t), Offset(r, t), Offset(l, b), Offset(r, b)).forEach { pt ->
                                    drawCircle(Color.White, radius = dotR, center = pt)
                                    drawCircle(frameColor, radius = dotR - 1.5.dp.toPx(), center = pt)
                                }
                            }
                        }

                        if (activeTab == 0 && config.blurBox.enabled) {
                            val bb = config.blurBox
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
                                        .size(with(density) { (boxW * bb.w).toDp() }, with(density) { (boxH * bb.h).toDp() })
                                        .background(Color(0x4422C55E), RoundedCornerShape(4.dp))
                                        .border(1.5.dp, Color(0xFF22C55E), RoundedCornerShape(4.dp)),
                                    contentAlignment = Alignment.Center
                                ) { Text("END", style = MinabMono.bodySmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold), color = Color.White) }
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .offset { IntOffset((boxW * bb.x).roundToInt(), (boxH * bb.y).roundToInt()) }
                                    .size(with(density) { (boxW * bb.w).toDp() }, with(density) { (boxH * bb.h).toDp() })
                                    .background(Color.White.copy(alpha = 0.28f), RoundedCornerShape(4.dp))
                                    .border(1.5.dp, colors.accent, RoundedCornerShape(4.dp)),
                                contentAlignment = Alignment.Center
                            ) { Text(if (bb.keyframeEnabled) "START" else "BLUR", style = MinabMono.bodySmall.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold), color = Color.White) }
                        }

                        if (activeTab == 0 && hasWatermark) {
                            val previewFontFamily = when (config.watermarkFont) {
                                WatermarkFont.MODERN -> FontFamily.SansSerif
                                WatermarkFont.CLASSIC -> FontFamily.Serif
                                WatermarkFont.MONO -> FontFamily.Monospace
                                WatermarkFont.EDITORIAL -> FontFamily.Serif
                                WatermarkFont.PERSIAN -> FontFamily.SansSerif
                            }
                            val previewFontStyle = if (config.watermarkFont == WatermarkFont.EDITORIAL) FontStyle.Italic else FontStyle.Normal
                            Row(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .offset {
                                        IntOffset(
                                            ((boxW - 76).coerceAtLeast(4) * config.watermarkPosX).roundToInt(),
                                            ((boxH - 28).coerceAtLeast(4) * config.watermarkPosY).roundToInt()
                                        )
                                    }
                                    .alpha(config.watermarkOpacity.coerceIn(0.25f, 1f)),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                wmLogoBitmap?.let { logo ->
                                    Image(logo.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.size(26.dp).clip(RoundedCornerShape(3.dp)))
                                }
                                if (config.watermarkText.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = Color.Black.copy(alpha = 0.48f),
                                        border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.5f))
                                    ) {
                                        Text(
                                            text = config.watermarkText,
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = previewFontFamily, fontStyle = previewFontStyle, fontWeight = FontWeight.Bold),
                                            color = Color.White,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Real-time Fade In / Out black curtain during playback!
                        if (previewFadeBlackAlpha > 0.01f) {
                            Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = previewFadeBlackAlpha)))
                        }
                    }
                }

                // Compact Live Transport Bar + Scoped Tab Reset Button right under Preview!
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (previewExo != null) {
                        Surface(
                            shape = CircleShape,
                            color = colors.accent,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .clickable {
                                    if (isPreviewPlaying) {
                                        previewExo.pause()
                                        isPreviewPlaying = false
                                    } else {
                                        previewExo.play()
                                        isPreviewPlaying = true
                                    }
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isPreviewPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                        Slider(
                            value = previewPosMs.toFloat().coerceIn(0f, previewDurMs.coerceAtLeast(1000L).toFloat()),
                            valueRange = 0f..previewDurMs.coerceAtLeast(1000L).toFloat(),
                            onValueChange = { pos -> isSeekingPreview = true; previewPosMs = pos.toLong() },
                            onValueChangeFinished = { previewExo.seekTo(previewPosMs); isSeekingPreview = false },
                            colors = SliderDefaults.colors(thumbColor = colors.accent, activeTrackColor = colors.accent),
                            modifier = Modifier.weight(1f).height(26.dp)
                        )
                        Text(
                            text = ltrIsolate("${formatClockMs(previewPosMs)}/${formatClockMs(previewDurMs)}"),
                            style = MinabMono.bodySmall.copy(fontSize = 9.sp),
                            color = colors.inkSecondary
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }

                // Items #4 & #15: Scoped Tab Reset Button directly below Preview!
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    val resetLabel = if (activeTab == 0) help.resetEditTabBtn else help.resetAudioTabBtn
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = colors.danger.copy(alpha = 0.08f),
                        border = BorderStroke(0.75.dp, colors.danger.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                pendingResetAction = resetLabel to {
                                    if (activeTab == 0) resetEditTabOnly() else resetAudioTabOnly()
                                }
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = colors.danger, modifier = Modifier.size(13.dp))
                            Text(resetLabel, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold), color = colors.danger)
                        }
                    }
                }
            }
            HorizontalDivider(color = colors.border)
        }

        // Scrollable Tab Body
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = MinabSpace.Lg, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (activeTab) {
                0 -> {
                    // ==================== TAB 0: EDIT & FILTERS ====================
                    // Item #5: Clean organized Output / Edit Mode card (2-column grid)
                    ProSectionCard(
                        title = strings.outputModeLabel,
                        onReset = { pendingResetAction = strings.outputModeLabel to { onUpdateConfig(config.copy(outputMode = OutputMode.COMPRESS_VIDEO)) } }
                    ) {
                        val modes = listOf(
                            OutputMode.COMPRESS_VIDEO,
                            OutputMode.LOSSLESS_REMUX,
                            OutputMode.LOSSLESS_TRIM,
                            OutputMode.EXTRACT_AUDIO_MP3,
                            OutputMode.EXPORT_GIF,
                            OutputMode.EXPORT_WEBP
                        ).let { if (videoCount > 1) it + OutputMode.MERGE_VIDEOS else it }
                        modes.chunked(2).forEach { rowModes ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                rowModes.forEach { mode ->
                                    TactileChip(
                                        text = strings.outputModeNames[mode] ?: mode.name,
                                        selected = config.outputMode == mode,
                                        onClick = { onUpdateConfig(config.copy(outputMode = mode)) },
                                        modifier = Modifier.weight(1f),
                                        height = 32.dp
                                    )
                                }
                                if (rowModes.size == 1) Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }

                    // Item #7: Playback Speed (uses main pinned playable preview above — NO duplicate video player!)
                    val origClipMs = ((config.trimEndMs ?: primaryVideo.durationMs) - config.trimStartMs).coerceAtLeast(1000L)
                    val newDurMs = (origClipMs / config.speedMultiplier.coerceIn(0.5f, 4f)).toLong()
                    ProSectionCard(
                        title = "${strings.speedMultLabel}  (${formatClockMs(origClipMs)} → ${formatClockMs(newDurMs)})",
                        onReset = { pendingResetAction = strings.speedMultLabel to { onUpdateConfig(config.copy(speedMultiplier = 1f)) } }
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(shape = CircleShape, color = colors.surfaceSubtle, modifier = Modifier.size(30.dp).clip(CircleShape).clickable {
                                val next = ((config.speedMultiplier - 0.1f) * 20f).roundToInt() / 20f
                                onUpdateConfig(config.copy(speedMultiplier = next.coerceIn(0.5f, 4f)))
                            }) { Box(contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Remove, null, tint = colors.ink, modifier = Modifier.size(15.dp)) } }
                            Slider(
                                value = config.speedMultiplier,
                                valueRange = 0.5f..4.0f,
                                onValueChange = { raw -> onUpdateConfig(config.copy(speedMultiplier = ((raw * 20f).roundToInt() / 20f).coerceIn(0.5f, 4f))) },
                                colors = SliderDefaults.colors(thumbColor = colors.accent, activeTrackColor = colors.accent),
                                modifier = Modifier.weight(1f)
                            )
                            Surface(shape = CircleShape, color = colors.surfaceSubtle, modifier = Modifier.size(30.dp).clip(CircleShape).clickable {
                                val next = ((config.speedMultiplier + 0.1f) * 20f).roundToInt() / 20f
                                onUpdateConfig(config.copy(speedMultiplier = next.coerceIn(0.5f, 4f)))
                            }) { Box(contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Add, null, tint = colors.ink, modifier = Modifier.size(15.dp)) } }
                            Text(ltrIsolate(String.format(Locale.US, "%.2f×", config.speedMultiplier)), style = MinabMono.bodySmall.copy(fontWeight = FontWeight.Bold), color = colors.accent)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(0.5f to "0.5×", 1.0f to "1×", 1.1f to "1.1×", 1.25f to "1.25×", 1.5f to "1.5×", 2.0f to "2×").forEach { (spd, lbl) ->
                                TactileChip(ltrIsolate(lbl), abs(config.speedMultiplier - spd) < 0.03f, { onUpdateConfig(config.copy(speedMultiplier = spd)) }, Modifier.weight(1f), height = 28.dp)
                            }
                        }
                    }

                    // Aspect Crop Card
                    ProSectionCard(
                        title = strings.aspectCropLabel,
                        onReset = { pendingResetAction = strings.aspectCropLabel to { onUpdateConfig(config.copy(aspectCrop = AspectCropPreset.NONE, blurBackgroundFit = false)) } }
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            AspectCropPreset.entries.forEach { aspect ->
                                TactileChip(ltrIsolate(aspect.label), config.aspectCrop == aspect, { onUpdateConfig(config.copy(aspectCrop = aspect)) }, Modifier.weight(1f), height = 30.dp)
                            }
                        }
                        if (config.aspectCrop != AspectCropPreset.NONE) {
                            EditorialSegmentedControl(
                                options = listOf(SegmentOption(false, strings.v3.aspectModeCrop), SegmentOption(true, strings.v3.aspectModeBlurFill)),
                                selected = config.blurBackgroundFit,
                                onSelect = { onUpdateConfig(config.copy(blurBackgroundFit = it)) },
                                useAccentFill = true, height = 32.dp, compact = true
                            )
                        }
                    }

                    // Item #8: Freeform Manual Crop (Interactive on Preview + Compact 2×2 Sliders + Confirm Reset)
                    ProSectionCard(
                        title = strings.v3.freeformCropLabel,
                        onReset = {
                            pendingResetAction = strings.v3.freeformCropLabel to {
                                onUpdateConfig(config.copy(freeformCrop = FreeformCropRect()))
                                editFreeformCrop = false
                            }
                        }
                    ) {
                        SheetSwitchRow(strings.v3.freeformCropLabel, editFreeformCrop || config.freeformCrop.isActive) { on ->
                            editFreeformCrop = on
                            if (!on) onUpdateConfig(config.copy(freeformCrop = FreeformCropRect()))
                        }
                        if (editFreeformCrop || config.freeformCrop.isActive) {
                            Text(strings.v3.dragCropHint, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = colors.inkMuted)
                            val fc = config.freeformCrop
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                CompactFilterSlider(strings.v3.cropLeftLabel, "${(fc.left * 100).roundToInt()}%", fc.left, 0f..(fc.right - 0.15f).coerceAtLeast(0.05f), Modifier.weight(1f)) {
                                    onUpdateConfig(config.copy(freeformCrop = fc.copy(left = it)))
                                }
                                CompactFilterSlider(strings.v3.cropRightLabel, "${(fc.right * 100).roundToInt()}%", fc.right, (fc.left + 0.15f).coerceAtMost(0.95f)..1f, Modifier.weight(1f)) {
                                    onUpdateConfig(config.copy(freeformCrop = fc.copy(right = it)))
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                CompactFilterSlider(strings.v3.cropTopLabel, "${(fc.top * 100).roundToInt()}%", fc.top, 0f..(fc.bottom - 0.15f).coerceAtLeast(0.05f), Modifier.weight(1f)) {
                                    onUpdateConfig(config.copy(freeformCrop = fc.copy(top = it)))
                                }
                                CompactFilterSlider(strings.v3.cropBottomLabel, "${(fc.bottom * 100).roundToInt()}%", fc.bottom, (fc.top + 0.15f).coerceAtMost(0.95f)..1f, Modifier.weight(1f)) {
                                    onUpdateConfig(config.copy(freeformCrop = fc.copy(bottom = it)))
                                }
                            }
                        }
                    }

                    // Item #9: Blur Area / Privacy Box (Smooth drag + Compact W×H Row + Help Icon + Reset)
                    ProSectionCard(
                        title = strings.v3.blurAreaLabel,
                        onHelp = { activeHelp = strings.v3.blurAreaLabel to help.blurAreaHelp },
                        onReset = { pendingResetAction = strings.v3.blurAreaLabel to { onUpdateConfig(config.copy(blurBox = BlurBoxConfig())) } }
                    ) {
                        SheetSwitchRow(strings.v3.blurAreaLabel, config.blurBox.enabled) { on ->
                            onUpdateConfig(config.copy(blurBox = config.blurBox.copy(enabled = on)))
                        }
                        if (config.blurBox.enabled) {
                            val bb = config.blurBox
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                CompactFilterSlider("Width", "${(bb.w * 100).roundToInt()}%", bb.w, 0.10f..0.75f, Modifier.weight(1f)) {
                                    onUpdateConfig(config.copy(blurBox = bb.copy(w = it, x = bb.x.coerceAtMost(1f - it), endX = bb.endX.coerceAtMost(1f - it))))
                                }
                                CompactFilterSlider("Height", "${(bb.h * 100).roundToInt()}%", bb.h, 0.10f..0.75f, Modifier.weight(1f)) {
                                    onUpdateConfig(config.copy(blurBox = bb.copy(h = it, y = bb.y.coerceAtMost(1f - it), endY = bb.endY.coerceAtMost(1f - it))))
                                }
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
                                    options = listOf(SegmentOption(false, strings.v3.blurStartLabel), SegmentOption(true, strings.v3.blurEndLabel)),
                                    selected = blurDragEndMode, onSelect = { blurDragEndMode = it },
                                    useAccentFill = true, height = 30.dp, compact = true
                                )
                            }
                        }
                    }

                    // Transform, Rotate & Flip
                    ProSectionCard(
                        title = strings.rotateLabel,
                        onReset = {
                            pendingResetAction = strings.rotateLabel to {
                                onUpdateConfig(config.copy(rotation = VideoRotation.R0, flipHorizontal = false, flipVertical = false, autoCrop = true, stabilizeVideo = false))
                            }
                        }
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            VideoRotation.entries.forEach { rot ->
                                TactileChip(ltrIsolate("${rot.degrees}°"), config.rotation == rot, { onUpdateConfig(config.copy(rotation = rot)) }, Modifier.weight(1f), height = 30.dp)
                            }
                        }
                        SheetSwitchRow(strings.flipLabel, config.flipHorizontal) { onUpdateConfig(config.copy(flipHorizontal = it)) }
                        SheetSwitchRow(strings.v3.flipVerticalLabel, config.flipVertical) { onUpdateConfig(config.copy(flipVertical = it)) }
                        SheetSwitchRowWithHelp(strings.autoCropLabel, config.autoCrop, { activeHelp = strings.autoCropLabel to help.autoCropHelp }) { onUpdateConfig(config.copy(autoCrop = it)) }
                        SheetSwitchRowWithHelp(strings.v3.stabilizeVideoLabel, config.stabilizeVideo, { activeHelp = strings.v3.stabilizeVideoLabel to help.stabilizeHelp }) { onUpdateConfig(config.copy(stabilizeVideo = it)) }
                    }

                    // Filters, Fade & Denoise (ALL with Help `i` icons!)
                    ProSectionCard(
                        title = strings.denoiseLabel,
                        onReset = {
                            pendingResetAction = strings.denoiseLabel to {
                                onUpdateConfig(config.copy(vignette = false, fadeInOutSec = 0f, denoise = DenoiseLevel.OFF, sharpen = false, deinterlace = false, grayscale = false, hdrToSdr = false))
                            }
                        }
                    ) {
                        SheetSwitchRowWithHelp(strings.v3.vignetteLabel, config.vignette, { activeHelp = strings.v3.vignetteLabel to help.vignetteHelp }) { onUpdateConfig(config.copy(vignette = it)) }
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(strings.v3.fadeInOutLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                            ProHelpIcon { activeHelp = strings.v3.fadeInOutLabel to help.fadeHelp }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            listOf(0f to "Off", 0.5f to "0.5s", 1.0f to "1.0s", 2.0f to "2.0s").forEach { (sec, lbl) ->
                                TactileChip(ltrIsolate(lbl), abs(config.fadeInOutSec - sec) < 0.05f, { onUpdateConfig(config.copy(fadeInOutSec = sec)) }, Modifier.weight(1f), height = 28.dp)
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(strings.denoiseLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                            ProHelpIcon { activeHelp = strings.denoiseLabel to help.denoiseHelp }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            DenoiseLevel.entries.forEach { dn ->
                                TactileChip(strings.denoiseNames[dn] ?: dn.name, config.denoise == dn, { onUpdateConfig(config.copy(denoise = dn)) }, Modifier.weight(1f), height = 28.dp)
                            }
                        }
                        SheetSwitchRowWithHelp(strings.sharpenLabel, config.sharpen, { activeHelp = strings.sharpenLabel to help.sharpenHelp }) { onUpdateConfig(config.copy(sharpen = it)) }
                        SheetSwitchRowWithHelp(strings.deinterlaceLabel, config.deinterlace, { activeHelp = strings.deinterlaceLabel to help.deinterlaceHelp }) { onUpdateConfig(config.copy(deinterlace = it)) }
                        SheetSwitchRow(strings.grayscaleLabel, config.grayscale) { onUpdateConfig(config.copy(grayscale = it)) }
                        SheetSwitchRowWithHelp(strings.hdrToSdrLabel, config.hdrToSdr, { activeHelp = strings.hdrToSdrLabel to help.hdrToSdrHelp }) { onUpdateConfig(config.copy(hdrToSdr = it)) }
                    }

                    // Color & Tone Card
                    ProSectionCard(
                        title = strings.colorPreviewLabel,
                        onReset = {
                            pendingResetAction = strings.colorPreviewLabel to {
                                onUpdateConfig(config.copy(colorPreset = ColorFilterPreset.NONE, brightness = 0f, contrast = 1f, saturation = 1f))
                            }
                        }
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            ColorFilterPreset.entries.forEach { cp ->
                                TactileChip(cp.label, config.colorPreset == cp, { onUpdateConfig(config.copy(colorPreset = cp)) }, Modifier.weight(1f), height = 28.dp)
                            }
                        }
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

                    // Item #12: Watermark Card (Smooth drag + real logo preview + scrollable font chips + Reset)
                    ProSectionCard(
                        title = strings.watermarkLabel,
                        onReset = {
                            pendingResetAction = strings.watermarkLabel to {
                                onUpdateConfig(config.copy(watermarkText = "", watermarkImageUriString = null, watermarkOpacity = 0.75f, watermarkPosition = WatermarkPosition.BOTTOM_RIGHT, watermarkPosX = 0.85f, watermarkPosY = 0.88f))
                            }
                        }
                    ) {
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
                            Text(strings.watermarkDragHint, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = colors.inkMuted)
                            if (config.watermarkText.isNotBlank()) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), contentPadding = PaddingValues(end = 4.dp)) {
                                    items(WatermarkFont.entries) { wf ->
                                        TactileChip(wf.label, config.watermarkFont == wf, { onUpdateConfig(config.copy(watermarkFont = wf)) }, height = 30.dp)
                                    }
                                }
                            }
                            CompactFilterSlider("Opacity", "${(config.watermarkOpacity * 100f).roundToInt()}%", config.watermarkOpacity, 0.2f..1.0f) {
                                onUpdateConfig(config.copy(watermarkOpacity = it))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                WatermarkPosition.entries.forEach { pos ->
                                    val isNear = abs(config.watermarkPosX - pos.normX) < 0.06f && abs(config.watermarkPosY - pos.normY) < 0.06f
                                    TactileChip(pos.label, isNear, { onUpdateConfig(config.copy(watermarkPosition = pos, watermarkPosX = pos.normX, watermarkPosY = pos.normY)) }, Modifier.weight(1f), height = 28.dp)
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // ==================== TAB 1: AUDIO & OUT ====================
                    ProSectionCard(
                        title = strings.audioLabel,
                        onReset = {
                            pendingResetAction = strings.audioLabel to {
                                onUpdateConfig(config.copy(audioMode = HandBrakeCommandBuilder.recommendedAudioMode(primaryVideo), audioCodec = AudioCodecChoice.AAC, audioSampleRate = AudioSampleRate.AUTO, audioTrackIndex = 0, audioMono = false, audioNormalize = false, audioDenoise = false))
                            }
                        }
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(AudioMode.COPY to "Orig", AudioMode.AAC_64 to "64k", AudioMode.AAC_96 to "96k", AudioMode.AAC_128 to "128k", AudioMode.AAC_192 to "192k").forEach { (mode, lbl) ->
                                val allowed = HandBrakeCommandBuilder.isAudioBitrateAllowed(mode, primaryVideo.audioBitrateKbps)
                                val isSel = config.audioMode == mode
                                Surface(
                                    shape = RoundedCornerShape(MinabRadius.Control),
                                    color = if (isSel) colors.accent else colors.surface,
                                    border = BorderStroke(1.dp, if (isSel) colors.accent else colors.border),
                                    modifier = Modifier.weight(1f).height(32.dp).alpha(if (allowed) 1f else 0.42f).clip(RoundedCornerShape(MinabRadius.Control)).clickable {
                                        if (allowed) { audioSheetWarn = null; onUpdateConfig(config.copy(audioMode = mode)) } else audioSheetWarn = strings.audioUpscaleBlockedMsg
                                    }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(ltrIsolate(lbl), style = MinabMono.bodySmall.copy(fontSize = 10.5.sp, fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium), color = if (isSel) Color.White else colors.ink, maxLines = 1)
                                    }
                                }
                            }
                        }
                        TactileChip(strings.audioLabelMap[AudioMode.MUTE] ?: "Mute", config.audioMode == AudioMode.MUTE, { onUpdateConfig(config.copy(audioMode = AudioMode.MUTE)) }, Modifier.fillMaxWidth(), height = 32.dp)
                        if (!audioSheetWarn.isNullOrBlank()) Text(audioSheetWarn.orEmpty(), style = MaterialTheme.typography.labelSmall, color = colors.warning)

                        Text(strings.audioCodecLabel, style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AudioCodecChoice.entries.forEach { ac ->
                                TactileChip(ac.label, config.audioCodec == ac, { onUpdateConfig(config.copy(audioCodec = ac)) }, Modifier.weight(1f), height = 30.dp)
                            }
                        }

                        Text(strings.audioSampleRateLabel, style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(AudioSampleRate.AUTO to "Auto", AudioSampleRate.HZ_22050 to "22k", AudioSampleRate.HZ_32000 to "32k", AudioSampleRate.HZ_44100 to "44.1k", AudioSampleRate.HZ_48000 to "48k").forEach { (sr, lbl) ->
                                val allowed = HandBrakeCommandBuilder.isSampleRateAllowed(sr, primaryVideo.audioSampleRateHz)
                                val isSel = config.audioSampleRate == sr
                                Surface(
                                    shape = RoundedCornerShape(MinabRadius.Control),
                                    color = if (isSel) colors.accent else colors.surface,
                                    border = BorderStroke(1.dp, if (isSel) colors.accent else colors.border),
                                    modifier = Modifier.weight(1f).height(30.dp).alpha(if (allowed) 1f else 0.42f).clip(RoundedCornerShape(MinabRadius.Control)).clickable {
                                        if (allowed) { sampleRateWarn = null; onUpdateConfig(config.copy(audioSampleRate = sr)) } else sampleRateWarn = strings.sampleRateBlockedMsg
                                    }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(ltrIsolate(lbl), style = MinabMono.bodySmall.copy(fontSize = 10.sp, fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium), color = if (isSel) Color.White else colors.ink, maxLines = 1)
                                    }
                                }
                            }
                        }
                        if (!sampleRateWarn.isNullOrBlank()) Text(sampleRateWarn.orEmpty(), style = MaterialTheme.typography.labelSmall, color = colors.warning)

                        if (primaryVideo.audioTrackCount > 1) {
                            Text(strings.audioTrackLabel, style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                for (i in 0 until primaryVideo.audioTrackCount.coerceAtMost(4)) {
                                    TactileChip(ltrIsolate("#${i + 1}"), config.audioTrackIndex == i, { onUpdateConfig(config.copy(audioTrackIndex = i)) }, Modifier.weight(1f), height = 30.dp)
                                }
                            }
                        }

                        HorizontalDivider(color = colors.border.copy(alpha = 0.6f))
                        SheetSwitchRowWithHelp(strings.audioMonoLabel, config.audioMono, { activeHelp = strings.audioMonoLabel to help.audioMonoHelp }) { onUpdateConfig(config.copy(audioMono = it)) }
                        SheetSwitchRowWithHelp(strings.audioNormalizeLabel, config.audioNormalize, { activeHelp = strings.audioNormalizeLabel to help.audioNormalizeHelp }) { onUpdateConfig(config.copy(audioNormalize = it)) }
                        SheetSwitchRowWithHelp(strings.v3.audioDenoiseLabel, config.audioDenoise, { activeHelp = strings.v3.audioDenoiseLabel to help.audioDenoiseHelp }) { onUpdateConfig(config.copy(audioDenoise = it)) }
                    }

                    // Audio Track & Dubbing Card (Item 9: Mute, Replace, Mix, or Dual Language Track)
                    ProSectionCard(
                        title = strings.v3.v38.toolAudioTrackEditTitle,
                        onReset = {
                            pendingResetAction = strings.v3.v38.toolAudioTrackEditTitle to {
                                onUpdateConfig(
                                    config.copy(
                                        audioMode = HandBrakeCommandBuilder.recommendedAudioMode(primaryVideo),
                                        customAudioUriString = null,
                                        customAudioName = "",
                                        customAudioReplace = true,
                                        customAudioMode = CustomAudioTrackMode.REPLACE,
                                        customAudioOriginalTitle = "Original",
                                        customAudioAddedTitle = "Dub",
                                        originalAudioVolume = 0.55f,
                                        musicAudioVolume = 0.85f
                                    )
                                )
                            }
                        }
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            TactileChip(
                                text = strings.v3.v38.audioTrackModeMute,
                                selected = config.audioMode == AudioMode.MUTE,
                                onClick = {
                                    onUpdateConfig(
                                        config.copy(
                                            audioMode = if (config.audioMode == AudioMode.MUTE) HandBrakeCommandBuilder.recommendedAudioMode(primaryVideo) else AudioMode.MUTE
                                        )
                                    )
                                },
                                height = 30.dp
                            )
                            TactileChip(
                                text = if (config.customAudioUriString.isNullOrBlank()) strings.v3.pickMusicBtn else config.customAudioName.ifBlank { "Audio Selected" },
                                selected = !config.customAudioUriString.isNullOrBlank() && config.audioMode != AudioMode.MUTE,
                                onClick = onPickCustomAudio,
                                modifier = Modifier.weight(1f),
                                height = 30.dp
                            )
                            if (!config.customAudioUriString.isNullOrBlank()) {
                                TactileChip(strings.watermarkClear, false, { onUpdateConfig(config.copy(customAudioUriString = null, customAudioName = "")) }, height = 30.dp)
                            }
                        }
                        if (!config.customAudioUriString.isNullOrBlank() && config.audioMode != AudioMode.MUTE) {
                            EditorialSegmentedControl(
                                options = listOf(
                                    SegmentOption(CustomAudioTrackMode.REPLACE, strings.v3.v38.audioTrackModeReplace),
                                    SegmentOption(CustomAudioTrackMode.MIX, strings.v3.v38.audioTrackModeMix),
                                    SegmentOption(CustomAudioTrackMode.DUAL_TRACK, strings.v3.v38.audioTrackModeDual)
                                ),
                                selected = config.customAudioMode,
                                onSelect = { mode ->
                                    onUpdateConfig(
                                        config.copy(
                                            customAudioMode = mode,
                                            customAudioReplace = mode == CustomAudioTrackMode.REPLACE
                                        )
                                    )
                                },
                                useAccentFill = true,
                                height = 32.dp,
                                compact = true
                            )
                            when (config.customAudioMode) {
                                CustomAudioTrackMode.MIX -> {
                                    CompactFilterSlider(strings.v3.origVolLabel, "${(config.originalAudioVolume * 100).roundToInt()}%", config.originalAudioVolume, 0f..1.5f) {
                                        onUpdateConfig(config.copy(originalAudioVolume = it))
                                    }
                                    CompactFilterSlider(strings.v3.musicVolLabel, "${(config.musicAudioVolume * 100).roundToInt()}%", config.musicAudioVolume, 0.1f..1.5f) {
                                        onUpdateConfig(config.copy(musicAudioVolume = it))
                                    }
                                }
                                CustomAudioTrackMode.DUAL_TRACK -> {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedTextField(
                                            value = config.customAudioOriginalTitle,
                                            onValueChange = { onUpdateConfig(config.copy(customAudioOriginalTitle = it.take(24))) },
                                            label = { Text(strings.v3.v38.dualTrackOrigTagLabel) },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = config.customAudioAddedTitle,
                                            onValueChange = { onUpdateConfig(config.copy(customAudioAddedTitle = it.take(24))) },
                                            label = { Text(strings.v3.v38.dualTrackAddedTagLabel) },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Text(strings.v3.v38.dualTrackLosslessNote, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = colors.success)
                                }
                                CustomAudioTrackMode.REPLACE -> {
                                    CompactFilterSlider(strings.v3.musicVolLabel, "${(config.musicAudioVolume * 100).roundToInt()}%", config.musicAudioVolume, 0.1f..1.5f) {
                                        onUpdateConfig(config.copy(musicAudioVolume = it))
                                    }
                                }
                            }
                        }
                    }

                    // Subtitles & Metadata Card
                    ProSectionCard(
                        title = strings.subtitleLabel,
                        onReset = {
                            pendingResetAction = strings.subtitleLabel to {
                                onUpdateConfig(config.copy(subtitleMode = SubtitleMode.COPY, externalSrtUriString = null, keepChapters = true, stripMetadata = false, fastStart = true))
                            }
                        }
                    ) {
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
                                    previewExo?.pause(); isPreviewPlaying = false
                                    onCompressNow()
                                },
                                modifier = Modifier.fillMaxWidth(), height = 36.dp
                            )
                        }
                        HorizontalDivider(color = colors.border.copy(alpha = 0.6f))
                        SheetSwitchRowWithHelp(strings.keepChaptersLabel, config.keepChapters, { activeHelp = strings.keepChaptersLabel to help.keepChaptersHelp }) { onUpdateConfig(config.copy(keepChapters = it)) }
                        SheetSwitchRowWithHelp(strings.stripMetadataLabel, config.stripMetadata, { activeHelp = strings.stripMetadataLabel to help.stripMetadataHelp }) { onUpdateConfig(config.copy(stripMetadata = it)) }
                        SheetSwitchRowWithHelp(
                            label = strings.fastStartLabel,
                            checked = config.fastStart && (config.container == OutputContainer.MP4 || config.container == OutputContainer.MOV),
                            enabled = config.container == OutputContainer.MP4 || config.container == OutputContainer.MOV,
                            onHelp = { activeHelp = strings.fastStartLabel to help.fastStartHelp }
                        ) { onUpdateConfig(config.copy(fastStart = it)) }
                    }
                }

                else -> {
                    // ==================== TAB 2: ENCODER (formerly HandBrake) ====================
                    ProSectionCard(
                        title = strings.engineSection,
                        onHelp = { activeHelp = strings.engineSection to help.engineHelp }
                    ) {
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
                            style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary
                        )
                    }

                    val isTargetSize = config.preset == CompressionPreset.TARGET_SIZE
                    ProSectionCard(
                        title = strings.targetSizeToggle,
                        onHelp = { activeHelp = strings.twoPassLabel to help.twoPassHelp }
                    ) {
                        SheetSwitchRow(strings.targetSizeToggle, isTargetSize) { checked ->
                            onUpdateConfig(config.copy(preset = if (checked) CompressionPreset.TARGET_SIZE else CompressionPreset.BALANCED))
                        }
                        if (isTargetSize) {
                            var targetText by remember(config.targetSizeMb) { mutableStateOf(config.targetSizeMb.toString()) }
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(strings.targetMbLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary, modifier = Modifier.weight(1f))
                                OutlinedTextField(
                                    value = targetText,
                                    onValueChange = { txt ->
                                        val clean = txt.filter { it.isDigit() }.take(4)
                                        targetText = clean
                                        clean.toIntOrNull()?.takeIf { it >= 1 }?.let { mb -> onUpdateConfig(config.copy(targetSizeMb = mb.coerceAtMost(4096))) }
                                    },
                                    singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.width(100.dp)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(10, 25, 50, 100).forEach { mb ->
                                    TactileChip(ltrIsolate("$mb MB"), config.targetSizeMb == mb, { onUpdateConfig(config.copy(targetSizeMb = mb)) }, Modifier.weight(1f))
                                }
                            }
                            Text(strings.targetBitrateHint(estimate.targetVideoBitrateKbps), style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
                            SheetSwitchRowWithHelp(strings.twoPassLabel, config.twoPass, { activeHelp = strings.twoPassLabel to help.twoPassHelp }) { onUpdateConfig(config.copy(twoPass = it)) }
                        }
                    }

                    ProSectionCard(
                        title = strings.speedLabel,
                        onHelp = { activeHelp = strings.speedLabel to help.speedHelp }
                    ) {
                        if (isHw) {
                            Text(strings.hwSpeedManaged, style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                EncoderSpeed.entries.forEach { sp ->
                                    TactileChip(sp.label, config.speed == sp, { onUpdateConfig(config.copy(speed = sp)) }, Modifier.weight(1f), height = 32.dp)
                                }
                            }
                        }
                    }

                    ProSectionCard(
                        title = strings.tuneLabel,
                        onHelp = { activeHelp = strings.tuneLabel to help.tuneHelp }
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(EncoderTune.NONE to "Default", EncoderTune.FILM to "Film", EncoderTune.ANIMATION to "Anim", EncoderTune.GRAIN to "Grain", EncoderTune.FAST_DECODE to "Fast").forEach { (tune, shortLbl) ->
                                TactileChip(shortLbl, config.tune == tune, { onUpdateConfig(config.copy(tune = tune)) }, Modifier.weight(1f), height = 30.dp)
                            }
                        }
                    }

                    if (config.codec == VideoCodec.H264) {
                        ProSectionCard(
                            title = strings.profileLabel,
                            onHelp = { activeHelp = strings.profileLabel to help.profileHelp }
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                EncoderProfile.entries.forEach { prof ->
                                    TactileChip(prof.label, config.encoderProfile == prof, { onUpdateConfig(config.copy(encoderProfile = prof)) }, Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    val dynamicFpsList = remember(primaryVideo.fps) { HandBrakeCommandBuilder.availableFramerates(primaryVideo) }
                    ProSectionCard(title = strings.framerateLabel) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            dynamicFpsList.forEach { fps ->
                                val lbl = if (fps == TargetFramerate.VFR_ORIGINAL) "${strings.fpsLabel[fps] ?: "Source"} (${primaryVideo.fps.roundToInt()})" else strings.fpsLabel[fps] ?: fps.name
                                TactileChip(ltrIsolate(lbl), config.framerate == fps, { onUpdateConfig(config.copy(framerate = fps)) }, Modifier.weight(1f))
                            }
                        }
                        SheetSwitchRowWithHelp(strings.cfrLabel, config.framerateMode == FramerateMode.CFR, { activeHelp = strings.cfrLabel to help.cfrHelp }) { cfr ->
                            onUpdateConfig(config.copy(framerateMode = if (cfr) FramerateMode.CFR else FramerateMode.VFR))
                        }
                        if (config.codec == VideoCodec.H265 || config.codec == VideoCodec.AV1) {
                            SheetSwitchRowWithHelp(strings.tenBitLabel, config.tenBitColor, { activeHelp = strings.tenBitLabel to help.tenBitHelp }) { onUpdateConfig(config.copy(tenBitColor = it)) }
                        }
                    }

                    EditorialSecondaryButton(
                        text = strings.test5sBtn,
                        icon = Icons.Rounded.Preview,
                        textColor = colors.accent,
                        borderColor = colors.accent.copy(alpha = 0.4f),
                        containerColor = colors.accentSoft,
                        onClick = { previewExo?.pause(); isPreviewPlaying = false; onRun5sTest() },
                        modifier = Modifier.fillMaxWidth(), height = 44.dp
                    )

                    Surface(
                        shape = RoundedCornerShape(MinabRadius.Control),
                        color = colors.surfaceSubtle,
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(MinabRadius.Control)).clickable { showEngineCommand = !showEngineCommand }
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(strings.commandPreviewLabel, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = colors.inkSecondary)
                                Icon(if (showEngineCommand) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown, null, tint = colors.inkSecondary, modifier = Modifier.size(18.dp))
                            }
                            AnimatedVisibility(visible = showEngineCommand, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Column {
                                        HorizontalDivider(color = colors.border)
                                        Text(
                                            text = HandBrakeCommandBuilder.formatDisplayCommand(primaryVideo, config),
                                            style = MinabMono.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                            color = colors.accent,
                                            modifier = Modifier.fillMaxWidth().padding(10.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Sticky Live Size Readout + Apply + Compress Bottom Bar
        Surface(color = colors.surface, border = BorderStroke(1.dp, colors.border)) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = MinabSpace.Lg, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(ltrIsolate("${formatMb(estimate.effectiveSourceMb)} → ~${formatMb(estimate.estimatedOutputMb)}"), style = MinabMono.metric, color = colors.ink)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (estimate.savingsPercent > 0) {
                            Surface(shape = RoundedCornerShape(MinabRadius.Micro), color = colors.success.copy(alpha = 0.14f)) {
                                Text(formatPercentDelta(estimate.savingsPercent), style = MinabMono.bodySmall.copy(fontWeight = FontWeight.Bold), color = colors.success, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                            }
                        }
                        Text(ltrIsolate("~${formatEtaDuration(estimate.estimatedTimeSec)}"), style = MinabMono.bodySmall, color = colors.inkSecondary)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EditorialSecondaryButton(
                        text = strings.applyChangesBtn, icon = Icons.Rounded.Check,
                        onClick = { previewExo?.pause(); isPreviewPlaying = false; onApplyAndClose() },
                        modifier = Modifier.weight(0.9f), height = 46.dp
                    )
                    EditorialPrimaryButton(
                        text = strings.startCompression, icon = Icons.Rounded.PlayArrow,
                        accentOverride = if (isHw) colors.hardwareAccent else colors.accent,
                        onClick = { previewExo?.pause(); isPreviewPlaying = false; onCompressNow() },
                        modifier = Modifier.weight(1.3f), height = 46.dp
                    )
                }
            }
        }
    }

    activeHelp?.let { (title, body) ->
        AlertDialog(
            onDismissRequest = { activeHelp = null },
            containerColor = colors.surface,
            title = { Text(title, color = colors.ink, fontWeight = FontWeight.Bold) },
            text = { Text(body, style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary) },
            confirmButton = { TextButton(onClick = { activeHelp = null }) { Text(strings.close, color = colors.accent, fontWeight = FontWeight.Bold) } }
        )
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            containerColor = colors.surface,
            title = { Text(strings.discardChangesTitle, color = colors.ink) },
            text = { Text(strings.discardChangesBody, style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary) },
            confirmButton = { TextButton(onClick = { showDiscardDialog = false; onApplyAndClose() }) { Text(strings.applyChangesBtn, color = colors.accent, fontWeight = FontWeight.Bold) } },
            dismissButton = { TextButton(onClick = { showDiscardDialog = false; onDiscardAndClose() }) { Text(strings.discardChangesBtn, color = colors.danger) } }
        )
    }

    if (showSavePresetDialog) {
        var presetName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSavePresetDialog = false },
            containerColor = colors.surface,
            title = { Text(strings.savePresetTitle, color = colors.ink) },
            text = {
                OutlinedTextField(value = presetName, onValueChange = { presetName = it.take(30) }, placeholder = { Text(strings.presetNameHint) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {
                TextButton(enabled = presetName.isNotBlank(), onClick = { onSaveCustomPreset(presetName.trim()); showSavePresetDialog = false }) {
                    Text(strings.savePresetBtn, color = colors.accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { showSavePresetDialog = false }) { Text(strings.close, color = colors.ink) } }
        )
    }

    pendingResetAction?.let { (label, action) ->
        ConfirmResetDialog(
            title = label,
            body = strings.v3.resetSectionBody,
            confirmLabel = strings.v3.resetConfirmBtn,
            cancelLabel = strings.cancelBtn,
            onDismiss = { pendingResetAction = null },
            onConfirm = { pendingResetAction = null; action() }
        )
    }
}

@Composable
private fun ProSectionCard(
    title: String,
    onHelp: (() -> Unit)? = null,
    onReset: (() -> Unit)? = null,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    val colors = LocalMinabColors.current
    Surface(
        shape = RoundedCornerShape(MinabRadius.Control),
        color = colors.surfaceSubtle.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    if (onHelp != null) ProHelpIcon(onHelp)
                }
                if (onReset != null) {
                    IconButton(onClick = onReset, modifier = Modifier.size(26.dp)) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = colors.danger, modifier = Modifier.size(16.dp))
                    }
                }
            }
            content()
        }
    }
}

@Composable
private fun ProHelpIcon(onClick: () -> Unit) {
    val colors = LocalMinabColors.current
    IconButton(onClick = onClick, modifier = Modifier.size(24.dp)) {
        Icon(Icons.Rounded.Info, contentDescription = null, tint = colors.accent, modifier = Modifier.size(15.dp))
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
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = if (enabled) colors.ink else colors.inkMuted, modifier = Modifier.weight(1f))
        Switch(checked = checked, enabled = enabled, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SheetSwitchRowWithHelp(
    label: String,
    checked: Boolean,
    onHelp: () -> Unit,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LocalMinabColors.current
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = if (enabled) colors.ink else colors.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
            ProHelpIcon(onHelp)
        }
        Switch(checked = checked, enabled = enabled, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun CompactFilterSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    onValueChange: (Float) -> Unit
) {
    val colors = LocalMinabColors.current
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(0.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = colors.inkSecondary)
            Text(ltrIsolate(valueText), style = MinabMono.bodySmall.copy(fontSize = 9.5.sp), color = colors.accent)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            valueRange = range,
            onValueChange = onValueChange,
            colors = SliderDefaults.colors(thumbColor = colors.accent, activeTrackColor = colors.accent, inactiveTrackColor = colors.surface),
            modifier = Modifier.height(26.dp)
        )
    }
}
