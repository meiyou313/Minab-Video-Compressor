package com.pocketbrake.app.engine

import com.pocketbrake.app.model.AspectCropPreset
import com.pocketbrake.app.model.AudioCodecChoice
import com.pocketbrake.app.model.AudioMode
import com.pocketbrake.app.model.AudioOutputFormat
import com.pocketbrake.app.model.AudioSampleRate
import com.pocketbrake.app.model.ColorFilterPreset
import com.pocketbrake.app.model.CompressionConfig
import com.pocketbrake.app.model.CompressionEngine
import com.pocketbrake.app.model.CompressionEstimate
import com.pocketbrake.app.model.CompressionPreset
import com.pocketbrake.app.model.CustomAudioTrackMode
import com.pocketbrake.app.model.CutRange
import com.pocketbrake.app.model.DenoiseLevel
import com.pocketbrake.app.model.EncoderProfile
import com.pocketbrake.app.model.EncoderSpeed
import com.pocketbrake.app.model.EncoderTune
import com.pocketbrake.app.model.FramerateMode
import com.pocketbrake.app.model.MergeLayout
import com.pocketbrake.app.model.OutputContainer
import com.pocketbrake.app.model.OutputMode
import com.pocketbrake.app.model.ResolutionChoice
import com.pocketbrake.app.model.ResolutionTierState
import com.pocketbrake.app.model.SubtitleMode
import com.pocketbrake.app.model.TargetFramerate
import com.pocketbrake.app.model.TargetResolution
import com.pocketbrake.app.model.VideoCodec
import com.pocketbrake.app.model.VideoInfo
import com.pocketbrake.app.model.VideoRotation
import com.pocketbrake.app.model.WatermarkPosition
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Pure Kotlin engine translator & estimator modeled on HandBrake's preset, filter, and CRF philosophy.
 * Contains zero Android framework dependencies so every calculation can be unit-tested on JVM.
 */
object HandBrakeCommandBuilder {

    fun applyPreset(current: CompressionConfig, preset: CompressionPreset): CompressionConfig {
        // Default codec across all presets stays H.264 for universal compatibility and speed.
        return when (preset) {
            CompressionPreset.BALANCED -> current.copy(
                preset = preset,
                codec = VideoCodec.H264,
                rf = 26,
                speed = EncoderSpeed.VERYFAST,
                resolution = TargetResolution.P720,
                framerate = TargetFramerate.VFR_ORIGINAL,
                audioMode = AudioMode.AAC_128,
                allowUpscale = false
            )
            CompressionPreset.SOCIAL -> current.copy(
                preset = preset,
                codec = VideoCodec.H264,
                rf = 28,
                speed = EncoderSpeed.VERYFAST,
                resolution = TargetResolution.P480,
                framerate = TargetFramerate.FPS_30,
                audioMode = AudioMode.AAC_96,
                allowUpscale = false
            )
            CompressionPreset.TARGET_SIZE -> current.copy(
                preset = preset,
                codec = VideoCodec.H264,
                speed = EncoderSpeed.VERYFAST,
                resolution = TargetResolution.P720,
                audioMode = AudioMode.AAC_128
            )
            CompressionPreset.ARCHIVE -> current.copy(
                preset = preset,
                codec = VideoCodec.H264,
                rf = 20,
                speed = EncoderSpeed.VERYFAST,
                resolution = TargetResolution.ORIGINAL,
                framerate = TargetFramerate.VFR_ORIGINAL,
                audioMode = AudioMode.AAC_192,
                allowUpscale = false
            )
        }
    }

    /**
     * Requirement #4 & #18:
     * - Returns ORIGINAL + concrete tiers <= source + AT MOST ONE tier strictly > source (marked UPSCALE_WARN).
     * - Marks optimal resolution(s) as OPTIMAL:
     *   - >= 1440p    -> 1080p
     *   - 1000..1439p -> BOTH 1080p (sharpness) and 720p (best compression balance)
     *   - 720p        -> 720p
     *   - 480p        -> 480p
     *   - < 440p      -> ORIGINAL
     */
    fun effectiveTargetShortSide(config: CompressionConfig): Int? {
        return config.customResolutionShortSide?.coerceIn(144, 2160) ?: config.resolution.shortSidePx
    }

    /**
     * v0.3.9:
     * - Includes P240 through P2160.
     * - Deduplicates any preset tier equal to the source resolution (within 20px), merging it into ORIGINAL.
     * - Returns ORIGINAL (OPTIMAL) + strictly smaller tiers + at most ONE tier above source (UPSCALE_WARN).
     */
    fun availableResolutions(video: VideoInfo): List<ResolutionChoice> {
        val src = video.shortSide
        val orderedTiers = listOf(
            TargetResolution.P240,
            TargetResolution.P360,
            TargetResolution.P480,
            TargetResolution.P720,
            TargetResolution.P1080,
            TargetResolution.P2160
        )

        val optimalSet: Set<TargetResolution> = setOf(TargetResolution.ORIGINAL)
        val strictlyBelow = orderedTiers.filter { (it.shortSidePx ?: 0) < src - 20 }
        val oneAbove = orderedTiers.firstOrNull { (it.shortSidePx ?: 0) > src + 20 }

        return buildList {
            add(
                ResolutionChoice(
                    resolution = TargetResolution.ORIGINAL,
                    state = if (TargetResolution.ORIGINAL in optimalSet) {
                        ResolutionTierState.OPTIMAL
                    } else {
                        ResolutionTierState.NORMAL
                    }
                )
            )
            strictlyBelow.forEach { res ->
                add(
                    ResolutionChoice(
                        resolution = res,
                        state = if (res in optimalSet) {
                            ResolutionTierState.OPTIMAL
                        } else {
                            ResolutionTierState.NORMAL
                        }
                    )
                )
            }
            if (oneAbove != null) {
                add(ResolutionChoice(resolution = oneAbove, state = ResolutionTierState.UPSCALE_WARN))
            }
        }
    }

    /**
     * v0.3.4: Keeps source resolution by default (720p, 1080p, 4K+ stay original)
     * and applies smart RF 28..29 compression instead of shrinking dimensions.
     */
    fun recommendedResolution(video: VideoInfo): TargetResolution = TargetResolution.ORIGINAL

    /**
     * v0.3.4: Smart RF default in 28..29 tuned to source bitrate, size and resolution.
     */
    fun recommendedRf(video: VideoInfo): Int {
        val mbps = video.bitrateBps / 1_000_000f
        return when {
            mbps >= 8f || video.sizeMb >= 80f || (video.shortSide >= 1080 && mbps >= 5f) -> 29
            else -> 28
        }
    }

    /**
     * Builds smart per-video defaults (step-down resolution, RF 25..28, Medium speed, smart audio).
     */
    fun smartDefaultsFor(
        video: VideoInfo,
        mode: OutputMode = OutputMode.COMPRESS_VIDEO,
        defaultSpeed: EncoderSpeed = EncoderSpeed.VERYFAST
    ): CompressionConfig {
        if (mode == OutputMode.FREEFORM_CROP) {
            return CompressionConfig(
                resolution = TargetResolution.ORIGINAL,
                rf = 21,
                speed = EncoderSpeed.VERYFAST,
                engine = CompressionEngine.HARDWARE_MEDIACODEC,
                audioMode = AudioMode.COPY,
                outputMode = OutputMode.FREEFORM_CROP,
                cropForceReencode = false,
                autoCrop = false,
                trimStartMs = 0L,
                trimEndMs = null,
                allowUpscale = false
            )
        }
        if (mode == OutputMode.EXTRACT_AUDIO_MP3 || mode == OutputMode.EXTRACT_AUDIO_M4A) {
            val defaultBitrate = if (video.audioBitrateKbps > 0) {
                video.audioBitrateKbps.coerceIn(64, 192)
            } else 128
            return CompressionConfig(
                outputMode = OutputMode.EXTRACT_AUDIO_MP3,
                extractAudioFormat = AudioOutputFormat.MP3,
                extractAudioBitrateKbps = defaultBitrate,
                audioMode = AudioMode.COPY,
                trimStartMs = 0L,
                trimEndMs = null,
                allowUpscale = false
            )
        }
        if (mode == OutputMode.LOSSLESS_TRIM) {
            return CompressionConfig(
                outputMode = OutputMode.LOSSLESS_TRIM,
                trimForceReencode = false,
                resolution = TargetResolution.ORIGINAL,
                rf = 18,
                speed = EncoderSpeed.VERYFAST,
                audioMode = AudioMode.COPY,
                trimStartMs = 0L,
                trimEndMs = null,
                allowUpscale = false
            )
        }
        if (mode == OutputMode.MERGE_VIDEOS) {
            return CompressionConfig(
                outputMode = OutputMode.MERGE_VIDEOS,
                resolution = TargetResolution.ORIGINAL,
                rf = 18,
                speed = EncoderSpeed.VERYFAST,
                audioMode = AudioMode.COPY,
                mergeForceReencode = false,
                mergeMutedClipIndices = emptySet(),
                trimStartMs = 0L,
                trimEndMs = null,
                allowUpscale = false
            )
        }
        if (mode == OutputMode.AUDIO_TRACK_EDIT) {
            return CompressionConfig(
                outputMode = OutputMode.AUDIO_TRACK_EDIT,
                resolution = TargetResolution.ORIGINAL,
                rf = 18,
                speed = EncoderSpeed.VERYFAST,
                audioMode = AudioMode.COPY,
                customAudioMode = CustomAudioTrackMode.REPLACE,
                customAudioReplace = true,
                trimStartMs = 0L,
                trimEndMs = null,
                allowUpscale = false
            )
        }
        return CompressionConfig(
            resolution = recommendedResolution(video),
            rf = recommendedRf(video),
            speed = defaultSpeed,
            audioMode = if (mode == OutputMode.COMPRESS_VIDEO) recommendedAudioMode(video) else AudioMode.COPY,
            outputMode = mode,
            trimStartMs = 0L,
            trimEndMs = null,
            allowUpscale = false
        )
    }

    /**
     * Item #5: Recommends audio bitrate one tier below source during video compression,
     * never degrading already low-bitrate audio (< 80 kbps -> COPY).
     */
    fun recommendedAudioMode(video: VideoInfo): AudioMode {
        val srcKbps = video.audioBitrateKbps
        return when {
            srcKbps >= 180 -> AudioMode.AAC_128
            srcKbps in 110..179 -> AudioMode.AAC_96
            srcKbps in 80..109 -> AudioMode.AAC_64
            else -> AudioMode.COPY
        }
    }

