package com.pocketbrake.app.engine

import android.content.Context
import android.os.Build
import android.os.PowerManager
import com.pocketbrake.app.data.PreferencesAndHistoryRepository
import com.pocketbrake.app.model.CompressionConfig
import com.pocketbrake.app.model.CompressionEngine
import com.pocketbrake.app.model.CompressionProgress
import com.pocketbrake.app.model.CompressionRecord
import com.pocketbrake.app.model.CompressionState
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
 * Keeps live progress synchronized even if the user minimizes or closes the Activity.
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

    fun currentQueue(): List<VideoInfo> = lastQueue

    fun startQueue(
        context: Context,
        videos: List<VideoInfo>,
        config: CompressionConfig
    ) {
        if (videos.isEmpty()) return
        val appCtx = context.applicationContext
        activeJob?.cancel()

        lastQueue = videos
        lastConfig = config

        val sw = SoftwareFfmpegCompressor(appCtx)
        val hw = HardwareMedia3Compressor(appCtx)
        val outputManager = MediaStoreOutputManager(appCtx)
        val prefsRepo = PreferencesAndHistoryRepository(appCtx)

        activeSw = sw
        activeHw = hw

        activeJob = scope.launch {
            var latestCompleted: CompressionRecord? = null

            try {
                for ((index, video) in videos.withIndex()) {
                    val tempOut = File(appCtx.cacheDir, "pb_work_${System.currentTimeMillis()}.mp4")
                    val startTimeMs = System.currentTimeMillis()
                    var currentEngine = config.engine
                    var fallbackTriggered = false

                    _progress.value = CompressionProgress(
                        state = CompressionState.RUNNING,
                        currentFileName = video.displayName,
                        currentIndex = index,
                        totalCount = videos.size,
                        progressFraction = 0f,
                        writtenMb = 0f,
                        currentFps = 0f,
                        etaSeconds = HandBrakeCommandBuilder.estimate(video, config).estimatedTimeSec,
                        thermalLevel = readThermalLevel(appCtx),
                        activeEngine = currentEngine,
                        activeCodec = config.codec,
                        activeRf = config.rf
                    )

                    val encodedFile = try {
                        if (currentEngine == CompressionEngine.HARDWARE_MEDIACODEC) {
                            runHardwareEncode(appCtx, hw, video, config, tempOut, index, videos.size)
                        } else {
                            runSoftwareEncode(appCtx, sw, video, config, tempOut, index, videos.size, false)
                        }
                    } catch (e: Throwable) {
                        if (e is CancellationException || e is CompressionCancelledException) {
                            tempOut.delete()
                            throw e
                        }
                        // Seamless fallback to HandBrake x264 software engine if hardware rejects stream
                        if (currentEngine == CompressionEngine.HARDWARE_MEDIACODEC) {
                            tempOut.delete()
                            currentEngine = CompressionEngine.SOFTWARE_FFMPEG
                            fallbackTriggered = true
                            val fallbackCfg = config.copy(engine = CompressionEngine.SOFTWARE_FFMPEG)
                            runSoftwareEncode(appCtx, sw, video, fallbackCfg, tempOut, index, videos.size, true)
                        } else {
                            tempOut.delete()
                            throw e
                        }
                    }

                    val elapsedMs = (System.currentTimeMillis() - startTimeMs).coerceAtLeast(1000L)
                    val compressedBytes = encodedFile.length()
                    val galleryUri = outputManager.saveToGallery(encodedFile, video.displayName)
                    encodedFile.delete()

                    val resLabel = config.resolution.shortSidePx?.let { "${it}p" } ?: video.resolutionBadge
                    val record = CompressionRecord(
                        id = UUID.randomUUID().toString(),
                        fileName = video.displayName,
                        sourceUriString = video.uri?.toString().orEmpty(),
                        outputUriString = galleryUri.toString(),
                        originalBytes = video.sizeBytes,
                        compressedBytes = compressedBytes,
                        engine = currentEngine,
                        codec = config.codec,
                        resolutionLabel = resLabel,
                        elapsedMs = elapsedMs,
                        timestampMs = System.currentTimeMillis()
                    )
                    prefsRepo.addCompressionRecord(record)
                    latestCompleted = record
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
        fallbackTriggered: Boolean
    ): File {
        val startMs = System.currentTimeMillis()
        val thermal = readThermalLevel(context)
        val threadCap = when (thermal) {
            ThermalLevel.HOT -> 4
            ThermalLevel.WARM -> 6
            ThermalLevel.NORMAL -> null
        }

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
                HandBrakeCommandBuilder.estimate(video, config).estimatedTimeSec
            }

            _progress.value = CompressionProgress(
                state = CompressionState.RUNNING,
                currentFileName = video.displayName,
                currentIndex = index,
                totalCount = totalCount,
                progressFraction = upd.progress,
                writtenMb = upd.writtenBytes / (1024f * 1024f),
                currentFps = upd.fps,
                etaSeconds = eta,
                thermalLevel = curThermal,
                activeEngine = CompressionEngine.SOFTWARE_FFMPEG,
                activeCodec = config.codec,
                activeRf = config.rf,
                fallbackNotice = fallbackTriggered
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
        totalCount: Int
    ): File {
        val startMs = System.currentTimeMillis()
        val est = HandBrakeCommandBuilder.estimate(video, config)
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
                etaSeconds = eta,
                thermalLevel = readThermalLevel(context),
                activeEngine = CompressionEngine.HARDWARE_MEDIACODEC,
                activeCodec = config.codec,
                activeRf = config.rf
            )
        }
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
            startQueue(context, lastQueue, lastConfig)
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
