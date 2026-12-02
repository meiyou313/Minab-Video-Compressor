package com.pocketbrake.app

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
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
import com.pocketbrake.app.engine.CompressionCoordinator
import com.pocketbrake.app.engine.MediaStoreOutputManager
import com.pocketbrake.app.model.AppAppearance
import com.pocketbrake.app.model.AppLanguage
import com.pocketbrake.app.model.CompressionEngine
import com.pocketbrake.app.model.CompressionState
import com.pocketbrake.app.ui.AppRoute
import com.pocketbrake.app.ui.MainViewModel
import com.pocketbrake.app.ui.components.AuroraMeshBackground
import com.pocketbrake.app.ui.components.ThemePickerSheet
import com.pocketbrake.app.ui.i18n.LocalAppStrings
import com.pocketbrake.app.ui.i18n.stringsFor
import com.pocketbrake.app.ui.logs.AppLog
import com.pocketbrake.app.ui.screens.HomeScreen
import com.pocketbrake.app.ui.screens.ProcessingScreen
import com.pocketbrake.app.ui.screens.ResultScreen
import com.pocketbrake.app.ui.screens.SettingsScreen
import com.pocketbrake.app.ui.screens.StudioScreen
import com.pocketbrake.app.ui.theme.PocketBrakeTheme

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
            val previewState by viewModel.previewState.collectAsStateWithLifecycle()
            val progress by viewModel.compressionProgress.collectAsStateWithLifecycle()
            val activeResult by viewModel.activeResult.collectAsStateWithLifecycle()

            var showThemePicker by remember { mutableStateOf(false) }
            var pendingDeleteRecordId by remember { mutableStateOf<String?>(null) }

            val view = LocalView.current
            val systemDark = isSystemInDarkTheme()
            val isLightBars = when (prefs.appearance) {
                AppAppearance.LIGHT -> true
                AppAppearance.SYSTEM -> !systemDark
                else -> false
            }
            if (!view.isInEditMode) {
                SideEffect {
                    WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = isLightBars
                }
            }

            // Pickers
            val singleVideoPicker = rememberLauncherForActivityResult(
                ActivityResultContracts.PickVisualMedia()
            ) { uri ->
                if (uri != null) {
                    viewModel.loadPickedVideos(listOf(uri))
                }
            }

            val multiVideoPicker = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenMultipleDocuments()
            ) { uris ->
                if (uris.isNotEmpty()) {
                    viewModel.loadPickedVideos(uris)
                }
            }

            // Runtime notification permission for Android 13+
            val notifPermLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) {
                viewModel.startCompression()
            }

            // MediaStore Trash/Delete consent launcher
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

            // Auto-transition from Processing -> Result when encode completes
            LaunchedEffect(progress.state, progress.latestResult?.id) {
                val res = progress.latestResult
                if (progress.state == CompressionState.COMPLETED && res != null && route == AppRoute.PROCESSING) {
                    AppLog.info(
                        "Compress",
                        "Completed: ${res.fileName} " +
                            "(${res.originalMb} MB → ${res.compressedMb} MB, -${res.savingsPercent}%)"
                    )
                    viewModel.openResult(res)
                }
                if (progress.state == CompressionState.FAILED) {
                    AppLog.error("Compress", progress.errorMessage ?: "Compression failed")
                }
            }

            val layoutDir = if (prefs.language == AppLanguage.FA) LayoutDirection.Rtl else LayoutDirection.Ltr
            val isHwBackground = when (route) {
                AppRoute.STUDIO -> config.engine == CompressionEngine.HARDWARE_MEDIACODEC
                AppRoute.PROCESSING -> progress.activeEngine == CompressionEngine.HARDWARE_MEDIACODEC
                else -> false
            }

            PocketBrakeTheme(
                palette = prefs.palette,
                appearance = prefs.appearance
            ) {
                CompositionLocalProvider(
                    LocalAppStrings provides stringsFor(prefs.language),
                    LocalLayoutDirection provides layoutDir
                ) {
                    AuroraMeshBackground(isHardwareMode = isHwBackground) {
                        AnimatedContent(
                            targetState = route,
                            transitionSpec = {
                                (fadeIn(tween(260)) + slideInHorizontally(tween(300)) { it / 6 })
                                    .togetherWith(fadeOut(tween(200)) + slideOutHorizontally(tween(260)) { -it / 6 })
                            },
                            label = "screen_nav"
                        ) { activeRoute ->
                            when (activeRoute) {
                                AppRoute.HOME -> {
                                    HomeScreen(
                                        language = prefs.language,
                                        totalBytesSaved = prefs.totalBytesSaved,
                                        recentRecords = prefs.recentRecords,
                                        activeProgress = progress,
                                        onToggleLanguage = { viewModel.toggleLanguage() },
                                        onOpenThemePicker = { showThemePicker = true },
                                        onPickSingleVideo = {
                                            singleVideoPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                            )
                                        },
                                        onPickBatchVideos = {
                                            multiVideoPicker.launch(arrayOf("video/*"))
                                        },
                                        onResumeProcessingView = {
                                            viewModel.navigateTo(AppRoute.PROCESSING)
                                        },
                                        onOpenRecord = { rec ->
                                            viewModel.openResult(rec)
                                        },
                                        onOpenSettings = {
                                            viewModel.navigateTo(AppRoute.SETTINGS)
                                        }
                                    )
                                }

                                AppRoute.SETTINGS -> {
                                    SettingsScreen(
                                        prefs = prefs,
                                        onBack = { viewModel.navigateTo(AppRoute.HOME) },
                                        onSetAppearance = { viewModel.setAppearance(it) },
                                        onSetPalette = { viewModel.setPalette(it) },
                                        onSetLanguage = { viewModel.setLanguage(it) },
                                        onClearHistory = { viewModel.clearHistory() }
                                    )
                                }

                                AppRoute.STUDIO -> {
                                    StudioScreen(
                                        videos = selectedVideos,
                                        isProbing = isProbing,
                                        config = config,
                                        previewState = previewState,
                                        onBack = { viewModel.navigateTo(AppRoute.HOME) },
                                        onUpdateConfig = { viewModel.updateConfig(it) },
                                        onSelectPreset = { viewModel.selectPreset(it) },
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
                                        onBackHome = { viewModel.finishResultAndReturnHome() }
                                    )
                                }

                                AppRoute.RESULT -> {
                                    val rec = activeResult ?: progress.latestResult
                                    if (rec != null) {
                                        ResultScreen(
                                            record = rec,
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
                            }
                        }

                        if (showThemePicker) {
                            ThemePickerSheet(
                                currentPalette = prefs.palette,
                                currentAppearance = prefs.appearance,
                                onSelectPalette = { viewModel.setPalette(it) },
                                onSelectAppearance = { viewModel.setAppearance(it) },
                                onDismiss = { showThemePicker = false }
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
