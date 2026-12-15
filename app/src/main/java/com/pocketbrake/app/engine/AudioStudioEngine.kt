package com.pocketbrake.app.engine

import android.content.Context
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.FFmpegKitConfig
import com.arthenica.ffmpegkit.FFmpegSession
import com.arthenica.ffmpegkit.FFprobeKit
import com.arthenica.ffmpegkit.ReturnCode
import com.pocketbrake.app.model.AspectCropPreset
import com.pocketbrake.app.model.AudioClipInfo
import com.pocketbrake.app.model.AudioOutputFormat
import com.pocketbrake.app.model.AudioSplitMode
import com.pocketbrake.app.model.AudioSplitSegment
import com.pocketbrake.app.model.AudioVisualStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.concurrent.atomic.AtomicReference
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.abs
import kotlin.math.roundToInt

data class AudioProgressUpdate(
    val fraction: Float,
    val label: String,
    val elapsedSec: Int = 0,
    val etaSec: Int = 0
)

data class AudioJobResult(
    val savedUris: List<Uri>,
    val totalOriginalBytes: Long,
    val totalOutputBytes: Long,
    val mimeType: String,
    val savedFolderLabel: String
)

class AudioStudioEngine(private val context: Context) {

    private val activeSession = AtomicReference<FFmpegSession?>(null)

    fun cancel() {
        activeSession.getAndSet(null)?.let { session ->
            runCatching { FFmpegKit.cancel(session.sessionId) }
        }
    }

    suspend fun probeAudio(uri: Uri): AudioClipInfo = withContext(Dispatchers.IO) {
        val displayName = queryDisplayName(uri) ?: "audio_file"
        val sizeBytes = querySize(uri)
        val saf = runCatching { FFmpegKitConfig.getSafParameterForRead(context, uri) }.getOrNull()
        val info = if (!saf.isNullOrBlank()) {
            runCatching { FFprobeKit.getMediaInformation(saf)?.mediaInformation }.getOrNull()
        } else {
            null
        }
        val durMs = ((info?.duration?.toDoubleOrNull() ?: 0.0) * 1000.0).toLong().coerceAtLeast(1000L)
        val audioStream = info?.streams?.firstOrNull { it.type.equals("audio", ignoreCase = true) }
        val brBps = audioStream?.bitrate?.toLongOrNull() ?: info?.bitrate?.toLongOrNull() ?: 128_000L
        val srHz = audioStream?.sampleRate?.toIntOrNull() ?: 44100
        val codec = audioStream?.codec ?: ""
        val channels = audioStream?.allProperties?.optInt("channels", 2) ?: 2
        val fallbackSize = if (sizeBytes > 0L) sizeBytes else info?.size?.toLongOrNull() ?: 0L

        val albumArt = runCatching {
            val mmr = MediaMetadataRetriever()
            try {
                mmr.setDataSource(context, uri)
                val artBytes = mmr.embeddedPicture
                if (artBytes != null && artBytes.isNotEmpty()) {
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(artBytes, 0, artBytes.size, bounds)
                    var sample = 1
                    val maxSide = maxOf(bounds.outWidth, bounds.outHeight)
                    while (maxSide / sample > 240) sample *= 2
                    BitmapFactory.decodeByteArray(
                        artBytes, 0, artBytes.size,
                        BitmapFactory.Options().apply { inSampleSize = sample }
                    )
                } else {
                    null
                }
            } finally {
                runCatching { mmr.release() }
            }
        }.getOrNull()

        AudioClipInfo(
            uri = uri,
            displayName = displayName,
            sizeBytes = fallbackSize,
            durationMs = durMs,
            bitrateKbps = (brBps / 1000L).toInt().coerceIn(16, 2000),
            sampleRateHz = srHz.coerceAtLeast(8000),
            codec = codec,
            channels = channels.coerceIn(1, 8),
            albumArt = albumArt
        )
    }

