package com.pocketbrake.app.engine

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.arthenica.ffmpegkit.FFmpegKitConfig
import com.arthenica.ffmpegkit.FFprobeKit
import com.pocketbrake.app.model.VideoInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class VideoProbeRepository(private val context: Context) {

    suspend fun probe(uri: Uri): VideoInfo = withContext(Dispatchers.IO) {
        var displayName = "video_${System.currentTimeMillis()}.mp4"
        var sizeBytes = 0L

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
                val maxDim = 480
                val scale = minOf(
                    maxDim.toFloat() / rawFrame.width.coerceAtLeast(1),
                    maxDim.toFloat() / rawFrame.height.coerceAtLeast(1),
                    1f
                )
                thumb = if (scale < 1f) {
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
        } catch (_: Exception) {
            // Fall through to FFprobe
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
                    val vStream = info.streams?.firstOrNull { it.type == "video" }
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
                }
            }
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
            thumbnail = thumb
        )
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
