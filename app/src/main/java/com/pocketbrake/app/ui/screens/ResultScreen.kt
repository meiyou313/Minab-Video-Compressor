package com.pocketbrake.app.ui.screens

import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.pocketbrake.app.model.CompressionEngine
import com.pocketbrake.app.model.CompressionRecord
import com.pocketbrake.app.ui.components.GradientPillButton
import com.pocketbrake.app.ui.i18n.LocalAppStrings
import com.pocketbrake.app.ui.theme.LocalPocketColors

/**
 * Minimal result (direction A / VYDO pattern): the big savings number
 * comes first, then the before/after player, then the technical
 * details as plain rows, then Share and Done as the only prominent
 * actions — delete-original is a quiet text button. No hero card,
 * no confetti, no gradient bar; all callbacks are unchanged.
 */
@Composable
fun ResultScreen(
    record: CompressionRecord,
    onShare: () -> Unit,
    onDeleteOriginal: () -> Unit,
    onDone: () -> Unit
) {
    val colors = LocalPocketColors.current
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    var showCompressed by remember { mutableStateOf(true) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    var animateBar by remember { mutableStateOf(false) }
    LaunchedEffect(record.id) { animateBar = true }
    val compressedBarFraction by animateFloatAsState(
        targetValue = if (animateBar) {
            (record.compressedBytes.toFloat() / record.originalBytes.coerceAtLeast(1L)).coerceIn(0.06f, 1f)
        } else 1f,
        animationSpec = tween(900, easing = FastOutSlowInEasing),
        label = "bar_ratio"
    )

    val activeUri = remember(record.id, showCompressed, record.originalDeleted) {
        val str = if (showCompressed || record.originalDeleted) record.outputUriString else record.sourceUriString
        Uri.parse(str)
    }

    val exoPlayer = remember(record.id) {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = ExoPlayer.REPEAT_MODE_ONE
            playWhenReady = false
        }
    }

    LaunchedEffect(activeUri) {
        val pos = exoPlayer.currentPosition
        val wasPlaying = exoPlayer.isPlaying
        exoPlayer.setMediaItem(MediaItem.fromUri(activeUri))
        exoPlayer.prepare()
        if (pos > 0L) exoPlayer.seekTo(pos)
        exoPlayer.playWhenReady = wasPlaying
    }

    DisposableEffect(exoPlayer) {
        onDispose { exoPlayer.release() }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        // Big savings number first
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = colors.success,
                    modifier = Modifier.size(28.dp)
                )
                Text(
                    text = strings.resultTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "-${record.savingsPercent}%",
                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "${formatMb(record.originalMb)} → ${formatMb(record.compressedMb)}",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = strings.freedLabel(formatBytesReadable(record.savedBytes)),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.success,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = record.fileName,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(colors.glassBorder)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(compressedBarFraction)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(colors.gradientStart)
                    )
                }
            }
        }

        // Before / after player
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = strings.playbackCompareTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary
                )

                if (!record.originalDeleted) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.glassCardAlt)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        CompareTab(
                            label = "${strings.tabCompressed} (${formatMb(record.compressedMb)})",
                            selected = showCompressed,
                            onClick = { showCompressed = true },
                            modifier = Modifier.weight(1f)
                        )
                        CompareTab(
                            label = "${strings.tabOriginal} (${formatMb(record.originalMb)})",
                            selected = !showCompressed,
                            onClick = { showCompressed = false },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.Black)
                ) {
                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                player = exoPlayer
                                useController = true
                                layoutParams = FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        // Technical details as plain rows
        item {
            Column {
                DetailRow(
                    label = strings.metaEngine,
                    value = if (record.engine == CompressionEngine.SOFTWARE_FFMPEG) "HandBrake (SW)" else "MediaCodec (HW)"
                )
                HorizontalDivider(color = colors.glassBorder)
                DetailRow(label = strings.metaCodec, value = record.codec.label)
                HorizontalDivider(color = colors.glassBorder)
                DetailRow(label = strings.metaResolution, value = record.resolutionLabel)
                HorizontalDivider(color = colors.glassBorder)
                DetailRow(
                    label = strings.metaTime,
                    value = formatEtaDuration((record.elapsedMs / 1000L).toInt().coerceAtLeast(1))
                )
            }
        }

        // Actions: Share + Done prominent, delete-original quiet
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GradientPillButton(
                    text = strings.shareBtn,
                    icon = Icons.Rounded.Share,
                    onClick = onShare,
                    modifier = Modifier.fillMaxWidth()
                )

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onDone),
                    shape = RoundedCornerShape(16.dp),
                    color = colors.glassCardAlt
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DoneAll,
                            contentDescription = null,
                            tint = colors.gradientStart,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = strings.doneBtn,
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textPrimary
                        )
                    }
                }

                if (record.originalDeleted) {
                    Text(
                        text = strings.origDeletedDone,
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.success,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                    )
                } else {
                    TextButton(
                        onClick = { showDeleteDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = colors.error,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = strings.deleteOrigBtn,
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.error
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = colors.glassCard,
            title = { Text(strings.deleteDialogTitle, color = colors.textPrimary) },
            text = { Text(strings.deleteDialogBody, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    onDeleteOriginal()
                }) {
                    Text(strings.deleteConfirm, color = colors.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(strings.deleteCancel, color = colors.textPrimary)
                }
            }
        )
    }
}

@Composable
private fun CompareTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalPocketColors.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (selected) SolidColor(colors.gradientStart) else SolidColor(Color.Transparent)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp, horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) Color.White else colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DetailRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalPocketColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        Text(text = value, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
    }
}
