package com.pocketbrake.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallMerge
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GifBox
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketbrake.app.model.CompressionProgress
import com.pocketbrake.app.model.CompressionRecord
import com.pocketbrake.app.model.CompressionState
import com.pocketbrake.app.model.OutputMode
import com.pocketbrake.app.ui.components.MinabBrandMark
import com.pocketbrake.app.ui.components.SectionOverline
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

@Composable
fun HomeScreen(
    totalBytesSaved: Long,
    totalCompressedCount: Int,
    recentRecords: List<CompressionRecord>,
    activeProgress: CompressionProgress,
    bugErrorCount: Int,
    onOpenSettings: () -> Unit,
    onPickSingleVideo: () -> Unit,
    onPickSingleFile: () -> Unit,
    onPickBatchGallery: () -> Unit,
    onPickBatchFiles: () -> Unit,
    onLaunchToolFromGallery: (OutputMode) -> Unit,
    onLaunchToolFromFiles: (OutputMode) -> Unit,
    onResumeProcessingView: () -> Unit,
    onOpenRecord: (CompressionRecord) -> Unit
) {
    val colors = LocalMinabColors.current
    val strings = LocalAppStrings.current
    val reducedMotion = rememberReducedMotion()
    var activeTabIndex by rememberSaveable { mutableIntStateOf(0) }
    var pendingToolForSourceDialog by remember { mutableStateOf<Pair<OutputMode, String>?>(null) }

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
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(116.dp)
                                    .clip(CircleShape)
                                    .background(colors.accent.copy(alpha = 0.10f))
                                    .border(1.5.dp, colors.accent.copy(alpha = 0.28f), CircleShape)
                                    .clickable(onClick = onPickSingleVideo)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = colors.accent,
                                    shadowElevation = 6.dp,
                                    modifier = Modifier.size(84.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = strings.pickVideoBtn,
                                            tint = Color.White,
                                            modifier = Modifier.size(40.dp)
                                        )
                                    }
                                }
                            }

                            Text(
                                text = strings.tapToSelectVideo,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.ink
                            )

                            if (totalBytesSaved > 0L || totalCompressedCount > 0) {
                                Surface(
                                    shape = CircleShape,
                                    color = colors.surfaceSubtle,
                                    border = BorderStroke(1.dp, colors.border)
                                ) {
                                    Text(
                                        text = "${strings.totalSavedLabel}: ${formatBytesReadable(totalBytesSaved)} (${maxOf(totalCompressedCount, recentRecords.size)})",
                                        style = MinabMono.bodySmall,
                                        color = colors.inkSecondary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.weight(1.1f))

                        // Sleek Boxed Single Video from File Manager button (Item #1)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.border),
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(onClick = onPickSingleFile)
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
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(MinabRadius.Control))
                                        .background(colors.accentSoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.FolderOpen,
                                        contentDescription = null,
                                        tint = colors.accent,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings.singleFileBoxTitle,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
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
                                    tint = colors.inkSecondary
                                )
                            }
                        }
                    }
                }

                // TAB 1: TOOLS (Batch Gallery/File Manager + Extract Audio + Trim + Merge + GIF/WebP)
                1 -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            horizontal = MinabSpace.Lg,
                            vertical = MinabSpace.Sm
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            SectionOverline(
                                text = strings.toolsBatchGroup,
                                modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ToolSourceGridCard(
                                    title = strings.toolBatchGalleryTitle,
                                    subtitle = strings.toolBatchSub,
                                    icon = Icons.Rounded.PhotoLibrary,
                                    tint = colors.accent,
                                    onClick = onPickBatchGallery,
                                    modifier = Modifier.weight(1f)
                                )
                                ToolSourceGridCard(
                                    title = strings.toolBatchFilesTitle,
                                    subtitle = strings.toolBatchFilesSub,
                                    icon = Icons.Rounded.FolderOpen,
                                    tint = colors.accent,
                                    onClick = onPickBatchFiles,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        item {
                            SectionOverline(
                                text = strings.toolsUtilsGroup,
                                modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                            )
                        }

                        item {
                            StudioUtilityRowCard(
                                title = strings.toolExtractAudioTitle,
                                subtitle = strings.toolExtractAudioSub,
                                icon = Icons.Rounded.AudioFile,
                                tint = colors.success,
                                onClick = {
                                    pendingToolForSourceDialog = OutputMode.EXTRACT_AUDIO_M4A to strings.toolExtractAudioTitle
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
                                    pendingToolForSourceDialog = OutputMode.LOSSLESS_TRIM to strings.toolLosslessTrimTitle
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
                                    pendingToolForSourceDialog = OutputMode.MERGE_VIDEOS to strings.toolMergeTitle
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
                                    pendingToolForSourceDialog = OutputMode.EXPORT_GIF to strings.toolGifTitle
                                }
                            )
                        }
                    }
                }

                // TAB 2: OUTPUT FILES
                else -> {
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
                                    }
                                }
                            }
                        }

                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = MinabSpace.Lg)
                                    .padding(top = MinabSpace.Sm, bottom = MinabSpace.Sm)
                            ) {
                                SectionOverline(
                                    text = strings.navOutputFiles,
                                    trailing = if (recentRecords.isNotEmpty()) ltrIsolate("${recentRecords.size}") else null
                                )
                            }
                            HorizontalDivider(
                                color = colors.border,
                                modifier = Modifier.padding(horizontal = MinabSpace.Lg)
                            )
                        }

                        if (recentRecords.isEmpty()) {
                            item {
                                Text(
                                    text = strings.emptyRecentNote,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.inkMuted,
                                    modifier = Modifier.padding(horizontal = MinabSpace.Lg, vertical = MinabSpace.Lg)
                                )
                            }
                        } else {
                            itemsIndexed(recentRecords, key = { _, rec -> rec.id }) { index, rec ->
                                RecentCompressionRow(
                                    record = rec,
                                    onClick = { onOpenRecord(rec) }
                                )
                                if (index < recentRecords.lastIndex) {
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

        // Sleek 3-Tab Bottom Navigation Bar (Home | Tools | Output Files)
        Surface(
            color = colors.surface,
            border = BorderStroke(1.dp, colors.border)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HomeNavTabItem(
                    label = strings.navHome,
                    icon = Icons.Rounded.Home,
                    selected = activeTabIndex == 0,
                    onClick = { activeTabIndex = 0 },
                    modifier = Modifier.weight(1f)
                )
                HomeNavTabItem(
                    label = strings.navTools,
                    icon = Icons.Rounded.Build,
                    selected = activeTabIndex == 1,
                    onClick = { activeTabIndex = 1 },
                    modifier = Modifier.weight(1f)
                )
                HomeNavTabItem(
                    label = strings.navOutputFiles,
                    icon = Icons.Rounded.FolderCopy,
                    selected = activeTabIndex == 2,
                    badgeCount = recentRecords.size,
                    onClick = { activeTabIndex = 2 },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    // Source Choice Dialog for Tools utilities (Gallery vs File Manager)
    val toolRequest = pendingToolForSourceDialog
    if (toolRequest != null) {
        val (toolMode, toolTitle) = toolRequest
        AlertDialog(
            onDismissRequest = { pendingToolForSourceDialog = null },
            containerColor = colors.surface,
            title = {
                Text(
                    text = "$toolTitle — ${strings.pickSourceTitle}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.ink
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ToolSourceGridCard(
                        title = strings.fromGalleryBtn,
                        subtitle = if (toolMode == OutputMode.MERGE_VIDEOS) strings.selectMultipleVideosHint else strings.pickVideoBtn,
                        icon = Icons.Rounded.PhotoLibrary,
                        tint = colors.accent,
                        onClick = {
                            pendingToolForSourceDialog = null
                            onLaunchToolFromGallery(toolMode)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    ToolSourceGridCard(
                        title = strings.fromFilesBtn,
                        subtitle = strings.singleFileBoxSub,
                        icon = Icons.Rounded.FolderOpen,
                        tint = colors.accent,
                        onClick = {
                            pendingToolForSourceDialog = null
                            onLaunchToolFromFiles(toolMode)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { pendingToolForSourceDialog = null }) {
                    Text(strings.close, color = colors.inkSecondary)
                }
            }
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
        shape = RoundedCornerShape(MinabRadius.Card),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(MinabRadius.Card))
            .clickable(onClick = onClick)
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
                    .background(tint.copy(alpha = 0.13f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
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
