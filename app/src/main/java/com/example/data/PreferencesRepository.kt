package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AccentColorOption
import com.example.model.AppLanguage
import com.example.model.AppPreferences
import com.example.model.AppThemePreset
import com.example.model.AutoHideDelay
import com.example.model.DecoderMode
import com.example.model.EqPreset
import com.example.model.FolderCardSize
import com.example.model.FolderIconConfig
import com.example.model.FolderIconShape
import com.example.model.FolderIconTheme
import com.example.model.PlayerLayoutSize
import com.example.model.Playlist
import com.example.model.QuickActionId
import com.example.model.SortOrder
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.security.MessageDigest

private val Context.nxDataStore: DataStore<Preferences> by preferencesDataStore(name = "nx_player_prefs")

class PreferencesRepository(private val context: Context) {

    private val vaultPrefs by lazy {
        context.getSharedPreferences("nx_private_vault", Context.MODE_PRIVATE)
    }

    private object Keys {
        val THEME_PRESET = stringPreferencesKey("theme_preset")
        val ACCENT_COLOR = stringPreferencesKey("accent_color")
        val LANGUAGE = stringPreferencesKey("language")
        val SHOW_VIDEO_COUNTS = booleanPreferencesKey("show_video_counts")
        val SHOW_FOLDER_SIZE = booleanPreferencesKey("show_folder_size")
        val SHOW_FOLDER_DATE = booleanPreferencesKey("show_folder_date")
        val SHOW_STORAGE_BADGES = booleanPreferencesKey("show_storage_badges")
        val SHOW_VIDEO_THUMBNAILS = booleanPreferencesKey("show_video_thumbnails")
        val SHOW_HIDDEN_FOLDERS = booleanPreferencesKey("show_hidden_folders")
        val IS_GRID_VIEW = booleanPreferencesKey("is_grid_view")
        val FOLDER_CARD_SIZE = stringPreferencesKey("folder_card_size")
        val FOLDER_ICON_THEME = stringPreferencesKey("folder_icon_theme")
        val FOLDER_ICON_SHAPE = stringPreferencesKey("folder_icon_shape")
        val APPLY_FOLDER_ICON_TO_ALL = booleanPreferencesKey("apply_folder_icon_to_all")
        val CUSTOM_FOLDER_ICONS_JSON = stringPreferencesKey("custom_folder_icons_json")
        val SORT_ORDER = stringPreferencesKey("sort_order")
        val HIDDEN_FOLDERS = stringSetPreferencesKey("hidden_folders")
        val POPUP_PLAY_ENABLED = booleanPreferencesKey("popup_play_enabled")
        val RECYCLE_BIN_URIS = stringSetPreferencesKey("recycle_bin_uris")
        val PERMANENTLY_DELETED_URIS = stringSetPreferencesKey("permanently_deleted_uris")
        val FOLDER_ALIASES_JSON = stringPreferencesKey("folder_aliases_json")
        val VIDEO_ALIASES_JSON = stringPreferencesKey("video_aliases_json")
        val LOCAL_NETWORK_URLS = stringPreferencesKey("local_network_urls")

        val LAYOUT_SIZE = stringPreferencesKey("layout_size")
        val QUICK_ACTION_ORDER = stringPreferencesKey("quick_action_order")
        val HIDDEN_QUICK_ACTIONS = stringSetPreferencesKey("hidden_quick_actions")
        val SHOW_SKIP_BUTTONS = booleanPreferencesKey("show_skip_buttons")
        val SHOW_AUDIO_ONLY_BUTTON = booleanPreferencesKey("show_audio_only_button")
        val SHOW_LOCK_SHORTCUT = booleanPreferencesKey("show_lock_shortcut")
        val SHOW_SHORTCUTS_BAR = booleanPreferencesKey("show_shortcuts_bar")
        val AUTO_HIDE_DELAY = stringPreferencesKey("auto_hide_delay")

