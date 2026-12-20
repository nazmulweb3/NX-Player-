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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DisplaySettings
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AspectRatioMode
import com.example.model.VideoItem
import com.example.ui.theme.LocalNxTheme
import com.example.ui.theme.WarmAmber
import com.example.util.FormatUtils

private val SoftBlueAccent = Color(0xFF64B5F6)
private val DrawerDarkTop = Color(0xD90E1626)
private val DrawerDarkBottom = Color(0xE6080D18)

/**
 * Translucent dark frosted glass right-side overlay drawer (~55% screen width)
 * matching MX Player's 4-column circular icon grid + Video Display & Shortcuts switches.
 */
@Composable
fun PlayerRightGlassDrawer(
    visible: Boolean,
    isFavorite: Boolean,
    videoDisplayOn: Boolean,
    shortcutsVisible: Boolean,
    onDismiss: () -> Unit,
    onPlayingQueue: () -> Unit,
    onAspectRatio: () -> Unit,
    onDisplaySettings: () -> Unit,
    onBookmark: () -> Unit,
    onCut: () -> Unit,
    onToggleFavourite: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onInformation: () -> Unit,
    onShare: () -> Unit,
    onTutorial: () -> Unit,
    onMore: () -> Unit,
    onToggleVideoDisplay: (Boolean) -> Unit,
    onToggleShortcuts: (Boolean) -> Unit
) {
    val tokens = LocalNxTheme.current

    // Dimmed click-outside scrim
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.36f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        )
    }

    // Right-side ~55% frosted glass drawer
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
                    .background(
                        Brush.verticalGradient(listOf(DrawerDarkTop, DrawerDarkBottom))
                    )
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
                        onClick = { /* consume taps inside drawer */ }
                    )
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .testTag("player_right_drawer")
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.drawer_more),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cancel),
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))

                // 4-Column Circular Icon Grid (3 rows)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        DrawerGridItem(Icons.AutoMirrored.Rounded.QueueMusic, stringResource(R.string.drawer_playing_queue), false, { onDismiss(); onPlayingQueue() }, Modifier.weight(1f), "drawer_queue")
                        DrawerGridItem(Icons.Rounded.AspectRatio, stringResource(R.string.action_aspect_ratio), false, { onDismiss(); onAspectRatio() }, Modifier.weight(1f), "drawer_aspect")
                        DrawerGridItem(Icons.Rounded.DisplaySettings, stringResource(R.string.drawer_display_settings), false, { onDismiss(); onDisplaySettings() }, Modifier.weight(1f), "drawer_display")
                        DrawerGridItem(Icons.Rounded.BookmarkAdd, stringResource(R.string.drawer_bookmark), false, { onDismiss(); onBookmark() }, Modifier.weight(1f), "drawer_bookmark")
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        DrawerGridItem(Icons.Rounded.ContentCut, stringResource(R.string.drawer_cut), false, { onDismiss(); onCut() }, Modifier.weight(1f), "drawer_cut")
                        DrawerGridItem(
                            icon = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            label = stringResource(R.string.drawer_favourite),
                            active = isFavorite,
                            activeTint = Color(0xFFFF6B8B),
                            showPinkDot = true,
                            onClick = onToggleFavourite,
                            modifier = Modifier.weight(1f),
                            tag = "drawer_favourite"
                        )
                        DrawerGridItem(
                            icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                            label = stringResource(R.string.add_to_playlist),
                            active = false,
                            showPinkDot = true,
                            onClick = { onDismiss(); onAddToPlaylist() },
                            modifier = Modifier.weight(1f),
                            tag = "drawer_playlist"
                        )
                        DrawerGridItem(Icons.Rounded.Info, stringResource(R.string.drawer_information), false, { onDismiss(); onInformation() }, Modifier.weight(1f), "drawer_info")
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        DrawerGridItem(Icons.Rounded.Share, stringResource(R.string.action_share), false, { onDismiss(); onShare() }, Modifier.weight(1f), "drawer_share")
                        DrawerGridItem(Icons.Rounded.HelpOutline, stringResource(R.string.drawer_tutorial), false, { onDismiss(); onTutorial() }, Modifier.weight(1f), "drawer_tutorial")
                        DrawerGridItem(
                            icon = Icons.Rounded.MoreHoriz,
                            label = stringResource(R.string.drawer_more),
                            active = false,
                            showChevron = true,
                            onClick = { onDismiss(); onMore() },
                            modifier = Modifier.weight(1f),
                            tag = "drawer_more"
                        )
                        Spacer(Modifier.weight(1f))
                    }
                }

                HorizontalDivider(
                    color = Color.White.copy(alpha = 0.14f),
                    thickness = 0.8.dp,
                    modifier = Modifier.padding(vertical = 8.dp)
                )

                // Bottom Switch Toggles: Video Display & Shortcuts
                DrawerSwitchRow(
                    label = stringResource(R.string.drawer_video_display),
                    checked = videoDisplayOn,
                    onCheckedChange = onToggleVideoDisplay,
                    accent = SoftBlueAccent,
                    tag = "drawer_switch_video_display"
                )
                DrawerSwitchRow(
                    label = stringResource(R.string.drawer_shortcuts),
                    checked = shortcutsVisible,
                    onCheckedChange = onToggleShortcuts,
                    accent = if (tokens.isLight) SoftBlueAccent else tokens.accent,
                    tag = "drawer_switch_shortcuts"
                )
            }
        }
    }
}

