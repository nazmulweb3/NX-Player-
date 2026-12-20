package com.example.ui.viewmodel

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import androidx.annotation.OptIn
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.example.data.AudioScannerRepository
import com.example.data.MusicPreferencesStore
import com.example.model.AudioAlbumGroup
import com.example.model.AudioArtistGroup
import com.example.model.AudioCategoryTab
import com.example.model.AudioDspSettings
import com.example.model.AudioFolderGroup
import com.example.model.AudioPlaylist
import com.example.model.AudioRepeatMode
import com.example.model.AudioSortOrder
import com.example.model.AudioTagOverride
import com.example.model.AudioTrack
import com.example.model.MusicEqPreset
import com.example.service.MediaPlaybackService
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.abs
import kotlin.math.sin

data class MusicUiState(
    val hasPermission: Boolean = false,
    val isScanning: Boolean = false,
    val allTracks: List<AudioTrack> = emptyList(),
    val selectedTab: AudioCategoryTab = AudioCategoryTab.ALL_SONGS,
    val searchQuery: String = "",
    val sortOrder: AudioSortOrder = AudioSortOrder.TITLE,
    val favorites: Set<String> = emptySet(),
    val playlists: List<AudioPlaylist> = emptyList(),
    val tagOverrides: Map<String, AudioTagOverride> = emptyMap(),
    // Playback
    val isMusicSessionActive: Boolean = false,
    val queue: List<AudioTrack> = emptyList(),
    val currentIndex: Int = 0,
    val currentTrack: AudioTrack? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: AudioRepeatMode = AudioRepeatMode.OFF,
    // Sleep timer
    val sleepTimerMinutes: Int = 0,
    val sleepRemainingSec: Int = 0,
    // DSP / Equalizer
    val dsp: AudioDspSettings = AudioDspSettings(),
    // Reactive 24-band spectrum levels (0f..1f)
    val spectrumBars: List<Float> = List(24) { 0.08f }
) {
    fun filteredTracks(): List<AudioTrack> {
        val base = allTracks.map { t ->
            val ov = tagOverrides[t.uriString]
            if (ov != null) {
                t.copy(
                    title = ov.title.ifBlank { t.title },
                    artist = ov.artist.ifBlank { t.artist },
                    album = ov.album.ifBlank { t.album },
                    year = ov.year.toIntOrNull() ?: t.year
                )
            } else t
        }
        val searched = if (searchQuery.isBlank()) base else {
            val q = searchQuery.trim().lowercase()
            base.filter {
                it.title.lowercase().contains(q) ||
                    it.artist.lowercase().contains(q) ||
                    it.album.lowercase().contains(q) ||
                    it.folderName.lowercase().contains(q)
            }
        }
        return when (sortOrder) {
            AudioSortOrder.TITLE -> searched.sortedBy { it.title.lowercase() }
            AudioSortOrder.ARTIST -> searched.sortedBy { it.artist.lowercase() }
            AudioSortOrder.DATE_ADDED -> searched.sortedByDescending { it.dateAddedSec }
            AudioSortOrder.DURATION -> searched.sortedByDescending { it.durationMs }
        }
    }

    fun folderGroups(): List<AudioFolderGroup> {
        return filteredTracks()
            .groupBy { it.folderPath }
            .map { (path, list) ->
                AudioFolderGroup(
                    id = path,
                    name = list.firstOrNull()?.folderName ?: "Music",
                    path = path,
                    tracks = list
                )
            }
            .sortedBy { it.name.lowercase() }
    }

    fun albumGroups(): List<AudioAlbumGroup> {
        return filteredTracks()
            .groupBy { it.album }
            .map { (album, list) ->
                AudioAlbumGroup(
                    id = list.firstOrNull()?.albumId ?: album.hashCode().toLong(),
                    title = album,
                    artist = list.firstOrNull()?.artist ?: "Unknown Artist",
                    albumArtUri = list.firstOrNull { !it.albumArtUri.isNullOrBlank() }?.albumArtUri,
                    tracks = list
                )
            }
            .sortedBy { it.title.lowercase() }
    }

    fun artistGroups(): List<AudioArtistGroup> {
        return filteredTracks()
            .groupBy { it.artist }
            .map { (artist, list) -> AudioArtistGroup(artist, list) }
            .sortedBy { it.name.lowercase() }
    }

    fun favoriteTracks(): List<AudioTrack> {
        return filteredTracks().filter { it.uriString in favorites }
    }
}