        val PLAYBACK_SPEED = floatPreferencesKey("playback_speed")
        val LOOP_ENABLED = booleanPreferencesKey("loop_enabled")
        val SHUFFLE_ENABLED = booleanPreferencesKey("shuffle_enabled")
        val NIGHT_MODE_ENABLED = booleanPreferencesKey("night_mode_enabled")
        val NIGHT_MODE_INTENSITY = floatPreferencesKey("night_mode_intensity")
        val BG_PLAY_ENABLED = booleanPreferencesKey("bg_play_enabled")
        val DECODER_MODE = stringPreferencesKey("decoder_mode")

        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val EQ_PRESET = stringPreferencesKey("eq_preset")
        val EQ_BANDS = stringPreferencesKey("eq_bands")
        val BASS_BOOST = intPreferencesKey("bass_boost")
        val LOUDNESS_GAIN = intPreferencesKey("loudness_gain")
        val VIRTUALIZER_STRENGTH = intPreferencesKey("virtualizer_strength")

        val PRIVATE_PIN_HASH = stringPreferencesKey("private_pin_hash")
        val PRIVATE_FOLDERS = stringSetPreferencesKey("private_folders")
        val PRIVATE_VIDEOS = stringSetPreferencesKey("private_videos")

        val FAVORITE_VIDEOS = stringSetPreferencesKey("favorite_videos")
        val BOOKMARKS_JSON = stringPreferencesKey("bookmarks_json")
        val PLAYLISTS_JSON = stringPreferencesKey("playlists_json")
        val RESUME_POSITIONS_JSON = stringPreferencesKey("resume_positions_json")
    }

