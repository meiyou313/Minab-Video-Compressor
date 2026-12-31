package com.pocketbrake.app.data

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.pocketbrake.app.model.AppAppearance
import com.pocketbrake.app.model.AppFontStyle
import com.pocketbrake.app.model.AppIconStyle
import com.pocketbrake.app.model.AppLanguage
import com.pocketbrake.app.model.AppThemePalette
import com.pocketbrake.app.model.AudioMode
import com.pocketbrake.app.model.CompressionConfig
import com.pocketbrake.app.model.CompressionEngine
import com.pocketbrake.app.model.CompressionPreset
import com.pocketbrake.app.model.CompressionRecord
import com.pocketbrake.app.model.CustomAudioTrackMode
import com.pocketbrake.app.model.DraftProject
import com.pocketbrake.app.model.EncoderSpeed
import com.pocketbrake.app.model.OutputContainer
import com.pocketbrake.app.model.OutputMediaKind
import com.pocketbrake.app.model.OutputMode
import com.pocketbrake.app.model.SavedUserPreset
import com.pocketbrake.app.model.TargetFramerate
import com.pocketbrake.app.model.TargetResolution
import com.pocketbrake.app.model.VideoCodec
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private val Context.pocketBrakeDataStore by preferencesDataStore(name = "pocketbrake_prefs")

data class UserPreferencesState(
    val palette: AppThemePalette = AppThemePalette.TERRACOTTA,
    val appearance: AppAppearance = AppAppearance.LIGHT,
    val language: AppLanguage = AppLanguage.EN,
    val appIcon: AppIconStyle = AppIconStyle.GOLDEN_PLAY,
    val fontStyle: AppFontStyle = AppFontStyle.DEFAULT,
    val textScale: Float = 1.0f,
    val homeAddButtonScale: Float = 1.45f,
    val totalBytesSaved: Long = 0L,
    val totalCompressedCount: Int = 0,
    val recentRecords: List<CompressionRecord> = emptyList(),
    val keepScreenOn: Boolean = false,
    val defaultEncoderSpeed: EncoderSpeed = EncoderSpeed.VERYFAST,
    val defaultConfig: CompressionConfig = CompressionConfig(),
    val savedPresets: List<SavedUserPreset> = emptyList(),
    val nextVideoSeq: Int = 1,
    val nextAudioSeq: Int = 1,
    val nextImageSeq: Int = 1,
    val opSeqMap: Map<String, Int> = emptyMap(),
    val drafts: List<DraftProject> = emptyList()
)

class PreferencesAndHistoryRepository(private val context: Context) {