    /**
     * Item #5: Audio bitrates strictly higher than source cannot restore lost quality;
     * allow COPY/MUTE and bitrates <= source + small tolerance.
     */
    fun isAudioBitrateAllowed(mode: AudioMode, sourceKbps: Int): Boolean {
        val target = mode.bitrateKbps ?: return true // COPY
        if (target == 0) return true // MUTE
        return target <= sourceKbps.coerceAtLeast(48) + 12
    }

    /**
     * Item #9: Dynamic framerate choices based on source video FPS (never offers upsampling FPS).
     */
    fun availableFramerates(video: VideoInfo): List<TargetFramerate> {
        val srcFps = video.fps
        return buildList {
            add(TargetFramerate.VFR_ORIGINAL)
            if (srcFps >= 80f) add(TargetFramerate.FPS_60)
            if (srcFps >= 40f) add(TargetFramerate.FPS_30)
            if (srcFps >= 27f) add(TargetFramerate.FPS_24)
        }
    }

    /**
     * Item #12: Sample rates strictly above source sample rate add zero quality.
     */
    fun isSampleRateAllowed(rate: AudioSampleRate, sourceHz: Int): Boolean {
        val hz = rate.hz ?: return true
        return hz <= sourceHz.coerceAtLeast(22050) + 500
    }

    /**
     * Item #3: Adjusts resolution cleanly when a new video is picked so a lower-resolution video
     * (e.g. 240p or 720p) NEVER starts with a higher resolution (e.g. 1080p) selected.
     */
    fun clampResolutionForSource(current: CompressionConfig, video: VideoInfo): CompressionConfig {
        val choices = availableResolutions(video)
        val allowed = choices.map { it.resolution }.toSet()
        val chosenChoice = choices.firstOrNull { it.resolution == current.resolution }
        val exceedsSource = current.resolution.shortSidePx != null &&
            current.resolution.shortSidePx > video.shortSide + 20
        return when {
            exceedsSource || current.resolution !in allowed || chosenChoice?.state == ResolutionTierState.UPSCALE_WARN -> {
                val opt = choices.lastOrNull { it.state == ResolutionTierState.OPTIMAL }?.resolution
                    ?: TargetResolution.ORIGINAL
                current.copy(resolution = opt, allowUpscale = false)
            }
            else -> current.copy(allowUpscale = false)
        }
    }

    fun isLikelyAlreadyCompressed(video: VideoInfo): Boolean {
        val bps = video.bitrateBps
        if (bps <= 0L) return false
        val threshold = when {
            video.shortSide >= 1080 -> 2_200_000L
            video.shortSide >= 720 -> 1_100_000L
            else -> 650_000L
        }
        return bps < threshold
    }

    /**
     * Merges, clamps, and sorts cut intervals inside [0, totalMs].
     * Falls back to [fallbackStartMs, fallbackEndMs] when cutRanges is empty.
     */
    fun normalizeCutRanges(
        totalMs: Long,
        cutRanges: List<CutRange>,
        fallbackStartMs: Long = 0L,
        fallbackEndMs: Long? = null
    ): List<CutRange> {
        val safeTotal = totalMs.coerceAtLeast(1000L)
        val raw = if (cutRanges.isNotEmpty()) {
            cutRanges
        } else if (fallbackStartMs > 300L && fallbackEndMs != null && fallbackEndMs < safeTotal - 300L && fallbackEndMs > fallbackStartMs + 300L) {
            listOf(CutRange(fallbackStartMs, fallbackEndMs))
        } else {
            emptyList()
        }
        if (raw.isEmpty()) return emptyList()
        val sorted = raw
            .map { CutRange(it.startMs.coerceIn(0L, safeTotal), it.endMs.coerceIn(0L, safeTotal)) }
            .filter { it.endMs - it.startMs >= 300L }
            .sortedBy { it.startMs }
        if (sorted.isEmpty()) return emptyList()
        val merged = mutableListOf<CutRange>()
        for (r in sorted) {
            val prev = merged.lastOrNull()
            if (prev != null && r.startMs <= prev.endMs + 100L) {
                merged[merged.lastIndex] = CutRange(prev.startMs, max(prev.endMs, r.endMs))
            } else {
                merged.add(r)
            }
        }
        return merged
    }

    /**
     * Computes kept [startMs, endMs] intervals after removing normalized cut ranges.
     */
    fun computeKeptSegments(totalMs: Long, cuts: List<CutRange>): List<Pair<Long, Long>> {
        val safeTotal = totalMs.coerceAtLeast(1000L)
        val normalized = normalizeCutRanges(safeTotal, cuts)
        if (normalized.isEmpty()) return listOf(0L to safeTotal)
        val kept = mutableListOf<Pair<Long, Long>>()
        var cursor = 0L
        for (cut in normalized) {
            if (cut.startMs - cursor >= 250L) {
                kept.add(cursor to cut.startMs)
            }
            cursor = max(cursor, cut.endMs)
        }
        if (safeTotal - cursor >= 250L) {
            kept.add(cursor to safeTotal)
        }
        return kept.ifEmpty { listOf(0L to safeTotal) }
    }

    fun effectiveDurationSec(
        durationMs: Long,
        trimStartMs: Long,
        trimEndMs: Long?,
        speedMultiplier: Float = 1f,
        cutMiddle: Boolean = false,
        cutRanges: List<CutRange> = emptyList()
    ): Float {
        val totalMs = durationMs.coerceAtLeast(1000L)
        val rawSec = if (cutMiddle) {
            val normCuts = normalizeCutRanges(totalMs, cutRanges, trimStartMs, trimEndMs)
            if (normCuts.isNotEmpty()) {
                val keptMs = computeKeptSegments(totalMs, normCuts).sumOf { (s, e) -> (e - s).coerceAtLeast(0L) }
                (keptMs / 1000f).coerceAtLeast(1f)
            } else {
                totalMs / 1000f
            }
        } else {
            val start = trimStartMs.coerceIn(0L, totalMs - 1000L)
            val end = (trimEndMs ?: totalMs).coerceIn(start + 1000L, totalMs)
            ((end - start) / 1000f).coerceAtLeast(1f)
        }
        val safeSpeed = speedMultiplier.coerceIn(0.5f, 4f)
        return (rawSec / safeSpeed).coerceAtLeast(0.5f)
    }

    fun canLosslessConcatMerge(videos: List<VideoInfo>, config: CompressionConfig): Boolean {
        if (videos.size < 2) return false
        if (config.outputMode != OutputMode.MERGE_VIDEOS) return false
        if (config.mergeLayout != MergeLayout.SEQUENTIAL) return false
        if (config.mergeCrossfadeSec > 0.05f) return false
        if (config.mergeForceReencode) return false
        if (config.mergeMutedClipIndices.isNotEmpty()) return false
        if (config.mergeClipVolumes.values.any { abs(it - 1f) > 0.03f }) return false
        val first = videos.first()
        val baseCodec = normalizeCodecFamily(first.videoCodec)
        val baseHasAudio = first.audioTrackCount > 0
        return videos.all { v ->
            normalizeCodecFamily(v.videoCodec) == baseCodec &&
                v.width == first.width &&
                v.height == first.height &&
                (v.audioTrackCount > 0) == baseHasAudio
        }
    }

    private fun normalizeCodecFamily(codec: String): String {
        val c = codec.lowercase(java.util.Locale.US)
        return when {
            c.contains("264") || c.contains("avc") -> "h264"
            c.contains("265") || c.contains("hevc") || c.contains("hvc") || c.contains("hev") -> "h265"
            c.contains("av1") || c.contains("av01") -> "av1"
            c.contains("vp9") -> "vp9"
            else -> c
        }
    }

    fun computeProportionalCropVideoKbps(
        video: VideoInfo,
        config: CompressionConfig,
        forHardwareMediaCodec: Boolean = false
    ): Int {
        val rawTotalBps = if (video.bitrateBps > 0L) {
            video.bitrateBps
        } else {
            ((video.sizeBytes * 8f) / video.durationSec.coerceAtLeast(1f)).toLong()
        }
        val audioBps = (video.audioBitrateKbps.coerceAtLeast(0) * 1000L)
        val srcVideoBps = (rawTotalBps - audioBps)
            .coerceAtLeast((rawTotalBps * 0.80f).toLong())
            .coerceAtLeast(250_000L)
        val area = if (config.freeformCrop.isActive) {
            (config.freeformCrop.widthFraction * config.freeformCrop.heightFraction).coerceIn(0.15f, 1f)
        } else {
            1f
        }
        val areaFactor = area.toDouble().pow(0.95)
        val hwComp = if (forHardwareMediaCodec) 0.76 else 1.0
        val hardCap = (srcVideoBps * area.toDouble().coerceAtMost(0.98)).toLong()
        val scaledBps = (srcVideoBps * areaFactor * hwComp).toLong()
            .coerceAtMost(hardCap)
            .coerceIn(220_000L, 18_000_000L)
        return (scaledBps / 1000L).toInt()
    }

    fun canUseHardwareCrop(config: CompressionConfig, video: VideoInfo? = null): Boolean {
        if (config.outputMode != OutputMode.FREEFORM_CROP) return false
        if (config.cropForceReencode) return false
        if (config.engine != CompressionEngine.HARDWARE_MEDIACODEC) return false
        if (config.container != OutputContainer.MP4) return false
        if (!config.freeformCrop.isActive) return false
        val hasSubtitleBurnOrCopy = config.subtitleMode == SubtitleMode.BURN_SRT ||
            (config.subtitleMode == SubtitleMode.COPY && (video?.subtitleTrackCount ?: 0) > 0)
        return config.denoise == DenoiseLevel.OFF &&
            !config.sharpen &&
            !config.deinterlace &&
            !config.grayscale &&
            !config.hdrToSdr &&
            config.rotation == VideoRotation.R0 &&
            !config.flipHorizontal &&
            !config.flipVertical &&
            !config.vignette &&
            config.fadeInOutSec <= 0.05f &&
            config.colorPreset == ColorFilterPreset.NONE &&
            !config.stabilizeVideo &&
            !config.blurBox.enabled &&
            !config.blurBackgroundFit &&
            !config.cutMiddle &&
            !config.audioDenoise &&
            !config.audioMono &&
            !config.audioNormalize &&
            config.audioSampleRate == AudioSampleRate.AUTO &&
            config.audioTrackIndex == 0 &&
            abs(config.speedMultiplier - 1f) < 0.02f &&
            abs(config.brightness) <= 0.02f &&
            abs(config.contrast - 1f) <= 0.02f &&
            abs(config.saturation - 1f) <= 0.02f &&
            config.watermarkText.isBlank() &&
            config.watermarkImageUriString.isNullOrBlank() &&
            config.customAudioUriString.isNullOrBlank() &&
            !hasSubtitleBurnOrCopy &&
            !config.stripMetadata
    }