    val preferencesFlow: Flow<AppPreferences> = context.nxDataStore.data
        .catch { e ->
            if (e is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw e
        }
        .map { prefs ->
            val savedOrder = prefs[Keys.QUICK_ACTION_ORDER]
                ?.split(",")
                ?.mapNotNull { QuickActionId.fromId(it) }
                ?: emptyList()
            val fullOrder = buildList {
                savedOrder.forEach { if (it !in this) add(it) }
                QuickActionId.defaultOrder.forEach { if (it !in this) add(it) }
            }

            val hiddenActions = prefs[Keys.HIDDEN_QUICK_ACTIONS]
                ?.mapNotNull { QuickActionId.fromId(it) }
                ?.toSet()
                ?: emptySet()

            val eqBands = prefs[Keys.EQ_BANDS]
                ?.split(",")
                ?.mapNotNull { it.toFloatOrNull() }
                ?.takeIf { it.size == 5 }
                ?: listOf(0f, 0f, 0f, 0f, 0f)

            AppPreferences(
                themePreset = AppThemePreset.fromId(prefs[Keys.THEME_PRESET]),
                accentColor = AccentColorOption.fromId(prefs[Keys.ACCENT_COLOR]),
                language = AppLanguage.fromCode(prefs[Keys.LANGUAGE]),
                showVideoCounts = prefs[Keys.SHOW_VIDEO_COUNTS] ?: true,
                showFolderSize = prefs[Keys.SHOW_FOLDER_SIZE] ?: true,
                showFolderDate = prefs[Keys.SHOW_FOLDER_DATE] ?: true,
                showStorageBadges = prefs[Keys.SHOW_STORAGE_BADGES] ?: true,
                showVideoThumbnails = prefs[Keys.SHOW_VIDEO_THUMBNAILS] ?: true,
                showHiddenFolders = prefs[Keys.SHOW_HIDDEN_FOLDERS] ?: false,
                isGridView = prefs[Keys.IS_GRID_VIEW] ?: false,
                folderCardSize = FolderCardSize.fromId(prefs[Keys.FOLDER_CARD_SIZE]),
                folderIconTheme = FolderIconTheme.fromId(prefs[Keys.FOLDER_ICON_THEME]),
                folderIconShape = FolderIconShape.fromId(prefs[Keys.FOLDER_ICON_SHAPE]),
                applyFolderIconToAll = prefs[Keys.APPLY_FOLDER_ICON_TO_ALL] ?: false,
                customFolderIcons = decodeFolderIcons(prefs[Keys.CUSTOM_FOLDER_ICONS_JSON]),
                sortOrder = SortOrder.fromId(prefs[Keys.SORT_ORDER]),
                hiddenFolderIds = prefs[Keys.HIDDEN_FOLDERS] ?: emptySet(),
                popupPlayEnabled = prefs[Keys.POPUP_PLAY_ENABLED] ?: true,
                recycleBinUris = prefs[Keys.RECYCLE_BIN_URIS] ?: emptySet(),
                permanentlyDeletedUris = prefs[Keys.PERMANENTLY_DELETED_URIS] ?: emptySet(),
                folderAliases = decodeStringMap(prefs[Keys.FOLDER_ALIASES_JSON]),
                videoAliases = decodeStringMap(prefs[Keys.VIDEO_ALIASES_JSON]),
                localNetworkUrls = decodeStringList(prefs[Keys.LOCAL_NETWORK_URLS]),
                layoutSize = PlayerLayoutSize.fromId(prefs[Keys.LAYOUT_SIZE]),
                quickActionOrder = fullOrder,
                hiddenQuickActions = hiddenActions,
                showSkipButtons = prefs[Keys.SHOW_SKIP_BUTTONS] ?: true,
                showAudioOnlyButton = prefs[Keys.SHOW_AUDIO_ONLY_BUTTON] ?: true,
                showLockShortcut = prefs[Keys.SHOW_LOCK_SHORTCUT] ?: true,
                showShortcutsBar = prefs[Keys.SHOW_SHORTCUTS_BAR] ?: true,
                autoHideDelay = AutoHideDelay.fromId(prefs[Keys.AUTO_HIDE_DELAY]),
                playbackSpeed = prefs[Keys.PLAYBACK_SPEED] ?: 1.0f,
                loopEnabled = prefs[Keys.LOOP_ENABLED] ?: false,
                shuffleEnabled = prefs[Keys.SHUFFLE_ENABLED] ?: false,
                nightModeEnabled = prefs[Keys.NIGHT_MODE_ENABLED] ?: false,
                nightModeIntensity = prefs[Keys.NIGHT_MODE_INTENSITY] ?: 0.45f,
                bgPlayEnabled = prefs[Keys.BG_PLAY_ENABLED] ?: true,
                decoderMode = DecoderMode.fromId(prefs[Keys.DECODER_MODE]),
                eqEnabled = prefs[Keys.EQ_ENABLED] ?: false,
                eqPreset = EqPreset.fromId(prefs[Keys.EQ_PRESET]),
                eqBands = eqBands,
                bassBoostStrength = prefs[Keys.BASS_BOOST] ?: 0,
                loudnessGainMb = prefs[Keys.LOUDNESS_GAIN] ?: 0,
                virtualizerStrength = prefs[Keys.VIRTUALIZER_STRENGTH] ?: 0,
                privatePinHash = prefs[Keys.PRIVATE_PIN_HASH]
                    ?: runCatching { vaultPrefs.getString("pin_hash", null) }.getOrNull(),
                privateFolderIds = prefs[Keys.PRIVATE_FOLDERS]
                    ?: runCatching { vaultPrefs.getStringSet("locked_folders", emptySet())?.toSet() }.getOrNull()
                    ?: emptySet(),
                privateVideoUris = prefs[Keys.PRIVATE_VIDEOS]
                    ?: runCatching { vaultPrefs.getStringSet("locked_videos", emptySet())?.toSet() }.getOrNull()
                    ?: emptySet(),
                favoriteVideoUris = prefs[Keys.FAVORITE_VIDEOS] ?: emptySet(),
                bookmarks = decodeBookmarks(prefs[Keys.BOOKMARKS_JSON]),
                playlists = decodePlaylists(prefs[Keys.PLAYLISTS_JSON]),
                resumePositions = decodePositions(prefs[Keys.RESUME_POSITIONS_JSON])
            )
        }

    suspend fun updateTheme(preset: AppThemePreset) {
        context.nxDataStore.edit { it[Keys.THEME_PRESET] = preset.id }
    }

    suspend fun updateAccent(accent: AccentColorOption) {
        context.nxDataStore.edit { it[Keys.ACCENT_COLOR] = accent.id }
    }

    suspend fun updateLanguage(language: AppLanguage) {
        context.nxDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setShowVideoCounts(show: Boolean) {
        context.nxDataStore.edit { it[Keys.SHOW_VIDEO_COUNTS] = show }
    }

    suspend fun setShowFolderSize(show: Boolean) {
        context.nxDataStore.edit { it[Keys.SHOW_FOLDER_SIZE] = show }
    }

    suspend fun setShowFolderDate(show: Boolean) {
        context.nxDataStore.edit { it[Keys.SHOW_FOLDER_DATE] = show }
    }

    suspend fun setShowStorageBadges(show: Boolean) {
        context.nxDataStore.edit { it[Keys.SHOW_STORAGE_BADGES] = show }
    }

    suspend fun setShowVideoThumbnails(show: Boolean) {
        context.nxDataStore.edit { it[Keys.SHOW_VIDEO_THUMBNAILS] = show }
    }

    suspend fun setShowHiddenFolders(show: Boolean) {
        context.nxDataStore.edit { it[Keys.SHOW_HIDDEN_FOLDERS] = show }
    }

    suspend fun setGridView(grid: Boolean) {
        context.nxDataStore.edit { it[Keys.IS_GRID_VIEW] = grid }
    }

    suspend fun setFolderCardSize(size: FolderCardSize) {
        context.nxDataStore.edit { it[Keys.FOLDER_CARD_SIZE] = size.id }
    }

    suspend fun setFolderIconTheme(theme: FolderIconTheme) {
        context.nxDataStore.edit { it[Keys.FOLDER_ICON_THEME] = theme.id }
    }

    suspend fun setFolderIconShape(shape: FolderIconShape) {
        context.nxDataStore.edit { it[Keys.FOLDER_ICON_SHAPE] = shape.id }
    }

    suspend fun setApplyFolderIconToAll(applyAll: Boolean) {
        context.nxDataStore.edit { it[Keys.APPLY_FOLDER_ICON_TO_ALL] = applyAll }
    }

    suspend fun applyFolderIconToAllFolders(theme: FolderIconTheme, shape: FolderIconShape) {
        context.nxDataStore.edit { prefs ->
            prefs[Keys.FOLDER_ICON_THEME] = theme.id
            prefs[Keys.FOLDER_ICON_SHAPE] = shape.id
            prefs[Keys.APPLY_FOLDER_ICON_TO_ALL] = true
        }
    }

    suspend fun setCustomFolderIcon(folderId: String, config: FolderIconConfig?) {
        context.nxDataStore.edit { prefs ->
            val current = decodeFolderIcons(prefs[Keys.CUSTOM_FOLDER_ICONS_JSON]).toMutableMap()
            if (config == null) current.remove(folderId) else current[folderId] = config
            prefs[Keys.CUSTOM_FOLDER_ICONS_JSON] = encodeFolderIcons(current)
        }
    }

    suspend fun setSortOrder(order: SortOrder) {
        context.nxDataStore.edit { it[Keys.SORT_ORDER] = order.id }
    }

    suspend fun toggleHiddenFolder(folderId: String) {
        context.nxDataStore.edit { prefs ->
            val current = prefs[Keys.HIDDEN_FOLDERS]?.toMutableSet() ?: mutableSetOf()
            if (!current.add(folderId)) current.remove(folderId)
            prefs[Keys.HIDDEN_FOLDERS] = current
        }
    }

    suspend fun setPopupPlayEnabled(enabled: Boolean) {
        context.nxDataStore.edit { it[Keys.POPUP_PLAY_ENABLED] = enabled }
    }

    suspend fun moveToRecycleBin(videoUri: String) {
        context.nxDataStore.edit { prefs ->
            val current = prefs[Keys.RECYCLE_BIN_URIS]?.toMutableSet() ?: mutableSetOf()
            current.add(videoUri)
            prefs[Keys.RECYCLE_BIN_URIS] = current
        }
    }

    suspend fun restoreFromRecycleBin(videoUri: String) {
        context.nxDataStore.edit { prefs ->
            val current = prefs[Keys.RECYCLE_BIN_URIS]?.toMutableSet() ?: mutableSetOf()
            current.remove(videoUri)
            prefs[Keys.RECYCLE_BIN_URIS] = current
        }
    }

    suspend fun moveVideosToRecycleBin(videoUris: Collection<String>) {
        if (videoUris.isEmpty()) return
        context.nxDataStore.edit { prefs ->
            val current = prefs[Keys.RECYCLE_BIN_URIS]?.toMutableSet() ?: mutableSetOf()
            current.addAll(videoUris)
            prefs[Keys.RECYCLE_BIN_URIS] = current
        }
    }

    suspend fun permanentlyDeleteVideo(videoUri: String) {
        context.nxDataStore.edit { prefs ->
            val bin = prefs[Keys.RECYCLE_BIN_URIS]?.toMutableSet() ?: mutableSetOf()
            bin.remove(videoUri)
            prefs[Keys.RECYCLE_BIN_URIS] = bin

            val deleted = prefs[Keys.PERMANENTLY_DELETED_URIS]?.toMutableSet() ?: mutableSetOf()
            deleted.add(videoUri)
            prefs[Keys.PERMANENTLY_DELETED_URIS] = deleted

            val favs = prefs[Keys.FAVORITE_VIDEOS]?.toMutableSet() ?: mutableSetOf()
            favs.remove(videoUri)
            prefs[Keys.FAVORITE_VIDEOS] = favs

            val priv = prefs[Keys.PRIVATE_VIDEOS]?.toMutableSet() ?: mutableSetOf()
            priv.remove(videoUri)
            prefs[Keys.PRIVATE_VIDEOS] = priv

            val bookmarks = decodeBookmarks(prefs[Keys.BOOKMARKS_JSON]).toMutableMap()
            bookmarks.remove(videoUri)
            prefs[Keys.BOOKMARKS_JSON] = encodeBookmarks(bookmarks)

            val playlists = decodePlaylists(prefs[Keys.PLAYLISTS_JSON]).map {
                it.copy(videoUris = it.videoUris.filterNot { u -> u == videoUri })
            }
            prefs[Keys.PLAYLISTS_JSON] = encodePlaylists(playlists)
        }
    }

    suspend fun renameFolder(folderId: String, newName: String) {
        context.nxDataStore.edit { prefs ->
            val map = decodeStringMap(prefs[Keys.FOLDER_ALIASES_JSON]).toMutableMap()
            if (newName.isBlank()) map.remove(folderId) else map[folderId] = newName.trim()
            prefs[Keys.FOLDER_ALIASES_JSON] = encodeStringMap(map)
        }
    }

    suspend fun renameVideo(videoUri: String, newTitle: String) {
        context.nxDataStore.edit { prefs ->
            val map = decodeStringMap(prefs[Keys.VIDEO_ALIASES_JSON]).toMutableMap()
            if (newTitle.isBlank()) map.remove(videoUri) else map[videoUri] = newTitle.trim()
            prefs[Keys.VIDEO_ALIASES_JSON] = encodeStringMap(map)
        }
    }

    suspend fun addLocalNetworkUrl(url: String) {
        context.nxDataStore.edit { prefs ->
            val list = decodeStringList(prefs[Keys.LOCAL_NETWORK_URLS]).toMutableList()
            if (url !in list) list.add(0, url)
            prefs[Keys.LOCAL_NETWORK_URLS] = encodeStringList(list.take(30))
        }
    }

    suspend fun removeLocalNetworkUrl(url: String) {
        context.nxDataStore.edit { prefs ->
            val list = decodeStringList(prefs[Keys.LOCAL_NETWORK_URLS]).filterNot { it == url }
            prefs[Keys.LOCAL_NETWORK_URLS] = encodeStringList(list)
        }
    }

    suspend fun setLayoutSize(size: PlayerLayoutSize) {
        context.nxDataStore.edit { it[Keys.LAYOUT_SIZE] = size.id }
    }

    suspend fun setQuickActionOrder(order: List<QuickActionId>) {
        context.nxDataStore.edit { prefs ->
            prefs[Keys.QUICK_ACTION_ORDER] = order.joinToString(",") { it.id }
        }
    }

    suspend fun toggleQuickActionVisibility(action: QuickActionId) {
        context.nxDataStore.edit { prefs ->
            val hidden = prefs[Keys.HIDDEN_QUICK_ACTIONS]?.toMutableSet() ?: mutableSetOf()
            if (!hidden.add(action.id)) hidden.remove(action.id)
            prefs[Keys.HIDDEN_QUICK_ACTIONS] = hidden
        }
    }

    suspend fun setShowSkipButtons(show: Boolean) {
        context.nxDataStore.edit { it[Keys.SHOW_SKIP_BUTTONS] = show }
    }

    suspend fun setShowAudioOnlyButton(show: Boolean) {
        context.nxDataStore.edit { it[Keys.SHOW_AUDIO_ONLY_BUTTON] = show }
    }

    suspend fun setShowLockShortcut(show: Boolean) {
        context.nxDataStore.edit { it[Keys.SHOW_LOCK_SHORTCUT] = show }
    }

    suspend fun setShowShortcutsBar(show: Boolean) {
        context.nxDataStore.edit { it[Keys.SHOW_SHORTCUTS_BAR] = show }
    }

    suspend fun setAutoHideDelay(delay: AutoHideDelay) {
        context.nxDataStore.edit { it[Keys.AUTO_HIDE_DELAY] = delay.id }
    }

    suspend fun resetPlayerLayoutDefaults() {
        context.nxDataStore.edit { prefs ->
            prefs[Keys.LAYOUT_SIZE] = PlayerLayoutSize.COMPACT.id
            prefs[Keys.QUICK_ACTION_ORDER] = QuickActionId.defaultOrder.joinToString(",") { it.id }
            prefs[Keys.HIDDEN_QUICK_ACTIONS] = emptySet()
            prefs[Keys.SHOW_SKIP_BUTTONS] = true
            prefs[Keys.SHOW_AUDIO_ONLY_BUTTON] = true
            prefs[Keys.SHOW_LOCK_SHORTCUT] = true
            prefs[Keys.AUTO_HIDE_DELAY] = AutoHideDelay.FIVE_SEC.id
        }
    }

    suspend fun setPlaybackSpeed(speed: Float) {
        context.nxDataStore.edit { it[Keys.PLAYBACK_SPEED] = speed.coerceIn(0.5f, 2.0f) }
    }

    suspend fun setLoopEnabled(enabled: Boolean) {
        context.nxDataStore.edit { it[Keys.LOOP_ENABLED] = enabled }
    }

    suspend fun setShuffleEnabled(enabled: Boolean) {
        context.nxDataStore.edit { it[Keys.SHUFFLE_ENABLED] = enabled }
    }

    suspend fun setNightMode(enabled: Boolean, intensity: Float? = null) {
        context.nxDataStore.edit { prefs ->
            prefs[Keys.NIGHT_MODE_ENABLED] = enabled
            if (intensity != null) prefs[Keys.NIGHT_MODE_INTENSITY] = intensity.coerceIn(0.15f, 0.85f)
        }
    }

    suspend fun setBgPlayEnabled(enabled: Boolean) {
        context.nxDataStore.edit { it[Keys.BG_PLAY_ENABLED] = enabled }
    }

    suspend fun setDecoderMode(mode: DecoderMode) {
        context.nxDataStore.edit { it[Keys.DECODER_MODE] = mode.id }
    }

    suspend fun updateEqualizer(
        enabled: Boolean? = null,
        preset: EqPreset? = null,
        bands: List<Float>? = null,
        bassBoost: Int? = null,
        loudnessGain: Int? = null,
        virtualizerStrength: Int? = null
    ) {
        context.nxDataStore.edit { prefs ->
            if (enabled != null) prefs[Keys.EQ_ENABLED] = enabled
            if (preset != null) prefs[Keys.EQ_PRESET] = preset.id
            if (bands != null && bands.size == 5) {
                prefs[Keys.EQ_BANDS] = bands.joinToString(",")
            }
            if (bassBoost != null) prefs[Keys.BASS_BOOST] = bassBoost.coerceIn(0, 1000)
            if (loudnessGain != null) prefs[Keys.LOUDNESS_GAIN] = loudnessGain.coerceIn(0, 1500)
            if (virtualizerStrength != null) prefs[Keys.VIRTUALIZER_STRENGTH] = virtualizerStrength.coerceIn(0, 1000)
        }
    }

    suspend fun toggleFavoriteVideo(videoUri: String) {
        context.nxDataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITE_VIDEOS]?.toMutableSet() ?: mutableSetOf()
            if (!current.add(videoUri)) current.remove(videoUri)
            prefs[Keys.FAVORITE_VIDEOS] = current
        }
    }

