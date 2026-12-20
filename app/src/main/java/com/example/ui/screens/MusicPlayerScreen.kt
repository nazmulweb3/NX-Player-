package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.VideoItem
import com.example.ui.theme.GlassContainer
import com.example.ui.theme.LocalNxTheme
import com.example.ui.viewmodel.PlayerUiState
import com.example.ui.viewmodel.PlayerViewModel
import com.example.util.FormatUtils

@Composable
fun MusicPlayerScreen(
    tracks: List<VideoItem>,
    playerViewModel: PlayerViewModel,
    playerState: PlayerUiState,
    onBack: () -> Unit,
    showBackButton: Boolean = true,
    bottomPaddingDp: Int = 112
) {
    if (showBackButton) BackHandler(onBack = onBack)
    val tokens = LocalNxTheme.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (showBackButton) 8.dp else 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showBackButton) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("music_back")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.action_back), tint = tokens.textPrimary)
                }
            }
            Text(
                text = stringResource(R.string.tool_music_player),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = tokens.textPrimary,
                modifier = Modifier.weight(1f)
            )
        }

        // Now playing glass deck
        GlassContainer(
            shape = RoundedCornerShape(24.dp),
            accentBorder = playerState.isPlaying,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(tokens.accent.copy(alpha = 0.35f), tokens.accent.copy(alpha = 0.08f))
                            )
                        )
                        .border(1.2.dp, tokens.accent.copy(alpha = 0.6f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Headphones,
                        contentDescription = null,
                        tint = tokens.accent,
                        modifier = Modifier.size(34.dp)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = playerState.currentTitle.ifBlank { stringResource(R.string.music_playing) },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                val dur = playerState.durationMs.coerceAtLeast(1L)
                val pos = playerState.positionMs.coerceIn(0L, dur)
                Slider(
                    value = pos.toFloat(),
                    onValueChange = { playerViewModel.seekTo(it.toLong()) },
                    valueRange = 0f..dur.toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = tokens.accent,
                        activeTrackColor = tokens.accent,
                        inactiveTrackColor = if (tokens.isLight) tokens.iconContainerBg else Color.White.copy(alpha = 0.2f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(FormatUtils.formatDuration(pos), style = MaterialTheme.typography.labelSmall, color = tokens.iconTint)
                    Text(FormatUtils.formatDuration(playerState.durationMs), style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { playerViewModel.playPrevious() }) {
                        Icon(Icons.Rounded.SkipPrevious, stringResource(R.string.action_previous), tint = tokens.textPrimary, modifier = Modifier.size(30.dp))
                    }
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(tokens.accent)
                            .clickable {
                                if (playerState.hasActiveSession) {
                                    playerViewModel.togglePlayPause()
                                } else if (tracks.isNotEmpty()) {
                                    playerViewModel.openQueue(tracks, tracks.first().uriString, audioOnly = true)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(if (playerState.isPlaying) R.string.action_pause else R.string.action_play),
                            tint = tokens.onAccent,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    IconButton(onClick = { playerViewModel.playNext() }) {
                        Icon(Icons.Rounded.SkipNext, stringResource(R.string.action_next), tint = tokens.textPrimary, modifier = Modifier.size(30.dp))
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        if (tracks.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.music_empty), color = tokens.textSecondary, textAlign = TextAlign.Center)
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomPaddingDp.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(tracks, key = { it.uriString }) { item ->
                    val active = playerState.currentUri == item.uriString
                    GlassContainer(
                        shape = RoundedCornerShape(14.dp),
                        accentBorder = active,
                        onClick = { playerViewModel.openQueue(tracks, item.uriString, audioOnly = true) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = if (active) tokens.iconTint else tokens.textSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (active) tokens.iconTint else tokens.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.folderName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.textSecondary
                                )
                            }
                            Text(
                                text = FormatUtils.formatDuration(item.durationMs),
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}
