package com.pocketbrake.app.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.ScreenLockPortrait
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketbrake.app.BuildConfig
import com.pocketbrake.app.R
import com.pocketbrake.app.data.UpdateCheckResult
import com.pocketbrake.app.data.UpdateDownloadState
import com.pocketbrake.app.data.UserPreferencesState
import com.pocketbrake.app.engine.HandBrakeCommandBuilder
import com.pocketbrake.app.model.AppAppearance
import com.pocketbrake.app.model.AppFontStyle
import com.pocketbrake.app.model.AppIconStyle
import com.pocketbrake.app.model.AppLanguage
import com.pocketbrake.app.model.AppThemePalette
import com.pocketbrake.app.model.AudioMode
import com.pocketbrake.app.model.CompressionConfig
import com.pocketbrake.app.model.CompressionEngine
import com.pocketbrake.app.model.CompressionPreset
import com.pocketbrake.app.model.EncoderSpeed
import com.pocketbrake.app.model.OutputContainer
import com.pocketbrake.app.model.SavedUserPreset
import com.pocketbrake.app.model.SubtitleMode
import com.pocketbrake.app.model.TargetResolution
import com.pocketbrake.app.model.VideoCodec
import com.pocketbrake.app.ui.MainViewModel
import com.pocketbrake.app.ui.components.CountryFlagIcon
import com.pocketbrake.app.ui.components.EditorialPrimaryButton
import com.pocketbrake.app.ui.components.EditorialSecondaryButton
import com.pocketbrake.app.ui.components.EditorialSegmentedControl
import com.pocketbrake.app.ui.components.MinabToastBanner
import com.pocketbrake.app.ui.components.SectionOverline
import com.pocketbrake.app.ui.components.SegmentOption
import com.pocketbrake.app.ui.components.TactileChip
import com.pocketbrake.app.ui.components.TickedValueSlider
import com.pocketbrake.app.ui.components.formatBytesReadable
import com.pocketbrake.app.ui.components.languageEnglishName
import com.pocketbrake.app.ui.components.languageNativeName
import com.pocketbrake.app.ui.components.ltrIsolate
import com.pocketbrake.app.ui.i18n.LocalAppStrings
import com.pocketbrake.app.ui.theme.EstedadFontFamily
import com.pocketbrake.app.ui.theme.JetBrainsMonoFontFamily
import com.pocketbrake.app.ui.theme.LocalAppIconStyle
import com.pocketbrake.app.ui.theme.LocalMinabColors
import com.pocketbrake.app.ui.theme.MinabMono
import com.pocketbrake.app.ui.theme.MinabRadius
import com.pocketbrake.app.ui.theme.MinabSpace
import com.pocketbrake.app.ui.theme.OutfitFontFamily
import com.pocketbrake.app.ui.theme.PlusJakartaFontFamily
import com.pocketbrake.app.ui.theme.SahelFontFamily
import com.pocketbrake.app.ui.theme.VazirmatnFontFamily
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    prefs: UserPreferencesState,
    bugCount: Int,
    bugErrorCount: Int,
    onBack: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenLanguage: () -> Unit,
    onOpenDefaultQuality: () -> Unit,
    onCheckForUpdates: () -> Unit,
    onOpenBugLogs: () -> Unit,
    onOpenAbout: () -> Unit,
    onSetKeepScreenOn: (Boolean) -> Unit,
    onSetDefaultEncoderSpeed: (com.pocketbrake.app.model.EncoderSpeed) -> Unit = {},
    onClearHistoryParts: (clearVideos: Boolean, resetStats: Boolean) -> Unit
) {
    val colors = LocalMinabColors.current
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    fun isIgnoringBatteryOpt(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            pm?.isIgnoringBatteryOptimizations(context.packageName) == true
        } else {
            true
        }
    }

    var toastMessage by remember { mutableStateOf<String?>(null) }
    var showSpeedHelpDialog by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }
    var bgUnrestricted by remember { mutableStateOf(isIgnoringBatteryOpt()) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                bgUnrestricted = isIgnoringBatteryOpt()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        SettingsTopBar(title = strings.settingsTitle, onBack = onBack)
        HorizontalDivider(color = colors.border)

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                MinabToastBanner(
                    visible = !toastMessage.isNullOrBlank(),
                    message = toastMessage.orEmpty(),
                    isError = false,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }

            // 1. Preferences Group
            item {
                SectionOverline(
                    text = strings.settingsPreferencesGroup,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                )
                Surface(
                    shape = RoundedCornerShape(MinabRadius.Card),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        SettingsNavRow(
                            icon = Icons.Rounded.Palette,
                            iconTint = colors.accent,
                            title = strings.settingsAppearanceGroup,
                            subtitle = "${strings.appearanceNames[prefs.appearance] ?: ""} · ${strings.paletteNames[prefs.palette] ?: ""}",
                            onClick = onOpenAppearance
                        )
                        HorizontalDivider(color = colors.border, modifier = Modifier.padding(start = 52.dp, end = 12.dp))
                        SettingsNavRow(
                            icon = Icons.Rounded.Language,
                            iconTint = colors.accent,
                            title = strings.settingsLanguageGroup,
                            subtitle = languageNativeName(prefs.language),
                            trailingContent = { CountryFlagIcon(language = prefs.language) },
                            onClick = onOpenLanguage
                        )
                        HorizontalDivider(color = colors.border, modifier = Modifier.padding(start = 52.dp, end = 12.dp))
                        SettingsNavRow(
                            icon = Icons.Rounded.Tune,
                            iconTint = colors.accent,
                            title = strings.customPresetsPageTitle,
                            subtitle = ltrIsolate("${prefs.savedPresets.size} · Smart Auto"),
                            onClick = onOpenDefaultQuality
                        )
                    }
                }
            }

            // 2. Processing & Background Group
            item {
                SectionOverline(
                    text = strings.settingsProcessingGroup,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                )
                Surface(
                    shape = RoundedCornerShape(MinabRadius.Card),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        SettingsNavRow(
                            icon = Icons.Rounded.BatteryChargingFull,
                            iconTint = if (bgUnrestricted) colors.success else colors.warning,
                            title = strings.backgroundProcessingLabel,
                            subtitle = strings.backgroundProcessingSub,
                            trailingContent = {
                                Surface(
                                    shape = RoundedCornerShape(MinabRadius.Micro),
                                    color = (if (bgUnrestricted) colors.success else colors.warning).copy(alpha = 0.14f),
                                    border = BorderStroke(
                                        1.dp,
                                        (if (bgUnrestricted) colors.success else colors.warning).copy(alpha = 0.35f)
                                    )
                                ) {
                                    Text(
                                        text = if (bgUnrestricted) strings.bgUnrestrictedBadge else strings.bgOptimizedBadge,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                        color = if (bgUnrestricted) colors.success else colors.warning,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            },
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                    val reqIntent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                        data = Uri.parse("package:${context.packageName}")
                                    }
                                    runCatching { context.startActivity(reqIntent) }
                                        .onFailure {
                                            val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                                data = Uri.parse("package:${context.packageName}")
                                            }
                                            runCatching { context.startActivity(fallback) }
                                        }
                                }
                            }
                        )
                        HorizontalDivider(color = colors.border, modifier = Modifier.padding(start = 52.dp, end = 12.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSetKeepScreenOn(!prefs.keepScreenOn) }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.accent.copy(alpha = 0.11f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ScreenLockPortrait,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.keepScreenOnLabel,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold),
                                    color = colors.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = strings.keepScreenOnSub,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    color = colors.inkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Switch(
                                checked = prefs.keepScreenOn,
                                onCheckedChange = onSetKeepScreenOn
                            )
                        }
                        HorizontalDivider(color = colors.border, modifier = Modifier.padding(start = 14.dp, end = 12.dp))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings.v3.help.defaultSpeedTitle,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold),
                                        color = colors.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = strings.v3.help.defaultSpeedSub,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                        color = colors.inkSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { showSpeedHelpDialog = true },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Info,
                                        contentDescription = strings.v3.help.defaultSpeedTitle,
                                        tint = colors.accent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                com.pocketbrake.app.model.EncoderSpeed.entries.forEach { sp ->
                                    TactileChip(
                                        text = sp.label,
                                        selected = prefs.defaultEncoderSpeed == sp,
                                        onClick = { onSetDefaultEncoderSpeed(sp) },
                                        modifier = Modifier.weight(1f),
                                        height = 30.dp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Storage & Data Group
            item {
                SectionOverline(
                    text = strings.settingsStorageGroup,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                )
                Surface(
                    shape = RoundedCornerShape(MinabRadius.Card),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SettingsNavRow(
                        icon = Icons.Rounded.DeleteOutline,
                        iconTint = colors.danger,
                        titleColor = colors.danger,
                        title = strings.clearHistoryLabel,
                        subtitle = "${prefs.recentRecords.size} • ${formatBytesReadable(prefs.totalBytesSaved)}",
                        onClick = { showClearDialog = true }
                    )
                }
            }

            // 4. Support & About Group
            item {
                SectionOverline(
                    text = strings.settingsSupportGroup,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                )
                Surface(
                    shape = RoundedCornerShape(MinabRadius.Card),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        SettingsNavRow(
                            icon = Icons.Rounded.BugReport,
                            iconTint = if (bugErrorCount > 0) colors.danger else colors.accent,
                            title = strings.openBugLogsBtn,
                            subtitle = strings.bugLogCountBadge(bugCount),
                            trailingContent = {
                                Surface(
                                    shape = RoundedCornerShape(MinabRadius.Micro),
                                    color = if (bugErrorCount > 0) colors.danger.copy(alpha = 0.13f) else colors.surfaceSubtle,
                                    border = BorderStroke(
                                        1.dp,
                                        if (bugErrorCount > 0) colors.danger.copy(alpha = 0.35f) else colors.border
                                    )
                                ) {
                                    Text(
                                        text = ltrIsolate("$bugCount"),
                                        style = MinabMono.bodySmall.copy(fontSize = 10.5.sp),
                                        color = if (bugErrorCount > 0) colors.danger else colors.inkSecondary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            },
                            onClick = onOpenBugLogs
                        )
                        HorizontalDivider(color = colors.border, modifier = Modifier.padding(start = 52.dp, end = 12.dp))
                        SettingsNavRow(
                            icon = Icons.Rounded.SystemUpdate,
                            iconTint = colors.accent,
                            title = strings.checkUpdatesTitle,
                            subtitle = ltrIsolate("${strings.versionLabel} v${BuildConfig.VERSION_NAME}"),
                            onClick = onCheckForUpdates
                        )
                        HorizontalDivider(color = colors.border, modifier = Modifier.padding(start = 52.dp, end = 12.dp))
                        SettingsNavRow(
                            icon = Icons.Rounded.Info,
                            iconTint = colors.inkSecondary,
                            title = strings.aboutMenuTitle,
                            subtitle = ltrIsolate("${strings.appName} v${BuildConfig.VERSION_NAME}"),
                            onClick = onOpenAbout
                        )
                    }
                }
            }
        }
    }

    if (showClearDialog) {
        ClearHistoryConfirmationDialog(
            onDismiss = { showClearDialog = false },
            onConfirm = { clearVideos, resetStats ->
                showClearDialog = false
                onClearHistoryParts(clearVideos, resetStats)
                toastMessage = strings.historyClearedMsg
            }
        )
    }

    if (showSpeedHelpDialog) {
        AlertDialog(
            onDismissRequest = { showSpeedHelpDialog = false },
            containerColor = colors.surface,
            title = { Text(strings.v3.help.defaultSpeedTitle, color = colors.ink, fontWeight = FontWeight.Bold) },
            text = { Text(strings.v3.help.speedHelp, style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary) },
            confirmButton = {
                TextButton(onClick = { showSpeedHelpDialog = false }) {
                    Text(strings.close, color = colors.accent, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
fun ClearHistoryConfirmationDialog(
    onDismiss: () -> Unit,
    onConfirm: (clearVideos: Boolean, resetStats: Boolean) -> Unit
) {
    val colors = LocalMinabColors.current
    val strings = LocalAppStrings.current
    var clearVideos by remember { mutableStateOf(true) }
    var resetStats by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = { Text(strings.clearHistoryLabel, color = colors.ink) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(MinabRadius.Control))
                        .clickable { clearVideos = !clearVideos }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = clearVideos,
                        onCheckedChange = { clearVideos = it },
                        colors = CheckboxDefaults.colors(checkedColor = colors.danger)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.clearOptionVideos,
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.ink
                        )
                        Text(
                            text = strings.clearOptionVideosSub,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(MinabRadius.Control))
                        .clickable { resetStats = !resetStats }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = resetStats,
                        onCheckedChange = { resetStats = it },
                        colors = CheckboxDefaults.colors(checkedColor = colors.danger)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.clearOptionStats,
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.ink
                        )
                        Text(
                            text = strings.clearOptionStatsSub,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = clearVideos || resetStats,
                onClick = { onConfirm(clearVideos, resetStats) }
            ) {
                Text(
                    text = strings.clearSelectedBtn,
                    color = if (clearVideos || resetStats) colors.danger else colors.inkMuted,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.deleteCancel, color = colors.ink)
            }
        }
    )
}

@Composable
fun AppearanceSettingsScreen(
    prefs: UserPreferencesState,
    onBack: () -> Unit,
    onSetAppearance: (AppAppearance) -> Unit,
    onSetPalette: (AppThemePalette) -> Unit,
    onSetAppIcon: (AppIconStyle) -> Unit,
    onSetFontStyle: (AppFontStyle) -> Unit = {},
    onSetTextScale: (Float) -> Unit = {},
    onSetHomeAddButtonScale: (Float) -> Unit = {}
) {
    val colors = LocalMinabColors.current
    val strings = LocalAppStrings.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        SettingsTopBar(title = strings.settingsAppearanceGroup, onBack = onBack)
        HorizontalDivider(color = colors.border)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = MinabSpace.Lg, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Compact Live Typography & Theme Preview Card
            Surface(
                shape = RoundedCornerShape(MinabRadius.Card),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(colors.accent)
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = strings.v3.appearancePreviewSample,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = ltrIsolate("1080p → 720p · RF 26 · -68% · ${(prefs.textScale * 100).roundToInt()}%"),
                            style = MinabMono.bodySmall.copy(fontSize = 10.5.sp),
                            color = colors.accent
                        )
                    }
                }
            }

            // Compact 4-Column Theme Appearance Grid
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(strings.appearanceTitle, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                AppAppearance.entries.chunked(4).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        rowItems.forEach { app ->
                            val selected = prefs.appearance == app
                            val bgTint = when (app) {
                                AppAppearance.LIGHT -> Color(0xFFF6F6F3)
                                AppAppearance.GOLD -> Color(0xFFF7F1E2)
                                AppAppearance.ROSE -> Color(0xFFFBF1F2)
                                AppAppearance.DARK -> Color(0xFF171A20)
                                AppAppearance.MIDNIGHT -> Color(0xFF101829)
                                AppAppearance.AMOLED -> Color(0xFF000000)
                                AppAppearance.SYSTEM -> colors.surfaceSubtle
                            }
                            val fgDot = when (app) {
                                AppAppearance.LIGHT, AppAppearance.GOLD, AppAppearance.ROSE -> Color(0xFF1D222B)
                                AppAppearance.DARK, AppAppearance.MIDNIGHT, AppAppearance.AMOLED -> Color.White
                                AppAppearance.SYSTEM -> colors.ink
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) colors.accentSoft else colors.surface,
                                border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) colors.accent else colors.border),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSetAppearance(app) }
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 4.dp)
                                            .height(20.dp)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(bgTint)
                                            .border(0.75.dp, colors.borderStrong, RoundedCornerShape(5.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (selected) {
                                            Icon(Icons.Rounded.Check, contentDescription = null, tint = if (app == AppAppearance.SYSTEM) colors.accent else fgDot, modifier = Modifier.size(13.dp))
                                        }
                                    }
                                    Text(
                                        text = strings.appearanceNames[app] ?: app.name,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (selected) colors.accent else colors.inkSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        repeat(4 - rowItems.size) { Spacer(modifier = Modifier.weight(1f)) }
                    }
                }
            }

            // Compact Single-Row Circular Accent Palette
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(strings.paletteTitle, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppThemePalette.entries.forEach { pal ->
                        val selected = prefs.palette == pal
                        val swatch = when (pal) {
                            AppThemePalette.TERRACOTTA -> if (prefs.appearance == AppAppearance.GOLD) Color(0xFFB68328) else Color(0xFFE04420)
                            AppThemePalette.COBALT -> Color(0xFF255BE3)
                            AppThemePalette.SAGE -> Color(0xFF167953)
                            AppThemePalette.AMETHYST -> Color(0xFF7B4FD6)
                            AppThemePalette.OCEAN -> Color(0xFF0E7A8A)
                            AppThemePalette.CRIMSON -> Color(0xFFC9304C)
                            AppThemePalette.DYNAMIC -> colors.accent
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onSetPalette(pal) }
                                .padding(horizontal = 2.dp, vertical = 2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (selected) 32.dp else 28.dp)
                                    .clip(CircleShape)
                                    .background(swatch)
                                    .border(
                                        width = if (selected) 2.dp else 0.dp,
                                        color = if (selected) colors.ink else Color.Transparent,
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                                }
                            }
                            Text(
                                text = (strings.paletteNames[pal] ?: pal.name).take(7),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = if (selected) colors.ink else colors.inkMuted,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = colors.border)

            // Font Family Selector (Item #3: Sahel, Estedad, Outfit + 4 zero-KB options)
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(strings.v3.fontStyleTitle, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                val fontEntries = listOf(
                    Triple(AppFontStyle.DEFAULT, strings.v3.fontDefaultLabel, if (prefs.language == AppLanguage.FA || prefs.language == AppLanguage.AR) VazirmatnFontFamily else PlusJakartaFontFamily),
                    Triple(AppFontStyle.SAHEL, strings.v3.fontSahelLabel, SahelFontFamily),
                    Triple(AppFontStyle.ESTEDAD, strings.v3.fontEstedadLabel, EstedadFontFamily),
                    Triple(AppFontStyle.OUTFIT, strings.v3.fontOutfitLabel, OutfitFontFamily),
                    Triple(AppFontStyle.SYSTEM, strings.v3.fontSystemLabel, androidx.compose.ui.text.font.FontFamily.Default),
                    Triple(AppFontStyle.SERIF, strings.v3.fontSerifLabel, androidx.compose.ui.text.font.FontFamily.Serif),
                    Triple(AppFontStyle.MONO, strings.v3.fontMonoLabel, JetBrainsMonoFontFamily)
                )
                fontEntries.chunked(4).forEach { rowFonts ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        rowFonts.forEach { (style, label, family) ->
                            val selected = prefs.fontStyle == style
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) colors.accent else colors.surfaceSubtle,
                                border = BorderStroke(1.dp, if (selected) colors.accent else colors.border),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSetFontStyle(style) }
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = family,
                                            fontSize = 11.5.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (selected) Color.White else colors.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        repeat(4 - rowFonts.size) { Spacer(modifier = Modifier.weight(1f)) }
                    }
                }
            }

            // Text Size Scale Slider (85% .. 120%)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.v3.textSizeTitle, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = ltrIsolate("${(prefs.textScale * 100).roundToInt()}%"),
                            style = MinabMono.label,
                            color = colors.accent
                        )
                        if (kotlin.math.abs(prefs.textScale - 1.0f) > 0.02f) {
                            Text(
                                text = strings.v3.textSizeReset,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.inkSecondary,
                                modifier = Modifier.clickable { onSetTextScale(1.0f) }
                            )
                        }
                    }
                }
                TickedValueSlider(
                    value = prefs.textScale.coerceIn(0.85f, 1.20f),
                    valueRange = 0.85f..1.20f,
                    ticks = listOf(0.85f, 0.92f, 1.0f, 1.08f, 1.15f, 1.20f),
                    onValueChange = { raw ->
                        val snapped = ((raw * 20f).roundToInt() / 20f).coerceIn(0.85f, 1.20f)
                        onSetTextScale(snapped)
                    }
                )
            }

            // Home Add (+) Button Size Slider (100% .. 200%, default 145%)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.v3.homeAddBtnSizeTitle, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = ltrIsolate("${(prefs.homeAddButtonScale * 100).roundToInt()}%"),
                            style = MinabMono.label,
                            color = colors.accent
                        )
                        if (kotlin.math.abs(prefs.homeAddButtonScale - 1.45f) > 0.03f) {
                            Text(
                                text = strings.v3.textSizeReset,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.inkSecondary,
                                modifier = Modifier.clickable { onSetHomeAddButtonScale(1.45f) }
                            )
                        }
                    }
                }
                TickedValueSlider(
                    value = prefs.homeAddButtonScale.coerceIn(1.0f, 2.0f),
                    valueRange = 1.0f..2.0f,
                    ticks = listOf(1.0f, 1.25f, 1.45f, 1.75f, 2.0f),
                    onValueChange = { raw ->
                        val snapped = ((raw * 20f).roundToInt() / 20f).coerceIn(1.0f, 2.0f)
                        onSetHomeAddButtonScale(snapped)
                    }
                )
            }

            HorizontalDivider(color = colors.border)

            // Compact Switchable App Icon Selector
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(strings.appIconTitle, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        Triple(AppIconStyle.GOLDEN_PLAY, strings.appIconGolden, R.drawable.ic_minab_bird),
                        Triple(AppIconStyle.CLASSIC_BIRD, strings.appIconClassic, R.drawable.ic_minab_bird_classic)
                    ).forEach { (style, label, drawableId) ->
                        val selected = prefs.appIcon == style
                        Surface(
                            shape = RoundedCornerShape(MinabRadius.Card),
                            color = if (selected) colors.accentSoft else colors.surface,
                            border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) colors.accent else colors.border),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(MinabRadius.Card))
                                .clickable { onSetAppIcon(style) }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFFFAF5EB),
                                    border = BorderStroke(1.dp, colors.border)
                                ) {
                                    Image(
                                        painter = painterResource(id = drawableId),
                                        contentDescription = label,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.size(34.dp).padding(3.dp)
                                    )
                                }
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) colors.ink else colors.inkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
                Text(
                    text = strings.appIconAppliedHint,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                    color = colors.inkMuted
                )
            }
        }
    }
}