    suspend fun addBookmark(videoUri: String, timestampMs: Long) {
        context.nxDataStore.edit { prefs ->
            val map = decodeBookmarks(prefs[Keys.BOOKMARKS_JSON]).toMutableMap()
            val list = (map[videoUri] ?: emptyList()).toMutableList()
            if (list.none { kotlin.math.abs(it - timestampMs) < 1500L }) {
                list.add(timestampMs)
                list.sort()
            }
            map[videoUri] = list.take(50)
            prefs[Keys.BOOKMARKS_JSON] = encodeBookmarks(map)
        }
    }

    suspend fun removeBookmark(videoUri: String, timestampMs: Long) {
        context.nxDataStore.edit { prefs ->
            val map = decodeBookmarks(prefs[Keys.BOOKMARKS_JSON]).toMutableMap()
            val list = (map[videoUri] ?: emptyList()).filterNot { it == timestampMs }
            if (list.isEmpty()) map.remove(videoUri) else map[videoUri] = list
            prefs[Keys.BOOKMARKS_JSON] = encodeBookmarks(map)
        }
    }

    suspend fun setPrivatePin(pin: String?) {
        val hashed = if (pin.isNullOrBlank()) null else hashPin(pin)
        runCatching {
            vaultPrefs.edit().apply {
                if (hashed == null) remove("pin_hash") else putString("pin_hash", hashed)
                apply()
            }
        }
        context.nxDataStore.edit { prefs ->
            if (hashed == null) {
                prefs.remove(Keys.PRIVATE_PIN_HASH)
            } else {
                prefs[Keys.PRIVATE_PIN_HASH] = hashed
            }
        }
    }

