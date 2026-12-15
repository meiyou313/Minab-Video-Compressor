package com.pocketbrake.app.ui.screens

import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketbrake.app.model.CompressionEngine
import com.pocketbrake.app.model.CompressionProgress
import com.pocketbrake.app.model.CompressionState
import com.pocketbrake.app.model.OutputMode
import com.pocketbrake.app.model.ThermalLevel
import com.pocketbrake.app.model.VideoInfo
import com.pocketbrake.app.ui.components.AnimatedRollingText
import com.pocketbrake.app.ui.components.CompressionApertureCanvas
import com.pocketbrake.app.ui.components.EditorialPrimaryButton
import com.pocketbrake.app.ui.components.EditorialSecondaryButton
import com.pocketbrake.app.ui.components.ErrorShakeContainer
import com.pocketbrake.app.ui.components.SectionOverline
import com.pocketbrake.app.ui.components.formatEtaDuration
import com.pocketbrake.app.ui.components.formatFpsLabel
import com.pocketbrake.app.ui.components.formatMb
import com.pocketbrake.app.ui.components.formatPercentDelta
import com.pocketbrake.app.ui.components.ltrIsolate
import com.pocketbrake.app.ui.i18n.LocalAppStrings
import com.pocketbrake.app.ui.theme.LocalMinabColors
import com.pocketbrake.app.ui.theme.MinabMono
import com.pocketbrake.app.ui.theme.MinabMotion
import com.pocketbrake.app.ui.theme.MinabRadius
import com.pocketbrake.app.ui.theme.MinabSpace
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun ProcessingScreen(
    progress: CompressionProgress,
    queuedVideos: List<VideoInfo>,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onOpenBugLogs: () -> Unit,
    onBackHome: () -> Unit
) {
    val colors = LocalMinabColors.current
    val strings = LocalAppStrings.current
    val isHw = progress.activeEngine == CompressionEngine.HARDWARE_MEDIACODEC

    if (progress.state == CompressionState.FAILED) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(MinabSpace.Lg),
            contentAlignment = Alignment.Center
        ) {
            ErrorShakeContainer(triggerKey = progress.errorMessage ?: "error") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(colors.danger.copy(alpha = 0.13f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = colors.danger,
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    Text(
                        text = strings.errorTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.ink,
                        textAlign = TextAlign.Center
                    )

                    if (progress.currentFileName.isNotBlank()) {
                        Text(
                            text = ltrIsolate(progress.currentFileName),
                            style = MinabMono.bodySmall,
                            color = colors.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Surface(
                            shape = RoundedCornerShape(MinabRadius.Control),
                            color = colors.surfaceSubtle,
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 72.dp, max = 200.dp)
                                    .verticalScroll(rememberScrollState())
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = progress.errorMessage ?: "Unknown encoding error",
                                    style = MinabMono.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                    color = colors.inkSecondary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    EditorialPrimaryButton(
                        text = strings.retryBtn,
                        icon = Icons.Rounded.Refresh,
                        onClick = onRetry,
                        modifier = Modifier.fillMaxWidth()
                    )

                    EditorialSecondaryButton(
                        text = strings.viewDownloadBugLogBtn,
                        icon = Icons.Rounded.BugReport,
                        textColor = colors.accent,
                        borderColor = colors.accent.copy(alpha = 0.35f),
                        containerColor = colors.accentSoft,
                        onClick = onOpenBugLogs,
                        modifier = Modifier.fillMaxWidth()
                    )

                    EditorialSecondaryButton(
                        text = strings.backHomeBtn,
                        onClick = onBackHome,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
        return
    }

    val easedEta by animateIntAsState(
        targetValue = progress.etaSeconds,
        animationSpec = tween(MinabMotion.STANDARD, easing = MinabMotion.EaseOutExpo),
        label = "eta_ease"
    )

    val remainingVideos = if (progress.totalCount > 1 && progress.currentIndex < queuedVideos.size) {
        queuedVideos.drop(progress.currentIndex + 1)
    } else {
        emptyList()
    }

    val isFinalizing = progress.progressFraction >= 0.99f
    val statusText = when {
        isFinalizing -> strings.finalizingLabel
        progress.outputMode != OutputMode.COMPRESS_VIDEO -> strings.outputModeNames[progress.outputMode] ?: "FFmpeg"
        isHw -> "Media3 HW"
        else -> "HandBrake"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = MinabSpace.Lg, vertical = MinabSpace.Sm),
            verticalArrangement = Arrangement.spacedBy(10.dp),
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
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.ink
                        )
                        if (progress.totalCount > 1) {
                            Text(
                                text = strings.queueProgressLabel(
                                    (progress.currentIndex + 1).coerceAtMost(progress.totalCount),
                                    progress.totalCount
                                ),
                                style = MinabMono.bodySmall,
                                color = colors.accent
                            )
                        }
                    }

                    val resPart = listOf(progress.sourceResolutionBadge, progress.targetResolutionLabel)
                        .filter { it.isNotBlank() }
                        .distinct()
                        .joinToString("→")
                    val resSuffix = if (resPart.isNotBlank()) " · $resPart" else ""
                    val badgeText = if (progress.outputMode != OutputMode.COMPRESS_VIDEO) {
                        ltrIsolate(progress.outputContainerLabel)
                    } else if (isHw) {
                        ltrIsolate("HW · ${progress.activeCodec.label}$resSuffix")
                    } else {
                        ltrIsolate("${progress.activeCodec.label} · RF ${progress.activeRf}$resSuffix")
                    }
                    val badgeTone = if (isHw) colors.hardwareAccent else colors.accent
                    Surface(
                        shape = RoundedCornerShape(MinabRadius.Control),
                        color = badgeTone.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, badgeTone.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = badgeText,
                            style = MinabMono.bodySmall,
                            color = badgeTone,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Compact Kinetic Aperture Progress (leaves lower area clean for future mini-game)
            item {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CompressionApertureCanvas(
                        progressFraction = progress.progressFraction,
                        currentFps = progress.currentFps,
                        isHardware = isHw,
                        statusLabel = statusText,
                        etaText = if (isFinalizing) "" else formatEtaDuration(easedEta),
                        ringSize = 166.dp
                    )
                    Text(
                        text = ltrIsolate(progress.currentFileName),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    val compactResDelta = listOf(progress.sourceResolutionBadge, progress.targetResolutionLabel)
                        .filter { it.isNotBlank() }
                        .joinToString("→")
                    val estSavedPct = if (progress.sourceMb > 0.1f && progress.estimatedOutputMb > 0.1f) {
                        ((1f - (progress.estimatedOutputMb / progress.sourceMb)) * 100f).roundToInt().coerceIn(0, 99)
                    } else 0
                    val summaryLine = buildString {
                        if (compactResDelta.isNotBlank()) append(compactResDelta)
                        if (progress.sourceMb > 0.1f && progress.estimatedOutputMb > 0.1f) {
                            if (isNotEmpty()) append(" · ")
                            append("${formatMb(progress.sourceMb)} → ~${formatMb(progress.estimatedOutputMb)}")
                            if (estSavedPct > 0) append(" (${formatPercentDelta(estSavedPct)})")
                        }
                    }
                    if (summaryLine.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(MinabRadius.Micro),
                            color = colors.success.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = ltrIsolate(summaryLine),
                                style = MinabMono.bodySmall.copy(fontSize = 11.sp),
                                color = colors.success,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            if (progress.fallbackNotice) {
                item {
                    Surface(
                        shape = RoundedCornerShape(MinabRadius.Control),
                        color = colors.warning.copy(alpha = 0.13f),
                        border = BorderStroke(1.dp, colors.warning.copy(alpha = 0.35f)),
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

            // Rich 2-Row Live Telemetry Grid (Requirement #5)
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = colors.border)
                    // Row 1: Original Size | Estimated Output | Live Written
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                            .padding(vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TelemetryColumn(
                            label = strings.originalSizeLabel,
                            value = if (progress.sourceMb > 0.05f) formatMb(progress.sourceMb) else "—",
                            modifier = Modifier.weight(1f)
                        )
                        VerticalDivider(color = colors.border, modifier = Modifier.fillMaxHeight())
                        TelemetryColumn(
                            label = strings.estimatedSizeLabel,
                            value = if (progress.estimatedOutputMb > 0.05f) ltrIsolate("~${formatMb(progress.estimatedOutputMb)}") else "—",
                            modifier = Modifier.weight(1f)
                        )
                        VerticalDivider(color = colors.border, modifier = Modifier.fillMaxHeight())
                        TelemetryColumn(
                            label = strings.writtenLabel,
                            value = if (progress.writtenMb < 0.05f) "—" else formatMb(progress.writtenMb),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    HorizontalDivider(color = colors.border)
                    // Row 2: Speed (fps + X) | Elapsed | Remaining ETA
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                            .padding(vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val speedStr = when {
                            progress.currentFps >= 1f && progress.speedMultiplier >= 0.1f ->
                                ltrIsolate("${progress.currentFps.toInt()} fps · ${String.format(Locale.US, "%.1f×", progress.speedMultiplier)}")
                            progress.currentFps >= 1f -> formatFpsLabel(progress.currentFps.toInt())
                            progress.speedMultiplier >= 0.1f -> ltrIsolate(String.format(Locale.US, "%.1f×", progress.speedMultiplier))
                            else -> "—"
                        }
                        TelemetryColumn(
                            label = strings.speedFpsLabel,
                            value = speedStr,
                            modifier = Modifier.weight(1f)
                        )
                        VerticalDivider(color = colors.border, modifier = Modifier.fillMaxHeight())
                        TelemetryColumn(
                            label = strings.elapsedLabel,
                            value = formatEtaDuration(progress.elapsedSeconds),
                            modifier = Modifier.weight(1f)
                        )
                        VerticalDivider(color = colors.border, modifier = Modifier.fillMaxHeight())
                        TelemetryColumn(
                            label = strings.etaLabel,
                            value = if (isFinalizing) "…" else formatEtaDuration(easedEta),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    HorizontalDivider(color = colors.border)
                }
            }

            // Quiet Compact Thermal + Background Note
            item {
                val (thermColor, thermText) = when (progress.thermalLevel) {
                    ThermalLevel.NORMAL -> colors.success to strings.thermalNormal
                    ThermalLevel.WARM -> colors.warning to strings.thermalWarm
                    ThermalLevel.HOT -> colors.danger to strings.thermalHot
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Thermostat,
                        contentDescription = null,
                        tint = thermColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "$thermText · ${strings.bgSafeHint}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = colors.inkSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (remainingVideos.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SectionOverline(
                            text = strings.queueProgressLabel(progress.currentIndex + 1, progress.totalCount)
                        )
                        HorizontalDivider(color = colors.border)
                    }
                }
                items(remainingVideos) { v ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = ltrIsolate(v.displayName),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = formatMb(v.sizeMb),
                            style = MinabMono.bodySmall,
                            color = colors.inkSecondary
                        )
                    }
                    HorizontalDivider(color = colors.border)
                }
            }
        }

        // Anchored Bottom Cancel Bar
        Surface(
            color = colors.canvas,
            border = BorderStroke(1.dp, colors.border)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MinabSpace.Lg, vertical = MinabSpace.Md)
            ) {
                EditorialSecondaryButton(
                    text = strings.cancelBtn,
                    icon = Icons.Rounded.Close,
                    textColor = colors.danger,
                    borderColor = colors.danger.copy(alpha = 0.42f),
                    containerColor = colors.danger.copy(alpha = 0.08f),
                    onClick = onCancel,
                    modifier = Modifier.fillMaxWidth(),
                    height = 48.dp
                )
            }
        }
    }
}

@Composable
private fun TelemetryColumn(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalMinabColors.current
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
            color = colors.inkSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(3.dp))
        AnimatedRollingText(
            text = value,
            style = MinabMono.bodySmall.copy(fontSize = 11.5.sp),
            color = colors.ink
        )
    }
}