    suspend fun compressOrConvertBatch(
        clips: List<AudioClipInfo>,
        format: AudioOutputFormat,
        bitrateKbps: Int,
        sampleRateHz: Int?,
        mono: Boolean,
        denoise: Boolean,
        speedMultiplier: Float = 1f,
        volumeBoostDb: Float = 0f,
        normalize: Boolean = false,
        onProgress: (AudioProgressUpdate) -> Unit
    ): AudioJobResult = withContext(Dispatchers.IO) {
        val outputManager = MediaStoreOutputManager(context)
        val saved = mutableListOf<Uri>()
        var totalIn = 0L
        var totalOut = 0L
        val jobStartMs = System.currentTimeMillis()
        val count = clips.size.coerceAtLeast(1)

        clips.forEachIndexed { idx, clip ->
            val staged = stageUriToCache(clip.uri, clip.displayName, "m4a")
            val tempOut = File(context.cacheDir, "minab_aud_out_${System.currentTimeMillis()}_${idx}.${format.ext}")
            try {
                val args = mutableListOf("-y", "-i", staged.absolutePath, "-vn")
                val af = mutableListOf<String>()
                if (denoise) af.add("highpass=f=80,lowpass=f=12000,afftdn=nf=-25")
                af.addAll(HandBrakeCommandBuilder.buildAtempoChain(speedMultiplier))
                if (abs(volumeBoostDb) > 0.4f) {
                    af.add(String.format(Locale.US, "volume=%.1fdB", volumeBoostDb.coerceIn(-12f, 18f)))
                }
                if (normalize) af.add("dynaudnorm=f=150:g=15")
                if (af.isNotEmpty()) {
                    args.add("-af")
                    args.add(af.joinToString(","))
                }
                args.add("-c:a")
                args.add(format.ffmpegCodec)
                if (!format.lossless) {
                    args.add("-b:a")
                    args.add("${bitrateKbps.coerceIn(16, 320)}k")
                }
                if (mono) {
                    args.add("-ac")
                    args.add("1")
                }
                if (sampleRateHz != null && sampleRateHz > 0) {
                    args.add("-ar")
                    args.add(sampleRateHz.toString())
                }
                args.add(tempOut.absolutePath)

                val estDurMs = (clip.durationMs / speedMultiplier.coerceIn(0.5f, 4f)).toLong().coerceAtLeast(1000L)
                runFfmpegAsync(
                    args = args,
                    targetDurationMs = estDurMs,
                    jobStartMs = jobStartMs,
                    baseOffset = idx.toFloat() / count,
                    scale = 1f / count,
                    label = clip.displayName,
                    onProgress = onProgress,
                    errPrefix = "Audio convert failed on ${clip.displayName}"
                )
                totalIn += clip.sizeBytes
                totalOut += tempOut.length()
                val uri = outputManager.saveCustomFile(
                    tempFile = tempOut,
                    displayNameBase = clip.displayName,
                    ext = format.ext,
                    mimeType = format.mimeType,
                    targetDir = MediaStoreOutputManager.MediaTargetDir.MUSIC
                )
                saved.add(uri)
            } finally {
                runCatching { staged.delete() }
                runCatching { tempOut.delete() }
            }
        }

        val totalElapsed = ((System.currentTimeMillis() - jobStartMs) / 1000L).toInt()
        onProgress(AudioProgressUpdate(1f, "Done", totalElapsed, 0))
        AudioJobResult(
            savedUris = saved,
            totalOriginalBytes = totalIn,
            totalOutputBytes = totalOut,
            mimeType = format.mimeType,
            savedFolderLabel = "Music/MinabVideoCompressor"
        )
    }

