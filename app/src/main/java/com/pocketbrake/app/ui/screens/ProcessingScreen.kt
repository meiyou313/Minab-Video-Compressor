package com.pocketbrake.app.ui.screens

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pocketbrake.app.model.CompressionEngine
import com.pocketbrake.app.model.CompressionProgress
import com.pocketbrake.app.model.CompressionState
import com.pocketbrake.app.model.ThermalLevel
import com.pocketbrake.app.model.VideoInfo
import com.pocketbrake.app.ui.components.AnimatedRollingText
import com.pocketbrake.app.ui.components.GlassStudioCard
import com.pocketbrake.app.ui.components.GradientPillButton
import com.pocketbrake.app.ui.components.LiquidProgressRing
import com.pocketbrake.app.ui.i18n.LocalAppStrings
import com.pocketbrake.app.ui.theme.LocalPocketColors
import java.util.Locale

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
            GlassStudioCard(highlightBorder = true, contentPadding = PaddingValues(20.dp)) {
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
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(onClick = onBackHome),
                        shape = RoundedCornerShape(16.dp),
                        color = colors.glassCardAlt,
                        border = BorderStroke(1.dp, colors.glassBorder)
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 13.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(strings.backHomeBtn, style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                        }
                    }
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
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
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
                            color = colors.gradientEnd
                        )
                    }
                }
                val engineBadge = if (isHw) {
                    "MediaCodec HW • ${progress.activeCodec.label}"
                } else {
                    "${progress.activeCodec.label} • RF ${progress.activeRf}"
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = (if (isHw) colors.hardwareStart else colors.gradientStart).copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, (if (isHw) colors.hardwareStart else colors.gradientStart).copy(alpha = 0.45f))
                ) {
                    Text(
                        text = engineBadge,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isHw) colors.hardwareStart else colors.gradientStart,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // Hero Liquid Progress Ring
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(vertical = 8.dp)
            ) {
                LiquidProgressRing(
                    progressFraction = progress.progressFraction,
                    isHardware = isHw,
                    ringSize = 225.dp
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
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.warning.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, colors.warning.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.fallbackNotice,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.warning,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        // Live Telemetry 3-Column Strip
        item {
            GlassStudioCard(contentPadding = PaddingValues(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TelemetryTile(
                        label = strings.writtenLabel,
                        value = String.format(Locale.US, "%.1f MB", progress.writtenMb),
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryTile(
                        label = strings.speedFpsLabel,
                        value = "${progress.currentFps.toInt()} fps",
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryTile(
                        label = strings.etaLabel,
                        value = formatEtaDuration(progress.etaSeconds),
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                val (thermColor, thermText) = when (progress.thermalLevel) {
                    ThermalLevel.NORMAL -> colors.success to strings.thermalNormal
                    ThermalLevel.WARM -> colors.warning to strings.thermalWarm
                    ThermalLevel.HOT -> colors.error to strings.thermalHot
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = thermColor.copy(alpha = 0.15f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Thermostat,
                            contentDescription = null,
                            tint = thermColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = thermText,
                            style = MaterialTheme.typography.labelMedium,
                            color = thermColor
                        )
                    }
                }
            }
        }

        // Background Notification Hint
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.glassCard.copy(alpha = 0.78f),
                border = BorderStroke(1.dp, colors.glassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(colors.gradientEnd.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = colors.gradientEnd,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = strings.bgSafeHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }
        }

        // Waiting Queue List
        if (remainingVideos.isNotEmpty()) {
            items(remainingVideos) { v ->
                GlassStudioCard(contentPadding = PaddingValues(12.dp)) {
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

        // Cancel Button
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(onClick = onCancel),
                shape = RoundedCornerShape(18.dp),
                color = colors.error.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, colors.error.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = colors.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = strings.cancelBtn,
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.error
                    )
                }
            }
        }
    }
}

@Composable
private fun TelemetryTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalPocketColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = colors.glassCardAlt
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(4.dp))
            AnimatedRollingText(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary
            )
        }
    }
}
