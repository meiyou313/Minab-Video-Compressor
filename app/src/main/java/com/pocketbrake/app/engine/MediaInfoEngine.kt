package com.pocketbrake.app.engine

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.arthenica.ffmpegkit.FFmpegKitConfig
import com.arthenica.ffmpegkit.FFprobeKit
import com.pocketbrake.app.model.MediaInfoReport
import com.pocketbrake.app.model.MediaStreamDetail
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

class MediaInfoEngine(private val context: Context) {

    suspend fun inspect(uri: Uri): MediaInfoReport = withContext(Dispatchers.IO) {
        val fileName = queryDisplayName(uri) ?: "media_file"
        val queriedSize = querySize(uri)
        val saf = runCatching { FFmpegKitConfig.getSafParameterForRead(context, uri) }.getOrNull()
        val info = if (!saf.isNullOrBlank()) {
            FFprobeKit.getMediaInformation(saf)?.mediaInformation
        } else {
            null
        } ?: error("Unable to read media metadata for $fileName")

        val formatName = info.format ?: "Unknown"
        val sizeBytes = if (queriedSize > 0L) queriedSize else info.size?.toLongOrNull() ?: 0L
        val durationMs = ((info.duration?.toDoubleOrNull() ?: 0.0) * 1000.0).toLong().coerceAtLeast(0L)
        val overallBitrate = info.bitrate?.toLongOrNull() ?: 0L

        val tagsList = mutableListOf<Pair<String, String>>()
        val tagJson = info.tags
        if (tagJson != null) {
            val keys = tagJson.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = tagJson.optString(k, "")
                if (v.isNotBlank()) tagsList.add(k to v)
            }
        }

        val hasGps = tagsList.any { (k, _) ->
            val lk = k.lowercase(Locale.US)
            lk.contains("location") || lk.contains("gps") || lk.contains("geo")
        }

        val videoStreams = mutableListOf<MediaStreamDetail>()
        val audioStreams = mutableListOf<MediaStreamDetail>()
        val subtitleStreams = mutableListOf<MediaStreamDetail>()

        val streams = info.streams.orEmpty()
        streams.forEachIndexed { idx, s ->
            val props = s.allProperties
            val stType = s.type?.lowercase(Locale.US).orEmpty()
            val codec = s.codec ?: "unknown"
            val streamTags = s.tags

            when (stType) {
                "video" -> {
                    val w = s.width?.toInt() ?: 0
                    val h = s.height?.toInt() ?: 0
                    val pixFmt = props?.optString("pix_fmt", "").orEmpty()
                    val profile = props?.optString("profile", "").orEmpty()
                    val colorTransfer = props?.optString("color_transfer", "").orEmpty()
                    val colorPrimaries = props?.optString("color_primaries", "").orEmpty()
                    val is10Bit = pixFmt.contains("10") || pixFmt.contains("p010")
                    val isHdr = colorTransfer.contains("smpte2084", true) ||
                        colorTransfer.contains("arib-std-b67", true) ||
                        colorPrimaries.contains("bt2020", true)
                    val fpsStr = s.realFrameRate ?: s.averageFrameRate ?: ""
                    val brKbps = (s.bitrate?.toLongOrNull() ?: 0L) / 1000L

                    val details = buildList {
                        add("Codec" to codec + if (profile.isNotBlank()) " ($profile)" else "")
                        if (w > 0 && h > 0) add("Resolution" to "${w}x${h}")
                        if (fpsStr.isNotBlank()) add("Frame Rate" to fpsStr)
                        if (brKbps > 0L) add("Bitrate" to "$brKbps kbps")
                        if (pixFmt.isNotBlank()) add("Pixel Format" to pixFmt + if (is10Bit) " (10-bit)" else " (8-bit)")
                        add("Dynamic Range" to if (isHdr) "HDR ($colorTransfer)" else "SDR")
                    }
                    videoStreams.add(
                        MediaStreamDetail(
                            index = idx,
                            type = "Video",
                            codec = codec,
                            summary = "${w}x${h} · $codec" + if (isHdr) " · HDR" else if (is10Bit) " · 10-bit" else "",
                            details = details
                        )
                    )
                }
                "audio" -> {
                    val sr = s.sampleRate ?: ""
                    val ch = props?.optInt("channels", 0) ?: 0
                    val chLayout = props?.optString("channel_layout", "").orEmpty()
                    val brKbps = (s.bitrate?.toLongOrNull() ?: 0L) / 1000L
                    val lang = streamTags?.optString("language", "").orEmpty()
                    val details = buildList {
                        add("Codec" to codec)
                        if (brKbps > 0L) add("Bitrate" to "$brKbps kbps")
                        if (sr.isNotBlank()) add("Sample Rate" to "$sr Hz")
                        if (ch > 0) add("Channels" to "$ch" + if (chLayout.isNotBlank()) " ($chLayout)" else "")
                        if (lang.isNotBlank()) add("Language" to lang)
                    }
                    audioStreams.add(
                        MediaStreamDetail(
                            index = idx,
                            type = "Audio",
                            codec = codec,
                            summary = "$codec · ${if (brKbps > 0) "${brKbps}k" else ""} · ${sr}Hz",
                            details = details
                        )
                    )
                }
                "subtitle" -> {
                    val lang = streamTags?.optString("language", "").orEmpty()
                    val title = streamTags?.optString("title", "").orEmpty()
                    val details = buildList {
                        add("Codec" to codec)
                        if (lang.isNotBlank()) add("Language" to lang)
                        if (title.isNotBlank()) add("Title" to title)
                    }
                    subtitleStreams.add(
                        MediaStreamDetail(
                            index = idx,
                            type = "Subtitle",
                            codec = codec,
                            summary = "$codec" + if (lang.isNotBlank()) " · $lang" else "",
                            details = details
                        )
                    )
                }
            }
        }

