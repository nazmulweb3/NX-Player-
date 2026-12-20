package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.NxTransferEngine
import com.example.data.TransferItemState
import com.example.data.TransferItemStatus
import com.example.model.VideoFolder
import com.example.model.VideoItem
import com.example.ui.theme.DangerColor
import com.example.ui.theme.GlassContainer
import com.example.ui.theme.LocalNxTheme
import com.example.util.FormatUtils
import com.example.util.ShareHelper

private val GlowCyan = Color(0xFF00E5FF)
private val DeepCyan = Color(0xFF0284C7)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileTransferSheet(
    videos: List<VideoItem>,
    folders: List<VideoFolder> = emptyList(),
    onPlayCompletedUri: (String) -> Unit = {},
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalNxTheme.current
    val context = LocalContext.current
    val resources = androidx.compose.ui.platform.LocalResources.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val transferState by NxTransferEngine.state.collectAsStateWithLifecycle()

    var modeTab by remember { mutableIntStateOf(0) } // 0 = Send, 1 = Receive
    var targetIp by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<Set<String>>(emptySet()) }
    var selectByFolder by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        NxTransferEngine.inspectRadio(context)
    }

    val selectedVideos = remember(videos, selected) {
        videos.filter { it.uriString in selected }
    }
    val selectedTotalBytes = remember(selectedVideos) {
        selectedVideos.sumOf { it.sizeBytes.coerceAtLeast(0L) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = tokens.glassStrongSurface,
        contentColor = tokens.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header + Live Glowing Cyan Radio Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.tool_file_transfer),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.textPrimary
                    )
                    Text(
                        text = "${transferState.radio.standardLabel} · ${transferState.radio.bandLabel}" +
                            if (transferState.radio.linkSpeedMbps > 0) " · ${transferState.radio.linkSpeedMbps} Mbps link" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textSecondary
                    )
                }
                // Live glowing cyan speedometer badge
                val speedText = if (transferState.isActive || transferState.currentSpeedBytesPerSec > 0.0) {
                    "%.1f MB/s".format(transferState.speedMbpsFormatted)
                } else {
                    "0.0 MB/s"
                }
                Box(
                    modifier = Modifier
                        .shadow(
                            elevation = if (transferState.isActive) 10.dp else 2.dp,
                            shape = CircleShape,
                            ambientColor = GlowCyan.copy(alpha = 0.5f),
                            spotColor = GlowCyan.copy(alpha = 0.5f)
                        )
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                if (transferState.isActive) listOf(Color(0xFF00B8D4), GlowCyan)
                                else listOf(tokens.iconContainerBg, tokens.iconContainerBg)
                            )
                        )
                        .border(1.dp, if (transferState.isActive) Color.White else GlowCyan.copy(alpha = 0.5f), CircleShape)
                        .padding(horizontal = 11.dp, vertical = 6.dp)
                        .testTag("transfer_speed_badge")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Speed,
                            contentDescription = null,
                            tint = if (transferState.isActive) Color(0xFF041C2C) else DeepCyan,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = speedText,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (transferState.isActive) Color(0xFF041C2C) else tokens.textPrimary
                        )
                    }
                }
            }

            // Live Progress Telemetry Card (shows during active or completed transfers)
            if (transferState.isActive || transferState.items.isNotEmpty()) {
                GlassContainer(
                    shape = RoundedCornerShape(18.dp),
                    accentBorder = transferState.isActive,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = DeepCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = transferState.statusMessage.ifBlank {
                                    if (transferState.isServerListening) "Listening on ${transferState.radio.localIp}:${transferState.radio.port}"
                                    else "Ready"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (transferState.activeStreams > 0) {
                                Text(
                                    text = "${transferState.activeStreams}× NIO",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = DeepCyan
                                )
                            }
                        }

                        if (transferState.totalBytes > 0L) {
                            LinearProgressIndicator(
                                progress = { transferState.overallProgress },
                                color = GlowCyan,
                                trackColor = tokens.textTertiary.copy(alpha = 0.2f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(CircleShape)
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    text = "${FormatUtils.formatFileSize(transferState.transferredBytes)} / ${FormatUtils.formatFileSize(transferState.totalBytes)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tokens.textPrimary
                                )
                                Text(
                                    text = "Peak %.1f MB/s".format(transferState.peakSpeedBytesPerSec / (1024.0 * 1024.0)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.textSecondary
                                )
                            }
                        }

                        if (transferState.items.isNotEmpty()) {
                            LazyColumn(
                                modifier = Modifier.heightIn(max = 128.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                items(transferState.items, key = { it.id }) { item ->
                                    TransferProgressItemRow(
                                        item = item,
                                        onPlay = {
                                            item.savedUriString?.let { uri ->
                                                onDismiss()
                                                onPlayCompletedUri(uri)
                                            }
                                        }
                                    )
                                }
                            }
                        }

                        if (transferState.isActive) {
                            OutlinedButton(
                                onClick = { NxTransferEngine.cancelActiveTransfer() },
                                shape = CircleShape,
                                modifier = Modifier.fillMaxWidth().height(40.dp)
                            ) {
                                Icon(Icons.Rounded.Close, null, tint = DangerColor, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Stop Transfer", color = DangerColor, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Send / Receive Mode Chips + Wi-Fi Direct shortcut
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = modeTab == 0,
                    onClick = { modeTab = 0 },
                    leadingIcon = { Icon(Icons.Rounded.Upload, null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Send") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = tokens.iconContainerBg,
                        selectedLabelColor = tokens.textPrimary
                    ),
                    modifier = Modifier.weight(1f).testTag("transfer_tab_send")
                )
                FilterChip(
                    selected = modeTab == 1,
                    onClick = { modeTab = 1 },
                    leadingIcon = { Icon(Icons.Rounded.Download, null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Receive") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = tokens.iconContainerBg,
                        selectedLabelColor = tokens.textPrimary
                    ),
                    modifier = Modifier.weight(1f).testTag("transfer_tab_receive")
                )
                IconButton(
                    onClick = { ShareHelper.openWifiDirectSettings(context) },
                    modifier = Modifier.testTag("transfer_wifi_direct_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Wifi,
                        contentDescription = stringResource(R.string.transfer_wifi_direct),
                        tint = DeepCyan
                    )
                }
            }

            if (modeTab == 1) {
                // Receive Mode — listens on 512KB NIO ServerSocketChannel with WakeLock & WifiLock
                GlassContainer(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "NX-to-NX Receiver (Unlimited Size & Count)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = tokens.textPrimary
                        )
                        Text(
                            text = "Enter this address on the sending NX Player device over Wi-Fi Direct, Hotspot, or LAN:",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(tokens.iconContainerBg)
                                .border(1.dp, GlowCyan.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = "${transferState.radio.localIp}:${NxTransferEngine.DATA_PORT}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = tokens.textPrimary
                            )
                        }
                        Button(
                            onClick = {
                                if (transferState.isServerListening) {
                                    NxTransferEngine.cancelActiveTransfer()
                                } else {
                                    NxTransferEngine.startReceiving(context)
                                }
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (transferState.isServerListening) DangerColor else DeepCyan,
                                contentColor = Color.White
                            ),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("transfer_start_receive_btn")
                        ) {
                            Icon(
                                imageVector = if (transferState.isServerListening) Icons.Rounded.Close else Icons.Rounded.Download,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (transferState.isServerListening) "Stop Receiving" else "Start High-Speed Receiver",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            } else {
                // Send Mode — unlimited multi-video & full folder selection + target IP NIO parallel push
                OutlinedTextField(
                    value = targetIp,
                    onValueChange = { targetIp = it.trim() },
                    singleLine = true,
                    label = { Text("Receiver IP (for direct NX-to-NX NIO)") },
                    placeholder = { Text("e.g., 192.168.49.1") },
                    modifier = Modifier.fillMaxWidth().testTag("transfer_target_ip_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${selected.size} selected · ${FormatUtils.formatFileSize(selectedTotalBytes)}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = DeepCyan
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        if (folders.isNotEmpty()) {
                            TextButton(onClick = { selectByFolder = !selectByFolder }) {
                                Text(if (selectByFolder) "Files" else "Folders", color = DeepCyan)
                            }
                        }
                        TextButton(onClick = {
                            selected = if (selected.size == videos.size && videos.isNotEmpty()) emptySet()
                            else videos.map { it.uriString }.toSet()
                        }) {
                            Text(if (selected.size == videos.size && videos.isNotEmpty()) "Clear" else "Select All", color = tokens.textPrimary)
                        }
                    }
                }

                if (selectByFolder && folders.isNotEmpty()) {
                    LazyColumn(modifier = Modifier.heightIn(max = 175.dp)) {
                        items(folders, key = { it.id }) { folder ->
                            val uris = folder.videos.map { it.uriString }
                            val allSelected = uris.isNotEmpty() && uris.all { it in selected }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selected = if (allSelected) selected - uris.toSet() else selected + uris.toSet()
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = allSelected,
                                    onCheckedChange = {
                                        selected = if (allSelected) selected - uris.toSet() else selected + uris.toSet()
                                    }
                                )
                                Icon(Icons.Rounded.Folder, null, tint = DeepCyan, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(folder.name, color = tokens.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${folder.videoCount} videos · ${FormatUtils.formatFileSize(folder.totalSizeBytes)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.textSecondary
                                    )
                                }
                            }
                        }
                    }
                } else if (videos.isEmpty()) {
                    Text(stringResource(R.string.empty_folders_title), color = tokens.textSecondary)
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 175.dp)) {
                        items(videos, key = { it.uriString }) { video ->
                            val isSelected = video.uriString in selected
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selected = if (isSelected) selected - video.uriString else selected + video.uriString
                                    }
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isSelected,
                                    onCheckedChange = {
                                        selected = if (isSelected) selected - video.uriString else selected + video.uriString
                                    }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(video.title, color = tokens.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(FormatUtils.formatFileSize(video.sizeBytes), style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                                }
                            }
                        }
                    }
                }

                // Dual action buttons: Direct NIO 4-stream Turbo Send + System Share fallback
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            if (selected.isEmpty()) {
                                onShowMessage(resources.getString(R.string.transfer_no_selection))
                            } else {
                                ShareHelper.shareMultipleVideos(context, selected.toList(), resources.getString(R.string.transfer_share_video))
                            }
                        },
                        shape = CircleShape,
                        modifier = Modifier.weight(0.42f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Share, null, modifier = Modifier.size(16.dp), tint = tokens.textPrimary)
                        Spacer(Modifier.width(4.dp))
                        Text("Share", color = tokens.textPrimary, maxLines = 1)
                    }
                    Button(
                        onClick = {
                            when {
                                selectedVideos.isEmpty() -> onShowMessage(resources.getString(R.string.transfer_no_selection))
                                targetIp.isBlank() -> onShowMessage("Enter Receiver IP or use Share / Wi-Fi Direct")
                                else -> NxTransferEngine.startSending(context, targetIp, selectedVideos)
                            }
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = DeepCyan, contentColor = Color.White),
                        modifier = Modifier.weight(0.58f).height(48.dp).testTag("transfer_send_nio_btn")
                    ) {
                        Icon(Icons.Rounded.Bolt, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Turbo Send (4×)", fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }

            // Helpful capability pill strip
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item(key = "cap_size") { CapabilityBadge("64-bit • No Size Cap") }
                item(key = "cap_count") { CapabilityBadge("Unlimited Files") }
                item(key = "cap_nio") { CapabilityBadge("512KB Zero-Copy NIO") }
                item(key = "cap_resume") { CapabilityBadge("Auto-Resume") }
            }

            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun CapabilityBadge(label: String) {
    val tokens = LocalNxTheme.current
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(tokens.iconContainerBg.copy(alpha = 0.72f))
            .border(0.7.dp, GlowCyan.copy(alpha = 0.45f), CircleShape)
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        Text(text = label, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = tokens.textPrimary)
    }
}

@Composable
private fun TransferProgressItemRow(
    item: TransferItemState,
    onPlay: () -> Unit
) {
    val tokens = LocalNxTheme.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = if (tokens.isLight) 0.55f else 0.08f))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = item.fileName,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = tokens.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (item.status == TransferItemStatus.FAILED && item.error != null) {
                    item.error
                } else {
                    "${FormatUtils.formatFileSize(item.transferredBytes)} / ${FormatUtils.formatFileSize(item.totalBytes)}"
                },
                fontSize = 10.sp,
                color = if (item.status == TransferItemStatus.FAILED) DangerColor else tokens.textSecondary
            )
            if (item.status == TransferItemStatus.TRANSFERRING) {
                LinearProgressIndicator(
                    progress = { item.progress },
                    color = GlowCyan,
                    trackColor = tokens.textTertiary.copy(alpha = 0.2f),
                    modifier = Modifier.fillMaxWidth().height(3.dp).clip(CircleShape)
                )
            }
        }
        if (item.status == TransferItemStatus.COMPLETED && item.savedUriString != null) {
            IconButton(onClick = onPlay, modifier = Modifier.testTag("transfer_play_${item.id}")) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = stringResource(R.string.action_play), tint = DeepCyan)
            }
            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(16.dp))
        }
    }
}
