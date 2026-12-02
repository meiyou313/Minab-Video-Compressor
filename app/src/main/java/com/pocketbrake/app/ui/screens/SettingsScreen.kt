package com.pocketbrake.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pocketbrake.app.BuildConfig
import com.pocketbrake.app.data.UserPreferencesState
import com.pocketbrake.app.model.AppAppearance
import com.pocketbrake.app.model.AppLanguage
import com.pocketbrake.app.model.AppThemePalette
import com.pocketbrake.app.ui.components.GlassStudioCard
import com.pocketbrake.app.ui.components.PaletteDot
import com.pocketbrake.app.ui.components.SectionHeader
import com.pocketbrake.app.ui.components.SegmentedChoice
import com.pocketbrake.app.ui.components.SettingsRow
import com.pocketbrake.app.ui.i18n.LocalAppStrings
import com.pocketbrake.app.ui.logs.AppLog
import com.pocketbrake.app.ui.theme.LocalPocketColors

/**
 * Dedicated Settings screen (v0.1.0 redesign).
 *
 * Grouped: Appearance / Language / Logs & Diagnostics / General.
 * Every control is wired to a real mechanism — DataStore for appearance,
 * palette and language; the UI-layer [AppLog] buffer for logs; real
 * device/app facts for diagnostics; [onClearHistory] deletes the stored
 * history. Nothing here is a fake control.
 */
