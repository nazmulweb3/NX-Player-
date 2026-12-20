package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AudioArtworkLoader
import com.example.model.AudioTrack
import com.example.ui.theme.LocalNxTheme
import com.example.ui.viewmodel.MusicUiState

@Composable
fun MusicMiniPlayerBar(
    musicState: MusicUiState,
    onExpand: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val track = musicState.currentTrack
    val visible = musicState.isMusicSessionActive && track != null
    val tokens = LocalNxTheme.current

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
        modifier = modifier
    ) {
        if (track != null) {
            val shape = RoundedCornerShape(22.dp)
            val progress = if (musicState.durationMs > 0L) {
                (musicState.positionMs.toFloat() / musicState.durationMs.toFloat()).coerceIn(0f, 1f)
            } else 0f

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = if (tokens.isLight) 10.dp else 4.dp,
                        shape = shape,
                        ambientColor = Color(0xFF38BDF8).copy(alpha = 0.25f),
                        spotColor = Color(0xFF3B82F6).copy(alpha = 0.25f)
                    )
                    .clip(shape)
                    .background(
                        Brush.horizontalGradient(
                            if (tokens.isLight) {
                                listOf(
                                    Color.White.copy(alpha = 0.88f),
                                    Color(0xFFE6F4FF).copy(alpha = 0.84f)
                                )
                            } else {
                                listOf(tokens.glassStrongSurface, tokens.glassSurfaceBottom)
                            }
                        )
                    )
                    .border(
                        1.dp,
                        if (tokens.isLight) Color.White.copy(alpha = 0.96f) else tokens.accent.copy(alpha = 0.45f),
                        shape
                    )
                    .clickable(onClick = onExpand)
                    .testTag("music_mini_player")
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 10.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AudioArtworkThumb(
                            track = track,
                            sizePx = 160,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = tokens.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = track.artist,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (tokens.isLight) Color(0xFF0284C7) else tokens.accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(0.dp)
                        ) {
                            IconButton(
                                onClick = onTogglePlay,
                                modifier = Modifier.testTag("music_mini_play_pause")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(
                                                listOf(Color(0xFF1E88E5), Color(0xFF00B8D4))
                                            )
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (musicState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = if (musicState.isPlaying) "Pause" else "Play",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            IconButton(
                                onClick = onNext,
                                modifier = Modifier.testTag("music_mini_next")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SkipNext,
                                    contentDescription = "Next track",
                                    tint = tokens.textPrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }

                    // Thin glowing progress bar along bottom edge
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp)
                            .background(
                                if (tokens.isLight) Color(0xFFBAE6FD).copy(alpha = 0.45f)
                                else Color.White.copy(alpha = 0.14f)
                            )
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress)
                                .fillMaxHeight()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xFF1E88E5), Color(0xFF26C6DA))
                                    )
                                )
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AudioArtworkThumb(
    track: AudioTrack,
    sizePx: Int = 180,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val tokens = LocalNxTheme.current
    var bitmap by remember(track.uriString, track.albumArtUri, sizePx) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(track.uriString, track.albumArtUri, sizePx) {
        bitmap = AudioArtworkLoader.loadArtwork(context, track.uriString, track.albumArtUri, sizePx)
    }

    Box(
        modifier = modifier.background(
            Brush.linearGradient(
                if (tokens.isLight) {
                    listOf(Color(0xFFD6ECFA), Color(0xFFE7DEFC))
                } else {
                    listOf(Color(0xFF1E3A5F), Color(0xFF2D1E4E))
                }
            )
        ),
        contentAlignment = Alignment.Center
    ) {
        val loaded = bitmap
        if (loaded != null) {
            Image(
                bitmap = loaded.asImageBitmap(),
                contentDescription = track.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = if (tokens.isLight) Color(0xFF1E88E5) else Color(0xFF40C4FF),
                modifier = Modifier.fillMaxSize(0.46f)
            )
        }
    }
}
