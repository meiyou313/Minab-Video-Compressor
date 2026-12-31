package com.pocketbrake.app.engine

import android.content.Context
import android.os.Build
import android.os.PowerManager
import com.pocketbrake.app.data.AppBugLogger
import com.pocketbrake.app.data.PreferencesAndHistoryRepository
import com.pocketbrake.app.model.AudioMode
import com.pocketbrake.app.model.CompressionConfig
import com.pocketbrake.app.model.CompressionEngine
import com.pocketbrake.app.model.CompressionEstimate
import com.pocketbrake.app.model.CompressionProgress
import com.pocketbrake.app.model.CompressionRecord
import com.pocketbrake.app.model.CompressionState
import com.pocketbrake.app.model.MergeLayout
import com.pocketbrake.app.model.OutputMode
import com.pocketbrake.app.model.ThermalLevel
import com.pocketbrake.app.model.VideoInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID
import kotlin.math.roundToInt

/**
 * Process-scoped compression coordinator shared between UI ViewModels and ForegroundService.
 * Keeps live progress and rich telemetry synchronized even if the user minimizes the Activity.
 */
object CompressionCoordinator {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _progress = MutableStateFlow(CompressionProgress())
    val progress: StateFlow<CompressionProgress> = _progress.asStateFlow()

    @Volatile
    private var activeJob: Job? = null

    @Volatile
    private var activeSw: SoftwareFfmpegCompressor? = null

    @Volatile
    private var activeHw: HardwareMedia3Compressor? = null

    @Volatile
    private var lastQueue: List<VideoInfo> = emptyList()

    @Volatile
    private var lastConfig: CompressionConfig = CompressionConfig()

    @Volatile
    private var lastPerVideoConfigs: Map<Int, CompressionConfig> = emptyMap()

    @Volatile
    private var lastCustomOutputName: String? = null

    fun currentQueue(): List<VideoInfo> = lastQueue