    fun verifyPin(pin: String, storedHash: String?): Boolean {
        val candidate = storedHash ?: runCatching { vaultPrefs.getString("pin_hash", null) }.getOrNull()
        if (candidate.isNullOrBlank()) return false
        return hashPin(pin) == candidate
    }

    suspend fun togglePrivateFolder(folderId: String) {
        var updated: Set<String> = emptySet()
        context.nxDataStore.edit { prefs ->
            val current = prefs[Keys.PRIVATE_FOLDERS]?.toMutableSet() ?: mutableSetOf()
            if (!current.add(folderId)) current.remove(folderId)
            updated = current.toSet()
            prefs[Keys.PRIVATE_FOLDERS] = updated
        }
        runCatching {
            vaultPrefs.edit().putStringSet("locked_folders", HashSet(updated)).apply()
        }
    }

    suspend fun togglePrivateVideo(videoUri: String) {
        var updated: Set<String> = emptySet()
        context.nxDataStore.edit { prefs ->
            val current = prefs[Keys.PRIVATE_VIDEOS]?.toMutableSet() ?: mutableSetOf()
            if (!current.add(videoUri)) current.remove(videoUri)
            updated = current.toSet()
            prefs[Keys.PRIVATE_VIDEOS] = updated
        }
        runCatching {
            vaultPrefs.edit().putStringSet("locked_videos", HashSet(updated)).apply()
        }
    }

