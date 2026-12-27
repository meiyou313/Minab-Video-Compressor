package com.pocketbrake.app.ui.components

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.pocketbrake.app.ui.i18n.LocalAppStrings
import com.pocketbrake.app.ui.theme.LocalMinabColors
import com.pocketbrake.app.ui.theme.MinabMono
import com.pocketbrake.app.ui.theme.MinabSpace
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

data class DeviceAudioTrack(
    val uri: Uri,
    val title: String,
    val artist: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val albumId: Long,
    val displayName: String = "",
    val folderName: String = "",
    val dateAddedSec: Long = 0L,
    val ext: String = "",
    val isMinabOutput: Boolean = false
)

enum class AudioLibrarySort {
    NEWEST,
    NAME,
    SIZE,
    DURATION
}

suspend fun queryDeviceAudioTracks(context: Context): List<DeviceAudioTrack> = withContext(Dispatchers.IO) {
    val result = mutableListOf<DeviceAudioTrack>()
    val projection = buildList {
        add(MediaStore.Audio.Media._ID)
        add(MediaStore.Audio.Media.TITLE)
        add(MediaStore.Audio.Media.ARTIST)
        add(MediaStore.Audio.Media.DURATION)
        add(MediaStore.Audio.Media.SIZE)
        add(MediaStore.Audio.Media.ALBUM_ID)
        add(MediaStore.Audio.Media.DISPLAY_NAME)
        add(MediaStore.Audio.Media.DATE_ADDED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            add(MediaStore.Audio.Media.RELATIVE_PATH)
        } else {
            @Suppress("DEPRECATION")
            add(MediaStore.Audio.Media.DATA)
        }
    }.toTypedArray()

    val selection = "${MediaStore.Audio.Media.DURATION} >= 1000"
    val sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC"
    runCatching {
        context.contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            projection,
            selection,
            null,
            sortOrder
        )?.use { cursor ->
            val idCol = cursor.getColumnIndex(MediaStore.Audio.Media._ID)
            if (idCol < 0) return@use
            val titleCol = cursor.getColumnIndex(MediaStore.Audio.Media.TITLE)
            val artistCol = cursor.getColumnIndex(MediaStore.Audio.Media.ARTIST)
            val durCol = cursor.getColumnIndex(MediaStore.Audio.Media.DURATION)
            val sizeCol = cursor.getColumnIndex(MediaStore.Audio.Media.SIZE)
            val albumCol = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM_ID)
            val dispCol = cursor.getColumnIndex(MediaStore.Audio.Media.DISPLAY_NAME)
            val dateCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATE_ADDED)
            val pathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
            } else {
                @Suppress("DEPRECATION")
                cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
            }

            while (cursor.moveToNext() && result.size < 400) {
                val id = cursor.getLong(idCol)
                val uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                val title = if (titleCol >= 0) cursor.getString(titleCol).orEmpty().ifBlank { "Audio #$id" } else "Audio #$id"
                val artist = if (artistCol >= 0) cursor.getString(artistCol).orEmpty().let { if (it == "<unknown>") "" else it } else ""
                val dur = if (durCol >= 0) cursor.getLong(durCol).coerceAtLeast(0L) else 0L
                val sz = if (sizeCol >= 0) cursor.getLong(sizeCol).coerceAtLeast(0L) else 0L
                val alb = if (albumCol >= 0) cursor.getLong(albumCol) else 0L
                val disp = if (dispCol >= 0) cursor.getString(dispCol).orEmpty() else ""
                val dateAdded = if (dateCol >= 0) cursor.getLong(dateCol).coerceAtLeast(0L) else 0L
                val rawPath = if (pathCol >= 0) cursor.getString(pathCol).orEmpty() else ""
                val folder = extractAudioFolderName(rawPath)
                val ext = disp.substringAfterLast('.', "").uppercase(Locale.US).take(5)
                val isMinabOut = folder.equals("MinabVideoCompressor", ignoreCase = true) ||
                    rawPath.contains("MinabVideoCompressor", ignoreCase = true) ||
                    disp.contains(" minab ", ignoreCase = true)
                result.add(
                    DeviceAudioTrack(
                        uri = uri,
                        title = title,
                        artist = artist,
                        durationMs = dur,
                        sizeBytes = sz,
                        albumId = alb,
                        displayName = disp,
                        folderName = folder,
                        dateAddedSec = dateAdded,
                        ext = ext,
                        isMinabOutput = isMinabOut
                    )
                )
            }
        }
    }
    result
}

