package com.example

import android.Manifest
import android.app.PictureInPictureParams
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AppDestination
import com.example.model.StorageType
import com.example.model.VideoFolder
import com.example.model.VideoItem
import com.example.ui.components.FloatingGlassBottomNav
import com.example.ui.components.MainNavTab
import com.example.ui.screens.AppThemeSheet
import com.example.ui.screens.CleanerSheet
import com.example.ui.screens.CloudDriveSheet
import com.example.ui.screens.CustomizePlayerSheet
import com.example.ui.screens.FolderIconStyleSheet
import com.example.ui.screens.TransferHubScreen
import com.example.ui.screens.FolderVideosScreen
import com.example.ui.screens.GeneralSettingsSheet
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LegalHelpSheet
import com.example.ui.screens.LocalNetworkSheet
import com.example.ui.screens.MediaManagerSheet
import com.example.ui.screens.MusicPlayerScreen
import com.example.ui.screens.PlaylistsScreen
import com.example.ui.screens.PrivateFolderScreen
import com.example.ui.screens.RecycleBinSheet
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StatusSaverSheet
import com.example.ui.screens.VideoPlayerScreen
import com.example.ui.theme.LocalNxTheme
import com.example.ui.theme.NXPlayerTheme
import com.example.ui.theme.NxBackdrop
import com.example.ui.components.MusicMiniPlayerBar
import com.example.ui.screens.MusicEqualizerSheet
import com.example.ui.screens.MusicLibraryScreen
import com.example.ui.screens.MusicNowPlayingSheet
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.MusicViewModel
import com.example.ui.viewmodel.PlayerViewModel
import com.example.util.FormatUtils
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val mainViewModel: MainViewModel by viewModels()
    private val playerViewModel: PlayerViewModel by viewModels()
    private val musicViewModel: MusicViewModel by viewModels()
    private val incomingVideoUri = mutableStateOf<Uri?>(null)
    private var isInVideoPlayer: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestMaxDisplayRefreshRate()
        runCatching { handleViewIntent(intent) }

        setContent {
            val mainState by mainViewModel.uiState.collectAsStateWithLifecycle()
            val playerState by playerViewModel.state.collectAsStateWithLifecycle()
            val musicState by musicViewModel.state.collectAsStateWithLifecycle()
            val prefs = mainState.preferences

            // Runtime instant locale resources wrapper (supports English, Bangla, Chinese, Japanese, Arabic RTL, Hindi, Russian)
            // Keep LocalContext as the real ComponentActivity so ActivityResultRegistryOwner & BackHandler remain intact.
            val baseContext = LocalContext.current
            val localizedContext = remember(baseContext, prefs.language) {
                FormatUtils.createLocalizedContext(baseContext, prefs.language)
            }

            CompositionLocalProvider(
                androidx.compose.ui.platform.LocalConfiguration provides localizedContext.resources.configuration,
                androidx.compose.ui.platform.LocalResources provides localizedContext.resources
            ) {
                NXPlayerTheme(
                    preset = prefs.themePreset,
                    accentOption = prefs.accentColor,
                    language = prefs.language
                ) {
                    NxPlayerApp(
                        mainViewModel = mainViewModel,
                        playerViewModel = playerViewModel,
                        musicViewModel = musicViewModel,
                        mainState = mainState,
                        playerState = playerState,
                        musicState = musicState,
                        incomingUri = incomingVideoUri.value,
                        onIncomingUriConsumed = { incomingVideoUri.value = null },
                        onPlayerVisibilityChanged = { visible -> isInVideoPlayer = visible }
                    )
                }
            }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        val popupEnabled = mainViewModel.preferences.value.popupPlayEnabled
        val isPlaying = playerViewModel.state.value.isPlaying
        if (popupEnabled && isInVideoPlayer && isPlaying && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                val params = PictureInPictureParams.Builder()
                    .setAspectRatio(Rational(16, 9))
                    .build()
                enterPictureInPictureMode(params)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        runCatching { handleViewIntent(intent) }
    }

    private fun handleViewIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_VIEW) {
            intent.data?.let { incomingVideoUri.value = it }
        }
    }

    /**
     * Requests the highest display refresh rate mode (e.g. 120Hz/144Hz/170Hz+)
     * supported by the panel at its current physical resolution.
     */
    private fun requestMaxDisplayRefreshRate() {
        runCatching {
            val activeDisplay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                display
            } else {
                @Suppress("DEPRECATION")
                windowManager.defaultDisplay
            } ?: return@runCatching

            val currentMode = activeDisplay.mode
            val supportedModes = activeDisplay.supportedModes
            if (supportedModes.isNullOrEmpty()) return@runCatching

            val sameResolutionModes = supportedModes.filter { mode ->
                mode.physicalWidth == currentMode.physicalWidth &&
                    mode.physicalHeight == currentMode.physicalHeight
            }
            val bestMode = (sameResolutionModes.ifEmpty { supportedModes.toList() })
                .maxByOrNull { it.refreshRate } ?: return@runCatching

            if (bestMode.modeId != currentMode.modeId) {
                val attrs = window.attributes
                attrs.preferredDisplayModeId = bestMode.modeId
                window.attributes = attrs
            }
        }
    }
}

