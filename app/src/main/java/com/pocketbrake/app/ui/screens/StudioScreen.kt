package com.pocketbrake.app.ui.screens

import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.CallMerge
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import kotlin.math.abs
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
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
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.pocketbrake.app.engine.HandBrakeCommandBuilder
import com.pocketbrake.app.model.AspectCropPreset
import com.pocketbrake.app.model.AudioMode
import com.pocketbrake.app.model.CompressionConfig
import com.pocketbrake.app.model.CompressionEngine
import com.pocketbrake.app.model.CompressionPreset
import com.pocketbrake.app.model.FreeformCropRect
import com.pocketbrake.app.model.MergeLayout
import com.pocketbrake.app.model.OutputContainer
import com.pocketbrake.app.model.OutputMode
import com.pocketbrake.app.model.ResolutionChoice
import com.pocketbrake.app.model.ResolutionTierState
import com.pocketbrake.app.model.SavedUserPreset
import com.pocketbrake.app.model.TargetResolution
import com.pocketbrake.app.model.VideoCodec
import com.pocketbrake.app.model.VideoInfo
import com.pocketbrake.app.ui.components.EditorialPrimaryButton
import com.pocketbrake.app.ui.components.EditorialSegmentedControl
import com.pocketbrake.app.ui.components.EditorialSkeletonBlock
import com.pocketbrake.app.ui.components.FilmstripTrimTimeline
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
import com.pocketbrake.app.ui.theme.MinabMotion
import com.pocketbrake.app.ui.theme.MinabRadius
import com.pocketbrake.app.ui.theme.MinabSpace
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

sealed class Preview5sState {
    data object Hidden : Preview5sState()
    data object Loading : Preview5sState()
    data class Ready(val file: File, val sampleSizeMb: Float) : Preview5sState()
    data class Error(val message: String) : Preview5sState()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioScreen(
    videos: List<VideoInfo>,
    isProbing: Boolean,
    config: CompressionConfig,
    batchIndividualMode: Boolean = false,
    activeVideoIndex: Int = 0,
    perVideoConfigs: Map<Int, CompressionConfig> = emptyMap(),
    savedPresets: List<SavedUserPreset>,
    previewState: Preview5sState,
    onBack: () -> Unit,
    onSetBatchIndividualMode: (Boolean) -> Unit = {},
    onSelectBatchVideoIndex: (Int) -> Unit = {},
    onUpdateConfig: (CompressionConfig) -> Unit,
    onSelectPreset: (CompressionPreset) -> Unit,
    onResetConfig: () -> Unit,
    onSaveCustomPreset: (String) -> Unit,
    onDeleteCustomPreset: (String) -> Unit,
    onPickSrtFile: () -> Unit,
    onPickWatermarkImage: () -> Unit,
    onRun5sTest: () -> Unit,
    onDismiss5sTest: () -> Unit,
    onStartCompression: () -> Unit,
    initialOpenProTab: Int? = null,
    onConsumeInitialProTab: () -> Unit = {},
    onPickCustomAudio: () -> Unit = {},
    onMoveBatchVideo: (Int, Int) -> Unit = { _, _ -> },
    onInspectMediaInfo: () -> Unit = {},
    focusedToolMode: Boolean = false
) {
    val colors = LocalMinabColors.current
    val strings = LocalAppStrings.current
    val safeActiveIdx = activeVideoIndex.coerceIn(0, (videos.size - 1).coerceAtLeast(0))
    val primaryVideo = videos.getOrNull(safeActiveIdx)

    var showTrim by remember(config.outputMode, focusedToolMode) {
        mutableStateOf(
            focusedToolMode && (
                config.outputMode == OutputMode.LOSSLESS_TRIM ||
                    config.outputMode == OutputMode.EXPORT_GIF ||
                    config.outputMode == OutputMode.EXPORT_WEBP
                )
        )
    }
    var showOptionalCompression by remember { mutableStateOf(false) }
    var showProSheet by remember { mutableStateOf(false) }
    var proSheetInitialTab by remember { mutableStateOf(0) }
    var showPresetsMenu by remember { mutableStateOf(false) }
    var speedToggleExpanded by remember(primaryVideo?.uri) { mutableStateOf(abs(config.speedMultiplier - 1f) >= 0.02f) }
    var audioWarnMsg by remember(primaryVideo?.uri) { mutableStateOf<String?>(null) }
    var sheetEntrySnapshot by remember { mutableStateOf<CompressionConfig?>(null) }
    var isInlinePlaying by remember(primaryVideo?.uri) { mutableStateOf(false) }
    var pendingUpscaleResolution by remember { mutableStateOf<TargetResolution?>(null) }
    var showQuickSavePresetDialog by remember { mutableStateOf(false) }

    LaunchedEffect(initialOpenProTab, primaryVideo?.uri) {
        if (initialOpenProTab != null && primaryVideo != null) {
            proSheetInitialTab = initialOpenProTab
            sheetEntrySnapshot = config
            showProSheet = true
            onConsumeInitialProTab()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                IconButton(onClick = {
                    isInlinePlaying = false
                    onBack()
                }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = colors.ink)
                }
                Text(
                    text = if (focusedToolMode) {
                        strings.outputModeNames[config.outputMode] ?: strings.studioTitle
                    } else {
                        primaryVideo?.displayName?.let(::ltrIsolate) ?: strings.studioTitle
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(end = 8.dp)
            ) {
                if (videos.size > 1) {
                    val isMerge = config.outputMode == OutputMode.MERGE_VIDEOS
                    Surface(
                        shape = CircleShape,
                        color = if (isMerge) colors.accent else colors.surfaceSubtle,
                        border = BorderStroke(1.dp, if (isMerge) colors.accent else colors.border),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                onUpdateConfig(
                                    config.copy(outputMode = if (isMerge) OutputMode.COMPRESS_VIDEO else OutputMode.MERGE_VIDEOS)
                                )
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.CallMerge,
                                contentDescription = null,
                                tint = if (isMerge) Color.White else colors.inkSecondary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = strings.queueCountLabel(videos.size),
                                style = MinabMono.bodySmall,
                                color = if (isMerge) Color.White else colors.inkSecondary
                            )
                        }
                    }
                }

                // Item #24: Quick MediaInfo Inspector icon
                if (primaryVideo != null) {
                    IconButton(
                        onClick = {
                            isInlinePlaying = false
                            onInspectMediaInfo()
                        },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = strings.v3.mediaInfoTitle,
                            tint = colors.inkSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Item #14 (Screenshot 44): Top-right minimalist Presets dropdown menu (hidden in focused tool mode)
                if (primaryVideo != null && !focusedToolMode) {
                    Box {
                        Surface(
                            shape = CircleShape,
                            color = colors.accentSoft,
                            border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.42f)),
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { showPresetsMenu = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bookmarks,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = strings.presetsBtnLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.accent
                                )
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = showPresetsMenu,
                            onDismissRequest = { showPresetsMenu = false },
                            modifier = Modifier
                                .background(colors.surface)
                                .widthIn(min = 178.dp, max = 230.dp)
                        ) {
                            listOf(
                                CompressionPreset.SOCIAL to strings.presetSmall,
                                CompressionPreset.BALANCED to strings.presetBalanced,
                                CompressionPreset.ARCHIVE to strings.presetHighQuality
                            ).forEach { (preset, label) ->
                                val isSel = config.preset == preset
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            showPresetsMenu = false
                                            val applied = HandBrakeCommandBuilder.applyPreset(config, preset)
                                            onUpdateConfig(HandBrakeCommandBuilder.clampResolutionForSource(applied, primaryVideo))
                                        }
                                        .background(if (isSel) colors.accentSoft else Color.Transparent)
                                        .padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontSize = 12.5.sp,
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (isSel) colors.accent else colors.ink
                                    )
                                    if (isSel) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.accent, modifier = Modifier.size(15.dp))
                                    }
                                }
                            }

