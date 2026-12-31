package com.pocketbrake.app

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import android.provider.Settings
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pocketbrake.app.data.BugLogLevel
import com.pocketbrake.app.data.UpdateCheckResult
import com.pocketbrake.app.data.UpdateDownloadState
import com.pocketbrake.app.data.UpdateDownloader
import com.pocketbrake.app.engine.CompressionCoordinator
import com.pocketbrake.app.engine.MediaStoreOutputManager
import com.pocketbrake.app.model.AppAppearance
import com.pocketbrake.app.model.AudioStudioTab
import com.pocketbrake.app.model.CompressionState
import com.pocketbrake.app.model.ImageStudioTab
import com.pocketbrake.app.model.OutputMediaKind
import com.pocketbrake.app.model.OutputMode
import com.pocketbrake.app.model.QualityCompareKind
import com.pocketbrake.app.model.SubtitleMode
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BrandingWatermark
import androidx.compose.material.icons.rounded.CallSplit
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.GifBox
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pocketbrake.app.ui.theme.LocalMinabColors
import com.pocketbrake.app.ui.theme.MinabSpace
import com.pocketbrake.app.ui.AppRoute
import com.pocketbrake.app.ui.MainViewModel
import com.pocketbrake.app.ui.components.DeviceMusicLibraryDialog
import com.pocketbrake.app.ui.components.MinabCanvas
import com.pocketbrake.app.ui.i18n.LocalAppStrings
import com.pocketbrake.app.ui.i18n.stringsFor
import com.pocketbrake.app.ui.screens.AboutSettingsScreen
import com.pocketbrake.app.ui.screens.AppearanceSettingsScreen
import com.pocketbrake.app.ui.screens.AudioStudioScreen
import com.pocketbrake.app.ui.screens.BugLogScreen
import com.pocketbrake.app.ui.screens.DefaultQualitySettingsScreen
import com.pocketbrake.app.ui.screens.HomeScreen
import com.pocketbrake.app.ui.screens.ImageStudioScreen
import com.pocketbrake.app.ui.screens.LanguageSettingsScreen
import com.pocketbrake.app.ui.screens.MediaInfoScreen
import com.pocketbrake.app.ui.screens.ProcessingScreen
import com.pocketbrake.app.ui.screens.QualityCompareScreen
import com.pocketbrake.app.ui.screens.ResultScreen
import com.pocketbrake.app.ui.screens.SettingsScreen
import com.pocketbrake.app.ui.screens.StudioScreen
import com.pocketbrake.app.ui.screens.UpdateCheckDialog
import com.pocketbrake.app.ui.theme.MinabMotion
import com.pocketbrake.app.ui.theme.MinabTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()
    private val pendingIncomingShareState = kotlinx.coroutines.flow.MutableStateFlow<IncomingSharePayload?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        handleIncomingShareIntent(intent)

        setContent {
            val prefs by viewModel.preferences.collectAsStateWithLifecycle()
            val route by viewModel.route.collectAsStateWithLifecycle()
            val selectedVideos by viewModel.selectedVideos.collectAsStateWithLifecycle()
            val isProbing by viewModel.isProbing.collectAsStateWithLifecycle()
            val config by viewModel.config.collectAsStateWithLifecycle()
            val batchIndividualMode by viewModel.batchIndividualMode.collectAsStateWithLifecycle()
            val activeVideoIndex by viewModel.activeVideoIndex.collectAsStateWithLifecycle()
            val perVideoConfigs by viewModel.perVideoConfigs.collectAsStateWithLifecycle()
            val previewState by viewModel.previewState.collectAsStateWithLifecycle()
            val audioExtractPreviewState by viewModel.audioExtractPreviewState.collectAsStateWithLifecycle()
            val incomingShare by pendingIncomingShareState.collectAsStateWithLifecycle()
            val progress by viewModel.compressionProgress.collectAsStateWithLifecycle()
            val activeResult by viewModel.activeResult.collectAsStateWithLifecycle()
            val comparisonFrames by viewModel.comparisonFrames.collectAsStateWithLifecycle()
            val comparisonFraction by viewModel.comparisonFraction.collectAsStateWithLifecycle()
            val bugLogs by viewModel.bugLogs.collectAsStateWithLifecycle()
            val updateState by viewModel.updateState.collectAsStateWithLifecycle()
            val updateDownloadState by viewModel.updateDownloadState.collectAsStateWithLifecycle()
            val bannerUpdate by viewModel.bannerUpdate.collectAsStateWithLifecycle()
            val audioStudioTab by viewModel.audioStudioInitialTab.collectAsStateWithLifecycle()
            val audioStudioInitialUris by viewModel.audioStudioInitialUris.collectAsStateWithLifecycle()
            val imageStudioTab by viewModel.imageStudioInitialTab.collectAsStateWithLifecycle()
            val imageStudioInitialUris by viewModel.imageStudioInitialUris.collectAsStateWithLifecycle()
            val qualityCompareKind by viewModel.qualityCompareKind.collectAsStateWithLifecycle()
            val mediaInfoInitialUri by viewModel.mediaInfoInitialUri.collectAsStateWithLifecycle()
            val mediaInfoMimeFilter by viewModel.mediaInfoMimeFilter.collectAsStateWithLifecycle()
            val studioInitialProTab by viewModel.studioInitialProTab.collectAsStateWithLifecycle()
            val isFocusedToolMode by viewModel.isFocusedToolMode.collectAsStateWithLifecycle()
            val homeTabIndex by viewModel.homeTabIndex.collectAsStateWithLifecycle()
            val toolsFilterIndex by viewModel.toolsFilterIndex.collectAsStateWithLifecycle()
            val toolsScrollIndex by viewModel.toolsScrollIndex.collectAsStateWithLifecycle()
            val toolsScrollOffset by viewModel.toolsScrollOffset.collectAsStateWithLifecycle()

            var pendingDeleteRecordId by remember { mutableStateOf<String?>(null) }
            var pendingDeleteIsOutput by remember { mutableStateOf(false) }
            var pendingCustomOutputName by remember { mutableStateOf<String?>(null) }
            var pendingToolMode by remember { mutableStateOf(OutputMode.COMPRESS_VIDEO) }
            var pendingProTab by remember { mutableStateOf<Int?>(null) }
            var pendingFocusedTool by remember { mutableStateOf(false) }
            var lastPickerSource by remember { mutableStateOf(PickerSource.NONE) }
            var lastToolMode by remember { mutableStateOf(OutputMode.COMPRESS_VIDEO) }
            var lastProTab by remember { mutableStateOf<Int?>(null) }
            var lastFocusedTool by remember { mutableStateOf(false) }
            var askedNotifPermOnce by remember { mutableStateOf(false) }
            var askedLegacyStorageOnce by remember { mutableStateOf(false) }
            var pendingInstallApkFile by remember { mutableStateOf<java.io.File?>(null) }
            var pendingAudioToolTab by remember { mutableStateOf<AudioStudioTab?>(null) }
            var pendingImageToolTab by remember { mutableStateOf<ImageStudioTab?>(null) }
            var pendingMediaInfoMime by remember { mutableStateOf<String?>(null) }
            var showToolsMusicLibraryDialog by remember { mutableStateOf(false) }
            var showMediaInfoMusicLibraryDialog by remember { mutableStateOf(false) }
            var askedMediaVideoPermOnce by remember { mutableStateOf(false) }

            val bugErrorCount = remember(bugLogs) {
                bugLogs.count { it.level == BugLogLevel.ERROR || it.level == BugLogLevel.CRASH }
            }

            val systemDark = isSystemInDarkTheme()
            val isDark = when (prefs.appearance) {
                AppAppearance.SYSTEM -> systemDark
                AppAppearance.DARK, AppAppearance.AMOLED, AppAppearance.MIDNIGHT -> true
                AppAppearance.LIGHT, AppAppearance.GOLD, AppAppearance.ROSE -> false
            }

            val view = LocalView.current
            if (!view.isInEditMode) {
                SideEffect {
                    val controller = WindowCompat.getInsetsController(window, view)
                    controller.isAppearanceLightStatusBars = !isDark
                    controller.isAppearanceLightNavigationBars = !isDark
                }
            }

            val keepAwake = route == AppRoute.PROCESSING && prefs.keepScreenOn
            DisposableEffect(keepAwake) {
                if (keepAwake) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
                onDispose {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            val singleVideoPicker = rememberLauncherForActivityResult(
                ActivityResultContracts.PickVisualMedia()
            ) { uri ->
                val mode = pendingToolMode
                val proTab = pendingProTab
                val focused = pendingFocusedTool
                pendingToolMode = OutputMode.COMPRESS_VIDEO
                pendingProTab = null
                pendingFocusedTool = false
                if (uri != null) {
                    viewModel.loadPickedVideos(listOf(uri), initialMode = mode, openProTab = proTab, focusedToolMode = focused)
                } else if (route == AppRoute.STUDIO) {
                    viewModel.navigateTo(AppRoute.HOME)
                }
            }

            val singleFilePicker = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument()
            ) { uri ->
                val mode = pendingToolMode
                val proTab = pendingProTab
                val focused = pendingFocusedTool
                pendingToolMode = OutputMode.COMPRESS_VIDEO
                pendingProTab = null
                pendingFocusedTool = false
                if (uri != null) {
                    viewModel.loadPickedVideos(listOf(uri), initialMode = mode, openProTab = proTab, focusedToolMode = focused)
                } else if (route == AppRoute.STUDIO) {
                    viewModel.navigateTo(AppRoute.HOME)
                }
            }

            val multiGalleryPicker = rememberLauncherForActivityResult(
                ActivityResultContracts.PickMultipleVisualMedia(maxItems = 25)
            ) { uris ->
                val mode = pendingToolMode
                val proTab = pendingProTab
                val focused = pendingFocusedTool
                pendingToolMode = OutputMode.COMPRESS_VIDEO
                pendingProTab = null
                pendingFocusedTool = false
                if (uris.isNotEmpty()) {
                    viewModel.loadPickedVideos(uris, initialMode = mode, openProTab = proTab, focusedToolMode = focused)
                } else if (route == AppRoute.STUDIO) {
                    viewModel.navigateTo(AppRoute.HOME)
                }
            }

            val multiFilesPicker = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenMultipleDocuments()
            ) { uris ->
                val mode = pendingToolMode
                val proTab = pendingProTab
                val focused = pendingFocusedTool
                pendingToolMode = OutputMode.COMPRESS_VIDEO
                pendingProTab = null
                pendingFocusedTool = false
                if (uris.isNotEmpty()) {
                    viewModel.loadPickedVideos(uris, initialMode = mode, openProTab = proTab, focusedToolMode = focused)
                } else if (route == AppRoute.STUDIO) {
                    viewModel.navigateTo(AppRoute.HOME)
                }
            }

            // Item 9: Launch Audio/Image pickers directly from the Tools tab without entering an empty screen first
            val toolsAudioPermName = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Manifest.permission.READ_MEDIA_AUDIO
            } else {
                Manifest.permission.READ_EXTERNAL_STORAGE
            }
            val toolsImageGalleryPicker = rememberLauncherForActivityResult(
                ActivityResultContracts.PickMultipleVisualMedia(maxItems = 30)
            ) { uris ->
                val tab = pendingImageToolTab
                pendingImageToolTab = null
                if (tab != null && uris.isNotEmpty()) {
                    viewModel.openImageStudio(tab, uris)
                }
            }
            val toolsImageFilesPicker = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenMultipleDocuments()
            ) { uris ->
                val tab = pendingImageToolTab
                pendingImageToolTab = null
                if (tab != null && uris.isNotEmpty()) {
                    viewModel.openImageStudio(tab, uris)
                }
            }
            val toolsAudioMultiPicker = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenMultipleDocuments()
            ) { uris ->
                val tab = pendingAudioToolTab
                pendingAudioToolTab = null
                if (tab != null && uris.isNotEmpty()) {
                    viewModel.openAudioStudio(tab, uris)
                }
            }
            val toolsAudioSinglePicker = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument()
            ) { uri ->
                val tab = pendingAudioToolTab
                pendingAudioToolTab = null
                if (tab != null && uri != null) {
                    viewModel.openAudioStudio(tab, listOf(uri))
                }
            }
            val toolsAudioPermLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { granted ->
                if (granted && pendingAudioToolTab != null) {
                    showToolsMusicLibraryDialog = true
                } else {
                    pendingAudioToolTab = null
                    Toast.makeText(
                        this@MainActivity,
                        stringsFor(prefs.language).v3.permissionAudioNeeded,
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            val toolsMediaInfoGalleryPicker = rememberLauncherForActivityResult(
                ActivityResultContracts.PickVisualMedia()
            ) { uri ->
                val mime = pendingMediaInfoMime ?: "*/*"
                pendingMediaInfoMime = null
                if (uri != null) viewModel.openMediaInfo(uri, mime)
            }
            val toolsMediaInfoFilePicker = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument()
            ) { uri ->
                val mime = pendingMediaInfoMime ?: "*/*"
                pendingMediaInfoMime = null
                if (uri != null) viewModel.openMediaInfo(uri, mime)
            }
            val toolsMediaInfoAudioPermLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { granted ->
                if (granted) showMediaInfoMusicLibraryDialog = true
                else Toast.makeText(this@MainActivity, stringsFor(prefs.language).v3.permissionAudioNeeded, Toast.LENGTH_SHORT).show()
            }
            val videoFilenamePermLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) {
                // Non-blocking: always proceed directly into the video gallery picker
                singleVideoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
            }

            fun relaunchLastPickerOrGoHome() {
                when (lastPickerSource) {
                    PickerSource.SINGLE_GALLERY -> {
                        pendingToolMode = OutputMode.COMPRESS_VIDEO
                        pendingProTab = null
                        pendingFocusedTool = false
                        singleVideoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                    }
                    PickerSource.SINGLE_FILE -> {
                        pendingToolMode = OutputMode.COMPRESS_VIDEO
                        pendingProTab = null
                        pendingFocusedTool = false
                        singleFilePicker.launch(arrayOf("video/*"))
                    }
                    PickerSource.MULTI_GALLERY -> {
                        pendingToolMode = OutputMode.COMPRESS_VIDEO
                        pendingProTab = null
                        pendingFocusedTool = false
                        multiGalleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                    }
                    PickerSource.MULTI_FILE -> {
                        pendingToolMode = OutputMode.COMPRESS_VIDEO
                        pendingProTab = null
                        pendingFocusedTool = false
                        multiFilesPicker.launch(arrayOf("video/*"))
                    }
                    PickerSource.TOOL_GALLERY -> {
                        pendingToolMode = lastToolMode
                        pendingProTab = lastProTab
                        pendingFocusedTool = lastFocusedTool
                        if (lastToolMode == OutputMode.MERGE_VIDEOS) {
                            multiGalleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                        } else {
                            singleVideoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                        }
                    }
                    PickerSource.TOOL_FILE -> {
                        pendingToolMode = lastToolMode
                        pendingProTab = lastProTab
                        pendingFocusedTool = lastFocusedTool
                        if (lastToolMode == OutputMode.MERGE_VIDEOS) {
                            multiFilesPicker.launch(arrayOf("video/*"))
                        } else {
                            singleFilePicker.launch(arrayOf("video/*"))
                        }
                    }
                    PickerSource.NONE -> viewModel.navigateTo(AppRoute.HOME)
                }
            }

            val customAudioPicker = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument()
            ) { uri ->
                if (uri != null) {
                    val name = runCatching {
                        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                            if (c.moveToFirst()) c.getString(0) else null
                        }
                    }.getOrNull().orEmpty().ifBlank { "audio_track" }
                    viewModel.updateConfig(
                        config.copy(
                            customAudioUriString = uri.toString(),
                            customAudioName = name
                        )
                    )
                }
            }

            val srtPicker = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument()
            ) { uri ->
                if (uri != null) {
                    viewModel.updateConfig(
                        config.copy(
                            subtitleMode = SubtitleMode.BURN_SRT,
                            externalSrtUriString = uri.toString()
                        )
                    )
                }
            }

            val watermarkImagePicker = rememberLauncherForActivityResult(
                ActivityResultContracts.PickVisualMedia()
            ) { uri ->
                if (uri != null) {
                    viewModel.updateConfig(
                        config.copy(watermarkImageUriString = uri.toString())
                    )
                }
            }

            val installPermLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.StartActivityForResult()
            ) {
                val apk = pendingInstallApkFile
                pendingInstallApkFile = null
                if (apk != null && apk.exists()) {
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || packageManager.canRequestPackageInstalls()) {
                        runCatching { startActivity(UpdateDownloader.createInstallIntent(this@MainActivity, apk)) }
                    } else {
                        Toast.makeText(
                            this@MainActivity,
                            stringsFor(prefs.language).v3.installPermHint,
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }

            fun launchApkInstaller(apkFile: java.io.File) {
                if (!apkFile.exists()) return
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !packageManager.canRequestPackageInstalls()) {
                    pendingInstallApkFile = apkFile
                    Toast.makeText(
                        this@MainActivity,
                        stringsFor(prefs.language).v3.installPermHint,
                        Toast.LENGTH_LONG
                    ).show()
                    val permIntent = Intent(
                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:$packageName")
                    )
                    runCatching { installPermLauncher.launch(permIntent) }
                    return
                }
                runCatching {
                    startActivity(UpdateDownloader.createInstallIntent(this@MainActivity, apkFile))
                }.onFailure { t ->
                    Toast.makeText(this@MainActivity, t.message ?: "Install failed", Toast.LENGTH_LONG).show()
                }
            }

            val notifPermLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) {
                val chosenName = pendingCustomOutputName
                pendingCustomOutputName = null
                window.decorView.post {
                    viewModel.startCompression(chosenName)
                }
            }

            val storagePermLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) {
                val chosenName = pendingCustomOutputName
                pendingCustomOutputName = null
                window.decorView.post {
                    viewModel.startCompression(chosenName)
                }
            }

            LaunchedEffect(updateDownloadState) {
                val dl = updateDownloadState
                if (dl is UpdateDownloadState.ReadyToInstall) {
                    launchApkInstaller(dl.apkFile)
                }
            }

            val deleteConsentLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.StartIntentSenderForResult()
            ) { res ->
                if (res.resultCode == Activity.RESULT_OK) {
                    pendingDeleteRecordId?.let { id ->
                        if (pendingDeleteIsOutput) {
                            viewModel.onOutputDeleteConfirmed(id)
                            Toast.makeText(
                                this@MainActivity,
                                stringsFor(prefs.language).v3.outputDeletedToast,
                                Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            viewModel.onOriginalDeleteConfirmed(id)
                        }
                    }
                }
                pendingDeleteRecordId = null
                pendingDeleteIsOutput = false
            }

            LaunchedEffect(progress.state, progress.latestResult?.id) {
                val res = progress.latestResult
                if (progress.state == CompressionState.COMPLETED && res != null && route == AppRoute.PROCESSING) {
                    viewModel.openResult(res)
                }
            }

            BackHandler(enabled = route != AppRoute.HOME && route != AppRoute.PROCESSING) {
                when (route) {
                    AppRoute.STUDIO -> relaunchLastPickerOrGoHome()
                    AppRoute.MEDIA_INFO -> viewModel.closeMediaInfo()
                    AppRoute.SETTINGS,
                    AppRoute.AUDIO_STUDIO,
                    AppRoute.IMAGE_STUDIO,
                    AppRoute.QUALITY_COMPARE -> viewModel.navigateTo(AppRoute.HOME)
                    AppRoute.SETTINGS_APPEARANCE,
                    AppRoute.SETTINGS_LANGUAGE,
                    AppRoute.SETTINGS_DEFAULT_QUALITY,
                    AppRoute.SETTINGS_ABOUT -> viewModel.navigateTo(AppRoute.SETTINGS)
                    AppRoute.BUG_LOGS -> viewModel.closeBugLogs()
                    AppRoute.RESULT -> viewModel.finishResultAndReturnHome()
                    else -> Unit
                }
            }

            MinabTheme(
                palette = prefs.palette,
                appearance = prefs.appearance,
                language = prefs.language,
                appIcon = prefs.appIcon,
                fontStyle = prefs.fontStyle,
                textScale = prefs.textScale
            ) {
                // Requirement #2: Layout direction stays consistently LTR across all 15 languages so
                // switching language never mirrors or scrambles menus/icons.
                CompositionLocalProvider(
                    LocalAppStrings provides stringsFor(prefs.language),
                    LocalLayoutDirection provides LayoutDirection.Ltr
                ) {
                    MinabCanvas {
                        AnimatedContent(
                            targetState = route,
                            transitionSpec = {
                                (fadeIn(tween(MinabMotion.MEDIUM, easing = MinabMotion.EaseOutExpo)) +
                                    slideInHorizontally(tween(MinabMotion.STANDARD, easing = MinabMotion.EaseOutExpo)) { it / 10 })
                                    .togetherWith(
                                        fadeOut(tween(MinabMotion.FAST)) +
                                            slideOutHorizontally(tween(MinabMotion.MEDIUM)) { -it / 10 }
                                    )
                            },
                            label = "screen_nav"
                        ) { activeRoute ->
                            when (activeRoute) {
                                AppRoute.HOME -> {
                                    HomeScreen(
                                        totalBytesSaved = prefs.totalBytesSaved,
                                        totalCompressedCount = prefs.totalCompressedCount,
                                        recentRecords = prefs.recentRecords,
                                        activeProgress = progress,
                                        bugErrorCount = bugErrorCount,
                                        activeTabIndex = homeTabIndex,
                                        onSelectTab = { viewModel.setHomeTabIndex(it) },
                                        homeAddButtonScale = prefs.homeAddButtonScale,
                                        toolsFilterIndex = toolsFilterIndex,
                                        onSelectToolsFilter = { viewModel.setToolsFilterIndex(it) },
                                        toolsScrollIndex = toolsScrollIndex,
                                        toolsScrollOffset = toolsScrollOffset,
                                        onSaveToolsScroll = { idx, off -> viewModel.saveToolsScrollPosition(idx, off) },
                                        onOpenSettings = { viewModel.navigateTo(AppRoute.SETTINGS) },
                                        onPickSingleVideo = {
                                            lastPickerSource = PickerSource.SINGLE_GALLERY
                                            lastToolMode = OutputMode.COMPRESS_VIDEO
                                            lastProTab = null
                                            lastFocusedTool = false
                                            pendingToolMode = OutputMode.COMPRESS_VIDEO
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                                !askedMediaVideoPermOnce &&
                                                ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.READ_MEDIA_VIDEO) != PackageManager.PERMISSION_GRANTED
                                            ) {
                                                askedMediaVideoPermOnce = true
                                                videoFilenamePermLauncher.launch(Manifest.permission.READ_MEDIA_VIDEO)
                                            } else {
                                                singleVideoPicker.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                                )
                                            }
                                        },
                                        onPickSingleFile = {
                                            lastPickerSource = PickerSource.SINGLE_FILE
                                            lastToolMode = OutputMode.COMPRESS_VIDEO
                                            lastProTab = null
                                            lastFocusedTool = false
                                            pendingToolMode = OutputMode.COMPRESS_VIDEO
                                            singleFilePicker.launch(arrayOf("video/*"))
                                        },
                                        onPickBatchGallery = {
                                            lastPickerSource = PickerSource.MULTI_GALLERY
                                            lastToolMode = OutputMode.COMPRESS_VIDEO
                                            lastProTab = null
                                            lastFocusedTool = false
                                            pendingToolMode = OutputMode.COMPRESS_VIDEO
                                            multiGalleryPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                            )
                                        },
                                        onPickBatchFiles = {
                                            lastPickerSource = PickerSource.MULTI_FILE
                                            lastToolMode = OutputMode.COMPRESS_VIDEO
                                            lastProTab = null
                                            lastFocusedTool = false
                                            pendingToolMode = OutputMode.COMPRESS_VIDEO
                                            multiFilesPicker.launch(arrayOf("video/*"))
                                        },
                                        onLaunchToolFromGallery = { toolMode, proTab ->
                                            lastPickerSource = PickerSource.TOOL_GALLERY
                                            lastToolMode = toolMode
                                            lastProTab = proTab
                                            lastFocusedTool = true
                                            pendingToolMode = toolMode
                                            pendingProTab = proTab
                                            pendingFocusedTool = true
                                            if (toolMode == OutputMode.MERGE_VIDEOS) {
                                                multiGalleryPicker.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                                )
                                            } else {
                                                singleVideoPicker.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                                )
                                            }
                                        },
                                        onLaunchToolFromFiles = { toolMode, proTab ->
                                            lastPickerSource = PickerSource.TOOL_FILE
                                            lastToolMode = toolMode
                                            lastProTab = proTab
                                            lastFocusedTool = true
                                            pendingToolMode = toolMode
                                            pendingProTab = proTab
                                            pendingFocusedTool = true
                                            if (toolMode == OutputMode.MERGE_VIDEOS) {
                                                multiFilesPicker.launch(arrayOf("video/*"))
                                            } else {
                                                singleFilePicker.launch(arrayOf("video/*"))
                                            }
                                        },
                                        onResumeProcessingView = {
                                            viewModel.navigateTo(AppRoute.PROCESSING)
                                        },
                                        onOpenRecord = { rec ->
                                            viewModel.openResult(rec)
                                        },
                                        availableUpdate = bannerUpdate,
                                        updateDownloadState = updateDownloadState,
                                        onDownloadUpdate = { upd ->
                                            val url = upd.downloadUrl.ifBlank { upd.releaseUrl }
                                            if (url.endsWith(".apk", ignoreCase = true)) {
                                                viewModel.startUpdateDownload(upd)
                                            } else {
                                                runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                                            }
                                        },
                                        onCancelUpdateDownload = { viewModel.cancelUpdateDownload() },
                                        onInstallReadyApk = { apkFile -> launchApkInstaller(apkFile) },
                                        onDismissUpdateBanner = { viewModel.dismissUpdateBanner() },
                                        onOpenAudioStudio = { tab -> viewModel.openAudioStudio(tab) },
                                        onOpenImageStudio = { tab -> viewModel.openImageStudio(tab) },
                                        onLaunchAudioToolFromLibrary = { tab ->
                                            pendingAudioToolTab = tab
                                            if (ContextCompat.checkSelfPermission(this@MainActivity, toolsAudioPermName) == PackageManager.PERMISSION_GRANTED) {
                                                showToolsMusicLibraryDialog = true
                                            } else {
                                                toolsAudioPermLauncher.launch(toolsAudioPermName)
                                            }
                                        },
                                        onLaunchAudioToolFromFiles = { tab ->
                                            pendingAudioToolTab = tab
                                            val allowMulti = tab == AudioStudioTab.COMPRESS || tab == AudioStudioTab.EDIT_MERGE
                                            if (allowMulti) toolsAudioMultiPicker.launch(arrayOf("audio/*"))
                                            else toolsAudioSinglePicker.launch(arrayOf("audio/*"))
                                        },
                                        onLaunchImageToolFromGallery = { tab ->
                                            pendingImageToolTab = tab
                                            toolsImageGalleryPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        onLaunchImageToolFromFiles = { tab ->
                                            pendingImageToolTab = tab
                                            toolsImageFilesPicker.launch(arrayOf("image/*"))
                                        },
                                        onOpenQualityCompare = { kind -> viewModel.openQualityCompare(kind) },
                                        onOpenMediaInfo = { mime -> viewModel.openMediaInfo(null, mime) },
                                        onLaunchMediaInfoFromGallery = { mime ->
                                            pendingMediaInfoMime = mime
                                            val mt = when {
                                                mime.startsWith("video/") -> ActivityResultContracts.PickVisualMedia.VideoOnly
                                                mime.startsWith("image/") -> ActivityResultContracts.PickVisualMedia.ImageOnly
                                                else -> ActivityResultContracts.PickVisualMedia.ImageAndVideo
                                            }
                                            toolsMediaInfoGalleryPicker.launch(PickVisualMediaRequest(mt))
                                        },
                                        onLaunchMediaInfoFromLibrary = {
                                            if (ContextCompat.checkSelfPermission(this@MainActivity, toolsAudioPermName) == PackageManager.PERMISSION_GRANTED) {
                                                showMediaInfoMusicLibraryDialog = true
                                            } else {
                                                toolsMediaInfoAudioPermLauncher.launch(toolsAudioPermName)
                                            }
                                        },
                                        onLaunchMediaInfoFromFiles = { mime ->
                                            pendingMediaInfoMime = mime
                                            toolsMediaInfoFilePicker.launch(arrayOf(mime))
                                        },
                                        drafts = prefs.drafts,
                                        onResumeDraft = { draft -> viewModel.resumeDraft(draft) },
                                        onDeleteDraft = { id -> viewModel.deleteDraft(id) },
                                        onClearHistoryParts = { videos, stats ->
                                            viewModel.clearHistoryParts(videos, stats)
                                        }
                                    )
                                }

                                AppRoute.STUDIO -> {
                                    StudioScreen(
                                        videos = selectedVideos,
                                        isProbing = isProbing,
                                        config = config,
                                        batchIndividualMode = batchIndividualMode,
                                        activeVideoIndex = activeVideoIndex,
                                        perVideoConfigs = perVideoConfigs,
                                        savedPresets = prefs.savedPresets,
                                        previewState = previewState,
                                        onBack = { relaunchLastPickerOrGoHome() },
                                        onSetBatchIndividualMode = { viewModel.setBatchIndividualMode(it) },
                                        onSelectBatchVideoIndex = { viewModel.selectBatchVideoIndex(it) },
                                        onUpdateConfig = { viewModel.updateConfig(it) },
                                        onSelectPreset = { viewModel.selectPreset(it) },
                                        onResetConfig = { viewModel.resetConfig() },
                                        onSaveCustomPreset = { name -> viewModel.saveUserPreset(name, config) },
                                        onDeleteCustomPreset = { id -> viewModel.deleteUserPreset(id) },
                                        onPickSrtFile = { srtPicker.launch(arrayOf("*/*")) },
                                        onPickWatermarkImage = {
                                            watermarkImagePicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        onRun5sTest = { viewModel.run5sPreview() },
                                        onDismiss5sTest = { viewModel.dismiss5sPreview() },
                                        initialOpenProTab = studioInitialProTab,
                                        onConsumeInitialProTab = { viewModel.consumeStudioInitialProTab() },
                                        onPickCustomAudio = { customAudioPicker.launch(arrayOf("audio/*")) },
                                        onMoveBatchVideo = { from, to -> viewModel.moveSelectedVideo(from, to) },
                                        onInspectMediaInfo = {
                                            val uri = selectedVideos.getOrNull(activeVideoIndex)?.uri
                                            viewModel.openMediaInfo(uri, "video/*")
                                        },
                                        focusedToolMode = isFocusedToolMode,
                                        nextVideoSeq = prefs.nextVideoSeq,
                                        nextAudioSeq = prefs.nextAudioSeq,
                                        nextImageSeq = prefs.nextImageSeq,
                                        opSeqMap = prefs.opSeqMap,
                                        onSaveDraft = {
                                            viewModel.saveCurrentAsDraft()
                                            Toast.makeText(
                                                this@MainActivity,
                                                stringsFor(prefs.language).v3.v38.draftSavedToast,
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        },
                                        audioExtractPreviewState = audioExtractPreviewState,
                                        onRunAudioExtract10sPreview = { startSec -> viewModel.runAudioExtract10sPreview(startSec) },
                                        onDismissAudioExtract10sPreview = { viewModel.dismissAudioExtract10sPreview() },
                                        onStartCompression = { customName ->
                                            when {
                                                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                                    !askedNotifPermOnce &&
                                                    ContextCompat.checkSelfPermission(
                                                        this@MainActivity,
                                                        Manifest.permission.POST_NOTIFICATIONS
                                                    ) != PackageManager.PERMISSION_GRANTED -> {
                                                    askedNotifPermOnce = true
                                                    pendingCustomOutputName = customName
                                                    notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                }
                                                Build.VERSION.SDK_INT <= Build.VERSION_CODES.P &&
                                                    !askedLegacyStorageOnce &&
                                                    ContextCompat.checkSelfPermission(
                                                        this@MainActivity,
                                                        Manifest.permission.WRITE_EXTERNAL_STORAGE
                                                    ) != PackageManager.PERMISSION_GRANTED -> {
                                                    askedLegacyStorageOnce = true
                                                    pendingCustomOutputName = customName
                                                    storagePermLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                                                }
                                                else -> viewModel.startCompression(customName)
                                            }
                                        }
                                    )
                                }

                                AppRoute.PROCESSING -> {
                                    ProcessingScreen(
                                        progress = progress,
                                        queuedVideos = selectedVideos.ifEmpty { CompressionCoordinator.currentQueue() },
                                        onCancel = { viewModel.cancelCompression() },
                                        onRetry = { viewModel.retryCompression() },
                                        onOpenBugLogs = { viewModel.openBugLogs() },
                                        onBackHome = { viewModel.finishResultAndReturnHome() }
                                    )
                                }

                                AppRoute.RESULT -> {
                                    val rec = activeResult ?: progress.latestResult
                                    if (rec != null) {
                                        ResultScreen(
                                            record = rec,
                                            comparisonFrames = comparisonFrames,
                                            comparisonFraction = comparisonFraction,
                                            onSelectComparisonFraction = { viewModel.setComparisonFrameFraction(it) },
                                            onShare = {
                                                startActivity(viewModel.buildShareIntent(rec))
                                            },
                                            onDeleteOutput = {
                                                when (val res = viewModel.deleteOutput(rec)) {
                                                    is MediaStoreOutputManager.DeleteResult.Deleted -> {
                                                        Toast.makeText(
                                                            this@MainActivity,
                                                            stringsFor(prefs.language).v3.outputDeletedToast,
                                                            Toast.LENGTH_SHORT
                                                        ).show()
                                                    }
                                                    is MediaStoreOutputManager.DeleteResult.NeedsConsent -> {
                                                        pendingDeleteRecordId = rec.id
                                                        pendingDeleteIsOutput = true
                                                        deleteConsentLauncher.launch(
                                                            IntentSenderRequest.Builder(res.intentSender).build()
                                                        )
                                                    }
                                                    else -> Unit
                                                }
                                            },
                                            onDone = { viewModel.finishResultAndReturnHome() }
                                        )
                                    } else {
                                        viewModel.navigateTo(AppRoute.HOME)
                                    }
                                }

                                AppRoute.SETTINGS -> {
                                    SettingsScreen(
                                        prefs = prefs,
                                        bugCount = bugLogs.size,
                                        bugErrorCount = bugErrorCount,
                                        onBack = { viewModel.navigateTo(AppRoute.HOME) },
                                        onOpenAppearance = { viewModel.navigateTo(AppRoute.SETTINGS_APPEARANCE) },
                                        onOpenLanguage = { viewModel.navigateTo(AppRoute.SETTINGS_LANGUAGE) },
                                        onOpenDefaultQuality = { viewModel.navigateTo(AppRoute.SETTINGS_DEFAULT_QUALITY) },
                                        onCheckForUpdates = { viewModel.checkForUpdates() },
                                        onOpenBugLogs = { viewModel.openBugLogs() },
                                        onOpenAbout = { viewModel.navigateTo(AppRoute.SETTINGS_ABOUT) },
                                        onSetKeepScreenOn = { viewModel.setKeepScreenOn(it) },
                                        onSetDefaultEncoderSpeed = { viewModel.setDefaultEncoderSpeed(it) },
                                        onClearHistoryParts = { videos, stats ->
                                            viewModel.clearHistoryParts(videos, stats)
                                        }
                                    )
                                }

                                AppRoute.SETTINGS_APPEARANCE -> {
                                    AppearanceSettingsScreen(
                                        prefs = prefs,
                                        onBack = { viewModel.navigateTo(AppRoute.SETTINGS) },
                                        onSetAppearance = { viewModel.setAppearance(it) },
                                        onSetPalette = { viewModel.setPalette(it) },
                                        onSetAppIcon = { viewModel.setAppIcon(it) },
                                        onSetFontStyle = { viewModel.setFontStyle(it) },
                                        onSetTextScale = { viewModel.setTextScale(it) },
                                        onSetHomeAddButtonScale = { viewModel.setHomeAddButtonScale(it) }
                                    )
                                }

                                AppRoute.SETTINGS_LANGUAGE -> {
                                    LanguageSettingsScreen(
                                        currentLanguage = prefs.language,
                                        onBack = { viewModel.navigateTo(AppRoute.SETTINGS) },
                                        onSelectLanguage = {
                                            viewModel.setLanguage(it)
                                            viewModel.navigateTo(AppRoute.SETTINGS)
                                        }
                                    )
                                }

                                AppRoute.SETTINGS_DEFAULT_QUALITY -> {
                                    DefaultQualitySettingsScreen(
                                        defaultConfig = prefs.defaultConfig,
                                        savedPresets = prefs.savedPresets,
                                        onBack = { viewModel.navigateTo(AppRoute.SETTINGS) },
                                        onUpdateDefaultConfig = { viewModel.updateDefaultConfig(it) },
                                        onSaveProfile = { name -> viewModel.saveUserPreset(name, prefs.defaultConfig) },
                                        onDeleteProfile = { id -> viewModel.deleteUserPreset(id) }
                                    )
                                }

                                AppRoute.SETTINGS_ABOUT -> {
                                    AboutSettingsScreen(
                                        onBack = { viewModel.navigateTo(AppRoute.SETTINGS) },
                                        onCheckForUpdates = { viewModel.checkForUpdates() }
                                    )
                                }

                                AppRoute.BUG_LOGS -> {
                                    BugLogScreen(
                                        logs = bugLogs,
                                        onBack = { viewModel.closeBugLogs() },
                                        onDownloadTxt = { viewModel.downloadBugLogTxt() },
                                        onShareTxt = { startActivity(viewModel.buildShareBugLogIntent()) },
                                        onCopyAllText = { viewModel.getBugLogTxtText() },
                                        onClearLogs = { viewModel.clearBugLogs() }
                                    )
                                }

                                AppRoute.AUDIO_STUDIO -> {
                                    AudioStudioScreen(
                                        initialTab = audioStudioTab,
                                        initialUris = audioStudioInitialUris,
                                        onBack = { viewModel.navigateTo(AppRoute.HOME) }
                                    )
                                }

                                AppRoute.IMAGE_STUDIO -> {
                                    ImageStudioScreen(
                                        initialTab = imageStudioTab,
                                        initialUris = imageStudioInitialUris,
                                        onBack = { viewModel.navigateTo(AppRoute.HOME) }
                                    )
                                }

                                AppRoute.QUALITY_COMPARE -> {
                                    QualityCompareScreen(
                                        kind = qualityCompareKind,
                                        onBack = { viewModel.navigateTo(AppRoute.HOME) }
                                    )
                                }

                                AppRoute.MEDIA_INFO -> {
                                    MediaInfoScreen(
                                        initialUri = mediaInfoInitialUri,
                                        mimeFilter = mediaInfoMimeFilter,
                                        onBack = { viewModel.closeMediaInfo() }
                                    )
                                }
                            }
                        }

                        UpdateCheckDialog(
                            updateState = updateState,
                            downloadState = updateDownloadState,
                            onDismiss = { viewModel.dismissUpdateDialog() },
                            onStartDownload = { upd ->
                                val url = upd.downloadUrl.ifBlank { upd.releaseUrl }
                                if (url.endsWith(".apk", ignoreCase = true)) {
                                    viewModel.startUpdateDownload(upd)
                                } else {
                                    runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                                }
                            },
                            onCancelDownload = { viewModel.cancelUpdateDownload() },
                            onInstallReadyApk = { apkFile -> launchApkInstaller(apkFile) },
                            onOpenUrl = { url ->
                                runCatching {
                                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                }
                            }
                        )

                        if (showToolsMusicLibraryDialog && pendingAudioToolTab != null) {
                            val activeTab = pendingAudioToolTab!!
                            DeviceMusicLibraryDialog(
                                allowMultiple = activeTab == AudioStudioTab.COMPRESS || activeTab == AudioStudioTab.EDIT_MERGE,
                                onDismiss = {
                                    showToolsMusicLibraryDialog = false
                                    pendingAudioToolTab = null
                                },
                                onSelected = { uris ->
                                    showToolsMusicLibraryDialog = false
                                    pendingAudioToolTab = null
                                    if (uris.isNotEmpty()) {
                                        viewModel.openAudioStudio(activeTab, uris)
                                    }
                                }
                            )
                        }

                        if (showMediaInfoMusicLibraryDialog) {
                            DeviceMusicLibraryDialog(
                                allowMultiple = false,
                                onDismiss = { showMediaInfoMusicLibraryDialog = false },
                                onSelected = { uris ->
                                    showMediaInfoMusicLibraryDialog = false
                                    uris.firstOrNull()?.let { viewModel.openMediaInfo(it, "audio/*") }
                                }
                            )
                        }

                        incomingShare?.let { payload ->
                            IncomingShareActionSheet(
                                payload = payload,
                                onDismiss = { pendingIncomingShareState.value = null },
                                onSelectVideoMode = { mode ->
                                    pendingIncomingShareState.value = null
                                    viewModel.loadPickedVideos(payload.uris, initialMode = mode, focusedToolMode = mode != OutputMode.COMPRESS_VIDEO)
                                },
                                onSelectAudioTab = { tab ->
                                    pendingIncomingShareState.value = null
                                    viewModel.openAudioStudio(tab, payload.uris)
                                },
                                onSelectImageTab = { tab ->
                                    pendingIncomingShareState.value = null
                                    viewModel.openImageStudio(tab, payload.uris)
                                },
                                onSelectMediaInfo = { mime ->
                                    pendingIncomingShareState.value = null
                                    viewModel.openMediaInfo(payload.uris.first(), mime)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingShareIntent(intent)
    }

    private fun handleIncomingShareIntent(intent: Intent?) {
        if (intent == null) return
        val uris = when (intent.action) {
            Intent.ACTION_SEND -> listOfNotNull(IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java))
            Intent.ACTION_SEND_MULTIPLE -> IntentCompat.getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri::class.java).orEmpty()
            else -> emptyList()
        }
        if (uris.isEmpty()) return
        val mime = (intent.type ?: contentResolver.getType(uris.first()).orEmpty()).lowercase(java.util.Locale.US)
        val ext = uris.first().lastPathSegment?.substringAfterLast('.', "").orEmpty().lowercase(java.util.Locale.US)
        val kind = when {
            mime.startsWith("audio/") || ext in setOf("mp3", "m4a", "wav", "ogg", "opus", "flac", "aac") -> OutputMediaKind.AUDIO
            mime.startsWith("image/") || ext in setOf("jpg", "jpeg", "png", "webp", "heic", "heif", "bmp", "gif") -> OutputMediaKind.IMAGE
            else -> OutputMediaKind.VIDEO
        }
        pendingIncomingShareState.value = IncomingSharePayload(uris = uris, kind = kind)
    }
}

