package com.pocketbrake.app

import android.app.Application
import com.pocketbrake.app.data.AppBugLogger
import java.io.File

class MinabApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        AppBugLogger.init(this)
        AppBugLogger.installUncaughtCrashHandler(this)
        cleanupStaleCacheFilesAsync()
    }

    private fun cleanupStaleCacheFilesAsync() {
        Thread {
            runCatching {
                val now = System.currentTimeMillis()
                val sixHoursMs = 6L * 60L * 60L * 1000L
                val oneDayMs = 24L * 60L * 60L * 1000L
                val prefixes = listOf("minab_in_", "pb_work_", "minab_work_", "input_stage_")

                cacheDir.listFiles()?.forEach { file ->
                    val age = now - file.lastModified()
                    if (file.isFile && age > sixHoursMs && prefixes.any { file.name.startsWith(it) }) {
                        file.delete()
                    }
                }

                val logCacheDir = File(cacheDir, "logs")
                logCacheDir.listFiles()?.forEach { file ->
                    if (file.isFile && (now - file.lastModified()) > oneDayMs) {
                        file.delete()
                    }
                }
            }
        }.apply {
            isDaemon = true
            name = "MinabCacheCleanup"
        }.start()
    }
}
