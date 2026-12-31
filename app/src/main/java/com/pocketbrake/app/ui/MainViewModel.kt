package com.pocketbrake.app.ui

import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pocketbrake.app.BuildConfig
import com.pocketbrake.app.data.AppBugLogger
import com.pocketbrake.app.data.BugLogEntry
import com.pocketbrake.app.data.PreferencesAndHistoryRepository
import com.pocketbrake.app.data.UpdateCheckResult
import com.pocketbrake.app.data.UpdateChecker
import com.pocketbrake.app.data.UpdateDownloadState
import com.pocketbrake.app.data.UpdateDownloader
import com.pocketbrake.app.data.UserPreferencesState
import com.pocketbrake.app.engine.CompressionCoordinator
import com.pocketbrake.app.engine.HandBrakeCommandBuilder
import com.pocketbrake.app.engine.HardwareMedia3Compressor
import com.pocketbrake.app.engine.MediaStoreOutputManager
import com.pocketbrake.app.engine.SoftwareFfmpegCompressor
import com.pocketbrake.app.engine.VideoProbeRepository
import com.pocketbrake.app.model.AppAppearance
import com.pocketbrake.app.model.AppFontStyle
import com.pocketbrake.app.model.AppIconStyle
import com.pocketbrake.app.model.AppLanguage
import com.pocketbrake.app.model.AppThemePalette
import com.pocketbrake.app.model.AudioMode
import com.pocketbrake.app.model.AudioStudioTab
import com.pocketbrake.app.model.CompressionConfig
import com.pocketbrake.app.model.CompressionEngine
import com.pocketbrake.app.model.CompressionPreset
import com.pocketbrake.app.model.CompressionProgress
import com.pocketbrake.app.model.CompressionRecord
import com.pocketbrake.app.model.DraftProject
import com.pocketbrake.app.model.ImageStudioTab
import com.pocketbrake.app.model.OutputContainer
import com.pocketbrake.app.model.OutputMode
import com.pocketbrake.app.model.QualityCompareKind
import com.pocketbrake.app.model.VideoInfo
import com.pocketbrake.app.service.CompressionForegroundService
import com.pocketbrake.app.ui.screens.Preview5sState
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

enum class AppRoute {
    HOME,
    STUDIO,
    PROCESSING,
    RESULT,
    SETTINGS,
    SETTINGS_APPEARANCE,
    SETTINGS_LANGUAGE,
    SETTINGS_DEFAULT_QUALITY,
    SETTINGS_ABOUT,
    BUG_LOGS,
    AUDIO_STUDIO,
    IMAGE_STUDIO,
    MEDIA_INFO,
    QUALITY_COMPARE
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val probeRepo = VideoProbeRepository(application)
    private val prefsRepo = PreferencesAndHistoryRepository(application)
    private val outputManager = MediaStoreOutputManager(application)

