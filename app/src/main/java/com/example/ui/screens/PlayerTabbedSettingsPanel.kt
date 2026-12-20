package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PlayerDisplaySettings

private val MxSkyBlue = Color(0xFF40C4FF)
private val PanelBgTop = Color(0xE60B111E)
private val PanelBgBottom = Color(0xF0070B14)

private val ColorSwatchPalette = listOf(
    0xFFFFFFFF, // White
    0xFF40C4FF, // Sky Blue
    0xFF00E5FF, // Cyan
    0xFF10B981, // Emerald
    0xFFFFC107, // Amber
    0xFFFF6B8B, // Rose
    0xFFB388FF, // Violet
    0xFF000000, // Black
    0x99000000, // Translucent Black
    0x6640C4FF, // Translucent Blue
    0xCC060C16  // Dark Glass Frame
)

/**
 * MX Player-style right-side tabbed translucent dark settings panel with 6 tabs:
 * Style, Screen, Controls, Navigation, Text, Layout.
 * Every control updates live and saves immediately via SharedPreferences.
 */
@Composable
fun PlayerTabbedSettingsPanel(
    visible: Boolean,
    settings: PlayerDisplaySettings,
    initialTab: Int = 0,
    onUpdate: ((PlayerDisplaySettings) -> PlayerDisplaySettings) -> Unit,
    onDismiss: () -> Unit
) {
    val tabs = remember { listOf("Style", "Screen", "Controls", "Navigation", "Text", "Layout") }
    var activeTab by remember(visible, initialTab) { mutableIntStateOf(initialTab.coerceIn(0, tabs.lastIndex)) }

    AnimatedVisibility(visible = visible, enter = fadeIn(), exit = fadeOut()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.34f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        )
    }

    AnimatedVisibility(
        visible = visible,
        enter = slideInHorizontally(initialOffsetX = { it }),
        exit = slideOutHorizontally(targetOffsetX = { it }),
        modifier = Modifier.fillMaxSize()
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.CenterEnd) {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.56f)
                    .fillMaxHeight()
                    .background(Brush.verticalGradient(listOf(PanelBgTop, PanelBgBottom)))
                    .border(
                        width = 0.8.dp,
                        color = Color.White.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp)
                    )
                    .clip(RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp))
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { /* consume */ }
                    )
                    .testTag("player_tabbed_settings_panel")
            ) {
                // Top Header + Horizontally Scrollable Tab Bar with #40C4FF Active Underline
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 4.dp, top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LazyRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        itemsIndexed(tabs) { index, title ->
                            val selected = index == activeTab
                            Column(
                                modifier = Modifier
                                    .clickable { activeTab = index }
                                    .padding(horizontal = 10.dp, vertical = 10.dp)
                                    .testTag("player_settings_tab_${title.lowercase()}"),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = title,
                                    color = if (selected) MxSkyBlue else Color.White.copy(alpha = 0.72f),
                                    fontSize = 12.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                                Spacer(Modifier.height(5.dp))
                                Box(
                                    modifier = Modifier
                                        .width(if (selected) 30.dp else 0.dp)
                                        .height(2.5.dp)
                                        .clip(CircleShape)
                                        .background(if (selected) MxSkyBlue else Color.Transparent)
                                )
                            }
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(19.dp))
                    }
                }
                HorizontalDivider(color = Color.White.copy(alpha = 0.12f), thickness = 0.8.dp)

                // Scrollable Tab Content
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (activeTab) {
                        0 -> StyleTabContent(settings, onUpdate)
                        1 -> ScreenTabContent(settings, onUpdate)
                        2 -> ControlsTabContent(settings, onUpdate)
                        3 -> NavigationTabContent(settings, onUpdate)
                        4 -> TextTabContent(settings, onUpdate)
                        5 -> LayoutTabContent(settings, onUpdate)
                    }
                }
            }
        }
    }
}