    private object Keys {
        val PALETTE = stringPreferencesKey("theme_palette")
        val APPEARANCE = stringPreferencesKey("theme_appearance")
        val LANGUAGE = stringPreferencesKey("app_language")
        val APP_ICON = stringPreferencesKey("app_icon_style")
        val FONT_STYLE = stringPreferencesKey("app_font_style")
        val TEXT_SCALE = floatPreferencesKey("app_text_scale")
        val HOME_ADD_BTN_SCALE = floatPreferencesKey("home_add_btn_scale")
        val TOTAL_SAVED = longPreferencesKey("total_bytes_saved")
        val TOTAL_COUNT = intPreferencesKey("total_compressed_count")
        val HISTORY_JSON = stringPreferencesKey("recent_records_json")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val DEFAULT_ENCODER_SPEED = stringPreferencesKey("default_encoder_speed")
        val DEFAULT_CONFIG_JSON = stringPreferencesKey("default_config_json")
        val SAVED_PRESETS_JSON = stringPreferencesKey("saved_presets_json")
        val NEXT_VIDEO_SEQ = intPreferencesKey("next_video_output_seq")
        val NEXT_AUDIO_SEQ = intPreferencesKey("next_audio_output_seq")
        val NEXT_IMAGE_SEQ = intPreferencesKey("next_image_output_seq")
        val DRAFTS_JSON = stringPreferencesKey("saved_drafts_json")
        fun opSeqKey(tag: String) = intPreferencesKey("seq_op_${tag.lowercase(java.util.Locale.US).replace(Regex("""[^a-z0-9]"""), "").ifBlank { "compress" }}")
    }

    private val knownOpTags = listOf(
        "compress", "trim", "crop", "merge", "convert",
        "audio", "gif", "webp", "sub", "dub",
        "edit", "split", "watermark", "slideshow"
    )

    val stateFlow: Flow<UserPreferencesState> = context.pocketBrakeDataStore.data.map { prefs ->
        val palette = mapPaletteId(prefs[Keys.PALETTE])
        val appearance = AppAppearance.entries.find { it.id == prefs[Keys.APPEARANCE] }
            ?: AppAppearance.LIGHT
        val language = AppLanguage.entries.find { it.code == prefs[Keys.LANGUAGE] }
            ?: AppLanguage.EN
        val appIcon = AppIconStyle.entries.find { it.id == prefs[Keys.APP_ICON] }
            ?: AppIconStyle.GOLDEN_PLAY
        val fontStyle = AppFontStyle.entries.find { it.id == prefs[Keys.FONT_STYLE] }
            ?: AppFontStyle.DEFAULT
        val textScale = (prefs[Keys.TEXT_SCALE] ?: 1.0f).coerceIn(0.85f, 1.20f)
        val homeAddButtonScale = (prefs[Keys.HOME_ADD_BTN_SCALE] ?: 1.45f).coerceIn(1.0f, 2.0f)
        val totalSaved = prefs[Keys.TOTAL_SAVED] ?: 0L
        val records = decodeRecords(prefs[Keys.HISTORY_JSON])
        val totalCount = prefs[Keys.TOTAL_COUNT] ?: records.size
        val keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: false
        val defaultEncoderSpeed = EncoderSpeed.entries.find { it.name == prefs[Keys.DEFAULT_ENCODER_SPEED] }
            ?: EncoderSpeed.VERYFAST
        val defaultConfig = decodeConfig(prefs[Keys.DEFAULT_CONFIG_JSON])
        val savedPresets = decodePresets(prefs[Keys.SAVED_PRESETS_JSON])
        val nextVideoSeq = (prefs[Keys.NEXT_VIDEO_SEQ] ?: 1).coerceAtLeast(1)
        val nextAudioSeq = (prefs[Keys.NEXT_AUDIO_SEQ] ?: 1).coerceAtLeast(1)
        val nextImageSeq = (prefs[Keys.NEXT_IMAGE_SEQ] ?: 1).coerceAtLeast(1)
        val opSeqMap = knownOpTags.associateWith { tag -> (prefs[Keys.opSeqKey(tag)] ?: 1).coerceAtLeast(1) }
        val drafts = decodeDrafts(prefs[Keys.DRAFTS_JSON])

        UserPreferencesState(
            palette = palette,
            appearance = appearance,
            language = language,
            appIcon = appIcon,
            fontStyle = fontStyle,
            textScale = textScale,
            homeAddButtonScale = homeAddButtonScale,
            totalBytesSaved = totalSaved,
            totalCompressedCount = totalCount,
            recentRecords = records,
            keepScreenOn = keepScreenOn,
            defaultEncoderSpeed = defaultEncoderSpeed,
            defaultConfig = defaultConfig,
            savedPresets = savedPresets,
            nextVideoSeq = nextVideoSeq,
            nextAudioSeq = nextAudioSeq,
            nextImageSeq = nextImageSeq,
            opSeqMap = opSeqMap,
            drafts = drafts
        )
    }

    private fun mapPaletteId(id: String?): AppThemePalette {
        return when (id) {
            "terracotta", "coral", "sunset" -> AppThemePalette.TERRACOTTA
            "cobalt", "aurora" -> AppThemePalette.COBALT
            "sage", "emerald" -> AppThemePalette.SAGE
            "amethyst" -> AppThemePalette.AMETHYST
            "ocean" -> AppThemePalette.OCEAN
            "crimson" -> AppThemePalette.CRIMSON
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

    suspend fun setAppIcon(style: AppIconStyle) {
        context.pocketBrakeDataStore.edit { it[Keys.APP_ICON] = style.id }
        val pm = context.packageManager
        val pkg = context.packageName
        val golden = ComponentName(pkg, "$pkg.LauncherGoldenAlias")
        val classic = ComponentName(pkg, "$pkg.LauncherClassicAlias")
        runCatching {
            pm.setComponentEnabledSetting(
                golden,
                if (style == AppIconStyle.GOLDEN_PLAY) PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                else PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP
            )
            pm.setComponentEnabledSetting(
                classic,
                if (style == AppIconStyle.CLASSIC_BIRD) PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                else PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP
            )
        }
    }

    suspend fun setKeepScreenOn(enabled: Boolean) {
        context.pocketBrakeDataStore.edit { it[Keys.KEEP_SCREEN_ON] = enabled }
    }

    suspend fun setDefaultEncoderSpeed(speed: EncoderSpeed) {
        context.pocketBrakeDataStore.edit { it[Keys.DEFAULT_ENCODER_SPEED] = speed.name }
    }

    suspend fun setFontStyle(style: AppFontStyle) {
        context.pocketBrakeDataStore.edit { it[Keys.FONT_STYLE] = style.id }
    }

    suspend fun setTextScale(scale: Float) {
        context.pocketBrakeDataStore.edit { it[Keys.TEXT_SCALE] = scale.coerceIn(0.85f, 1.20f) }
    }

    suspend fun setHomeAddButtonScale(scale: Float) {
        context.pocketBrakeDataStore.edit { it[Keys.HOME_ADD_BTN_SCALE] = scale.coerceIn(1.0f, 2.0f) }
    }

    suspend fun consumeNextOutputSeq(kind: OutputMediaKind): Int {
        var allocated = 1
        val key = when (kind) {
            OutputMediaKind.VIDEO -> Keys.NEXT_VIDEO_SEQ
            OutputMediaKind.AUDIO -> Keys.NEXT_AUDIO_SEQ
            OutputMediaKind.IMAGE -> Keys.NEXT_IMAGE_SEQ
        }
        context.pocketBrakeDataStore.edit { prefs ->
            allocated = (prefs[key] ?: 1).coerceAtLeast(1)
            prefs[key] = allocated + 1
        }
        return allocated
    }

    suspend fun consumeNextOpSeq(operationTag: String): Int {
        var allocated = 1
        val key = Keys.opSeqKey(operationTag)
        context.pocketBrakeDataStore.edit { prefs ->
            allocated = (prefs[key] ?: 1).coerceAtLeast(1)
            prefs[key] = allocated + 1
        }
        return allocated
    }

    suspend fun saveDraft(draft: DraftProject) {
        context.pocketBrakeDataStore.edit { prefs ->
            val list = decodeDrafts(prefs[Keys.DRAFTS_JSON]).toMutableList()
            list.removeAll { it.id == draft.id }
            list.add(0, draft)
            prefs[Keys.DRAFTS_JSON] = encodeDrafts(list.take(30))
        }
    }

    suspend fun deleteDraft(id: String) {
        context.pocketBrakeDataStore.edit { prefs ->
            val updated = decodeDrafts(prefs[Keys.DRAFTS_JSON]).filterNot { it.id == id }
            prefs[Keys.DRAFTS_JSON] = encodeDrafts(updated)
        }
    }

    suspend fun setDefaultConfig(config: CompressionConfig) {
        context.pocketBrakeDataStore.edit {
            it[Keys.DEFAULT_CONFIG_JSON] = encodeConfigObj(config).toString()
        }
    }

    suspend fun saveUserPreset(name: String, config: CompressionConfig) {
        val cleanName = name.trim().take(32)
        if (cleanName.isBlank()) return
        context.pocketBrakeDataStore.edit { prefs ->
            val current = decodePresets(prefs[Keys.SAVED_PRESETS_JSON]).toMutableList()
            current.removeAll { it.name.equals(cleanName, ignoreCase = true) }
            current.add(
                0,
                SavedUserPreset(
                    id = UUID.randomUUID().toString(),
                    name = cleanName,
                    config = config.copy(trimStartMs = 0L, trimEndMs = null)
                )
            )
            prefs[Keys.SAVED_PRESETS_JSON] = encodePresets(current.take(8))
        }
    }

    suspend fun deleteUserPreset(id: String) {
        context.pocketBrakeDataStore.edit { prefs ->
            val updated = decodePresets(prefs[Keys.SAVED_PRESETS_JSON]).filterNot { it.id == id }
            prefs[Keys.SAVED_PRESETS_JSON] = encodePresets(updated)
        }
    }

    suspend fun clearRecentVideosOnly() {
        context.pocketBrakeDataStore.edit { prefs ->
            prefs.remove(Keys.HISTORY_JSON)
        }
    }

    suspend fun resetStatisticsOnly() {
        context.pocketBrakeDataStore.edit { prefs ->
            prefs[Keys.TOTAL_SAVED] = 0L
            prefs[Keys.TOTAL_COUNT] = 0
        }
    }

    suspend fun clearHistory() {
        context.pocketBrakeDataStore.edit { prefs ->
            prefs.remove(Keys.HISTORY_JSON)
            prefs[Keys.TOTAL_SAVED] = 0L
            prefs[Keys.TOTAL_COUNT] = 0
        }
    }

    suspend fun addCompressionRecord(record: CompressionRecord) {
        context.pocketBrakeDataStore.edit { prefs ->
            val currentList = decodeRecords(prefs[Keys.HISTORY_JSON]).toMutableList()
            currentList.removeAll { it.id == record.id }
            currentList.add(0, record)
            val trimmed = currentList.take(100)
            prefs[Keys.HISTORY_JSON] = encodeRecords(trimmed)
            prefs[Keys.TOTAL_SAVED] = (prefs[Keys.TOTAL_SAVED] ?: 0L) + record.savedBytes
            prefs[Keys.TOTAL_COUNT] = (prefs[Keys.TOTAL_COUNT] ?: (trimmed.size - 1)).coerceAtLeast(0) + 1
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

    suspend fun removeCompressionRecord(recordId: String) {
        context.pocketBrakeDataStore.edit { prefs ->
            val current = decodeRecords(prefs[Keys.HISTORY_JSON])
            val removed = current.firstOrNull { it.id == recordId }
            val updated = current.filterNot { it.id == recordId }
            prefs[Keys.HISTORY_JSON] = encodeRecords(updated)
            if (removed != null) {
                val prevSaved = prefs[Keys.TOTAL_SAVED] ?: 0L
                val prevCount = prefs[Keys.TOTAL_COUNT] ?: current.size
                prefs[Keys.TOTAL_SAVED] = (prevSaved - removed.savedBytes).coerceAtLeast(0L)
                prefs[Keys.TOTAL_COUNT] = (prevCount - 1).coerceAtLeast(0)
            }
        }
    }

    private fun encodeConfigObj(c: CompressionConfig): JSONObject {
        return JSONObject().apply {
            put("preset", c.preset.name)
            put("engine", c.engine.name)
            put("codec", c.codec.name)
            put("container", c.container.name)
            put("rf", c.rf)
            put("speed", c.speed.name)
            put("resolution", c.resolution.name)
            put("framerate", c.framerate.name)
            put("audioMode", c.audioMode.name)
            put("autoCrop", c.autoCrop)
            put("fastStart", c.fastStart)
            put("targetSizeMb", c.targetSizeMb)
            put("stripMetadata", c.stripMetadata)
            put("hdrToSdr", c.hdrToSdr)
            put("audioMono", c.audioMono)
            put("audioNormalize", c.audioNormalize)
            put("tenBitColor", c.tenBitColor)
            put("twoPass", c.twoPass)
            put("outputMode", c.outputMode.name)
            put("trimStartMs", c.trimStartMs)
            c.trimEndMs?.let { put("trimEndMs", it) }
            put("speedMultiplier", c.speedMultiplier.toDouble())
            c.customResolutionShortSide?.let { put("customResShort", it) }
            c.customAudioUriString?.let { put("customAudioUri", it) }
            put("customAudioName", c.customAudioName)
            put("customAudioMode", c.customAudioMode.name)
            put("customAudioReplace", c.customAudioReplace)
            put("extractAudioFormat", c.extractAudioFormat.name)
            put("extractAudioBitrateKbps", c.extractAudioBitrateKbps)
        }
    }

    private fun decodeConfigObj(o: JSONObject): CompressionConfig {
        return CompressionConfig(
            preset = enumOr(o.optString("preset"), CompressionPreset.BALANCED),
            engine = enumOr(o.optString("engine"), CompressionEngine.SOFTWARE_FFMPEG),
            codec = enumOr(o.optString("codec"), VideoCodec.H264),
            container = enumOr(o.optString("container"), OutputContainer.MP4),
            rf = o.optInt("rf", 26).coerceIn(16, 32),
            speed = enumOr(o.optString("speed"), EncoderSpeed.VERYFAST),
            resolution = enumOr(o.optString("resolution"), TargetResolution.ORIGINAL),
            framerate = enumOr(o.optString("framerate"), TargetFramerate.VFR_ORIGINAL),
            audioMode = enumOr(o.optString("audioMode"), AudioMode.AAC_128),
            autoCrop = o.optBoolean("autoCrop", true),
            fastStart = o.optBoolean("fastStart", true),
            targetSizeMb = o.optInt("targetSizeMb", 25).coerceIn(1, 4096),
            stripMetadata = o.optBoolean("stripMetadata", false),
            hdrToSdr = o.optBoolean("hdrToSdr", false),
            audioMono = o.optBoolean("audioMono", false),
            audioNormalize = o.optBoolean("audioNormalize", false),
            tenBitColor = o.optBoolean("tenBitColor", false),
            twoPass = o.optBoolean("twoPass", false),
            outputMode = enumOr(o.optString("outputMode"), OutputMode.COMPRESS_VIDEO),
            trimStartMs = o.optLong("trimStartMs", 0L).coerceAtLeast(0L),
            trimEndMs = if (o.has("trimEndMs") && !o.isNull("trimEndMs")) o.optLong("trimEndMs") else null,
            speedMultiplier = o.optDouble("speedMultiplier", 1.0).toFloat().coerceIn(0.5f, 4f),
            customResolutionShortSide = if (o.has("customResShort") && !o.isNull("customResShort")) o.optInt("customResShort").coerceIn(144, 2160) else null,
            customAudioUriString = o.optString("customAudioUri", "").takeIf { it.isNotBlank() },
            customAudioName = o.optString("customAudioName", ""),
            customAudioMode = enumOr(o.optString("customAudioMode"), CustomAudioTrackMode.REPLACE),
            customAudioReplace = o.optBoolean("customAudioReplace", true),
            extractAudioFormat = enumOr(o.optString("extractAudioFormat"), com.pocketbrake.app.model.AudioOutputFormat.MP3),
            extractAudioBitrateKbps = o.optInt("extractAudioBitrateKbps", 128).coerceIn(16, 320)
        )
    }

    private fun encodeDrafts(drafts: List<DraftProject>): String {
        val arr = JSONArray()
        for (d in drafts) {
            arr.put(
                JSONObject().apply {
                    put("id", d.id)
                    put("title", d.title)
                    put("uris", JSONArray(d.videoUriStrings))
                    put("outputMode", d.outputMode.name)
                    put("focusedToolMode", d.focusedToolMode)
                    put("config", encodeConfigObj(d.config))
                    put("sourceResBadge", d.sourceResolutionBadge)
                    put("sourceSizeBytes", d.sourceSizeBytes)
                    put("savedAtMs", d.savedAtMs)
                }
            )
        }
        return arr.toString()
    }

    private fun decodeDrafts(raw: String?): List<DraftProject> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val urisArr = o.optJSONArray("uris")
                    val uris = buildList {
                        if (urisArr != null) {
                            for (u in 0 until urisArr.length()) {
                                val s = urisArr.optString(u)
                                if (s.isNotBlank()) add(s)
                            }
                        }
                    }
                    if (uris.isNotEmpty()) {
                        add(
                            DraftProject(
                                id = o.getString("id"),
                                title = o.optString("title", "Draft"),
                                videoUriStrings = uris,
                                outputMode = enumOr(o.optString("outputMode"), OutputMode.COMPRESS_VIDEO),
                                focusedToolMode = o.optBoolean("focusedToolMode", false),
                                config = decodeConfigObj(o.getJSONObject("config")),
                                sourceResolutionBadge = o.optString("sourceResBadge", ""),
                                sourceSizeBytes = o.optLong("sourceSizeBytes", 0L),
                                savedAtMs = o.optLong("savedAtMs", 0L)
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun decodeConfig(raw: String?): CompressionConfig {
        if (raw.isNullOrBlank()) return CompressionConfig()
        return runCatching { decodeConfigObj(JSONObject(raw)) }.getOrDefault(CompressionConfig())
    }

    private fun encodePresets(presets: List<SavedUserPreset>): String {
        val arr = JSONArray()
        for (p in presets) {
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("config", encodeConfigObj(p.config))
                }
            )
        }
        return arr.toString()
    }

    private fun decodePresets(raw: String?): List<SavedUserPreset> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        SavedUserPreset(
                            id = o.getString("id"),
                            name = o.getString("name"),
                            config = decodeConfigObj(o.getJSONObject("config"))
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private inline fun <reified T : Enum<T>> enumOr(name: String?, fallback: T): T {
        if (name.isNullOrBlank()) return fallback
        return runCatching { enumValueOf<T>(name) }.getOrDefault(fallback)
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
                put("speedMultiplier", r.speedMultiplier.toDouble())
                put("outputMimeType", r.outputMimeType)
                put("outputMode", r.outputMode.name)
                put("disableSplitCompare", r.disableSplitCompare)
                put("sourceResolutionLabel", r.sourceResolutionLabel)
                put("sourceBitrateKbps", r.sourceBitrateKbps)
                put("outputBitrateKbps", r.outputBitrateKbps)
                put("sourceAudioKbps", r.sourceAudioKbps)
                put("outputAudioKbps", r.outputAudioKbps)
                put("durationMs", r.durationMs)
                put("rfUsed", r.rfUsed)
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
                            outputContainer = container,
                            speedMultiplier = o.optDouble("speedMultiplier", 1.0).toFloat().coerceIn(0.5f, 4f),
                            outputMimeType = o.optString("outputMimeType", ""),
                            outputMode = runCatching {
                                OutputMode.valueOf(o.optString("outputMode", OutputMode.COMPRESS_VIDEO.name))
                            }.getOrDefault(OutputMode.COMPRESS_VIDEO),
                            disableSplitCompare = o.optBoolean("disableSplitCompare", false),
                            sourceResolutionLabel = o.optString("sourceResolutionLabel", ""),
                            sourceBitrateKbps = o.optInt("sourceBitrateKbps", 0),
                            outputBitrateKbps = o.optInt("outputBitrateKbps", 0),
                            sourceAudioKbps = o.optInt("sourceAudioKbps", 0),
                            outputAudioKbps = o.optInt("outputAudioKbps", 0),
                            durationMs = o.optLong("durationMs", 0L),
                            rfUsed = o.optInt("rfUsed", 0)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