    fun startQueue(
        context: Context,
        videos: List<VideoInfo>,
        config: CompressionConfig,
        perVideoConfigs: Map<Int, CompressionConfig> = emptyMap(),
        customOutputName: String? = null
    ) {
        if (videos.isEmpty()) return
        val appCtx = context.applicationContext
        activeJob?.cancel()

        lastQueue = videos
        lastConfig = config
        lastPerVideoConfigs = perVideoConfigs
        lastCustomOutputName = customOutputName?.trim()?.takeIf { it.isNotBlank() }

        val sw = SoftwareFfmpegCompressor(appCtx)
        val hw = HardwareMedia3Compressor(appCtx)
        val outputManager = MediaStoreOutputManager(appCtx)
        val prefsRepo = PreferencesAndHistoryRepository(appCtx)

        activeSw = sw
        activeHw = hw

        activeJob = scope.launch {
            var latestCompleted: CompressionRecord? = null
            var activeVideoName = ""
            var activeEngine = config.engine

            try {
                if (config.outputMode == OutputMode.MERGE_VIDEOS && videos.size > 1) {
                    val primary = videos.first()
                    activeVideoName = "${primary.displayName} (+${videos.size - 1})"
                    activeEngine = CompressionEngine.SOFTWARE_FFMPEG
                    val ext = HandBrakeCommandBuilder.outputExtension(config)
                    val mime = HandBrakeCommandBuilder.outputMimeType(config)
                    val tempOut = File(appCtx.cacheDir, "minab_merge_${System.currentTimeMillis()}.$ext")
                    val totalSourceBytes = videos.sumOf { it.sizeBytes }
                    val totalSourceMb = totalSourceBytes / (1024f * 1024f)
                    val estDurMs = if (config.mergeLayout == MergeLayout.SIDE_BY_SIDE || config.mergeLayout == MergeLayout.TOP_BOTTOM) {
                        videos.maxOf { it.durationMs }
                    } else {
                        videos.sumOf { it.durationMs }
                    }
                    val est = HandBrakeCommandBuilder.estimateMerge(videos, config)
                    val resLabel = if (config.mergeForceReencode) {
                        HandBrakeCommandBuilder.effectiveTargetShortSide(config)?.let { "${it}p" } ?: primary.resolutionBadge
                    } else {
                        primary.resolutionBadge
                    }
                    val startMs = System.currentTimeMillis()

                    _progress.value = CompressionProgress(
                        state = CompressionState.RUNNING,
                        currentFileName = activeVideoName,
                        currentIndex = 0,
                        totalCount = 1,
                        progressFraction = 0f,
                        writtenMb = 0f,
                        currentFps = 0f,
                        etaSeconds = est.estimatedTimeSec,
                        thermalLevel = readThermalLevel(appCtx),
                        activeEngine = CompressionEngine.SOFTWARE_FFMPEG,
                        activeCodec = config.codec,
                        activeRf = config.rf,
                        sourceMb = totalSourceMb,
                        estimatedOutputMb = est.estimatedOutputMb,
                        targetResolutionLabel = resLabel,
                        sourceResolutionBadge = primary.resolutionBadge,
                        outputContainerLabel = config.container.label,
                        outputMode = OutputMode.MERGE_VIDEOS
                    )

                    val encodedFile = sw.mergeVideos(
                        videos = videos,
                        config = config.copy(engine = CompressionEngine.SOFTWARE_FFMPEG),
                        outputFile = tempOut,
                        maxThreads = threadCapFor(readThermalLevel(appCtx))
                    ) { upd ->
                        val elapsedSec = ((System.currentTimeMillis() - startMs) / 1000f).coerceAtLeast(0.5f)
                        val eta = if (upd.progress > 0.02f) {
                            ((elapsedSec / upd.progress) * (1f - upd.progress)).roundToInt().coerceAtLeast(1)
                        } else {
                            est.estimatedTimeSec
                        }
                        _progress.value = _progress.value.copy(
                            progressFraction = upd.progress,
                            writtenMb = upd.writtenBytes / (1024f * 1024f),
                            currentFps = upd.fps,
                            speedMultiplier = upd.speed,
                            elapsedSeconds = elapsedSec.roundToInt(),
                            etaSeconds = eta,
                            thermalLevel = readThermalLevel(appCtx)
                        )
                    }

                    val elapsedMs = (System.currentTimeMillis() - startMs).coerceAtLeast(1000L)
                    val compressedBytes = encodedFile.length()
                    val mergeTag = MediaStoreOutputManager.operationTagFor(OutputMode.MERGE_VIDEOS)
                    val seq = prefsRepo.consumeNextOpSeq(mergeTag)
                    val resolvedBase = customOutputName?.trim()?.takeIf { it.isNotBlank() }
                        ?: MediaStoreOutputManager.formatSequentialName(primary.displayName, seq, mergeTag)
                    val galleryUri = outputManager.saveOutputFile(
                        tempFile = encodedFile,
                        originalDisplayName = activeVideoName,
                        ext = ext,
                        mimeType = mime,
                        outputMode = OutputMode.MERGE_VIDEOS,
                        customFileName = resolvedBase
                    )
                    encodedFile.delete()
                    val finalRecordName = "${MediaStoreOutputManager.sanitizeOutputBaseName(resolvedBase, ext)}.$ext"

                    val record = CompressionRecord(
                        id = UUID.randomUUID().toString(),
                        fileName = finalRecordName,
                        // Merged output combines multiple clips; leave sourceUriString blank so ResultScreen
                        // plays the merged output cleanly instead of comparing clip #1 against total duration.
                        sourceUriString = "",
                        outputUriString = galleryUri.toString(),
                        originalBytes = totalSourceBytes,
                        compressedBytes = compressedBytes,
                        engine = CompressionEngine.SOFTWARE_FFMPEG,
                        codec = config.codec,
                        resolutionLabel = resLabel,
                        elapsedMs = elapsedMs,
                        timestampMs = System.currentTimeMillis(),
                        outputContainer = config.container,
                        outputMimeType = mime,
                        outputMode = OutputMode.MERGE_VIDEOS,
                        disableSplitCompare = true,
                        sourceResolutionLabel = "${primary.width}×${primary.height}",
                        sourceBitrateKbps = (primary.bitrateBps / 1000L).toInt().coerceAtLeast(0),
                        outputBitrateKbps = if (estDurMs > 500L) ((compressedBytes * 8.0) / estDurMs.toDouble()).toInt() else 0,
                        sourceAudioKbps = primary.audioBitrateKbps,
                        outputAudioKbps = when (config.audioMode) {
                            AudioMode.MUTE -> 0
                            AudioMode.COPY -> primary.audioBitrateKbps
                            else -> config.audioMode.bitrateKbps ?: 128
                        },
                        durationMs = estDurMs,
                        rfUsed = config.rf
                    )
                    prefsRepo.addCompressionRecord(record)
                    latestCompleted = record
                } else {
                    for ((index, video) in videos.withIndex()) {
                        activeVideoName = video.displayName
                        val itemConfig = perVideoConfigs[index]
                            ?: HandBrakeCommandBuilder.clampResolutionForSource(config, video)
                        val needsSoftware = HandBrakeCommandBuilder.requiresSoftwareEngine(itemConfig, video)
                        var currentEngine = if (needsSoftware) CompressionEngine.SOFTWARE_FFMPEG else itemConfig.engine
                        var fallbackTriggered = false

                        val effectiveConfig = if (currentEngine != itemConfig.engine) {
                            itemConfig.copy(engine = currentEngine)
                        } else {
                            itemConfig
                        }
                        activeEngine = currentEngine

                        val ext = HandBrakeCommandBuilder.outputExtension(effectiveConfig)
                        val mime = HandBrakeCommandBuilder.outputMimeType(effectiveConfig)
                        val tempOut = File(appCtx.cacheDir, "minab_work_${System.currentTimeMillis()}.$ext")
                        val startTimeMs = System.currentTimeMillis()
                        val est = HandBrakeCommandBuilder.estimate(video, effectiveConfig)
                        val resLabel = HandBrakeCommandBuilder.effectiveTargetShortSide(effectiveConfig)?.let { "${it}p" } ?: video.resolutionBadge

                        _progress.value = CompressionProgress(
                            state = CompressionState.RUNNING,
                            currentFileName = video.displayName,
                            currentIndex = index,
                            totalCount = videos.size,
                            progressFraction = 0f,
                            writtenMb = 0f,
                            currentFps = 0f,
                            etaSeconds = est.estimatedTimeSec,
                            thermalLevel = readThermalLevel(appCtx),
                            activeEngine = currentEngine,
                            activeCodec = effectiveConfig.codec,
                            activeRf = effectiveConfig.rf,
                            sourceMb = est.effectiveSourceMb,
                            estimatedOutputMb = est.estimatedOutputMb,
                            targetResolutionLabel = resLabel,
                            sourceResolutionBadge = video.resolutionBadge,
                            outputContainerLabel = ext.uppercase(),
                            outputMode = effectiveConfig.outputMode
                        )

                        val encodedFile = try {
                            if (currentEngine == CompressionEngine.HARDWARE_MEDIACODEC) {
                                runHardwareEncode(appCtx, hw, video, effectiveConfig, tempOut, index, videos.size, est, resLabel)
                            } else {
                                runSoftwareEncode(appCtx, sw, video, effectiveConfig, tempOut, index, videos.size, false, est, resLabel)
                            }
                        } catch (e: Throwable) {
                            if (e is CancellationException || e is CompressionCancelledException) {
                                tempOut.delete()
                                throw e
                            }
                            if (currentEngine == CompressionEngine.HARDWARE_MEDIACODEC) {
                                tempOut.delete()
                                currentEngine = CompressionEngine.SOFTWARE_FFMPEG
                                activeEngine = currentEngine
                                fallbackTriggered = true
                                AppBugLogger.logWarn(
                                    category = "MEDIA3_FALLBACK",
                                    title = "Hardware fallback to HandBrake x264 for ${video.displayName}",
                                    details = "${e.javaClass.simpleName}: ${e.message ?: "(none)"}\n${e.stackTraceToString().take(1500)}"
                                )
                                val fallbackCfg = effectiveConfig.copy(engine = CompressionEngine.SOFTWARE_FFMPEG)
                                runSoftwareEncode(appCtx, sw, video, fallbackCfg, tempOut, index, videos.size, true, est, resLabel)
                            } else {
                                tempOut.delete()
                                throw e
                            }
                        }

                        val elapsedMs = (System.currentTimeMillis() - startTimeMs).coerceAtLeast(1000L)
                        val compressedBytes = encodedFile.length()
                        val opTag = MediaStoreOutputManager.operationTagFor(effectiveConfig.outputMode)
                        val seq = prefsRepo.consumeNextOpSeq(opTag)
                        val resolvedBase = customOutputName?.trim()?.takeIf { it.isNotBlank() }?.let { raw ->
                            if (videos.size > 1) "$raw ${String.format(java.util.Locale.US, "%02d", index + 1)}" else raw
                        } ?: MediaStoreOutputManager.formatSequentialName(video.displayName, seq, opTag)
                        val galleryUri = outputManager.saveOutputFile(
                            tempFile = encodedFile,
                            originalDisplayName = video.displayName,
                            ext = ext,
                            mimeType = mime,
                            outputMode = effectiveConfig.outputMode,
                            customFileName = resolvedBase
                        )
                        encodedFile.delete()
                        val finalRecordName = "${MediaStoreOutputManager.sanitizeOutputBaseName(resolvedBase, ext)}.$ext"

                        val record = CompressionRecord(
                            id = UUID.randomUUID().toString(),
                            fileName = finalRecordName,
                            sourceUriString = video.uri?.toString().orEmpty(),
                            outputUriString = galleryUri.toString(),
                            originalBytes = video.sizeBytes,
                            compressedBytes = compressedBytes,
                            engine = currentEngine,
                            codec = effectiveConfig.codec,
                            resolutionLabel = resLabel,
                            elapsedMs = elapsedMs,
                            timestampMs = System.currentTimeMillis(),
                            outputContainer = effectiveConfig.container,
                            speedMultiplier = if (effectiveConfig.outputMode == OutputMode.COMPRESS_VIDEO ||
                                effectiveConfig.outputMode == OutputMode.EXTRACT_AUDIO_MP3 ||
                                effectiveConfig.outputMode == OutputMode.EXTRACT_AUDIO_M4A
                            ) effectiveConfig.speedMultiplier else 1f,
                            outputMimeType = mime,
                            outputMode = effectiveConfig.outputMode,
                            disableSplitCompare = effectiveConfig.outputMode == OutputMode.LOSSLESS_TRIM ||
                                effectiveConfig.outputMode == OutputMode.MERGE_VIDEOS ||
                                effectiveConfig.cutMiddle,
                            sourceResolutionLabel = "${video.width}×${video.height}",
                            sourceBitrateKbps = (video.bitrateBps / 1000L).toInt().coerceAtLeast(0),
                            outputBitrateKbps = if (est.effectiveDurationSec > 0.5f) {
                                ((compressedBytes * 8.0) / (est.effectiveDurationSec * 1000.0)).toInt()
                            } else 0,
                            sourceAudioKbps = video.audioBitrateKbps,
                            outputAudioKbps = when {
                                effectiveConfig.outputMode == OutputMode.EXTRACT_AUDIO_MP3 ||
                                    effectiveConfig.outputMode == OutputMode.EXTRACT_AUDIO_M4A ->
                                    if (effectiveConfig.extractAudioLosslessCopy) video.audioBitrateKbps else effectiveConfig.extractAudioBitrateKbps
                                effectiveConfig.audioMode == AudioMode.MUTE -> 0
                                effectiveConfig.audioMode == AudioMode.COPY -> video.audioBitrateKbps
                                else -> effectiveConfig.audioMode.bitrateKbps ?: 128
                            },
                            durationMs = (est.effectiveDurationSec * 1000f).toLong().coerceAtLeast(0L),
                            rfUsed = effectiveConfig.rf
                        )
                        prefsRepo.addCompressionRecord(record)
                        latestCompleted = record
                    }
                }

                _progress.value = _progress.value.copy(
                    state = CompressionState.COMPLETED,
                    progressFraction = 1f,
                    etaSeconds = 0,
                    latestResult = latestCompleted
                )
            } catch (_: CancellationException) {
                _progress.value = _progress.value.copy(
                    state = CompressionState.CANCELLED,
                    progressFraction = 0f
                )
            } catch (_: CompressionCancelledException) {
                _progress.value = _progress.value.copy(
                    state = CompressionState.CANCELLED,
                    progressFraction = 0f
                )
            } catch (t: Throwable) {
                AppBugLogger.logError(
                    category = "COORDINATOR",
                    title = "Compression queue failed on $activeVideoName",
                    details = buildString {
                        appendLine("Engine: $activeEngine | Codec: ${config.codec} | Container: ${config.container} | Mode: ${config.outputMode}")
                        appendLine("Resolution: ${config.resolution} | RF: ${config.rf} | Preset: ${config.preset}")
                        appendLine("Error: ${t.javaClass.simpleName}: ${t.message}")
                        append(t.stackTraceToString())
                    }
                )
                _progress.value = _progress.value.copy(
                    state = CompressionState.FAILED,
                    errorMessage = t.message ?: t.javaClass.simpleName
                )
            } finally {
                activeSw = null
                activeHw = null
            }
        }
    }

