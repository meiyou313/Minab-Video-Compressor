package com.pocketbrake.app.engine

import com.pocketbrake.app.data.UpdateChecker
import com.pocketbrake.app.model.AppLanguage
import com.pocketbrake.app.model.AspectCropPreset
import com.pocketbrake.app.model.AudioCodecChoice
import com.pocketbrake.app.model.AudioMode
import com.pocketbrake.app.model.AudioOutputFormat
import com.pocketbrake.app.model.AudioSampleRate
import com.pocketbrake.app.model.AudioSplitMode
import com.pocketbrake.app.model.BlurBoxConfig
import com.pocketbrake.app.model.ColorFilterPreset
import com.pocketbrake.app.model.CompressionConfig
import com.pocketbrake.app.model.CompressionEngine
import com.pocketbrake.app.model.CompressionPreset
import com.pocketbrake.app.model.CompressionRecord
import com.pocketbrake.app.model.CutRange
import com.pocketbrake.app.model.CustomAudioTrackMode
import com.pocketbrake.app.model.DenoiseLevel
import com.pocketbrake.app.model.EncoderSpeed
import com.pocketbrake.app.model.EncoderTune
import com.pocketbrake.app.model.FramerateMode
import com.pocketbrake.app.model.FreeformCropRect
import com.pocketbrake.app.model.ImageResizePreset
import com.pocketbrake.app.model.ImageStudioTab
import com.pocketbrake.app.model.MergeLayout
import com.pocketbrake.app.model.SlideshowCompressionOptions
import com.pocketbrake.app.model.OutputContainer
import com.pocketbrake.app.model.OutputMode
import com.pocketbrake.app.model.ResolutionTierState
import com.pocketbrake.app.model.SubtitleMode
import com.pocketbrake.app.model.TargetFramerate
import com.pocketbrake.app.model.TargetResolution
import com.pocketbrake.app.model.VideoCodec
import com.pocketbrake.app.model.VideoInfo
import com.pocketbrake.app.model.VideoRotation
import com.pocketbrake.app.ui.i18n.AppHelpStrings
import com.pocketbrake.app.ui.i18n.AppStrings
import com.pocketbrake.app.ui.i18n.AppV38Strings
import com.pocketbrake.app.ui.screens.QualityCompareHelper
import com.pocketbrake.app.ui.i18n.AppUiExtras
import com.pocketbrake.app.ui.i18n.AppV3Extras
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
        assertEquals(EncoderSpeed.VERYFAST, cfg.speed)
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
                TargetResolution.P240,
                TargetResolution.P360,
                TargetResolution.P480,
                TargetResolution.P1080
            ),
            choices.map { it.resolution }
        )
        assertEquals(ResolutionTierState.OPTIMAL, choices.first { it.resolution == TargetResolution.ORIGINAL }.state)
        assertFalse(choices.any { it.resolution == TargetResolution.P720 })
        assertEquals(ResolutionTierState.NORMAL, choices.first { it.resolution == TargetResolution.P480 }.state)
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
    fun optimalResolutionsFor1080pKeepsOriginalWithSmartRf() {
        val v1080 = samplePortrait()
        val choices = HandBrakeCommandBuilder.availableResolutions(v1080)
        assertEquals(ResolutionTierState.OPTIMAL, choices.first { it.resolution == TargetResolution.ORIGINAL }.state)
        assertFalse(choices.any { it.resolution == TargetResolution.P1080 })
        assertTrue(choices.any { it.resolution == TargetResolution.P240 })
        assertEquals(ResolutionTierState.UPSCALE_WARN, choices.first { it.resolution == TargetResolution.P2160 }.state)
        assertEquals(TargetResolution.ORIGINAL, HandBrakeCommandBuilder.recommendedResolution(v1080))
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
            CompressionConfig(
                outputMode = OutputMode.EXTRACT_AUDIO_M4A,
                extractAudioFormat = AudioOutputFormat.M4A,
                extractAudioLosslessCopy = true,
                audioMode = AudioMode.AAC_96
            )
        )
        assertTrue(extractM4a.contains("-c:a"))
        assertTrue(extractM4a.contains("copy"))

        val extractMp3 = HandBrakeCommandBuilder.buildFfmpegArguments(
            "/in.mp4",
            "/out.mp3",
            highAudio,
            CompressionConfig(
                outputMode = OutputMode.EXTRACT_AUDIO_MP3,
                extractAudioFormat = AudioOutputFormat.MP3,
                extractAudioBitrateKbps = 256,
                audioMode = AudioMode.AAC_96
            )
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
            TargetResolution.ORIGINAL,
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

        assertEquals(TargetResolution.ORIGINAL, d1080.resolution)
        assertEquals(29, d1080.rf)
        assertEquals(EncoderSpeed.VERYFAST, d1080.speed)

        assertEquals(TargetResolution.ORIGINAL, d720.resolution)
        assertEquals(28, d720.rf)
        assertEquals(EncoderSpeed.VERYFAST, d720.speed)

        assertEquals(28, dLow.rf)
        assertEquals(EncoderSpeed.SLOW, HandBrakeCommandBuilder.smartDefaultsFor(v1080High, defaultSpeed = EncoderSpeed.SLOW).speed)
    }

    @Test
    fun updateCheckerSelectsAbiMatchedApkAsset() {
        val assets = listOf(
            "MinabVideoCompressor-v0.3.0-universal.apk" to "https://example.com/universal.apk",
            "MinabVideoCompressor-v0.3.0-arm64-v8a.apk" to "https://example.com/arm64.apk"
        )
        val (armUrl, armName) = UpdateChecker.selectBestApkAsset(assets, listOf("arm64-v8a", "armeabi-v7a"), "https://example.com/rel")
        assertEquals("https://example.com/arm64.apk", armUrl)
        assertTrue(armName.contains("arm64"))

        val (uniUrl, uniName) = UpdateChecker.selectBestApkAsset(assets, listOf("armeabi-v7a"), "https://example.com/rel")
        assertEquals("https://example.com/universal.apk", uniUrl)
        assertTrue(uniName.contains("universal"))

        val (fbUrl, fbName) = UpdateChecker.selectBestApkAsset(emptyList(), listOf("arm64-v8a"), "https://example.com/rel")
        assertEquals("https://example.com/rel", fbUrl)
        assertEquals("", fbName)
    }

    @Test
    fun v030RemuxAndSubtitleExtractionArgs() {
        val vAac = sample4k().copy(audioCodec = "aac", subtitleTrackCount = 1)
        val remuxCopy = HandBrakeCommandBuilder.buildFfmpegArguments(
            "/in.mkv", "/out.mp4", vAac,
            CompressionConfig(outputMode = OutputMode.LOSSLESS_REMUX, container = OutputContainer.MP4)
        )
        assertTrue(remuxCopy.contains("-c:v") && remuxCopy.contains("copy"))
        assertTrue(remuxCopy.contains("-c:a") && remuxCopy.contains("copy"))
        assertTrue(remuxCopy.contains("+faststart"))

        val vDts = sample4k().copy(audioCodec = "dts")
        val remuxTranscodeAudio = HandBrakeCommandBuilder.buildFfmpegArguments(
            "/in.mkv", "/out.mp4", vDts,
            CompressionConfig(outputMode = OutputMode.LOSSLESS_REMUX, container = OutputContainer.MP4)
        )
        assertTrue(remuxTranscodeAudio.contains("-c:v") && remuxTranscodeAudio.contains("copy"))
        assertTrue(remuxTranscodeAudio.contains("aac"))

        val subArgs = HandBrakeCommandBuilder.buildFfmpegArguments(
            "/in.mkv", "/out.srt", vAac,
            CompressionConfig(outputMode = OutputMode.EXTRACT_SUBTITLES)
        )
        assertEquals(listOf("-y", "-i", "/in.mkv", "-map", "0:s:0", "-c:s", "srt", "/out.srt"), subArgs)
    }

    @Test
    fun v030CutMiddleBlurFitBlurBoxAndFilters() {
        val v = sample4k()
        val cutArgs = HandBrakeCommandBuilder.buildFfmpegArguments(
            "/in.mp4", "/out.mp4", v,
            CompressionConfig(cutMiddle = true, trimStartMs = 10_000L, trimEndMs = 30_000L)
        )
        assertFalse(cutArgs.contains("-ss"))
        assertTrue(cutArgs.contains("-filter_complex"))
        val cutFc = cutArgs[cutArgs.indexOf("-filter_complex") + 1]
        assertTrue(cutFc.contains("trim=start=0:end=10.00"))
        assertTrue(cutFc.contains("concat=n=2"))

        val blurFitArgs = HandBrakeCommandBuilder.buildFfmpegArguments(
            "/in.mp4", "/out.mp4", v,
            CompressionConfig(aspectCrop = AspectCropPreset.R9_16, blurBackgroundFit = true)
        )
        val bfFc = blurFitArgs[blurFitArgs.indexOf("-filter_complex") + 1]
        assertTrue(bfFc.contains("boxblur"))
        assertTrue(bfFc.contains("overlay"))

        val blurBoxArgs = HandBrakeCommandBuilder.buildFfmpegArguments(
            "/in.mp4", "/out.mp4", v,
            CompressionConfig(blurBox = BlurBoxConfig(enabled = true, keyframeEnabled = true, x = 0.1f, y = 0.2f, endX = 0.5f, endY = 0.6f))
        )
        val bbFc = blurBoxArgs[blurBoxArgs.indexOf("-filter_complex") + 1]
        assertTrue(bbFc.contains("boxblur") && bbFc.contains("crop=") && bbFc.contains("min(1,t/"))

        val fxArgs = HandBrakeCommandBuilder.buildFfmpegArguments(
            "/in.mp4", "/out.mp4", v,
            CompressionConfig(
                flipVertical = true,
                vignette = true,
                fadeInOutSec = 1.0f,
                colorPreset = ColorFilterPreset.VINTAGE,
                freeformCrop = FreeformCropRect(0.1f, 0.1f, 0.8f, 0.9f),
                audioDenoise = true
            )
        )
        val vf = fxArgs[fxArgs.indexOf("-vf") + 1]
        val af = fxArgs[fxArgs.indexOf("-af") + 1]
        assertTrue(vf.contains("vflip"))
        assertTrue(vf.contains("vignette="))
        assertTrue(vf.contains("fade=t=in"))
        assertTrue(vf.contains("colorchannelmixer="))
        assertTrue(vf.contains("crop=w="))
        assertTrue(af.contains("afftdn"))
    }

    @Test
    fun audioAutoSplitAndImageResizeHelpers() {
        val equalParts = AudioStudioEngine.computeAudioSplitSegments(180f, AudioSplitMode.EQUAL_PARTS, partsCount = 3)
        assertEquals(3, equalParts.size)
        assertEquals(60f, equalParts[0].durationSec, 0.05f)
        assertEquals(120f, equalParts[2].startSec, 0.05f)

        val byDur = AudioStudioEngine.computeAudioSplitSegments(130f, AudioSplitMode.BY_DURATION, chunkDurationSec = 60)
        assertEquals(3, byDur.size)
        assertEquals(10f, byDur.last().durationSec, 0.05f)

        val byMb = AudioStudioEngine.computeAudioSplitSegments(1200f, AudioSplitMode.BY_MAX_MB, maxSizeMb = 5f, effectiveBitrateKbps = 128)
        assertTrue(byMb.size >= 3)
        assertTrue(byMb.first().durationSec < 320f)

        assertEquals(1920 to 1080, ImageStudioEngine.computeResizedDimensions(3840, 2160, ImageResizePreset.P1920))
        assertEquals(500 to 250, ImageStudioEngine.computeResizedDimensions(1000, 500, ImageResizePreset.HALF))
        assertEquals(800 to 400, ImageStudioEngine.computeResizedDimensions(1600, 800, ImageResizePreset.CUSTOM, customW = 800))

        for (ctor in AppV3Extras::class.java.declaredConstructors) {
            assertTrue("AppV3Extras exceeded DEX safe param ceiling: ${ctor.parameterCount}", ctor.parameterCount <= 245)
        }
        assertTrue(stringsFor(AppLanguage.EN).v3.newUpdateBanner.isNotBlank())
        assertTrue(stringsFor(AppLanguage.FA).v3.newUpdateBanner.isNotBlank())
    }

    @Test
    fun v031SmartAudioDefaultsAndFreeformCropMode() {
        assertEquals(64, AudioStudioEngine.smartDefaultAudioBitrateKbps(320))
        assertEquals(64, AudioStudioEngine.smartDefaultAudioBitrateKbps(256))
        assertEquals(48, AudioStudioEngine.smartDefaultAudioBitrateKbps(128))
        assertEquals(32, AudioStudioEngine.smartDefaultAudioBitrateKbps(96))
        assertTrue(AudioStudioEngine.smartDefaultAudioBitrateKbps(32) in 16..28)
        assertEquals(16, AudioStudioEngine.smartDefaultAudioBitrateKbps(16))

        assertEquals(64, AudioStudioEngine.maxAllowedAudioBitrateKbps(64))
        assertEquals(320, AudioStudioEngine.maxAllowedAudioBitrateKbps(320))
        assertEquals(320, AudioStudioEngine.maxAllowedAudioBitrateKbps(512))
        assertEquals(32, AudioStudioEngine.maxAllowedAudioBitrateKbps(20))

        val v = sample4k()
        val cropDefaults = HandBrakeCommandBuilder.smartDefaultsFor(v, OutputMode.FREEFORM_CROP)
        assertEquals(TargetResolution.ORIGINAL, cropDefaults.resolution)
        assertEquals(21, cropDefaults.rf)
        assertEquals(AudioMode.COPY, cropDefaults.audioMode)
        val cropArgs = HandBrakeCommandBuilder.buildFfmpegArguments(
            "/in.mp4", "/out.mp4", v,
            cropDefaults.copy(freeformCrop = FreeformCropRect(0.1f, 0.1f, 0.8f, 0.9f))
        )
        assertTrue(cropArgs.contains("-vf") && cropArgs[cropArgs.indexOf("-vf") + 1].contains("crop=w="))
        assertTrue(cropArgs.contains("-c:a") && cropArgs.contains("copy"))
    }

    @Test
    fun v032MultiCutMiddleAndLosslessTrimEstimate() {
        val v = sample4k().copy(durationMs = 60_000L, sizeBytes = 60L * 1024L * 1024L)
        val cuts = listOf(
            CutRange(10_000L, 20_000L),
            CutRange(35_000L, 45_000L)
        )
        val kept = HandBrakeCommandBuilder.computeKeptSegments(60_000L, cuts)
        assertEquals(listOf(0L to 10_000L, 20_000L to 35_000L, 45_000L to 60_000L), kept)

        val effSec = HandBrakeCommandBuilder.effectiveDurationSec(60_000L, 0L, null, 1f, true, cuts)
        assertEquals(40f, effSec, 0.2f)

        val cfg = CompressionConfig(
            outputMode = OutputMode.LOSSLESS_TRIM,
            cutMiddle = true,
            cutRanges = cuts
        )
        val args = HandBrakeCommandBuilder.buildFfmpegArguments("/in.mp4", "/out.mp4", v, cfg)
        assertTrue(args.contains("-filter_complex"))
        val fc = args[args.indexOf("-filter_complex") + 1]
        assertTrue(fc.contains("concat=n=3:v=1:a=0"))
        assertTrue(fc.contains("trim=start=0:end=10.00"))
        assertTrue(args.contains("18"))
        assertTrue(args.contains("veryfast"))

        val est = HandBrakeCommandBuilder.estimate(v, cfg)
        assertTrue("Expected ~38-40 MB after cutting 20s of 60s, got ${est.estimatedOutputMb}", est.estimatedOutputMb in 34f..42f)
    }

    @Test
    fun v032HardwareCropLosslessMergeAndExtractAudio() {
        val v1 = sample4k().copy(width = 1920, height = 1080, videoCodec = "h264", audioTrackCount = 1)
        val v2 = sample4k().copy(width = 1920, height = 1080, videoCodec = "avc1", audioTrackCount = 1)
        val vDiffRes = v2.copy(width = 1280, height = 720)

        // Hardware crop eligibility + NDC conversion
        val cropCfg = HandBrakeCommandBuilder.smartDefaultsFor(v1, OutputMode.FREEFORM_CROP)
            .copy(freeformCrop = FreeformCropRect(0.25f, 0.1f, 0.75f, 0.9f))
        assertTrue(HandBrakeCommandBuilder.canUseHardwareCrop(cropCfg, v1))
        assertFalse(HandBrakeCommandBuilder.requiresSoftwareEngine(cropCfg, v1))
        val ndc = HardwareMedia3Compressor.toMedia3CropNdc(cropCfg.freeformCrop)
        assertEquals(-0.5f, ndc[0], 0.01f)
        assertEquals(0.5f, ndc[1], 0.01f)
        assertEquals(-0.8f, ndc[2], 0.01f)
        assertEquals(0.8f, ndc[3], 0.01f)

        // Lossless concat merge rules
        val mergeCfg = HandBrakeCommandBuilder.smartDefaultsFor(v1, OutputMode.MERGE_VIDEOS)
        assertTrue(HandBrakeCommandBuilder.canLosslessConcatMerge(listOf(v1, v2), mergeCfg))
        assertFalse(HandBrakeCommandBuilder.canLosslessConcatMerge(listOf(v1, vDiffRes), mergeCfg))
        assertFalse(HandBrakeCommandBuilder.canLosslessConcatMerge(listOf(v1, v2), mergeCfg.copy(mergeLayout = MergeLayout.SIDE_BY_SIDE)))
        assertFalse(HandBrakeCommandBuilder.canLosslessConcatMerge(listOf(v1, v2), mergeCfg.copy(mergeCrossfadeSec = 0.5f)))
        assertFalse(HandBrakeCommandBuilder.canLosslessConcatMerge(listOf(v1, v2), mergeCfg.copy(mergeForceReencode = true)))

        val mergeEst = HandBrakeCommandBuilder.estimateMerge(listOf(v1, v2), mergeCfg)
        assertEquals(v1.sizeMb + v2.sizeMb, mergeEst.estimatedOutputMb, 0.5f)

        // Extract Audio MP3 default + controls + estimate
        val extractDefaults = HandBrakeCommandBuilder.smartDefaultsFor(v1, OutputMode.EXTRACT_AUDIO_MP3)
        assertEquals(OutputMode.EXTRACT_AUDIO_MP3, extractDefaults.outputMode)
        assertEquals(AudioOutputFormat.MP3, extractDefaults.extractAudioFormat)
        val extractArgs = HandBrakeCommandBuilder.buildFfmpegArguments(
            "/in.mp4", "/out.mp3", v1,
            extractDefaults.copy(
                extractAudioBitrateKbps = 96,
                speedMultiplier = 1.5f,
                extractAudioBoostDb = 6f,
                audioDenoise = true,
                audioNormalize = true,
                audioMono = true
            )
        )
        assertTrue(extractArgs.contains("libmp3lame"))
        assertTrue(extractArgs.contains("96k"))
        assertTrue(extractArgs.contains("-ac") && extractArgs.contains("1"))
        val af = extractArgs[extractArgs.indexOf("-af") + 1]
        assertTrue(af.contains("afftdn") && af.contains("atempo=1.500") && af.contains("volume=6.0dB") && af.contains("dynaudnorm"))

        // Guard AppV3Extras and AppStrings DEX param count & new v0.3.2 strings
        for (ctor in AppStrings::class.java.declaredConstructors) {
            assertTrue("AppStrings exceeded DEX ceiling: ${ctor.parameterCount}", ctor.parameterCount <= 245)
        }
        for (ctor in AppV3Extras::class.java.declaredConstructors) {
            assertTrue("AppV3Extras exceeded DEX ceiling: ${ctor.parameterCount}", ctor.parameterCount <= 245)
        }
        assertTrue(stringsFor(AppLanguage.EN).v3.fontSahelLabel.isNotBlank())
        assertTrue(stringsFor(AppLanguage.FA).v3.mergeInstantLosslessBadge.isNotBlank())
        assertTrue(stringsFor(AppLanguage.FA).v3.audioCompareOriginal.isNotBlank())
    }

    @Test
    fun v033LosslessTrimCropBitrateCapAndMergeMute() {
        val vLow = sample4k().copy(
            width = 1280,
            height = 720,
            bitrateBps = 800_000L,
            audioBitrateKbps = 96,
            sizeBytes = 6L * 1024 * 1024,
            durationMs = 60_000L,
            videoCodec = "h264",
            audioTrackCount = 1
        )
        val vLow2 = vLow.copy(displayName = "second.mp4")

        // 1) LOSSLESS_TRIM: lossless (-c copy) when trimForceReencode=false, re-encode when true
        val trimLossless = HandBrakeCommandBuilder.smartDefaultsFor(vLow, OutputMode.LOSSLESS_TRIM)
        assertFalse(trimLossless.trimForceReencode)
        val trimCopyArgs = HandBrakeCommandBuilder.buildFfmpegArguments("/in.mp4", "/out.mp4", vLow, trimLossless)
        assertTrue(trimCopyArgs.contains("-c") && trimCopyArgs.contains("copy"))
        val trimReencodeArgs = HandBrakeCommandBuilder.buildFfmpegArguments(
            "/in.mp4", "/out.mp4", vLow,
            trimLossless.copy(trimForceReencode = true, rf = 26, speed = EncoderSpeed.MEDIUM)
        )
        assertTrue(trimReencodeArgs.contains("libx264") && trimReencodeArgs.contains("26") && trimReencodeArgs.contains("medium"))

        // 2) FREEFORM_CROP proportional bitrate cap never bloats an 800 kbps source to 2.5 Mbps
        val cropCfg = HandBrakeCommandBuilder.smartDefaultsFor(vLow, OutputMode.FREEFORM_CROP)
            .copy(freeformCrop = FreeformCropRect(0.1f, 0.1f, 0.9f, 0.9f))
        val targetKbps = HandBrakeCommandBuilder.computeProportionalCropVideoKbps(vLow, cropCfg)
        assertTrue("Expected crop target < 750 kbps for 800 kbps source, got $targetKbps", targetKbps in 250..750)
        val cropEst = HandBrakeCommandBuilder.estimate(vLow, cropCfg)
        assertTrue("Expected crop estimate <= source MB, got ${cropEst.estimatedOutputMb}", cropEst.estimatedOutputMb < vLow.sizeMb)
        // SW fallback emits -maxrate cap when cropForceReencode=false
        val cropSwArgs = HandBrakeCommandBuilder.buildFfmpegArguments(
            "/in.mp4", "/out.mp4", vLow,
            cropCfg.copy(engine = CompressionEngine.SOFTWARE_FFMPEG)
        )
        assertTrue(cropSwArgs.contains("-maxrate") && cropSwArgs.contains("${targetKbps}k"))
        // Hardware crop disabled when cropForceReencode=true
        assertFalse(HandBrakeCommandBuilder.canUseHardwareCrop(cropCfg.copy(cropForceReencode = true), vLow))

        // 3) Lossless concat merge disabled when any clip is muted
        val mergeCfg = HandBrakeCommandBuilder.smartDefaultsFor(vLow, OutputMode.MERGE_VIDEOS)
        assertTrue(HandBrakeCommandBuilder.canLosslessConcatMerge(listOf(vLow, vLow2), mergeCfg))
        assertFalse(HandBrakeCommandBuilder.canLosslessConcatMerge(listOf(vLow, vLow2), mergeCfg.copy(mergeMutedClipIndices = setOf(1))))

        // 4) Output filename sanitization preserves user intent cleanly
        assertEquals("my_vacation_clip", MediaStoreOutputManager.sanitizeOutputBaseName("my/vacation:clip.mp4", "mp4"))

        // 5) Guard v0.3.3 localized strings and AppV3Extras constructor size
        assertEquals("Trim & Cut", stringsFor(AppLanguage.EN).toolLosslessTrimTitle)
        assertEquals("Delete Middle", stringsFor(AppLanguage.EN).v3.trimCutMiddle)
        assertEquals("حذف از وسط", stringsFor(AppLanguage.FA).v3.trimCutMiddle)
        assertTrue(stringsFor(AppLanguage.FA).v3.deleteOutputDialogTitle.isNotBlank())
    }

    @Test
    fun v034OriginalMatchesNativeResolutionAndCalibratedEstimatesAndNaming() {
        val v1080 = samplePortrait().copy(
            width = 1080,
            height = 1920,
            fps = 30f,
            bitrateBps = 6_000_000L,
            sizeBytes = 30L * 1024 * 1024,
            durationMs = 40_000L
        )
        val cfgOrig = CompressionConfig(resolution = TargetResolution.ORIGINAL, rf = 28)
        val cfg1080 = CompressionConfig(resolution = TargetResolution.P1080, rf = 28)
        assertEquals(HandBrakeCommandBuilder.estimate(v1080, cfgOrig).estimatedOutputMb, HandBrakeCommandBuilder.estimate(v1080, cfg1080).estimatedOutputMb, 0.001f)
        assertEquals(
            HandBrakeCommandBuilder.buildFfmpegArguments("/in.mp4", "/out.mp4", v1080, cfgOrig),
            HandBrakeCommandBuilder.buildFfmpegArguments("/in.mp4", "/out.mp4", v1080, cfg1080)
        )

        // Calibrated BPP estimation on 720x1080 12.5MB video with 10% bottom crop at RF 26
        val v720x1080 = samplePortrait().copy(
            width = 720,
            height = 1080,
            fps = 30f,
            videoCodec = "h264",
            bitrateBps = 2_330_000L,
            audioBitrateKbps = 128,
            sizeBytes = (12.5 * 1024 * 1024).toLong(),
            durationMs = 45_000L
        )
        val cropReencodeCfg = CompressionConfig(
            outputMode = OutputMode.FREEFORM_CROP,
            cropForceReencode = true,
            resolution = TargetResolution.ORIGINAL,
            rf = 26,
            freeformCrop = FreeformCropRect(0f, 0f, 1f, 0.9f)
        )
        val cropEstMb = HandBrakeCommandBuilder.estimate(v720x1080, cropReencodeCfg).estimatedOutputMb
        assertTrue("Expected realistic ~5.5-11.0 MB crop estimate, got $cropEstMb", cropEstMb in 5.5f..11.0f)

        // HW crop bitrate compensation must stay strictly below proportional source video bitrate
        val cropNoCompress = HandBrakeCommandBuilder.smartDefaultsFor(v720x1080, OutputMode.FREEFORM_CROP)
            .copy(freeformCrop = FreeformCropRect(0f, 0f, 1f, 0.9f))
        val hwKbps = HandBrakeCommandBuilder.computeProportionalCropVideoKbps(v720x1080, cropNoCompress, forHardwareMediaCodec = true)
        val swKbps = HandBrakeCommandBuilder.computeProportionalCropVideoKbps(v720x1080, cropNoCompress, forHardwareMediaCodec = false)
        assertTrue("Expected HW crop kbps ($hwKbps) < SW crop kbps ($swKbps)", hwKbps < swKbps)

        // Merge lossless concat disabled when per-clip volume differs from 1.0
        val mergeCfg = HandBrakeCommandBuilder.smartDefaultsFor(v720x1080, OutputMode.MERGE_VIDEOS)
        assertTrue(HandBrakeCommandBuilder.canLosslessConcatMerge(listOf(v720x1080, v720x1080), mergeCfg))
        assertFalse(HandBrakeCommandBuilder.canLosslessConcatMerge(listOf(v720x1080, v720x1080), mergeCfg.copy(mergeClipVolumes = mapOf(0 to 0.5f))))

        // Sequential per-operation naming format + stripping previous minab suffixes
        assertEquals("Vacation - minab compress 01", MediaStoreOutputManager.formatSequentialName("Vacation.mp4", 1, "compress"))
        assertEquals("Vacation - minab trim 02", MediaStoreOutputManager.formatSequentialName("Vacation minab 001.mp4", 2, "trim"))
        assertEquals("20261231 - 103047 - minab crop 03", MediaStoreOutputManager.formatSequentialName("20261231 - 103047 - minab compress 01.mp4", 3, "crop"))
        assertEquals("Track - minab audio 12", MediaStoreOutputManager.formatSequentialName("Track.mp3", 12, "audio"))

        // DEX param safety guards
        for (ctor in AppStrings::class.java.declaredConstructors) {
            assertTrue("AppStrings exceeded DEX ceiling: ${ctor.parameterCount}", ctor.parameterCount <= 245)
        }
        for (ctor in AppV3Extras::class.java.declaredConstructors) {
            assertTrue("AppV3Extras exceeded DEX ceiling: ${ctor.parameterCount}", ctor.parameterCount <= 245)
        }
        for (ctor in AppHelpStrings::class.java.declaredConstructors) {
            assertTrue("AppHelpStrings exceeded DEX ceiling: ${ctor.parameterCount}", ctor.parameterCount <= 245)
        }

        // v0.3.7 Image Converter tab + localized help strings check
        assertTrue(ImageStudioTab.entries.contains(ImageStudioTab.CONVERT))
        val enHelp = stringsFor(AppLanguage.EN).v3.help
        val faHelp = stringsFor(AppLanguage.FA).v3.help
        assertTrue(enHelp.tabEncoderTitle.isNotBlank())
        assertTrue(faHelp.tabEncoderTitle.isNotBlank())
        assertTrue(enHelp.autoCropHelp.isNotBlank())
        assertTrue(faHelp.autoCropHelp.isNotBlank())
        assertTrue(enHelp.leaveStudioTitle.isNotBlank())
        assertTrue(faHelp.leaveStudioTitle.isNotBlank())

        // v0.3.8 DEX ceiling, localization, Quality Compare & Slideshow compression estimate checks
        for (ctor in AppV38Strings::class.java.declaredConstructors) {
            assertTrue("AppV38Strings exceeded DEX ceiling: ${ctor.parameterCount}", ctor.parameterCount <= 245)
        }
        val enV38 = stringsFor(AppLanguage.EN).v3.v38
        val faV38 = stringsFor(AppLanguage.FA).v3.v38
        assertTrue(enV38.toolMakeSlideshowTitle.isNotBlank())
        assertTrue(faV38.toolMakeSlideshowTitle.isNotBlank())
        assertTrue(enV38.toolVideoCompareTitle.isNotBlank())
        assertTrue(faV38.toolVideoCompareTitle.isNotBlank())
        assertTrue(enV38.toolImageCompareTitle.isNotBlank())
        assertTrue(faV38.toolImageCompareTitle.isNotBlank())
        assertTrue(enV38.toolAudioCompareTitle.isNotBlank())
        assertTrue(faV38.toolAudioCompareTitle.isNotBlank())
        assertTrue(enV38.pngLosslessNote.isNotBlank())
        assertTrue(faV38.pngLosslessNote.isNotBlank())

        val vCompatOk = QualityCompareHelper.evaluateVideoCompatibility(60_000L, 60_800L, 1920, 1080, 1280, 720)
        assertTrue(vCompatOk.isCompatible)
        val vCompatDurBad = QualityCompareHelper.evaluateVideoCompatibility(60_000L, 90_000L, 1920, 1080, 1280, 720)
        assertFalse(vCompatDurBad.isCompatible)
        assertTrue(vCompatDurBad.durationMismatch)
        val vCompatArBad = QualityCompareHelper.evaluateVideoCompatibility(60_000L, 60_000L, 1920, 1080, 1080, 1920)
        assertFalse(vCompatArBad.isCompatible)
        assertTrue(vCompatArBad.aspectMismatch)
        assertTrue(QualityCompareHelper.evaluateAudioCompatibility(180_000L, 181_000L).isCompatible)
        assertFalse(QualityCompareHelper.evaluateAudioCompatibility(180_000L, 120_000L).isCompatible)
        assertTrue(QualityCompareHelper.evaluateImageCompatibility(4000, 3000, 1280, 960).isCompatible)
        assertFalse(QualityCompareHelper.evaluateImageCompatibility(4000, 3000, 1080, 1920).isCompatible)

        val estSmall = ImageStudioEngine.estimateSlideshowOutputBytes(
            photoCount = 5, secondsPerPhoto = 3f, aspectPreset = AspectCropPreset.R16_9, hasMusic = true,
            compression = SlideshowCompressionOptions(enabled = true, maxShortSide = 480, crf = 30, audioBitrateKbps = 64)
        )
        val estHigh = ImageStudioEngine.estimateSlideshowOutputBytes(
            photoCount = 5, secondsPerPhoto = 3f, aspectPreset = AspectCropPreset.R16_9, hasMusic = true,
            compression = SlideshowCompressionOptions(enabled = true, maxShortSide = 1080, crf = 21, audioBitrateKbps = 192)
        )
        assertTrue("Expected small slideshow est ($estSmall) < high est ($estHigh)", estSmall < estHigh)

        // v0.3.9 Custom resolution slider, Audio Track & Dubbing modes, and 10s Audio preview args
        val v480 = sample4k().copy(width = 854, height = 480)
        assertTrue(HandBrakeCommandBuilder.availableResolutions(v480).any { it.resolution == TargetResolution.P240 })
        assertFalse(HandBrakeCommandBuilder.availableResolutions(v480).any { it.resolution == TargetResolution.P480 })
        val customScale = HandBrakeCommandBuilder.buildScaleFilter(sample4k(), TargetResolution.ORIGINAL, false, 600)
        assertEquals("scale=-2:'min(ih,600)'", customScale)

        val muteArgs = HandBrakeCommandBuilder.buildFfmpegArguments(
            "/in.mp4", "/out.mp4", sample4k(),
            CompressionConfig(outputMode = OutputMode.AUDIO_TRACK_EDIT, audioMode = AudioMode.MUTE)
        )
        assertTrue(muteArgs.contains("-an"))
        assertTrue(muteArgs.contains("copy"))

        val dualArgs = HandBrakeCommandBuilder.buildFfmpegArguments(
            "/in.mp4", "/out.mp4", sample4k(),
            CompressionConfig(
                outputMode = OutputMode.AUDIO_TRACK_EDIT,
                audioMode = AudioMode.COPY,
                customAudioMode = CustomAudioTrackMode.DUAL_TRACK,
                customAudioUriString = "content://dub",
                customAudioOriginalTitle = "Orig",
                customAudioAddedTitle = "Farsi"
            ),
            customAudioPath = "/dub.m4a"
        )
        assertTrue(dualArgs.contains("1:a:0"))
        assertTrue(dualArgs.contains("title=Farsi"))

        val sample10sArgs = HandBrakeCommandBuilder.buildAudioExtract10sPreviewArgs(
            "/in.mp4", "/sample.mp3", 5f, 10f, sample4k(),
            CompressionConfig(outputMode = OutputMode.EXTRACT_AUDIO_MP3, extractAudioFormat = AudioOutputFormat.MP3, extractAudioBitrateKbps = 48)
        )
        assertTrue(sample10sArgs.contains("-ss"))
        assertTrue(sample10sArgs.contains("48k"))
        assertTrue(sample10sArgs.contains("libmp3lame"))
    }
}