    suspend fun lockPrivateItems(folderIds: Set<String>, videoUris: Set<String>) {
        if (folderIds.isEmpty() && videoUris.isEmpty()) return
        var updatedFolders: Set<String> = emptySet()
        var updatedVideos: Set<String> = emptySet()
        context.nxDataStore.edit { prefs ->
            val folders = prefs[Keys.PRIVATE_FOLDERS]?.toMutableSet() ?: mutableSetOf()
            folders.addAll(folderIds)
            updatedFolders = folders.toSet()
            prefs[Keys.PRIVATE_FOLDERS] = updatedFolders

            val videos = prefs[Keys.PRIVATE_VIDEOS]?.toMutableSet() ?: mutableSetOf()
            videos.addAll(videoUris)
            updatedVideos = videos.toSet()
            prefs[Keys.PRIVATE_VIDEOS] = updatedVideos
        }
        runCatching {
            vaultPrefs.edit()
                .putStringSet("locked_folders", HashSet(updatedFolders))
                .putStringSet("locked_videos", HashSet(updatedVideos))
                .apply()
        }
    }

    suspend fun savePlaylists(playlists: List<Playlist>) {
        context.nxDataStore.edit { prefs ->
            prefs[Keys.PLAYLISTS_JSON] = encodePlaylists(playlists)
        }
    }

