package com.pocketbrake.app.engine

import android.content.Context
import android.net.Uri
import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.FFmpegKitConfig
import com.arthenica.ffmpegkit.FFmpegSession
import com.arthenica.ffmpegkit.ReturnCode
import com.pocketbrake.app.data.AppBugLogger
import com.pocketbrake.app.model.CompressionConfig
import com.pocketbrake.app.model.VideoCodec
import com.pocketbrake.app.model.VideoInfo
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

        try {
            val useAom = if (config.codec == VideoCodec.AV1) detectShouldUseAom() else false

            val detectedCrop = if (config.autoCrop && !preview5s) {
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

            // Never reuse a SAF descriptor across FFmpeg sessions: open a fresh SAF handle if not staged.
            val encodeInputPath = when (resolved) {
                is ResolvedInput.DirectPath -> resolved.path
                is ResolvedInput.SafSupplier -> resolved.openFresh()
                    ?.takeIf { it.isNotBlank() }
                    ?: error("Cannot open input video SAF descriptor")
            }

            val args = HandBrakeCommandBuilder.buildFfmpegArguments(
                inputPath = encodeInputPath,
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

            val recentLogLines = ArrayDeque<String>(42)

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
                                    appendLine("Input Mode: $inputMode | Preview5s: $preview5s | Container: ${config.container.label}")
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
                            val written = maxOf(stats.size, if (outputFile.exists()) outputFile.length() else 0L)
                            onUpdate(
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
        } finally {
            runCatching { tempCopy?.delete() }
        }
    }

    fun cancel() {
        activeSession.getAndSet(null)?.let { session ->
            runCatching { FFmpegKit.cancel(session.sessionId) }
        }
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

        // Verify SAF is obtainable before proceeding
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
        // Only apply crop if it meaningfully trims black bars (>= 16px) and preserves most of the frame.
        val trimsEnough = (video.width - cw >= 16) || (video.height - ch >= 16)
        val saneSize = cw >= video.width * 0.55f && ch >= video.height * 0.55f
        return if (trimsEnough && saneSize) last.value else null
    }

    companion object {
        private const val MIN_CACHE_HEADROOM_BYTES = 160L * 1024L * 1024L
        private const val UNKNOWN_SIZE_HEADROOM_BYTES = 512L * 1024L * 1024L
        private val ALLOWED_INPUT_EXTS = setOf("mp4", "mov", "mkv", "webm", "3gp", "m4v", "avi")
    }
}

class CompressionCancelledException : RuntimeException("Compression cancelled by user")
