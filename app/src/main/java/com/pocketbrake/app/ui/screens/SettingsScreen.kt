package com.pocketbrake.app.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.ScreenLockPortrait
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pocketbrake.app.BuildConfig
import com.pocketbrake.app.R
import com.pocketbrake.app.data.UserPreferencesState
import com.pocketbrake.app.engine.HandBrakeCommandBuilder
import com.pocketbrake.app.model.AppAppearance
import com.pocketbrake.app.model.AppLanguage
import com.pocketbrake.app.model.AppThemePalette
import com.pocketbrake.app.model.AudioMode
import com.pocketbrake.app.model.CompressionConfig
import com.pocketbrake.app.model.CompressionEngine
import com.pocketbrake.app.model.CompressionPreset
import com.pocketbrake.app.model.EncoderSpeed
import com.pocketbrake.app.model.OutputContainer
import com.pocketbrake.app.model.TargetResolution
import com.pocketbrake.app.model.VideoCodec
import com.pocketbrake.app.ui.components.CountryFlagIcon
import com.pocketbrake.app.ui.components.EditorialSegmentedControl
import com.pocketbrake.app.ui.components.MinabToastBanner
import com.pocketbrake.app.ui.components.SectionOverline
import com.pocketbrake.app.ui.components.SegmentOption
import com.pocketbrake.app.ui.components.TactileChip
import com.pocketbrake.app.ui.components.formatBytesReadable
import com.pocketbrake.app.ui.components.languageEnglishName
import com.pocketbrake.app.ui.components.languageNativeName
import com.pocketbrake.app.ui.components.ltrIsolate
import com.pocketbrake.app.ui.i18n.LocalAppStrings
import com.pocketbrake.app.ui.theme.LocalMinabColors
import com.pocketbrake.app.ui.theme.MinabMono
import com.pocketbrake.app.ui.theme.MinabRadius
import com.pocketbrake.app.ui.theme.MinabSpace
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
    onOpenBugLogs: () -> Unit,
    onOpenAbout: () -> Unit,
    onSetKeepScreenOn: (Boolean) -> Unit,
    onClearHistoryParts: (clearVideos: Boolean, resetStats: Boolean) -> Unit
) {
    val colors = LocalMinabColors.current
    val strings = LocalAppStrings.current

    var toastMessage by remember { mutableStateOf<String?>(null) }
    var showClearDialog by remember { mutableStateOf(false) }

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
            contentPadding = PaddingValues(vertical = MinabSpace.Sm)
        ) {
            item {
                MinabToastBanner(
                    visible = !toastMessage.isNullOrBlank(),
                    message = toastMessage.orEmpty(),
                    isError = false,
                    modifier = Modifier.padding(horizontal = MinabSpace.Lg, vertical = 6.dp)
                )
            }

            // Personalization & Video Defaults Hub
            item {
                SectionOverline(
                    text = strings.settingsAppearanceGroup,
                    modifier = Modifier.padding(horizontal = MinabSpace.Lg, vertical = 8.dp)
                )
                SettingsNavRow(
                    icon = Icons.Rounded.Palette,
                    iconTint = colors.accent,
                    title = strings.settingsAppearanceGroup,
                    subtitle = "${strings.appearanceNames[prefs.appearance] ?: ""} · ${strings.paletteNames[prefs.palette] ?: ""}",
                    onClick = onOpenAppearance
                )
                HorizontalDivider(
                    color = colors.border,
                    modifier = Modifier.padding(start = 54.dp, end = MinabSpace.Lg)
                )
                SettingsNavRow(
                    icon = Icons.Rounded.Language,
                    iconTint = colors.accent,
                    title = strings.settingsLanguageGroup,
                    subtitle = languageNativeName(prefs.language),
                    trailingContent = { CountryFlagIcon(language = prefs.language) },
                    onClick = onOpenLanguage
                )
                HorizontalDivider(
                    color = colors.border,
                    modifier = Modifier.padding(start = 54.dp, end = MinabSpace.Lg)
                )
                SettingsNavRow(
                    icon = Icons.Rounded.Tune,
                    iconTint = colors.accent,
                    title = strings.settingsDefaultQualityTitle,
                    subtitle = ltrIsolate(
                        "${prefs.defaultConfig.codec.label} · ${strings.resLabel[prefs.defaultConfig.resolution] ?: "1080p"} · RF ${prefs.defaultConfig.rf}"
                    ),
                    onClick = onOpenDefaultQuality
                )
                HorizontalDivider(color = colors.border)
            }

            // Behavior & Diagnostics
            item {
                SectionOverline(
                    text = strings.settingsLogsGroup,
                    modifier = Modifier.padding(horizontal = MinabSpace.Lg, vertical = 10.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSetKeepScreenOn(!prefs.keepScreenOn) }
                        .padding(horizontal = MinabSpace.Lg, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ScreenLockPortrait,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.keepScreenOnLabel,
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.ink
                        )
                        Text(
                            text = strings.keepScreenOnSub,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary
                        )
                    }
                    Switch(
                        checked = prefs.keepScreenOn,
                        onCheckedChange = onSetKeepScreenOn
                    )
                }
                HorizontalDivider(
                    color = colors.border,
                    modifier = Modifier.padding(start = 54.dp, end = MinabSpace.Lg)
                )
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
                                style = MinabMono.bodySmall,
                                color = if (bugErrorCount > 0) colors.danger else colors.inkSecondary,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    },
                    onClick = onOpenBugLogs
                )
                HorizontalDivider(color = colors.border)
            }

            // Data & About
            item {
                SectionOverline(
                    text = strings.settingsGeneralGroup,
                    modifier = Modifier.padding(horizontal = MinabSpace.Lg, vertical = 10.dp)
                )
                SettingsNavRow(
                    icon = Icons.Rounded.DeleteOutline,
                    iconTint = colors.danger,
                    titleColor = colors.danger,
                    title = strings.clearHistoryLabel,
                    subtitle = "${prefs.recentRecords.size} • ${formatBytesReadable(prefs.totalBytesSaved)}",
                    onClick = { showClearDialog = true }
                )
                HorizontalDivider(
                    color = colors.border,
                    modifier = Modifier.padding(start = 54.dp, end = MinabSpace.Lg)
                )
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

    if (showClearDialog) {
        var clearVideos by remember { mutableStateOf(true) }
        var resetStats by remember { mutableStateOf(true) }

        AlertDialog(
            onDismissRequest = { showClearDialog = false },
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
                    onClick = {
                        showClearDialog = false
                        onClearHistoryParts(clearVideos, resetStats)
                        toastMessage = strings.historyClearedMsg
                    }
                ) {
                    Text(
                        text = strings.clearSelectedBtn,
                        color = if (clearVideos || resetStats) colors.danger else colors.inkMuted,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(strings.deleteCancel, color = colors.ink)
                }
            }
        )
    }
}