    suspend fun editOrMergeAudio(
        clips: List<AudioClipInfo>,
        format: AudioOutputFormat,
        bitrateKbps: Int,
        trimStartSec: Float,
        trimEndSec: Float?,
        fadeInOutSec: Float,
        speedMultiplier: Float,
        volumeBoostDb: Float,
        normalize: Boolean,
        denoise: Boolean,
        onProgress: (AudioProgressUpdate) -> Unit
    ): AudioJobResult = withContext(Dispatchers.IO) {
        val outputManager = MediaStoreOutputManager(context)
        val stagedFiles = mutableListOf<File>()
        val tempOut = File(context.cacheDir, "minab_aud_edit_${System.currentTimeMillis()}.${format.ext}")
        val jobStartMs = System.currentTimeMillis()

        try {
            onProgress(AudioProgressUpdate(0.05f, clips.first().displayName, 0, 0))
            clips.forEach { clip ->
                stagedFiles.add(stageUriToCache(clip.uri, clip.displayName, "m4a"))
            }

            val af = mutableListOf<String>()
            if (denoise) af.add("highpass=f=80,lowpass=f=12000,afftdn=nf=-25")
            af.addAll(HandBrakeCommandBuilder.buildAtempoChain(speedMultiplier))
            if (abs(volumeBoostDb) > 0.4f) {
                af.add(String.format(Locale.US, "volume=%.1fdB", volumeBoostDb.coerceIn(-12f, 18f)))
            }
            if (normalize) af.add("dynaudnorm=f=150:g=15")

            val estTotalDurSec = if (clips.size == 1) {
                val origSec = clips.first().durationMs / 1000f
                val endS = (trimEndSec ?: origSec).coerceIn(trimStartSec + 1f, origSec.coerceAtLeast(1f))
                ((endS - trimStartSec.coerceAtLeast(0f)) / speedMultiplier.coerceIn(0.5f, 4f)).coerceAtLeast(1f)
            } else {
                (clips.sumOf { it.durationMs } / 1000f / speedMultiplier.coerceIn(0.5f, 4f)).coerceAtLeast(1f)
            }

            if (fadeInOutSec > 0.1f) {
                val d = fadeInOutSec.coerceIn(0.2f, 4f)
                val outSt = (estTotalDurSec - d).coerceAtLeast(0.1f)
                af.add(String.format(Locale.US, "afade=t=in:st=0:d=%.2f", d))
                af.add(String.format(Locale.US, "afade=t=out:st=%.2f:d=%.2f", outSt, d))
            }

            val args = mutableListOf("-y")
            if (clips.size == 1) {
                val origSec = clips.first().durationMs / 1000f
                if (trimStartSec > 0.1f) {
                    args.add("-ss")
                    args.add(String.format(Locale.US, "%.2f", trimStartSec))
                }
                if (trimEndSec != null && trimEndSec < origSec - 0.1f && trimEndSec > trimStartSec + 0.5f) {
                    args.add("-t")
                    args.add(String.format(Locale.US, "%.2f", trimEndSec - trimStartSec))
                }
                args.add("-i")
                args.add(stagedFiles.first().absolutePath)
                if (af.isNotEmpty()) {
                    args.add("-af")
                    args.add(af.joinToString(","))
                }
            } else {
                stagedFiles.forEach { f ->
                    args.add("-i")
                    args.add(f.absolutePath)
                }
                val fg = buildString {
                    for (i in stagedFiles.indices) {
                        append("[$i:a:0]aformat=sample_rates=48000:channel_layouts=stereo[a$i];")
                    }
                    for (i in stagedFiles.indices) append("[a$i]")
                    append("concat=n=${stagedFiles.size}:v=0:a=1")
                    if (af.isNotEmpty()) {
                        append(",")
                        append(af.joinToString(","))
                    }
                    append("[aout]")
                }
                args.add("-filter_complex")
                args.add(fg)
                args.add("-map")
                args.add("[aout]")
            }

            args.add("-vn")
            args.add("-c:a")
            args.add(format.ffmpegCodec)
            if (!format.lossless) {
                args.add("-b:a")
                args.add("${bitrateKbps.coerceIn(16, 320)}k")
            }
            args.add(tempOut.absolutePath)

            runFfmpegAsync(
                args = args,
                targetDurationMs = (estTotalDurSec * 1000f).toLong().coerceAtLeast(1000L),
                jobStartMs = jobStartMs,
                baseOffset = 0.05f,
                scale = 0.93f,
                label = clips.first().displayName,
                onProgress = onProgress,
                errPrefix = "Audio edit/merge failed"
            )

            val outUri = outputManager.saveCustomFile(
                tempFile = tempOut,
                displayNameBase = if (clips.size > 1) "${clips.first().displayName}_merged" else clips.first().displayName,
                ext = format.ext,
                mimeType = format.mimeType,
                targetDir = MediaStoreOutputManager.MediaTargetDir.MUSIC
            )
            val totalElapsed = ((System.currentTimeMillis() - jobStartMs) / 1000L).toInt()
            onProgress(AudioProgressUpdate(1f, "Done", totalElapsed, 0))

            AudioJobResult(
                savedUris = listOf(outUri),
                totalOriginalBytes = clips.sumOf { it.sizeBytes },
                totalOutputBytes = tempOut.length(),
                mimeType = format.mimeType,
                savedFolderLabel = "Music/MinabVideoCompressor"
            )
        } finally {
            stagedFiles.forEach { runCatching { it.delete() } }
            runCatching { tempOut.delete() }
        }
    }

