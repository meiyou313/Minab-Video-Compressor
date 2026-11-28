package com.pocketbrake.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pocketbrake.app.model.AppLanguage
import com.pocketbrake.app.model.CompressionEngine
import com.pocketbrake.app.model.CompressionProgress
import com.pocketbrake.app.model.CompressionRecord
import com.pocketbrake.app.model.CompressionState
import com.pocketbrake.app.ui.components.GlassStudioCard
import com.pocketbrake.app.ui.components.GradientPillButton
import com.pocketbrake.app.ui.i18n.LocalAppStrings
import com.pocketbrake.app.ui.theme.LocalPocketColors
import java.util.Locale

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

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                            .size(44.dp)
                            .clip(RoundedCornerShape(15.dp))
                            .background(colors.primaryBrush),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VideoLibrary,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = strings.appName,
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.textPrimary
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = colors.success.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = strings.versionBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.success,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = strings.tagline,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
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
                        shape = RoundedCornerShape(12.dp),
                        color = colors.glassCard,
                        border = BorderStroke(1.dp, colors.glassBorder),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onToggleLanguage)
                    ) {
                        Text(
                            text = if (language == AppLanguage.FA) "EN" else "فا",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.gradientEnd,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                    IconButton(onClick = onOpenThemePicker) {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = strings.themeSheetTitle,
                            tint = colors.gradientMid
                        )
                    }
                    IconButton(onClick = { showAbout = true }) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = strings.aboutTitle,
                            tint = colors.textSecondary
                        )
                    }
                }
            }
        }

        // Live Background Compression Banner
        item {
            AnimatedVisibility(
                visible = activeProgress.state == CompressionState.RUNNING ||
                    activeProgress.state == CompressionState.PROBING,
                enter = fadeIn() + slideInVertically()
            ) {
                GlassStudioCard(
                    highlightBorder = true,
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
                                color = colors.textPrimary
                            )
                            Text(
                                text = "${activeProgress.currentFileName} • ${strings.bgTapReturn}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.gradientEnd,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "${(activeProgress.progressFraction * 100).toInt()}%",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.gradientStart
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { activeProgress.progressFraction.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape),
                        color = colors.gradientStart,
                        trackColor = colors.glassCardAlt
                    )
                }
            }
        }

        // Expressive Hero Pick Video Card
        item {
            GlassStudioCard(
                highlightBorder = true,
                contentPadding = PaddingValues(18.dp)
            ) {
                GradientPillButton(
                    text = strings.pickSingle,
                    icon = Icons.Rounded.Add,
                    onClick = onPickSingleVideo,
                    modifier = Modifier.fillMaxWidth(),
                    height = 56.dp
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = strings.pickSingleSub,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onPickBatchVideos),
                    shape = RoundedCornerShape(16.dp),
                    color = colors.glassCardAlt,
                    border = BorderStroke(1.dp, colors.glassBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LibraryAdd,
                            contentDescription = null,
                            tint = colors.gradientEnd,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = strings.pickBatch,
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textPrimary
                        )
                    }
                }
            }
        }

        // Total Space Saved Metric Strip
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.success.copy(alpha = 0.13f),
                border = BorderStroke(1.dp, colors.success.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(colors.success.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Savings,
                                contentDescription = null,
                                tint = colors.success,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = strings.totalSavedLabel,
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary
                        )
                    }
                    Text(
                        text = formatBytesReadable(totalBytesSaved),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = colors.success
                    )
                }
            }
        }

        // Recent Compressions Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = strings.recentTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colors.gradientStart.copy(alpha = 0.15f)
                ) {
                    Text(
                        text = strings.gplBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.gradientStart,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }

        if (recentRecords.isEmpty()) {
            item {
                GlassStudioCard(contentPadding = PaddingValues(20.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = colors.gradientEnd,
                            modifier = Modifier.size(32.dp)
                        )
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
            }
        } else {
            items(recentRecords, key = { it.id }) { rec ->
                GlassStudioCard(
                    onClick = { onOpenRecord(rec) },
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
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
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "${formatMb(rec.originalMb)} → ${formatMb(rec.compressedMb)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                    Icon(
                                        imageVector = if (rec.engine == CompressionEngine.SOFTWARE_FFMPEG) {
                                            Icons.Rounded.AutoAwesome
                                        } else {
                                            Icons.Rounded.Bolt
                                        },
                                        contentDescription = null,
                                        tint = if (rec.engine == CompressionEngine.SOFTWARE_FFMPEG) {
                                            colors.gradientStart
                                        } else {
                                            colors.hardwareStart
                                        },
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = rec.codec.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textSecondary
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colors.success.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "-${rec.savingsPercent}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.success,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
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
                        Text(text = "•", color = colors.gradientEnd, style = MaterialTheme.typography.bodyMedium)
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
