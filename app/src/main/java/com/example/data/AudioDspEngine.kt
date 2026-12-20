package com.example.data

import android.content.Context
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import com.example.model.AudioDspSettings
import com.example.model.AudioPlaylist
import com.example.model.AudioTagOverride
import com.example.model.MusicEqPreset
import org.json.JSONArray
import org.json.JSONObject

/**
 * Poweramp-style 10-band Graphic Equalizer, Bass Boost, Treble, Stereo Expand (Virtualizer),
 * and Preamp DSP engine attached directly to ExoPlayer's audioSessionId.
 * Smoothly down-maps 10 bands (31Hz..16kHz) onto 5-band HALs and maps 1:1 on 10-band HALs.
 */
class AudioDspEngine {
    private val lock = Any()
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var attachedSessionId: Int = 0

    fun attachToSession(audioSessionId: Int) {
        if (audioSessionId <= 0) return
        synchronized(lock) {
            if (audioSessionId == attachedSessionId) return
            releaseLocked()
            attachedSessionId = audioSessionId

            try { equalizer = Equalizer(0, audioSessionId) } catch (_: Throwable) { equalizer = null }
            try { bassBoost = BassBoost(0, audioSessionId) } catch (_: Throwable) { bassBoost = null }
            try {
                @Suppress("DEPRECATION")
                virtualizer = Virtualizer(0, audioSessionId)
            } catch (_: Throwable) { virtualizer = null }
            try { loudnessEnhancer = LoudnessEnhancer(audioSessionId) } catch (_: Throwable) { loudnessEnhancer = null }
        }
    }

    fun apply(settings: AudioDspSettings) {
        val enabled = settings.eqEnabled
        val trebleBoost = (settings.treblePercent / 100f).coerceIn(0f, 1f) * 0.55f

        synchronized(lock) {
            try {
                equalizer?.let { eq ->
                    eq.enabled = enabled
                    val range = eq.bandLevelRange
                    if (range != null && range.size >= 2) {
                        val minLevel = range[0].toInt()
                        val maxLevel = range[1].toInt()
                        val hwBands = eq.numberOfBands.toInt().coerceAtLeast(1)

                        val effective10 = settings.bands10.mapIndexed { idx, v ->
                            val trebleAdd = when (idx) {
                                7 -> trebleBoost * 0.5f
                                8 -> trebleBoost * 0.8f
                                9 -> trebleBoost
                                else -> 0f
                            }
                            (v + trebleAdd).coerceIn(-1f, 1f)
                        }

                        for (hw in 0 until hwBands) {
                            val norm = if (hwBands == effective10.size) {
                                effective10[hw]
                            } else {
                                val start = (hw * effective10.size) / hwBands
                                val end = (((hw + 1) * effective10.size) / hwBands).coerceAtLeast(start + 1)
                                val slice = effective10.subList(start, end.coerceAtMost(effective10.size))
                                slice.average().toFloat()
                            }
                            val level = if (norm >= 0f) {
                                (norm * maxLevel).toInt()
                            } else {
                                (-norm * minLevel).toInt()
                            }
                            eq.setBandLevel(hw.toShort(), level.coerceIn(minLevel, maxLevel).toShort())
                        }
                    }
                }
            } catch (_: Throwable) {}

            try {
                bassBoost?.let { bb ->
                    val strength = (settings.bassBoostPercent * 10).coerceIn(0, 1000)
                    bb.enabled = enabled && strength > 0
                    if (bb.strengthSupported) {
                        bb.setStrength(strength.toShort())
                    }
                }
            } catch (_: Throwable) {}

            try {
                @Suppress("DEPRECATION")
                virtualizer?.let { vz ->
                    val strength = (settings.stereoExpandPercent * 10).coerceIn(0, 1000)
                    vz.enabled = enabled && strength > 0
                    if (vz.strengthSupported) {
                        vz.setStrength(strength.toShort())
                    }
                }
            } catch (_: Throwable) {}

            try {
                loudnessEnhancer?.let { le ->
                    val gainMb = (settings.preampDb * 100f).toInt().coerceIn(0, 1200)
                    le.enabled = enabled && gainMb > 0
                    le.setTargetGain(gainMb)
                }
            } catch (_: Throwable) {}
        }
    }

    fun release() {
        synchronized(lock) {
            releaseLocked()
        }
    }

    private fun releaseLocked() {
        try { equalizer?.release() } catch (_: Throwable) {}
        try { bassBoost?.release() } catch (_: Throwable) {}
        try { virtualizer?.release() } catch (_: Throwable) {}
        try { loudnessEnhancer?.release() } catch (_: Throwable) {}
        equalizer = null
        bassBoost = null
        virtualizer = null
        loudnessEnhancer = null
        attachedSessionId = 0
    }
}