    fun estimateMerge(videos: List<VideoInfo>, config: CompressionConfig): CompressionEstimate {
        if (videos.isEmpty()) return estimate(VideoInfo(displayName = "empty.mp4", sizeBytes = 1024L, durationMs = 1000L, width = 1280, height = 720, fps = 30f, videoCodec = "h264", bitrateBps = 1_000_000L), config)
        if (videos.size == 1) return estimate(videos.first(), config)
        val totalBytes = videos.sumOf { it.sizeBytes }.coerceAtLeast(1024L)
        val totalMb = totalBytes / (1024f * 1024f)
        val totalDurMs = if (config.mergeLayout == MergeLayout.SIDE_BY_SIDE || config.mergeLayout == MergeLayout.TOP_BOTTOM) {
            videos.maxOf { it.durationMs.coerceAtLeast(1000L) }
        } else {
            val sumMs = videos.sumOf { it.durationMs.coerceAtLeast(1000L) }
            val xfadeSubtract = if (config.mergeCrossfadeSec > 0.05f) ((videos.size - 1) * config.mergeCrossfadeSec * 1000f).toLong() else 0L
            (sumMs - xfadeSubtract).coerceAtLeast(1000L)
        }
        val first = videos.first()
        if (canLosslessConcatMerge(videos, config)) {
            return CompressionEstimate(
                effectiveSourceMb = totalMb,
                effectiveDurationSec = totalDurMs / 1000f,
                estimatedOutputMb = totalMb,
                savingsPercent = 0,
                estimatedSpeedFps = 950,
                estimatedTimeSec = 2,
                targetVideoBitrateKbps = (first.bitrateBps / 1000L).toInt().coerceAtLeast(500),
                estimatedVmaf = 100f
            )
        }
        val effectiveCfg = if (!config.mergeForceReencode) {
            config.copy(outputMode = OutputMode.COMPRESS_VIDEO, resolution = TargetResolution.ORIGINAL, rf = 18, speed = EncoderSpeed.VERYFAST)
        } else {
            config.copy(outputMode = OutputMode.COMPRESS_VIDEO)
        }
        return estimate(first.copy(sizeBytes = totalBytes, durationMs = totalDurMs), effectiveCfg)
    }

    fun estimate(video: VideoInfo, config: CompressionConfig): CompressionEstimate {
        val totalSec = video.durationSec.coerceAtLeast(1f)
        val applySpeed = config.outputMode == OutputMode.COMPRESS_VIDEO ||
            config.outputMode == OutputMode.EXTRACT_AUDIO_MP3 ||
            config.outputMode == OutputMode.EXTRACT_AUDIO_M4A
        val effSec = effectiveDurationSec(
            video.durationMs,
            config.trimStartMs,
            config.trimEndMs,
            if (applySpeed) config.speedMultiplier else 1f,
            cutMiddle = config.cutMiddle,
            cutRanges = config.cutRanges
        )
        val rawTrimSec = effectiveDurationSec(
            video.durationMs,
            config.trimStartMs,
            config.trimEndMs,
            1f,
            cutMiddle = config.cutMiddle,
            cutRanges = config.cutRanges
        )
        val trimFraction = (rawTrimSec / totalSec).coerceIn(0.02f, 1f)
        val effOrigMb = (video.sizeMb * trimFraction).coerceAtLeast(0.5f)

        when (config.outputMode) {
            OutputMode.LOSSLESS_TRIM -> {
                if (!config.trimForceReencode) {
                    val outMb = effOrigMb.coerceAtLeast(0.2f)
                    return CompressionEstimate(
                        effectiveSourceMb = effOrigMb,
                        effectiveDurationSec = effSec,
                        estimatedOutputMb = outMb,
                        savingsPercent = if (video.sizeMb > 0f) ((1f - outMb / video.sizeMb) * 100f).roundToInt().coerceIn(0, 99) else 0,
                        estimatedSpeedFps = 900,
                        estimatedTimeSec = if (config.cutMiddle) 3 else 2,
                        targetVideoBitrateKbps = (video.bitrateBps / 1000L).toInt().coerceAtLeast(500),
                        estimatedVmaf = 100f
                    )
                }
            }
            OutputMode.LOSSLESS_REMUX -> {
                return CompressionEstimate(
                    effectiveSourceMb = effOrigMb,
                    effectiveDurationSec = effSec,
                    estimatedOutputMb = effOrigMb,
                    savingsPercent = 0,
                    estimatedSpeedFps = 900,
                    estimatedTimeSec = 2,
                    targetVideoBitrateKbps = (video.bitrateBps / 1000L).toInt().coerceAtLeast(500),
                    estimatedVmaf = 100f
                )
            }
            OutputMode.EXTRACT_SUBTITLES -> {
                return CompressionEstimate(
                    effectiveSourceMb = effOrigMb,
                    effectiveDurationSec = effSec,
                    estimatedOutputMb = 0.05f,
                    savingsPercent = 99,
                    estimatedSpeedFps = 999,
                    estimatedTimeSec = 1,
                    targetVideoBitrateKbps = 0,
                    estimatedVmaf = 100f
                )
            }
            OutputMode.EXTRACT_AUDIO_MP3, OutputMode.EXTRACT_AUDIO_M4A -> {
                val fmt = config.extractAudioFormat
                val losslessCopy = config.extractAudioLosslessCopy && fmt == AudioOutputFormat.M4A &&
                    !config.audioMono && !config.audioDenoise && !config.audioNormalize &&
                    abs(config.speedMultiplier - 1f) < 0.02f && abs(config.extractAudioBoostDb) < 0.1f
                val effKbps = when {
                    fmt.lossless -> 1411
                    losslessCopy -> video.audioBitrateKbps.coerceIn(64, 320)
                    config.audioMono -> config.extractAudioBitrateKbps.coerceIn(16, 192)
                    else -> config.extractAudioBitrateKbps.coerceIn(16, 320)
                }
                val outMb = ((effKbps * effSec) / 8192f).coerceAtLeast(0.05f)
                val sav = ((1f - outMb / effOrigMb) * 100f).roundToInt().coerceIn(0, 99)
                return CompressionEstimate(
                    effectiveSourceMb = effOrigMb,
                    effectiveDurationSec = effSec,
                    estimatedOutputMb = outMb,
                    savingsPercent = sav,
                    estimatedSpeedFps = 400,
                    estimatedTimeSec = if (losslessCopy) 2 else (effSec * 0.05f).roundToInt().coerceAtLeast(2),
                    targetVideoBitrateKbps = effKbps,
                    estimatedVmaf = 99f
                )
            }
            OutputMode.EXPORT_GIF, OutputMode.EXPORT_WEBP -> {
                val factor = if (config.outputMode == OutputMode.EXPORT_GIF) 0.55f else 0.30f
                val outMb = (effSec * factor).coerceIn(0.2f, effOrigMb)
                val sav = ((1f - outMb / effOrigMb) * 100f).roundToInt().coerceIn(0, 95)
                return CompressionEstimate(
                    effectiveSourceMb = effOrigMb,
                    effectiveDurationSec = effSec,
                    estimatedOutputMb = outMb,
                    savingsPercent = sav,
                    estimatedSpeedFps = 25,
                    estimatedTimeSec = (effSec * 0.6f).roundToInt().coerceAtLeast(3),
                    targetVideoBitrateKbps = 800,
                    estimatedVmaf = 85f
                )
            }
            OutputMode.FREEFORM_CROP -> {
                if (!config.cropForceReencode) {
                    val fc = config.freeformCrop
                    val area = if (fc.isActive) (fc.widthFraction * fc.heightFraction).coerceIn(0.15f, 1f) else 1f
                    val targetVideoKbps = computeProportionalCropVideoKbps(video, config)
                    val outMb = (effOrigMb * area * 0.96f).coerceIn(0.15f, (effOrigMb * 0.98f).coerceAtLeast(0.15f))
                    val sav = ((1f - outMb / effOrigMb) * 100f).roundToInt().coerceIn(0, 95)
                    return CompressionEstimate(
                        effectiveSourceMb = effOrigMb,
                        effectiveDurationSec = effSec,
                        estimatedOutputMb = outMb,
                        savingsPercent = sav,
                        estimatedSpeedFps = if (canUseHardwareCrop(config, video)) 160 else 42,
                        estimatedTimeSec = (effSec / if (canUseHardwareCrop(config, video)) 5f else 1.4f).roundToInt().coerceAtLeast(2),
                        targetVideoBitrateKbps = targetVideoKbps,
                        estimatedVmaf = 98f
                    )
                }
            }
            OutputMode.AUDIO_TRACK_EDIT -> {
                val origAudioMb = (video.audioBitrateKbps.coerceAtLeast(64) * effSec) / 8192f
                val extraMb = when {
                    config.audioMode == AudioMode.MUTE -> -origAudioMb
                    config.customAudioUriString.isNullOrBlank() -> 0f
                    config.customAudioMode == CustomAudioTrackMode.DUAL_TRACK -> (128f * effSec) / 8192f
                    else -> ((128f - video.audioBitrateKbps.coerceAtLeast(64)) * effSec) / 8192f
                }
                val outMb = (effOrigMb + extraMb).coerceAtLeast(0.2f)
                val sav = if (outMb < effOrigMb && effOrigMb > 0f) ((1f - outMb / effOrigMb) * 100f).roundToInt().coerceIn(0, 95) else 0
                return CompressionEstimate(
                    effectiveSourceMb = effOrigMb,
                    effectiveDurationSec = effSec,
                    estimatedOutputMb = outMb,
                    savingsPercent = sav,
                    estimatedSpeedFps = 800,
                    estimatedTimeSec = 2,
                    targetVideoBitrateKbps = (video.bitrateBps / 1000L).toInt().coerceAtLeast(500),
                    estimatedVmaf = 100f
                )
            }
            OutputMode.COMPRESS_VIDEO, OutputMode.MERGE_VIDEOS -> Unit
        }

        val targetShort = effectiveTargetShortSide(config)
        val effectiveTargetFps = config.framerate.fps?.toFloat()?.coerceAtMost(video.fps.coerceAtLeast(1f))
            ?: video.fps.coerceIn(15f, 60f)

        val srcW = video.width.coerceAtLeast(16).toFloat()
        val srcH = video.height.coerceAtLeast(16).toFloat()
        val srcFps = video.fps.coerceIn(15f, 120f)

        // Include exact freeform or aspect crop area so cropped estimates reflect remaining pixels.
        val cropArea = if (config.freeformCrop.isActive) {
            (config.freeformCrop.widthFraction * config.freeformCrop.heightFraction).coerceIn(0.15f, 1f)
        } else if (config.aspectCrop != AspectCropPreset.NONE && config.aspectCrop.ratio != null && !config.blurBackgroundFit) {
            val srcRatio = srcW / srcH
            val tgtRatio = config.aspectCrop.ratio
            if (srcRatio > tgtRatio) (tgtRatio / srcRatio).coerceIn(0.25f, 1f)
            else (srcRatio / tgtRatio).coerceIn(0.25f, 1f)
        } else {
            1f
        }

        // Original and selecting the source's own native resolution tier (within 16px) produce identical scale = 1.0f.
        val scaleLin = when {
            targetShort == null -> 1.0f
            !config.allowUpscale && video.shortSide <= targetShort + 16 -> 1.0f
            video.shortSide < targetShort && config.allowUpscale -> (targetShort.toFloat() / video.shortSide.toFloat()).coerceIn(1f, 2.5f)
            else -> (targetShort.toFloat() / video.shortSide.toFloat()).coerceIn(0.2f, 1f)
        }
        val outW = srcW * scaleLin
        val outH = srcH * scaleLin
        val outPixelsPerSec = (outW * outH * cropArea * effectiveTargetFps).coerceAtLeast(100_000f)
        val srcPixelsPerSec = (srcW * srcH * srcFps).coerceAtLeast(100_000f)

        val codecFactor = when (config.codec) {
            VideoCodec.H264 -> 1.0f
            VideoCodec.H265 -> 0.72f
            VideoCodec.AV1 -> 0.60f
        }

        val denoiseFactor = when (config.denoise.filterArgs) {
            null -> 1.0f
            else -> 0.90f
        }

        val efficiencyFactor = if (config.engine == CompressionEngine.HARDWARE_MEDIACODEC && !config.allowUpscale) {
            1.12f
        } else {
            when (config.speed) {
                EncoderSpeed.VERYFAST -> 1.08f
                EncoderSpeed.FAST -> 1.00f
                EncoderSpeed.MEDIUM -> 0.94f
                EncoderSpeed.SLOW -> 0.88f
            }
        }

        val rfScale = 0.885f.pow(config.rf - 23)

        val audioKbps = when {
            config.audioMode == AudioMode.MUTE -> 0
            config.audioMode == AudioMode.COPY -> video.audioBitrateKbps.coerceIn(48, 320)
            config.audioMono -> ((config.audioMode.bitrateKbps ?: 128) / 2).coerceAtLeast(48)
            else -> config.audioMode.bitrateKbps ?: 128
        }
        val audioMb = (audioKbps * effSec) / 8192f

        val estOutMb: Float
        val targetVideoBitrateKbps: Int

        if (config.preset == CompressionPreset.TARGET_SIZE) {
            val clampedTargetMb = config.targetSizeMb.toFloat().coerceIn(1f, max(1f, effOrigMb * 0.95f))
            estOutMb = clampedTargetMb
            val totalKbps = ((clampedTargetMb * 8192f) / effSec).roundToInt()
            targetVideoBitrateKbps = (totalKbps - audioKbps).coerceAtLeast(180)
        } else {
            val rawTotalBps = if (video.bitrateBps > 0L) {
                video.bitrateBps.toFloat()
            } else {
                ((effOrigMb * 8f * 1024f * 1024f) / effSec.coerceAtLeast(1f))
            }
            val srcVideoBps = (rawTotalBps - video.audioBitrateKbps.coerceAtLeast(0) * 1000f)
                .coerceAtLeast(rawTotalBps * 0.78f)
                .coerceAtLeast(180_000f)
            val sourceBpp = (srcVideoBps / srcPixelsPerSec).coerceIn(0.01f, 0.6f)
            val baseBpp23 = when {
                sourceBpp >= 0.14f -> 0.095f
                sourceBpp >= 0.05f -> 0.055f + ((sourceBpp - 0.05f) / 0.09f) * 0.040f
                else -> (sourceBpp * 0.94f).coerceAtLeast(0.025f)
            }
            val sourceCodecMult = if (video.videoCodec.contains("hevc", true) ||
                video.videoCodec.contains("265", true) ||
                video.videoCodec.contains("av1", true)
            ) 1.18f else 1.0f

            val estVideoBps = (outPixelsPerSec * baseBpp23 * sourceCodecMult *
                rfScale * codecFactor * efficiencyFactor * denoiseFactor)
                .let { raw ->
                    if (config.allowUpscale && (targetShort ?: 0) > video.shortSide + 16) raw
                    else raw.coerceAtMost(srcVideoBps * cropArea * 1.05f)
                }
                .coerceAtLeast(140_000f)

            val rawVideoMb = (estVideoBps * effSec) / (8f * 1024f * 1024f)
            val overheadMb = (rawVideoMb + audioMb) * 0.02f
            val maxCap = if (config.allowUpscale && (targetShort ?: 0) > video.shortSide + 16) {
                effOrigMb * 2.5f
            } else {
                max(0.4f, effOrigMb * 0.98f)
            }
            estOutMb = (rawVideoMb + audioMb + overheadMb).coerceIn(0.25f, maxCap)
            targetVideoBitrateKbps = (estVideoBps / 1000f).roundToInt().coerceAtLeast(180)
        }

        val savingsPct = if (estOutMb >= effOrigMb) {
            0
        } else {
            ((1f - (estOutMb / effOrigMb)) * 100f).roundToInt().coerceIn(0, 96)
        }

        val outShort = when {
            targetShort == null -> video.shortSide
            config.allowUpscale -> targetShort
            else -> min(video.shortSide, targetShort)
        }
        val estFpsSpeed = if (config.engine == CompressionEngine.HARDWARE_MEDIACODEC && !config.allowUpscale) {
            val baseHw = when {
                outShort <= 480 -> 210
                outShort <= 720 -> 175
                outShort <= 1080 -> 140
                else -> 90
            }
            if (config.codec == VideoCodec.AV1) (baseHw * 0.78f).roundToInt() else baseHw
        } else {
            val baseSw = when (config.codec) {
                VideoCodec.H264 -> 34
                VideoCodec.H265 -> 12
                VideoCodec.AV1 -> 8
            }
            val resSpeedMult = when {
                outShort <= 480 -> 1.85f
                outShort <= 720 -> 1.40f
                outShort <= 1080 -> 1.00f
                else -> 0.45f
            }
            val presetMult = when (config.speed) {
                EncoderSpeed.VERYFAST -> 1.45f
                EncoderSpeed.FAST -> 1.00f
                EncoderSpeed.MEDIUM -> 0.72f
                EncoderSpeed.SLOW -> 0.45f
            }
            (baseSw * resSpeedMult * presetMult).roundToInt().coerceAtLeast(3)
        }

        val totalFrames = max(30f, effSec * effectiveTargetFps)
        val estTimeSec = (totalFrames / estFpsSpeed.coerceAtLeast(1)).roundToInt().coerceAtLeast(2)

        val vmaf = if (config.preset == CompressionPreset.TARGET_SIZE) {
            val ratio = (estOutMb / effOrigMb).coerceIn(0.05f, 1f)
            (84f + ratio * 22f - if (config.engine == CompressionEngine.HARDWARE_MEDIACODEC) 2.2f else 0f)
                .coerceIn(74f, 98.5f)
        } else {
            (97.6f - (config.rf - 18) * 0.85f -
                (if (config.engine == CompressionEngine.HARDWARE_MEDIACODEC) 1.8f else 0f) +
                (if (config.codec == VideoCodec.H265) 0.6f else if (config.codec == VideoCodec.AV1) 0.9f else 0f))
                .coerceIn(80f, 99.2f)
        }

        return CompressionEstimate(
            effectiveSourceMb = effOrigMb,
            effectiveDurationSec = effSec,
            estimatedOutputMb = estOutMb,
            savingsPercent = savingsPct,
            estimatedSpeedFps = estFpsSpeed,
            estimatedTimeSec = estTimeSec,
            targetVideoBitrateKbps = targetVideoBitrateKbps,
            estimatedVmaf = vmaf
        )
    }

