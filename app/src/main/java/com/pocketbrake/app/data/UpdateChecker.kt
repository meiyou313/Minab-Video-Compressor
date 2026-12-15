package com.pocketbrake.app.data

import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

sealed interface UpdateCheckResult {
    data class UpToDate(
        val currentVersion: String,
        val latestVersion: String,
        val changelog: String
    ) : UpdateCheckResult

    data class UpdateAvailable(
        val currentVersion: String,
        val latestVersion: String,
        val changelog: String,
        val downloadUrl: String,
        val releaseUrl: String,
        val assetFileName: String = ""
    ) : UpdateCheckResult

    data class Error(val message: String) : UpdateCheckResult
}

object UpdateChecker {

    private const val RELEASES_LATEST_API =
        "https://api.github.com/repos/meiyou313/Minab-Video-Compressor/releases/latest"
    private const val RELEASES_PAGE_FALLBACK =
        "https://github.com/meiyou313/Minab-Video-Compressor/releases"

    suspend fun checkLatestRelease(currentVersion: String): UpdateCheckResult = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(RELEASES_LATEST_API).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "Minab-Video-Compressor/$currentVersion")
            }

            val code = conn.responseCode
            if (code == 404) {
                return@withContext UpdateCheckResult.UpToDate(
                    currentVersion = currentVersion,
                    latestVersion = currentVersion,
                    changelog = ""
                )
            }
            if (code !in 200..299) {
                return@withContext UpdateCheckResult.Error("HTTP $code")
            }

            val bodyStr = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(bodyStr)
            val tagName = json.optString("tag_name", "").removePrefix("v").trim()
            val htmlUrl = json.optString("html_url", RELEASES_PAGE_FALLBACK).ifBlank { RELEASES_PAGE_FALLBACK }
            val changelog = json.optString("body", "").trim()

            val apkAssets = mutableListOf<Pair<String, String>>()
            val assets = json.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name", "")
                    val url = asset.optString("browser_download_url", "")
                    if (name.endsWith(".apk", ignoreCase = true) && url.isNotBlank()) {
                        apkAssets.add(name to url)
                    }
                }
            }

            val abis = runCatching { Build.SUPPORTED_ABIS?.toList().orEmpty() }.getOrDefault(emptyList())
            val (bestApkUrl, bestAssetName) = selectBestApkAsset(apkAssets, abis, htmlUrl)

            if (tagName.isNotBlank() && isRemoteVersionNewer(tagName, currentVersion)) {
                UpdateCheckResult.UpdateAvailable(
                    currentVersion = currentVersion,
                    latestVersion = tagName,
                    changelog = changelog,
                    downloadUrl = bestApkUrl,
                    releaseUrl = htmlUrl,
                    assetFileName = bestAssetName
                )
            } else {
                UpdateCheckResult.UpToDate(
                    currentVersion = currentVersion,
                    latestVersion = tagName.ifBlank { currentVersion },
                    changelog = changelog
                )
            }
        } catch (t: Throwable) {
            UpdateCheckResult.Error(t.message ?: t.javaClass.simpleName)
        } finally {
            conn?.disconnect()
        }
    }

    fun selectBestApkAsset(
        apkAssets: List<Pair<String, String>>,
        supportedAbis: List<String>,
        fallbackReleaseUrl: String
    ): Pair<String, String> {
        val valid = apkAssets.filter { (name, url) ->
            name.endsWith(".apk", ignoreCase = true) && url.isNotBlank()
        }
        if (valid.isEmpty()) return fallbackReleaseUrl to ""
        val supportsArm64 = supportedAbis.any { it.equals("arm64-v8a", ignoreCase = true) }
        val chosen = if (supportsArm64) {
            valid.firstOrNull { it.first.contains("arm64", ignoreCase = true) }
                ?: valid.firstOrNull { it.first.contains("universal", ignoreCase = true) }
                ?: valid.first()
        } else {
            valid.firstOrNull { it.first.contains("universal", ignoreCase = true) }
                ?: valid.firstOrNull { !it.first.contains("arm64", ignoreCase = true) }
                ?: valid.first()
        }
        return chosen.second to chosen.first
    }

    fun isRemoteVersionNewer(remoteTag: String, currentVersion: String): Boolean {
        val remoteParts = parseSemverParts(remoteTag)
        val localParts = parseSemverParts(currentVersion)
        val maxLen = maxOf(remoteParts.size, localParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val l = localParts.getOrElse(i) { 0 }
            if (r > l) return true
            if (r < l) return false
        }
        return false
    }

    private fun parseSemverParts(version: String): List<Int> {
        return version.trim()
            .removePrefix("v")
            .substringBefore('-')
            .split('.')
            .map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
    }
}