@Composable
private fun StyleTabContent(
    s: PlayerDisplaySettings,
    onUpdate: ((PlayerDisplaySettings) -> PlayerDisplaySettings) -> Unit
) {
    MxDropdownRow(
        label = "Preset",
        value = s.stylePreset,
        options = listOf("Default", "Dark Glass", "Minimal", "Classic"),
        onSelect = { preset ->
            onUpdate { cur ->
                when (preset) {
                    "Dark Glass" -> cur.copy(
                        stylePreset = preset,
                        frameColorHex = 0xE6070B14,
                        primaryControlColorHex = 0xFFFFFFFF,
                        secondaryControlColorHex = 0x6640C4FF,
                        progressBarColorHex = 0xFF40C4FF,
                        progressBarStyle = "Glow"
                    )
                    "Minimal" -> cur.copy(
                        stylePreset = preset,
                        frameColorHex = 0x80000000,
                        primaryControlColorHex = 0xFFFFFFFF,
                        secondaryControlColorHex = 0x44FFFFFF,
                        progressBarColorHex = 0xFFFFFFFF,
                        progressBarStyle = "Flat"
                    )
                    "Classic" -> cur.copy(
                        stylePreset = preset,
                        frameColorHex = 0xCC000000,
                        primaryControlColorHex = 0xFFFFFFFF,
                        secondaryControlColorHex = 0x552196F3,
                        progressBarColorHex = 0xFF2196F3,
                        progressBarStyle = "Material"
                    )
                    else -> cur.copy(
                        stylePreset = "Default",
                        frameColorHex = 0xCC060C16,
                        primaryControlColorHex = 0xFFFFFFFF,
                        secondaryControlColorHex = 0x6640C4FF,
                        progressBarColorHex = 0xFF40C4FF,
                        progressBarStyle = "Material"
                    )
                }
            }
        }
    )
    MxSwatchRow("Frame", s.frameColorHex) { hex -> onUpdate { it.copy(frameColorHex = hex) } }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text("Controls", color = Color.White, fontSize = 13.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            InlineSwatchPicker(s.primaryControlColorHex) { hex -> onUpdate { it.copy(primaryControlColorHex = hex) } }
            InlineSwatchPicker(s.secondaryControlColorHex) { hex -> onUpdate { it.copy(secondaryControlColorHex = hex) } }
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Progress bar", color = Color.White, fontSize = 13.sp, modifier = Modifier.weight(1f))
        InlineSwatchPicker(s.progressBarColorHex) { hex -> onUpdate { it.copy(progressBarColorHex = hex) } }
        CompactDropdown(
            value = s.progressBarStyle,
            options = listOf("Material", "Flat", "Glow"),
            onSelect = { style -> onUpdate { it.copy(progressBarStyle = style) } }
        )
    }
    MxCheckboxRow(
        label = "Place progress bar below buttons.",
        checked = s.progressBarBelowButtons,
        onCheckedChange = { v -> onUpdate { it.copy(progressBarBelowButtons = v) } }
    )
}

@Composable
private fun ScreenTabContent(
    s: PlayerDisplaySettings,
    onUpdate: ((PlayerDisplaySettings) -> PlayerDisplaySettings) -> Unit
) {
    MxDropdownRow(
        label = "Orientation",
        value = s.orientationMode,
        options = listOf("Auto Rotation", "Landscape", "Portrait"),
        onSelect = { v -> onUpdate { it.copy(orientationMode = v) } }
    )
    MxSwitchRow(
        label = "Full-screen notch / cutout",
        checked = s.fullscreenNotchCutout,
        onCheckedChange = { v -> onUpdate { it.copy(fullscreenNotchCutout = v) } }
    )
    MxSwitchRow(
        label = "Keep screen on",
        checked = s.keepScreenOn,
        onCheckedChange = { v -> onUpdate { it.copy(keepScreenOn = v) } }
    )
    MxSwitchRow(
        label = "Show remaining time",
        checked = s.showRemainingTime,
        onCheckedChange = { v -> onUpdate { it.copy(showRemainingTime = v) } }
    )
}