private fun extractAudioFolderName(rawPath: String): String {
    if (rawPath.isBlank()) return ""
    val normalized = rawPath.replace('\\', '/').trimEnd('/')
    if (normalized.contains(".")) {
        val parent = File(normalized).parentFile?.name.orEmpty()
        return parent
    }
    return normalized.substringAfterLast('/').trim()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioSourceChoiceSheet(
    allowMultiple: Boolean,
    onDismiss: () -> Unit,
    onPickFromLibrary: () -> Unit,
    onPickFromFiles: () -> Unit
) {
    val colors = LocalMinabColors.current
    val strings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
                text = strings.pickSourceTitle,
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
                        onDismiss()
                        onPickFromLibrary()
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.LibraryMusic, contentDescription = null, tint = colors.accent, modifier = Modifier.size(19.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.v3.fromMusicLibraryBtn,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.ink
                        )
                        Text(
                            text = strings.v3.musicLibrarySub,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkSecondary
                        )
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.accent)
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
                        onDismiss()
                        onPickFromFiles()
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.surfaceSubtle),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = colors.accent, modifier = Modifier.size(19.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.fromFilesBtn,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.ink
                        )
                        Text(
                            text = strings.singleFileBoxSub,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkSecondary
                        )
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.inkMuted)
                }
            }
        }
    }
}

