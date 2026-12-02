package com.pocketbrake.app.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.pocketbrake.app.model.AppAppearance
import com.pocketbrake.app.model.AppLanguage
import com.pocketbrake.app.model.AppThemePalette
import com.pocketbrake.app.model.CompressionEngine
import com.pocketbrake.app.model.CompressionRecord
import com.pocketbrake.app.model.OutputContainer
import com.pocketbrake.app.model.VideoCodec
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.pocketBrakeDataStore by preferencesDataStore(name = "pocketbrake_prefs")

data class UserPreferencesState(
    val palette: AppThemePalette = AppThemePalette.TERRACOTTA,
    val appearance: AppAppearance = AppAppearance.SYSTEM,
    val language: AppLanguage = AppLanguage.FA,
    val totalBytesSaved: Long = 0L,
    val recentRecords: List<CompressionRecord> = emptyList()
)

class PreferencesAndHistoryRepository(private val context: Context) {

    private object Keys {
        val PALETTE = stringPreferencesKey("theme_palette")
        val APPEARANCE = stringPreferencesKey("theme_appearance")
        val LANGUAGE = stringPreferencesKey("app_language")
        val TOTAL_SAVED = longPreferencesKey("total_bytes_saved")
        val HISTORY_JSON = stringPreferencesKey("recent_records_json")
    }

    val stateFlow: Flow<UserPreferencesState> = context.pocketBrakeDataStore.data.map { prefs ->
        val palette = mapPaletteId(prefs[Keys.PALETTE])
        val appearance = AppAppearance.entries.find { it.id == prefs[Keys.APPEARANCE] }
            ?: AppAppearance.SYSTEM
        val language = AppLanguage.entries.find { it.code == prefs[Keys.LANGUAGE] }
            ?: AppLanguage.FA
        val totalSaved = prefs[Keys.TOTAL_SAVED] ?: 0L
        val records = decodeRecords(prefs[Keys.HISTORY_JSON])

        UserPreferencesState(
            palette = palette,
            appearance = appearance,
            language = language,
            totalBytesSaved = totalSaved,
            recentRecords = records
        )
    }

    private fun mapPaletteId(id: String?): AppThemePalette {
        return when (id) {
            "terracotta", "coral", "sunset" -> AppThemePalette.TERRACOTTA
            "cobalt", "aurora" -> AppThemePalette.COBALT
            "sage", "emerald" -> AppThemePalette.SAGE
            "dynamic" -> AppThemePalette.DYNAMIC
            else -> AppThemePalette.TERRACOTTA
        }
    }

    suspend fun setPalette(palette: AppThemePalette) {
        context.pocketBrakeDataStore.edit { it[Keys.PALETTE] = palette.id }
    }

    suspend fun setAppearance(appearance: AppAppearance) {
        context.pocketBrakeDataStore.edit { it[Keys.APPEARANCE] = appearance.id }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.pocketBrakeDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun clearHistory() {
        context.pocketBrakeDataStore.edit { prefs ->
            prefs.remove(Keys.HISTORY_JSON)
            prefs[Keys.TOTAL_SAVED] = 0L
        }
    }

    suspend fun addCompressionRecord(record: CompressionRecord) {
        context.pocketBrakeDataStore.edit { prefs ->
            val currentList = decodeRecords(prefs[Keys.HISTORY_JSON]).toMutableList()
            currentList.removeAll { it.id == record.id }
            currentList.add(0, record)
            val trimmed = currentList.take(15)
            prefs[Keys.HISTORY_JSON] = encodeRecords(trimmed)
            prefs[Keys.TOTAL_SAVED] = (prefs[Keys.TOTAL_SAVED] ?: 0L) + record.savedBytes
        }
    }

    suspend fun markOriginalDeleted(recordId: String) {
        context.pocketBrakeDataStore.edit { prefs ->
            val updated = decodeRecords(prefs[Keys.HISTORY_JSON]).map {
                if (it.id == recordId) it.copy(originalDeleted = true) else it
            }
            prefs[Keys.HISTORY_JSON] = encodeRecords(updated)
        }
    }

    private fun encodeRecords(records: List<CompressionRecord>): String {
        val arr = JSONArray()
        for (r in records) {
            val obj = JSONObject().apply {
                put("id", r.id)
                put("fileName", r.fileName)
                put("sourceUriString", r.sourceUriString)
                put("outputUriString", r.outputUriString)
                put("originalBytes", r.originalBytes)
                put("compressedBytes", r.compressedBytes)
                put("engine", r.engine.name)
                put("codec", r.codec.name)
                put("resolutionLabel", r.resolutionLabel)
                put("elapsedMs", r.elapsedMs)
                put("timestampMs", r.timestampMs)
                put("originalDeleted", r.originalDeleted)
                put("outputContainer", r.outputContainer.name)
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun decodeRecords(raw: String?): List<CompressionRecord> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val eng = runCatching { CompressionEngine.valueOf(o.getString("engine")) }
                        .getOrDefault(CompressionEngine.SOFTWARE_FFMPEG)
                    val cod = runCatching { VideoCodec.valueOf(o.getString("codec")) }
                        .getOrDefault(VideoCodec.H264)
                    val container = runCatching {
                        OutputContainer.valueOf(o.optString("outputContainer", OutputContainer.MP4.name))
                    }.getOrDefault(OutputContainer.MP4)
                    add(
                        CompressionRecord(
                            id = o.getString("id"),
                            fileName = o.getString("fileName"),
                            sourceUriString = o.getString("sourceUriString"),
                            outputUriString = o.getString("outputUriString"),
                            originalBytes = o.getLong("originalBytes"),
                            compressedBytes = o.getLong("compressedBytes"),
                            engine = eng,
                            codec = cod,
                            resolutionLabel = o.getString("resolutionLabel"),
                            elapsedMs = o.getLong("elapsedMs"),
                            timestampMs = o.getLong("timestampMs"),
                            originalDeleted = o.optBoolean("originalDeleted", false),
                            outputContainer = container
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