    fun buildScaleFilter(video: VideoInfo, targetResolution: TargetResolution): String? =
        buildScaleFilter(video, targetResolution, allowUpscale = false)

    fun buildScaleFilter(
        video: VideoInfo,
        targetResolution: TargetResolution,
        allowUpscale: Boolean = false,
        customShortSide: Int? = null
    ): String? {
        val targetShort = customShortSide?.coerceIn(144, 2160) ?: targetResolution.shortSidePx ?: return null
        if (!allowUpscale && video.shortSide <= targetShort + 16) return null
        return if (allowUpscale && video.shortSide < targetShort) {
            if (video.width >= video.height) {
                "scale=-2:$targetShort:flags=lanczos"
            } else {
                "scale=$targetShort:-2:flags=lanczos"
            }
        } else {
            if (video.width >= video.height) {
                "scale=-2:'min(ih,$targetShort)'"
            } else {
                "scale='min(iw,$targetShort)':-2"
            }
        }
    }

    fun buildAtempoChain(speedMultiplier: Float): List<String> {
        var rem = speedMultiplier.coerceIn(0.5f, 4f)
        if (abs(rem - 1f) < 0.02f) return emptyList()
        val filters = mutableListOf<String>()
        while (rem > 2.0f + 1e-4f) {
            filters.add("atempo=2.0")
            rem /= 2.0f
        }
        while (rem < 0.5f - 1e-4f) {
            filters.add("atempo=0.5")
            rem /= 0.5f
        }
        filters.add(String.format(java.util.Locale.US, "atempo=%.3f", rem))
        return filters
    }

    private fun audioCompatibleWithContainer(audioCodec: String, container: OutputContainer): Boolean {
        val c = audioCodec.lowercase(java.util.Locale.US)
        if (c.isBlank()) return true
        return when (container) {
            OutputContainer.MKV -> true
            OutputContainer.MP4, OutputContainer.MOV -> c in setOf("aac", "mp3", "alac", "mp4a", "pcm_s16le") || c.startsWith("aac")
            OutputContainer.WEBM -> c in setOf("opus", "libopus", "vorbis", "libvorbis")
        }
    }

    private fun computeOutputDimsForFit(video: VideoInfo, config: CompressionConfig): Pair<Int, Int> {
        val ratio = config.aspectCrop.ratio ?: (video.width.toFloat() / video.height.coerceAtLeast(1))
        val targetShort = (effectiveTargetShortSide(config) ?: video.shortSide).coerceIn(144, 2160)
        val rawW: Int
        val rawH: Int
        if (ratio >= 1f) {
            rawH = targetShort
            rawW = (targetShort * ratio).roundToInt()
        } else {
            rawW = targetShort
            rawH = (targetShort / ratio).roundToInt()
        }
        return ((rawW / 2) * 2).coerceAtLeast(16) to ((rawH / 2) * 2).coerceAtLeast(16)
    }

