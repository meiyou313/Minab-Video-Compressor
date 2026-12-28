package com.pocketbrake.app.model

import android.graphics.Bitmap
import android.net.Uri

enum class MergeLayout {
    SEQUENTIAL,
    SIDE_BY_SIDE,
    TOP_BOTTOM
}

enum class ColorFilterPreset(val label: String) {
    NONE("Off"),
    WARM("Warm"),
    COOL("Cool"),
    VINTAGE("Vintage"),
    CINEMA("Cinema")
}

data class CutRange(
    val startMs: Long,
    val endMs: Long
) {
    val durationMs: Long get() = (endMs - startMs).coerceAtLeast(0L)
}

data class FreeformCropRect(
    val left: Float = 0f,
    val top: Float = 0f,
    val right: Float = 1f,
    val bottom: Float = 1f
) {
    val isActive: Boolean
        get() = left > 0.01f || top > 0.01f || right < 0.99f || bottom < 0.99f
    val widthFraction: Float
        get() = (right - left).coerceIn(0.10f, 1f)
    val heightFraction: Float
        get() = (bottom - top).coerceIn(0.10f, 1f)
}

data class BlurBoxConfig(
    val enabled: Boolean = false,
    val x: Float = 0.30f,
    val y: Float = 0.25f,
    val w: Float = 0.28f,
    val h: Float = 0.22f,
    val strength: Int = 18,
    val keyframeEnabled: Boolean = false,
    val endX: Float = 0.55f,
    val endY: Float = 0.25f
)

enum class AudioStudioTab {
    COMPRESS,
    EDIT_MERGE,
    AUTO_SPLIT,
    AUDIO_TO_VIDEO
}

enum class AudioOutputFormat(
    val ext: String,
    val mimeType: String,
    val ffmpegCodec: String,
    val label: String,
    val lossless: Boolean = false
) {
    MP3("mp3", "audio/mpeg", "libmp3lame", "MP3"),
    M4A("m4a", "audio/mp4", "aac", "M4A"),
    OPUS("opus", "audio/ogg", "libopus", "Opus"),
    OGG("ogg", "audio/ogg", "libvorbis", "OGG"),
    WAV("wav", "audio/wav", "pcm_s16le", "WAV", true),
    FLAC("flac", "audio/flac", "flac", "FLAC", true)
}

enum class AudioSplitMode {
    EQUAL_PARTS,
    BY_DURATION,
    BY_MAX_MB
}

enum class AudioVisualStyle {
    STATIC_COVER,
    KEN_BURNS_ZOOM,
    LIVE_WAVEFORM
}

enum class AudioVideoQuality(
    val label: String,
    val maxShortSide: Int,
    val fps: Int,
    val crf: Int,
    val maxVideoKbps: Int,
    val audioMaxKbps: Int
) {
    SMALL("Small", 480, 15, 30, 380, 96),
    BALANCED("Balanced", 720, 15, 27, 650, 128),
    HIGH("High", 720, 24, 24, 1150, 160)
}

data class AudioClipInfo(
    val uri: Uri,
    val displayName: String,
    val sizeBytes: Long,
    val durationMs: Long,
    val bitrateKbps: Int,
    val sampleRateHz: Int,
    val codec: String,
    val channels: Int,
    val albumArt: Bitmap? = null
)

data class AudioSplitSegment(
    val index: Int,
    val startSec: Float,
    val durationSec: Float
)

enum class ImageStudioTab {
    COMPRESS,
    CONVERT,
    RESIZE_CROP,
    WATERMARK,
    SLIDESHOW
}

data class ImageItemConvertConfig(
    val format: ImageOutputFormat = ImageOutputFormat.JPG,
    val compressEnabled: Boolean = false,
    val quality: Int = 80,
    val targetKb: Int? = null,
    val resizePreset: ImageResizePreset = ImageResizePreset.ORIGINAL
)

data class SlideshowCompressionOptions(
    val enabled: Boolean = false,
    val maxShortSide: Int = 720,
    val crf: Int = 25,
    val codec: VideoCodec = VideoCodec.H264,
    val audioBitrateKbps: Int = 128
)

enum class QualityCompareKind {
    VIDEO,
    IMAGE,
    AUDIO
}

enum class ImageOutputFormat(
    val ext: String,
    val mimeType: String,
    val label: String
) {
    JPG("jpg", "image/jpeg", "JPG"),
    WEBP("webp", "image/webp", "WebP"),
    PNG("png", "image/png", "PNG")
}

enum class ImageResizePreset(
    val maxEdgePx: Int?,
    val scalePercent: Int?,
    val label: String
) {
    ORIGINAL(null, null, "Original"),
    P1920(1920, null, "1920px"),
    P1280(1280, null, "1280px"),
    P800(800, null, "800px"),
    HALF(null, 50, "50%"),
    CUSTOM(null, null, "Custom")
}

data class PickedImageInfo(
    val uri: Uri,
    val displayName: String,
    val sizeBytes: Long,
    val width: Int,
    val height: Int
)

data class ImageBatchResult(
    val processedCount: Int,
    val totalOriginalBytes: Long,
    val totalOutputBytes: Long,
    val savedUris: List<Uri>,
    val firstOriginalUri: Uri?,
    val firstOutputUri: Uri?,
    val firstOriginalBytes: Long,
    val firstOutputBytes: Long,
    val outputMimeType: String
)

data class MediaStreamDetail(
    val index: Int,
    val type: String,
    val codec: String,
    val summary: String,
    val details: List<Pair<String, String>>
)

data class MediaInfoReport(
    val fileName: String,
    val formatName: String,
    val sizeBytes: Long,
    val durationMs: Long,
    val overallBitrateBps: Long,
    val containerTags: List<Pair<String, String>>,
    val hasGpsMetadata: Boolean,
    val videoStreams: List<MediaStreamDetail>,
    val audioStreams: List<MediaStreamDetail>,
    val subtitleStreams: List<MediaStreamDetail>,
    val rawTextReport: String
)
