package com.pocketbrake.app.engine

import com.pocketbrake.app.model.AspectCropPreset
import com.pocketbrake.app.model.AudioCodecChoice
import com.pocketbrake.app.model.AudioMode
import com.pocketbrake.app.model.AudioSampleRate
import com.pocketbrake.app.model.CompressionConfig
import com.pocketbrake.app.model.CompressionEngine
import com.pocketbrake.app.model.CompressionEstimate
import com.pocketbrake.app.model.CompressionPreset
import com.pocketbrake.app.model.DenoiseLevel
import com.pocketbrake.app.model.EncoderProfile
import com.pocketbrake.app.model.EncoderSpeed
import com.pocketbrake.app.model.EncoderTune
import com.pocketbrake.app.model.FramerateMode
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
                speed = EncoderSpeed.MEDIUM,
                resolution = TargetResolution.P720,
                framerate = TargetFramerate.VFR_ORIGINAL,
                audioMode = AudioMode.AAC_128,
                allowUpscale = false
            )
            CompressionPreset.SOCIAL -> current.copy(
                preset = preset,
                codec = VideoCodec.H264,
                rf = 28,
                speed = EncoderSpeed.MEDIUM,
                resolution = TargetResolution.P480,
                framerate = TargetFramerate.FPS_30,
                audioMode = AudioMode.AAC_96,
                allowUpscale = false
            )
            CompressionPreset.TARGET_SIZE -> current.copy(
                preset = preset,
                codec = VideoCodec.H264,
                speed = EncoderSpeed.MEDIUM,
                resolution = TargetResolution.P720,
                audioMode = AudioMode.AAC_128
            )
            CompressionPreset.ARCHIVE -> current.copy(
                preset = preset,
                codec = VideoCodec.H264,
                rf = 20,
                speed = EncoderSpeed.MEDIUM,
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
    fun availableResolutions(video: VideoInfo): List<ResolutionChoice> {
        val src = video.shortSide
        val orderedTiers = listOf(
            TargetResolution.P360,
            TargetResolution.P480,
            TargetResolution.P720,
            TargetResolution.P1080,
            TargetResolution.P2160
        )

        val optimalSet: Set<TargetResolution> = when {
            src >= 1440 -> setOf(TargetResolution.P1080)
            src >= 1000 -> setOf(TargetResolution.P720)
            src >= 680 -> setOf(TargetResolution.P480)
            src >= 440 -> setOf(TargetResolution.P480)
            else -> setOf(TargetResolution.ORIGINAL)
        }

        val belowOrEqual = orderedTiers.filter { (it.shortSidePx ?: 0) <= src + 20 }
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
            belowOrEqual.forEach { res ->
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
     * Item #8: Recommends one resolution step down for 1080p (→ 720p) and 720p (→ 480p),
     * and never upscales smaller clips.
     */
    fun recommendedResolution(video: VideoInfo): TargetResolution {
        val src = video.shortSide
        return when {
            src >= 1440 -> TargetResolution.P1080
            src >= 1000 -> TargetResolution.P720
            src >= 680 -> TargetResolution.P480
            src >= 440 -> TargetResolution.P480
            else -> TargetResolution.ORIGINAL
        }
    }

    /**
     * Item #9: Smart RF default in 25..28 tuned to source bitrate and size.
     */
    fun recommendedRf(video: VideoInfo): Int {
        val mbps = video.bitrateBps / 1_000_000f
        return when {
            mbps >= 18f || video.sizeMb >= 250f -> 28
            mbps >= 10f || video.sizeMb >= 100f -> 27
            video.bitrateBps > 0L && mbps < 2f -> 25
            else -> 26
        }
    }

    /**
     * Builds smart per-video defaults (step-down resolution, RF 25..28, Medium speed, smart audio).
     */
    fun smartDefaultsFor(
        video: VideoInfo,
        mode: OutputMode = OutputMode.COMPRESS_VIDEO
    ): CompressionConfig {
        return CompressionConfig(
            resolution = recommendedResolution(video),
            rf = recommendedRf(video),
            speed = EncoderSpeed.MEDIUM,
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

    fun effectiveDurationSec(
        durationMs: Long,
        trimStartMs: Long,
        trimEndMs: Long?,
        speedMultiplier: Float = 1f
    ): Float {
        val totalMs = durationMs.coerceAtLeast(1000L)
        val start = trimStartMs.coerceIn(0L, totalMs - 1000L)
        val end = (trimEndMs ?: totalMs).coerceIn(start + 1000L, totalMs)
        val rawSec = ((end - start) / 1000f).coerceAtLeast(1f)
        val safeSpeed = speedMultiplier.coerceIn(0.5f, 4f)
        return (rawSec / safeSpeed).coerceAtLeast(0.5f)
    }

    fun estimate(video: VideoInfo, config: CompressionConfig): CompressionEstimate {
        val totalSec = video.durationSec.coerceAtLeast(1f)
        val effSec = effectiveDurationSec(
            video.durationMs,
            config.trimStartMs,
            config.trimEndMs,
            if (config.outputMode == OutputMode.COMPRESS_VIDEO) config.speedMultiplier else 1f
        )
        val rawTrimSec = effectiveDurationSec(video.durationMs, config.trimStartMs, config.trimEndMs, 1f)
        val trimFraction = (rawTrimSec / totalSec).coerceIn(0.02f, 1f)
        val effOrigMb = (video.sizeMb * trimFraction).coerceAtLeast(0.5f)

        when (config.outputMode) {
            OutputMode.LOSSLESS_TRIM -> {
                return CompressionEstimate(
                    effectiveSourceMb = effOrigMb,
                    effectiveDurationSec = effSec,
                    estimatedOutputMb = effOrigMb,
                    savingsPercent = 0,
                    estimatedSpeedFps = 600,
                    estimatedTimeSec = 2,
                    targetVideoBitrateKbps = (video.bitrateBps / 1000L).toInt().coerceAtLeast(500),
                    estimatedVmaf = 100f
                )
            }
            OutputMode.EXTRACT_AUDIO_MP3, OutputMode.EXTRACT_AUDIO_M4A -> {
                val kbps = video.audioBitrateKbps.coerceIn(128, 320)
                val outMb = ((kbps * effSec) / 8192f).coerceAtLeast(0.2f)
                val sav = ((1f - outMb / effOrigMb) * 100f).roundToInt().coerceIn(5, 99)
                return CompressionEstimate(
                    effectiveSourceMb = effOrigMb,
                    effectiveDurationSec = effSec,
                    estimatedOutputMb = outMb,
                    savingsPercent = sav,
                    estimatedSpeedFps = 400,
                    estimatedTimeSec = 3,
                    targetVideoBitrateKbps = kbps,
                    estimatedVmaf = 99f
                )
            }
            OutputMode.EXPORT_GIF, OutputMode.EXPORT_WEBP -> {
                val factor = if (config.outputMode == OutputMode.EXPORT_GIF) 0.55f else 0.30f
                val outMb = (effSec * factor).coerceIn(0.3f, effOrigMb)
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
            OutputMode.COMPRESS_VIDEO, OutputMode.MERGE_VIDEOS -> Unit
        }

        val targetShort = config.resolution.shortSidePx
        val resFactor = when {
            targetShort == null -> 1.0f
            video.shortSide < targetShort && config.allowUpscale ->
                ((targetShort.toFloat() / video.shortSide.toFloat()).pow(1.65f)).coerceIn(1.1f, 3.8f)
            video.shortSide <= targetShort -> 0.96f
            else -> ((targetShort.toFloat() / video.shortSide.toFloat()).pow(1.45f)).coerceIn(0.16f, 0.96f)
        }

        val fpsFactor = when (config.framerate) {
            TargetFramerate.VFR_ORIGINAL -> 1.0f
            TargetFramerate.FPS_60 -> if (video.fps > 64f) (60f / video.fps).coerceIn(0.65f, 1f) else 1.0f
            TargetFramerate.FPS_30 -> if (video.fps > 32f) (30f / video.fps).coerceIn(0.55f, 1f) else 1.0f
            TargetFramerate.FPS_24 -> if (video.fps > 26f) (24f / video.fps).coerceIn(0.45f, 1f) else 1.0f
        }

        val codecFactor = when (config.codec) {
            VideoCodec.H264 -> 1.0f
            VideoCodec.H265 -> 0.70f
            VideoCodec.AV1 -> 0.58f
        }

        val denoiseFactor = when (config.denoise.filterArgs) {
            null -> 1.0f
            else -> 0.88f
        }

        val efficiencyFactor = if (config.engine == CompressionEngine.HARDWARE_MEDIACODEC && !config.allowUpscale) {
            1.22f
        } else {
            when (config.speed) {
                EncoderSpeed.VERYFAST -> 1.12f
                EncoderSpeed.FAST -> 1.00f
                EncoderSpeed.MEDIUM -> 0.93f
                EncoderSpeed.SLOW -> 0.87f
            }
        }

        val rfScale = 0.89f.pow(config.rf - 23)

        val audioKbps = when {
            config.audioMode == AudioMode.MUTE -> 0
            config.audioMono -> ((config.audioMode.bitrateKbps ?: 128) / 2).coerceAtLeast(48)
            else -> config.audioMode.bitrateKbps ?: 192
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
            val sourceNormalized = if (video.videoCodec.contains("hevc", true) ||
                video.videoCodec.contains("265", true) ||
                video.videoCodec.contains("av1", true)
            ) 0.62f else 0.43f

            val rawVideoMb = effOrigMb * sourceNormalized * resFactor * fpsFactor *
                codecFactor * efficiencyFactor * denoiseFactor * rfScale
            val maxCap = if (config.allowUpscale && (targetShort ?: 0) > video.shortSide) {
                effOrigMb * 2.5f
            } else {
                max(0.5f, effOrigMb * 0.94f)
            }
            estOutMb = (rawVideoMb + audioMb).coerceIn(0.4f, maxCap)
            targetVideoBitrateKbps = (((estOutMb - audioMb).coerceAtLeast(0.2f) * 8192f) / effSec)
                .roundToInt()
                .coerceAtLeast(350)
        }

        val savingsPct = if (estOutMb >= effOrigMb) {
            0
        } else {
            ((1f - (estOutMb / effOrigMb)) * 100f).roundToInt().coerceIn(1, 96)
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

        val effectiveTargetFps = config.framerate.fps?.toFloat()?.coerceAtMost(video.fps.coerceAtLeast(1f))
            ?: video.fps.coerceIn(24f, 60f)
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
        allowUpscale: Boolean
    ): String? {
        val targetShort = targetResolution.shortSidePx ?: return null
        if (!allowUpscale && video.shortSide <= targetShort) return null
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

    fun buildVideoFilterChain(
        video: VideoInfo,
        config: CompressionConfig,
        detectedCrop: String? = null
    ): List<String> {
        val vf = mutableListOf<String>()

        if (config.deinterlace) {
            vf.add("yadif=0:-1:0")
        }

        if (config.aspectCrop != AspectCropPreset.NONE && config.aspectCrop.ratio != null) {
            val r = config.aspectCrop.ratio
            val expr = String.format(
                java.util.Locale.US,
                "crop='trunc(min(iw\\,ih*%.4f)/2)*2':'trunc(min(ih\\,iw/%.4f)/2)*2'",
                r,
                r
            )
            vf.add(expr)
        } else if (config.autoCrop && !detectedCrop.isNullOrBlank()) {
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

        config.denoise.filterArgs?.let { vf.add(it) }

        val rotatedVideo = if (config.rotation == VideoRotation.R90 || config.rotation == VideoRotation.R270) {
            video.copy(width = video.height, height = video.width)
        } else {
            video
        }
        buildScaleFilter(rotatedVideo, config.resolution, config.allowUpscale)?.let { vf.add(it) }

        if (config.sharpen) {
            vf.add("unsharp=5:5:0.75:5:5:0.0")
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

        if (abs(config.speedMultiplier - 1f) >= 0.02f) {
            val ptsFactor = 1f / config.speedMultiplier.coerceIn(0.5f, 4f)
            vf.add(String.format(java.util.Locale.US, "setpts=%.4f*PTS", ptsFactor))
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
        externalSrtPath: String? = null
    ): List<String> {
        val args = mutableListOf("-y")

        val totalMs = video.durationMs.coerceAtLeast(5000L)
        if (preview5s) {
            val startSec = ((totalMs * 0.35f) / 1000f).coerceAtLeast(0f)
            val durSec = min(5f, (totalMs / 1000f))
            args.add("-ss")
            args.add(formatSecArg(startSec))
            args.add("-t")
            args.add(formatSecArg(durSec))
        } else {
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
                OutputMode.LOSSLESS_TRIM -> {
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

                OutputMode.EXTRACT_AUDIO_MP3 -> {
                    val srcKbps = video.audioBitrateKbps.coerceIn(128, 320)
                    args.add("-vn")
                    args.add("-map")
                    args.add("0:a:${config.audioTrackIndex.coerceAtLeast(0)}")
                    args.add("-c:a")
                    args.add("libmp3lame")
                    args.add("-b:a")
                    args.add("${srcKbps}k")
                    if (config.audioMono) {
                        args.add("-ac")
                        args.add("1")
                    }
                    args.add(outputPath)
                    return args
                }

                OutputMode.EXTRACT_AUDIO_M4A -> {
                    val srcKbps = video.audioBitrateKbps.coerceIn(128, 320)
                    args.add("-vn")
                    args.add("-map")
                    args.add("0:a:${config.audioTrackIndex.coerceAtLeast(0)}")
                    if (video.audioCodec.equals("aac", ignoreCase = true) && !config.audioMono) {
                        args.add("-c:a")
                        args.add("copy")
                    } else {
                        args.add("-c:a")
                        args.add("aac")
                        args.add("-b:a")
                        args.add("${srcKbps}k")
                        if (config.audioMono) {
                            args.add("-ac")
                            args.add("1")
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

                OutputMode.COMPRESS_VIDEO, OutputMode.MERGE_VIDEOS -> Unit
            }
        }

        val hasWatermark = !watermarkPngPath.isNullOrBlank() && passNumber != 1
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

        val vfParts = buildVideoFilterChain(video, config, detectedCrop)

        if (hasWatermark && watermarkIdx >= 0) {
            val nx = config.watermarkPosX.coerceIn(0.02f, 0.98f)
            val ny = config.watermarkPosY.coerceIn(0.02f, 0.98f)
            val posExpr = String.format(java.util.Locale.US, "(W-w)*%.3f:(H-h)*%.3f", nx, ny)
            val preFilter = if (vfParts.isNotEmpty()) "${vfParts.joinToString(",")}," else ""
            val filterComplex = "[0:v]${preFilter}format=rgba[base];" +
                "[$watermarkIdx:v]format=rgba[wm];" +
                "[base][wm]overlay=$posExpr:format=auto[vout]"
            args.add("-filter_complex")
            args.add(filterComplex)
            args.add("-map")
            args.add("[vout]")
        } else {
            args.add("-map")
            args.add("0:v:0")
            if (vfParts.isNotEmpty()) {
                args.add("-vf")
                args.add(vfParts.joinToString(","))
            }
        }

        val suppressAudioForPass1 = passNumber == 1
        if (!suppressAudioForPass1 && config.audioMode != AudioMode.MUTE) {
            args.add("-map")
            args.add("0:a:${config.audioTrackIndex.coerceAtLeast(0)}?")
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

        if (isWebm && config.codec != VideoCodec.AV1) {
            // WebM natively uses VP9 or AV1
            args.add("-c:v")
            args.add("libvpx-vp9")
            if (config.preset == CompressionPreset.TARGET_SIZE) {
                args.add("-b:v")
                args.add("${est.targetVideoBitrateKbps}k")
            } else {
                args.add("-crf")
                args.add((config.rf + 8).coerceIn(18, 42).toString())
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
                        args.add(config.rf.toString())
                    }
                    args.add("-preset")
                    args.add(config.speed.ffmpegPreset)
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
                        args.add(config.rf.toString())
                    }
                    args.add("-preset")
                    args.add(config.speed.ffmpegPreset)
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
            val afParts = mutableListOf<String>()
            afParts.addAll(buildAtempoChain(config.speedMultiplier))
            if (config.audioNormalize) {
                afParts.add("dynaudnorm=f=150:g=15")
            }
            val needsReencode = afParts.isNotEmpty() || config.audioMono ||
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
                if (afParts.isNotEmpty()) {
                    args.add("-af")
                    args.add(afParts.joinToString(","))
                }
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

    fun requiresSoftwareEngine(config: CompressionConfig, video: VideoInfo? = null): Boolean {
        val hasSubtitleBurnOrCopy = config.subtitleMode == SubtitleMode.BURN_SRT ||
            (config.subtitleMode == SubtitleMode.COPY && (video?.subtitleTrackCount ?: 0) > 0)
        return config.container != OutputContainer.MP4 ||
            config.outputMode != OutputMode.COMPRESS_VIDEO ||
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
            !config.watermarkImageUriString.isNullOrBlank()
    }

    fun outputExtension(config: CompressionConfig): String = when (config.outputMode) {
        OutputMode.EXTRACT_AUDIO_MP3 -> "mp3"
        OutputMode.EXTRACT_AUDIO_M4A -> "m4a"
        OutputMode.EXPORT_GIF -> "gif"
        OutputMode.EXPORT_WEBP -> "webp"
        else -> config.container.ext
    }

    fun outputMimeType(config: CompressionConfig): String = when (config.outputMode) {
        OutputMode.EXTRACT_AUDIO_MP3 -> "audio/mpeg"
        OutputMode.EXTRACT_AUDIO_M4A -> "audio/mp4"
        OutputMode.EXPORT_GIF -> "image/gif"
        OutputMode.EXPORT_WEBP -> "image/webp"
        else -> config.container.mimeType
    }

    private fun formatSecArg(sec: Float): String {
        return String.format(java.util.Locale.US, "%.2f", sec)
    }
}