    suspend fun splitAudio(
        clip: AudioClipInfo,
        mode: AudioSplitMode,
        partsCount: Int,
        chunkDurationSec: Int,
        maxSizeMb: Float,
        outputFormat: AudioOutputFormat,
        bitrateKbps: Int,
        keepOriginalCodec: Boolean,
        onProgress: (AudioProgressUpdate) -> Unit
    ): AudioJobResult = withContext(Dispatchers.IO) {
        val outputManager = MediaStoreOutputManager(context)
        val effBitrate = if (keepOriginalCodec) clip.bitrateKbps.coerceAtLeast(16) else bitrateKbps.coerceIn(16, 320)
        val segments = computeAudioSplitSegments(
            totalDurationSec = (clip.durationMs / 1000f).coerceAtLeast(2f),
            mode = mode,
            partsCount = partsCount,
            chunkDurationSec = chunkDurationSec,
            maxSizeMb = maxSizeMb,
            effectiveBitrateKbps = effBitrate
        )
        val staged = stageUriToCache(clip.uri, clip.displayName, "m4a")
        val saved = mutableListOf<Uri>()
        var totalOut = 0L
        val jobStartMs = System.currentTimeMillis()

        val srcExt = clip.displayName.substringAfterLast('.', outputFormat.ext).lowercase(Locale.US)
            .takeIf { it in setOf("mp3", "m4a", "aac", "ogg", "opus", "wav", "flac") } ?: outputFormat.ext
        val targetExt = if (keepOriginalCodec) srcExt else outputFormat.ext
        val targetMime = if (keepOriginalCodec) {
            when (targetExt) {
                "mp3" -> "audio/mpeg"
                "wav" -> "audio/wav"
                "flac" -> "audio/flac"
                "ogg", "opus" -> "audio/ogg"
                else -> "audio/mp4"
            }
        } else {
            outputFormat.mimeType
        }

        try {
            val totalSegs = segments.size.coerceAtLeast(1)
            segments.forEachIndexed { idx, seg ->
                val tempOut = File(context.cacheDir, "minab_split_${System.currentTimeMillis()}_${seg.index}.$targetExt")
                try {
                    val args = mutableListOf(
                        "-y",
                        "-ss", String.format(Locale.US, "%.2f", seg.startSec),
                        "-t", String.format(Locale.US, "%.2f", seg.durationSec),
                        "-i", staged.absolutePath,
                        "-vn"
                    )
                    if (keepOriginalCodec) {
                        args.add("-c:a")
                        args.add("copy")
                    } else {
                        args.add("-c:a")
                        args.add(outputFormat.ffmpegCodec)
                        if (!outputFormat.lossless) {
                            args.add("-b:a")
                            args.add("${bitrateKbps.coerceIn(16, 320)}k")
                        }
                    }
                    args.add(tempOut.absolutePath)
                    runFfmpegAsync(
                        args = args,
                        targetDurationMs = (seg.durationSec * 1000f).toLong().coerceAtLeast(1000L),
                        jobStartMs = jobStartMs,
                        baseOffset = idx.toFloat() / totalSegs,
                        scale = 1f / totalSegs,
                        label = "Part ${seg.index}/$totalSegs",
                        onProgress = onProgress,
                        errPrefix = "Audio split failed on part ${seg.index}"
                    )
                    totalOut += tempOut.length()
                    val uri = outputManager.saveCustomFile(
                        tempFile = tempOut,
                        displayNameBase = clip.displayName,
                        ext = targetExt,
                        mimeType = targetMime,
                        targetDir = MediaStoreOutputManager.MediaTargetDir.MUSIC,
                        suffix = "part${seg.index}"
                    )
                    saved.add(uri)
                } finally {
                    runCatching { tempOut.delete() }
                }
            }
            val totalElapsed = ((System.currentTimeMillis() - jobStartMs) / 1000L).toInt()
            onProgress(AudioProgressUpdate(1f, "${segments.size} parts", totalElapsed, 0))
            AudioJobResult(
                savedUris = saved,
                totalOriginalBytes = clip.sizeBytes,
                totalOutputBytes = totalOut,
                mimeType = targetMime,
                savedFolderLabel = "Music/MinabVideoCompressor"
            )
        } finally {
            runCatching { staged.delete() }
        }
    }