    fun buildVideoFilterChain(
        video: VideoInfo,
        config: CompressionConfig,
        detectedCrop: String? = null,
        includeAspectCrop: Boolean = true,
        vidstabTransformPath: String? = null,
        effectiveDurationSec: Float? = null
    ): List<String> {
        val vf = mutableListOf<String>()

        if (!vidstabTransformPath.isNullOrBlank()) {
            if (vidstabTransformPath == "DESHAKE_FALLBACK") {
                vf.add("deshake=rx=16:ry=16:edge=mirror")
            } else {
                val escaped = vidstabTransformPath.replace("'", "\\'")
                vf.add("vidstabtransform=input='$escaped':smoothing=12:optzoom=1,unsharp=5:5:0.4:3:3:0.0")
            }
        }

        if (config.deinterlace) {
            vf.add("yadif=0:-1:0")
        }

        if (config.freeformCrop.isActive) {
            val l = config.freeformCrop.left.coerceIn(0f, 0.85f)
            val t = config.freeformCrop.top.coerceIn(0f, 0.85f)
            val w = config.freeformCrop.widthFraction.coerceIn(0.10f, 1f - l)
            val h = config.freeformCrop.heightFraction.coerceIn(0.10f, 1f - t)
            vf.add(
                String.format(
                    java.util.Locale.US,
                    "crop=w='max(16,trunc(iw*%.4f/2)*2)':h='max(16,trunc(ih*%.4f/2)*2)':x='trunc(iw*%.4f)':y='trunc(ih*%.4f)'",
                    w, h, l, t
                )
            )
        } else if (includeAspectCrop && config.aspectCrop != AspectCropPreset.NONE && config.aspectCrop.ratio != null && !config.blurBackgroundFit) {
            val r = config.aspectCrop.ratio
            val expr = String.format(
                java.util.Locale.US,
                "crop='trunc(min(iw\\,ih*%.4f)/2)*2':'trunc(min(ih\\,iw/%.4f)/2)*2'",
                r,
                r
            )
            vf.add(expr)
        } else if (config.autoCrop && !detectedCrop.isNullOrBlank() && !config.blurBackgroundFit) {
            vf.add(detectedCrop)
        }

        when (config.rotation) {
            VideoRotation.R0 -> Unit
            VideoRotation.R90 -> vf.add("transpose=1")
            VideoRotation.R180 -> {
                vf.add("transpose=1")
                vf.add("transpose=1")
            }
            VideoRotation.R270 -> vf.add("transpose=2")
        }
        if (config.flipHorizontal) {
            vf.add("hflip")
        }
        if (config.flipVertical) {
            vf.add("vflip")
        }

        config.denoise.filterArgs?.let { vf.add(it) }

        val rotatedVideo = if (config.rotation == VideoRotation.R90 || config.rotation == VideoRotation.R270) {
            video.copy(width = video.height, height = video.width)
        } else {
            video
        }
        if (!config.blurBackgroundFit || config.aspectCrop == AspectCropPreset.NONE) {
            buildScaleFilter(rotatedVideo, config.resolution, config.allowUpscale, config.customResolutionShortSide)?.let { vf.add(it) }
        }

        if (config.sharpen) {
            vf.add("unsharp=5:5:0.75:5:5:0.0")
        }

        when (config.colorPreset) {
            ColorFilterPreset.NONE -> Unit
            ColorFilterPreset.WARM -> vf.add("colorbalance=rs=0.08:gs=0.02:bs=-0.08")
            ColorFilterPreset.COOL -> vf.add("colorbalance=rs=-0.08:gs=0.01:bs=0.10")
            ColorFilterPreset.VINTAGE -> vf.add("colorchannelmixer=.393:.769:.189:0:.349:.686:.168:0:.272:.534:.131,eq=contrast=0.95:saturation=0.85")
            ColorFilterPreset.CINEMA -> vf.add("eq=contrast=1.10:saturation=0.88:brightness=-0.02,colorbalance=rs=-0.03:gs=0.01:bs=0.06:rh=0.06:gh=0.02:bh=-0.04")
        }

        if (abs(config.brightness) > 0.02f || abs(config.contrast - 1f) > 0.02f || abs(config.saturation - 1f) > 0.02f) {
            vf.add(
                String.format(
                    java.util.Locale.US,
                    "eq=brightness=%.2f:contrast=%.2f:saturation=%.2f",
                    config.brightness.coerceIn(-0.4f, 0.4f),
                    config.contrast.coerceIn(0.6f, 1.5f),
                    config.saturation.coerceIn(0f, 1.8f)
                )
            )
        }

        if (config.grayscale) {
            vf.add("hue=s=0")
        }

        if (config.hdrToSdr) {
            vf.add("eq=contrast=1.08:saturation=1.12,format=yuv420p")
        }

        if (config.vignette) {
            vf.add("vignette=PI/4")
        }

        if (abs(config.speedMultiplier - 1f) >= 0.02f) {
            val ptsFactor = 1f / config.speedMultiplier.coerceIn(0.5f, 4f)
            vf.add(String.format(java.util.Locale.US, "setpts=%.4f*PTS", ptsFactor))
        }

        if (config.fadeInOutSec > 0.1f) {
            val d = config.fadeInOutSec.coerceIn(0.2f, 3.0f)
            val totalOutSec = (effectiveDurationSec ?: HandBrakeCommandBuilder.effectiveDurationSec(
                video.durationMs, config.trimStartMs, config.trimEndMs, config.speedMultiplier, config.cutMiddle
            )).coerceAtLeast(d * 2.2f)
            val outStart = (totalOutSec - d).coerceAtLeast(0.1f)
            vf.add(String.format(java.util.Locale.US, "fade=t=in:st=0:d=%.2f", d))
            vf.add(String.format(java.util.Locale.US, "fade=t=out:st=%.2f:d=%.2f", outStart, d))
        }

        return vf
    }