private data class IncomingSharePayload(
    val uris: List<Uri>,
    val kind: OutputMediaKind
)

@OptIn(ExperimentalMaterial3Api::class)
@androidx.compose.runtime.Composable
private fun IncomingShareActionSheet(
    payload: IncomingSharePayload,
    onDismiss: () -> Unit,
    onSelectVideoMode: (OutputMode) -> Unit,
    onSelectAudioTab: (AudioStudioTab) -> Unit,
    onSelectImageTab: (ImageStudioTab) -> Unit,
    onSelectMediaInfo: (String) -> Unit
) {
    val colors = LocalMinabColors.current
    val strings = LocalAppStrings.current
    val v38 = strings.v3.v38
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        scrimColor = Color.Black.copy(alpha = 0.42f),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = MinabSpace.Lg)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = v38.shareSheetTitle,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.ink
            )
            when (payload.kind) {
                OutputMediaKind.VIDEO -> {
                    ShareActionRow(v38.shareCompressVideo, Icons.Rounded.AutoAwesome, colors.accent) { onSelectVideoMode(OutputMode.COMPRESS_VIDEO) }
                    ShareActionRow(strings.toolLosslessTrimTitle, Icons.Rounded.ContentCut, colors.accent) { onSelectVideoMode(OutputMode.LOSSLESS_TRIM) }
                    ShareActionRow(strings.v3.toolFreeformCropTitle, Icons.Rounded.Crop, colors.accent) { onSelectVideoMode(OutputMode.FREEFORM_CROP) }
                    ShareActionRow(strings.v3.toolRemuxTitle, Icons.Rounded.SwapHoriz, colors.accent) { onSelectVideoMode(OutputMode.LOSSLESS_REMUX) }
                    ShareActionRow(v38.toolAudioTrackEditTitle, Icons.Rounded.RecordVoiceOver, colors.accent) { onSelectVideoMode(OutputMode.AUDIO_TRACK_EDIT) }
                    ShareActionRow(strings.toolExtractAudioTitle, Icons.Rounded.AudioFile, colors.accent) { onSelectVideoMode(OutputMode.EXTRACT_AUDIO_MP3) }
                    ShareActionRow(strings.toolGifTitle, Icons.Rounded.GifBox, colors.accent) { onSelectVideoMode(OutputMode.EXPORT_GIF) }
                    if (payload.uris.size >= 2) {
                        ShareActionRow(strings.toolMergeTitle, Icons.Rounded.Slideshow, colors.accent) { onSelectVideoMode(OutputMode.MERGE_VIDEOS) }
                    }
                    ShareActionRow(strings.v3.toolMediaInfoVideoTitle, Icons.Rounded.Info, colors.inkSecondary) { onSelectMediaInfo("video/*") }
                }
                OutputMediaKind.AUDIO -> {
                    ShareActionRow(strings.v3.toolAudioCompressTitle, Icons.Rounded.GraphicEq, Color(0xFF2563EB)) { onSelectAudioTab(AudioStudioTab.COMPRESS) }
                    ShareActionRow(strings.v3.toolAudioEditTitle, Icons.Rounded.MusicNote, Color(0xFF2563EB)) { onSelectAudioTab(AudioStudioTab.EDIT_MERGE) }
                    ShareActionRow(strings.v3.toolAudioSplitTitle, Icons.Rounded.CallSplit, Color(0xFF2563EB)) { onSelectAudioTab(AudioStudioTab.AUTO_SPLIT) }
                    ShareActionRow(strings.v3.toolMediaInfoAudioTitle, Icons.Rounded.Info, colors.inkSecondary) { onSelectMediaInfo("audio/*") }
                }
                OutputMediaKind.IMAGE -> {
                    ShareActionRow(strings.v3.toolImageCompressTitle, Icons.Rounded.Image, Color(0xFFE11D48)) { onSelectImageTab(ImageStudioTab.COMPRESS) }
                    ShareActionRow(strings.v3.help.toolImageConvertTitle, Icons.Rounded.SwapHoriz, Color(0xFFE11D48)) { onSelectImageTab(ImageStudioTab.CONVERT) }
                    ShareActionRow(strings.v3.toolImageResizeTitle, Icons.Rounded.Crop, Color(0xFFE11D48)) { onSelectImageTab(ImageStudioTab.RESIZE_CROP) }
                    ShareActionRow(strings.v3.toolImageWatermarkTitle, Icons.Rounded.BrandingWatermark, Color(0xFFE11D48)) { onSelectImageTab(ImageStudioTab.WATERMARK) }
                    ShareActionRow(v38.toolMakeSlideshowTitle, Icons.Rounded.Slideshow, Color(0xFF0D9468)) { onSelectImageTab(ImageStudioTab.SLIDESHOW) }
                    ShareActionRow(strings.v3.toolMediaInfoImageTitle, Icons.Rounded.Info, colors.inkSecondary) { onSelectMediaInfo("image/*") }
                }
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun ShareActionRow(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit
) {
    val colors = LocalMinabColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.canvas,
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = tint.copy(alpha = 0.13f),
                modifier = Modifier.size(32.dp)
            ) {
                androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(17.dp))
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.ink,
                modifier = Modifier.weight(1f)
            )
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.inkMuted)
        }
    }
}

private enum class PickerSource {
    NONE,
    SINGLE_GALLERY,
    SINGLE_FILE,
    MULTI_GALLERY,
    MULTI_FILE,
    TOOL_GALLERY,
    TOOL_FILE
}
