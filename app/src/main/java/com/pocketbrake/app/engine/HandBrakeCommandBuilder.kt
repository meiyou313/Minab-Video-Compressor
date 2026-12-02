package com.pocketbrake.app.engine

import com.pocketbrake.app.model.AudioMode
import com.pocketbrake.app.model.CompressionConfig
import com.pocketbrake.app.model.CompressionEngine
import com.pocketbrake.app.model.CompressionEstimate
import com.pocketbrake.app.model.CompressionPreset
import com.pocketbrake.app.model.EncoderSpeed
import com.pocketbrake.app.model.OutputContainer
import com.pocketbrake.app.model.TargetFramerate
import com.pocketbrake.app.model.TargetResolution
import com.pocketbrake.app.model.VideoCodec
import com.pocketbrake.app.model.VideoInfo
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Pure Kotlin engine translator & estimator modeled on HandBrake's preset and CRF philosophy.
 * Contains zero Android framework dependencies so every calculation can be unit-tested on JVM.
 */
object HandBrakeCommandBuilder {

    fun applyPreset(current: CompressionConfig, preset: CompressionPreset): CompressionConfig {
        // Default codec across all presets stays H.264 for universal compatibility and speed.
        return when (preset) {
            CompressionPreset.BALANCED -> current.copy(
                preset = preset,
                codec = VideoCodec.H264,
                rf = 23,
                speed = EncoderSpeed.FAST,
                resolution = TargetResolution.P1080,
                framerate = TargetFramerate.VFR_ORIGINAL,
                audioMode = AudioMode.AAC_128
            )
            CompressionPreset.SOCIAL -> current.copy(
                preset = preset,
                codec = VideoCodec.H264,
                rf = 26,
                speed = EncoderSpeed.FAST,
                resolution = TargetResolution.P720,
                framerate = TargetFramerate.FPS_30,
                audioMode = AudioMode.AAC_96
            )
            CompressionPreset.TARGET_SIZE -> current.copy(
                preset = preset,
                codec = VideoCodec.H264,
                speed = EncoderSpeed.FAST,
                resolution = TargetResolution.P1080,
                audioMode = AudioMode.AAC_128
            )
            CompressionPreset.ARCHIVE -> current.copy(
                preset = preset,
                codec = VideoCodec.H264,
                rf = 19,
                speed = EncoderSpeed.MEDIUM,
                resolution = TargetResolution.ORIGINAL,
                framerate = TargetFramerate.VFR_ORIGINAL,
                audioMode = AudioMode.AAC_192
            )
        }
    }

    fun effectiveDurationSec(durationMs: Long, trimStartMs: Long, trimEndMs: Long?): Float {
        val totalMs = durationMs.coerceAtLeast(1000L)
        val start = trimStartMs.coerceIn(0L, totalMs - 1000L)
        val end = (trimEndMs ?: totalMs).coerceIn(start + 1000L, totalMs)
        return ((end - start) / 1000f).coerceAtLeast(1f)
    }

