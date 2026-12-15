package com.pocketbrake.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.pocketbrake.app.data.BugLogEntry
import com.pocketbrake.app.data.BugLogLevel
import com.pocketbrake.app.ui.components.EditorialPrimaryButton
import com.pocketbrake.app.ui.components.EditorialSecondaryButton
import com.pocketbrake.app.ui.components.MinabToastBanner
import com.pocketbrake.app.ui.components.TactileChip
import com.pocketbrake.app.ui.components.ltrIsolate
import com.pocketbrake.app.ui.i18n.LocalAppStrings
import com.pocketbrake.app.ui.theme.LocalMinabColors
import com.pocketbrake.app.ui.theme.MinabMono
import com.pocketbrake.app.ui.theme.MinabRadius
import com.pocketbrake.app.ui.theme.MinabSpace
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class LogFilter {
    ALL,
    ERRORS,
    WARNINGS,
    INFO
}

@Composable
fun BugLogScreen(
    logs: List<BugLogEntry>,
    onBack: () -> Unit,
    onDownloadTxt: () -> Result<String>,
    onShareTxt: () -> Unit,
    onCopyAllText: () -> String,
    onClearLogs: () -> Unit
) {
    val colors = LocalMinabColors.current
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    var selectedFilter by remember { mutableStateOf(LogFilter.ALL) }
    var statusBanner by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var showClearDialog by remember { mutableStateOf(false) }

    val filteredLogs = remember(logs, selectedFilter) {
        when (selectedFilter) {
            LogFilter.ALL -> logs
            LogFilter.ERRORS -> logs.filter { it.level == BugLogLevel.ERROR || it.level == BugLogLevel.CRASH }
            LogFilter.WARNINGS -> logs.filter { it.level == BugLogLevel.WARN }
            LogFilter.INFO -> logs.filter { it.level == BugLogLevel.INFO }
        }
    }

    val timeFmt = remember { SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US) }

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
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = null,
                        tint = colors.ink
                    )
                }
                Text(
                    text = strings.bugLogTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.ink
                )
            }

            Surface(
                shape = RoundedCornerShape(MinabRadius.Control),
                color = colors.surfaceSubtle,
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier.padding(end = 10.dp)
            ) {
                Text(
                    text = strings.bugLogCountBadge(logs.size),
                    style = MinabMono.bodySmall,
                    color = colors.inkSecondary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
        HorizontalDivider(color = colors.border)

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(bottom = MinabSpace.Lg)
        ) {
            // Borderless Export Actions + Filter Strip
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = MinabSpace.Lg, vertical = MinabSpace.Md),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        EditorialPrimaryButton(
                            text = strings.downloadTxtBtn,
                            icon = Icons.Rounded.Download,
                            onClick = {
                                val res = onDownloadTxt()
                                statusBanner = res.fold(
                                    onSuccess = { path -> true to strings.bugLogSavedMsg(path) },
                                    onFailure = { err -> false to strings.bugLogSaveFailMsg(err.message ?: "Error") }
                                )
                            },
                            modifier = Modifier.weight(1f),
                            height = 44.dp
                        )
                        EditorialSecondaryButton(
                            text = strings.shareTxtBtn,
                            icon = Icons.Rounded.Share,
                            onClick = onShareTxt,
                            modifier = Modifier.weight(1f),
                            height = 44.dp
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        EditorialSecondaryButton(
                            text = strings.copyAllBtn,
                            icon = Icons.Rounded.ContentCopy,
                            onClick = {
                                val report = onCopyAllText()
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                clipboard?.setPrimaryClip(ClipData.newPlainText("Minab Bug Log", report))
                                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                                    statusBanner = true to strings.bugLogCopiedMsg
                                }
                            },
                            modifier = Modifier.weight(1f),
                            height = 40.dp
                        )
                        EditorialSecondaryButton(
                            text = strings.clearLogsBtn,
                            icon = Icons.Rounded.DeleteOutline,
                            textColor = if (logs.isNotEmpty()) colors.danger else colors.inkMuted,
                            borderColor = if (logs.isNotEmpty()) colors.danger.copy(alpha = 0.4f) else colors.border,
                            enabled = logs.isNotEmpty(),
                            onClick = { showClearDialog = true },
                            modifier = Modifier.weight(1f),
                            height = 40.dp
                        )
                    }

                    MinabToastBanner(
                        visible = statusBanner != null,
                        message = statusBanner?.second ?: "",
                        isError = statusBanner?.first == false
                    )
                }

                LazyRow(
                    contentPadding = PaddingValues(horizontal = MinabSpace.Lg),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 12.dp)
                ) {
                    val filters = listOf(
                        LogFilter.ALL to strings.filterAll,
                        LogFilter.ERRORS to strings.filterErrors,
                        LogFilter.WARNINGS to strings.filterWarnings,
                        LogFilter.INFO to strings.filterInfo
                    )
                    items(filters) { (filter, label) ->
                        TactileChip(
                            text = label,
                            selected = selectedFilter == filter,
                            onClick = { selectedFilter = filter }
                        )
                    }
                }
                HorizontalDivider(color = colors.border)
            }

            if (filteredLogs.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = MinabSpace.Lg, vertical = 48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BugReport,
                            contentDescription = null,
                            tint = colors.inkMuted,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = strings.bugLogEmptyTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.ink
                        )
                        Text(
                            text = strings.bugLogEmptySub,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary
                        )
                    }
                }
            } else {
                itemsIndexed(filteredLogs, key = { _, item -> item.id }) { index, entry ->
                    BugLogEntryRow(
                        entry = entry,
                        formattedTime = timeFmt.format(Date(entry.timestampMs)),
                        initiallyExpanded = index == 0 &&
                            (entry.level == BugLogLevel.ERROR || entry.level == BugLogLevel.CRASH)
                    )
                    if (index < filteredLogs.lastIndex) {
                        HorizontalDivider(
                            color = colors.border,
                            modifier = Modifier.padding(horizontal = MinabSpace.Lg)
                        )
                    }
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = colors.surface,
            title = { Text(strings.clearLogsDialogTitle, color = colors.ink) },
            text = { Text(strings.clearLogsDialogBody, style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    showClearDialog = false
                    statusBanner = null
                    onClearLogs()
                }) {
                    Text(strings.clearLogsConfirm, color = colors.danger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(strings.close, color = colors.ink)
                }
            }
        )
    }
}