@Composable
fun SettingsScreen(
    prefs: UserPreferencesState,
    onBack: () -> Unit,
    onSetAppearance: (AppAppearance) -> Unit,
    onSetPalette: (AppThemePalette) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onClearHistory: () -> Unit
) {
    val colors = LocalPocketColors.current
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val logEntries by AppLog.entries.collectAsStateWithLifecycle()

    var confirmClearHistory by remember { mutableStateOf(false) }
    var confirmClearLog by remember { mutableStateOf(false) }
    var copiedMessage by remember { mutableStateOf<String?>(null) }

    val diagnosticsText = remember(prefs, logEntries.size) {
        buildString {
            appendLine("PocketBrake ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            appendLine("Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("Engine: FFmpeg + libx264/libx265/AV1 (SW) • Media3 Transformer (HW)")
            appendLine("Palette: ${prefs.palette} • Appearance: ${prefs.appearance}")
            appendLine("Language: ${prefs.language}")
            appendLine("History records: ${prefs.recentRecords.size} • Total freed: ${prefs.totalBytesSaved} bytes")
            appendLine("Log entries: ${logEntries.size}")
        }.trimEnd()
    }

    fun copyToClipboard(text: String, doneMessage: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("PocketBrake", text))
        copiedMessage = doneMessage
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = null,
                            tint = colors.textPrimary
                        )
                    }
                    Text(
                        text = strings.settingsTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary
                    )
                }
            }
        }

        item {
            AnimatedVisibility(visible = copiedMessage != null, enter = fadeIn() + slideInVertically()) {
                Text(
                    text = copiedMessage ?: "",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.success,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Appearance
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(title = strings.settingsAppearanceGroup)
                GlassStudioCard {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SettingsRow(
                            icon = Icons.Rounded.Palette,
                            title = strings.appearanceTitle,
                            subtitle = strings.settingsHint
                        )
                        SegmentedChoice(
                            options = AppAppearance.entries.map { strings.appearanceNames[it] ?: it.name },
                            selectedIndex = AppAppearance.entries.indexOf(prefs.appearance),
                            onSelect = { idx -> onSetAppearance(AppAppearance.entries[idx]) }
                        )
                        HorizontalDivider(color = colors.glassBorder)
                        Text(
                            text = strings.paletteTitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary
                        )
                        AppThemePalette.entries.forEach { pal ->
                            val selected = prefs.palette == pal
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                PaletteDot(palette = pal)
                                Text(
                                    text = strings.paletteNames[pal] ?: pal.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { onSetPalette(pal) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = if (selected) colors.gradientStart else colors.glassBorder,
                                        modifier = Modifier.padding(4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Language
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(title = strings.settingsLanguageGroup)
                GlassStudioCard {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SettingsRow(
                            icon = Icons.Rounded.Language,
                            title = strings.languageFaLabel + " / " + strings.languageEnLabel,
                            subtitle = strings.languageNote
                        )
                        SegmentedChoice(
                            options = listOf(strings.languageFaLabel, strings.languageEnLabel),
                            selectedIndex = if (prefs.language == AppLanguage.FA) 0 else 1,
                            onSelect = { idx ->
                                onSetLanguage(if (idx == 0) AppLanguage.FA else AppLanguage.EN)
                            }
                        )
                    }
                }
            }
        }

        // Logs & Diagnostics
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(title = strings.settingsLogsGroup)
                GlassStudioCard {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SettingsRow(
                            icon = Icons.Rounded.BugReport,
                            title = strings.diagnosticsTitle,
                            subtitle = diagnosticsText.lines().take(3).joinToString(" • ")
                        )
                        TextButton(onClick = { copyToClipboard(diagnosticsText, strings.logsCopied) }) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = null,
                                    tint = colors.gradientStart
                                )
                                Text(text = strings.diagnosticsCopy, color = colors.gradientStart)
                            }
                        }
                        HorizontalDivider(color = colors.glassBorder)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.logsTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.textPrimary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(onClick = { copyToClipboard(AppLog.asText(), strings.logsCopied) }) {
                                    Text(text = strings.logsCopy, color = colors.gradientStart)
                                }
                                TextButton(onClick = { confirmClearLog = true }) {
                                    Text(text = strings.logsClear, color = colors.error)
                                }
                            }
                        }
                        if (logEntries.isEmpty()) {
                            Text(
                                text = strings.logsEmpty,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                logEntries.takeLast(30).reversed().forEach { entry ->
                                    Column {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = entry.timeLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.textSecondary
                                            )
                                            Text(
                                                text = "[${entry.level}/${entry.tag}]",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (entry.level == "ERROR") colors.error
                                                else if (entry.level == "WARN") colors.warning
                                                else colors.gradientStart
                                            )
                                        }
                                        Text(
                                            text = entry.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // General
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(title = strings.settingsGeneralGroup)
                GlassStudioCard {
                    Column {
                        SettingsRow(
                            icon = Icons.Rounded.Info,
                            title = strings.aboutTitle,
                            subtitle = "${strings.aboutVersionLabel}: ${BuildConfig.VERSION_NAME} " +
                                "(${BuildConfig.VERSION_CODE}) • ${strings.gplBadge}"
                        )
                        HorizontalDivider(color = colors.glassBorder)
                        SettingsRow(
                            icon = Icons.Rounded.Notifications,
                            title = strings.notifInfoTitle,
                            subtitle = strings.notifInfoSub
                        )
                        HorizontalDivider(color = colors.glassBorder)
                        SettingsRow(
                            icon = Icons.Rounded.DeleteOutline,
                            title = strings.clearHistoryLabel,
                            subtitle = strings.clearHistorySub,
                            onClick = { confirmClearHistory = true }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                strings.aboutLines.forEach { line ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(text = "•", color = colors.gradientStart, style = MaterialTheme.typography.bodyMedium)
                        Text(text = line, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                    }
                }
                Text(
                    text = strings.openSourceTitle + " — " + strings.openSourceSub,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }

    if (confirmClearHistory) {
        AlertDialog(
            onDismissRequest = { confirmClearHistory = false },
            containerColor = colors.glassCard,
            title = { Text(strings.clearHistoryLabel, color = colors.textPrimary) },
            text = { Text(strings.clearHistorySub, color = colors.textSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    confirmClearHistory = false
                    onClearHistory()
                    copiedMessage = strings.historyCleared
                }) { Text(strings.deleteConfirm, color = colors.error, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearHistory = false }) {
                    Text(strings.deleteCancel, color = colors.textPrimary)
                }
            }
        )
    }

    if (confirmClearLog) {
        AlertDialog(
            onDismissRequest = { confirmClearLog = false },
            containerColor = colors.glassCard,
            title = { Text(strings.logsClear, color = colors.textPrimary) },
            text = { Text(strings.logsEmpty, color = colors.textSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    confirmClearLog = false
                    AppLog.clear()
                }) { Text(strings.deleteConfirm, color = colors.error, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearLog = false }) {
                    Text(strings.deleteCancel, color = colors.textPrimary)
                }
            }
        )
    }
}
