package com.pocketbrake.app.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pocketbrake.app.data.PreferencesAndHistoryRepository
import com.pocketbrake.app.data.UserPreferencesState
import com.pocketbrake.app.engine.CompressionCoordinator
import com.pocketbrake.app.engine.HandBrakeCommandBuilder
import com.pocketbrake.app.engine.HardwareMedia3Compressor
import com.pocketbrake.app.engine.MediaStoreOutputManager
import com.pocketbrake.app.engine.SoftwareFfmpegCompressor
import com.pocketbrake.app.engine.VideoProbeRepository
import com.pocketbrake.app.model.AppAppearance
import com.pocketbrake.app.model.AppLanguage
import com.pocketbrake.app.model.AppThemePalette
import com.pocketbrake.app.model.CompressionConfig
import com.pocketbrake.app.model.CompressionEngine
import com.pocketbrake.app.model.CompressionPreset
import com.pocketbrake.app.model.CompressionProgress
import com.pocketbrake.app.model.CompressionRecord
import com.pocketbrake.app.model.VideoInfo
import com.pocketbrake.app.service.CompressionForegroundService
import com.pocketbrake.app.ui.logs.AppLog
import com.pocketbrake.app.ui.screens.Preview5sState
import kotlinx.coroutines.Job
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
    SETTINGS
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

    private val _route = MutableStateFlow(AppRoute.HOME)
    val route: StateFlow<AppRoute> = _route.asStateFlow()

    private val _selectedVideos = MutableStateFlow<List<VideoInfo>>(emptyList())
    val selectedVideos: StateFlow<List<VideoInfo>> = _selectedVideos.asStateFlow()

    private val _isProbing = MutableStateFlow(false)
    val isProbing: StateFlow<Boolean> = _isProbing.asStateFlow()

    private val _config = MutableStateFlow(CompressionConfig())
    val config: StateFlow<CompressionConfig> = _config.asStateFlow()

    private val _previewState = MutableStateFlow<Preview5sState>(Preview5sState.Hidden)
    val previewState: StateFlow<Preview5sState> = _previewState.asStateFlow()

    private val _activeResult = MutableStateFlow<CompressionRecord?>(null)
    val activeResult: StateFlow<CompressionRecord?> = _activeResult.asStateFlow()

    private var previewJob: Job? = null

    init {
        AppLog.init(application)
    }

    fun loadPickedVideos(uris: List<Uri>) {
        if (uris.isEmpty()) return
        AppLog.info("Studio", "Picked ${uris.size} video(s)")
        _route.value = AppRoute.STUDIO
        _isProbing.value = true
        _selectedVideos.value = emptyList()
        _config.value = CompressionConfig()
        _previewState.value = Preview5sState.Hidden

        viewModelScope.launch {
            val probed = uris.mapNotNull { uri ->
                runCatching { probeRepo.probe(uri) }.getOrNull()
            }
            _selectedVideos.value = probed
            _isProbing.value = false
            if (probed.isEmpty()) {
                _route.value = AppRoute.HOME
            }
        }
    }

    fun navigateTo(route: AppRoute) {
        _route.value = route
    }

    fun updateConfig(newConfig: CompressionConfig) {
        _config.value = newConfig
    }

    fun selectPreset(preset: CompressionPreset) {
        _config.value = HandBrakeCommandBuilder.applyPreset(_config.value, preset)
    }

    fun run5sPreview() {
        val video = _selectedVideos.value.firstOrNull() ?: return
        previewJob?.cancel()
        _previewState.value = Preview5sState.Loading

        previewJob = viewModelScope.launch {
            val outFile = File(getApplication<Application>().cacheDir, "preview_5s.mp4")
            try {
                if (_config.value.engine == CompressionEngine.HARDWARE_MEDIACODEC) {
                    val hw = HardwareMedia3Compressor(getApplication())
                    hw.encode(video, _config.value, outFile, preview5s = true) {}
                } else {
                    val sw = SoftwareFfmpegCompressor(getApplication())
                    sw.encode(video, _config.value, outFile, preview5s = true) {}
                }
                val sizeMb = outFile.length() / (1024f * 1024f)
                _previewState.value = Preview5sState.Ready(outFile, sizeMb)
            } catch (t: Throwable) {
                _previewState.value = Preview5sState.Error(t.message ?: "Preview failed")
            }
        }
    }

    fun dismiss5sPreview() {
        previewJob?.cancel()
        _previewState.value = Preview5sState.Hidden
    }

    fun startCompression() {
        val list = _selectedVideos.value
        if (list.isEmpty()) return
        AppLog.info(
            "Compress",
            "Start queue: ${list.size} video(s), engine=${_config.value.engine}, " +
                "codec=${_config.value.codec}, RF=${_config.value.rf}"
        )
        _previewState.value = Preview5sState.Hidden
        _route.value = AppRoute.PROCESSING
        val ctx = getApplication<Application>()
        CompressionCoordinator.startQueue(ctx, list, _config.value)
        CompressionForegroundService.start(ctx)
    }

    fun cancelCompression() {
        AppLog.warn("Compress", "Cancelled by user")
        CompressionCoordinator.cancel()
        _route.value = if (_selectedVideos.value.isNotEmpty()) AppRoute.STUDIO else AppRoute.HOME
    }

    fun retryCompression() {
        AppLog.info("Compress", "Retry last queue")
        val ctx = getApplication<Application>()
        CompressionCoordinator.retryLast(ctx)
        CompressionForegroundService.start(ctx)
    }

    fun openResult(record: CompressionRecord) {
        _activeResult.value = record
        _route.value = AppRoute.RESULT
    }

    fun finishResultAndReturnHome() {
        CompressionCoordinator.resetToIdle()
        _activeResult.value = null
        _route.value = AppRoute.HOME
    }

    fun buildShareIntent(record: CompressionRecord): Intent {
        return outputManager.createShareIntent(Uri.parse(record.outputUriString))
    }

    fun deleteOriginal(record: CompressionRecord): MediaStoreOutputManager.DeleteResult {
        val res = outputManager.deleteOriginalVideo(Uri.parse(record.sourceUriString))
        if (res is MediaStoreOutputManager.DeleteResult.Deleted) {
            onOriginalDeleteConfirmed(record.id)
        }
        return res
    }

    fun onOriginalDeleteConfirmed(recordId: String) {
        viewModelScope.launch {
            prefsRepo.markOriginalDeleted(recordId)
            _activeResult.value?.let { cur ->
                if (cur.id == recordId) {
                    _activeResult.value = cur.copy(originalDeleted = true)
                }
            }
        }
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

    fun clearHistory() {
        viewModelScope.launch {
            prefsRepo.clearHistory()
            AppLog.info("Settings", "Compression history cleared")
        }
    }

    fun setPalette(palette: AppThemePalette) {
        viewModelScope.launch { prefsRepo.setPalette(palette) }
    }

    fun setAppearance(appearance: AppAppearance) {
        viewModelScope.launch { prefsRepo.setAppearance(appearance) }
    }
}