@OptIn(UnstableApi::class)
class MusicViewModel(application: Application) : AndroidViewModel(application) {

    private val store = MusicPreferencesStore(application)
    private val player: ExoPlayer = MediaPlaybackService.getOrCreatePlayer(application)
    private val dspEngine = MediaPlaybackService.audioDspEngine

    private val _state = MutableStateFlow(
        MusicUiState(
            dsp = store.loadDsp(),
            favorites = store.loadFavorites(),
            playlists = store.loadPlaylists(),
            tagOverrides = store.loadTagOverrides()
        )
    )
    val state: StateFlow<MusicUiState> = _state.asStateFlow()

    private var positionJob: Job? = null
    private var spectrumJob: Job? = null
    private var sleepJob: Job? = null
    private var crossfadeJob: Job? = null
    private var wasPausedByHeadsetUnplug = false
    private var specPhase = 0f

    private val headsetReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (!_state.value.dsp.headphoneAutoPlayPause) return
            if (!MediaPlaybackService.isMusicModeActive) return
            when (intent?.action) {
                AudioManager.ACTION_AUDIO_BECOMING_NOISY -> {
                    if (player.isPlaying) {
                        wasPausedByHeadsetUnplug = true
                        player.pause()
                    }
                }
                Intent.ACTION_HEADSET_PLUG -> {
                    val plugged = intent.getIntExtra("state", -1) == 1
                    if (plugged && wasPausedByHeadsetUnplug && _state.value.isMusicSessionActive) {
                        wasPausedByHeadsetUnplug = false
                        player.play()
                    }
                }
            }
        }
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (!MediaPlaybackService.isMusicModeActive) {
                _state.update { it.copy(isPlaying = false, isMusicSessionActive = false) }
                return
            }
            _state.update { it.copy(isPlaying = isPlaying) }
            if (isPlaying) {
                val sid = runCatching { player.audioSessionId }.getOrDefault(0)
                if (sid != 0) {
                    runCatching {
                        MediaPlaybackService.audioEffectsManager.release()
                        dspEngine.attachToSession(sid)
                        dspEngine.apply(_state.value.dsp)
                    }
                }
            }
            if (isPlaying) {
                startSpectrumLoop()
            } else {
                spectrumJob?.cancel()
                _state.update { it.copy(spectrumBars = List(24) { 0.06f }) }
            }
        }

        override fun onAudioSessionIdChanged(audioSessionId: Int) {
            if (MediaPlaybackService.isMusicModeActive && audioSessionId != 0) {
                runCatching {
                    MediaPlaybackService.audioEffectsManager.release()
                    dspEngine.attachToSession(audioSessionId)
                    dspEngine.apply(_state.value.dsp)
                }
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            if (!MediaPlaybackService.isMusicModeActive) return
            val idx = player.currentMediaItemIndex.coerceAtLeast(0)
            val track = _state.value.queue.getOrNull(idx) ?: return
            _state.update {
                it.copy(
                    currentIndex = idx,
                    currentTrack = applyOverride(track),
                    durationMs = player.duration.coerceAtLeast(track.durationMs)
                )
            }
            enrichTrackSpecsAsync(track)
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (!MediaPlaybackService.isMusicModeActive) return
            if (playbackState == Player.STATE_READY) {
                _state.update { it.copy(durationMs = player.duration.coerceAtLeast(it.currentTrack?.durationMs ?: 0L)) }
            }
        }
    }

    init {
        player.addListener(playerListener)
        runCatching {
            val filter = IntentFilter().apply {
                addAction(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
                addAction(Intent.ACTION_HEADSET_PLUG)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                application.registerReceiver(headsetReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                application.registerReceiver(headsetReceiver, filter)
            }
        }
        startPositionLoop()
    }

    fun onPermissionUpdated(granted: Boolean) {
        val prev = _state.value.hasPermission
        _state.update { it.copy(hasPermission = granted) }
        if (granted && (!prev || _state.value.allTracks.isEmpty())) {
            scanAudioLibrary()
        }
    }

    fun scanAudioLibrary() {
        viewModelScope.launch {
            _state.update { it.copy(isScanning = true) }
            val tracks = AudioScannerRepository.scanAudioTracks(getApplication())
            _state.update { it.copy(isScanning = false, allTracks = tracks) }
        }
    }

    fun pickAndPlayAudioUri(uri: Uri) {
        viewModelScope.launch {
            val track = AudioScannerRepository.resolvePickedAudioUri(getApplication(), uri)
            val updated = listOf(track) + _state.value.allTracks.filterNot { it.uriString == track.uriString }
            _state.update { it.copy(allTracks = updated) }
            playQueue(listOf(track), track.uriString)
        }
    }

    fun selectTab(tab: AudioCategoryTab) = _state.update { it.copy(selectedTab = tab) }
    fun setSearchQuery(q: String) = _state.update { it.copy(searchQuery = q) }
    fun setSortOrder(order: AudioSortOrder) = _state.update { it.copy(sortOrder = order) }

    private fun applyOverride(track: AudioTrack): AudioTrack {
        val ov = _state.value.tagOverrides[track.uriString] ?: return track
        return track.copy(
            title = ov.title.ifBlank { track.title },
            artist = ov.artist.ifBlank { track.artist },
            album = ov.album.ifBlank { track.album },
            year = ov.year.toIntOrNull() ?: track.year
        )
    }

    private fun buildMediaItem(track: AudioTrack): MediaItem {
        val resolved = applyOverride(track)
        val meta = MediaMetadata.Builder()
            .setTitle(resolved.title)
            .setArtist(resolved.artist)
            .setAlbumTitle(resolved.album)
            .apply {
                resolved.albumArtUri?.let { setArtworkUri(Uri.parse(it)) }
            }
            .build()
        return MediaItem.Builder()
            .setMediaId(resolved.uriString)
            .setUri(Uri.parse(resolved.uriString))
            .setMediaMetadata(meta)
            .build()
    }

    fun playQueue(tracks: List<AudioTrack>, startUri: String) {
        if (tracks.isEmpty()) return
        val startIndex = tracks.indexOfFirst { it.uriString == startUri }.coerceAtLeast(0)
        val target = applyOverride(tracks[startIndex])

        MediaPlaybackService.isMusicModeActive = true
        MediaPlaybackService.isAudioOnlyActive = true
        MediaPlaybackService.keepPlayingInBackground = true

        // Ensure foreground MediaSessionService is started for lock-screen/notification controls
        runCatching {
            val svcIntent = Intent(getApplication(), MediaPlaybackService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                getApplication<Application>().startForegroundService(svcIntent)
            } else {
                getApplication<Application>().startService(svcIntent)
            }
        }

        val items = tracks.map { buildMediaItem(it) }
        val dsp = _state.value.dsp
        player.setMediaItems(items, startIndex, 0L)
        player.volume = 1f
        player.playbackParameters = PlaybackParameters(dsp.tempo, dsp.pitch)
        player.shuffleModeEnabled = _state.value.shuffleEnabled
        player.repeatMode = when (_state.value.repeatMode) {
            AudioRepeatMode.OFF -> Player.REPEAT_MODE_OFF
            AudioRepeatMode.ALL -> Player.REPEAT_MODE_ALL
            AudioRepeatMode.ONE -> Player.REPEAT_MODE_ONE
        }
        player.prepare()
        player.play()

        val sid = runCatching { player.audioSessionId }.getOrDefault(0)
        if (sid != 0) {
            runCatching {
                MediaPlaybackService.audioEffectsManager.release()
                dspEngine.attachToSession(sid)
                dspEngine.apply(dsp)
            }
        }

        _state.update {
            it.copy(
                isMusicSessionActive = true,
                queue = tracks,
                currentIndex = startIndex,
                currentTrack = target,
                isPlaying = true,
                positionMs = 0L,
                durationMs = target.durationMs
            )
        }
        enrichTrackSpecsAsync(target)
        startSpectrumLoop()
    }

    fun playNextInQueue(track: AudioTrack) {
        val currentQueue = _state.value.queue
        if (!MediaPlaybackService.isMusicModeActive || currentQueue.isEmpty()) {
            playQueue(listOf(track), track.uriString)
            return
        }
        val insertIdx = (player.currentMediaItemIndex + 1).coerceAtMost(currentQueue.size)
        val mutable = currentQueue.toMutableList().apply { add(insertIdx, track) }
        player.addMediaItem(insertIdx, buildMediaItem(track))
        _state.update { it.copy(queue = mutable) }
    }

    fun togglePlayPause() {
        if (!MediaPlaybackService.isMusicModeActive) {
            val first = _state.value.filteredTracks().firstOrNull() ?: return
            playQueue(_state.value.filteredTracks(), first.uriString)
            return
        }
        if (player.isPlaying) player.pause() else player.play()
    }

    fun playNext() {
        if (!MediaPlaybackService.isMusicModeActive) return
        if (player.hasNextMediaItem()) {
            triggerCrossfadeSwitch { player.seekToNextMediaItem() }
        } else if (_state.value.queue.isNotEmpty()) {
            triggerCrossfadeSwitch { player.seekToDefaultPosition(0) }
        }
    }

    fun playPrevious() {
        if (!MediaPlaybackService.isMusicModeActive) return
        if (player.currentPosition > 3500L) {
            player.seekTo(0L)
        } else if (player.hasPreviousMediaItem()) {
            triggerCrossfadeSwitch { player.seekToPreviousMediaItem() }
        }
    }

    private fun triggerCrossfadeSwitch(switchAction: () -> Unit) {
        val cf = _state.value.dsp.crossfadeSeconds
        if (cf <= 0 || !player.isPlaying) {
            player.volume = 1f
            switchAction()
            return
        }
        crossfadeJob?.cancel()
        crossfadeJob = viewModelScope.launch {
            val halfMs = (cf * 180L).coerceIn(120L, 650L)
            val steps = 8
            for (i in steps downTo 1) {
                player.volume = i / steps.toFloat()
                delay(halfMs / steps)
            }
            switchAction()
            for (i in 1..steps) {
                player.volume = i / steps.toFloat()
                delay(halfMs / steps)
            }
            player.volume = 1f
        }
    }

    fun seekTo(ms: Long) {
        if (!MediaPlaybackService.isMusicModeActive) return
        val clamped = ms.coerceIn(0L, _state.value.durationMs.coerceAtLeast(1L))
        player.seekTo(clamped)
        _state.update { it.copy(positionMs = clamped) }
    }

    fun toggleShuffle() {
        val next = !_state.value.shuffleEnabled
        player.shuffleModeEnabled = next
        _state.update { it.copy(shuffleEnabled = next) }
    }

    fun cycleRepeatMode() {
        val next = when (_state.value.repeatMode) {
            AudioRepeatMode.OFF -> AudioRepeatMode.ALL
            AudioRepeatMode.ALL -> AudioRepeatMode.ONE
            AudioRepeatMode.ONE -> AudioRepeatMode.OFF
        }
        player.repeatMode = when (next) {
            AudioRepeatMode.OFF -> Player.REPEAT_MODE_OFF
            AudioRepeatMode.ALL -> Player.REPEAT_MODE_ALL
            AudioRepeatMode.ONE -> Player.REPEAT_MODE_ONE
        }
        _state.update { it.copy(repeatMode = next) }
    }

    fun closeMusicSession() {
        if (MediaPlaybackService.isMusicModeActive) {
            player.pause()
            player.stop()
            MediaPlaybackService.isMusicModeActive = false
            MediaPlaybackService.isAudioOnlyActive = false
        }
        spectrumJob?.cancel()
        _state.update { it.copy(isMusicSessionActive = false, isPlaying = false, currentTrack = null) }
    }

    fun toggleFavorite(uri: String) {
        val updated = _state.value.favorites.toMutableSet().apply {
            if (!add(uri)) remove(uri)
        }
        store.saveFavorites(updated)
        _state.update { it.copy(favorites = updated) }
    }

    fun createPlaylist(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val updated = _state.value.playlists + AudioPlaylist(
            id = UUID.randomUUID().toString(),
            name = clean,
            trackUris = emptyList()
        )
        store.savePlaylists(updated)
        _state.update { it.copy(playlists = updated) }
    }

    fun deletePlaylist(id: String) {
        val updated = _state.value.playlists.filterNot { it.id == id }
        store.savePlaylists(updated)
        _state.update { it.copy(playlists = updated) }
    }

    fun addTrackToPlaylist(playlistId: String, uri: String) {
        val updated = _state.value.playlists.map { pl ->
            if (pl.id == playlistId && uri !in pl.trackUris) {
                pl.copy(trackUris = pl.trackUris + uri)
            } else pl
        }
        store.savePlaylists(updated)
        _state.update { it.copy(playlists = updated) }
    }

    fun removeTrackFromPlaylist(playlistId: String, uri: String) {
        val updated = _state.value.playlists.map { pl ->
            if (pl.id == playlistId) pl.copy(trackUris = pl.trackUris - uri) else pl
        }
        store.savePlaylists(updated)
        _state.update { it.copy(playlists = updated) }
    }

    fun saveTagOverride(uri: String, title: String, artist: String, album: String, year: String) {
        val override = AudioTagOverride(
            title = title.trim(),
            artist = artist.trim(),
            album = album.trim(),
            year = year.trim()
        )
        val updated = _state.value.tagOverrides + (uri to override)
        store.saveTagOverrides(updated)
        val current = _state.value.currentTrack
        _state.update {
            it.copy(
                tagOverrides = updated,
                currentTrack = if (current?.uriString == uri) {
                    current.copy(
                        title = override.title.ifBlank { current.title },
                        artist = override.artist.ifBlank { current.artist },
                        album = override.album.ifBlank { current.album },
                        year = override.year.toIntOrNull() ?: current.year
                    )
                } else current
            )
        }
    }

    fun setSleepTimerMinutes(minutes: Int) {
        sleepJob?.cancel()
        if (minutes <= 0) {
            _state.update { it.copy(sleepTimerMinutes = 0, sleepRemainingSec = 0) }
            return
        }
        val totalSec = minutes * 60
        _state.update { it.copy(sleepTimerMinutes = minutes, sleepRemainingSec = totalSec) }
        sleepJob = viewModelScope.launch {
            var remaining = totalSec
            while (remaining > 0 && isActive) {
                delay(1000L)
                remaining--
                _state.update { it.copy(sleepRemainingSec = remaining) }
            }
            if (remaining <= 0 && MediaPlaybackService.isMusicModeActive) {
                player.pause()
                _state.update { it.copy(sleepTimerMinutes = 0, sleepRemainingSec = 0) }
            }
        }
    }

    // ---- DSP / 10-Band EQ / Tone / Tempo / MP3 Settings ----

    private fun updateDsp(transform: (AudioDspSettings) -> AudioDspSettings) {
        val next = transform(_state.value.dsp)
        store.saveDsp(next)
        _state.update { it.copy(dsp = next) }
        if (MediaPlaybackService.isMusicModeActive) {
            if (player.audioSessionId != 0) dspEngine.attachToSession(player.audioSessionId)
            dspEngine.apply(next)
            player.playbackParameters = PlaybackParameters(next.tempo, next.pitch)
        }
    }

    fun setEqEnabled(enabled: Boolean) = updateDsp { it.copy(eqEnabled = enabled) }

    fun selectEqPreset(preset: MusicEqPreset) = updateDsp {
        it.copy(
            preset = preset,
            bands10 = if (preset == MusicEqPreset.CUSTOM) it.bands10 else preset.bands10
        )
    }

    fun setEqBand(index: Int, value: Float) = updateDsp { dsp ->
        val updated = dsp.bands10.toMutableList()
        if (index in updated.indices) updated[index] = value.coerceIn(-1f, 1f)
        dsp.copy(preset = MusicEqPreset.CUSTOM, bands10 = updated)
    }

    fun setBassBoost(percent: Int) = updateDsp { it.copy(bassBoostPercent = percent.coerceIn(0, 100)) }
    fun setTreble(percent: Int) = updateDsp { it.copy(treblePercent = percent.coerceIn(0, 100)) }
    fun setStereoExpand(percent: Int) = updateDsp { it.copy(stereoExpandPercent = percent.coerceIn(0, 100)) }
    fun setPreampDb(db: Float) = updateDsp { it.copy(preampDb = db.coerceIn(-12f, 12f)) }
    fun setTempo(tempo: Float) = updateDsp { it.copy(tempo = tempo.coerceIn(0.5f, 2.0f)) }
    fun setPitch(pitch: Float) = updateDsp { it.copy(pitch = pitch.coerceIn(0.5f, 2.0f)) }
    fun setGaplessPlayback(enabled: Boolean) = updateDsp { it.copy(gaplessPlayback = enabled) }
    fun setCrossfadeSeconds(seconds: Int) = updateDsp { it.copy(crossfadeSeconds = seconds.coerceIn(0, 10)) }
    fun setHeadphoneAutoPlayPause(enabled: Boolean) = updateDsp { it.copy(headphoneAutoPlayPause = enabled) }

    fun resetDspDefaults() = updateDsp {
        AudioDspSettings()
    }

    private fun enrichTrackSpecsAsync(track: AudioTrack) {
        viewModelScope.launch {
            val enriched = AudioScannerRepository.enrichTechnicalSpecs(getApplication(), track)
            _state.update { st ->
                st.copy(
                    currentTrack = if (st.currentTrack?.uriString == track.uriString) {
                        applyOverride(enriched)
                    } else st.currentTrack,
                    allTracks = st.allTracks.map { if (it.uriString == track.uriString) enriched else it }
                )
            }
        }
    }

    private fun startPositionLoop() {
        positionJob?.cancel()
        positionJob = viewModelScope.launch {
            while (isActive) {
                if (MediaPlaybackService.isMusicModeActive && player.isPlaying) {
                    val pos = player.currentPosition.coerceAtLeast(0L)
                    val dur = player.duration.coerceAtLeast(_state.value.currentTrack?.durationMs ?: 0L)
                    _state.update { it.copy(positionMs = pos, durationMs = dur, isPlaying = true) }

                    // Automatic soft crossfade near end of track if enabled
                    val cfSec = _state.value.dsp.crossfadeSeconds
                    if (cfSec > 0 && dur > 5000L && _state.value.repeatMode != AudioRepeatMode.ONE) {
                        val remainMs = dur - pos
                        if (remainMs in 1..(cfSec * 1000L)) {
                            val vol = (remainMs.toFloat() / (cfSec * 1000f)).coerceIn(0.08f, 1f)
                            player.volume = vol
                        } else if (player.volume < 0.99f && crossfadeJob?.isActive != true) {
                            player.volume = 1f
                        }
                    }
                } else if (!MediaPlaybackService.isMusicModeActive && _state.value.isMusicSessionActive) {
                    _state.update { it.copy(isMusicSessionActive = false, isPlaying = false) }
                }
                delay(250L)
            }
        }
    }

    private fun startSpectrumLoop() {
        spectrumJob?.cancel()
        spectrumJob = viewModelScope.launch {
            while (isActive && _state.value.isPlaying && MediaPlaybackService.isMusicModeActive) {
                val dsp = _state.value.dsp
                specPhase += 0.24f * dsp.tempo
                val bassBoostFactor = 1f + (dsp.bassBoostPercent / 100f) * 0.55f
                val trebleBoostFactor = 1f + (dsp.treblePercent / 100f) * 0.55f

                val bars = List(24) { i ->
                    val eqIdx = (i * 10 / 24).coerceIn(0, 9)
                    val eqBoost = if (dsp.eqEnabled) (1f + dsp.bands10[eqIdx] * 0.45f) else 1f
                    val freqWeight = if (i < 7) bassBoostFactor else if (i > 16) trebleBoostFactor else 1f
                    val wave1 = abs(sin(specPhase + i * 0.58f))
                    val wave2 = abs(sin(specPhase * 1.45f - i * 0.34f))
                    val wave3 = abs(sin(specPhase * 0.72f + i * 0.95f))
                    val raw = (wave1 * 0.50f + wave2 * 0.32f + wave3 * 0.18f) * eqBoost * freqWeight
                    (0.10f + raw * 0.86f).coerceIn(0.08f, 1.0f)
                }
                _state.update { it.copy(spectrumBars = bars) }
                delay(55L)
            }
        }
    }

    override fun onCleared() {
        player.removeListener(playerListener)
        runCatching { getApplication<Application>().unregisterReceiver(headsetReceiver) }
        positionJob?.cancel()
        spectrumJob?.cancel()
        sleepJob?.cancel()
        crossfadeJob?.cancel()
        super.onCleared()
    }
}
