package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AudioCategoryTab
import com.example.model.AudioPlaylist
import com.example.model.AudioSortOrder
import com.example.model.AudioTrack
import com.example.ui.components.AudioArtworkThumb
import com.example.ui.theme.GlassContainer
import com.example.ui.theme.LocalNxTheme
import com.example.ui.viewmodel.MusicUiState
import com.example.util.FormatUtils
import com.example.util.ShareHelper

@Composable
fun MusicLibraryScreen(
    state: MusicUiState,
    onRequestAudioPermission: () -> Unit,
    onPickAudioFile: () -> Unit,
    onRefresh: () -> Unit,
    onSelectTab: (AudioCategoryTab) -> Unit,
    onSearchChange: (String) -> Unit,
    onSortChange: (AudioSortOrder) -> Unit,
    onPlayQueue: (List<AudioTrack>, String) -> Unit,
    onPlayNext: (AudioTrack) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onAddToPlaylist: (String, String) -> Unit,
    onRemoveFromPlaylist: (String, String) -> Unit,
    onSaveTagOverride: (String, String, String, String, String) -> Unit,
    onOpenEqualizer: () -> Unit,
    onShowMessage: (String) -> Unit,
    bottomPaddingDp: Int = 120
) {
    val tokens = LocalNxTheme.current
    val context = LocalContext.current

    var searchExpanded by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var drillTitle by remember { mutableStateOf<String?>(null) }
    var drillPlaylistId by remember { mutableStateOf<String?>(null) }
    var drillTracks by remember { mutableStateOf<List<AudioTrack>?>(null) }

    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var addToPlaylistTarget by remember { mutableStateOf<AudioTrack?>(null) }
    var editTagTarget by remember { mutableStateOf<AudioTrack?>(null) }

    if (drillTracks != null) {
        BackHandler {
            drillTitle = null
            drillTracks = null
            drillPlaylistId = null
        }
    }

    val activeTracks = remember(state.allTracks, state.selectedTab, state.searchQuery, state.sortOrder, state.favorites, state.tagOverrides) {
        state.filteredTracks()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        // Header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (drillTracks != null) {
                IconButton(
                    onClick = {
                        drillTitle = null
                        drillTracks = null
                        drillPlaylistId = null
                    },
                    modifier = Modifier.testTag("music_drill_back")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = tokens.textPrimary)
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF1E88E5), Color(0xFF26C6DA))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = drillTitle ?: "Music",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (drillTracks == null && state.hasPermission) {
                    Text(
                        text = "${state.allTracks.size} audio tracks",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textSecondary
                    )
                }
            }

            IconButton(
                onClick = onOpenEqualizer,
                modifier = Modifier.testTag("music_header_eq")
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = "Equalizer",
                    tint = if (state.dsp.eqEnabled) {
                        if (tokens.isLight) Color(0xFF1E88E5) else tokens.accent
                    } else tokens.textSecondary
                )
            }
            IconButton(
                onClick = {
                    searchExpanded = !searchExpanded
                    if (!searchExpanded) onSearchChange("")
                },
                modifier = Modifier.testTag("music_search_toggle")
            ) {
                Icon(
                    imageVector = if (searchExpanded) Icons.Rounded.Close else Icons.Rounded.Search,
                    contentDescription = "Search music",
                    tint = if (searchExpanded) tokens.accent else tokens.textSecondary
                )
            }
            Box {
                IconButton(
                    onClick = { showSortMenu = true },
                    modifier = Modifier.testTag("music_sort_button")
                ) {
                    Icon(Icons.Rounded.Sort, "Sort music", tint = tokens.textSecondary)
                }
                DropdownMenu(
                    expanded = showSortMenu,
                    onDismissRequest = { showSortMenu = false },
                    containerColor = tokens.glassStrongSurface
                ) {
                    AudioSortOrder.entries.forEach { order ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    order.label,
                                    color = if (state.sortOrder == order) tokens.accent else tokens.textPrimary,
                                    fontWeight = if (state.sortOrder == order) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            onClick = {
                                onSortChange(order)
                                showSortMenu = false
                            }
                        )
                    }
                }
            }
            IconButton(
                onClick = onRefresh,
                modifier = Modifier.testTag("music_refresh_button")
            ) {
                if (state.isScanning) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = tokens.accent)
                } else {
                    Icon(Icons.Rounded.Refresh, "Rescan audio", tint = tokens.textSecondary)
                }
            }
        }

        // Expandable search bar
        AnimatedVisibility(visible = searchExpanded) {
            GlassContainer(
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Search, null, tint = tokens.accent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (state.searchQuery.isEmpty()) {
                            Text("Search songs, artists, albums…", style = MaterialTheme.typography.bodyMedium, color = tokens.textTertiary)
                        }
                        BasicTextField(
                            value = state.searchQuery,
                            onValueChange = onSearchChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = tokens.textPrimary),
                            cursorBrush = SolidColor(tokens.accent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("music_search_input")
                        )
                    }
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onSearchChange("") },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Rounded.Close, "Clear", tint = tokens.textSecondary, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        // Category tab pills
        if (drillTracks == null) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(AudioCategoryTab.entries, key = { it.name }) { tab ->
                    val selected = state.selectedTab == tab
                    val bgBrush = when {
                        selected && tokens.isLight -> Brush.horizontalGradient(
                            listOf(Color(0xFF1D8BFF), Color(0xFF00B8D4))
                        )
                        selected -> Brush.linearGradient(
                            listOf(tokens.accent.copy(alpha = 0.30f), tokens.accent.copy(alpha = 0.16f))
                        )
                        tokens.isLight -> Brush.linearGradient(
                            listOf(Color.White.copy(alpha = 0.78f), Color(0xFFEAF4FF).copy(alpha = 0.62f))
                        )
                        else -> Brush.linearGradient(listOf(tokens.glassSurfaceTop, tokens.glassSurfaceBottom))
                    }
                    Box(
                        modifier = Modifier
                            .height(30.dp)
                            .clip(CircleShape)
                            .background(bgBrush, CircleShape)
                            .border(
                                0.9.dp,
                                if (selected && tokens.isLight) Color.White.copy(alpha = 0.45f)
                                else if (selected) tokens.accent.copy(alpha = 0.7f)
                                else if (tokens.isLight) Color.White.copy(alpha = 0.95f)
                                else tokens.glassBorder,
                                CircleShape
                            )
                            .clickable { onSelectTab(tab) }
                            .padding(horizontal = 13.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) Color.White else tokens.textPrimary,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Content area
        val shownDrill = drillTracks
        when {
            shownDrill != null -> {
                val activePlId = drillPlaylistId
                val liveTracks = if (activePlId != null) {
                    val pl = state.playlists.firstOrNull { it.id == activePlId }
                    if (pl != null) {
                        pl.trackUris.mapNotNull { uri -> activeTracks.firstOrNull { it.uriString == uri } }
                    } else emptyList()
                } else shownDrill

                if (liveTracks.isEmpty()) {
                    EmptyAudioState("No tracks in this collection", onPickAudioFile)
                } else {
                    AudioTrackList(
                        tracks = liveTracks,
                        currentUri = state.currentTrack?.uriString,
                        favorites = state.favorites,
                        playlistId = activePlId,
                        onTrackClick = { t -> onPlayQueue(liveTracks, t.uriString) },
                        onToggleFavorite = onToggleFavorite,
                        onPlayNext = { t ->
                            onPlayNext(t)
                            onShowMessage("Added to Play Next")
                        },
                        onAddToPlaylist = { addToPlaylistTarget = it },
                        onRemoveFromPlaylist = { uri ->
                            if (activePlId != null) onRemoveFromPlaylist(activePlId, uri)
                        },
                        onEditTags = { editTagTarget = it },
                        onShare = { t -> ShareHelper.shareMultipleVideos(context, listOf(t.uriString), t.title) },
                        bottomPaddingDp = bottomPaddingDp
                    )
                }
            }

            !state.hasPermission && state.allTracks.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    GlassContainer(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFD6ECFA)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.MusicNote, null, tint = Color(0xFF1E88E5), modifier = Modifier.size(32.dp))
                            }
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = "Allow Audio Access",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = tokens.textPrimary
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "NX Player scans only audio files (MP3, FLAC, WAV, AAC, M4A, OGG) for your dedicated audiophile music library.",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textSecondary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(16.dp))
                            Button(
                                onClick = onRequestAudioPermission,
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E88E5)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("music_grant_permission")
                            ) {
                                Text("Scan Audio Library", color = Color.White, fontWeight = FontWeight.SemiBold)
                            }
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = onPickAudioFile,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Open Audio File")
                            }
                        }
                    }
                }
            }

            state.isScanning && state.allTracks.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = tokens.accent)
                        Spacer(Modifier.height(10.dp))
                        Text("Scanning audio files…", color = tokens.textSecondary)
                    }
                }
            }

            state.selectedTab == AudioCategoryTab.ALL_SONGS -> {
                if (activeTracks.isEmpty()) {
                    EmptyAudioState("No audio files found on device", onPickAudioFile)
                } else {
                    AudioTrackList(
                        tracks = activeTracks,
                        currentUri = state.currentTrack?.uriString,
                        favorites = state.favorites,
                        onTrackClick = { t -> onPlayQueue(activeTracks, t.uriString) },
                        onToggleFavorite = onToggleFavorite,
                        onPlayNext = { t ->
                            onPlayNext(t)
                            onShowMessage("Added to Play Next")
                        },
                        onAddToPlaylist = { addToPlaylistTarget = it },
                        onEditTags = { editTagTarget = it },
                        onShare = { t -> ShareHelper.shareMultipleVideos(context, listOf(t.uriString), t.title) },
                        bottomPaddingDp = bottomPaddingDp
                    )
                }
            }

            state.selectedTab == AudioCategoryTab.FOLDERS -> {
                val folders = remember(activeTracks) { state.folderGroups() }
                if (folders.isEmpty()) {
                    EmptyAudioState("No music folders found", onPickAudioFile)
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = bottomPaddingDp.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(folders, key = { it.id }) { fg ->
                            GlassContainer(
                                shape = RoundedCornerShape(16.dp),
                                onClick = {
                                    drillTitle = fg.name
                                    drillPlaylistId = null
                                    drillTracks = fg.tracks
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color(0xFFD6ECFA)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Folder, null, tint = Color(0xFF1E88E5), modifier = Modifier.size(22.dp))
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(fg.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = tokens.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${fg.tracks.size} tracks • ${fg.path.substringAfterLast('/')}", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            state.selectedTab == AudioCategoryTab.ALBUMS -> {
                val albums = remember(activeTracks) { state.albumGroups() }
                if (albums.isEmpty()) {
                    EmptyAudioState("No albums found", onPickAudioFile)
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = bottomPaddingDp.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(albums, key = { "${it.id}_${it.title}" }) { album ->
                            GlassContainer(
                                shape = RoundedCornerShape(16.dp),
                                onClick = {
                                    drillTitle = album.title
                                    drillPlaylistId = null
                                    drillTracks = album.tracks
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val sample = album.tracks.firstOrNull()
                                    if (sample != null) {
                                        AudioArtworkThumb(
                                            track = sample,
                                            sizePx = 160,
                                            modifier = Modifier
                                                .size(46.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                        )
                                    } else {
                                        Icon(Icons.Rounded.Album, null, tint = Color(0xFF1E88E5), modifier = Modifier.size(40.dp))
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(album.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = tokens.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${album.artist} • ${album.tracks.size} tracks", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            state.selectedTab == AudioCategoryTab.ARTISTS -> {
                val artists = remember(activeTracks) { state.artistGroups() }
                if (artists.isEmpty()) {
                    EmptyAudioState("No artists found", onPickAudioFile)
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = bottomPaddingDp.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(artists, key = { it.name }) { group ->
                            GlassContainer(
                                shape = RoundedCornerShape(16.dp),
                                onClick = {
                                    drillTitle = group.name
                                    drillPlaylistId = null
                                    drillTracks = group.tracks
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFD6ECFA)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Person, null, tint = Color(0xFF1E88E5), modifier = Modifier.size(22.dp))
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(group.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = tokens.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${group.tracks.size} tracks", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            state.selectedTab == AudioCategoryTab.PLAYLISTS -> {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = bottomPaddingDp.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        GlassContainer(
                            shape = RoundedCornerShape(16.dp),
                            onClick = { showCreatePlaylistDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF1E88E5)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Add, null, tint = Color.White, modifier = Modifier.size(20.dp))
                                }
                                Spacer(Modifier.width(12.dp))
                                Text("Create New Music Playlist", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = tokens.textPrimary)
                            }
                        }
                    }
                    items(state.playlists, key = { it.id }) { pl ->
                        val plTracks = pl.trackUris.mapNotNull { u -> activeTracks.firstOrNull { it.uriString == u } }
                        GlassContainer(
                            shape = RoundedCornerShape(16.dp),
                            onClick = {
                                drillTitle = pl.name
                                drillPlaylistId = pl.id
                                drillTracks = plTracks
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFFE7DEFC)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.PlaylistPlay, null, tint = Color(0xFF6366F1), modifier = Modifier.size(24.dp))
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(pl.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = tokens.textPrimary)
                                    Text("${plTracks.size} tracks", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                                }
                                IconButton(onClick = { onDeletePlaylist(pl.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, "Delete playlist", tint = tokens.textSecondary)
                                }
                            }
                        }
                    }
                }
            }

            state.selectedTab == AudioCategoryTab.FAVORITES -> {
                val favs = remember(activeTracks, state.favorites) { state.favoriteTracks() }
                if (favs.isEmpty()) {
                    EmptyAudioState("Tap the heart icon on any song to save favorites here", onPickAudioFile)
                } else {
                    AudioTrackList(
                        tracks = favs,
                        currentUri = state.currentTrack?.uriString,
                        favorites = state.favorites,
                        onTrackClick = { t -> onPlayQueue(favs, t.uriString) },
                        onToggleFavorite = onToggleFavorite,
                        onPlayNext = { t ->
                            onPlayNext(t)
                            onShowMessage("Added to Play Next")
                        },
                        onAddToPlaylist = { addToPlaylistTarget = it },
                        onEditTags = { editTagTarget = it },
                        onShare = { t -> ShareHelper.shareMultipleVideos(context, listOf(t.uriString), t.title) },
                        bottomPaddingDp = bottomPaddingDp
                    )
                }
            }
        }
    }

    if (showCreatePlaylistDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreatePlaylistDialog = false },
            containerColor = tokens.glassStrongSurface,
            title = { Text("New Audio Playlist", color = tokens.textPrimary) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Playlist name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (name.isNotBlank()) {
                            onCreatePlaylist(name)
                            showCreatePlaylistDialog = false
                        }
                    }
                ) { Text("Create", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePlaylistDialog = false }) { Text("Cancel") }
            }
        )
    }

    val targetForPlaylist = addToPlaylistTarget
    if (targetForPlaylist != null) {
        AlertDialog(
            onDismissRequest = { addToPlaylistTarget = null },
            containerColor = tokens.glassStrongSurface,
            title = { Text("Add to Playlist", color = tokens.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (state.playlists.isEmpty()) {
                        Text("No playlists yet. Create one first.", color = tokens.textSecondary)
                    } else {
                        state.playlists.forEach { pl ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        onAddToPlaylist(pl.id, targetForPlaylist.uriString)
                                        addToPlaylistTarget = null
                                        onShowMessage("Added to ${pl.name}")
                                    }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.QueueMusic, null, tint = tokens.accent)
                                Spacer(Modifier.width(10.dp))
                                Text(pl.name, color = tokens.textPrimary, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    addToPlaylistTarget = null
                    showCreatePlaylistDialog = true
                }) { Text("New Playlist") }
            },
            dismissButton = {
                TextButton(onClick = { addToPlaylistTarget = null }) { Text("Close") }
            }
        )
    }

    val tagTarget = editTagTarget
    if (tagTarget != null) {
        Id3TagEditorDialog(
            track = tagTarget,
            onSave = { title, artist, album, year ->
                onSaveTagOverride(tagTarget.uriString, title, artist, album, year)
                editTagTarget = null
                onShowMessage("Saved ID3 tags")
            },
            onDismiss = { editTagTarget = null }
        )
    }
}

