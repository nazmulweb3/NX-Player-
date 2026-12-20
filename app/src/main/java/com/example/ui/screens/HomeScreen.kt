package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SdStorage
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Share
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.FolderCardSize
import com.example.model.FolderIconConfig
import com.example.model.SortOrder
import com.example.model.StorageFilter
import com.example.model.VideoFolder
import androidx.compose.ui.platform.LocalContext
import com.example.ui.components.HomeQuickToolsRow
import com.example.ui.theme.DangerColor
import com.example.ui.theme.GlassContainer
import com.example.ui.theme.GlassFilterPill
import com.example.ui.theme.GlowingFolderIcon
import com.example.ui.theme.LocalNxTheme
import com.example.ui.theme.SoftIconBox
import com.example.ui.theme.StorageBadge
import androidx.compose.material.icons.rounded.Folder
import com.example.ui.viewmodel.MainUiState
import com.example.util.FormatUtils
import com.example.util.ShareHelper

@Composable
fun HomeScreen(
    uiState: MainUiState,
    onSelectFilter: (StorageFilter) -> Unit,
    onSearchChange: (String) -> Unit,
    onSortChange: (SortOrder) -> Unit,
    onRefresh: () -> Unit,
    onRequestPermission: () -> Unit,
    onOpenVideoPicker: () -> Unit,
    onFolderClick: (VideoFolder) -> Unit,
    onToggleHideFolder: (String) -> Unit,
    onMoveFolderToPrivate: (String) -> Unit,
    onRenameFolder: (String, String) -> Unit = { _, _ -> },
    onDeleteFolder: (VideoFolder) -> Unit = {},
    onCustomizeFolderIcon: (VideoFolder) -> Unit = {},
    onOpenMusic: () -> Unit = {},
    onOpenFileTransfer: () -> Unit = {},
    onOpenStatusSaver: () -> Unit = {},
    onOpenPlaylists: () -> Unit = {},
    onOpenCleaner: () -> Unit = {},
    onOpenPrivacy: () -> Unit = {},
    onOpenFileManager: () -> Unit = {},
    onOpenRecycleBin: () -> Unit = {},
    bottomPaddingDp: Int = 112
) {
    val tokens = LocalNxTheme.current
    val context = LocalContext.current
    var searchExpanded by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var renameTargetFolder by remember { mutableStateOf<VideoFolder?>(null) }
    var infoTargetFolder by remember { mutableStateOf<VideoFolder?>(null) }
    var deleteTargetFolder by remember { mutableStateOf<VideoFolder?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        // Header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 0.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Wordmark with custom NX Player launcher logo
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .border(
                            0.8.dp,
                            if (tokens.isLight) Color.White.copy(alpha = 0.85f) else tokens.accent.copy(alpha = 0.45f),
                            RoundedCornerShape(9.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_launcher_background),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Image(
                        painter = painterResource(id = R.drawable.ic_launcher_foreground),
                        contentDescription = stringResource(R.string.app_name),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .scale(1.38f)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.textPrimary
                )
            }

            // Open single video via zero-permission picker
            IconButton(
                onClick = onOpenVideoPicker,
                modifier = Modifier.testTag("home_open_file_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.FileOpen,
                    contentDescription = stringResource(R.string.open_video_file),
                    tint = tokens.textSecondary
                )
            }

            // Search toggle
            IconButton(
                onClick = {
                    searchExpanded = !searchExpanded
                    if (!searchExpanded) onSearchChange("")
                },
                modifier = Modifier.testTag("home_search_toggle")
            ) {
                Icon(
                    imageVector = if (searchExpanded) Icons.Rounded.Close else Icons.Rounded.Search,
                    contentDescription = stringResource(R.string.search_hint),
                    tint = if (searchExpanded) tokens.accent else tokens.textSecondary
                )
            }

            // Sort menu
            Box {
                IconButton(
                    onClick = { showSortMenu = true },
                    modifier = Modifier.testTag("home_sort_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Sort,
                        contentDescription = stringResource(R.string.sort_by),
                        tint = tokens.textSecondary
                    )
                }
                DropdownMenu(
                    expanded = showSortMenu,
                    onDismissRequest = { showSortMenu = false },
                    containerColor = tokens.glassStrongSurface
                ) {
                    SortMenuEntry(stringResource(R.string.sort_name), uiState.preferences.sortOrder == SortOrder.NAME) {
                        onSortChange(SortOrder.NAME); showSortMenu = false
                    }
                    SortMenuEntry(stringResource(R.string.sort_date), uiState.preferences.sortOrder == SortOrder.DATE) {
                        onSortChange(SortOrder.DATE); showSortMenu = false
                    }
                    SortMenuEntry(stringResource(R.string.sort_size), uiState.preferences.sortOrder == SortOrder.SIZE) {
                        onSortChange(SortOrder.SIZE); showSortMenu = false
                    }
                    SortMenuEntry(stringResource(R.string.sort_duration), uiState.preferences.sortOrder == SortOrder.DURATION) {
                        onSortChange(SortOrder.DURATION); showSortMenu = false
                    }
                }
            }

            // Refresh scan
            IconButton(
                onClick = onRefresh,
                modifier = Modifier.testTag("home_refresh_button")
            ) {
                if (uiState.isScanning) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = tokens.accent
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.refresh),
                        tint = tokens.textSecondary
                    )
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
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = tokens.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (uiState.searchQuery.isEmpty()) {
                            Text(
                                text = stringResource(R.string.search_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.textTertiary
                            )
                        }
                        BasicTextField(
                            value = uiState.searchQuery,
                            onValueChange = onSearchChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = tokens.textPrimary),
                            cursorBrush = SolidColor(tokens.accent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_search_input")
                        )
                    }
                    if (uiState.searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onSearchChange("") },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cancel),
                                tint = tokens.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        // Top horizontal filter pills: All Storage | Internal | SD Card
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            item(key = "all") {
                GlassFilterPill(
                    label = stringResource(R.string.filter_all_storage),
                    selected = uiState.storageFilter == StorageFilter.ALL,
                    icon = Icons.Rounded.Storage,
                    onClick = { onSelectFilter(StorageFilter.ALL) },
                    modifier = Modifier.testTag("filter_all_storage")
                )
            }
            item(key = "internal") {
                GlassFilterPill(
                    label = stringResource(R.string.filter_internal),
                    selected = uiState.storageFilter == StorageFilter.INTERNAL,
                    icon = Icons.Rounded.Smartphone,
                    onClick = { onSelectFilter(StorageFilter.INTERNAL) },
                    modifier = Modifier.testTag("filter_internal")
                )
            }
            item(key = "sd_card") {
                GlassFilterPill(
                    label = stringResource(R.string.filter_sd_card),
                    selected = uiState.storageFilter == StorageFilter.SD_CARD,
                    icon = Icons.Rounded.SdStorage,
                    onClick = { onSelectFilter(StorageFilter.SD_CARD) },
                    modifier = Modifier.testTag("filter_sd_card")
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        // Offline Quick-Tools Row (8 shortcuts only + subtle pagination indicator dots)
        HomeQuickToolsRow(
            onOpenMusic = onOpenMusic,
            onOpenFileTransfer = onOpenFileTransfer,
            onOpenStatusSaver = onOpenStatusSaver,
            onOpenPlaylists = onOpenPlaylists,
            onOpenCleaner = onOpenCleaner,
            onOpenPrivacy = onOpenPrivacy,
            onOpenFileManager = onOpenFileManager,
            onOpenRecycleBin = onOpenRecycleBin
        )

        Spacer(Modifier.height(6.dp))

        // Content body
        when {
            !uiState.hasPermission -> {
                PermissionRequestCard(
                    onGrantClick = onRequestPermission,
                    onPickVideoClick = onOpenVideoPicker
                )
            }
            uiState.visibleFolders.isEmpty() && uiState.isScanning -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = tokens.accent)
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.scanning_storage),
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.textSecondary
                        )
                    }
                }
            }
            uiState.visibleFolders.isEmpty() -> {
                EmptyFoldersState(
                    isSearching = uiState.searchQuery.isNotBlank(),
                    onOpenPicker = onOpenVideoPicker,
                    onRefresh = onRefresh
                )
            }
            uiState.preferences.isGridView -> {
                val cardSize = uiState.preferences.folderCardSize
                val gridSpacing = when (cardSize) {
                    FolderCardSize.COMPACT -> 8.dp
                    FolderCardSize.MEDIUM -> 12.dp
                    FolderCardSize.LARGE -> 14.dp
                }
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = if (cardSize == FolderCardSize.LARGE) 172.dp else 152.dp),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 0.dp,
                        bottom = bottomPaddingDp.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(gridSpacing),
                    verticalArrangement = Arrangement.spacedBy(gridSpacing),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("folder_grid")
                ) {
                    items(
                        items = uiState.visibleFolders,
                        key = { it.id }
                    ) { folder ->
                        val customIconConfig = if (uiState.preferences.applyFolderIconToAll) {
                            FolderIconConfig(uiState.preferences.folderIconTheme, uiState.preferences.folderIconShape)
                        } else {
                            uiState.preferences.customFolderIcons[folder.id]
                        }
                        FolderGridCard(
                            folder = folder,
                            cardSize = cardSize,
                            customIconConfig = customIconConfig,
                            isHidden = folder.id in uiState.preferences.hiddenFolderIds,
                            showCount = uiState.preferences.showVideoCounts,
                            showSize = uiState.preferences.showFolderSize,
                            showDate = uiState.preferences.showFolderDate,
                            showBadge = uiState.preferences.showStorageBadges,
                            onClick = { onFolderClick(folder) },
                            onCustomizeIcon = { onCustomizeFolderIcon(folder) },
                            onRename = { renameTargetFolder = folder },
                            onShare = { ShareHelper.shareMultipleVideos(context, folder.videos.map { it.uriString }, folder.name) },
                            onInfo = { infoTargetFolder = folder },
                            onDelete = { deleteTargetFolder = folder },
                            onToggleHide = { onToggleHideFolder(folder.id) },
                            onMoveToPrivate = { onMoveFolderToPrivate(folder.id) }
                        )
                    }
                }
            }
            else -> {
                val cardSize = uiState.preferences.folderCardSize
                val listSpacing = when (cardSize) {
                    FolderCardSize.COMPACT -> 8.dp
                    FolderCardSize.MEDIUM -> 10.dp
                    FolderCardSize.LARGE -> 12.dp
                }
                LazyColumn(
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 0.dp,
                        bottom = bottomPaddingDp.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(listSpacing),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("folder_list")
                ) {
                    items(
                        items = uiState.visibleFolders,
                        key = { it.id }
                    ) { folder ->
                        val customIconConfig = if (uiState.preferences.applyFolderIconToAll) {
                            FolderIconConfig(uiState.preferences.folderIconTheme, uiState.preferences.folderIconShape)
                        } else {
                            uiState.preferences.customFolderIcons[folder.id]
                        }
                        FolderListRow(
                            folder = folder,
                            cardSize = cardSize,
                            customIconConfig = customIconConfig,
                            isHidden = folder.id in uiState.preferences.hiddenFolderIds,
                            showCount = uiState.preferences.showVideoCounts,
                            showSize = uiState.preferences.showFolderSize,
                            showDate = uiState.preferences.showFolderDate,
                            showBadge = uiState.preferences.showStorageBadges,
                            onClick = { onFolderClick(folder) },
                            onCustomizeIcon = { onCustomizeFolderIcon(folder) },
                            onRename = { renameTargetFolder = folder },
                            onShare = { ShareHelper.shareMultipleVideos(context, folder.videos.map { it.uriString }, folder.name) },
                            onInfo = { infoTargetFolder = folder },
                            onDelete = { deleteTargetFolder = folder },
                            onToggleHide = { onToggleHideFolder(folder.id) },
                            onMoveToPrivate = { onMoveFolderToPrivate(folder.id) }
                        )
                    }
                }
            }
        }
    }

    renameTargetFolder?.let { folder ->
        RenameTextDialog(
            title = stringResource(R.string.rename_folder),
            initialValue = folder.name,
            onConfirm = { newName ->
                onRenameFolder(folder.id, newName)
                renameTargetFolder = null
            },
            onDismiss = { renameTargetFolder = null }
        )
    }

    infoTargetFolder?.let { folder ->
        AlertDialog(
            onDismissRequest = { infoTargetFolder = null },
            containerColor = tokens.glassStrongSurface,
            title = { Text(stringResource(R.string.folder_info), color = tokens.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${stringResource(R.string.info_name)}: ${folder.name}", style = MaterialTheme.typography.bodyMedium, color = tokens.textPrimary)
                    Text(
                        "${stringResource(R.string.info_storage)}: ${stringResource(if (folder.storageType == com.example.model.StorageType.SD_CARD) R.string.badge_sd_card else R.string.badge_internal)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.textPrimary
                    )
                    Text(
                        if (folder.videoCount == 1) stringResource(R.string.videos_count_one) else stringResource(R.string.videos_count_many, folder.videoCount),
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.textSecondary
                    )
                    Text("${stringResource(R.string.info_size)}: ${FormatUtils.formatFileSize(folder.totalSizeBytes)}", style = MaterialTheme.typography.bodyMedium, color = tokens.textPrimary)
                    if (folder.path.isNotBlank()) {
                        Text("${stringResource(R.string.info_path)}: ${folder.path}", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { infoTargetFolder = null }) {
                    Text(stringResource(R.string.done), color = tokens.accent)
                }
            }
        )
    }

    deleteTargetFolder?.let { folder ->
        AlertDialog(
            onDismissRequest = { deleteTargetFolder = null },
            containerColor = tokens.glassStrongSurface,
            title = { Text(stringResource(R.string.delete_folder), color = tokens.textPrimary) },
            text = {
                Text(
                    stringResource(R.string.delete_folder_confirm, folder.videoCount, folder.name),
                    color = tokens.textSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteFolder(folder)
                    deleteTargetFolder = null
                }) {
                    Text(stringResource(R.string.delete), color = DangerColor, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTargetFolder = null }) {
                    Text(stringResource(R.string.cancel), color = tokens.textSecondary)
                }
            }
        )
    }
}

