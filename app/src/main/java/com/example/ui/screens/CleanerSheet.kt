package com.example.ui.screens

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileCopy
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.VideoItem
import com.example.ui.theme.DangerColor
import com.example.ui.theme.GlassContainer
import com.example.ui.theme.LocalNxTheme
import com.example.ui.theme.SoftIconBox
import com.example.util.FormatUtils
import com.example.util.VideoThumbnailCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private const val LARGE_VIDEO_THRESHOLD_BYTES = 100L * 1024L * 1024L // 100 MB

private enum class CleanerFilterTab { ALL, LARGE, DUPLICATES }

private data class DuplicateGroup(
    val sizeBytes: Long,
    val videos: List<VideoItem>
) {
    val reclaimableBytes: Long
        get() = if (videos.size > 1) sizeBytes * (videos.size - 1) else 0L
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CleanerSheet(
    videos: List<VideoItem>,
    onPlayVideo: (VideoItem) -> Unit,
    onMoveToRecycleBin: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalNxTheme.current
    val context = LocalContext.current
    val resources = androidx.compose.ui.platform.LocalResources.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedTab by remember { mutableStateOf(CleanerFilterTab.ALL) }
    var isScanning by remember { mutableStateOf(true) }
    var isClearingCache by remember { mutableStateOf(false) }
    var cacheBytes by remember { mutableLongStateOf(0L) }
    var largeVideos by remember { mutableStateOf<List<VideoItem>>(emptyList()) }
    var duplicateGroups by remember { mutableStateOf<List<DuplicateGroup>>(emptyList()) }

    LaunchedEffect(videos) {
        isScanning = true
        val scanResult = withContext(Dispatchers.IO) {
            val diskCache = directorySizeBytes(context.cacheDir) + directorySizeBytes(context.codeCacheDir)
            val memCache = VideoThumbnailCache.currentCacheBytes()
            val large = videos
                .filter { it.sizeBytes >= LARGE_VIDEO_THRESHOLD_BYTES }
                .sortedByDescending { it.sizeBytes }
            val duplicates = videos
                .filter { it.sizeBytes >= 1024L }
                .groupBy { it.sizeBytes }
                .filter { (_, group) -> group.size >= 2 }
                .entries
                .sortedByDescending { it.key * (it.value.size - 1) }
                .map { (size, group) ->
                    DuplicateGroup(
                        sizeBytes = size,
                        videos = group.sortedBy { it.displayName.lowercase() }
                    )
                }
            Triple(diskCache + memCache, large, duplicates)
        }
        cacheBytes = scanResult.first
        largeVideos = scanResult.second
        duplicateGroups = scanResult.third
        isScanning = false
    }

    val duplicateReclaimable = remember(duplicateGroups) {
        duplicateGroups.sumOf { it.reclaimableBytes }
    }
    val totalReclaimable = cacheBytes + duplicateReclaimable

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = tokens.glassStrongSurface,
        contentColor = tokens.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 600.dp)
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SoftIconBox(Icons.Rounded.CleaningServices, boxSize = 44.dp, iconSize = 22.dp, cornerRadius = 14.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.cleaner_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.textPrimary
                    )
                    Text(
                        text = if (isScanning) stringResource(R.string.cleaner_scanning)
                        else stringResource(R.string.cleaner_reclaimable, FormatUtils.formatFileSize(totalReclaimable)),
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                }
            }

            // App & Thumbnail Cache Card
            GlassContainer(
                shape = RoundedCornerShape(20.dp),
                accentBorder = cacheBytes > 0L,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SoftIconBox(Icons.Rounded.Memory, boxSize = 40.dp, iconSize = 20.dp, cornerRadius = 12.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.cleaner_app_cache),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.textPrimary
                        )
                        Text(
                            text = FormatUtils.formatFileSize(cacheBytes),
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.iconTint,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Button(
                        enabled = !isClearingCache && cacheBytes > 0L,
                        onClick = {
                            scope.launch {
                                isClearingCache = true
                                val freed = withContext(Dispatchers.IO) {
                                    clearAppCache(context)
                                }
                                cacheBytes = withContext(Dispatchers.IO) {
                                    directorySizeBytes(context.cacheDir) +
                                        directorySizeBytes(context.codeCacheDir) +
                                        VideoThumbnailCache.currentCacheBytes()
                                }
                                isClearingCache = false
                                onShowMessage(
                                    resources.getString(
                                        R.string.cleaner_cache_cleared,
                                        FormatUtils.formatFileSize(freed)
                                    )
                                )
                            }
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tokens.iconTint,
                            contentColor = tokens.onAccent
                        ),
                        modifier = Modifier.testTag("cleaner_clear_cache_button")
                    ) {
                        if (isClearingCache) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = tokens.onAccent
                            )
                        } else {
                            Text(
                                text = stringResource(R.string.cleaner_clear_cache),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            // Filter chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedTab == CleanerFilterTab.ALL,
                        onClick = { selectedTab = CleanerFilterTab.ALL },
                        label = { Text(stringResource(R.string.cleaner_tab_all)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = tokens.iconContainerBg,
                            selectedLabelColor = tokens.textPrimary
                        )
                    )
                }
                item {
                    FilterChip(
                        selected = selectedTab == CleanerFilterTab.DUPLICATES,
                        onClick = { selectedTab = CleanerFilterTab.DUPLICATES },
                        label = { Text("${stringResource(R.string.cleaner_duplicates)} (${duplicateGroups.sumOf { it.videos.size }})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = tokens.iconContainerBg,
                            selectedLabelColor = tokens.textPrimary
                        )
                    )
                }
                item {
                    FilterChip(
                        selected = selectedTab == CleanerFilterTab.LARGE,
                        onClick = { selectedTab = CleanerFilterTab.LARGE },
                        label = { Text("${stringResource(R.string.cleaner_large_videos)} (${largeVideos.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = tokens.iconContainerBg,
                            selectedLabelColor = tokens.textPrimary
                        )
                    )
                }
            }

            if (isScanning) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = tokens.iconTint)
                }
            } else {
                val showDuplicates = selectedTab == CleanerFilterTab.ALL || selectedTab == CleanerFilterTab.DUPLICATES
                val showLarge = selectedTab == CleanerFilterTab.ALL || selectedTab == CleanerFilterTab.LARGE

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (showDuplicates) {
                        item(key = "dup_header") {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                Icon(Icons.Rounded.FileCopy, contentDescription = null, tint = tokens.iconTint, modifier = Modifier.size(16.dp))
                                Text(
                                    text = stringResource(R.string.cleaner_duplicates),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.textPrimary
                                )
                            }
                        }
                        if (duplicateGroups.isEmpty()) {
                            item(key = "dup_empty") {
                                CleanerEmptyHint(stringResource(R.string.cleaner_empty_duplicates))
                            }
                        } else {
                            items(
                                items = duplicateGroups,
                                key = { "dup_group_${it.sizeBytes}" }
                            ) { group ->
                                GlassContainer(
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = stringResource(
                                                R.string.cleaner_duplicate_group,
                                                group.videos.size,
                                                FormatUtils.formatFileSize(group.sizeBytes)
                                            ),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = tokens.iconTint
                                        )
                                        group.videos.forEach { video ->
                                            CleanerVideoRow(
                                                video = video,
                                                onPlay = { onPlayVideo(video) },
                                                onDelete = { onMoveToRecycleBin(video.uriString) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (showLarge) {
                        item(key = "large_header") {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(top = 6.dp)
                            ) {
                                Icon(Icons.Rounded.VideoFile, contentDescription = null, tint = tokens.iconTint, modifier = Modifier.size(16.dp))
                                Text(
                                    text = stringResource(R.string.cleaner_large_videos),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.textPrimary
                                )
                            }
                        }
                        if (largeVideos.isEmpty()) {
                            item(key = "large_empty") {
                                CleanerEmptyHint(stringResource(R.string.cleaner_empty_large))
                            }
                        } else {
                            items(
                                items = largeVideos,
                                key = { "large_${it.uriString}" }
                            ) { video ->
                                GlassContainer(
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                        CleanerVideoRow(
                                            video = video,
                                            onPlay = { onPlayVideo(video) },
                                            onDelete = { onMoveToRecycleBin(video.uriString) }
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

@Composable
private fun CleanerVideoRow(
    video: VideoItem,
    onPlay: () -> Unit,
    onDelete: () -> Unit
) {
    val tokens = LocalNxTheme.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = video.title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = tokens.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${video.folderName} · ${FormatUtils.formatFileSize(video.sizeBytes)}",
                style = MaterialTheme.typography.labelMedium,
                color = tokens.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(onClick = onPlay) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = stringResource(R.string.action_play),
                tint = tokens.iconTint
            )
        }
        IconButton(onClick = onDelete) {
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = stringResource(R.string.move_to_bin),
                tint = DangerColor
            )
        }
    }
}

@Composable
private fun CleanerEmptyHint(message: String) {
    val tokens = LocalNxTheme.current
    GlassContainer(
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = tokens.iconTint,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary
            )
        }
    }
}

private fun directorySizeBytes(dir: File?): Long {
    if (dir == null || !dir.exists()) return 0L
    var total = 0L
    val stack = ArrayDeque<File>()
    stack.add(dir)
    while (stack.isNotEmpty()) {
        val current = stack.removeLast()
        val children = current.listFiles() ?: continue
        for (child in children) {
            if (child.isDirectory) stack.add(child)
            else total += child.length()
        }
    }
    return total
}

private fun clearAppCache(context: Context): Long {
    var freed = VideoThumbnailCache.clearCache()
    listOfNotNull(context.cacheDir, context.codeCacheDir).forEach { dir ->
        val before = directorySizeBytes(dir)
        dir.listFiles()?.forEach { child ->
            runCatching { child.deleteRecursively() }
        }
        val after = directorySizeBytes(dir)
        freed += (before - after).coerceAtLeast(0L)
    }
    return freed
}
