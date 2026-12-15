package com.pocketbrake.app.engine

import com.pocketbrake.app.data.UpdateChecker
import com.pocketbrake.app.model.AppLanguage
import com.pocketbrake.app.model.AspectCropPreset
import com.pocketbrake.app.model.AudioCodecChoice
import com.pocketbrake.app.model.AudioMode
import com.pocketbrake.app.model.AudioSampleRate
import com.pocketbrake.app.model.CompressionConfig
import com.pocketbrake.app.model.CompressionEngine
import com.pocketbrake.app.model.CompressionPreset
import com.pocketbrake.app.model.CompressionRecord
import com.pocketbrake.app.model.DenoiseLevel
import com.pocketbrake.app.model.EncoderSpeed
import com.pocketbrake.app.model.EncoderTune
import com.pocketbrake.app.model.FramerateMode
import com.pocketbrake.app.model.OutputContainer
import com.pocketbrake.app.model.OutputMode
import com.pocketbrake.app.model.ResolutionTierState
import com.pocketbrake.app.model.SubtitleMode
import com.pocketbrake.app.model.TargetFramerate
import com.pocketbrake.app.model.TargetResolution
import com.pocketbrake.app.model.VideoCodec
import com.pocketbrake.app.model.VideoInfo
import com.pocketbrake.app.model.VideoRotation
import com.pocketbrake.app.ui.i18n.AppStrings
import com.pocketbrake.app.ui.i18n.AppUiExtras
import com.pocketbrake.app.ui.i18n.stringsFor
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
        assertEquals(26, cfg.rf)
        assertEquals(EncoderSpeed.MEDIUM, cfg.speed)
        assertEquals(TargetResolution.P720, cfg.resolution)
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
        assertTrue(args.contains("26"))
        assertTrue(args.contains("scale=-2:'min(ih,720)'"))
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

    @Test
    fun availableResolutionsMarksOptimalGreenAndLimitsUpscaleToOneStep() {
        val v720 = sample4k().copy(width = 1280, height = 720)
        val choices = HandBrakeCommandBuilder.availableResolutions(v720)
        assertEquals(
            listOf(
                TargetResolution.ORIGINAL,
                TargetResolution.P360,
                TargetResolution.P480,
                TargetResolution.P720,
                TargetResolution.P1080
            ),
            choices.map { it.resolution }
        )
        assertEquals(ResolutionTierState.OPTIMAL, choices.first { it.resolution == TargetResolution.P480 }.state)
        assertEquals(ResolutionTierState.UPSCALE_WARN, choices.first { it.resolution == TargetResolution.P1080 }.state)
        assertFalse(choices.any { it.resolution == TargetResolution.P2160 })
    }

    @Test
    fun buildFfmpegArgsSupportsHandBrakeTuneDenoiseRotateSpeedAndPrivacyMetadata() {
        val v = sample4k()
        val cfg = CompressionConfig(
            tune = EncoderTune.ANIMATION,
            denoise = DenoiseLevel.MEDIUM,
            sharpen = true,
            rotation = VideoRotation.R90,
            flipHorizontal = true,
            aspectCrop = AspectCropPreset.R9_16,
            speedMultiplier = 3.0f,
            framerateMode = FramerateMode.CFR,
            audioCodec = AudioCodecChoice.OPUS,
            audioMono = true,
            audioNormalize = true,
            stripMetadata = true
        )
        val args = HandBrakeCommandBuilder.buildFfmpegArguments("/in.mp4", "/out.mkv", v, cfg)
        val vf = args[args.indexOf("-vf") + 1]
        val af = args[args.indexOf("-af") + 1]
        assertTrue(vf.contains("transpose=1"))
        assertTrue(vf.contains("hflip"))
        assertTrue(vf.contains("hqdn3d="))
        assertTrue(vf.contains("unsharp="))
        assertTrue(vf.contains("setpts="))
        assertTrue(af.contains("atempo=2.0"))
        assertTrue(af.contains("dynaudnorm"))
        assertTrue(args.contains("-tune"))
        assertTrue(args.contains("animation"))
        assertTrue(args.contains("cfr"))
        assertTrue(args.contains("libopus"))
        assertTrue(args.contains("-map_metadata"))
        assertTrue(args.contains("-1"))
    }

    @Test
    fun buildFfmpegArgsSupportsLosslessTrimAudioExtractAndGif() {
        val v = sample4k()
        val losslessArgs = HandBrakeCommandBuilder.buildFfmpegArguments(
            "/in.mp4",
            "/out.mp4",
            v,
            CompressionConfig(outputMode = OutputMode.LOSSLESS_TRIM, trimStartMs = 5_000L, trimEndMs = 15_000L)
        )
        assertTrue(losslessArgs.contains("-c"))
        assertTrue(losslessArgs.contains("copy"))

        val mp3Args = HandBrakeCommandBuilder.buildFfmpegArguments(
            "/in.mp4",
            "/out.mp3",
            v,
            CompressionConfig(outputMode = OutputMode.EXTRACT_AUDIO_MP3)
        )
        assertTrue(mp3Args.contains("-vn"))
        assertTrue(mp3Args.contains("libmp3lame"))

        val gifArgs = HandBrakeCommandBuilder.buildFfmpegArguments(
            "/in.mp4",
            "/out.gif",
            v,
            CompressionConfig(outputMode = OutputMode.EXPORT_GIF)
        )
        assertTrue(gifArgs.contains("-loop"))
        assertTrue(gifArgs.joinToString(" ").contains("palettegen"))
    }

    @Test
    fun defaultConfigPreservesOriginalSubtitlesAndDoesNotForceSwWithoutSubtitleStream() {
        val cfg = CompressionConfig()
        assertEquals(SubtitleMode.COPY, cfg.subtitleMode)
        val noSubVideo = sample4k().copy(subtitleTrackCount = 0)
        val withSubVideo = sample4k().copy(subtitleTrackCount = 1)
        assertFalse(HandBrakeCommandBuilder.requiresSoftwareEngine(cfg, noSubVideo))
        assertTrue(HandBrakeCommandBuilder.requiresSoftwareEngine(cfg, withSubVideo))
    }

    @Test
    fun updateCheckerComparesSemverTagsAccurately() {
        assertTrue(UpdateChecker.isRemoteVersionNewer("v0.2.1", "0.2.0"))
        assertTrue(UpdateChecker.isRemoteVersionNewer("v1.0.0", "0.9.9"))
        assertFalse(UpdateChecker.isRemoteVersionNewer("v0.2.0", "0.2.0"))
        assertFalse(UpdateChecker.isRemoteVersionNewer("v0.1.9", "0.2.0"))
    }

    @Test
    fun optimalResolutionsFor1080pStepsDownTo720p() {
        val v1080 = samplePortrait()
        val choices = HandBrakeCommandBuilder.availableResolutions(v1080)
        assertEquals(ResolutionTierState.NORMAL, choices.first { it.resolution == TargetResolution.P1080 }.state)
        assertEquals(ResolutionTierState.OPTIMAL, choices.first { it.resolution == TargetResolution.P720 }.state)
        assertEquals(ResolutionTierState.UPSCALE_WARN, choices.first { it.resolution == TargetResolution.P2160 }.state)
        assertEquals(TargetResolution.P720, HandBrakeCommandBuilder.recommendedResolution(v1080))
    }

    @Test
    fun smartAudioRecommendsOneStepLowerForCompressAndPreservesOriginalForExtract() {
        val highAudio = sample4k().copy(audioBitrateKbps = 256, audioCodec = "aac")
        val midAudio = sample4k().copy(audioBitrateKbps = 128, audioCodec = "aac")
        val lowAudio = sample4k().copy(audioBitrateKbps = 64, audioCodec = "aac")

        assertEquals(AudioMode.AAC_128, HandBrakeCommandBuilder.recommendedAudioMode(highAudio))
        assertEquals(AudioMode.AAC_96, HandBrakeCommandBuilder.recommendedAudioMode(midAudio))
        assertEquals(AudioMode.COPY, HandBrakeCommandBuilder.recommendedAudioMode(lowAudio))

        val extractM4a = HandBrakeCommandBuilder.buildFfmpegArguments(
            "/in.mp4",
            "/out.m4a",
            highAudio,
            CompressionConfig(outputMode = OutputMode.EXTRACT_AUDIO_M4A, audioMode = AudioMode.AAC_96)
        )
        assertTrue(extractM4a.contains("-c:a"))
        assertTrue(extractM4a.contains("copy"))

        val extractMp3 = HandBrakeCommandBuilder.buildFfmpegArguments(
            "/in.mp4",
            "/out.mp3",
            highAudio,
            CompressionConfig(outputMode = OutputMode.EXTRACT_AUDIO_MP3, audioMode = AudioMode.AAC_96)
        )
        assertTrue(extractMp3.contains("256k"))
    }

    @Test
    fun appStringsStaysBelowDex255ParameterLimitAndLoadsAllLanguages() {
        for (ctor in AppStrings::class.java.declaredConstructors) {
            assertTrue(
                "AppStrings constructor exceeded DEX safe param ceiling: ${ctor.parameterCount}",
                ctor.parameterCount <= 245
            )
        }
        for (method in AppStrings::class.java.declaredMethods) {
            assertTrue(
                "AppStrings method ${method.name} exceeded DEX safe param ceiling: ${method.parameterCount}",
                method.parameterCount <= 245
            )
        }
        for (ctor in AppUiExtras::class.java.declaredConstructors) {
            assertTrue(
                "AppUiExtras constructor exceeded DEX safe param ceiling: ${ctor.parameterCount}",
                ctor.parameterCount <= 245
            )
        }
        for (lang in AppLanguage.entries) {
            val s = stringsFor(lang)
            assertTrue("Missing appName for $lang", s.appName.isNotBlank())
            assertTrue("Missing navHome for $lang", s.navHome.isNotBlank())
        }
    }

    @Test
    fun neverUpscalesResolutionWhenDefaultIsHigherThanSource() {
        val sd240 = sample4k().copy(width = 426, height = 240)
        val hd720 = sample4k().copy(width = 1280, height = 720)

        assertEquals(
            TargetResolution.ORIGINAL,
            HandBrakeCommandBuilder.clampResolutionForSource(CompressionConfig(resolution = TargetResolution.P1080), sd240).resolution
        )
        assertEquals(
            TargetResolution.P480,
            HandBrakeCommandBuilder.clampResolutionForSource(CompressionConfig(resolution = TargetResolution.P1080), hd720).resolution
        )
        assertEquals(
            TargetResolution.P360,
            HandBrakeCommandBuilder.clampResolutionForSource(CompressionConfig(resolution = TargetResolution.P360), hd720).resolution
        )
    }

    @Test
    fun audioBitrateGatingDisallowsHigherThanSourceAndRecommendsAppropriateMode() {
        val src64 = sample4k().copy(audioBitrateKbps = 64, audioCodec = "aac")
        val src96 = sample4k().copy(audioBitrateKbps = 96, audioCodec = "aac")

        assertFalse(HandBrakeCommandBuilder.isAudioBitrateAllowed(AudioMode.AAC_192, src64.audioBitrateKbps))
        assertFalse(HandBrakeCommandBuilder.isAudioBitrateAllowed(AudioMode.AAC_128, src64.audioBitrateKbps))
        assertFalse(HandBrakeCommandBuilder.isAudioBitrateAllowed(AudioMode.AAC_96, src64.audioBitrateKbps))
        assertTrue(HandBrakeCommandBuilder.isAudioBitrateAllowed(AudioMode.AAC_64, src64.audioBitrateKbps))
        assertTrue(HandBrakeCommandBuilder.isAudioBitrateAllowed(AudioMode.COPY, src64.audioBitrateKbps))
        assertTrue(HandBrakeCommandBuilder.isAudioBitrateAllowed(AudioMode.MUTE, src64.audioBitrateKbps))

        assertEquals(AudioMode.COPY, HandBrakeCommandBuilder.recommendedAudioMode(src64))
        assertEquals(AudioMode.AAC_64, HandBrakeCommandBuilder.recommendedAudioMode(src96))
    }

    @Test
    fun availableFrameratesFollowSourceFrameRateAndSampleRateGatingWorks() {
        val v120 = sample4k().copy(fps = 120f, audioSampleRateHz = 32000)
        val v60 = sample4k().copy(fps = 60f, audioSampleRateHz = 48000)
        val v30 = sample4k().copy(fps = 30f)
        val v24 = sample4k().copy(fps = 24f)

        assertEquals(
            listOf(TargetFramerate.VFR_ORIGINAL, TargetFramerate.FPS_60, TargetFramerate.FPS_30, TargetFramerate.FPS_24),
            HandBrakeCommandBuilder.availableFramerates(v120)
        )
        assertEquals(
            listOf(TargetFramerate.VFR_ORIGINAL, TargetFramerate.FPS_30, TargetFramerate.FPS_24),
            HandBrakeCommandBuilder.availableFramerates(v60)
        )
        assertEquals(
            listOf(TargetFramerate.VFR_ORIGINAL, TargetFramerate.FPS_24),
            HandBrakeCommandBuilder.availableFramerates(v30)
        )
        assertEquals(
            listOf(TargetFramerate.VFR_ORIGINAL),
            HandBrakeCommandBuilder.availableFramerates(v24)
        )

        assertFalse(HandBrakeCommandBuilder.isSampleRateAllowed(AudioSampleRate.HZ_48000, v120.audioSampleRateHz))
        assertFalse(HandBrakeCommandBuilder.isSampleRateAllowed(AudioSampleRate.HZ_44100, v120.audioSampleRateHz))
        assertTrue(HandBrakeCommandBuilder.isSampleRateAllowed(AudioSampleRate.HZ_32000, v120.audioSampleRateHz))
        assertTrue(HandBrakeCommandBuilder.isSampleRateAllowed(AudioSampleRate.AUTO, v120.audioSampleRateHz))
        assertTrue(HandBrakeCommandBuilder.isSampleRateAllowed(AudioSampleRate.HZ_48000, v60.audioSampleRateHz))
    }

    @Test
    fun compressionRecordSignedSizeDeltaTracksGrowthAndSavings() {
        val grew = CompressionRecord(
            id = "grew",
            fileName = "clip.mp4",
            sourceUriString = "",
            outputUriString = "",
            originalBytes = 1000L,
            compressedBytes = 1100L,
            engine = CompressionEngine.SOFTWARE_FFMPEG,
            codec = VideoCodec.H264,
            resolutionLabel = "720p",
            elapsedMs = 1000L,
            timestampMs = 0L
        )
        val shrank = grew.copy(id = "shrank", compressedBytes = 400L)

        assertEquals(10, grew.signedSizeDeltaPercent)
        assertEquals(0, grew.savingsPercent)
        assertEquals(-60, shrank.signedSizeDeltaPercent)
        assertEquals(60, shrank.savingsPercent)
    }

    @Test
    fun smartDefaultsAndLanguageOrderMatchV026() {
        assertEquals(AppLanguage.EN, AppLanguage.entries[0])
        assertEquals(AppLanguage.FA, AppLanguage.entries[1])

        val v1080High = samplePortrait().copy(bitrateBps = 20_000_000L, sizeBytes = 300L * 1024 * 1024)
        val v720Mid = sample4k().copy(width = 1280, height = 720, bitrateBps = 5_000_000L, sizeBytes = 40L * 1024 * 1024)
        val vLowBitrate = sample4k().copy(width = 1280, height = 720, bitrateBps = 1_200_000L, sizeBytes = 8L * 1024 * 1024)

        val d1080 = HandBrakeCommandBuilder.smartDefaultsFor(v1080High)
        val d720 = HandBrakeCommandBuilder.smartDefaultsFor(v720Mid)
        val dLow = HandBrakeCommandBuilder.smartDefaultsFor(vLowBitrate)

        assertEquals(TargetResolution.P720, d1080.resolution)
        assertEquals(28, d1080.rf)
        assertEquals(EncoderSpeed.MEDIUM, d1080.speed)

        assertEquals(TargetResolution.P480, d720.resolution)
        assertEquals(26, d720.rf)
        assertEquals(EncoderSpeed.MEDIUM, d720.speed)

        assertEquals(25, dLow.rf)
    }
}
