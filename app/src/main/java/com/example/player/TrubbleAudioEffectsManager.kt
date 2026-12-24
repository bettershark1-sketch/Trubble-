package com.example.player

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.PresetReverb
import android.media.audiofx.Virtualizer
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import com.example.data.model.EqualizerPreset
import com.example.util.AppLogger

/**
 * Crash-safe native Android AudioFX controller wired directly to ExoPlayer's `audioSessionId`.
 * Drives real hardware/DSP Equalizer, BassBoost, Virtualizer, PresetReverb, and LoudnessEnhancer
 * (for Audio Normalization: Quiet / Normal / Loud).
 * Strictly checks `audioSessionId != C.AUDIO_SESSION_ID_UNSET && audioSessionId > 0` and wraps
 * every effect call in `runCatching` so Android 8–15 devices never crash.
 */
class TrubbleAudioEffectsManager {

    private var attachedSessionId: Int = 0
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var presetReverb: PresetReverb? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null

    private var eqFailed = false
    private var bassFailed = false
    private var virtualizerFailed = false
    private var reverbFailed = false
    private var loudnessFailed = false

    @OptIn(UnstableApi::class)
    fun applyAll(
        audioSessionId: Int,
        eqEnabled: Boolean,
        preset: EqualizerPreset,
        customBands: List<Int>,
        bassBoostLevel: Float,
        virtualizerLevel: Float,
        slowedReverbEnabled: Boolean,
        reverbMix: Float,
        audioNormalizationEnabled: Boolean = true,
        normalizationLevel: String = "Normal"
    ) {
        if (audioSessionId == C.AUDIO_SESSION_ID_UNSET || audioSessionId <= 0) return

        if (attachedSessionId != audioSessionId) {
            releaseInternal()
            attachedSessionId = audioSessionId
            eqFailed = false
            bassFailed = false
            virtualizerFailed = false
            reverbFailed = false
            loudnessFailed = false
        }

        val bands = if (eqEnabled) {
            if (preset == EqualizerPreset.CUSTOM) {
                customBands.ifEmpty { List(5) { 0 } }
            } else {
                preset.bandLevels
            }
        } else {
            List(5) { 0 }
        }
        val effectiveBass = if (eqEnabled) bassBoostLevel else 0f
        val effectiveVirtualizer = if (eqEnabled) virtualizerLevel else 0f
        val targetReverbPreset: Short = if (slowedReverbEnabled) {
            if (reverbMix >= 0.4f) PresetReverb.PRESET_LARGEHALL else PresetReverb.PRESET_MEDIUMHALL
        } else {
            PresetReverb.PRESET_NONE
        }

        applyEqualizer(audioSessionId, eqEnabled, bands)
        applyBassBoost(audioSessionId, effectiveBass)
        applyVirtualizer(audioSessionId, effectiveVirtualizer)
        applyPresetReverb(audioSessionId, targetReverbPreset)
        applyLoudnessNormalization(audioSessionId, audioNormalizationEnabled, normalizationLevel)
    }

    private fun applyLoudnessNormalization(
        sessionId: Int,
        enabled: Boolean,
        level: String
    ) {
        if (loudnessFailed) return
        val targetGainMb = if (!enabled) {
            0
        } else {
            when (level) {
                "Quiet" -> 0
                "Loud" -> 450
                else -> 150 // Normal balanced loudness
            }
        }
        val shouldEnable = enabled && targetGainMb > 0
        if (!shouldEnable && loudnessEnhancer == null) return
        runCatching {
            val le = loudnessEnhancer ?: LoudnessEnhancer(sessionId).also { loudnessEnhancer = it }
            le.setTargetGain(targetGainMb)
            le.enabled = shouldEnable
        }.onFailure { err ->
            AppLogger.w(TAG, "Hardware LoudnessEnhancer unavailable: ${err.message}")
            loudnessFailed = true
            runCatching { loudnessEnhancer?.release() }
            loudnessEnhancer = null
        }
    }

