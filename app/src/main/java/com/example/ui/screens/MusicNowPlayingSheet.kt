package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AudioRepeatMode
import com.example.ui.components.AudioArtworkThumb
import com.example.ui.theme.LocalNxTheme
import com.example.ui.theme.NxBackdrop
import com.example.ui.viewmodel.MusicUiState
import com.example.util.FormatUtils
import com.example.util.ShareHelper

@Composable
fun MusicNowPlayingSheet(
    state: MusicUiState,
    onCollapse: () -> Unit,
    onTogglePlay: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onSetSleepTimer: (Int) -> Unit,
    onOpenEqualizer: () -> Unit,
    onSaveTagOverride: (String, String, String, String, String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    BackHandler(onBack = onCollapse)
    val track = state.currentTrack ?: return
    val tokens = LocalNxTheme.current
    val context = LocalContext.current
    val isFav = track.uriString in state.favorites

    var showMoreMenu by remember { mutableStateOf(false) }
    var showSleepDialog by remember { mutableStateOf(false) }
    var showId3Editor by remember { mutableStateOf(false) }

    NxBackdrop(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onCollapse,
                    modifier = Modifier.testTag("now_playing_collapse")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Collapse",
                        tint = tokens.textPrimary,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "NOW PLAYING",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.6.sp,
                        color = tokens.textSecondary
                    )
                    Text(
                        text = track.album.ifBlank { "Music Library" },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (tokens.isLight) Color(0xFF0284C7) else tokens.accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onOpenEqualizer,
                    modifier = Modifier.testTag("now_playing_eq_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = "EQ and Tone",
                        tint = if (state.dsp.eqEnabled) {
                            if (tokens.isLight) Color(0xFF1E88E5) else tokens.accent
                        } else tokens.textSecondary,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Box {
                    IconButton(onClick = { showMoreMenu = true }) {
                        Icon(Icons.Rounded.MoreVert, "More", tint = tokens.textPrimary)
                    }
                    DropdownMenu(
                        expanded = showMoreMenu,
                        onDismissRequest = { showMoreMenu = false },
                        containerColor = tokens.glassStrongSurface
                    ) {
                        DropdownMenuItem(
                            text = { Text("EQ / Tone Processor", color = tokens.textPrimary) },
                            leadingIcon = { Icon(Icons.Rounded.GraphicEq, null, tint = tokens.accent) },
                            onClick = { showMoreMenu = false; onOpenEqualizer() }
                        )
                        DropdownMenuItem(
                            text = { Text("Sleep Timer", color = tokens.textPrimary) },
                            leadingIcon = { Icon(Icons.Rounded.Timer, null, tint = tokens.accent) },
                            onClick = { showMoreMenu = false; showSleepDialog = true }
                        )
                        DropdownMenuItem(
                            text = { Text("ID3 Tag Info / Edit", color = tokens.textPrimary) },
                            leadingIcon = { Icon(Icons.Rounded.Edit, null, tint = tokens.accent) },
                            onClick = { showMoreMenu = false; showId3Editor = true }
                        )
                        DropdownMenuItem(
                            text = { Text("Share Audio", color = tokens.textPrimary) },
                            leadingIcon = { Icon(Icons.Rounded.Share, null, tint = tokens.accent) },
                            onClick = {
                                showMoreMenu = false
                                ShareHelper.shareMultipleVideos(context, listOf(track.uriString), track.title)
                            }
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Large Rounded Album Artwork Card with Live Audio Spectrum Visualizer
            val artShape = RoundedCornerShape(28.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .aspectRatio(1f)
                    .shadow(
                        elevation = 16.dp,
                        shape = artShape,
                        ambientColor = Color(0xFF38BDF8).copy(alpha = 0.28f),
                        spotColor = Color(0xFF1E88E5).copy(alpha = 0.28f)
                    )
                    .clip(artShape)
                    .border(
                        1.4.dp,
                        if (tokens.isLight) Color.White.copy(alpha = 0.96f) else tokens.glassBorder,
                        artShape
                    )
            ) {
                AudioArtworkThumb(
                    track = track,
                    sizePx = 720,
                    modifier = Modifier.fillMaxSize()
                )

                // Soft bottom scrim so visualizer bars glow cleanly over any artwork
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color(0xAA0F172A))
                            )
                        )
                )

                // Live Audio Spectrum Visualizer along bottom edge
                AudioSpectrumVisualizer(
                    bars = state.spectrumBars,
                    isPlaying = state.isPlaying,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }

            Spacer(Modifier.height(20.dp))

            // Track Title + Artist + Favorite Heart
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = track.artist,
                        style = MaterialTheme.typography.titleSmall,
                        color = tokens.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = { onToggleFavorite(track.uriString) },
                    modifier = Modifier.testTag("now_playing_fav")
                ) {
                    Icon(
                        imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (isFav) Color(0xFFEC4899) else tokens.textSecondary,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Poweramp-style Technical Format Badge (MP3 / FLAC • 320 kbps • 44.1 kHz)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            if (tokens.isLight) Color.White.copy(alpha = 0.78f)
                            else tokens.glassSurfaceTop
                        )
                        .border(
                            0.9.dp,
                            if (tokens.isLight) Color.White.copy(alpha = 0.96f) else tokens.accent.copy(alpha = 0.45f),
                            RoundedCornerShape(999.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = track.formattedSpecBadge(),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                        fontWeight = FontWeight.Bold,
                        color = if (tokens.isLight) Color(0xFF0284C7) else Color(0xFF40C4FF)
                    )
                }
                if (state.sleepRemainingSec > 0) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0xFF1E88E5).copy(alpha = 0.14f))
                            .clickable { showSleepDialog = true }
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Sleep ${FormatUtils.formatDuration(state.sleepRemainingSec * 1000L)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (tokens.isLight) Color(0xFF0284C7) else Color(0xFF40C4FF)
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            // High-precision Wave / Capsule Seekbar
            val dur = state.durationMs.coerceAtLeast(1L)
            val pos = state.positionMs.coerceIn(0L, dur)
            WaveCapsuleSeekbar(
                progress = pos.toFloat() / dur.toFloat(),
                onSeekFraction = { frac -> onSeek((frac * dur).toLong()) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = FormatUtils.formatDuration(pos),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (tokens.isLight) Color(0xFF0284C7) else tokens.accent
                )
                Text(
                    text = "-${FormatUtils.formatDuration((dur - pos).coerceAtLeast(0L))}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = tokens.textSecondary
                )
            }

            Spacer(Modifier.height(14.dp))

            // Main Transport Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onToggleShuffle) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (state.shuffleEnabled) Color(0xFF1E88E5) else tokens.textSecondary,
                        modifier = Modifier.size(23.dp)
                    )
                }
                IconButton(onClick = onPrevious, modifier = Modifier.size(52.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous",
                        tint = tokens.textPrimary,
                        modifier = Modifier.size(34.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(70.dp)
                        .shadow(
                            elevation = 12.dp,
                            shape = CircleShape,
                            ambientColor = Color(0xFF1E88E5).copy(alpha = 0.42f),
                            spotColor = Color(0xFF00B8D4).copy(alpha = 0.42f)
                        )
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF1E88E5), Color(0xFF00B8D4))
                            )
                        )
                        .border(1.4.dp, Color.White.copy(alpha = 0.55f), CircleShape)
                        .clickable(onClick = onTogglePlay)
                        .testTag("now_playing_play_pause"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (state.isPlaying) "Pause" else "Play",
                        tint = Color.White,
                        modifier = Modifier.size(36.dp)
                    )
                }
                IconButton(onClick = onNext, modifier = Modifier.size(52.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next",
                        tint = tokens.textPrimary,
                        modifier = Modifier.size(34.dp)
                    )
                }
                IconButton(onClick = onCycleRepeat) {
                    Icon(
                        imageVector = if (state.repeatMode == AudioRepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        contentDescription = "Repeat mode",
                        tint = if (state.repeatMode != AudioRepeatMode.OFF) Color(0xFF1E88E5) else tokens.textSecondary,
                        modifier = Modifier.size(23.dp)
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // Bottom Poweramp DSP Quick Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        if (tokens.isLight) Color.White.copy(alpha = 0.72f)
                        else tokens.glassSurfaceTop
                    )
                    .border(
                        1.dp,
                        if (tokens.isLight) Color.White.copy(alpha = 0.96f) else tokens.glassBorder,
                        RoundedCornerShape(18.dp)
                    )
                    .clickable(onClick = onOpenEqualizer)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = if (tokens.isLight) Color(0xFF1E88E5) else Color(0xFF40C4FF),
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (state.dsp.eqEnabled) "EQ: ${state.dsp.preset.label}" else "EQ: Bypassed",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = tokens.textPrimary
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Bass ${state.dsp.bassBoostPercent}% • Treble ${state.dsp.treblePercent}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textSecondary
                    )
                    IconButton(
                        onClick = { showSleepDialog = true },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = "Sleep Timer",
                            tint = if (state.sleepRemainingSec > 0) Color(0xFF1E88E5) else tokens.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }

    if (showSleepDialog) {
        val options = listOf(0 to "Off", 15 to "15 min", 30 to "30 min", 45 to "45 min", 60 to "60 min")
        AlertDialog(
            onDismissRequest = { showSleepDialog = false },
            containerColor = tokens.glassStrongSurface,
            title = { Text("Sleep Timer", color = tokens.textPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    options.forEach { (mins, label) ->
                        val active = state.sleepTimerMinutes == mins
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) tokens.accent.copy(alpha = 0.16f) else Color.Transparent)
                                .clickable {
                                    onSetSleepTimer(mins)
                                    showSleepDialog = false
                                    onShowMessage(if (mins == 0) "Sleep timer off" else "Sleep timer set: $label")
                                }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(label, color = if (active) tokens.accent else tokens.textPrimary, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSleepDialog = false }) { Text("Close") }
            }
        )
    }

    if (showId3Editor) {
        Id3TagEditorDialog(
            track = track,
            onSave = { title, artist, album, year ->
                onSaveTagOverride(track.uriString, title, artist, album, year)
                showId3Editor = false
                onShowMessage("Saved ID3 tags")
            },
            onDismiss = { showId3Editor = false }
        )
    }
}

