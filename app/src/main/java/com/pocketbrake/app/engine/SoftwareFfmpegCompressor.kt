package com.pocketbrake.app.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import androidx.core.content.res.ResourcesCompat
import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.FFmpegKitConfig
import com.arthenica.ffmpegkit.FFmpegSession
import com.arthenica.ffmpegkit.ReturnCode
import com.pocketbrake.app.R
import com.pocketbrake.app.data.AppBugLogger
import com.pocketbrake.app.model.AudioMode
import com.pocketbrake.app.model.CompressionConfig
import com.pocketbrake.app.model.CompressionPreset
import com.pocketbrake.app.model.MergeLayout
import com.pocketbrake.app.model.OutputContainer
import com.pocketbrake.app.model.OutputMode
import com.pocketbrake.app.model.SubtitleMode
import com.pocketbrake.app.model.VideoCodec
import com.pocketbrake.app.model.VideoInfo
import com.pocketbrake.app.model.WatermarkFont
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.concurrent.atomic.AtomicReference
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class SoftwareFfmpegCompressor(private val context: Context) {

    data class EncodeUpdate(
        val progress: Float,
        val writtenBytes: Long,
        val fps: Float,
        val speed: Float
    )

    private sealed interface ResolvedInput {
        data class DirectPath(
            val path: String,
            val tempFile: File?,
            val modeLabel: String
        ) : ResolvedInput

        data class SafSupplier(
            val openFresh: () -> String?
        ) : ResolvedInput
    }

    private val activeSession = AtomicReference<FFmpegSession?>(null)

    @Volatile
    private var cachedUseAomForAv1: Boolean? = null

    @Volatile
    private var cachedVidstabSupported: Boolean? = null

    suspend fun encode(
        video: VideoInfo,
        config: CompressionConfig,
        outputFile: File,
        preview5s: Boolean = false,
        maxThreads: Int? = null,
        onUpdate: (EncodeUpdate) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val uri = requireNotNull(video.uri) { "Missing video Uri" }
        val resolved = stageOrResolveInput(uri, video)
        val tempCopy = (resolved as? ResolvedInput.DirectPath)?.tempFile
        val inputMode = when (resolved) {
            is ResolvedInput.DirectPath -> resolved.modeLabel
            is ResolvedInput.SafSupplier -> "saf_fresh"
        }

        val watermarkFile = prepareWatermarkPng(config)
        val srtFile = prepareExternalSrt(config)
        val customAudioFile = prepareCustomAudio(config)
        val passPrefix = File(context.cacheDir, "minab_pass_${System.currentTimeMillis()}").absolutePath
        var vidstabTrfFile: File? = null

        try {
            val useAom = if (config.codec == VideoCodec.AV1) detectShouldUseAom() else false

            val shouldAutoCrop = config.autoCrop &&
                !preview5s &&
                config.outputMode == OutputMode.COMPRESS_VIDEO &&
                config.aspectCrop.ratio == null &&
                !config.freeformCrop.isActive

            val detectedCrop = if (shouldAutoCrop) {
                val cropInput = when (resolved) {
                    is ResolvedInput.DirectPath -> resolved.path
                    is ResolvedInput.SafSupplier -> resolved.openFresh()
                }
                if (!cropInput.isNullOrBlank()) {
                    runCatching { probeAutoCrop(cropInput, video) }
                        .onFailure { t ->
                            AppBugLogger.logWarn(
                                "FFMPEG_CROP",
                                "Auto-crop probe failed for ${video.displayName}; continuing without crop",
                                "${t.javaClass.simpleName}: ${t.message}\n${t.stackTraceToString().take(1200)}"
                            )
                        }
                        .getOrNull()
                } else {
                    null
                }
            } else {
                null
            }

            val targetDurationMs = if (preview5s) {
                5000f
            } else {
                HandBrakeCommandBuilder.effectiveDurationSec(
                    video.durationMs,
                    config.trimStartMs,
                    config.trimEndMs,
                    if (config.outputMode == OutputMode.COMPRESS_VIDEO || config.outputMode == OutputMode.EXTRACT_AUDIO_MP3 || config.outputMode == OutputMode.EXTRACT_AUDIO_M4A) config.speedMultiplier else 1f,
                    cutMiddle = config.cutMiddle,
                    cutRanges = config.cutRanges
                ) * 1000f
            }.coerceAtLeast(1000f)

            val runStabilize = !preview5s &&
                config.outputMode == OutputMode.COMPRESS_VIDEO &&
                config.stabilizeVideo
            val vidstabTransformPath: String? = if (runStabilize) {
                if (detectVidstabSupported()) {
                    val trf = File(context.cacheDir, "minab_stab_${System.currentTimeMillis()}.trf")
                    vidstabTrfFile = trf
                    val stabIn = openInputPath(resolved)
                    val stabArgs = listOf(
                        "-y", "-i", stabIn,
                        "-vf", "vidstabdetect=shakiness=5:accuracy=10:result='${trf.absolutePath.replace("'", "\\'")}'",
                        "-f", "null", "/dev/null"
                    )
                    executeFfmpegSession(
                        args = stabArgs,
                        video = video,
                        inputMode = "$inputMode(vidstab_p1)",
                        preview5s = false,
                        containerLabel = config.container.label,
                        targetDurationMs = targetDurationMs,
                        outputFileForSize = null,
                        requireNonEmptyOutput = false,
                        onProgress = { upd ->
                            onUpdate(upd.copy(progress = (upd.progress * 0.35f).coerceIn(0f, 0.35f)))
                        }
                    )
                    if (trf.exists() && trf.length() > 0L) trf.absolutePath else "DESHAKE_FALLBACK"
                } else {
                    "DESHAKE_FALLBACK"
                }
            } else {
                null
            }
            val baseProgressOffset = if (runStabilize && vidstabTransformPath != "DESHAKE_FALLBACK") 0.35f else 0f
            val mainProgressScale = 1f - baseProgressOffset

            val isLosslessDeleteMiddle = !preview5s &&
                config.outputMode == OutputMode.LOSSLESS_TRIM &&
                !config.trimForceReencode &&
                config.cutMiddle
            if (isLosslessDeleteMiddle) {
                val normCuts = HandBrakeCommandBuilder.normalizeCutRanges(
                    video.durationMs, config.cutRanges, config.trimStartMs, config.trimEndMs
                )
                if (normCuts.isNotEmpty()) {
                    val keptSegs = HandBrakeCommandBuilder.computeKeptSegments(video.durationMs, normCuts)
                    val ext = HandBrakeCommandBuilder.outputExtension(config)
                    val ts = System.currentTimeMillis()
                    val segFiles = mutableListOf<File>()
                    var cutConcatFile: File? = null
                    val losslessOk = try {
                        keptSegs.forEachIndexed { i, (sMs, eMs) ->
                            currentCoroutineContext().ensureActive()
                            val segFile = File(context.cacheDir, "minab_seg_${ts}_$i.$ext")
                            segFiles.add(segFile)
                            val segIn = openInputPath(resolved)
                            val sSec = String.format(Locale.US, "%.3f", sMs / 1000f)
                            val eSec = String.format(Locale.US, "%.3f", eMs / 1000f)
                            val segArgs = mutableListOf("-y", "-ss", sSec, "-to", eSec, "-i", segIn, "-map", "0:v:0")
                            if (config.audioMode != AudioMode.MUTE) {
                                segArgs.add("-map")
                                segArgs.add("0:a:${config.audioTrackIndex.coerceAtLeast(0)}?")
                            } else {
                                segArgs.add("-an")
                            }
                            segArgs.add("-c")
                            segArgs.add("copy")
                            segArgs.add("-avoid_negative_ts")
                            segArgs.add("make_zero")
                            if (config.stripMetadata) {
                                segArgs.add("-map_metadata")
                                segArgs.add("-1")
                            }
                            segArgs.add(segFile.absolutePath)
                            val segBase = i.toFloat() / (keptSegs.size + 1).toFloat()
                            val segSpan = 1f / (keptSegs.size + 1).toFloat()
                            executeFfmpegSession(
                                args = segArgs,
                                video = video,
                                inputMode = "${inputMode}(lossless_seg_$i)",
                                preview5s = false,
                                containerLabel = config.container.label,
                                targetDurationMs = (eMs - sMs).coerceAtLeast(500L).toFloat(),
                                outputFileForSize = segFile,
                                requireNonEmptyOutput = true,
                                onProgress = { upd ->
                                    onUpdate(upd.copy(progress = (segBase + upd.progress * segSpan).coerceIn(0f, 0.90f)))
                                }
                            )
                        }
                        if (segFiles.size == 1) {
                            segFiles.first().copyTo(outputFile, overwrite = true)
                        } else {
                            val listFile = File(context.cacheDir, "minab_cut_concat_$ts.txt")
                            cutConcatFile = listFile
                            listFile.writeText(
                                segFiles.joinToString("\n") { f ->
                                    val p = f.absolutePath.replace("'", "'\\''")
                                    "file '$p'"
                                }
                            )
                            val concatArgs = mutableListOf("-y", "-f", "concat", "-safe", "0", "-i", listFile.absolutePath, "-c", "copy")
                            if (config.fastStart && (config.container == OutputContainer.MP4 || config.container == OutputContainer.MOV)) {
                                concatArgs.add("-movflags")
                                concatArgs.add("+faststart")
                            }
                            concatArgs.add(outputFile.absolutePath)
                            executeFfmpegSession(
                                args = concatArgs,
                                video = video,
                                inputMode = "${inputMode}(lossless_cut_concat)",
                                preview5s = false,
                                containerLabel = config.container.label,
                                targetDurationMs = targetDurationMs,
                                outputFileForSize = outputFile,
                                requireNonEmptyOutput = true,
                                onProgress = { upd ->
                                    onUpdate(upd.copy(progress = (0.85f + upd.progress * 0.14f).coerceIn(0.85f, 0.99f)))
                                }
                            )
                        }
                        outputFile.exists() && outputFile.length() > 0L
                    } catch (t: Throwable) {
                        if (t is CancellationException || t is CompressionCancelledException) throw t
                        runCatching { outputFile.delete() }
                        AppBugLogger.logWarn(
                            "LOSSLESS_CUT_FALLBACK",
                            "Lossless Delete Middle failed for ${video.displayName}; falling back to re-encode",
                            "${t.javaClass.simpleName}: ${t.message}"
                        )
                        false
                    } finally {
                        segFiles.forEach { runCatching { it.delete() } }
                        runCatching { cutConcatFile?.delete() }
                    }
                    if (losslessOk) return@withContext outputFile
                }
            }

            val runTwoPass = !preview5s &&
                config.outputMode == OutputMode.COMPRESS_VIDEO &&
                config.twoPass &&
                config.preset == CompressionPreset.TARGET_SIZE &&
                config.container != OutputContainer.WEBM

            if (runTwoPass) {
                val pass1Input = openInputPath(resolved)
                val pass1Args = HandBrakeCommandBuilder.buildFfmpegArguments(
                    inputPath = pass1Input,
                    outputPath = "/dev/null",
                    video = video,
                    config = config,
                    preview5s = false,
                    detectedCrop = detectedCrop,
                    maxThreads = maxThreads,
                    useAomForAv1 = useAom,
                    passNumber = 1,
                    passLogPrefix = passPrefix,
                    watermarkPngPath = null,
                    externalSrtPath = null,
                    customAudioPath = null,
                    vidstabTransformPath = vidstabTransformPath
                )
                executeFfmpegSession(
                    args = pass1Args,
                    video = video,
                    inputMode = "$inputMode(pass1)",
                    preview5s = false,
                    containerLabel = config.container.label,
                    targetDurationMs = targetDurationMs,
                    outputFileForSize = null,
                    requireNonEmptyOutput = false,
                    onProgress = { upd ->
                        onUpdate(upd.copy(progress = (baseProgressOffset + upd.progress * 0.45f * mainProgressScale).coerceIn(0f, 0.99f)))
                    }
                )

                val pass2Input = openInputPath(resolved)
                val pass2Args = HandBrakeCommandBuilder.buildFfmpegArguments(
                    inputPath = pass2Input,
                    outputPath = outputFile.absolutePath,
                    video = video,
                    config = config,
                    preview5s = false,
                    detectedCrop = detectedCrop,
                    maxThreads = maxThreads,
                    useAomForAv1 = useAom,
                    passNumber = 2,
                    passLogPrefix = passPrefix,
                    watermarkPngPath = watermarkFile?.absolutePath,
                    externalSrtPath = srtFile?.absolutePath,
                    customAudioPath = customAudioFile?.absolutePath,
                    vidstabTransformPath = vidstabTransformPath
                )
                executeFfmpegSession(
                    args = pass2Args,
                    video = video,
                    inputMode = "$inputMode(pass2)",
                    preview5s = false,
                    containerLabel = config.container.label,
                    targetDurationMs = targetDurationMs,
                    outputFileForSize = outputFile,
                    requireNonEmptyOutput = true,
                    onProgress = { upd ->
                        onUpdate(upd.copy(progress = (baseProgressOffset + (0.45f + upd.progress * 0.54f) * mainProgressScale).coerceIn(0f, 0.99f)))
                    }
                )
            } else {
                val encodeInputPath = openInputPath(resolved)
                val args = HandBrakeCommandBuilder.buildFfmpegArguments(
                    inputPath = encodeInputPath,
                    outputPath = outputFile.absolutePath,
                    video = video,
                    config = config,
                    preview5s = preview5s,
                    detectedCrop = detectedCrop,
                    maxThreads = maxThreads,
                    useAomForAv1 = useAom,
                    passNumber = null,
                    passLogPrefix = null,
                    watermarkPngPath = if (preview5s) null else watermarkFile?.absolutePath,
                    externalSrtPath = if (preview5s) null else srtFile?.absolutePath,
                    customAudioPath = if (preview5s) null else customAudioFile?.absolutePath,
                    vidstabTransformPath = vidstabTransformPath
                )
                executeFfmpegSession(
                    args = args,
                    video = video,
                    inputMode = inputMode,
                    preview5s = preview5s,
                    containerLabel = config.container.label,
                    targetDurationMs = targetDurationMs,
                    outputFileForSize = outputFile,
                    requireNonEmptyOutput = true,
                    onProgress = { upd ->
                        onUpdate(upd.copy(progress = (baseProgressOffset + upd.progress * mainProgressScale).coerceIn(0f, 0.99f)))
                    }
                )
            }

            outputFile
        } finally {
            runCatching { tempCopy?.delete() }
            runCatching { watermarkFile?.delete() }
            runCatching { srtFile?.delete() }
            runCatching { customAudioFile?.delete() }
            runCatching { vidstabTrfFile?.delete() }
            runCatching {
                context.cacheDir.listFiles { f -> f.name.startsWith("minab_pass_") || f.name.startsWith("minab_stab_") }?.forEach { it.delete() }
            }
        }
    }

    private fun clipEffectiveVolume(config: CompressionConfig, index: Int): Float {
        if (index in config.mergeMutedClipIndices) return 0f
        return (config.mergeClipVolumes[index] ?: 1.0f).coerceIn(0f, 1.5f)
    }

    suspend fun mergeVideos(
        videos: List<VideoInfo>,
        config: CompressionConfig,
        outputFile: File,
        maxThreads: Int? = null,
        onUpdate: (EncodeUpdate) -> Unit
    ): File = withContext(Dispatchers.IO) {
        if (videos.size < 2) {
            return@withContext encode(videos.first(), config, outputFile, false, maxThreads, onUpdate)
        }

        val resolvedList = mutableListOf<ResolvedInput>()
        val tempFiles = mutableListOf<File>()
        var concatListFile: File? = null
        try {
            videos.forEach { v ->
                val uri = requireNotNull(v.uri) { "Missing URI for merge item ${v.displayName}" }
                val res = stageOrResolveInput(uri, v)
                resolvedList.add(res)
                if (res is ResolvedInput.DirectPath && res.tempFile != null) {
                    tempFiles.add(res.tempFile)
                }
            }

            val first = videos.first()
            val totalDurMs = if (config.mergeLayout == MergeLayout.SIDE_BY_SIDE || config.mergeLayout == MergeLayout.TOP_BOTTOM) {
                videos.maxOf { it.durationMs.coerceAtLeast(1000L) }.toFloat().coerceAtLeast(1000f)
            } else {
                videos.sumOf { it.durationMs.coerceAtLeast(1000L) }.toFloat().coerceAtLeast(1000f)
            }

            // Item #9: True instant lossless stream-copy merge when clips match and optional compression is OFF
            if (HandBrakeCommandBuilder.canLosslessConcatMerge(videos, config) &&
                resolvedList.all { it is ResolvedInput.DirectPath }
            ) {
                val listFile = File(context.cacheDir, "minab_concat_${System.currentTimeMillis()}.txt")
                concatListFile = listFile
                listFile.writeText(
                    resolvedList.joinToString("\n") { res ->
                        val p = (res as ResolvedInput.DirectPath).path.replace("'", "'\\''")
                        "file '$p'"
                    }
                )
                val copyArgs = mutableListOf("-y", "-f", "concat", "-safe", "0", "-i", listFile.absolutePath, "-c", "copy")
                if (config.fastStart && config.container != OutputContainer.MKV) {
                    copyArgs.add("-movflags")
                    copyArgs.add("+faststart")
                }
                copyArgs.add(outputFile.absolutePath)
                val copyOk = runCatching {
                    executeFfmpegSession(
                        args = copyArgs,
                        video = first,
                        inputMode = "merge_lossless_${videos.size}",
                        preview5s = false,
                        containerLabel = config.container.label,
                        targetDurationMs = totalDurMs,
                        outputFileForSize = outputFile,
                        requireNonEmptyOutput = true,
                        onProgress = onUpdate
                    )
                }.onFailure { t ->
                    if (t is CancellationException || t is CompressionCancelledException) throw t
                    runCatching { outputFile.delete() }
                    AppBugLogger.logWarn(
                        "MERGE_FALLBACK",
                        "Lossless concat failed; falling back to fast re-encode",
                        "${t.javaClass.simpleName}: ${t.message}"
                    )
                }.isSuccess
                if (copyOk) return@withContext outputFile
            }

            val targetShort = if (config.mergeForceReencode) {
                (config.resolution.shortSidePx ?: first.shortSide).coerceAtMost(1080)
            } else {
                first.shortSide.coerceAtMost(1080)
            }
            val isLandscape = first.width >= first.height
            val outW = if (isLandscape) ((targetShort * 16f / 9f).toInt() / 2) * 2 else (targetShort / 2) * 2
            val outH = if (isLandscape) (targetShort / 2) * 2 else ((targetShort * 16f / 9f).toInt() / 2) * 2

            val args = mutableListOf("-y")
            resolvedList.forEach { res ->
                args.add("-i")
                args.add(openInputPath(res))
            }

            val n = videos.size
            val wantAudio = config.audioMode != AudioMode.MUTE
            val activeAudioIndices = if (!wantAudio) {
                emptyList()
            } else {
                (0 until n).filter { i ->
                    videos[i].audioTrackCount > 0 && clipEffectiveVolume(config, i) >= 0.02f
                }
            }
            val hasOutputAudio = wantAudio && (config.mergeLayout == MergeLayout.SEQUENTIAL || activeAudioIndices.isNotEmpty())
            val xfadeD = config.mergeCrossfadeSec.coerceIn(0f, 1.5f)
            val canXfade = config.mergeLayout == MergeLayout.SEQUENTIAL &&
                xfadeD > 0.05f &&
                videos.all { it.durationSec > xfadeD * 2.2f }

            val filterGraph = buildString {
                when (config.mergeLayout) {
                    MergeLayout.SIDE_BY_SIDE -> {
                        val cellW = ((outW / n) / 2) * 2
                        for (i in 0 until n) {
                            append("[$i:v:0]scale=$cellW:$outH:force_original_aspect_ratio=increase,crop=$cellW:$outH,setsar=1,fps=30,format=yuv420p[v$i];")
                        }
                        for (i in 0 until n) append("[v$i]")
                        append("hstack=inputs=$n[vout]")
                        when {
                            activeAudioIndices.size == 1 -> {
                                val ai = activeAudioIndices.first()
                                val vol = clipEffectiveVolume(config, ai)
                                val volFilter = if (kotlin.math.abs(vol - 1f) > 0.03f) String.format(Locale.US, ",volume=%.2f", vol) else ""
                                append(";[$ai:a:0]aformat=sample_rates=48000:channel_layouts=stereo$volFilter[aout]")
                            }
                            activeAudioIndices.size >= 2 -> {
                                append(";")
                                activeAudioIndices.forEach { ai ->
                                    val vol = clipEffectiveVolume(config, ai)
                                    val volFilter = if (kotlin.math.abs(vol - 1f) > 0.03f) String.format(Locale.US, ",volume=%.2f", vol) else ""
                                    append("[$ai:a:0]aformat=sample_rates=48000:channel_layouts=stereo$volFilter[a$ai];")
                                }
                                activeAudioIndices.forEach { ai -> append("[a$ai]") }
                                append("amix=inputs=${activeAudioIndices.size}:duration=longest:dropout_transition=2[aout]")
                            }
                        }
                    }
                    MergeLayout.TOP_BOTTOM -> {
                        val cellH = ((outH / n) / 2) * 2
                        for (i in 0 until n) {
                            append("[$i:v:0]scale=$outW:$cellH:force_original_aspect_ratio=increase,crop=$outW:$cellH,setsar=1,fps=30,format=yuv420p[v$i];")
                        }
                        for (i in 0 until n) append("[v$i]")
                        append("vstack=inputs=$n[vout]")
                        when {
                            activeAudioIndices.size == 1 -> {
                                val ai = activeAudioIndices.first()
                                val vol = clipEffectiveVolume(config, ai)
                                val volFilter = if (kotlin.math.abs(vol - 1f) > 0.03f) String.format(Locale.US, ",volume=%.2f", vol) else ""
                                append(";[$ai:a:0]aformat=sample_rates=48000:channel_layouts=stereo$volFilter[aout]")
                            }
                            activeAudioIndices.size >= 2 -> {
                                append(";")
                                activeAudioIndices.forEach { ai ->
                                    val vol = clipEffectiveVolume(config, ai)
                                    val volFilter = if (kotlin.math.abs(vol - 1f) > 0.03f) String.format(Locale.US, ",volume=%.2f", vol) else ""
                                    append("[$ai:a:0]aformat=sample_rates=48000:channel_layouts=stereo$volFilter[a$ai];")
                                }
                                activeAudioIndices.forEach { ai -> append("[a$ai]") }
                                append("amix=inputs=${activeAudioIndices.size}:duration=longest:dropout_transition=2[aout]")
                            }
                        }
                    }
                    MergeLayout.SEQUENTIAL -> {
                        for (i in 0 until n) {
                            append("[$i:v:0]scale=$outW:$outH:force_original_aspect_ratio=decrease,pad=$outW:$outH:(ow-iw)/2:(oh-ih)/2,setsar=1,fps=30,format=yuv420p[v$i];")
                            if (wantAudio) {
                                val vol = clipEffectiveVolume(config, i)
                                if (videos[i].audioTrackCount > 0 && vol >= 0.02f) {
                                    val volFilter = if (kotlin.math.abs(vol - 1f) > 0.03f) String.format(Locale.US, ",volume=%.2f", vol) else ""
                                    append("[$i:a:0]aformat=sample_rates=48000:channel_layouts=stereo$volFilter[a$i];")
                                } else {
                                    val durF = (videos[i].durationMs.coerceAtLeast(1000L) / 1000f)
                                    append("anullsrc=r=48000:cl=stereo:d=${String.format(Locale.US, "%.2f", durF)}[a$i];")
                                }
                            }
                        }
                        if (canXfade) {
                            var runningOff = videos[0].durationSec - xfadeD
                            var prevV = "[v0]"
                            for (i in 1 until n) {
                                val outLbl = if (i == n - 1) "[vout]" else "[vx$i]"
                                append("${prevV}[v$i]xfade=transition=fade:duration=${String.format(Locale.US, "%.2f", xfadeD)}:offset=${String.format(Locale.US, "%.2f", runningOff.coerceAtLeast(0.1f))}$outLbl;")
                                prevV = outLbl
                                if (i < n - 1) runningOff += videos[i].durationSec - xfadeD
                            }
                            if (wantAudio) {
                                var prevA = "[a0]"
                                for (i in 1 until n) {
                                    val outLbl = if (i == n - 1) "[aout]" else "[ax$i]"
                                    append("${prevA}[a$i]acrossfade=d=${String.format(Locale.US, "%.2f", xfadeD)}$outLbl")
                                    if (i < n - 1) append(";")
                                    prevA = outLbl
                                }
                            }
                        } else {
                            for (i in 0 until n) {
                                append("[v$i]")
                                if (wantAudio) append("[a$i]")
                            }
                            append("concat=n=$n:v=1:a=")
                            append(if (wantAudio) "1[vout][aout]" else "0[vout]")
                        }
                    }
                }
            }

            args.add("-filter_complex")
            args.add(filterGraph)
            args.add("-map")
            args.add("[vout]")
            if (hasOutputAudio) {
                args.add("-map")
                args.add("[aout]")
                args.add("-c:a")
                args.add("aac")
                args.add("-b:a")
                args.add("${config.audioMode.bitrateKbps ?: 128}k")
            } else {
                args.add("-an")
            }

            val mergeCodec = if (config.mergeForceReencode && config.codec == VideoCodec.H265) "libx265" else "libx264"
            val mergeRf = if (config.mergeForceReencode) config.rf else 23
            val mergePreset = if (config.mergeForceReencode) config.speed.ffmpegPreset else "veryfast"
            args.add("-c:v")
            args.add(mergeCodec)
            args.add("-crf")
            args.add(mergeRf.toString())
            if (!config.mergeForceReencode) {
                val avgBps = (videos.sumOf { it.sizeBytes } * 8f / (totalDurMs / 1000f).coerceAtLeast(1f)).toLong()
                val maxMergeKbps = ((avgBps / 1000L) * 0.95f).toInt().coerceIn(500, 14_000)
                args.add("-maxrate")
                args.add("${maxMergeKbps}k")
                args.add("-bufsize")
                args.add("${maxMergeKbps * 2}k")
            }
            args.add("-preset")
            args.add(mergePreset)
            args.add("-pix_fmt")
            args.add("yuv420p")
            if (maxThreads != null && maxThreads > 0) {
                args.add("-threads")
                args.add(maxThreads.toString())
            }
            if (config.fastStart && config.container != OutputContainer.MKV) {
                args.add("-movflags")
                args.add("+faststart")
            }
            args.add(outputFile.absolutePath)

            executeFfmpegSession(
                args = args,
                video = first,
                inputMode = "merge_${videos.size}",
                preview5s = false,
                containerLabel = config.container.label,
                targetDurationMs = totalDurMs,
                outputFileForSize = outputFile,
                requireNonEmptyOutput = true,
                onProgress = onUpdate
            )
            outputFile
        } finally {
            runCatching { concatListFile?.delete() }
            tempFiles.forEach { runCatching { it.delete() } }
        }
    }

    fun cancel() {
        activeSession.getAndSet(null)?.let { session ->
            runCatching { FFmpegKit.cancel(session.sessionId) }
        }
    }

    private fun openInputPath(resolved: ResolvedInput): String {
        return when (resolved) {
            is ResolvedInput.DirectPath -> resolved.path
            is ResolvedInput.SafSupplier -> resolved.openFresh()
                ?.takeIf { it.isNotBlank() }
                ?: error("Cannot open input video SAF descriptor")
        }
    }

    private suspend fun executeFfmpegSession(
        args: List<String>,
        video: VideoInfo,
        inputMode: String,
        preview5s: Boolean,
        containerLabel: String,
        targetDurationMs: Float,
        outputFileForSize: File?,
        requireNonEmptyOutput: Boolean,
        onProgress: (EncodeUpdate) -> Unit
    ) {
        val recentLogLines = ArrayDeque<String>(42)
        suspendCancellableCoroutine<Unit> { cont ->
            val session = FFmpegKit.executeWithArgumentsAsync(
                args.toTypedArray(),
                { completedSession ->
                    activeSession.compareAndSet(completedSession, null)
                    val rc = completedSession.returnCode
                    val okFile = !requireNonEmptyOutput ||
                        (outputFileForSize != null && outputFileForSize.exists() && outputFileForSize.length() > 0L)
                    when {
                        ReturnCode.isSuccess(rc) && okFile -> {
                            if (cont.isActive) cont.resume(Unit)
                        }
                        ReturnCode.isCancel(rc) -> {
                            if (cont.isActive) cont.resumeWithException(CompressionCancelledException())
                        }
                        else -> {
                            val capturedTail = synchronized(recentLogLines) { recentLogLines.toList() }
                            val sessionLogs = completedSession.allLogsAsString
                                ?.lineSequence()
                                ?.map { it.trim() }
                                ?.filter { it.isNotEmpty() }
                                ?.toList()
                                .orEmpty()
                            val combinedLines = (if (sessionLogs.isNotEmpty()) sessionLogs else capturedTail)
                                .takeLast(40)

                            val conciseSummary = extractConciseError(combinedLines)
                                .ifBlank { completedSession.failStackTrace ?: "FFmpeg exited with code ${rc?.value}" }

                            val details = buildString {
                                appendLine("File: ${video.displayName} (${video.width}x${video.height}, ${video.sizeMb.toInt()} MB, codec=${video.videoCodec})")
                                appendLine("Input Mode: $inputMode | Preview5s: $preview5s | Container: $containerLabel")
                                appendLine("Return Code: ${rc?.value}")
                                appendLine("Command: ffmpeg ${args.joinToString(" ")}")
                                if (!completedSession.failStackTrace.isNullOrBlank()) {
                                    appendLine("FailStackTrace: ${completedSession.failStackTrace}")
                                }
                                appendLine("--- FFmpeg Output (last ${combinedLines.size} lines) ---")
                                append(combinedLines.joinToString("\n"))
                            }
                            AppBugLogger.logError(
                                category = "FFMPEG",
                                title = "HandBrake encode failed: ${video.displayName}",
                                details = details
                            )

                            if (cont.isActive) cont.resumeWithException(IllegalStateException(conciseSummary))
                        }
                    }
                },
                { log ->
                    val text = log?.message?.trim()
                    if (!text.isNullOrEmpty()) {
                        synchronized(recentLogLines) {
                            if (recentLogLines.size >= 40) recentLogLines.removeFirst()
                            recentLogLines.addLast(text)
                        }
                    }
                },
                { stats ->
                    if (stats != null) {
                        val timeMs = stats.time.toFloat().coerceAtLeast(0f)
                        val frac = (timeMs / targetDurationMs).coerceIn(0f, 0.99f)
                        val fileLen = outputFileForSize?.let { if (it.exists()) it.length() else 0L } ?: 0L
                        val written = maxOf(stats.size, fileLen)
                        onProgress(
                            EncodeUpdate(
                                progress = frac,
                                writtenBytes = written,
                                fps = stats.videoFps.coerceAtLeast(0f),
                                speed = stats.speed.toFloat().coerceAtLeast(0f)
                            )
                        )
                    }
                }
            )
            activeSession.set(session)
            cont.invokeOnCancellation {
                activeSession.getAndSet(null)?.let {
                    runCatching { FFmpegKit.cancel(it.sessionId) }
                }
            }
        }
    }

    private fun prepareWatermarkPng(config: CompressionConfig): File? {
        val uriStr = config.watermarkImageUriString?.takeIf { it.isNotBlank() }
        if (uriStr != null) {
            return runCatching {
                val bmp = context.contentResolver.openInputStream(Uri.parse(uriStr))?.use {
                    BitmapFactory.decodeStream(it)
                } ?: return null
                val maxSide = 160f
                val scale = minOf(maxSide / bmp.width.coerceAtLeast(1), maxSide / bmp.height.coerceAtLeast(1), 1f)
                val sw = (bmp.width * scale).toInt().coerceAtLeast(16)
                val sh = (bmp.height * scale).toInt().coerceAtLeast(16)
                val outBmp = Bitmap.createBitmap(sw, sh, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(outBmp)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    alpha = (config.watermarkOpacity.coerceIn(0.15f, 1f) * 255).toInt()
                }
                val scaled = if (bmp.width != sw || bmp.height != sh) {
                    Bitmap.createScaledBitmap(bmp, sw, sh, true).also { bmp.recycle() }
                } else {
                    bmp
                }
                canvas.drawBitmap(scaled, 0f, 0f, paint)
                scaled.recycle()
                File(context.cacheDir, "minab_wm_${System.currentTimeMillis()}.png").also { f ->
                    f.outputStream().use { out -> outBmp.compress(Bitmap.CompressFormat.PNG, 100, out) }
                    outBmp.recycle()
                }
            }.getOrNull()
        }

        val text = config.watermarkText.trim()
        if (text.isBlank()) return null

        return runCatching {
            val alphaInt = (config.watermarkOpacity.coerceIn(0.2f, 1f) * 255).toInt()
            val selectedTypeface = when (config.watermarkFont) {
                WatermarkFont.MODERN -> Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                WatermarkFont.CLASSIC -> Typeface.create(Typeface.SERIF, Typeface.BOLD)
                WatermarkFont.MONO -> Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                WatermarkFont.EDITORIAL -> Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC)
                WatermarkFont.PERSIAN -> runCatching {
                    ResourcesCompat.getFont(context, R.font.vazirmatn_bold)
                }.getOrNull() ?: Typeface.DEFAULT_BOLD
            }
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.WHITE
                alpha = alphaInt
                textSize = 34f
                typeface = selectedTypeface
                setShadowLayer(4f, 1f, 2f, android.graphics.Color.argb((alphaInt * 0.75f).toInt(), 0, 0, 0))
            }
            val textW = textPaint.measureText(text).toInt().coerceAtLeast(32)
            val padX = 24
            val padY = 16
            val fm = textPaint.fontMetrics
            val textH = (fm.descent - fm.ascent).toInt().coerceAtLeast(24)
            val bmp = Bitmap.createBitmap(textW + padX * 2, textH + padY * 2, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.argb((alphaInt * 0.38f).toInt(), 0, 0, 0)
            }
            canvas.drawRoundRect(
                0f,
                0f,
                bmp.width.toFloat(),
                bmp.height.toFloat(),
                14f,
                14f,
                bgPaint
            )
            canvas.drawText(text, padX.toFloat(), padY - fm.ascent, textPaint)
            File(context.cacheDir, "minab_wm_${System.currentTimeMillis()}.png").also { f ->
                f.outputStream().use { out -> bmp.compress(Bitmap.CompressFormat.PNG, 100, out) }
                bmp.recycle()
            }
        }.getOrNull()
    }

    private fun prepareCustomAudio(config: CompressionConfig): File? {
        val uriStr = config.customAudioUriString?.takeIf { it.isNotBlank() } ?: return null
        return runCatching {
            val ext = config.customAudioName.substringAfterLast('.', "").lowercase(Locale.US)
                .takeIf { it in setOf("mp3", "m4a", "aac", "ogg", "opus", "wav", "flac", "amr") } ?: "m4a"
            val out = File(context.cacheDir, "minab_bgm_${System.currentTimeMillis()}.$ext")
            context.contentResolver.openInputStream(Uri.parse(uriStr))?.use { inp ->
                out.outputStream().use { dst -> inp.copyTo(dst) }
            } ?: return null
            if (out.exists() && out.length() > 0L) out else {
                out.delete()
                null
            }
        }.getOrNull()
    }

    private fun detectVidstabSupported(): Boolean {
        cachedVidstabSupported?.let { return it }
        val session = runCatching { FFmpegKit.execute("-filters") }.getOrNull()
        val out = session?.allLogsAsString ?: ""
        val supported = out.contains("vidstabtransform") && out.contains("vidstabdetect")
        cachedVidstabSupported = supported
        return supported
    }

    private fun prepareExternalSrt(config: CompressionConfig): File? {
        if (config.subtitleMode != SubtitleMode.BURN_SRT) return null
        val uriStr = config.externalSrtUriString?.takeIf { it.isNotBlank() } ?: return null
        return runCatching {
            val out = File(context.cacheDir, "minab_sub_${System.currentTimeMillis()}.srt")
            context.contentResolver.openInputStream(Uri.parse(uriStr))?.use { inp ->
                out.outputStream().use { dst -> inp.copyTo(dst) }
            } ?: return null
            if (out.exists() && out.length() > 0L) out else {
                out.delete()
                null
            }
        }.getOrNull()
    }

    private suspend fun stageOrResolveInput(uri: Uri, video: VideoInfo): ResolvedInput {
        if (uri.scheme == "file") {
            val directFile = uri.path?.let { File(it) }
            if (directFile != null && directFile.exists() && directFile.canRead() && directFile.length() > 0L) {
                return ResolvedInput.DirectPath(directFile.absolutePath, null, "file")
            }
        }

        val usableSpace = context.cacheDir.usableSpace
        val hasEnoughSpace = if (video.sizeBytes > 0L) {
            usableSpace > video.sizeBytes + MIN_CACHE_HEADROOM_BYTES
        } else {
            usableSpace > UNKNOWN_SIZE_HEADROOM_BYTES
        }

        if (hasEnoughSpace) {
            val rawExt = video.displayName.substringAfterLast('.', "").lowercase(Locale.US)
            val safeExt = if (rawExt in ALLOWED_INPUT_EXTS) rawExt else "mp4"
            val tmp = File(context.cacheDir, "minab_in_${System.currentTimeMillis()}.$safeExt")
            try {
                val inputStream = context.contentResolver.openInputStream(uri)
                    ?: error("Cannot open input video stream")
                inputStream.use { input ->
                    tmp.outputStream().use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val read = input.read(buffer)
                            if (read < 0) break
                            if (read > 0) output.write(buffer, 0, read)
                        }
                        output.flush()
                    }
                }
                if (tmp.exists() && tmp.length() > 0L) {
                    return ResolvedInput.DirectPath(tmp.absolutePath, tmp, "staged")
                }
                tmp.delete()
                AppBugLogger.logWarn(
                    "INPUT_STAGE",
                    "Staged input file was empty; falling back to fresh SAF descriptor",
                    "URI=$uri | File=${video.displayName}"
                )
            } catch (ce: CancellationException) {
                runCatching { tmp.delete() }
                throw ce
            } catch (t: Throwable) {
                runCatching { tmp.delete() }
                AppBugLogger.logWarn(
                    "INPUT_STAGE",
                    "Staging input to cache failed; falling back to fresh SAF descriptor",
                    "URI=$uri | File=${video.displayName}\n${t.javaClass.simpleName}: ${t.message}"
                )
            }
        } else {
            AppBugLogger.logInfo(
                "INPUT_STAGE",
                "Low cache headroom (${usableSpace / (1024 * 1024)} MB); using fresh-per-session SAF",
                "File=${video.displayName} (${video.sizeMb.toInt()} MB)"
            )
        }

        val testSaf = runCatching { FFmpegKitConfig.getSafParameterForRead(context, uri) }.getOrNull()
        if (testSaf.isNullOrBlank()) {
            val msg = "Cannot read input video URI ($uri)"
            AppBugLogger.logError("INPUT_STAGE", "Input video URI unreadable", msg)
            error(msg)
        }
        return ResolvedInput.SafSupplier {
            runCatching { FFmpegKitConfig.getSafParameterForRead(context, uri) }.getOrNull()
        }
    }

    private fun extractConciseError(lines: List<String>): String {
        if (lines.isEmpty()) return ""
        val filtered = lines.filterNot { line ->
            line.startsWith("libav") ||
                line.startsWith("libsw") ||
                line.startsWith("libpostproc") ||
                line.startsWith("ffmpeg version") ||
                line.startsWith("built with") ||
                line.startsWith("configuration:") ||
                line.startsWith("Input #") ||
                line.startsWith("Metadata:") ||
                line.startsWith("Duration:") ||
                line.startsWith("Stream #")
        }
        val selected = if (filtered.isNotEmpty()) filtered.takeLast(4) else lines.takeLast(5)
        return selected.joinToString(" | ")
    }

    private fun detectShouldUseAom(): Boolean {
        cachedUseAomForAv1?.let { return it }
        val session = runCatching { FFmpegKit.execute("-encoders") }.getOrNull()
        val out = session?.allLogsAsString ?: ""
        val hasSvt = out.contains("libsvtav1")
        val useAom = !hasSvt
        cachedUseAomForAv1 = useAom
        return useAom
    }

    private fun probeAutoCrop(inputParam: String, video: VideoInfo): String? {
        if (video.durationMs < 3000L) return null
        val probeAtSec = ((video.durationSec * 0.35f)).coerceAtLeast(0.5f)
        val cmd = arrayOf(
            "-ss", String.format(Locale.US, "%.2f", probeAtSec),
            "-i", inputParam,
            "-vframes", "5",
            "-vf", "cropdetect=24:16:0",
            "-f", "null",
            "-"
        )
        val session = FFmpegKit.executeWithArguments(cmd) ?: return null
        val logs = session.allLogsAsString ?: return null
        val matches = Regex("""crop=(\d+):(\d+):(\d+):(\d+)""").findAll(logs).toList()
        val last = matches.lastOrNull() ?: return null
        val cw = last.groupValues[1].toIntOrNull() ?: return null
        val ch = last.groupValues[2].toIntOrNull() ?: return null
        val trimsEnough = (video.width - cw >= 16) || (video.height - ch >= 16)
        val saneSize = cw >= video.width * 0.55f && ch >= video.height * 0.55f
        return if (trimsEnough && saneSize) last.value else null
    }

    data class AudioExtractSampleResult(
        val originalFile: File,
        val encodedFile: File,
        val origBytes: Long,
        val encodedBytes: Long,
        val durationSec: Float
    )

    suspend fun renderAudioExtract10sSample(
        video: VideoInfo,
        config: CompressionConfig,
        startSec: Float
    ): AudioExtractSampleResult = withContext(Dispatchers.IO) {
        val uri = requireNotNull(video.uri) { "Missing video Uri" }
        val resolved = stageOrResolveInput(uri, video)
        val tempCopy = (resolved as? ResolvedInput.DirectPath)?.tempFile
        val totalSec = (video.durationMs / 1000f).coerceAtLeast(1f)
        val safeStart = startSec.coerceIn(0f, (totalSec - 1.5f).coerceAtLeast(0f))
        val sampleDur = minOf(10f, (totalSec - safeStart).coerceAtLeast(1f))
        val origFile = File(context.cacheDir, "minab_aext_orig_10s.m4a")
        val ext = config.extractAudioFormat.ext
        val encFile = File(context.cacheDir, "minab_aext_out_10s.$ext")
        runCatching { origFile.delete() }
        runCatching { encFile.delete() }
        try {
            val in1 = openInputPath(resolved)
            val origArgs = arrayOf(
                "-y", "-ss", String.format(Locale.US, "%.2f", safeStart),
                "-t", String.format(Locale.US, "%.2f", sampleDur),
                "-i", in1, "-vn",
                "-map", "0:a:${config.audioTrackIndex.coerceAtLeast(0)}",
                "-c:a", "aac", "-b:a", "256k",
                origFile.absolutePath
            )
            val s1 = FFmpegKit.executeWithArguments(origArgs)
            if (!ReturnCode.isSuccess(s1?.returnCode) || !origFile.exists() || origFile.length() == 0L) {
                error("Could not extract original audio sample")
            }

            val in2 = openInputPath(resolved)
            val encArgs = HandBrakeCommandBuilder.buildAudioExtract10sPreviewArgs(
                inputPath = in2,
                outputPath = encFile.absolutePath,
                startSec = safeStart,
                durationSec = sampleDur,
                video = video,
                config = config
            ).toTypedArray()
            val s2 = FFmpegKit.executeWithArguments(encArgs)
            if (!ReturnCode.isSuccess(s2?.returnCode) || !encFile.exists() || encFile.length() == 0L) {
                val tail = s2?.allLogsAsString?.lines()?.takeLast(3)?.joinToString(" | ").orEmpty()
                error("Audio preview failed: $tail")
            }

            AudioExtractSampleResult(
                originalFile = origFile,
                encodedFile = encFile,
                origBytes = origFile.length(),
                encodedBytes = encFile.length(),
                durationSec = sampleDur
            )
        } finally {
            runCatching { tempCopy?.delete() }
        }
    }

    companion object {
        private const val MIN_CACHE_HEADROOM_BYTES = 160L * 1024L * 1024L
        private const val UNKNOWN_SIZE_HEADROOM_BYTES = 512L * 1024L * 1024L
        private val ALLOWED_INPUT_EXTS = setOf("mp4", "mov", "mkv", "webm", "3gp", "m4v", "avi")
    }
}

class CompressionCancelledException : RuntimeException("Compression cancelled by user")
