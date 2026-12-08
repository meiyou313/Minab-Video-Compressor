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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pocketbrake.app.model.AppLanguage
import com.pocketbrake.app.model.CompressionProgress
import com.pocketbrake.app.model.CompressionRecord
import com.pocketbrake.app.model.CompressionState
import com.pocketbrake.app.ui.components.EditorialPrimaryButton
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
    language: AppLanguage,
    totalBytesSaved: Long,
    recentRecords: List<CompressionRecord>,
    activeProgress: CompressionProgress,
    bugErrorCount: Int,
    onToggleLanguage: () -> Unit,
    onOpenSettings: () -> Unit,
    onPickSingleVideo: () -> Unit,
    onPickBatchVideos: () -> Unit,
    onResumeProcessingView: () -> Unit,
    onOpenRecord: (CompressionRecord) -> Unit
) {
    val colors = LocalMinabColors.current
    val strings = LocalAppStrings.current
    val reducedMotion = rememberReducedMotion()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = MinabSpace.Sm,
                bottom = 116.dp
            )
        ) {
            // Compact Asymmetric Masthead (never truncates)
            item {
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
                        MinabBrandMark(containerSize = 34.dp)
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = strings.brandShort,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = colors.ink,
                                    maxLines = 1
                                )
                                Surface(
                                    shape = RoundedCornerShape(MinabRadius.Micro),
                                    color = colors.surfaceSubtle,
                                    border = BorderStroke(1.dp, colors.border)
                                ) {
                                    Text(
                                        text = ltrIsolate(strings.versionBadge),
                                        style = MinabMono.bodySmall,
                                        color = colors.inkSecondary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Text(
                                text = strings.tagline,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.inkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(MinabRadius.Control),
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier
                                .clip(RoundedCornerShape(MinabRadius.Control))
                                .clickable(onClick = onToggleLanguage)
                        ) {
                            Text(
                                text = if (language == AppLanguage.FA) "EN" else "فا",
                                style = MinabMono.label,
                                color = colors.accent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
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
                }
            }

            // Borderless Typographic Hero (Revolut / Linear inspired)
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = MinabSpace.Lg, vertical = MinabSpace.Lg)
                        .staggeredEntrance(1, reducedMotion)
                ) {
                    if (totalBytesSaved > 0L) {
                        Text(
                            text = strings.totalSavedLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.inkSecondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = formatBytesReadable(totalBytesSaved),
                            style = MinabMono.displayHero,
                            color = colors.ink
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = strings.videosCountLabel(recentRecords.size.coerceAtLeast(1)),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.inkSecondary
                        )
                    } else {
                        Spacer(modifier = Modifier.height(20.dp))
                        MinabBrandMark(containerSize = 48.dp)
                        Spacer(modifier = Modifier.height(18.dp))
                        Text(
                            text = strings.dropZoneTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.ink
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = strings.dropZoneSub,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.inkSecondary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }

            // Sleek Inline Active Job Strip (only when background job is running)
            item {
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
                            .padding(horizontal = MinabSpace.Lg, vertical = MinabSpace.Md)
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
                        Spacer(modifier = Modifier.height(8.dp))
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
            }

            // Hairline-Separated Recent Compressions Ledger
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = MinabSpace.Lg)
                        .padding(top = MinabSpace.Sm, bottom = MinabSpace.Sm)
                        .staggeredEntrance(2, reducedMotion)
                ) {
                    SectionOverline(
                        text = strings.recentTitle,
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

        // One-Handed Floating Bottom Thumb Dock
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = MinabSpace.Lg, vertical = MinabSpace.Md),
            shape = RoundedCornerShape(18.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.border),
            shadowElevation = 6.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EditorialPrimaryButton(
                    text = strings.pickVideoBtn,
                    icon = Icons.Rounded.Add,
                    onClick = onPickSingleVideo,
                    modifier = Modifier.weight(1f),
                    height = 50.dp
                )

                Surface(
                    shape = RoundedCornerShape(MinabRadius.Card),
                    color = colors.surfaceSubtle,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(MinabRadius.Card))
                        .clickable(onClick = onPickBatchVideos)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.LibraryAdd,
                            contentDescription = strings.pickBatchShort,
                            tint = colors.ink,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }
        }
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
        // Real 48dp Video Thumbnail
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

        Surface(
            shape = RoundedCornerShape(MinabRadius.Micro),
            color = colors.success.copy(alpha = 0.13f)
        ) {
            Text(
                text = formatPercentDelta(record.savingsPercent),
                style = MinabMono.label,
                color = colors.success,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}