                            if (savedPresets.isNotEmpty()) {
                                HorizontalDivider(color = colors.border, modifier = Modifier.padding(vertical = 2.dp))
                                savedPresets.forEach { custom ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                showPresetsMenu = false
                                                val applied = custom.config.copy(
                                                    trimStartMs = config.trimStartMs,
                                                    trimEndMs = config.trimEndMs
                                                )
                                                onUpdateConfig(HandBrakeCommandBuilder.clampResolutionForSource(applied, primaryVideo))
                                            }
                                            .padding(start = 12.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = custom.name,
                                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                                                color = colors.ink,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = ltrIsolate("${custom.config.codec.label} · RF ${custom.config.rf} · ${strings.resLabel[custom.config.resolution] ?: ""}"),
                                                style = MinabMono.bodySmall.copy(fontSize = 10.sp),
                                                color = colors.inkSecondary,
                                                maxLines = 1
                                            )
                                        }
                                        IconButton(
                                            onClick = { onDeleteCustomPreset(custom.id) },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = colors.danger, modifier = Modifier.size(14.dp))
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = colors.border, modifier = Modifier.padding(vertical = 2.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showPresetsMenu = false
                                        showQuickSavePresetDialog = true
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, tint = colors.accent, modifier = Modifier.size(15.dp))
                                Text(
                                    text = strings.savePresetBtn,
                                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                    color = colors.accent
                                )
                            }
                        }
                    }
                }
            }
        }

        AnimatedContent(
            targetState = isProbing || primaryVideo == null,
            transitionSpec = {
                fadeIn(tween(MinabMotion.STANDARD, easing = MinabMotion.EaseOutExpo))
                    .togetherWith(fadeOut(tween(MinabMotion.FAST)))
            },
            label = "studio_probe_morph",
            modifier = Modifier.weight(1f)
        ) { loading ->
            if (loading || primaryVideo == null) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = MinabSpace.Lg),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    EditorialSkeletonBlock(modifier = Modifier.fillMaxWidth(), height = 186.dp, cornerRadius = 18.dp)
                    EditorialSkeletonBlock(modifier = Modifier.fillMaxWidth(), height = 84.dp)
                    EditorialSkeletonBlock(modifier = Modifier.fillMaxWidth(), height = 52.dp)
                    Text(strings.probingVideo, style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
                }
            } else {
                val estimate = remember(primaryVideo, config) {
                    HandBrakeCommandBuilder.estimate(primaryVideo, config)
                }
                val resolutionChoices = remember(primaryVideo) {
                    HandBrakeCommandBuilder.availableResolutions(primaryVideo)
                }
                val alreadyCompressed = remember(primaryVideo) {
                    HandBrakeCommandBuilder.isLikelyAlreadyCompressed(primaryVideo)
                }
                val isHw = config.engine == CompressionEngine.HARDWARE_MEDIACODEC &&
                    !HandBrakeCommandBuilder.requiresSoftwareEngine(config, primaryVideo)

                val sourceBitrateMbps = if (primaryVideo.bitrateBps > 0L) {
                    String.format(Locale.US, "%.1f Mbps", primaryVideo.bitrateBps / 1_000_000f)
                } else {
                    String.format(Locale.US, "%d kbps", ((primaryVideo.sizeBytes * 8f / primaryVideo.durationSec) / 1000f).roundToInt())
                }
                val afterBitrateStr = if (estimate.targetVideoBitrateKbps >= 1000) {
                    String.format(Locale.US, "~%.1f Mbps", estimate.targetVideoBitrateKbps / 1000f)
                } else {
                    "~${estimate.targetVideoBitrateKbps} kbps"
                }

                Column(modifier = Modifier.fillMaxSize()) {
                    // Item #6: Multi-video Shared vs Per-Video settings toggle + active clip selector
                    if (videos.size > 1 && config.outputMode != OutputMode.MERGE_VIDEOS) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = MinabSpace.Lg)
                                .padding(top = 4.dp, bottom = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            EditorialSegmentedControl(
                                options = listOf(
                                    SegmentOption(false, strings.batchModeShared, null, colors.accent),
                                    SegmentOption(true, strings.batchModeIndividual, null, colors.accent)
                                ),
                                selected = batchIndividualMode,
                                onSelect = { onSetBatchIndividualMode(it) },
                                height = 34.dp,
                                compact = true
                            )
                            AnimatedVisibility(visible = batchIndividualMode) {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    contentPadding = PaddingValues(vertical = 2.dp)
                                ) {
                                    itemsIndexed(videos) { idx, vid ->
                                        val isSel = idx == safeActiveIdx
                                        val vidCfg = perVideoConfigs[idx] ?: config
                                        val resTxt = vidCfg.resolution.shortSidePx?.let { "${it}p" } ?: "Orig"
                                        Surface(
                                            shape = RoundedCornerShape(MinabRadius.Control),
                                            color = if (isSel) colors.accent else colors.surface,
                                            border = BorderStroke(1.dp, if (isSel) colors.accent else colors.border),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(MinabRadius.Control))
                                                .clickable {
                                                    isInlinePlaying = false
                                                    onSelectBatchVideoIndex(idx)
                                                }
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .widthIn(min = 86.dp, max = 148.dp)
                                                    .padding(horizontal = 9.dp, vertical = 5.dp)
                                            ) {
                                                Text(
                                                    text = ltrIsolate("#${idx + 1} ${vid.displayName}"),
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontSize = 10.5.sp,
                                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.SemiBold
                                                    ),
                                                    color = if (isSel) Color.White else colors.ink,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = ltrIsolate("$resTxt · RF ${vidCfg.rf}"),
                                                    style = MinabMono.bodySmall.copy(fontSize = 9.5.sp),
                                                    color = if (isSel) Color.White.copy(alpha = 0.9f) else colors.inkSecondary,
                                                    maxLines = 1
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
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = MinabSpace.Lg, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // 1. Rounded Video Preview Card
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(186.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color(0xFF0A0B0D))
                        ) {
                            if (isInlinePlaying && primaryVideo.uri != null) {
                                val context = LocalContext.current
                                val inlineExo = remember(primaryVideo.uri) {
                                    ExoPlayer.Builder(context).build().apply {
                                        setMediaItem(MediaItem.fromUri(primaryVideo.uri))
                                        repeatMode = ExoPlayer.REPEAT_MODE_ONE
                                        prepare()
                                        playWhenReady = true
                                    }
                                }
                                DisposableEffect(inlineExo) { onDispose { inlineExo.release() } }
                                AndroidView(
                                    factory = { ctx ->
                                        PlayerView(ctx).apply {
                                            player = inlineExo
                                            useController = true
                                            layoutParams = FrameLayout.LayoutParams(
                                                ViewGroup.LayoutParams.MATCH_PARENT,
                                                ViewGroup.LayoutParams.MATCH_PARENT
                                            )
                                        }
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                if (primaryVideo.thumbnail != null) {
                                    Image(
                                        bitmap = primaryVideo.thumbnail.asImageBitmap(),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Movie, contentDescription = null, tint = Color.White.copy(alpha = 0.35f), modifier = Modifier.size(38.dp))
                                    }
                                }

                                if (primaryVideo.uri != null) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color.White.copy(alpha = 0.94f),
                                        shadowElevation = 4.dp,
                                        modifier = Modifier
                                            .align(Alignment.Center)
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .clickable { isInlinePlaying = true }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color(0xFF101216), modifier = Modifier.size(26.dp))
                                        }
                                    }
                                }
                            }

                            // #7 Live Freeform Crop overlay directly on preview in FREEFORM_CROP tool mode
                            if (!isInlinePlaying && config.outputMode == OutputMode.FREEFORM_CROP) {
                                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                                    val pw = constraints.maxWidth
                                    val ph = constraints.maxHeight
                                    val density = LocalDensity.current
                                    val fc = config.freeformCrop
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .offset {
                                                IntOffset((pw * fc.left).roundToInt(), (ph * fc.top).roundToInt())
                                            }
                                            .size(
                                                width = with(density) { (pw * fc.widthFraction).toDp() },
                                                height = with(density) { (ph * fc.heightFraction).toDp() }
                                            )
                                            .border(2.dp, colors.success, RoundedCornerShape(3.dp))
                                    )
                                }
                            }

                            Box(modifier = Modifier.align(Alignment.TopStart).padding(10.dp)) {
                                StudioMonoBadge(ltrIsolate(formatClockMs(primaryVideo.durationMs)))
                            }

                            // Item #4: Structured 3-line labeled micro metadata badge at top-right
                            Surface(
                                shape = RoundedCornerShape(MinabRadius.Control),
                                color = Color.Black.copy(alpha = 0.68f),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(10.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(1.dp)
                                ) {
                                    Text(
                                        text = ltrIsolate("Res: ${primaryVideo.resolutionBadge}"),
                                        style = MinabMono.bodySmall.copy(fontSize = 10.sp, lineHeight = 12.sp),
                                        color = Color.White
                                    )
                                    Text(
                                        text = ltrIsolate("Audio: ${primaryVideo.audioBitrateKbps}k"),
                                        style = MinabMono.bodySmall.copy(fontSize = 10.sp, lineHeight = 12.sp),
                                        color = Color.White.copy(alpha = 0.90f)
                                    )
                                    Text(
                                        text = ltrIsolate("Size: ${formatMb(primaryVideo.sizeMb)}"),
                                        style = MinabMono.bodySmall.copy(fontSize = 10.sp, lineHeight = 12.sp),
                                        color = Color.White.copy(alpha = 0.90f)
                                    )
                                }
                            }

                            val trimActive = showTrim || config.trimStartMs > 0L || config.trimEndMs != null
                            Surface(
                                shape = CircleShape,
                                color = if (trimActive) colors.accent else Color.Black.copy(alpha = 0.65f),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(10.dp)
                                    .clip(CircleShape)
                                    .clickable { showTrim = !showTrim }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.ContentCut, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                    Text(strings.trimLabel, style = MaterialTheme.typography.labelSmall, color = Color.White)
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = showTrim,
                            enter = fadeIn(tween(MinabMotion.MEDIUM)) + expandVertically(),
                            exit = fadeOut(tween(MinabMotion.FAST)) + shrinkVertically()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (config.outputMode == OutputMode.COMPRESS_VIDEO || config.outputMode == OutputMode.LOSSLESS_TRIM) {
                                    EditorialSegmentedControl(
                                        options = listOf(
                                            SegmentOption(false, strings.v3.trimKeepSelection, null, colors.accent),
                                            SegmentOption(true, strings.v3.trimCutMiddle, null, colors.danger)
                                        ),
                                        selected = config.cutMiddle,
                                        onSelect = { cut ->
                                            val nextMode = if (cut && config.outputMode == OutputMode.LOSSLESS_TRIM) {
                                                OutputMode.COMPRESS_VIDEO
                                            } else {
                                                config.outputMode
                                            }
                                            onUpdateConfig(
                                                config.copy(
                                                    cutMiddle = cut,
                                                    outputMode = nextMode,
                                                    rf = if (cut && config.outputMode == OutputMode.LOSSLESS_TRIM) 18 else config.rf,
                                                    resolution = if (cut && config.outputMode == OutputMode.LOSSLESS_TRIM) TargetResolution.ORIGINAL else config.resolution
                                                )
                                            )
                                        },
                                        height = 34.dp,
                                        compact = true
                                    )
                                }
                                FilmstripTrimTimeline(
                                    frames = primaryVideo.filmstripFrames,
                                    totalMs = primaryVideo.durationMs,
                                    trimStartMs = config.trimStartMs,
                                    trimEndMs = config.trimEndMs,
                                    onTrimChanged = { start, end ->
                                        onUpdateConfig(config.copy(trimStartMs = start, trimEndMs = end))
                                    }
                                )
                            }
                        }

                        // #1 Lossless Format Converter (Remux) Card
                        if (config.outputMode == OutputMode.LOSSLESS_REMUX) {
                            Surface(
                                shape = RoundedCornerShape(MinabRadius.Card),
                                color = colors.surface,
                                border = BorderStroke(1.dp, colors.success.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = strings.v3.toolRemuxTitle,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = colors.ink
                                    )
                                    Text(
                                        text = strings.v3.remuxNote,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.success
                                    )
                                    val remuxContainers = listOf(OutputContainer.MP4, OutputContainer.MKV, OutputContainer.MOV)
                                    EditorialSegmentedControl(
                                        options = remuxContainers.map { SegmentOption(it, it.label) },
                                        selected = if (config.container in remuxContainers) config.container else OutputContainer.MP4,
                                        onSelect = { onUpdateConfig(config.copy(container = it)) },
                                        useAccentFill = true,
                                        height = 38.dp
                                    )
                                }
                            }
                        }

                        // #25 Extract Internal Subtitles Card
                        if (config.outputMode == OutputMode.EXTRACT_SUBTITLES) {
                            Surface(
                                shape = RoundedCornerShape(MinabRadius.Card),
                                color = colors.surface,
                                border = BorderStroke(1.dp, if (primaryVideo.subtitleTrackCount > 0) colors.accent.copy(alpha = 0.45f) else colors.warning.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = strings.v3.toolExtractSubTitle,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = colors.ink
                                    )
                                    Text(
                                        text = if (primaryVideo.subtitleTrackCount > 0) {
                                            "${strings.v3.subtitlesFoundCount} ${primaryVideo.subtitleTrackCount} (.srt)"
                                        } else {
                                            strings.v3.noSubtitlesFound
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (primaryVideo.subtitleTrackCount > 0) colors.success else colors.warning
                                    )
                                }
                            }
                        }

                        // #8 Advanced Merge Card (Order + Layout + Crossfade)
                        if (videos.size > 1 && config.outputMode == OutputMode.MERGE_VIDEOS) {
                            Surface(
                                shape = RoundedCornerShape(MinabRadius.Card),
                                color = colors.surface,
                                border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(strings.v3.mergeLayoutLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                                    EditorialSegmentedControl(
                                        options = listOf(
                                            SegmentOption(MergeLayout.SEQUENTIAL, strings.v3.mergeSequential),
                                            SegmentOption(MergeLayout.SIDE_BY_SIDE, strings.v3.mergeSideBySide),
                                            SegmentOption(MergeLayout.TOP_BOTTOM, strings.v3.mergeTopBottom)
                                        ),
                                        selected = config.mergeLayout,
                                        onSelect = { onUpdateConfig(config.copy(mergeLayout = it)) },
                                        useAccentFill = true,
                                        height = 36.dp,
                                        compact = true
                                    )
                                    if (config.mergeLayout == MergeLayout.SEQUENTIAL) {
                                        Text(strings.v3.mergeCrossfadeLabel, style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            listOf(0f to "Off", 0.5f to "0.5s", 1.0f to "1.0s").forEach { (sec, lbl) ->
                                                TactileChip(
                                                    text = ltrIsolate(lbl),
                                                    selected = abs(config.mergeCrossfadeSec - sec) < 0.05f,
                                                    onClick = { onUpdateConfig(config.copy(mergeCrossfadeSec = sec)) },
                                                    modifier = Modifier.weight(1f),
                                                    height = 30.dp
                                                )
                                            }
                                        }
                                    }
                                    Text(strings.v3.mergeOrderLabel, style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                                    videos.forEachIndexed { idx, vid ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(colors.surfaceSubtle)
                                                .padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = ltrIsolate("${idx + 1}. ${vid.displayName}"),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.ink,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Row {
                                                IconButton(
                                                    onClick = { onMoveBatchVideo(idx, idx - 1) },
                                                    enabled = idx > 0,
                                                    modifier = Modifier.size(28.dp)
                                                ) {
                                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = null, tint = if (idx > 0) colors.accent else colors.inkMuted, modifier = Modifier.size(15.dp))
                                                }
                                                IconButton(
                                                    onClick = { onMoveBatchVideo(idx, idx + 1) },
                                                    enabled = idx < videos.lastIndex,
                                                    modifier = Modifier.size(28.dp)
                                                ) {
                                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = null, tint = if (idx < videos.lastIndex) colors.accent else colors.inkMuted, modifier = Modifier.size(15.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (alreadyCompressed && !focusedToolMode) {
                            Surface(
                                shape = RoundedCornerShape(MinabRadius.Control),
                                color = colors.warning.copy(alpha = 0.11f),
                                border = BorderStroke(1.dp, colors.warning.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.Info, contentDescription = null, tint = colors.warning, modifier = Modifier.size(15.dp))
                                    Text(strings.alreadyCompressedWarn, style = MaterialTheme.typography.labelSmall, color = colors.warning)
                                }
                            }
                        }

                        if (config.outputMode == OutputMode.EXTRACT_AUDIO_MP3 || config.outputMode == OutputMode.EXTRACT_AUDIO_M4A) {
                            EditorialSegmentedControl(
                                options = listOf(
                                    SegmentOption(OutputMode.EXTRACT_AUDIO_M4A, strings.outputModeNames[OutputMode.EXTRACT_AUDIO_M4A] ?: "Extract M4A"),
                                    SegmentOption(OutputMode.EXTRACT_AUDIO_MP3, strings.outputModeNames[OutputMode.EXTRACT_AUDIO_MP3] ?: "Extract MP3")
                                ),
                                selected = config.outputMode,
                                onSelect = { onUpdateConfig(config.copy(outputMode = it)) },
                                useAccentFill = true,
                                height = 38.dp
                            )
                        }

                        // #7 Dedicated Freeform Video Crop Card (no compression clutter!)
                        if (config.outputMode == OutputMode.FREEFORM_CROP) {
                            Surface(
                                shape = RoundedCornerShape(MinabRadius.Card),
                                color = colors.surface,
                                border = BorderStroke(1.dp, colors.success.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(strings.v3.toolFreeformCropTitle, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = colors.ink)
                                        TextButton(onClick = { onUpdateConfig(config.copy(freeformCrop = FreeformCropRect(), aspectCrop = AspectCropPreset.NONE)) }) {
                                            Text("Reset", style = MaterialTheme.typography.labelSmall, color = colors.danger)
                                        }
                                    }
                                    Text(
                                        text = "High quality (RF ${config.rf}) · Original resolution & audio copy",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.success
                                    )
                                    val fc = config.freeformCrop
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Left", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                                        Text(ltrIsolate("${(fc.left * 100).roundToInt()}%"), style = MinabMono.bodySmall, color = colors.accent)
                                    }
                                    Slider(value = fc.left, valueRange = 0f..(fc.right - 0.15f).coerceAtLeast(0.05f), onValueChange = { onUpdateConfig(config.copy(freeformCrop = fc.copy(left = it))) })
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Right", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                                        Text(ltrIsolate("${(fc.right * 100).roundToInt()}%"), style = MinabMono.bodySmall, color = colors.accent)
                                    }
                                    Slider(value = fc.right, valueRange = (fc.left + 0.15f).coerceAtMost(0.95f)..1f, onValueChange = { onUpdateConfig(config.copy(freeformCrop = fc.copy(right = it))) })
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Top", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                                        Text(ltrIsolate("${(fc.top * 100).roundToInt()}%"), style = MinabMono.bodySmall, color = colors.accent)
                                    }
                                    Slider(value = fc.top, valueRange = 0f..(fc.bottom - 0.15f).coerceAtLeast(0.05f), onValueChange = { onUpdateConfig(config.copy(freeformCrop = fc.copy(top = it))) })
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Bottom", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                                        Text(ltrIsolate("${(fc.bottom * 100).roundToInt()}%"), style = MinabMono.bodySmall, color = colors.accent)
                                    }
                                    Slider(value = fc.bottom, valueRange = (fc.top + 0.15f).coerceAtMost(0.95f)..1f, onValueChange = { onUpdateConfig(config.copy(freeformCrop = fc.copy(bottom = it))) })
                                }
                            }
                        }

                        // #7 Dedicated GIF / WebP switcher when launched as tool
                        if (config.outputMode == OutputMode.EXPORT_GIF || config.outputMode == OutputMode.EXPORT_WEBP) {
                            EditorialSegmentedControl(
                                options = listOf(
                                    SegmentOption(OutputMode.EXPORT_GIF, strings.outputModeNames[OutputMode.EXPORT_GIF] ?: "GIF"),
                                    SegmentOption(OutputMode.EXPORT_WEBP, strings.outputModeNames[OutputMode.EXPORT_WEBP] ?: "WebP")
                                ),
                                selected = config.outputMode,
                                onSelect = { onUpdateConfig(config.copy(outputMode = it)) },
                                useAccentFill = true,
                                height = 38.dp
                            )
                        }

                        // #7 Optional compression switch in focused mode for Crop & Merge only
                        val supportsOptionalCompress = focusedToolMode && (
                            config.outputMode == OutputMode.FREEFORM_CROP ||
                                config.outputMode == OutputMode.MERGE_VIDEOS
                            )
                        if (supportsOptionalCompress) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(strings.v3.optionalCompressionToggle, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = colors.ink)
                                Switch(checked = showOptionalCompression, onCheckedChange = { showOptionalCompression = it })
                            }
                        }

                        // 2. Target Exact Size (MB) + Item #7: Playback Speed directly underneath
                        val showFullCompressControls = (!focusedToolMode || showOptionalCompression) &&
                            config.outputMode != OutputMode.LOSSLESS_REMUX &&
                            config.outputMode != OutputMode.EXTRACT_SUBTITLES
                        if (showFullCompressControls) {
                        val isTargetSize = config.preset == CompressionPreset.TARGET_SIZE
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = strings.targetSizeToggle,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = colors.ink
                                )
                                Switch(
                                    checked = isTargetSize,
                                    onCheckedChange = { checked ->
                                        if (checked) onSelectPreset(CompressionPreset.TARGET_SIZE)
                                        else onSelectPreset(CompressionPreset.BALANCED)
                                    }
                                )
                            }

                            AnimatedVisibility(visible = isTargetSize) {
                                var targetText by remember(config.targetSizeMb) {
                                    mutableStateOf(config.targetSizeMb.toString())
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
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
                                        modifier = Modifier.width(86.dp)
                                    )
                                    listOf(10, 25, 50, 100).forEach { mb ->
                                        TactileChip(
                                            text = ltrIsolate("${mb}M"),
                                            selected = config.targetSizeMb == mb,
                                            onClick = { onUpdateConfig(config.copy(targetSizeMb = mb)) },
                                            modifier = Modifier.weight(1f),
                                            height = 34.dp
                                        )
                                    }
                                }
                            }
                        }

                        // Item #7: Playback Speed moved directly below Target Exact Size
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Speed, contentDescription = null, tint = colors.inkSecondary, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = strings.speedToggleLabel,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = colors.ink
                                    )
                                    if (speedToggleExpanded || abs(config.speedMultiplier - 1f) >= 0.02f) {
                                        Text(
                                            text = ltrIsolate(String.format(Locale.US, "%.2f×", config.speedMultiplier)),
                                            style = MinabMono.bodySmall.copy(fontWeight = FontWeight.Bold),
                                            color = colors.accent
                                        )
                                    }
                                }

                                Switch(
                                    checked = speedToggleExpanded || abs(config.speedMultiplier - 1f) >= 0.02f,
                                    onCheckedChange = { checked ->
                                        speedToggleExpanded = checked
                                        if (!checked) {
                                            onUpdateConfig(config.copy(speedMultiplier = 1f))
                                        }
                                    }
                                )
                            }

                            AnimatedVisibility(visible = speedToggleExpanded || abs(config.speedMultiplier - 1f) >= 0.02f) {
                                val origClipMs = ((config.trimEndMs ?: primaryVideo.durationMs) - config.trimStartMs).coerceAtLeast(1000L)
                                val newDurMs = (origClipMs / config.speedMultiplier.coerceIn(0.5f, 4f)).toLong()
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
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
                                    Text(
                                        text = ltrIsolate("${formatClockMs(origClipMs)}→${formatClockMs(newDurMs)}"),
                                        style = MinabMono.bodySmall,
                                        color = colors.inkSecondary
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = colors.border.copy(alpha = 0.6f))

                        // 3. Compact Resolution Grid + Item #6: Codec & Format directly underneath Resolution
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = strings.resolutionLabel,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.ink
                            )

                            resolutionChoices.chunked(3).forEach { rowChoices ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    rowChoices.forEach { choice ->
                                        ResolutionGridPill(
                                            choice = choice,
                                            label = ltrIsolate(strings.resLabel[choice.resolution] ?: choice.resolution.name),
                                            optimalTag = strings.optimalBadge,
                                            selected = config.resolution == choice.resolution,
                                            onClick = {
                                                if (choice.state == ResolutionTierState.UPSCALE_WARN) {
                                                    pendingUpscaleResolution = choice.resolution
                                                } else {
                                                    onUpdateConfig(
                                                        config.copy(resolution = choice.resolution, allowUpscale = false)
                                                    )
                                                }
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    repeat(3 - rowChoices.size) { Spacer(modifier = Modifier.weight(1f)) }
                                }
                            }

                            // Item #6: Codec (H.264/HEVC/AV1) & Format (MP4/MOV/MKV/WebM) placed right under Resolution
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                EditorialSegmentedControl(
                                    options = VideoCodec.entries.map {
                                        SegmentOption(it, if (it == VideoCodec.H265) "HEVC" else it.label)
                                    },
                                    selected = config.codec,
                                    onSelect = { onUpdateConfig(config.copy(codec = it)) },
                                    useAccentFill = true,
                                    height = 36.dp,
                                    compact = true,
                                    modifier = Modifier.weight(0.95f)
                                )

                                EditorialSegmentedControl(
                                    options = OutputContainer.entries.map { SegmentOption(it, it.label) },
                                    selected = config.container,
                                    onSelect = { onUpdateConfig(config.copy(container = it)) },
                                    useAccentFill = true,
                                    height = 36.dp,
                                    compact = true,
                                    modifier = Modifier.weight(1.25f)
                                )
                            }
                        }

                        HorizontalDivider(color = colors.border.copy(alpha = 0.6f))

                        // 4. Bitrate / Quality RF Slider
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = strings.bitrateLabel,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = colors.ink
                                )
                                Text(
                                    text = if (isTargetSize) {
                                        ltrIsolate("${config.targetSizeMb} MB · $afterBitrateStr")
                                    } else {
                                        ltrIsolate("RF ${config.rf} · $afterBitrateStr")
                                    },
                                    style = MinabMono.bodySmall,
                                    color = colors.inkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (isTargetSize) {
                                Text(
                                    text = strings.targetBitrateHint(estimate.targetVideoBitrateKbps),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.inkSecondary
                                )
                            } else {
                                // Item #9: Intuitive Tapered Quality Slider (Left = Smaller size `-` RF 32 | Right = Higher quality `+` RF 16)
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
                                            .clickable(enabled = config.rf < 32) {
                                                onUpdateConfig(config.copy(rf = (config.rf + 1).coerceAtMost(32)))
                                            }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Rounded.Remove, contentDescription = null, tint = colors.ink, modifier = Modifier.size(16.dp))
                                        }
                                    }

                                    TaperedQualitySlider(
                                        rf = config.rf,
                                        onRfChange = { newRf ->
                                            onUpdateConfig(config.copy(rf = newRf.coerceIn(16, 32)))
                                        },
                                        modifier = Modifier.weight(1f)
                                    )

                                    Surface(
                                        shape = CircleShape,
                                        color = colors.surfaceSubtle,
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .clickable(enabled = config.rf > 16) {
                                                onUpdateConfig(config.copy(rf = (config.rf - 1).coerceAtLeast(16)))
                                            }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Rounded.Add, contentDescription = null, tint = colors.ink, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }

                                // Clear Direction Labels matching Left=Smaller (-), Right=Higher Quality (+)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(strings.rfSmallerLowerQual, style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                                    Text(strings.rfHigherQualLarger, style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                                }
                            }
                        }

                        HorizontalDivider(color = colors.border.copy(alpha = 0.6f))

                        // 5. Sound Toggle + Inline Audio Quality Strip + Compact Codec/Format Pills
                        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = colors.inkSecondary, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = strings.soundLabel,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = colors.ink
                                    )
                                    Switch(
                                        checked = config.audioMode != AudioMode.MUTE,
                                        onCheckedChange = { on ->
                                            onUpdateConfig(
                                                config.copy(
                                                    audioMode = if (on) HandBrakeCommandBuilder.recommendedAudioMode(primaryVideo) else AudioMode.MUTE
                                                )
                                            )
                                        },
                                        colors = SwitchDefaults.colors(
                                            checkedTrackColor = colors.success,
                                            checkedThumbColor = Color.White
                                        )
                                    )
                                }

                                Text(
                                    text = ltrIsolate(strings.audioLabelMap[config.audioMode] ?: ""),
                                    style = MinabMono.bodySmall,
                                    color = colors.inkSecondary
                                )
                            }

                            // Item #5: Smart Audio Quality Chips (Original + 64k/96k/128k/192k; dims options > source)
                            AnimatedVisibility(visible = config.audioMode != AudioMode.MUTE) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        listOf(
                                            AudioMode.COPY to "Original",
                                            AudioMode.AAC_64 to "64k",
                                            AudioMode.AAC_96 to "96k",
                                            AudioMode.AAC_128 to "128k",
                                            AudioMode.AAC_192 to "192k"
                                        ).forEach { (mode, shortLbl) ->
                                            val allowed = HandBrakeCommandBuilder.isAudioBitrateAllowed(mode, primaryVideo.audioBitrateKbps)
                                            val isSel = config.audioMode == mode
                                            Surface(
                                                shape = RoundedCornerShape(MinabRadius.Control),
                                                color = when {
                                                    isSel -> colors.accent
                                                    else -> colors.surfaceSubtle
                                                },
                                                border = BorderStroke(
                                                    1.dp,
                                                    when {
                                                        isSel -> colors.accent
                                                        else -> colors.border
                                                    }
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(32.dp)
                                                    .alpha(if (allowed) 1f else 0.42f)
                                                    .clip(RoundedCornerShape(MinabRadius.Control))
                                                    .clickable {
                                                        if (allowed) {
                                                            audioWarnMsg = null
                                                            onUpdateConfig(config.copy(audioMode = mode))
                                                        } else {
                                                            audioWarnMsg = strings.audioUpscaleBlockedMsg
                                                        }
                                                    }
                                            ) {
                                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().padding(horizontal = 2.dp)) {
                                                    Text(
                                                        text = ltrIsolate(shortLbl),
                                                        style = MinabMono.bodySmall.copy(
                                                            fontSize = 11.sp,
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

                                    AnimatedVisibility(visible = !audioWarnMsg.isNullOrBlank()) {
                                        Text(
                                            text = audioWarnMsg.orEmpty(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.warning
                                        )
                                    }
                                }
                            }
                        }

                        // 6. Minimal Zero-Truncation Before -> After Comparison Box (hidden in focused tool mode without optional compression)
                        }
                        if (!focusedToolMode || showOptionalCompression) {
                        val beforeCompactBitrate = if (primaryVideo.bitrateBps > 0L) {
                            String.format(Locale.US, "%.1fM", primaryVideo.bitrateBps / 1_000_000f)
                        } else {
                            "${((primaryVideo.sizeBytes * 8f / primaryVideo.durationSec) / 1000f).roundToInt()}k"
                        }
                        val afterCompactBitrate = if (estimate.targetVideoBitrateKbps >= 1000) {
                            String.format(Locale.US, "~%.1fM", estimate.targetVideoBitrateKbps / 1000f)
                        } else {
                            "~${estimate.targetVideoBitrateKbps}k"
                        }
                        val beforeCompactRes = primaryVideo.resolutionBadge
                        val afterCompactRes = if (config.resolution == TargetResolution.ORIGINAL) {
                            beforeCompactRes
                        } else {
                            strings.resLabel[config.resolution] ?: config.resolution.name
                        }

                        Surface(
                            shape = RoundedCornerShape(MinabRadius.Card),
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min)
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(strings.beforeLabel, style = MaterialTheme.typography.labelSmall, color = colors.inkMuted)
                                    Text(
                                        text = formatMb(estimate.effectiveSourceMb),
                                        style = MinabMono.label.copy(fontSize = 13.5.sp, fontWeight = FontWeight.Bold),
                                        color = colors.ink,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = ltrIsolate("$beforeCompactRes · $beforeCompactBitrate"),
                                        style = MinabMono.bodySmall,
                                        color = colors.inkSecondary,
                                        maxLines = 1
                                    )
                                }

                                Box(
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = colors.accent, modifier = Modifier.size(16.dp))
                                }

                                VerticalDivider(color = colors.border, modifier = Modifier.fillMaxHeight().padding(end = 10.dp))

                                Column(
                                    modifier = Modifier.weight(1.1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(strings.afterLabel, style = MaterialTheme.typography.labelSmall, color = colors.accent)
                                        if (estimate.savingsPercent > 0) {
                                            Surface(
                                                shape = RoundedCornerShape(MinabRadius.Micro),
                                                color = colors.success.copy(alpha = 0.14f)
                                            ) {
                                                Text(
                                                    text = formatPercentDelta(estimate.savingsPercent),
                                                    style = MinabMono.bodySmall.copy(fontWeight = FontWeight.Bold),
                                                    color = colors.success,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = ltrIsolate("~${formatMb(estimate.estimatedOutputMb)}"),
                                        style = MinabMono.label.copy(fontSize = 13.5.sp, fontWeight = FontWeight.Bold),
                                        color = colors.ink,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = ltrIsolate("$afterCompactRes · $afterCompactBitrate"),
                                        style = MinabMono.bodySmall,
                                        color = colors.inkSecondary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        // 7. Distinct Eye-Catching Pro HandBrake & Edit Tools CTA (Req #12)
                        Surface(
                            shape = RoundedCornerShape(MinabRadius.Card),
                            color = colors.accentSoft,
                            border = BorderStroke(1.25.dp, colors.accent.copy(alpha = 0.42f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(MinabRadius.Card))
                                .clickable {
                                    proSheetInitialTab = 0
                                    sheetEntrySnapshot = config
                                    showProSheet = true
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(MinabRadius.Control))
                                            .background(colors.accent),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Tune, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = strings.proOptionsTitle,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = colors.ink,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(4.dp),
                                                color = colors.accent
                                            ) {
                                                Text(
                                                    text = "PRO",
                                                    style = MinabMono.bodySmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                                                    color = Color.White,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = ltrIsolate("${if (isHw) "HW" else "HandBrake"} · ${config.speed.label} · ${strings.outputModeNames[config.outputMode] ?: ""}"),
                                            style = MinabMono.bodySmall,
                                            color = colors.accent,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.accent)
                            }
                        }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                    }

                    // Bottom Action Bar
                    Surface(
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.border)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = MinabSpace.Lg, vertical = MinabSpace.Md)
                        ) {
                            val ctaLabel = when {
                                config.outputMode != OutputMode.COMPRESS_VIDEO ->
                                    strings.outputModeNames[config.outputMode] ?: strings.startCompression
                                videos.size > 1 ->
                                    "${strings.startQueueCompression(videos.size)} · ${ltrIsolate("~${formatMb(estimate.estimatedOutputMb)}")}"
                                else ->
                                    "${strings.startCompression} · ${ltrIsolate("~${formatMb(estimate.estimatedOutputMb)} · ~${formatEtaDuration(estimate.estimatedTimeSec)}")}"
                            }
                            val ctaEnabled = config.outputMode != OutputMode.EXTRACT_SUBTITLES || primaryVideo.subtitleTrackCount > 0
                            EditorialPrimaryButton(
                                text = ctaLabel,
                                icon = Icons.Rounded.PlayArrow,
                                enabled = ctaEnabled,
                                accentOverride = if (isHw) colors.hardwareAccent else colors.accent,
                                onClick = {
                                    isInlinePlaying = false
                                    onStartCompression()
                                },
                                modifier = Modifier.fillMaxWidth(),
                                height = 52.dp
                            )
                        }
                    }
                }

                if (showProSheet) {
                    val sheetState = rememberModalBottomSheetState(
                        skipPartiallyExpanded = true,
                        confirmValueChange = { it != SheetValue.Hidden }
                    )
                    ModalBottomSheet(
                        onDismissRequest = { /* Locked via confirmValueChange: must use explicit Back/Apply/Discard */ },
                        sheetState = sheetState,
                        dragHandle = null,
                        properties = ModalBottomSheetProperties(shouldDismissOnBackPress = false),
                        containerColor = colors.surface,
                        contentColor = colors.ink,
                        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
                    ) {
                        StudioProSheetContent(
                            primaryVideo = primaryVideo,
                            videoCount = videos.size,
                            config = config,
                            initialSnapshot = sheetEntrySnapshot ?: config,
                            savedPresets = savedPresets,
                            estimate = estimate,
                            initialTab = proSheetInitialTab,
                            onUpdateConfig = onUpdateConfig,
                            onSelectPreset = { preset ->
                                val applied = HandBrakeCommandBuilder.applyPreset(config, preset)
                                onUpdateConfig(HandBrakeCommandBuilder.clampResolutionForSource(applied, primaryVideo))
                            },
                            onReset = onResetConfig,
                            onDiscardAndClose = {
                                sheetEntrySnapshot?.let { onUpdateConfig(it) }
                                showProSheet = false
                            },
                            onApplyAndClose = { showProSheet = false },
                            onSaveCustomPreset = onSaveCustomPreset,
                            onDeleteCustomPreset = onDeleteCustomPreset,
                            onPickSrtFile = onPickSrtFile,
                            onPickWatermarkImage = onPickWatermarkImage,
                            onPickCustomAudio = onPickCustomAudio,
                            onRun5sTest = {
                                isInlinePlaying = false
                                showProSheet = false
                                onRun5sTest()
                            },
                            onCompressNow = {
                                isInlinePlaying = false
                                showProSheet = false
                                onStartCompression()
                            }
                        )
                    }
                }
            }
        }
    }

    if (showQuickSavePresetDialog) {
        var presetName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showQuickSavePresetDialog = false },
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
                        showQuickSavePresetDialog = false
                    }
                ) { Text(strings.savePresetBtn, color = colors.accent, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showQuickSavePresetDialog = false }) { Text(strings.close, color = colors.ink) }
            }
        )
    }

    // Upscale Warning Dialog
    val upscaleTarget = pendingUpscaleResolution
    if (upscaleTarget != null) {
        AlertDialog(
            onDismissRequest = { pendingUpscaleResolution = null },
            containerColor = colors.surface,
            icon = { Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = colors.warning, modifier = Modifier.size(30.dp)) },
            title = { Text(strings.upscaleDialogTitle, color = colors.ink) },
            text = { Text(strings.upscaleDialogBody, style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    onUpdateConfig(config.copy(resolution = upscaleTarget, allowUpscale = true))
                    pendingUpscaleResolution = null
                }) { Text(strings.upscaleConfirmBtn, color = colors.warning, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { pendingUpscaleResolution = null }) { Text(strings.close, color = colors.ink) }
            }
        )
    }

    // 5s Test Preview Dialog
    when (previewState) {
        Preview5sState.Hidden -> Unit
        Preview5sState.Loading -> {
            AlertDialog(
                onDismissRequest = onDismiss5sTest,
                containerColor = colors.surface,
                title = { Text(strings.test5sBtn, color = colors.ink) },
                text = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        CircularProgressIndicator(color = colors.accent, modifier = Modifier.size(26.dp))
                        Text(strings.test5sRendering, style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary)
                    }
                },
                confirmButton = {},
                dismissButton = { TextButton(onClick = onDismiss5sTest) { Text(strings.close) } }
            )
        }
        is Preview5sState.Error -> {
            AlertDialog(
                onDismissRequest = onDismiss5sTest,
                containerColor = colors.surface,
                title = { Text(strings.errorTitle, color = colors.danger) },
                text = { Text(previewState.message, style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary) },
                confirmButton = { TextButton(onClick = onDismiss5sTest) { Text(strings.close) } }
            )
        }
        is Preview5sState.Ready -> {
            val context = LocalContext.current
            val exo = remember(previewState.file.absolutePath) {
                ExoPlayer.Builder(context).build().apply {
                    setMediaItem(MediaItem.fromUri(Uri.fromFile(previewState.file)))
                    repeatMode = ExoPlayer.REPEAT_MODE_ONE
                    prepare()
                    playWhenReady = true
                }
            }
            DisposableEffect(exo) { onDispose { exo.release() } }

            AlertDialog(
                onDismissRequest = onDismiss5sTest,
                containerColor = colors.surface,
                title = { Text(strings.test5sReadyTitle, color = colors.ink, style = MaterialTheme.typography.titleMedium) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .clip(RoundedCornerShape(MinabRadius.Card))
                                .background(Color.Black)
                        ) {
                            AndroidView(
                                factory = { ctx ->
                                    PlayerView(ctx).apply {
                                        player = exo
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
                        Text(strings.test5sReadySub, style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
                        Text("${strings.test5sSizeLabel}: ${formatMb(previewState.sampleSizeMb)}", style = MinabMono.label, color = colors.success)
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        onDismiss5sTest()
                        onStartCompression()
                    }) { Text(strings.test5sUseAndStart, color = colors.accent, fontWeight = FontWeight.Bold) }
                },
                dismissButton = { TextButton(onClick = onDismiss5sTest) { Text(strings.close) } }
            )
        }
    }
}

