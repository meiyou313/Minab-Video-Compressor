package com.pocketbrake.app.model

import android.graphics.Bitmap
import android.net.Uri

enum class CompressionEngine {
    SOFTWARE_FFMPEG,   // Default: HandBrake-grade libx264/libx265/AV1 CRF engine
    HARDWARE_MEDIACODEC // Fast & cool: Jetpack Media3 Transformer hardware ASIC
}

enum class VideoCodec(val label: String) {
    H264("H.264"), // Default across all presets for 100% compatibility & speed
    H265("H.265"),
    AV1("AV1")
}

enum class OutputContainer(val ext: String, val mimeType: String, val label: String) {
    MP4("mp4", "video/mp4", "MP4"),
    MOV("mov", "video/quicktime", "MOV"),
    MKV("mkv", "video/x-matroska", "MKV")
}

enum class CompressionPreset {
    BALANCED,    // Default: Fast 1080p HandBrake style (H.264, RF 23)
    SOCIAL,      // Small / Lightweight (H.264, 720p, RF 26)
    TARGET_SIZE, // Exact MB target
    ARCHIVE      // High Quality archive (H.264, Original res, RF 19)
}

enum class EncoderSpeed(val ffmpegPreset: String, val svtPreset: Int, val label: String) {
    VERYFAST("veryfast", 8, "Veryfast"),
    FAST("fast", 6, "Fast"),
    MEDIUM("medium", 5, "Medium"),
    SLOW("slow", 4, "Slow")
}

enum class TargetResolution(val shortSidePx: Int?) {
    ORIGINAL(null),
    P1080(1080),
    P720(720),
    P480(480),
    P360(360)
}

enum class TargetFramerate(val fps: Int?) {
    VFR_ORIGINAL(null),
    FPS_30(30),
    FPS_24(24)
}

enum class AudioMode(val bitrateKbps: Int?) {
    AAC_128(128),
    AAC_96(96),
    AAC_192(192),
    COPY(null),
    MUTE(0)
}

enum class ThermalLevel {
    NORMAL,
    WARM,
    HOT
}

enum class CompressionState {
    IDLE,
    PROBING,
    RUNNING,
    COMPLETED,
    FAILED,
    CANCELLED
}

enum class AppThemePalette(val id: String) {
    TERRACOTTA("terracotta"),
    COBALT("cobalt"),
    SAGE("sage"),
    DYNAMIC("dynamic")
}

enum class AppAppearance(val id: String) {
    SYSTEM("system"),
    DARK("dark"),
    LIGHT("light"),
    AMOLED("amoled")
}

enum class AppLanguage(val code: String) {
    FA("fa"),
    EN("en")
}

data class VideoInfo(
    val uri: Uri? = null,
    val displayName: String,
    val sizeBytes: Long,
    val durationMs: Long,
    val width: Int,
    val height: Int,
    val fps: Float,
    val videoCodec: String,
    val bitrateBps: Long,
    val thumbnail: Bitmap? = null,
    val filmstripFrames: List<Bitmap> = emptyList()
) {
    val sizeMb: Float get() = sizeBytes / (1024f * 1024f)
    val durationSec: Float get() = (durationMs / 1000f).coerceAtLeast(1f)
    val shortSide: Int get() = minOf(width, height).coerceAtLeast(1)
    val resolutionBadge: String
        get() = when {
            shortSide >= 2160 -> "4K"
            shortSide >= 1080 -> "1080p"
            shortSide >= 720 -> "720p"
            shortSide >= 480 -> "480p"
            shortSide >= 360 -> "360p"
            else -> "${width}x${height}"
        }
}

data class CompressionConfig(
    val preset: CompressionPreset = CompressionPreset.BALANCED,
    val engine: CompressionEngine = CompressionEngine.SOFTWARE_FFMPEG,
    val codec: VideoCodec = VideoCodec.H264,
    val container: OutputContainer = OutputContainer.MP4,
    val rf: Int = 23,
    val speed: EncoderSpeed = EncoderSpeed.FAST,
    val resolution: TargetResolution = TargetResolution.P1080,
    val framerate: TargetFramerate = TargetFramerate.VFR_ORIGINAL,
    val audioMode: AudioMode = AudioMode.AAC_128,
    val autoCrop: Boolean = true,
    val fastStart: Boolean = true,
    val targetSizeMb: Int = 25,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long? = null
)

data class CompressionEstimate(
    val effectiveSourceMb: Float,
    val effectiveDurationSec: Float,
    val estimatedOutputMb: Float,
    val savingsPercent: Int,
    val estimatedSpeedFps: Int,
    val estimatedTimeSec: Int,
    val targetVideoBitrateKbps: Int,
    val estimatedVmaf: Float
)

data class CompressionProgress(
    val state: CompressionState = CompressionState.IDLE,
    val currentFileName: String = "",
    val currentIndex: Int = 0,
    val totalCount: Int = 0,
    val progressFraction: Float = 0f,
    val writtenMb: Float = 0f,
    val currentFps: Float = 0f,
    val etaSeconds: Int = 0,
    val thermalLevel: ThermalLevel = ThermalLevel.NORMAL,
    val activeEngine: CompressionEngine = CompressionEngine.SOFTWARE_FFMPEG,
    val activeCodec: VideoCodec = VideoCodec.H264,
    val activeRf: Int = 23,
    val fallbackNotice: Boolean = false,
    val errorMessage: String? = null,
    val latestResult: CompressionRecord? = null
)

data class CompressionRecord(
    val id: String,
    val fileName: String,
    val sourceUriString: String,
    val outputUriString: String,
    val originalBytes: Long,
    val compressedBytes: Long,
    val engine: CompressionEngine,
    val codec: VideoCodec,
    val resolutionLabel: String,
    val elapsedMs: Long,
    val timestampMs: Long,
    val originalDeleted: Boolean = false,
    val outputContainer: OutputContainer = OutputContainer.MP4
) {
    val originalMb: Float get() = originalBytes / (1024f * 1024f)
    val compressedMb: Float get() = compressedBytes / (1024f * 1024f)
    val savedBytes: Long get() = (originalBytes - compressedBytes).coerceAtLeast(0L)
    val savingsPercent: Int
        get() = if (originalBytes <= 0L) 0
        else (((originalBytes - compressedBytes).toDouble() / originalBytes) * 100.0)
            .toInt().coerceIn(0, 99)
}
