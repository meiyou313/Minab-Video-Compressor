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
import com.pocketbrake.app.model.OutputContainer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class MediaStoreOutputManager(private val context: Context) {

    suspend fun saveToGallery(
        tempFile: File,
        originalDisplayName: String,
        container: OutputContainer = OutputContainer.MP4
    ): Uri = withContext(Dispatchers.IO) {
        val baseName = originalDisplayName.substringBeforeLast(".")
            .replace(Regex("""[^\w\u0600-\u06FF\- ]"""), "_")
            .take(48)
            .ifBlank { "video" }
        val outName = "${baseName}_Minab_${System.currentTimeMillis() % 100000}.${container.ext}"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, outName)
                put(MediaStore.Video.Media.MIME_TYPE, container.mimeType)
                put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/MinabVideoCompressor")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("Failed to create MediaStore output entry")

            try {
                resolver.openOutputStream(uri)?.use { out ->
                    tempFile.inputStream().use { inp -> inp.copyTo(out) }
                } ?: error("Failed to open output stream")

                val doneValues = ContentValues().apply {
                    put(MediaStore.Video.Media.IS_PENDING, 0)
                }
                resolver.update(uri, doneValues, null, null)
                uri
            } catch (t: Throwable) {
                runCatching { resolver.delete(uri, null, null) }
                throw t
            }
        } else {
            @Suppress("DEPRECATION")
            val moviesDir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES),
                "MinabVideoCompressor"
            )
            if (!moviesDir.exists()) moviesDir.mkdirs()
            val destFile = File(moviesDir, outName)
            tempFile.copyTo(destFile, overwrite = true)

            MediaScannerConnection.scanFile(
                context,
                arrayOf(destFile.absolutePath),
                arrayOf(container.mimeType),
                null
            )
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
        } catch (rse: RecoverableSecurityException) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                DeleteResult.NeedsConsent(rse.userAction.actionIntent.intentSender)
            } else {
                DeleteResult.Failed
            }
        } catch (_: Exception) {
            // Try fallback lookup if picker returned a MediaStore document URI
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
}
