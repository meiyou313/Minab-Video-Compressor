package com.pocketbrake.app.ui.logs

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Honest in-app event log (UI layer only).
 *
 * The app has no Logcat capture, no log file and no crash reporter in its
 * core — so this buffer records only real UI-layer events the app itself
 * generates (navigation, picking, probing, preview, start / cancel /
 * retry / complete / fail, with the real `CompressionProgress.errorMessage`
 * on failure). It never invents log lines. Kept in memory (last 200) and
 * mirrored to `cacheDir/pocketbrake-app-log.txt` so Settings can show,
 * copy and clear it. This file is diagnostics, not encoding logic.
 */
data class AppLogEntry(
    val timestampMs: Long,
    val level: String, // INFO / WARN / ERROR
    val tag: String,
    val message: String
) {
    val timeLabel: String
        get() = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(timestampMs))
}

object AppLog {
    private const val MAX_ENTRIES = 200
    private const val FILE_NAME = "pocketbrake-app-log.txt"

    private val _entries = MutableStateFlow<List<AppLogEntry>>(emptyList())
    val entries: StateFlow<List<AppLogEntry>> = _entries.asStateFlow()

    private var logFile: File? = null

    fun init(context: Context) {
        if (logFile == null) {
            logFile = File(context.cacheDir, FILE_NAME)
        }
    }

    fun info(tag: String, message: String) = add("INFO", tag, message)
    fun warn(tag: String, message: String) = add("WARN", tag, message)
    fun error(tag: String, message: String) = add("ERROR", tag, message)

    private fun add(level: String, tag: String, message: String) {
        val entry = AppLogEntry(System.currentTimeMillis(), level, tag, message)
        val updated = (_entries.value + entry).takeLast(MAX_ENTRIES)
        _entries.value = updated
        runCatching {
            logFile?.appendText(
                "${entry.timeLabel} [$level/$tag] $message\n"
            )
        }
    }

    fun clear() {
        _entries.value = emptyList()
        runCatching { logFile?.writeText("") }
    }

    fun asText(): String = _entries.value.joinToString("\n") {
        "${it.timeLabel} [${it.level}/${it.tag}] ${it.message}"
    }
}
