package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.Playlist
import com.example.model.VideoFolder
import com.example.model.VideoItem
import com.example.ui.theme.DangerColor
import com.example.ui.theme.GlassContainer
import com.example.ui.theme.LocalNxTheme
import com.example.ui.theme.StorageBadge
import com.example.util.FormatUtils
import com.example.util.ShareHelper
import com.example.util.VideoThumbnailBox

@Composable
fun FolderVideosScreen(
    folder: VideoFolder,
    playlists: List<Playlist>,
    showStorageBadge: Boolean,
    showThumbnails: Boolean = true,
    resumePositions: Map<String, Long>,
    onBack: () -> Unit,
    onPlayVideo: (VideoItem, List<VideoItem>, Boolean) -> Unit,
    onAddToPlaylist: (String, String) -> Unit,
    onTogglePrivateVideo: (String) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onRenameVideo: ((String, String) -> Unit)? = null,
    onMoveToRecycleBin: ((String) -> Unit)? = null
) {
    BackHandler(onBack = onBack)
    val tokens = LocalNxTheme.current
    val context = LocalContext.current
    var infoVideo by remember { mutableStateOf<VideoItem?>(null) }
    var playlistTargetVideo by remember { mutableStateOf<VideoItem?>(null) }
    var renameTargetVideo by remember { mutableStateOf<VideoItem?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("folder_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                    tint = tokens.textPrimary
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = folder.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (folder.videoCount == 1) stringResource(R.string.videos_count_one)
                    else stringResource(R.string.videos_count_many, folder.videoCount),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
            }
            if (showStorageBadge) {
                Spacer(Modifier.width(8.dp))
                StorageBadge(
                    storageType = folder.storageType,
                    modifier = Modifier.padding(end = 10.dp)
                )
            }
        }

        if (folder.videos.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(R.string.no_videos_in_folder),
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textSecondary
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("folder_videos_list")
            ) {
                items(
                    items = folder.videos,
                    key = { "${it.id}_${it.uriString}" },
                    contentType = { "video_row" }
                ) { video ->
                    VideoItemRow(
                        video = video,
                        showThumbnail = showThumbnails,
                        resumeMs = resumePositions[video.uriString] ?: 0L,
                        onPlay = { onPlayVideo(video, folder.videos, false) },
                        onPlayAudioOnly = { onPlayVideo(video, folder.videos, true) },
                        onAddToPlaylist = { playlistTargetVideo = video },
                        onRename = onRenameVideo?.let { { renameTargetVideo = video } },
                        onMoveToPrivate = { onTogglePrivateVideo(video.uriString) },
                        onMoveToRecycleBin = onMoveToRecycleBin?.let { cb -> { cb(video.uriString) } },
                        onShare = { ShareHelper.shareVideo(context, video.uriString, video.title, video.mimeType) },
                        onShowInfo = { infoVideo = video }
                    )
                }
            }
        }
    }

    infoVideo?.let { video ->
        VideoInfoDialog(video = video, onDismiss = { infoVideo = null })
    }

    playlistTargetVideo?.let { video ->
        AddToPlaylistDialog(
            playlists = playlists,
            onSelectPlaylist = { pl ->
                onAddToPlaylist(pl.id, video.uriString)
                playlistTargetVideo = null
            },
            onCreateQuick = { name ->
                onCreatePlaylist(name)
            },
            onDismiss = { playlistTargetVideo = null }
        )
    }

    renameTargetVideo?.let { video ->
        RenameTextDialog(
            title = stringResource(R.string.rename_video),
            initialValue = video.title,
            onConfirm = { newTitle ->
                onRenameVideo?.invoke(video.uriString, newTitle)
                renameTargetVideo = null
            },
            onDismiss = { renameTargetVideo = null }
        )
    }
}