    fun buildFfmpegArguments(
        inputPath: String,
        outputPath: String,
        video: VideoInfo,
        config: CompressionConfig,
        preview5s: Boolean = false,
        detectedCrop: String? = null,
        maxThreads: Int? = null,
        useAomForAv1: Boolean = false,
        passNumber: Int? = null,
        passLogPrefix: String? = null,
        watermarkPngPath: String? = null,
        externalSrtPath: String? = null,
        customAudioPath: String? = null,
        vidstabTransformPath: String? = null
    ): List<String> {
        val args = mutableListOf("-y")

        val totalMs = video.durationMs.coerceAtLeast(5000L)
        val normCutRanges = if (!preview5s && config.cutMiddle) {
            normalizeCutRanges(totalMs, config.cutRanges, config.trimStartMs, config.trimEndMs)
        } else {
            emptyList()
        }
        val hasCutMiddle = normCutRanges.isNotEmpty()

        if (preview5s) {
            val startSec = ((totalMs * 0.35f) / 1000f).coerceAtLeast(0f)
            val durSec = min(5f, (totalMs / 1000f))
            args.add("-ss")
            args.add(formatSecArg(startSec))
            args.add("-t")
            args.add(formatSecArg(durSec))
        } else if (!hasCutMiddle && config.outputMode != OutputMode.EXTRACT_SUBTITLES) {
            val hasStartTrim = config.trimStartMs > 0L
            val hasEndTrim = config.trimEndMs != null && config.trimEndMs < totalMs
            if (hasStartTrim || hasEndTrim) {
                val startMs = config.trimStartMs.coerceIn(0L, totalMs - 1000L)
                val endMs = (config.trimEndMs ?: totalMs).coerceIn(startMs + 1000L, totalMs)
                if (hasStartTrim) {
                    args.add("-ss")
                    args.add(formatSecArg(startMs / 1000f))
                }
                if (hasEndTrim) {
                    val clipDurSec = ((endMs - startMs) / 1000f).coerceAtLeast(1f)
                    args.add("-t")
                    args.add(formatSecArg(clipDurSec))
                }
            }
        }

        args.add("-i")
        args.add(inputPath)

        // Special Fast Output Modes (when not in 5s preview)
        if (!preview5s) {
            when (config.outputMode) {
                OutputMode.EXTRACT_SUBTITLES -> {
                    args.add("-map")
                    args.add("0:s:0")
                    args.add("-c:s")
                    args.add("srt")
                    args.add(outputPath)
                    return args
                }

                OutputMode.LOSSLESS_REMUX -> {
                    args.add("-map")
                    args.add("0:v:0")
                    args.add("-c:v")
                    args.add("copy")
                    if (config.audioMode == AudioMode.MUTE) {
                        args.add("-an")
                    } else {
                        args.add("-map")
                        args.add("0:a:${config.audioTrackIndex.coerceAtLeast(0)}?")
                        if (audioCompatibleWithContainer(video.audioCodec, config.container)) {
                            args.add("-c:a")
                            args.add("copy")
                        } else {
                            val srcKbps = video.audioBitrateKbps.coerceIn(128, 256)
                            args.add("-c:a")
                            args.add(if (config.container == OutputContainer.WEBM) "libopus" else "aac")
                            args.add("-b:a")
                            args.add("${srcKbps}k")
                        }
                    }
                    if (config.subtitleMode == SubtitleMode.COPY && config.container != OutputContainer.WEBM && video.subtitleTrackCount > 0) {
                        args.add("-map")
                        args.add("0:s?")
                        args.add("-c:s")
                        args.add(if (config.container == OutputContainer.MKV) "copy" else "mov_text")
                    }
                    if (config.stripMetadata) {
                        args.add("-map_metadata")
                        args.add("-1")
                    }
                    if (config.fastStart && (config.container == OutputContainer.MP4 || config.container == OutputContainer.MOV)) {
                        args.add("-movflags")
                        args.add("+faststart")
                    }
                    args.add(outputPath)
                    return args
                }

                OutputMode.LOSSLESS_TRIM -> {
                    if (!config.trimForceReencode && !hasCutMiddle) {
                        args.add("-map")
                        args.add("0:v:0")
                        if (config.audioMode != AudioMode.MUTE) {
                            args.add("-map")
                            args.add("0:a:${config.audioTrackIndex.coerceAtLeast(0)}?")
                        } else {
                            args.add("-an")
                        }
                        args.add("-c")
                        args.add("copy")
                        if (config.stripMetadata) {
                            args.add("-map_metadata")
                            args.add("-1")
                        }
                        args.add(outputPath)
                        return args
                    }
                    // When cutMiddle or trimForceReencode is enabled, fall through to encoding.
                }

                OutputMode.EXTRACT_AUDIO_MP3, OutputMode.EXTRACT_AUDIO_M4A -> {
                    val fmt = config.extractAudioFormat
                    val afParts = mutableListOf<String>()
                    if (config.audioDenoise) {
                        afParts.add("highpass=f=80,lowpass=f=12000,afftdn=nf=-25")
                    }
                    afParts.addAll(buildAtempoChain(config.speedMultiplier))
                    if (abs(config.extractAudioBoostDb) >= 0.5f) {
                        afParts.add(String.format(java.util.Locale.US, "volume=%.1fdB", config.extractAudioBoostDb.coerceIn(-6f, 18f)))
                    }
                    if (config.audioNormalize) {
                        afParts.add("dynaudnorm=f=150:g=15")
                    }
                    val canCopyAac = config.extractAudioLosslessCopy &&
                        fmt == AudioOutputFormat.M4A &&
                        video.audioCodec.equals("aac", ignoreCase = true) &&
                        !config.audioMono &&
                        config.audioSampleRate == AudioSampleRate.AUTO &&
                        afParts.isEmpty()

                    args.add("-vn")
                    args.add("-map")
                    args.add("0:a:${config.audioTrackIndex.coerceAtLeast(0)}")
                    if (canCopyAac) {
                        args.add("-c:a")
                        args.add("copy")
                    } else {
                        args.add("-c:a")
                        args.add(fmt.ffmpegCodec)
                        if (!fmt.lossless) {
                            val clampedBr = config.extractAudioBitrateKbps.coerceIn(16, 320)
                            args.add("-b:a")
                            args.add("${clampedBr}k")
                        }
                        if (config.audioMono) {
                            args.add("-ac")
                            args.add("1")
                        }
                        config.audioSampleRate.hz?.let { hz ->
                            args.add("-ar")
                            args.add(hz.toString())
                        }
                        if (afParts.isNotEmpty()) {
                            args.add("-af")
                            args.add(afParts.joinToString(","))
                        }
                    }
                    args.add(outputPath)
                    return args
                }

                OutputMode.EXPORT_GIF -> {
                    args.add("-vf")
                    args.add("fps=12,scale='min(iw,480)':-2:flags=lanczos,split[s0][s1];[s0]palettegen=max_colors=128[p];[s1][p]paletteuse=dither=bayer")
                    args.add("-loop")
                    args.add("0")
                    args.add(outputPath)
                    return args
                }

                OutputMode.EXPORT_WEBP -> {
                    args.add("-vf")
                    args.add("fps=14,scale='min(iw,540)':-2:flags=lanczos")
                    args.add("-c:v")
                    args.add("libwebp")
                    args.add("-lossless")
                    args.add("0")
                    args.add("-q:v")
                    args.add("68")
                    args.add("-loop")
                    args.add("0")
                    args.add("-an")
                    args.add(outputPath)
                    return args
                }

                OutputMode.AUDIO_TRACK_EDIT -> {
                    val safeTrackMode = if (config.customAudioMode == CustomAudioTrackMode.REPLACE && !config.customAudioReplace) {
                        CustomAudioTrackMode.MIX
                    } else config.customAudioMode
                    val hasExtAudio = !customAudioPath.isNullOrBlank() && config.audioMode != AudioMode.MUTE
                    if (config.audioMode == AudioMode.MUTE) {
                        args.addAll(listOf("-map", "0:v:0", "-c:v", "copy", "-an"))
                    } else if (!hasExtAudio) {
                        args.addAll(listOf("-map", "0:v:0", "-map", "0:a:${config.audioTrackIndex.coerceAtLeast(0)}?", "-c", "copy"))
                    } else {
                        args.add("-i")
                        args.add(customAudioPath!!)
                        when (safeTrackMode) {
                            CustomAudioTrackMode.REPLACE -> {
                                args.addAll(listOf("-map", "0:v:0", "-map", "1:a:0", "-c:v", "copy", "-c:a", "aac", "-b:a", "128k", "-shortest"))
                            }
                            CustomAudioTrackMode.MIX -> {
                                val ov = config.originalAudioVolume.coerceIn(0f, 1.5f)
                                val mv = config.musicAudioVolume.coerceIn(0f, 1.5f)
                                args.addAll(
                                    listOf(
                                        "-filter_complex",
                                        String.format(
                                            java.util.Locale.US,
                                            "[0:a:${config.audioTrackIndex.coerceAtLeast(0)}]volume=%.2f[a0];[1:a:0]volume=%.2f[a1];[a0][a1]amix=inputs=2:duration=first:dropout_transition=2[aout]",
                                            ov, mv
                                        ),
                                        "-map", "0:v:0", "-map", "[aout]",
                                        "-c:v", "copy", "-c:a", "aac", "-b:a", "128k"
                                    )
                                )
                            }
                            CustomAudioTrackMode.DUAL_TRACK -> {
                                val t1 = config.customAudioOriginalTitle.trim().ifBlank { "Original" }
                                val t2 = config.customAudioAddedTitle.trim().ifBlank { "Dub" }
                                args.addAll(
                                    listOf(
                                        "-map", "0:v:0",
                                        "-map", "0:a:${config.audioTrackIndex.coerceAtLeast(0)}?",
                                        "-map", "1:a:0",
                                        "-c:v", "copy",
                                        "-c:a", "aac", "-b:a", "128k",
                                        "-metadata:s:a:0", "title=$t1",
                                        "-metadata:s:a:1", "title=$t2",
                                        "-disposition:a:0", "default",
                                        "-disposition:a:1", "0",
                                        "-shortest"
                                    )
                                )
                            }
                        }
                    }
                    if (config.stripMetadata) {
                        args.addAll(listOf("-map_metadata", "-1"))
                    }
                    if (config.fastStart && (config.container == OutputContainer.MP4 || config.container == OutputContainer.MOV)) {
                        args.addAll(listOf("-movflags", "+faststart"))
                    }
                    args.add(outputPath)
                    return args
                }

                OutputMode.COMPRESS_VIDEO, OutputMode.MERGE_VIDEOS, OutputMode.FREEFORM_CROP -> Unit
            }
        }

        val effectiveAudioTrackMode = if (config.customAudioMode == CustomAudioTrackMode.REPLACE && !config.customAudioReplace) {
            CustomAudioTrackMode.MIX
        } else config.customAudioMode
        val hasWatermark = !watermarkPngPath.isNullOrBlank() && passNumber != 1
        val hasCustomAudio = !customAudioPath.isNullOrBlank() && passNumber != 1 && config.audioMode != AudioMode.MUTE
        val hasBlurBgFit = config.blurBackgroundFit && config.aspectCrop != AspectCropPreset.NONE && passNumber != 1
        val hasBlurBox = config.blurBox.enabled && passNumber != 1
        val hasSrcAudio = video.audioTrackCount > 0 && config.audioMode != AudioMode.MUTE
        val shouldMixAudio = hasCustomAudio && effectiveAudioTrackMode == CustomAudioTrackMode.MIX && hasSrcAudio
        val shouldDualTrack = hasCustomAudio && effectiveAudioTrackMode == CustomAudioTrackMode.DUAL_TRACK
        val shouldCutMiddleAudio = hasCutMiddle && hasSrcAudio && !(hasCustomAudio && effectiveAudioTrackMode == CustomAudioTrackMode.REPLACE)

        var extraInputIdx = 1
        val watermarkIdx = if (hasWatermark) {
            args.add("-i")
            args.add(watermarkPngPath!!)
            extraInputIdx++
        } else {
            -1
        }
        val srtIdx = if (!externalSrtPath.isNullOrBlank() &&
            config.subtitleMode == SubtitleMode.BURN_SRT &&
            passNumber != 1
        ) {
            args.add("-i")
            args.add(externalSrtPath!!)
            extraInputIdx++
        } else {
            -1
        }
        val customAudioIdx = if (hasCustomAudio) {
            args.add("-stream_loop")
            args.add("-1")
            args.add("-i")
            args.add(customAudioPath!!)
            extraInputIdx++
        } else {
            -1
        }

        val effDurSec = if (preview5s) 5f else effectiveDurationSec(
            video.durationMs, config.trimStartMs, config.trimEndMs, config.speedMultiplier, config.cutMiddle, config.cutRanges
        )
        val vfParts = buildVideoFilterChain(
            video = video,
            config = config,
            detectedCrop = detectedCrop,
            includeAspectCrop = !hasBlurBgFit,
            vidstabTransformPath = if (preview5s) null else vidstabTransformPath,
            effectiveDurationSec = effDurSec
        )

        val afBaseParts = mutableListOf<String>()
        if (config.audioDenoise) {
            afBaseParts.add("highpass=f=80,lowpass=f=12000,afftdn=nf=-25")
        }
        afBaseParts.addAll(buildAtempoChain(config.speedMultiplier))
        if (config.audioNormalize) {
            afBaseParts.add("dynaudnorm=f=150:g=15")
        }
        if (config.fadeInOutSec > 0.1f) {
            val d = config.fadeInOutSec.coerceIn(0.2f, 3.0f)
            val safeTotal = effDurSec.coerceAtLeast(d * 2.2f)
            val outSt = (safeTotal - d).coerceAtLeast(0.1f)
            afBaseParts.add(String.format(java.util.Locale.US, "afade=t=in:st=0:d=%.2f", d))
            afBaseParts.add(String.format(java.util.Locale.US, "afade=t=out:st=%.2f:d=%.2f", outSt, d))
        }

        val needsComplex = hasCutMiddle || hasBlurBgFit || hasBlurBox || hasWatermark || shouldMixAudio
        var audioMappedByComplex = false

        if (needsComplex) {
            val chains = mutableListOf<String>()
            var vPad = "[0:v:0]"

            if (hasCutMiddle) {
                val keptSegs = computeKeptSegments(totalMs, normCutRanges)
                val segExpr = buildString {
                    keptSegs.forEachIndexed { idx, (sMs, eMs) ->
                        val sToken = if (sMs <= 0L) "0" else formatSecArg(sMs / 1000f)
                        val eToken = formatSecArg(eMs / 1000f)
                        append("[0:v:0]trim=start=$sToken:end=$eToken,setpts=PTS-STARTPTS[cv${idx + 1}];")
                    }
                    for (i in keptSegs.indices) append("[cv${i + 1}]")
                    append("concat=n=${keptSegs.size}:v=1:a=0[cvout]")
                }
                chains.add(segExpr)
                vPad = "[cvout]"
            }

            if (vfParts.isNotEmpty()) {
                chains.add("$vPad${vfParts.joinToString(",")}[vfilt]")
                vPad = "[vfilt]"
            }

            if (hasBlurBgFit) {
                val (fitW, fitH) = computeOutputDimsForFit(video, config)
                chains.add(
                    "${vPad}split=2[bg_in][fg_in];" +
                        "[bg_in]scale=$fitW:$fitH:force_original_aspect_ratio=increase,crop=$fitW:$fitH,boxblur=20:5[bg_b];" +
                        "[fg_in]scale=$fitW:$fitH:force_original_aspect_ratio=decrease[fg_s];" +
                        "[bg_b][fg_s]overlay=(W-w)/2:(H-h)/2[vfit]"
                )
                vPad = "[vfit]"
            }

            if (hasBlurBox) {
                val bb = config.blurBox
                val sx = bb.x.coerceIn(0f, 0.90f)
                val sy = bb.y.coerceIn(0f, 0.90f)
                val sw = bb.w.coerceIn(0.08f, 1f - sx)
                val sh = bb.h.coerceIn(0.08f, 1f - sy)
                val radius = bb.strength.coerceIn(6, 40)
                val bxExpr = String.format(java.util.Locale.US, "trunc(iw*%.3f)", sx)
                val byExpr = String.format(java.util.Locale.US, "trunc(ih*%.3f)", sy)
                val bwExpr = String.format(java.util.Locale.US, "max(8,trunc(iw*%.3f/2)*2)", sw)
                val bhExpr = String.format(java.util.Locale.US, "max(8,trunc(ih*%.3f/2)*2)", sh)
                val overlayExpr = if (bb.keyframeEnabled) {
                    val ex = bb.endX.coerceIn(0f, 0.90f)
                    val ey = bb.endY.coerceIn(0f, 0.90f)
                    val durSafe = effDurSec.coerceAtLeast(1f)
                    String.format(
                        java.util.Locale.US,
                        "x='W*(%.3f+(%.3f-%.3f)*min(1,t/%.2f))':y='H*(%.3f+(%.3f-%.3f)*min(1,t/%.2f))'",
                        sx, ex, sx, durSafe, sy, ey, sy, durSafe
                    )
                } else {
                    String.format(java.util.Locale.US, "x='W*%.3f':y='H*%.3f'", sx, sy)
                }
                chains.add(
                    "${vPad}split=2[bb_base][bb_src];" +
                        "[bb_src]crop=w='$bwExpr':h='$bhExpr':x='$bxExpr':y='$byExpr',boxblur=$radius:2[bb_blur];" +
                        "[bb_base][bb_blur]overlay=$overlayExpr[vblur]"
                )
                vPad = "[vblur]"
            }

            if (hasWatermark && watermarkIdx >= 0) {
                val nx = config.watermarkPosX.coerceIn(0.02f, 0.98f)
                val ny = config.watermarkPosY.coerceIn(0.02f, 0.98f)
                val posExpr = String.format(java.util.Locale.US, "(W-w)*%.3f:(H-h)*%.3f", nx, ny)
                chains.add(
                    "${vPad}format=rgba[base];" +
                        "[$watermarkIdx:v]format=rgba[wm];" +
                        "[base][wm]overlay=$posExpr:format=auto[vout]"
                )
                vPad = "[vout]"
            }

            var aPad = "[0:a:${config.audioTrackIndex.coerceAtLeast(0)}]"
            if (shouldCutMiddleAudio) {
                val keptSegs = computeKeptSegments(totalMs, normCutRanges)
                val aSegExpr = buildString {
                    keptSegs.forEachIndexed { idx, (sMs, eMs) ->
                        val sToken = if (sMs <= 0L) "0" else formatSecArg(sMs / 1000f)
                        val eToken = formatSecArg(eMs / 1000f)
                        append("${aPad}atrim=start=$sToken:end=$eToken,asetpts=PTS-STARTPTS[ca${idx + 1}];")
                    }
                    for (i in keptSegs.indices) append("[ca${i + 1}]")
                    append("concat=n=${keptSegs.size}:v=0:a=1[caout]")
                }
                chains.add(aSegExpr)
                aPad = "[caout]"
                audioMappedByComplex = true
            }

            if (shouldMixAudio && customAudioIdx >= 0) {
                val ov = config.originalAudioVolume.coerceIn(0f, 1.5f)
                val mv = config.musicAudioVolume.coerceIn(0f, 1.5f)
                val postChain = if (afBaseParts.isNotEmpty()) ",${afBaseParts.joinToString(",")}" else ""
                chains.add(
                    String.format(
                        java.util.Locale.US,
                        "${aPad}volume=%.2f[aorig];[$customAudioIdx:a:0]volume=%.2f[amusic];[aorig][amusic]amix=inputs=2:duration=first:dropout_transition=2$postChain[aout]",
                        ov, mv
                    )
                )
                aPad = "[aout]"
                audioMappedByComplex = true
            } else if (shouldCutMiddleAudio) {
                if (afBaseParts.isNotEmpty()) {
                    chains.add("$aPad${afBaseParts.joinToString(",")}[aout]")
                    aPad = "[aout]"
                }
            }

            args.add("-filter_complex")
            args.add(chains.joinToString(";"))
            args.add("-map")
            args.add(vPad)
            if (audioMappedByComplex && passNumber != 1) {
                args.add("-map")
                args.add(aPad)
            }
        } else {
            args.add("-map")
            args.add("0:v:0")
            if (vfParts.isNotEmpty()) {
                args.add("-vf")
                args.add(vfParts.joinToString(","))
            }
        }

        val suppressAudioForPass1 = passNumber == 1
        val useReplacedAudio = hasCustomAudio && effectiveAudioTrackMode == CustomAudioTrackMode.REPLACE && customAudioIdx >= 0
        if (!suppressAudioForPass1 && config.audioMode != AudioMode.MUTE && !audioMappedByComplex) {
            if (shouldDualTrack && customAudioIdx >= 0) {
                args.add("-map")
                args.add("0:a:${config.audioTrackIndex.coerceAtLeast(0)}?")
                args.add("-map")
                args.add("$customAudioIdx:a:0")
                args.add("-metadata:s:a:0")
                args.add("title=${config.customAudioOriginalTitle.trim().ifBlank { "Original" }}")
                args.add("-metadata:s:a:1")
                args.add("title=${config.customAudioAddedTitle.trim().ifBlank { "Dub" }}")
                args.add("-disposition:a:0")
                args.add("default")
                args.add("-disposition:a:1")
                args.add("0")
            } else {
                args.add("-map")
                if (useReplacedAudio) {
                    args.add("$customAudioIdx:a:0")
                } else {
                    args.add("0:a:${config.audioTrackIndex.coerceAtLeast(0)}?")
                }
            }
        }

        // Subtitles
        if (passNumber != 1) {
            when {
                srtIdx >= 0 -> {
                    args.add("-map")
                    args.add("$srtIdx:0")
                    args.add("-c:s")
                    args.add(if (config.container == OutputContainer.MKV) "srt" else "mov_text")
                }
                config.subtitleMode == SubtitleMode.COPY && config.container != OutputContainer.WEBM -> {
                    args.add("-map")
                    args.add("0:s?")
                    args.add("-c:s")
                    args.add(if (config.container == OutputContainer.MKV) "copy" else "mov_text")
                }
            }
        }

        // Metadata & Chapters
        if (config.stripMetadata) {
            args.add("-map_metadata")
            args.add("-1")
        }
        if (!config.keepChapters || config.container == OutputContainer.WEBM) {
            args.add("-map_chapters")
            args.add("-1")
        }

        // Video encoder & rate control
        val est = estimate(video, config)
        val isWebm = config.container == OutputContainer.WEBM
        val use10Bit = config.tenBitColor && (config.codec == VideoCodec.H265 || config.codec == VideoCodec.AV1)

        val isLosslessTrimReencodeFallback = config.outputMode == OutputMode.LOSSLESS_TRIM && hasCutMiddle && !config.trimForceReencode
        val isProportionalCropFallback = config.outputMode == OutputMode.FREEFORM_CROP && !config.cropForceReencode
        val effectiveRf = when {
            isLosslessTrimReencodeFallback -> 18
            isProportionalCropFallback -> 23
            else -> config.rf
        }
        val effectiveSpeed = when {
            isLosslessTrimReencodeFallback || isProportionalCropFallback -> EncoderSpeed.VERYFAST
            else -> config.speed
        }
        val cropMaxrateKbps = if (isProportionalCropFallback) computeProportionalCropVideoKbps(video, config) else null

        if (isWebm && config.codec != VideoCodec.AV1) {
            // WebM natively uses VP9 or AV1
            args.add("-c:v")
            args.add("libvpx-vp9")
            if (config.preset == CompressionPreset.TARGET_SIZE) {
                args.add("-b:v")
                args.add("${est.targetVideoBitrateKbps}k")
            } else {
                args.add("-crf")
                args.add((effectiveRf + 8).coerceIn(18, 42).toString())
                args.add("-b:v")
                args.add("0")
            }
            args.add("-row-mt")
            args.add("1")
            args.add("-pix_fmt")
            args.add("yuv420p")
        } else {
            when (config.codec) {
                VideoCodec.H264 -> {
                    args.add("-c:v")
                    args.add("libx264")
                    if (config.preset == CompressionPreset.TARGET_SIZE || passNumber != null) {
                        args.add("-b:v")
                        args.add("${est.targetVideoBitrateKbps}k")
                        args.add("-maxrate")
                        args.add("${(est.targetVideoBitrateKbps * 1.3f).roundToInt()}k")
                        args.add("-bufsize")
                        args.add("${est.targetVideoBitrateKbps * 2}k")
                    } else {
                        args.add("-crf")
                        args.add(effectiveRf.toString())
                        if (cropMaxrateKbps != null) {
                            args.add("-maxrate")
                            args.add("${cropMaxrateKbps}k")
                            args.add("-bufsize")
                            args.add("${cropMaxrateKbps * 2}k")
                        }
                    }
                    args.add("-preset")
                    args.add(effectiveSpeed.ffmpegPreset)
                    config.tune.ffmpegValue?.let { tuneVal ->
                        args.add("-tune")
                        args.add(tuneVal)
                    }
                    args.add("-profile:v")
                    args.add(config.encoderProfile.ffmpegValue)
                    args.add("-pix_fmt")
                    args.add("yuv420p")
                }

                VideoCodec.H265 -> {
                    args.add("-c:v")
                    args.add("libx265")
                    if (config.preset == CompressionPreset.TARGET_SIZE || passNumber != null) {
                        args.add("-b:v")
                        args.add("${est.targetVideoBitrateKbps}k")
                    } else {
                        args.add("-crf")
                        args.add(effectiveRf.toString())
                        if (cropMaxrateKbps != null) {
                            args.add("-maxrate")
                            args.add("${cropMaxrateKbps}k")
                            args.add("-bufsize")
                            args.add("${cropMaxrateKbps * 2}k")
                        }
                    }
                    args.add("-preset")
                    args.add(effectiveSpeed.ffmpegPreset)
                    if (config.tune == EncoderTune.ANIMATION || config.tune == EncoderTune.GRAIN || config.tune == EncoderTune.FAST_DECODE) {
                        config.tune.ffmpegValue?.let { tuneVal ->
                            args.add("-tune")
                            args.add(tuneVal)
                        }
                    }
                    args.add("-pix_fmt")
                    args.add(if (use10Bit) "yuv420p10le" else "yuv420p")
                    if (config.container != OutputContainer.MKV) {
                        args.add("-tag:v")
                        args.add("hvc1")
                    }
                }

                VideoCodec.AV1 -> {
                    if (useAomForAv1) {
                        args.add("-c:v")
                        args.add("libaom-av1")
                        args.add("-crf")
                        args.add((config.rf + 6).coerceIn(18, 48).toString())
                        args.add("-cpu-used")
                        args.add(if (config.speed == EncoderSpeed.VERYFAST) "8" else "6")
                        args.add("-row-mt")
                        args.add("1")
                    } else {
                        args.add("-c:v")
                        args.add("libsvtav1")
                        if (config.preset == CompressionPreset.TARGET_SIZE || passNumber != null) {
                            args.add("-b:v")
                            args.add("${est.targetVideoBitrateKbps}k")
                        } else {
                            args.add("-crf")
                            args.add((config.rf + 5).coerceIn(18, 45).toString())
                        }
                        args.add("-preset")
                        args.add(config.speed.svtPreset.toString())
                    }
                    args.add("-pix_fmt")
                    args.add(if (use10Bit) "yuv420p10le" else "yuv420p")
                }
            }
        }

        // Framerate & CFR/VFR
        if (config.framerate != TargetFramerate.VFR_ORIGINAL) {
            args.add("-r")
            args.add(config.framerate.fps.toString())
            if (config.framerateMode == FramerateMode.CFR) {
                args.add("-fps_mode")
                args.add("cfr")
            }
        } else if (config.framerateMode == FramerateMode.CFR) {
            args.add("-fps_mode")
            args.add("cfr")
        } else {
            args.add("-fps_mode")
            args.add("vfr")
        }

        if (maxThreads != null && maxThreads > 0) {
            args.add("-threads")
            args.add(maxThreads.toString())
        }

        if (passNumber != null && !passLogPrefix.isNullOrBlank()) {
            args.add("-pass")
            args.add(passNumber.toString())
            args.add("-passlogfile")
            args.add(passLogPrefix)
        }

        // Audio
        if (suppressAudioForPass1 || config.audioMode == AudioMode.MUTE) {
            args.add("-an")
        } else {
            val afParts = afBaseParts.toMutableList()
            if (useReplacedAudio && abs(config.musicAudioVolume - 1f) > 0.04f) {
                afParts.add(0, String.format(java.util.Locale.US, "volume=%.2f", config.musicAudioVolume.coerceIn(0f, 1.5f)))
            }
            val needsReencode = audioMappedByComplex || useReplacedAudio || afParts.isNotEmpty() || config.audioMono ||
                config.audioSampleRate != AudioSampleRate.AUTO ||
                config.audioCodec == AudioCodecChoice.OPUS || isWebm

            if (config.audioMode == AudioMode.COPY && !needsReencode) {
                args.add("-c:a")
                args.add("copy")
            } else {
                val chosenCodec = if (isWebm) AudioCodecChoice.OPUS else config.audioCodec
                args.add("-c:a")
                args.add(chosenCodec.ffmpegName)
                args.add("-b:a")
                args.add("${config.audioMode.bitrateKbps ?: 128}k")
                args.add("-ac")
                args.add(if (config.audioMono) "1" else "2")
                config.audioSampleRate.hz?.let { hz ->
                    args.add("-ar")
                    args.add(hz.toString())
                }
                if (!audioMappedByComplex && afParts.isNotEmpty()) {
                    args.add("-af")
                    args.add(afParts.joinToString(","))
                }
            }
            if (hasCustomAudio) {
                args.add("-shortest")
            }
        }

        if (passNumber == 1) {
            args.add("-f")
            args.add("null")
            args.add(outputPath)
            return args
        }

        if (config.fastStart && (config.container == OutputContainer.MP4 || config.container == OutputContainer.MOV)) {
            args.add("-movflags")
            args.add("+faststart")
        }

        args.add(outputPath)
        return args
    }

