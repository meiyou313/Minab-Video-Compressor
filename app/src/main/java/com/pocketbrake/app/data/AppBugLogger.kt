package com.pocketbrake.app.data

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.pocketbrake.app.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class BugLogLevel {
    ERROR,
    WARN,
    INFO,
    CRASH
}

data class BugLogEntry(
    val id: String,
    val timestampMs: Long,
    val level: BugLogLevel,
    val category: String,
    val title: String,
    val details: String
)

object AppBugLogger {

    private const val MAX_ENTRIES = 200
    private const val LOG_DIR_NAME = "logs"
    private const val LOG_FILE_NAME = "minab_bug_logs.json"

    private val lock = Any()
    private val _logs = MutableStateFlow<List<BugLogEntry>>(emptyList())
    val logs: StateFlow<List<BugLogEntry>> = _logs.asStateFlow()

    @Volatile
    private var logFile: File? = null

    @Volatile
    private var crashHandlerInstalled = false

    fun init(context: Context) {
        val appCtx = context.applicationContext
        val dir = File(appCtx.filesDir, LOG_DIR_NAME)
        if (!dir.exists()) dir.mkdirs()
        val file = File(dir, LOG_FILE_NAME)
        synchronized(lock) {
            logFile = file
            if (file.exists()) {
                _logs.value = readFromDiskLocked(file)
            }
        }
    }

    fun log(
        level: BugLogLevel,
        category: String,
        title: String,
        details: String
    ) {
        val entry = BugLogEntry(
            id = UUID.randomUUID().toString(),
            timestampMs = System.currentTimeMillis(),
            level = level,
            category = category.trim().ifEmpty { "APP" },
            title = title.trim().ifEmpty { level.name },
            details = details.trim()
        )
        synchronized(lock) {
            val updated = (listOf(entry) + _logs.value).take(MAX_ENTRIES)
            _logs.value = updated
            logFile?.let { writeAtomicLocked(it, updated) }
        }
    }

    fun logError(category: String, title: String, details: String) {
        log(BugLogLevel.ERROR, category, title, details)
    }

    fun logWarn(category: String, title: String, details: String) {
        log(BugLogLevel.WARN, category, title, details)
    }

    fun logInfo(category: String, title: String, details: String) {
        log(BugLogLevel.INFO, category, title, details)
    }

    fun logCrash(threadName: String, throwable: Throwable) {
        val stack = throwable.stackTraceToString()
        log(
            level = BugLogLevel.CRASH,
            category = "CRASH",
            title = "Uncaught exception on [$threadName]: ${throwable.javaClass.simpleName}",
            details = buildString {
                appendLine("Message: ${throwable.message ?: "(none)"}")
                append(stack)
            }
        )
    }

    fun clear() {
        synchronized(lock) {
            _logs.value = emptyList()
            val file = logFile
            if (file != null && file.exists()) {
                runCatching { file.delete() }
            }
        }
    }

