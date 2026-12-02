package com.pocketbrake.app.engine

import com.pocketbrake.app.model.AudioMode
import com.pocketbrake.app.model.CompressionConfig
import com.pocketbrake.app.model.CompressionEngine
import com.pocketbrake.app.model.CompressionPreset
import com.pocketbrake.app.model.EncoderSpeed
import com.pocketbrake.app.model.OutputContainer
import com.pocketbrake.app.model.TargetFramerate
import com.pocketbrake.app.model.TargetResolution
import com.pocketbrake.app.model.VideoCodec
import com.pocketbrake.app.model.VideoInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HandBrakeCommandBuilderTest {

    private fun sample4k() = VideoInfo(
        uri = null,
        displayName = "Vacation_4K.mp4",
        sizeBytes = 485L * 1024L * 1024L,
        durationMs = 138_000L,
        width = 3840,
        height = 2160,
        fps = 60f,
        videoCodec = "h264",
        bitrateBps = 28_000_000L
    )

    private fun samplePortrait() = VideoInfo(
        uri = null,
        displayName = "Reel_Portrait.mp4",
        sizeBytes = 90L * 1024L * 1024L,
        durationMs = 45_000L,
        width = 1080,
        height = 1920,
        fps = 60f,
        videoCodec = "h264",
        bitrateBps = 16_000_000L
    )

    @Test
    fun defaultsUseX264SoftwareAndBalancedPreset() {
        val cfg = CompressionConfig()
        assertEquals(CompressionPreset.BALANCED, cfg.preset)
        assertEquals(CompressionEngine.SOFTWARE_FFMPEG, cfg.engine)
        assertEquals(VideoCodec.H264, cfg.codec)
        assertEquals(OutputContainer.MP4, cfg.container)
        assertEquals(23, cfg.rf)
        assertEquals(TargetResolution.P1080, cfg.resolution)
    }

    @Test
    fun allPresetsKeepH264AsDefaultCodec() {
        val base = CompressionConfig(codec = VideoCodec.H265)
        for (preset in CompressionPreset.entries) {
            val applied = HandBrakeCommandBuilder.applyPreset(base, preset)
            assertEquals("Preset $preset should default to H.264", VideoCodec.H264, applied.codec)
        }
    }

    @Test
    fun buildFfmpegArgsForDefaultX264IncludesCrfPresetFaststartAndLandscapeScale() {
        val video = sample4k()
        val cfg = CompressionConfig()
        val args = HandBrakeCommandBuilder.buildFfmpegArguments(
            inputPath = "/in.mp4",
            outputPath = "/out.mp4",
            video = video,
            config = cfg
        )
        assertTrue(args.contains("libx264"))
        assertFalse(args.contains("libx265"))
        assertTrue(args.contains("-crf"))
        assertTrue(args.contains("23"))
        assertTrue(args.contains("scale=-2:'min(ih,1080)'"))
        assertTrue(args.contains("+faststart"))
        assertTrue(args.contains("-fps_mode"))
        assertTrue(args.contains("vfr"))
    }

    @Test
    fun buildScaleFilterHandlesPortraitVideosByShortSide() {
        val portrait = samplePortrait()
        val scale = HandBrakeCommandBuilder.buildScaleFilter(portrait, TargetResolution.P720)
        assertEquals("scale='min(iw,720)':-2", scale)
    }

    @Test
    fun buildScaleFilterSupports360pTarget() {
        val video = sample4k()
        val portrait = samplePortrait()
        assertEquals("scale=-2:'min(ih,360)'", HandBrakeCommandBuilder.buildScaleFilter(video, TargetResolution.P360))
        assertEquals("scale='min(iw,360)':-2", HandBrakeCommandBuilder.buildScaleFilter(portrait, TargetResolution.P360))
    }

    @Test
    fun buildFfmpegArgsForHevcIncludesHvc1TagForMp4Compatibility() {
        val video = sample4k()
        val cfg = CompressionConfig(codec = VideoCodec.H265, rf = 24, speed = EncoderSpeed.MEDIUM)
        val args = HandBrakeCommandBuilder.buildFfmpegArguments("/in.mp4", "/out.mp4", video, cfg)
        assertTrue(args.contains("libx265"))
        assertTrue(args.contains("-tag:v"))
        assertTrue(args.contains("hvc1"))
        assertTrue(args.contains("medium"))
    }

    @Test
    fun buildFfmpegArgsForMkvOmitsFaststartAndHvc1Tag() {
        val video = sample4k()
        val cfg = CompressionConfig(
            codec = VideoCodec.H265,
            container = OutputContainer.MKV,
            fastStart = true
        )
        val args = HandBrakeCommandBuilder.buildFfmpegArguments("/in.mp4", "/out.mkv", video, cfg)
        assertTrue(args.contains("libx265"))
        assertFalse(args.contains("-movflags"))
        assertFalse(args.contains("+faststart"))
        assertFalse(args.contains("-tag:v"))
        assertFalse(args.contains("hvc1"))
    }

    @Test
    fun buildFfmpegArgsForTrimUsesStartAndExactClipDuration() {
        val video = sample4k()
        val cfg = CompressionConfig(
            trimStartMs = 10_000L,
            trimEndMs = 35_000L
        )
        val args = HandBrakeCommandBuilder.buildFfmpegArguments("/in.mp4", "/out.mp4", video, cfg)
        val ssIdx = args.indexOf("-ss")
        val tIdx = args.indexOf("-t")
        val iIdx = args.indexOf("-i")
        assertTrue(ssIdx >= 0)
        assertTrue(tIdx > ssIdx)
        assertTrue(iIdx > tIdx)
        assertEquals("10.00", args[ssIdx + 1])
        assertEquals("25.00", args[tIdx + 1])
        assertFalse(args.contains("-to"))
    }

    @Test
    fun buildFfmpegArgsExplicitlyMapsVideoAndOptionalAudioStream() {
        val video = sample4k()
        val withAudio = HandBrakeCommandBuilder.buildFfmpegArguments(
            "/in.mp4",
            "/out.mp4",
            video,
            CompressionConfig(audioMode = AudioMode.AAC_128)
        )
        assertTrue(withAudio.contains("-map"))
        assertTrue(withAudio.contains("0:v:0"))
        assertTrue(withAudio.contains("0:a:0?"))

        val muted = HandBrakeCommandBuilder.buildFfmpegArguments(
            "/in.mp4",
            "/out.mp4",
            video,
            CompressionConfig(audioMode = AudioMode.MUTE)
        )
        assertTrue(muted.contains("0:v:0"))
        assertFalse(muted.contains("0:a:0?"))
        assertTrue(muted.contains("-an"))
    }

    @Test
    fun buildFfmpegArgsForTargetSizeUsesCalculatedBitrateAndAudioMute() {
        val video = sample4k()
        val cfg = CompressionConfig(
            preset = CompressionPreset.TARGET_SIZE,
            targetSizeMb = 30,
            audioMode = AudioMode.MUTE,
            framerate = TargetFramerate.FPS_30
        )
        val args = HandBrakeCommandBuilder.buildFfmpegArguments("/in.mp4", "/out.mp4", video, cfg)
        assertTrue(args.contains("-b:v"))
        assertFalse(args.contains("-crf"))
        assertTrue(args.contains("-an"))
        assertTrue(args.contains("-r"))
        assertTrue(args.contains("30"))
    }

    @Test
    fun buildFfmpegArgsFor5sPreviewUsesMidpointAndFiveSeconds() {
        val video = sample4k()
        val cfg = CompressionConfig()
        val args = HandBrakeCommandBuilder.buildFfmpegArguments(
            inputPath = "/in.mp4",
            outputPath = "/preview.mp4",
            video = video,
            config = cfg,
            preview5s = true
        )
        assertTrue(args.contains("-ss"))
        assertTrue(args.contains("-t"))
        assertTrue(args.contains("5.00"))
    }

    @Test
    fun estimateReflectsQualityCodecAndHardwareTradeoffs() {
        val video = sample4k()
        val x264HighQ = HandBrakeCommandBuilder.estimate(video, CompressionConfig(rf = 18, codec = VideoCodec.H264))
        val x264Small = HandBrakeCommandBuilder.estimate(video, CompressionConfig(rf = 28, codec = VideoCodec.H264))
        val hevcSame = HandBrakeCommandBuilder.estimate(video, CompressionConfig(rf = 23, codec = VideoCodec.H265))
        val x264Mid = HandBrakeCommandBuilder.estimate(video, CompressionConfig(rf = 23, codec = VideoCodec.H264))
        val hwMid = HandBrakeCommandBuilder.estimate(
            video,
            CompressionConfig(rf = 23, engine = CompressionEngine.HARDWARE_MEDIACODEC)
        )

        assertTrue(x264HighQ.estimatedOutputMb > x264Small.estimatedOutputMb)
        assertTrue(hevcSame.estimatedOutputMb < x264Mid.estimatedOutputMb)
        assertTrue(hwMid.estimatedSpeedFps > x264Mid.estimatedSpeedFps * 2)
        assertTrue(hwMid.estimatedOutputMb > x264Mid.estimatedOutputMb)
    }
}