    suspend fun createAudioImageVideo(
        audioClip: AudioClipInfo,
        imageUri: Uri,
        aspectPreset: AspectCropPreset,
        visualStyle: AudioVisualStyle,
        onProgress: (AudioProgressUpdate) -> Unit
    ): AudioJobResult = withContext(Dispatchers.IO) {
        val outputManager = MediaStoreOutputManager(context)
        val stagedAudio = stageUriToCache(audioClip.uri, audioClip.displayName, "m4a")
        val stagedImage = stageUriToCache(imageUri, "cover.jpg", "jpg")
        val tempOut = File(context.cacheDir, "minab_a2v_${System.currentTimeMillis()}.mp4")
        val jobStartMs = System.currentTimeMillis()

        val (outW, outH) = when (aspectPreset) {
            AspectCropPreset.R9_16 -> 720 to 1280
            AspectCropPreset.R1_1 -> 1080 to 1080
            AspectCropPreset.R4_5 -> 864 to 1080
            else -> 1280 to 720
        }

        try {
            onProgress(AudioProgressUpdate(0.05f, audioClip.displayName, 0, 0))
            val args = mutableListOf("-y")
            when (visualStyle) {
                AudioVisualStyle.STATIC_COVER -> {
                    args.addAll(
                        listOf(
                            "-loop", "1", "-framerate", "2",
                            "-i", stagedImage.absolutePath,
                            "-i", stagedAudio.absolutePath,
                            "-vf", "scale=$outW:$outH:force_original_aspect_ratio=decrease,pad=$outW:$outH:(ow-iw)/2:(oh-ih)/2,format=yuv420p",
                            "-c:v", "libx264", "-tune", "stillimage", "-crf", "24", "-preset", "fast",
                            "-c:a", "aac", "-b:a", "160k",
                            "-shortest", "-movflags", "+faststart",
                            tempOut.absolutePath
                        )
                    )
                }
                AudioVisualStyle.KEN_BURNS_ZOOM -> {
                    val zw = outW * 2
                    val zh = outH * 2
                    args.addAll(
                        listOf(
                            "-loop", "1",
                            "-i", stagedImage.absolutePath,
                            "-i", stagedAudio.absolutePath,
                            "-vf", "scale=$zw:$zh:force_original_aspect_ratio=increase,crop=$zw:$zh,zoompan=z='min(zoom+0.0005,1.18)':d=1:x='iw/2-(iw/zoom/2)':y='ih/2-(ih/zoom/2)':s=${outW}x${outH}:fps=24,format=yuv420p",
                            "-c:v", "libx264", "-preset", "fast", "-crf", "24",
                            "-c:a", "aac", "-b:a", "160k",
                            "-shortest", "-movflags", "+faststart",
                            tempOut.absolutePath
                        )
                    )
                }
                AudioVisualStyle.LIVE_WAVEFORM -> {
                    val waveH = 140
                    val waveY = outH - 165
                    val fc = "[0:v]scale=$outW:$outH:force_original_aspect_ratio=increase,crop=$outW:$outH,boxblur=10:2[bg];" +
                        "[0:v]scale=$outW:$outH:force_original_aspect_ratio=decrease[fg];" +
                        "[bg][fg]overlay=(W-w)/2:(H-h)/2[cov];" +
                        "[1:a]showwaves=s=${outW}x${waveH}:mode=cline:colors=white@0.88:rate=24[wave];" +
                        "[cov][wave]overlay=0:$waveY,format=yuv420p[vout]"
                    args.addAll(
                        listOf(
                            "-loop", "1",
                            "-i", stagedImage.absolutePath,
                            "-i", stagedAudio.absolutePath,
                            "-filter_complex", fc,
                            "-map", "[vout]", "-map", "1:a",
                            "-c:v", "libx264", "-preset", "fast", "-crf", "24",
                            "-c:a", "aac", "-b:a", "160k",
                            "-shortest", "-movflags", "+faststart",
                            tempOut.absolutePath
                        )
                    )
                }
            }

            runFfmpegAsync(
                args = args,
                targetDurationMs = audioClip.durationMs.coerceAtLeast(1000L),
                jobStartMs = jobStartMs,
                baseOffset = 0.05f,
                scale = 0.93f,
                label = audioClip.displayName,
                onProgress = onProgress,
                errPrefix = "Audio + Image video creation failed"
            )

            val outUri = outputManager.saveCustomFile(
                tempFile = tempOut,
                displayNameBase = audioClip.displayName,
                ext = "mp4",
                mimeType = "video/mp4",
                targetDir = MediaStoreOutputManager.MediaTargetDir.MOVIES
            )
            val totalElapsed = ((System.currentTimeMillis() - jobStartMs) / 1000L).toInt()
            onProgress(AudioProgressUpdate(1f, "Done", totalElapsed, 0))

            AudioJobResult(
                savedUris = listOf(outUri),
                totalOriginalBytes = audioClip.sizeBytes,
                totalOutputBytes = tempOut.length(),
                mimeType = "video/mp4",
                savedFolderLabel = "Movies/MinabVideoCompressor"
            )
        } finally {
            runCatching { stagedAudio.delete() }
            runCatching { stagedImage.delete() }
            runCatching { tempOut.delete() }
        }
    }

