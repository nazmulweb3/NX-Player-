package com.example.data

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import com.example.model.EqPreset

class AudioEffectsManager {
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var virtualizer: Virtualizer? = null
    private var currentSessionId: Int = 0

    var bandCount: Int = 5
        private set
    var bandLabels: List<String> = listOf("60Hz", "230Hz", "910Hz", "3.6kHz", "14kHz")
        private set

    fun attachToSession(audioSessionId: Int) {
        if (audioSessionId == 0 || audioSessionId == currentSessionId) return
        release()
        currentSessionId = audioSessionId

        runCatching {
            equalizer = Equalizer(0, audioSessionId).also { eq ->
                val count = eq.numberOfBands.toInt().coerceAtLeast(5)
                bandCount = count.coerceAtMost(5)
                bandLabels = List(bandCount) { i ->
                    val hz = eq.getCenterFreq(i.toShort()) / 1000
                    if (hz >= 1000) "${"%.1f".format(hz / 1000f)}kHz" else "${hz}Hz"
                }
            }
        }
        runCatching {
            bassBoost = BassBoost(0, audioSessionId)
        }
        runCatching {
            loudnessEnhancer = LoudnessEnhancer(audioSessionId)
        }
        runCatching {
            @Suppress("DEPRECATION")
            virtualizer = Virtualizer(0, audioSessionId)
        }
    }

    fun applySettings(
        enabled: Boolean,
        bands: List<Float>, // normalized -1f..1f
        bassStrength: Int,  // 0..1000
        loudnessGainMb: Int, // 0..1500
        virtualizerStrength: Int = 0 // 0..1000
    ) {
        runCatching {
            equalizer?.let { eq ->
                eq.enabled = enabled
                val range = eq.bandLevelRange
                val minLevel = range[0].toInt()
                val maxLevel = range[1].toInt()
                val count = eq.numberOfBands.toInt().coerceAtMost(bands.size)
                for (i in 0 until count) {
                    val norm = bands[i].coerceIn(-1f, 1f)
                    val level = if (norm >= 0f) {
                        (norm * maxLevel).toInt()
                    } else {
                        (-norm * minLevel).toInt()
                    }
                    eq.setBandLevel(i.toShort(), level.coerceIn(minLevel, maxLevel).toShort())
                }
            }
        }
        runCatching {
            bassBoost?.let { bb ->
                bb.enabled = enabled && bassStrength > 0
                bb.setStrength(bassStrength.coerceIn(0, 1000).toShort())
            }
        }
        runCatching {
            loudnessEnhancer?.let { le ->
                le.enabled = enabled && loudnessGainMb > 0
                le.setTargetGain(loudnessGainMb.coerceIn(0, 1500))
            }
        }
        runCatching {
            @Suppress("DEPRECATION")
            virtualizer?.let { vz ->
                vz.enabled = enabled && virtualizerStrength > 0
                vz.setStrength(virtualizerStrength.coerceIn(0, 1000).toShort())
            }
        }
    }

    fun applyPreset(
        enabled: Boolean,
        preset: EqPreset,
        bassStrength: Int,
        loudnessGainMb: Int,
        virtualizerStrength: Int = 0
    ) {
        applySettings(enabled, preset.bandFactors, bassStrength, loudnessGainMb, virtualizerStrength)
    }

    fun release() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { loudnessEnhancer?.release() }
        runCatching { virtualizer?.release() }
        equalizer = null
        bassBoost = null
        loudnessEnhancer = null
        virtualizer = null
        currentSessionId = 0
    }
}
