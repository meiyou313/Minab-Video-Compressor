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
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.pocketbrake.app.ui.components.GlassStudioCard
import com.pocketbrake.app.ui.components.GradientPillButton
import com.pocketbrake.app.ui.components.LiquidProgressRing
import com.pocketbrake.app.ui.components.PocketErrorState
import com.pocketbrake.app.ui.components.StatTile
import com.pocketbrake.app.ui.i18n.LocalAppStrings
import com.pocketbrake.app.ui.theme.LocalPocketColors
import java.util.Locale

/**
 * Studio processing screen (v0.1.0 redesign): large gradient progress
 * ring, live stat tiles, thermal chip, fallback notice card and the
 * waiting queue as cards. Error state is a centred error state with
 * Retry / Back Home. All values and callbacks are unchanged.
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
                PocketErrorState(
                    title = strings.errorTitle,
                    message = progress.errorMessage ?: "Unknown encoding error"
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

        // Large progress ring + file name
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(vertical = 8.dp)
            ) {
                LiquidProgressRing(
                    progressFraction = progress.progressFraction,
                    isHardware = isHw,
                    ringSize = 200.dp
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
                GlassStudioCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = colors.warning,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = strings.fallbackNotice,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textPrimary
                        )
                    }
                }
            }
        }

        // Live stat tiles
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatTile(
                    value = String.format(Locale.US, "%.1f MB", progress.writtenMb),
                    label = strings.writtenLabel,
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    value = "${progress.currentFps.toInt()} fps",
                    label = strings.speedFpsLabel,
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    value = formatEtaDuration(progress.etaSeconds),
                    label = strings.etaLabel,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Thermal chip
        item {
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

        item {
            Text(
                text = strings.bgSafeHint,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                textAlign = TextAlign.Center
            )
        }

        // Waiting queue
        if (remainingVideos.isNotEmpty()) {
            itemsIndexed(remainingVideos) { _, v ->
                GlassStudioCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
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
                }
            }
        }

        // Cancel as outlined danger button
        item {
            OutlinedButton(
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
