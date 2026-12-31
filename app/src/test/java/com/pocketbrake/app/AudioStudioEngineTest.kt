package com.pocketbrake.app

import com.pocketbrake.app.engine.AudioStudioEngine
import com.pocketbrake.app.engine.MediaStoreOutputManager
import com.pocketbrake.app.model.AudioOutputFormat
import com.pocketbrake.app.model.AudioSplitMode
import com.pocketbrake.app.model.AudioVideoQuality
import com.pocketbrake.app.model.AudioVisualStyle
import com.pocketbrake.app.ui.i18n.AppStrings
import com.pocketbrake.app.ui.i18n.AppV3Extras
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class AudioStudioEngineTest {

    @Test
    fun audioOutputEstimationMatchesRealFormatsAndTrimAndSpeed() {
        val fullDurMs = 494_200L // 8:14.2
        val mp3Full = AudioStudioEngine.estimateAudioOutputBytes(
            durationMs = fullDurMs,
            bitrateKbps = 64,
            format = AudioOutputFormat.MP3,
            sourceBytes = 19L * 1024 * 1024
        )
        val mp3FullMb = mp3Full / (1024.0 * 1024.0)
        assertTrue("Expected ~3.85 MB for full 494.2s @ 64k MP3, got $mp3FullMb", mp3FullMb in 3.65..4.10)

        // Trimmed 139s -> 494.2s = 355.2s @ 64k MP3 (real output observed: 2.7 MB)
        val trimDurMs = 355_200L
        val mp3Trim = AudioStudioEngine.estimateAudioOutputBytes(
            durationMs = trimDurMs,
            bitrateKbps = 64,
            format = AudioOutputFormat.MP3,
            sourceBytes = 19L * 1024 * 1024
        )
        val mp3TrimMb = mp3Trim / (1024.0 * 1024.0)
        assertTrue("Expected ~2.76 MB for trimmed 355.2s @ 64k MP3, got $mp3TrimMb", mp3TrimMb in 2.60..3.00)

        // Speed 2.0x halves duration -> halves output; 0.5x doubles output
        val mp3Fast = AudioStudioEngine.estimateAudioOutputBytes(
            durationMs = (fullDurMs / 2L),
            bitrateKbps = 64,
            format = AudioOutputFormat.MP3,
            sourceBytes = 19L * 1024 * 1024
        )
        val mp3Slow = AudioStudioEngine.estimateAudioOutputBytes(
            durationMs = (fullDurMs * 2L),
            bitrateKbps = 64,
            format = AudioOutputFormat.MP3,
            sourceBytes = 19L * 1024 * 1024
        )
        assertEquals(0.5, mp3Fast.toDouble() / mp3Full.toDouble(), 0.02)
        assertEquals(2.0, mp3Slow.toDouble() / mp3Full.toDouble(), 0.02)

        // WAV 44.1 kHz stereo 16-bit PCM must NOT use 64 kbps slider or compressed MP3 source size!
        val wavBytes = AudioStudioEngine.estimateAudioOutputBytes(
            durationMs = fullDurMs,
            bitrateKbps = 64,
            format = AudioOutputFormat.WAV,
            sourceBytes = 19L * 1024 * 1024,
            sampleRateHz = 44100,
            channels = 2
        )
        val wavMb = wavBytes / (1024.0 * 1024.0)
        assertTrue("Expected ~83 MB PCM WAV, got $wavMb", wavMb in 80.0..86.0)

        // FLAC must estimate realistic lossless (~58% of PCM, far above 3.8 MB MP3 and below PCM WAV)
        val flacBytes = AudioStudioEngine.estimateAudioOutputBytes(
            durationMs = fullDurMs,
            bitrateKbps = 64,
            format = AudioOutputFormat.FLAC,
            sourceBytes = 19L * 1024 * 1024,
            sampleRateHz = 44100,
            channels = 2
        )
        val flacMb = flacBytes / (1024.0 * 1024.0)
        assertTrue("Expected ~48 MB FLAC, got $flacMb", flacMb in 45.0..52.0)
    }

    @Test
    fun autoSplitMaxMbAndBoundaryCasesAreExact() {
        // 19.0 MB, 494.2s with 5 MB cap -> 4 equal parts (~123.55s each, total = 494.2s)
        val segs19 = AudioStudioEngine.computeAudioSplitSegments(
            totalDurationSec = 494.2f,
            mode = AudioSplitMode.BY_MAX_MB,
            maxSizeMb = 5f,
            effectiveBitrateKbps = 320,
            sourceBytes = (19.0 * 1024 * 1024).toLong()
        )
        assertEquals(4, segs19.size)
        val sum19 = segs19.sumOf { it.durationSec.toDouble() }
        assertTrue("Sum $sum19 should match 494.2s", abs(sum19 - 494.2) < 0.2)
        assertEquals(123.55f, segs19.first().durationSec, 0.2f)

        // Boundary: exact 10.0 MB / 5 MB -> 2 parts
        val segs10 = AudioStudioEngine.computeAudioSplitSegments(
            totalDurationSec = 300f,
            mode = AudioSplitMode.BY_MAX_MB,
            maxSizeMb = 5f,
            sourceBytes = (10.0 * 1024 * 1024).toLong()
        )
        assertEquals(2, segs10.size)

        // Boundary: 10.1 MB / 5 MB -> 3 parts
        val segs101 = AudioStudioEngine.computeAudioSplitSegments(
            totalDurationSec = 300f,
            mode = AudioSplitMode.BY_MAX_MB,
            maxSizeMb = 5f,
            sourceBytes = (10.1 * 1024 * 1024).toLong()
        )
        assertEquals(3, segs101.size)

        // Equal 6 parts on 494.2s
        val segs6 = AudioStudioEngine.computeAudioSplitSegments(
            totalDurationSec = 494.2f,
            mode = AudioSplitMode.EQUAL_PARTS,
            partsCount = 6
        )
        assertEquals(6, segs6.size)
        assertTrue(abs(segs6.sumOf { it.durationSec.toDouble() } - 494.2) < 0.2)

        // By duration 60s on 494.2s -> 9 parts
        val segsDur = AudioStudioEngine.computeAudioSplitSegments(
            totalDurationSec = 494.2f,
            mode = AudioSplitMode.BY_DURATION,
            chunkDurationSec = 60
        )
        assertEquals(9, segsDur.size)
        assertTrue(abs(segsDur.sumOf { it.durationSec.toDouble() } - 494.2) < 0.2)
    }

    @Test
    fun audioVideoEstimationScalesWithQualityAndStaysReasonable() {
        val durMs = 191_000L // 3:11
        val staticSmall = AudioStudioEngine.estimateAudioVideoOutputBytes(
            durMs, 128, AudioVisualStyle.STATIC_COVER, AudioVideoQuality.SMALL
        )
        val waveBalanced = AudioStudioEngine.estimateAudioVideoOutputBytes(
            durMs, 128, AudioVisualStyle.LIVE_WAVEFORM, AudioVideoQuality.BALANCED
        )
        val waveHigh = AudioStudioEngine.estimateAudioVideoOutputBytes(
            durMs, 128, AudioVisualStyle.LIVE_WAVEFORM, AudioVideoQuality.HIGH
        )
        val balancedMb = waveBalanced / (1024.0 * 1024.0)
        assertTrue("Balanced 3:11 waveform should stay well under 20 MB (old bug was 36.5 MB), got $balancedMb", balancedMb in 5.0..18.0)
        assertTrue(staticSmall < waveBalanced)
        assertTrue(waveBalanced < waveHigh)
    }

    @Test
    fun splitSharedBaseNamingAndDexSafetyGuards() {
        val sharedBase = MediaStoreOutputManager.formatSequentialName("Lecture.mp3", 4, "split")
        assertEquals("Lecture - minab split 04", sharedBase)
        assertEquals("Lecture - minab split 04_part1", "${sharedBase}_part1")
        assertEquals("Lecture - minab split 04_part6", "${sharedBase}_part6")
        assertEquals(
            "Lecture - minab compress 01",
            MediaStoreOutputManager.formatSequentialName("Lecture - minab split 04.mp3", 1, "compress")
        )

        for (ctor in AppStrings::class.java.declaredConstructors) {
            assertTrue("AppStrings exceeded DEX ceiling: ${ctor.parameterCount}", ctor.parameterCount <= 245)
        }
        for (ctor in AppV3Extras::class.java.declaredConstructors) {
            assertTrue("AppV3Extras exceeded DEX ceiling: ${ctor.parameterCount}", ctor.parameterCount <= 245)
        }
    }
}