    private suspend fun runSoftwareEncode(
        context: Context,
        sw: SoftwareFfmpegCompressor,
        video: VideoInfo,
        config: CompressionConfig,
        outputFile: File,
        index: Int,
        totalCount: Int,
        fallbackTriggered: Boolean,
        est: CompressionEstimate,
        resLabel: String
    ): File {
        val startMs = System.currentTimeMillis()
        val thermal = readThermalLevel(context)
        val threadCap = threadCapFor(thermal)

        return sw.encode(
            video = video,
            config = config,
            outputFile = outputFile,
            preview5s = false,
            maxThreads = threadCap
        ) { upd ->
            val curThermal = readThermalLevel(context)
            val elapsedSec = ((System.currentTimeMillis() - startMs) / 1000f).coerceAtLeast(0.5f)
            val eta = if (upd.progress > 0.02f) {
                ((elapsedSec / upd.progress) * (1f - upd.progress)).roundToInt().coerceAtLeast(1)
            } else {
                est.estimatedTimeSec
            }

            _progress.value = CompressionProgress(
                state = CompressionState.RUNNING,
                currentFileName = video.displayName,
                currentIndex = index,
                totalCount = totalCount,
                progressFraction = upd.progress,
                writtenMb = upd.writtenBytes / (1024f * 1024f),
                currentFps = upd.fps,
                speedMultiplier = upd.speed,
                elapsedSeconds = elapsedSec.roundToInt(),
                etaSeconds = eta,
                thermalLevel = curThermal,
                activeEngine = CompressionEngine.SOFTWARE_FFMPEG,
                activeCodec = config.codec,
                activeRf = config.rf,
                fallbackNotice = fallbackTriggered,
                sourceMb = est.effectiveSourceMb,
                estimatedOutputMb = est.estimatedOutputMb,
                targetResolutionLabel = resLabel,
                sourceResolutionBadge = video.resolutionBadge,
                outputContainerLabel = HandBrakeCommandBuilder.outputExtension(config).uppercase(),
                outputMode = config.outputMode
            )
        }
    }

