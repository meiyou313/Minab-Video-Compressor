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
    MKV("mkv", "video/x-matroska", "MKV"),
    WEBM("webm", "video/webm", "WebM")
}

enum class OutputMode {
    COMPRESS_VIDEO,
    LOSSLESS_TRIM,
    EXTRACT_AUDIO_MP3,
    EXTRACT_AUDIO_M4A,
    EXPORT_GIF,
    EXPORT_WEBP,
    MERGE_VIDEOS,
    LOSSLESS_REMUX,
    EXTRACT_SUBTITLES,
    FREEFORM_CROP,
    AUDIO_TRACK_EDIT
}

enum class CustomAudioTrackMode {
    REPLACE,
    MIX,
    DUAL_TRACK
}

enum class OutputMediaKind {
    VIDEO,
    AUDIO,
    IMAGE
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

enum class EncoderTune(val ffmpegValue: String?, val label: String) {
    NONE(null, "Default"),
    FILM("film", "Film"),
    ANIMATION("animation", "Animation"),
    GRAIN("grain", "Grain"),
    FAST_DECODE("fastdecode", "Fast Decode")
}

enum class FramerateMode {
    VFR,
    CFR
}

enum class EncoderProfile(val ffmpegValue: String, val label: String) {
    HIGH("high", "High"),
    MAIN("main", "Main"),
    BASELINE("baseline", "Baseline")
}

enum class DenoiseLevel(val filterArgs: String?) {
    OFF(null),
    LIGHT("hqdn3d=2:1.5:3:2"),
    MEDIUM("hqdn3d=4:3:6:4.5"),
    STRONG("hqdn3d=7:5:8:6")
}

enum class VideoRotation(val degrees: Int) {
    R0(0),
    R90(90),
    R180(180),
    R270(270)
}

enum class AspectCropPreset(val ratio: Float?, val label: String) {
    NONE(null, "Off"),
    R16_9(16f / 9f, "16:9"),
    R9_16(9f / 16f, "9:16"),
    R1_1(1f, "1:1"),
    R4_5(4f / 5f, "4:5")
}

enum class SubtitleMode {
    NONE,
    COPY,
    BURN_SRT
}

enum class AudioCodecChoice(val ffmpegName: String, val label: String) {
    AAC("aac", "AAC"),
    OPUS("libopus", "Opus")
}

enum class AudioSampleRate(val hz: Int?) {
    AUTO(null),
    HZ_48000(48000),
    HZ_44100(44100),
    HZ_32000(32000),
    HZ_22050(22050)
}

enum class WatermarkFont(val label: String) {
    MODERN("Modern"),
    CLASSIC("Serif"),
    MONO("Mono"),
    EDITORIAL("Italic"),
    PERSIAN("Vazir")
}

enum class WatermarkPosition(val label: String, val normX: Float, val normY: Float) {
    BOTTOM_RIGHT("BR", 0.92f, 0.90f),
    BOTTOM_LEFT("BL", 0.08f, 0.90f),
    TOP_RIGHT("TR", 0.92f, 0.10f),
    TOP_LEFT("TL", 0.08f, 0.10f),
    CENTER("C", 0.50f, 0.50f)
}

enum class TargetResolution(val shortSidePx: Int?) {
    ORIGINAL(null),
    P2160(2160),
    P1080(1080),
    P720(720),
    P480(480),
    P360(360),
    P240(240)
}

enum class ResolutionTierState {
    NORMAL,
    OPTIMAL,
    UPSCALE_WARN
}

data class ResolutionChoice(
    val resolution: TargetResolution,
    val state: ResolutionTierState
)

enum class TargetFramerate(val fps: Int?) {
    VFR_ORIGINAL(null),
    FPS_60(60),
    FPS_30(30),
    FPS_24(24)
}

enum class AudioMode(val bitrateKbps: Int?) {
    AAC_128(128),
    AAC_96(96),
    AAC_64(64),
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
    AMETHYST("amethyst"),
    OCEAN("ocean"),
    CRIMSON("crimson"),
    DYNAMIC("dynamic")
}

enum class AppAppearance(val id: String) {
    LIGHT("light"),
    GOLD("gold"),
    ROSE("rose"),
    DARK("dark"),
    MIDNIGHT("midnight"),
    AMOLED("amoled"),
    SYSTEM("system")
}

enum class AppIconStyle(val id: String) {
    GOLDEN_PLAY("golden_play"),
    CLASSIC_BIRD("classic_bird")
}

enum class AppFontStyle(val id: String) {
    DEFAULT("default"),
    SAHEL("sahel"),
    ESTEDAD("estedad"),
    OUTFIT("outfit"),
    SYSTEM("system"),
    SERIF("serif"),
    MONO("mono")
}

enum class AppLanguage(val code: String) {
    EN("en"),
    FA("fa"),
    AR("ar"),
    ES("es"),
    ZH("zh"),
    HI("hi"),
    FR("fr"),
    DE("de"),
    RU("ru"),
    PT("pt"),
    TR("tr"),
    JA("ja"),
    KO("ko"),
    IT("it"),
    ID("id")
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
    val filmstripFrames: List<Bitmap> = emptyList(),
    val audioTrackCount: Int = 1,
    val subtitleTrackCount: Int = 0,
    val audioBitrateKbps: Int = 128,
    val audioCodec: String = "",
    val audioSampleRateHz: Int = 48000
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
    val rf: Int = 26,
    val speed: EncoderSpeed = EncoderSpeed.VERYFAST,
    val resolution: TargetResolution = TargetResolution.P720,
    val framerate: TargetFramerate = TargetFramerate.VFR_ORIGINAL,
    val audioMode: AudioMode = AudioMode.AAC_128,
    val autoCrop: Boolean = true,
    val fastStart: Boolean = true,
    val targetSizeMb: Int = 25,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long? = null,
    val outputMode: OutputMode = OutputMode.COMPRESS_VIDEO,
    val allowUpscale: Boolean = false,
    val tune: EncoderTune = EncoderTune.NONE,
    val framerateMode: FramerateMode = FramerateMode.VFR,
    val encoderProfile: EncoderProfile = EncoderProfile.HIGH,
    val tenBitColor: Boolean = false,
    val twoPass: Boolean = false,
    val denoise: DenoiseLevel = DenoiseLevel.OFF,
    val sharpen: Boolean = false,
    val deinterlace: Boolean = false,
    val grayscale: Boolean = false,
    val hdrToSdr: Boolean = false,
    val rotation: VideoRotation = VideoRotation.R0,
    val flipHorizontal: Boolean = false,
    val aspectCrop: AspectCropPreset = AspectCropPreset.NONE,
    val brightness: Float = 0f,
    val contrast: Float = 1f,
    val saturation: Float = 1f,
    val speedMultiplier: Float = 1f,
    val audioCodec: AudioCodecChoice = AudioCodecChoice.AAC,
    val audioMono: Boolean = false,
    val audioNormalize: Boolean = false,
    val audioSampleRate: AudioSampleRate = AudioSampleRate.AUTO,
    val audioTrackIndex: Int = 0,
    val subtitleMode: SubtitleMode = SubtitleMode.COPY,
    val externalSrtUriString: String? = null,
    val keepChapters: Boolean = true,
    val stripMetadata: Boolean = false,
    val watermarkText: String = "",
    val watermarkImageUriString: String? = null,
    val watermarkPosition: WatermarkPosition = WatermarkPosition.BOTTOM_RIGHT,
    val watermarkOpacity: Float = 0.72f,
    val watermarkFont: WatermarkFont = WatermarkFont.MODERN,
    val watermarkPosX: Float = 0.92f,
    val watermarkPosY: Float = 0.90f,
    val cutMiddle: Boolean = false,
    val blurBackgroundFit: Boolean = false,
    val freeformCrop: FreeformCropRect = FreeformCropRect(),
    val blurBox: BlurBoxConfig = BlurBoxConfig(),
    val stabilizeVideo: Boolean = false,
    val flipVertical: Boolean = false,
    val vignette: Boolean = false,
    val fadeInOutSec: Float = 0f,
    val colorPreset: ColorFilterPreset = ColorFilterPreset.NONE,
    val audioDenoise: Boolean = false,
    val customAudioUriString: String? = null,
    val customAudioName: String = "",
    val customAudioReplace: Boolean = true,
    val customAudioMode: CustomAudioTrackMode = CustomAudioTrackMode.REPLACE,
    val customAudioOriginalTitle: String = "Original",
    val customAudioAddedTitle: String = "Dub",
    val customResolutionShortSide: Int? = null,
    val originalAudioVolume: Float = 0.55f,
    val musicAudioVolume: Float = 0.85f,
    val mergeLayout: MergeLayout = MergeLayout.SEQUENTIAL,
    val mergeCrossfadeSec: Float = 0f,
    val cutRanges: List<CutRange> = emptyList(),
    val mergeForceReencode: Boolean = false,
    val trimForceReencode: Boolean = false,
    val cropForceReencode: Boolean = false,
    val mergeMutedClipIndices: Set<Int> = emptySet(),
    val mergeClipVolumes: Map<Int, Float> = emptyMap(),
    val extractAudioFormat: AudioOutputFormat = AudioOutputFormat.MP3,
    val extractAudioBitrateKbps: Int = 128,
    val extractAudioBoostDb: Float = 0f,
    val extractAudioLosslessCopy: Boolean = false
)

data class SavedUserPreset(
    val id: String,
    val name: String,
    val config: CompressionConfig
)

data class DraftProject(
    val id: String,
    val title: String,
    val videoUriStrings: List<String>,
    val outputMode: OutputMode,
    val focusedToolMode: Boolean,
    val config: CompressionConfig,
    val sourceResolutionBadge: String,
    val sourceSizeBytes: Long,
    val savedAtMs: Long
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
    val latestResult: CompressionRecord? = null,
    val sourceMb: Float = 0f,
    val estimatedOutputMb: Float = 0f,
    val speedMultiplier: Float = 0f,
    val elapsedSeconds: Int = 0,
    val targetResolutionLabel: String = "",
    val sourceResolutionBadge: String = "",
    val outputContainerLabel: String = "MP4",
    val phaseLabel: String = "",
    val outputMode: OutputMode = OutputMode.COMPRESS_VIDEO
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
    val outputContainer: OutputContainer = OutputContainer.MP4,
    val speedMultiplier: Float = 1f,
    val outputMimeType: String = "",
    val outputMode: OutputMode = OutputMode.COMPRESS_VIDEO,
    val disableSplitCompare: Boolean = false,
    val sourceResolutionLabel: String = "",
    val sourceBitrateKbps: Int = 0,
    val outputBitrateKbps: Int = 0,
    val sourceAudioKbps: Int = 0,
    val outputAudioKbps: Int = 0,
    val durationMs: Long = 0L,
    val rfUsed: Int = 0
) {
    val originalMb: Float get() = originalBytes / (1024f * 1024f)
    val compressedMb: Float get() = compressedBytes / (1024f * 1024f)
    val savedBytes: Long get() = (originalBytes - compressedBytes).coerceAtLeast(0L)
    val savingsPercent: Int
        get() = if (originalBytes <= 0L) 0
        else (((originalBytes - compressedBytes).toDouble() / originalBytes) * 100.0)
            .toInt().coerceIn(0, 99)
    val signedSizeDeltaPercent: Int
        get() = if (originalBytes <= 0L) 0
        else (((compressedBytes - originalBytes).toDouble() / originalBytes) * 100.0).toInt()
}
