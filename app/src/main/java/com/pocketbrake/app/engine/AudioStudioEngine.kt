package com.pocketbrake.app.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.FFmpegKitConfig
import com.arthenica.ffmpegkit.FFmpegSession
import com.arthenica.ffmpegkit.FFprobeKit
import com.arthenica.ffmpegkit.ReturnCode
import com.pocketbrake.app.data.PreferencesAndHistoryRepository
import com.pocketbrake.app.model.AspectCropPreset
import com.pocketbrake.app.model.AudioClipInfo
import com.pocketbrake.app.model.AudioOutputFormat
import com.pocketbrake.app.model.AudioSplitMode
import com.pocketbrake.app.model.AudioSplitSegment
import com.pocketbrake.app.model.AudioVideoQuality
import com.pocketbrake.app.model.AudioVisualStyle
import com.pocketbrake.app.model.CompressionEngine
import com.pocketbrake.app.model.CompressionRecord
import com.pocketbrake.app.model.OutputContainer
import com.pocketbrake.app.model.OutputMediaKind
import com.pocketbrake.app.model.OutputMode
import com.pocketbrake.app.model.VideoCodec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicReference
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.min
import kotlin.math.roundToInt

data class AudioProgressUpdate(
    val fraction: Float,
    val label: String,
    val elapsedSec: Int = 0,
    val etaSec: Int = 0
)

data class AudioJobResult(
    val savedUris: List<Uri>,
    val savedNames: List<String> = emptyList(),
    val totalOriginalBytes: Long,
    val totalOutputBytes: Long,
    val mimeType: String,
    val savedFolderLabel: String,
    val appliedSpecSummary: String = ""
)

class AudioStudioEngine(private val context: Context) {

    private val activeSession = AtomicReference<FFmpegSession?>(null)

    fun cancel() {
        activeSession.getAndSet(null)?.let { session ->
            runCatching { FFmpegKit.cancel(session.sessionId) }
        }
    }