@Composable
fun DeviceMusicLibraryDialog(
    allowMultiple: Boolean,
    onDismiss: () -> Unit,
    onSelected: (List<Uri>) -> Unit
) {
    val context = LocalContext.current
    val colors = LocalMinabColors.current
    val strings = LocalAppStrings.current

    var tracks by remember { mutableStateOf<List<DeviceAudioTrack>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var query by remember { mutableStateOf("") }
    var sortMode by remember { mutableStateOf(AudioLibrarySort.NEWEST) }
    var hideOutputs by remember { mutableStateOf(false) }
    val selectedUris = remember { mutableStateListOf<Uri>() }

    LaunchedEffect(Unit) {
        tracks = queryDeviceAudioTracks(context)
        loading = false
    }

    val filtered = remember(tracks, query, sortMode, hideOutputs) {
        val q = query.trim().lowercase()
        val base = tracks.filter { track ->
            (!hideOutputs || !track.isMinabOutput) && (
                q.isEmpty() ||
                    track.title.lowercase().contains(q) ||
                    track.artist.lowercase().contains(q) ||
                    track.displayName.lowercase().contains(q) ||
                    track.folderName.lowercase().contains(q)
                )
        }
        when (sortMode) {
            AudioLibrarySort.NEWEST -> base.sortedByDescending { it.dateAddedSec }
            AudioLibrarySort.NAME -> base.sortedBy { it.title.lowercase() }
            AudioLibrarySort.SIZE -> base.sortedByDescending { it.sizeBytes }
            AudioLibrarySort.DURATION -> base.sortedByDescending { it.durationMs }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.border),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 600.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = strings.v3.musicLibraryTitle,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.ink,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.close, tint = colors.inkSecondary, modifier = Modifier.size(18.dp))
                    }
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(strings.v3.searchMusicHint, style = MaterialTheme.typography.bodySmall) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    trailingIcon = if (query.isNotEmpty()) {
                        {
                            IconButton(onClick = { query = "" }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                    } else null,
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 2.dp)
                )

                // Sort chips & Hide Minab Outputs toggle (B10 + video request)
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 6.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    val sortChips = listOf(
                        AudioLibrarySort.NEWEST to strings.v3.sortNewest,
                        AudioLibrarySort.NAME to strings.v3.sortName,
                        AudioLibrarySort.SIZE to strings.v3.sortSize,
                        AudioLibrarySort.DURATION to strings.v3.sortDuration
                    )
                    items(sortChips) { (mode, lbl) ->
                        val active = sortMode == mode
                        Surface(
                            shape = CircleShape,
                            color = if (active) colors.accent else colors.surfaceSubtle,
                            border = BorderStroke(1.dp, if (active) colors.accent else colors.border),
                            modifier = Modifier
                                .height(26.dp)
                                .clip(CircleShape)
                                .clickable { sortMode = mode }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                Text(
                                    text = lbl,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (active) Color.White else colors.inkSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    item {
                        Surface(
                            shape = CircleShape,
                            color = if (hideOutputs) colors.accentSoft else colors.surfaceSubtle,
                            border = BorderStroke(1.dp, if (hideOutputs) colors.accent else colors.border),
                            modifier = Modifier
                                .height(26.dp)
                                .clip(CircleShape)
                                .clickable { hideOutputs = !hideOutputs }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                Text(
                                    text = strings.v3.hideOutputsChip,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = if (hideOutputs) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (hideOutputs) colors.accent else colors.inkSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = colors.border)

                when {
                    loading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(36.dp),
                            contentAlignment = Alignment.Center
                        ) { CircularProgressIndicator(color = colors.accent, modifier = Modifier.size(28.dp)) }
                    }
                    filtered.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(strings.v3.noMusicFoundMsg, style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
                        }
                    }
                    else -> {
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .fillMaxWidth()
                        ) {
                            items(filtered, key = { it.uri.toString() }) { track ->
                                val isChecked = track.uri in selectedUris
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            if (allowMultiple) {
                                                if (isChecked) selectedUris.remove(track.uri) else selectedUris.add(track.uri)
                                            } else {
                                                onSelected(listOf(track.uri))
                                                onDismiss()
                                            }
                                        }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(if (isChecked) colors.accent else colors.accentSoft),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (isChecked) Icons.Rounded.Check else Icons.Rounded.MusicNote,
                                            contentDescription = null,
                                            tint = if (isChecked) Color.White else colors.accent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Text(
                                                text = track.title,
                                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold),
                                                color = colors.ink,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (track.isMinabOutput) {
                                                Surface(
                                                    shape = RoundedCornerShape(4.dp),
                                                    color = colors.accentSoft,
                                                    border = BorderStroke(0.5.dp, colors.accent.copy(alpha = 0.45f))
                                                ) {
                                                    Text(
                                                        text = strings.v3.minabOutputBadge,
                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                                                        color = colors.accent,
                                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                        }
                                        val metaPrimary = buildList {
                                            add(formatClockMs(track.durationMs))
                                            if (track.sizeBytes > 0L) add(formatBytesReadable(track.sizeBytes))
                                            if (track.ext.isNotBlank()) add(track.ext)
                                            if (track.folderName.isNotBlank()) add(track.folderName)
                                        }.joinToString(" · ")
                                        Text(
                                            text = ltrIsolate(metaPrimary),
                                            style = MinabMono.bodySmall.copy(fontSize = 9.5.sp),
                                            color = colors.inkSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (track.artist.isNotBlank()) {
                                            Text(
                                                text = track.artist,
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                                color = colors.inkMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    if (allowMultiple) {
                                        Checkbox(
                                            checked = isChecked,
                                            onCheckedChange = {
                                                if (isChecked) selectedUris.remove(track.uri) else selectedUris.add(track.uri)
                                            }
                                        )
                                    }
                                }
                                HorizontalDivider(color = colors.border.copy(alpha = 0.6f), modifier = Modifier.padding(start = 56.dp))
                            }
                        }
                    }
                }

                if (allowMultiple) {
                    HorizontalDivider(color = colors.border)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onDismiss) { Text(strings.close, color = colors.inkSecondary) }
                        TextButton(
                            enabled = selectedUris.isNotEmpty(),
                            onClick = {
                                onSelected(selectedUris.toList())
                                onDismiss()
                            }
                        ) {
                            Text(
                                text = "${strings.applyChangesBtn} (${selectedUris.size})",
                                color = if (selectedUris.isNotEmpty()) colors.accent else colors.inkMuted,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
