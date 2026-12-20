package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.MediaScannerRepository
import com.example.data.PreferencesRepository
import com.example.model.AccentColorOption
import com.example.model.AppLanguage
import com.example.model.AppPreferences
import com.example.model.AppThemePreset
import com.example.model.AutoHideDelay
import com.example.model.DecoderMode
import com.example.model.EqPreset
import com.example.model.PlayerLayoutSize
import com.example.model.Playlist
import com.example.model.QuickActionId
import com.example.model.SortOrder
import com.example.model.StorageFilter
import com.example.model.StorageType
import com.example.model.VideoFolder
import com.example.model.VideoItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

data class MainUiState(
    val isScanning: Boolean = false,
    val hasPermission: Boolean = false,
    val storageFilter: StorageFilter = StorageFilter.ALL,
    val searchQuery: String = "",
    val allFolders: List<VideoFolder> = emptyList(),
    val allVideos: List<VideoItem> = emptyList(),
    val externalVideos: List<VideoItem> = emptyList(),
    val preferences: AppPreferences = AppPreferences(),
    val isPrivateUnlocked: Boolean = false,
    val visibleFolders: List<VideoFolder> = emptyList(),
    val privateVideos: List<VideoItem> = emptyList(),
    val privateFolders: List<VideoFolder> = emptyList(),
    val recycleBinVideos: List<VideoItem> = emptyList(),
    val publicVideos: List<VideoItem> = emptyList(),
    val publicFolders: List<VideoFolder> = emptyList(),
    val foldersById: Map<String, VideoFolder> = emptyMap()
) {
    fun findVideoByUri(uri: String): VideoItem? =
        allVideos.firstOrNull { it.uriString == uri }
            ?: externalVideos.firstOrNull { it.uriString == uri }

    fun findFolderById(folderId: String): VideoFolder? =
        (foldersById[folderId] ?: allFolders.firstOrNull { it.id == folderId })?.let { folder ->
            val unlocked = folder.videos.filter {
                it.uriString !in preferences.privateVideoUris &&
                    it.uriString !in preferences.recycleBinUris &&
                    it.uriString !in preferences.permanentlyDeletedUris
            }
            val aliasedName = preferences.folderAliases[folder.id] ?: folder.name
            val mappedVideos = (if (folder.id in preferences.privateFolderIds) folder.videos else unlocked).map { v ->
                val alias = preferences.videoAliases[v.uriString]
                if (alias != null) v.copy(title = alias, displayName = alias) else v
            }
            folder.copy(name = aliasedName, videos = mappedVideos)
        }
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    val preferencesRepo = PreferencesRepository(application)
    val scannerRepo = MediaScannerRepository(application)

    private val _isScanning = MutableStateFlow(false)
    private val _hasPermission = MutableStateFlow(false)
    private val _storageFilter = MutableStateFlow(StorageFilter.ALL)
    private val _searchQuery = MutableStateFlow("")
    private val _folders = MutableStateFlow<List<VideoFolder>>(scannerRepo.getCached()?.folders ?: emptyList())
    private val _videos = MutableStateFlow<List<VideoItem>>(scannerRepo.getCached()?.allVideos ?: emptyList())
    private val _externalVideos = MutableStateFlow<List<VideoItem>>(emptyList())
    private val _isPrivateUnlocked = MutableStateFlow(false)

    val preferences: StateFlow<AppPreferences> = preferencesRepo.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppPreferences())

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    init {
        // Hydrate cached folders immediately on IO so cold start shows folders with 0ms wait
        viewModelScope.launch {
            val cached = runCatching { scannerRepo.loadPersistentCache() }.getOrNull()
            if (cached != null && _folders.value.isEmpty()) {
                _folders.value = cached.folders
                _videos.value = cached.allVideos
            }
        }
        viewModelScope.launch {
            combine(
                combine(_isScanning, _hasPermission, _storageFilter, _searchQuery) { s, p, f, q ->
                    Tuple4(s, p, f, q)
                },
                combine(_folders, _videos, _externalVideos, _isPrivateUnlocked) { fl, v, ext, u ->
                    Tuple4(fl, v, ext, u)
                },
                preferences
            ) { a, b, prefs ->
                val allFolders = b.a.map { folder ->
                    val aliasedName = prefs.folderAliases[folder.id] ?: folder.name
                    val aliasedVideos = folder.videos
                        .filterNot { it.uriString in prefs.permanentlyDeletedUris }
                        .map { v ->
                            val alias = prefs.videoAliases[v.uriString]
                            if (alias != null) v.copy(title = alias, displayName = alias) else v
                        }
                    folder.copy(name = aliasedName, videos = aliasedVideos)
                }
                val allVideos = b.b
                    .filterNot { it.uriString in prefs.permanentlyDeletedUris }
                    .map { v ->
                        val alias = prefs.videoAliases[v.uriString]
                        if (alias != null) v.copy(title = alias, displayName = alias) else v
                    }
                val externalVideos = b.c
                    .filterNot { it.uriString in prefs.permanentlyDeletedUris }
                    .map { v ->
                        val alias = prefs.videoAliases[v.uriString]
                        if (alias != null) v.copy(title = alias, displayName = alias) else v
                    }
                val q = a.d.trim().lowercase()

                val visible = allFolders
                    .mapNotNull { folder ->
                        if (folder.id in prefs.privateFolderIds) return@mapNotNull null
                        if (folder.id in prefs.hiddenFolderIds && !prefs.showHiddenFolders) return@mapNotNull null
                        when (a.c) {
                            StorageFilter.ALL -> Unit
                            StorageFilter.INTERNAL -> if (folder.storageType != StorageType.INTERNAL) return@mapNotNull null
                            StorageFilter.SD_CARD -> if (folder.storageType != StorageType.SD_CARD) return@mapNotNull null
                        }
                        val unlockedVideos = folder.videos.filter {
                            it.uriString !in prefs.privateVideoUris &&
                                it.uriString !in prefs.recycleBinUris &&
                                it.uriString !in prefs.permanentlyDeletedUris
                        }
                        if (unlockedVideos.isEmpty()) return@mapNotNull null
                        if (q.isNotBlank()) {
                            val folderMatch = folder.name.lowercase().contains(q)
                            val matchingVideos = unlockedVideos.filter {
                                it.title.lowercase().contains(q) || it.displayName.lowercase().contains(q)
                            }
                            if (!folderMatch && matchingVideos.isEmpty()) return@mapNotNull null
                            folder.copy(videos = if (folderMatch) unlockedVideos else matchingVideos)
                        } else {
                            folder.copy(videos = unlockedVideos)
                        }
                    }
                    .let { list ->
                        when (prefs.sortOrder) {
                            SortOrder.NAME -> list.sortedBy { it.name.lowercase() }
                            SortOrder.DATE -> list.sortedByDescending { it.latestDateSec }
                            SortOrder.SIZE -> list.sortedByDescending { it.totalSizeBytes }
                            SortOrder.DURATION -> list.sortedByDescending { it.videos.sumOf { v -> v.durationMs } }
                        }
                    }

                val combinedVideos = (allVideos + externalVideos).distinctBy { it.uriString }
                val privateVids = allVideos.filter {
                    it.uriString in prefs.privateVideoUris || it.folderId in prefs.privateFolderIds
                }
                val privateFlds = allFolders.filter { it.id in prefs.privateFolderIds }
                val binVids = combinedVideos.filter { it.uriString in prefs.recycleBinUris }
                val pubVids = combinedVideos.filter {
                    it.uriString !in prefs.privateVideoUris &&
                        it.folderId !in prefs.privateFolderIds &&
                        it.uriString !in prefs.recycleBinUris
                }

                val pubFlds = allFolders.filter { it.id !in prefs.privateFolderIds }
                val foldersMap = allFolders.associateBy { it.id }

                MainUiState(
                    isScanning = a.a,
                    hasPermission = a.b,
                    storageFilter = a.c,
                    searchQuery = a.d,
                    allFolders = allFolders,
                    allVideos = allVideos,
                    externalVideos = externalVideos,
                    isPrivateUnlocked = b.d,
                    preferences = prefs,
                    visibleFolders = visible,
                    privateVideos = privateVids,
                    privateFolders = privateFlds,
                    recycleBinVideos = binVids,
                    publicVideos = pubVids,
                    publicFolders = pubFlds,
                    foldersById = foldersMap
                )
            }
                .flowOn(Dispatchers.Default)
                .collect { _uiState.value = it }
        }
    }

    private data class Tuple4<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

    fun onPermissionUpdated(granted: Boolean) {
        val changed = _hasPermission.value != granted
        _hasPermission.value = granted
        if (granted && (changed || _folders.value.isEmpty())) {
            scanStorage(forceRefresh = true)
        }
    }

    fun scanStorage(forceRefresh: Boolean = true) {
        if (!_hasPermission.value) return
        if (forceRefresh) com.example.util.VideoThumbnailCache.clearFailed()
        viewModelScope.launch {
            _isScanning.value = true
            runCatching {
                val result = scannerRepo.scanDeviceVideos(forceRefresh = forceRefresh)
                _folders.value = result.folders
                _videos.value = result.allVideos
            }
            _isScanning.value = false
        }
    }

    suspend fun resolvePickedUri(uri: Uri): VideoItem {
        val item = runCatching { scannerRepo.resolveSingleUri(uri) }.getOrElse {
            VideoItem(
                id = uri.toString().hashCode().toLong(),
                uriString = uri.toString(),
                title = uri.lastPathSegment?.substringBeforeLast('.') ?: "Video",
                displayName = uri.lastPathSegment ?: "Video",
                folderId = "external_pick",
                folderName = "Opened Files",
                path = uri.path ?: "",
                durationMs = 0L,
                sizeBytes = 0L,
                width = 0,
                height = 0,
                dateAddedSec = System.currentTimeMillis() / 1000L,
                mimeType = "video/*",
                storageType = StorageType.INTERNAL
            )
        }
        _externalVideos.value = (_externalVideos.value + item).distinctBy { it.uriString }
        return item
    }

    fun setStorageFilter(filter: StorageFilter) {
        _storageFilter.value = filter
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    // Preferences setters
    fun setThemePreset(preset: AppThemePreset) = viewModelScope.launch {
        preferencesRepo.updateTheme(preset)
    }

    fun setAccentColor(accent: AccentColorOption) = viewModelScope.launch {
        preferencesRepo.updateAccent(accent)
    }

    fun setLanguage(language: AppLanguage) = viewModelScope.launch {
        preferencesRepo.updateLanguage(language)
    }

    fun setShowVideoCounts(show: Boolean) = viewModelScope.launch {
        preferencesRepo.setShowVideoCounts(show)
    }

    fun setShowFolderSize(show: Boolean) = viewModelScope.launch {
        preferencesRepo.setShowFolderSize(show)
    }

    fun setShowFolderDate(show: Boolean) = viewModelScope.launch {
        preferencesRepo.setShowFolderDate(show)
    }

    fun setShowStorageBadges(show: Boolean) = viewModelScope.launch {
        preferencesRepo.setShowStorageBadges(show)
    }

    fun setShowVideoThumbnails(show: Boolean) = viewModelScope.launch {
        preferencesRepo.setShowVideoThumbnails(show)
    }

    fun setShowHiddenFolders(show: Boolean) = viewModelScope.launch {
        preferencesRepo.setShowHiddenFolders(show)
    }

    fun setGridView(grid: Boolean) = viewModelScope.launch {
        preferencesRepo.setGridView(grid)
    }

    fun setFolderCardSize(size: com.example.model.FolderCardSize) = viewModelScope.launch {
        preferencesRepo.setFolderCardSize(size)
    }

    fun setFolderIconTheme(theme: com.example.model.FolderIconTheme) = viewModelScope.launch {
        preferencesRepo.setFolderIconTheme(theme)
    }

    fun setFolderIconShape(shape: com.example.model.FolderIconShape) = viewModelScope.launch {
        preferencesRepo.setFolderIconShape(shape)
    }

    fun setApplyFolderIconToAll(applyAll: Boolean) = viewModelScope.launch {
        preferencesRepo.setApplyFolderIconToAll(applyAll)
    }

    fun applyFolderIconToAllFolders(
        theme: com.example.model.FolderIconTheme,
        shape: com.example.model.FolderIconShape
    ) = viewModelScope.launch {
        preferencesRepo.applyFolderIconToAllFolders(theme, shape)
    }

    fun setCustomFolderIcon(folderId: String, config: com.example.model.FolderIconConfig?) = viewModelScope.launch {
        preferencesRepo.setCustomFolderIcon(folderId, config)
    }

    fun setSortOrder(order: SortOrder) = viewModelScope.launch {
        preferencesRepo.setSortOrder(order)
    }

    fun toggleHiddenFolder(folderId: String) = viewModelScope.launch {
        preferencesRepo.toggleHiddenFolder(folderId)
    }

    fun setPopupPlayEnabled(enabled: Boolean) = viewModelScope.launch {
        preferencesRepo.setPopupPlayEnabled(enabled)
    }

    fun moveToRecycleBin(videoUri: String) = viewModelScope.launch {
        preferencesRepo.moveToRecycleBin(videoUri)
    }

    fun moveFolderToRecycleBin(folder: VideoFolder) = viewModelScope.launch {
        preferencesRepo.moveVideosToRecycleBin(folder.videos.map { it.uriString })
    }

    fun restoreFromRecycleBin(videoUri: String) = viewModelScope.launch {
        preferencesRepo.restoreFromRecycleBin(videoUri)
    }

    fun permanentlyDeleteFromRecycleBin(videoUri: String) = viewModelScope.launch(Dispatchers.IO) {
        // Attempt OS-level deletion when scoped storage permits; always persist local removal
        runCatching {
            val ctx = getApplication<Application>()
            ctx.contentResolver.delete(Uri.parse(videoUri), null, null)
        }
        preferencesRepo.permanentlyDeleteVideo(videoUri)
    }

    fun renameFolder(folderId: String, newName: String) = viewModelScope.launch {
        val trimmed = newName.trim()
        if (trimmed.isNotBlank()) {
            preferencesRepo.renameFolder(folderId, trimmed)
        }
    }

    fun renameVideo(videoUri: String, newTitle: String) = viewModelScope.launch(Dispatchers.IO) {
        val trimmed = newTitle.trim()
        if (trimmed.isBlank()) return@launch
        // Attempt MediaStore DISPLAY_NAME update where permitted
        runCatching {
            val ctx = getApplication<Application>()
            val values = android.content.ContentValues().apply {
                put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, trimmed)
            }
            ctx.contentResolver.update(Uri.parse(videoUri), values, null, null)
        }
        preferencesRepo.renameVideo(videoUri, trimmed)
    }

    fun addLocalNetworkUrl(url: String) = viewModelScope.launch {
        val trimmed = url.trim()
        if (trimmed.isNotBlank()) preferencesRepo.addLocalNetworkUrl(trimmed)
    }

    fun removeLocalNetworkUrl(url: String) = viewModelScope.launch {
        preferencesRepo.removeLocalNetworkUrl(url)
    }

    // Player layout customization
    fun setLayoutSize(size: PlayerLayoutSize) = viewModelScope.launch {
        preferencesRepo.setLayoutSize(size)
    }

    fun toggleQuickActionVisibility(action: QuickActionId) = viewModelScope.launch {
        preferencesRepo.toggleQuickActionVisibility(action)
    }

    fun moveQuickAction(action: QuickActionId, delta: Int) = viewModelScope.launch {
        val list = preferences.value.quickActionOrder.toMutableList()
        val idx = list.indexOf(action)
        val target = idx + delta
        if (idx >= 0 && target in list.indices) {
            list.removeAt(idx)
            list.add(target, action)
            preferencesRepo.setQuickActionOrder(list)
        }
    }

    fun setShowSkipButtons(show: Boolean) = viewModelScope.launch {
        preferencesRepo.setShowSkipButtons(show)
    }

    fun setShowAudioOnlyButton(show: Boolean) = viewModelScope.launch {
        preferencesRepo.setShowAudioOnlyButton(show)
    }

    fun setShowLockShortcut(show: Boolean) = viewModelScope.launch {
        preferencesRepo.setShowLockShortcut(show)
    }

    fun setShowShortcutsBar(show: Boolean) = viewModelScope.launch {
        preferencesRepo.setShowShortcutsBar(show)
    }

    fun toggleFavoriteVideo(videoUri: String) = viewModelScope.launch {
        preferencesRepo.toggleFavoriteVideo(videoUri)
    }

    fun addBookmark(videoUri: String, timestampMs: Long) = viewModelScope.launch {
        preferencesRepo.addBookmark(videoUri, timestampMs)
    }

    fun removeBookmark(videoUri: String, timestampMs: Long) = viewModelScope.launch {
        preferencesRepo.removeBookmark(videoUri, timestampMs)
    }

    fun setAutoHideDelay(delay: AutoHideDelay) = viewModelScope.launch {
        preferencesRepo.setAutoHideDelay(delay)
    }

    fun resetPlayerLayout() = viewModelScope.launch {
        preferencesRepo.resetPlayerLayoutDefaults()
    }

    // Equalizer & playback defaults
    fun setDecoderMode(mode: DecoderMode) = viewModelScope.launch {
        preferencesRepo.setDecoderMode(mode)
    }

    fun setBgPlayEnabled(enabled: Boolean) = viewModelScope.launch {
        preferencesRepo.setBgPlayEnabled(enabled)
    }

    fun updateEqualizer(
        enabled: Boolean? = null,
        preset: EqPreset? = null,
        bands: List<Float>? = null,
        bassBoost: Int? = null,
        loudnessGain: Int? = null
    ) = viewModelScope.launch {
        preferencesRepo.updateEqualizer(enabled, preset, bands, bassBoost, loudnessGain)
    }

    // Playlists
    fun createPlaylist(name: String) = viewModelScope.launch {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return@launch
        val newPl = Playlist(
            id = UUID.randomUUID().toString(),
            name = trimmed,
            videoUris = emptyList()
        )
        preferencesRepo.savePlaylists(preferences.value.playlists + newPl)
    }

    fun deletePlaylist(playlistId: String) = viewModelScope.launch {
        preferencesRepo.savePlaylists(preferences.value.playlists.filterNot { it.id == playlistId })
    }

    fun renamePlaylist(playlistId: String, newName: String) = viewModelScope.launch {
        val trimmed = newName.trim()
        if (trimmed.isBlank()) return@launch
        val updated = preferences.value.playlists.map { pl ->
            if (pl.id == playlistId) pl.copy(name = trimmed) else pl
        }
        preferencesRepo.savePlaylists(updated)
    }

    fun addVideoToPlaylist(playlistId: String, videoUri: String) = viewModelScope.launch {
        val updated = preferences.value.playlists.map { pl ->
            if (pl.id == playlistId && videoUri !in pl.videoUris) {
                pl.copy(videoUris = pl.videoUris + videoUri)
            } else pl
        }
        preferencesRepo.savePlaylists(updated)
    }

    fun removeVideoFromPlaylist(playlistId: String, videoUri: String) = viewModelScope.launch {
        val updated = preferences.value.playlists.map { pl ->
            if (pl.id == playlistId) pl.copy(videoUris = pl.videoUris - videoUri) else pl
        }
        preferencesRepo.savePlaylists(updated)
    }

    // Private Folder
    fun setPrivatePin(pin: String) = viewModelScope.launch {
        preferencesRepo.setPrivatePin(pin)
        _isPrivateUnlocked.value = true
    }

    fun clearPrivatePin() = viewModelScope.launch {
        preferencesRepo.setPrivatePin(null)
        _isPrivateUnlocked.value = false
    }

    fun unlockPrivateWithPin(pin: String): Boolean {
        val ok = preferencesRepo.verifyPin(pin, preferences.value.privatePinHash)
        if (ok) _isPrivateUnlocked.value = true
        return ok
    }

    fun unlockPrivateWithBiometric() {
        _isPrivateUnlocked.value = true
    }

    fun lockPrivateFolder() {
        _isPrivateUnlocked.value = false
    }

    fun togglePrivateFolder(folderId: String) = viewModelScope.launch {
        preferencesRepo.togglePrivateFolder(folderId)
    }

    fun togglePrivateVideo(videoUri: String) = viewModelScope.launch {
        preferencesRepo.togglePrivateVideo(videoUri)
    }

    fun lockPrivateItems(folderIds: Set<String>, videoUris: Set<String>) = viewModelScope.launch {
        preferencesRepo.lockPrivateItems(folderIds, videoUris)
    }
}
