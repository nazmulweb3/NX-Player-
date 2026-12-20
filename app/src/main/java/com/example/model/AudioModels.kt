package com.example.model

data class AudioTrack(
    val id: Long,
    val uriString: String,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val albumArtUri: String?,
    val folderName: String,
    val folderPath: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val dateAddedSec: Long,
    val mimeType: String,
    val extension: String,
    val bitrateKbps: Int = 0,
    val sampleRateHz: Int = 0,
    val trackNumber: Int = 0,
    val year: Int = 0
) {
    fun formattedSpecBadge(): String {
        val parts = mutableListOf<String>()
        if (extension.isNotBlank()) parts.add(extension.uppercase())
        if (bitrateKbps > 0) parts.add("$bitrateKbps kbps")
        if (sampleRateHz > 0) {
            val khz = sampleRateHz / 1000f
            val text = if (khz % 1f == 0f) "${khz.toInt()} kHz" else "${"%.1f".format(khz)} kHz"
            parts.add(text)
        }
        return if (parts.isEmpty()) "AUDIO" else parts.joinToString(" • ")
    }
}

data class AudioTagOverride(
    val title: String,
    val artist: String,
    val album: String,
    val year: String = ""
)

data class AudioPlaylist(
    val id: String,
    val name: String,
    val trackUris: List<String> = emptyList()
)

data class AudioFolderGroup(
    val id: String,
    val name: String,
    val path: String,
    val tracks: List<AudioTrack>
)

data class AudioAlbumGroup(
    val id: Long,
    val title: String,
    val artist: String,
    val albumArtUri: String?,
    val tracks: List<AudioTrack>
)

data class AudioArtistGroup(
    val name: String,
    val tracks: List<AudioTrack>
)

enum class AudioCategoryTab(val label: String) {
    ALL_SONGS("All Songs"),
    FOLDERS("Folders"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    PLAYLISTS("Playlists"),
    FAVORITES("Favorites")
}

enum class AudioSortOrder(val label: String) {
    TITLE("Title"),
    ARTIST("Artist"),
    DATE_ADDED("Date Added"),
    DURATION("Duration")
}

enum class AudioRepeatMode {
    OFF,
    ALL,
    ONE
}

enum class MusicEqPreset(val label: String, val bands10: List<Float>) {
    FLAT("Flat", listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)),
    BASS_BOOST("Bass Boost", listOf(0.55f, 0.48f, 0.35f, 0.18f, 0.05f, 0f, 0f, 0.06f, 0.10f, 0.12f)),
    ROCK("Rock", listOf(0.36f, 0.28f, 0.14f, -0.06f, -0.14f, -0.04f, 0.16f, 0.28f, 0.32f, 0.30f)),
    POP("Pop", listOf(-0.08f, 0.14f, 0.26f, 0.30f, 0.16f, -0.04f, -0.10f, 0.06f, 0.16f, 0.22f)),
    CLASSICAL("Classical", listOf(0.28f, 0.20f, 0.12f, 0.04f, -0.06f, -0.06f, 0.04f, 0.16f, 0.26f, 0.32f)),
    VOCAL("Vocal", listOf(-0.18f, -0.12f, 0.02f, 0.22f, 0.38f, 0.40f, 0.26f, 0.10f, -0.04f, -0.12f)),
    CUSTOM("Custom", listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f));

    companion object {
        val BAND_LABELS_10 = listOf("31", "62", "125", "250", "500", "1k", "2k", "4k", "8k", "16k")
        val BAND_UNITS_10 = listOf("31Hz", "62Hz", "125Hz", "250Hz", "500Hz", "1kHz", "2kHz", "4kHz", "8kHz", "16kHz")
    }
}

data class AudioDspSettings(
    val eqEnabled: Boolean = true,
    val preset: MusicEqPreset = MusicEqPreset.FLAT,
    val bands10: List<Float> = MusicEqPreset.FLAT.bands10,
    val bassBoostPercent: Int = 0,
    val treblePercent: Int = 0,
    val stereoExpandPercent: Int = 0,
    val preampDb: Float = 0f,
    val tempo: Float = 1.0f,
    val pitch: Float = 1.0f,
    val gaplessPlayback: Boolean = true,
    val crossfadeSeconds: Int = 0,
    val headphoneAutoPlayPause: Boolean = true
)
