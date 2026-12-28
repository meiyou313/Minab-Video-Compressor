package com.pocketbrake.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.pocketbrake.app.engine.AudioStudioEngine
import com.pocketbrake.app.engine.ImageStudioEngine
import com.pocketbrake.app.engine.VideoProbeRepository
import com.pocketbrake.app.model.QualityCompareKind
import com.pocketbrake.app.ui.components.DeviceMusicLibraryDialog
import com.pocketbrake.app.ui.components.formatBytesReadable
import com.pocketbrake.app.ui.components.formatClockMs
import com.pocketbrake.app.ui.components.ltrIsolate
import com.pocketbrake.app.ui.i18n.LocalAppStrings
import com.pocketbrake.app.ui.theme.LocalMinabColors
import com.pocketbrake.app.ui.theme.MinabMono
import com.pocketbrake.app.ui.theme.MinabRadius
import com.pocketbrake.app.ui.theme.MinabSpace
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

data class CompareCompatibilityResult(
    val isCompatible: Boolean,
    val durationMismatch: Boolean = false,
    val aspectMismatch: Boolean = false
)

object QualityCompareHelper {
    fun evaluateVideoCompatibility(
        durMsA: Long,
        durMsB: Long,
        widthA: Int,
        heightA: Int,
        widthB: Int,
        heightB: Int
    ): CompareCompatibilityResult {
        val maxDur = max(durMsA, durMsB)
        val tolMs = max(1500L, (maxDur * 0.05).toLong())
        val durMismatch = durMsA > 0L && durMsB > 0L && abs(durMsA - durMsB) > tolMs

        val arA = if (heightA > 0) widthA.toFloat() / heightA else 0f
        val arB = if (heightB > 0) widthB.toFloat() / heightB else 0f
        val arMismatch = arA > 0f && arB > 0f && abs(arA - arB) > 0.15f

        return CompareCompatibilityResult(
            isCompatible = !durMismatch && !arMismatch,
            durationMismatch = durMismatch,
            aspectMismatch = arMismatch
        )
    }

    fun evaluateAudioCompatibility(durMsA: Long, durMsB: Long): CompareCompatibilityResult {
        val maxDur = max(durMsA, durMsB)
        val tolMs = max(1500L, (maxDur * 0.05).toLong())
        val durMismatch = durMsA > 0L && durMsB > 0L && abs(durMsA - durMsB) > tolMs
        return CompareCompatibilityResult(
            isCompatible = !durMismatch,
            durationMismatch = durMismatch,
            aspectMismatch = false
        )
    }

    fun evaluateImageCompatibility(
        widthA: Int,
        heightA: Int,
        widthB: Int,
        heightB: Int
    ): CompareCompatibilityResult {
        val arA = if (heightA > 0) widthA.toFloat() / heightA else 0f
        val arB = if (heightB > 0) widthB.toFloat() / heightB else 0f
        val arMismatch = arA > 0f && arB > 0f && abs(arA - arB) > 0.08f
        return CompareCompatibilityResult(
            isCompatible = !arMismatch,
            durationMismatch = false,
            aspectMismatch = arMismatch
        )
    }
}