    fun formatDisplayCommand(video: VideoInfo, config: CompressionConfig): String {
        val usesSw = requiresSoftwareEngine(config, video)
        return if (!usesSw && config.engine == CompressionEngine.HARDWARE_MEDIACODEC && config.container == OutputContainer.MP4) {
            val est = estimate(video, config)
            val mime = when (config.codec) {
                VideoCodec.H264 -> "video/avc"
                VideoCodec.H265 -> "video/hevc"
                VideoCodec.AV1 -> "video/av01"
            }
            "Media3 Transformer • $mime • ${config.container.label} • ~${est.targetVideoBitrateKbps}kbps • ${config.resolution.name}"
        } else {
            val ext = outputExtension(config)
            val args = buildFfmpegArguments(
                inputPath = "\"${video.displayName}\"",
                outputPath = "\"out_compressed.$ext\"",
                video = video,
                config = config
            )
            "ffmpeg " + args.joinToString(" ")
        }
    }

    /**
     * Builds exact FFmpeg arguments for a 10-second Extract Audio quality preview sample.
     */
    fun buildAudioExtract10sPreviewArgs(
        inputPath: String,
        outputPath: String,
        startSec: Float,
        durationSec: Float,
        video: VideoInfo,
        config: CompressionConfig
    ): List<String> {
        val args = mutableListOf("-y", "-ss", formatSecArg(startSec.coerceAtLeast(0f)), "-t", formatSecArg(durationSec.coerceIn(1f, 15f)), "-i", inputPath)
        val fmt = config.extractAudioFormat
        val afParts = mutableListOf<String>()
        if (config.audioDenoise) {
            afParts.add("highpass=f=80,lowpass=f=12000,afftdn=nf=-25")
        }
        afParts.addAll(buildAtempoChain(config.speedMultiplier))
        if (abs(config.extractAudioBoostDb) >= 0.5f) {
            afParts.add(String.format(java.util.Locale.US, "volume=%.1fdB", config.extractAudioBoostDb.coerceIn(-6f, 18f)))
        }
        if (config.audioNormalize) {
            afParts.add("dynaudnorm=f=150:g=15")
        }
        args.add("-vn")
        args.add("-map")
        args.add("0:a:${config.audioTrackIndex.coerceAtLeast(0)}")
        args.add("-c:a")
        args.add(fmt.ffmpegCodec)
        if (!fmt.lossless) {
            val clampedBr = config.extractAudioBitrateKbps.coerceIn(16, 320)
            args.add("-b:a")
            args.add("${clampedBr}k")
        }
        if (config.audioMono) {
            args.add("-ac")
            args.add("1")
        }
        config.audioSampleRate.hz?.let { hz ->
            args.add("-ar")
            args.add(hz.toString())
        }
        if (afParts.isNotEmpty()) {
            args.add("-af")
            args.add(afParts.joinToString(","))
        }
        args.add(outputPath)
        return args
    }

