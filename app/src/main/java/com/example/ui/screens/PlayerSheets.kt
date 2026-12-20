package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppPreferences
import com.example.model.AutoHideDelay
import com.example.model.EqPreset
import com.example.model.PlayerLayoutSize
import com.example.model.QuickActionId
import com.example.model.TrackOption
import com.example.service.MediaPlaybackService
import com.example.ui.theme.LocalNxTheme
import com.example.util.FormatUtils

@Composable
fun quickActionLabel(id: QuickActionId, speed: Float = 1f): String = when (id) {
    QuickActionId.NIGHT_MODE -> stringResource(R.string.action_night_mode)
    QuickActionId.CUSTOMISE -> stringResource(R.string.action_customise)
    QuickActionId.SHUFFLE -> stringResource(R.string.action_shuffle)
    QuickActionId.MUTE -> stringResource(R.string.action_mute)
    QuickActionId.SLEEP_TIMER -> stringResource(R.string.action_sleep_timer)
    QuickActionId.AB_REPEAT -> stringResource(R.string.action_ab_repeat)
    QuickActionId.AUDIO_EFFECT -> stringResource(R.string.action_audio_effect)
    QuickActionId.EQUALIZER -> stringResource(R.string.action_equalizer)
    QuickActionId.SPEED -> stringResource(R.string.action_speed, FormatUtils.formatSpeed(speed))
    QuickActionId.SCREENSHOT -> stringResource(R.string.action_screenshot)
    QuickActionId.BG_PLAY -> stringResource(R.string.action_bg_play)
    QuickActionId.ROTATION -> stringResource(R.string.action_rotation)
    QuickActionId.LOOP -> stringResource(R.string.action_loop)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomizePlayerSheet(
    preferences: AppPreferences,
    onSelectLayoutSize: (PlayerLayoutSize) -> Unit,
    onToggleQuickAction: (QuickActionId) -> Unit,
    onMoveQuickAction: (QuickActionId, Int) -> Unit,
    onToggleSkipButtons: (Boolean) -> Unit,
    onToggleAudioOnlyButton: (Boolean) -> Unit,
    onToggleLockShortcut: (Boolean) -> Unit,
    onSelectAutoHideDelay: (AutoHideDelay) -> Unit,
    onResetDefaults: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalNxTheme.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = tokens.glassStrongSurface,
        contentColor = tokens.textPrimary
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp)
                .testTag("customize_player_sheet"),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.customize_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = tokens.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = onResetDefaults,
                        modifier = Modifier.testTag("customize_reset_button")
                    ) {
                        Icon(Icons.Rounded.RestartAlt, null, tint = tokens.accent, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.reset_defaults), color = tokens.accent)
                    }
                }
            }

            // Layout size selector
            item(key = "size") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.layout_size_title), style = MaterialTheme.typography.titleSmall, color = tokens.accent)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            PlayerLayoutSize.COMPACT to R.string.layout_compact,
                            PlayerLayoutSize.MEDIUM to R.string.layout_medium,
                            PlayerLayoutSize.MINIMAL to R.string.layout_minimal
                        ).forEach { (size, labelRes) ->
                            FilterChip(
                                selected = preferences.layoutSize == size,
                                onClick = { onSelectLayoutSize(size) },
                                label = { Text(stringResource(labelRes), maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = tokens.iconContainerBg,
                                    selectedLabelColor = tokens.textPrimary
                                ),
                                modifier = Modifier.testTag("layout_size_${size.id}")
                            )
                        }
                    }
                }
            }

            // Bottom bar controls toggles
            item(key = "bottom_toggles") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.bottom_controls_title), style = MaterialTheme.typography.titleSmall, color = tokens.accent)
                    MiniSwitchRow(stringResource(R.string.show_skip_buttons), preferences.showSkipButtons, onToggleSkipButtons)
                    MiniSwitchRow(stringResource(R.string.show_audio_only_button), preferences.showAudioOnlyButton, onToggleAudioOnlyButton)
                    MiniSwitchRow(stringResource(R.string.show_lock_shortcut), preferences.showLockShortcut, onToggleLockShortcut)
                }
            }

            // Auto-Hide Controls Delay
            item(key = "autohide") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.auto_hide_title), style = MaterialTheme.typography.titleSmall, color = tokens.accent)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            AutoHideDelay.THREE_SEC to R.string.delay_3s,
                            AutoHideDelay.FIVE_SEC to R.string.delay_5s,
                            AutoHideDelay.NEVER to R.string.delay_never
                        ).forEach { (delay, labelRes) ->
                            FilterChip(
                                selected = preferences.autoHideDelay == delay,
                                onClick = { onSelectAutoHideDelay(delay) },
                                label = { Text(stringResource(labelRes)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = tokens.iconContainerBg,
                                    selectedLabelColor = tokens.textPrimary
                                ),
                                modifier = Modifier.testTag("autohide_${delay.id}")
                            )
                        }
                    }
                }
            }

            // Top quick shortcuts visibility + reorder
            item(key = "shortcuts_header") {
                Column {
                    Text(stringResource(R.string.top_shortcuts_title), style = MaterialTheme.typography.titleSmall, color = tokens.accent)
                    Text(stringResource(R.string.top_shortcuts_desc), style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                }
            }

            itemsIndexed(
                items = preferences.quickActionOrder,
                key = { _, item -> item.id }
            ) { index, actionId ->
                val isVisible = actionId !in preferences.hiddenQuickActions
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (tokens.isLight) Color.White.copy(alpha = if (isVisible) 0.7f else 0.4f) else Color.White.copy(alpha = if (isVisible) 0.08f else 0.03f))
                        .border(0.7.dp, tokens.glassBorder, RoundedCornerShape(12.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { onToggleQuickAction(actionId) }) {
                        Icon(
                            imageVector = if (isVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                            contentDescription = quickActionLabel(actionId),
                            tint = if (isVisible) tokens.iconTint else tokens.textTertiary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = quickActionLabel(actionId),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isVisible) tokens.textPrimary else tokens.textTertiary,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { onMoveQuickAction(actionId, -1) },
                        enabled = index > 0
                    ) {
                        Icon(
                            Icons.Rounded.ArrowUpward,
                            contentDescription = "Move up",
                            tint = if (index > 0) tokens.textSecondary else tokens.textTertiary.copy(alpha = 0.35f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = { onMoveQuickAction(actionId, 1) },
                        enabled = index < preferences.quickActionOrder.lastIndex
                    ) {
                        Icon(
                            Icons.Rounded.ArrowDownward,
                            contentDescription = "Move down",
                            tint = if (index < preferences.quickActionOrder.lastIndex) tokens.textSecondary else tokens.textTertiary.copy(alpha = 0.35f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            item(key = "spacer") { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun MiniSwitchRow(label: String, checked: Boolean, onToggle: (Boolean) -> Unit) {
    val tokens = LocalNxTheme.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = tokens.textPrimary, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(checkedThumbColor = tokens.onAccent, checkedTrackColor = tokens.accent)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EqualizerSheet(
    enabled: Boolean,
    preset: EqPreset,
    bands: List<Float>,
    bassBoost: Int,
    loudnessGain: Int,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectPreset: (EqPreset) -> Unit,
    onBandChange: (Int, Float) -> Unit,
    onBassChange: (Int) -> Unit,
    onLoudnessChange: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalNxTheme.current
    val labels = MediaPlaybackService.audioEffectsManager.bandLabels
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = tokens.glassStrongSurface,
        contentColor = tokens.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.eq_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = tokens.textPrimary, modifier = Modifier.weight(1f))
                Switch(
                    checked = enabled,
                    onCheckedChange = onToggleEnabled,
                    colors = SwitchDefaults.colors(checkedThumbColor = tokens.onAccent, checkedTrackColor = tokens.accent)
                )
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(EqPreset.entries, key = { it.id }) { p ->
                    val labelRes = when (p) {
                        EqPreset.NORMAL -> R.string.eq_preset_normal
                        EqPreset.BASS -> R.string.eq_preset_bass
                        EqPreset.CINEMA -> R.string.eq_preset_cinema
                        EqPreset.VOCAL -> R.string.eq_preset_vocal
                        EqPreset.NIGHT -> R.string.eq_preset_night
                        EqPreset.CLEAR -> R.string.eq_preset_clear
                    }
                    FilterChip(
                        selected = preset == p,
                        onClick = { onSelectPreset(p) },
                        label = { Text(stringResource(labelRes)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = tokens.iconContainerBg,
                            selectedLabelColor = tokens.textPrimary
                        )
                    )
                }
            }
            bands.forEachIndexed { idx, value ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = labels.getOrElse(idx) { "B${idx + 1}" },
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textSecondary,
                        modifier = Modifier.width(52.dp)
                    )
                    Slider(
                        value = value,
                        onValueChange = { onBandChange(idx, it) },
                        valueRange = -1f..1f,
                        enabled = enabled,
                        colors = SliderDefaults.colors(thumbColor = tokens.accent, activeTrackColor = tokens.accent),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.eq_bass_boost), style = MaterialTheme.typography.bodySmall, color = tokens.textPrimary, modifier = Modifier.width(104.dp))
                Slider(
                    value = bassBoost.toFloat(),
                    onValueChange = { onBassChange(it.toInt()) },
                    valueRange = 0f..1000f,
                    enabled = enabled,
                    colors = SliderDefaults.colors(thumbColor = tokens.accent, activeTrackColor = tokens.accent),
                    modifier = Modifier.weight(1f)
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.eq_loudness), style = MaterialTheme.typography.bodySmall, color = tokens.textPrimary, modifier = Modifier.width(104.dp))
                Slider(
                    value = loudnessGain.toFloat(),
                    onValueChange = { onLoudnessChange(it.toInt()) },
                    valueRange = 0f..1500f,
                    enabled = enabled,
                    colors = SliderDefaults.colors(thumbColor = tokens.accent, activeTrackColor = tokens.accent),
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun SpeedDialog(
    currentSpeed: Float,
    onSpeedChange: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalNxTheme.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = tokens.glassStrongSurface,
        title = {
            Text(
                stringResource(R.string.action_speed, FormatUtils.formatSpeed(currentSpeed)),
                color = tokens.textPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Slider(
                    value = currentSpeed,
                    onValueChange = { onSpeedChange((it * 20).toInt() / 20f) },
                    valueRange = 0.5f..2.0f,
                    colors = SliderDefaults.colors(thumbColor = tokens.accent, activeTrackColor = tokens.accent)
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)) { spd ->
                        FilterChip(
                            selected = kotlin.math.abs(currentSpeed - spd) < 0.05f,
                            onClick = { onSpeedChange(spd) },
                            label = { Text("${FormatUtils.formatSpeed(spd)}x") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = tokens.iconContainerBg,
                                selectedLabelColor = tokens.textPrimary
                            )
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.done), color = tokens.accent) }
        }
    )
}

@Composable
fun SleepTimerDialog(
    selectedMinutes: Int,
    remainingSec: Int,
    endOfVideoActive: Boolean = false,
    onSelectMinutes: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalNxTheme.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = tokens.glassStrongSurface,
        title = { Text(stringResource(R.string.action_sleep_timer), color = tokens.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (endOfVideoActive) {
                    Text(
                        text = stringResource(R.string.sleep_end_active),
                        style = MaterialTheme.typography.labelLarge,
                        color = tokens.iconTint
                    )
                } else if (remainingSec > 0) {
                    Text(
                        text = stringResource(R.string.sleep_active, FormatUtils.formatDuration(remainingSec * 1000L)),
                        style = MaterialTheme.typography.labelLarge,
                        color = tokens.iconTint
                    )
                }
                listOf(0, 15, 30, 60, -1).forEach { mins ->
                    val label = when (mins) {
                        0 -> stringResource(R.string.sleep_off)
                        -1 -> stringResource(R.string.sleep_end_of_video)
                        else -> stringResource(R.string.sleep_minutes, mins)
                    }
                    val selected = (mins == -1 && endOfVideoActive) || (mins >= 0 && !endOfVideoActive && selectedMinutes == mins)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) tokens.iconContainerBg else Color.Transparent)
                            .clickable { onSelectMinutes(mins); onDismiss() }
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(label, color = if (selected) tokens.iconTint else tokens.textPrimary, modifier = Modifier.weight(1f))
                        if (selected) Icon(Icons.Rounded.Check, null, tint = tokens.iconTint, modifier = Modifier.size(18.dp))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel), color = tokens.textSecondary) }
        }
    )
}

@Composable
fun TrackSelectorDialog(
    title: String,
    tracks: List<TrackOption>,
    showDisableOption: Boolean,
    disabledSelected: Boolean,
    onSelect: (TrackOption?) -> Unit,
    onLoadExternalSubtitle: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val tokens = LocalNxTheme.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = tokens.glassStrongSurface,
        title = { Text(title, color = tokens.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (showDisableOption) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (disabledSelected) tokens.iconContainerBg else Color.Transparent)
                            .clickable { onSelect(null); onDismiss() }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.subtitles_off), color = tokens.textPrimary, modifier = Modifier.weight(1f))
                        if (disabledSelected) Icon(Icons.Rounded.Check, null, tint = tokens.iconTint, modifier = Modifier.size(18.dp))
                    }
                }
                if (tracks.isEmpty()) {
                    Text(
                        text = stringResource(R.string.no_tracks_found),
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                } else {
                    tracks.forEach { t ->
                        val active = t.isSelected && !(showDisableOption && disabledSelected)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) tokens.iconContainerBg else Color.Transparent)
                                .clickable { onSelect(t); onDismiss() }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(t.label, color = if (active) tokens.iconTint else tokens.textPrimary, modifier = Modifier.weight(1f))
                            if (active) Icon(Icons.Rounded.Check, null, tint = tokens.iconTint, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                if (onLoadExternalSubtitle != null) {
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .background(tokens.iconContainerBg)
                            .border(0.8.dp, tokens.accent.copy(alpha = 0.5f), CircleShape)
                            .clickable { onDismiss(); onLoadExternalSubtitle() }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Rounded.Subtitles, null, tint = tokens.iconTint, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.load_external_subtitle), style = MaterialTheme.typography.labelLarge, color = tokens.textPrimary)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.done), color = tokens.accent) }
        }
    )
}
