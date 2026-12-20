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
import android.view.Gravity
import android.view.ViewGroup
import android.view.WindowManager
import android.graphics.Color as AndroidColor
import android.graphics.Typeface
import android.util.TypedValue
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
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
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Replay10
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
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.data.PlayerDisplayPrefsStore
import com.example.model.AppPreferences
import com.example.model.AspectRatioMode
import com.example.model.EqPreset
import com.example.model.QuickActionId
import com.example.ui.theme.LocalNxTheme
import com.example.ui.theme.PlayerGlassIconButton
import com.example.ui.theme.WarmAmber
import com.example.ui.viewmodel.PlayerUiState
import com.example.ui.viewmodel.PlayerViewModel
import com.example.service.MediaPlaybackService
import com.example.util.FormatUtils
import com.example.util.ShareHelper
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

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
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }

    var controlsVisible by remember { mutableStateOf(true) }
    var lastInteractionMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showRightDrawer by remember { mutableStateOf(false) }
    var showTabbedSettingsPanel by remember { mutableStateOf(false) }
    var tabbedSettingsInitialTab by remember { mutableStateOf(0) }
    var shortcutsExpanded by remember { mutableStateOf(false) }

    // SharedPreferences-backed MX Player display/navigation/subtitle settings
    val displayPrefsStore = remember(context) { PlayerDisplayPrefsStore(context) }
    val displaySettings by displayPrefsStore.settings.collectAsStateWithLifecycle()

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

    // Track current brightness & volume for MX-style left/right vertical pill bars
    var currentBrightness by remember {
        val initial = activity?.window?.attributes?.screenBrightness ?: 0.5f
        mutableFloatStateOf(if (initial < 0f) 0.5f else initial)
    }
    var showBrightnessPill by remember { mutableStateOf(false) }
    var showVolumePill by remember { mutableStateOf(false) }
    var currentVolumeRatio by remember {
        val ratio = runCatching {
            val am = audioManager ?: return@runCatching 0.5f
            val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            am.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / max
        }.getOrDefault(0.5f)
        mutableFloatStateOf(ratio)
    }
    var kidsTouchEffectPos by remember { mutableStateOf<Pair<Float, Float>?>(null) }

    // Pinch-to-zoom & pan state (50% to 300%)
    var videoScale by remember { mutableFloatStateOf(1f) }
    var videoOffsetX by remember { mutableFloatStateOf(0f) }
    var videoOffsetY by remember { mutableFloatStateOf(0f) }

    // Sleek center Aspect Ratio / Resize floating pill badge state (fades out after 1.5s)
    var aspectBadgeText by remember { mutableStateOf<String?>(null) }
    var aspectBadgeTrigger by remember { mutableLongStateOf(0L) }

    // Held PlayerView reference so surface is cleanly detached on exit
    var playerViewRef by remember { mutableStateOf<PlayerView?>(null) }
    val latestBgPlay by rememberUpdatedState(uiState.bgPlayEnabled)

    // Gesture overlay state (for horizontal seek & double-tap only)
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

    // Show graceful error / SW fallback recovery messages without crashing
    val errorToast by playerViewModel.playbackErrorMessage.collectAsStateWithLifecycle()
    LaunchedEffect(errorToast) {
        val msg = errorToast
        if (!msg.isNullOrBlank()) {
            onShowMessage(msg)
            playerViewModel.consumeErrorMessage()
        }
    }

    // Track last applied SubtitleView style key so AndroidView update never allocates Typeface/CaptionStyleCompat repeatedly
    val lastSubtitleKeyRef = remember { arrayOfNulls<Any>(1) }

    // Cleanly detach PlayerView and release video AudioEffect when leaving player screen
    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                playerViewRef?.player = null
                playerViewRef = null
            }
            if (!latestBgPlay && !MediaPlaybackService.isMusicModeActive) {
                try {
                    MediaPlaybackService.audioEffectsManager.release()
                } catch (_: Throwable) {
                }
            }
        }
    }

    // Orientation, notch cutout, keepScreenOn, and immersive system bars
    DisposableEffect(activity, uiState.isManualPortrait, displaySettings.orientationMode, displaySettings.fullscreenNotchCutout, displaySettings.keepScreenOn) {
        val originalOrientation = runCatching {
            activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }.getOrDefault(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED)
        runCatching {
            activity?.requestedOrientation = when {
                uiState.isManualPortrait || displaySettings.orientationMode == "Portrait" -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                displaySettings.orientationMode == "Auto Rotation" -> ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
                else -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            }
        }
        val window = activity?.window
        if (window != null) {
            runCatching {
                if (displaySettings.keepScreenOn) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val lp = window.attributes
                    lp.layoutInDisplayCutoutMode = if (displaySettings.fullscreenNotchCutout) {
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                    } else {
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_NEVER
                    }
                    window.attributes = lp
                }
                val controller = WindowCompat.getInsetsController(window, view)
                controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose {
            runCatching { activity?.requestedOrientation = originalOrientation }
            if (window != null) {
                runCatching {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    WindowCompat.getInsetsController(window, view).show(WindowInsetsCompat.Type.systemBars())
                }
            }
        }
    }

    // Handle back cleanly (close overlays first, then check lock, then exit)
    BackHandler {
        when {
            showTabbedSettingsPanel -> showTabbedSettingsPanel = false
            showRightDrawer -> showRightDrawer = false
            uiState.isLocked -> onShowMessage(resources.getString(R.string.action_unlock))
            else -> {
                playerViewModel.onExitPlayerScreen()
                onBack()
            }
        }
    }

    val anyOverlayOpen = showRightDrawer || showTabbedSettingsPanel || showAudioTrackDialog || showSubtitleDialog ||
        showSpeedDialog || showSleepDialog || showEqualizerSheet || showAudioEffectDialog ||
        showInfoDialog || showQueueDialog || showAspectDialog || showDisplayDialog ||
        showBookmarkDialog || showPlaylistDialog || showTutorialDialog

    // Auto-hide controls timer driven by SharedPreferences Navigation/Controls setting
    LaunchedEffect(controlsVisible, lastInteractionMs, displaySettings.autoHideSeconds, uiState.isPlaying, isScrubbing, anyOverlayOpen) {
        val delayMs = displaySettings.autoHideSeconds * 1000L
        if (controlsVisible && uiState.isPlaying && !isScrubbing && !anyOverlayOpen) {
            delay(delayMs)
            controlsVisible = false
        }
    }

    fun touchControls() {
        lastInteractionMs = System.currentTimeMillis()
        controlsVisible = true
    }

    fun aspectBadgeRes(mode: AspectRatioMode): Int = when (mode) {
        AspectRatioMode.FIT -> R.string.aspect_fit_badge
        AspectRatioMode.FILL -> R.string.aspect_stretch_badge
        AspectRatioMode.ZOOM -> R.string.aspect_crop_badge
        AspectRatioMode.ORIGINAL_100 -> R.string.aspect_100_badge
        AspectRatioMode.RATIO_16_9 -> R.string.aspect_16_9
        AspectRatioMode.RATIO_4_3 -> R.string.aspect_4_3
    }

    fun showAspectBadge(mode: AspectRatioMode, scaleOverride: Float? = null) {
        val base = resources.getString(aspectBadgeRes(mode))
        val effectiveScale = scaleOverride ?: videoScale
        aspectBadgeText = if (abs(effectiveScale - 1f) > 0.02f && mode != AspectRatioMode.ORIGINAL_100) {
            "$base ${(effectiveScale * 100f).roundToInt()}%"
        } else {
            base
        }
        aspectBadgeTrigger = System.currentTimeMillis()
    }

    fun applyBrightness(value: Float) {
        val clamped = value.coerceIn(0.05f, 1f)
        currentBrightness = clamped
        runCatching {
            val lp = activity?.window?.attributes
            if (lp != null) {
                lp.screenBrightness = clamped
                activity.window.attributes = lp
            }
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
        AspectRatioMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
        AspectRatioMode.FILL -> AspectRatioFrameLayout.RESIZE_MODE_FILL
        AspectRatioMode.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
        AspectRatioMode.ORIGINAL_100 -> AspectRatioFrameLayout.RESIZE_MODE_FIXED_WIDTH
        AspectRatioMode.RATIO_16_9 -> AspectRatioFrameLayout.RESIZE_MODE_FIXED_WIDTH
        AspectRatioMode.RATIO_4_3 -> AspectRatioFrameLayout.RESIZE_MODE_FIXED_HEIGHT
    }

    val visibleQuickActions = remember(preferences.quickActionOrder, preferences.hiddenQuickActions) {
        preferences.quickActionOrder.filter { it !in preferences.hiddenQuickActions }
    }
    val primaryOrder = remember {
        listOf(
            QuickActionId.SPEED,
            QuickActionId.SCREENSHOT,
            QuickActionId.BG_PLAY,
            QuickActionId.ROTATION,
            QuickActionId.LOOP
        )
    }
    val primaryQuickActions = remember(visibleQuickActions) {
        val preferred = primaryOrder.filter { it in visibleQuickActions }
        if (preferred.isNotEmpty()) preferred else visibleQuickActions.take(5)
    }
    val secondaryQuickActions = remember(visibleQuickActions, primaryQuickActions) {
        visibleQuickActions.filter { it !in primaryQuickActions }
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
                        playerViewRef = this
                    }
                },
                update = { pv ->
                    playerViewRef = pv
                    if (pv.resizeMode != resizeMode) {
                        pv.resizeMode = resizeMode
                        pv.requestLayout()
                    }
                    pv.keepScreenOn = displaySettings.keepScreenOn
                    if (pv.player !== playerViewModel.player) {
                        pv.player = playerViewModel.player
                    }
                    // Apply SubtitleView style ONLY when subtitle settings actually change (prevents GC/layout thrash during playback)
                    val styleKey = listOf(
                        displaySettings.subtitleSizeSp,
                        displaySettings.subtitleScalePercent,
                        displaySettings.subtitleBottomMargin,
                        displaySettings.subtitleFont,
                        displaySettings.subtitleBold,
                        displaySettings.subtitleBgEnabled,
                        displaySettings.subtitleBgColorHex,
                        displaySettings.subtitleLayoutBgEnabled,
                        displaySettings.subtitleLayoutBgColorHex,
                        displaySettings.subtitleBorderEnabled,
                        displaySettings.subtitleImproveStroke,
                        displaySettings.subtitleShadow,
                        displaySettings.subtitleBorderOpacityPercent,
                        displaySettings.subtitleBorderColorHex,
                        displaySettings.subtitleTextColorHex,
                        displaySettings.subtitleAlignment
                    )
                    if (lastSubtitleKeyRef[0] != styleKey) {
                        lastSubtitleKeyRef[0] = styleKey
                        runCatching {
                            pv.subtitleView?.let { sv ->
                                sv.setApplyEmbeddedStyles(false)
                                sv.setApplyEmbeddedFontSizes(false)
                                val scaledSize = (displaySettings.subtitleSizeSp * displaySettings.subtitleScalePercent / 100f).coerceIn(10f, 64f)
                                sv.setFixedTextSize(TypedValue.COMPLEX_UNIT_SP, scaledSize)
                                sv.setBottomPaddingFraction((displaySettings.subtitleBottomMargin / 100f).coerceIn(0f, 0.5f))

                                val baseTypeface = when (displaySettings.subtitleFont) {
                                    "Sans Serif" -> Typeface.SANS_SERIF
                                    "Serif" -> Typeface.SERIF
                                    "Monospace" -> Typeface.MONOSPACE
                                    else -> Typeface.DEFAULT
                                }
                                val styledTypeface = if (displaySettings.subtitleBold) {
                                    Typeface.create(baseTypeface, Typeface.BOLD)
                                } else {
                                    Typeface.create(baseTypeface, Typeface.NORMAL)
                                }
                                val bgColor = when {
                                    displaySettings.subtitleBgEnabled -> displaySettings.subtitleBgColorHex.toInt()
                                    displaySettings.subtitleLayoutBgEnabled -> displaySettings.subtitleLayoutBgColorHex.toInt()
                                    else -> AndroidColor.TRANSPARENT
                                }
                                val edgeType = when {
                                    displaySettings.subtitleBorderEnabled && displaySettings.subtitleImproveStroke -> CaptionStyleCompat.EDGE_TYPE_OUTLINE
                                    displaySettings.subtitleBorderEnabled -> CaptionStyleCompat.EDGE_TYPE_OUTLINE
                                    displaySettings.subtitleShadow -> CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW
                                    else -> CaptionStyleCompat.EDGE_TYPE_NONE
                                }
                                val borderAlpha = (displaySettings.subtitleBorderOpacityPercent * 255 / 100).coerceIn(0, 255)
                                val rawBorder = displaySettings.subtitleBorderColorHex.toInt()
                                val edgeColor = AndroidColor.argb(
                                    borderAlpha,
                                    AndroidColor.red(rawBorder),
                                    AndroidColor.green(rawBorder),
                                    AndroidColor.blue(rawBorder)
                                )
                                sv.setStyle(
                                    CaptionStyleCompat(
                                        displaySettings.subtitleTextColorHex.toInt(),
                                        bgColor,
                                        AndroidColor.TRANSPARENT,
                                        edgeType,
                                        edgeColor,
                                        styledTypeface
                                    )
                                )
                                val lp = sv.layoutParams as? FrameLayout.LayoutParams
                                if (lp != null) {
                                    val targetGravity = when (displaySettings.subtitleAlignment) {
                                        "Left" -> Gravity.START or Gravity.BOTTOM
                                        "Right" -> Gravity.END or Gravity.BOTTOM
                                        else -> Gravity.CENTER_HORIZONTAL or Gravity.BOTTOM
                                    }
                                    if (lp.gravity != targetGravity) {
                                        lp.gravity = targetGravity
                                        sv.layoutParams = lp
                                    }
                                }
                            }
                        }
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

        // Gesture layer (tap, double-tap Play/Pause or skip, pinch zoom, LEFT=Volume pill, RIGHT=Brightness pill, horizontal seek)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(uiState.isLocked, displaySettings.doubleTapPlayPause, displaySettings.moveIntervalSec, displaySettings.lockMode) {
                    detectTapGestures(
                        onTap = { offset ->
                            if (uiState.isLocked) {
                                touchControls()
                                if (displaySettings.lockMode == "Kids Lock + Touch Effects") {
                                    kidsTouchEffectPos = offset.x to offset.y
                                }
                            } else {
                                controlsVisible = !controlsVisible
                                if (controlsVisible) lastInteractionMs = System.currentTimeMillis()
                            }
                        },
                        onDoubleTap = { offset ->
                            if (uiState.isLocked) return@detectTapGestures
                            if (displaySettings.doubleTapPlayPause) {
                                playerViewModel.togglePlayPause()
                                gestureLabel = if (playerViewModel.state.value.isPlaying) "Play" else "Pause"
                            } else {
                                val stepMs = displaySettings.moveIntervalSec * 1000L
                                val isLeft = offset.x < size.width / 2f
                                if (isLeft) {
                                    playerViewModel.seekBy(-stepMs)
                                    gestureLabel = "-${displaySettings.moveIntervalSec}s"
                                } else {
                                    playerViewModel.seekBy(stepMs)
                                    gestureLabel = "+${displaySettings.moveIntervalSec}s"
                                }
                            }
                            gestureProgress = -1f
                        }
                    )
                }
                .pointerInput(uiState.isLocked) {
                    if (uiState.isLocked) return@pointerInput
                    detectTransformGestures { _, pan, zoom, _ ->
                        if (zoom != 1f || abs(videoScale - 1f) > 0.02f) {
                            val nextScale = (videoScale * zoom).coerceIn(0.5f, 3.0f)
                            videoScale = nextScale
                            if (nextScale > 1.0f) {
                                val maxPanX = (size.width * (nextScale - 1f) * 0.5f).coerceAtLeast(120f)
                                val maxPanY = (size.height * (nextScale - 1f) * 0.5f).coerceAtLeast(80f)
                                videoOffsetX = (videoOffsetX + pan.x).coerceIn(-maxPanX, maxPanX)
                                videoOffsetY = (videoOffsetY + pan.y).coerceIn(-maxPanY, maxPanY)
                            } else {
                                videoOffsetX = 0f
                                videoOffsetY = 0f
                            }
                            if (zoom != 1f) {
                                showAspectBadge(uiState.aspectRatio, nextScale)
                            }
                        }
                    }
                }
                .pointerInput(uiState.isLocked, displaySettings.brightnessGestureEnabled, displaySettings.volumeGestureEnabled) {
                    if (uiState.isLocked) return@pointerInput
                    var startX = 0f
                    detectVerticalDragGestures(
                        onDragStart = { startOffset -> startX = startOffset.x },
                        onDragEnd = {
                            showBrightnessPill = false
                            showVolumePill = false
                        },
                        onDragCancel = {
                            showBrightnessPill = false
                            showVolumePill = false
                        },
                        onVerticalDrag = { _, dragAmount ->
                            val delta = -dragAmount / (size.height.coerceAtLeast(1) * 0.85f)
                            if (startX >= size.width / 2f) {
                                // RIGHT half = Screen Brightness pill bar on far right
                                if (displaySettings.brightnessGestureEnabled) {
                                    val next = (currentBrightness + delta).coerceIn(0.05f, 1f)
                                    applyBrightness(next)
                                    showBrightnessPill = true
                                    showVolumePill = false
                                }
                            } else {
                                // LEFT half = Device Media Volume pill bar on far left
                                if (displaySettings.volumeGestureEnabled) {
                                    runCatching {
                                        val am = audioManager ?: return@runCatching
                                        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                        val cur = am.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / max
                                        val next = (cur + delta).coerceIn(0f, 1f)
                                        am.setStreamVolume(AudioManager.STREAM_MUSIC, (next * max).toInt(), 0)
                                        currentVolumeRatio = next
                                    }
                                    showVolumePill = true
                                    showBrightnessPill = false
                                }
                            }
                        }
                    )
                }
                .pointerInput(uiState.isLocked, uiState.durationMs, displaySettings.seekSpeedSecPerCm) {
                    if (uiState.isLocked) return@pointerInput
                    var dragStartPos = 0L
                    var accumulatedX = 0f
                    val pxPerCm = view.resources.displayMetrics.xdpi / 2.54f
                    detectHorizontalDragGestures(
                        onDragStart = {
                            dragStartPos = playerViewModel.player.currentPosition
                            accumulatedX = 0f
                        },
                        onDragEnd = {
                            if (kotlin.math.abs(accumulatedX) > 12f) {
                                val cm = accumulatedX / pxPerCm.coerceAtLeast(80f)
                                val deltaMs = (cm * displaySettings.seekSpeedSecPerCm * 1000f).toLong()
                                playerViewModel.seekTo(dragStartPos + deltaMs)
                            }
                            gestureLabel = null
                            gestureProgress = -1f
                        },
                        onHorizontalDrag = { _, dragAmount ->
                            accumulatedX += dragAmount
                            val cm = accumulatedX / pxPerCm.coerceAtLeast(80f)
                            val deltaMs = (cm * displaySettings.seekSpeedSecPerCm * 1000f).toLong()
                            val target = (dragStartPos + deltaMs).coerceIn(0L, uiState.durationMs.coerceAtLeast(1L))
                            if (displaySettings.displaySeekPositionOverlay) {
                                gestureLabel = FormatUtils.formatDuration(target)
                                gestureProgress = -1f
                            }
                        }
                    )
                }
        )

        // Kids Lock + Touch Effects playful glowing ripple dot
        kidsTouchEffectPos?.let { (x, y) ->
            LaunchedEffect(x, y) {
                delay(550L)
                kidsTouchEffectPos = null
            }
            Box(
                modifier = Modifier
                    .offset(x = (x / view.resources.displayMetrics.density).dp - 22.dp, y = (y / view.resources.displayMetrics.density).dp - 22.dp)
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color(0x6640C4FF))
                    .border(2.dp, Color(0xFFFF6B8B), CircleShape)
            )
        }

        // Clear gesture badge timeout
        LaunchedEffect(gestureLabel) {
            if (gestureLabel != null && gestureProgress < 0f && !isScrubbing) {
                delay(750L)
                gestureLabel = null
            }
        }

        // Auto-fade Aspect Ratio / Resize floating badge after 1.5s
        LaunchedEffect(aspectBadgeTrigger) {
            if (aspectBadgeText != null && aspectBadgeTrigger > 0L) {
                delay(1500L)
                aspectBadgeText = null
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
                color = Color(displaySettings.progressBarColorHex),
                modifier = Modifier.align(Alignment.Center)
            )
        }

        // MX Player-Style Left Vertical VOLUME Pill Bar (0%–100% + glowing #40C4FF fill + Speaker icon)
        AnimatedVisibility(
            visible = showVolumePill,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(start = 18.dp)
        ) {
            MxVerticalGesturePill(
                progress = currentVolumeRatio,
                percentText = "${(currentVolumeRatio * 100).toInt()}%",
                icon = if (currentVolumeRatio <= 0.01f) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                tag = "player_volume_pill"
            )
        }

        // MX Player-Style Right Vertical BRIGHTNESS Pill Bar (50%–100% / live + glowing #40C4FF fill + Sun icon)
        AnimatedVisibility(
            visible = showBrightnessPill,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(end = 18.dp)
        ) {
            MxVerticalGesturePill(
                progress = currentBrightness,
                percentText = "${(currentBrightness * 100).toInt()}%",
                icon = Icons.Rounded.BrightnessHigh,
                tag = "player_brightness_pill"
            )
        }

        // Center timestamp / skip indicator overlay (shown during horizontal seek, scrub, or double-tap)
        AnimatedVisibility(
            visible = (isScrubbing && displaySettings.displaySeekPositionOverlay) || gestureLabel != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            val labelText = if (isScrubbing && displaySettings.displaySeekPositionOverlay) {
                FormatUtils.formatDuration(scrubPositionMs)
            } else gestureLabel ?: ""
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black.copy(alpha = 0.72f))
                    .border(0.8.dp, Color(0xFF40C4FF).copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 22.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = labelText,
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Sleek translucent dark-glass Aspect Ratio / Resize floating pill badge (center, fades out after 1.5s)
        AnimatedVisibility(
            visible = aspectBadgeText != null && !isScrubbing && gestureLabel == null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.Center)
                .testTag("player_aspect_badge")
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.72f))
                    .border(0.9.dp, Color(0xFF40C4FF).copy(alpha = 0.55f), RoundedCornerShape(50))
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AspectRatio,
                    contentDescription = null,
                    tint = Color(0xFF40C4FF),
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = aspectBadgeText.orEmpty(),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.2.sp
                    ),
                    color = Color.White,
                    maxLines = 1
                )
            }
        }

        // Persistent compact live zoom % badge + one-tap "Reset" pill whenever pinched away from 100%
        AnimatedVisibility(
            visible = abs(videoScale - 1f) > 0.02f && !uiState.isLocked && !showRightDrawer && !showTabbedSettingsPanel,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = 64.dp)
                .testTag("player_zoom_reset_pill")
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.72f))
                    .border(0.8.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(50))
                    .padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "${(videoScale * 100f).roundToInt()}%",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color(0xFF40C4FF)
                )
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFF40C4FF).copy(alpha = 0.22f))
                        .border(0.6.dp, Color(0xFF40C4FF).copy(alpha = 0.55f), RoundedCornerShape(50))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            resetZoom()
                            showAspectBadge(uiState.aspectRatio, 1f)
                        }
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                        .testTag("player_zoom_reset_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.action_reset_zoom),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White
                    )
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

                    // Compact Icon-Only Circular Quick-Action Shortcuts Row (42.dp circles, NO labels, > expand / < collapse)
                    AnimatedVisibility(visible = preferences.showShortcutsBar) {
                        val onQuickActionClick: (QuickActionId) -> Unit = { action ->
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

                        AnimatedContent(
                            targetState = shortcutsExpanded && secondaryQuickActions.isNotEmpty(),
                            transitionSpec = {
                                (fadeIn() + slideInHorizontally { width -> if (targetState) width / 5 else -width / 5 }) togetherWith
                                    (fadeOut() + slideOutHorizontally { width -> if (targetState) -width / 5 else width / 5 })
                            },
                            label = "quick_actions_expand",
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp, start = 6.dp, end = 6.dp)
                                .testTag("player_quick_actions_row")
                        ) { expanded ->
                            if (!expanded) {
                                // Collapsed Mode: first 5 primary icon-only circles (42.dp) + compact > arrow (34.dp)
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    primaryQuickActions.forEach { action ->
                                        CompactQuickActionCircle(
                                            action = action,
                                            uiState = uiState,
                                            overlayAccent = overlayAccent,
                                            onClick = { onQuickActionClick(action) }
                                        )
                                    }
                                    if (secondaryQuickActions.isNotEmpty()) {
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(Color.Black.copy(alpha = 0.50f))
                                                .border(0.8.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                                                .clickable {
                                                    touchControls()
                                                    shortcutsExpanded = true
                                                }
                                                .testTag("player_shortcuts_expand"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                                contentDescription = stringResource(R.string.player_expand_shortcuts),
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            } else {
                                // Expanded Mode: < collapse arrow (34.dp) + remaining icon-only circles (42.dp)
                                LazyRow(
                                    contentPadding = PaddingValues(end = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    item(key = "collapse_arrow") {
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(Color.Black.copy(alpha = 0.50f))
                                                .border(0.8.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                                                .clickable {
                                                    touchControls()
                                                    shortcutsExpanded = false
                                                }
                                                .testTag("player_shortcuts_collapse"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                                contentDescription = stringResource(R.string.player_collapse_shortcuts),
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    items(items = secondaryQuickActions, key = { it.id }) { action ->
                                        CompactQuickActionCircle(
                                            action = action,
                                            uiState = uiState,
                                            overlayAccent = overlayAccent,
                                            onClick = { onQuickActionClick(action) }
                                        )
                                    }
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

            // === 3. CLEAN BOTTOM PLAYER CONTROLS (live Style & Navigation prefs) ===
            val frameColor = Color(displaySettings.frameColorHex)
            val primaryCtrlColor = Color(displaySettings.primaryControlColorHex)
            val secondaryCtrlColor = Color(displaySettings.secondaryControlColorHex)
            val progressColor = Color(displaySettings.progressBarColorHex)

            AnimatedVisibility(
                visible = controlsVisible && !showRightDrawer && !showTabbedSettingsPanel,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                val timelineRow: @Composable () -> Unit = {
                    IsolatedTimelineScrubber(
                        player = playerViewModel.player,
                        fallbackDurationMs = uiState.durationMs,
                        primaryCtrlColor = primaryCtrlColor,
                        progressColor = progressColor,
                        isFlatStyle = displaySettings.progressBarStyle == "Flat",
                        showRemainingTime = displaySettings.showRemainingTime,
                        isScrubbing = isScrubbing,
                        scrubPositionMs = scrubPositionMs,
                        onScrubChange = { pos ->
                            isScrubbing = true
                            scrubPositionMs = pos
                            lastInteractionMs = System.currentTimeMillis()
                        },
                        onScrubFinish = {
                            playerViewModel.seekTo(scrubPositionMs)
                            isScrubbing = false
                        }
                    )
                }

                val buttonsRow: @Composable () -> Unit = {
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
                                    tint = primaryCtrlColor,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }

                        // Center area: [Prev] [SkipBack] Play/Pause [SkipFwd] [Next]
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (displaySettings.showPrevNextButtons) {
                                IconButton(
                                    onClick = { touchControls(); playerViewModel.playPrevious() },
                                    modifier = Modifier.testTag("player_prev_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SkipPrevious,
                                        contentDescription = stringResource(R.string.action_previous),
                                        tint = primaryCtrlColor,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                            if (displaySettings.showSkipMovingButtons) {
                                IconButton(
                                    onClick = {
                                        touchControls()
                                        playerViewModel.seekBy(-displaySettings.moveIntervalSec * 1000L)
                                    },
                                    modifier = Modifier.testTag("player_skip_back_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Replay10,
                                        contentDescription = "-${displaySettings.moveIntervalSec}s",
                                        tint = primaryCtrlColor,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(secondaryCtrlColor)
                                    .border(1.dp, primaryCtrlColor.copy(alpha = 0.42f), CircleShape)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) { touchControls(); playerViewModel.togglePlayPause() }
                                    .testTag("player_play_pause_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (uiState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (uiState.isPlaying) stringResource(R.string.action_pause) else stringResource(R.string.action_play),
                                    tint = primaryCtrlColor,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            if (displaySettings.showSkipMovingButtons) {
                                IconButton(
                                    onClick = {
                                        touchControls()
                                        playerViewModel.seekBy(displaySettings.moveIntervalSec * 1000L)
                                    },
                                    modifier = Modifier.testTag("player_skip_fwd_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Forward10,
                                        contentDescription = "+${displaySettings.moveIntervalSec}s",
                                        tint = primaryCtrlColor,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            if (displaySettings.showPrevNextButtons) {
                                IconButton(
                                    onClick = { touchControls(); playerViewModel.playNext() },
                                    modifier = Modifier.testTag("player_next_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SkipNext,
                                        contentDescription = stringResource(R.string.action_next),
                                        tint = primaryCtrlColor,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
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
                                    tint = primaryCtrlColor,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    touchControls()
                                    val next = playerViewModel.cycleAspectRatio()
                                    if (next == AspectRatioMode.ORIGINAL_100) resetZoom()
                                    showAspectBadge(next, if (next == AspectRatioMode.ORIGINAL_100) 1f else videoScale)
                                },
                                modifier = Modifier.testTag("player_aspect_ratio_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AspectRatio,
                                    contentDescription = stringResource(R.string.action_aspect_ratio),
                                    tint = primaryCtrlColor,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Transparent,
                                    frameColor.copy(alpha = 0.55f),
                                    frameColor
                                )
                            )
                        )
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    if (displaySettings.progressBarBelowButtons) {
                        buttonsRow()
                        timelineRow()
                    } else {
                        timelineRow()
                        buttonsRow()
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
            onDisplaySettings = {
                tabbedSettingsInitialTab = 0
                showTabbedSettingsPanel = true
            },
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
            onMore = {
                tabbedSettingsInitialTab = 3
                showTabbedSettingsPanel = true
            },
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

        // === 5. TABBED RIGHT-SIDE IN-PLAYER SETTINGS PANEL (Style, Screen, Controls, Navigation, Text, Layout) ===
        PlayerTabbedSettingsPanel(
            visible = showTabbedSettingsPanel,
            settings = displaySettings,
            initialTab = tabbedSettingsInitialTab,
            onUpdate = displayPrefsStore::update,
            onDismiss = { showTabbedSettingsPanel = false; touchControls() }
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
                showAspectBadge(mode, if (mode == AspectRatioMode.ORIGINAL_100) 1f else videoScale)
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

@Composable
private fun CompactQuickActionCircle(
    action: QuickActionId,
    uiState: PlayerUiState,
    overlayAccent: Color,
    onClick: () -> Unit
) {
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
        QuickActionId.LOOP -> Triple(
            if (uiState.loopEnabled) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
            uiState.loopEnabled,
            Color(0xFF40C4FF)
        )
    }
    val contentDesc = when (action) {
        QuickActionId.CUSTOMISE -> stringResource(R.string.action_customise_items)
        QuickActionId.SPEED -> stringResource(R.string.action_speed_label)
        else -> quickActionLabel(action, uiState.playbackSpeed)
    }

    Box(
        contentAlignment = Alignment.TopEnd,
        modifier = Modifier.testTag("quick_action_${action.id}")
    ) {
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(42.dp)
                .clip(CircleShape)
                .background(
                    if (action == QuickActionId.LOOP && active) Color(0xFF40C4FF).copy(alpha = 0.38f)
                    else if (active) activeTint.copy(alpha = 0.30f)
                    else Color.Black.copy(alpha = 0.48f)
                )
                .border(
                    width = 0.85.dp,
                    color = if (active) activeTint.copy(alpha = 0.85f)
                    else Color.White.copy(alpha = 0.25f),
                    shape = CircleShape
                )
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            if (action == QuickActionId.SPEED) {
                Text(
                    text = "${FormatUtils.formatSpeed(uiState.playbackSpeed)}X",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (active) activeTint else Color.White,
                    maxLines = 1
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDesc,
                    tint = if (action == QuickActionId.LOOP && active) Color.White
                    else if (active) activeTint
                    else Color.White.copy(alpha = 0.94f),
                    modifier = Modifier.size(19.dp)
                )
            }
        }
        if (action == QuickActionId.AUDIO_EFFECT && active) {
            Box(
                modifier = Modifier
                    .offset(x = (-3).dp, y = 3.dp)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFEF4444))
                    .border(1.dp, Color.White.copy(alpha = 0.75f), CircleShape)
            )
        }
    }
}

@Composable
private fun MxVerticalGesturePill(
    progress: Float,
    percentText: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tag: String
) {
    val skyBlue = Color(0xFF40C4FF)
    Column(
        modifier = Modifier
            .width(42.dp)
            .clip(RoundedCornerShape(21.dp))
            .background(Color.Black.copy(alpha = 0.62f))
            .border(0.9.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(21.dp))
            .padding(vertical = 10.dp, horizontal = 6.dp)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = percentText,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 1
        )
        Box(
            modifier = Modifier
                .width(8.dp)
                .height(110.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.22f)),
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height((110f * progress.coerceIn(0f, 1f)).dp)
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(listOf(Color(0xFF80D8FF), skyBlue))
                    )
            )
        }
        Icon(
            imageVector = icon,
            contentDescription = percentText,
            tint = skyBlue,
            modifier = Modifier.size(18.dp)
        )
    }
}

/**
 * Isolated playback scrubber that polls ExoPlayer position every 500ms ONLY while
 * this composable is in composition (i.e. controls are visible). Eliminates root-level
 * recomposition storms and keeps RAM completely flat during long playback.
 */
@Composable
private fun IsolatedTimelineScrubber(
    player: androidx.media3.exoplayer.ExoPlayer,
    fallbackDurationMs: Long,
    primaryCtrlColor: Color,
    progressColor: Color,
    isFlatStyle: Boolean,
    showRemainingTime: Boolean,
    isScrubbing: Boolean,
    scrubPositionMs: Long,
    onScrubChange: (Long) -> Unit,
    onScrubFinish: () -> Unit
) {
    var positionMs by remember(player) {
        mutableLongStateOf(runCatching { player.currentPosition.coerceAtLeast(0L) }.getOrDefault(0L))
    }
    var durationMs by remember(player, fallbackDurationMs) {
        mutableLongStateOf(
            runCatching { player.duration.coerceAtLeast(0L) }
                .getOrDefault(0L)
                .takeIf { it > 0L } ?: fallbackDurationMs.coerceAtLeast(1L)
        )
    }

    LaunchedEffect(player) {
        while (true) {
            runCatching {
                val p = player.currentPosition.coerceAtLeast(0L)
                val d = player.duration.coerceAtLeast(0L)
                positionMs = p
                if (d > 0L) durationMs = d
            }
            delay(500L)
        }
    }

    val safeDuration = durationMs.coerceAtLeast(1L)
    val displayPos = if (isScrubbing) scrubPositionMs.coerceIn(0L, safeDuration) else positionMs.coerceIn(0L, safeDuration)
    val remainingMs = (safeDuration - displayPos).coerceAtLeast(0L)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = FormatUtils.formatDuration(displayPos),
            style = MaterialTheme.typography.labelSmall,
            color = primaryCtrlColor,
            fontWeight = FontWeight.Medium
        )
        Slider(
            value = displayPos.toFloat(),
            onValueChange = { onScrubChange(it.toLong()) },
            onValueChangeFinished = onScrubFinish,
            valueRange = 0f..safeDuration.toFloat(),
            colors = SliderDefaults.colors(
                thumbColor = if (isFlatStyle) Color.Transparent else progressColor,
                activeTrackColor = progressColor,
                inactiveTrackColor = primaryCtrlColor.copy(alpha = 0.28f)
            ),
            modifier = Modifier
                .weight(1f)
                .height(28.dp)
                .padding(horizontal = 8.dp)
                .testTag("player_seek_slider")
        )
        Text(
            text = if (showRemainingTime) "-${FormatUtils.formatDuration(remainingMs)}"
            else FormatUtils.formatDuration(safeDuration),
            style = MaterialTheme.typography.labelSmall,
            color = primaryCtrlColor.copy(alpha = 0.85f)
        )
    }
}