    suspend fun saveResumePosition(videoUri: String, positionMs: Long) {
        context.nxDataStore.edit { prefs ->
            val map = decodePositions(prefs[Keys.RESUME_POSITIONS_JSON]).toMutableMap()
            if (positionMs <= 2000L) map.remove(videoUri)
            else map[videoUri] = positionMs
            // Keep cache compact (max 150 entries)
            val trimmed = if (map.size > 150) {
                map.entries.toList().takeLast(150).associate { it.key to it.value }
            } else map
            prefs[Keys.RESUME_POSITIONS_JSON] = encodePositions(trimmed)
        }
    }

    private fun hashPin(pin: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("nx_vault_$pin".toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun encodePlaylists(playlists: List<Playlist>): String {
        val array = JSONArray()
        playlists.forEach { pl ->
            val obj = JSONObject().apply {
                put("id", pl.id)
                put("name", pl.name)
                put("createdAt", pl.createdAtMs)
                val uris = JSONArray()
                pl.videoUris.forEach { uris.put(it) }
                put("uris", uris)
            }
            array.put(obj)
        }
        return array.toString()
    }

    private fun decodePlaylists(json: String?): List<Playlist> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(json)
            List(array.length()) { i ->
                val obj = array.getJSONObject(i)
                val urisArr = obj.optJSONArray("uris") ?: JSONArray()
                val uris = List(urisArr.length()) { j -> urisArr.getString(j) }
                Playlist(
                    id = obj.getString("id"),
                    name = obj.getString("name"),
                    videoUris = uris,
                    createdAtMs = obj.optLong("createdAt", System.currentTimeMillis())
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun encodePositions(positions: Map<String, Long>): String {
        val obj = JSONObject()
        positions.forEach { (k, v) -> obj.put(k, v) }
        return obj.toString()
    }

    private fun decodePositions(json: String?): Map<String, Long> {
        if (json.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(json)
            val result = mutableMapOf<String, Long>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                result[k] = obj.optLong(k, 0L)
            }
            result
        }.getOrDefault(emptyMap())
    }

    private fun encodeStringList(items: List<String>): String {
        val arr = JSONArray()
        items.forEach { arr.put(it) }
        return arr.toString()
    }

    private fun decodeStringList(json: String?): List<String> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            List(arr.length()) { i -> arr.getString(i) }
        }.getOrDefault(emptyList())
    }

    private fun encodeBookmarks(bookmarks: Map<String, List<Long>>): String {
        val obj = JSONObject()
        bookmarks.forEach { (k, list) ->
            val arr = JSONArray()
            list.forEach { arr.put(it) }
            obj.put(k, arr)
        }
        return obj.toString()
    }

    private fun decodeBookmarks(json: String?): Map<String, List<Long>> {
        if (json.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(json)
            val result = mutableMapOf<String, List<Long>>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val arr = obj.optJSONArray(k) ?: JSONArray()
                result[k] = List(arr.length()) { i -> arr.getLong(i) }
            }
            result
        }.getOrDefault(emptyMap())
    }

    private fun encodeStringMap(map: Map<String, String>): String {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        return obj.toString()
    }

    private fun decodeStringMap(json: String?): Map<String, String> {
        if (json.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(json)
            val result = mutableMapOf<String, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                result[k] = obj.optString(k, "")
            }
            result.filterValues { it.isNotBlank() }
        }.getOrDefault(emptyMap())
    }

    private fun encodeFolderIcons(map: Map<String, FolderIconConfig>): String {
        val obj = JSONObject()
        map.forEach { (k, v) ->
            val item = JSONObject().apply {
                put("theme", v.theme.id)
                put("shape", v.shape.id)
            }
            obj.put(k, item)
        }
        return obj.toString()
    }

    private fun decodeFolderIcons(json: String?): Map<String, FolderIconConfig> {
        if (json.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(json)
            val result = mutableMapOf<String, FolderIconConfig>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val item = obj.optJSONObject(k) ?: continue
                result[k] = FolderIconConfig(
                    theme = FolderIconTheme.fromId(item.optString("theme")),
                    shape = FolderIconShape.fromId(item.optString("shape"))
                )
            }
            result
        }.getOrDefault(emptyMap())
    }
}