private data class ComparedMediaItem(
    val uri: Uri,
    val displayName: String,
    val sizeBytes: Long,
    val durationMs: Long = 0L,
    val width: Int = 0,
    val height: Int = 0,
    val bitrateKbps: Int = 0,
    val codec: String = "",
    val extraRateLabel: String = "",
    val bitmap: Bitmap? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QualityCompareScreen(
    kind: QualityCompareKind,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalMinabColors.current
    val strings = LocalAppStrings.current
    val v38 = strings.v3.v38
    val scope = rememberCoroutineScope()

    val videoRepo = remember { VideoProbeRepository(context.applicationContext) }
    val audioEngine = remember { AudioStudioEngine(context.applicationContext) }
    val imageEngine = remember { ImageStudioEngine(context.applicationContext) }

    var itemA by remember { mutableStateOf<ComparedMediaItem?>(null) }
    var itemB by remember { mutableStateOf<ComparedMediaItem?>(null) }
    var pickingSlot by remember { mutableStateOf<Int?>(null) } // 0 = A, 1 = B
    var showMusicLibrarySlot by remember { mutableStateOf<Int?>(null) }

    val screenTitle = when (kind) {
        QualityCompareKind.VIDEO -> v38.toolVideoCompareTitle
        QualityCompareKind.IMAGE -> v38.toolImageCompareTitle
        QualityCompareKind.AUDIO -> v38.toolAudioCompareTitle
    }

    val audioPermName = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
    var pendingPermSlot by remember { mutableStateOf<Int?>(null) }
    val audioPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val slot = pendingPermSlot
        pendingPermSlot = null
        if (granted && slot != null) showMusicLibrarySlot = slot
        else Toast.makeText(context, strings.v3.permissionAudioNeeded, Toast.LENGTH_SHORT).show()
    }

    fun loadUriIntoSlot(slot: Int, uri: Uri) {
        scope.launch {
            val loaded: ComparedMediaItem? = runCatching {
                when (kind) {
                    QualityCompareKind.VIDEO -> {
                        val v = videoRepo.probe(uri)
                        ComparedMediaItem(
                            uri = uri,
                            displayName = v.displayName,
                            sizeBytes = v.sizeBytes,
                            durationMs = v.durationMs,
                            width = v.width,
                            height = v.height,
                            bitrateKbps = (v.bitrateBps / 1000L).toInt().coerceAtLeast(0),
                            codec = v.videoCodec.uppercase().ifBlank { "VIDEO" },
                            extraRateLabel = "${v.fps.roundToInt()} fps"
                        )
                    }
                    QualityCompareKind.IMAGE -> {
                        val info = imageEngine.inspectImage(uri)
                        val bmp = imageEngine.decodeOrientedBitmap(uri, 1280)
                        ComparedMediaItem(
                            uri = uri,
                            displayName = info.displayName,
                            sizeBytes = info.sizeBytes,
                            width = info.width,
                            height = info.height,
                            codec = info.displayName.substringAfterLast('.', "").uppercase().ifBlank { "IMG" },
                            bitmap = bmp
                        )
                    }
                    QualityCompareKind.AUDIO -> {
                        val a = audioEngine.probeAudio(uri)
                        ComparedMediaItem(
                            uri = uri,
                            displayName = a.displayName,
                            sizeBytes = a.sizeBytes,
                            durationMs = a.durationMs,
                            bitrateKbps = a.bitrateKbps,
                            codec = a.codec.uppercase().ifBlank { "AUDIO" },
                            extraRateLabel = if (a.sampleRateHz > 0) "${a.sampleRateHz / 1000.0} kHz" else ""
                        )
                    }
                }
            }.getOrNull()
            if (loaded != null) {
                if (slot == 0) {
                    itemA?.bitmap?.recycle()
                    itemA = loaded
                } else {
                    itemB?.bitmap?.recycle()
                    itemB = loaded
                }
            }
        }
    }

    var activePickerSlot by remember { mutableStateOf(0) }
    val galleryPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) loadUriIntoSlot(activePickerSlot, uri) }
    val filePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) loadUriIntoSlot(activePickerSlot, uri) }

    DisposableEffect(Unit) {
        onDispose {
            itemA?.bitmap?.recycle()
            itemB?.bitmap?.recycle()
        }
    }

    val compatibility = remember(itemA, itemB, kind) {
        val a = itemA
        val b = itemB
        if (a == null || b == null) null
        else when (kind) {
            QualityCompareKind.VIDEO -> QualityCompareHelper.evaluateVideoCompatibility(a.durationMs, b.durationMs, a.width, a.height, b.width, b.height)
            QualityCompareKind.AUDIO -> QualityCompareHelper.evaluateAudioCompatibility(a.durationMs, b.durationMs)
            QualityCompareKind.IMAGE -> QualityCompareHelper.evaluateImageCompatibility(a.width, a.height, b.width, b.height)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = colors.ink)
            }
            Text(
                text = screenTitle,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (itemA != null && itemB != null) {
                IconButton(onClick = {
                    val tmp = itemA
                    itemA = itemB
                    itemB = tmp
                }) {
                    Icon(Icons.Rounded.SwapHoriz, contentDescription = v38.compareSwapBtn, tint = colors.accent)
                }
            }
        }
        HorizontalDivider(color = colors.border)

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Dual File A / File B Picker Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MinabSpace.Lg)
                    .padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CompareSlotCard(
                    badge = "A",
                    title = itemA?.displayName ?: v38.comparePickFileA,
                    meta = itemA?.let {
                        buildString {
                            append(formatBytesReadable(it.sizeBytes))
                            if (it.width > 0 && it.height > 0) append(" · ${it.width}×${it.height}")
                            if (it.durationMs > 0L) append(" · ${formatClockMs(it.durationMs)}")
                        }
                    },
                    filled = itemA != null,
                    tint = colors.accent,
                    kind = kind,
                    onClick = { pickingSlot = 0 },
                    modifier = Modifier.weight(1f)
                )
                CompareSlotCard(
                    badge = "B",
                    title = itemB?.displayName ?: v38.comparePickFileB,
                    meta = itemB?.let {
                        buildString {
                            append(formatBytesReadable(it.sizeBytes))
                            if (it.width > 0 && it.height > 0) append(" · ${it.width}×${it.height}")
                            if (it.durationMs > 0L) append(" · ${formatClockMs(it.durationMs)}")
                        }
                    },
                    filled = itemB != null,
                    tint = colors.success,
                    kind = kind,
                    onClick = { pickingSlot = 1 },
                    modifier = Modifier.weight(1f)
                )
            }

            // Compatibility Validation Banner
            compatibility?.let { compat ->
                val bg = if (compat.isCompatible) colors.success else colors.warning
                val msg = when {
                    compat.isCompatible -> v38.compareMatchBadge
                    compat.durationMismatch -> v38.compareMismatchDurationWarn
                    else -> v38.compareMismatchAspectWarn
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = bg.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, bg.copy(alpha = 0.42f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = MinabSpace.Lg)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (compat.isCompatible) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = bg,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                            color = colors.ink,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Active Comparison Stage
            val a = itemA
            val b = itemB
            if (a != null && b != null) {
                when (kind) {
                    QualityCompareKind.VIDEO -> {
                        LiveVideoSplitCompareStage(
                            originalUriString = a.uri.toString(),
                            outputUriString = b.uri.toString(),
                            speedMultiplier = 1f,
                            hasDualCompare = true,
                            originalLabel = "A · ${formatBytesReadable(a.sizeBytes)}",
                            compressedLabel = "B · ${formatBytesReadable(b.sizeBytes)}",
                            pinchHint = strings.pinchZoomHint,
                            resetZoomLabel = strings.resetZoomLabel
                        )
                    }
                    QualityCompareKind.IMAGE -> {
                        if (a.bitmap != null && b.bitmap != null) {
                            Box(modifier = Modifier.padding(horizontal = MinabSpace.Lg)) {
                                ImageSplitCompareBox(
                                    beforeBmp = a.bitmap,
                                    afterBmp = b.bitmap,
                                    beforeBytes = a.sizeBytes,
                                    afterBytes = b.sizeBytes,
                                    height = 310.dp,
                                    beforeLabel = "A",
                                    afterLabel = "B"
                                )
                            }
                        }
                    }
                    QualityCompareKind.AUDIO -> {
                        GaplessAudioCompareStage(
                            itemA = a,
                            itemB = b,
                            modifier = Modifier.padding(horizontal = MinabSpace.Lg)
                        )
                    }
                }

                // Side-by-Side Spec Comparison Card
                Surface(
                    shape = RoundedCornerShape(MinabRadius.Card),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = MinabSpace.Lg)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text(v38.compareSpecsTitle, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = colors.ink)
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text("", modifier = Modifier.weight(0.9f))
                            Text("A", style = MinabMono.bodySmall.copy(fontWeight = FontWeight.Bold), color = colors.accent, modifier = Modifier.weight(1f))
                            Text("B", style = MinabMono.bodySmall.copy(fontWeight = FontWeight.Bold), color = colors.success, modifier = Modifier.weight(1f))
                        }
                        HorizontalDivider(color = colors.border)
                        SpecCompareRow(v38.detailSizeLabel, formatBytesReadable(a.sizeBytes), formatBytesReadable(b.sizeBytes))
                        if (a.width > 0 || b.width > 0) {
                            SpecCompareRow(v38.detailResLabel, "${a.width}×${a.height}", "${b.width}×${b.height}")
                        }
                        if (a.bitrateKbps > 0 || b.bitrateKbps > 0) {
                            SpecCompareRow(v38.detailBitrateLabel, "${a.bitrateKbps} kbps", "${b.bitrateKbps} kbps")
                        }
                        if (a.codec.isNotBlank() || b.codec.isNotBlank()) {
                            SpecCompareRow(v38.detailCodecLabel, a.codec.ifBlank { "—" }, b.codec.ifBlank { "—" })
                        }
                        if (a.extraRateLabel.isNotBlank() || b.extraRateLabel.isNotBlank()) {
                            SpecCompareRow(if (kind == QualityCompareKind.AUDIO) "Rate" else "FPS", a.extraRateLabel.ifBlank { "—" }, b.extraRateLabel.ifBlank { "—" })
                        }
                        if (a.durationMs > 0L || b.durationMs > 0L) {
                            SpecCompareRow(v38.detailDurationLabel, formatClockMs(a.durationMs), formatClockMs(b.durationMs))
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }

    val activeSlot = pickingSlot
    if (activeSlot != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val isAudio = kind == QualityCompareKind.AUDIO
        ModalBottomSheet(
            onDismissRequest = { pickingSlot = null },
            sheetState = sheetState,
            containerColor = colors.surface,
            scrimColor = Color.Black.copy(alpha = 0.42f),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MinabSpace.Lg)
                    .padding(bottom = 26.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (activeSlot == 0) v38.comparePickFileA else v38.comparePickFileB,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.ink
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.accentSoft,
                    border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            pickingSlot = null
                            activePickerSlot = activeSlot
                            if (isAudio) {
                                if (ContextCompat.checkSelfPermission(context, audioPermName) == PackageManager.PERMISSION_GRANTED) {
                                    showMusicLibrarySlot = activeSlot
                                } else {
                                    pendingPermSlot = activeSlot
                                    audioPermLauncher.launch(audioPermName)
                                }
                            } else {
                                val mediaType = if (kind == QualityCompareKind.VIDEO) {
                                    ActivityResultContracts.PickVisualMedia.VideoOnly
                                } else {
                                    ActivityResultContracts.PickVisualMedia.ImageOnly
                                }
                                galleryPicker.launch(PickVisualMediaRequest(mediaType))
                            }
                        }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(colors.accent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(if (isAudio) Icons.Rounded.LibraryMusic else Icons.Rounded.PhotoLibrary, null, tint = colors.accent, modifier = Modifier.size(19.dp))
                        }
                        Text(
                            text = if (isAudio) strings.v3.fromMusicLibraryBtn else strings.fromGalleryBtn,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.ink,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = colors.accent)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.canvas,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            pickingSlot = null
                            activePickerSlot = activeSlot
                            val mime = when (kind) {
                                QualityCompareKind.VIDEO -> "video/*"
                                QualityCompareKind.IMAGE -> "image/*"
                                QualityCompareKind.AUDIO -> "audio/*"
                            }
                            filePicker.launch(arrayOf(mime))
                        }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(colors.surfaceSubtle),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.FolderOpen, null, tint = colors.accent, modifier = Modifier.size(19.dp))
                        }
                        Text(
                            text = strings.fromFilesBtn,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.ink,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = colors.inkMuted)
                    }
                }
            }
        }
    }

    val musicSlot = showMusicLibrarySlot
    if (musicSlot != null) {
        DeviceMusicLibraryDialog(
            allowMultiple = false,
            onDismiss = { showMusicLibrarySlot = null },
            onSelected = { uris ->
                showMusicLibrarySlot = null
                uris.firstOrNull()?.let { loadUriIntoSlot(musicSlot, it) }
            }
        )
    }
}