@Composable
private fun ControlsTabContent(
    s: PlayerDisplaySettings,
    onUpdate: ((PlayerDisplaySettings) -> PlayerDisplaySettings) -> Unit
) {
    MxDropdownRow(
        label = "Lock mode",
        value = s.lockMode,
        options = listOf("Lock", "Kids Lock", "Kids Lock + Touch Effects"),
        onSelect = { v -> onUpdate { it.copy(lockMode = v) } }
    )
    MxSwitchRow(
        label = "Double-tap Play/Pause",
        checked = s.doubleTapPlayPause,
        onCheckedChange = { v -> onUpdate { it.copy(doubleTapPlayPause = v) } }
    )
    MxSwitchRow(
        label = "Brightness swipe gesture",
        checked = s.brightnessGestureEnabled,
        onCheckedChange = { v -> onUpdate { it.copy(brightnessGestureEnabled = v) } }
    )
    MxSwitchRow(
        label = "Volume swipe gesture",
        checked = s.volumeGestureEnabled,
        onCheckedChange = { v -> onUpdate { it.copy(volumeGestureEnabled = v) } }
    )
    MxSliderRow(
        label = "Auto-hide controls delay",
        valueText = "${s.autoHideSeconds}s",
        value = s.autoHideSeconds.toFloat(),
        range = 2f..15f,
        onValueChange = { v -> onUpdate { it.copy(autoHideSeconds = v.toInt()) } }
    )
}

@Composable
private fun NavigationTabContent(
    s: PlayerDisplaySettings,
    onUpdate: ((PlayerDisplaySettings) -> PlayerDisplaySettings) -> Unit
) {
    MxSliderRow(
        label = "Seek Speed (sec/cm)",
        valueText = "${s.seekSpeedSecPerCm}",
        value = s.seekSpeedSecPerCm.toFloat(),
        range = 1f..30f,
        onValueChange = { v -> onUpdate { it.copy(seekSpeedSecPerCm = v.toInt()) } }
    )
    MxCheckboxRow(
        label = "Forward/backward moving button",
        checked = s.showSkipMovingButtons,
        onCheckedChange = { v -> onUpdate { it.copy(showSkipMovingButtons = v) } }
    )
    MxSliderRow(
        label = "Move Interval (sec.)",
        valueText = "${s.moveIntervalSec}",
        value = s.moveIntervalSec.toFloat(),
        range = 5f..60f,
        onValueChange = { v -> onUpdate { it.copy(moveIntervalSec = v.toInt()) } }
    )
    MxCheckboxRow(
        label = "Previous/next button",
        checked = s.showPrevNextButtons,
        onCheckedChange = { v -> onUpdate { it.copy(showPrevNextButtons = v) } }
    )
    MxCheckboxRow(
        label = "Display the current position while changing position",
        checked = s.displaySeekPositionOverlay,
        onCheckedChange = { v -> onUpdate { it.copy(displaySeekPositionOverlay = v) } }
    )
}

