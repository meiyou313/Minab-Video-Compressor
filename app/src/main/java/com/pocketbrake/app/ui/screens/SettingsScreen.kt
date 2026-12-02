package com.pocketbrake.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pocketbrake.app.BuildConfig
import com.pocketbrake.app.data.UserPreferencesState
import com.pocketbrake.app.model.AppAppearance
import com.pocketbrake.app.model.AppLanguage
import com.pocketbrake.app.model.AppThemePalette
import com.pocketbrake.app.ui.components.EditorialCard
import com.pocketbrake.app.ui.components.EditorialPrimaryButton
import com.pocketbrake.app.ui.components.EditorialSecondaryButton
import com.pocketbrake.app.ui.components.EditorialSegmentedControl
import com.pocketbrake.app.ui.components.MinabToastBanner
import com.pocketbrake.app.ui.components.SegmentOption
import com.pocketbrake.app.ui.i18n.LocalAppStrings
import com.pocketbrake.app.ui.theme.LocalMinabColors
import com.pocketbrake.app.ui.theme.MinabMono
import com.pocketbrake.app.ui.theme.MinabRadius
import com.pocketbrake.app.ui.theme.MinabSpace

@Composable
fun SettingsScreen(
    prefs: UserPreferencesState,
    bugCount: Int,
    bugErrorCount: Int,
    onBack: () -> Unit,
    onSetAppearance: (AppAppearance) -> Unit,
    onSetPalette: (AppThemePalette) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onOpenBugLogs: () -> Unit,
    onDownloadBugLogTxt: () -> Result<String>,
    onClearHistory: () -> Unit
) {
    val colors = LocalMinabColors.current
    val strings = LocalAppStrings.current

    var toastState by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var confirmClearHistory by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 8.dp),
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
                text = strings.settingsTitle,
                style = MaterialTheme.typography.titleLarge,
                color = colors.ink
            )
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = MinabSpace.Lg, vertical = MinabSpace.Sm),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                MinabToastBanner(
                    visible = toastState != null,
                    message = toastState?.second ?: "",
                    isError = toastState?.first == false
                )
            }

            // Appearance & Accent Palette
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = strings.settingsAppearanceGroup,
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.inkSecondary
                    )
                    EditorialCard(contentPadding = PaddingValues(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Palette,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = strings.appearanceTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.ink
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        EditorialSegmentedControl(
                            options = AppAppearance.entries.map {
                                SegmentOption(it, strings.appearanceNames[it] ?: it.name)
                            },
                            selected = prefs.appearance,
                            onSelect = onSetAppearance,
                            useAccentFill = false,
                            height = 40.dp
                        )

                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(color = colors.border)
                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = strings.paletteTitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.inkSecondary
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        AppThemePalette.entries.forEach { pal ->
                            val selected = prefs.palette == pal
                            val swatch = when (pal) {
                                AppThemePalette.TERRACOTTA -> Color(0xFFD94E28)
                                AppThemePalette.COBALT -> Color(0xFF2563EB)
                                AppThemePalette.SAGE -> Color(0xFF1F7A54)
                                AppThemePalette.DYNAMIC -> colors.accent
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(MinabRadius.Control))
                                    .clickable { onSetPalette(pal) }
                                    .padding(horizontal = 6.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(swatch)
                                    )
                                    Text(
                                        text = strings.paletteNames[pal] ?: pal.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.ink
                                    )
                                }
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = colors.accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Language
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = strings.settingsLanguageGroup,
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.inkSecondary
                    )
                    EditorialCard(contentPadding = PaddingValues(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Language,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(18.dp)
                            )
                            Column {
                                Text(
                                    text = "${strings.languageFaLabel} / ${strings.languageEnLabel}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.ink
                                )
                                Text(
                                    text = strings.languageNote,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.inkSecondary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        EditorialSegmentedControl(
                            options = listOf(
                                SegmentOption(AppLanguage.FA, strings.languageFaLabel),
                                SegmentOption(AppLanguage.EN, strings.languageEnLabel)
                            ),
                            selected = prefs.language,
                            onSelect = onSetLanguage,
                            useAccentFill = true,
                            height = 40.dp
                        )
                    }
                }
            }

            // Diagnostics & Bug Logs
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = strings.settingsLogsGroup,
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.inkSecondary
                    )
                    EditorialCard(contentPadding = PaddingValues(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.BugReport,
                                    contentDescription = null,
                                    tint = if (bugErrorCount > 0) colors.danger else colors.accent,
                                    modifier = Modifier.size(19.dp)
                                )
                                Text(
                                    text = strings.bugLogTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.ink
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(MinabRadius.Micro),
                                color = if (bugErrorCount > 0) colors.danger.copy(alpha = 0.13f) else colors.surfaceSubtle,
                                border = BorderStroke(
                                    1.dp,
                                    if (bugErrorCount > 0) colors.danger.copy(alpha = 0.35f) else colors.border
                                )
                            ) {
                                Text(
                                    text = strings.bugLogCountBadge(bugCount),
                                    style = MinabMono.bodySmall,
                                    color = if (bugErrorCount > 0) colors.danger else colors.inkSecondary,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            EditorialPrimaryButton(
                                text = strings.downloadTxtBtn,
                                icon = Icons.Rounded.Download,
                                onClick = {
                                    val res = onDownloadBugLogTxt()
                                    toastState = res.fold(
                                        onSuccess = { path -> true to strings.bugLogSavedMsg(path) },
                                        onFailure = { err -> false to strings.bugLogSaveFailMsg(err.message ?: "Error") }
                                    )
                                },
                                modifier = Modifier.weight(1f),
                                height = 44.dp
                            )
                            EditorialSecondaryButton(
                                text = strings.openBugLogsBtn,
                                onClick = onOpenBugLogs,
                                modifier = Modifier.weight(1f),
                                height = 44.dp
                            )
                        }
                    }
                }
            }

            // General (About & Clear History)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = strings.settingsGeneralGroup,
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.inkSecondary
                    )
                    EditorialCard(contentPadding = PaddingValues(14.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(MinabRadius.Control))
                                .clickable { confirmClearHistory = true }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = colors.danger,
                                modifier = Modifier.size(19.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.clearHistoryLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.danger
                                )
                                Text(
                                    text = strings.clearHistorySub,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.inkSecondary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalDivider(color = colors.border)
                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = colors.inkSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "${strings.aboutTitle} (${BuildConfig.VERSION_NAME})",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.ink
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            strings.aboutLines.forEach { line ->
                                Text(
                                    text = "• $line",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.inkSecondary
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(10.dp)) }
        }
    }

    if (confirmClearHistory) {
        AlertDialog(
            onDismissRequest = { confirmClearHistory = false },
            containerColor = colors.surface,
            title = { Text(strings.clearHistoryLabel, color = colors.ink) },
            text = { Text(strings.clearHistorySub, color = colors.inkSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    confirmClearHistory = false
                    onClearHistory()
                    toastState = true to strings.historyClearedMsg
                }) {
                    Text(strings.deleteConfirm, color = colors.danger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearHistory = false }) {
                    Text(strings.deleteCancel, color = colors.ink)
                }
            }
        )
    }
}