    fun estimate(video: VideoInfo, config: CompressionConfig): CompressionEstimate {
        val totalSec = video.durationSec.coerceAtLeast(1f)
        val effSec = effectiveDurationSec(video.durationMs, config.trimStartMs, config.trimEndMs)
        val trimFraction = (effSec / totalSec).coerceIn(0.02f, 1f)
        val effOrigMb = (video.sizeMb * trimFraction).coerceAtLeast(0.5f)

        val targetShort = config.resolution.shortSidePx
        val resFactor = when {
            targetShort == null -> 1.0f
            video.shortSide <= targetShort -> 0.96f
            else -> ((targetShort.toFloat() / video.shortSide.toFloat()).pow(1.45f)).coerceIn(0.16f, 0.96f)
        }

        val fpsFactor = when (config.framerate) {
            TargetFramerate.VFR_ORIGINAL -> 1.0f
            TargetFramerate.FPS_30 -> if (video.fps > 32f) (30f / video.fps).coerceIn(0.55f, 1f) else 1.0f
            TargetFramerate.FPS_24 -> if (video.fps > 26f) (24f / video.fps).coerceIn(0.45f, 1f) else 1.0f
        }

        val codecFactor = when (config.codec) {
            VideoCodec.H264 -> 1.0f
            VideoCodec.H265 -> 0.70f
            VideoCodec.AV1 -> 0.58f
        }

        val efficiencyFactor = if (config.engine == CompressionEngine.HARDWARE_MEDIACODEC) {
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

        val audioKbps = config.audioMode.bitrateKbps ?: 192
        val audioMb = (audioKbps * effSec) / 8192f

        val estOutMb: Float
        val targetVideoBitrateKbps: Int

        if (config.preset == CompressionPreset.TARGET_SIZE) {
            val clampedTargetMb = config.targetSizeMb.toFloat().coerceIn(1f, max(1f, effOrigMb * 0.95f))
            estOutMb = clampedTargetMb
            val totalKbps = ((clampedTargetMb * 8192f) / effSec).roundToInt()
            targetVideoBitrateKbps = (totalKbps - audioKbps).coerceAtLeast(180)
        } else {
            // Re-encoding already heavily compressed HEVC/AV1 needs a conservative factor
            val sourceNormalized = if (video.videoCodec.contains("hevc", true) ||
                video.videoCodec.contains("265", true) ||
                video.videoCodec.contains("av1", true)
            ) 0.62f else 0.43f

            val rawVideoMb = effOrigMb * sourceNormalized * resFactor * fpsFactor *
                codecFactor * efficiencyFactor * rfScale
            estOutMb = (rawVideoMb + audioMb).coerceIn(0.4f, max(0.5f, effOrigMb * 0.94f))
            targetVideoBitrateKbps = (((estOutMb - audioMb).coerceAtLeast(0.2f) * 8192f) / effSec)
                .roundToInt()
                .coerceAtLeast(350)
        }

        val savingsPct = ((1f - (estOutMb / effOrigMb)) * 100f).roundToInt().coerceIn(3, 96)

        val outShort = targetShort?.let { min(video.shortSide, it) } ?: video.shortSide
        val estFpsSpeed = if (config.engine == CompressionEngine.HARDWARE_MEDIACODEC) {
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

    fun buildScaleFilter(video: VideoInfo, targetResolution: TargetResolution): String? {
        val targetShort = targetResolution.shortSidePx ?: return null
        if (video.shortSide <= targetShort) return null
        // Preserve aspect ratio & force even dimensions (-2) on whichever axis is scaled.
        return if (video.width >= video.height) {
            "scale=-2:'min(ih,$targetShort)'"
        } else {
            "scale='min(iw,$targetShort)':-2"
        }
    }

    fun buildFfmpegArguments(
        inputPath: String,
        outputPath: String,
        video: VideoInfo,
        config: CompressionConfig,
        preview5s: Boolean = false,
        detectedCrop: String? = null,
        maxThreads: Int? = null,
        useAomForAv1: Boolean = false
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

        // Explicit stream mapping avoids data/timecode/motion tracks crashing MP4/MOV/MKV muxers
        args.add("-map")
        args.add("0:v:0")
        if (config.audioMode != AudioMode.MUTE) {
            args.add("-map")
            args.add("0:a:0?")
        }

        val vfParts = mutableListOf<String>()
        if (config.autoCrop && !detectedCrop.isNullOrBlank()) {
            vfParts.add(detectedCrop)
        }
        buildScaleFilter(video, config.resolution)?.let { vfParts.add(it) }
        if (vfParts.isNotEmpty()) {
            args.add("-vf")
            args.add(vfParts.joinToString(","))
        }

        // Video encoder & rate control
        val est = estimate(video, config)
        when (config.codec) {
            VideoCodec.H264 -> {
                args.add("-c:v")
                args.add("libx264")
                if (config.preset == CompressionPreset.TARGET_SIZE) {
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
                args.add("-profile:v")
                args.add("high")
                args.add("-pix_fmt")
                args.add("yuv420p")
            }

            VideoCodec.H265 -> {
                args.add("-c:v")
                args.add("libx265")
                if (config.preset == CompressionPreset.TARGET_SIZE) {
                    args.add("-b:v")
                    args.add("${est.targetVideoBitrateKbps}k")
                } else {
                    args.add("-crf")
                    args.add(config.rf.toString())
                }
                args.add("-preset")
                args.add(config.speed.ffmpegPreset)
                args.add("-pix_fmt")
                args.add("yuv420p")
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
                    if (config.preset == CompressionPreset.TARGET_SIZE) {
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
                args.add("yuv420p")
            }
        }

        // Framerate
        when (config.framerate) {
            TargetFramerate.VFR_ORIGINAL -> {
                args.add("-fps_mode")
                args.add("vfr")
            }
            TargetFramerate.FPS_30, TargetFramerate.FPS_24 -> {
                args.add("-r")
                args.add(config.framerate.fps.toString())
            }
        }

        // Thermal-aware thread limiting
        if (maxThreads != null && maxThreads > 0) {
            args.add("-threads")
            args.add(maxThreads.toString())
        }

        // Audio
        when (config.audioMode) {
            AudioMode.MUTE -> args.add("-an")
            AudioMode.COPY -> {
                args.add("-c:a")
                args.add("copy")
            }
            AudioMode.AAC_96, AudioMode.AAC_128, AudioMode.AAC_192 -> {
                args.add("-c:a")
                args.add("aac")
                args.add("-b:a")
                args.add("${config.audioMode.bitrateKbps}k")
                args.add("-ac")
                args.add("2")
            }
        }

        if (config.fastStart && config.container != OutputContainer.MKV) {
            args.add("-movflags")
            args.add("+faststart")
        }

        args.add(outputPath)
        return args
    }

    fun formatDisplayCommand(video: VideoInfo, config: CompressionConfig): String {
        return if (config.engine == CompressionEngine.HARDWARE_MEDIACODEC && config.container == OutputContainer.MP4) {
            val est = estimate(video, config)
            val mime = when (config.codec) {
                VideoCodec.H264 -> "video/avc"
                VideoCodec.H265 -> "video/hevc"
                VideoCodec.AV1 -> "video/av01"
            }
            "Media3 Transformer • $mime • ${config.container.label} • ~${est.targetVideoBitrateKbps}kbps • ${config.resolution.name}"
        } else {
            val args = buildFfmpegArguments(
                inputPath = "\"${video.displayName}\"",
                outputPath = "\"out_compressed.${config.container.ext}\"",
                video = video,
                config = config
            )
            "ffmpeg " + args.joinToString(" ")
        }
    }

    private fun formatSecArg(sec: Float): String {
        return String.format(java.util.Locale.US, "%.2f", sec)
    }
}
