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
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeOff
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.pocketbrake.app.engine.AudioStudioEngine
import com.pocketbrake.app.engine.HandBrakeCommandBuilder
import com.pocketbrake.app.engine.MediaStoreOutputManager
import com.pocketbrake.app.model.AspectCropPreset
import com.pocketbrake.app.model.AudioMode
import com.pocketbrake.app.model.AudioOutputFormat
import com.pocketbrake.app.model.AudioSampleRate
import com.pocketbrake.app.model.CompressionConfig
import com.pocketbrake.app.model.CompressionEngine
import com.pocketbrake.app.model.CompressionPreset
import com.pocketbrake.app.model.CustomAudioTrackMode
import com.pocketbrake.app.model.CutRange
import com.pocketbrake.app.model.EncoderSpeed
import com.pocketbrake.app.model.FreeformCropRect
import com.pocketbrake.app.model.MergeLayout
import com.pocketbrake.app.model.OutputContainer
import com.pocketbrake.app.model.OutputMediaKind
import com.pocketbrake.app.model.OutputMode
import com.pocketbrake.app.model.ResolutionChoice
import com.pocketbrake.app.model.ResolutionTierState
import com.pocketbrake.app.model.SavedUserPreset
import com.pocketbrake.app.model.TargetResolution
import com.pocketbrake.app.model.VideoCodec
import com.pocketbrake.app.model.VideoInfo
import com.pocketbrake.app.ui.MainViewModel
import com.pocketbrake.app.ui.components.ConfirmResetDialog
import com.pocketbrake.app.ui.components.EditorialPrimaryButton
import com.pocketbrake.app.ui.components.EditorialSecondaryButton
import com.pocketbrake.app.ui.components.EditorialSegmentedControl
import com.pocketbrake.app.ui.components.EditorialSkeletonBlock
import com.pocketbrake.app.ui.components.FilmstripTrimTimeline
import com.pocketbrake.app.ui.components.LiveAudioPreviewEffects
import com.pocketbrake.app.ui.components.OutputFileNameDialog
import com.pocketbrake.app.ui.components.SegmentOption
import com.pocketbrake.app.ui.components.TactileChip
import com.pocketbrake.app.ui.components.TickedValueSlider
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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
    onStartCompression: (String?) -> Unit,
    initialOpenProTab: Int? = null,
    onConsumeInitialProTab: () -> Unit = {},
    onPickCustomAudio: () -> Unit = {},
    onMoveBatchVideo: (Int, Int) -> Unit = { _, _ -> },
    onInspectMediaInfo: () -> Unit = {},
    focusedToolMode: Boolean = false,
    nextVideoSeq: Int = 1,
    nextAudioSeq: Int = 1,
    nextImageSeq: Int = 1,
    opSeqMap: Map<String, Int> = emptyMap(),
    onSaveDraft: () -> Unit = {},
    audioExtractPreviewState: MainViewModel.AudioExtractPreviewState = MainViewModel.AudioExtractPreviewState.Hidden,
    onRunAudioExtract10sPreview: (Float) -> Unit = {},
    onDismissAudioExtract10sPreview: () -> Unit = {}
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
    var showCropFineTune by remember { mutableStateOf(false) }
    var showOutputNameDialog by remember { mutableStateOf(false) }
    var showLeaveConfirmDialog by remember { mutableStateOf(false) }
    var showProSheet by remember { mutableStateOf(false) }
    var proSheetInitialTab by remember { mutableStateOf(0) }
    var showPresetsMenu by remember { mutableStateOf(false) }
    var speedToggleExpanded by remember(primaryVideo?.uri) { mutableStateOf(abs(config.speedMultiplier - 1f) >= 0.02f) }
    var audioWarnMsg by remember(primaryVideo?.uri) { mutableStateOf<String?>(null) }
    var sheetEntrySnapshot by remember { mutableStateOf<CompressionConfig?>(null) }
    var isInlinePlaying by remember(primaryVideo?.uri) { mutableStateOf(false) }
    var lastTrimSeekMs by remember(primaryVideo?.uri) { mutableLongStateOf(-1L) }
    var showExtractQuickTools by remember { mutableStateOf(false) }
    var pendingUpscaleResolution by remember { mutableStateOf<TargetResolution?>(null) }
    var showQuickSavePresetDialog by remember { mutableStateOf(false) }
    var pendingResetAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    androidx.activity.compose.BackHandler(enabled = primaryVideo != null && !showProSheet && !showOutputNameDialog && !showPresetsMenu) {
        showLeaveConfirmDialog = true
    }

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
                    if (primaryVideo != null) {
                        showLeaveConfirmDialog = true
                    } else {
                        isInlinePlaying = false
                        onBack()
                    }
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
                val estimate = remember(primaryVideo, videos, config) {
                    if (config.outputMode == OutputMode.MERGE_VIDEOS && videos.size > 1) {
                        HandBrakeCommandBuilder.estimateMerge(videos, config)
                    } else {
                        HandBrakeCommandBuilder.estimate(primaryVideo, config)
                    }
                }
                val isLosslessMerge = remember(videos, config) {
                    HandBrakeCommandBuilder.canLosslessConcatMerge(videos, config)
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

                    val controlsScroll = rememberScrollState()
                    val collapseFrac = (controlsScroll.value / 260f).coerceIn(0f, 1f)
                    val isCropMode = config.outputMode == OutputMode.FREEFORM_CROP
                    val isMergeMode = config.outputMode == OutputMode.MERGE_VIDEOS && videos.size > 1
                    val pinnedPreviewHeight = when {
                        isMergeMode -> (196f - 62f * collapseFrac).dp
                        isCropMode -> (228f - 80f * collapseFrac).dp
                        else -> (184f - 62f * collapseFrac).dp
                    }

                    // 1. Pinned Collapsing Live Preview Stage (stays visible while scrolling!)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = MinabSpace.Lg)
                            .padding(top = 4.dp, bottom = 6.dp)
                    ) {
                        if (isMergeMode) {
                            MergeLayoutPreviewBox(
                                videos = videos,
                                layout = config.mergeLayout,
                                previewLabel = strings.v3.mergePreviewLabel,
                                height = pinnedPreviewHeight,
                                mutedIndices = config.mergeMutedClipIndices,
                                clipVolumes = config.mergeClipVolumes,
                                onToggleClipMute = { idx ->
                                    val nextMuted = if (idx in config.mergeMutedClipIndices) {
                                        config.mergeMutedClipIndices - idx
                                    } else {
                                        config.mergeMutedClipIndices + idx
                                    }
                                    onUpdateConfig(config.copy(mergeMutedClipIndices = nextMuted))
                                }
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(pinnedPreviewHeight)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Color(0xFF0A0B0D))
                            ) {
                                if (primaryVideo.uri != null && !isCropMode) {
                                    val context = LocalContext.current
                                    val latestCfg by rememberUpdatedState(config)
                                    val inlineExo = remember(primaryVideo.uri) {
                                        ExoPlayer.Builder(context).build().apply {
                                            setMediaItem(MediaItem.fromUri(primaryVideo.uri))
                                            repeatMode = ExoPlayer.REPEAT_MODE_ONE
                                            prepare()
                                            if (latestCfg.trimStartMs > 0L && !latestCfg.cutMiddle) {
                                                seekTo(latestCfg.trimStartMs)
                                            }
                                            playWhenReady = false
                                        }
                                    }
                                    val liveAudioFx = remember(inlineExo) { LiveAudioPreviewEffects() }
                                    LaunchedEffect(
                                        inlineExo,
                                        isInlinePlaying,
                                        config.speedMultiplier,
                                        config.extractAudioBoostDb,
                                        config.audioNormalize,
                                        config.audioDenoise,
                                        config.outputMode
                                    ) {
                                        val isExtract = config.outputMode == OutputMode.EXTRACT_AUDIO_MP3 ||
                                            config.outputMode == OutputMode.EXTRACT_AUDIO_M4A
                                        liveAudioFx.apply(
                                            player = inlineExo,
                                            speedMultiplier = config.speedMultiplier,
                                            boostDb = if (isExtract) config.extractAudioBoostDb else 0f,
                                            normalize = config.audioNormalize,
                                            denoise = config.audioDenoise
                                        )
                                    }
                                    LaunchedEffect(inlineExo, lastTrimSeekMs) {
                                        if (lastTrimSeekMs >= 0L) {
                                            inlineExo.seekTo(lastTrimSeekMs)
                                        }
                                    }
                                    LaunchedEffect(inlineExo) {
                                        while (true) {
                                            if (inlineExo.isPlaying) {
                                                val cfg = latestCfg
                                                val totalDur = primaryVideo.durationMs.coerceAtLeast(1000L)
                                                val pos = inlineExo.currentPosition
                                                if (cfg.cutMiddle) {
                                                    val cuts = HandBrakeCommandBuilder.normalizeCutRanges(
                                                        totalDur, cfg.cutRanges, cfg.trimStartMs, cfg.trimEndMs
                                                    )
                                                    val insideCut = cuts.firstOrNull { pos >= it.startMs && pos < it.endMs }
                                                    if (insideCut != null) {
                                                        inlineExo.seekTo(insideCut.endMs.coerceAtMost(totalDur - 50L))
                                                    }
                                                } else {
                                                    val s = cfg.trimStartMs.coerceIn(0L, totalDur - 500L)
                                                    val e = (cfg.trimEndMs ?: totalDur).coerceIn(s + 500L, totalDur)
                                                    if (pos < s - 120L || pos >= e) {
                                                        inlineExo.seekTo(s)
                                                    }
                                                }
                                            }
                                            delay(120L)
                                        }
                                    }
                                    DisposableEffect(inlineExo) {
                                        val listener = object : Player.Listener {
                                            override fun onIsPlayingChanged(playing: Boolean) {
                                                isInlinePlaying = playing
                                            }
                                        }
                                        inlineExo.addListener(listener)
                                        onDispose {
                                            inlineExo.removeListener(listener)
                                            liveAudioFx.release()
                                            inlineExo.release()
                                        }
                                    }
                                    AndroidView(
                                        factory = { ctx ->
                                            PlayerView(ctx).apply {
                                                player = inlineExo
                                                useController = false
                                                layoutParams = FrameLayout.LayoutParams(
                                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                                    ViewGroup.LayoutParams.MATCH_PARENT
                                                )
                                            }
                                        },
                                        update = { pv ->
                                            pv.useController = isInlinePlaying
                                        },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    if (!isInlinePlaying) {
                                        Surface(
                                            shape = CircleShape,
                                            color = Color.White.copy(alpha = 0.94f),
                                            shadowElevation = 4.dp,
                                            modifier = Modifier
                                                .align(Alignment.Center)
                                                .size(46.dp)
                                                .clip(CircleShape)
                                                .clickable {
                                                    if (!config.cutMiddle && config.trimStartMs > 0L && inlineExo.currentPosition < config.trimStartMs) {
                                                        inlineExo.seekTo(config.trimStartMs)
                                                    }
                                                    inlineExo.playWhenReady = true
                                                    isInlinePlaying = true
                                                }
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color(0xFF101216), modifier = Modifier.size(25.dp))
                                            }
                                        }
                                    }
                                } else {
                                    if (primaryVideo.thumbnail != null) {
                                        Image(
                                            bitmap = primaryVideo.thumbnail.asImageBitmap(),
                                            contentDescription = null,
                                            contentScale = if (isCropMode) ContentScale.Fit else ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                            Icon(Icons.Rounded.Movie, contentDescription = null, tint = Color.White.copy(alpha = 0.35f), modifier = Modifier.size(38.dp))
                                        }
                                    }
                                }

                                // Interactive Direct-Drag Freeform Crop Overlay fitted to exact video aspect ratio
                                if (isCropMode) {
                                    InteractiveCropOverlay(
                                        videoWidth = primaryVideo.width,
                                        videoHeight = primaryVideo.height,
                                        crop = config.freeformCrop,
                                        onCropChange = { newCrop ->
                                            onUpdateConfig(config.copy(freeformCrop = newCrop, aspectCrop = AspectCropPreset.NONE))
                                        },
                                        accentColor = colors.success
                                    )
                                }

                                Box(modifier = Modifier.align(Alignment.TopStart).padding(8.dp)) {
                                    StudioMonoBadge(ltrIsolate(formatClockMs(primaryVideo.durationMs)))
                                }

                                // Structured 3-line labeled micro metadata badge at top-right
                                Surface(
                                    shape = RoundedCornerShape(MinabRadius.Control),
                                    color = Color.Black.copy(alpha = 0.68f),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(8.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                        verticalArrangement = Arrangement.spacedBy(1.dp)
                                    ) {
                                        Text(
                                            text = ltrIsolate("Res: ${primaryVideo.resolutionBadge}"),
                                            style = MinabMono.bodySmall.copy(fontSize = 9.5.sp, lineHeight = 11.5.sp),
                                            color = Color.White
                                        )
                                        Text(
                                            text = ltrIsolate("Audio: ${primaryVideo.audioBitrateKbps}k"),
                                            style = MinabMono.bodySmall.copy(fontSize = 9.5.sp, lineHeight = 11.5.sp),
                                            color = Color.White.copy(alpha = 0.90f)
                                        )
                                        Text(
                                            text = ltrIsolate("Size: ${formatMb(primaryVideo.sizeMb)}"),
                                            style = MinabMono.bodySmall.copy(fontSize = 9.5.sp, lineHeight = 11.5.sp),
                                            color = Color.White.copy(alpha = 0.90f)
                                        )
                                    }
                                }

                                // Live active audio FX pills at bottom-left
                                val fxBadges = buildList {
                                    if (abs(config.speedMultiplier - 1f) >= 0.02f) add(String.format(Locale.US, "%.2f×", config.speedMultiplier))
                                    if ((config.outputMode == OutputMode.EXTRACT_AUDIO_MP3 || config.outputMode == OutputMode.EXTRACT_AUDIO_M4A) && abs(config.extractAudioBoostDb) >= 0.5f) {
                                        add(String.format(Locale.US, "%+.0fdB", config.extractAudioBoostDb))
                                    }
                                    if (config.audioNormalize) add("Norm")
                                    if (config.audioDenoise) add("Denoise")
                                }
                                if (fxBadges.isNotEmpty() && !isCropMode) {
                                    Surface(
                                        shape = RoundedCornerShape(MinabRadius.Micro),
                                        color = colors.accent.copy(alpha = 0.88f),
                                        modifier = Modifier.align(Alignment.BottomStart).padding(8.dp)
                                    ) {
                                        Text(
                                            text = ltrIsolate(fxBadges.joinToString(" · ")),
                                            style = MinabMono.bodySmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }

                                val trimActive = showTrim || config.trimStartMs > 0L || config.trimEndMs != null
                                Surface(
                                    shape = CircleShape,
                                    color = if (trimActive) colors.accent else Color.Black.copy(alpha = 0.65f),
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(8.dp)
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
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(controlsScroll)
                            .padding(horizontal = MinabSpace.Lg, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {

                        AnimatedVisibility(
                            visible = showTrim && config.outputMode != OutputMode.MERGE_VIDEOS,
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
                                            // Item #7: Never change outputMode when toggling Cut Middle so controls stay visible!
                                            val totalDur = primaryVideo.durationMs.coerceAtLeast(4000L)
                                            val nextStart = if (cut && config.trimStartMs == 0L && config.trimEndMs == null) (totalDur * 0.25f).toLong() else config.trimStartMs
                                            val nextEnd = if (cut && config.trimStartMs == 0L && config.trimEndMs == null) (totalDur * 0.55f).toLong() else config.trimEndMs
                                            onUpdateConfig(
                                                config.copy(
                                                    cutMiddle = cut,
                                                    trimStartMs = nextStart,
                                                    trimEndMs = nextEnd
                                                )
                                            )
                                        },
                                        height = 34.dp,
                                        compact = true
                                    )
                                }
                                if (config.cutMiddle && (config.outputMode == OutputMode.COMPRESS_VIDEO || config.outputMode == OutputMode.LOSSLESS_TRIM)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = strings.v3.deleteMiddleHint,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                            color = colors.danger.copy(alpha = 0.9f),
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = {
                                                pendingResetAction = {
                                                    onUpdateConfig(config.copy(trimStartMs = 0L, trimEndMs = null, cutRanges = emptyList()))
                                                }
                                            },
                                            modifier = Modifier.size(26.dp)
                                        ) {
                                            Icon(Icons.Rounded.RestartAlt, contentDescription = strings.resetDefaultsBtn, tint = colors.danger, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                                if (config.outputMode == OutputMode.LOSSLESS_TRIM && !showOptionalCompression) {
                                    Surface(
                                        shape = RoundedCornerShape(MinabRadius.Micro),
                                        color = colors.success.copy(alpha = 0.13f),
                                        border = BorderStroke(1.dp, colors.success.copy(alpha = 0.42f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = strings.v3.losslessCutBadge,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = colors.success,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                                FilmstripTrimTimeline(
                                    frames = primaryVideo.filmstripFrames,
                                    totalMs = primaryVideo.durationMs,
                                    trimStartMs = config.trimStartMs,
                                    trimEndMs = config.trimEndMs,
                                    cutMiddleMode = config.cutMiddle,
                                    existingCutRanges = config.cutRanges,
                                    onTrimChanged = { start, end ->
                                        val movedStart = start != config.trimStartMs
                                        onUpdateConfig(config.copy(trimStartMs = start, trimEndMs = end))
                                        lastTrimSeekMs = if (movedStart) start else (end ?: primaryVideo.durationMs)
                                    }
                                )
                                // Item #7: Multi-cut controls when Cut Middle is active
                                if (config.cutMiddle && (config.outputMode == OutputMode.COMPRESS_VIDEO || config.outputMode == OutputMode.LOSSLESS_TRIM)) {
                                    val totalDur = primaryVideo.durationMs.coerceAtLeast(1000L)
                                    val curEnd = (config.trimEndMs ?: totalDur).coerceIn(config.trimStartMs + 500L, totalDur)
                                    val keptSec = HandBrakeCommandBuilder.effectiveDurationSec(
                                        totalDur, config.trimStartMs, config.trimEndMs, 1f, true, config.cutRanges
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${strings.v3.keptDurationLabel}: ${ltrIsolate(formatClockMs((keptSec * 1000f).toLong()))}",
                                            style = MinabMono.bodySmall.copy(fontWeight = FontWeight.Bold),
                                            color = colors.success
                                        )
                                        Surface(
                                            shape = CircleShape,
                                            color = colors.danger.copy(alpha = 0.14f),
                                            border = BorderStroke(1.dp, colors.danger.copy(alpha = 0.45f)),
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .clickable {
                                                    val newRange = CutRange(config.trimStartMs, curEnd)
                                                    val merged = HandBrakeCommandBuilder.normalizeCutRanges(
                                                        totalDur, config.cutRanges + newRange
                                                    )
                                                    onUpdateConfig(config.copy(cutRanges = merged))
                                                }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(Icons.Rounded.Add, contentDescription = null, tint = colors.danger, modifier = Modifier.size(14.dp))
                                                Text(strings.v3.addCutRangeBtn, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = colors.danger)
                                            }
                                        }
                                    }
                                    if (config.cutRanges.isNotEmpty()) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            config.cutRanges.forEachIndexed { idx, cut ->
                                                Surface(
                                                    shape = CircleShape,
                                                    color = colors.danger.copy(alpha = 0.12f),
                                                    border = BorderStroke(1.dp, colors.danger.copy(alpha = 0.35f))
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(start = 8.dp, end = 4.dp, top = 3.dp, bottom = 3.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Text(
                                                            text = ltrIsolate("#${idx + 1} ${formatClockMs(cut.startMs)}–${formatClockMs(cut.endMs)}"),
                                                            style = MinabMono.bodySmall.copy(fontSize = 10.sp),
                                                            color = colors.danger
                                                        )
                                                        Icon(
                                                            imageVector = Icons.Rounded.Close,
                                                            contentDescription = null,
                                                            tint = colors.danger,
                                                            modifier = Modifier
                                                                .size(14.dp)
                                                                .clip(CircleShape)
                                                                .clickable {
                                                                    val updated = config.cutRanges.filterIndexed { i, _ -> i != idx }
                                                                    onUpdateConfig(config.copy(cutRanges = updated))
                                                                }
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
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
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(strings.v3.mergeLayoutLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                                        IconButton(
                                            onClick = {
                                                pendingResetAction = {
                                                    onUpdateConfig(
                                                        config.copy(
                                                            mergeLayout = MergeLayout.SEQUENTIAL,
                                                            mergeCrossfadeSec = 0f,
                                                            mergeMutedClipIndices = emptySet(),
                                                            mergeClipVolumes = emptyMap()
                                                        )
                                                    )
                                                }
                                            },
                                            modifier = Modifier.size(26.dp)
                                        ) {
                                            Icon(Icons.Rounded.RestartAlt, contentDescription = strings.resetDefaultsBtn, tint = colors.danger, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(MinabRadius.Micro),
                                        color = if (isLosslessMerge) colors.success.copy(alpha = 0.14f) else colors.accentSoft,
                                        border = BorderStroke(1.dp, if (isLosslessMerge) colors.success.copy(alpha = 0.45f) else colors.accent.copy(alpha = 0.30f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = if (isLosslessMerge) strings.v3.mergeInstantLosslessBadge else strings.v3.mergeFastReencodeNote,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (isLosslessMerge) colors.success else colors.accent,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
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
                                        val isClipMuted = idx in config.mergeMutedClipIndices
                                        val clipVol = (config.mergeClipVolumes[idx] ?: 1.0f).coerceIn(0f, 1.5f)
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(colors.surfaceSubtle)
                                                .padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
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
                                                        onClick = {
                                                            val nextMuted = if (isClipMuted) {
                                                                config.mergeMutedClipIndices - idx
                                                            } else {
                                                                config.mergeMutedClipIndices + idx
                                                            }
                                                            onUpdateConfig(config.copy(mergeMutedClipIndices = nextMuted))
                                                        },
                                                        modifier = Modifier.size(28.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = if (isClipMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                                                            contentDescription = if (isClipMuted) strings.v3.mergeAudioMutedLabel else strings.v3.mergeAudioOnLabel,
                                                            tint = if (isClipMuted) colors.danger else colors.success,
                                                            modifier = Modifier.size(15.dp)
                                                        )
                                                    }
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
                                            if (!isClipMuted && vid.audioTrackCount > 0) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(22.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = strings.v3.mergeVolumeLabel,
                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                                        color = colors.inkMuted
                                                    )
                                                    Slider(
                                                        value = clipVol,
                                                        valueRange = 0f..1.5f,
                                                        onValueChange = { v ->
                                                            val snapped = (v * 20f).roundToInt() / 20f
                                                            val nextMap = config.mergeClipVolumes.toMutableMap().apply {
                                                                this[idx] = snapped
                                                            }
                                                            onUpdateConfig(config.copy(mergeClipVolumes = nextMap))
                                                        },
                                                        colors = SliderDefaults.colors(
                                                            thumbColor = colors.accent,
                                                            activeTrackColor = colors.accent,
                                                            inactiveTrackColor = colors.borderStrong
                                                        ),
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Text(
                                                        text = ltrIsolate("${(clipVol * 100).roundToInt()}%"),
                                                        style = MinabMono.bodySmall.copy(fontSize = 9.5.sp),
                                                        color = colors.accent
                                                    )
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

                        // Item #10: Focused Extract Audio Card (MP3 default + Format, Bitrate, Sample Rate, Mono, Quick Tools)
                        if (config.outputMode == OutputMode.EXTRACT_AUDIO_MP3 || config.outputMode == OutputMode.EXTRACT_AUDIO_M4A) {
                            val maxAudioBr = AudioStudioEngine.maxAllowedAudioBitrateKbps(primaryVideo.audioBitrateKbps).toFloat()
                            val extractFormats = listOf(
                                AudioOutputFormat.MP3,
                                AudioOutputFormat.M4A,
                                AudioOutputFormat.OPUS,
                                AudioOutputFormat.WAV
                            )
                            Surface(
                                shape = RoundedCornerShape(MinabRadius.Card),
                                color = colors.surface,
                                border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(strings.formatLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        extractFormats.forEach { fmt ->
                                            TactileChip(
                                                text = fmt.label,
                                                selected = config.extractAudioFormat == fmt,
                                                onClick = {
                                                    onUpdateConfig(
                                                        config.copy(
                                                            extractAudioFormat = fmt,
                                                            outputMode = if (fmt == AudioOutputFormat.M4A) OutputMode.EXTRACT_AUDIO_M4A else OutputMode.EXTRACT_AUDIO_MP3
                                                        )
                                                    )
                                                },
                                                modifier = Modifier.weight(1f),
                                                height = 32.dp
                                            )
                                        }
                                    }
                                    if (config.extractAudioFormat == AudioOutputFormat.M4A && primaryVideo.audioCodec.equals("aac", true)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(strings.v3.extractAudioCopyLabel, style = MaterialTheme.typography.bodySmall, color = colors.ink, modifier = Modifier.weight(1f))
                                            Switch(
                                                checked = config.extractAudioLosslessCopy,
                                                onCheckedChange = { onUpdateConfig(config.copy(extractAudioLosslessCopy = it)) }
                                            )
                                        }
                                    }
                                    if (!config.extractAudioFormat.lossless && !(config.extractAudioFormat == AudioOutputFormat.M4A && config.extractAudioLosslessCopy)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(strings.bitrateLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                                            Text(ltrIsolate("${config.extractAudioBitrateKbps} kbps"), style = MinabMono.label, color = colors.accent)
                                        }
                                        TickedValueSlider(
                                            value = config.extractAudioBitrateKbps.toFloat().coerceIn(16f, maxAudioBr),
                                            valueRange = 16f..maxAudioBr,
                                            ticks = AudioStudioEngine.BITRATE_TICKS,
                                            onValueChange = { onUpdateConfig(config.copy(extractAudioBitrateKbps = it.roundToInt().coerceIn(16, maxAudioBr.roundToInt()))) }
                                        )
                                    }
                                    Text(strings.audioSampleRateLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        listOf(
                                            AudioSampleRate.AUTO to "Auto",
                                            AudioSampleRate.HZ_22050 to "22k",
                                            AudioSampleRate.HZ_44100 to "44.1k",
                                            AudioSampleRate.HZ_48000 to "48k"
                                        ).forEach { (sr, lbl) ->
                                            val allowed = HandBrakeCommandBuilder.isSampleRateAllowed(sr, primaryVideo.audioSampleRateHz)
                                            TactileChip(
                                                text = ltrIsolate(lbl),
                                                selected = config.audioSampleRate == sr,
                                                onClick = { if (allowed) onUpdateConfig(config.copy(audioSampleRate = sr)) },
                                                modifier = Modifier.weight(1f).alpha(if (allowed) 1f else 0.4f),
                                                height = 30.dp
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(strings.audioMonoLabel, style = MaterialTheme.typography.bodySmall, color = colors.ink)
                                        Switch(
                                            checked = config.audioMono,
                                            onCheckedChange = { onUpdateConfig(config.copy(audioMono = it)) }
                                        )
                                    }
                                    // Collapsible quick audio tools
                                    Surface(
                                        shape = RoundedCornerShape(MinabRadius.Control),
                                        color = colors.surfaceSubtle.copy(alpha = 0.6f),
                                        border = BorderStroke(1.dp, colors.border),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { showExtractQuickTools = !showExtractQuickTools },
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(strings.v3.quickAudioToolsLabel, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = colors.ink, modifier = Modifier.weight(1f))
                                                IconButton(
                                                    onClick = {
                                                        pendingResetAction = {
                                                            onUpdateConfig(
                                                                config.copy(
                                                                    speedMultiplier = 1f,
                                                                    extractAudioBoostDb = 0f,
                                                                    audioNormalize = false,
                                                                    audioDenoise = false
                                                                )
                                                            )
                                                        }
                                                    },
                                                    modifier = Modifier.size(26.dp)
                                                ) {
                                                    Icon(Icons.Rounded.RestartAlt, contentDescription = strings.resetDefaultsBtn, tint = colors.danger, modifier = Modifier.size(16.dp))
                                                }
                                                Icon(if (showExtractQuickTools) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = colors.inkSecondary)
                                            }
                                            AnimatedVisibility(visible = showExtractQuickTools) {
                                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                        Text(strings.speedMultLabel, style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                                                        Text(ltrIsolate(String.format(Locale.US, "%.2f×", config.speedMultiplier)), style = MinabMono.bodySmall, color = colors.accent)
                                                    }
                                                    TickedValueSlider(
                                                        value = config.speedMultiplier,
                                                        valueRange = 0.5f..3.0f,
                                                        ticks = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f, 3.0f),
                                                        onValueChange = { onUpdateConfig(config.copy(speedMultiplier = (it * 20f).roundToInt() / 20f)) }
                                                    )
                                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                        Text(strings.v3.volumeBoostLabel, style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                                                        Text(ltrIsolate(String.format(Locale.US, "%+.0f dB", config.extractAudioBoostDb)), style = MinabMono.bodySmall, color = colors.accent)
                                                    }
                                                    TickedValueSlider(
                                                        value = config.extractAudioBoostDb,
                                                        valueRange = -6f..18f,
                                                        ticks = listOf(-6f, 0f, 3f, 6f, 12f, 18f),
                                                        onValueChange = { onUpdateConfig(config.copy(extractAudioBoostDb = it.roundToInt().toFloat())) }
                                                    )
                                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                                        Text(strings.audioNormalizeLabel, style = MaterialTheme.typography.bodySmall, color = colors.ink)
                                                        Switch(checked = config.audioNormalize, onCheckedChange = { onUpdateConfig(config.copy(audioNormalize = it)) })
                                                    }
                                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                                        Text(strings.v3.audioDenoiseLabel, style = MaterialTheme.typography.bodySmall, color = colors.ink)
                                                        Switch(checked = config.audioDenoise, onCheckedChange = { onUpdateConfig(config.copy(audioDenoise = it)) })
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // Item 10: Real 10s Audio Quality Preview (Original vs Output A/B player)
                                    val previewStartSec = (config.trimStartMs / 1000f).coerceAtLeast(0f)
                                    EditorialSecondaryButton(
                                        text = if (audioExtractPreviewState is MainViewModel.AudioExtractPreviewState.Loading) {
                                            strings.v3.v38.preview10sRendering
                                        } else {
                                            strings.v3.v38.preview10sAudioBtn
                                        },
                                        icon = Icons.Rounded.PlayArrow,
                                        enabled = audioExtractPreviewState !is MainViewModel.AudioExtractPreviewState.Loading,
                                        onClick = {
                                            isInlinePlaying = false
                                            onRunAudioExtract10sPreview(previewStartSec)
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        height = 40.dp
                                    )
                                    when (val ap = audioExtractPreviewState) {
                                        MainViewModel.AudioExtractPreviewState.Hidden -> Unit
                                        MainViewModel.AudioExtractPreviewState.Loading -> {
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                                horizontalArrangement = Arrangement.Center,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                CircularProgressIndicator(color = colors.accent, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(strings.v3.v38.preview10sRendering, style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                                            }
                                        }
                                        is MainViewModel.AudioExtractPreviewState.Error -> {
                                            Text(ap.message, style = MaterialTheme.typography.labelSmall, color = colors.danger)
                                        }
                                        is MainViewModel.AudioExtractPreviewState.Ready -> {
                                            AudioExtract10sABPlayer(
                                                sample = ap.sample,
                                                specLabel = ap.specLabel,
                                                onDismiss = onDismissAudioExtract10sPreview
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Item 9: Dedicated Focused Audio Track & Dubbing Tool Card
                        if (config.outputMode == OutputMode.AUDIO_TRACK_EDIT) {
                            Surface(
                                shape = RoundedCornerShape(MinabRadius.Card),
                                color = colors.surface,
                                border = BorderStroke(1.dp, colors.success.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(strings.v3.v38.toolAudioTrackEditTitle, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = colors.ink)
                                    Text(strings.v3.v38.dualTrackLosslessNote, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp), color = colors.success)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        TactileChip(
                                            text = strings.v3.v38.audioTrackModeMute,
                                            selected = config.audioMode == AudioMode.MUTE,
                                            onClick = { onUpdateConfig(config.copy(audioMode = AudioMode.MUTE)) },
                                            modifier = Modifier.weight(1f),
                                            height = 32.dp
                                        )
                                        TactileChip(
                                            text = strings.v3.v38.audioTrackModeReplace,
                                            selected = config.audioMode != AudioMode.MUTE && config.customAudioMode == CustomAudioTrackMode.REPLACE,
                                            onClick = {
                                                onUpdateConfig(config.copy(audioMode = AudioMode.COPY, customAudioMode = CustomAudioTrackMode.REPLACE, customAudioReplace = true))
                                            },
                                            modifier = Modifier.weight(1f),
                                            height = 32.dp
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        TactileChip(
                                            text = strings.v3.v38.audioTrackModeMix,
                                            selected = config.audioMode != AudioMode.MUTE && config.customAudioMode == CustomAudioTrackMode.MIX,
                                            onClick = {
                                                onUpdateConfig(config.copy(audioMode = AudioMode.COPY, customAudioMode = CustomAudioTrackMode.MIX, customAudioReplace = false))
                                            },
                                            modifier = Modifier.weight(1f),
                                            height = 32.dp
                                        )
                                        TactileChip(
                                            text = strings.v3.v38.audioTrackModeDual,
                                            selected = config.audioMode != AudioMode.MUTE && config.customAudioMode == CustomAudioTrackMode.DUAL_TRACK,
                                            onClick = {
                                                onUpdateConfig(config.copy(audioMode = AudioMode.COPY, customAudioMode = CustomAudioTrackMode.DUAL_TRACK, customAudioReplace = false))
                                            },
                                            modifier = Modifier.weight(1f),
                                            height = 32.dp
                                        )
                                    }
                                    if (config.audioMode != AudioMode.MUTE) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            TactileChip(
                                                text = if (config.customAudioUriString.isNullOrBlank()) strings.v3.pickMusicBtn else config.customAudioName.ifBlank { "Audio Selected" },
                                                selected = !config.customAudioUriString.isNullOrBlank(),
                                                onClick = onPickCustomAudio,
                                                modifier = Modifier.weight(1f),
                                                height = 34.dp
                                            )
                                            if (!config.customAudioUriString.isNullOrBlank()) {
                                                TactileChip(strings.watermarkClear, false, { onUpdateConfig(config.copy(customAudioUriString = null, customAudioName = "")) }, height = 34.dp)
                                            }
                                        }
                                        if (config.customAudioMode == CustomAudioTrackMode.MIX && !config.customAudioUriString.isNullOrBlank()) {
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text(strings.v3.origVolLabel, style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                                                Text(ltrIsolate("${(config.originalAudioVolume * 100).roundToInt()}%"), style = MinabMono.bodySmall, color = colors.accent)
                                            }
                                            Slider(
                                                value = config.originalAudioVolume,
                                                valueRange = 0f..1.5f,
                                                onValueChange = { onUpdateConfig(config.copy(originalAudioVolume = it)) },
                                                colors = SliderDefaults.colors(thumbColor = colors.accent, activeTrackColor = colors.accent)
                                            )
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text(strings.v3.musicVolLabel, style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                                                Text(ltrIsolate("${(config.musicAudioVolume * 100).roundToInt()}%"), style = MinabMono.bodySmall, color = colors.accent)
                                            }
                                            Slider(
                                                value = config.musicAudioVolume,
                                                valueRange = 0.1f..1.5f,
                                                onValueChange = { onUpdateConfig(config.copy(musicAudioVolume = it)) },
                                                colors = SliderDefaults.colors(thumbColor = colors.accent, activeTrackColor = colors.accent)
                                            )
                                        }
                                        if (config.customAudioMode == CustomAudioTrackMode.DUAL_TRACK && !config.customAudioUriString.isNullOrBlank()) {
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
                                        }
                                    }
                                }
                            }
                        }

                        // Item #8: Dedicated Interactive Freeform Video Crop Card + Fast GPU Badge + Aspect Presets
                        if (config.outputMode == OutputMode.FREEFORM_CROP) {
                            val fc = config.freeformCrop
                            val estCropW = ((primaryVideo.width * fc.widthFraction).roundToInt() / 2) * 2
                            val estCropH = ((primaryVideo.height * fc.heightFraction).roundToInt() / 2) * 2
                            val usingGpuCrop = !showOptionalCompression && HandBrakeCommandBuilder.canUseHardwareCrop(config, primaryVideo)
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
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(strings.v3.toolFreeformCropTitle, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = colors.ink)
                                            Text(
                                                text = ltrIsolate("${estCropW}×${estCropH} px"),
                                                style = MinabMono.bodySmall.copy(fontSize = 10.5.sp),
                                                color = colors.accent
                                            )
                                        }
                                        TextButton(onClick = {
                                            pendingResetAction = {
                                                onUpdateConfig(config.copy(freeformCrop = FreeformCropRect(), aspectCrop = AspectCropPreset.NONE))
                                            }
                                        }) {
                                            Text(strings.resetDefaultsBtn, style = MaterialTheme.typography.labelSmall, color = colors.danger)
                                        }
                                    }
                                    Text(
                                        text = if (usingGpuCrop) strings.v3.cropFastGpuBadge else "High quality (RF ${config.rf}) · Audio copy",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.success
                                    )
                                    Text(strings.v3.cropDragHint, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp), color = colors.inkMuted)
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        AspectCropPreset.entries.forEach { preset ->
                                            val label = if (preset == AspectCropPreset.NONE) "Free" else preset.label
                                            TactileChip(
                                                text = ltrIsolate(label),
                                                selected = config.aspectCrop == preset,
                                                onClick = {
                                                    val ratio = preset.ratio
                                                    val newRect = if (ratio == null) {
                                                        FreeformCropRect()
                                                    } else {
                                                        val srcRatio = primaryVideo.width.toFloat() / primaryVideo.height.coerceAtLeast(1)
                                                        if (srcRatio > ratio) {
                                                            val wf = (ratio / srcRatio).coerceIn(0.2f, 1f)
                                                            val lx = (1f - wf) / 2f
                                                            FreeformCropRect(left = lx, top = 0f, right = lx + wf, bottom = 1f)
                                                        } else {
                                                            val hf = (srcRatio / ratio).coerceIn(0.2f, 1f)
                                                            val ty = (1f - hf) / 2f
                                                            FreeformCropRect(left = 0f, top = ty, right = 1f, bottom = ty + hf)
                                                        }
                                                    }
                                                    onUpdateConfig(config.copy(aspectCrop = preset, freeformCrop = newRect))
                                                },
                                                modifier = Modifier.weight(1f),
                                                height = 29.dp
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { showCropFineTune = !showCropFineTune }
                                            .padding(vertical = 2.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = strings.v3.cropFineTuneLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.inkSecondary
                                        )
                                        Icon(
                                            imageVector = if (showCropFineTune) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                            contentDescription = null,
                                            tint = colors.inkSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    AnimatedVisibility(visible = showCropFineTune) {
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                CompactEdgeSlider(
                                                    label = "L",
                                                    value = fc.left,
                                                    valueRange = 0f..(fc.right - 0.15f).coerceAtLeast(0.05f),
                                                    onValueChange = { onUpdateConfig(config.copy(freeformCrop = fc.copy(left = it), aspectCrop = AspectCropPreset.NONE)) },
                                                    modifier = Modifier.weight(1f)
                                                )
                                                CompactEdgeSlider(
                                                    label = "R",
                                                    value = fc.right,
                                                    valueRange = (fc.left + 0.15f).coerceAtMost(0.95f)..1f,
                                                    onValueChange = { onUpdateConfig(config.copy(freeformCrop = fc.copy(right = it), aspectCrop = AspectCropPreset.NONE)) },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                CompactEdgeSlider(
                                                    label = "T",
                                                    value = fc.top,
                                                    valueRange = 0f..(fc.bottom - 0.15f).coerceAtLeast(0.05f),
                                                    onValueChange = { onUpdateConfig(config.copy(freeformCrop = fc.copy(top = it), aspectCrop = AspectCropPreset.NONE)) },
                                                    modifier = Modifier.weight(1f)
                                                )
                                                CompactEdgeSlider(
                                                    label = "B",
                                                    value = fc.bottom,
                                                    valueRange = (fc.top + 0.15f).coerceAtMost(0.95f)..1f,
                                                    onValueChange = { onUpdateConfig(config.copy(freeformCrop = fc.copy(bottom = it), aspectCrop = AspectCropPreset.NONE)) },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                    }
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

                        // Optional compression switch in focused mode for Trim, Crop & Merge
                        val supportsOptionalCompress = focusedToolMode && (
                            config.outputMode == OutputMode.LOSSLESS_TRIM ||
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
                                Switch(
                                    checked = showOptionalCompression,
                                    onCheckedChange = { enabled ->
                                        showOptionalCompression = enabled
                                        when (config.outputMode) {
                                            OutputMode.MERGE_VIDEOS -> onUpdateConfig(config.copy(mergeForceReencode = enabled))
                                            OutputMode.FREEFORM_CROP -> onUpdateConfig(
                                                config.copy(
                                                    cropForceReencode = enabled,
                                                    engine = if (enabled) CompressionEngine.SOFTWARE_FFMPEG else CompressionEngine.HARDWARE_MEDIACODEC,
                                                    rf = if (enabled) 26 else 21
                                                )
                                            )
                                            OutputMode.LOSSLESS_TRIM -> {
                                                if (enabled) {
                                                    onUpdateConfig(
                                                        config.copy(
                                                            trimForceReencode = true,
                                                            resolution = HandBrakeCommandBuilder.recommendedResolution(primaryVideo),
                                                            rf = HandBrakeCommandBuilder.recommendedRf(primaryVideo),
                                                            speed = EncoderSpeed.MEDIUM
                                                        )
                                                    )
                                                } else {
                                                    onUpdateConfig(
                                                        config.copy(
                                                            trimForceReencode = false,
                                                            resolution = TargetResolution.ORIGINAL,
                                                            audioMode = AudioMode.COPY,
                                                            rf = 18,
                                                            speed = EncoderSpeed.VERYFAST
                                                        )
                                                    )
                                                }
                                            }
                                            else -> Unit
                                        }
                                    }
                                )
                            }
                        }

                        // 2. Target Exact Size (MB) + Item #7: Playback Speed directly underneath
                        val showFullCompressControls = (!focusedToolMode || showOptionalCompression) &&
                            config.outputMode != OutputMode.LOSSLESS_REMUX &&
                            config.outputMode != OutputMode.EXTRACT_SUBTITLES &&
                            config.outputMode != OutputMode.AUDIO_TRACK_EDIT
                        if (showFullCompressControls) {
                        val isTargetSize = config.preset == CompressionPreset.TARGET_SIZE
                        Surface(
                            shape = RoundedCornerShape(MinabRadius.Card),
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                        // Only toggle preset mode — never overwrite user's resolution/codec/audio!
                                        onUpdateConfig(
                                            config.copy(
                                                preset = if (checked) CompressionPreset.TARGET_SIZE else CompressionPreset.BALANCED
                                            )
                                        )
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

                        HorizontalDivider(color = colors.border.copy(alpha = 0.6f))

                        // Item #7: Playback Speed inside Target Size / Speed Card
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
                        }
                        }

                        // 3. Compact Resolution Grid + Codec & Format in crisp bordered card
                        Surface(
                            shape = RoundedCornerShape(MinabRadius.Card),
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                        val pillLabel = if (choice.resolution == TargetResolution.ORIGINAL) {
                                            ltrIsolate("${primaryVideo.resolutionBadge} · ${strings.v3.v38.origMergedBadge}")
                                        } else {
                                            ltrIsolate(strings.resLabel[choice.resolution] ?: choice.resolution.name)
                                        }
                                        ResolutionGridPill(
                                            choice = choice,
                                            label = pillLabel,
                                            optimalTag = strings.optimalBadge,
                                            selected = config.customResolutionShortSide == null && config.resolution == choice.resolution,
                                            onClick = {
                                                if (choice.state == ResolutionTierState.UPSCALE_WARN) {
                                                    pendingUpscaleResolution = choice.resolution
                                                } else {
                                                    onUpdateConfig(
                                                        config.copy(
                                                            resolution = choice.resolution,
                                                            customResolutionShortSide = null,
                                                            allowUpscale = false
                                                        )
                                                    )
                                                }
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    repeat(3 - rowChoices.size) { Spacer(modifier = Modifier.weight(1f)) }
                                }
                            }

                            // Item 2: Slim Fine-Tune Resolution Slider (144p .. source shortSide)
                            val maxResSlider = primaryVideo.shortSide.coerceAtLeast(240).toFloat()
                            val curSliderShort = (HandBrakeCommandBuilder.effectiveTargetShortSide(config) ?: primaryVideo.shortSide)
                                .coerceIn(144, primaryVideo.shortSide.coerceAtLeast(240))
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = strings.v3.v38.customResSliderLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = colors.inkSecondary
                                )
                                Slider(
                                    value = curSliderShort.toFloat(),
                                    valueRange = 144f..maxResSlider,
                                    onValueChange = { raw ->
                                        val snapped = (((raw / 16f).roundToInt() * 16).coerceIn(144, maxResSlider.toInt()))
                                        if (snapped >= maxResSlider.toInt() - 12) {
                                            onUpdateConfig(config.copy(resolution = TargetResolution.ORIGINAL, customResolutionShortSide = null, allowUpscale = false))
                                        } else {
                                            onUpdateConfig(config.copy(customResolutionShortSide = snapped, allowUpscale = false))
                                        }
                                    },
                                    colors = SliderDefaults.colors(thumbColor = colors.accent, activeTrackColor = colors.accent),
                                    modifier = Modifier.weight(1f).height(22.dp)
                                )
                                Text(
                                    text = ltrIsolate("${curSliderShort}p"),
                                    style = MinabMono.bodySmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                    color = if (config.customResolutionShortSide != null) colors.accent else colors.inkSecondary
                                )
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
                        }

                        // 4. Bitrate / Quality RF Slider Card
                        Surface(
                            shape = RoundedCornerShape(MinabRadius.Card),
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                        }

                        // 5. Sound Toggle + Inline Audio Quality Strip Card
                        Surface(
                            shape = RoundedCornerShape(MinabRadius.Card),
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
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
                            val estSizeStr = if (estimate.estimatedOutputMb < 1f) {
                                "~${(estimate.estimatedOutputMb * 1024f).roundToInt().coerceAtLeast(1)} KB"
                            } else {
                                "~${formatMb(estimate.estimatedOutputMb)}"
                            }
                            val ctaLabel = when {
                                config.outputMode != OutputMode.COMPRESS_VIDEO ->
                                    "${strings.outputModeNames[config.outputMode] ?: strings.startCompression} · ${ltrIsolate(estSizeStr)}"
                                videos.size > 1 ->
                                    "${strings.startQueueCompression(videos.size)} · ${ltrIsolate(estSizeStr)}"
                                else ->
                                    "${strings.startCompression} · ${ltrIsolate("$estSizeStr · ~${formatEtaDuration(estimate.estimatedTimeSec)}")}"
                            }
                            val ctaEnabled = config.outputMode != OutputMode.EXTRACT_SUBTITLES || primaryVideo.subtitleTrackCount > 0
                            EditorialPrimaryButton(
                                text = ctaLabel,
                                icon = Icons.Rounded.PlayArrow,
                                enabled = ctaEnabled,
                                accentOverride = if (isHw) colors.hardwareAccent else colors.accent,
                                onClick = {
                                    isInlinePlaying = false
                                    showOutputNameDialog = true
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
                                showOutputNameDialog = true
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
                        onStartCompression(null)
                    }) { Text(strings.test5sUseAndStart, color = colors.accent, fontWeight = FontWeight.Bold) }
                },
                dismissButton = { TextButton(onClick = onDismiss5sTest) { Text(strings.close) } }
            )
        }
    }

    if (showOutputNameDialog && primaryVideo != null) {
        val opTag = MediaStoreOutputManager.operationTagFor(config.outputMode)
        val nextSeq = opSeqMap[opTag] ?: 1
        val defaultBase = MediaStoreOutputManager.formatSequentialName(primaryVideo.displayName, nextSeq, opTag)
        OutputFileNameDialog(
            initialBaseName = defaultBase,
            extension = HandBrakeCommandBuilder.outputExtension(config),
            title = strings.v3.outputNameDialogTitle,
            hint = strings.v3.outputNameHint,
            confirmLabel = strings.v3.outputNameConfirmBtn,
            cancelLabel = strings.cancelBtn,
            onDismiss = { showOutputNameDialog = false },
            onConfirm = { customName ->
                showOutputNameDialog = false
                // In batch non-merge mode, if user kept the pre-filled default base unchanged,
                // pass null so each video keeps its OWN source name + independent sequential suffix!
                val resolvedCustom = if (videos.size > 1 && config.outputMode != OutputMode.MERGE_VIDEOS &&
                    (customName == null || customName.trim() == defaultBase)
                ) {
                    null
                } else {
                    customName
                }
                onStartCompression(resolvedCustom)
            }
        )
    }

    if (showLeaveConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showLeaveConfirmDialog = false },
            containerColor = colors.surface,
            title = { Text(strings.v3.help.leaveStudioTitle, color = colors.ink, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.v3.help.leaveStudioBody, style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary)
                    EditorialPrimaryButton(
                        text = strings.v3.v38.saveAsDraftBtn,
                        onClick = {
                            showLeaveConfirmDialog = false
                            isInlinePlaying = false
                            onSaveDraft()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        height = 42.dp
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showLeaveConfirmDialog = false
                    isInlinePlaying = false
                    onBack()
                }) {
                    Text(strings.v3.v38.discardLeaveBtn, color = colors.danger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLeaveConfirmDialog = false }) {
                    Text(strings.v3.help.leaveStudioStay, color = colors.ink)
                }
            }
        )
    }

    val resetAction = pendingResetAction
    if (resetAction != null) {
        ConfirmResetDialog(
            title = strings.v3.resetSectionTitle,
            body = strings.v3.resetSectionBody,
            confirmLabel = strings.v3.resetConfirmBtn,
            cancelLabel = strings.cancelBtn,
            onDismiss = { pendingResetAction = null },
            onConfirm = {
                pendingResetAction = null
                resetAction()
            }
        )
    }
}

@Composable
private fun CompactEdgeSlider(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalMinabColors.current
    Row(
        modifier = modifier.height(26.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = MinabMono.bodySmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
            color = colors.inkSecondary
        )
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            valueRange = valueRange,
            onValueChange = onValueChange,
            colors = SliderDefaults.colors(
                thumbColor = colors.success,
                activeTrackColor = colors.success,
                inactiveTrackColor = colors.borderStrong
            ),
            modifier = Modifier.weight(1f)
        )
        Text(
            text = ltrIsolate("${(value * 100).roundToInt()}%"),
            style = MinabMono.bodySmall.copy(fontSize = 9.5.sp),
            color = colors.accent
        )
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
    val currentOnRfChange by rememberUpdatedState(onRfChange)
    val minRf = 16f
    val maxRf = 32f
    val fraction = ((maxRf - rf.coerceIn(16, 32)) / (maxRf - minRf)).coerceIn(0f, 1f)

    fun updateFromX(xPx: Float, widthPx: Float, padPx: Float) {
        val usable = (widthPx - padPx * 2f).coerceAtLeast(1f)
        val norm = ((xPx - padPx) / usable).coerceIn(0f, 1f)
        val mappedRf = (maxRf - norm * (maxRf - minRf)).roundToInt().coerceIn(16, 32)
        currentOnRfChange(mappedRf)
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

@Composable
private fun InteractiveCropOverlay(
    videoWidth: Int,
    videoHeight: Int,
    crop: FreeformCropRect,
    onCropChange: (FreeformCropRect) -> Unit,
    accentColor: Color
) {
    val currentCrop by rememberUpdatedState(crop)
    val currentOnChange by rememberUpdatedState(onCropChange)
    var dragMode by remember { mutableStateOf(0) } // 0=none, 1=TL, 2=TR, 3=BL, 4=BR, 5=MOVE

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val boxW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val boxH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val srcRatio = (videoWidth.toFloat() / videoHeight.coerceAtLeast(1).toFloat()).coerceIn(0.25f, 4f)
        val boxRatio = boxW / boxH
        val dispW: Float
        val dispH: Float
        val offX: Float
        val offY: Float
        if (srcRatio > boxRatio) {
            dispW = boxW
            dispH = boxW / srcRatio
            offX = 0f
            offY = (boxH - dispH) / 2f
        } else {
            dispH = boxH
            dispW = boxH * srcRatio
            offX = (boxW - dispW) / 2f
            offY = 0f
        }
        val density = LocalDensity.current

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(videoWidth, videoHeight) {
                    val touchPx = with(density) { 28.dp.toPx() }
                    detectDragGestures(
                        onDragStart = { start ->
                            val c = currentCrop
                            val l = offX + c.left * dispW
                            val t = offY + c.top * dispH
                            val r = offX + c.right * dispW
                            val b = offY + c.bottom * dispH
                            dragMode = when {
                                abs(start.x - l) < touchPx && abs(start.y - t) < touchPx -> 1
                                abs(start.x - r) < touchPx && abs(start.y - t) < touchPx -> 2
                                abs(start.x - l) < touchPx && abs(start.y - b) < touchPx -> 3
                                abs(start.x - r) < touchPx && abs(start.y - b) < touchPx -> 4
                                start.x in l..r && start.y in t..b -> 5
                                else -> 0
                            }
                        },
                        onDragEnd = { dragMode = 0 },
                        onDragCancel = { dragMode = 0 },
                        onDrag = { change, delta ->
                            if (dragMode == 0) return@detectDragGestures
                            change.consume()
                            val dx = delta.x / dispW
                            val dy = delta.y / dispH
                            val c = currentCrop
                            val minSize = 0.15f
                            val next = when (dragMode) {
                                1 -> c.copy(
                                    left = (c.left + dx).coerceIn(0f, c.right - minSize),
                                    top = (c.top + dy).coerceIn(0f, c.bottom - minSize)
                                )
                                2 -> c.copy(
                                    right = (c.right + dx).coerceIn(c.left + minSize, 1f),
                                    top = (c.top + dy).coerceIn(0f, c.bottom - minSize)
                                )
                                3 -> c.copy(
                                    left = (c.left + dx).coerceIn(0f, c.right - minSize),
                                    bottom = (c.bottom + dy).coerceIn(c.top + minSize, 1f)
                                )
                                4 -> c.copy(
                                    right = (c.right + dx).coerceIn(c.left + minSize, 1f),
                                    bottom = (c.bottom + dy).coerceIn(c.top + minSize, 1f)
                                )
                                5 -> {
                                    val w = c.right - c.left
                                    val h = c.bottom - c.top
                                    val nl = (c.left + dx).coerceIn(0f, 1f - w)
                                    val nt = (c.top + dy).coerceIn(0f, 1f - h)
                                    FreeformCropRect(nl, nt, nl + w, nt + h)
                                }
                                else -> c
                            }
                            currentOnChange(next)
                        }
                    )
                }
        ) {
            val l = offX + crop.left * dispW
            val t = offY + crop.top * dispH
            val r = offX + crop.right * dispW
            val b = offY + crop.bottom * dispH
            val mask = Color.Black.copy(alpha = 0.56f)
            // Darken outside region strictly inside displayed video bounds
            drawRect(mask, Offset(offX, offY), Size(dispW, (t - offY).coerceAtLeast(0f)))
            drawRect(mask, Offset(offX, b), Size(dispW, (offY + dispH - b).coerceAtLeast(0f)))
            drawRect(mask, Offset(offX, t), Size((l - offX).coerceAtLeast(0f), (b - t).coerceAtLeast(0f)))
            drawRect(mask, Offset(r, t), Size((offX + dispW - r).coerceAtLeast(0f), (b - t).coerceAtLeast(0f)))

            // Rule of thirds grid
            val cw = (r - l).coerceAtLeast(1f)
            val ch = (b - t).coerceAtLeast(1f)
            val gridColor = Color.White.copy(alpha = 0.35f)
            drawLine(gridColor, Offset(l + cw / 3f, t), Offset(l + cw / 3f, b), 1.dp.toPx())
            drawLine(gridColor, Offset(l + cw * 2f / 3f, t), Offset(l + cw * 2f / 3f, b), 1.dp.toPx())
            drawLine(gridColor, Offset(l, t + ch / 3f), Offset(r, t + ch / 3f), 1.dp.toPx())
            drawLine(gridColor, Offset(l, t + ch * 2f / 3f), Offset(r, t + ch * 2f / 3f), 1.dp.toPx())

            // Outer border + crisp corner handles
            drawRect(accentColor, Offset(l, t), Size(cw, ch), style = Stroke(width = 2.dp.toPx()))
            val hr = 7.dp.toPx()
            listOf(Offset(l, t), Offset(r, t), Offset(l, b), Offset(r, b)).forEach { pt ->
                drawCircle(Color.White, hr, pt)
                drawCircle(accentColor, hr - 2.dp.toPx(), pt)
            }
        }
    }
}

@Composable
private fun MergeLayoutPreviewBox(
    videos: List<VideoInfo>,
    layout: MergeLayout,
    previewLabel: String,
    height: androidx.compose.ui.unit.Dp = 198.dp,
    mutedIndices: Set<Int> = emptySet(),
    clipVolumes: Map<Int, Float> = emptyMap(),
    onToggleClipMute: (Int) -> Unit = {}
) {
    val context = LocalContext.current
    val colors = LocalMinabColors.current
    var isPlaying by remember(videos, layout) { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF0A0B0D))
    ) {
        if (isPlaying && videos.all { it.uri != null }) {
            when (layout) {
                MergeLayout.SEQUENTIAL -> {
                    val seqExo = remember(videos) {
                        ExoPlayer.Builder(context).build().apply {
                            setMediaItems(videos.mapNotNull { it.uri?.let(MediaItem::fromUri) })
                            repeatMode = ExoPlayer.REPEAT_MODE_ALL
                            prepare()
                            playWhenReady = true
                        }
                    }
                    DisposableEffect(seqExo) { onDispose { seqExo.release() } }
                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                player = seqExo
                                useController = true
                                layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
                MergeLayout.SIDE_BY_SIDE, MergeLayout.TOP_BOTTOM -> {
                    val firstUri = videos[0].uri!!
                    val secondUri = videos[1].uri!!
                    val p1 = remember(firstUri) {
                        ExoPlayer.Builder(context).build().apply {
                            setMediaItem(MediaItem.fromUri(firstUri))
                            repeatMode = ExoPlayer.REPEAT_MODE_ONE
                            prepare()
                            playWhenReady = true
                        }
                    }
                    val p2 = remember(secondUri) {
                        ExoPlayer.Builder(context).build().apply {
                            setMediaItem(MediaItem.fromUri(secondUri))
                            repeatMode = ExoPlayer.REPEAT_MODE_ONE
                            prepare()
                            playWhenReady = true
                        }
                    }
                    LaunchedEffect(p1, p2, mutedIndices, clipVolumes) {
                        val v0 = if (0 in mutedIndices) 0f else (clipVolumes[0] ?: 1f).coerceIn(0f, 1.5f)
                        val v1 = if (1 in mutedIndices) 0f else (clipVolumes[1] ?: 1f).coerceIn(0f, 1.5f)
                        p1.volume = v0.coerceIn(0f, 1f)
                        p2.volume = v1.coerceIn(0f, 1f)
                    }
                    DisposableEffect(p1, p2) {
                        onDispose {
                            p1.release()
                            p2.release()
                        }
                    }
                    if (layout == MergeLayout.SIDE_BY_SIDE) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                AndroidView(factory = { ctx -> PlayerView(ctx).apply { player = p1; useController = false } }, modifier = Modifier.fillMaxSize())
                                MergeSpeakerOverlay(
                                    muted = 0 in mutedIndices,
                                    onClick = { onToggleClipMute(0) },
                                    modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp)
                                )
                            }
                            Box(modifier = Modifier.width(1.5.dp).fillMaxHeight().background(Color.White.copy(alpha = 0.5f)))
                            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                AndroidView(factory = { ctx -> PlayerView(ctx).apply { player = p2; useController = false } }, modifier = Modifier.fillMaxSize())
                                MergeSpeakerOverlay(
                                    muted = 1 in mutedIndices,
                                    onClick = { onToggleClipMute(1) },
                                    modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp)
                                )
                            }
                        }
                    } else {
                        Column(modifier = Modifier.fillMaxSize()) {
                            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                AndroidView(factory = { ctx -> PlayerView(ctx).apply { player = p1; useController = false } }, modifier = Modifier.fillMaxSize())
                                MergeSpeakerOverlay(
                                    muted = 0 in mutedIndices,
                                    onClick = { onToggleClipMute(0) },
                                    modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp)
                                )
                            }
                            Box(modifier = Modifier.height(1.5.dp).fillMaxWidth().background(Color.White.copy(alpha = 0.5f)))
                            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                AndroidView(factory = { ctx -> PlayerView(ctx).apply { player = p2; useController = false } }, modifier = Modifier.fillMaxSize())
                                MergeSpeakerOverlay(
                                    muted = 1 in mutedIndices,
                                    onClick = { onToggleClipMute(1) },
                                    modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // Static Thumbnail Collage reflecting the exact active merge layout
            when (layout) {
                MergeLayout.SIDE_BY_SIDE -> {
                    Row(modifier = Modifier.fillMaxSize()) {
                        videos.take(3).forEachIndexed { idx, v ->
                            if (idx > 0) Box(modifier = Modifier.width(1.5.dp).fillMaxHeight().background(Color.White.copy(alpha = 0.7f)))
                            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                if (v.thumbnail != null) {
                                    Image(v.thumbnail.asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                }
                                Surface(shape = RoundedCornerShape(4.dp), color = Color.Black.copy(alpha = 0.65f), modifier = Modifier.align(Alignment.BottomStart).padding(6.dp)) {
                                    Text("#${idx + 1}", style = MinabMono.bodySmall.copy(fontSize = 10.sp), color = Color.White, modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp))
                                }
                                MergeSpeakerOverlay(
                                    muted = idx in mutedIndices,
                                    onClick = { onToggleClipMute(idx) },
                                    modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp)
                                )
                            }
                        }
                    }
                }
                MergeLayout.TOP_BOTTOM -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        videos.take(3).forEachIndexed { idx, v ->
                            if (idx > 0) Box(modifier = Modifier.height(1.5.dp).fillMaxWidth().background(Color.White.copy(alpha = 0.7f)))
                            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                if (v.thumbnail != null) {
                                    Image(v.thumbnail.asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                }
                                Surface(shape = RoundedCornerShape(4.dp), color = Color.Black.copy(alpha = 0.65f), modifier = Modifier.align(Alignment.BottomStart).padding(6.dp)) {
                                    Text("#${idx + 1}", style = MinabMono.bodySmall.copy(fontSize = 10.sp), color = Color.White, modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp))
                                }
                                MergeSpeakerOverlay(
                                    muted = idx in mutedIndices,
                                    onClick = { onToggleClipMute(idx) },
                                    modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp)
                                )
                            }
                        }
                    }
                }
                MergeLayout.SEQUENTIAL -> {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        videos.take(4).forEachIndexed { idx, v ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(0.86f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                            ) {
                                if (v.thumbnail != null) {
                                    Image(v.thumbnail.asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                }
                                Surface(shape = RoundedCornerShape(4.dp), color = Color.Black.copy(alpha = 0.7f), modifier = Modifier.align(Alignment.BottomStart).padding(4.dp)) {
                                    Text("#${idx + 1}", style = MinabMono.bodySmall.copy(fontSize = 9.5.sp), color = Color.White, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
                                }
                                MergeSpeakerOverlay(
                                    muted = idx in mutedIndices,
                                    onClick = { onToggleClipMute(idx) },
                                    modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (videos.all { it.uri != null }) {
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.94f),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(46.dp)
                        .clip(CircleShape)
                        .clickable { isPlaying = true }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.PlayArrow, null, tint = Color(0xFF101216), modifier = Modifier.size(26.dp))
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(6.dp),
            color = Color.Black.copy(alpha = 0.68f),
            modifier = Modifier.align(Alignment.TopStart).padding(8.dp)
        ) {
            Text(
                text = "$previewLabel (${videos.size})",
                style = MinabMono.bodySmall.copy(fontSize = 10.sp),
                color = Color.White,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
            )
        }
        if (isPlaying) {
            Surface(
                shape = CircleShape,
                color = colors.accent.copy(alpha = 0.9f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .clip(CircleShape)
                    .clickable { isPlaying = false }
            ) {
                Icon(Icons.Rounded.Close, null, tint = Color.White, modifier = Modifier.padding(4.dp).size(15.dp))
            }
        }
    }
}

@Composable
private fun MergeSpeakerOverlay(
    muted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalMinabColors.current
    Surface(
        shape = CircleShape,
        color = if (muted) colors.danger.copy(alpha = 0.88f) else Color.Black.copy(alpha = 0.68f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.55f)),
        modifier = modifier
            .size(28.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = if (muted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

@Composable
private fun AudioExtract10sABPlayer(
    sample: com.pocketbrake.app.engine.SoftwareFfmpegCompressor.AudioExtractSampleResult,
    specLabel: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalMinabColors.current
    val v38 = LocalAppStrings.current.v3.v38

    var listenOutput by remember(sample.encodedFile.absolutePath) { mutableStateOf(true) }
    var isPlaying by remember(sample.encodedFile.absolutePath) { mutableStateOf(false) }
    var posMs by remember(sample.encodedFile.absolutePath) { mutableLongStateOf(0L) }
    var durMs by remember(sample.encodedFile.absolutePath) { mutableLongStateOf((sample.durationSec * 1000f).toLong().coerceAtLeast(1000L)) }

    val origPlayer = remember(sample.originalFile.absolutePath) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(Uri.fromFile(sample.originalFile)))
            repeatMode = Player.REPEAT_MODE_ONE
            volume = 0f
            prepare()
        }
    }
    val outPlayer = remember(sample.encodedFile.absolutePath) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(Uri.fromFile(sample.encodedFile)))
            repeatMode = Player.REPEAT_MODE_ONE
            volume = 1f
            prepare()
        }
    }

    DisposableEffect(origPlayer, outPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) { isPlaying = playing }
        }
        outPlayer.addListener(listener)
        onDispose {
            outPlayer.removeListener(listener)
            origPlayer.release()
            outPlayer.release()
        }
    }

    LaunchedEffect(listenOutput, origPlayer, outPlayer) {
        origPlayer.volume = if (listenOutput) 0f else 1f
        outPlayer.volume = if (listenOutput) 1f else 0f
    }

    LaunchedEffect(origPlayer, outPlayer) {
        while (true) {
            val d = outPlayer.duration.coerceAtLeast(durMs)
            val p = outPlayer.currentPosition.coerceAtLeast(0L)
            durMs = d
            posMs = p
            if (outPlayer.isPlaying && abs(origPlayer.currentPosition - p) > 140L) {
                origPlayer.seekTo(p)
            }
            delay(100L)
        }
    }

    val origKb = (sample.origBytes / 1024L).coerceAtLeast(1L)
    val outKb = (sample.encodedBytes / 1024L).coerceAtLeast(1L)
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = colors.accentSoft.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.40f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(ltrIsolate(specLabel), style = MinabMono.bodySmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold), color = colors.accent, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                IconButton(onClick = onDismiss, modifier = Modifier.size(22.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = null, tint = colors.inkSecondary, modifier = Modifier.size(14.dp))
                }
            }
            Row(modifier = Modifier.fillMaxWidth().clip(CircleShape).background(colors.surface).padding(3.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                listOf(false to "Orig · ${origKb} KB", true to "Out · ${outKb} KB").forEach { (isOut, lbl) ->
                    val sel = listenOutput == isOut
                    Surface(
                        shape = CircleShape,
                        color = if (sel) (if (isOut) colors.success else colors.accent) else Color.Transparent,
                        modifier = Modifier.weight(1f).height(30.dp).clip(CircleShape).clickable { listenOutput = isOut }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(ltrIsolate(lbl), style = MinabMono.bodySmall.copy(fontSize = 10.5.sp, fontWeight = FontWeight.Bold), color = if (sel) Color.White else colors.inkSecondary)
                        }
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    shape = CircleShape,
                    color = if (listenOutput) colors.success else colors.accent,
                    modifier = Modifier.size(32.dp).clip(CircleShape).clickable {
                        val next = !outPlayer.playWhenReady
                        outPlayer.playWhenReady = next
                        origPlayer.playWhenReady = next
                        if (next) origPlayer.seekTo(outPlayer.currentPosition)
                    }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
                Slider(
                    value = posMs.toFloat().coerceIn(0f, durMs.toFloat()),
                    valueRange = 0f..durMs.toFloat(),
                    onValueChange = { t ->
                        val ms = t.toLong()
                        posMs = ms; outPlayer.seekTo(ms); origPlayer.seekTo(ms)
                    },
                    colors = SliderDefaults.colors(thumbColor = colors.accent, activeTrackColor = colors.accent),
                    modifier = Modifier.weight(1f).height(24.dp)
                )
                Text(ltrIsolate("${formatClockMs(posMs)}/${formatClockMs(durMs)}"), style = MinabMono.bodySmall.copy(fontSize = 9.5.sp), color = colors.inkSecondary)
            }
            Text(v38.compareAudioSwitchHint, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp), color = colors.inkMuted)
        }
    }
}