    fun installUncaughtCrashHandler(context: Context) {
        if (crashHandlerInstalled) return
        synchronized(lock) {
            if (crashHandlerInstalled) return
            if (logFile == null) {
                init(context)
            }
            val previous = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                runCatching {
                    logCrash(thread.name, throwable)
                }
                previous?.uncaughtException(thread, throwable)
            }
            crashHandlerInstalled = true
        }
    }

    fun buildDeviceHeader(context: Context): String {
        val cacheFreeMb = context.cacheDir.usableSpace / (1024L * 1024L)
        val filesFreeMb = context.filesDir.usableSpace / (1024L * 1024L)
        val generatedAt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss z", Locale.US).format(Date())
        return buildString {
            appendLine("=== Minab Video Compressor — Diagnostic Bug Log ===")
            appendLine("Generated: $generatedAt")
            appendLine("App Version: ${BuildConfig.VERSION_NAME} (code ${BuildConfig.VERSION_CODE})")
            appendLine("Package: ${BuildConfig.APPLICATION_ID}")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} (${Build.DEVICE})")
            appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine("ABIs: ${Build.SUPPORTED_ABIS.joinToString(", ")}")
            appendLine("Cache Free: ${cacheFreeMb} MB | Internal Free: ${filesFreeMb} MB")
        }.trimEnd()
    }

    fun buildFullTxtReport(context: Context): String {
        return formatTxtReport(_logs.value, buildDeviceHeader(context))
    }

    fun formatTxtReport(entries: List<BugLogEntry>, deviceHeader: String): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US)
        return buildString {
            appendLine(deviceHeader.trimEnd())
            appendLine("Total Entries: ${entries.size}")
            appendLine("====================================================")
            if (entries.isEmpty()) {
                appendLine()
                appendLine("No recorded bugs or diagnostic events.")
            } else {
                entries.forEachIndexed { idx, entry ->
                    appendLine()
                    appendLine("[#${idx + 1}] ${fmt.format(Date(entry.timestampMs))} | ${entry.level.name} | ${entry.category}")
                    appendLine("Title: ${entry.title}")
                    if (entry.details.isNotBlank()) {
                        appendLine("Details:")
                        appendLine(entry.details)
                    }
                    appendLine("----------------------------------------------------")
                }
            }
        }
    }

    fun saveTxtToDownloads(context: Context): Result<String> = runCatching {
        val report = buildFullTxtReport(context)
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val fileName = "minab_bug_log_$stamp.txt"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, "text/plain")
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/MinabVideoCompressor")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: error("Failed to create Downloads entry")
            try {
                resolver.openOutputStream(uri)?.use { out ->
                    out.write(report.toByteArray(Charsets.UTF_8))
                    out.flush()
                } ?: error("Failed to open Downloads output stream")

                val done = ContentValues().apply {
                    put(MediaStore.Downloads.IS_PENDING, 0)
                }
                resolver.update(uri, done, null, null)
                "Downloads/MinabVideoCompressor/$fileName"
            } catch (t: Throwable) {
                runCatching { resolver.delete(uri, null, null) }
                throw t
            }
        } else {
            val publicTarget = runCatching {
                @Suppress("DEPRECATION")
                val dir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                    "MinabVideoCompressor"
                )
                if (!dir.exists() && !dir.mkdirs()) error("Cannot create Downloads folder")
                val outFile = File(dir, fileName)
                outFile.writeText(report, Charsets.UTF_8)
                MediaScannerConnection.scanFile(
                    context,
                    arrayOf(outFile.absolutePath),
                    arrayOf("text/plain"),
                    null
                )
                outFile.absolutePath
            }
            if (publicTarget.isSuccess) {
                publicTarget.getOrThrow()
            } else {
                val appDir = File(
                    context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir,
                    "MinabVideoCompressor"
                )
                if (!appDir.exists()) appDir.mkdirs()
                val fallbackFile = File(appDir, fileName)
                fallbackFile.writeText(report, Charsets.UTF_8)
                fallbackFile.absolutePath
            }
        }
    }

    fun createShareTxtIntent(context: Context): Intent {
        val report = buildFullTxtReport(context)
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val dir = File(context.cacheDir, LOG_DIR_NAME)
        if (!dir.exists()) dir.mkdirs()
        val file = File(dir, "minab_bug_log_$stamp.txt")
        file.writeText(report, Charsets.UTF_8)

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Minab Video Compressor Bug Log ($stamp)")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(sendIntent, null).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    private fun readFromDiskLocked(file: File): List<BugLogEntry> {
        return runCatching {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val level = runCatching { BugLogLevel.valueOf(o.getString("level")) }
                        .getOrDefault(BugLogLevel.ERROR)
                    add(
                        BugLogEntry(
                            id = o.optString("id", UUID.randomUUID().toString()),
                            timestampMs = o.optLong("timestampMs", 0L),
                            level = level,
                            category = o.optString("category", "APP"),
                            title = o.optString("title", ""),
                            details = o.optString("details", "")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun writeAtomicLocked(file: File, entries: List<BugLogEntry>) {
        runCatching {
            val arr = JSONArray()
            for (e in entries) {
                val obj = JSONObject().apply {
                    put("id", e.id)
                    put("timestampMs", e.timestampMs)
                    put("level", e.level.name)
                    put("category", e.category)
                    put("title", e.title)
                    put("details", e.details)
                }
                arr.put(obj)
            }
            val tmp = File(file.parentFile, "${file.name}.tmp")
            tmp.writeText(arr.toString(), Charsets.UTF_8)
            if (!tmp.renameTo(file)) {
                file.writeText(arr.toString(), Charsets.UTF_8)
                tmp.delete()
            }
        }
    }
}
