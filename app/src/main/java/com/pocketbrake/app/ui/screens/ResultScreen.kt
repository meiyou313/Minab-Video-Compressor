package com.pocketbrake.app.ui.screens

import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.pocketbrake.app.model.CompressionEngine
import com.pocketbrake.app.model.CompressionRecord
import com.pocketbrake.app.ui.components.CelebrationBurstOverlay
import com.pocketbrake.app.ui.components.GlassStudioCard
import com.pocketbrake.app.ui.components.GradientPillButton
import com.pocketbrake.app.ui.i18n.LocalAppStrings
import com.pocketbrake.app.ui.theme.LocalPocketColors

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

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Savings Card
            item {
                GlassStudioCard(highlightBorder = true, contentPadding = PaddingValues(18.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(colors.success.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = colors.success,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.resultTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary
                            )
                            Text(
                                text = record.fileName,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.glassCardAlt
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${formatMb(record.originalMb)} → ${formatMb(record.compressedMb)}",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = colors.textPrimary
                                )
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = colors.success.copy(alpha = 0.18f)
                                ) {
                                    Text(
                                        text = "-${record.savingsPercent}% • ${strings.freedLabel(formatBytesReadable(record.savedBytes))}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.success,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            // Visual animated bar comparison
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(CircleShape)
                                    .background(colors.glassBorder.copy(alpha = 0.5f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(compressedBarFraction)
                                        .height(10.dp)
                                        .clip(CircleShape)
                                        .background(colors.primaryBrush)
                                )
                            }
                        }
                    }
                }
            }

            // Real Media3 Before/After Player
            item {
                GlassStudioCard(contentPadding = PaddingValues(14.dp)) {
                    Text(
                        text = strings.playbackCompareTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    if (!record.originalDeleted) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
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
                        Spacer(modifier = Modifier.height(10.dp))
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

            // Technical Grid
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetaGridCard(
                        label = strings.metaEngine,
                        value = if (record.engine == CompressionEngine.SOFTWARE_FFMPEG) "HandBrake (SW)" else "MediaCodec (HW)",
                        modifier = Modifier.weight(1f)
                    )
                    MetaGridCard(
                        label = strings.metaCodec,
                        value = record.codec.label,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetaGridCard(
                        label = strings.metaResolution,
                        value = record.resolutionLabel,
                        modifier = Modifier.weight(1f)
                    )
                    MetaGridCard(
                        label = strings.metaTime,
                        value = formatEtaDuration((record.elapsedMs / 1000L).toInt().coerceAtLeast(1)),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Actions
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    GradientPillButton(
                        text = strings.shareBtn,
                        icon = Icons.Rounded.Share,
                        onClick = onShare,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (record.originalDeleted) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = colors.success.copy(alpha = 0.14f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = strings.origDeletedDone,
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.success,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    } else {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { showDeleteDialog = true },
                            shape = RoundedCornerShape(16.dp),
                            color = colors.error.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, colors.error.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = null,
                                    tint = colors.error,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(
                                    text = strings.deleteOrigBtn,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.error
                                )
                            }
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(onClick = onDone),
                        shape = RoundedCornerShape(16.dp),
                        color = colors.glassCard,
                        border = BorderStroke(1.dp, colors.glassBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DoneAll,
                                contentDescription = null,
                                tint = colors.gradientEnd,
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
                }
            }
        }

        CelebrationBurstOverlay()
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
            .clip(RoundedCornerShape(11.dp))
            .background(
                if (selected) colors.primaryBrush else androidx.compose.ui.graphics.SolidColor(Color.Transparent)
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
private fun MetaGridCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalPocketColors.current
    GlassStudioCard(modifier = modifier, contentPadding = PaddingValues(12.dp)) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
        Spacer(modifier = Modifier.height(3.dp))
        Text(text = value, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
    }
}
