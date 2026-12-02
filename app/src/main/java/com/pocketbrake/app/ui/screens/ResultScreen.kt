package com.pocketbrake.app.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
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
import com.pocketbrake.app.ui.components.BeforeAfterSplitSlider
import com.pocketbrake.app.ui.components.CheckmarkDrawIcon
import com.pocketbrake.app.ui.components.EditorialCard
import com.pocketbrake.app.ui.components.EditorialPrimaryButton
import com.pocketbrake.app.ui.components.EditorialSecondaryButton
import com.pocketbrake.app.ui.components.EditorialSegmentedControl
import com.pocketbrake.app.ui.components.SegmentOption
import com.pocketbrake.app.ui.components.formatBytesReadable
import com.pocketbrake.app.ui.components.formatEtaDuration
import com.pocketbrake.app.ui.components.formatMb
import com.pocketbrake.app.ui.i18n.LocalAppStrings
import com.pocketbrake.app.ui.theme.LocalMinabColors
import com.pocketbrake.app.ui.theme.MinabMono
import com.pocketbrake.app.ui.theme.MinabMotion
import com.pocketbrake.app.ui.theme.MinabRadius
import com.pocketbrake.app.ui.theme.MinabSpace
import com.pocketbrake.app.ui.theme.rememberReducedMotion
import kotlin.math.roundToInt

private enum class ResultMediaMode {
    SPLIT,
    PLAYER
}