@Composable
private fun CompareSlotCard(
    badge: String,
    title: String,
    meta: String?,
    filled: Boolean,
    tint: Color,
    kind: QualityCompareKind,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalMinabColors.current
    val kindIcon = when (kind) {
        QualityCompareKind.VIDEO -> Icons.Rounded.Movie
        QualityCompareKind.IMAGE -> Icons.Rounded.Image
        QualityCompareKind.AUDIO -> Icons.Rounded.AudioFile
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (filled) tint.copy(alpha = 0.08f) else colors.surface,
        border = BorderStroke(1.dp, if (filled) tint.copy(alpha = 0.50f) else colors.border),
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(shape = CircleShape, color = tint, modifier = Modifier.size(20.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(badge, style = MinabMono.bodySmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold), color = Color.White)
                    }
                }
                Icon(if (filled) kindIcon else Icons.Rounded.Add, null, tint = tint, modifier = Modifier.size(16.dp))
            }
            Text(
                text = ltrIsolate(title),
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold),
                color = colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!meta.isNullOrBlank()) {
                Text(
                    text = ltrIsolate(meta),
                    style = MinabMono.bodySmall.copy(fontSize = 9.5.sp),
                    color = colors.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun GaplessAudioCompareStage(
    itemA: ComparedMediaItem,
    itemB: ComparedMediaItem,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = LocalMinabColors.current
    val v38 = LocalAppStrings.current.v3.v38

    var listenB by remember(itemA.uri, itemB.uri) { mutableStateOf(false) }
    var isPlaying by remember(itemA.uri, itemB.uri) { mutableStateOf(false) }
    var positionMs by remember(itemA.uri, itemB.uri) { mutableLongStateOf(0L) }
    var durationMs by remember(itemA.uri, itemB.uri) { mutableLongStateOf(max(itemA.durationMs, itemB.durationMs).coerceAtLeast(1000L)) }
    var loopAnchorMs by remember(itemA.uri, itemB.uri) { mutableStateOf<Long?>(null) }

    val playerA = remember(itemA.uri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(itemA.uri))
            repeatMode = Player.REPEAT_MODE_ONE
            volume = 1f
            prepare()
        }
    }
    val playerB = remember(itemB.uri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(itemB.uri))
            repeatMode = Player.REPEAT_MODE_ONE
            volume = 0f
            prepare()
        }
    }

    DisposableEffect(playerA, playerB) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }
        }
        playerA.addListener(listener)
        onDispose {
            playerA.removeListener(listener)
            playerA.release()
            playerB.release()
        }
    }

    // Gapless instant volume flip — zero pause, zero seek stutter!
    LaunchedEffect(listenB, playerA, playerB) {
        playerA.volume = if (listenB) 0f else 1f
        playerB.volume = if (listenB) 1f else 0f
    }

    // Keep playerB tightly synced + support 5s passage looping
    LaunchedEffect(playerA, playerB, loopAnchorMs) {
        while (true) {
            val dur = playerA.duration.coerceAtLeast(durationMs)
            val pos = playerA.currentPosition.coerceAtLeast(0L)
            durationMs = dur
            positionMs = pos
            val anchor = loopAnchorMs
            if (anchor != null && playerA.isPlaying && pos >= anchor + 5000L) {
                playerA.seekTo(anchor)
                playerB.seekTo(anchor)
            } else if (playerA.isPlaying && abs(playerB.currentPosition - pos) > 120L) {
                playerB.seekTo(pos)
            }
            delay(80L)
        }
    }

    val activeTint = if (listenB) colors.success else colors.accent
    val pulseTransition = rememberInfiniteTransition(label = "wave_pulse")
    val wavePhase by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart),
        label = "wave_phase"
    )

    Surface(
        shape = RoundedCornerShape(MinabRadius.Card),
        color = colors.surface,
        border = BorderStroke(1.dp, activeTint.copy(alpha = 0.45f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Instant Track A / Track B Switcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(colors.surfaceSubtle)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(false to "${v38.compareTrackA} · ${formatBytesReadable(itemA.sizeBytes)}", true to "${v38.compareTrackB} · ${formatBytesReadable(itemB.sizeBytes)}").forEach { (isB, lbl) ->
                    val sel = listenB == isB
                    val btnTint = if (isB) colors.success else colors.accent
                    Surface(
                        shape = CircleShape,
                        color = if (sel) btnTint else Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .clip(CircleShape)
                            .clickable { listenB = isB }
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                            Text(
                                text = ltrIsolate(lbl),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontSize = 11.5.sp),
                                color = if (sel) Color.White else colors.inkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Animated Waveform Visualizer colored by active track
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(activeTint.copy(alpha = 0.08f))
            ) {
                val barCount = 34
                val gap = size.width / barCount
                val barW = (gap * 0.56f).coerceAtLeast(3f)
                for (i in 0 until barCount) {
                    val amp = if (isPlaying) {
                        0.28f + 0.62f * abs(sin(wavePhase + i * 0.42f))
                    } else {
                        0.18f + 0.20f * abs(sin(i * 0.55f))
                    }
                    val bh = size.height * amp
                    drawRoundRect(
                        color = activeTint.copy(alpha = if (isPlaying) 0.85f else 0.45f),
                        topLeft = Offset(i * gap + (gap - barW) / 2f, (size.height - bh) / 2f),
                        size = Size(barW, bh),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                    )
                }
            }

            Text(
                text = v38.compareAudioSwitchHint,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                color = colors.inkMuted
            )

            // Synced Seekbar & Clock
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = activeTint,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable {
                            val next = !playerA.playWhenReady
                            playerA.playWhenReady = next
                            playerB.playWhenReady = next
                            if (next) playerB.seekTo(playerA.currentPosition)
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Slider(
                    value = positionMs.toFloat().coerceIn(0f, durationMs.toFloat()),
                    valueRange = 0f..durationMs.toFloat(),
                    onValueChange = { target ->
                        val ms = target.toLong()
                        positionMs = ms
                        playerA.seekTo(ms)
                        playerB.seekTo(ms)
                    },
                    colors = SliderDefaults.colors(thumbColor = activeTint, activeTrackColor = activeTint),
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = ltrIsolate("${formatClockMs(positionMs)}/${formatClockMs(durationMs)}"),
                    style = MinabMono.bodySmall.copy(fontSize = 10.sp),
                    color = colors.inkSecondary
                )
            }

            // Quick Transport: -5s / Loop 5s / +5s
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = CircleShape,
                    color = colors.surfaceSubtle,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.weight(1f).height(32.dp).clip(CircleShape).clickable {
                        val ms = (positionMs - 5000L).coerceAtLeast(0L)
                        positionMs = ms; playerA.seekTo(ms); playerB.seekTo(ms)
                    }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(v38.compareJumpBack5s, style = MinabMono.bodySmall.copy(fontWeight = FontWeight.Bold), color = colors.ink)
                    }
                }
                val looping = loopAnchorMs != null
                Surface(
                    shape = CircleShape,
                    color = if (looping) activeTint.copy(alpha = 0.16f) else colors.surfaceSubtle,
                    border = BorderStroke(1.dp, if (looping) activeTint else colors.border),
                    modifier = Modifier.weight(1.3f).height(32.dp).clip(CircleShape).clickable {
                        loopAnchorMs = if (looping) null else positionMs
                    }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                        Icon(Icons.Rounded.Repeat, null, tint = if (looping) activeTint else colors.inkSecondary, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(v38.compareLoopSectionBtn, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = if (looping) activeTint else colors.ink)
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = colors.surfaceSubtle,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.weight(1f).height(32.dp).clip(CircleShape).clickable {
                        val ms = (positionMs + 5000L).coerceAtMost(durationMs)
                        positionMs = ms; playerA.seekTo(ms); playerB.seekTo(ms)
                    }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(v38.compareJumpFwd5s, style = MinabMono.bodySmall.copy(fontWeight = FontWeight.Bold), color = colors.ink)
                    }
                }
            }
        }
    }
}

@Composable
private fun SpecCompareRow(label: String, valueA: String, valueB: String) {
    val colors = LocalMinabColors.current
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp), color = colors.inkSecondary, modifier = Modifier.weight(0.9f))
        Text(ltrIsolate(valueA), style = MinabMono.bodySmall.copy(fontSize = 10.5.sp), color = colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Text(ltrIsolate(valueB), style = MinabMono.bodySmall.copy(fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold), color = colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
    }
}