@Composable
private fun AudioSpectrumVisualizer(
    bars: List<Float>,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val count = bars.size.coerceAtLeast(1)
        val gap = 4.dp.toPx()
        val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(2f)
        val brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF40C4FF), Color(0xFFFFFFFF))
        )
        for (i in 0 until count) {
            val level = if (isPlaying) bars[i].coerceIn(0.08f, 1f) else 0.08f
            val h = (size.height * level).coerceAtLeast(4f)
            val x = i * (barWidth + gap)
            val y = size.height - h
            drawRoundRect(
                brush = brush,
                topLeft = Offset(x, y),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@Composable
private fun WaveCapsuleSeekbar(
    progress: Float,
    onSeekFraction: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalNxTheme.current
    var dragFraction by remember { mutableFloatStateOf(-1f) }
    val display = (if (dragFraction >= 0f) dragFraction else progress).coerceIn(0f, 1f)
    val seedHeights = remember {
        listOf(
            0.35f, 0.55f, 0.80f, 0.62f, 0.90f, 0.48f, 0.72f, 0.95f, 0.68f, 0.45f,
            0.84f, 0.58f, 0.92f, 0.76f, 0.52f, 0.88f, 0.64f, 0.40f, 0.78f, 0.96f,
            0.70f, 0.50f, 0.85f, 0.60f, 0.42f, 0.74f, 0.88f, 0.56f, 0.46f, 0.66f,
            0.78f, 0.44f, 0.82f, 0.54f, 0.72f, 0.36f
        )
    }

    Canvas(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onSeekFraction(frac)
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (dragFraction >= 0f) onSeekFraction(dragFraction)
                        dragFraction = -1f
                    },
                    onDragCancel = { dragFraction = -1f },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        dragFraction = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    }
                )
            }
    ) {
        val count = seedHeights.size
        val gap = 3.dp.toPx()
        val barW = ((size.width - gap * (count - 1)) / count).coerceAtLeast(2f)
        val activeColor = if (tokens.isLight) Color(0xFF1E88E5) else Color(0xFF40C4FF)
        val inactiveColor = if (tokens.isLight) Color(0xFF94A3B8).copy(alpha = 0.35f) else Color.White.copy(alpha = 0.24f)

        for (i in 0 until count) {
            val barCenterFrac = (i + 0.5f) / count.toFloat()
            val h = (size.height * seedHeights[i] * 0.78f).coerceAtLeast(6f)
            val x = i * (barW + gap)
            val y = (size.height - h) / 2f
            drawRoundRect(
                color = if (barCenterFrac <= display) activeColor else inactiveColor,
                topLeft = Offset(x, y),
                size = Size(barW, h),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
            )
        }
        // Precision thumb marker line
        val tx = (display * size.width).coerceIn(3f, size.width - 3f)
        drawRoundRect(
            color = if (tokens.isLight) Color(0xFF0284C7) else Color.White,
            topLeft = Offset(tx - 2.dp.toPx(), 2.dp.toPx()),
            size = Size(4.dp.toPx(), size.height - 4.dp.toPx()),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
        )
    }
}
