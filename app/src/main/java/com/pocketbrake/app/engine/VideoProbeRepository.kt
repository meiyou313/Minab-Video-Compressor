package com.pocketbrake.app.engine

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.arthenica.ffmpegkit.FFmpegKitConfig
import com.arthenica.ffmpegkit.FFprobeKit
import com.pocketbrake.app.data.AppBugLogger
import com.pocketbrake.app.model.VideoInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

class VideoProbeRepository(private val context: Context) {

    suspend fun probe(uri: Uri): VideoInfo = withContext(Dispatchers.IO) {
        var displayName = "video_${System.currentTimeMillis()}.mp4"
        var sizeBytes = 0L

        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) {
                        cursor.getString(nameIdx)?.takeIf { it.isNotBlank() }?.let { displayName = it }
                    }
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                        sizeBytes = cursor.getLong(sizeIdx)
                    }
                }
            }
        }.onFailure { t ->
            AppBugLogger.logWarn("PROBE", "ContentResolver metadata query failed", "URI=$uri\n${t.message}")
        }

        if (sizeBytes <= 0L) {
            runCatching {
                context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                    if (afd.length > 0) sizeBytes = afd.length
                }
            }
        }

        var durationMs = 0L
        var width = 1920
        var height = 1080
        var bitrateBps = 0L
        var rotation = 0
        var thumb: Bitmap? = null

        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                ?.toIntOrNull() ?: 1920
            height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                ?.toIntOrNull() ?: 1080
            bitrateBps = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)
                ?.toLongOrNull() ?: 0L
            rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)
                ?.toIntOrNull() ?: 0

            val frameTimeUs = ((durationMs.coerceAtLeast(2000L) * 1000L) * 0.18f).toLong()
            val rawFrame = retriever.getFrameAtTime(frameTimeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            if (rawFrame != null) {
                thumb = scaleBitmapMaxDim(rawFrame, 640)
            }
        } catch (t: Throwable) {
            AppBugLogger.logWarn(
                "PROBE",
                "MediaMetadataRetriever probe fallback to FFprobe for $displayName",
                "${t.javaClass.simpleName}: ${t.message}"
            )
        } finally {
            runCatching { retriever.release() }
        }

        if (rotation == 90 || rotation == 270) {
            val tmp = width
            width = height
            height = tmp
        }

        var fps = 30f
        var videoCodec = "H.264"
        var audioTrackCount = 1
        var subtitleTrackCount = 0
        var audioBitrateKbps = 128
        var audioCodec = ""
        var audioSampleRateHz = 48000

        runCatching {
            val safPath = FFmpegKitConfig.getSafParameterForRead(context, uri)
            if (!safPath.isNullOrBlank()) {
                val session = FFprobeKit.getMediaInformation(safPath)
                val info = session?.mediaInformation
                if (info != null) {
                    if (durationMs <= 0L) {
                        durationMs = ((info.duration?.toDoubleOrNull() ?: 0.0) * 1000.0).toLong()
                    }
                    if (sizeBytes <= 0L) {
                        sizeBytes = info.size?.toLongOrNull() ?: 0L
                    }
                    val streams = info.streams.orEmpty()
                    val vStream = streams.firstOrNull { it.type == "video" }
                    if (vStream != null) {
                        videoCodec = (vStream.codec ?: "h264").uppercase()
                        val rawW = vStream.width?.toInt() ?: 0
                        val rawH = vStream.height?.toInt() ?: 0
                        if (rawW > 0 && rawH > 0 && width == 1920 && height == 1080) {
                            width = if (rotation == 90 || rotation == 270) rawH else rawW
                            height = if (rotation == 90 || rotation == 270) rawW else rawH
                        }
                        fps = parseFps(vStream.averageFrameRate ?: vStream.realFrameRate)
                    }
                    val aCount = streams.count { it.type == "audio" }
                    audioTrackCount = aCount
                    val aStream = streams.firstOrNull { it.type == "audio" }
                    if (aStream != null) {
                        audioCodec = aStream.codec.orEmpty()
                        val rawKbps = ((aStream.bitrate?.toLongOrNull() ?: 0L) / 1000L).toInt()
                        if (rawKbps in 24..1536) {
                            audioBitrateKbps = rawKbps
                        }
                        val rawSr = aStream.sampleRate?.toIntOrNull() ?: 0
                        if (rawSr in 8000..192000) {
                            audioSampleRateHz = rawSr
                        }
                    }
                    subtitleTrackCount = streams.count { it.type == "subtitle" }
                }
            }
        }.onFailure { t ->
            AppBugLogger.logWarn(
                "PROBE_FFPROBE",
                "FFprobe failed for $displayName",
                "${t.javaClass.simpleName}: ${t.message}"
            )
        }

        VideoInfo(
            uri = uri,
            displayName = displayName,
            sizeBytes = sizeBytes.coerceAtLeast(1024L),
            durationMs = durationMs.coerceAtLeast(1000L),
            width = width.coerceAtLeast(16),
            height = height.coerceAtLeast(16),
            fps = fps.coerceIn(10f, 120f),
            videoCodec = videoCodec,
            bitrateBps = bitrateBps,
            thumbnail = thumb,
            audioTrackCount = audioTrackCount,
            subtitleTrackCount = subtitleTrackCount,
            audioBitrateKbps = audioBitrateKbps,
            audioCodec = audioCodec,
            audioSampleRateHz = audioSampleRateHz
        )
    }

    suspend fun extractFilmstrip(uri: Uri, durationMs: Long, count: Int = 7): List<Bitmap> =
        withContext(Dispatchers.IO) {
            if (count <= 0 || durationMs <= 0L) return@withContext emptyList()
            val retriever = MediaMetadataRetriever()
            val frames = mutableListOf<Bitmap>()
            try {
                retriever.setDataSource(context, uri)
                val safeDurUs = durationMs.coerceAtLeast(1000L) * 1000L
                for (i in 0 until count) {
                    currentCoroutineContext().ensureActive()
                    val fraction = if (count == 1) 0.5f else 0.05f + (i.toFloat() / (count - 1)) * 0.87f
                    val timeUs = (safeDurUs * fraction).toLong()
                    val raw = retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    if (raw != null) {
                        frames.add(centerCropSquare(raw, 96))
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                AppBugLogger.logWarn(
                    "FILMSTRIP",
                    "Filmstrip extraction failed",
                    "URI=$uri | ${t.javaClass.simpleName}: ${t.message}"
                )
            } finally {
                runCatching { retriever.release() }
            }
            frames
        }

    suspend fun extractComparisonFrameAtFraction(
        uri: Uri,
        fraction: Float = 0.30f,
        maxDim: Int = 960
    ): Bitmap? = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val durMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            val targetUs = if (durMs > 0L) {
                (durMs * 1000L * fraction.coerceIn(0.05f, 0.90f)).toLong()
            } else {
                1_500_000L
            }
            val frame = retriever.getFrameAtTime(targetUs, MediaMetadataRetriever.OPTION_CLOSEST)
                ?: retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            frame?.let { scaleBitmapMaxDim(it, maxDim) }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            AppBugLogger.logWarn(
                "COMPARE_FRAME",
                "Failed to extract comparison frame at fraction $fraction",
                "URI=$uri | ${t.javaClass.simpleName}: ${t.message}"
            )
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    suspend fun extractComparisonFrame(
        uri: Uri,
        timeUs: Long = 2_000_000L,
        maxDim: Int = 960
    ): Bitmap? = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val durMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            val targetUs = if (durMs > 0L) {
                val maxUs = (durMs * 1000L * 0.8f).toLong().coerceAtLeast(0L)
                timeUs.coerceIn(0L, maxUs)
            } else {
                timeUs.coerceAtLeast(0L)
            }
            val frame = retriever.getFrameAtTime(targetUs, MediaMetadataRetriever.OPTION_CLOSEST)
                ?: retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            frame?.let { scaleBitmapMaxDim(it, maxDim) }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            AppBugLogger.logWarn(
                "COMPARE_FRAME",
                "Failed to extract comparison frame",
                "URI=$uri | ${t.javaClass.simpleName}: ${t.message}"
            )
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun scaleBitmapMaxDim(rawFrame: Bitmap, maxDim: Int): Bitmap {
        val scale = minOf(
            maxDim.toFloat() / rawFrame.width.coerceAtLeast(1),
            maxDim.toFloat() / rawFrame.height.coerceAtLeast(1),
            1f
        )
        return if (scale < 1f) {
            Bitmap.createScaledBitmap(
                rawFrame,
                (rawFrame.width * scale).toInt().coerceAtLeast(1),
                (rawFrame.height * scale).toInt().coerceAtLeast(1),
                true
            ).also { if (it != rawFrame) rawFrame.recycle() }
        } else {
            rawFrame
        }
    }

    private fun centerCropSquare(raw: Bitmap, targetPx: Int): Bitmap {
        val minSide = minOf(raw.width, raw.height).coerceAtLeast(1)
        val x = ((raw.width - minSide) / 2).coerceAtLeast(0)
        val y = ((raw.height - minSide) / 2).coerceAtLeast(0)
        val cropped = if (raw.width == minSide && raw.height == minSide) {
            raw
        } else {
            Bitmap.createBitmap(raw, x, y, minSide, minSide).also {
                if (it != raw) raw.recycle()
            }
        }
        return if (cropped.width != targetPx || cropped.height != targetPx) {
            Bitmap.createScaledBitmap(cropped, targetPx, targetPx, true).also {
                if (it != cropped) cropped.recycle()
            }
        } else {
            cropped
        }
    }

    private fun parseFps(rateStr: String?): Float {
        if (rateStr.isNullOrBlank()) return 30f
        val parts = rateStr.split("/")
        if (parts.size == 2) {
            val num = parts[0].toFloatOrNull() ?: return 30f
            val den = parts[1].toFloatOrNull() ?: return 30f
            if (den > 0f && num > 0f) return num / den
        }
        return rateStr.toFloatOrNull() ?: 30f
    }
}