@Composable
fun RenameTextDialog(
    title: String,
    initialValue: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalNxTheme.current
    var text by remember(initialValue) { mutableStateOf(initialValue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = tokens.glassStrongSurface,
        title = { Text(title, color = tokens.textPrimary) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("rename_input")
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    if (text.isNotBlank()) onConfirm(text.trim())
                },
                colors = ButtonDefaults.buttonColors(containerColor = tokens.accent, contentColor = tokens.onAccent)
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel), color = tokens.textSecondary)
            }
        }
    )
}

@Composable
private fun SortMenuEntry(label: String, selected: Boolean, onClick: () -> Unit) {
    val tokens = LocalNxTheme.current
    DropdownMenuItem(
        text = {
            Text(
                text = label,
                color = if (selected) tokens.accent else tokens.textPrimary,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
            )
        },
        onClick = onClick
    )
}

private data class PastelFolderStyle(val container: Color, val border: Color, val tint: Color)

private fun folderPastelPalette(folderName: String, folderId: String, isLight: Boolean): PastelFolderStyle {
    val lower = folderName.lowercase()
    val lightStyles = listOf(
        PastelFolderStyle(Color(0xFFF6E8FA), Color(0xFFE8A4F5), Color(0xFFE855E8)), // soft magenta/pink (like BLACKHOLE)
        PastelFolderStyle(Color(0xFFDCF6F7), Color(0xFF8BE2E6), Color(0xFF0FB5B5)), // soft mint-cyan (like Camera)
        PastelFolderStyle(Color(0xFFFFEFE3), Color(0xFFFDCBA5), Color(0xFFF58220)), // soft peach-orange (like Flow)
        PastelFolderStyle(Color(0xFFD9F7EC), Color(0xFF8EE5C7), Color(0xFF10B981)), // soft emerald (like Gopal Bhar)
        PastelFolderStyle(Color(0xFFFDE6EA), Color(0xFFF9B2BE), Color(0xFFF2556E)), // soft coral-red (like Jack Clip)
        PastelFolderStyle(Color(0xFFFEF4D6), Color(0xFFF7DB8B), Color(0xFFEAB308))  // soft butter-amber (like momy 3d)
    )
    val index = when {
        "camera" in lower -> 1
        "download" in lower -> 2
        "movie" in lower || "video" in lower -> 3
        else -> kotlin.math.abs(folderId.hashCode()) % lightStyles.size
    }
    val style = lightStyles[index]
    return if (isLight) style
    else PastelFolderStyle(style.tint.copy(alpha = 0.16f), style.tint.copy(alpha = 0.42f), style.tint.copy(alpha = 0.95f))
}

