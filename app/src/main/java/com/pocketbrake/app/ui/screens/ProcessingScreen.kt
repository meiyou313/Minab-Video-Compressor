package com.pocketbrake.app.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pocketbrake.app.model.CompressionEngine
import com.pocketbrake.app.model.CompressionProgress
import com.pocketbrake.app.model.CompressionState
import com.pocketbrake.app.model.ThermalLevel
import com.pocketbrake.app.model.VideoInfo
import com.pocketbrake.app.ui.components.GradientPillButton
import com.pocketbrake.app.ui.components.LiquidProgressRing
import com.pocketbrake.app.ui.i18n.LocalAppStrings
import com.pocketbrake.app.ui.theme.LocalPocketColors
import java.util.Locale

/**
 * Minimal processing screen (direction A / VYDO pattern): a thin
 * progress ring with the %, one caption line of live stats, and a
 * quiet Cancel text action. The liquid wave, equalizer bars,
 * telemetry tiles and notification card are gone; all callbacks
 * and values (written MB, fps, ETA, thermal level, queue) are the
 * same as before.
 */
@Composable
fun ProcessingScreen(
    progress: CompressionProgress,
    queuedVideos: List<VideoInfo>,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onBackHome: () -> Unit
) {
    val colors = LocalPocketColors.current
    val strings = LocalAppStrings.current
    val isHw = progress.activeEngine == CompressionEngine.HARDWARE_MEDIACODEC

    if (progress.state == CompressionState.FAILED) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = colors.error,
                    modifier = Modifier.size(48.dp)
                )
                Text(
                    text = strings.errorTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary
                )
                Text(
                    text = progress.errorMessage ?: "Unknown encoding error",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center
                )
                GradientPillButton(
                    text = strings.retryBtn,
                    onClick = onRetry,
                    modifier = Modifier.fillMaxWidth()
                )
                TextButton(
                    onClick = onBackHome,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(strings.backHomeBtn, color = colors.gradientStart)
                }
            }
        }
        return
    }

    val remainingVideos = if (progress.totalCount > 1 && progress.currentIndex < queuedVideos.size) {
        queuedVideos.drop(progress.currentIndex + 1)
    } else {
        emptyList()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.processingTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary
                    )
                    if (progress.totalCount > 1) {
                        Text(
                            text = strings.queueProgressLabel(
                                (progress.currentIndex + 1).coerceAtMost(progress.totalCount),
                                progress.totalCount
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }
                val engineBadge = if (isHw) {
                    "MediaCodec HW • ${progress.activeCodec.label}"
                } else {
                    "${progress.activeCodec.label} • RF ${progress.activeRf}"
                }
                Text(
                    text = engineBadge,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary
                )
            }
        }

        // Thin progress ring + file name
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(vertical = 8.dp)
            ) {
                LiquidProgressRing(
                    progressFraction = progress.progressFraction,
                    isHardware = isHw,
                    ringSize = 168.dp
                )
                Text(
                    text = progress.currentFileName,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (progress.fallbackNotice) {
            item {
                Text(
                    text = strings.fallbackNotice,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.warning,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Minimal stats: one caption line + thermal line
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "${String.format(Locale.US, "%.1f MB", progress.writtenMb)} • ${progress.currentFps.toInt()} fps • ${formatEtaDuration(progress.etaSeconds)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center
                )

                val (thermColor, thermText) = when (progress.thermalLevel) {
                    ThermalLevel.NORMAL -> colors.success to strings.thermalNormal
                    ThermalLevel.WARM -> colors.warning to strings.thermalWarm
                    ThermalLevel.HOT -> colors.error to strings.thermalHot
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Thermostat,
                        contentDescription = null,
                        tint = thermColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = thermText,
                        style = MaterialTheme.typography.labelMedium,
                        color = thermColor
                    )
                }
            }
        }

        // Background hint as a quiet caption
        item {
            Text(
                text = strings.bgSafeHint,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                textAlign = TextAlign.Center
            )
        }

        // Waiting queue as plain rows
        if (remainingVideos.isNotEmpty()) {
            itemsIndexed(remainingVideos) { index, v ->
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = v.displayName,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = formatMb(v.sizeMb),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                    }
                    if (index < remainingVideos.lastIndex) {
                        HorizontalDivider(color = colors.glassBorder)
                    }
                }
            }
        }

        // Quiet Cancel text action
        item {
            TextButton(
                onClick = onCancel,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = colors.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = strings.cancelBtn,
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.error
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(4.dp)) }
    }
}
