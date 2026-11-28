package com.pocketbrake.app.engine

import android.content.Context
import android.net.Uri
import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.FFmpegKitConfig
import com.arthenica.ffmpegkit.FFmpegSession
import com.arthenica.ffmpegkit.ReturnCode
import com.pocketbrake.app.model.CompressionConfig
import com.pocketbrake.app.model.VideoCodec
import com.pocketbrake.app.model.VideoInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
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

    private val activeSession = AtomicReference<FFmpegSession?>(null)

    @Volatile
    private var cachedUseAomForAv1: Boolean? = null

    suspend fun encode(
        video: VideoInfo,
        config: CompressionConfig,
        outputFile: File,
        preview5s: Boolean = false,
        maxThreads: Int? = null,
        onUpdate: (EncodeUpdate) -> Unit
    ): File = withContext(Dispatchers.IO) {
        var tempCopy: File? = null
        val inputParam = resolveInputParam(video.uri) { tempCopy = it }

        try {
            val useAom = if (config.codec == VideoCodec.AV1) detectShouldUseAom() else false
            val detectedCrop = if (config.autoCrop && !preview5s) {
                probeAutoCrop(inputParam, video)
            } else {
                null
            }

            val args = HandBrakeCommandBuilder.buildFfmpegArguments(
                inputPath = inputParam,
                outputPath = outputFile.absolutePath,
                video = video,
                config = config,
                preview5s = preview5s,
                detectedCrop = detectedCrop,
                maxThreads = maxThreads,
                useAomForAv1 = useAom
            )

            val targetDurationMs = if (preview5s) {
                5000f
            } else {
                HandBrakeCommandBuilder.effectiveDurationSec(
                    video.durationMs,
                    config.trimStartMs,
                    config.trimEndMs
                ) * 1000f
            }.coerceAtLeast(1000f)

            val lastErrors = ArrayDeque<String>(12)

            suspendCancellableCoroutine<File> { cont ->
                val session = FFmpegKit.executeWithArgumentsAsync(
                    args.toTypedArray(),
                    { completedSession ->
                        activeSession.compareAndSet(completedSession, null)
                        val rc = completedSession.returnCode
                        when {
                            ReturnCode.isSuccess(rc) && outputFile.exists() && outputFile.length() > 0L -> {
                                if (cont.isActive) cont.resume(outputFile)
                            }
                            ReturnCode.isCancel(rc) -> {
                                if (cont.isActive) cont.resumeWithException(CompressionCancelledException())
                            }
                            else -> {
                                val detail = synchronized(lastErrors) { lastErrors.joinToString(" | ") }
                                val msg = detail.ifBlank { completedSession.failStackTrace ?: "FFmpeg exit ${rc?.value}" }
                                if (cont.isActive) cont.resumeWithException(IllegalStateException(msg))
                            }
                        }
                    },
                    { log ->
                        val text = log?.message?.trim()
                        if (!text.isNullOrEmpty()) {
                            synchronized(lastErrors) {
                                if (lastErrors.size >= 10) lastErrors.removeFirst()
                                lastErrors.addLast(text)
                            }
                        }
                    },
                    { stats ->
                        if (stats != null) {
                            val timeMs = stats.time.toDouble().toFloat().coerceAtLeast(0f)
                            val frac = (timeMs / targetDurationMs).coerceIn(0f, 0.99f)
                            val written = maxOf(stats.size, if (outputFile.exists()) outputFile.length() else 0L)
                            onUpdate(
                                EncodeUpdate(
                                    progress = frac,
                                    writtenBytes = written,
                                    fps = stats.videoFps.toFloat().coerceAtLeast(0f),
                                    speed = stats.speed.toFloat().coerceAtLeast(0f)
                                )
                            )
                        }
                    }
                )
                activeSession.set(session)
                cont.invokeOnCancellation {
                    activeSession.getAndSet(null)?.let { FFmpegKit.cancel(it.sessionId) }
                }
            }
        } finally {
            tempCopy?.delete()
        }
    }

    fun cancel() {
        activeSession.getAndSet(null)?.let { session ->
            runCatching { FFmpegKit.cancel(session.sessionId) }
        }
    }

    private fun resolveInputParam(uri: Uri, onTempCreated: (File) -> Unit): String {
        val saf = runCatching { FFmpegKitConfig.getSafParameterForRead(context, uri) }.getOrNull()
        if (!saf.isNullOrBlank()) return saf

        val tmp = File(context.cacheDir, "input_stage_${System.currentTimeMillis()}.mp4")
        context.contentResolver.openInputStream(uri)?.use { input ->
            tmp.outputStream().use { output -> input.copyTo(output) }
        } ?: error("Cannot read input video URI")
        onTempCreated(tmp)
        return tmp.absolutePath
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
            "-ss", String.format(java.util.Locale.US, "%.2f", probeAtSec),
            "-i", inputParam,
            "-vframes", "5",
            "-vf", "cropdetect=24:16:0",
            "-f", "null",
            "-"
        )
        val session = runCatching { FFmpegKit.executeWithArguments(cmd) }.getOrNull() ?: return null
        val logs = session.allLogsAsString ?: return null
        val matches = Regex("""crop=(\d+):(\d+):(\d+):(\d+)""").findAll(logs).toList()
        val last = matches.lastOrNull() ?: return null
        val cw = last.groupValues[1].toIntOrNull() ?: return null
        val ch = last.groupValues[2].toIntOrNull() ?: return null
        // Only apply crop if it meaningfully trims black bars (>= 16px) and preserves most of the frame.
        val trimsEnough = (video.width - cw >= 16) || (video.height - ch >= 16)
        val saneSize = cw >= video.width * 0.55f && ch >= video.height * 0.55f
        return if (trimsEnough && saneSize) last.value else null
    }
}

class CompressionCancelledException : RuntimeException("Compression cancelled by user")