    suspend fun probeAudio(uri: Uri): AudioClipInfo = withContext(Dispatchers.IO) {
        val displayName = MediaStoreOutputManager.resolveRealDisplayName(context, uri, "audio_file")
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
        val prefsRepo = PreferencesAndHistoryRepository(context)
        val saved = mutableListOf<Uri>()
        val savedNames = mutableListOf<String>()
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
                    if (volumeBoostDb > 4f && !normalize) {
                        af.add("alimiter=limit=0.97:attack=5:release=50")
                    }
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
                val clipStartMs = System.currentTimeMillis()
                runFfmpegAsync(
                    args = args,
                    targetDurationMs = estDurMs,
                    jobStartMs = jobStartMs,
                    stageStartMs = clipStartMs,
                    baseOffset = idx.toFloat() / count,
                    scale = 1f / count,
                    remainingStages = count - idx - 1,
                    label = clip.displayName,
                    onProgress = onProgress,
                    errPrefix = "Audio convert failed on ${clip.displayName}"
                )
                val outBytes = tempOut.length()
                totalIn += clip.sizeBytes
                totalOut += outBytes
                val seq = prefsRepo.consumeNextOpSeq("audio")
                val outBaseName = MediaStoreOutputManager.formatSequentialName(clip.displayName, seq, "audio")
                val uri = outputManager.saveCustomFile(
                    tempFile = tempOut,
                    displayNameBase = clip.displayName,
                    ext = format.ext,
                    mimeType = format.mimeType,
                    targetDir = MediaStoreOutputManager.MediaTargetDir.MUSIC,
                    customFileName = outBaseName
                )
                saved.add(uri)
                val finalName = "$outBaseName.${format.ext}"
                savedNames.add(finalName)
                runCatching {
                    prefsRepo.addCompressionRecord(
                        CompressionRecord(
                            id = UUID.randomUUID().toString(),
                            fileName = finalName,
                            sourceUriString = clip.uri.toString(),
                            outputUriString = uri.toString(),
                            originalBytes = clip.sizeBytes,
                            compressedBytes = outBytes,
                            engine = CompressionEngine.SOFTWARE_FFMPEG,
                            codec = VideoCodec.H264,
                            resolutionLabel = if (format.lossless) format.label else "${bitrateKbps} kbps",
                            elapsedMs = (System.currentTimeMillis() - clipStartMs).coerceAtLeast(1L),
                            timestampMs = System.currentTimeMillis(),
                            outputContainer = OutputContainer.MP4,
                            speedMultiplier = speedMultiplier,
                            outputMimeType = format.mimeType,
                            outputMode = OutputMode.EXTRACT_AUDIO_MP3,
                            disableSplitCompare = true,
                            sourceBitrateKbps = clip.bitrateKbps,
                            outputBitrateKbps = if (format.lossless) 0 else bitrateKbps,
                            sourceAudioKbps = clip.bitrateKbps,
                            outputAudioKbps = if (format.lossless) 0 else bitrateKbps,
                            durationMs = clip.durationMs
                        )
                    )
                }
            } finally {
                runCatching { staged.delete() }
                runCatching { tempOut.delete() }
            }
        }

        val effSr = sampleRateHz ?: clips.firstOrNull()?.sampleRateHz ?: 44100
        val effCh = if (mono) "Mono" else if ((clips.firstOrNull()?.channels ?: 2) == 1) "Mono" else "Stereo"
        val spec = buildAudioSpecSummary(
            format = format,
            bitrateKbps = bitrateKbps,
            sampleRateHz = effSr,
            channelLabel = effCh,
            speedMultiplier = speedMultiplier,
            boostDb = volumeBoostDb,
            normalize = normalize,
            denoise = denoise
        )
        val totalElapsed = ((System.currentTimeMillis() - jobStartMs) / 1000L).toInt()
        onProgress(AudioProgressUpdate(1f, "Done", totalElapsed, 0))
        AudioJobResult(
            savedUris = saved,
            savedNames = savedNames,
            totalOriginalBytes = totalIn,
            totalOutputBytes = totalOut,
            mimeType = format.mimeType,
            savedFolderLabel = "Music/MinabVideoCompressor",
            appliedSpecSummary = spec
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
        val prefsRepo = PreferencesAndHistoryRepository(context)
        val stagedFiles = mutableListOf<File>()
        val tempOut = File(context.cacheDir, "minab_aud_edit_${System.currentTimeMillis()}.${format.ext}")
        val jobStartMs = System.currentTimeMillis()

        try {
            onProgress(AudioProgressUpdate(0.02f, clips.first().displayName, 0, 0))
            clips.forEach { clip ->
                stagedFiles.add(stageUriToCache(clip.uri, clip.displayName, "m4a"))
            }

            val af = mutableListOf<String>()
            if (denoise) af.add("highpass=f=80,lowpass=f=12000,afftdn=nf=-25")
            af.addAll(HandBrakeCommandBuilder.buildAtempoChain(speedMultiplier))
            if (abs(volumeBoostDb) > 0.4f) {
                af.add(String.format(Locale.US, "volume=%.1fdB", volumeBoostDb.coerceIn(-12f, 18f)))
                if (volumeBoostDb > 4f && !normalize) {
                    af.add("alimiter=limit=0.97:attack=5:release=50")
                }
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
                val d = fadeInOutSec.coerceIn(0.2f, 4f).coerceAtMost((estTotalDurSec / 2f).coerceAtLeast(0.2f))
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

            val encodeStartMs = System.currentTimeMillis()
            runFfmpegAsync(
                args = args,
                targetDurationMs = (estTotalDurSec * 1000f).toLong().coerceAtLeast(1000L),
                jobStartMs = jobStartMs,
                stageStartMs = encodeStartMs,
                baseOffset = 0.02f,
                scale = 0.96f,
                remainingStages = 0,
                label = clips.first().displayName,
                onProgress = onProgress,
                errPrefix = "Audio edit/merge failed"
            )

            val outBytes = tempOut.length()
            val totalOrig = clips.sumOf { it.sizeBytes }
            val seq = prefsRepo.consumeNextOpSeq("edit")
            val baseSrc = if (clips.size > 1) "${clips.first().displayName}_merged" else clips.first().displayName
            val outBaseName = MediaStoreOutputManager.formatSequentialName(baseSrc, seq, "edit")
            val outUri = outputManager.saveCustomFile(
                tempFile = tempOut,
                displayNameBase = baseSrc,
                ext = format.ext,
                mimeType = format.mimeType,
                targetDir = MediaStoreOutputManager.MediaTargetDir.MUSIC,
                customFileName = outBaseName
            )
            val finalName = "$outBaseName.${format.ext}"
            val totalElapsed = System.currentTimeMillis() - jobStartMs
            runCatching {
                prefsRepo.addCompressionRecord(
                    CompressionRecord(
                        id = UUID.randomUUID().toString(),
                        fileName = finalName,
                        sourceUriString = clips.first().uri.toString(),
                        outputUriString = outUri.toString(),
                        originalBytes = totalOrig,
                        compressedBytes = outBytes,
                        engine = CompressionEngine.SOFTWARE_FFMPEG,
                        codec = VideoCodec.H264,
                        resolutionLabel = if (format.lossless) format.label else "${bitrateKbps} kbps",
                        elapsedMs = totalElapsed.coerceAtLeast(1L),
                        timestampMs = System.currentTimeMillis(),
                        outputContainer = OutputContainer.MP4,
                        speedMultiplier = speedMultiplier,
                        outputMimeType = format.mimeType,
                        outputMode = OutputMode.EXTRACT_AUDIO_MP3,
                        disableSplitCompare = true,
                        sourceBitrateKbps = clips.first().bitrateKbps,
                        outputBitrateKbps = if (format.lossless) 0 else bitrateKbps,
                        sourceAudioKbps = clips.first().bitrateKbps,
                        outputAudioKbps = if (format.lossless) 0 else bitrateKbps,
                        durationMs = clips.sumOf { it.durationMs }
                    )
                )
            }
            val trimNote = if (clips.size == 1 && (trimStartSec > 0.2f || (trimEndSec != null && trimEndSec < clips.first().durationMs / 1000f - 0.5f))) {
                val endS = trimEndSec ?: (clips.first().durationMs / 1000f)
                String.format(Locale.US, "Trim %.0fs–%.0fs", trimStartSec, endS)
            } else null
            val effSr = if (clips.size > 1) 48000 else clips.first().sampleRateHz
            val effCh = if (clips.size > 1 || clips.first().channels != 1) "Stereo" else "Mono"
            val spec = buildAudioSpecSummary(
                format = format,
                bitrateKbps = bitrateKbps,
                sampleRateHz = effSr,
                channelLabel = effCh,
                speedMultiplier = speedMultiplier,
                boostDb = volumeBoostDb,
                normalize = normalize,
                denoise = denoise,
                extraNote = trimNote,
                fadeSec = fadeInOutSec
            )
            onProgress(AudioProgressUpdate(1f, "Done", (totalElapsed / 1000L).toInt(), 0))

            AudioJobResult(
                savedUris = listOf(outUri),
                savedNames = listOf(finalName),
                totalOriginalBytes = totalOrig,
                totalOutputBytes = outBytes,
                mimeType = format.mimeType,
                savedFolderLabel = "Music/MinabVideoCompressor",
                appliedSpecSummary = spec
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
        val prefsRepo = PreferencesAndHistoryRepository(context)
        val effBitrate = if (keepOriginalCodec) clip.bitrateKbps.coerceAtLeast(16) else bitrateKbps.coerceIn(16, 320)
        val estTotalBytesForSplit = if (keepOriginalCodec) {
            clip.sizeBytes
        } else {
            estimateAudioOutputBytes(
                durationMs = clip.durationMs,
                bitrateKbps = bitrateKbps,
                format = outputFormat,
                sourceBytes = clip.sizeBytes,
                sampleRateHz = clip.sampleRateHz,
                channels = clip.channels
            )
        }
        val segments = computeAudioSplitSegments(
            totalDurationSec = (clip.durationMs / 1000f).coerceAtLeast(2f),
            mode = mode,
            partsCount = partsCount,
            chunkDurationSec = chunkDurationSec,
            maxSizeMb = maxSizeMb,
            effectiveBitrateKbps = effBitrate,
            sourceBytes = estTotalBytesForSplit
        )
        val staged = stageUriToCache(clip.uri, clip.displayName, "m4a")
        val saved = mutableListOf<Uri>()
        val savedNames = mutableListOf<String>()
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

        // Allocate ONE shared sequence base for all parts of this split job (B07)
        val jobSeq = prefsRepo.consumeNextOpSeq("split")
        val sharedBase = MediaStoreOutputManager.formatSequentialName(clip.displayName, jobSeq, "split")

        try {
            val totalSegs = segments.size.coerceAtLeast(1)
            segments.forEachIndexed { idx, seg ->
                val tempOut = File(context.cacheDir, "minab_split_${System.currentTimeMillis()}_${seg.index}.$targetExt")
                val partStartMs = System.currentTimeMillis()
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
                        stageStartMs = partStartMs,
                        baseOffset = idx.toFloat() / totalSegs,
                        scale = 1f / totalSegs,
                        remainingStages = totalSegs - idx - 1,
                        label = "Part ${seg.index}/$totalSegs",
                        onProgress = onProgress,
                        errPrefix = "Audio split failed on part ${seg.index}"
                    )
                    val partBytes = tempOut.length()
                    totalOut += partBytes
                    val partLabel = if (totalSegs >= 10) String.format(Locale.US, "%02d", seg.index) else "${seg.index}"
                    val partBaseName = "${sharedBase}_part$partLabel"
                    val uri = outputManager.saveCustomFile(
                        tempFile = tempOut,
                        displayNameBase = clip.displayName,
                        ext = targetExt,
                        mimeType = targetMime,
                        targetDir = MediaStoreOutputManager.MediaTargetDir.MUSIC,
                        customFileName = partBaseName
                    )
                    val finalPartName = "$partBaseName.$targetExt"
                    saved.add(uri)
                    savedNames.add(finalPartName)
                    runCatching {
                        prefsRepo.addCompressionRecord(
                            CompressionRecord(
                                id = UUID.randomUUID().toString(),
                                fileName = finalPartName,
                                sourceUriString = clip.uri.toString(),
                                outputUriString = uri.toString(),
                                originalBytes = clip.sizeBytes / totalSegs,
                                compressedBytes = partBytes,
                                engine = CompressionEngine.SOFTWARE_FFMPEG,
                                codec = VideoCodec.H264,
                                resolutionLabel = "Part ${seg.index}/$totalSegs",
                                elapsedMs = (System.currentTimeMillis() - partStartMs).coerceAtLeast(1L),
                                timestampMs = System.currentTimeMillis(),
                                outputContainer = OutputContainer.MP4,
                                outputMimeType = targetMime,
                                outputMode = OutputMode.EXTRACT_AUDIO_MP3,
                                disableSplitCompare = true,
                                sourceBitrateKbps = clip.bitrateKbps,
                                outputBitrateKbps = if (keepOriginalCodec) clip.bitrateKbps else bitrateKbps,
                                sourceAudioKbps = clip.bitrateKbps,
                                outputAudioKbps = if (keepOriginalCodec) clip.bitrateKbps else bitrateKbps,
                                durationMs = (seg.durationSec * 1000f).toLong().coerceAtLeast(0L)
                            )
                        )
                    }
                } finally {
                    runCatching { tempOut.delete() }
                }
            }
            val totalElapsed = ((System.currentTimeMillis() - jobStartMs) / 1000L).toInt()
            val codecLabel = if (keepOriginalCodec) "${targetExt.uppercase(Locale.US)} (copy)" else "${outputFormat.label} · ${bitrateKbps} kbps"
            onProgress(AudioProgressUpdate(1f, "${segments.size} parts", totalElapsed, 0))
            AudioJobResult(
                savedUris = saved,
                savedNames = savedNames,
                totalOriginalBytes = clip.sizeBytes,
                totalOutputBytes = totalOut,
                mimeType = targetMime,
                savedFolderLabel = "Music/MinabVideoCompressor",
                appliedSpecSummary = "${segments.size} parts · $codecLabel · $sharedBase"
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
        quality: AudioVideoQuality = AudioVideoQuality.BALANCED,
        onProgress: (AudioProgressUpdate) -> Unit
    ): AudioJobResult = withContext(Dispatchers.IO) {
        val outputManager = MediaStoreOutputManager(context)
        val prefsRepo = PreferencesAndHistoryRepository(context)
        val stagedAudio = stageUriToCache(audioClip.uri, audioClip.displayName, "m4a")
        val stagedImage = stageUriToCache(imageUri, "cover.jpg", "jpg")
        val composedCover = File(context.cacheDir, "minab_a2v_cov_${System.currentTimeMillis()}.jpg")
        val tempOut = File(context.cacheDir, "minab_a2v_${System.currentTimeMillis()}.mp4")
        val jobStartMs = System.currentTimeMillis()

        val shortSide = quality.maxShortSide
        val (outW, outH) = when (aspectPreset) {
            AspectCropPreset.R9_16 -> if (shortSide <= 480) 480 to 856 else 720 to 1280
            AspectCropPreset.R1_1 -> shortSide to shortSide
            AspectCropPreset.R4_5 -> if (shortSide <= 480) 480 to 600 else 720 to 900
            else -> if (shortSide <= 480) 856 to 480 else 1280 to 720
        }

        val canCopyAudio = (audioClip.codec.equals("aac", true) || audioClip.codec.equals("mp3", true)) &&
            audioClip.bitrateKbps in 16..(quality.audioMaxKbps + 16)
        val targetAudioKbps = min(audioClip.bitrateKbps.coerceAtLeast(64), quality.audioMaxKbps)
        val audioArgs = if (canCopyAudio) {
            listOf("-c:a", "copy")
        } else {
            listOf("-c:a", "aac", "-b:a", "${targetAudioKbps}k")
        }

        try {
            onProgress(AudioProgressUpdate(0.02f, audioClip.displayName, 0, 0))
            // Pre-composite blurred backdrop + fitted foreground ONCE on CPU (avoids thousands of slow FFmpeg boxblur frames)
            val coverSource = if (visualStyle != AudioVisualStyle.KEN_BURNS_ZOOM &&
                composeAudioCoverBackdrop(stagedImage, composedCover, outW, outH)
            ) {
                composedCover
            } else {
                stagedImage
            }

            val args = mutableListOf("-y")
            when (visualStyle) {
                AudioVisualStyle.STATIC_COVER -> {
                    val vCap = min(quality.maxVideoKbps, 220)
                    args.addAll(
                        listOf(
                            "-loop", "1", "-framerate", "2",
                            "-i", coverSource.absolutePath,
                            "-i", stagedAudio.absolutePath,
                            "-vf", "format=yuv420p",
                            "-c:v", "libx264", "-tune", "stillimage",
                            "-crf", quality.crf.toString(), "-preset", "veryfast",
                            "-maxrate", "${vCap}k", "-bufsize", "${vCap * 2}k"
                        )
                    )
                    args.addAll(audioArgs)
                    args.addAll(listOf("-shortest", "-movflags", "+faststart", tempOut.absolutePath))
                }
                AudioVisualStyle.KEN_BURNS_ZOOM -> {
                    val zw = ((outW * 1.25f).roundToInt() / 2) * 2
                    val zh = ((outH * 1.25f).roundToInt() / 2) * 2
                    val vCap = quality.maxVideoKbps
                    args.addAll(
                        listOf(
                            "-loop", "1", "-framerate", quality.fps.toString(),
                            "-i", stagedImage.absolutePath,
                            "-i", stagedAudio.absolutePath,
                            "-vf", "scale=$zw:$zh:force_original_aspect_ratio=increase,crop=$zw:$zh,zoompan=z='min(zoom+0.0005,1.18)':d=1:x='iw/2-(iw/zoom/2)':y='ih/2-(ih/zoom/2)':s=${outW}x${outH}:fps=${quality.fps},format=yuv420p",
                            "-c:v", "libx264", "-preset", "veryfast", "-crf", quality.crf.toString(),
                            "-maxrate", "${vCap}k", "-bufsize", "${vCap * 2}k"
                        )
                    )
                    args.addAll(audioArgs)
                    args.addAll(listOf("-shortest", "-movflags", "+faststart", tempOut.absolutePath))
                }
                AudioVisualStyle.LIVE_WAVEFORM -> {
                    val waveH = (outH * 0.12f).roundToInt().coerceIn(80, 140).let { (it / 2) * 2 }
                    val waveY = (outH - waveH - (outH * 0.04f).roundToInt()).coerceAtLeast(0)
                    val vCap = quality.maxVideoKbps
                    val fc = "[1:a]showwaves=s=${outW}x${waveH}:mode=cline:colors=white@0.88:rate=${quality.fps}[wave];" +
                        "[0:v][wave]overlay=0:$waveY,format=yuv420p[vout]"
                    args.addAll(
                        listOf(
                            "-loop", "1", "-framerate", quality.fps.toString(),
                            "-i", coverSource.absolutePath,
                            "-i", stagedAudio.absolutePath,
                            "-filter_complex", fc,
                            "-map", "[vout]", "-map", "1:a",
                            "-c:v", "libx264", "-preset", "veryfast", "-crf", quality.crf.toString(),
                            "-maxrate", "${vCap}k", "-bufsize", "${vCap * 2}k"
                        )
                    )
                    args.addAll(audioArgs)
                    args.addAll(listOf("-shortest", "-movflags", "+faststart", tempOut.absolutePath))
                }
            }

            val encodeStartMs = System.currentTimeMillis()
            runFfmpegAsync(
                args = args,
                targetDurationMs = audioClip.durationMs.coerceAtLeast(1000L),
                jobStartMs = jobStartMs,
                stageStartMs = encodeStartMs,
                baseOffset = 0.02f,
                scale = 0.96f,
                remainingStages = 0,
                label = audioClip.displayName,
                onProgress = onProgress,
                errPrefix = "Audio + Image video creation failed"
            )

            val outBytes = tempOut.length()
            val seq = prefsRepo.consumeNextOpSeq("slideshow")
            val outBaseName = MediaStoreOutputManager.formatSequentialName(audioClip.displayName, seq, "slideshow")
            val outUri = outputManager.saveCustomFile(
                tempFile = tempOut,
                displayNameBase = audioClip.displayName,
                ext = "mp4",
                mimeType = "video/mp4",
                targetDir = MediaStoreOutputManager.MediaTargetDir.MOVIES,
                customFileName = outBaseName
            )
            val finalName = "$outBaseName.mp4"
            val totalElapsed = System.currentTimeMillis() - jobStartMs
            runCatching {
                prefsRepo.addCompressionRecord(
                    CompressionRecord(
                        id = UUID.randomUUID().toString(),
                        fileName = finalName,
                        sourceUriString = audioClip.uri.toString(),
                        outputUriString = outUri.toString(),
                        originalBytes = audioClip.sizeBytes,
                        compressedBytes = outBytes,
                        engine = CompressionEngine.SOFTWARE_FFMPEG,
                        codec = VideoCodec.H264,
                        resolutionLabel = "${outW}×${outH}",
                        elapsedMs = totalElapsed.coerceAtLeast(1L),
                        timestampMs = System.currentTimeMillis(),
                        outputContainer = OutputContainer.MP4,
                        outputMimeType = "video/mp4",
                        outputMode = OutputMode.COMPRESS_VIDEO,
                        disableSplitCompare = true,
                        sourceAudioKbps = audioClip.bitrateKbps,
                        outputAudioKbps = targetAudioKbps,
                        durationMs = audioClip.durationMs,
                        outputBitrateKbps = if (audioClip.durationMs > 500L) ((outBytes * 8.0) / audioClip.durationMs.toDouble()).toInt() else 0
                    )
                )
            }
            val styleLabel = when (visualStyle) {
                AudioVisualStyle.STATIC_COVER -> "Static"
                AudioVisualStyle.KEN_BURNS_ZOOM -> "Zoom"
                AudioVisualStyle.LIVE_WAVEFORM -> "Waveform"
            }
            val audioLabel = if (canCopyAudio) "Audio Copy" else "AAC ${targetAudioKbps}k"
            val spec = "MP4 · ${outW}×${outH} · ${quality.label} · ${if (visualStyle == AudioVisualStyle.STATIC_COVER) 2 else quality.fps} fps · $styleLabel · $audioLabel"
            onProgress(AudioProgressUpdate(1f, "Done", (totalElapsed / 1000L).toInt(), 0))

            AudioJobResult(
                savedUris = listOf(outUri),
                savedNames = listOf(finalName),
                totalOriginalBytes = audioClip.sizeBytes,
                totalOutputBytes = outBytes,
                mimeType = "video/mp4",
                savedFolderLabel = "Movies/MinabVideoCompressor",
                appliedSpecSummary = spec
            )
        } finally {
            runCatching { stagedAudio.delete() }
            runCatching { stagedImage.delete() }
            runCatching { composedCover.delete() }
            runCatching { tempOut.delete() }
        }
    }

    private fun composeAudioCoverBackdrop(srcFile: File, outFile: File, outW: Int, outH: Int): Boolean {
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(srcFile.absolutePath, bounds)
            var sample = 1
            val maxSide = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
            while (maxSide / sample > 1600) sample *= 2
            val decoded = BitmapFactory.decodeFile(
                srcFile.absolutePath,
                BitmapFactory.Options().apply { inSampleSize = sample }
            ) ?: return false
            val target = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(target)
            val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
            try {
                // Ultra-fast smooth blurred backdrop via downscale -> upscale
                val tinyW = (outW / 24).coerceAtLeast(12)
                val tinyH = (outH / 24).coerceAtLeast(12)
                val bgRatio = maxOf(outW.toFloat() / decoded.width, outH.toFloat() / decoded.height)
                val bgW = (decoded.width * bgRatio).roundToInt()
                val bgH = (decoded.height * bgRatio).roundToInt()
                val bgX = (outW - bgW) / 2
                val bgY = (outH - bgH) / 2
                val croppedBg = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
                Canvas(croppedBg).drawBitmap(decoded, null, Rect(bgX, bgY, bgX + bgW, bgY + bgH), paint)
                val tiny = Bitmap.createScaledBitmap(croppedBg, tinyW, tinyH, true)
                val blurred = Bitmap.createScaledBitmap(tiny, outW, outH, true)
                canvas.drawBitmap(blurred, 0f, 0f, paint)
                canvas.drawColor(0x38000000)
                croppedBg.recycle()
                tiny.recycle()
                blurred.recycle()

                // Aspect-fitted sharp cover foreground centered cleanly
                val fgRatio = min(outW.toFloat() / decoded.width, outH.toFloat() / decoded.height)
                val fgW = (decoded.width * fgRatio).roundToInt()
                val fgH = (decoded.height * fgRatio).roundToInt()
                val fgX = (outW - fgW) / 2
                val fgY = (outH - fgH) / 2
                canvas.drawBitmap(decoded, null, Rect(fgX, fgY, fgX + fgW, fgY + fgH), paint)

                outFile.outputStream().use { fos ->
                    target.compress(Bitmap.CompressFormat.JPEG, 90, fos)
                }
                true
            } finally {
                decoded.recycle()
                target.recycle()
            }
        }.getOrDefault(false)
    }

    private suspend fun runFfmpegAsync(
        args: List<String>,
        targetDurationMs: Long,
        jobStartMs: Long,
        stageStartMs: Long = jobStartMs,
        baseOffset: Float,
        scale: Float,
        remainingStages: Int = 0,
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
                    val totalElapsedSec = ((now - jobStartMs) / 1000f).coerceAtLeast(0.5f)
                    val stageElapsedSec = ((now - stageStartMs) / 1000f).coerceAtLeast(0.5f)
                    // Estimate ETA strictly from measured encoding rate (never divide by artificial baseOffset!)
                    val eta = if (localFrac >= 0.025f && stageElapsedSec >= 2.5f) {
                        val estStageTotal = stageElapsedSec / localFrac
                        val remainingCurrent = (estStageTotal - stageElapsedSec).coerceAtLeast(0f)
                        (remainingCurrent + remainingStages * estStageTotal).roundToInt().coerceAtLeast(1)
                    } else 0
                    onProgress(AudioProgressUpdate(overall, label, totalElapsedSec.roundToInt(), eta))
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
        ): Long = estimateAudioOutputBytes(
            durationMs = durationMs,
            bitrateKbps = bitrateKbps,
            format = if (lossless) AudioOutputFormat.FLAC else AudioOutputFormat.MP3,
            sourceBytes = sourceBytes,
            sampleRateHz = 44100,
            channels = 2
        )

        fun estimateAudioOutputBytes(
            durationMs: Long,
            bitrateKbps: Int,
            format: AudioOutputFormat,
            sourceBytes: Long,
            sampleRateHz: Int = 44100,
            channels: Int = 2
        ): Long {
            val sec = (durationMs / 1000.0).coerceAtLeast(1.0)
            return when (format) {
                AudioOutputFormat.WAV -> {
                    val sr = sampleRateHz.coerceIn(8000, 96000).toLong()
                    val ch = channels.coerceIn(1, 2).toLong()
                    (sr * ch * 2L * sec).toLong().coerceAtLeast(1024L) + 44L
                }
                AudioOutputFormat.FLAC -> {
                    val sr = sampleRateHz.coerceIn(8000, 96000).toLong()
                    val ch = channels.coerceIn(1, 2).toLong()
                    val pcmBytes = sr * ch * 2.0 * sec
                    (pcmBytes * 0.58).toLong().coerceAtLeast(1024L)
                }
                else -> {
                    ((bitrateKbps.coerceIn(16, 320) * 1000.0 / 8.0) * sec * 1.02)
                        .toLong()
                        .coerceAtLeast(1024L)
                }
            }
        }

        fun estimateAudioVideoOutputBytes(
            durationMs: Long,
            audioBitrateKbps: Int,
            visualStyle: AudioVisualStyle,
            quality: AudioVideoQuality
        ): Long {
            val sec = (durationMs / 1000.0).coerceAtLeast(1.0)
            val estVideoKbps = when (visualStyle) {
                AudioVisualStyle.STATIC_COVER -> min(quality.maxVideoKbps, 160) * 0.55
                AudioVisualStyle.LIVE_WAVEFORM -> quality.maxVideoKbps * 0.65
                AudioVisualStyle.KEN_BURNS_ZOOM -> quality.maxVideoKbps * 0.75
            }
            val effAudioKbps = min(audioBitrateKbps.coerceAtLeast(48), quality.audioMaxKbps)
            val totalKbps = estVideoKbps + effAudioKbps
            return ((totalKbps * 1000.0 / 8.0) * sec * 1.03).toLong().coerceAtLeast(16 * 1024L)
        }

        private fun buildAudioSpecSummary(
            format: AudioOutputFormat,
            bitrateKbps: Int,
            sampleRateHz: Int,
            channelLabel: String,
            speedMultiplier: Float,
            boostDb: Float,
            normalize: Boolean,
            denoise: Boolean,
            extraNote: String? = null,
            fadeSec: Float = 0f
        ): String = buildList {
            add(format.label)
            if (!format.lossless) add("${bitrateKbps} kbps")
            add(String.format(Locale.US, "%.1f kHz", sampleRateHz / 1000f))
            add(channelLabel)
            if (abs(speedMultiplier - 1f) >= 0.02f) add(String.format(Locale.US, "%.2f×", speedMultiplier))
            if (abs(boostDb) >= 0.5f) add(String.format(Locale.US, "%+.0f dB", boostDb))
            if (normalize) add("Normalized")
            if (denoise) add("Denoised")
            if (fadeSec > 0.1f) add(String.format(Locale.US, "Fade %.1fs", fadeSec))
            if (!extraNote.isNullOrBlank()) add(extraNote)
        }.joinToString(" · ")

        fun computeAudioSplitSegments(
            totalDurationSec: Float,
            mode: AudioSplitMode,
            partsCount: Int = 3,
            chunkDurationSec: Int = 60,
            maxSizeMb: Float = 5f,
            effectiveBitrateKbps: Int = 128,
            sourceBytes: Long = 0L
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
                    val totalEstBytes = if (sourceBytes > 0L) {
                        sourceBytes.toDouble()
                    } else {
                        (effectiveBitrateKbps.coerceAtLeast(16) * 1000.0 / 8.0) * total.toDouble()
                    }
                    val targetCapBytes = maxSizeMb.coerceAtLeast(0.5f).toDouble() * 1024.0 * 1024.0
                    val nParts = ceil(totalEstBytes / targetCapBytes).toInt().coerceIn(1, 50)
                    val segDur = total / nParts
                    (0 until nParts).map { i ->
                        val start = i * segDur
                        val dur = if (i == nParts - 1) (total - start).coerceAtLeast(0.5f) else segDur
                        AudioSplitSegment(index = i + 1, startSec = start, durationSec = dur)
                    }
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
