package com.pocketbrake.app

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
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
import com.pocketbrake.app.engine.CompressionCoordinator
import com.pocketbrake.app.engine.MediaStoreOutputManager
import com.pocketbrake.app.model.AppAppearance
import com.pocketbrake.app.model.CompressionState
import com.pocketbrake.app.model.OutputMode
import com.pocketbrake.app.model.SubtitleMode
import com.pocketbrake.app.ui.AppRoute
import com.pocketbrake.app.ui.MainViewModel
import com.pocketbrake.app.ui.components.MinabCanvas
import com.pocketbrake.app.ui.i18n.LocalAppStrings
import com.pocketbrake.app.ui.i18n.stringsFor
import com.pocketbrake.app.ui.screens.AboutSettingsScreen
import com.pocketbrake.app.ui.screens.AppearanceSettingsScreen
import com.pocketbrake.app.ui.screens.BugLogScreen
import com.pocketbrake.app.ui.screens.DefaultQualitySettingsScreen
import com.pocketbrake.app.ui.screens.HomeScreen
import com.pocketbrake.app.ui.screens.LanguageSettingsScreen
import com.pocketbrake.app.ui.screens.ProcessingScreen
import com.pocketbrake.app.ui.screens.ResultScreen
import com.pocketbrake.app.ui.screens.SettingsScreen
import com.pocketbrake.app.ui.screens.StudioScreen
import com.pocketbrake.app.ui.screens.UpdateCheckDialog
import com.pocketbrake.app.ui.theme.MinabMotion
import com.pocketbrake.app.ui.theme.MinabTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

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
            val progress by viewModel.compressionProgress.collectAsStateWithLifecycle()
            val activeResult by viewModel.activeResult.collectAsStateWithLifecycle()
            val comparisonFrames by viewModel.comparisonFrames.collectAsStateWithLifecycle()
            val comparisonFraction by viewModel.comparisonFraction.collectAsStateWithLifecycle()
            val bugLogs by viewModel.bugLogs.collectAsStateWithLifecycle()
            val updateState by viewModel.updateState.collectAsStateWithLifecycle()

            var pendingDeleteRecordId by remember { mutableStateOf<String?>(null) }
            var pendingToolMode by remember { mutableStateOf(OutputMode.COMPRESS_VIDEO) }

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
                pendingToolMode = OutputMode.COMPRESS_VIDEO
                if (uri != null) {
                    viewModel.loadPickedVideos(listOf(uri), initialMode = mode)
                }
            }

            val singleFilePicker = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument()
            ) { uri ->
                val mode = pendingToolMode
                pendingToolMode = OutputMode.COMPRESS_VIDEO
                if (uri != null) {
                    viewModel.loadPickedVideos(listOf(uri), initialMode = mode)
                }
            }

            val multiGalleryPicker = rememberLauncherForActivityResult(
                ActivityResultContracts.PickMultipleVisualMedia(maxItems = 25)
            ) { uris ->
                val mode = pendingToolMode
                pendingToolMode = OutputMode.COMPRESS_VIDEO
                if (uris.isNotEmpty()) {
                    viewModel.loadPickedVideos(uris, initialMode = mode)
                }
            }

            val multiFilesPicker = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenMultipleDocuments()
            ) { uris ->
                val mode = pendingToolMode
                pendingToolMode = OutputMode.COMPRESS_VIDEO
                if (uris.isNotEmpty()) {
                    viewModel.loadPickedVideos(uris, initialMode = mode)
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

            val notifPermLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) {
                viewModel.startCompression()
            }

            val deleteConsentLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.StartIntentSenderForResult()
            ) { res ->
                if (res.resultCode == Activity.RESULT_OK) {
                    pendingDeleteRecordId?.let { id ->
                        viewModel.onOriginalDeleteConfirmed(id)
                    }
                }
                pendingDeleteRecordId = null
            }

            LaunchedEffect(progress.state, progress.latestResult?.id) {
                val res = progress.latestResult
                if (progress.state == CompressionState.COMPLETED && res != null && route == AppRoute.PROCESSING) {
                    viewModel.openResult(res)
                }
            }

            BackHandler(enabled = route != AppRoute.HOME && route != AppRoute.PROCESSING) {
                when (route) {
                    AppRoute.STUDIO, AppRoute.SETTINGS -> viewModel.navigateTo(AppRoute.HOME)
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
                appIcon = prefs.appIcon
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
                                        onOpenSettings = { viewModel.navigateTo(AppRoute.SETTINGS) },
                                        onPickSingleVideo = {
                                            pendingToolMode = OutputMode.COMPRESS_VIDEO
                                            singleVideoPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                            )
                                        },
                                        onPickSingleFile = {
                                            pendingToolMode = OutputMode.COMPRESS_VIDEO
                                            singleFilePicker.launch(arrayOf("video/*"))
                                        },
                                        onPickBatchGallery = {
                                            pendingToolMode = OutputMode.COMPRESS_VIDEO
                                            multiGalleryPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                            )
                                        },
                                        onPickBatchFiles = {
                                            pendingToolMode = OutputMode.COMPRESS_VIDEO
                                            multiFilesPicker.launch(arrayOf("video/*"))
                                        },
                                        onLaunchToolFromGallery = { toolMode ->
                                            pendingToolMode = toolMode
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
                                        onLaunchToolFromFiles = { toolMode ->
                                            pendingToolMode = toolMode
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
                                        onBack = { viewModel.navigateTo(AppRoute.HOME) },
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
                                        onStartCompression = {
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                                ContextCompat.checkSelfPermission(
                                                    this@MainActivity,
                                                    Manifest.permission.POST_NOTIFICATIONS
                                                ) != PackageManager.PERMISSION_GRANTED
                                            ) {
                                                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            } else {
                                                viewModel.startCompression()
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
                                            onDeleteOriginal = {
                                                when (val res = viewModel.deleteOriginal(rec)) {
                                                    is MediaStoreOutputManager.DeleteResult.NeedsConsent -> {
                                                        pendingDeleteRecordId = rec.id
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
                                        onSetAppIcon = { viewModel.setAppIcon(it) }
                                    )
                                }

                                AppRoute.SETTINGS_LANGUAGE -> {
                                    LanguageSettingsScreen(
                                        currentLanguage = prefs.language,
                                        onBack = { viewModel.navigateTo(AppRoute.SETTINGS) },
                                        onSelectLanguage = { viewModel.setLanguage(it) }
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
                            }
                        }

                        UpdateCheckDialog(
                            updateState = updateState,
                            onDismiss = { viewModel.dismissUpdateDialog() },
                            onOpenUrl = { url ->
                                runCatching {
                                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                }
                            }
                        )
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
        when (intent.action) {
            Intent.ACTION_SEND -> {
                val uri = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                if (uri != null) viewModel.loadPickedVideos(listOf(uri))
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                val uris = IntentCompat.getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                if (!uris.isNullOrEmpty()) viewModel.loadPickedVideos(uris)
            }
        }
    }
}
