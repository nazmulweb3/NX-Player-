package com.example.ui.screens

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.util.Rational
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.foundation.layout.offset
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.model.AppPreferences
import com.example.model.AspectRatioMode
import com.example.model.EqPreset
import com.example.model.QuickActionId
import com.example.ui.theme.LocalNxTheme
import com.example.ui.theme.PlayerGlassIconButton
import com.example.ui.theme.WarmAmber
import com.example.ui.viewmodel.PlayerUiState
import com.example.ui.viewmodel.PlayerViewModel
import com.example.util.FormatUtils
import com.example.util.ShareHelper
import kotlinx.coroutines.delay

private val PlayerSoftBlue = Color(0xFF64B5F6)
private val PlayerCinemaTop = Color(0xCC060C16)
private val PlayerCinemaBottom = Color(0xD9060C16)

@OptIn(UnstableApi::class)
@Composable
fun VideoPlayerScreen(
    playerViewModel: PlayerViewModel,
    uiState: PlayerUiState,
    preferences: AppPreferences,
    onBack: () -> Unit,
    onOpenCustomize: () -> Unit,
    onToggleShortcutsBar: (Boolean) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onAddBookmark: (String, Long) -> Unit,
    onRemoveBookmark: (String, Long) -> Unit,
    onAddToPlaylist: (String, String) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val resources = androidx.compose.ui.platform.LocalResources.current
    val activity = context as? Activity
    val view = LocalView.current
    val tokens = LocalNxTheme.current
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }

    var controlsVisible by remember { mutableStateOf(true) }
    var lastInteractionMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showRightDrawer by remember { mutableStateOf(false) }

    // Modal dialogs state
    var showAudioTrackDialog by remember { mutableStateOf(false) }
    var showSubtitleDialog by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showSleepDialog by remember { mutableStateOf(false) }
    var showEqualizerSheet by remember { mutableStateOf(false) }
    var showAudioEffectDialog by remember { mutableStateOf(false) }
    var showInfoDialog by remember { mutableStateOf(false) }
    var showNightSlider by remember { mutableStateOf(false) }
    var showQueueDialog by remember { mutableStateOf(false) }
    var showAspectDialog by remember { mutableStateOf(false) }
    var showDisplayDialog by remember { mutableStateOf(false) }
    var showBookmarkDialog by remember { mutableStateOf(false) }
    var showPlaylistDialog by remember { mutableStateOf(false) }
    var showTutorialDialog by remember { mutableStateOf(false) }

    // Track current brightness for Display Settings dialog
    var currentBrightness by remember {
        val initial = activity?.window?.attributes?.screenBrightness ?: 0.5f
        mutableFloatStateOf(if (initial < 0f) 0.5f else initial)
    }

    // Pinch-to-zoom & pan state
    var videoScale by remember { mutableFloatStateOf(1f) }
    var videoOffsetX by remember { mutableFloatStateOf(0f) }
    var videoOffsetY by remember { mutableFloatStateOf(0f) }

    // Gesture overlay state
    var gestureLabel by remember { mutableStateOf<String?>(null) }
    var gestureProgress by remember { mutableFloatStateOf(-1f) }

    // Seeking scrub state
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubPositionMs by remember { mutableLongStateOf(0L) }

    // External subtitle picker
    val subtitlePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            playerViewModel.loadExternalSubtitle(uri)
        }
    }

    // Landscape default + immersive system bars
    DisposableEffect(activity, uiState.isManualPortrait) {
        val originalOrientation = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        activity?.requestedOrientation = if (uiState.isManualPortrait) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
        } else {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
        val window = activity?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            activity?.requestedOrientation = originalOrientation
            if (window != null) {
                WindowCompat.getInsetsController(window, view).show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    // Handle back cleanly (close drawer first, then check lock, then exit)
    BackHandler {
        when {
            showRightDrawer -> showRightDrawer = false
            uiState.isLocked -> onShowMessage(resources.getString(R.string.action_unlock))
            else -> {
                playerViewModel.onExitPlayerScreen()
                onBack()
            }
        }
    }

    val anyOverlayOpen = showRightDrawer || showAudioTrackDialog || showSubtitleDialog ||
        showSpeedDialog || showSleepDialog || showEqualizerSheet || showAudioEffectDialog ||
        showInfoDialog || showQueueDialog || showAspectDialog || showDisplayDialog ||
        showBookmarkDialog || showPlaylistDialog || showTutorialDialog

    // Auto-hide controls timer
    LaunchedEffect(controlsVisible, lastInteractionMs, preferences.autoHideDelay, uiState.isPlaying, isScrubbing, anyOverlayOpen) {
        val delayMs = preferences.autoHideDelay.millis
        if (controlsVisible && delayMs != null && uiState.isPlaying && !isScrubbing && !anyOverlayOpen) {
            delay(delayMs)
            controlsVisible = false
        }
    }

    fun touchControls() {
        lastInteractionMs = System.currentTimeMillis()
        controlsVisible = true
    }

    fun aspectLabelRes(mode: AspectRatioMode): Int = when (mode) {
        AspectRatioMode.FIT -> R.string.aspect_fit
        AspectRatioMode.FILL -> R.string.aspect_stretch
        AspectRatioMode.ZOOM -> R.string.aspect_crop
        AspectRatioMode.ORIGINAL_100 -> R.string.aspect_100
        AspectRatioMode.RATIO_16_9 -> R.string.aspect_16_9
        AspectRatioMode.RATIO_4_3 -> R.string.aspect_4_3
    }

    fun applyBrightness(value: Float) {
        val clamped = value.coerceIn(0.05f, 1f)
        currentBrightness = clamped
        val lp = activity?.window?.attributes
        if (lp != null) {
            lp.screenBrightness = clamped
            activity.window.attributes = lp
        }
    }

    fun resetZoom() {
        videoScale = 1f
        videoOffsetX = 0f
        videoOffsetY = 0f
    }

    fun enterPip() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && activity != null) {
            val ok = runCatching {
                val params = PictureInPictureParams.Builder()
                    .setAspectRatio(Rational(16, 9))
                    .build()
                activity.enterPictureInPictureMode(params)
            }.getOrDefault(false)
            if (!ok) onShowMessage(resources.getString(R.string.pip_unavailable))
        } else {
            onShowMessage(resources.getString(R.string.pip_unavailable))
        }
    }

    val resizeMode = when (uiState.aspectRatio) {
        AspectRatioMode.FIT, AspectRatioMode.ORIGINAL_100 -> AspectRatioFrameLayout.RESIZE_MODE_FIT
        AspectRatioMode.FILL -> AspectRatioFrameLayout.RESIZE_MODE_FILL
        AspectRatioMode.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
        AspectRatioMode.RATIO_16_9 -> AspectRatioFrameLayout.RESIZE_MODE_FIXED_WIDTH
        AspectRatioMode.RATIO_4_3 -> AspectRatioFrameLayout.RESIZE_MODE_FIXED_HEIGHT
    }

    val visibleQuickActions = remember(preferences.quickActionOrder, preferences.hiddenQuickActions) {
        preferences.quickActionOrder.filter { it !in preferences.hiddenQuickActions }
    }

    val isCurrentFavorite = uiState.currentUri.isNotBlank() && uiState.currentUri in preferences.favoriteVideoUris
    val currentBookmarks = remember(preferences.bookmarks, uiState.currentUri) {
        preferences.bookmarks[uiState.currentUri] ?: emptyList()
    }
    val overlayAccent = if (tokens.isLight) PlayerSoftBlue else tokens.accent

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Video Surface (or Audio-Only visual when Video Display switch is OFF)
        if (!uiState.isAudioOnly) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        player = playerViewModel.player
                        useController = false
                        keepScreenOn = true
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    }
                },
                update = { pv ->
                    pv.resizeMode = resizeMode
                    if (pv.player !== playerViewModel.player) {
                        pv.player = playerViewModel.player
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = videoScale
                        scaleY = videoScale
                        translationX = videoOffsetX
                        translationY = videoOffsetY
                    }
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            listOf(overlayAccent.copy(alpha = 0.25f), Color(0xFF050A14))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .clip(CircleShape)
                            .background(overlayAccent.copy(alpha = 0.16f))
                            .border(1.2.dp, overlayAccent.copy(alpha = 0.55f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = overlayAccent,
                            modifier = Modifier.size(46.dp)
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.music_playing),
                        style = MaterialTheme.typography.titleMedium,
                        color = overlayAccent
                    )
                    Text(
                        text = uiState.currentTitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 32.dp)
                    )
                }
            }
        }

        // Gesture layer (tap, double-tap -10/+10, pinch zoom, left brightness, right volume, horizontal seek)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(uiState.isLocked) {
                    detectTapGestures(
                        onTap = {
                            if (uiState.isLocked) {
                                touchControls()
                            } else {
                                controlsVisible = !controlsVisible
                                if (controlsVisible) lastInteractionMs = System.currentTimeMillis()
                            }
                        },
                        onDoubleTap = { offset ->
                            if (uiState.isLocked) return@detectTapGestures
                            val isLeft = offset.x < size.width / 2f
                            if (isLeft) {
                                playerViewModel.seekBy(-10_000L)
                                gestureLabel = "-10s"
                            } else {
                                playerViewModel.seekBy(10_000L)
                                gestureLabel = "+10s"
                            }
                            gestureProgress = -1f
                        }
                    )
                }
                .pointerInput(uiState.isLocked) {
                    if (uiState.isLocked) return@pointerInput
                    detectTransformGestures { _, pan, zoom, _ ->
                        if (zoom != 1f || videoScale > 1.02f) {
                            videoScale = (videoScale * zoom).coerceIn(1f, 3.5f)
                            if (videoScale > 1f) {
                                videoOffsetX = (videoOffsetX + pan.x).coerceIn(-400f, 400f)
                                videoOffsetY = (videoOffsetY + pan.y).coerceIn(-250f, 250f)
                            } else {
                                videoOffsetX = 0f
                                videoOffsetY = 0f
                            }
                        }
                    }
                }
                .pointerInput(uiState.isLocked, uiState.durationMs) {
                    if (uiState.isLocked) return@pointerInput
                    var startX = 0f
                    detectVerticalDragGestures(
                        onDragStart = { startOffset -> startX = startOffset.x },
                        onDragEnd = {
                            gestureLabel = null
                            gestureProgress = -1f
                        },
                        onVerticalDrag = { _, dragAmount ->
                            val delta = -dragAmount / (size.height.coerceAtLeast(1) * 0.9f)
                            if (startX < size.width / 2f) {
                                val next = (currentBrightness + delta).coerceIn(0.05f, 1f)
                                applyBrightness(next)
                                gestureLabel = "${resources.getString(R.string.brightness_label)} ${(next * 100).toInt()}%"
                                gestureProgress = next
                            } else {
                                val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                val cur = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / max
                                val next = (cur + delta).coerceIn(0f, 1f)
                                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, (next * max).toInt(), 0)
                                gestureLabel = "${resources.getString(R.string.volume_label)} ${(next * 100).toInt()}%"
                                gestureProgress = next
                            }
                        }
                    )
                }
                .pointerInput(uiState.isLocked, uiState.durationMs) {
                    if (uiState.isLocked) return@pointerInput
                    var dragStartPos = 0L
                    var accumulatedX = 0f
                    detectHorizontalDragGestures(
                        onDragStart = {
                            dragStartPos = playerViewModel.player.currentPosition
                            accumulatedX = 0f
                        },
                        onDragEnd = {
                            if (kotlin.math.abs(accumulatedX) > 12f) {
                                val deltaMs = (accumulatedX / size.width.coerceAtLeast(1) * 90_000f).toLong()
                                playerViewModel.seekTo(dragStartPos + deltaMs)
                            }
                            gestureLabel = null
                            gestureProgress = -1f
                        },
                        onHorizontalDrag = { _, dragAmount ->
                            accumulatedX += dragAmount
                            val deltaMs = (accumulatedX / size.width.coerceAtLeast(1) * 90_000f).toLong()
                            val target = (dragStartPos + deltaMs).coerceIn(0L, uiState.durationMs.coerceAtLeast(1L))
                            gestureLabel = FormatUtils.formatDuration(target)
                            gestureProgress = -1f
                        }
                    )
                }
        )

        // Clear gesture badge timeout
        LaunchedEffect(gestureLabel) {
            if (gestureLabel != null && gestureProgress < 0f) {
                delay(750L)
                gestureLabel = null
            }
        }

        // Night mode warm/dim overlay
        if (uiState.nightModeEnabled) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(WarmAmber.copy(alpha = uiState.nightModeIntensity * 0.24f))
                    .background(Color.Black.copy(alpha = uiState.nightModeIntensity * 0.45f))
            )
        }

        // Buffering spinner
        if (uiState.isBuffering) {
            CircularProgressIndicator(
                color = overlayAccent,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        // Center gesture indicator pill
        AnimatedVisibility(
            visible = gestureLabel != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black.copy(alpha = 0.72f))
                    .border(0.8.dp, overlayAccent.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = gestureLabel ?: "",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                if (gestureProgress >= 0f) {
                    Spacer(Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .width(110.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.25f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(gestureProgress.coerceIn(0f, 1f))
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(overlayAccent)
                        )
                    }
                }
            }
        }

        // Screen Lock Overlay
        if (uiState.isLocked) {
            AnimatedVisibility(
                visible = controlsVisible,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(16.dp)
            ) {
                PlayerGlassIconButton(
                    icon = Icons.Rounded.LockOpen,
                    contentDescription = stringResource(R.string.action_unlock),
                    onClick = { playerViewModel.toggleLock(); touchControls() },
                    active = true,
                    circleSize = 48.dp,
                    iconSize = 22.dp,
                    modifier = Modifier.testTag("player_unlock_button")
                )
            }
        } else {
            // === 1. TOP HEADER BAR + 2. CIRCULAR QUICK-ACTION SHORTCUTS ROW ===
            AnimatedVisibility(
                visible = controlsVisible && !showRightDrawer,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    PlayerCinemaTop,
                                    Color.Black.copy(alpha = 0.42f),
                                    Color.Transparent
                                )
                            )
                        )
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    // Clean Top Overlay Row: Back + 2-line title | Audio, Subtitle, HW/HW+/SW, More (⋮)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                playerViewModel.onExitPlayerScreen()
                                onBack()
                            },
                            modifier = Modifier.testTag("player_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.action_back),
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Text(
                            text = uiState.currentTitle,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = 14.sp,
                                lineHeight = 16.sp
                            ),
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 6.dp)
                        )

                        // Audio Track selector
                        IconButton(
                            onClick = { touchControls(); showAudioTrackDialog = true },
                            modifier = Modifier.testTag("player_audio_track_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Audiotrack,
                                contentDescription = stringResource(R.string.action_audio_track),
                                tint = Color.White,
                                modifier = Modifier.size(21.dp)
                            )
                        }

                        // Subtitle selector
                        IconButton(
                            onClick = { touchControls(); showSubtitleDialog = true },
                            modifier = Modifier.testTag("player_subtitle_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Subtitles,
                                contentDescription = stringResource(R.string.action_subtitles),
                                tint = if (!uiState.subtitlesDisabled && uiState.subtitleTracks.isNotEmpty()) overlayAccent else Color.White,
                                modifier = Modifier.size(21.dp)
                            )
                        }

                        // HW / HW+ / SW Decoder Badge (clickable cycle)
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable {
                                    touchControls()
                                    val next = playerViewModel.toggleDecoderMode()
                                    onShowMessage(resources.getString(R.string.decoder_switched, next.id))
                                }
                                .testTag("player_decoder_badge"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color.White.copy(alpha = 0.14f))
                                    .border(0.9.dp, Color.White.copy(alpha = 0.75f), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 7.dp, vertical = 3.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = uiState.decoderMode.id,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }
                        }

                        // Three-dot More menu icon (opens Right-Side Glass Drawer)
                        IconButton(
                            onClick = { touchControls(); showRightDrawer = true },
                            modifier = Modifier.testTag("player_more_menu")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = stringResource(R.string.action_more),
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    // Horizontally Scrollable Circular Quick-Action Shortcuts Row (44.dp circles + labels underneath)
                    AnimatedVisibility(visible = preferences.showShortcutsBar) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("player_quick_actions_row")
                        ) {
                            items(items = visibleQuickActions, key = { it.id }) { action ->
                                val (icon, active, activeTint) = when (action) {
                                    QuickActionId.NIGHT_MODE -> Triple(Icons.Rounded.NightlightRound, uiState.nightModeEnabled, overlayAccent)
                                    QuickActionId.CUSTOMISE -> Triple(Icons.Rounded.Edit, false, overlayAccent)
                                    QuickActionId.SHUFFLE -> Triple(Icons.Rounded.Shuffle, uiState.shuffleEnabled, overlayAccent)
                                    QuickActionId.MUTE -> Triple(
                                        if (uiState.isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                        uiState.isMuted,
                                        overlayAccent
                                    )
                                    QuickActionId.SLEEP_TIMER -> Triple(
                                        Icons.Rounded.Timer,
                                        uiState.sleepTimerRemainingSec > 0 || uiState.sleepAtEndOfVideo,
                                        overlayAccent
                                    )
                                    QuickActionId.AB_REPEAT -> Triple(Icons.Rounded.Repeat, uiState.abPointAMs != null, overlayAccent)
                                    QuickActionId.AUDIO_EFFECT -> Triple(
                                        Icons.Rounded.GraphicEq,
                                        uiState.eqEnabled && (uiState.bassBoostStrength > 0 || uiState.loudnessGainMb > 0 || uiState.virtualizerStrength > 0),
                                        overlayAccent
                                    )
                                    QuickActionId.EQUALIZER -> Triple(Icons.Rounded.Equalizer, uiState.eqEnabled, overlayAccent)
                                    QuickActionId.SPEED -> Triple(Icons.Rounded.Speed, uiState.playbackSpeed != 1.0f, overlayAccent)
                                    QuickActionId.SCREENSHOT -> Triple(Icons.Rounded.CenterFocusStrong, false, overlayAccent)
                                    QuickActionId.BG_PLAY -> Triple(Icons.Rounded.Headphones, uiState.bgPlayEnabled, overlayAccent)
                                    QuickActionId.ROTATION -> Triple(Icons.Rounded.ScreenRotation, uiState.isManualPortrait, overlayAccent)
                                    QuickActionId.LOOP -> Triple(Icons.Rounded.RepeatOne, uiState.loopEnabled, Color(0xFF6B85FF))
                                }
                                val label = when (action) {
                                    QuickActionId.CUSTOMISE -> stringResource(R.string.action_customise_items)
                                    QuickActionId.SPEED -> stringResource(R.string.action_speed_label)
                                    else -> quickActionLabel(action, uiState.playbackSpeed)
                                }
                                Column(
                                    modifier = Modifier
                                        .width(56.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            touchControls()
                                            when (action) {
                                                QuickActionId.NIGHT_MODE -> {
                                                    val nextOn = !uiState.nightModeEnabled
                                                    playerViewModel.toggleNightMode()
                                                    showNightSlider = nextOn
                                                }
                                                QuickActionId.CUSTOMISE -> onOpenCustomize()
                                                QuickActionId.SHUFFLE -> playerViewModel.toggleShuffle()
                                                QuickActionId.MUTE -> playerViewModel.toggleMute()
                                                QuickActionId.SLEEP_TIMER -> showSleepDialog = true
                                                QuickActionId.AB_REPEAT -> {
                                                    when (playerViewModel.onAbRepeatTap()) {
                                                        "A" -> onShowMessage(
                                                            resources.getString(
                                                                R.string.ab_set_a,
                                                                FormatUtils.formatDuration(playerViewModel.player.currentPosition)
                                                            )
                                                        )
                                                        "AB" -> {
                                                            val s = playerViewModel.state.value
                                                            onShowMessage(
                                                                resources.getString(
                                                                    R.string.ab_active,
                                                                    FormatUtils.formatDuration(s.abPointAMs ?: 0L),
                                                                    FormatUtils.formatDuration(s.abPointBMs ?: 0L)
                                                                )
                                                            )
                                                        }
                                                        "CLEAR" -> onShowMessage(resources.getString(R.string.ab_cleared))
                                                    }
                                                }
                                                QuickActionId.AUDIO_EFFECT -> showAudioEffectDialog = true
                                                QuickActionId.EQUALIZER -> showEqualizerSheet = true
                                                QuickActionId.SPEED -> showSpeedDialog = true
                                                QuickActionId.SCREENSHOT -> {
                                                    playerViewModel.captureScreenshot { ok ->
                                                        onShowMessage(
                                                            resources.getString(
                                                                if (ok) R.string.screenshot_saved else R.string.screenshot_failed
                                                            )
                                                        )
                                                    }
                                                }
                                                QuickActionId.BG_PLAY -> {
                                                    val nextOn = !uiState.bgPlayEnabled
                                                    playerViewModel.toggleBackgroundPlay()
                                                    onShowMessage(
                                                        resources.getString(
                                                            if (nextOn) R.string.bg_play_enabled else R.string.bg_play_disabled
                                                        )
                                                    )
                                                }
                                                QuickActionId.ROTATION -> playerViewModel.toggleManualRotation()
                                                QuickActionId.LOOP -> playerViewModel.toggleLoop()
                                            }
                                        }
                                        .padding(vertical = 2.dp)
                                        .testTag("quick_action_${action.id}"),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(contentAlignment = Alignment.TopEnd) {
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(44.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (action == QuickActionId.LOOP && active) Color(0xFF5C7CFA).copy(alpha = 0.72f)
                                                    else if (active) activeTint.copy(alpha = 0.30f)
                                                    else Color.Black.copy(alpha = 0.46f)
                                                )
                                                .border(
                                                    width = 0.8.dp,
                                                    color = if (active) activeTint.copy(alpha = 0.85f)
                                                    else Color.White.copy(alpha = 0.24f),
                                                    shape = CircleShape
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (action == QuickActionId.SPEED) {
                                                Text(
                                                    text = "${FormatUtils.formatSpeed(uiState.playbackSpeed)}X",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (active) activeTint else Color.White,
                                                    maxLines = 1
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = icon,
                                                    contentDescription = label,
                                                    tint = if (action == QuickActionId.LOOP && active) Color.White
                                                    else if (active) activeTint
                                                    else Color.White.copy(alpha = 0.94f),
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                        if (action == QuickActionId.AUDIO_EFFECT && active) {
                                            Box(
                                                modifier = Modifier
                                                    .offset(x = (-2).dp, y = 2.dp)
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(0xFFEF4444))
                                                    .border(1.dp, Color.White.copy(alpha = 0.75f), CircleShape)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        text = label,
                                        fontSize = 9.5.sp,
                                        lineHeight = 11.sp,
                                        color = if (active) activeTint else Color.White.copy(alpha = 0.88f),
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // Optional compact Night Mode warmth/dim slider
                    AnimatedVisibility(visible = showNightSlider && uiState.nightModeEnabled) {
                        Row(
                            modifier = Modifier
                                .padding(top = 4.dp, start = 8.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.62f))
                                .padding(horizontal = 14.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.BrightnessHigh, null, tint = WarmAmber, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Slider(
                                value = uiState.nightModeIntensity,
                                onValueChange = { touchControls(); playerViewModel.setNightModeIntensity(it) },
                                valueRange = 0.15f..0.85f,
                                colors = SliderDefaults.colors(thumbColor = WarmAmber, activeTrackColor = WarmAmber),
                                modifier = Modifier.width(160.dp)
                            )
                        }
                    }
                }
            }

            // === 3. CLEAN BOTTOM PLAYER CONTROLS ===
            AnimatedVisibility(
                visible = controlsVisible && !showRightDrawer,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.45f),
                                    PlayerCinemaBottom
                                )
                            )
                        )
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    // Timeline Row: current timestamp | thin cyan/blue slider | total duration
                    val duration = uiState.durationMs.coerceAtLeast(1L)
                    val displayPos = if (isScrubbing) scrubPositionMs else uiState.positionMs.coerceIn(0L, duration)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = FormatUtils.formatDuration(displayPos),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Medium
                        )
                        Slider(
                            value = displayPos.toFloat(),
                            onValueChange = {
                                isScrubbing = true
                                scrubPositionMs = it.toLong()
                                lastInteractionMs = System.currentTimeMillis()
                            },
                            onValueChangeFinished = {
                                playerViewModel.seekTo(scrubPositionMs)
                                isScrubbing = false
                            },
                            valueRange = 0f..duration.toFloat(),
                            colors = SliderDefaults.colors(
                                thumbColor = Color(0xFF4FC3F7),
                                activeTrackColor = Color(0xFF4FC3F7),
                                inactiveTrackColor = Color.White.copy(alpha = 0.30f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(28.dp)
                                .padding(horizontal = 8.dp)
                                .testTag("player_seek_slider")
                        )
                        Text(
                            text = FormatUtils.formatDuration(uiState.durationMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }

                    // Action Row: Lock far left | Previous, Play/Pause, Next centered | PiP + Aspect Ratio far right
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left area: Lock padlock
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            IconButton(
                                onClick = { playerViewModel.toggleLock(); touchControls() },
                                modifier = Modifier.testTag("player_lock_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = stringResource(R.string.action_lock),
                                    tint = Color.White,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }

                        // Center area: Previous | Play/Pause | Next
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            IconButton(
                                onClick = { touchControls(); playerViewModel.playPrevious() },
                                modifier = Modifier.testTag("player_prev_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SkipPrevious,
                                    contentDescription = stringResource(R.string.action_previous),
                                    tint = Color.White,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.16f))
                                    .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                                    .clickable { touchControls(); playerViewModel.togglePlayPause() }
                                    .testTag("player_play_pause_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (uiState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (uiState.isPlaying) stringResource(R.string.action_pause) else stringResource(R.string.action_play),
                                    tint = Color.White,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            IconButton(
                                onClick = { touchControls(); playerViewModel.playNext() },
                                modifier = Modifier.testTag("player_next_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SkipNext,
                                    contentDescription = stringResource(R.string.action_next),
                                    tint = Color.White,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }

                        // Right area: Picture-in-Picture + Aspect Ratio toggle
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { touchControls(); enterPip() },
                                modifier = Modifier.testTag("player_pip_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PictureInPictureAlt,
                                    contentDescription = stringResource(R.string.action_pip),
                                    tint = Color.White,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    touchControls()
                                    val next = playerViewModel.cycleAspectRatio()
                                    if (next == AspectRatioMode.ORIGINAL_100) resetZoom()
                                    onShowMessage(resources.getString(aspectLabelRes(next)))
                                },
                                modifier = Modifier.testTag("player_aspect_ratio_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AspectRatio,
                                    contentDescription = stringResource(R.string.action_aspect_ratio),
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // === 4. RIGHT-SIDE TRANSLUCENT DARK FROSTED GLASS OVERLAY DRAWER ===
        PlayerRightGlassDrawer(
            visible = showRightDrawer,
            isFavorite = isCurrentFavorite,
            videoDisplayOn = !uiState.isAudioOnly,
            shortcutsVisible = preferences.showShortcutsBar,
            onDismiss = { showRightDrawer = false; touchControls() },
            onPlayingQueue = { showQueueDialog = true },
            onAspectRatio = { showAspectDialog = true },
            onDisplaySettings = { showDisplayDialog = true },
            onBookmark = { showBookmarkDialog = true },
            onCut = {
                if (uiState.currentUri.isNotBlank()) {
                    val launched = runCatching {
                        val editIntent = Intent(Intent.ACTION_EDIT).apply {
                            setDataAndType(Uri.parse(uiState.currentUri), "video/*")
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(editIntent, resources.getString(R.string.drawer_cut)))
                    }.isSuccess
                    if (!launched) {
                        onShowMessage(resources.getString(R.string.cut_no_editor))
                    }
                }
            },
            onToggleFavourite = {
                if (uiState.currentUri.isNotBlank()) {
                    onToggleFavorite(uiState.currentUri)
                    onShowMessage(resources.getString(if (isCurrentFavorite) R.string.fav_removed else R.string.fav_added))
                }
            },
            onAddToPlaylist = { showPlaylistDialog = true },
            onInformation = { showInfoDialog = true },
            onShare = {
                if (uiState.currentUri.isNotBlank()) {
                    ShareHelper.shareVideo(
                        context,
                        uiState.currentUri,
                        uiState.currentTitle,
                        uiState.currentVideo?.mimeType ?: "video/*"
                    )
                }
            },
            onTutorial = { showTutorialDialog = true },
            onMore = { onOpenCustomize() },
            onToggleVideoDisplay = { displayOn ->
                val wantAudioOnly = !displayOn
                if (uiState.isAudioOnly != wantAudioOnly) {
                    playerViewModel.toggleAudioOnly()
                }
            },
            onToggleShortcuts = { visible ->
                onToggleShortcutsBar(visible)
            }
        )
    }

    // === IN-PLAYER MODALS & DIALOGS ===
    if (showAudioTrackDialog) {
        TrackSelectorDialog(
            title = stringResource(R.string.action_audio_track),
            tracks = uiState.audioTracks,
            showDisableOption = false,
            disabledSelected = false,
            onSelect = { it?.let(playerViewModel::selectAudioTrack) },
            onDismiss = { showAudioTrackDialog = false }
        )
    }
    if (showSubtitleDialog) {
        TrackSelectorDialog(
            title = stringResource(R.string.action_subtitles),
            tracks = uiState.subtitleTracks,
            showDisableOption = true,
            disabledSelected = uiState.subtitlesDisabled,
            onSelect = { playerViewModel.selectSubtitleTrack(it) },
            onLoadExternalSubtitle = { subtitlePicker.launch(arrayOf("*/*")) },
            onDismiss = { showSubtitleDialog = false }
        )
    }
    if (showSpeedDialog) {
        SpeedDialog(
            currentSpeed = uiState.playbackSpeed,
            onSpeedChange = playerViewModel::setPlaybackSpeed,
            onDismiss = { showSpeedDialog = false }
        )
    }
    if (showSleepDialog) {
        SleepTimerDialog(
            selectedMinutes = uiState.sleepTimerMinutesSelected,
            remainingSec = uiState.sleepTimerRemainingSec,
            endOfVideoActive = uiState.sleepAtEndOfVideo,
            onSelectMinutes = { mins ->
                playerViewModel.setSleepTimer(mins)
                if (mins == -1) {
                    onShowMessage(resources.getString(R.string.sleep_end_active))
                }
            },
            onDismiss = { showSleepDialog = false }
        )
    }
    if (showAudioEffectDialog) {
        AudioEffectDialog(
            enabled = uiState.eqEnabled,
            bassBoost = uiState.bassBoostStrength,
            loudnessGain = uiState.loudnessGainMb,
            virtualizerStrength = uiState.virtualizerStrength,
            onToggleEnabled = { playerViewModel.updateEq(enabled = it) },
            onBassChange = { playerViewModel.updateEq(enabled = true, bassBoost = it) },
            onLoudnessChange = { playerViewModel.updateEq(enabled = true, loudnessGain = it) },
            onVirtualizerChange = { playerViewModel.updateEq(enabled = true, virtualizerStrength = it) },
            onDismiss = { showAudioEffectDialog = false }
        )
    }
    if (showEqualizerSheet) {
        EqualizerSheet(
            enabled = uiState.eqEnabled,
            preset = uiState.eqPreset,
            bands = uiState.eqBands,
            bassBoost = uiState.bassBoostStrength,
            loudnessGain = uiState.loudnessGainMb,
            onToggleEnabled = { playerViewModel.updateEq(enabled = it) },
            onSelectPreset = { p -> playerViewModel.updateEq(enabled = true, preset = p, bands = p.bandFactors) },
            onBandChange = { idx, v ->
                val next = uiState.eqBands.toMutableList()
                if (idx in next.indices) next[idx] = v
                playerViewModel.updateEq(enabled = true, preset = EqPreset.NORMAL, bands = next)
            },
            onBassChange = { playerViewModel.updateEq(enabled = true, bassBoost = it) },
            onLoudnessChange = { playerViewModel.updateEq(enabled = true, loudnessGain = it) },
            onDismiss = { showEqualizerSheet = false }
        )
    }
    if (showQueueDialog) {
        PlayingQueueDialog(
            queue = uiState.queue,
            currentIndex = uiState.currentIndex,
            onSelectIndex = { idx -> playerViewModel.playQueueIndex(idx) },
            onDismiss = { showQueueDialog = false }
        )
    }
    if (showAspectDialog) {
        AspectRatioDialog(
            current = uiState.aspectRatio,
            onSelect = { mode ->
                playerViewModel.setAspectRatio(mode)
                if (mode == AspectRatioMode.ORIGINAL_100) resetZoom()
                onShowMessage(resources.getString(aspectLabelRes(mode)))
            },
            onDismiss = { showAspectDialog = false }
        )
    }
    if (showDisplayDialog) {
        DisplaySettingsDialog(
            brightness = currentBrightness,
            nightModeEnabled = uiState.nightModeEnabled,
            nightModeIntensity = uiState.nightModeIntensity,
            isPortrait = uiState.isManualPortrait,
            onBrightnessChange = ::applyBrightness,
            onToggleNightMode = { playerViewModel.toggleNightMode() },
            onNightIntensityChange = { playerViewModel.setNightModeIntensity(it) },
            onToggleOrientation = { playerViewModel.toggleManualRotation() },
            onResetZoom = ::resetZoom,
            onDismiss = { showDisplayDialog = false }
        )
    }
    if (showBookmarkDialog) {
        BookmarkDialog(
            bookmarks = currentBookmarks,
            currentPositionMs = playerViewModel.player.currentPosition.coerceAtLeast(0L),
            onAddCurrent = {
                val pos = playerViewModel.player.currentPosition.coerceAtLeast(0L)
                if (uiState.currentUri.isNotBlank()) {
                    onAddBookmark(uiState.currentUri, pos)
                    onShowMessage(resources.getString(R.string.bookmark_saved, FormatUtils.formatDuration(pos)))
                }
            },
            onSeekTo = { ts -> playerViewModel.seekTo(ts) },
            onRemove = { ts ->
                if (uiState.currentUri.isNotBlank()) onRemoveBookmark(uiState.currentUri, ts)
            },
            onDismiss = { showBookmarkDialog = false }
        )
    }
    if (showPlaylistDialog && uiState.currentUri.isNotBlank()) {
        AddToPlaylistDialog(
            playlists = preferences.playlists,
            onSelectPlaylist = { pl ->
                onAddToPlaylist(pl.id, uiState.currentUri)
                showPlaylistDialog = false
            },
            onCreateQuick = onCreatePlaylist,
            onDismiss = { showPlaylistDialog = false }
        )
    }
    if (showTutorialDialog) {
        TutorialDialog(onDismiss = { showTutorialDialog = false })
    }
    if (showInfoDialog && uiState.currentVideo != null) {
        VideoInfoDialog(
            video = uiState.currentVideo,
            decoderLabel = uiState.decoderMode.id,
            onDismiss = { showInfoDialog = false }
        )
    }
}
