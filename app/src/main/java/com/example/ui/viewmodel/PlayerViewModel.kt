package com.example.ui.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.annotation.OptIn
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.example.data.PreferencesRepository
import com.example.model.AspectRatioMode
import com.example.model.DecoderMode
import com.example.model.EqPreset
import com.example.model.TrackOption
import com.example.model.VideoItem
import com.example.service.MediaPlaybackService
import com.example.util.ScreenshotHelper
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PlayerUiState(
    val currentUri: String = "",
    val currentTitle: String = "",
    val currentVideo: VideoItem? = null,
    val queue: List<VideoItem> = emptyList(),
    val currentIndex: Int = 0,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val isMuted: Boolean = false,
    val isLocked: Boolean = false,
    val isAudioOnly: Boolean = false,
    val playbackSpeed: Float = 1.0f,
    val loopEnabled: Boolean = false,
    val shuffleEnabled: Boolean = false,
    val nightModeEnabled: Boolean = false,
    val nightModeIntensity: Float = 0.45f,
    val bgPlayEnabled: Boolean = true,
    val decoderMode: DecoderMode = DecoderMode.HW,
    val aspectRatio: AspectRatioMode = AspectRatioMode.FIT,
    val isManualPortrait: Boolean = false,
    // A-B Repeat
    val abPointAMs: Long? = null,
    val abPointBMs: Long? = null,
    // Sleep timer
    val sleepTimerRemainingSec: Int = 0,
    val sleepTimerMinutesSelected: Int = 0, // 0 = off, -1 = end of video
    val sleepAtEndOfVideo: Boolean = false,
    // Tracks
    val audioTracks: List<TrackOption> = emptyList(),
    val subtitleTracks: List<TrackOption> = emptyList(),
    val subtitlesDisabled: Boolean = false,
    // Equalizer & Audio Effects
    val eqEnabled: Boolean = false,
    val eqPreset: EqPreset = EqPreset.NORMAL,
    val eqBands: List<Float> = listOf(0f, 0f, 0f, 0f, 0f),
    val bassBoostStrength: Int = 0,
    val loudnessGainMb: Int = 0,
    val virtualizerStrength: Int = 0,
    // Active indicator for mini-player bar
    val hasActiveSession: Boolean = false,
    val toastMessage: String? = null
)