@Composable
private fun PastelFolderBox(
    folder: VideoFolder,
    isHidden: Boolean,
    boxSize: androidx.compose.ui.unit.Dp,
    iconSize: androidx.compose.ui.unit.Dp,
    cornerRadius: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier
) {
    val tokens = LocalNxTheme.current
    val pastel = remember(folder.name, folder.id, tokens.isLight) {
        folderPastelPalette(folder.name, folder.id, tokens.isLight)
    }
    val iconGlyph = if ("camera" in folder.name.lowercase()) Icons.Rounded.PhotoCamera else Icons.Rounded.Folder
    val outerShape = RoundedCornerShape(cornerRadius)
    val innerShape = RoundedCornerShape((cornerRadius - 3.dp).coerceAtLeast(8.dp))

    Box(
        modifier = modifier
            .size(boxSize)
            .clip(outerShape)
            .background(if (isHidden) tokens.textTertiary.copy(alpha = 0.10f) else pastel.container.copy(alpha = 0.55f))
            .border(1.dp, if (isHidden) tokens.textTertiary.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.85f), outerShape)
            .padding(3.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(innerShape)
                .background(if (isHidden) tokens.textTertiary.copy(alpha = 0.14f) else pastel.container)
                .border(1.dp, if (isHidden) tokens.textTertiary.copy(alpha = 0.28f) else pastel.border, innerShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = iconGlyph,
                contentDescription = null,
                tint = if (isHidden) tokens.textTertiary else pastel.tint,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

@Composable
private fun buildFolderMetadataLine(
    folder: VideoFolder,
    showCount: Boolean,
    showSize: Boolean,
    showDate: Boolean
): String {
    val countText = if (showCount) {
        if (folder.videoCount == 1) stringResource(R.string.videos_count_one)
        else stringResource(R.string.videos_count_many, folder.videoCount)
    } else null
    val sizeText = if (showSize) FormatUtils.formatFileSize(folder.totalSizeBytes) else null
    val dateText = if (showDate && folder.latestDateSec > 0L) FormatUtils.formatShortDate(folder.latestDateSec) else null
    return listOfNotNull(countText, sizeText, dateText).joinToString(" • ")
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FolderListRow(
    folder: VideoFolder,
    cardSize: FolderCardSize,
    customIconConfig: FolderIconConfig?,
    isHidden: Boolean,
    showCount: Boolean,
    showSize: Boolean,
    showDate: Boolean,
    showBadge: Boolean,
    onClick: () -> Unit,
    onCustomizeIcon: () -> Unit,
    onRename: () -> Unit,
    onShare: () -> Unit,
    onInfo: () -> Unit,
    onDelete: () -> Unit,
    onToggleHide: () -> Unit,
    onMoveToPrivate: () -> Unit
) {
    val tokens = LocalNxTheme.current
    var menuExpanded by remember { mutableStateOf(false) }

    val iconBoxSize = when (cardSize) {
        FolderCardSize.COMPACT -> 44.dp
        FolderCardSize.MEDIUM -> 54.dp
        FolderCardSize.LARGE -> 64.dp
    }
    val iconGlyphSize = when (cardSize) {
        FolderCardSize.COMPACT -> 22.dp
        FolderCardSize.MEDIUM -> 26.dp
        FolderCardSize.LARGE -> 30.dp
    }
    val iconCorner = when (cardSize) {
        FolderCardSize.COMPACT -> 13.dp
        FolderCardSize.MEDIUM -> 15.dp
        FolderCardSize.LARGE -> 18.dp
    }
    val verticalPad = when (cardSize) {
        FolderCardSize.COMPACT -> 10.dp
        FolderCardSize.MEDIUM -> 13.dp
        FolderCardSize.LARGE -> 16.dp
    }
    val titleStyle = when (cardSize) {
        FolderCardSize.COMPACT -> MaterialTheme.typography.titleSmall
        FolderCardSize.MEDIUM -> MaterialTheme.typography.titleMedium
        FolderCardSize.LARGE -> MaterialTheme.typography.titleLarge
    }
    val metadataLine = buildFolderMetadataLine(folder, showCount, showSize, showDate)

    GlassContainer(
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = { menuExpanded = true }
            )
            .testTag("folder_row_${folder.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = verticalPad, bottom = verticalPad),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (customIconConfig != null) {
                CustomFolderIconBadge(
                    config = customIconConfig,
                    boxSize = iconBoxSize,
                    iconSize = iconGlyphSize,
                    cornerRadius = iconCorner,
                    isHidden = isHidden
                )
            } else {
                PastelFolderBox(
                    folder = folder,
                    isHidden = isHidden,
                    boxSize = iconBoxSize,
                    iconSize = iconGlyphSize,
                    cornerRadius = iconCorner
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = folder.name,
                        style = titleStyle,
                        fontWeight = FontWeight.Bold,
                        color = if (isHidden) tokens.textSecondary else tokens.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isHidden) {
                        Icon(
                            imageVector = Icons.Rounded.VisibilityOff,
                            contentDescription = null,
                            tint = tokens.textTertiary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                if (metadataLine.isNotEmpty() || showBadge) {
                    Spacer(Modifier.height(if (cardSize == FolderCardSize.COMPACT) 2.dp else 3.dp))
                    if (cardSize == FolderCardSize.COMPACT) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (metadataLine.isNotEmpty()) {
                                Text(
                                    text = metadataLine,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = tokens.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                            }
                            if (showBadge) {
                                StorageBadge(storageType = folder.storageType)
                            }
                        }
                    } else {
                        if (metadataLine.isNotEmpty()) {
                            Text(
                                text = metadataLine,
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (showBadge) {
                            Spacer(Modifier.height(5.dp))
                            StorageBadge(storageType = folder.storageType)
                        }
                    }
                }
            }
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(
                        imageVector = Icons.Rounded.MoreHoriz,
                        contentDescription = stringResource(R.string.action_more),
                        tint = tokens.textTertiary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = tokens.glassStrongSurface
                ) {
                    DropdownMenuItem(
                        leadingIcon = { Icon(Icons.Rounded.Palette, null, tint = tokens.iconTint) },
                        text = { Text(stringResource(R.string.folder_icon_style_title), color = tokens.textPrimary) },
                        onClick = { menuExpanded = false; onCustomizeIcon() }
                    )
                    DropdownMenuItem(
                        leadingIcon = { Icon(Icons.Rounded.Edit, null, tint = tokens.iconTint) },
                        text = { Text(stringResource(R.string.rename), color = tokens.textPrimary) },
                        onClick = { menuExpanded = false; onRename() }
                    )
                    DropdownMenuItem(
                        leadingIcon = { Icon(Icons.Rounded.Share, null, tint = tokens.iconTint) },
                        text = { Text(stringResource(R.string.action_share), color = tokens.textPrimary) },
                        onClick = { menuExpanded = false; onShare() }
                    )
                    DropdownMenuItem(
                        leadingIcon = { Icon(Icons.Rounded.Info, null, tint = tokens.iconTint) },
                        text = { Text(stringResource(R.string.folder_info), color = tokens.textPrimary) },
                        onClick = { menuExpanded = false; onInfo() }
                    )
                    DropdownMenuItem(
                        leadingIcon = {
                            Icon(
                                imageVector = if (isHidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                contentDescription = null,
                                tint = tokens.iconTint
                            )
                        },
                        text = {
                            Text(
                                text = if (isHidden) stringResource(R.string.unhide_folder) else stringResource(R.string.hide_folder),
                                color = tokens.textPrimary
                            )
                        },
                        onClick = { menuExpanded = false; onToggleHide() }
                    )
                    DropdownMenuItem(
                        leadingIcon = {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = tokens.iconTint)
                        },
                        text = { Text(stringResource(R.string.lock_in_private), color = tokens.textPrimary) },
                        onClick = { menuExpanded = false; onMoveToPrivate() }
                    )
                    DropdownMenuItem(
                        leadingIcon = {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = DangerColor)
                        },
                        text = { Text(stringResource(R.string.move_to_bin), color = DangerColor) },
                        onClick = { menuExpanded = false; onDelete() }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FolderGridCard(
    folder: VideoFolder,
    cardSize: FolderCardSize,
    customIconConfig: FolderIconConfig?,
    isHidden: Boolean,
    showCount: Boolean,
    showSize: Boolean,
    showDate: Boolean,
    showBadge: Boolean,
    onClick: () -> Unit,
    onCustomizeIcon: () -> Unit,
    onRename: () -> Unit,
    onShare: () -> Unit,
    onInfo: () -> Unit,
    onDelete: () -> Unit,
    onToggleHide: () -> Unit,
    onMoveToPrivate: () -> Unit
) {
    val tokens = LocalNxTheme.current
    var menuExpanded by remember { mutableStateOf(false) }
    val iconBoxSize = when (cardSize) {
        FolderCardSize.COMPACT -> 44.dp
        FolderCardSize.MEDIUM -> 54.dp
        FolderCardSize.LARGE -> 64.dp
    }
    val metadataLine = buildFolderMetadataLine(folder, showCount, showSize, showDate)

    GlassContainer(
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = { menuExpanded = true })
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (cardSize == FolderCardSize.COMPACT) 10.dp else 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                if (customIconConfig != null) {
                    CustomFolderIconBadge(
                        config = customIconConfig,
                        boxSize = iconBoxSize,
                        iconSize = iconBoxSize * 0.48f,
                        cornerRadius = 15.dp,
                        isHidden = isHidden,
                        modifier = Modifier.align(Alignment.Center)
                    )
                } else {
                    PastelFolderBox(
                        folder = folder,
                        isHidden = isHidden,
                        boxSize = iconBoxSize,
                        iconSize = iconBoxSize * 0.48f,
                        cornerRadius = 15.dp,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                Box(modifier = Modifier.align(Alignment.TopEnd)) {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(
                            imageVector = Icons.Rounded.MoreHoriz,
                            contentDescription = stringResource(R.string.action_more),
                            tint = tokens.textTertiary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = tokens.glassStrongSurface
                    ) {
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Rounded.Palette, null, tint = tokens.iconTint) },
                            text = { Text(stringResource(R.string.folder_icon_style_title), color = tokens.textPrimary) },
                            onClick = { menuExpanded = false; onCustomizeIcon() }
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Rounded.Edit, null, tint = tokens.iconTint) },
                            text = { Text(stringResource(R.string.rename), color = tokens.textPrimary) },
                            onClick = { menuExpanded = false; onRename() }
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Rounded.Share, null, tint = tokens.iconTint) },
                            text = { Text(stringResource(R.string.action_share), color = tokens.textPrimary) },
                            onClick = { menuExpanded = false; onShare() }
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Rounded.Info, null, tint = tokens.iconTint) },
                            text = { Text(stringResource(R.string.folder_info), color = tokens.textPrimary) },
                            onClick = { menuExpanded = false; onInfo() }
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(if (isHidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff, null, tint = tokens.iconTint) },
                            text = {
                                Text(
                                    if (isHidden) stringResource(R.string.unhide_folder) else stringResource(R.string.hide_folder),
                                    color = tokens.textPrimary
                                )
                            },
                            onClick = { menuExpanded = false; onToggleHide() }
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Rounded.Lock, null, tint = tokens.iconTint) },
                            text = { Text(stringResource(R.string.lock_in_private), color = tokens.textPrimary) },
                            onClick = { menuExpanded = false; onMoveToPrivate() }
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null, tint = DangerColor) },
                            text = { Text(stringResource(R.string.move_to_bin), color = DangerColor) },
                            onClick = { menuExpanded = false; onDelete() }
                        )
                    }
                }
            }
            Spacer(Modifier.height(if (cardSize == FolderCardSize.COMPACT) 6.dp else 10.dp))
            Text(
                text = folder.name,
                style = if (cardSize == FolderCardSize.LARGE) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = tokens.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            if (metadataLine.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = metadataLine,
                    style = MaterialTheme.typography.labelMedium,
                    color = tokens.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
            if (showBadge) {
                Spacer(Modifier.height(6.dp))
                StorageBadge(storageType = folder.storageType)
            }
        }
    }
}