class MusicPreferencesStore(context: Context) {
    private val prefs = context.getSharedPreferences("nx_music_prefs", Context.MODE_PRIVATE)

    fun loadDsp(): AudioDspSettings {
        val presetName = prefs.getString("eq_preset", MusicEqPreset.FLAT.name)
        val preset = MusicEqPreset.entries.firstOrNull { it.name == presetName } ?: MusicEqPreset.FLAT
        val bandsStr = prefs.getString("eq_bands10", null)
        val bands = if (bandsStr.isNullOrBlank()) {
            preset.bands10
        } else {
            runCatching {
                val arr = JSONArray(bandsStr)
                List(10) { i -> arr.optDouble(i, 0.0).toFloat().coerceIn(-1f, 1f) }
            }.getOrDefault(preset.bands10)
        }
        return AudioDspSettings(
            eqEnabled = prefs.getBoolean("eq_enabled", true),
            preset = preset,
            bands10 = bands,
            bassBoostPercent = prefs.getInt("bass_pct", 0).coerceIn(0, 100),
            treblePercent = prefs.getInt("treble_pct", 0).coerceIn(0, 100),
            stereoExpandPercent = prefs.getInt("stereo_pct", 0).coerceIn(0, 100),
            preampDb = prefs.getFloat("preamp_db", 0f).coerceIn(-12f, 12f),
            tempo = prefs.getFloat("tempo", 1.0f).coerceIn(0.5f, 2.0f),
            pitch = prefs.getFloat("pitch", 1.0f).coerceIn(0.5f, 2.0f),
            gaplessPlayback = prefs.getBoolean("gapless", true),
            crossfadeSeconds = prefs.getInt("crossfade_sec", 0).coerceIn(0, 10),
            headphoneAutoPlayPause = prefs.getBoolean("headphone_auto", true)
        )
    }

    fun saveDsp(dsp: AudioDspSettings) {
        val arr = JSONArray()
        dsp.bands10.forEach { arr.put(it.toDouble()) }
        prefs.edit()
            .putBoolean("eq_enabled", dsp.eqEnabled)
            .putString("eq_preset", dsp.preset.name)
            .putString("eq_bands10", arr.toString())
            .putInt("bass_pct", dsp.bassBoostPercent)
            .putInt("treble_pct", dsp.treblePercent)
            .putInt("stereo_pct", dsp.stereoExpandPercent)
            .putFloat("preamp_db", dsp.preampDb)
            .putFloat("tempo", dsp.tempo)
            .putFloat("pitch", dsp.pitch)
            .putBoolean("gapless", dsp.gaplessPlayback)
            .putInt("crossfade_sec", dsp.crossfadeSeconds)
            .putBoolean("headphone_auto", dsp.headphoneAutoPlayPause)
            .apply()
    }

    fun loadFavorites(): Set<String> {
        return prefs.getStringSet("favorite_uris", emptySet())?.toSet() ?: emptySet()
    }

    fun saveFavorites(uris: Set<String>) {
        prefs.edit().putStringSet("favorite_uris", uris).apply()
    }

    fun loadPlaylists(): List<AudioPlaylist> {
        val raw = prefs.getString("audio_playlists", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val urisArr = obj.optJSONArray("uris") ?: JSONArray()
                    val uris = List(urisArr.length()) { j -> urisArr.optString(j) }.filter { it.isNotBlank() }
                    add(
                        AudioPlaylist(
                            id = obj.getString("id"),
                            name = obj.getString("name"),
                            trackUris = uris
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun savePlaylists(playlists: List<AudioPlaylist>) {
        val arr = JSONArray()
        playlists.forEach { pl ->
            val uris = JSONArray()
            pl.trackUris.forEach { uris.put(it) }
            arr.put(
                JSONObject()
                    .put("id", pl.id)
                    .put("name", pl.name)
                    .put("uris", uris)
            )
        }
        prefs.edit().putString("audio_playlists", arr.toString()).apply()
    }

    fun loadTagOverrides(): Map<String, AudioTagOverride> {
        val raw = prefs.getString("tag_overrides", null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                obj.keys().forEach { key ->
                    val entry = obj.getJSONObject(key)
                    put(
                        key,
                        AudioTagOverride(
                            title = entry.optString("title"),
                            artist = entry.optString("artist"),
                            album = entry.optString("album"),
                            year = entry.optString("year")
                        )
                    )
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun saveTagOverrides(map: Map<String, AudioTagOverride>) {
        val obj = JSONObject()
        map.forEach { (uri, tag) ->
            obj.put(
                uri,
                JSONObject()
                    .put("title", tag.title)
                    .put("artist", tag.artist)
                    .put("album", tag.album)
                    .put("year", tag.year)
            )
        }
        prefs.edit().putString("tag_overrides", obj.toString()).apply()
    }
}