@Composable
private fun TextTabContent(
    s: PlayerDisplaySettings,
    onUpdate: ((PlayerDisplaySettings) -> PlayerDisplaySettings) -> Unit
) {
    MxDropdownRow(
        label = "Font",
        value = s.subtitleFont,
        options = listOf("Default", "Sans Serif", "Serif", "Monospace"),
        onSelect = { v -> onUpdate { it.copy(subtitleFont = v) } }
    )
    MxSliderRow(
        label = "Size",
        valueText = "${s.subtitleSizeSp}",
        value = s.subtitleSizeSp.toFloat(),
        range = 12f..40f,
        onValueChange = { v -> onUpdate { it.copy(subtitleSizeSp = v.toInt()) } }
    )
    MxSliderRow(
        label = "Scale",
        valueText = "${s.subtitleScalePercent}%",
        value = s.subtitleScalePercent.toFloat(),
        range = 50f..200f,
        onValueChange = { v -> onUpdate { it.copy(subtitleScalePercent = v.toInt()) } }
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Color", color = Color.White, fontSize = 13.sp, modifier = Modifier.weight(1f))
        InlineSwatchPicker(s.subtitleTextColorHex) { hex -> onUpdate { it.copy(subtitleTextColorHex = hex) } }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.clickable { onUpdate { it.copy(subtitleBold = !it.subtitleBold) } }
        ) {
            Checkbox(
                checked = s.subtitleBold,
                onCheckedChange = { v -> onUpdate { it.copy(subtitleBold = v) } },
                colors = CheckboxDefaults.colors(checkedColor = MxSkyBlue, checkmarkColor = Color(0xFF041422))
            )
            Text("Bold", color = Color.White, fontSize = 12.5.sp)
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = s.subtitleBgEnabled,
            onCheckedChange = { v -> onUpdate { it.copy(subtitleBgEnabled = v) } },
            colors = CheckboxDefaults.colors(checkedColor = MxSkyBlue, checkmarkColor = Color(0xFF041422))
        )
        Text("Background Color", color = Color.White, fontSize = 13.sp, modifier = Modifier.weight(1f))
        InlineSwatchPicker(s.subtitleBgColorHex) { hex -> onUpdate { it.copy(subtitleBgColorHex = hex) } }
    }
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = s.subtitleBorderEnabled,
                onCheckedChange = { v -> onUpdate { it.copy(subtitleBorderEnabled = v) } },
                colors = CheckboxDefaults.colors(checkedColor = MxSkyBlue, checkmarkColor = Color(0xFF041422))
            )
            Text("Border", color = Color.White, fontSize = 13.sp, modifier = Modifier.weight(1f))
            InlineSwatchPicker(s.subtitleBorderColorHex) { hex -> onUpdate { it.copy(subtitleBorderColorHex = hex) } }
            Spacer(Modifier.width(8.dp))
            Text("${s.subtitleBorderOpacityPercent}%", color = MxSkyBlue, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
        if (s.subtitleBorderEnabled) {
            Slider(
                value = s.subtitleBorderOpacityPercent.toFloat(),
                onValueChange = { v -> onUpdate { it.copy(subtitleBorderOpacityPercent = v.toInt()) } },
                valueRange = 0f..100f,
                colors = SliderDefaults.colors(thumbColor = MxSkyBlue, activeTrackColor = MxSkyBlue, inactiveTrackColor = Color.White.copy(alpha = 0.22f)),
                modifier = Modifier.height(24.dp)
            )
        }
    }
    MxCheckboxRow(
        label = "Improve stroke rendering",
        checked = s.subtitleImproveStroke,
        onCheckedChange = { v -> onUpdate { it.copy(subtitleImproveStroke = v) } }
    )
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(modifier = Modifier.weight(1f)) {
            MxCheckboxRow(
                label = "Shadow",
                checked = s.subtitleShadow,
                onCheckedChange = { v -> onUpdate { it.copy(subtitleShadow = v) } }
            )
        }
        Box(modifier = Modifier.weight(1f)) {
            MxCheckboxRow(
                label = "Fade out",
                checked = s.subtitleFadeOut,
                onCheckedChange = { v -> onUpdate { it.copy(subtitleFadeOut = v) } }
            )
        }
    }
}