@Composable
private fun ResolutionGridPill(
    choice: ResolutionChoice,
    label: String,
    optimalTag: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalMinabColors.current
    val isOptimal = choice.state == ResolutionTierState.OPTIMAL
    val isUpscale = choice.state == ResolutionTierState.UPSCALE_WARN

    val bg = when {
        selected && isOptimal -> colors.success
        selected -> colors.accent
        isUpscale -> colors.surfaceSubtle
        else -> if (colors.isDark) Color(0xFF1E2026) else Color(0xFF1F2229)
    }

    val fg = when {
        selected -> Color.White
        isUpscale -> colors.inkSecondary
        else -> Color.White
    }

    val borderStroke = when {
        selected -> null
        isOptimal -> BorderStroke(1.8.dp, colors.success)
        isUpscale -> BorderStroke(1.dp, colors.borderStrong)
        else -> null
    }

    Surface(
        shape = CircleShape,
        color = bg,
        border = borderStroke,
        modifier = modifier
            .height(35.dp)
            .alpha(if (isUpscale && !selected) 0.50f else 1f)
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold),
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (isOptimal) {
                Text(
                    text = optimalTag,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, lineHeight = 9.sp, fontWeight = FontWeight.Bold),
                    color = if (selected) Color.White.copy(alpha = 0.92f) else colors.success,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun StudioMonoBadge(text: String) {
    Surface(
        shape = RoundedCornerShape(MinabRadius.Micro),
        color = Color.Black.copy(alpha = 0.65f)
    ) {
        Text(
            text = text,
            style = MinabMono.bodySmall,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

/**
 * Custom tapered wedge quality slider:
 * - Left (fraction = 0f) -> RF 32 (smallest file, thinnest faded track)
 * - Right (fraction = 1f) -> RF 16 (highest quality, thickest vivid accent track)
 */
@Composable
private fun TaperedQualitySlider(
    rf: Int,
    onRfChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalMinabColors.current
    val minRf = 16f
    val maxRf = 32f
    val fraction = ((maxRf - rf.coerceIn(16, 32)) / (maxRf - minRf)).coerceIn(0f, 1f)

    fun updateFromX(xPx: Float, widthPx: Float, padPx: Float) {
        val usable = (widthPx - padPx * 2f).coerceAtLeast(1f)
        val norm = ((xPx - padPx) / usable).coerceIn(0f, 1f)
        val mappedRf = (maxRf - norm * (maxRf - minRf)).roundToInt().coerceIn(16, 32)
        onRfChange(mappedRf)
    }

    Canvas(
        modifier = modifier
            .height(34.dp)
            .pointerInput(Unit) {
                val padPx = 10.dp.toPx()
                detectTapGestures { offset ->
                    updateFromX(offset.x, size.width.toFloat(), padPx)
                }
            }
            .pointerInput(Unit) {
                val padPx = 10.dp.toPx()
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    updateFromX(change.position.x, size.width.toFloat(), padPx)
                }
            }
    ) {
        val pad = 10.dp.toPx()
        val trackStart = pad
        val trackEnd = size.width - pad
        val trackW = (trackEnd - trackStart).coerceAtLeast(1f)
        val cy = size.height / 2f

        val leftHalf = 1.6.dp.toPx()   // 3.2dp thin on low quality / small size
        val rightHalf = 6.2.dp.toPx()  // 12.4dp thick on high quality / larger size

        val wedgePath = Path().apply {
            moveTo(trackStart, cy - leftHalf)
            lineTo(trackEnd, cy - rightHalf)
            arcTo(
                rect = androidx.compose.ui.geometry.Rect(
                    trackEnd - rightHalf,
                    cy - rightHalf,
                    trackEnd + rightHalf,
                    cy + rightHalf
                ),
                startAngleDegrees = -90f,
                sweepAngleDegrees = 180f,
                forceMoveTo = false
            )
            lineTo(trackStart, cy + leftHalf)
            arcTo(
                rect = androidx.compose.ui.geometry.Rect(
                    trackStart - leftHalf,
                    cy - leftHalf,
                    trackStart + leftHalf,
                    cy + leftHalf
                ),
                startAngleDegrees = 90f,
                sweepAngleDegrees = 180f,
                forceMoveTo = false
            )
            close()
        }

        // Unfilled tapered track
        drawPath(
            path = wedgePath,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    colors.borderStrong.copy(alpha = 0.42f),
                    colors.borderStrong.copy(alpha = 0.85f)
                ),
                startX = trackStart,
                endX = trackEnd
            )
        )

        val thumbX = trackStart + trackW * fraction

        // Filled fading-to-vivid accent portion up to thumb
        clipRect(left = 0f, top = 0f, right = thumbX + rightHalf, bottom = size.height) {
            drawPath(
                path = wedgePath,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        colors.accent.copy(alpha = 0.30f),
                        colors.accent.copy(alpha = 0.68f),
                        colors.accent
                    ),
                    startX = trackStart,
                    endX = trackEnd
                )
            )
        }

        // Crisp draggable thumb
        val thumbR = (7.2f + fraction * 2.2f).dp.toPx()
        drawCircle(color = colors.surface, radius = thumbR, center = Offset(thumbX, cy))
        drawCircle(
            color = colors.ink,
            radius = thumbR,
            center = Offset(thumbX, cy),
            style = Stroke(width = 2.2.dp.toPx())
        )
        drawCircle(color = colors.accent, radius = (thumbR * 0.38f), center = Offset(thumbX, cy))
    }
}