@Composable
fun ResultScreen(
    record: CompressionRecord,
    comparisonFrames: Pair<Bitmap?, Bitmap?>,
    onShare: () -> Unit,
    onDeleteOriginal: () -> Unit,
    onDone: () -> Unit
) {
    val colors = LocalMinabColors.current
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val reducedMotion = rememberReducedMotion()

    val hasSplitFrames = comparisonFrames.first != null && comparisonFrames.second != null && !record.originalDeleted
    var mediaMode by remember(record.id, hasSplitFrames) {
        mutableStateOf(if (hasSplitFrames) ResultMediaMode.SPLIT else ResultMediaMode.PLAYER)
    }
    var showCompressedInPlayer by remember(record.id) { mutableStateOf(true) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    // Understated count-up celebration (500ms EaseOutExpo)
    val animT = remember(record.id) { Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(record.id) {
        if (!reducedMotion) {
            animT.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = MinabMotion.SLOW, easing = MinabMotion.EaseOutExpo)
            )
        }
    }

    val animatedPercent = (record.savingsPercent * animT.value).roundToInt()
    val animatedSavedBytes = (record.savedBytes * animT.value).toLong()
    val targetRatio = (record.compressedBytes.toFloat() / record.originalBytes.coerceAtLeast(1L)).coerceIn(0.06f, 1f)
    val animatedBarFraction = 1f - (1f - targetRatio) * animT.value

    val activeUri = remember(record.id, showCompressedInPlayer, record.originalDeleted) {
        val str = if (showCompressedInPlayer || record.originalDeleted) record.outputUriString else record.sourceUriString
        Uri.parse(str)
    }

    val exoPlayer = remember(record.id) {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = ExoPlayer.REPEAT_MODE_ONE
            playWhenReady = false
        }
    }

    LaunchedEffect(activeUri, mediaMode) {
        if (mediaMode == ResultMediaMode.PLAYER) {
            val pos = exoPlayer.currentPosition
            val wasPlaying = exoPlayer.isPlaying
            exoPlayer.setMediaItem(MediaItem.fromUri(activeUri))
            exoPlayer.prepare()
            if (pos > 0L) exoPlayer.seekTo(pos)
            exoPlayer.playWhenReady = wasPlaying
        } else {
            exoPlayer.pause()
        }
    }

    DisposableEffect(exoPlayer) {
        onDispose { exoPlayer.release() }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(horizontal = MinabSpace.Lg, vertical = MinabSpace.Lg),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Understated Savings Hero Card
        item {
            EditorialCard(contentPadding = PaddingValues(18.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CheckmarkDrawIcon(color = colors.success)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.resultTitle,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.ink
                        )
                        Text(
                            text = record.fileName,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(MinabRadius.Control),
                        color = colors.success.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "-$animatedPercent%",
                            style = MinabMono.metric,
                            color = colors.success,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    shape = RoundedCornerShape(MinabRadius.Control),
                    color = colors.surfaceSubtle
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
                                style = MinabMono.metric,
                                color = colors.ink
                            )
                            Text(
                                text = strings.freedLabel(formatBytesReadable(animatedSavedBytes)),
                                style = MinabMono.label,
                                color = colors.success
                            )
                        }

                        // Before vs After proportional bar
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape)
                                .background(colors.borderStrong)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(animatedBarFraction)
                                    .height(8.dp)
                                    .clip(CircleShape)
                                    .background(colors.accent)
                            )
                        }

                        Text(
                            text = strings.savedFolderNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkSecondary
                        )
                    }
                }
            }
        }

        // Interactive Split Comparison Slider / Video Player
        item {
            EditorialCard(contentPadding = PaddingValues(14.dp)) {
                if (hasSplitFrames) {
                    EditorialSegmentedControl(
                        options = listOf(
                            SegmentOption(ResultMediaMode.SPLIT, strings.tabSplitCompare),
                            SegmentOption(ResultMediaMode.PLAYER, strings.tabPlayVideo)
                        ),
                        selected = mediaMode,
                        onSelect = { mediaMode = it },
                        useAccentFill = false,
                        height = 40.dp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }

                if (mediaMode == ResultMediaMode.SPLIT && hasSplitFrames) {
                    BeforeAfterSplitSlider(
                        originalBitmap = comparisonFrames.first!!,
                        compressedBitmap = comparisonFrames.second!!,
                        originalLabel = strings.splitOriginalTag,
                        compressedLabel = strings.splitCompressedTag
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = strings.splitDragHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSecondary
                    )
                } else {
                    if (!record.originalDeleted) {
                        EditorialSegmentedControl(
                            options = listOf(
                                SegmentOption(true, "${strings.tabCompressed} (${formatMb(record.compressedMb)})"),
                                SegmentOption(false, "${strings.tabOriginal} (${formatMb(record.originalMb)})")
                            ),
                            selected = showCompressedInPlayer,
                            onSelect = { showCompressedInPlayer = it },
                            useAccentFill = false,
                            height = 38.dp
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(MinabRadius.Media))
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
        }

        // Technical Specs Card
        item {
            EditorialCard(contentPadding = PaddingValues(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SpecItem(
                        label = strings.metaEngine,
                        value = if (record.engine == CompressionEngine.SOFTWARE_FFMPEG) "HandBrake (SW)" else "MediaCodec (HW)",
                        modifier = Modifier.weight(1f)
                    )
                    SpecItem(
                        label = strings.metaCodec,
                        value = "${record.codec.label} · ${record.outputContainer.label}",
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = colors.border)
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SpecItem(
                        label = strings.metaResolution,
                        value = record.resolutionLabel,
                        modifier = Modifier.weight(1f)
                    )
                    SpecItem(
                        label = strings.metaTime,
                        value = formatEtaDuration((record.elapsedMs / 1000L).toInt().coerceAtLeast(1)),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Actions: Share / Compress Another / Quiet Delete Original
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                EditorialPrimaryButton(
                    text = strings.shareBtn,
                    icon = Icons.Rounded.Share,
                    onClick = onShare,
                    modifier = Modifier.fillMaxWidth()
                )

                EditorialSecondaryButton(
                    text = strings.doneBtn,
                    icon = Icons.Rounded.DoneAll,
                    onClick = onDone,
                    modifier = Modifier.fillMaxWidth()
                )

                if (record.originalDeleted) {
                    Text(
                        text = strings.origDeletedDone,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.success,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                    )
                } else {
                    EditorialSecondaryButton(
                        text = strings.deleteOrigBtn,
                        icon = Icons.Rounded.DeleteOutline,
                        textColor = colors.danger,
                        borderColor = colors.danger.copy(alpha = 0.35f),
                        containerColor = colors.danger.copy(alpha = 0.08f),
                        onClick = { showDeleteDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        height = 46.dp
                    )
                }
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = colors.surface,
            title = { Text(strings.deleteDialogTitle, color = colors.ink) },
            text = { Text(strings.deleteDialogBody, style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    onDeleteOriginal()
                }) {
                    Text(strings.deleteConfirm, color = colors.danger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(strings.deleteCancel, color = colors.ink)
                }
            }
        )
    }
}

@Composable
private fun SpecItem(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalMinabColors.current
    Column(modifier = modifier) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MinabMono.label,
            color = colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