@Composable
private fun LayoutTabContent(
    s: PlayerDisplaySettings,
    onUpdate: ((PlayerDisplaySettings) -> PlayerDisplaySettings) -> Unit
) {
    MxDropdownRow(
        label = "Alignment",
        value = s.subtitleAlignment,
        options = listOf("Center", "Left", "Right"),
        onSelect = { v -> onUpdate { it.copy(subtitleAlignment = v) } }
    )
    MxSliderRow(
        label = "Bottom margins",
        valueText = "${s.subtitleBottomMargin}",
        value = s.subtitleBottomMargin.toFloat(),
        range = 0f..50f,
        onValueChange = { v -> onUpdate { it.copy(subtitleBottomMargin = v.toInt()) } }
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = s.subtitleLayoutBgEnabled,
            onCheckedChange = { v -> onUpdate { it.copy(subtitleLayoutBgEnabled = v) } },
            colors = CheckboxDefaults.colors(checkedColor = MxSkyBlue, checkmarkColor = Color(0xFF041422))
        )
        Text("Background", color = Color.White, fontSize = 13.sp, modifier = Modifier.weight(1f))
        InlineSwatchPicker(s.subtitleLayoutBgColorHex) { hex -> onUpdate { it.copy(subtitleLayoutBgColorHex = hex) } }
    }
    MxCheckboxRow(
        label = "Fit subtitles into video size",
        checked = s.fitSubtitlesToVideoSize,
        onCheckedChange = { v -> onUpdate { it.copy(fitSubtitlesToVideoSize = v) } }
    )
}

@Composable
private fun MxDropdownRow(
    label: String,
    value: String,
    options: List<String>,
    onSelect: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = Color.White, fontSize = 13.sp)
        CompactDropdown(value = value, options = options, onSelect = onSelect)
    }
}

@Composable
private fun CompactDropdown(
    value: String,
    options: List<String>,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(Color.White.copy(alpha = 0.12f))
                .border(0.8.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
                .clickable { expanded = true }
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(value, color = MxSkyBlue, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Icon(Icons.Rounded.ArrowDropDown, null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(18.dp))
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = Color(0xFF0E1626)
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Text(
                            option,
                            color = if (option == value) MxSkyBlue else Color.White,
                            fontWeight = if (option == value) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    onClick = { expanded = false; onSelect(option) }
                )
            }
        }
    }
}

@Composable
private fun MxSwatchRow(
    label: String,
    selectedHex: Long,
    onSelect: (Long) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = Color.White, fontSize = 13.sp)
        InlineSwatchPicker(selectedHex, onSelect)
    }
}

@Composable
private fun InlineSwatchPicker(
    selectedHex: Long,
    onSelect: (Long) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color(selectedHex))
                .border(1.2.dp, Color.White.copy(alpha = 0.82f), RoundedCornerShape(6.dp))
                .clickable { expanded = true }
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = Color(0xFF0E1626)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ColorSwatchPalette.take(6).forEach { hex ->
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .border(if (hex == selectedHex) 2.dp else 0.8.dp, if (hex == selectedHex) MxSkyBlue else Color.White.copy(alpha = 0.6f), CircleShape)
                            .clickable { expanded = false; onSelect(hex) }
                    )
                }
            }
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ColorSwatchPalette.drop(6).forEach { hex ->
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .border(if (hex == selectedHex) 2.dp else 0.8.dp, if (hex == selectedHex) MxSkyBlue else Color.White.copy(alpha = 0.6f), CircleShape)
                            .clickable { expanded = false; onSelect(hex) }
                    )
                }
            }
        }
    }
}

@Composable
private fun MxSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = Color.White, fontSize = 12.5.sp)
            Text(valueText, color = MxSkyBlue, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = MxSkyBlue,
                activeTrackColor = MxSkyBlue,
                inactiveTrackColor = Color.White.copy(alpha = 0.22f)
            ),
            modifier = Modifier.height(24.dp)
        )
    }
}

@Composable
private fun MxCheckboxRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 1.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(checkedColor = MxSkyBlue, checkmarkColor = Color(0xFF041422))
        )
        Text(label, color = Color.White.copy(alpha = 0.92f), fontSize = 12.5.sp, lineHeight = 15.sp)
    }
}

@Composable
private fun MxSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = Color.White, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = MxSkyBlue,
                uncheckedThumbColor = Color.White.copy(alpha = 0.8f),
                uncheckedTrackColor = Color.White.copy(alpha = 0.18f)
            )
        )
    }
}
