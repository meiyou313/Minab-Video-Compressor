package com.pocketbrake.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pocketbrake.app.BuildConfig
import com.pocketbrake.app.data.UserPreferencesState
import com.pocketbrake.app.model.AppAppearance
import com.pocketbrake.app.model.AppLanguage
import com.pocketbrake.app.model.AppThemePalette
import com.pocketbrake.app.ui.components.EditorialSegmentedControl
import com.pocketbrake.app.ui.components.MinabToastBanner
import com.pocketbrake.app.ui.components.SectionOverline
import com.pocketbrake.app.ui.components.SegmentOption
import com.pocketbrake.app.ui.components.ltrIsolate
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
                text = strings.settingsTitle,
                style = MaterialTheme.typography.titleLarge,
                color = colors.ink
            )
        }
        HorizontalDivider(color = colors.border)

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(vertical = MinabSpace.Md)
        ) {
            item {
                MinabToastBanner(
                    visible = toastState != null,
                    message = toastState?.second ?: "",
                    isError = toastState?.first == false,
                    modifier = Modifier.padding(horizontal = MinabSpace.Lg, vertical = 6.dp)
                )
            }

            // Appearance & Accent Swatches (Hairline Grouped)
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = MinabSpace.Lg, vertical = MinabSpace.Md),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionOverline(text = strings.settingsAppearanceGroup)

                    EditorialSegmentedControl(
                        options = AppAppearance.entries.map {
                            SegmentOption(it, strings.appearanceNames[it] ?: it.name)
                        },
                        selected = prefs.appearance,
                        onSelect = onSetAppearance,
                        useAccentFill = false,
                        height = 40.dp
                    )

                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = strings.paletteTitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.inkSecondary
                    )

                    // Compact 4-Swatch Horizontal Selector + Active Label
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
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
                                    .padding(vertical = 10.dp, horizontal = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(swatch),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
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
                HorizontalDivider(color = colors.border)
            }

            // Language Group
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = MinabSpace.Lg, vertical = MinabSpace.Md),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionOverline(text = strings.settingsLanguageGroup)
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
                    Text(
                        text = strings.languageNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkMuted
                    )
                }
                HorizontalDivider(color = colors.border)
            }

            // Diagnostics & Bug Logs Group
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = MinabSpace.Md)
                ) {
                    SectionOverline(
                        text = strings.settingsLogsGroup,
                        trailing = strings.bugLogCountBadge(bugCount),
                        trailingColor = if (bugErrorCount > 0) colors.danger else colors.inkSecondary,
                        modifier = Modifier.padding(horizontal = MinabSpace.Lg, vertical = 4.dp)
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenBugLogs)
                            .padding(horizontal = MinabSpace.Lg, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BugReport,
                                contentDescription = null,
                                tint = if (bugErrorCount > 0) colors.danger else colors.accent,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = strings.openBugLogsBtn,
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.ink
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = colors.inkSecondary
                        )
                    }

                    HorizontalDivider(
                        color = colors.border,
                        modifier = Modifier.padding(horizontal = MinabSpace.Lg)
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val res = onDownloadBugLogTxt()
                                toastState = res.fold(
                                    onSuccess = { path -> true to strings.bugLogSavedMsg(path) },
                                    onFailure = { err -> false to strings.bugLogSaveFailMsg(err.message ?: "Error") }
                                )
                            }
                            .padding(horizontal = MinabSpace.Lg, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = strings.downloadTxtBtn,
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.accent
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(MinabRadius.Micro),
                            color = colors.surfaceSubtle,
                            border = BorderStroke(1.dp, colors.border)
                        ) {
                            Text(
                                text = ltrIsolate(".txt"),
                                style = MinabMono.bodySmall,
                                color = colors.inkSecondary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                HorizontalDivider(color = colors.border)
            }

            // General & About Group
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = MinabSpace.Md)
                ) {
                    SectionOverline(
                        text = strings.settingsGeneralGroup,
                        modifier = Modifier.padding(horizontal = MinabSpace.Lg, vertical = 4.dp)
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { confirmClearHistory = true }
                            .padding(horizontal = MinabSpace.Lg, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = colors.danger,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.clearHistoryLabel,
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.danger
                            )
                            Text(
                                text = strings.clearHistorySub,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkSecondary
                            )
                        }
                    }

                    HorizontalDivider(
                        color = colors.border,
                        modifier = Modifier.padding(horizontal = MinabSpace.Lg)
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = MinabSpace.Lg, vertical = MinabSpace.Md),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = strings.aboutTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.ink
                            )
                            Text(
                                text = ltrIsolate("v${BuildConfig.VERSION_NAME}"),
                                style = MinabMono.bodySmall,
                                color = colors.inkMuted
                            )
                        }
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