    private suspend fun runFfmpegAsync(
        args: List<String>,
        targetDurationMs: Long,
        jobStartMs: Long,
        baseOffset: Float,
        scale: Float,
        label: String,
        onProgress: (AudioProgressUpdate) -> Unit,
        errPrefix: String
    ) = suspendCancellableCoroutine<Unit> { cont ->
        val safeTarget = targetDurationMs.coerceAtLeast(1000L).toFloat()
        var lastEmitMs = 0L

        val session = FFmpegKit.executeWithArgumentsAsync(
            args.toTypedArray(),
            { completed ->
                activeSession.compareAndSet(completed, null)
                if (!cont.isActive) return@executeWithArgumentsAsync
                if (ReturnCode.isSuccess(completed.returnCode)) {
                    val elapsedSec = ((System.currentTimeMillis() - jobStartMs) / 1000L).toInt()
                    onProgress(AudioProgressUpdate((baseOffset + scale).coerceIn(0f, 0.99f), label, elapsedSec, 0))
                    cont.resume(Unit)
                } else if (ReturnCode.isCancel(completed.returnCode)) {
                    cont.cancel()
                } else {
                    val tail = completed.allLogsAsString?.lines()?.takeLast(4)?.joinToString(" | ").orEmpty()
                    cont.resumeWithException(IllegalStateException("$errPrefix: $tail"))
                }
            },
            { /* log callback unused */ },
            { stats ->
                val now = System.currentTimeMillis()
                if (now - lastEmitMs >= 250L && cont.isActive) {
                    lastEmitMs = now
                    val localFrac = (stats.time / safeTarget.toDouble()).coerceIn(0.0, 0.99).toFloat()
                    val overall = (baseOffset + localFrac * scale).coerceIn(0.01f, 0.99f)
                    val elapsedSec = ((now - jobStartMs) / 1000f).coerceAtLeast(0.5f)
                    val eta = if (overall > 0.03f) {
                        ((elapsedSec / overall) * (1f - overall)).roundToInt().coerceAtLeast(1)
                    } else 0
                    onProgress(AudioProgressUpdate(overall, label, elapsedSec.roundToInt(), eta))
                }
            }
        )
        activeSession.set(session)
        cont.invokeOnCancellation {
            activeSession.compareAndSet(session, null)
            runCatching { FFmpegKit.cancel(session.sessionId) }
        }
    }