@Composable
fun LanguageSettingsScreen(
    currentLanguage: AppLanguage,
    onBack: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit
) {
    val colors = LocalMinabColors.current
    val strings = LocalAppStrings.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        SettingsTopBar(title = strings.settingsLanguageGroup, onBack = onBack)
        HorizontalDivider(color = colors.border)

        Text(
            text = strings.languageNote,
            style = MaterialTheme.typography.bodySmall,
            color = colors.inkSecondary,
            modifier = Modifier.padding(horizontal = MinabSpace.Lg, vertical = 10.dp)
        )
        HorizontalDivider(color = colors.border)

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val langRows = AppLanguage.entries.chunked(2)
            itemsIndexed(langRows) { _, rowLangs ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowLangs.forEach { lang ->
                        val isSel = lang == currentLanguage
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSel) colors.accentSoft else colors.surface,
                            border = BorderStroke(if (isSel) 1.5.dp else 1.dp, if (isSel) colors.accent else colors.border),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectLanguage(lang) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CountryFlagIcon(language = lang)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = languageNativeName(lang),
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontSize = 12.5.sp,
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.SemiBold
                                        ),
                                        color = if (isSel) colors.accent else colors.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = languageEnglishName(lang),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = colors.inkSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (isSel) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = colors.accent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                    if (rowLangs.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DefaultQualitySettingsScreen(
    defaultConfig: CompressionConfig,
    savedPresets: List<SavedUserPreset>,
    onBack: () -> Unit,
    onUpdateDefaultConfig: (CompressionConfig) -> Unit,
    onSaveProfile: (String) -> Unit,
    onDeleteProfile: (String) -> Unit
) {
    val colors = LocalMinabColors.current
    val strings = LocalAppStrings.current
    var showCreateProfileDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        SettingsTopBar(title = strings.customPresetsPageTitle, onBack = onBack)
        HorizontalDivider(color = colors.border)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(MinabSpace.Lg),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(MinabRadius.Control),
                color = colors.accentSoft,
                border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.28f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = strings.customPresetsSafeNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.ink,
                    modifier = Modifier.padding(12.dp)
                )
            }

            // Saved Profiles Manager (Requirement #18)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = strings.profilesSectionTitle,
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.inkSecondary
                    )
                    TextButton(onClick = { showCreateProfileDialog = true }) {
                        Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, tint = colors.accent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.createProfileBtn, style = MaterialTheme.typography.labelMedium, color = colors.accent)
                    }
                }

                if (savedPresets.isEmpty()) {
                    Text(
                        text = strings.presetNameHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkMuted
                    )
                } else {
                    savedPresets.forEach { preset ->
                        Surface(
                            shape = RoundedCornerShape(MinabRadius.Control),
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(MinabRadius.Control))
                                .clickable { onUpdateDefaultConfig(preset.config) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(preset.name, style = MaterialTheme.typography.titleSmall, color = colors.ink)
                                    Text(
                                        text = ltrIsolate("${preset.config.codec.label} · ${strings.resLabel[preset.config.resolution] ?: ""} · RF ${preset.config.rf} · ${strings.audioLabelMap[preset.config.audioMode] ?: ""}"),
                                        style = MinabMono.bodySmall,
                                        color = colors.inkSecondary
                                    )
                                }
                                IconButton(onClick = { onDeleteProfile(preset.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = colors.danger, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = colors.border)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(strings.engineSection, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                EditorialSegmentedControl(
                    options = listOf(
                        SegmentOption(CompressionEngine.SOFTWARE_FFMPEG, strings.engineSoftware),
                        SegmentOption(CompressionEngine.HARDWARE_MEDIACODEC, strings.engineHardware)
                    ),
                    selected = defaultConfig.engine,
                    onSelect = { onUpdateDefaultConfig(defaultConfig.copy(engine = it)) },
                    height = 40.dp
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(strings.presetSection, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                EditorialSegmentedControl(
                    options = listOf(
                        SegmentOption(CompressionPreset.SOCIAL, strings.presetSmall),
                        SegmentOption(CompressionPreset.BALANCED, strings.presetBalanced),
                        SegmentOption(CompressionPreset.ARCHIVE, strings.presetHighQuality)
                    ),
                    selected = when (defaultConfig.preset) {
                        CompressionPreset.SOCIAL -> CompressionPreset.SOCIAL
                        CompressionPreset.ARCHIVE -> CompressionPreset.ARCHIVE
                        else -> CompressionPreset.BALANCED
                    },
                    onSelect = { preset ->
                        onUpdateDefaultConfig(HandBrakeCommandBuilder.applyPreset(defaultConfig, preset))
                    },
                    height = 40.dp
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(strings.rfLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                    Text(ltrIsolate("RF ${defaultConfig.rf}"), style = MinabMono.metric, color = colors.accent)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(onClick = {
                        onUpdateDefaultConfig(defaultConfig.copy(rf = (defaultConfig.rf - 1).coerceAtLeast(16)))
                    }) {
                        Icon(Icons.Rounded.Remove, contentDescription = null, tint = colors.ink)
                    }
                    Slider(
                        value = defaultConfig.rf.toFloat(),
                        valueRange = 16f..32f,
                        onValueChange = { onUpdateDefaultConfig(defaultConfig.copy(rf = it.roundToInt().coerceIn(16, 32))) },
                        colors = SliderDefaults.colors(thumbColor = colors.accent, activeTrackColor = colors.accent),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = {
                        onUpdateDefaultConfig(defaultConfig.copy(rf = (defaultConfig.rf + 1).coerceAtMost(32)))
                    }) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = colors.ink)
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(strings.resolutionLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TargetResolution.entries.filter { it != TargetResolution.P2160 }.forEach { res ->
                        TactileChip(
                            text = ltrIsolate(strings.resLabel[res] ?: res.name),
                            selected = defaultConfig.resolution == res,
                            onClick = { onUpdateDefaultConfig(defaultConfig.copy(resolution = res)) }
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(strings.codecLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                EditorialSegmentedControl(
                    options = VideoCodec.entries.map { SegmentOption(it, if (it == VideoCodec.H265) "HEVC" else it.label) },
                    selected = defaultConfig.codec,
                    onSelect = { onUpdateDefaultConfig(defaultConfig.copy(codec = it)) },
                    height = 38.dp
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(strings.formatLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                EditorialSegmentedControl(
                    options = OutputContainer.entries.map { SegmentOption(it, it.label) },
                    selected = defaultConfig.container,
                    onSelect = { onUpdateDefaultConfig(defaultConfig.copy(container = it)) },
                    height = 38.dp,
                    compact = true
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(strings.speedLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    EncoderSpeed.entries.forEach { sp ->
                        TactileChip(
                            text = sp.label,
                            selected = defaultConfig.speed == sp,
                            onClick = { onUpdateDefaultConfig(defaultConfig.copy(speed = sp)) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(strings.audioLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        AudioMode.COPY,
                        AudioMode.AAC_192,
                        AudioMode.AAC_128,
                        AudioMode.AAC_96,
                        AudioMode.AAC_64,
                        AudioMode.MUTE
                    ).forEach { mode ->
                        TactileChip(
                            text = ltrIsolate(strings.audioLabelMap[mode] ?: mode.name),
                            selected = defaultConfig.audioMode == mode,
                            onClick = { onUpdateDefaultConfig(defaultConfig.copy(audioMode = mode)) }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.subtitleDefaultLabel, style = MaterialTheme.typography.bodyMedium, color = colors.ink, modifier = Modifier.weight(1f))
                Switch(
                    checked = defaultConfig.subtitleMode != SubtitleMode.NONE,
                    onCheckedChange = { keep ->
                        onUpdateDefaultConfig(defaultConfig.copy(subtitleMode = if (keep) SubtitleMode.COPY else SubtitleMode.NONE))
                    }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.autoCropLabel, style = MaterialTheme.typography.bodyMedium, color = colors.ink, modifier = Modifier.weight(1f))
                Switch(
                    checked = defaultConfig.autoCrop,
                    onCheckedChange = { onUpdateDefaultConfig(defaultConfig.copy(autoCrop = it)) }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.stripMetadataLabel, style = MaterialTheme.typography.bodyMedium, color = colors.ink, modifier = Modifier.weight(1f))
                Switch(
                    checked = defaultConfig.stripMetadata,
                    onCheckedChange = { onUpdateDefaultConfig(defaultConfig.copy(stripMetadata = it)) }
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            EditorialPrimaryButton(
                text = strings.createProfileBtn,
                icon = Icons.Rounded.BookmarkAdd,
                onClick = { showCreateProfileDialog = true },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (showCreateProfileDialog) {
        var profileName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateProfileDialog = false },
            containerColor = colors.surface,
            title = { Text(strings.createProfileBtn, color = colors.ink) },
            text = {
                OutlinedTextField(
                    value = profileName,
                    onValueChange = { profileName = it.take(30) },
                    placeholder = { Text(strings.presetNameHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    enabled = profileName.isNotBlank(),
                    onClick = {
                        onSaveProfile(profileName.trim())
                        showCreateProfileDialog = false
                    }
                ) {
                    Text(strings.savePresetBtn, color = colors.accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateProfileDialog = false }) {
                    Text(strings.close, color = colors.ink)
                }
            }
        )
    }
}

@Composable
fun AboutSettingsScreen(
    onBack: () -> Unit,
    onCheckForUpdates: () -> Unit
) {
    val colors = LocalMinabColors.current
    val strings = LocalAppStrings.current
    val uriHandler = LocalUriHandler.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        SettingsTopBar(title = strings.aboutMenuTitle, onBack = onBack)
        HorizontalDivider(color = colors.border)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(MinabSpace.Lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero row: Logo alongside Memorial Dedication (Requirement #1)
            Surface(
                shape = RoundedCornerShape(MinabRadius.Card),
                color = colors.surface,
                border = BorderStroke(1.dp, Color(0xFFD2B46C).copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    val heroIconRes = if (LocalAppIconStyle.current == AppIconStyle.CLASSIC_BIRD) {
                        R.drawable.ic_minab_logo_full_classic
                    } else {
                        R.drawable.ic_minab_logo_full
                    }
                    Image(
                        painter = painterResource(id = heroIconRes),
                        contentDescription = strings.appName,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(92.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = ltrIsolate(strings.appName),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.ink
                        )
                        Text(
                            text = strings.memorialText,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = Color(0xFF9C7222)
                        )
                    }
                }
            }

            // Version pill & Check for Updates CTA
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(MinabRadius.Control),
                    color = colors.surfaceSubtle,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.weight(0.92f)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(strings.versionLabel, style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                        Text(
                            text = ltrIsolate("v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"),
                            style = MinabMono.label,
                            color = colors.ink
                        )
                    }
                }

                EditorialPrimaryButton(
                    text = strings.checkUpdatesTitle,
                    icon = Icons.Rounded.SystemUpdate,
                    onClick = onCheckForUpdates,
                    modifier = Modifier.weight(1.48f),
                    height = 48.dp
                )
            }

            HorizontalDivider(color = colors.border)

            // 2x2 Highlight Feature Cards (Item #5: Refined About Showcase)
            val highlights = listOf(
                Triple(Icons.Rounded.Movie, strings.v3.aboutFeatureVideoTitle, strings.v3.aboutFeatureVideoSub),
                Triple(Icons.Rounded.GraphicEq, strings.v3.aboutFeatureStudioTitle, strings.v3.aboutFeatureStudioSub),
                Triple(Icons.Rounded.Bolt, strings.v3.aboutFeatureFastTitle, strings.v3.aboutFeatureFastSub),
                Triple(Icons.Rounded.Shield, strings.v3.aboutFeaturePrivacyTitle, strings.v3.aboutFeaturePrivacySub)
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                highlights.chunked(2).forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { (ico, title, sub) ->
                            Surface(
                                shape = RoundedCornerShape(MinabRadius.Card),
                                color = colors.surface,
                                border = BorderStroke(1.dp, colors.border),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(11.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(colors.accentSoft),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(ico, contentDescription = null, tint = colors.accent, modifier = Modifier.size(16.dp))
                                    }
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = colors.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = sub,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                        color = colors.inkSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Engines & License Details
            Surface(
                shape = RoundedCornerShape(MinabRadius.Card),
                color = colors.surfaceSubtle,
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(13.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    strings.aboutLines.forEach { line ->
                        Text(
                            text = "• $line",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary
                        )
                    }
                }
            }

            // Offline Privacy Guarantee Card
            Surface(
                shape = RoundedCornerShape(MinabRadius.Card),
                color = colors.success.copy(alpha = if (colors.isDark) 0.14f else 0.08f),
                border = BorderStroke(1.dp, colors.success.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = colors.success, modifier = Modifier.size(20.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                        Text(strings.privacyNoteTitle, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = colors.success)
                        Text(strings.privacyNoteBody, style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
                    }
                }
            }

            EditorialSecondaryButton(
                text = strings.openGithubBtn,
                onClick = {
                    runCatching { uriHandler.openUri("https://github.com/meiyou313/Minab-Video-Compressor") }
                },
                modifier = Modifier.fillMaxWidth(),
                height = 46.dp
            )
        }
    }
}

@Composable
fun UpdateCheckDialog(
    updateState: MainViewModel.UpdateUiState,
    downloadState: UpdateDownloadState = UpdateDownloadState.Idle,
    onDismiss: () -> Unit,
    onStartDownload: (UpdateCheckResult.UpdateAvailable) -> Unit = {},
    onCancelDownload: () -> Unit = {},
    onInstallReadyApk: (java.io.File) -> Unit = {},
    onOpenUrl: (String) -> Unit
) {
    val colors = LocalMinabColors.current
    val strings = LocalAppStrings.current

    when (updateState) {
        MainViewModel.UpdateUiState.Idle -> Unit
        MainViewModel.UpdateUiState.Checking -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = colors.surface,
                title = { Text(strings.checkUpdatesTitle, color = colors.ink) },
                text = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        CircularProgressIndicator(color = colors.accent, modifier = Modifier.size(26.dp))
                        Text(strings.checkingUpdatesMsg, style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary)
                    }
                },
                confirmButton = {},
                dismissButton = { TextButton(onClick = onDismiss) { Text(strings.close) } }
            )
        }
        is MainViewModel.UpdateUiState.Result -> {
            when (val res = updateState.result) {
                is UpdateCheckResult.Error -> {
                    AlertDialog(
                        onDismissRequest = onDismiss,
                        containerColor = colors.surface,
                        title = { Text(strings.checkUpdatesTitle, color = colors.danger) },
                        text = {
                            Text(
                                text = "${strings.updateCheckFailedMsg}\n\n${res.message}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkSecondary
                            )
                        },
                        confirmButton = { TextButton(onClick = onDismiss) { Text(strings.close, color = colors.ink) } }
                    )
                }
                is UpdateCheckResult.UpToDate -> {
                    AlertDialog(
                        onDismissRequest = onDismiss,
                        containerColor = colors.surface,
                        title = { Text(strings.upToDateTitle, color = colors.success) },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = strings.upToDateBody(res.currentVersion),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.ink
                                )
                                if (res.changelog.isNotBlank()) {
                                    val cleanNotes = remember(res.changelog) { formatReleaseNotes(res.changelog) }
                                    if (cleanNotes.isNotBlank()) {
                                        Text(strings.whatsNewLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(max = 180.dp)
                                                .clip(RoundedCornerShape(MinabRadius.Control))
                                                .background(colors.surfaceSubtle)
                                                .verticalScroll(rememberScrollState())
                                                .padding(10.dp)
                                        ) {
                                            Text(cleanNotes, style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
                                        }
                                    }
                                }
                            }
                        },
                        confirmButton = { TextButton(onClick = onDismiss) { Text(strings.close, color = colors.accent) } }
                    )
                }
                is UpdateCheckResult.UpdateAvailable -> {
                    val isDlThis = downloadState is UpdateDownloadState.Downloading && downloadState.version == res.latestVersion
                    val isReadyThis = downloadState is UpdateDownloadState.ReadyToInstall && downloadState.version == res.latestVersion
                    val isErrThis = downloadState is UpdateDownloadState.Error && downloadState.version == res.latestVersion
                    AlertDialog(
                        onDismissRequest = { if (!isDlThis) onDismiss() },
                        containerColor = colors.surface,
                        title = { Text(strings.updateAvailableTitle(res.latestVersion), color = colors.accent) },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = ltrIsolate("v${res.currentVersion} → v${res.latestVersion}"),
                                    style = MinabMono.metric,
                                    color = colors.ink
                                )
                                if (isDlThis) {
                                    val dl = downloadState as UpdateDownloadState.Downloading
                                    val pctStr = if (dl.progressFraction >= 0f) "${(dl.progressFraction * 100).toInt()}%" else "..."
                                    val mbDone = String.format(java.util.Locale.US, "%.1f", dl.downloadedBytes / (1024f * 1024f))
                                    val mbTotal = if (dl.totalBytes > 0L) String.format(java.util.Locale.US, " / %.1f MB", dl.totalBytes / (1024f * 1024f)) else " MB"
                                    val spd = if (dl.bytesPerSec > 0L) String.format(java.util.Locale.US, " · %.1f MB/s", dl.bytesPerSec / (1024f * 1024f)) else ""
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (dl.progressFraction >= 0f) {
                                            LinearProgressIndicator(
                                                progress = { dl.progressFraction },
                                                modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
                                                color = colors.success,
                                                trackColor = colors.surfaceSubtle
                                            )
                                        } else {
                                            LinearProgressIndicator(
                                                modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
                                                color = colors.success,
                                                trackColor = colors.surfaceSubtle
                                            )
                                        }
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(ltrIsolate("$mbDone$mbTotal$spd"), style = MinabMono.bodySmall.copy(fontSize = 10.5.sp), color = colors.inkSecondary)
                                            Text(ltrIsolate(pctStr), style = MinabMono.bodySmall.copy(fontWeight = FontWeight.Bold), color = colors.success)
                                        }
                                    }
                                } else if (isErrThis) {
                                    val err = downloadState as UpdateDownloadState.Error
                                    Text(
                                        text = "${strings.v3.updateDownloadFailed}: ${err.message}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.danger
                                    )
                                }
                                if (res.changelog.isNotBlank()) {
                                    val cleanNotes = remember(res.changelog) { formatReleaseNotes(res.changelog) }
                                    if (cleanNotes.isNotBlank()) {
                                        Text(strings.whatsNewLabel, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(max = 200.dp)
                                                .clip(RoundedCornerShape(MinabRadius.Control))
                                                .background(colors.surfaceSubtle)
                                                .verticalScroll(rememberScrollState())
                                                .padding(10.dp)
                                        ) {
                                            Text(cleanNotes, style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
                                        }
                                    }
                                }
                            }
                        },
                        confirmButton = {
                            when {
                                isDlThis -> Unit
                                isReadyThis -> {
                                    val ready = downloadState as UpdateDownloadState.ReadyToInstall
                                    TextButton(onClick = { onInstallReadyApk(ready.apkFile) }) {
                                        Text(strings.v3.installUpdateBtn, color = colors.success, fontWeight = FontWeight.Bold)
                                    }
                                }
                                else -> {
                                    TextButton(onClick = { onStartDownload(res) }) {
                                        Text(if (isErrThis) strings.retryBtn else strings.updateDownloadBtn, color = colors.accent, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        },
                        dismissButton = {
                            if (isDlThis) {
                                TextButton(onClick = onCancelDownload) { Text(strings.cancelBtn, color = colors.danger) }
                            } else {
                                TextButton(onClick = onDismiss) { Text(strings.close, color = colors.ink) }
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsTopBar(
    title: String,
    onBack: () -> Unit
) {
    val colors = LocalMinabColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = null,
                tint = colors.ink
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    titleColor: Color? = null,
    trailingContent: (@Composable () -> Unit)? = null
) {
    val colors = LocalMinabColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(iconTint.copy(alpha = 0.11f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(16.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold),
                color = titleColor ?: colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = colors.inkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (trailingContent != null) {
            trailingContent()
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.inkMuted
        )
    }
}

@Composable
private fun ThemeAppearancePreviewCard(
    appearance: AppAppearance,
    label: String,
    selected: Boolean,
    accentFallback: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalMinabColors.current
    val (bgColor, cardColor, textBarColor, accentColor) = when (appearance) {
        AppAppearance.LIGHT -> listOf(Color(0xFFF6F4EE), Color(0xFFFFFFFF), Color(0xFF1A1916), accentFallback)
        AppAppearance.GOLD -> listOf(Color(0xFFF8F1DF), Color(0xFFFEFBF2), Color(0xFF282113), Color(0xFFB68328))
        AppAppearance.ROSE -> listOf(Color(0xFFFDF2F4), Color(0xFFFFFAFB), Color(0xFF2A1419), Color(0xFFD6456B))
        AppAppearance.DARK -> listOf(Color(0xFF141518), Color(0xFF1D1F24), Color(0xFFF1EFEA), accentFallback)
        AppAppearance.MIDNIGHT -> listOf(Color(0xFF0E1624), Color(0xFF162133), Color(0xFFEDF2FA), Color(0xFF4C8DFF))
        AppAppearance.AMOLED -> listOf(Color(0xFF000000), Color(0xFF101114), Color(0xFFF3F3F5), accentFallback)
        AppAppearance.SYSTEM -> listOf(Color(0xFFF6F4EE), Color(0xFF1D1F24), Color(0xFF8C8980), accentFallback)
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(MinabRadius.Card))
            .background(if (selected) colors.accentSoft.copy(alpha = 0.45f) else colors.surface)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) colors.accent else colors.border,
                shape = RoundedCornerShape(MinabRadius.Card)
            )
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Miniature UI canvas preview (50/50 vertical Light|Dark split for SYSTEM)
        if (appearance == AppAppearance.SYSTEM) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .border(0.75.dp, Color(0xFF8C8980).copy(alpha = 0.25f), RoundedCornerShape(8.dp))
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    // Left half: Light
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(Color(0xFFF6F4EE))
                            .padding(start = 6.dp, top = 6.dp, bottom = 6.dp, end = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(24.dp)
                                    .height(5.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF1A1916).copy(alpha = 0.72f))
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(18.dp)
                                    .clip(RoundedCornerShape(topStart = 5.dp, bottomStart = 5.dp))
                                    .background(Color(0xFFFFFFFF))
                                    .padding(horizontal = 5.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(22.dp)
                                        .height(4.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF1A1916).copy(alpha = 0.45f))
                                )
                            }
                        }
                    }
                    // Right half: Dark
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(Color(0xFF141518))
                            .padding(start = 2.dp, top = 6.dp, bottom = 6.dp, end = 6.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween,
                            horizontalAlignment = Alignment.End
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(accentColor)
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(18.dp)
                                    .clip(RoundedCornerShape(topEnd = 5.dp, bottomEnd = 5.dp))
                                    .background(Color(0xFF1D1F24))
                                    .padding(horizontal = 5.dp),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(18.dp)
                                        .height(8.dp)
                                        .clip(CircleShape)
                                        .background(accentColor)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(bgColor)
                    .border(0.75.dp, textBarColor.copy(alpha = 0.14f), RoundedCornerShape(8.dp))
                    .padding(6.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(28.dp)
                                .height(5.dp)
                                .clip(CircleShape)
                                .background(textBarColor.copy(alpha = 0.72f))
                        )
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(accentColor)
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(18.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(cardColor)
                            .padding(horizontal = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .width(34.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(textBarColor.copy(alpha = 0.45f))
                        )
                        Box(
                            modifier = Modifier
                                .width(18.dp)
                                .height(8.dp)
                                .clip(CircleShape)
                                .background(accentColor)
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) colors.ink else colors.inkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(colors.accent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
        }
    }
}

private fun formatReleaseNotes(raw: String): String {
    return raw
        .lineSequence()
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .map { line ->
            val noHeading = line.replace(Regex("^#{1,6}\\s*"), "").trim()
            noHeading
        }
        .filterNot { line ->
            line.startsWith("What's New in ", ignoreCase = true) ||
                line.startsWith("Changes in ", ignoreCase = true)
        }
        .map { line ->
            val cleaned = line.replace("**", "")
            when {
                cleaned.startsWith("- ") -> "• " + cleaned.removePrefix("- ").trim()
                cleaned.startsWith("* ") -> "• " + cleaned.removePrefix("* ").trim()
                else -> cleaned
            }
        }
        .joinToString("\n")
}
