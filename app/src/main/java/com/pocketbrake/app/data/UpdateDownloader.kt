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

    private fun safeVersionTag(version: String): String =
        version.replace(Regex("""[^0-9A-Za-z._-]"""), "").ifBlank { "latest" }

    fun partialDownloadBytes(context: Context, version: String): Long {
        val safeVersion = safeVersionTag(version)
        val partFile = File(File(context.cacheDir, UPDATES_DIR), "MinabVideoCompressor-v$safeVersion.apk.part")
        return if (partFile.exists() && partFile.isFile) partFile.length() else 0L
    }

    suspend fun downloadApk(
        context: Context,
        version: String,
        downloadUrl: String,
        onProgress: (UpdateDownloadState.Downloading) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val updatesDir = File(context.cacheDir, UPDATES_DIR)
        if (!updatesDir.exists()) updatesDir.mkdirs()

        val safeVersion = safeVersionTag(version)
        val finalFile = File(updatesDir, "MinabVideoCompressor-v$safeVersion.apk")
        val partFile = File(updatesDir, "MinabVideoCompressor-v$safeVersion.apk.part")

        // Keep matching partial file for HTTP Range resume; clean older versions only.
        updatesDir.listFiles()?.forEach { f ->
            if (f.isFile && f.name != partFile.name && f.name != finalFile.name) {
                runCatching { f.delete() }
            }
        }

        var retriedWithoutRange = false
        var lastError: Throwable? = null
        val maxAttempts = 4

        for (attempt in 1..maxAttempts) {
            var conn: HttpURLConnection? = null
            try {
                var existingBytes = if (partFile.exists() && partFile.length() > 0L) partFile.length() else 0L
                var appendMode = false
                var totalBytes = -1L

                while (true) {
                    var currentUrl = downloadUrl
                    var redirects = 0
                    var needRestartNoRange = false
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                            requestMethod = "GET"
                            instanceFollowRedirects = false
                            connectTimeout = 15_000
                            readTimeout = 25_000
                            setRequestProperty("User-Agent", "Minab-Video-Compressor/$safeVersion")
                            setRequestProperty("Accept", "application/octet-stream, application/vnd.android.package-archive, */*")
                            if (existingBytes > 0L) {
                                setRequestProperty("Range", "bytes=$existingBytes-")
                            }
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
                        if (code == 416 && existingBytes > 0L && !retriedWithoutRange) {
                            conn.disconnect()
                            conn = null
                            runCatching { partFile.delete() }
                            existingBytes = 0L
                            retriedWithoutRange = true
                            needRestartNoRange = true
                            break
                        }
                        if (code !in 200..299) {
                            error("HTTP $code")
                        }
                        if (code == HttpURLConnection.HTTP_PARTIAL && existingBytes > 0L) {
                            appendMode = true
                            val contentRange = conn.getHeaderField("Content-Range")
                            val crTotal = contentRange?.substringAfter('/', "")?.trim()?.toLongOrNull() ?: -1L
                            val len = conn.contentLengthLong
                            totalBytes = when {
                                crTotal > 0L -> crTotal
                                len > 0L -> existingBytes + len
                                else -> -1L
                            }
                        } else {
                            appendMode = false
                            existingBytes = 0L
                            totalBytes = conn.contentLengthLong.takeIf { it > 0L } ?: -1L
                        }
                        break
                    }
                    if (!needRestartNoRange) break
                }

                val startMs = System.currentTimeMillis()
                var lastEmitMs = 0L
                var downloaded = existingBytes
                var sessionBytes = 0L

                onProgress(
                    UpdateDownloadState.Downloading(
                        version = version,
                        downloadedBytes = downloaded,
                        totalBytes = totalBytes,
                        bytesPerSec = 0L
                    )
                )

                conn!!.inputStream.use { input ->
                    java.io.FileOutputStream(partFile, appendMode).use { output ->
                        val buffer = ByteArray(32 * 1024)
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val read = input.read(buffer)
                            if (read < 0) break
                            if (read > 0) {
                                output.write(buffer, 0, read)
                                downloaded += read
                                sessionBytes += read
                                val now = System.currentTimeMillis()
                                if (now - lastEmitMs >= 150L) {
                                    lastEmitMs = now
                                    val elapsedSec = ((now - startMs) / 1000.0).coerceAtLeast(0.15)
                                    val bps = (sessionBytes / elapsedSec).toLong()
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
                    throw java.io.IOException("Downloaded APK is incomplete")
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
                        bytesPerSec = (sessionBytes.coerceAtLeast(1L) / elapsedSec).toLong()
                    )
                )
                return@withContext finalFile
            } catch (ce: CancellationException) {
                throw ce
            } catch (ioe: java.io.IOException) {
                lastError = ioe
                if (attempt < maxAttempts) {
                    kotlinx.coroutines.delay(1200L)
                    continue
                }
                if (partFile.exists() && partFile.length() < 64_000L) {
                    runCatching { partFile.delete() }
                }
                throw ioe
            } catch (t: Throwable) {
                if (partFile.exists() && partFile.length() < 64_000L) {
                    runCatching { partFile.delete() }
                }
                throw t
            } finally {
                conn?.disconnect()
            }
        }
        throw (lastError ?: java.io.IOException("Update download failed"))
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