    fun requiresSoftwareEngine(config: CompressionConfig, video: VideoInfo? = null): Boolean {
        if (canUseHardwareCrop(config, video)) return false
        val hasSubtitleBurnOrCopy = config.subtitleMode == SubtitleMode.BURN_SRT ||
            (config.subtitleMode == SubtitleMode.COPY && (video?.subtitleTrackCount ?: 0) > 0)
        return config.container != OutputContainer.MP4 ||
            config.outputMode != OutputMode.COMPRESS_VIDEO ||
            !config.customAudioUriString.isNullOrBlank() ||
            config.allowUpscale ||
            config.tune != EncoderTune.NONE ||
            config.framerateMode == FramerateMode.CFR ||
            config.encoderProfile != EncoderProfile.HIGH ||
            config.tenBitColor ||
            config.twoPass ||
            config.denoise != DenoiseLevel.OFF ||
            config.sharpen ||
            config.deinterlace ||
            config.grayscale ||
            config.hdrToSdr ||
            config.rotation != VideoRotation.R0 ||
            config.flipHorizontal ||
            config.aspectCrop != AspectCropPreset.NONE ||
            abs(config.brightness) > 0.02f ||
            abs(config.contrast - 1f) > 0.02f ||
            abs(config.saturation - 1f) > 0.02f ||
            abs(config.speedMultiplier - 1f) >= 0.02f ||
            config.audioCodec != AudioCodecChoice.AAC ||
            config.audioMono ||
            config.audioNormalize ||
            config.audioSampleRate != AudioSampleRate.AUTO ||
            config.audioTrackIndex > 0 ||
            hasSubtitleBurnOrCopy ||
            !config.keepChapters ||
            config.stripMetadata ||
            config.watermarkText.isNotBlank() ||
            !config.watermarkImageUriString.isNullOrBlank() ||
            config.cutMiddle ||
            config.blurBackgroundFit ||
            config.freeformCrop.isActive ||
            config.blurBox.enabled ||
            config.stabilizeVideo ||
            config.flipVertical ||
            config.vignette ||
            config.fadeInOutSec > 0.05f ||
            config.colorPreset != ColorFilterPreset.NONE ||
            config.audioDenoise ||
            !config.customAudioUriString.isNullOrBlank() ||
            config.outputMode == OutputMode.LOSSLESS_REMUX ||
            config.outputMode == OutputMode.EXTRACT_SUBTITLES ||
            config.outputMode == OutputMode.FREEFORM_CROP
    }

    fun outputExtension(config: CompressionConfig): String = when (config.outputMode) {
        OutputMode.EXTRACT_AUDIO_MP3, OutputMode.EXTRACT_AUDIO_M4A -> config.extractAudioFormat.ext
        OutputMode.EXPORT_GIF -> "gif"
        OutputMode.EXPORT_WEBP -> "webp"
        OutputMode.EXTRACT_SUBTITLES -> "srt"
        else -> config.container.ext
    }

    fun outputMimeType(config: CompressionConfig): String = when (config.outputMode) {
        OutputMode.EXTRACT_AUDIO_MP3, OutputMode.EXTRACT_AUDIO_M4A -> config.extractAudioFormat.mimeType
        OutputMode.EXPORT_GIF -> "image/gif"
        OutputMode.EXPORT_WEBP -> "image/webp"
        OutputMode.EXTRACT_SUBTITLES -> "application/x-subrip"
        else -> config.container.mimeType
    }

    private fun formatSecArg(sec: Float): String {
        return String.format(java.util.Locale.US, "%.2f", sec)
    }
}
