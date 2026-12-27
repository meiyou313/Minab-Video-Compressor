package com.pocketbrake.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallMerge
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.BrandingWatermark
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CallSplit
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GifBox
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketbrake.app.data.UpdateCheckResult
import com.pocketbrake.app.data.UpdateDownloadState
import com.pocketbrake.app.data.UpdateDownloader
import com.pocketbrake.app.model.AudioStudioTab
import com.pocketbrake.app.model.CompressionProgress
import com.pocketbrake.app.model.CompressionRecord
import com.pocketbrake.app.model.CompressionState
import com.pocketbrake.app.model.ImageStudioTab
import com.pocketbrake.app.model.OutputMode
import com.pocketbrake.app.ui.components.MinabBrandMark
import com.pocketbrake.app.ui.components.SectionOverline
import com.pocketbrake.app.ui.components.SleekUpdateProgressBar
import com.pocketbrake.app.ui.components.formatBytesReadable
import com.pocketbrake.app.ui.components.formatPercentDelta
import com.pocketbrake.app.ui.components.formatSizeArrow
import com.pocketbrake.app.ui.components.ltrIsolate
import com.pocketbrake.app.ui.components.rememberVideoThumbnail
import com.pocketbrake.app.ui.i18n.LocalAppStrings
import com.pocketbrake.app.ui.theme.LocalMinabColors
import com.pocketbrake.app.ui.theme.MinabMono
import com.pocketbrake.app.ui.theme.MinabRadius
import com.pocketbrake.app.ui.theme.MinabSpace
import com.pocketbrake.app.ui.theme.rememberReducedMotion
import com.pocketbrake.app.ui.theme.staggeredEntrance

