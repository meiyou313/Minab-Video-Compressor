package com.pocketbrake.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pocketbrake.app.model.AppLanguage
import com.pocketbrake.app.model.CompressionProgress
import com.pocketbrake.app.model.CompressionRecord
import com.pocketbrake.app.model.CompressionState
import com.pocketbrake.app.ui.components.GradientPillButton
import com.pocketbrake.app.ui.i18n.LocalAppStrings
import com.pocketbrake.app.ui.theme.LocalPocketColors
import java.util.Locale

/**
 * Minimal home (direction A / VYDO pattern): slim top bar with an
 * overflow menu, one large primary action, total saved as a single
 * caption line, and a clean divider-separated recent list. The six
 * stacked sections of the old screen are gone; every action
 * (language, theme, about, single/batch pick, resume, open record)
 * is still reachable through the same callbacks.
 *
 * Note: on this branch (main) there is no Logs navigation in
 * HomeScreen — the Logs screen lives on feature/app-logs — so the
 * overflow menu holds language / theme / about only.
 */
@OptIn(ExperimentalMaterial3Api::class)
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
    onOpenRecord: (CompressionRecord) -> Unit
) {
    val colors = LocalPocketColors.current
    val strings = LocalAppStrings.current
    var showAbout by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Slim top bar: title + overflow menu
        item {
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

                Box {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = null,
                            tint = colors.textPrimary
                        )
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        containerColor = colors.glassCard
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    if (language == AppLanguage.FA) "Switch to English" else "تغییر به فارسی"
                                )
                            },
                            onClick = {
                                showMenu = false
                                onToggleLanguage()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(strings.themeSheetTitle) },
                            onClick = {
                                showMenu = false
                                onOpenThemePicker()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(strings.aboutTitle) },
                            onClick = {
                                showMenu = false
                                showAbout = true
                            }
                        )
                    }
                }
            }
        }

        // Total saved — one small caption line, not a metric card
        item {
            Text(
                text = "${strings.totalSavedLabel}: ${formatBytesReadable(totalBytesSaved)}",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
        }

        // Live background compression — one slim line, only when running
        item {
            AnimatedVisibility(
                visible = activeProgress.state == CompressionState.RUNNING ||
                    activeProgress.state == CompressionState.PROBING,
                enter = fadeIn() + slideInVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onResumeProcessingView),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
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
                            .height(4.dp)
                            .clip(CircleShape),
                        color = colors.gradientStart,
                        trackColor = colors.glassCardAlt
                    )
                }
            }
        }

        // Primary action
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GradientPillButton(
                    text = strings.pickSingle,
                    icon = Icons.Rounded.Add,
                    onClick = onPickSingleVideo,
                    modifier = Modifier.fillMaxWidth(),
                    height = 56.dp
                )
                Text(
                    text = strings.pickSingleSub,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
                TextButton(
                    onClick = onPickBatchVideos,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(text = strings.pickBatch, color = colors.gradientStart)
                }
            }
        }

        // Recent list header
        item {
            Text(
                text = strings.recentTitle,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )
        }

        if (recentRecords.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = strings.emptyRecentTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary
                    )
                    Text(
                        text = strings.emptyRecentSub,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }
        } else {
            itemsIndexed(recentRecords, key = { _, rec -> rec.id }) { index, rec ->
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenRecord(rec) }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.glassCardAlt),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = colors.gradientStart,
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
                    if (index < recentRecords.lastIndex) {
                        HorizontalDivider(color = colors.glassBorder)
                    }
                }
            }
        }
    }

    if (showAbout) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showAbout = false },
            sheetState = sheetState,
            containerColor = colors.glassCard,
            contentColor = colors.textPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "${strings.aboutTitle} (${strings.versionBadge})",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary
                )
                strings.aboutLines.forEach { line ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(text = "•", color = colors.gradientStart, style = MaterialTheme.typography.bodyMedium)
                        Text(text = line, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                GradientPillButton(
                    text = strings.close,
                    onClick = { showAbout = false },
                    modifier = Modifier.fillMaxWidth(),
                    height = 48.dp
                )
            }
        }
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
