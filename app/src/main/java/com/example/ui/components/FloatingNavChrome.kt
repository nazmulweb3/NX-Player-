package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.GlassContainer
import com.example.ui.theme.LocalNxTheme
import com.example.ui.viewmodel.PlayerUiState

enum class MainNavTab { FOLDERS, MUSIC, TRANSFER, SETTINGS }

@Composable
fun FloatingGlassBottomNav(
    activeTab: MainNavTab,
    onSelectFolders: () -> Unit,
    onSelectMusic: () -> Unit,
    onSelectTransfer: () -> Unit,
    onSelectSettings: () -> Unit,
    playerState: PlayerUiState,
    onToggleMiniPlay: () -> Unit,
    onOpenActivePlayer: () -> Unit,
    onCloseMiniPlayer: () -> Unit,
    modifier: Modifier = Modifier,
    showDefaultMiniPlayer: Boolean = true,
    customMiniPlayerSlot: (@Composable () -> Unit)? = null
) {
    val tokens = LocalNxTheme.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (customMiniPlayerSlot != null) {
            customMiniPlayerSlot()
        }

        // Persistent mini bar when background video audio play is active
        AnimatedVisibility(
            visible = showDefaultMiniPlayer && playerState.hasActiveSession && playerState.currentTitle.isNotBlank(),
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 }
        ) {
            GlassContainer(
                shape = RoundedCornerShape(20.dp),
                strong = true,
                accentBorder = playerState.isPlaying,
                onClick = onOpenActivePlayer,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mini_player_bar")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(tokens.iconContainerBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = tokens.iconTint,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = playerState.currentTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = tokens.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.now_playing_audio),
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.iconTint,
                            maxLines = 1
                        )
                    }
                    IconButton(
                        onClick = onToggleMiniPlay,
                        modifier = Modifier.testTag("mini_player_toggle")
                    ) {
                        Icon(
                            imageVector = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (playerState.isPlaying) stringResource(R.string.action_pause) else stringResource(R.string.action_play),
                            tint = tokens.textPrimary
                        )
                    }
                    IconButton(
                        onClick = onCloseMiniPlayer,
                        modifier = Modifier.testTag("mini_player_close")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cancel),
                            tint = tokens.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Floating Frosted Glass Pill Bar (Folders, Music, Transfer, Settings)
        val pillShape = RoundedCornerShape(36.dp)
        val pillRowContent: @Composable () -> Unit = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                NavCircleTab(
                    label = stringResource(R.string.nav_folders),
                    selected = activeTab == MainNavTab.FOLDERS,
                    selectedIcon = Icons.Rounded.Folder,
                    unselectedIcon = Icons.Outlined.Folder,
                    onClick = onSelectFolders,
                    modifier = Modifier.weight(1f).testTag("nav_folders")
                )
                NavCircleTab(
                    label = stringResource(R.string.nav_music),
                    selected = activeTab == MainNavTab.MUSIC,
                    selectedIcon = Icons.Rounded.MusicNote,
                    unselectedIcon = Icons.Outlined.MusicNote,
                    onClick = onSelectMusic,
                    modifier = Modifier.weight(1f).testTag("nav_music")
                )
                NavCircleTab(
                    label = stringResource(R.string.nav_transfer),
                    selected = activeTab == MainNavTab.TRANSFER,
                    selectedIcon = Icons.Rounded.SwapHoriz,
                    unselectedIcon = Icons.Outlined.SwapHoriz,
                    onClick = onSelectTransfer,
                    modifier = Modifier.weight(1f).testTag("nav_transfer")
                )
                NavCircleTab(
                    label = stringResource(R.string.nav_settings),
                    selected = activeTab == MainNavTab.SETTINGS,
                    selectedIcon = Icons.Rounded.Person,
                    unselectedIcon = Icons.Outlined.Person,
                    onClick = onSelectSettings,
                    modifier = Modifier.weight(1f).testTag("nav_settings")
                )
            }
        }

        if (tokens.isLight) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .shadow(
                        elevation = 12.dp,
                        shape = pillShape,
                        ambientColor = Color(0xFF60A5FA).copy(alpha = 0.25f),
                        spotColor = Color(0xFF60A5FA).copy(alpha = 0.25f)
                    )
                    .clip(pillShape)
                    .background(
                        brush = Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.86f),
                                Color(0xFFEAF7FF).copy(alpha = 0.78f)
                            )
                        ),
                        shape = pillShape
                    )
                    .border(1.2.dp, Color.White.copy(alpha = 0.96f), pillShape),
                contentAlignment = Alignment.Center
            ) {
                pillRowContent()
            }
        } else {
            GlassContainer(
                shape = pillShape,
                strong = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
            ) {
                pillRowContent()
            }
        }
    }
}

@Composable
private fun NavCircleTab(
    label: String,
    selected: Boolean,
    selectedIcon: ImageVector,
    unselectedIcon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalNxTheme.current
    val highlightBrush = if (selected && tokens.isLight) {
        Brush.verticalGradient(
            listOf(Color(0xFFC8F4FF).copy(alpha = 0.92f), Color(0xFFA5ECFC).copy(alpha = 0.76f))
        )
    } else if (selected) {
        Brush.verticalGradient(listOf(tokens.navActiveBg, tokens.navActiveBg))
    } else {
        Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
    }
    val iconColor = when {
        selected && tokens.isLight -> Color(0xFF0284C7)
        selected -> tokens.iconTint
        tokens.isLight -> Color(0xFF475569)
        else -> tokens.textSecondary
    }
    val labelColor = when {
        selected && tokens.isLight -> Color(0xFF0284C7)
        selected -> tokens.textPrimary
        tokens.isLight -> Color(0xFF475569)
        else -> tokens.textSecondary
    }

    Column(
        modifier = modifier
            .height(54.dp)
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .background(highlightBrush, CircleShape)
            .then(
                if (selected && tokens.isLight) Modifier.border(0.8.dp, Color.White.copy(alpha = 0.85f), CircleShape)
                else Modifier
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = tokens.accent.copy(alpha = 0.2f)),
                onClick = onClick
            )
            .padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = if (selected) selectedIcon else unselectedIcon,
            contentDescription = label,
            tint = iconColor,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.height(1.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = labelColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