@Composable
private fun BugLogEntryRow(
    entry: BugLogEntry,
    formattedTime: String,
    initiallyExpanded: Boolean
) {
    val colors = LocalMinabColors.current
    var expanded by remember(entry.id) { mutableStateOf(initiallyExpanded) }

    val levelColor = when (entry.level) {
        BugLogLevel.ERROR, BugLogLevel.CRASH -> colors.danger
        BugLogLevel.WARN -> colors.warning
        BugLogLevel.INFO -> colors.accent
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = entry.details.isNotBlank()) { expanded = !expanded }
            .padding(horizontal = MinabSpace.Lg, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(MinabRadius.Micro),
                    color = levelColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = ltrIsolate(entry.level.name),
                        style = MinabMono.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = levelColor,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(MinabRadius.Micro),
                    color = colors.surfaceSubtle
                ) {
                    Text(
                        text = ltrIsolate(entry.category),
                        style = MinabMono.bodySmall,
                        color = colors.inkSecondary,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = ltrIsolate(formattedTime),
                    style = MinabMono.bodySmall,
                    color = colors.inkMuted
                )
                if (entry.details.isNotBlank()) {
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = colors.inkSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = entry.title,
            style = MaterialTheme.typography.titleSmall,
            color = colors.ink,
            maxLines = if (expanded) Int.MAX_VALUE else 2,
            overflow = TextOverflow.Ellipsis
        )

        AnimatedVisibility(visible = expanded && entry.details.isNotBlank()) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Surface(
                    shape = RoundedCornerShape(MinabRadius.Control),
                    color = colors.surfaceSubtle,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                ) {
                    Text(
                        text = entry.details,
                        style = MinabMono.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        color = colors.inkSecondary,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
    }
}