    private fun stageUriToCache(uri: Uri, name: String, defaultExt: String): File {
        val rawExt = name.substringAfterLast('.', defaultExt).lowercase(Locale.US)
        val safeExt = if (rawExt.matches(Regex("[a-z0-9]{2,5}"))) rawExt else defaultExt
        val out = File(context.cacheDir, "minab_stage_${System.nanoTime()}.$safeExt")
        context.contentResolver.openInputStream(uri)?.use { inp ->
            out.outputStream().use { dst -> inp.copyTo(dst) }
        } ?: error("Cannot read URI $uri")
        return out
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

    companion object {
        val BITRATE_TICKS = listOf(16f, 24f, 32f, 48f, 64f, 96f, 128f, 192f, 256f, 320f)

        /**
         * User-specified smart defaults:
         * - >= 256k (e.g. 320k) -> 64k
         * - >= 110k (e.g. 128k) -> 48k
         * - >= 60k              -> 32k
         * - < 60k               -> proportionally lower (16..source-4)
         */
        fun smartDefaultAudioBitrateKbps(sourceBitrateKbps: Int): Int {
            val src = sourceBitrateKbps.coerceAtLeast(16)
            return when {
                src >= 256 -> 64
                src >= 110 -> 48
                src >= 60 -> 32
                else -> (src * 0.65f).roundToInt().coerceIn(16, (src - 4).coerceAtLeast(16))
            }
        }

        fun maxAllowedAudioBitrateKbps(sourceBitrateKbps: Int): Int {
            return sourceBitrateKbps.coerceIn(32, 320)
        }

        fun estimateAudioOutputBytes(
            durationMs: Long,
            bitrateKbps: Int,
            lossless: Boolean,
            sourceBytes: Long
        ): Long {
            if (lossless) return sourceBytes
            val sec = (durationMs / 1000f).coerceAtLeast(1f)
            return ((bitrateKbps.coerceAtLeast(16) * 1000f / 8f) * sec).toLong().coerceAtLeast(1024L)
        }

        fun computeAudioSplitSegments(
            totalDurationSec: Float,
            mode: AudioSplitMode,
            partsCount: Int = 3,
            chunkDurationSec: Int = 60,
            maxSizeMb: Float = 5f,
            effectiveBitrateKbps: Int = 128
        ): List<AudioSplitSegment> {
            val total = totalDurationSec.coerceAtLeast(1f)
            return when (mode) {
                AudioSplitMode.EQUAL_PARTS -> {
                    val n = partsCount.coerceIn(2, 50)
                    val segDur = total / n
                    (0 until n).map { i ->
                        val start = i * segDur
                        val dur = if (i == n - 1) (total - start).coerceAtLeast(0.5f) else segDur
                        AudioSplitSegment(index = i + 1, startSec = start, durationSec = dur)
                    }
                }
                AudioSplitMode.BY_DURATION -> {
                    splitByStep(total, chunkDurationSec.coerceAtLeast(5).toFloat())
                }
                AudioSplitMode.BY_MAX_MB -> {
                    val safeBytes = maxSizeMb.coerceAtLeast(0.5f) * 1024f * 1024f * 0.93f
                    val bytesPerSec = (effectiveBitrateKbps.coerceAtLeast(16) * 1000f) / 8f
                    val step = (safeBytes / bytesPerSec).coerceAtLeast(5f)
                    splitByStep(total, step)
                }
            }
        }

        private fun splitByStep(totalSec: Float, stepSec: Float): List<AudioSplitSegment> {
            if (totalSec <= stepSec + 1.5f) {
                return listOf(AudioSplitSegment(index = 1, startSec = 0f, durationSec = totalSec))
            }
            val segments = mutableListOf<AudioSplitSegment>()
            var start = 0f
            var idx = 1
            while (start < totalSec - 0.1f) {
                val rem = totalSec - start
                if (rem <= stepSec + 1.5f) {
                    segments.add(AudioSplitSegment(index = idx, startSec = start, durationSec = rem))
                    break
                }
                segments.add(AudioSplitSegment(index = idx, startSec = start, durationSec = stepSec))
                start += stepSec
                idx++
            }
            return segments
        }
    }
}