@Composable
fun VideoItemRow(
    video: VideoItem,
    showThumbnail: Boolean = true,
    resumeMs: Long,
    onPlay: () -> Unit,
    onPlayAudioOnly: () -> Unit,
    onAddToPlaylist: (() -> Unit)? = null,
    onRename: (() -> Unit)? = null,
    onMoveToPrivate: (() -> Unit)? = null,
    onMoveToRecycleBin: (() -> Unit)? = null,
    privateActionLabel: String? = null,
    onShare: () -> Unit,
    onShowInfo: () -> Unit
) {
    val tokens = LocalNxTheme.current
    var menuExpanded by remember { mutableStateOf(false) }

    GlassContainer(
        shape = RoundedCornerShape(16.dp),
        onClick = onPlay,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("video_row_${video.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                VideoThumbnailBox(
                    uriString = video.uriString,
                    videoId = video.id,
                    showThumbnail = showThumbnail
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = video.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (video.durationMs > 0L) {
                            val durationLabel = remember(video.durationMs) { FormatUtils.formatDuration(video.durationMs) }
                            Text(
                                text = durationLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.iconTint
                            )
                        }
                        if (video.resolutionLabel.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (tokens.isLight) tokens.iconContainerBg.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.08f))
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = video.resolutionLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.textSecondary
                                )
                            }
                        }
                        val sizeLabel = remember(video.sizeBytes) { FormatUtils.formatFileSize(video.sizeBytes) }
                        Text(
                            text = sizeLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textTertiary
                        )
                    }
                }
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = stringResource(R.string.action_more),
                            tint = tokens.textSecondary
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = tokens.glassStrongSurface
                    ) {
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Rounded.Headphones, null, tint = tokens.iconTint) },
                            text = { Text(stringResource(R.string.tool_music_player), color = tokens.textPrimary) },
                            onClick = { menuExpanded = false; onPlayAudioOnly() }
                        )
                        if (onAddToPlaylist != null) {
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, null, tint = tokens.iconTint) },
                                text = { Text(stringResource(R.string.add_to_playlist), color = tokens.textPrimary) },
                                onClick = { menuExpanded = false; onAddToPlaylist() }
                            )
                        }
                        if (onRename != null) {
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.Edit, null, tint = tokens.iconTint) },
                                text = { Text(stringResource(R.string.rename), color = tokens.textPrimary) },
                                onClick = { menuExpanded = false; onRename() }
                            )
                        }
                        if (onMoveToPrivate != null) {
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.Lock, null, tint = tokens.iconTint) },
                                text = { Text(privateActionLabel ?: stringResource(R.string.lock_in_private), color = tokens.textPrimary) },
                                onClick = { menuExpanded = false; onMoveToPrivate() }
                            )
                        }
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Rounded.Share, null, tint = tokens.iconTint) },
                            text = { Text(stringResource(R.string.action_share), color = tokens.textPrimary) },
                            onClick = { menuExpanded = false; onShare() }
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Rounded.Info, null, tint = tokens.iconTint) },
                            text = { Text(stringResource(R.string.action_video_info), color = tokens.textPrimary) },
                            onClick = { menuExpanded = false; onShowInfo() }
                        )
                        if (onMoveToRecycleBin != null) {
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null, tint = DangerColor) },
                                text = { Text(stringResource(R.string.move_to_bin), color = DangerColor) },
                                onClick = { menuExpanded = false; onMoveToRecycleBin() }
                            )
                        }
                    }
                }
            }
            // Subtle resume progress bar if partially watched
            if (resumeMs > 2000L && video.durationMs > 0L) {
                val frac = (resumeMs.toFloat() / video.durationMs.toFloat()).coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(if (tokens.isLight) tokens.iconContainerBg else Color.White.copy(alpha = 0.08f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(frac)
                            .height(2.dp)
                            .background(tokens.accent)
                    )
                }
            }
        }
    }
}

@Composable
fun VideoInfoDialog(
    video: VideoItem,
    decoderLabel: String? = null,
    onDismiss: () -> Unit
) {
    val tokens = LocalNxTheme.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = tokens.glassStrongSurface,
        title = { Text(stringResource(R.string.action_video_info), color = tokens.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                InfoRow(stringResource(R.string.info_name), video.displayName)
                InfoRow(stringResource(R.string.info_folder), video.folderName)
                InfoRow(
                    stringResource(R.string.info_storage),
                    stringResource(
                        if (video.storageType == com.example.model.StorageType.SD_CARD) R.string.badge_sd_card
                        else R.string.badge_internal
                    )
                )
                if (video.width > 0 && video.height > 0) {
                    InfoRow(stringResource(R.string.info_resolution), "${video.width} × ${video.height}")
                }
                InfoRow(stringResource(R.string.info_duration), FormatUtils.formatDuration(video.durationMs))
                InfoRow(stringResource(R.string.info_size), FormatUtils.formatFileSize(video.sizeBytes))
                InfoRow(stringResource(R.string.info_mime), video.mimeType)
                if (!decoderLabel.isNullOrBlank()) {
                    InfoRow(stringResource(R.string.info_decoder), decoderLabel)
                }
                if (video.path.isNotBlank()) {
                    InfoRow(stringResource(R.string.info_path), video.path)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.done), color = tokens.accent)
            }
        }
    )
}

@Composable
private fun InfoRow(label: String, value: String) {
    val tokens = LocalNxTheme.current
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = tokens.textTertiary)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = tokens.textPrimary)
    }
}