@OptIn(UnstableApi::class)
class PlayerViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = PreferencesRepository(application)
    val player: ExoPlayer = MediaPlaybackService.getOrCreatePlayer(application)

    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    private val _playbackErrorMessage = MutableStateFlow<String?>(null)
    val playbackErrorMessage: StateFlow<String?> = _playbackErrorMessage.asStateFlow()

    private var positionJob: Job? = null
    private var sleepJob: Job? = null
    private var externalSubtitleUri: Uri? = null
    private var errorRecoveryAttempts: Int = 0

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (isPlaying) {
                errorRecoveryAttempts = 0
            }
            _state.update { it.copy(isPlaying = isPlaying) }
            if (isPlaying && !MediaPlaybackService.isMusicModeActive) {
                val sid = runCatching { player.audioSessionId }.getOrDefault(0)
                if (sid != 0) {
                    try {
                        MediaPlaybackService.audioDspEngine.release()
                        MediaPlaybackService.audioEffectsManager.attachToSession(sid)
                        applyAudioEffectsToEngine()
                    } catch (_: Throwable) {
                    }
                }
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val buffering = playbackState == Player.STATE_BUFFERING
            if (playbackState == Player.STATE_ENDED && _state.value.sleepAtEndOfVideo) {
                runCatching { player.pause() }
                _state.update {
                    it.copy(
                        isBuffering = false,
                        sleepAtEndOfVideo = false,
                        sleepTimerMinutesSelected = 0,
                        sleepTimerRemainingSec = 0
                    )
                }
                return
            }
            val safeDuration = runCatching { player.duration.coerceAtLeast(0L) }.getOrDefault(0L)
            _state.update {
                it.copy(
                    isBuffering = buffering,
                    durationMs = if (safeDuration > 0L) safeDuration else it.durationMs
                )
            }
        }

        override fun onAudioSessionIdChanged(audioSessionId: Int) {
            if (!MediaPlaybackService.isMusicModeActive && audioSessionId != 0) {
                try {
                    MediaPlaybackService.audioDspEngine.release()
                    MediaPlaybackService.audioEffectsManager.attachToSession(audioSessionId)
                    applyAudioEffectsToEngine()
                } catch (_: Throwable) {
                }
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            errorRecoveryAttempts = 0
            if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO && _state.value.sleepAtEndOfVideo) {
                runCatching { player.pause() }
                _state.update {
                    it.copy(
                        sleepAtEndOfVideo = false,
                        sleepTimerMinutesSelected = 0,
                        sleepTimerRemainingSec = 0
                    )
                }
                return
            }
            val idx = runCatching { player.currentMediaItemIndex }.getOrDefault(0)
            val queue = _state.value.queue
            val video = queue.getOrNull(idx)
            val uri = mediaItem?.mediaId ?: video?.uriString ?: ""
            val safeDuration = runCatching { player.duration.coerceAtLeast(video?.durationMs ?: 0L) }
                .getOrDefault(video?.durationMs ?: 0L)
            _state.update {
                it.copy(
                    currentIndex = idx.coerceAtLeast(0),
                    currentUri = uri,
                    currentVideo = video,
                    currentTitle = video?.title ?: mediaItem?.mediaMetadata?.title?.toString() ?: "Video",
                    durationMs = safeDuration,
                    abPointAMs = null,
                    abPointBMs = null
                )
            }
        }

        override fun onTracksChanged(tracks: Tracks) {
            try {
                refreshTrackLists(tracks)
            } catch (_: Throwable) {
            }
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            if (!MediaPlaybackService.isMusicModeActive) {
                val loopOne = repeatMode == Player.REPEAT_MODE_ONE
                _state.update { it.copy(loopEnabled = loopOne) }
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            if (MediaPlaybackService.isMusicModeActive) return
            val isCodecError = error.errorCode in listOf(
                PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
                PlaybackException.ERROR_CODE_DECODER_QUERY_FAILED,
                PlaybackException.ERROR_CODE_DECODING_FAILED,
                PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES,
                PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED,
                PlaybackException.ERROR_CODE_AUDIO_TRACK_INIT_FAILED,
                PlaybackException.ERROR_CODE_AUDIO_TRACK_WRITE_FAILED
            )
            if (errorRecoveryAttempts < 2) {
                errorRecoveryAttempts++
                val resumePos = runCatching { player.currentPosition.coerceAtLeast(0L) }.getOrDefault(0L)
                if (isCodecError && _state.value.decoderMode != DecoderMode.SW) {
                    applyDecoderParameters(DecoderMode.SW)
                    _state.update { it.copy(decoderMode = DecoderMode.SW) }
                    _playbackErrorMessage.value = "Switched to Software Decoder (SW) to recover playback"
                } else {
                    _playbackErrorMessage.value = "Recovering video playback…"
                }
                try {
                    if (resumePos > 0L) player.seekTo(resumePos)
                    player.prepare()
                    player.play()
                } catch (_: Throwable) {
                    _playbackErrorMessage.value = "Playback error. Try switching decoder mode."
                }
            } else {
                _state.update { it.copy(isPlaying = false, isBuffering = false) }
                _playbackErrorMessage.value = error.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Unable to play this video format. Try SW decoder."
            }
        }
    }

    fun consumeErrorMessage() {
        _playbackErrorMessage.value = null
    }

    private fun applyDecoderParameters(mode: DecoderMode) {
        try {
            val selector = player.trackSelector
            if (selector is androidx.media3.exoplayer.trackselection.DefaultTrackSelector) {
                selector.parameters = selector.buildUponParameters()
                    .setForceHighestSupportedBitrate(mode == DecoderMode.HW_PLUS)
                    .setTunnelingEnabled(mode == DecoderMode.HW)
                    .setExceedVideoConstraintsIfNecessary(mode == DecoderMode.SW)
                    .setExceedAudioConstraintsIfNecessary(mode == DecoderMode.SW)
                    .build()
            } else {
                player.trackSelectionParameters = player.trackSelectionParameters
                    .buildUpon()
                    .setForceHighestSupportedBitrate(mode == DecoderMode.HW_PLUS)
                    .build()
            }
        } catch (_: Throwable) {
        }
    }

    init {
        player.addListener(playerListener)
        loadInitialPreferences()
        startPositionPolling()
    }

    private fun loadInitialPreferences() {
        viewModelScope.launch {
            val prefs = prefsRepo.preferencesFlow.first()
            MediaPlaybackService.keepPlayingInBackground = prefs.bgPlayEnabled
            _state.update {
                it.copy(
                    playbackSpeed = prefs.playbackSpeed,
                    loopEnabled = false,
                    shuffleEnabled = prefs.shuffleEnabled,
                    nightModeEnabled = prefs.nightModeEnabled,
                    nightModeIntensity = prefs.nightModeIntensity,
                    bgPlayEnabled = prefs.bgPlayEnabled,
                    decoderMode = prefs.decoderMode,
                    eqEnabled = prefs.eqEnabled,
                    eqPreset = prefs.eqPreset,
                    eqBands = prefs.eqBands,
                    bassBoostStrength = prefs.bassBoostStrength,
                    loudnessGainMb = prefs.loudnessGainMb,
                    virtualizerStrength = prefs.virtualizerStrength
                )
            }
            player.playbackParameters = PlaybackParameters(prefs.playbackSpeed)
            player.repeatMode = Player.REPEAT_MODE_OFF
            player.shuffleModeEnabled = prefs.shuffleEnabled
            applyAudioEffectsToEngine()
        }
    }

    /**
     * Pre-warms audio/playback state asynchronously after frame 1 paints
     * so tapping any video begins playback immediately.
     */
    fun preWarmPlaybackEngine() {
        viewModelScope.launch {
            runCatching {
                MediaPlaybackService.getOrCreatePlayer(getApplication())
            }
        }
    }

    fun openQueue(
        queue: List<VideoItem>,
        startUri: String,
        audioOnly: Boolean = false
    ) {
        if (queue.isEmpty()) return
        val startIdx = queue.indexOfFirst { it.uriString == startUri }.coerceAtLeast(0)
        val current = queue[startIdx]

        // If already playing this exact item, just sync UI mode without restarting
        val alreadySame = runCatching {
            player.currentMediaItem?.mediaId == current.uriString && player.mediaItemCount > 0
        }.getOrDefault(false)
        if (!alreadySame) {
            runCatching {
                val mediaItems = queue.map { buildMediaItem(it) }
                player.setMediaItems(mediaItems, startIdx, 0L)
                player.prepare()
            }
            // Restore saved resume position if available
            viewModelScope.launch {
                runCatching {
                    val prefs = prefsRepo.preferencesFlow.first()
                    val savedPos = prefs.resumePositions[current.uriString] ?: 0L
                    val dur = current.durationMs
                    if (savedPos > 3000L && (dur <= 0L || savedPos < dur - 5000L)) {
                        player.seekTo(savedPos)
                    }
                }
            }
        }

        runCatching { MediaPlaybackService.audioDspEngine.release() }
        runCatching { player.playWhenReady = true }
        MediaPlaybackService.isMusicModeActive = false
        MediaPlaybackService.isAudioOnlyActive = audioOnly
        if (!alreadySame) {
            runCatching { player.repeatMode = Player.REPEAT_MODE_OFF }
        }
        val currentLoopOne = runCatching { player.repeatMode == Player.REPEAT_MODE_ONE }.getOrDefault(false)
        runCatching { startPlaybackServiceIfNeeded() }

        _state.update {
            it.copy(
                queue = queue,
                currentIndex = startIdx,
                currentUri = current.uriString,
                currentVideo = current,
                currentTitle = current.title,
                durationMs = current.durationMs.coerceAtLeast(player.duration.coerceAtLeast(0L)),
                isAudioOnly = audioOnly,
                loopEnabled = currentLoopOne,
                isLocked = false,
                abPointAMs = null,
                abPointBMs = null,
                hasActiveSession = true
            )
        }
    }

    private fun startPlaybackServiceIfNeeded() {
        val ctx = getApplication<Application>()
        val intent = Intent(ctx, MediaPlaybackService::class.java)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                ctx.startForegroundService(intent)
            } else {
                ctx.startService(intent)
            }
        }
    }

    private fun buildMediaItem(video: VideoItem, subtitleUri: Uri? = null): MediaItem {
        val builder = MediaItem.Builder()
            .setMediaId(video.uriString)
            .setUri(Uri.parse(video.uriString))
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(video.title)
                    .setArtist(video.folderName)
                    .build()
            )
        if (subtitleUri != null) {
            val mime = if (subtitleUri.toString().lowercase().endsWith(".vtt")) "text/vtt" else "application/x-subrip"
            builder.setSubtitleConfigurations(
                listOf(
                    MediaItem.SubtitleConfiguration.Builder(subtitleUri)
                        .setMimeType(mime)
                        .setLanguage("en")
                        .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                        .build()
                )
            )
        }
        return builder.build()
    }

    fun loadExternalSubtitle(uri: Uri) {
        val video = _state.value.currentVideo ?: return
        externalSubtitleUri = uri
        val pos = player.currentPosition
        val play = player.playWhenReady
        player.setMediaItem(buildMediaItem(video, uri), pos)
        player.prepare()
        player.playWhenReady = play
        _state.update { it.copy(subtitlesDisabled = false) }
    }

    fun togglePlayPause() {
        if (player.isPlaying) {
            player.pause()
        } else {
            if (player.playbackState == Player.STATE_ENDED) {
                player.seekTo(0L)
            }
            player.play()
        }
    }

    fun seekTo(positionMs: Long) {
        val dur = player.duration.coerceAtLeast(_state.value.durationMs)
        val clamped = if (dur > 0L) positionMs.coerceIn(0L, dur) else positionMs.coerceAtLeast(0L)
        player.seekTo(clamped)
        _state.update { it.copy(positionMs = clamped) }
    }

    fun seekBy(deltaMs: Long) {
        seekTo(player.currentPosition + deltaMs)
    }

    fun playNext() {
        if (player.hasNextMediaItem()) {
            player.seekToNextMediaItem()
        } else if (_state.value.queue.isNotEmpty()) {
            player.seekTo(0, 0L)
        }
    }

    fun playPrevious() {
        if (player.currentPosition > 3000L) {
            player.seekTo(0L)
        } else if (player.hasPreviousMediaItem()) {
            player.seekToPreviousMediaItem()
        }
    }

    fun playQueueIndex(index: Int) {
        if (index in _state.value.queue.indices) {
            player.seekTo(index, 0L)
            player.play()
        }
    }

    fun toggleMute() {
        val next = !_state.value.isMuted
        player.volume = if (next) 0f else 1f
        _state.update { it.copy(isMuted = next) }
    }

    fun toggleLock() {
        _state.update { it.copy(isLocked = !it.isLocked) }
    }

    fun toggleAudioOnly() {
        val next = !_state.value.isAudioOnly
        MediaPlaybackService.isAudioOnlyActive = next
        _state.update { it.copy(isAudioOnly = next) }
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        player.playbackParameters = PlaybackParameters(clamped)
        _state.update { it.copy(playbackSpeed = clamped) }
        viewModelScope.launch { prefsRepo.setPlaybackSpeed(clamped) }
    }

    fun cycleSpeed() {
        val options = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)
        val cur = _state.value.playbackSpeed
        val idx = options.indexOfFirst { kotlin.math.abs(it - cur) < 0.05f }
        val next = options[(idx + 1) % options.size]
        setPlaybackSpeed(next)
    }

    fun toggleLoop() {
        val next = player.repeatMode != Player.REPEAT_MODE_ONE
        player.repeatMode = if (next) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
        _state.update { it.copy(loopEnabled = next) }
    }

    fun toggleShuffle() {
        val next = !_state.value.shuffleEnabled
        player.shuffleModeEnabled = next
        _state.update { it.copy(shuffleEnabled = next) }
        viewModelScope.launch { prefsRepo.setShuffleEnabled(next) }
    }

    fun toggleNightMode() {
        val next = !_state.value.nightModeEnabled
        _state.update { it.copy(nightModeEnabled = next) }
        viewModelScope.launch { prefsRepo.setNightMode(next) }
    }

    fun setNightModeIntensity(intensity: Float) {
        val clamped = intensity.coerceIn(0.15f, 0.85f)
        _state.update { it.copy(nightModeIntensity = clamped) }
        viewModelScope.launch { prefsRepo.setNightMode(_state.value.nightModeEnabled, clamped) }
    }

    fun toggleBackgroundPlay() {
        val next = !_state.value.bgPlayEnabled
        MediaPlaybackService.keepPlayingInBackground = next
        _state.update { it.copy(bgPlayEnabled = next) }
        viewModelScope.launch { prefsRepo.setBgPlayEnabled(next) }
    }

    fun toggleDecoderMode(): DecoderMode {
        val next = _state.value.decoderMode.next()
        _state.update { it.copy(decoderMode = next) }
        viewModelScope.launch { prefsRepo.setDecoderMode(next) }
        applyDecoderParameters(next)
        return next
    }

    fun setAspectRatio(mode: AspectRatioMode) {
        _state.update { it.copy(aspectRatio = mode) }
    }

    fun cycleAspectRatio(): AspectRatioMode {
        val next = _state.value.aspectRatio.next()
        _state.update { it.copy(aspectRatio = next) }
        return next
    }

    fun toggleManualRotation() {
        _state.update { it.copy(isManualPortrait = !it.isManualPortrait) }
    }

    fun onAbRepeatTap(): String {
        val s = _state.value
        val pos = player.currentPosition
        return when {
            s.abPointAMs == null -> {
                _state.update { it.copy(abPointAMs = pos, abPointBMs = null) }
                "A"
            }
            s.abPointBMs == null -> {
                if (pos > s.abPointAMs + 500L) {
                    _state.update { it.copy(abPointBMs = pos) }
                    "AB"
                } else {
                    _state.update { it.copy(abPointAMs = pos) }
                    "A"
                }
            }
            else -> {
                _state.update { it.copy(abPointAMs = null, abPointBMs = null) }
                "CLEAR"
            }
        }
    }

    fun setSleepTimer(minutes: Int) {
        sleepJob?.cancel()
        if (minutes == -1) {
            _state.update {
                it.copy(
                    sleepAtEndOfVideo = true,
                    sleepTimerRemainingSec = 0,
                    sleepTimerMinutesSelected = -1
                )
            }
            return
        }
        if (minutes <= 0) {
            _state.update {
                it.copy(
                    sleepAtEndOfVideo = false,
                    sleepTimerRemainingSec = 0,
                    sleepTimerMinutesSelected = 0
                )
            }
            return
        }
        val totalSec = minutes * 60
        _state.update {
            it.copy(
                sleepAtEndOfVideo = false,
                sleepTimerRemainingSec = totalSec,
                sleepTimerMinutesSelected = minutes
            )
        }
        sleepJob = viewModelScope.launch {
            var remaining = totalSec
            while (remaining > 0 && isActive) {
                delay(1000L)
                remaining--
                _state.update { it.copy(sleepTimerRemainingSec = remaining) }
            }
            if (remaining <= 0) {
                player.pause()
                _state.update {
                    it.copy(
                        sleepAtEndOfVideo = false,
                        sleepTimerRemainingSec = 0,
                        sleepTimerMinutesSelected = 0
                    )
                }
            }
        }
    }

    fun captureScreenshot(onResult: (Boolean) -> Unit) {
        val uriStr = _state.value.currentUri
        if (uriStr.isBlank()) {
            onResult(false)
            return
        }
        viewModelScope.launch {
            val saved = ScreenshotHelper.captureAndSaveFrame(
                context = getApplication(),
                videoUri = Uri.parse(uriStr),
                positionMs = player.currentPosition,
                title = _state.value.currentTitle
            )
            onResult(saved)
        }
    }

    fun selectAudioTrack(option: TrackOption) {
        val group = player.currentTracks.groups.getOrNull(option.groupIndex) ?: return
        player.trackSelectionParameters = player.trackSelectionParameters
            .buildUpon()
            .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, option.trackIndex))
            .build()
    }

    fun selectSubtitleTrack(option: TrackOption?) {
        val builder = player.trackSelectionParameters.buildUpon()
        if (option == null) {
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            _state.update { it.copy(subtitlesDisabled = true) }
        } else {
            val group = player.currentTracks.groups.getOrNull(option.groupIndex) ?: return
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            builder.setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, option.trackIndex))
            _state.update { it.copy(subtitlesDisabled = false) }
        }
        player.trackSelectionParameters = builder.build()
    }

    fun updateEq(
        enabled: Boolean? = null,
        preset: EqPreset? = null,
        bands: List<Float>? = null,
        bassBoost: Int? = null,
        loudnessGain: Int? = null,
        virtualizerStrength: Int? = null
    ) {
        val cur = _state.value
        val nextEnabled = enabled ?: cur.eqEnabled
        val nextPreset = preset ?: cur.eqPreset
        val nextBands = bands ?: (if (preset != null) preset.bandFactors else cur.eqBands)
        val nextBass = bassBoost ?: cur.bassBoostStrength
        val nextLoud = loudnessGain ?: cur.loudnessGainMb
        val nextVirt = virtualizerStrength ?: cur.virtualizerStrength

        _state.update {
            it.copy(
                eqEnabled = nextEnabled,
                eqPreset = nextPreset,
                eqBands = nextBands,
                bassBoostStrength = nextBass,
                loudnessGainMb = nextLoud,
                virtualizerStrength = nextVirt
            )
        }
        applyAudioEffectsToEngine()
        viewModelScope.launch {
            prefsRepo.updateEqualizer(nextEnabled, nextPreset, nextBands, nextBass, nextLoud, nextVirt)
        }
    }

    private fun applyAudioEffectsToEngine() {
        val s = _state.value
        runCatching {
            MediaPlaybackService.audioEffectsManager.applySettings(
                enabled = s.eqEnabled,
                bands = s.eqBands,
                bassStrength = s.bassBoostStrength,
                loudnessGainMb = s.loudnessGainMb,
                virtualizerStrength = s.virtualizerStrength
            )
        }
    }

    fun onExitPlayerScreen() {
        val currentUri = _state.value.currentUri
        val pos = runCatching { player.currentPosition.coerceAtLeast(0L) }.getOrDefault(0L)
        if (currentUri.isNotBlank()) {
            viewModelScope.launch { prefsRepo.saveResumePosition(currentUri, pos) }
        }
        if (!_state.value.bgPlayEnabled && !_state.value.isAudioOnly) {
            try {
                player.pause()
                player.stop()
                player.clearMediaItems()
            } catch (_: Throwable) {
            }
            try {
                MediaPlaybackService.audioEffectsManager.release()
            } catch (_: Throwable) {
            }
            _state.update { it.copy(hasActiveSession = false, isPlaying = false, isBuffering = false) }
        } else if (runCatching { player.isPlaying }.getOrDefault(false)) {
            _state.update { it.copy(hasActiveSession = true) }
        }
    }

    fun stopAndClearSession() {
        val currentUri = _state.value.currentUri
        val pos = runCatching { player.currentPosition.coerceAtLeast(0L) }.getOrDefault(0L)
        if (currentUri.isNotBlank()) {
            viewModelScope.launch { prefsRepo.saveResumePosition(currentUri, pos) }
        }
        try {
            player.pause()
            player.stop()
            player.clearMediaItems()
        } catch (_: Throwable) {
        }
        try {
            MediaPlaybackService.audioEffectsManager.release()
        } catch (_: Throwable) {
        }
        _state.update { it.copy(hasActiveSession = false, isPlaying = false, isBuffering = false) }
        runCatching {
            val ctx = getApplication<Application>()
            ctx.stopService(Intent(ctx, MediaPlaybackService::class.java))
        }
    }

    private fun refreshTrackLists(tracks: Tracks) {
        val audio = mutableListOf<TrackOption>()
        val subs = mutableListOf<TrackOption>()
        tracks.groups.forEachIndexed { gIdx, group ->
            when (group.type) {
                C.TRACK_TYPE_AUDIO -> {
                    for (tIdx in 0 until group.length) {
                        val fmt = group.getTrackFormat(tIdx)
                        val lang = fmt.language?.uppercase() ?: "UND"
                        val label = fmt.label ?: "Track ${audio.size + 1} ($lang)"
                        audio.add(TrackOption(gIdx, tIdx, label, lang, group.isTrackSelected(tIdx)))
                    }
                }
                C.TRACK_TYPE_TEXT -> {
                    for (tIdx in 0 until group.length) {
                        val fmt = group.getTrackFormat(tIdx)
                        val lang = fmt.language?.uppercase() ?: "SUB"
                        val label = fmt.label ?: "Subtitle ${subs.size + 1} ($lang)"
                        subs.add(TrackOption(gIdx, tIdx, label, lang, group.isTrackSelected(tIdx)))
                    }
                }
            }
        }
        _state.update { it.copy(audioTracks = audio, subtitleTracks = subs) }
    }

    /**
     * Lightweight A-B repeat watcher only.
     * Timeline scrubbing progress is isolated inside VideoPlayerScreen's scrubber composable
     * so full-screen recompositions NEVER fire during normal playback.
     */
    private fun startPositionPolling() {
        positionJob?.cancel()
        positionJob = viewModelScope.launch {
            while (isActive) {
                val s = _state.value
                val pointA = s.abPointAMs
                val pointB = s.abPointBMs
                if (pointA != null && pointB != null && !MediaPlaybackService.isMusicModeActive) {
                    try {
                        if (player.isPlaying) {
                            val pos = player.currentPosition.coerceAtLeast(0L)
                            if (pos >= pointB) {
                                player.seekTo(pointA)
                            }
                        }
                    } catch (_: Throwable) {
                    }
                }
                delay(500L)
            }
        }
    }

    override fun onCleared() {
        positionJob?.cancel()
        sleepJob?.cancel()
        try {
            player.removeListener(playerListener)
        } catch (_: Throwable) {
        }
        if (!MediaPlaybackService.keepPlayingInBackground && !MediaPlaybackService.isMusicModeActive) {
            try {
                MediaPlaybackService.releaseSharedPlayer()
            } catch (_: Throwable) {
            }
        }
        super.onCleared()
    }
}
