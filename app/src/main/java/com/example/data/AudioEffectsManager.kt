package com.example.data

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import com.example.model.EqPreset

class AudioEffectsManager {
    private val lock = Any()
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
        if (audioSessionId <= 0) return
        synchronized(lock) {
            if (audioSessionId == currentSessionId) return
            releaseLocked()
            currentSessionId = audioSessionId

            try {
                equalizer = Equalizer(0, audioSessionId).also { eq ->
                    val count = eq.numberOfBands.toInt().coerceIn(1, 10)
                    bandCount = count.coerceAtMost(5)
                    bandLabels = List(bandCount) { i ->
                        val hz = runCatching { eq.getCenterFreq(i.toShort()) / 1000 }.getOrDefault(0)
                        if (hz >= 1000) "${"%.1f".format(hz / 1000f)}kHz" else "${hz}Hz"
                    }
                }
            } catch (_: Throwable) {
                equalizer = null
            }

            try {
                bassBoost = BassBoost(0, audioSessionId)
            } catch (_: Throwable) {
                bassBoost = null
            }

            try {
                loudnessEnhancer = LoudnessEnhancer(audioSessionId)
            } catch (_: Throwable) {
                loudnessEnhancer = null
            }

            try {
                @Suppress("DEPRECATION")
                virtualizer = Virtualizer(0, audioSessionId)
            } catch (_: Throwable) {
                virtualizer = null
            }
        }
    }

    fun applySettings(
        enabled: Boolean,
        bands: List<Float>, // normalized -1f..1f
        bassStrength: Int,  // 0..1000
        loudnessGainMb: Int, // 0..1500
        virtualizerStrength: Int = 0 // 0..1000
    ) {
        synchronized(lock) {
            try {
                equalizer?.let { eq ->
                    eq.enabled = enabled
                    val range = eq.bandLevelRange
                    if (range != null && range.size >= 2) {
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
            } catch (_: Throwable) {
                // Device audio HAL rejected equalizer update
            }

            try {
                bassBoost?.let { bb ->
                    bb.enabled = enabled && bassStrength > 0
                    if (bb.strengthSupported) {
                        bb.setStrength(bassStrength.coerceIn(0, 1000).toShort())
                    }
                }
            } catch (_: Throwable) {
                // Unsupported on this device
            }

            try {
                loudnessEnhancer?.let { le ->
                    le.enabled = enabled && loudnessGainMb > 0
                    le.setTargetGain(loudnessGainMb.coerceIn(0, 1500))
                }
            } catch (_: Throwable) {
                // Unsupported on this device
            }

            try {
                @Suppress("DEPRECATION")
                virtualizer?.let { vz ->
                    vz.enabled = enabled && virtualizerStrength > 0
                    if (vz.strengthSupported) {
                        vz.setStrength(virtualizerStrength.coerceIn(0, 1000).toShort())
                    }
                }
            } catch (_: Throwable) {
                // Unsupported on this device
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
        synchronized(lock) {
            releaseLocked()
        }
    }

    private fun releaseLocked() {
        try { equalizer?.release() } catch (_: Throwable) {}
        try { bassBoost?.release() } catch (_: Throwable) {}
        try { loudnessEnhancer?.release() } catch (_: Throwable) {}
        try { virtualizer?.release() } catch (_: Throwable) {}
        equalizer = null
        bassBoost = null
        loudnessEnhancer = null
        virtualizer = null
        currentSessionId = 0
    }
}
