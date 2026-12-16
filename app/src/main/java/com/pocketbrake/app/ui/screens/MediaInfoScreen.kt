package com.pocketbrake.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pocketbrake.app.engine.MediaInfoEngine
import com.pocketbrake.app.model.MediaInfoReport
import com.pocketbrake.app.model.MediaStreamDetail
import com.pocketbrake.app.ui.components.EditorialSecondaryButton
import com.pocketbrake.app.ui.components.formatBytesReadable
import com.pocketbrake.app.ui.components.formatClockMs
import com.pocketbrake.app.ui.components.ltrIsolate
import com.pocketbrake.app.ui.i18n.LocalAppStrings
import com.pocketbrake.app.ui.theme.LocalMinabColors
import com.pocketbrake.app.ui.theme.MinabMono
import com.pocketbrake.app.ui.theme.MinabRadius
import com.pocketbrake.app.ui.theme.MinabSpace
import kotlinx.coroutines.launch

@Composable
fun MediaInfoScreen(
    initialUri: Uri?,
    mimeFilter: String = "*/*",
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalMinabColors.current
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    val engine = remember { MediaInfoEngine(context.applicationContext) }

    var report by remember { mutableStateOf<MediaInfoReport?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    fun inspectUri(uri: Uri) {
        isLoading = true
        errorMsg = null
        scope.launch {
            runCatching { engine.inspect(uri) }
                .onSuccess { report = it }
                .onFailure { errorMsg = it.message ?: it.javaClass.simpleName }
            isLoading = false
        }
    }

    LaunchedEffect(initialUri) {
        if (initialUri != null) inspectUri(initialUri)
    }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) inspectUri(uri) }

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
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = colors.ink)
                }
                Text(
                    text = strings.v3.mediaInfoTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.ink
                )
            }
            if (report != null) {
                IconButton(onClick = {
                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cb.setPrimaryClip(ClipData.newPlainText("MediaInfo", report!!.rawTextReport))
                    Toast.makeText(context, strings.v3.copiedToast, Toast.LENGTH_SHORT).show()
                }) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = strings.v3.copyReportBtn, tint = colors.accent)
                }
            }
        }
        HorizontalDivider(color = colors.border)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = MinabSpace.Lg, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            EditorialSecondaryButton(
                text = strings.v3.pickAnyFileBtn,
                icon = Icons.Rounded.FolderOpen,
                onClick = { picker.launch(arrayOf(mimeFilter)) },
                modifier = Modifier.fillMaxWidth(),
                height = 44.dp
            )

            if (isLoading) {
                Box(modifier = Modifier.fillMaxWidth().padding(36.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = colors.accent)
                }
            }

            errorMsg?.let { err ->
                Surface(shape = RoundedCornerShape(MinabRadius.Control), color = colors.danger.copy(alpha = 0.12f), modifier = Modifier.fillMaxWidth()) {
                    Text(err, style = MaterialTheme.typography.bodySmall, color = colors.danger, modifier = Modifier.padding(12.dp))
                }
            }

            report?.let { r ->
                // GPS Privacy Status Pill
                Surface(
                    shape = RoundedCornerShape(MinabRadius.Control),
                    color = (if (r.hasGpsMetadata) colors.warning else colors.success).copy(alpha = 0.13f),
                    border = BorderStroke(1.dp, (if (r.hasGpsMetadata) colors.warning else colors.success).copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (r.hasGpsMetadata) Icons.Rounded.WarningAmber else Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = if (r.hasGpsMetadata) colors.warning else colors.success,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (r.hasGpsMetadata) strings.v3.gpsDetectedWarn else strings.v3.noGpsSafeLabel,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (r.hasGpsMetadata) colors.warning else colors.success
                        )
                    }
                }

                // Container card
                InfoSectionCard(
                    title = strings.v3.containerSection,
                    rows = buildList {
                        add("File" to r.fileName)
                        add("Format" to r.formatName)
                        add("Size" to formatBytesReadable(r.sizeBytes))
                        if (r.durationMs > 0L) add("Duration" to formatClockMs(r.durationMs))
                        if (r.overallBitrateBps > 0L) add("Bitrate" to "${r.overallBitrateBps / 1000L} kbps")
                    }
                )

                if (r.videoStreams.isNotEmpty()) {
                    StreamGroupCard(strings.v3.videoStreamSection, r.videoStreams)
                }
                if (r.audioStreams.isNotEmpty()) {
                    StreamGroupCard(strings.v3.audioStreamSection, r.audioStreams)
                }
                if (r.subtitleStreams.isNotEmpty()) {
                    StreamGroupCard(strings.v3.subtitleStreamSection, r.subtitleStreams)
                }
                if (r.containerTags.isNotEmpty()) {
                    InfoSectionCard(strings.v3.metadataSection, r.containerTags)
                }
            }
        }
    }
}

@Composable
private fun StreamGroupCard(title: String, streams: List<MediaStreamDetail>) {
    streams.forEachIndexed { idx, st ->
        InfoSectionCard(
            title = if (streams.size > 1) "$title #${idx + 1}" else title,
            rows = st.details
        )
    }
}

private val URL_REGEX = Regex("""https?://[^\s<>"]+""", RegexOption.IGNORE_CASE)

@Composable
private fun InfoSectionCard(title: String, rows: List<Pair<String, String>>) {
    val colors = LocalMinabColors.current
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    Surface(
        shape = RoundedCornerShape(MinabRadius.Card),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = colors.accent)
            HorizontalDivider(color = colors.border)
            rows.forEach { (k, v) ->
                val urlMatch = URL_REGEX.find(v)?.value
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Text(k, style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary, modifier = Modifier.padding(end = 12.dp))
                    if (urlMatch != null) {
                        Row(
                            modifier = Modifier.weight(1f, fill = false),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = ltrIsolate(v),
                                style = MinabMono.bodySmall.copy(textDecoration = TextDecoration.Underline),
                                color = colors.accent,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .clickable {
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(urlMatch)))
                                        }
                                    }
                            )
                            IconButton(
                                onClick = {
                                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cb.setPrimaryClip(ClipData.newPlainText(k, urlMatch))
                                    Toast.makeText(context, strings.v3.copiedToast, Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.size(26.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = strings.copyAllBtn,
                                    tint = colors.accent,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    } else {
                        Text(
                            text = ltrIsolate(v),
                            style = MinabMono.bodySmall,
                            color = colors.ink,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