    val preferences: StateFlow<UserPreferencesState> = prefsRepo.stateFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = UserPreferencesState()
    )

    val compressionProgress: StateFlow<CompressionProgress> = CompressionCoordinator.progress
    val bugLogs: StateFlow<List<BugLogEntry>> = AppBugLogger.logs

    private val _route = MutableStateFlow(AppRoute.HOME)
    val route: StateFlow<AppRoute> = _route.asStateFlow()

    private val _selectedVideos = MutableStateFlow<List<VideoInfo>>(emptyList())
    val selectedVideos: StateFlow<List<VideoInfo>> = _selectedVideos.asStateFlow()

    private val _isProbing = MutableStateFlow(false)
    val isProbing: StateFlow<Boolean> = _isProbing.asStateFlow()

    private val _config = MutableStateFlow(CompressionConfig())
    val config: StateFlow<CompressionConfig> = _config.asStateFlow()

    private val _batchIndividualMode = MutableStateFlow(false)
    val batchIndividualMode: StateFlow<Boolean> = _batchIndividualMode.asStateFlow()

    private val _activeVideoIndex = MutableStateFlow(0)
    val activeVideoIndex: StateFlow<Int> = _activeVideoIndex.asStateFlow()

    private val _perVideoConfigs = MutableStateFlow<Map<Int, CompressionConfig>>(emptyMap())
    val perVideoConfigs: StateFlow<Map<Int, CompressionConfig>> = _perVideoConfigs.asStateFlow()

    private val _previewState = MutableStateFlow<Preview5sState>(Preview5sState.Hidden)
    val previewState: StateFlow<Preview5sState> = _previewState.asStateFlow()

    private val _activeResult = MutableStateFlow<CompressionRecord?>(null)
    val activeResult: StateFlow<CompressionRecord?> = _activeResult.asStateFlow()

    private val _comparisonFrames = MutableStateFlow<Pair<Bitmap?, Bitmap?>>(null to null)
    val comparisonFrames: StateFlow<Pair<Bitmap?, Bitmap?>> = _comparisonFrames.asStateFlow()

    private val _comparisonFraction = MutableStateFlow(0.30f)
    val comparisonFraction: StateFlow<Float> = _comparisonFraction.asStateFlow()

    sealed interface AudioExtractPreviewState {
        data object Hidden : AudioExtractPreviewState
        data object Loading : AudioExtractPreviewState
        data class Ready(
            val sample: SoftwareFfmpegCompressor.AudioExtractSampleResult,
            val specLabel: String
        ) : AudioExtractPreviewState
        data class Error(val message: String) : AudioExtractPreviewState
    }

    private val _audioExtractPreviewState = MutableStateFlow<AudioExtractPreviewState>(AudioExtractPreviewState.Hidden)
    val audioExtractPreviewState: StateFlow<AudioExtractPreviewState> = _audioExtractPreviewState.asStateFlow()

    private var previewJob: Job? = null
    private var audioPreviewJob: Job? = null
    private var activeDraftId: String? = null
    private var filmstripJob: Job? = null
    private var comparisonJob: Job? = null
    private var bugLogsReturnRoute: AppRoute = AppRoute.HOME
    private var mediaInfoReturnRoute: AppRoute = AppRoute.HOME

    private val _audioStudioInitialTab = MutableStateFlow(AudioStudioTab.COMPRESS)
    val audioStudioInitialTab: StateFlow<AudioStudioTab> = _audioStudioInitialTab.asStateFlow()

    private val _audioStudioInitialUris = MutableStateFlow<List<Uri>>(emptyList())
    val audioStudioInitialUris: StateFlow<List<Uri>> = _audioStudioInitialUris.asStateFlow()

    private val _imageStudioInitialTab = MutableStateFlow(ImageStudioTab.COMPRESS)
    val imageStudioInitialTab: StateFlow<ImageStudioTab> = _imageStudioInitialTab.asStateFlow()

    private val _imageStudioInitialUris = MutableStateFlow<List<Uri>>(emptyList())
    val imageStudioInitialUris: StateFlow<List<Uri>> = _imageStudioInitialUris.asStateFlow()

    private val _qualityCompareKind = MutableStateFlow(QualityCompareKind.VIDEO)
    val qualityCompareKind: StateFlow<QualityCompareKind> = _qualityCompareKind.asStateFlow()

    private val _mediaInfoInitialUri = MutableStateFlow<Uri?>(null)
    val mediaInfoInitialUri: StateFlow<Uri?> = _mediaInfoInitialUri.asStateFlow()

    private val _homeTabIndex = MutableStateFlow(0)
    val homeTabIndex: StateFlow<Int> = _homeTabIndex.asStateFlow()

    fun setHomeTabIndex(index: Int) {
        _homeTabIndex.value = index.coerceIn(0, 3)
    }

    private val _toolsFilterIndex = MutableStateFlow(0)
    val toolsFilterIndex: StateFlow<Int> = _toolsFilterIndex.asStateFlow()

    private val _toolsScrollIndex = MutableStateFlow(0)
    val toolsScrollIndex: StateFlow<Int> = _toolsScrollIndex.asStateFlow()

    private val _toolsScrollOffset = MutableStateFlow(0)
    val toolsScrollOffset: StateFlow<Int> = _toolsScrollOffset.asStateFlow()

    fun setToolsFilterIndex(index: Int) {
        _toolsFilterIndex.value = index.coerceIn(0, 3)
    }

    fun saveToolsScrollPosition(index: Int, offset: Int) {
        _toolsScrollIndex.value = index.coerceAtLeast(0)
        _toolsScrollOffset.value = offset.coerceAtLeast(0)
    }

    private val _studioInitialProTab = MutableStateFlow<Int?>(null)
    val studioInitialProTab: StateFlow<Int?> = _studioInitialProTab.asStateFlow()

    private val _isFocusedToolMode = MutableStateFlow(false)
    val isFocusedToolMode: StateFlow<Boolean> = _isFocusedToolMode.asStateFlow()

    private val _mediaInfoMimeFilter = MutableStateFlow("*/*")
    val mediaInfoMimeFilter: StateFlow<String> = _mediaInfoMimeFilter.asStateFlow()

    private val _bannerUpdate = MutableStateFlow<UpdateCheckResult.UpdateAvailable?>(null)
    val bannerUpdate: StateFlow<UpdateCheckResult.UpdateAvailable?> = _bannerUpdate.asStateFlow()

    init {
        viewModelScope.launch {
            runCatching { UpdateChecker.checkLatestRelease(BuildConfig.VERSION_NAME) }
                .getOrNull()
                ?.let { res ->
                    if (res is UpdateCheckResult.UpdateAvailable) {
                        _bannerUpdate.value = res
                    }
                }
        }
    }

    fun loadPickedVideos(
        uris: List<Uri>,
        initialMode: OutputMode = OutputMode.COMPRESS_VIDEO,
        openProTab: Int? = null,
        focusedToolMode: Boolean = false
    ) {
        if (uris.isEmpty()) return
        filmstripJob?.cancel()
        val resolver = getApplication<Application>().contentResolver
        uris.forEach { uri ->
            runCatching {
                resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        _studioInitialProTab.value = openProTab
        _isFocusedToolMode.value = focusedToolMode
        _route.value = AppRoute.STUDIO
        _isProbing.value = true
        _selectedVideos.value = emptyList()
        _batchIndividualMode.value = false
        _activeVideoIndex.value = 0
        _perVideoConfigs.value = emptyMap()
        // Always start from safe Smart Auto defaults (step-down res, RF 25..28, Medium speed, smart audio)
        _config.value = CompressionConfig(
            outputMode = initialMode,
            trimStartMs = 0L,
            trimEndMs = null
        )
        _previewState.value = Preview5sState.Hidden

        viewModelScope.launch {
            val probed = uris.mapNotNull { uri ->
                runCatching { probeRepo.probe(uri) }
                    .onFailure { t ->
                        AppBugLogger.logError(
                            category = "PROBE",
                            title = "Failed to probe picked video",
                            details = "URI=$uri\n${t.javaClass.simpleName}: ${t.message}\n${t.stackTraceToString()}"
                        )
                    }
                    .getOrNull()
            }
            _selectedVideos.value = probed
            _isProbing.value = false
            if (probed.isEmpty()) {
                _route.value = AppRoute.HOME
                return@launch
            }

            val first = probed.first()
            val prefSpeed = preferences.value.defaultEncoderSpeed
            val smartMap = probed.mapIndexed { idx, info ->
                idx to HandBrakeCommandBuilder.smartDefaultsFor(info, initialMode, prefSpeed)
            }.toMap()
            _perVideoConfigs.value = smartMap
            _activeVideoIndex.value = 0
            _config.value = smartMap[0] ?: HandBrakeCommandBuilder.smartDefaultsFor(first, initialMode, prefSpeed)
            val firstUri = first.uri
            if (firstUri != null) {
                filmstripJob = viewModelScope.launch {
                    val frames = probeRepo.extractFilmstrip(firstUri, first.durationMs, count = 7)
                    if (frames.isNotEmpty()) {
                        _selectedVideos.value = _selectedVideos.value.mapIndexed { idx, info ->
                            if (idx == 0 && info.uri == firstUri) {
                                info.copy(filmstripFrames = frames)
                            } else {
                                info
                            }
                        }
                    }
                }
            }
        }
    }

    fun navigateTo(route: AppRoute) {
        _route.value = route
    }

    fun consumeStudioInitialProTab() {
        _studioInitialProTab.value = null
    }

    fun openAudioStudio(tab: AudioStudioTab, initialUris: List<Uri> = emptyList()) {
        val resolver = getApplication<Application>().contentResolver
        initialUris.forEach { uri ->
            runCatching { resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        }
        _audioStudioInitialTab.value = tab
        _audioStudioInitialUris.value = initialUris
        _route.value = AppRoute.AUDIO_STUDIO
    }

    fun openImageStudio(tab: ImageStudioTab, initialUris: List<Uri> = emptyList()) {
        val resolver = getApplication<Application>().contentResolver
        initialUris.forEach { uri ->
            runCatching { resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        }
        _imageStudioInitialTab.value = tab
        _imageStudioInitialUris.value = initialUris
        _route.value = AppRoute.IMAGE_STUDIO
    }

    fun openQualityCompare(kind: QualityCompareKind) {
        _qualityCompareKind.value = kind
        _route.value = AppRoute.QUALITY_COMPARE
    }

    fun openMediaInfo(uri: Uri? = null, mimeFilter: String = "*/*") {
        if (_route.value != AppRoute.MEDIA_INFO) {
            mediaInfoReturnRoute = _route.value
        }
        _mediaInfoInitialUri.value = uri
        _mediaInfoMimeFilter.value = mimeFilter
        _route.value = AppRoute.MEDIA_INFO
    }

    fun closeMediaInfo() {
        _route.value = mediaInfoReturnRoute
    }

    fun moveSelectedVideo(fromIndex: Int, toIndex: Int) {
        val current = _selectedVideos.value.toMutableList()
        if (fromIndex !in current.indices || toIndex !in current.indices || fromIndex == toIndex) return
        val item = current.removeAt(fromIndex)
        current.add(toIndex, item)
        _selectedVideos.value = current

        val oldMap = _perVideoConfigs.value
        val newMap = mutableMapOf<Int, CompressionConfig>()
        val order = oldMap.keys.sorted().map { it to oldMap[it] }.toMutableList()
        if (order.size == current.size) {
            val movedCfg = order.removeAt(fromIndex).second
            order.add(toIndex, toIndex to movedCfg)
            order.forEachIndexed { idx, (_, cfg) ->
                if (cfg != null) newMap[idx] = cfg
            }
            _perVideoConfigs.value = newMap
        }

        val oldMuted = _config.value.mergeMutedClipIndices
        val oldVols = _config.value.mergeClipVolumes
        if (oldMuted.isNotEmpty() || oldVols.isNotEmpty()) {
            val remappedMuted = mutableSetOf<Int>()
            val remappedVols = mutableMapOf<Int, Float>()
            for (newIdx in 0 until current.size) {
                val oldIdx = when {
                    newIdx == toIndex -> fromIndex
                    fromIndex < toIndex && newIdx in fromIndex until toIndex -> newIdx + 1
                    fromIndex > toIndex && newIdx in (toIndex + 1)..fromIndex -> newIdx - 1
                    else -> newIdx
                }
                if (oldIdx in oldMuted) remappedMuted.add(newIdx)
                oldVols[oldIdx]?.let { remappedVols[newIdx] = it }
            }
            _config.value = _config.value.copy(
                mergeMutedClipIndices = remappedMuted,
                mergeClipVolumes = remappedVols
            )
        }
    }

    fun dismissUpdateBanner() {
        _bannerUpdate.value = null
    }

    fun openBugLogs() {
        val current = _route.value
        if (current != AppRoute.BUG_LOGS) {
            bugLogsReturnRoute = current
            _route.value = AppRoute.BUG_LOGS
        }
    }

    fun closeBugLogs() {
        _route.value = bugLogsReturnRoute
    }

    fun setBatchIndividualMode(enabled: Boolean) {
        _batchIndividualMode.value = enabled
        val videos = _selectedVideos.value
        if (enabled && videos.isNotEmpty()) {
            val idx = _activeVideoIndex.value.coerceIn(0, videos.lastIndex)
            _activeVideoIndex.value = idx
            val curMap = _perVideoConfigs.value.toMutableMap()
            videos.forEachIndexed { i, v ->
                if (i !in curMap) {
                    curMap[i] = HandBrakeCommandBuilder.clampResolutionForSource(_config.value, v)
                }
            }
            _perVideoConfigs.value = curMap
            _config.value = curMap[idx] ?: _config.value
        }
    }

    fun selectBatchVideoIndex(index: Int) {
        val videos = _selectedVideos.value
        if (index !in videos.indices) return
        // Save current active edits before switching
        if (_batchIndividualMode.value) {
            val saved = _perVideoConfigs.value.toMutableMap()
            saved[_activeVideoIndex.value] = _config.value
            _perVideoConfigs.value = saved
        }
        _activeVideoIndex.value = index
        val targetVideo = videos[index]
        _config.value = _perVideoConfigs.value[index]
            ?: HandBrakeCommandBuilder.smartDefaultsFor(targetVideo, _config.value.outputMode)
    }

    fun updateConfig(newConfig: CompressionConfig) {
        _config.value = newConfig
        if (_batchIndividualMode.value) {
            val updated = _perVideoConfigs.value.toMutableMap()
            updated[_activeVideoIndex.value] = newConfig
            _perVideoConfigs.value = updated
        }
    }

    fun selectPreset(preset: CompressionPreset) {
        val next = HandBrakeCommandBuilder.applyPreset(_config.value, preset)
        updateConfig(next)
    }

    fun resetConfig() {
        val videos = _selectedVideos.value
        val activeIdx = _activeVideoIndex.value.coerceIn(0, (videos.size - 1).coerceAtLeast(0))
        val targetVideo = videos.getOrNull(activeIdx)
        val next = if (targetVideo != null) {
            HandBrakeCommandBuilder.smartDefaultsFor(targetVideo, _config.value.outputMode, preferences.value.defaultEncoderSpeed)
                .copy(trimStartMs = _config.value.trimStartMs, trimEndMs = _config.value.trimEndMs)
        } else {
            CompressionConfig(
                outputMode = _config.value.outputMode,
                speed = preferences.value.defaultEncoderSpeed,
                trimStartMs = _config.value.trimStartMs,
                trimEndMs = _config.value.trimEndMs
            )
        }
        updateConfig(next)
    }

    fun run5sPreview() {
        val video = _selectedVideos.value.firstOrNull() ?: return
        previewJob?.cancel()
        _previewState.value = Preview5sState.Loading

        previewJob = viewModelScope.launch {
            val activeCfg = _config.value
            val outFile = File(getApplication<Application>().cacheDir, "preview_5s.${activeCfg.container.ext}")
            try {
                if (activeCfg.engine == CompressionEngine.HARDWARE_MEDIACODEC &&
                    activeCfg.container == OutputContainer.MP4
                ) {
                    val hw = HardwareMedia3Compressor(getApplication())
                    hw.encode(video, activeCfg, outFile, preview5s = true) {}
                } else {
                    val sw = SoftwareFfmpegCompressor(getApplication())
                    sw.encode(video, activeCfg, outFile, preview5s = true) {}
                }
                val sizeMb = outFile.length() / (1024f * 1024f)
                _previewState.value = Preview5sState.Ready(outFile, sizeMb)
            } catch (t: Throwable) {
                AppBugLogger.logError(
                    category = "PREVIEW_5S",
                    title = "5s preview render failed for ${video.displayName}",
                    details = "${t.javaClass.simpleName}: ${t.message}\n${t.stackTraceToString()}"
                )
                _previewState.value = Preview5sState.Error(t.message ?: "Preview failed")
            }
        }
    }

    fun dismiss5sPreview() {
        previewJob?.cancel()
        _previewState.value = Preview5sState.Hidden
    }

    fun startCompression(customOutputName: String? = null) {
        val list = _selectedVideos.value
        if (list.isEmpty()) return
        AppBugLogger.logInfo(
            category = "COMPRESS",
            title = "Start queue: ${list.size} video(s)",
            details = "Engine=${_config.value.engine} | Codec=${_config.value.codec} | Container=${_config.value.container} | RF=${_config.value.rf}"
        )
        _previewState.value = Preview5sState.Hidden
        _audioExtractPreviewState.value = AudioExtractPreviewState.Hidden
        _route.value = AppRoute.PROCESSING
        val ctx = getApplication<Application>()
        val draftToDelete = activeDraftId
        activeDraftId = null
        if (draftToDelete != null) {
            viewModelScope.launch { prefsRepo.deleteDraft(draftToDelete) }
        }
        val perMap = if (_batchIndividualMode.value && _config.value.outputMode != OutputMode.MERGE_VIDEOS) {
            _perVideoConfigs.value.toMutableMap().apply {
                this[_activeVideoIndex.value] = _config.value
            }
        } else {
            emptyMap()
        }
        CompressionCoordinator.startQueue(ctx, list, _config.value, perMap, customOutputName)
        CompressionForegroundService.start(ctx)
    }

    fun cancelCompression() {
        AppBugLogger.logWarn("COMPRESS", "Cancelled by user", "")
        CompressionCoordinator.cancel()
        _route.value = if (_selectedVideos.value.isNotEmpty()) AppRoute.STUDIO else AppRoute.HOME
    }

    fun retryCompression() {
        AppBugLogger.logInfo("COMPRESS", "Retry last queue", "")
        val ctx = getApplication<Application>()
        CompressionCoordinator.retryLast(ctx)
        CompressionForegroundService.start(ctx)
    }

    fun openResult(record: CompressionRecord) {
        _activeResult.value = record
        _comparisonFraction.value = 0.30f
        _route.value = AppRoute.RESULT
    }

    fun setComparisonFrameFraction(fraction: Float) {
        val clamped = fraction.coerceIn(0.05f, 0.90f)
        _comparisonFraction.value = clamped
        _activeResult.value?.let { loadComparisonFrames(it, clamped) }
    }

    private fun loadComparisonFrames(record: CompressionRecord, fraction: Float = 0.30f) {
        comparisonJob?.cancel()
        _comparisonFrames.value = null to null
        if (record.originalDeleted || record.sourceUriString.isBlank() || record.outputUriString.isBlank()) {
            return
        }
        comparisonJob = viewModelScope.launch {
            val origUri = runCatching { Uri.parse(record.sourceUriString) }.getOrNull() ?: return@launch
            val compUri = runCatching { Uri.parse(record.outputUriString) }.getOrNull() ?: return@launch
            val origDeferred = async { probeRepo.extractComparisonFrameAtFraction(origUri, fraction, maxDim = 960) }
            val compDeferred = async { probeRepo.extractComparisonFrameAtFraction(compUri, fraction, maxDim = 960) }
            _comparisonFrames.value = origDeferred.await() to compDeferred.await()
        }
    }

    fun finishResultAndReturnHome() {
        comparisonJob?.cancel()
        _comparisonFrames.value = null to null
        CompressionCoordinator.resetToIdle()
        _activeResult.value = null
        _route.value = AppRoute.HOME
    }

    fun buildShareIntent(record: CompressionRecord): Intent {
        return outputManager.createShareIntent(
            Uri.parse(record.outputUriString),
            record.outputMimeType.ifBlank { record.outputContainer.mimeType }
        )
    }

    fun deleteOriginal(record: CompressionRecord): MediaStoreOutputManager.DeleteResult {
        val res = outputManager.deleteOriginalVideo(Uri.parse(record.sourceUriString))
        if (res is MediaStoreOutputManager.DeleteResult.Deleted) {
            onOriginalDeleteConfirmed(record.id)
        }
        return res
    }

    fun deleteOutput(record: CompressionRecord): MediaStoreOutputManager.DeleteResult {
        val outUri = runCatching { Uri.parse(record.outputUriString) }.getOrNull()
            ?: return MediaStoreOutputManager.DeleteResult.Failed
        val res = outputManager.deleteOutputFile(outUri)
        if (res is MediaStoreOutputManager.DeleteResult.Deleted) {
            onOutputDeleteConfirmed(record.id)
        }
        return res
    }

    fun onOutputDeleteConfirmed(recordId: String) {
        viewModelScope.launch {
            prefsRepo.removeCompressionRecord(recordId)
            comparisonJob?.cancel()
            _comparisonFrames.value = null to null
            CompressionCoordinator.resetToIdle()
            _activeResult.value = null
            _route.value = if (_selectedVideos.value.isNotEmpty()) AppRoute.STUDIO else AppRoute.HOME
        }
    }

    fun onOriginalDeleteConfirmed(recordId: String) {
        viewModelScope.launch {
            prefsRepo.markOriginalDeleted(recordId)
            _activeResult.value?.let { cur ->
                if (cur.id == recordId) {
                    _activeResult.value = cur.copy(originalDeleted = true)
                    _comparisonFrames.value = null to null
                }
            }
        }
    }

    fun downloadBugLogTxt(): Result<String> {
        return AppBugLogger.saveTxtToDownloads(getApplication())
    }

    fun buildShareBugLogIntent(): Intent {
        return AppBugLogger.createShareTxtIntent(getApplication())
    }

    fun getBugLogTxtText(): String {
        return AppBugLogger.buildFullTxtReport(getApplication())
    }

    fun clearBugLogs() {
        AppBugLogger.clear()
    }

    fun clearHistory() {
        viewModelScope.launch {
            prefsRepo.clearHistory()
            AppBugLogger.logInfo("SETTINGS", "Compression history & stats cleared", "")
        }
    }

    fun clearHistoryParts(clearVideos: Boolean, resetStats: Boolean) {
        viewModelScope.launch {
            if (clearVideos && resetStats) {
                prefsRepo.clearHistory()
            } else if (clearVideos) {
                prefsRepo.clearRecentVideosOnly()
            } else if (resetStats) {
                prefsRepo.resetStatisticsOnly()
            }
            AppBugLogger.logInfo(
                "SETTINGS",
                "Cleared history parts (videos=$clearVideos, stats=$resetStats)",
                ""
            )
        }
    }

    fun setKeepScreenOn(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setKeepScreenOn(enabled) }
    }

    fun setDefaultEncoderSpeed(speed: com.pocketbrake.app.model.EncoderSpeed) {
        viewModelScope.launch { prefsRepo.setDefaultEncoderSpeed(speed) }
    }

    fun setHomeAddButtonScale(scale: Float) {
        viewModelScope.launch { prefsRepo.setHomeAddButtonScale(scale) }
    }

    fun updateDefaultConfig(config: CompressionConfig) {
        viewModelScope.launch { prefsRepo.setDefaultConfig(config) }
    }

    sealed interface UpdateUiState {
        data object Idle : UpdateUiState
        data object Checking : UpdateUiState
        data class Result(val result: UpdateCheckResult) : UpdateUiState
    }

    private val _updateState = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    val updateState: StateFlow<UpdateUiState> = _updateState.asStateFlow()

    private val _updateDownloadState = MutableStateFlow<UpdateDownloadState>(UpdateDownloadState.Idle)
    val updateDownloadState: StateFlow<UpdateDownloadState> = _updateDownloadState.asStateFlow()
    private var updateDownloadJob: Job? = null

    fun checkForUpdates() {
        if (_updateState.value is UpdateUiState.Checking) return
        _updateState.value = UpdateUiState.Checking
        viewModelScope.launch {
            val res = UpdateChecker.checkLatestRelease(BuildConfig.VERSION_NAME)
            _updateState.value = UpdateUiState.Result(res)
            if (res is UpdateCheckResult.UpdateAvailable) {
                _bannerUpdate.value = res
            }
        }
    }

    fun startUpdateDownload(update: UpdateCheckResult.UpdateAvailable) {
        val url = update.downloadUrl.ifBlank { update.releaseUrl }
        if (!url.endsWith(".apk", ignoreCase = true)) {
            return
        }
        val cur = _updateDownloadState.value
        if (cur is UpdateDownloadState.Downloading && cur.version == update.latestVersion) {
            return
        }
        updateDownloadJob?.cancel()
        val ctx = getApplication<Application>()
        _updateDownloadState.value = UpdateDownloadState.Downloading(update.latestVersion, 0L, -1L, 0L)
        updateDownloadJob = viewModelScope.launch {
            runCatching {
                UpdateDownloader.downloadApk(ctx, update.latestVersion, url) { progress ->
                    _updateDownloadState.value = progress
                }
            }.onSuccess { apkFile ->
                _updateDownloadState.value = UpdateDownloadState.ReadyToInstall(update.latestVersion, apkFile)
            }.onFailure { t ->
                if (t is kotlinx.coroutines.CancellationException) {
                    _updateDownloadState.value = UpdateDownloadState.Idle
                } else {
                    AppBugLogger.logError(
                        category = "UPDATE",
                        title = "In-app update download failed (v${update.latestVersion})",
                        details = "${t.javaClass.simpleName}: ${t.message}"
                    )
                    _updateDownloadState.value = UpdateDownloadState.Error(
                        version = update.latestVersion,
                        message = t.message ?: t.javaClass.simpleName
                    )
                }
            }
        }
    }

    fun cancelUpdateDownload() {
        updateDownloadJob?.cancel()
        updateDownloadJob = null
        _updateDownloadState.value = UpdateDownloadState.Idle
    }

    fun resetUpdateDownloadState() {
        if (_updateDownloadState.value !is UpdateDownloadState.Downloading) {
            _updateDownloadState.value = UpdateDownloadState.Idle
        }
    }

    fun dismissUpdateDialog() {
        _updateState.value = UpdateUiState.Idle
    }

    fun saveUserPreset(name: String, config: CompressionConfig) {
        viewModelScope.launch { prefsRepo.saveUserPreset(name, config) }
    }

    fun deleteUserPreset(id: String) {
        viewModelScope.launch { prefsRepo.deleteUserPreset(id) }
    }

    fun toggleLanguage() {
        viewModelScope.launch {
            val next = if (preferences.value.language == AppLanguage.FA) AppLanguage.EN else AppLanguage.FA
            prefsRepo.setLanguage(next)
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { prefsRepo.setLanguage(language) }
    }

    fun setPalette(palette: AppThemePalette) {
        viewModelScope.launch { prefsRepo.setPalette(palette) }
    }

    fun setAppearance(appearance: AppAppearance) {
        viewModelScope.launch { prefsRepo.setAppearance(appearance) }
    }

    fun setAppIcon(style: AppIconStyle) {
        viewModelScope.launch { prefsRepo.setAppIcon(style) }
    }

    fun setFontStyle(style: AppFontStyle) {
        viewModelScope.launch { prefsRepo.setFontStyle(style) }
    }

    fun setTextScale(scale: Float) {
        viewModelScope.launch { prefsRepo.setTextScale(scale) }
    }

    fun saveCurrentAsDraft() {
        val list = _selectedVideos.value
        if (list.isEmpty()) return
        val first = list.first()
        val id = activeDraftId ?: java.util.UUID.randomUUID().toString()
        val draft = DraftProject(
            id = id,
            title = first.displayName,
            videoUriStrings = list.mapNotNull { it.uri?.toString() },
            outputMode = _config.value.outputMode,
            focusedToolMode = _isFocusedToolMode.value,
            config = _config.value,
            sourceResolutionBadge = first.resolutionBadge,
            sourceSizeBytes = list.sumOf { it.sizeBytes },
            savedAtMs = System.currentTimeMillis()
        )
        activeDraftId = null
        _previewState.value = Preview5sState.Hidden
        _audioExtractPreviewState.value = AudioExtractPreviewState.Hidden
        _selectedVideos.value = emptyList()
        _homeTabIndex.value = 2 // Open Drafts tab so user sees it saved immediately
        _route.value = AppRoute.HOME
        viewModelScope.launch { prefsRepo.saveDraft(draft) }
    }

    fun resumeDraft(draft: DraftProject) {
        val uris = draft.videoUriStrings.mapNotNull { runCatching { Uri.parse(it) }.getOrNull() }
        if (uris.isEmpty()) return
        filmstripJob?.cancel()
        activeDraftId = draft.id
        _isFocusedToolMode.value = draft.focusedToolMode
        _route.value = AppRoute.STUDIO
        _isProbing.value = true
        _selectedVideos.value = emptyList()
        _config.value = draft.config
        _previewState.value = Preview5sState.Hidden
        _audioExtractPreviewState.value = AudioExtractPreviewState.Hidden

        viewModelScope.launch {
            val probed = uris.mapNotNull { uri ->
                runCatching { probeRepo.probe(uri) }.getOrNull()
            }
            _selectedVideos.value = probed
            _isProbing.value = false
            if (probed.isEmpty()) {
                _route.value = AppRoute.HOME
                return@launch
            }
            val first = probed.first()
            _perVideoConfigs.value = probed.indices.associateWith { draft.config }
            _activeVideoIndex.value = 0
            first.uri?.let { uri ->
                filmstripJob = viewModelScope.launch {
                    val frames = probeRepo.extractFilmstrip(uri, first.durationMs, count = 7)
                    if (frames.isNotEmpty()) {
                        _selectedVideos.value = _selectedVideos.value.mapIndexed { idx, info ->
                            if (idx == 0 && info.uri == uri) info.copy(filmstripFrames = frames) else info
                        }
                    }
                }
            }
        }
    }

    fun deleteDraft(id: String) {
        viewModelScope.launch { prefsRepo.deleteDraft(id) }
    }

    fun runAudioExtract10sPreview(startSec: Float) {
        val video = _selectedVideos.value.getOrNull(_activeVideoIndex.value) ?: _selectedVideos.value.firstOrNull() ?: return
        val cfg = _config.value
        audioPreviewJob?.cancel()
        _audioExtractPreviewState.value = AudioExtractPreviewState.Loading
        val spec = buildString {
            append(cfg.extractAudioFormat.label)
            if (!cfg.extractAudioFormat.lossless) append(" · ${cfg.extractAudioBitrateKbps} kbps")
            if (cfg.audioMono) append(" · Mono")
            if (kotlin.math.abs(cfg.speedMultiplier - 1f) >= 0.02f) append(String.format(java.util.Locale.US, " · %.2f×", cfg.speedMultiplier))
            if (kotlin.math.abs(cfg.extractAudioBoostDb) >= 0.5f) append(String.format(java.util.Locale.US, " · %+.0fdB", cfg.extractAudioBoostDb))
            if (cfg.audioDenoise) append(" · Denoise")
        }
        audioPreviewJob = viewModelScope.launch {
            try {
                val sw = SoftwareFfmpegCompressor(getApplication())
                val res = sw.renderAudioExtract10sSample(video, cfg, startSec)
                _audioExtractPreviewState.value = AudioExtractPreviewState.Ready(res, spec)
            } catch (t: Throwable) {
                AppBugLogger.logError("AUDIO_PREVIEW_10S", "10s audio sample failed", "${t.javaClass.simpleName}: ${t.message}")
                _audioExtractPreviewState.value = AudioExtractPreviewState.Error(t.message ?: "Preview failed")
            }
        }
    }

    fun dismissAudioExtract10sPreview() {
        audioPreviewJob?.cancel()
        _audioExtractPreviewState.value = AudioExtractPreviewState.Hidden
    }
}
