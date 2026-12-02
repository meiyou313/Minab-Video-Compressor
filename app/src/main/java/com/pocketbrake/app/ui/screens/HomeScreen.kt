package com.pocketbrake.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pocketbrake.app.model.AppLanguage
import com.pocketbrake.app.model.CompressionEngine
import com.pocketbrake.app.model.CompressionProgress
import com.pocketbrake.app.model.CompressionRecord
import com.pocketbrake.app.model.CompressionState
import com.pocketbrake.app.ui.components.BreathingDropZone
import com.pocketbrake.app.ui.components.EditorialCard
import com.pocketbrake.app.ui.components.formatBytesReadable
import com.pocketbrake.app.ui.components.formatMb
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

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(horizontal = MinabSpace.Lg, vertical = MinabSpace.Md),
        verticalArrangement = Arrangement.spacedBy(MinabSpace.Lg)
    ) {
        // Asymmetric Editorial Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .staggeredEntrance(0, reducedMotion),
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
                            .size(38.dp)
                            .clip(RoundedCornerShape(MinabRadius.Control))
                            .background(colors.accent),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.size(20.dp)) {
                            val s = 1.75.dp.toPx()
                            drawRoundRect(
                                color = Color.White,
                                topLeft = Offset(size.width * 0.1f, size.height * 0.16f),
                                size = Size(size.width * 0.8f, size.height * 0.68f),
                                cornerRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx()),
                                style = Stroke(width = s, cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                            val tri = Path().apply {
                                moveTo(size.width * 0.42f, size.height * 0.35f)
                                lineTo(size.width * 0.65f, size.height * 0.50f)
                                lineTo(size.width * 0.42f, size.height * 0.65f)
                                close()
                            }
                            drawPath(tri, Color.White)
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = strings.appName,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Surface(
                                shape = RoundedCornerShape(MinabRadius.Micro),
                                color = colors.surfaceSubtle,
                                border = BorderStroke(1.dp, colors.border)
                            ) {
                                Text(
                                    text = strings.versionBadge,
                                    style = MinabMono.bodySmall,
                                    color = colors.inkSecondary,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                        Text(
                            text = strings.tagline,
                            style = MaterialTheme.typography.bodySmall,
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
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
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

        // Active Background Run Strip
        item {
            AnimatedVisibility(
                visible = activeProgress.state == CompressionState.RUNNING ||
                    activeProgress.state == CompressionState.PROBING,
                enter = fadeIn() + slideInVertically()
            ) {
                EditorialCard(
                    selected = true,
                    onClick = onResumeProcessingView,
                    contentPadding = PaddingValues(14.dp)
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
                                text = "${activeProgress.currentFileName} • ${strings.bgTapReturn}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "${(activeProgress.progressFraction * 100).toInt()}%",
                            style = MinabMono.metric,
                            color = colors.accent
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { activeProgress.progressFraction.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(CircleShape),
                        color = colors.accent,
                        trackColor = colors.surfaceSubtle
                    )
                }
            }
        }

        // Calm Hero Pick Zone (single primary action + separate batch option)
        item {
            BreathingDropZone(
                title = strings.dropZoneTitle,
                subtitle = strings.dropZoneSub,
                batchLabel = strings.pickBatchLink,
                onPickSingle = onPickSingleVideo,
                onPickBatch = onPickBatchVideos,
                modifier = Modifier.staggeredEntrance(1, reducedMotion)
            )
        }

        // Editorial Recent Compressions Ledger
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .staggeredEntrance(2, reducedMotion),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = strings.recentTitle,
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.inkSecondary
                    )
                    if (totalBytesSaved > 0L) {
                        Text(
                            text = "${strings.totalSavedLabel}: ${formatBytesReadable(totalBytesSaved)}",
                            style = MinabMono.bodySmall,
                            color = colors.success
                        )
                    }
                }

                if (recentRecords.isEmpty()) {
                    Text(
                        text = strings.emptyRecentNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkMuted,
                        modifier = Modifier.padding(horizontal = 2.dp, vertical = 4.dp)
                    )
                } else {
                    EditorialCard(contentPadding = PaddingValues(0.dp)) {
                        recentRecords.forEachIndexed { index, rec ->
                            RecentCompressionRow(
                                record = rec,
                                onClick = { onOpenRecord(rec) }
                            )
                            if (index < recentRecords.lastIndex) {
                                HorizontalDivider(
                                    color = colors.border,
                                    modifier = Modifier.padding(horizontal = 14.dp)
                                )
                            }
                        }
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(MinabRadius.Control))
                .background(colors.surfaceSubtle),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(18.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = record.fileName,
                style = MaterialTheme.typography.titleSmall,
                color = colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            val engineTag = if (record.engine == CompressionEngine.SOFTWARE_FFMPEG) "HandBrake" else "HW"
            Text(
                text = "${formatMb(record.originalMb)} → ${formatMb(record.compressedMb)} · $engineTag · ${record.codec.label}",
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
                text = "-${record.savingsPercent}%",
                style = MinabMono.label,
                color = colors.success,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
            )
        }
    }
}