@Composable
private fun DrawerGridItem(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tag: String,
    activeTint: Color = SoftBlueAccent,
    showPinkDot: Boolean = false,
    showChevron: Boolean = false
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (active) activeTint.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.10f))
                    .border(
                        0.8.dp,
                        if (active) activeTint.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.18f),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (active) activeTint else Color.White,
                    modifier = Modifier.size(19.dp)
                )
            }
            if (showPinkDot) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFF4081))
                        .border(1.dp, Color.White.copy(alpha = 0.85f), CircleShape)
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = if (showChevron) "$label ›" else label,
            color = Color.White.copy(alpha = 0.90f),
            fontSize = 10.sp,
            lineHeight = 12.sp,
            maxLines = 2,
            textAlign = TextAlign.Center,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DrawerSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    accent: Color,
    tag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp, horizontal = 4.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = accent,
                uncheckedThumbColor = Color.White.copy(alpha = 0.8f),
                uncheckedTrackColor = Color.White.copy(alpha = 0.18f)
            )
        )
    }
}

@Composable
fun PlayingQueueDialog(
    queue: List<VideoItem>,
    currentIndex: Int,
    onSelectIndex: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalNxTheme.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0F1828),
        title = { Text(stringResource(R.string.drawer_playing_queue), color = Color.White) },
        text = {
            if (queue.isEmpty()) {
                Text(stringResource(R.string.no_tracks_found), color = Color.White.copy(alpha = 0.7f))
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 280.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    itemsIndexed(queue, key = { idx, item -> "${idx}_${item.uriString}" }) { idx, item ->
                        val active = idx == currentIndex
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) SoftBlueAccent.copy(alpha = 0.22f) else Color.Transparent)
                                .clickable { onSelectIndex(idx); onDismiss() }
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = if (active) SoftBlueAccent else Color.White.copy(alpha = 0.55f),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = item.title,
                                color = if (active) SoftBlueAccent else Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (item.durationMs > 0L) {
                                Text(
                                    text = FormatUtils.formatDuration(item.durationMs),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.65f)
                                )
                            }
                        }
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
fun AspectRatioDialog(
    current: AspectRatioMode,
    onSelect: (AspectRatioMode) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0F1828),
        title = { Text(stringResource(R.string.action_aspect_ratio), color = Color.White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    AspectRatioMode.FIT to R.string.aspect_fit,
                    AspectRatioMode.FILL to R.string.aspect_stretch,
                    AspectRatioMode.ZOOM to R.string.aspect_crop,
                    AspectRatioMode.ORIGINAL_100 to R.string.aspect_100
                ).forEach { (mode, labelRes) ->
                    val selected = current == mode
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) SoftBlueAccent.copy(alpha = 0.22f) else Color.Transparent)
                            .clickable { onSelect(mode); onDismiss() }
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(labelRes), color = if (selected) SoftBlueAccent else Color.White, modifier = Modifier.weight(1f))
                        if (selected) Icon(Icons.Rounded.Check, null, tint = SoftBlueAccent, modifier = Modifier.size(18.dp))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel), color = Color.White.copy(alpha = 0.7f)) }
        }
    )
}

