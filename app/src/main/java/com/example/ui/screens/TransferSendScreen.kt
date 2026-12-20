package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.AudioArtworkLoader
import com.example.data.TransferMediaScanner
import com.example.model.AudioTrack
import com.example.model.FileEntry
import com.example.model.InstalledAppInfo
import com.example.model.PhotoItem
import com.example.model.SendCategoryTab
import com.example.model.TransferPayloadItem
import com.example.model.TransferPayloadType
import com.example.model.VideoItem
import com.example.ui.theme.GlassContainer
import com.example.ui.theme.LocalNxTheme
import com.example.util.FormatUtils
import com.example.util.VideoThumbnailBox
import kotlinx.coroutines.launch
import java.io.File

private val SendOcean = Color(0xFF0284C7)
private val SendCyan = Color(0xFF00E5FF)

@Composable
fun TransferSendScreen(
    videos: List<VideoItem>,
    audioTracks: List<AudioTrack>,
    onBack: () -> Unit,
    onSendSelected: (List<TransferPayloadItem>) -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalNxTheme.current
    val scope = rememberCoroutineScope()

    var activeTab by remember { mutableStateOf(SendCategoryTab.VIDEOS) }
    var searchQuery by remember { mutableStateOf("") }

    // Unified selection map keyed by unique payload id
    val selectedMap = remember { mutableStateMapOf<String, TransferPayloadItem>() }

    // Category states
    var photos by remember { mutableStateOf<List<PhotoItem>>(emptyList()) }
    var isLoadingPhotos by remember { mutableStateOf(false) }
    val imagePermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_IMAGES
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
    var hasImagePermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, imagePermission) == PackageManager.PERMISSION_GRANTED
        )
    }

    var apps by remember { mutableStateOf<List<InstalledAppInfo>>(emptyList()) }
    var isLoadingApps by remember { mutableStateOf(false) }

    var currentDirPath by remember { mutableStateOf(TransferMediaScanner.defaultRootDirectory().absolutePath) }
    var dirEntries by remember { mutableStateOf<List<FileEntry>>(emptyList()) }
    var isLoadingFiles by remember { mutableStateOf(false) }

    val imagePermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasImagePermission = granted
        if (granted) {
            scope.launch {
                isLoadingPhotos = true
                photos = TransferMediaScanner.scanPhotos(context)
                isLoadingPhotos = false
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 50)
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val resolved = TransferMediaScanner.resolvePickedPhotoUris(context, uris)
                photos = (resolved + photos).distinctBy { it.uriString }
                resolved.forEach { p ->
                    val payload = TransferPayloadItem(
                        id = "photo_${p.id}_${p.sizeBytes}",
                        title = p.displayName,
                        fileName = p.displayName,
                        uriString = p.uriString,
                        sizeBytes = p.sizeBytes,
                        mimeType = p.mimeType,
                        payloadType = TransferPayloadType.PHOTO
                    )
                    selectedMap[payload.id] = payload
                }
            }
        }
    }

    val docPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                uris.forEachIndexed { idx, uri ->
                    val resolved = TransferMediaScanner.resolvePickedPhotoUris(context, listOf(uri)).firstOrNull()
                    if (resolved != null) {
                        val payload = TransferPayloadItem(
                            id = "doc_${uri.toString().hashCode()}_$idx",
                            title = resolved.displayName,
                            fileName = resolved.displayName,
                            uriString = resolved.uriString,
                            sizeBytes = resolved.sizeBytes,
                            mimeType = resolved.mimeType,
                            payloadType = TransferPayloadType.fromMimeAndName(resolved.mimeType, resolved.displayName)
                        )
                        selectedMap[payload.id] = payload
                    }
                }
            }
        }
    }

    LaunchedEffect(activeTab, hasImagePermission) {
        when (activeTab) {
            SendCategoryTab.PHOTOS -> if (hasImagePermission && photos.isEmpty()) {
                isLoadingPhotos = true
                photos = TransferMediaScanner.scanPhotos(context)
                isLoadingPhotos = false
            }
            SendCategoryTab.APPS -> if (apps.isEmpty()) {
                isLoadingApps = true
                apps = TransferMediaScanner.scanInstalledApps(context)
                isLoadingApps = false
            }
            SendCategoryTab.FILES -> {
                isLoadingFiles = true
                dirEntries = TransferMediaScanner.listDirectory(currentDirPath)
                isLoadingFiles = false
            }
            else -> Unit
        }
    }

    LaunchedEffect(currentDirPath) {
        if (activeTab == SendCategoryTab.FILES) {
            isLoadingFiles = true
            dirEntries = TransferMediaScanner.listDirectory(currentDirPath)
            isLoadingFiles = false
        }
    }

    BackHandler {
        val rootPath = TransferMediaScanner.defaultRootDirectory().absolutePath
        if (activeTab == SendCategoryTab.FILES && currentDirPath != rootPath) {
            val parent = File(currentDirPath).parent
            if (parent != null) {
                currentDirPath = parent
                return@BackHandler
            }
        }
        onBack()
    }

    val selectedTotalBytes = selectedMap.values.sumOf { it.sizeBytes.coerceAtLeast(0L) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(bottom = if (selectedMap.isNotEmpty()) 88.dp else 12.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("send_back_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = tokens.textPrimary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Send Files",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = tokens.textPrimary
                    )
                    Text(
                        text = "Select Videos, Photos, Audio, Apps or Files",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textSecondary
                    )
                }
            }

            // Compact Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                singleLine = true,
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = tokens.textSecondary, modifier = Modifier.size(18.dp)) },
                placeholder = { Text("Search ${activeTab.name.lowercase()}…", fontSize = 13.sp) },
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .height(50.dp)
                    .testTag("send_search_input")
            )

            Spacer(Modifier.height(8.dp))

            // SHAREit-Style Category Tabs
            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val tabs = listOf(
                    Triple(SendCategoryTab.VIDEOS, "Videos", Icons.Rounded.VideoLibrary),
                    Triple(SendCategoryTab.PHOTOS, "Photos", Icons.Rounded.Image),
                    Triple(SendCategoryTab.AUDIO, "Audio", Icons.Rounded.MusicNote),
                    Triple(SendCategoryTab.APPS, "Apps", Icons.Rounded.Android),
                    Triple(SendCategoryTab.FILES, "Files", Icons.Rounded.Folder)
                )
                items(tabs, key = { it.first.name }) { (tab, label, icon) ->
                    val selected = activeTab == tab
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                if (selected) Brush.horizontalGradient(listOf(SendOcean, SendCyan))
                                else Brush.horizontalGradient(listOf(tokens.glassSurfaceTop, tokens.glassSurfaceBottom))
                            )
                            .border(
                                width = 1.dp,
                                color = if (selected) Color.White.copy(alpha = 0.65f) else tokens.glassBorder,
                                shape = CircleShape
                            )
                            .clickable { activeTab = tab }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .testTag("send_tab_${tab.name.lowercase()}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (selected) Color.White else SendOcean,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = label,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) Color.White else tokens.textPrimary
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Active Tab Content
            val q = searchQuery.trim().lowercase()
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (activeTab) {
                    SendCategoryTab.VIDEOS -> {
                        val filtered = remember(videos, q) {
                            if (q.isBlank()) videos else videos.filter {
                                it.title.lowercase().contains(q) || it.folderName.lowercase().contains(q)
                            }
                        }
                        if (filtered.isEmpty()) {
                            EmptyCategoryHint(icon = Icons.Rounded.VideoLibrary, text = "No videos found on device.")
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(filtered, key = { it.uriString }) { video ->
                                    val pid = "video_${video.id}_${video.sizeBytes}"
                                    val isSel = pid in selectedMap
                                    val toggle = {
                                        if (isSel) selectedMap.remove(pid)
                                        else selectedMap[pid] = TransferPayloadItem(
                                            id = pid,
                                            title = video.title,
                                            fileName = video.displayName.ifBlank { "${video.title}.mp4" },
                                            uriString = video.uriString,
                                            sizeBytes = video.sizeBytes,
                                            mimeType = video.mimeType.ifBlank { "video/mp4" },
                                            payloadType = TransferPayloadType.VIDEO
                                        )
                                    }
                                    GlassContainer(
                                        shape = RoundedCornerShape(14.dp),
                                        accentBorder = isSel,
                                        modifier = Modifier.fillMaxWidth().clickable { toggle() }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(56.dp, 42.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(Color.Black.copy(alpha = 0.2f))
                                            ) {
                                                VideoThumbnailBox(
                                                    uriString = video.uriString,
                                                    videoId = video.id,
                                                    showThumbnail = true,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                                if (video.durationMs > 0L) {
                                                    Text(
                                                        text = FormatUtils.formatDuration(video.durationMs),
                                                        fontSize = 9.sp,
                                                        color = Color.White,
                                                        modifier = Modifier
                                                            .align(Alignment.BottomEnd)
                                                            .padding(2.dp)
                                                            .clip(RoundedCornerShape(4.dp))
                                                            .background(Color.Black.copy(alpha = 0.65f))
                                                            .padding(horizontal = 3.dp)
                                                    )
                                                }
                                            }
                                            Spacer(Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = video.title,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = tokens.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    fontSize = 13.sp
                                                )
                                                Text(
                                                    text = "${FormatUtils.formatFileSize(video.sizeBytes)} · ${video.folderName}",
                                                    fontSize = 11.sp,
                                                    color = tokens.textSecondary,
                                                    maxLines = 1
                                                )
                                            }
                                            Checkbox(checked = isSel, onCheckedChange = { toggle() })
                                        }
                                    }
                                }
                            }
                        }
                    }

                    SendCategoryTab.PHOTOS -> {
                        val filtered = remember(photos, q) {
                            if (q.isBlank()) photos else photos.filter { it.displayName.lowercase().contains(q) }
                        }
                        Column(modifier = Modifier.fillMaxSize()) {
                            if (!hasImagePermission) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { imagePermLauncher.launch(imagePermission) },
                                        colors = ButtonDefaults.buttonColors(containerColor = SendOcean, contentColor = Color.White),
                                        shape = CircleShape,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Allow Photos", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        shape = CircleShape,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Pick Photos", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            if (isLoadingPhotos) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(color = SendOcean)
                                }
                            } else if (filtered.isEmpty()) {
                                EmptyCategoryHint(
                                    icon = Icons.Rounded.Image,
                                    text = if (hasImagePermission) "No photos found." else "Grant photo access or use Pick Photos."
                                )
                            } else {
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(3),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    items(filtered, key = { it.uriString }) { photo ->
                                        val pid = "photo_${photo.id}_${photo.sizeBytes}"
                                        val isSel = pid in selectedMap
                                        val toggle: () -> Unit = {
                                            if (isSel) {
                                                selectedMap.remove(pid)
                                            } else {
                                                selectedMap[pid] = TransferPayloadItem(
                                                    id = pid,
                                                    title = photo.displayName,
                                                    fileName = photo.displayName,
                                                    uriString = photo.uriString,
                                                    sizeBytes = photo.sizeBytes,
                                                    mimeType = photo.mimeType,
                                                    payloadType = TransferPayloadType.PHOTO
                                                )
                                            }
                                        }
                                        PhotoGridCell(
                                            photo = photo,
                                            isSelected = isSel,
                                            onClick = toggle
                                        )
                                    }
                                }
                            }
                        }
                    }

                    SendCategoryTab.AUDIO -> {
                        val filtered = remember(audioTracks, q) {
                            if (q.isBlank()) audioTracks else audioTracks.filter {
                                it.title.lowercase().contains(q) || it.artist.lowercase().contains(q)
                            }
                        }
                        if (filtered.isEmpty()) {
                            EmptyCategoryHint(icon = Icons.Rounded.MusicNote, text = "No audio tracks found on device.")
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(filtered, key = { it.uriString }) { track ->
                                    val pid = "audio_${track.id}_${track.sizeBytes}"
                                    val isSel = pid in selectedMap
                                    val toggle = {
                                        if (isSel) selectedMap.remove(pid)
                                        else selectedMap[pid] = TransferPayloadItem(
                                            id = pid,
                                            title = track.title,
                                            fileName = "${track.title}.${track.extension.lowercase().ifBlank { "mp3" }}",
                                            uriString = track.uriString,
                                            sizeBytes = track.sizeBytes,
                                            mimeType = track.mimeType.ifBlank { "audio/mpeg" },
                                            payloadType = TransferPayloadType.AUDIO
                                        )
                                    }
                                    GlassContainer(
                                        shape = RoundedCornerShape(14.dp),
                                        accentBorder = isSel,
                                        modifier = Modifier.fillMaxWidth().clickable { toggle() }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            AudioThumbBox(track = track)
                                            Spacer(Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = track.title,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = tokens.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    fontSize = 13.sp
                                                )
                                                Text(
                                                    text = "${track.artist} · ${FormatUtils.formatFileSize(track.sizeBytes)}",
                                                    fontSize = 11.sp,
                                                    color = tokens.textSecondary,
                                                    maxLines = 1
                                                )
                                            }
                                            Checkbox(checked = isSel, onCheckedChange = { toggle() })
                                        }
                                    }
                                }
                            }
                        }
                    }

                    SendCategoryTab.APPS -> {
                        val filtered = remember(apps, q) {
                            if (q.isBlank()) apps else apps.filter {
                                it.appName.lowercase().contains(q) || it.packageName.lowercase().contains(q)
                            }
                        }
                        if (isLoadingApps) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = SendOcean)
                            }
                        } else if (filtered.isEmpty()) {
                            EmptyCategoryHint(icon = Icons.Rounded.Android, text = "No user-installed apps available.")
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(filtered, key = { it.packageName }) { app ->
                                    val pid = "app_${app.packageName}_${app.sizeBytes}"
                                    val isSel = pid in selectedMap
                                    val apkFileName = "${app.appName.replace(Regex("[^a-zA-Z0-9._-]"), "_")}.apk"
                                    val toggle = {
                                        if (isSel) selectedMap.remove(pid)
                                        else selectedMap[pid] = TransferPayloadItem(
                                            id = pid,
                                            title = app.appName,
                                            fileName = apkFileName,
                                            uriString = "file://${app.apkPath}",
                                            sizeBytes = app.sizeBytes,
                                            mimeType = "application/vnd.android.package-archive",
                                            payloadType = TransferPayloadType.APP,
                                            localFilePath = app.apkPath
                                        )
                                    }
                                    GlassContainer(
                                        shape = RoundedCornerShape(14.dp),
                                        accentBorder = isSel,
                                        modifier = Modifier.fillMaxWidth().clickable { toggle() }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            AppIconBox(packageName = app.packageName)
                                            Spacer(Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = app.appName,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = tokens.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    fontSize = 13.sp
                                                )
                                                Text(
                                                    text = "${FormatUtils.formatFileSize(app.sizeBytes)} APK" +
                                                        if (app.versionName.isNotBlank()) " · v${app.versionName}" else "",
                                                    fontSize = 11.sp,
                                                    color = tokens.textSecondary,
                                                    maxLines = 1
                                                )
                                            }
                                            Checkbox(checked = isSel, onCheckedChange = { toggle() })
                                        }
                                    }
                                }
                            }
                        }
                    }

                    SendCategoryTab.FILES -> {
                        val filtered = remember(dirEntries, q) {
                            if (q.isBlank()) dirEntries else dirEntries.filter { it.name.lowercase().contains(q) }
                        }
                        Column(modifier = Modifier.fillMaxSize()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = currentDirPath,
                                    fontSize = 11.sp,
                                    color = tokens.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedButton(
                                    onClick = { docPickerLauncher.launch(arrayOf("*/*")) },
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    modifier = Modifier.height(34.dp)
                                ) {
                                    Text("Pick Any File", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            if (isLoadingFiles) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(color = SendOcean)
                                }
                            } else if (filtered.isEmpty()) {
                                EmptyCategoryHint(
                                    icon = Icons.Rounded.Folder,
                                    text = "Folder empty or restricted. Use 'Pick Any File' to browse Documents & ZIPs."
                                )
                            } else {
                                LazyColumn(
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    items(filtered, key = { it.path }) { entry ->
                                        val entryId = "file_${entry.path.hashCode()}_${entry.sizeBytes}"
                                        val isSel = entryId in selectedMap
                                        GlassContainer(
                                            shape = RoundedCornerShape(14.dp),
                                            accentBorder = isSel,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    if (entry.isDirectory) {
                                                        currentDirPath = entry.path
                                                    } else {
                                                        if (isSel) selectedMap.remove(entryId)
                                                        else selectedMap[entryId] = TransferPayloadItem(
                                                            id = entryId,
                                                            title = entry.name,
                                                            fileName = entry.name,
                                                            uriString = "file://${entry.path}",
                                                            sizeBytes = entry.sizeBytes,
                                                            mimeType = entry.mimeType,
                                                            payloadType = TransferPayloadType.fromMimeAndName(entry.mimeType, entry.name),
                                                            localFilePath = entry.path
                                                        )
                                                    }
                                                }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = if (entry.isDirectory) Icons.Rounded.Folder else Icons.AutoMirrored.Rounded.InsertDriveFile,
                                                    contentDescription = null,
                                                    tint = if (entry.isDirectory) Color(0xFFF59E0B) else SendOcean,
                                                    modifier = Modifier.size(28.dp)
                                                )
                                                Spacer(Modifier.width(10.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = entry.name,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = tokens.textPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        fontSize = 13.sp
                                                    )
                                                    Text(
                                                        text = if (entry.isDirectory) "${entry.childCount} items"
                                                        else FormatUtils.formatFileSize(entry.sizeBytes),
                                                        fontSize = 11.sp,
                                                        color = tokens.textSecondary
                                                    )
                                                }
                                                if (entry.isDirectory) {
                                                    OutlinedButton(
                                                        onClick = {
                                                            scope.launch {
                                                                val expanded = TransferMediaScanner.expandFileEntryToPayloads(entry)
                                                                expanded.forEach { p -> selectedMap[p.id] = p }
                                                            }
                                                        },
                                                        shape = CircleShape,
                                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                                        modifier = Modifier.height(32.dp)
                                                    ) {
                                                        Text("Add All", fontSize = 10.sp)
                                                    }
                                                } else {
                                                    Checkbox(
                                                        checked = isSel,
                                                        onCheckedChange = {
                                                            if (isSel) selectedMap.remove(entryId)
                                                            else selectedMap[entryId] = TransferPayloadItem(
                                                                id = entryId,
                                                                title = entry.name,
                                                                fileName = entry.name,
                                                                uriString = "file://${entry.path}",
                                                                sizeBytes = entry.sizeBytes,
                                                                mimeType = entry.mimeType,
                                                                payloadType = TransferPayloadType.fromMimeAndName(entry.mimeType, entry.name),
                                                                localFilePath = entry.path
                                                            )
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom Floating Bar showing Selected Count, Total Size, and "Send Now" button
        AnimatedVisibility(
            visible = selectedMap.isNotEmpty(),
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(14.dp, RoundedCornerShape(24.dp), ambientColor = SendOcean.copy(alpha = 0.4f))
                    .clip(RoundedCornerShape(24.dp))
                    .background(tokens.glassStrongSurface)
                    .border(1.dp, SendCyan.copy(alpha = 0.65f), RoundedCornerShape(24.dp))
                    .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${selectedMap.size} selected",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = tokens.textPrimary
                    )
                    Text(
                        text = FormatUtils.formatFileSize(selectedTotalBytes),
                        style = MaterialTheme.typography.labelSmall,
                        color = SendOcean,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Brush.horizontalGradient(listOf(SendOcean, SendCyan)))
                        .clickable { onSendSelected(selectedMap.values.toList()) }
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                        .testTag("send_now_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.QrCodeScanner, null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Text("Send Now", fontWeight = FontWeight.ExtraBold, color = Color.White, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun PhotoGridCell(
    photo: PhotoItem,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    var bmp by remember(photo.uriString) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(photo.uriString) {
        bmp = TransferMediaScanner.loadPhotoThumbnail(context, photo.uriString, 220)
    }
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black.copy(alpha = 0.08f))
            .border(
                width = if (isSelected) 2.2.dp else 0.6.dp,
                color = if (isSelected) SendCyan else Color.White.copy(alpha = 0.35f),
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
    ) {
        val loaded = bmp
        if (loaded != null) {
            Image(
                bitmap = loaded.asImageBitmap(),
                contentDescription = photo.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Image,
                contentDescription = null,
                tint = Color.Gray,
                modifier = Modifier.align(Alignment.Center).size(26.dp)
            )
        }
        Icon(
            imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = if (isSelected) "Selected" else "Not selected",
            tint = if (isSelected) SendCyan else Color.White.copy(alpha = 0.85f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(5.dp)
                .size(20.dp)
        )
    }
}

@Composable
private fun AppIconBox(packageName: String) {
    val context = LocalContext.current
    var iconBmp by remember(packageName) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(packageName) {
        iconBmp = TransferMediaScanner.loadAppIconBitmap(context, packageName, 96)
    }
    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.65f)),
        contentAlignment = Alignment.Center
    ) {
        val loaded = iconBmp
        if (loaded != null) {
            Image(
                bitmap = loaded.asImageBitmap(),
                contentDescription = packageName,
                modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp))
            )
        } else {
            Icon(Icons.Rounded.Android, null, tint = Color(0xFF10B981), modifier = Modifier.size(26.dp))
        }
    }
}

@Composable
private fun AudioThumbBox(track: AudioTrack) {
    val context = LocalContext.current
    var artBmp by remember(track.uriString) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(track.uriString) {
        artBmp = AudioArtworkLoader.loadArtwork(context, track.uriString, track.albumArtUri, 120)
    }
    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(Brush.linearGradient(listOf(SendOcean.copy(alpha = 0.25f), SendCyan.copy(alpha = 0.2f)))),
        contentAlignment = Alignment.Center
    ) {
        val loaded = artBmp
        if (loaded != null) {
            Image(
                bitmap = loaded.asImageBitmap(),
                contentDescription = track.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(Icons.Rounded.MusicNote, null, tint = SendOcean, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
private fun EmptyCategoryHint(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String
) {
    val tokens = LocalNxTheme.current
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, null, tint = SendOcean.copy(alpha = 0.55f), modifier = Modifier.size(48.dp))
        Spacer(Modifier.height(10.dp))
        Text(text = text, color = tokens.textSecondary, style = MaterialTheme.typography.bodyMedium)
    }
}