@Composable
private fun PermissionRequestCard(
    onGrantClick: () -> Unit,
    onPickVideoClick: () -> Unit
) {
    val tokens = LocalNxTheme.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        GlassContainer(
            shape = RoundedCornerShape(24.dp),
            strong = true,
            accentBorder = true,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                GlowingFolderIcon(size = 64.dp, tint = tokens.accent)
                Spacer(Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.permission_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = tokens.textPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.permission_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = onGrantClick,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.accent,
                        contentColor = tokens.onAccent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("grant_permission_button")
                ) {
                    Text(
                        text = stringResource(R.string.grant_permission),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onPickVideoClick,
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pick_video_permission_fallback")
                ) {
                    Icon(Icons.Rounded.FileOpen, contentDescription = null, tint = tokens.iconTint, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.open_video_file), color = tokens.textPrimary)
                }
            }
        }
    }
}

@Composable
private fun EmptyFoldersState(
    isSearching: Boolean,
    onOpenPicker: () -> Unit,
    onRefresh: () -> Unit
) {
    val tokens = LocalNxTheme.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(tokens.glassSurfaceTop)
                    .border(1.dp, tokens.glassBorder, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isSearching) Icons.Rounded.Search else Icons.Rounded.FolderOff,
                    contentDescription = null,
                    tint = tokens.accent,
                    modifier = Modifier.size(32.dp)
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(if (isSearching) R.string.empty_search_title else R.string.empty_folders_title),
                style = MaterialTheme.typography.titleMedium,
                color = tokens.textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(if (isSearching) R.string.empty_search_desc else R.string.empty_folders_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textSecondary,
                textAlign = TextAlign.Center
            )
            if (!isSearching) {
                Spacer(Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onOpenPicker,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tokens.accent,
                            contentColor = tokens.onAccent
                        )
                    ) {
                        Icon(Icons.Rounded.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.open_video_file))
                    }
                    OutlinedButton(onClick = onRefresh, shape = CircleShape) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = tokens.textPrimary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.refresh), color = tokens.textPrimary)
                    }
                }
            }
        }
    }
}
