package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.Playlist
import com.example.model.VideoItem
import com.example.ui.theme.GlassContainer
import com.example.ui.theme.GlowingFolderIcon
import com.example.ui.theme.LocalNxTheme
import com.example.util.FormatUtils

@Composable
fun PlaylistsScreen(
    playlists: List<Playlist>,
    allVideos: List<VideoItem>,
    onBack: () -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onRenamePlaylist: (String, String) -> Unit = { _, _ -> },
    onDeletePlaylist: (String) -> Unit,
    onAddVideoToPlaylist: (String, String) -> Unit,
    onRemoveVideoFromPlaylist: (String, String) -> Unit = { _, _ -> },
    onPlayPlaylist: (List<VideoItem>, String) -> Unit
) {
    BackHandler(onBack = onBack)
    val tokens = LocalNxTheme.current
    var showCreateDialog by remember { mutableStateOf(false) }
    var addVideosForPlaylist by remember { mutableStateOf<Playlist?>(null) }
    var renameTargetPlaylist by remember { mutableStateOf<Playlist?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("playlists_back")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.action_back), tint = tokens.textPrimary)
                }
                Text(
                    text = stringResource(R.string.tool_playlists),
                    style = MaterialTheme.typography.headlineSmall,
                    color = tokens.textPrimary,
                    modifier = Modifier.weight(1f)
                )
            }

            if (playlists.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        GlowingFolderIcon(
                            size = 64.dp,
                            tint = tokens.accent,
                            icon = Icons.AutoMirrored.Rounded.PlaylistPlay
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = stringResource(R.string.empty_playlists),
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.textSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 100.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(items = playlists, key = { it.id }) { pl ->
                        val items = pl.videoUris.mapNotNull { uri -> allVideos.firstOrNull { it.uriString == uri } }
                        GlassContainer(
                            shape = RoundedCornerShape(18.dp),
                            onClick = {
                                if (items.isNotEmpty()) {
                                    onPlayPlaylist(items, items.first().uriString)
                                } else {
                                    addVideosForPlaylist = pl
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                GlowingFolderIcon(
                                    size = 44.dp,
                                    tint = tokens.accent,
                                    icon = Icons.AutoMirrored.Rounded.PlaylistPlay
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = pl.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = tokens.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (items.size == 1) stringResource(R.string.videos_count_one)
                                        else stringResource(R.string.videos_count_many, items.size),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.textSecondary
                                    )
                                }
                                IconButton(onClick = { addVideosForPlaylist = pl }) {
                                    Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, stringResource(R.string.add_videos), tint = tokens.iconTint)
                                }
                                IconButton(onClick = { renameTargetPlaylist = pl }) {
                                    Icon(Icons.Rounded.Edit, stringResource(R.string.rename), tint = tokens.iconTint)
                                }
                                if (items.isNotEmpty()) {
                                    IconButton(onClick = { onPlayPlaylist(items, items.first().uriString) }) {
                                        Icon(Icons.Rounded.PlayArrow, stringResource(R.string.play_all), tint = tokens.textPrimary)
                                    }
                                }
                                IconButton(onClick = { onDeletePlaylist(pl.id) }) {
                                    Icon(Icons.Rounded.Delete, stringResource(R.string.delete), tint = tokens.textTertiary)
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showCreateDialog = true },
            containerColor = tokens.accent,
            contentColor = tokens.onAccent,
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(24.dp)
                .testTag("create_playlist_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.new_playlist))
        }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = tokens.glassStrongSurface,
            title = { Text(stringResource(R.string.new_playlist), color = tokens.textPrimary) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text(stringResource(R.string.playlist_name_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("playlist_name_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            onCreatePlaylist(name)
                            showCreateDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = tokens.accent, contentColor = tokens.onAccent)
                ) { Text(stringResource(R.string.create)) }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text(stringResource(R.string.cancel), color = tokens.textSecondary)
                }
            }
        )
    }

    addVideosForPlaylist?.let { pl ->
        var selectedUris by remember(pl.id) { mutableStateOf(pl.videoUris.toSet()) }
        AlertDialog(
            onDismissRequest = { addVideosForPlaylist = null },
            containerColor = tokens.glassStrongSurface,
            title = { Text(stringResource(R.string.add_videos), color = tokens.textPrimary) },
            text = {
                if (allVideos.isEmpty()) {
                    Text(stringResource(R.string.empty_folders_title), color = tokens.textSecondary)
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                        items(allVideos, key = { it.uriString }) { video ->
                            val checked = video.uriString in selectedUris
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedUris = if (checked) selectedUris - video.uriString else selectedUris + video.uriString
                                        if (!checked) onAddVideoToPlaylist(pl.id, video.uriString)
                                        else onRemoveVideoFromPlaylist(pl.id, video.uriString)
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = {
                                        selectedUris = if (checked) selectedUris - video.uriString else selectedUris + video.uriString
                                        if (!checked) onAddVideoToPlaylist(pl.id, video.uriString)
                                        else onRemoveVideoFromPlaylist(pl.id, video.uriString)
                                    }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(video.title, color = tokens.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(FormatUtils.formatDuration(video.durationMs), style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { addVideosForPlaylist = null }) {
                    Text(stringResource(R.string.done), color = tokens.accent)
                }
            }
        )
    }

    renameTargetPlaylist?.let { pl ->
        RenameTextDialog(
            title = stringResource(R.string.rename_playlist),
            initialValue = pl.name,
            onConfirm = { newName ->
                onRenamePlaylist(pl.id, newName)
                renameTargetPlaylist = null
            },
            onDismiss = { renameTargetPlaylist = null }
        )
    }
}

@Composable
fun AddToPlaylistDialog(
    playlists: List<Playlist>,
    onSelectPlaylist: (Playlist) -> Unit,
    onCreateQuick: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalNxTheme.current
    var quickName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = tokens.glassStrongSurface,
        title = { Text(stringResource(R.string.add_to_playlist), color = tokens.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                playlists.forEach { pl ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (tokens.isLight) tokens.iconContainerBg.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.08f))
                            .clickable { onSelectPlaylist(pl) }
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.PlaylistPlay, null, tint = tokens.iconTint)
                        Spacer(Modifier.width(10.dp))
                        Text(pl.name, color = tokens.textPrimary, fontWeight = FontWeight.Medium)
                    }
                }
                OutlinedTextField(
                    value = quickName,
                    onValueChange = { quickName = it },
                    placeholder = { Text(stringResource(R.string.new_playlist)) },
                    singleLine = true,
                    trailingIcon = {
                        IconButton(onClick = {
                            if (quickName.isNotBlank()) {
                                onCreateQuick(quickName)
                                quickName = ""
                            }
                        }) {
                            Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.create), tint = tokens.accent)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.done), color = tokens.accent) }
        }
    )
}