    private suspend fun runHardwareEncode(
        context: Context,
        hw: HardwareMedia3Compressor,
        video: VideoInfo,
        config: CompressionConfig,
        outputFile: File,
        index: Int,
        totalCount: Int,
        est: CompressionEstimate,
        resLabel: String
    ): File {
        val startMs = System.currentTimeMillis()
        return hw.encode(video, config, outputFile, preview5s = false) { upd ->
            val elapsedSec = ((System.currentTimeMillis() - startMs) / 1000f).coerceAtLeast(0.5f)
            val eta = if (upd.progress > 0.02f) {
                ((elapsedSec / upd.progress) * (1f - upd.progress)).roundToInt().coerceAtLeast(1)
            } else {
                est.estimatedTimeSec
            }
            _progress.value = CompressionProgress(
                state = CompressionState.RUNNING,
                currentFileName = video.displayName,
                currentIndex = index,
                totalCount = totalCount,
                progressFraction = upd.progress,
                writtenMb = upd.writtenBytes / (1024f * 1024f),
                currentFps = est.estimatedSpeedFps.toFloat(),
                speedMultiplier = (est.estimatedSpeedFps / video.fps.coerceAtLeast(24f)),
                elapsedSeconds = elapsedSec.roundToInt(),
                etaSeconds = eta,
                thermalLevel = readThermalLevel(context),
                activeEngine = CompressionEngine.HARDWARE_MEDIACODEC,
                activeCodec = config.codec,
                activeRf = config.rf,
                sourceMb = est.effectiveSourceMb,
                estimatedOutputMb = est.estimatedOutputMb,
                targetResolutionLabel = resLabel,
                sourceResolutionBadge = video.resolutionBadge,
                outputContainerLabel = config.container.label,
                outputMode = config.outputMode
            )
        }
    }

