package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.VideoFolder
import com.example.model.VideoItem
import com.example.ui.theme.DangerColor
import com.example.ui.theme.GlassContainer
import com.example.ui.theme.GlowingFolderIcon
import com.example.ui.theme.LocalNxTheme
import com.example.ui.theme.StorageBadge
import com.example.util.ShareHelper

@Composable
fun PrivateFolderScreen(
    hasPinSet: Boolean,
    isUnlocked: Boolean,
    privateFolders: List<VideoFolder>,
    privateVideos: List<VideoItem>,
    showThumbnails: Boolean = true,
    resumePositions: Map<String, Long>,
    onBack: () -> Unit,
    onSetPin: (String) -> Unit,
    onVerifyPin: (String) -> Boolean,
    onClearPin: () -> Unit,
    onUnlockVideo: (String) -> Unit,
    onUnlockFolder: (String) -> Unit,
    onPlayVideo: (VideoItem, List<VideoItem>, Boolean) -> Unit
) {
    BackHandler(onBack = onBack)
    val tokens = LocalNxTheme.current
    val context = LocalContext.current
    var showChangePin by remember { mutableStateOf(false) }
    var menuExpanded by remember { mutableStateOf(false) }
    var infoVideo by remember { mutableStateOf<VideoItem?>(null) }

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
            IconButton(onClick = onBack, modifier = Modifier.testTag("private_back")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.action_back), tint = tokens.textPrimary)
            }
            Text(
                text = stringResource(R.string.tool_private_folder),
                style = MaterialTheme.typography.headlineSmall,
                color = tokens.textPrimary,
                modifier = Modifier.weight(1f)
            )
            if (isUnlocked && hasPinSet) {
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Rounded.MoreVert, stringResource(R.string.action_more), tint = tokens.textPrimary)
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = tokens.glassStrongSurface
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.change_pin), color = tokens.textPrimary) },
                            onClick = { menuExpanded = false; showChangePin = true }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.remove_pin), color = DangerColor) },
                            onClick = { menuExpanded = false; onClearPin() }
                        )
                    }
                }
            }
        }

        if (!hasPinSet || showChangePin) {
            PinPadGate(
                isSetupMode = true,
                onVerify = { true },
                onPinCreated = { pin ->
                    onSetPin(pin)
                    showChangePin = false
                }
            )
        } else if (!isUnlocked) {
            PinPadGate(
                isSetupMode = false,
                onVerify = onVerifyPin,
                onPinCreated = {}
            )
        } else {
            if (privateFolders.isEmpty() && privateVideos.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        GlowingFolderIcon(size = 64.dp, tint = tokens.accent, icon = Icons.Rounded.LockOpen)
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = stringResource(R.string.private_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.textSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(privateFolders, key = { "pf_${it.id}" }) { folder ->
                        GlassContainer(
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                GlowingFolderIcon(size = 44.dp, tint = tokens.accent, icon = Icons.Rounded.Lock)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(folder.name, style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                                    Text(
                                        if (folder.videoCount == 1) stringResource(R.string.videos_count_one)
                                        else stringResource(R.string.videos_count_many, folder.videoCount),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.textSecondary
                                    )
                                }
                                StorageBadge(folder.storageType)
                                IconButton(onClick = { onUnlockFolder(folder.id) }) {
                                    Icon(Icons.Rounded.LockOpen, stringResource(R.string.unlock_from_private), tint = tokens.accent)
                                }
                            }
                        }
                    }
                    items(privateVideos, key = { "pv_${it.uriString}" }) { video ->
                        VideoItemRow(
                            video = video,
                            showThumbnail = showThumbnails,
                            resumeMs = resumePositions[video.uriString] ?: 0L,
                            onPlay = { onPlayVideo(video, privateVideos, false) },
                            onPlayAudioOnly = { onPlayVideo(video, privateVideos, true) },
                            onMoveToPrivate = { onUnlockVideo(video.uriString) },
                            privateActionLabel = stringResource(R.string.unlock_from_private),
                            onShare = { ShareHelper.shareVideo(context, video.uriString, video.title, video.mimeType) },
                            onShowInfo = { infoVideo = video }
                        )
                    }
                }
            }
        }
    }

    infoVideo?.let { v -> VideoInfoDialog(v, onDismiss = { infoVideo = null }) }
}

@Composable
private fun PinPadGate(
    isSetupMode: Boolean,
    onVerify: (String) -> Boolean,
    onPinCreated: (String) -> Unit
) {
    val tokens = LocalNxTheme.current
    var entered by remember { mutableStateOf("") }
    var firstPin by remember { mutableStateOf<String?>(null) }
    var errorRes by remember { mutableStateOf<Int?>(null) }

    val titleRes = when {
        isSetupMode && firstPin == null -> R.string.pin_create_title
        isSetupMode && firstPin != null -> R.string.pin_confirm_title
        else -> R.string.pin_enter_title
    }

    fun onDigit(d: String) {
        if (entered.length >= 4) return
        errorRes = null
        val next = entered + d
        entered = next
        if (next.length == 4) {
            if (isSetupMode) {
                if (firstPin == null) {
                    firstPin = next
                    entered = ""
                } else if (firstPin == next) {
                    onPinCreated(next)
                } else {
                    errorRes = R.string.pin_mismatch
                    firstPin = null
                    entered = ""
                }
            } else {
                if (!onVerify(next)) {
                    errorRes = R.string.pin_incorrect
                    entered = ""
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        GlowingFolderIcon(size = 64.dp, tint = tokens.accent, icon = Icons.Rounded.Lock)
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(titleRes),
            style = MaterialTheme.typography.headlineSmall,
            color = tokens.textPrimary
        )
        if (isSetupMode) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.pin_setup_desc),
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary,
                textAlign = TextAlign.Center
            )
        }
        Spacer(Modifier.height(22.dp))
        // 4 PIN dots
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            repeat(4) { i ->
                val filled = i < entered.length
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(if (filled) tokens.accent else Color.Transparent)
                        .border(1.5.dp, if (errorRes != null) DangerColor else tokens.accent, CircleShape)
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = errorRes?.let { stringResource(it) } ?: " ",
            style = MaterialTheme.typography.bodySmall,
            color = DangerColor
        )
        Spacer(Modifier.height(20.dp))

        // Keypad
        val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf("", "0", "DEL")
        )
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            rows.forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                    row.forEach { key ->
                        when (key) {
                            "" -> Spacer(Modifier.size(64.dp))
                            "DEL" -> Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .clickable { if (entered.isNotEmpty()) entered = entered.dropLast(1) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Backspace, "Delete", tint = tokens.textSecondary)
                            }
                            else -> Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(tokens.glassSurfaceTop)
                                    .border(0.9.dp, tokens.glassBorder, CircleShape)
                                    .clickable { onDigit(key) }
                                    .testTag("pin_key_$key"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = key,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.textPrimary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
