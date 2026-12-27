package com.pocketbrake.app.ui.components

import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Applies real-time speed, dB gain/normalize, and voice-denoise EQ directly to an ExoPlayer
 * audio session so users immediately hear changes before encoding.
 */
@OptIn(UnstableApi::class)
class LiveAudioPreviewEffects {
    private var attachedSessionId: Int = C.AUDIO_SESSION_ID_UNSET
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var equalizer: Equalizer? = null

    fun apply(
        player: ExoPlayer,
        speedMultiplier: Float,
        boostDb: Float,
        normalize: Boolean,
        denoise: Boolean,
        fadeGainMultiplier: Float = 1f
    ) {
        runCatching {
            player.setPlaybackSpeed(speedMultiplier.coerceIn(0.5f, 3.5f))
        }

        val safeFade = fadeGainMultiplier.coerceIn(0f, 1f)
        val sessionId = runCatching { player.audioSessionId }.getOrDefault(C.AUDIO_SESSION_ID_UNSET)
        if (sessionId == C.AUDIO_SESSION_ID_UNSET || sessionId <= 0) {
            runCatching {
                val baseVol = if (boostDb < 0f && !normalize) {
                    10f.pow(boostDb / 20f).coerceIn(0.15f, 1f)
                } else {
                    1f
                }
                player.volume = (baseVol * safeFade).coerceIn(0f, 1f)
            }
            return
        }

        if (attachedSessionId != sessionId) {
            releaseEffectsOnly()
            attachedSessionId = sessionId
        }

        // Gain / Normalize + real-time Fade In/Out envelope
        runCatching {
            if (boostDb < 0f && !normalize) {
                val baseVol = 10f.pow(boostDb / 20f).coerceIn(0.15f, 1f)
                player.volume = (baseVol * safeFade).coerceIn(0f, 1f)
                loudnessEnhancer?.enabled = false
            } else {
                player.volume = safeFade
                val targetMb = ((boostDb.coerceIn(0f, 18f) * 100f).roundToInt() +
                    if (normalize) 450 else 0).coerceIn(0, 2000)
                if (targetMb > 0) {
                    val enh = loudnessEnhancer ?: LoudnessEnhancer(sessionId).also { loudnessEnhancer = it }
                    enh.setTargetGain(targetMb)
                    enh.enabled = true
                } else {
                    loudnessEnhancer?.enabled = false
                }
            }
        }

        // Voice denoise simulation via Equalizer (attenuate rumble & hiss, lift voice mids)
        runCatching {
            if (denoise) {
                val eq = equalizer ?: Equalizer(0, sessionId).also { equalizer = it }
                val bands = eq.numberOfBands.toInt()
                val range = eq.bandLevelRange
                if (bands >= 3 && range.size >= 2) {
                    val minLv = range[0].toInt()
                    val maxLv = range[1].toInt()
                    val lowCut = (minLv * 0.75f).roundToInt().coerceIn(minLv, maxLv).toShort()
                    val highCut = (minLv * 0.65f).roundToInt().coerceIn(minLv, maxLv).toShort()
                    val midBoost = (maxLv * 0.25f).roundToInt().coerceIn(minLv, maxLv).toShort()
                    val midBand = bands / 2
                    for (b in 0 until bands) {
                        val level: Short = when (b) {
                            0 -> lowCut
                            bands - 1 -> highCut
                            midBand -> midBoost
                            else -> 0
                        }
                        eq.setBandLevel(b.toShort(), level)
                    }
                }
                eq.enabled = true
            } else {
                equalizer?.enabled = false
            }
        }
    }

    fun setVolumeScale(
        player: ExoPlayer,
        boostDb: Float,
        normalize: Boolean,
        fadeGainMultiplier: Float
    ) {
        val safeFade = fadeGainMultiplier.coerceIn(0f, 1f)
        runCatching {
            val baseVol = if (boostDb < 0f && !normalize) {
                10f.pow(boostDb / 20f).coerceIn(0.15f, 1f)
            } else {
                1f
            }
            player.volume = (baseVol * safeFade).coerceIn(0f, 1f)
        }
    }

    private fun releaseEffectsOnly() {
        runCatching { loudnessEnhancer?.release() }
        loudnessEnhancer = null
        runCatching { equalizer?.release() }
        equalizer = null
    }

    fun release() {
        releaseEffectsOnly()
        attachedSessionId = C.AUDIO_SESSION_ID_UNSET
    }
}