private sealed interface SourceSheetRequest {
    data object Single : SourceSheetRequest
    data object Batch : SourceSheetRequest
    data class Tool(val mode: OutputMode, val title: String, val openProTab: Int? = null) : SourceSheetRequest
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    totalBytesSaved: Long,
    totalCompressedCount: Int,
    recentRecords: List<CompressionRecord>,
    activeProgress: CompressionProgress,
    bugErrorCount: Int,
    activeTabIndex: Int = 0,
    onSelectTab: (Int) -> Unit = {},
    homeAddButtonScale: Float = 1.45f,
    toolsFilterIndex: Int = 0,
    onSelectToolsFilter: (Int) -> Unit = {},
    toolsScrollIndex: Int = 0,
    toolsScrollOffset: Int = 0,
    onSaveToolsScroll: (Int, Int) -> Unit = { _, _ -> },
    onOpenSettings: () -> Unit,
    onPickSingleVideo: () -> Unit,
    onPickSingleFile: () -> Unit,
    onPickBatchGallery: () -> Unit,
    onPickBatchFiles: () -> Unit,
    onLaunchToolFromGallery: (OutputMode, Int?) -> Unit,
    onLaunchToolFromFiles: (OutputMode, Int?) -> Unit,
    onResumeProcessingView: () -> Unit,
    onOpenRecord: (CompressionRecord) -> Unit,
    availableUpdate: UpdateCheckResult.UpdateAvailable? = null,
    updateDownloadState: UpdateDownloadState = UpdateDownloadState.Idle,
    onDownloadUpdate: (UpdateCheckResult.UpdateAvailable) -> Unit = {},
    onCancelUpdateDownload: () -> Unit = {},
    onInstallReadyApk: (java.io.File) -> Unit = {},
    onDismissUpdateBanner: () -> Unit = {},
    onOpenAudioStudio: (AudioStudioTab) -> Unit = {},
    onOpenImageStudio: (ImageStudioTab) -> Unit = {},
    onOpenMediaInfo: (String) -> Unit = {},
    onClearHistoryParts: (Boolean, Boolean) -> Unit = { _, _ -> }
) {
    val colors = LocalMinabColors.current
    val strings = LocalAppStrings.current
    val reducedMotion = rememberReducedMotion()
    var outputFilterIndex by rememberSaveable { mutableIntStateOf(0) }
    var changelogExpanded by remember { mutableStateOf(false) }
    var pendingSourceSheet by remember { mutableStateOf<SourceSheetRequest?>(null) }
    var showClearHistoryDialog by remember { mutableStateOf(false) }
    val toolsListState = rememberLazyListState(
        initialFirstVisibleItemIndex = toolsScrollIndex,
        initialFirstVisibleItemScrollOffset = toolsScrollOffset
    )
    LaunchedEffect(toolsListState.isScrollInProgress) {
        if (!toolsListState.isScrollInProgress) {
            onSaveToolsScroll(toolsListState.firstVisibleItemIndex, toolsListState.firstVisibleItemScrollOffset)
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            onSaveToolsScroll(toolsListState.firstVisibleItemIndex, toolsListState.firstVisibleItemScrollOffset)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Masthead: Golden Bird Logo + English "Minab Video Compressor" + Settings
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = MinabSpace.Lg, vertical = MinabSpace.Sm)
                .staggeredEntrance(0, reducedMotion),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                MinabBrandMark(containerSize = 36.dp)
                Text(
                    text = ltrIsolate(strings.appName),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(onClick = onOpenSettings) {
                Box {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = strings.settingsTitle,
                        tint = colors.inkSecondary
                    )
                    if (bugErrorCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 2.dp, y = (-2).dp)
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(colors.danger)
                        )
                    }
                }
            }
        }

        // Floating Rounded Green Auto-Update Card with modern progress bar + inline expandable Changelog
        AnimatedVisibility(
            visible = availableUpdate != null,
            enter = fadeIn() + slideInVertically(),
            exit = androidx.compose.animation.fadeOut()
        ) {
            availableUpdate?.let { upd ->
                val context = LocalContext.current
                val greenDark = Color(0xFF15803D)
                val greenFill = Color(0xFF16A34A)
                val bannerFg = if (colors.isDark) Color(0xFF86EFAC) else Color(0xFF14532D)
                val dl = updateDownloadState
                val partialBytes = remember(upd.latestVersion, dl) {
                    if (dl is UpdateDownloadState.Idle || dl is UpdateDownloadState.Error) {
                        UpdateDownloader.partialDownloadBytes(context, upd.latestVersion)
                    } else 0L
                }
                val cleanChangelogLines = remember(upd.changelog) {
                    upd.changelog.lines()
                        .map { it.trim().removePrefix("- ").removePrefix("* ").removePrefix("• ").trim() }
                        .filter { it.isNotBlank() && !it.startsWith("#") }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = greenDark.copy(alpha = if (colors.isDark) 0.22f else 0.10f),
                    border = BorderStroke(1.dp, greenFill.copy(alpha = 0.42f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = MinabSpace.Lg, vertical = 4.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                tint = greenDark,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = when (dl) {
                                    is UpdateDownloadState.Error -> strings.v3.updateDownloadFailed
                                    else -> strings.v3.updateBannerShort
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (dl is UpdateDownloadState.Error) colors.danger else bannerFg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = greenFill.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, greenFill.copy(alpha = 0.40f))
                            ) {
                                Text(
                                    text = ltrIsolate("v${upd.latestVersion}"),
                                    style = MinabMono.bodySmall.copy(fontSize = 10.5.sp, fontWeight = FontWeight.Bold),
                                    color = bannerFg,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            when (dl) {
                                is UpdateDownloadState.Downloading -> {
                                    val pctStr = if (dl.progressFraction >= 0f) "${(dl.progressFraction * 100).toInt()}%" else "..."
                                    Text(
                                        text = ltrIsolate(pctStr),
                                        style = MinabMono.bodySmall.copy(fontSize = 10.5.sp, fontWeight = FontWeight.Bold),
                                        color = bannerFg,
                                        softWrap = false
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = colors.danger.copy(alpha = 0.15f),
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable { onCancelUpdateDownload() }
                                    ) {
                                        Text(
                                            text = strings.cancelBtn,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                            color = colors.danger,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                is UpdateDownloadState.ReadyToInstall -> {
                                    Surface(
                                        shape = CircleShape,
                                        color = greenFill,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable { onInstallReadyApk(dl.apkFile) }
                                    ) {
                                        Text(
                                            text = strings.v3.installUpdateBtn,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp, fontWeight = FontWeight.Bold),
                                            color = Color.White,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                else -> {
                                    Surface(
                                        shape = CircleShape,
                                        color = greenFill,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable { onDownloadUpdate(upd) }
                                    ) {
                                        Text(
                                            text = when {
                                                partialBytes > 0L -> strings.v3.resumeDownloadBtn
                                                dl is UpdateDownloadState.Error -> strings.retryBtn
                                                else -> strings.updateDownloadBtn
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp, fontWeight = FontWeight.Bold),
                                            color = Color.White,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                            if (dl !is UpdateDownloadState.Downloading) {
                                IconButton(
                                    onClick = onDismissUpdateBanner,
                                    modifier = Modifier.size(22.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = strings.close,
                                        tint = bannerFg,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }

                        if (dl is UpdateDownloadState.Downloading) {
                            val mbDone = String.format(java.util.Locale.US, "%.1f", dl.downloadedBytes / (1024f * 1024f))
                            val mbTotal = if (dl.totalBytes > 0L) String.format(java.util.Locale.US, " / %.1f MB", dl.totalBytes / (1024f * 1024f)) else " MB"
                            val speedStr = if (dl.bytesPerSec > 0L) String.format(java.util.Locale.US, " · %.1f MB/s", dl.bytesPerSec / (1024f * 1024f)) else ""
                            SleekUpdateProgressBar(fraction = dl.progressFraction)
                            Text(
                                text = ltrIsolate("$mbDone$mbTotal$speedStr"),
                                style = MinabMono.bodySmall.copy(fontSize = 10.sp),
                                color = bannerFg
                            )
                        }

                        if (cleanChangelogLines.isNotEmpty()) {
                            AnimatedVisibility(visible = changelogExpanded) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = colors.surface.copy(alpha = if (colors.isDark) 0.55f else 0.72f),
                                    border = BorderStroke(1.dp, greenFill.copy(alpha = 0.25f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = 104.dp)
                                            .verticalScroll(rememberScrollState())
                                            .padding(horizontal = 9.dp, vertical = 6.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        cleanChangelogLines.forEach { line ->
                                            Text(
                                                text = "• $line",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp, lineHeight = 14.sp),
                                                color = colors.ink
                                            )
                                        }
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { changelogExpanded = !changelogExpanded }
                                    .padding(vertical = 1.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = strings.v3.changelogBtn,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                                    color = bannerFg
                                )
                                Icon(
                                    imageVector = if (changelogExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = bannerFg,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Inline Active Job Strip (when running in background)
        AnimatedVisibility(
            visible = activeProgress.state == CompressionState.RUNNING ||
                activeProgress.state == CompressionState.PROBING,
            enter = fadeIn() + slideInVertically()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onResumeProcessingView)
                    .background(colors.accentSoft)
                    .padding(horizontal = MinabSpace.Lg, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.bgRunningBanner,
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.ink
                        )
                        Text(
                            text = "${ltrIsolate(activeProgress.currentFileName)} · ${strings.bgTapReturn}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = ltrIsolate("${(activeProgress.progressFraction * 100).toInt()}%"),
                        style = MinabMono.metric,
                        color = colors.accent
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { activeProgress.progressFraction.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape),
                    color = colors.accent,
                    trackColor = colors.surface
                )
            }
        }

        // Active Tab Body
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (activeTabIndex) {
                // TAB 0: HOME (Calm Single Picker '+' from Gallery + Single File Manager Box below)
                0 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = MinabSpace.Lg, vertical = MinabSpace.Md),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Spacer(modifier = Modifier.weight(1f))

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.staggeredEntrance(1, reducedMotion)
                        ) {
                            val addScale = homeAddButtonScale.coerceIn(1.0f, 2.0f)
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size((116f * addScale).dp)
                                    .clip(CircleShape)
                                    .background(colors.accent.copy(alpha = 0.10f))
                                    .border(1.5.dp, colors.accent.copy(alpha = 0.28f), CircleShape)
                                    .clickable { pendingSourceSheet = SourceSheetRequest.Single }
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = colors.accent,
                                    shadowElevation = 6.dp,
                                    modifier = Modifier.size((84f * addScale).dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = strings.pickVideoBtn,
                                            tint = Color.White,
                                            modifier = Modifier.size((40f * addScale).dp)
                                        )
                                    }
                                }
                            }

                            Text(
                                text = strings.tapToSelectVideo,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.ink
                            )
                        }

                        Spacer(modifier = Modifier.weight(1.1f))

                        // Bottom Batch Queue Card (Item #1: Multiple Videos from Gallery or File Manager)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.border),
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { pendingSourceSheet = SourceSheetRequest.Batch }
                                .staggeredEntrance(2, reducedMotion)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(MinabRadius.Control))
                                        .background(colors.accentSoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.VideoLibrary,
                                        contentDescription = null,
                                        tint = colors.accent,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings.batchBoxTitle,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = colors.inkSecondary
                                )
                            }
                        }
                    }
                }

                // TAB 1: TOOLS (Island 4-Tab Filter: All | Video | Audio | Image + Minimal Single-Column Rows)
                1 -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Island Pill Filter Bar
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = colors.surfaceSubtle,
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = MinabSpace.Lg, vertical = 6.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(3.dp),
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                listOf(
                                    0 to strings.v3.toolsFilterAll,
                                    1 to strings.v3.toolsFilterVideo,
                                    2 to strings.v3.toolsFilterAudio,
                                    3 to strings.v3.toolsFilterImage
                                ).forEach { (idx, lbl) ->
                                    val isSel = toolsFilterIndex == idx
                                    Surface(
                                        shape = CircleShape,
                                        color = if (isSel) colors.accent else Color.Transparent,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(30.dp)
                                            .clip(CircleShape)
                                            .clickable {
                                                onSelectToolsFilter(idx)
                                                onSaveToolsScroll(0, 0)
                                            }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = lbl,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 11.sp,
                                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = if (isSel) Color.White else colors.inkSecondary,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        LazyColumn(
                            state = toolsListState,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(
                                horizontal = MinabSpace.Lg,
                                vertical = 4.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // Video Tools (shown in All=0 and Video=1)
                            if (toolsFilterIndex == 0 || toolsFilterIndex == 1) {
                                if (toolsFilterIndex == 0) {
                                    item {
                                        SectionOverline(
                                            text = strings.v3.toolsVideoGroup,
                                            modifier = Modifier.padding(top = 4.dp, bottom = 1.dp)
                                        )
                                    }
                                }
                                item {
                                    StudioUtilityRowCard(
                                        title = strings.v3.toolRemuxTitle,
                                        subtitle = strings.v3.toolRemuxSub,
                                        icon = Icons.Rounded.SwapHoriz,
                                        tint = colors.success,
                                        onClick = {
                                            pendingSourceSheet = SourceSheetRequest.Tool(OutputMode.LOSSLESS_REMUX, strings.v3.toolRemuxTitle)
                                        }
                                    )
                                }
                                item {
                                    StudioUtilityRowCard(
                                        title = strings.toolLosslessTrimTitle,
                                        subtitle = strings.toolLosslessTrimSub,
                                        icon = Icons.Rounded.ContentCut,
                                        tint = colors.accent,
                                        onClick = {
                                            pendingSourceSheet = SourceSheetRequest.Tool(OutputMode.LOSSLESS_TRIM, strings.toolLosslessTrimTitle)
                                        }
                                    )
                                }
                                item {
                                    StudioUtilityRowCard(
                                        title = strings.toolMergeTitle,
                                        subtitle = strings.toolMergeSub,
                                        icon = Icons.AutoMirrored.Rounded.CallMerge,
                                        tint = colors.accent,
                                        onClick = {
                                            pendingSourceSheet = SourceSheetRequest.Tool(OutputMode.MERGE_VIDEOS, strings.toolMergeTitle)
                                        }
                                    )
                                }
                                item {
                                    StudioUtilityRowCard(
                                        title = strings.v3.toolFreeformCropTitle,
                                        subtitle = strings.v3.toolFreeformCropSub,
                                        icon = Icons.Rounded.Crop,
                                        tint = colors.accent,
                                        onClick = {
                                            pendingSourceSheet = SourceSheetRequest.Tool(OutputMode.FREEFORM_CROP, strings.v3.toolFreeformCropTitle)
                                        }
                                    )
                                }
                                item {
                                    StudioUtilityRowCard(
                                        title = strings.toolExtractAudioTitle,
                                        subtitle = strings.toolExtractAudioSub,
                                        icon = Icons.Rounded.AudioFile,
                                        tint = colors.success,
                                        onClick = {
                                            pendingSourceSheet = SourceSheetRequest.Tool(OutputMode.EXTRACT_AUDIO_MP3, strings.toolExtractAudioTitle)
                                        }
                                    )
                                }
                                item {
                                    StudioUtilityRowCard(
                                        title = strings.v3.toolExtractSubTitle,
                                        subtitle = strings.v3.toolExtractSubSub,
                                        icon = Icons.Rounded.Subtitles,
                                        tint = colors.accent,
                                        onClick = {
                                            pendingSourceSheet = SourceSheetRequest.Tool(OutputMode.EXTRACT_SUBTITLES, strings.v3.toolExtractSubTitle)
                                        }
                                    )
                                }
                                item {
                                    StudioUtilityRowCard(
                                        title = strings.toolGifTitle,
                                        subtitle = strings.toolGifSub,
                                        icon = Icons.Rounded.GifBox,
                                        tint = colors.accent,
                                        onClick = {
                                            pendingSourceSheet = SourceSheetRequest.Tool(OutputMode.EXPORT_GIF, strings.toolGifTitle)
                                        }
                                    )
                                }
                                if (toolsFilterIndex == 1) {
                                    item {
                                        StudioUtilityRowCard(
                                            title = strings.v3.toolMediaInfoVideoTitle,
                                            subtitle = strings.v3.toolMediaInfoVideoSub,
                                            icon = Icons.Rounded.Info,
                                            tint = colors.inkSecondary,
                                            onClick = { onOpenMediaInfo("video/*") }
                                        )
                                    }
                                }
                            }

                            // Audio Studio (shown in All=0 and Audio=2)
                            if (toolsFilterIndex == 0 || toolsFilterIndex == 2) {
                                if (toolsFilterIndex == 0) {
                                    item {
                                        SectionOverline(
                                            text = strings.v3.toolsAudioGroup,
                                            modifier = Modifier.padding(top = 8.dp, bottom = 1.dp)
                                        )
                                    }
                                }
                                item {
                                    StudioUtilityRowCard(
                                        title = strings.v3.toolAudioCompressTitle,
                                        subtitle = strings.v3.toolAudioCompressSub,
                                        icon = Icons.Rounded.GraphicEq,
                                        tint = colors.success,
                                        onClick = { onOpenAudioStudio(AudioStudioTab.COMPRESS) }
                                    )
                                }
                                item {
                                    StudioUtilityRowCard(
                                        title = strings.v3.toolAudioEditTitle,
                                        subtitle = strings.v3.toolAudioEditSub,
                                        icon = Icons.Rounded.MusicNote,
                                        tint = colors.accent,
                                        onClick = { onOpenAudioStudio(AudioStudioTab.EDIT_MERGE) }
                                    )
                                }
                                item {
                                    StudioUtilityRowCard(
                                        title = strings.v3.toolAudioSplitTitle,
                                        subtitle = strings.v3.toolAudioSplitSub,
                                        icon = Icons.Rounded.CallSplit,
                                        tint = colors.accent,
                                        onClick = { onOpenAudioStudio(AudioStudioTab.AUTO_SPLIT) }
                                    )
                                }
                                item {
                                    StudioUtilityRowCard(
                                        title = strings.v3.toolAudioToVideoTitle,
                                        subtitle = strings.v3.toolAudioToVideoSub,
                                        icon = Icons.Rounded.Movie,
                                        tint = colors.accent,
                                        onClick = { onOpenAudioStudio(AudioStudioTab.AUDIO_TO_VIDEO) }
                                    )
                                }
                                if (toolsFilterIndex == 2) {
                                    item {
                                        StudioUtilityRowCard(
                                            title = strings.v3.toolMediaInfoAudioTitle,
                                            subtitle = strings.v3.toolMediaInfoAudioSub,
                                            icon = Icons.Rounded.Info,
                                            tint = colors.inkSecondary,
                                            onClick = { onOpenMediaInfo("audio/*") }
                                        )
                                    }
                                }
                            }

                            // Image Studio (shown in All=0 and Image=3)
                            if (toolsFilterIndex == 0 || toolsFilterIndex == 3) {
                                if (toolsFilterIndex == 0) {
                                    item {
                                        SectionOverline(
                                            text = strings.v3.toolsImageGroup,
                                            modifier = Modifier.padding(top = 8.dp, bottom = 1.dp)
                                        )
                                    }
                                }
                                item {
                                    StudioUtilityRowCard(
                                        title = strings.v3.toolImageCompressTitle,
                                        subtitle = strings.v3.toolImageCompressSub,
                                        icon = Icons.Rounded.Image,
                                        tint = colors.success,
                                        onClick = { onOpenImageStudio(ImageStudioTab.COMPRESS) }
                                    )
                                }
                                item {
                                    StudioUtilityRowCard(
                                        title = strings.v3.help.toolImageConvertTitle,
                                        subtitle = strings.v3.help.toolImageConvertSub,
                                        icon = Icons.Rounded.SwapHoriz,
                                        tint = colors.accent,
                                        onClick = { onOpenImageStudio(ImageStudioTab.CONVERT) }
                                    )
                                }
                                item {
                                    StudioUtilityRowCard(
                                        title = strings.v3.toolImageResizeTitle,
                                        subtitle = strings.v3.toolImageResizeSub,
                                        icon = Icons.Rounded.Crop,
                                        tint = colors.accent,
                                        onClick = { onOpenImageStudio(ImageStudioTab.RESIZE_CROP) }
                                    )
                                }
                                item {
                                    StudioUtilityRowCard(
                                        title = strings.v3.toolImageWatermarkTitle,
                                        subtitle = strings.v3.toolImageWatermarkSub,
                                        icon = Icons.Rounded.BrandingWatermark,
                                        tint = colors.accent,
                                        onClick = { onOpenImageStudio(ImageStudioTab.WATERMARK) }
                                    )
                                }
                                item {
                                    StudioUtilityRowCard(
                                        title = strings.v3.toolSlideshowTitle,
                                        subtitle = strings.v3.toolSlideshowSub,
                                        icon = Icons.Rounded.Slideshow,
                                        tint = colors.accent,
                                        onClick = { onOpenImageStudio(ImageStudioTab.SLIDESHOW) }
                                    )
                                }
                                if (toolsFilterIndex == 3) {
                                    item {
                                        StudioUtilityRowCard(
                                            title = strings.v3.toolMediaInfoImageTitle,
                                            subtitle = strings.v3.toolMediaInfoImageSub,
                                            icon = Icons.Rounded.Info,
                                            tint = colors.inkSecondary,
                                            onClick = { onOpenMediaInfo("image/*") }
                                        )
                                    }
                                }
                            }

                            // MediaInfo under All=0
                            if (toolsFilterIndex == 0) {
                                item {
                                    SectionOverline(
                                        text = strings.v3.toolsUtilityGroup,
                                        modifier = Modifier.padding(top = 8.dp, bottom = 1.dp)
                                    )
                                }
                                item {
                                    StudioUtilityRowCard(
                                        title = strings.v3.toolMediaInfoTitle,
                                        subtitle = strings.v3.toolMediaInfoSub,
                                        icon = Icons.Rounded.Info,
                                        tint = colors.inkSecondary,
                                        onClick = { onOpenMediaInfo("*/*") }
                                    )
                                }
                            }
                            item { Spacer(modifier = Modifier.height(6.dp)) }
                        }
                    }
                }

                // TAB 2: OUTPUT FILES (with compact island category filter pills)
                else -> {
                    val outputFilterTabs = listOf(
                        0 to strings.v3.outputFilterAll,
                        1 to strings.v3.outputFilterCompress,
                        2 to strings.v3.outputFilterTrim,
                        3 to strings.v3.outputFilterCrop,
                        4 to strings.v3.outputFilterMerge,
                        5 to strings.v3.outputFilterAudio,
                        6 to strings.v3.outputFilterGif,
                        7 to strings.v3.outputFilterOther
                    )
                    val filteredRecords = remember(recentRecords, outputFilterIndex) {
                        when (outputFilterIndex) {
                            1 -> recentRecords.filter { it.outputMode == OutputMode.COMPRESS_VIDEO }
                            2 -> recentRecords.filter { it.outputMode == OutputMode.LOSSLESS_TRIM }
                            3 -> recentRecords.filter { it.outputMode == OutputMode.FREEFORM_CROP }
                            4 -> recentRecords.filter { it.outputMode == OutputMode.MERGE_VIDEOS }
                            5 -> recentRecords.filter { it.outputMode == OutputMode.EXTRACT_AUDIO_MP3 || it.outputMode == OutputMode.EXTRACT_AUDIO_M4A }
                            6 -> recentRecords.filter { it.outputMode == OutputMode.EXPORT_GIF || it.outputMode == OutputMode.EXPORT_WEBP }
                            7 -> recentRecords.filter { it.outputMode == OutputMode.LOSSLESS_REMUX || it.outputMode == OutputMode.EXTRACT_SUBTITLES }
                            else -> recentRecords
                        }
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = MinabSpace.Sm, bottom = MinabSpace.Lg)
                    ) {
                        if (totalBytesSaved > 0L || totalCompressedCount > 0) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(MinabRadius.Card),
                                    color = colors.surface,
                                    border = BorderStroke(1.dp, colors.border),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = MinabSpace.Lg, vertical = MinabSpace.Sm)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = strings.totalSavedLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.inkSecondary
                                            )
                                            Text(
                                                text = formatBytesReadable(totalBytesSaved),
                                                style = MinabMono.metric.copy(fontSize = 19.sp, fontWeight = FontWeight.Bold),
                                                color = colors.success
                                            )
                                        }
                                        Text(
                                            text = ltrIsolate("${maxOf(totalCompressedCount, recentRecords.size)}"),
                                            style = MinabMono.metric.copy(fontWeight = FontWeight.Bold),
                                            color = colors.ink
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        IconButton(
                                            onClick = { showClearHistoryDialog = true },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = strings.clearHistoryLabel,
                                                tint = colors.danger,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            LazyRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 2.dp, bottom = 6.dp),
                                contentPadding = PaddingValues(horizontal = MinabSpace.Lg),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                itemsIndexed(outputFilterTabs) { _, (tabIdx, label) ->
                                    val selected = outputFilterIndex == tabIdx
                                    Surface(
                                        shape = CircleShape,
                                        color = if (selected) colors.accent else colors.surface,
                                        border = BorderStroke(1.dp, if (selected) colors.accent else colors.border),
                                        modifier = Modifier
                                            .height(27.dp)
                                            .clip(CircleShape)
                                            .clickable { outputFilterIndex = tabIdx }
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 10.dp)
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 10.sp,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = if (selected) Color.White else colors.inkSecondary,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = MinabSpace.Lg)
                                    .padding(top = 2.dp, bottom = MinabSpace.Sm),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                SectionOverline(
                                    text = strings.navOutputFiles,
                                    trailing = if (filteredRecords.isNotEmpty()) ltrIsolate("${filteredRecords.size}") else null,
                                    modifier = Modifier.weight(1f)
                                )
                                if (totalBytesSaved <= 0L && totalCompressedCount <= 0 && recentRecords.isNotEmpty()) {
                                    IconButton(
                                        onClick = { showClearHistoryDialog = true },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = strings.clearHistoryLabel,
                                            tint = colors.danger,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(
                                color = colors.border,
                                modifier = Modifier.padding(horizontal = MinabSpace.Lg)
                            )
                        }

                        if (filteredRecords.isEmpty()) {
                            item {
                                Text(
                                    text = strings.emptyRecentNote,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.inkMuted,
                                    modifier = Modifier.padding(horizontal = MinabSpace.Lg, vertical = MinabSpace.Lg)
                                )
                            }
                        } else {
                            itemsIndexed(filteredRecords, key = { _, rec -> rec.id }) { index, rec ->
                                RecentCompressionRow(
                                    record = rec,
                                    onClick = { onOpenRecord(rec) }
                                )
                                if (index < filteredRecords.lastIndex) {
                                    HorizontalDivider(
                                        color = colors.border,
                                        modifier = Modifier.padding(start = 80.dp, end = MinabSpace.Lg)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Sleek 3-Tab Bottom Navigation Bar with #5 Smooth Optical Solid Icons
        Surface(
            color = colors.surface,
            border = BorderStroke(1.dp, colors.border)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HomeNavTabItemCustom(
                    label = strings.navHome,
                    selected = activeTabIndex == 0,
                    onClick = { onSelectTab(0) },
                    iconContent = { tint, active ->
                        OpticalHomeIcon(tint = tint, filled = active, cutoutColor = colors.surface)
                    },
                    modifier = Modifier.weight(1f)
                )
                HomeNavTabItemCustom(
                    label = strings.navTools,
                    selected = activeTabIndex == 1,
                    onClick = { onSelectTab(1) },
                    iconContent = { tint, active ->
                        OpticalToolsIcon(tint = tint, filled = active, cutoutColor = colors.surface)
                    },
                    modifier = Modifier.weight(1f)
                )
                HomeNavTabItemCustom(
                    label = strings.navOutputFiles,
                    selected = activeTabIndex == 2,
                    badgeCount = recentRecords.size,
                    onClick = { onSelectTab(2) },
                    iconContent = { tint, active ->
                        OpticalOutputsIcon(tint = tint, filled = active, cutoutColor = colors.surface)
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    if (showClearHistoryDialog) {
        ClearHistoryConfirmationDialog(
            onDismiss = { showClearHistoryDialog = false },
            onConfirm = { clearVideos, resetStats ->
                showClearHistoryDialog = false
                onClearHistoryParts(clearVideos, resetStats)
            }
        )
    }

    // Unified Compact Thumb-Zone Bottom Sheet for Single, Batch & Tools source picking
    val sheetReq = pendingSourceSheet
    if (sheetReq != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val sheetTitle = when (sheetReq) {
            SourceSheetRequest.Single -> strings.pickVideoBtn
            SourceSheetRequest.Batch -> strings.batchBoxTitle
            is SourceSheetRequest.Tool -> sheetReq.title
        }
        val gallerySub = when (sheetReq) {
            SourceSheetRequest.Single -> strings.tapToSelectVideo
            SourceSheetRequest.Batch -> strings.selectMultipleVideosHint
            is SourceSheetRequest.Tool ->
                if (sheetReq.mode == OutputMode.MERGE_VIDEOS) strings.selectMultipleVideosHint else strings.pickVideoBtn
        }
        ModalBottomSheet(
            onDismissRequest = { pendingSourceSheet = null },
            sheetState = sheetState,
            containerColor = colors.surface,
            scrimColor = Color.Black.copy(alpha = 0.42f),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MinabSpace.Lg)
                    .padding(bottom = 26.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = sheetTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.ink
                    )
                    Text(
                        text = strings.pickSourceTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary
                    )
                }

                // Primary Thumb Option: Gallery with Fastest pill
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.accentSoft,
                    border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            pendingSourceSheet = null
                            when (sheetReq) {
                                SourceSheetRequest.Single -> onPickSingleVideo()
                                SourceSheetRequest.Batch -> onPickBatchGallery()
                                is SourceSheetRequest.Tool -> onLaunchToolFromGallery(sheetReq.mode, sheetReq.openProTab)
                            }
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.accent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoLibrary,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.fromGalleryBtn,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.ink
                            )
                            Text(
                                text = gallerySub,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.inkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.3f))
                        ) {
                            Text(
                                text = strings.fastestBadge,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                color = colors.accent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                // Secondary Thumb Option: File Manager
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.canvas,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            pendingSourceSheet = null
                            when (sheetReq) {
                                SourceSheetRequest.Single -> onPickSingleFile()
                                SourceSheetRequest.Batch -> onPickBatchFiles()
                                is SourceSheetRequest.Tool -> onLaunchToolFromFiles(sheetReq.mode, sheetReq.openProTab)
                            }
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.surfaceSubtle),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FolderOpen,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.fromFilesBtn,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.ink
                            )
                            Text(
                                text = strings.singleFileBoxSub,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.inkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = colors.inkMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OpticalHomeIcon(
    tint: Color,
    filled: Boolean,
    cutoutColor: Color
) {
    Canvas(modifier = Modifier.size(21.dp)) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        val house = Path().apply {
            moveTo(12f * sx, 3.1f * sy)
            cubicTo(11.1f * sx, 3.1f * sy, 10.4f * sx, 3.4f * sy, 9.8f * sx, 4.0f * sy)
            lineTo(4.1f * sx, 8.9f * sy)
            cubicTo(3.4f * sx, 9.5f * sy, 3.1f * sx, 10.3f * sy, 3.1f * sx, 11.2f * sy)
            lineTo(3.1f * sx, 18.6f * sy)
            cubicTo(3.1f * sx, 20.0f * sy, 4.2f * sx, 21.1f * sy, 5.6f * sx, 21.1f * sy)
            lineTo(18.4f * sx, 21.1f * sy)
            cubicTo(19.8f * sx, 21.1f * sy, 20.9f * sx, 20.0f * sy, 20.9f * sx, 18.6f * sy)
            lineTo(20.9f * sx, 11.2f * sy)
            cubicTo(20.9f * sx, 10.3f * sy, 20.6f * sx, 9.5f * sy, 19.9f * sx, 8.9f * sy)
            lineTo(14.2f * sx, 4.0f * sy)
            cubicTo(13.6f * sx, 3.4f * sy, 12.9f * sx, 3.1f * sy, 12f * sx, 3.1f * sy)
            close()
        }
        if (filled) {
            drawPath(house, tint)
            drawRoundRect(
                color = cutoutColor,
                topLeft = Offset(10f * sx, 13.6f * sy),
                size = Size(4f * sx, 7.6f * sy),
                cornerRadius = CornerRadius(2f * sx, 2f * sy)
            )
        } else {
            drawPath(house, tint, style = Stroke(width = 1.85.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawRoundRect(
                color = tint,
                topLeft = Offset(10f * sx, 13.8f * sy),
                size = Size(4f * sx, 7.2f * sy),
                cornerRadius = CornerRadius(2f * sx, 2f * sy),
                style = Stroke(width = 1.6.dp.toPx())
            )
        }
    }
}

@Composable
private fun OpticalToolsIcon(
    tint: Color,
    filled: Boolean,
    cutoutColor: Color
) {
    Canvas(modifier = Modifier.size(21.dp)) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        val stroke = Stroke(width = 1.85.dp.toPx(), cap = StrokeCap.Round)
        if (filled) {
            drawRoundRect(tint, Offset(3f * sx, 5f * sy), Size(18f * sx, 6f * sy), CornerRadius(3f * sx, 3f * sy))
            drawCircle(cutoutColor, radius = 2.0f * sx, center = Offset(8.2f * sx, 8f * sy))
            drawRoundRect(tint, Offset(3f * sx, 13f * sy), Size(18f * sx, 6f * sy), CornerRadius(3f * sx, 3f * sy))
            drawCircle(cutoutColor, radius = 2.0f * sx, center = Offset(15.8f * sx, 16f * sy))
        } else {
            drawRoundRect(tint, Offset(3f * sx, 5f * sy), Size(18f * sx, 6f * sy), CornerRadius(3f * sx, 3f * sy), style = stroke)
            drawCircle(tint, radius = 2.0f * sx, center = Offset(8.2f * sx, 8f * sy))
            drawRoundRect(tint, Offset(3f * sx, 13f * sy), Size(18f * sx, 6f * sy), CornerRadius(3f * sx, 3f * sy), style = stroke)
            drawCircle(tint, radius = 2.0f * sx, center = Offset(15.8f * sx, 16f * sy))
        }
    }
}

@Composable
private fun OpticalOutputsIcon(
    tint: Color,
    filled: Boolean,
    cutoutColor: Color
) {
    Canvas(modifier = Modifier.size(21.dp)) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        drawRoundRect(
            color = tint.copy(alpha = 0.65f),
            topLeft = Offset(6f * sx, 3f * sy),
            size = Size(12f * sx, 1.9f * sy),
            cornerRadius = CornerRadius(1f * sx, 1f * sy)
        )
        val play = Path().apply {
            moveTo(10.2f * sx, 10.6f * sy)
            lineTo(15.2f * sx, 13.5f * sy)
            lineTo(10.2f * sx, 16.4f * sy)
            close()
        }
        if (filled) {
            drawRoundRect(tint, Offset(3f * sx, 6.2f * sy), Size(18f * sx, 14.6f * sy), CornerRadius(3.4f * sx, 3.4f * sy))
            drawPath(play, cutoutColor)
        } else {
            drawRoundRect(
                color = tint,
                topLeft = Offset(3f * sx, 6.2f * sy),
                size = Size(18f * sx, 14.6f * sy),
                cornerRadius = CornerRadius(3.4f * sx, 3.4f * sy),
                style = Stroke(width = 1.85.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(play, tint)
        }
    }
}

@Composable
private fun HomeNavTabItemCustom(
    label: String,
    selected: Boolean,
    badgeCount: Int = 0,
    onClick: () -> Unit,
    iconContent: @Composable (Color, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalMinabColors.current
    val tint = if (selected) colors.accent else colors.inkSecondary
    Column(
        modifier = modifier
            .fillMaxHeight()
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(if (selected) colors.accent.copy(alpha = 0.14f) else Color.Transparent)
                .padding(horizontal = 16.dp, vertical = 3.dp),
            contentAlignment = Alignment.Center
        ) {
            iconContent(tint, selected)
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = if (badgeCount > 0 && !selected) ltrIsolate("$label ($badgeCount)") else label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 10.5.sp
            ),
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ToolSourceGridCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalMinabColors.current
    Surface(
        shape = RoundedCornerShape(MinabRadius.Card),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border),
        modifier = modifier
            .clip(RoundedCornerShape(MinabRadius.Card))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(MinabRadius.Control))
                    .background(tint.copy(alpha = 0.13f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(19.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                    color = colors.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun StudioUtilityRowCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit
) {
    val colors = LocalMinabColors.current
    Surface(
        shape = RoundedCornerShape(11.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(11.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 11.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(tint.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 11.5.sp, lineHeight = 15.sp, fontWeight = FontWeight.SemiBold),
                    color = colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, lineHeight = 13.sp),
                    color = colors.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.inkMuted,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun HomeNavTabItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    badgeCount: Int = 0,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalMinabColors.current
    val tint = if (selected) colors.accent else colors.inkSecondary
    Column(
        modifier = modifier
            .fillMaxHeight()
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(if (selected) colors.accent.copy(alpha = 0.14f) else Color.Transparent)
                .padding(horizontal = 16.dp, vertical = 3.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(21.dp)
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = if (badgeCount > 0 && !selected) ltrIsolate("$label ($badgeCount)") else label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 11.sp
            ),
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun RecentCompressionRow(
    record: CompressionRecord,
    onClick: () -> Unit
) {
    val colors = LocalMinabColors.current
    val thumbnail = rememberVideoThumbnail(
        primaryUri = record.outputUriString,
        fallbackUri = record.sourceUriString
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = MinabSpace.Lg, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(MinabRadius.Control))
                .background(colors.surfaceSubtle)
                .border(1.dp, colors.border, RoundedCornerShape(MinabRadius.Control)),
            contentAlignment = Alignment.Center
        ) {
            if (thumbnail != null) {
                Image(
                    bitmap = thumbnail.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(3.dp)
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(colors.ink.copy(alpha = 0.72f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = colors.surface,
                        modifier = Modifier.size(11.dp)
                    )
                }
            } else {
                Icon(
                    imageVector = Icons.Rounded.Movie,
                    contentDescription = null,
                    tint = colors.inkMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = ltrIsolate(record.fileName),
                style = MaterialTheme.typography.titleSmall,
                color = colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "${formatSizeArrow(record.originalMb, record.compressedMb)} · ${ltrIsolate(record.codec.label)}",
                style = MinabMono.bodySmall,
                color = colors.inkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        val grew = record.compressedBytes > record.originalBytes
        val badgeColor = if (grew) colors.warning else colors.success
        val badgeText = if (grew) {
            ltrIsolate("+${kotlin.math.abs(record.signedSizeDeltaPercent)}%")
        } else {
            formatPercentDelta(record.savingsPercent)
        }
        Surface(
            shape = RoundedCornerShape(MinabRadius.Micro),
            color = badgeColor.copy(alpha = 0.13f)
        ) {
            Text(
                text = badgeText,
                style = MinabMono.label,
                color = badgeColor,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}