@Composable
private fun AudioTrackList(
    tracks: List<AudioTrack>,
    currentUri: String?,
    favorites: Set<String>,
    playlistId: String? = null,
    onTrackClick: (AudioTrack) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onPlayNext: (AudioTrack) -> Unit,
    onAddToPlaylist: (AudioTrack) -> Unit,
    onRemoveFromPlaylist: ((String) -> Unit)? = null,
    onEditTags: (AudioTrack) -> Unit,
    onShare: (AudioTrack) -> Unit,
    bottomPaddingDp: Int
) {
    val tokens = LocalNxTheme.current
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = bottomPaddingDp.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("audio_track_list")
    ) {
        items(tracks, key = { it.uriString }) { track ->
            val isActive = currentUri == track.uriString
            val isFav = track.uriString in favorites
            var showMenu by remember { mutableStateOf(false) }

            GlassContainer(
                shape = RoundedCornerShape(16.dp),
                accentBorder = isActive,
                onClick = { onTrackClick(track) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 2.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AudioArtworkThumb(
                        track = track,
                        sizePx = 140,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(11.dp))
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (isActive) {
                                if (tokens.isLight) Color(0xFF0284C7) else tokens.accent
                            } else tokens.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(if (tokens.isLight) Color(0xFFD6ECFA) else tokens.accent.copy(alpha = 0.2f))
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = track.extension.ifBlank { "MP3" },
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (tokens.isLight) Color(0xFF0284C7) else tokens.accent
                                )
                            }
                            Text(
                                text = "${track.artist} • ${FormatUtils.formatDuration(track.durationMs)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(onClick = { onToggleFavorite(track.uriString) }) {
                        Icon(
                            imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (isFav) Color(0xFFEC4899) else tokens.textTertiary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Box {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(Icons.Rounded.MoreVert, "Track options", tint = tokens.textSecondary, modifier = Modifier.size(19.dp))
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false },
                            containerColor = tokens.glassStrongSurface
                        ) {
                            DropdownMenuItem(
                                text = { Text("Play Next", color = tokens.textPrimary) },
                                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.PlaylistPlay, null, tint = tokens.accent) },
                                onClick = { showMenu = false; onPlayNext(track) }
                            )
                            DropdownMenuItem(
                                text = { Text("Add to Playlist", color = tokens.textPrimary) },
                                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, null, tint = tokens.accent) },
                                onClick = { showMenu = false; onAddToPlaylist(track) }
                            )
                            DropdownMenuItem(
                                text = { Text("ID3 Tag Info / Edit", color = tokens.textPrimary) },
                                leadingIcon = { Icon(Icons.Rounded.Edit, null, tint = tokens.accent) },
                                onClick = { showMenu = false; onEditTags(track) }
                            )
                            DropdownMenuItem(
                                text = { Text("Share Audio", color = tokens.textPrimary) },
                                leadingIcon = { Icon(Icons.Rounded.Share, null, tint = tokens.accent) },
                                onClick = { showMenu = false; onShare(track) }
                            )
                            if (playlistId != null && onRemoveFromPlaylist != null) {
                                DropdownMenuItem(
                                    text = { Text("Remove from Playlist", color = Color(0xFFEF4444)) },
                                    leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null, tint = Color(0xFFEF4444)) },
                                    onClick = { showMenu = false; onRemoveFromPlaylist(track.uriString) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyAudioState(message: String, onPickAudioFile: () -> Unit) {
    val tokens = LocalNxTheme.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Rounded.FolderOpen, null, tint = tokens.textTertiary, modifier = Modifier.size(44.dp))
            Spacer(Modifier.height(10.dp))
            Text(message, style = MaterialTheme.typography.bodyMedium, color = tokens.textSecondary, textAlign = TextAlign.Center)
            Spacer(Modifier.height(12.dp))
            OutlinedButton(onClick = onPickAudioFile) {
                Text("Open Audio File")
            }
        }
    }
}

@Composable
fun Id3TagEditorDialog(
    track: AudioTrack,
    onSave: (title: String, artist: String, album: String, year: String) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalNxTheme.current
    var title by remember(track.uriString) { mutableStateOf(track.title) }
    var artist by remember(track.uriString) { mutableStateOf(track.artist) }
    var album by remember(track.uriString) { mutableStateOf(track.album) }
    var year by remember(track.uriString) { mutableStateOf(if (track.year > 0) track.year.toString() else "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = tokens.glassStrongSurface,
        title = { Text("ID3 Tag Info / Editor", color = tokens.textPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "${track.formattedSpecBadge()} • ${FormatUtils.formatFileSize(track.sizeBytes)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.accent
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = artist,
                    onValueChange = { artist = it },
                    label = { Text("Artist") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = album,
                    onValueChange = { album = it },
                    label = { Text("Album") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = year,
                    onValueChange = { if (it.length <= 4) year = it.filter(Char::isDigit) },
                    label = { Text("Year") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(title, artist, album, year) }) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
