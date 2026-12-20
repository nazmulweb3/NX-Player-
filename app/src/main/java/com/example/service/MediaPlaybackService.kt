package com.example.service

import android.app.PendingIntent
import android.content.Intent
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.MainActivity
import com.example.data.AudioDspEngine
import com.example.data.AudioEffectsManager

@OptIn(UnstableApi::class)
class MediaPlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        runCatching {
            val player = getOrCreatePlayer(this)
            val sessionActivityIntent = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                this,
                0,
                sessionActivityIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            mediaSession = MediaSession.Builder(this, player)
                .setSessionActivity(pendingIntent)
                .build()
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0 || !keepPlayingInBackground) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        mediaSession?.run {
            runCatching { release() }
            mediaSession = null
        }
        super.onDestroy()
    }

    companion object {
        @Volatile
        private var sharedPlayer: ExoPlayer? = null

        @Volatile
        var keepPlayingInBackground: Boolean = true

        @Volatile
        var isAudioOnlyActive: Boolean = false

        @Volatile
        var isMusicModeActive: Boolean = false

        val audioEffectsManager = AudioEffectsManager()
        val audioDspEngine = AudioDspEngine()

        fun getOrCreatePlayer(context: android.content.Context): ExoPlayer {
            sharedPlayer?.let { return it }
            synchronized(this) {
                sharedPlayer?.let { return it }
                val appContext = context.applicationContext
                val renderersFactory = DefaultRenderersFactory(appContext)
                    .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER)
                    .setEnableDecoderFallback(true)

                val audioAttributes = AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .setUsage(C.USAGE_MEDIA)
                    .build()

                return ExoPlayer.Builder(appContext, renderersFactory)
                    .setAudioAttributes(audioAttributes, true)
                    .setHandleAudioBecomingNoisy(true)
                    .setWakeMode(C.WAKE_MODE_LOCAL)
                    .setSeekBackIncrementMs(10_000L)
                    .setSeekForwardIncrementMs(10_000L)
                    .build()
                    .also { player ->
                        sharedPlayer = player
                        runCatching {
                            if (player.audioSessionId != 0) {
                                audioEffectsManager.attachToSession(player.audioSessionId)
                            }
                        }
                    }
            }
        }

        fun getExistingPlayer(): ExoPlayer? = sharedPlayer

        fun releaseSharedPlayer() {
            synchronized(this) {
                runCatching { audioEffectsManager.release() }
                runCatching { sharedPlayer?.release() }
                sharedPlayer = null
            }
        }
    }
}
