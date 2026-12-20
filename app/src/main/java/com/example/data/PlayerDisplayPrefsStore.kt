package com.example.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * MX Player-grade in-player customization settings persisted immediately to SharedPreferences
 * for zero-jank real-time slider dragging and instant reload across sessions.
 */
@Immutable
data class PlayerDisplaySettings(
    // Tab 1: Style
    val stylePreset: String = "Default",            // Default, Dark Glass, Minimal, Classic
    val frameColorHex: Long = 0xCC060C16,
    val primaryControlColorHex: Long = 0xFFFFFFFF,
    val secondaryControlColorHex: Long = 0x6640C4FF,
    val progressBarColorHex: Long = 0xFF40C4FF,
    val progressBarStyle: String = "Material",        // Material, Flat, Glow
    val progressBarBelowButtons: Boolean = false,

    // Tab 2: Screen
    val orientationMode: String = "Landscape",        // Auto Rotation, Landscape, Portrait
    val fullscreenNotchCutout: Boolean = true,
    val keepScreenOn: Boolean = true,
    val showRemainingTime: Boolean = false,

    // Tab 3: Controls
    val lockMode: String = "Lock",                    // Lock, Kids Lock, Kids Lock + Touch Effects
    val doubleTapPlayPause: Boolean = false,
    val brightnessGestureEnabled: Boolean = true,
    val volumeGestureEnabled: Boolean = true,
    val autoHideSeconds: Int = 5,                     // 2..15 sec

    // Tab 4: Navigation
    val seekSpeedSecPerCm: Int = 10,                  // 1..30, default 10
    val showSkipMovingButtons: Boolean = false,       // Forward/backward moving button (-10s/+10s)
    val moveIntervalSec: Int = 10,                    // 5..60, default 10
    val showPrevNextButtons: Boolean = true,          // Previous/next button (|< / >|)
    val displaySeekPositionOverlay: Boolean = true,   // Display current position while changing position

    // Tab 5: Text (Subtitle Styling)
    val subtitleFont: String = "Default",             // Default, Sans Serif, Serif, Monospace
    val subtitleSizeSp: Int = 20,                     // 12..40, default 20
    val subtitleScalePercent: Int = 100,              // 50..200%, default 100%
    val subtitleTextColorHex: Long = 0xFFFFFFFF,
    val subtitleBold: Boolean = true,
    val subtitleBgEnabled: Boolean = false,
    val subtitleBgColorHex: Long = 0x99000000,
    val subtitleBorderEnabled: Boolean = false,
    val subtitleBorderColorHex: Long = 0xFF000000,
    val subtitleBorderOpacityPercent: Int = 80,       // 0..100%, default 80%
    val subtitleImproveStroke: Boolean = true,
    val subtitleShadow: Boolean = true,
    val subtitleFadeOut: Boolean = false,

    // Tab 6: Layout (Subtitle Position)
    val subtitleAlignment: String = "Center",         // Center, Left, Right
    val subtitleBottomMargin: Int = 8,                // 0..50, default 8
    val subtitleLayoutBgEnabled: Boolean = false,
    val subtitleLayoutBgColorHex: Long = 0x44000000,
    val fitSubtitlesToVideoSize: Boolean = true
)

class PlayerDisplayPrefsStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<PlayerDisplaySettings> = _settings.asStateFlow()

    private fun load(): PlayerDisplaySettings = PlayerDisplaySettings(
        stylePreset = prefs.getString("style_preset", "Default") ?: "Default",
        frameColorHex = prefs.getLong("frame_color", 0xCC060C16),
        primaryControlColorHex = prefs.getLong("ctrl_primary", 0xFFFFFFFF),
        secondaryControlColorHex = prefs.getLong("ctrl_secondary", 0x6640C4FF),
        progressBarColorHex = prefs.getLong("progress_color", 0xFF40C4FF),
        progressBarStyle = prefs.getString("progress_style", "Material") ?: "Material",
        progressBarBelowButtons = prefs.getBoolean("progress_below", false),

        orientationMode = prefs.getString("orientation_mode", "Landscape") ?: "Landscape",
        fullscreenNotchCutout = prefs.getBoolean("fullscreen_cutout", true),
        keepScreenOn = prefs.getBoolean("keep_screen_on", true),
        showRemainingTime = prefs.getBoolean("show_remaining_time", false),

        lockMode = prefs.getString("lock_mode", "Lock") ?: "Lock",
        doubleTapPlayPause = prefs.getBoolean("double_tap_play_pause", false),
        brightnessGestureEnabled = prefs.getBoolean("gesture_brightness", true),
        volumeGestureEnabled = prefs.getBoolean("gesture_volume", true),
        autoHideSeconds = prefs.getInt("auto_hide_sec", 5).coerceIn(2, 15),

        seekSpeedSecPerCm = prefs.getInt("seek_speed", 10).coerceIn(1, 30),
        showSkipMovingButtons = prefs.getBoolean("show_skip_btns", false),
        moveIntervalSec = prefs.getInt("move_interval", 10).coerceIn(5, 60),
        showPrevNextButtons = prefs.getBoolean("show_prev_next", true),
        displaySeekPositionOverlay = prefs.getBoolean("show_seek_pos", true),

        subtitleFont = prefs.getString("sub_font", "Default") ?: "Default",
        subtitleSizeSp = prefs.getInt("sub_size", 20).coerceIn(12, 40),
        subtitleScalePercent = prefs.getInt("sub_scale", 100).coerceIn(50, 200),
        subtitleTextColorHex = prefs.getLong("sub_color", 0xFFFFFFFF),
        subtitleBold = prefs.getBoolean("sub_bold", true),
        subtitleBgEnabled = prefs.getBoolean("sub_bg_on", false),
        subtitleBgColorHex = prefs.getLong("sub_bg_color", 0x99000000),
        subtitleBorderEnabled = prefs.getBoolean("sub_border_on", false),
        subtitleBorderColorHex = prefs.getLong("sub_border_color", 0xFF000000),
        subtitleBorderOpacityPercent = prefs.getInt("sub_border_opacity", 80).coerceIn(0, 100),
        subtitleImproveStroke = prefs.getBoolean("sub_improve_stroke", true),
        subtitleShadow = prefs.getBoolean("sub_shadow", true),
        subtitleFadeOut = prefs.getBoolean("sub_fade_out", false),

        subtitleAlignment = prefs.getString("sub_align", "Center") ?: "Center",
        subtitleBottomMargin = prefs.getInt("sub_bottom_margin", 8).coerceIn(0, 50),
        subtitleLayoutBgEnabled = prefs.getBoolean("sub_layout_bg_on", false),
        subtitleLayoutBgColorHex = prefs.getLong("sub_layout_bg_color", 0x44000000),
        fitSubtitlesToVideoSize = prefs.getBoolean("sub_fit_video", true)
    )

    fun update(transform: (PlayerDisplaySettings) -> PlayerDisplaySettings) {
        val next = transform(_settings.value)
        _settings.value = next
        prefs.edit()
            .putString("style_preset", next.stylePreset)
            .putLong("frame_color", next.frameColorHex)
            .putLong("ctrl_primary", next.primaryControlColorHex)
            .putLong("ctrl_secondary", next.secondaryControlColorHex)
            .putLong("progress_color", next.progressBarColorHex)
            .putString("progress_style", next.progressBarStyle)
            .putBoolean("progress_below", next.progressBarBelowButtons)
            .putString("orientation_mode", next.orientationMode)
            .putBoolean("fullscreen_cutout", next.fullscreenNotchCutout)
            .putBoolean("keep_screen_on", next.keepScreenOn)
            .putBoolean("show_remaining_time", next.showRemainingTime)
            .putString("lock_mode", next.lockMode)
            .putBoolean("double_tap_play_pause", next.doubleTapPlayPause)
            .putBoolean("gesture_brightness", next.brightnessGestureEnabled)
            .putBoolean("gesture_volume", next.volumeGestureEnabled)
            .putInt("auto_hide_sec", next.autoHideSeconds)
            .putInt("seek_speed", next.seekSpeedSecPerCm)
            .putBoolean("show_skip_btns", next.showSkipMovingButtons)
            .putInt("move_interval", next.moveIntervalSec)
            .putBoolean("show_prev_next", next.showPrevNextButtons)
            .putBoolean("show_seek_pos", next.displaySeekPositionOverlay)
            .putString("sub_font", next.subtitleFont)
            .putInt("sub_size", next.subtitleSizeSp)
            .putInt("sub_scale", next.subtitleScalePercent)
            .putLong("sub_color", next.subtitleTextColorHex)
            .putBoolean("sub_bold", next.subtitleBold)
            .putBoolean("sub_bg_on", next.subtitleBgEnabled)
            .putLong("sub_bg_color", next.subtitleBgColorHex)
            .putBoolean("sub_border_on", next.subtitleBorderEnabled)
            .putLong("sub_border_color", next.subtitleBorderColorHex)
            .putInt("sub_border_opacity", next.subtitleBorderOpacityPercent)
            .putBoolean("sub_improve_stroke", next.subtitleImproveStroke)
            .putBoolean("sub_shadow", next.subtitleShadow)
            .putBoolean("sub_fade_out", next.subtitleFadeOut)
            .putString("sub_align", next.subtitleAlignment)
            .putInt("sub_bottom_margin", next.subtitleBottomMargin)
            .putBoolean("sub_layout_bg_on", next.subtitleLayoutBgEnabled)
            .putLong("sub_layout_bg_color", next.subtitleLayoutBgColorHex)
            .putBoolean("sub_fit_video", next.fitSubtitlesToVideoSize)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "nx_player_display_prefs"
    }
}
