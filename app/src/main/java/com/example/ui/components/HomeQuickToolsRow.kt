package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.LocalNxTheme

private data class QuickToolItem(
    val key: String,
    val labelRes: Int,
    val icon: ImageVector,
    val testTag: String,
    val onClick: () -> Unit
)

/**
 * Horizontally scrollable row of strictly 8 offline utility shortcuts styled in
 * Crystal Light Glass Material 3 aesthetic, with subtle animated pagination dots underneath.
 */
@Composable
fun HomeQuickToolsRow(
    onOpenMusic: () -> Unit,
    onOpenFileTransfer: () -> Unit,
    onOpenStatusSaver: () -> Unit,
    onOpenPlaylists: () -> Unit,
    onOpenCleaner: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenFileManager: () -> Unit,
    onOpenRecycleBin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalNxTheme.current
    val listState = rememberLazyListState()

    val tools = remember(
        onOpenMusic,
        onOpenFileTransfer,
        onOpenStatusSaver,
        onOpenPlaylists,
        onOpenCleaner,
        onOpenPrivacy,
        onOpenFileManager,
        onOpenRecycleBin
    ) {
        listOf(
            QuickToolItem("music", R.string.quick_music, Icons.Rounded.MusicNote, "quick_music", onOpenMusic),
            QuickToolItem("file_transfer", R.string.quick_file_transfer, Icons.Rounded.SwapHoriz, "quick_file_transfer", onOpenFileTransfer),
            QuickToolItem("status_saver", R.string.quick_status_saver, Icons.Rounded.Download, "quick_status_saver", onOpenStatusSaver),
            QuickToolItem("my_playlists", R.string.quick_my_playlists, Icons.AutoMirrored.Rounded.PlaylistPlay, "quick_my_playlists", onOpenPlaylists),
            QuickToolItem("cleaner", R.string.quick_cleaner, Icons.Rounded.CleaningServices, "quick_cleaner", onOpenCleaner),
            QuickToolItem("privacy", R.string.quick_privacy, Icons.Rounded.Lock, "quick_privacy", onOpenPrivacy),
            QuickToolItem("file_manager", R.string.quick_file_manager, Icons.Rounded.FolderOpen, "quick_file_manager", onOpenFileManager),
            QuickToolItem("recycle_bin", R.string.quick_recycle_bin, Icons.Rounded.DeleteOutline, "quick_recycle_bin", onOpenRecycleBin)
        )
    }

    val totalPages by remember(tools.size) {
        derivedStateOf {
            val visibleCount = listState.layoutInfo.visibleItemsInfo.size.coerceAtLeast(1)
            val canScroll = listState.canScrollForward || listState.canScrollBackward
            if (!canScroll) 1
            else ((tools.size + visibleCount - 1) / visibleCount).coerceIn(2, 4)
        }
    }

    val activePage by remember(totalPages) {
        derivedStateOf {
            if (totalPages <= 1) 0
            else if (!listState.canScrollForward && listState.canScrollBackward) totalPages - 1
            else if (!listState.canScrollBackward) 0
            else {
                val maxFirstIndex = (tools.size - listState.layoutInfo.visibleItemsInfo.size).coerceAtLeast(1)
                val progress = (listState.firstVisibleItemIndex.toFloat() / maxFirstIndex.toFloat()).coerceIn(0f, 1f)
                (progress * (totalPages - 1) + 0.5f).toInt().coerceIn(0, totalPages - 1)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LazyRow(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("home_quick_tools_row"),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(items = tools, key = { it.key }) { tool ->
                QuickToolCircleButton(
                    icon = tool.icon,
                    label = stringResource(tool.labelRes),
                    onClick = tool.onClick,
                    modifier = Modifier.testTag(tool.testTag)
                )
            }
        }

        if (totalPages > 1) {
            Spacer(Modifier.height(3.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.testTag("home_quick_tools_dots")
            ) {
                repeat(totalPages) { index ->
                    val selected = index == activePage
                    val dotWidth by animateDpAsState(
                        targetValue = if (selected) 12.dp else 3.5.dp,
                        animationSpec = spring(dampingRatio = 0.8f, stiffness = 420f),
                        label = "dot_width"
                    )
                    val dotColor by animateColorAsState(
                        targetValue = if (selected) {
                            if (tokens.isLight) Color(0xFF1E88E5) else tokens.iconTint
                        } else if (tokens.isLight) Color(0xFF94A3B8).copy(alpha = 0.42f)
                        else tokens.textTertiary.copy(alpha = 0.42f),
                        label = "dot_color"
                    )
                    Box(
                        modifier = Modifier
                            .height(3.dp)
                            .width(dotWidth)
                            .clip(CircleShape)
                            .background(dotColor, CircleShape)
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickToolCircleButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalNxTheme.current
    val circleBrush = remember(tokens) {
        if (tokens.isLight) {
            Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = 0.82f),
                    Color.White.copy(alpha = 0.64f)
                )
            )
        } else {
            Brush.linearGradient(
                listOf(tokens.glassSurfaceTop, tokens.glassSurfaceBottom)
            )
        }
    }
    val borderColor = if (tokens.isLight) Color.White.copy(alpha = 0.94f) else tokens.glassBorder

    val oceanBlueTint = if (tokens.isLight) Color(0xFF1E88E5) else tokens.iconTint

    Column(
        modifier = modifier
            .width(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = oceanBlueTint.copy(alpha = 0.2f)),
                onClick = onClick
            )
            .padding(vertical = 1.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .then(
                    if (tokens.isLight) {
                        Modifier.shadow(
                            elevation = 2.dp,
                            shape = CircleShape,
                            ambientColor = tokens.shadowColor,
                            spotColor = tokens.shadowColor
                        )
                    } else Modifier
                )
                .clip(CircleShape)
                .background(circleBrush, CircleShape)
                .border(0.8.dp, borderColor, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = oceanBlueTint,
                modifier = Modifier.size(14.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.sp,
                lineHeight = 10.sp
            ),
            fontWeight = FontWeight.Medium,
            color = tokens.textPrimary,
            maxLines = 1,
            textAlign = TextAlign.Center,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