@Composable
fun AppearanceSettingsScreen(
    prefs: UserPreferencesState,
    onBack: () -> Unit,
    onSetAppearance: (AppAppearance) -> Unit,
    onSetPalette: (AppThemePalette) -> Unit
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
                .padding(MinabSpace.Lg),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(strings.appearanceTitle, style = MaterialTheme.typography.labelLarge, color = colors.inkSecondary)
                EditorialSegmentedControl(
                    options = listOf(
                        AppAppearance.LIGHT,
                        AppAppearance.DARK,
                        AppAppearance.AMOLED,
                        AppAppearance.SYSTEM
                    ).map {
                        SegmentOption(it, strings.appearanceNames[it] ?: it.name)
                    },
                    selected = prefs.appearance,
                    onSelect = onSetAppearance,
                    useAccentFill = false,
                    height = 42.dp
                )
            }

            HorizontalDivider(color = colors.border)

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(strings.paletteTitle, style = MaterialTheme.typography.labelLarge, color = colors.inkSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AppThemePalette.entries.forEach { pal ->
                        val selected = prefs.palette == pal
                        val swatch = when (pal) {
                            AppThemePalette.TERRACOTTA -> Color(0xFFE04420)
                            AppThemePalette.COBALT -> Color(0xFF255BE3)
                            AppThemePalette.SAGE -> Color(0xFF167953)
                            AppThemePalette.DYNAMIC -> colors.accent
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(MinabRadius.Control))
                                .background(if (selected) colors.surface else colors.surfaceSubtle)
                                .border(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) colors.accent else colors.border,
                                    shape = RoundedCornerShape(MinabRadius.Control)
                                )
                                .clickable { onSetPalette(pal) }
                                .padding(vertical = 12.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(swatch),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                            Text(
                                text = strings.paletteNames[pal] ?: pal.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) colors.ink else colors.inkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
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

        LazyColumn(modifier = Modifier.weight(1f)) {
            itemsIndexed(AppLanguage.entries) { idx, lang ->
                val isSel = lang == currentLanguage
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectLanguage(lang) }
                        .background(if (isSel) colors.accentSoft else Color.Transparent)
                        .padding(horizontal = MinabSpace.Lg, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    CountryFlagIcon(language = lang)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = languageNativeName(lang),
                            style = MaterialTheme.typography.titleSmall,
                            color = if (isSel) colors.accent else colors.ink
                        )
                        Text(
                            text = languageEnglishName(lang),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkSecondary
                        )
                    }
                    if (isSel) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                if (idx < AppLanguage.entries.lastIndex) {
                    HorizontalDivider(
                        color = colors.border,
                        modifier = Modifier.padding(start = 62.dp, end = MinabSpace.Lg)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DefaultQualitySettingsScreen(
    defaultConfig: CompressionConfig,
    onBack: () -> Unit,
    onUpdateDefaultConfig: (CompressionConfig) -> Unit
) {
    val colors = LocalMinabColors.current
    val strings = LocalAppStrings.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        SettingsTopBar(title = strings.settingsDefaultQualityTitle, onBack = onBack)
        HorizontalDivider(color = colors.border)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(MinabSpace.Lg),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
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
                    options = VideoCodec.entries.map { SegmentOption(it, it.label) },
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
                    height = 38.dp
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
                    AudioMode.entries.forEach { mode ->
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
        }
    }
}

@Composable
fun AboutSettingsScreen(
    onBack: () -> Unit
) {
    val colors = LocalMinabColors.current
    val strings = LocalAppStrings.current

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
            Spacer(modifier = Modifier.height(8.dp))

            // Full Golden Bird Logo + "Minab video compressor" Wordmark
            Image(
                painter = painterResource(id = R.drawable.ic_minab_logo_full),
                contentDescription = strings.appName,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(164.dp)
            )

            // Version written ONLY inside About (Requirement #3)
            Surface(
                shape = RoundedCornerShape(MinabRadius.Control),
                color = colors.surfaceSubtle,
                border = BorderStroke(1.dp, colors.border)
            ) {
                Text(
                    text = ltrIsolate("${strings.versionLabel}: v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) · ${strings.gplBadge}"),
                    style = MinabMono.label,
                    color = colors.ink,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }

            HorizontalDivider(color = colors.border)

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                strings.aboutLines.forEach { line ->
                    Text(
                        text = "• $line",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.inkSecondary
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
            .padding(horizontal = MinabSpace.Lg, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = titleColor ?: colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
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