@Composable
fun DisplaySettingsDialog(
    brightness: Float,
    nightModeEnabled: Boolean,
    nightModeIntensity: Float,
    isPortrait: Boolean,
    onBrightnessChange: (Float) -> Unit,
    onToggleNightMode: () -> Unit,
    onNightIntensityChange: (Float) -> Unit,
    onToggleOrientation: () -> Unit,
    onResetZoom: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0F1828),
        title = { Text(stringResource(R.string.drawer_display_settings), color = Color.White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("${stringResource(R.string.brightness_label)} ${(brightness * 100).toInt()}%", style = MaterialTheme.typography.bodySmall, color = Color.White)
                Slider(
                    value = brightness.coerceIn(0.05f, 1f),
                    onValueChange = onBrightnessChange,
                    valueRange = 0.05f..1f,
                    colors = SliderDefaults.colors(thumbColor = SoftBlueAccent, activeTrackColor = SoftBlueAccent)
                )
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.action_night_mode), color = Color.White, modifier = Modifier.weight(1f))
                    Switch(
                        checked = nightModeEnabled,
                        onCheckedChange = { onToggleNightMode() },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = WarmAmber)
                    )
                }
                if (nightModeEnabled) {
                    Slider(
                        value = nightModeIntensity,
                        onValueChange = onNightIntensityChange,
                        valueRange = 0.15f..0.85f,
                        colors = SliderDefaults.colors(thumbColor = WarmAmber, activeTrackColor = WarmAmber)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !isPortrait,
                        onClick = { if (isPortrait) onToggleOrientation() },
                        label = { Text(stringResource(R.string.orientation_landscape)) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SoftBlueAccent.copy(alpha = 0.25f), selectedLabelColor = Color.White)
                    )
                    FilterChip(
                        selected = isPortrait,
                        onClick = { if (!isPortrait) onToggleOrientation() },
                        label = { Text(stringResource(R.string.orientation_portrait)) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SoftBlueAccent.copy(alpha = 0.25f), selectedLabelColor = Color.White)
                    )
                }
                TextButton(onClick = onResetZoom) {
                    Text(stringResource(R.string.reset_zoom), color = SoftBlueAccent)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.done), color = SoftBlueAccent) }
        }
    )
}

@Composable
fun BookmarkDialog(
    bookmarks: List<Long>,
    currentPositionMs: Long,
    onAddCurrent: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onRemove: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0F1828),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Bookmarks, null, tint = SoftBlueAccent, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.drawer_bookmark), color = Color.White)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onAddCurrent,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = SoftBlueAccent, contentColor = Color(0xFF08121E)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("${stringResource(R.string.bookmark_add)} (${FormatUtils.formatDuration(currentPositionMs)})", fontWeight = FontWeight.Bold)
                }
                if (bookmarks.isEmpty()) {
                    Text(stringResource(R.string.bookmark_empty), style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.7f))
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 200.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(bookmarks, key = { it }) { ts ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .clickable { onSeekTo(ts); onDismiss() }
                                    .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(FormatUtils.formatDuration(ts), color = SoftBlueAccent, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                IconButton(onClick = { onRemove(ts) }) {
                                    Icon(Icons.Rounded.DeleteOutline, stringResource(R.string.delete), tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.done), color = SoftBlueAccent) }
        }
    )
}

@Composable
fun AudioEffectDialog(
    enabled: Boolean,
    bassBoost: Int,
    loudnessGain: Int,
    virtualizerStrength: Int,
    onToggleEnabled: (Boolean) -> Unit,
    onBassChange: (Int) -> Unit,
    onLoudnessChange: (Int) -> Unit,
    onVirtualizerChange: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0F1828),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.GraphicEq, null, tint = SoftBlueAccent, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.audio_effect_title), color = Color.White, modifier = Modifier.weight(1f))
                Switch(
                    checked = enabled,
                    onCheckedChange = onToggleEnabled,
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = SoftBlueAccent)
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${stringResource(R.string.eq_loudness)} (${(loudnessGain / 15f).toInt()}%)", style = MaterialTheme.typography.bodySmall, color = Color.White)
                Slider(
                    value = loudnessGain.toFloat(),
                    onValueChange = { onLoudnessChange(it.toInt()) },
                    valueRange = 0f..1500f,
                    enabled = enabled,
                    colors = SliderDefaults.colors(thumbColor = SoftBlueAccent, activeTrackColor = SoftBlueAccent)
                )
                Text("${stringResource(R.string.eq_bass_boost)} (${(bassBoost / 10f).toInt()}%)", style = MaterialTheme.typography.bodySmall, color = Color.White)
                Slider(
                    value = bassBoost.toFloat(),
                    onValueChange = { onBassChange(it.toInt()) },
                    valueRange = 0f..1000f,
                    enabled = enabled,
                    colors = SliderDefaults.colors(thumbColor = SoftBlueAccent, activeTrackColor = SoftBlueAccent)
                )
                Text("${stringResource(R.string.audio_virtualizer)} (${(virtualizerStrength / 10f).toInt()}%)", style = MaterialTheme.typography.bodySmall, color = Color.White)
                Slider(
                    value = virtualizerStrength.toFloat(),
                    onValueChange = { onVirtualizerChange(it.toInt()) },
                    valueRange = 0f..1000f,
                    enabled = enabled,
                    colors = SliderDefaults.colors(thumbColor = SoftBlueAccent, activeTrackColor = SoftBlueAccent)
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.done), color = SoftBlueAccent) }
        }
    )
}

@Composable
fun TutorialDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0F1828),
        title = { Text(stringResource(R.string.tutorial_title), color = Color.White) },
        text = {
            Text(
                text = stringResource(R.string.legal_gestures_body),
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.88f)
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.done), color = SoftBlueAccent) }
        }
    )
}