@Composable
private fun NxPlayerApp(
    mainViewModel: MainViewModel,
    playerViewModel: PlayerViewModel,
    musicViewModel: MusicViewModel,
    mainState: com.example.ui.viewmodel.MainUiState,
    playerState: com.example.ui.viewmodel.PlayerUiState,
    musicState: com.example.ui.viewmodel.MusicUiState,
    incomingUri: Uri?,
    onIncomingUriConsumed: () -> Unit,
    onPlayerVisibilityChanged: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val resources = androidx.compose.ui.platform.LocalResources.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val tokens = LocalNxTheme.current

    var destination by remember { mutableStateOf<AppDestination>(AppDestination.Home) }
    var previousDestination by remember { mutableStateOf<AppDestination>(AppDestination.Home) }
    var toolReturnDestination by remember { mutableStateOf<AppDestination>(AppDestination.Home) }

    // Overlay sheets state
    var showCustomizeSheet by remember { mutableStateOf(false) }
    var showFileTransferSheet by remember { mutableStateOf(false) }
    var showAppThemeSheet by remember { mutableStateOf(false) }
    var showGeneralSettingsSheet by remember { mutableStateOf(false) }
    var showMediaManagerSheet by remember { mutableStateOf(false) }
    var showLocalNetworkSheet by remember { mutableStateOf(false) }
    var showCloudDriveSheet by remember { mutableStateOf(false) }
    var showRecycleBinSheet by remember { mutableStateOf(false) }
    var showStatusSaverSheet by remember { mutableStateOf(false) }
    var showCleanerSheet by remember { mutableStateOf(false) }
    var showLegalHelpSheet by remember { mutableStateOf(false) }
    var showFolderIconSheet by remember { mutableStateOf(false) }
    var folderIconTarget by remember { mutableStateOf<VideoFolder?>(null) }
    var showMusicNowPlaying by remember { mutableStateOf(false) }
    var showMusicEqSheet by remember { mutableStateOf(false) }

    val inPlayer = destination is AppDestination.Player || showMusicNowPlaying
    LaunchedEffect(inPlayer) {
        onPlayerVisibilityChanged(destination is AppDestination.Player)
    }

    // Dynamically adjust status & navigation bar icon contrast for Crystal Light Glass vs dark themes
    SideEffect {
        val window = (context as? android.app.Activity)?.window ?: return@SideEffect
        val controller = WindowCompat.getInsetsController(window, view)
        val useLightBars = destination !is AppDestination.Player && tokens.isLight
        controller.isAppearanceLightStatusBars = useLightBars
        controller.isAppearanceLightNavigationBars = useLightBars
    }

    // Storage permission launcher (API 33+ granular READ_MEDIA_VIDEO / READ_MEDIA_AUDIO; legacy READ_EXTERNAL_STORAGE below 33)
    val videoPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_VIDEO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
    val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* optional for background media notification */ }

    val storagePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        mainViewModel.onPermissionUpdated(granted)
        if (granted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasNotif = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasNotif) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        musicViewModel.onPermissionUpdated(granted)
        if (granted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasNotif = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasNotif) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            musicViewModel.pickAndPlayAudioUri(uri)
        }
    }

    // Check current video & audio permissions on startup without blocking frame 1
    LaunchedEffect(Unit) {
        val videoGranted = runCatching {
            ContextCompat.checkSelfPermission(context, videoPermission) == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
        mainViewModel.onPermissionUpdated(videoGranted)
        val audioGranted = runCatching {
            ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
        musicViewModel.onPermissionUpdated(audioGranted)
        playerViewModel.preWarmPlaybackEngine()
    }

    fun playVideoQueue(queue: List<VideoItem>, startUri: String, audioOnly: Boolean, fromPrivate: Boolean = false) {
        previousDestination = if (destination is AppDestination.Player) AppDestination.Home else destination
        playerViewModel.openQueue(queue, startUri, audioOnly = audioOnly)
        destination = AppDestination.Player(
            initialUri = startUri,
            queueUris = queue.map { it.uriString },
            startInAudioOnly = audioOnly,
            isFromPrivate = fromPrivate
        )
    }

    // Zero-permission Photo Picker fallback to open any video immediately
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val item = mainViewModel.resolvePickedUri(uri)
                playVideoQueue(listOf(item), item.uriString, audioOnly = false)
            }
        }
    }

    // Handle external video VIEW intents
    LaunchedEffect(incomingUri) {
        if (incomingUri != null) {
            val item = mainViewModel.resolvePickedUri(incomingUri)
            playVideoQueue(listOf(item), item.uriString, audioOnly = false)
            onIncomingUriConsumed()
        }
    }

    fun showMessage(msg: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    val isMainTab = destination is AppDestination.Home ||
        destination is AppDestination.MusicPlayer ||
        destination is AppDestination.Transfer ||
        destination is AppDestination.Settings
    val hasAnyMini = musicState.isMusicSessionActive || playerState.hasActiveSession
    val bottomPadding = if (hasAnyMini) 186 else 120

    val activeTab = when {
        destination is AppDestination.Transfer || showFileTransferSheet -> MainNavTab.TRANSFER
        destination is AppDestination.MusicPlayer -> MainNavTab.MUSIC
        destination is AppDestination.Settings -> MainNavTab.SETTINGS
        else -> MainNavTab.FOLDERS
    }

    NxBackdrop(modifier = Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = destination,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "nx_nav"
        ) { current ->
            when (current) {
                is AppDestination.Home -> {
                    HomeScreen(
                        uiState = mainState,
                        onSelectFilter = mainViewModel::setStorageFilter,
                        onSearchChange = mainViewModel::setSearchQuery,
                        onSortChange = mainViewModel::setSortOrder,
                        onRefresh = { mainViewModel.scanStorage(forceRefresh = true) },
                        onRequestPermission = { storagePermissionLauncher.launch(videoPermission) },
                        onOpenVideoPicker = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        },
                        onFolderClick = { folder ->
                            destination = AppDestination.FolderVideos(folder.id)
                        },
                        onToggleHideFolder = { mainViewModel.toggleHiddenFolder(it) },
                        onMoveFolderToPrivate = { folderId ->
                            mainViewModel.togglePrivateFolder(folderId)
                            showMessage(resources.getString(R.string.moved_to_private))
                        },
                        onRenameFolder = { folderId, newName ->
                            mainViewModel.renameFolder(folderId, newName)
                            showMessage(resources.getString(R.string.renamed_msg, newName))
                        },
                        onDeleteFolder = { folder ->
                            mainViewModel.moveFolderToRecycleBin(folder)
                            showMessage(resources.getString(R.string.folder_moved_to_bin))
                        },
                        onCustomizeFolderIcon = { folder ->
                            folderIconTarget = folder
                            showFolderIconSheet = true
                        },
                        onOpenMusic = { destination = AppDestination.MusicPlayer },
                        onOpenFileTransfer = { destination = AppDestination.Transfer },
                        onOpenStatusSaver = { showStatusSaverSheet = true },
                        onOpenPlaylists = {
                            toolReturnDestination = AppDestination.Home
                            destination = AppDestination.Playlists
                        },
                        onOpenCleaner = { showCleanerSheet = true },
                        onOpenPrivacy = {
                            toolReturnDestination = AppDestination.Home
                            destination = AppDestination.PrivateFolder
                        },
                        onOpenFileManager = { showMediaManagerSheet = true },
                        onOpenRecycleBin = { showRecycleBinSheet = true },
                        bottomPaddingDp = bottomPadding
                    )
                }

                is AppDestination.FolderVideos -> {
                    val folder = mainState.findFolderById(current.folderId)
                    if (folder == null) {
                        LaunchedEffect(Unit) { destination = AppDestination.Home }
                    } else {
                        FolderVideosScreen(
                            folder = folder,
                            playlists = mainState.preferences.playlists,
                            showStorageBadge = mainState.preferences.showStorageBadges,
                            showThumbnails = mainState.preferences.showVideoThumbnails,
                            resumePositions = mainState.preferences.resumePositions,
                            onBack = { destination = AppDestination.Home },
                            onPlayVideo = { video, queue, audioOnly ->
                                playVideoQueue(queue, video.uriString, audioOnly)
                            },
                            onAddToPlaylist = { plId, uri ->
                                mainViewModel.addVideoToPlaylist(plId, uri)
                                val plName = mainState.preferences.playlists.firstOrNull { it.id == plId }?.name ?: ""
                                showMessage(resources.getString(R.string.added_to_playlist, plName))
                            },
                            onTogglePrivateVideo = { uri ->
                                mainViewModel.togglePrivateVideo(uri)
                                showMessage(resources.getString(R.string.moved_to_private))
                            },
                            onCreatePlaylist = mainViewModel::createPlaylist,
                            onRenameVideo = { uri, newTitle ->
                                mainViewModel.renameVideo(uri, newTitle)
                                showMessage(resources.getString(R.string.renamed_msg, newTitle))
                            },
                            onMoveToRecycleBin = { uri ->
                                mainViewModel.moveToRecycleBin(uri)
                                showMessage(resources.getString(R.string.moved_to_bin))
                            }
                        )
                    }
                }

                is AppDestination.Settings -> {
                    SettingsScreen(
                        preferences = mainState.preferences,
                        onOpenFileTransfer = { destination = AppDestination.Transfer },
                        onOpenPrivateFolder = {
                            toolReturnDestination = AppDestination.Settings
                            destination = AppDestination.PrivateFolder
                        },
                        onOpenPlaylists = {
                            toolReturnDestination = AppDestination.Settings
                            destination = AppDestination.Playlists
                        },
                        onOpenMediaManager = { showMediaManagerSheet = true },
                        onOpenLocalNetwork = { showLocalNetworkSheet = true },
                        onOpenMusicPlayer = { destination = AppDestination.MusicPlayer },
                        onOpenCloudDrive = { showCloudDriveSheet = true },
                        onOpenRecycleBin = { showRecycleBinSheet = true },
                        onOpenStatusSaver = { showStatusSaverSheet = true },
                        onOpenAppTheme = { showAppThemeSheet = true },
                        onOpenCustomizePlayer = { showCustomizeSheet = true },
                        onOpenFolderIconStyle = {
                            folderIconTarget = null
                            showFolderIconSheet = true
                        },
                        onOpenGeneralSettings = { showGeneralSettingsSheet = true },
                        onTogglePopupPlay = mainViewModel::setPopupPlayEnabled,
                        onOpenLegalHelp = { showLegalHelpSheet = true },
                        bottomPaddingDp = bottomPadding
                    )
                }

                is AppDestination.Player -> {
                    VideoPlayerScreen(
                        playerViewModel = playerViewModel,
                        uiState = playerState,
                        preferences = mainState.preferences,
                        onBack = {
                            destination = if (previousDestination is AppDestination.Player) {
                                AppDestination.Home
                            } else previousDestination
                        },
                        onOpenCustomize = { showCustomizeSheet = true },
                        onToggleShortcutsBar = mainViewModel::setShowShortcutsBar,
                        onToggleFavorite = mainViewModel::toggleFavoriteVideo,
                        onAddBookmark = mainViewModel::addBookmark,
                        onRemoveBookmark = mainViewModel::removeBookmark,
                        onAddToPlaylist = { plId, uri ->
                            mainViewModel.addVideoToPlaylist(plId, uri)
                            val plName = mainState.preferences.playlists.firstOrNull { it.id == plId }?.name ?: ""
                            showMessage(resources.getString(R.string.added_to_playlist, plName))
                        },
                        onCreatePlaylist = mainViewModel::createPlaylist,
                        onShowMessage = ::showMessage
                    )
                }

                is AppDestination.Playlists -> {
                    PlaylistsScreen(
                        playlists = mainState.preferences.playlists,
                        allVideos = mainState.publicVideos,
                        onBack = { destination = toolReturnDestination },
                        onCreatePlaylist = mainViewModel::createPlaylist,
                        onRenamePlaylist = { id, newName ->
                            mainViewModel.renamePlaylist(id, newName)
                            showMessage(resources.getString(R.string.renamed_msg, newName))
                        },
                        onDeletePlaylist = mainViewModel::deletePlaylist,
                        onAddVideoToPlaylist = mainViewModel::addVideoToPlaylist,
                        onRemoveVideoFromPlaylist = mainViewModel::removeVideoFromPlaylist,
                        onPlayPlaylist = { queue, startUri ->
                            playVideoQueue(queue, startUri, audioOnly = false)
                        }
                    )
                }

                is AppDestination.PrivateFolder -> {
                    PrivateFolderScreen(
                        hasPinSet = !mainState.preferences.privatePinHash.isNullOrBlank(),
                        isUnlocked = mainState.isPrivateUnlocked,
                        privateFolders = mainState.privateFolders,
                        privateVideos = mainState.privateVideos,
                        availableFolders = mainState.publicFolders,
                        availableVideos = mainState.publicVideos,
                        showThumbnails = mainState.preferences.showVideoThumbnails,
                        resumePositions = mainState.preferences.resumePositions,
                        onBack = {
                            mainViewModel.lockPrivateFolder()
                            destination = toolReturnDestination
                        },
                        onSetPin = mainViewModel::setPrivatePin,
                        onVerifyPin = mainViewModel::unlockPrivateWithPin,
                        onBiometricUnlock = mainViewModel::unlockPrivateWithBiometric,
                        onClearPin = mainViewModel::clearPrivatePin,
                        onUnlockVideo = mainViewModel::togglePrivateVideo,
                        onUnlockFolder = mainViewModel::togglePrivateFolder,
                        onLockItems = mainViewModel::lockPrivateItems,
                        onPlayVideo = { video, queue, audioOnly ->
                            playVideoQueue(queue, video.uriString, audioOnly, fromPrivate = true)
                        },
                        onShowMessage = ::showMessage
                    )
                }

                is AppDestination.MusicPlayer -> {
                    MusicLibraryScreen(
                        state = musicState,
                        onRequestAudioPermission = { audioPermissionLauncher.launch(audioPermission) },
                        onPickAudioFile = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                        onRefresh = { musicViewModel.scanAudioLibrary() },
                        onSelectTab = musicViewModel::selectTab,
                        onSearchChange = musicViewModel::setSearchQuery,
                        onSortChange = musicViewModel::setSortOrder,
                        onPlayQueue = { q, uri ->
                            musicViewModel.playQueue(q, uri)
                        },
                        onPlayNext = musicViewModel::playNextInQueue,
                        onToggleFavorite = musicViewModel::toggleFavorite,
                        onCreatePlaylist = musicViewModel::createPlaylist,
                        onDeletePlaylist = musicViewModel::deletePlaylist,
                        onAddToPlaylist = musicViewModel::addTrackToPlaylist,
                        onRemoveFromPlaylist = musicViewModel::removeTrackFromPlaylist,
                        onSaveTagOverride = musicViewModel::saveTagOverride,
                        onOpenEqualizer = { showMusicEqSheet = true },
                        onShowMessage = ::showMessage,
                        bottomPaddingDp = bottomPadding
                    )
                }

                is AppDestination.Transfer -> {
                    TransferHubScreen(
                        videos = mainState.publicVideos,
                        audioTracks = musicState.allTracks,
                        onBack = { destination = AppDestination.Home },
                        onPlayMedia = { uriStr, isAudio ->
                            if (isAudio) {
                                musicViewModel.pickAndPlayAudioUri(Uri.parse(uriStr))
                                destination = AppDestination.MusicPlayer
                            } else {
                                scope.launch {
                                    val item = mainViewModel.resolvePickedUri(Uri.parse(uriStr))
                                    playVideoQueue(listOf(item), item.uriString, audioOnly = false)
                                }
                            }
                        },
                        onShowMessage = ::showMessage,
                        bottomPaddingDp = bottomPadding
                    )
                }
            }
        }

        // Floating Frosted Glass Pill Bar (Folders, Music, Transfer, Settings) + Mini Player
        if (isMainTab && !showMusicNowPlaying) {
            FloatingGlassBottomNav(
                activeTab = activeTab,
                onSelectFolders = {
                    showFileTransferSheet = false
                    destination = AppDestination.Home
                },
                onSelectMusic = {
                    showFileTransferSheet = false
                    destination = AppDestination.MusicPlayer
                },
                onSelectTransfer = {
                    showFileTransferSheet = false
                    destination = AppDestination.Transfer
                },
                onSelectSettings = {
                    showFileTransferSheet = false
                    destination = AppDestination.Settings
                },
                playerState = playerState,
                onToggleMiniPlay = { playerViewModel.togglePlayPause() },
                onOpenActivePlayer = {
                    if (playerState.currentUri.isNotBlank()) {
                        previousDestination = destination
                        destination = AppDestination.Player(
                            initialUri = playerState.currentUri,
                            queueUris = playerState.queue.map { it.uriString },
                            startInAudioOnly = playerState.isAudioOnly
                        )
                    }
                },
                onCloseMiniPlayer = { playerViewModel.stopAndClearSession() },
                showDefaultMiniPlayer = !musicState.isMusicSessionActive,
                customMiniPlayerSlot = {
                    MusicMiniPlayerBar(
                        musicState = musicState,
                        onExpand = { showMusicNowPlaying = true },
                        onTogglePlay = { musicViewModel.togglePlayPause() },
                        onNext = { musicViewModel.playNext() }
                    )
                },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        // Full-Screen Poweramp-style Music Now Playing Overlay
        if (showMusicNowPlaying && musicState.currentTrack != null) {
            MusicNowPlayingSheet(
                state = musicState,
                onCollapse = { showMusicNowPlaying = false },
                onTogglePlay = musicViewModel::togglePlayPause,
                onPrevious = musicViewModel::playPrevious,
                onNext = musicViewModel::playNext,
                onSeek = musicViewModel::seekTo,
                onToggleShuffle = musicViewModel::toggleShuffle,
                onCycleRepeat = musicViewModel::cycleRepeatMode,
                onToggleFavorite = musicViewModel::toggleFavorite,
                onSetSleepTimer = musicViewModel::setSleepTimerMinutes,
                onOpenEqualizer = { showMusicEqSheet = true },
                onSaveTagOverride = musicViewModel::saveTagOverride,
                onShowMessage = ::showMessage
            )
        }

        // Snackbar Host
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = if (isMainTab) 96.dp else 24.dp, start = 16.dp, end = 16.dp)
        ) { data ->
            Snackbar(
                snackbarData = data,
                containerColor = tokens.glassStrongSurface,
                contentColor = tokens.textPrimary,
                shape = RoundedCornerShape(14.dp)
            )
        }
    }

    // Shared Customize Player Layout Sheet (accessible from both Player & General Settings)
    if (showCustomizeSheet) {
        CustomizePlayerSheet(
            preferences = mainState.preferences,
            onSelectLayoutSize = mainViewModel::setLayoutSize,
            onToggleQuickAction = mainViewModel::toggleQuickActionVisibility,
            onMoveQuickAction = mainViewModel::moveQuickAction,
            onToggleSkipButtons = mainViewModel::setShowSkipButtons,
            onToggleAudioOnlyButton = mainViewModel::setShowAudioOnlyButton,
            onToggleLockShortcut = mainViewModel::setShowLockShortcut,
            onSelectAutoHideDelay = mainViewModel::setAutoHideDelay,
            onResetDefaults = mainViewModel::resetPlayerLayout,
            onDismiss = { showCustomizeSheet = false }
        )
    }

    // Redirect legacy sheet flag directly to full-screen TransferHubScreen
    LaunchedEffect(showFileTransferSheet) {
        if (showFileTransferSheet) {
            showFileTransferSheet = false
            destination = AppDestination.Transfer
        }
    }

    // App Theme Sheet (Crystal Light Glass + 6 presets + Accent colors)
    if (showAppThemeSheet) {
        AppThemeSheet(
            preferences = mainState.preferences,
            onSelectTheme = mainViewModel::setThemePreset,
            onSelectAccent = mainViewModel::setAccentColor,
            onDismiss = { showAppThemeSheet = false }
        )
    }

    // General Settings Sheet (7-language selector, display toggles, layout, Customize Player)
    if (showGeneralSettingsSheet) {
        val hiddenFolders = remember(mainState.allFolders, mainState.preferences.hiddenFolderIds) {
            mainState.allFolders.filter { it.id in mainState.preferences.hiddenFolderIds }
        }
        GeneralSettingsSheet(
            preferences = mainState.preferences,
            hiddenFolders = hiddenFolders,
            onSelectLanguage = mainViewModel::setLanguage,
            onSelectFolderCardSize = mainViewModel::setFolderCardSize,
            onToggleVideoCounts = mainViewModel::setShowVideoCounts,
            onToggleFolderSize = mainViewModel::setShowFolderSize,
            onToggleFolderDate = mainViewModel::setShowFolderDate,
            onToggleStorageBadges = mainViewModel::setShowStorageBadges,
            onToggleVideoThumbnails = mainViewModel::setShowVideoThumbnails,
            onToggleHiddenFolders = mainViewModel::setShowHiddenFolders,
            onUnhideFolder = mainViewModel::toggleHiddenFolder,
            onSetGridView = mainViewModel::setGridView,
            onOpenCustomizePlayer = { showCustomizeSheet = true },
            onDismiss = { showGeneralSettingsSheet = false }
        )
    }

    // Media Manager Sheet
    if (showMediaManagerSheet) {
        MediaManagerSheet(
            folders = mainState.allFolders,
            preferences = mainState.preferences,
            onSetSortOrder = mainViewModel::setSortOrder,
            onToggleVideoCounts = mainViewModel::setShowVideoCounts,
            onToggleStorageBadges = mainViewModel::setShowStorageBadges,
            onToggleVideoThumbnails = mainViewModel::setShowVideoThumbnails,
            onOpenFolder = { folder ->
                showMediaManagerSheet = false
                destination = AppDestination.FolderVideos(folder.id)
            },
            onDismiss = { showMediaManagerSheet = false }
        )
    }

    // Local Network Stream Sheet
    if (showLocalNetworkSheet) {
        LocalNetworkSheet(
            savedUrls = mainState.preferences.localNetworkUrls,
            onAddAndPlay = { rawUrl ->
                val url = rawUrl.trim()
                if (url.isNotBlank()) {
                    mainViewModel.addLocalNetworkUrl(url)
                    val title = url.substringAfterLast('/').substringBefore('?').ifBlank { url }
                    val streamItem = VideoItem(
                        id = url.hashCode().toLong(),
                        uriString = url,
                        title = title,
                        displayName = title,
                        folderId = "network_stream",
                        folderName = resources.getString(R.string.tool_local_network),
                        path = url,
                        durationMs = 0L,
                        sizeBytes = 0L,
                        width = 0,
                        height = 0,
                        dateAddedSec = System.currentTimeMillis() / 1000L,
                        mimeType = "video/*",
                        storageType = StorageType.INTERNAL
                    )
                    playVideoQueue(listOf(streamItem), url, audioOnly = false)
                }
            },
            onRemoveUrl = mainViewModel::removeLocalNetworkUrl,
            onDismiss = { showLocalNetworkSheet = false }
        )
    }

    // Cloud Drive Sheet (SAF OpenDocument picker)
    if (showCloudDriveSheet) {
        CloudDriveSheet(
            onOpenPickedUri = { uri ->
                scope.launch {
                    val item = mainViewModel.resolvePickedUri(uri)
                    playVideoQueue(listOf(item), item.uriString, audioOnly = false)
                }
            },
            onDismiss = { showCloudDriveSheet = false }
        )
    }

    // Recycle Bin Sheet
    if (showRecycleBinSheet) {
        RecycleBinSheet(
            trashedVideos = mainState.recycleBinVideos,
            onRestore = { uri ->
                mainViewModel.restoreFromRecycleBin(uri)
                showMessage(resources.getString(R.string.restored_video))
            },
            onPermanentDelete = { uri ->
                mainViewModel.permanentlyDeleteFromRecycleBin(uri)
                showMessage(resources.getString(R.string.permanently_deleted))
            },
            onPlayVideo = { video ->
                playVideoQueue(listOf(video), video.uriString, audioOnly = false)
            },
            onDismiss = { showRecycleBinSheet = false }
        )
    }

    // Status Saver Sheet (SAF OpenDocumentTree + copy to Movies/NX Player)
    if (showStatusSaverSheet) {
        StatusSaverSheet(
            onPlayUri = { uri ->
                scope.launch {
                    val item = mainViewModel.resolvePickedUri(uri)
                    playVideoQueue(listOf(item), item.uriString, audioOnly = false)
                }
            },
            onShowMessage = ::showMessage,
            onDismiss = { showStatusSaverSheet = false }
        )
    }

    // Storage Cleaner Sheet (App/Thumbnail cache + duplicates + large videos)
    if (showCleanerSheet) {
        CleanerSheet(
            videos = mainState.publicVideos,
            onPlayVideo = { video ->
                showCleanerSheet = false
                playVideoQueue(listOf(video), video.uriString, audioOnly = false)
            },
            onMoveToRecycleBin = { uri ->
                mainViewModel.moveToRecycleBin(uri)
                showMessage(resources.getString(R.string.moved_to_bin))
            },
            onShowMessage = ::showMessage,
            onDismiss = { showCleanerSheet = false }
        )
    }

    // Folder Icon Style Sheet (Global & Per-Folder Glassmorphism / Solid presets)
    if (showFolderIconSheet) {
        FolderIconStyleSheet(
            preferences = mainState.preferences,
            targetFolder = folderIconTarget,
            onSelectGlobalTheme = mainViewModel::setFolderIconTheme,
            onSelectGlobalShape = mainViewModel::setFolderIconShape,
            onToggleApplyToAll = mainViewModel::setApplyFolderIconToAll,
            onApplyToAllNow = mainViewModel::applyFolderIconToAllFolders,
            onSaveFolderCustomIcon = mainViewModel::setCustomFolderIcon,
            onDismiss = {
                showFolderIconSheet = false
                folderIconTarget = null
            }
        )
    }

    // Poweramp-style 10-Band EQ & Tone DSP Sheet
    if (showMusicEqSheet) {
        MusicEqualizerSheet(
            dsp = musicState.dsp,
            currentTrack = musicState.currentTrack,
            onToggleEnabled = musicViewModel::setEqEnabled,
            onSelectPreset = musicViewModel::selectEqPreset,
            onSetBand = musicViewModel::setEqBand,
            onSetBassBoost = musicViewModel::setBassBoost,
            onSetTreble = musicViewModel::setTreble,
            onSetStereoExpand = musicViewModel::setStereoExpand,
            onSetPreampDb = musicViewModel::setPreampDb,
            onSetTempo = musicViewModel::setTempo,
            onSetPitch = musicViewModel::setPitch,
            onSetGapless = musicViewModel::setGaplessPlayback,
            onSetCrossfadeSeconds = musicViewModel::setCrossfadeSeconds,
            onSetHeadphoneAuto = musicViewModel::setHeadphoneAutoPlayPause,
            onSaveTagOverride = musicViewModel::saveTagOverride,
            onResetDefaults = musicViewModel::resetDspDefaults,
            onDismiss = { showMusicEqSheet = false }
        )
    }

    // Legal & Help Sheet
    if (showLegalHelpSheet) {
        LegalHelpSheet(onDismiss = { showLegalHelpSheet = false })
    }
}