        val rawReport = buildString {
            appendLine("=== Minab MediaInfo Report ===")
            appendLine("File: $fileName")
            appendLine("Container: $formatName")
            appendLine("Size: ${String.format(Locale.US, "%.2f MB", sizeBytes / (1024f * 1024f))}")
            appendLine("Duration: ${String.format(Locale.US, "%.2f s", durationMs / 1000f)}")
            if (overallBitrate > 0L) appendLine("Bitrate: ${overallBitrate / 1000L} kbps")
            appendLine("GPS Metadata: ${if (hasGps) "DETECTED" else "None"}")
            if (videoStreams.isNotEmpty()) {
                appendLine("\n[Video Streams]")
                videoStreams.forEach { st ->
                    appendLine("#${st.index} ${st.summary}")
                    st.details.forEach { (k, v) -> appendLine("  $k: $v") }
                }
            }
            if (audioStreams.isNotEmpty()) {
                appendLine("\n[Audio Streams]")
                audioStreams.forEach { st ->
                    appendLine("#${st.index} ${st.summary}")
                    st.details.forEach { (k, v) -> appendLine("  $k: $v") }
                }
            }
            if (subtitleStreams.isNotEmpty()) {
                appendLine("\n[Subtitle Streams]")
                subtitleStreams.forEach { st ->
                    appendLine("#${st.index} ${st.summary}")
                    st.details.forEach { (k, v) -> appendLine("  $k: $v") }
                }
            }
            if (tagsList.isNotEmpty()) {
                appendLine("\n[Metadata Tags]")
                tagsList.forEach { (k, v) -> appendLine("  $k: $v") }
            }
        }

        MediaInfoReport(
            fileName = fileName,
            formatName = formatName,
            sizeBytes = sizeBytes,
            durationMs = durationMs,
            overallBitrateBps = overallBitrate,
            containerTags = tagsList,
            hasGpsMetadata = hasGps,
            videoStreams = videoStreams,
            audioStreams = audioStreams,
            subtitleStreams = subtitleStreams,
            rawTextReport = rawReport
        )
    }

    private fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()
    }

    private fun querySize(uri: Uri): Long {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getLong(0) else 0L
            } ?: 0L
        }.getOrDefault(0L)
    }
}