    private fun applyEqualizer(
        sessionId: Int,
        enabled: Boolean,
        levels: List<Int>
    ) {
        if (eqFailed) return
        runCatching {
            val eq = equalizer ?: Equalizer(0, sessionId).also { equalizer = it }
            eq.enabled = enabled
            if (enabled) {
                val bandCount = eq.numberOfBands.toInt().coerceAtLeast(1)
                val range = eq.bandLevelRange
                val minMb = range[0].toInt()
                val maxMb = range[1].toInt()
                for (b in 0 until bandCount) {
                    val mappedIdx = if (bandCount == levels.size) {
                        b
                    } else {
                        ((b.toFloat() / bandCount.toFloat()) * levels.size).toInt().coerceIn(0, levels.lastIndex)
                    }
                    val db = levels.getOrElse(mappedIdx) { 0 }.coerceIn(-12, 12)
                    val targetMb = if (db >= 0) {
                        ((db / 12f) * maxMb).toInt()
                    } else {
                        ((db / 12f) * (-minMb)).toInt()
                    }.coerceIn(minMb, maxMb).toShort()
                    eq.setBandLevel(b.toShort(), targetMb)
                }
            }
        }.onFailure { err ->
            AppLogger.w(TAG, "Hardware Equalizer unavailable on this device: ${err.message}")
            eqFailed = true
            runCatching { equalizer?.release() }
            equalizer = null
        }
    }

    private fun applyBassBoost(sessionId: Int, level: Float) {
        if (bassFailed) return
        val clamped = level.coerceIn(0f, 1f)
        val shouldEnable = clamped > 0.01f
        if (!shouldEnable && bassBoost == null) return
        runCatching {
            val bb = bassBoost ?: BassBoost(0, sessionId).also { bassBoost = it }
            bb.enabled = shouldEnable
            if (shouldEnable && bb.strengthSupported) {
                val strength = (clamped * 1000f).toInt().coerceIn(0, 1000).toShort()
                bb.setStrength(strength)
            }
        }.onFailure { err ->
            AppLogger.w(TAG, "Hardware BassBoost unavailable: ${err.message}")
            bassFailed = true
            runCatching { bassBoost?.release() }
            bassBoost = null
        }
    }

    @Suppress("DEPRECATION")
    private fun applyVirtualizer(sessionId: Int, level: Float) {
        if (virtualizerFailed) return
        val clamped = level.coerceIn(0f, 1f)
        val shouldEnable = clamped > 0.01f
        if (!shouldEnable && virtualizer == null) return
        runCatching {
            val virt = virtualizer ?: Virtualizer(0, sessionId).also { virtualizer = it }
            virt.enabled = shouldEnable
            if (shouldEnable && virt.strengthSupported) {
                val strength = (clamped * 1000f).toInt().coerceIn(0, 1000).toShort()
                virt.setStrength(strength)
            }
        }.onFailure { err ->
            AppLogger.w(TAG, "Hardware Virtualizer unavailable: ${err.message}")
            virtualizerFailed = true
            runCatching { virtualizer?.release() }
            virtualizer = null
        }
    }

    private fun applyPresetReverb(sessionId: Int, presetCode: Short) {
        if (reverbFailed) return
        val shouldEnable = presetCode != PresetReverb.PRESET_NONE
        if (!shouldEnable && presetReverb == null) return
        runCatching {
            val rev = presetReverb ?: PresetReverb(0, sessionId).also { presetReverb = it }
            rev.preset = presetCode
            rev.enabled = shouldEnable
        }.onFailure { err ->
            AppLogger.w(TAG, "Hardware PresetReverb unavailable: ${err.message}")
            reverbFailed = true
            runCatching { presetReverb?.release() }
            presetReverb = null
        }
    }

    private fun releaseInternal() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        runCatching { presetReverb?.release() }
        runCatching { loudnessEnhancer?.release() }
        equalizer = null
        bassBoost = null
        virtualizer = null
        presetReverb = null
        loudnessEnhancer = null
        attachedSessionId = 0
    }

    fun release() {
        releaseInternal()
    }

    companion object {
        private const val TAG = "TrubbleAudioFX"
    }
}