    private fun threadCapFor(thermal: ThermalLevel): Int? = when (thermal) {
        ThermalLevel.HOT -> 4
        ThermalLevel.WARM -> 6
        ThermalLevel.NORMAL -> null
    }

    fun cancel() {
        activeSw?.cancel()
        activeHw?.cancel()
        activeJob?.cancel()
        _progress.value = _progress.value.copy(
            state = CompressionState.CANCELLED,
            progressFraction = 0f
        )
    }

    fun retryLast(context: Context) {
        if (lastQueue.isNotEmpty()) {
            startQueue(context, lastQueue, lastConfig, lastPerVideoConfigs, lastCustomOutputName)
        }
    }

    fun resetToIdle() {
        if (_progress.value.state != CompressionState.RUNNING) {
            _progress.value = CompressionProgress()
        }
    }

    private fun readThermalLevel(context: Context): ThermalLevel {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return ThermalLevel.NORMAL
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return ThermalLevel.NORMAL
        return when (pm.currentThermalStatus) {
            PowerManager.THERMAL_STATUS_NONE,
            PowerManager.THERMAL_STATUS_LIGHT -> ThermalLevel.NORMAL
            PowerManager.THERMAL_STATUS_MODERATE -> ThermalLevel.WARM
            else -> ThermalLevel.HOT
        }
    }
}
