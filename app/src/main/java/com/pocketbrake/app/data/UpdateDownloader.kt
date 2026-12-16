package com.pocketbrake.app.data

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

sealed interface UpdateDownloadState {
    data object Idle : UpdateDownloadState

    data class Downloading(
        val version: String,
        val downloadedBytes: Long,
        val totalBytes: Long,
        val bytesPerSec: Long
    ) : UpdateDownloadState {
        val progressFraction: Float
            get() = if (totalBytes > 0L) (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else -1f
    }

    data class ReadyToInstall(
        val version: String,
        val apkFile: File
    ) : UpdateDownloadState

    data class Error(
        val version: String,
        val message: String
    ) : UpdateDownloadState
}

object UpdateDownloader {

    private const val UPDATES_DIR = "updates"
    private const val MAX_REDIRECTS = 6

    suspend fun downloadApk(
        context: Context,
        version: String,
        downloadUrl: String,
        onProgress: (UpdateDownloadState.Downloading) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val updatesDir = File(context.cacheDir, UPDATES_DIR)
        if (!updatesDir.exists()) updatesDir.mkdirs()
        // Clean older cached update files to keep storage lean
        updatesDir.listFiles()?.forEach { f ->
            if (f.isFile) runCatching { f.delete() }
        }

        val safeVersion = version.replace(Regex("""[^0-9A-Za-z._-]"""), "").ifBlank { "latest" }
        val finalFile = File(updatesDir, "MinabVideoCompressor-v$safeVersion.apk")
        val partFile = File(updatesDir, "MinabVideoCompressor-v$safeVersion.apk.part")

        var conn: HttpURLConnection? = null
        try {
            var currentUrl = downloadUrl
            var redirects = 0
            while (true) {
                currentCoroutineContext().ensureActive()
                conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    instanceFollowRedirects = false
                    connectTimeout = 15_000
                    readTimeout = 25_000
                    setRequestProperty("User-Agent", "Minab-Video-Compressor/$safeVersion")
                    setRequestProperty("Accept", "application/octet-stream, application/vnd.android.package-archive, */*")
                }
                val code = conn.responseCode
                if (code in setOf(301, 302, 303, 307, 308)) {
                    val loc = conn.getHeaderField("Location")
                    conn.disconnect()
                    conn = null
                    if (loc.isNullOrBlank() || redirects >= MAX_REDIRECTS) {
                        error("Invalid redirect (HTTP $code)")
                    }
                    currentUrl = URL(URL(currentUrl), loc).toString()
                    redirects++
                    continue
                }
                if (code !in 200..299) {
                    error("HTTP $code")
                }
                break
            }

            val totalBytes = conn!!.contentLengthLong.takeIf { it > 0L } ?: -1L
            val startMs = System.currentTimeMillis()
            var lastEmitMs = 0L
            var downloaded = 0L

            onProgress(
                UpdateDownloadState.Downloading(
                    version = version,
                    downloadedBytes = 0L,
                    totalBytes = totalBytes,
                    bytesPerSec = 0L
                )
            )

            conn.inputStream.use { input ->
                partFile.outputStream().use { output ->
                    val buffer = ByteArray(32 * 1024)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = input.read(buffer)
                        if (read < 0) break
                        if (read > 0) {
                            output.write(buffer, 0, read)
                            downloaded += read
                            val now = System.currentTimeMillis()
                            if (now - lastEmitMs >= 150L) {
                                lastEmitMs = now
                                val elapsedSec = ((now - startMs) / 1000.0).coerceAtLeast(0.15)
                                val bps = (downloaded / elapsedSec).toLong()
                                onProgress(
                                    UpdateDownloadState.Downloading(
                                        version = version,
                                        downloadedBytes = downloaded,
                                        totalBytes = totalBytes,
                                        bytesPerSec = bps
                                    )
                                )
                            }
                        }
                    }
                    output.flush()
                }
            }

            if (!partFile.exists() || partFile.length() < 100_000L) {
                error("Downloaded APK is incomplete")
            }
            if (finalFile.exists()) finalFile.delete()
            if (!partFile.renameTo(finalFile)) {
                partFile.copyTo(finalFile, overwrite = true)
                partFile.delete()
            }

            val elapsedSec = ((System.currentTimeMillis() - startMs) / 1000.0).coerceAtLeast(0.1)
            onProgress(
                UpdateDownloadState.Downloading(
                    version = version,
                    downloadedBytes = finalFile.length(),
                    totalBytes = finalFile.length(),
                    bytesPerSec = (finalFile.length() / elapsedSec).toLong()
                )
            )
            finalFile
        } catch (ce: CancellationException) {
            runCatching { partFile.delete() }
            throw ce
        } catch (t: Throwable) {
            runCatching { partFile.delete() }
            throw t
        } finally {
            conn?.disconnect()
        }
    }

    fun createInstallIntent(context: Context, apkFile: File): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}
