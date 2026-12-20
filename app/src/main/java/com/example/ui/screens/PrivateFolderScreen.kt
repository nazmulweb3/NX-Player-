package com.example.ui.screens

import android.content.Context
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Password
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.model.VideoFolder
import com.example.model.VideoItem
import com.example.ui.theme.DangerColor
import com.example.ui.theme.GlassContainer
import com.example.ui.theme.GlowingFolderIcon
import com.example.ui.theme.LocalNxTheme
import com.example.ui.theme.StorageBadge
import com.example.util.FormatUtils
import com.example.util.ShareHelper

@Composable
fun PrivateFolderScreen(
    hasPinSet: Boolean,
    isUnlocked: Boolean,
    privateFolders: List<VideoFolder>,
    privateVideos: List<VideoItem>,
    availableFolders: List<VideoFolder>,
    availableVideos: List<VideoItem>,
    showThumbnails: Boolean = true,
    resumePositions: Map<String, Long>,
    onBack: () -> Unit,
    onSetPin: (String) -> Unit,
    onVerifyPin: (String) -> Boolean,
    onBiometricUnlock: () -> Unit,
    onClearPin: () -> Unit,
    onUnlockVideo: (String) -> Unit,
    onUnlockFolder: (String) -> Unit,
    onLockItems: (folderIds: Set<String>, videoUris: Set<String>) -> Unit,
    onPlayVideo: (VideoItem, List<VideoItem>, Boolean) -> Unit,
    onShowMessage: (String) -> Unit = {}
) {
    BackHandler(onBack = onBack)
    val tokens = LocalNxTheme.current
    val context = LocalContext.current
    var showChangePin by remember { mutableStateOf(false) }
    var menuExpanded by remember { mutableStateOf(false) }
    var showAddPicker by remember { mutableStateOf(false) }
    var infoVideo by remember { mutableStateOf<VideoItem?>(null) }
    var expandedFolderIds by remember { mutableStateOf(emptySet<String>()) }

    val biometricAvailable = remember(context) { isBiometricAvailable(context) }
    val standalonePrivateVideos = remember(privateVideos, privateFolders) {
        val folderIds = privateFolders.mapTo(mutableSetOf()) { it.id }
        privateVideos.filter { it.folderId !in folderIds }
    }

    val biometricTitle = stringResource(R.string.private_biometric_title)
    val biometricSubtitle = stringResource(R.string.private_biometric_subtitle)
    val cancelLabel = stringResource(R.string.cancel)
    val unlockedToast = stringResource(R.string.unlocked_from_private)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar with prominent Change PIN option when unlocked
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("private_back")) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        stringResource(R.string.action_back),
                        tint = tokens.textPrimary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.tool_private_folder),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isUnlocked && hasPinSet && !showChangePin) {
                        val totalLocked = privateFolders.size + standalonePrivateVideos.size
                        Text(
                            text = stringResource(R.string.private_locked_count, totalLocked),
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textSecondary
                        )
                    }
                }
                if (isUnlocked && hasPinSet && !showChangePin) {
                    TextButton(
                        onClick = { showChangePin = true },
                        modifier = Modifier.testTag("private_change_pin_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Password,
                            contentDescription = null,
                            tint = tokens.accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.change_pin),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.accent
                        )
                    }
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(
                                Icons.Rounded.MoreVert,
                                stringResource(R.string.action_more),
                                tint = tokens.textPrimary
                            )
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
                    biometricAvailable = false,
                    onVerify = { true },
                    onBiometricClick = {},
                    onPinCreated = { pin ->
                        onSetPin(pin)
                        showChangePin = false
                    }
                )
            } else if (!isUnlocked) {
                PinPadGate(
                    isSetupMode = false,
                    biometricAvailable = biometricAvailable,
                    onVerify = onVerifyPin,
                    onBiometricClick = {
                        launchBiometricPrompt(
                            context = context,
                            title = biometricTitle,
                            subtitle = biometricSubtitle,
                            negativeText = cancelLabel,
                            onSuccess = onBiometricUnlock
                        )
                    },
                    onPinCreated = {}
                )
            } else if (privateFolders.isEmpty() && privateVideos.isEmpty()) {
                // Clean Crystal Light Glass empty state with glowing "+ Add Videos or Folders" CTA
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    GlassContainer(
                        shape = RoundedCornerShape(26.dp),
                        strong = true,
                        accentBorder = true,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            GlowingFolderIcon(size = 68.dp, tint = tokens.accent, icon = Icons.Rounded.LockOpen)
                            Spacer(Modifier.height(16.dp))
                            Text(
                                text = stringResource(R.string.tool_private_folder),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = tokens.textPrimary
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = stringResource(R.string.private_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.textSecondary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(22.dp))
                            GlowingAddButton(
                                label = stringResource(R.string.private_add_items),
                                onClick = { showAddPicker = true },
                                modifier = Modifier.fillMaxWidth(),
                                fillWidth = true
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (privateFolders.isNotEmpty()) {
                        item(key = "hdr_folders") {
                            Text(
                                text = stringResource(R.string.private_folders_section),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = tokens.textSecondary,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                        items(privateFolders, key = { "pf_${it.id}" }) { folder ->
                            val isExpanded = folder.id in expandedFolderIds
                            GlassContainer(
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                expandedFolderIds = if (isExpanded) {
                                                    expandedFolderIds - folder.id
                                                } else {
                                                    expandedFolderIds + folder.id
                                                }
                                            }
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        GlowingFolderIcon(size = 46.dp, tint = tokens.accent, icon = Icons.Rounded.Lock)
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = folder.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = tokens.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(Modifier.height(2.dp))
                                            val countText = if (folder.videoCount == 1) {
                                                stringResource(R.string.videos_count_one)
                                            } else {
                                                stringResource(R.string.videos_count_many, folder.videoCount)
                                            }
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = "$countText • ${FormatUtils.formatFileSize(folder.totalSizeBytes)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = tokens.textSecondary,
                                                    maxLines = 1
                                                )
                                                StorageBadge(folder.storageType)
                                            }
                                        }
                                        UnlockPillButton(
                                            onClick = {
                                                onUnlockFolder(folder.id)
                                                onShowMessage(unlockedToast)
                                            },
                                            modifier = Modifier.testTag("unlock_folder_${folder.id}")
                                        )
                                        Icon(
                                            imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                            contentDescription = null,
                                            tint = tokens.textTertiary,
                                            modifier = Modifier
                                                .padding(start = 4.dp)
                                                .size(20.dp)
                                        )
                                    }

                                    AnimatedVisibility(visible = isExpanded && folder.videos.isNotEmpty()) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            folder.videos.forEach { video ->
                                                VideoItemRow(
                                                    video = video,
                                                    showThumbnail = showThumbnails,
                                                    resumeMs = resumePositions[video.uriString] ?: 0L,
                                                    onPlay = { onPlayVideo(video, folder.videos, false) },
                                                    onPlayAudioOnly = { onPlayVideo(video, folder.videos, true) },
                                                    onMoveToPrivate = {
                                                        onUnlockFolder(folder.id)
                                                        onShowMessage(unlockedToast)
                                                    },
                                                    privateActionLabel = stringResource(R.string.unlock_from_private),
                                                    onShare = {
                                                        ShareHelper.shareVideo(
                                                            context,
                                                            video.uriString,
                                                            video.title,
                                                            video.mimeType
                                                        )
                                                    },
                                                    onShowInfo = { infoVideo = video }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (standalonePrivateVideos.isNotEmpty()) {
                        item(key = "hdr_videos") {
                            Text(
                                text = stringResource(R.string.private_videos_section),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = tokens.textSecondary,
                                modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 6.dp, bottom = 2.dp)
                            )
                        }
                        items(standalonePrivateVideos, key = { "pv_${it.uriString}" }) { video ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(modifier = Modifier.weight(1f)) {
                                    VideoItemRow(
                                        video = video,
                                        showThumbnail = showThumbnails,
                                        resumeMs = resumePositions[video.uriString] ?: 0L,
                                        onPlay = { onPlayVideo(video, standalonePrivateVideos, false) },
                                        onPlayAudioOnly = { onPlayVideo(video, standalonePrivateVideos, true) },
                                        onMoveToPrivate = {
                                            onUnlockVideo(video.uriString)
                                            onShowMessage(unlockedToast)
                                        },
                                        privateActionLabel = stringResource(R.string.unlock_from_private),
                                        onShare = {
                                            ShareHelper.shareVideo(
                                                context,
                                                video.uriString,
                                                video.title,
                                                video.mimeType
                                            )
                                        },
                                        onShowInfo = { infoVideo = video }
                                    )
                                }
                                Spacer(Modifier.width(6.dp))
                                UnlockPillButton(
                                    onClick = {
                                        onUnlockVideo(video.uriString)
                                        onShowMessage(unlockedToast)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Persistent floating glowing "+ Add Videos or Folders" pill when unlocked and populated
        if (isUnlocked && hasPinSet && !showChangePin && (privateFolders.isNotEmpty() || privateVideos.isNotEmpty())) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 24.dp, start = 24.dp, end = 24.dp)
            ) {
                GlowingAddButton(
                    label = stringResource(R.string.private_add_items),
                    onClick = { showAddPicker = true }
                )
            }
        }
    }

    if (showAddPicker) {
        AddPrivateItemsSheet(
            availableVideos = availableVideos,
            availableFolders = availableFolders,
            showThumbnails = showThumbnails,
            onDismiss = { showAddPicker = false },
            onLockSelected = { folderIds, videoUris ->
                val total = folderIds.size + videoUris.size
                if (total > 0) {
                    onLockItems(folderIds, videoUris)
                    onShowMessage(context.getString(R.string.private_items_locked, total))
                }
            }
        )
    }

    infoVideo?.let { v -> VideoInfoDialog(v, onDismiss = { infoVideo = null }) }
}

@Composable
private fun GlowingAddButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fillWidth: Boolean = false
) {
    val tokens = LocalNxTheme.current
    Button(
        onClick = onClick,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = Color.White
        ),
        contentPadding = PaddingValues(0.dp),
        modifier = modifier
            .height(52.dp)
            .shadow(
                elevation = 12.dp,
                shape = CircleShape,
                ambientColor = tokens.accent.copy(alpha = 0.45f),
                spotColor = tokens.accent.copy(alpha = 0.55f)
            )
            .testTag("private_add_items_button")
    ) {
        Box(
            modifier = (if (fillWidth) Modifier.fillMaxWidth() else Modifier)
                .height(52.dp)
                .clip(CircleShape)
                .background(
                    Brush.horizontalGradient(
                        listOf(tokens.accent, Color(0xFF00B4D8))
                    )
                )
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun UnlockPillButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalNxTheme.current
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = tokens.accent.copy(alpha = 0.14f),
        border = androidx.compose.foundation.BorderStroke(0.9.dp, tokens.accent.copy(alpha = 0.45f)),
        modifier = modifier.height(48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.LockOpen,
                contentDescription = stringResource(R.string.private_unlock_btn),
                tint = tokens.accent,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = stringResource(R.string.private_unlock_btn),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = tokens.accent
            )
        }
    }
}

@Composable
private fun PinPadGate(
    isSetupMode: Boolean,
    biometricAvailable: Boolean,
    onVerify: (String) -> Boolean,
    onBiometricClick: () -> Unit,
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
            .padding(horizontal = 28.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        GlassContainer(
            shape = RoundedCornerShape(30.dp),
            strong = true,
            accentBorder = true,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                GlowingFolderIcon(size = 62.dp, tint = tokens.accent, icon = Icons.Rounded.Lock)
                Spacer(Modifier.height(14.dp))
                Text(
                    text = stringResource(titleRes),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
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
                Spacer(Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    repeat(4) { i ->
                        val filled = i < entered.length
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(if (filled) tokens.accent else Color.Transparent)
                                .border(
                                    1.6.dp,
                                    if (errorRes != null) DangerColor else tokens.accent,
                                    CircleShape
                                )
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = errorRes?.let { stringResource(it) } ?: " ",
                    style = MaterialTheme.typography.bodySmall,
                    color = DangerColor
                )
                Spacer(Modifier.height(14.dp))

                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("BIO", "0", "DEL")
                )
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    rows.forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                            row.forEach { key ->
                                when (key) {
                                    "BIO" -> {
                                        if (!isSetupMode && biometricAvailable) {
                                            Box(
                                                modifier = Modifier
                                                    .size(64.dp)
                                                    .clip(CircleShape)
                                                    .background(tokens.accent.copy(alpha = 0.14f))
                                                    .border(1.dp, tokens.accent.copy(alpha = 0.45f), CircleShape)
                                                    .clickable { onBiometricClick() }
                                                    .testTag("pin_biometric_button"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Fingerprint,
                                                    contentDescription = stringResource(R.string.private_biometric_unlock),
                                                    tint = tokens.accent,
                                                    modifier = Modifier.size(30.dp)
                                                )
                                            }
                                        } else {
                                            Spacer(Modifier.size(64.dp))
                                        }
                                    }
                                    "DEL" -> Box(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(CircleShape)
                                            .clickable { if (entered.isNotEmpty()) entered = entered.dropLast(1) }
                                            .testTag("pin_key_del"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Rounded.Backspace,
                                            contentDescription = "Delete",
                                            tint = tokens.textSecondary
                                        )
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
    }
}

private fun isBiometricAvailable(context: Context): Boolean = runCatching {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val mgr = context.getSystemService(BiometricManager::class.java) ?: return false
        mgr.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK
        ) == BiometricManager.BIOMETRIC_SUCCESS
    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val mgr = context.getSystemService(BiometricManager::class.java) ?: return false
        @Suppress("DEPRECATION")
        mgr.canAuthenticate() == BiometricManager.BIOMETRIC_SUCCESS
    } else {
        false
    }
}.getOrDefault(false)

private fun launchBiometricPrompt(
    context: Context,
    title: String,
    subtitle: String,
    negativeText: String,
    onSuccess: () -> Unit
) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
    runCatching {
        val executor = ContextCompat.getMainExecutor(context)
        val cancellationSignal = CancellationSignal()
        val builder = BiometricPrompt.Builder(context)
            .setTitle(title)
            .setSubtitle(subtitle)
            .setNegativeButton(negativeText, executor) { _, _ -> }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.BIOMETRIC_WEAK
            )
        }
        builder.build().authenticate(
            cancellationSignal,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                    super.onAuthenticationSucceeded(result)
                    onSuccess()
                }
            }
        )
    }
}
