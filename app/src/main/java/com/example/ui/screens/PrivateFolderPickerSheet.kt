package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.VideoFolder
import com.example.model.VideoItem
import com.example.ui.theme.GlowingFolderIcon
import com.example.ui.theme.LocalNxTheme
import com.example.ui.theme.StorageBadge
import com.example.util.FormatUtils
import com.example.util.VideoThumbnailBox

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddPrivateItemsSheet(
    availableVideos: List<VideoItem>,
    availableFolders: List<VideoFolder>,
    showThumbnails: Boolean,
    onDismiss: () -> Unit,
    onLockSelected: (folderIds: Set<String>, videoUris: Set<String>) -> Unit
) {
    val tokens = LocalNxTheme.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Videos, 1 = Folders
    var selectedVideoUris by remember { mutableStateOf(emptySet<String>()) }
    var selectedFolderIds by remember { mutableStateOf(emptySet<String>()) }

    val totalSelected = selectedVideoUris.size + selectedFolderIds.size

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = tokens.glassStrongSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 22.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlowingFolderIcon(size = 40.dp, tint = tokens.accent, icon = Icons.Rounded.Lock)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.private_add_items),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = tokens.textPrimary
                    )
                    Text(
                        text = if (totalSelected > 0) {
                            "${selectedVideoUris.size} ${stringResource(R.string.private_tab_videos).lowercase()} • ${selectedFolderIds.size} ${stringResource(R.string.private_tab_folders).lowercase()}"
                        } else {
                            stringResource(R.string.private_tab_videos) + " & " + stringResource(R.string.private_tab_folders)
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = tokens.textSecondary
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Crystal Glass segmented tab switcher: Videos | Folders
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(tokens.glassSurfaceBottom)
                    .border(0.9.dp, tokens.glassBorder, RoundedCornerShape(16.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                PickerTabPill(
                    label = "${stringResource(R.string.private_tab_videos)} (${availableVideos.size})",
                    icon = Icons.Rounded.VideoLibrary,
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("private_picker_tab_videos")
                )
                PickerTabPill(
                    label = "${stringResource(R.string.private_tab_folders)} (${availableFolders.size})",
                    icon = Icons.Rounded.Folder,
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("private_picker_tab_folders")
                )
            }

            Spacer(Modifier.height(12.dp))

            if (selectedTab == 0) {
                if (availableVideos.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.private_no_available_videos),
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.textSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 180.dp, max = 380.dp),
                        contentPadding = PaddingValues(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(availableVideos, key = { "pick_v_${it.uriString}" }) { video ->
                            val isSelected = video.uriString in selectedVideoUris
                            val rowShape = RoundedCornerShape(16.dp)
                            val rowBg by animateColorAsState(
                                targetValue = if (isSelected) tokens.accent.copy(alpha = 0.14f) else tokens.glassSurfaceTop,
                                label = "pick_video_bg"
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(rowShape)
                                    .background(rowBg)
                                    .border(
                                        width = if (isSelected) 1.2.dp else 0.8.dp,
                                        color = if (isSelected) tokens.accent.copy(alpha = 0.7f) else tokens.glassBorder,
                                        shape = rowShape
                                    )
                                    .clickable {
                                        selectedVideoUris = if (isSelected) {
                                            selectedVideoUris - video.uriString
                                        } else {
                                            selectedVideoUris + video.uriString
                                        }
                                    }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                VideoThumbnailBox(
                                    uriString = video.uriString,
                                    videoId = video.id,
                                    showThumbnail = showThumbnails,
                                    modifier = Modifier
                                        .size(width = 64.dp, height = 44.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = video.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = tokens.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "${FormatUtils.formatDuration(video.durationMs)} • ${FormatUtils.formatFileSize(video.sizeBytes)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.textSecondary,
                                        maxLines = 1
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                SelectCheckCircle(selected = isSelected, accent = tokens.accent)
                            }
                        }
                    }
                }
            } else {
                if (availableFolders.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.private_no_available_folders),
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.textSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 180.dp, max = 380.dp),
                        contentPadding = PaddingValues(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(availableFolders, key = { "pick_f_${it.id}" }) { folder ->
                            val isSelected = folder.id in selectedFolderIds
                            val rowShape = RoundedCornerShape(16.dp)
                            val rowBg by animateColorAsState(
                                targetValue = if (isSelected) tokens.accent.copy(alpha = 0.14f) else tokens.glassSurfaceTop,
                                label = "pick_folder_bg"
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(rowShape)
                                    .background(rowBg)
                                    .border(
                                        width = if (isSelected) 1.2.dp else 0.8.dp,
                                        color = if (isSelected) tokens.accent.copy(alpha = 0.7f) else tokens.glassBorder,
                                        shape = rowShape
                                    )
                                    .clickable {
                                        selectedFolderIds = if (isSelected) {
                                            selectedFolderIds - folder.id
                                        } else {
                                            selectedFolderIds + folder.id
                                        }
                                    }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                GlowingFolderIcon(size = 42.dp, tint = tokens.accent)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = folder.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = tokens.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    val countLabel = if (folder.videoCount == 1) {
                                        stringResource(R.string.videos_count_one)
                                    } else {
                                        stringResource(R.string.videos_count_many, folder.videoCount)
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "$countLabel • ${FormatUtils.formatFileSize(folder.totalSizeBytes)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.textSecondary,
                                            maxLines = 1
                                        )
                                        StorageBadge(folder.storageType)
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                SelectCheckCircle(selected = isSelected, accent = tokens.accent)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            val lockEnabled = totalSelected > 0
            Button(
                onClick = {
                    onLockSelected(selectedFolderIds, selectedVideoUris)
                    onDismiss()
                },
                enabled = lockEnabled,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Transparent,
                    disabledContainerColor = tokens.glassSurfaceBottom,
                    contentColor = Color.White,
                    disabledContentColor = tokens.textTertiary
                ),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("private_picker_lock_now")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(CircleShape)
                        .background(
                            if (lockEnabled) {
                                Brush.horizontalGradient(
                                    listOf(tokens.accent, Color(0xFF00B4D8))
                                )
                            } else {
                                Brush.horizontalGradient(
                                    listOf(tokens.glassSurfaceBottom, tokens.glassSurfaceBottom)
                                )
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (lockEnabled) {
                                stringResource(R.string.private_lock_now_count, totalSelected)
                            } else {
                                stringResource(R.string.private_lock_now)
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PickerTabPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalNxTheme.current
    val bg by animateColorAsState(
        targetValue = if (selected) tokens.accent else Color.Transparent,
        label = "tab_pill_bg"
    )
    Row(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) tokens.onAccent else tokens.textSecondary,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) tokens.onAccent else tokens.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SelectCheckCircle(selected: Boolean, accent: Color) {
    val tokens = LocalNxTheme.current
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(if (selected) accent else Color.Transparent)
            .border(
                width = 1.6.dp,
                color = if (selected) accent else tokens.textTertiary.copy(alpha = 0.6f),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}
