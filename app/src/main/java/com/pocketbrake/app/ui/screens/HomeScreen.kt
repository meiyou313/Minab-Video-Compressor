package com.pocketbrake.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pocketbrake.app.model.AppLanguage
import com.pocketbrake.app.model.CompressionProgress
import com.pocketbrake.app.model.CompressionRecord
import com.pocketbrake.app.model.CompressionState
import com.pocketbrake.app.ui.components.GlassStudioCard
import com.pocketbrake.app.ui.components.GradientPillButton
import com.pocketbrake.app.ui.components.PocketEmptyState
import com.pocketbrake.app.ui.components.SavingsBar
import com.pocketbrake.app.ui.components.SectionHeader
import com.pocketbrake.app.ui.i18n.LocalAppStrings
import com.pocketbrake.app.ui.theme.LocalPocketColors
import java.util.Locale

/**
 * Studio home (v0.1.0 redesign): gradient hero card with total space freed,
 * large pick action, live background-run card, and recent compressions as
 * cards with a savings bar. Settings lives behind the gear (dedicated
 * Settings screen); language toggles from the top bar. All callbacks and
 * data are unchanged.
 */
@Composable
fun HomeScreen(
    language: AppLanguage,
    totalBytesSaved: Long,
    recentRecords: List<CompressionRecord>,
    activeProgress: CompressionProgress,
    onToggleLanguage: () -> Unit,
    onOpenThemePicker: () -> Unit,
    onPickSingleVideo: () -> Unit,
    onPickBatchVideos: () -> Unit,
    onResumeProcessingView: () -> Unit,
    onOpenRecord: (CompressionRecord) -> Unit,
    onOpenSettings: () -> Unit = {}
) {
    val colors = LocalPocketColors.current
    val strings = LocalAppStrings.current
    val isRunning = activeProgress.state == CompressionState.RUNNING ||
        activeProgress.state == CompressionState.PROBING

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Top bar: title + language + settings
        item {
            AnimatedVisibility(
                visible = true,
                enter = fadeIn(spring(stiffness = Spring.StiffnessLow)) + slideInVertically { -24 }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.appName,
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.textPrimary
                        )
                        Text(
                            text = strings.tagline,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    TextButton(onClick = onToggleLanguage) {
                        Text(
                            text = if (language == AppLanguage.FA) "EN" else "فا",
                            color = colors.gradientStart,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = strings.settingsTitle,
                            tint = colors.textPrimary
                        )
                    }
                }
            }
        }

        // Hero: total space freed
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(colors.primaryBrush)
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VideoLibrary,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = strings.totalSavedLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                    Text(
                        text = formatBytesReadable(totalBytesSaved),
                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White
                    )
                    Text(
                        text = if (recentRecords.isEmpty()) strings.emptyRecentSub
                        else "${recentRecords.size} • ${strings.recentTitle}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }
        }

        // Live background compression
        if (isRunning) {
            item {
                AnimatedVisibility(visible = true, enter = fadeIn() + slideInVertically()) {
                    GlassStudioCard(
                        highlightBorder = true,
                        onClick = onResumeProcessingView
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${strings.bgRunningBanner} • ${activeProgress.currentFileName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${(activeProgress.progressFraction * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.gradientStart
                                )
                            }
                            LinearProgressIndicator(
                                progress = { activeProgress.progressFraction.coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(CircleShape),
                                color = colors.gradientStart,
                                trackColor = colors.glassCardAlt
                            )
                            Text(
                                text = strings.bgTapReturn,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.gradientStart
                            )
                        }
                    }
                }
            }
        }

        // Primary actions
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GradientPillButton(
                    text = strings.pickSingle,
                    icon = Icons.Rounded.Add,
                    onClick = onPickSingleVideo,
                    modifier = Modifier.fillMaxWidth(),
                    height = 58.dp
                )
                Text(
                    text = strings.pickSingleSub,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
                GlassStudioCard(onClick = onPickBatchVideos) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.gradientStart.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Movie,
                                contentDescription = null,
                                tint = colors.gradientStart,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Text(
                            text = strings.pickBatch,
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = colors.textSecondary
                        )
                    }
                }
            }
        }

        // Recent
        item {
            SectionHeader(title = strings.recentTitle)
        }

        if (recentRecords.isEmpty()) {
            item {
                PocketEmptyState(
                    title = strings.emptyRecentTitle,
                    subtitle = strings.emptyRecentSub
                )
            }
        } else {
            itemsIndexed(recentRecords, key = { _, rec -> rec.id }) { _, rec ->
                GlassStudioCard(onClick = { onOpenRecord(rec) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.primaryBrush),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = rec.fileName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${formatMb(rec.originalMb)} → ${formatMb(rec.compressedMb)} • ${rec.codec.label}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                            Text(
                                text = "-${rec.savingsPercent}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.success
                            )
                        }
                        SavingsBar(
                            compressedFraction = (rec.compressedBytes.toFloat() /
                                rec.originalBytes.coerceAtLeast(1L)).coerceIn(0.06f, 1f)
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(4.dp)) }
    }
}

fun formatBytesReadable(bytes: Long): String {
    val mb = bytes / (1024f * 1024f)
    return if (mb >= 1024f) {
        String.format(Locale.US, "%.2f GB", mb / 1024f)
    } else {
        String.format(Locale.US, "%.1f MB", mb)
    }
}

fun formatMb(mb: Float): String {
    return if (mb >= 100f) {
        String.format(Locale.US, "%.0f MB", mb)
    } else {
        String.format(Locale.US, "%.1f MB", mb)
    }
}
