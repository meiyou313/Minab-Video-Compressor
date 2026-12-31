package com.pocketbrake.app.engine

import android.app.RecoverableSecurityException
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.pocketbrake.app.data.PreferencesAndHistoryRepository
import com.pocketbrake.app.model.OutputContainer
import com.pocketbrake.app.model.OutputMediaKind
import com.pocketbrake.app.model.OutputMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class MediaStoreOutputManager(private val context: Context) {

    enum class MediaTargetDir {
        MOVIES,
        MUSIC,
        PICTURES,
        DOWNLOADS
    }

    suspend fun saveToGallery(
        tempFile: File,
        originalDisplayName: String,
        container: OutputContainer = OutputContainer.MP4
    ): Uri = saveOutputFile(
        tempFile = tempFile,
        originalDisplayName = originalDisplayName,
        ext = container.ext,
        mimeType = container.mimeType,
        outputMode = OutputMode.COMPRESS_VIDEO
    )

    suspend fun saveOutputFile(
        tempFile: File,
        originalDisplayName: String,
        ext: String,
        mimeType: String,
        outputMode: OutputMode,
        customFileName: String? = null
    ): Uri {
        val targetDir = when (outputMode) {
            OutputMode.EXTRACT_AUDIO_MP3, OutputMode.EXTRACT_AUDIO_M4A -> MediaTargetDir.MUSIC
            OutputMode.EXPORT_GIF, OutputMode.EXPORT_WEBP -> MediaTargetDir.PICTURES
            OutputMode.EXTRACT_SUBTITLES -> MediaTargetDir.DOWNLOADS
            else -> MediaTargetDir.MOVIES
        }
        return saveCustomFile(
            tempFile = tempFile,
            displayNameBase = originalDisplayName,
            ext = ext,
            mimeType = mimeType,
            targetDir = targetDir,
            customFileName = customFileName,
            operationTag = operationTagFor(outputMode)
        )
    }

    suspend fun saveCustomFile(
        tempFile: File,
        displayNameBase: String,
        ext: String,
        mimeType: String,
        targetDir: MediaTargetDir,
        suffix: String = "",
        customFileName: String? = null,
        operationTag: String = "compress"
    ): Uri = withContext(Dispatchers.IO) {
        val outName = if (!customFileName.isNullOrBlank()) {
            val clean = sanitizeOutputBaseName(customFileName, ext)
            "$clean.$ext"
        } else {
            val seq = PreferencesAndHistoryRepository(context).consumeNextOpSeq(operationTag)
            val seqBase = formatSequentialName(displayNameBase, seq, operationTag)
            val finalBase = if (suffix.isNotBlank()) "${seqBase}_$suffix" else seqBase
            "$finalBase.$ext"
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val baseDir = when (targetDir) {
                MediaTargetDir.MUSIC -> Environment.DIRECTORY_MUSIC
                MediaTargetDir.PICTURES -> Environment.DIRECTORY_PICTURES
                MediaTargetDir.DOWNLOADS -> Environment.DIRECTORY_DOWNLOADS
                MediaTargetDir.MOVIES -> Environment.DIRECTORY_MOVIES
            }
            val collection = when (targetDir) {
                MediaTargetDir.MUSIC -> MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
                MediaTargetDir.PICTURES -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                MediaTargetDir.DOWNLOADS -> MediaStore.Downloads.EXTERNAL_CONTENT_URI
                MediaTargetDir.MOVIES -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            }
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, outName)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                put(MediaStore.MediaColumns.RELATIVE_PATH, "$baseDir/MinabVideoCompressor")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(collection, values)
                ?: error("Failed to create MediaStore output entry")

            try {
                resolver.openOutputStream(uri)?.use { out ->
                    tempFile.inputStream().use { inp -> inp.copyTo(out) }
                } ?: error("Failed to open output stream")

                val doneValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.IS_PENDING, 0)
                }
                resolver.update(uri, doneValues, null, null)
                uri
            } catch (t: Throwable) {
                runCatching { resolver.delete(uri, null, null) }
                throw t
            }
        } else {
            val baseDir = when (targetDir) {
                MediaTargetDir.MUSIC -> Environment.DIRECTORY_MUSIC
                MediaTargetDir.PICTURES -> Environment.DIRECTORY_PICTURES
                MediaTargetDir.DOWNLOADS -> Environment.DIRECTORY_DOWNLOADS
                MediaTargetDir.MOVIES -> Environment.DIRECTORY_MOVIES
            }
            val destFile = runCatching {
                @Suppress("DEPRECATION")
                val destFolder = File(
                    Environment.getExternalStoragePublicDirectory(baseDir),
                    "MinabVideoCompressor"
                )
                if (!destFolder.exists() && !destFolder.mkdirs()) {
                    error("Cannot create public folder")
                }
                val f = File(destFolder, outName)
                tempFile.copyTo(f, overwrite = true)
                MediaScannerConnection.scanFile(
                    context,
                    arrayOf(f.absolutePath),
                    arrayOf(mimeType),
                    null
                )
                f
            }.getOrElse {
                val appFolder = File(
                    context.getExternalFilesDir(baseDir) ?: context.filesDir,
                    "MinabVideoCompressor"
                )
                if (!appFolder.exists()) appFolder.mkdirs()
                val fallbackFile = File(appFolder, outName)
                tempFile.copyTo(fallbackFile, overwrite = true)
                fallbackFile
            }
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                destFile
            )
        }
    }

    fun createShareIntent(uri: Uri, mimeType: String = "video/*"): Intent {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(sendIntent, null).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun createShareMultipleIntent(uris: List<Uri>, mimeType: String = "*/*"): Intent {
        if (uris.size <= 1) {
            return createShareIntent(uris.first(), mimeType)
        }
        val sendIntent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = mimeType
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(sendIntent, null).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    sealed class DeleteResult {
        data object Deleted : DeleteResult()
        data class NeedsConsent(val intentSender: IntentSender) : DeleteResult()
        data object Failed : DeleteResult()
    }

    fun deleteOriginalVideo(sourceUri: Uri): DeleteResult {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val pending = MediaStore.createTrashRequest(
                    context.contentResolver,
                    listOf(sourceUri),
                    true
                )
                DeleteResult.NeedsConsent(pending.intentSender)
            } else {
                val rows = context.contentResolver.delete(sourceUri, null, null)
                if (rows > 0) DeleteResult.Deleted else DeleteResult.Failed
            }
        } catch (e: Exception) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val consent = extractRecoverableConsent(e)
                if (consent != null) return DeleteResult.NeedsConsent(consent)
            }
            try {
                val id = ContentUris.parseId(sourceUri)
                val mediaUri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    val pending = MediaStore.createTrashRequest(
                        context.contentResolver,
                        listOf(mediaUri),
                        true
                    )
                    DeleteResult.NeedsConsent(pending.intentSender)
                } else {
                    val rows = context.contentResolver.delete(mediaUri, null, null)
                    if (rows > 0) DeleteResult.Deleted else DeleteResult.Failed
                }
            } catch (_: Exception) {
                DeleteResult.Failed
            }
        }
    }

    @androidx.annotation.RequiresApi(Build.VERSION_CODES.Q)
    private fun extractRecoverableConsent(e: Exception): IntentSender? {
        return (e as? RecoverableSecurityException)?.userAction?.actionIntent?.intentSender
    }

    fun deleteOutputFile(outputUri: Uri): DeleteResult {
        if (outputUri.scheme == "file") {
            val f = outputUri.path?.let(::File) ?: return DeleteResult.Failed
            return if (!f.exists() || f.delete()) DeleteResult.Deleted else DeleteResult.Failed
        }
        return try {
            val rows = context.contentResolver.delete(outputUri, null, null)
            if (rows > 0) DeleteResult.Deleted else DeleteResult.Failed
        } catch (e: Exception) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val consent = extractRecoverableConsent(e)
                if (consent != null) return DeleteResult.NeedsConsent(consent)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                runCatching {
                    val pending = MediaStore.createTrashRequest(
                        context.contentResolver,
                        listOf(outputUri),
                        true
                    )
                    DeleteResult.NeedsConsent(pending.intentSender)
                }.getOrDefault(DeleteResult.Failed)
            } else {
                DeleteResult.Failed
            }
        }
    }

    companion object {
        private val TRAILING_MINAB_SEQ = Regex("""(?:\s*-\s*)?minab(?:\s+[a-z0-9]+)?\s+\d+$""", RegexOption.IGNORE_CASE)
        private val PURE_NUMERIC_NAME = Regex("""^\d+(\.[a-zA-Z0-9]+)?$""")

        fun operationTagFor(outputMode: OutputMode): String = when (outputMode) {
            OutputMode.COMPRESS_VIDEO -> "compress"
            OutputMode.LOSSLESS_TRIM -> "trim"
            OutputMode.FREEFORM_CROP -> "crop"
            OutputMode.MERGE_VIDEOS -> "merge"
            OutputMode.LOSSLESS_REMUX -> "convert"
            OutputMode.EXTRACT_AUDIO_MP3, OutputMode.EXTRACT_AUDIO_M4A -> "audio"
            OutputMode.EXPORT_GIF -> "gif"
            OutputMode.EXPORT_WEBP -> "webp"
            OutputMode.EXTRACT_SUBTITLES -> "sub"
            OutputMode.AUDIO_TRACK_EDIT -> "dub"
        }

        fun mediaKindFor(outputMode: OutputMode): OutputMediaKind = when (outputMode) {
            OutputMode.EXTRACT_AUDIO_MP3, OutputMode.EXTRACT_AUDIO_M4A -> OutputMediaKind.AUDIO
            OutputMode.EXPORT_GIF, OutputMode.EXPORT_WEBP -> OutputMediaKind.IMAGE
            else -> OutputMediaKind.VIDEO
        }

        fun mediaKindFor(targetDir: MediaTargetDir): OutputMediaKind = when (targetDir) {
            MediaTargetDir.MUSIC -> OutputMediaKind.AUDIO
            MediaTargetDir.PICTURES -> OutputMediaKind.IMAGE
            MediaTargetDir.MOVIES, MediaTargetDir.DOWNLOADS -> OutputMediaKind.VIDEO
        }

        /**
         * Resolves the real user-visible filename (e.g. `20261231_103047.mp4`) even when Android 13+
         * Photo Picker returns a numeric document ID (e.g. `100012582.mp4`).
         */
        fun resolveRealDisplayName(context: Context, uri: Uri, fallbackName: String): String {
            var queriedName: String? = null
            runCatching {
                context.contentResolver.query(
                    uri,
                    arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
                    null,
                    null,
                    null
                )?.use { c ->
                    if (c.moveToFirst()) {
                        queriedName = c.getString(0)?.takeIf { it.isNotBlank() }
                    }
                }
            }
            val candidate = queriedName ?: fallbackName
            if (!PURE_NUMERIC_NAME.matches(candidate.trim())) {
                return candidate
            }
            val numericId = uri.lastPathSegment?.substringAfterLast(':')?.takeIf { it.all(Char::isDigit) }
                ?: candidate.substringBeforeLast('.').takeIf { it.all(Char::isDigit) }
            if (!numericId.isNullOrBlank()) {
                val collections = listOf(
                    MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
                )
                for (col in collections) {
                    val found = runCatching {
                        context.contentResolver.query(
                            col,
                            arrayOf(MediaStore.MediaColumns.DISPLAY_NAME),
                            "${MediaStore.MediaColumns._ID} = ?",
                            arrayOf(numericId),
                            null
                        )?.use { c ->
                            if (c.moveToFirst()) c.getString(0)?.takeIf { it.isNotBlank() } else null
                        }
                    }.getOrNull()
                    if (!found.isNullOrBlank() && !PURE_NUMERIC_NAME.matches(found.trim())) {
                        return found
                    }
                }
            }
            return candidate
        }

        fun formatSequentialName(
            sourceDisplayName: String,
            seq: Int,
            operationTag: String = "compress"
        ): String {
            val safeSeq = seq.coerceAtLeast(1)
            val cleanOp = operationTag.lowercase(java.util.Locale.US)
                .replace(Regex("""[^a-z0-9]"""), "")
                .ifBlank { "compress" }
            val cleanedBase = sourceDisplayName
                .substringBeforeLast(".")
                .replace(Regex("""[/\\:*?"<>|\r\n]"""), "_")
                .replace(TRAILING_MINAB_SEQ, "")
                .trim(' ', '.', '-')
                .take(54)
                .ifBlank { "media" }
            return String.format(java.util.Locale.US, "%s - minab %s %02d", cleanedBase, cleanOp, safeSeq)
        }

        fun sanitizeOutputBaseName(raw: String, ext: String): String {
            var clean = raw.trim()
                .replace(Regex("""[/\\:*?"<>|\r\n]"""), "_")
                .trim(' ', '.')
            val suffix = ".$ext"
            if (ext.isNotBlank() && clean.endsWith(suffix, ignoreCase = true)) {
                clean = clean.dropLast(suffix.length).trim(' ', '.')
            }
            return clean.take(76).ifBlank { "minab_output" }
        }
    }
}
