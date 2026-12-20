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
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.NxTransferEngine
import com.example.data.TransferHistoryStore
import com.example.data.TransferItemState
import com.example.data.TransferItemStatus
import com.example.model.AudioTrack
import com.example.model.TransferHistoryEntry
import com.example.model.TransferPayloadItem
import com.example.model.TransferPayloadType
import com.example.model.TransferScreenMode
import com.example.model.VideoItem
import com.example.ui.theme.DangerColor
import com.example.ui.theme.GlassContainer
import com.example.ui.theme.LocalNxTheme
import com.example.util.FormatUtils
import com.example.util.ShareHelper

private val SendOceanStart = Color(0xFF0284C7)
private val SendCyanEnd = Color(0xFF00E5FF)
private val ReceiveEmeraldStart = Color(0xFF0D9488)
private val ReceiveTealEnd = Color(0xFF10B981)

@Composable
fun TransferHubScreen(
    videos: List<VideoItem>,
    audioTracks: List<AudioTrack>,
    onBack: () -> Unit,
    onPlayMedia: (uriString: String, isAudio: Boolean) -> Unit,
    onShowMessage: (String) -> Unit,
    bottomPaddingDp: Int = 110
) {
    val context = LocalContext.current
    val tokens = LocalNxTheme.current
    val transferState by NxTransferEngine.state.collectAsStateWithLifecycle()
    val history by TransferHistoryStore.history.collectAsStateWithLifecycle()

    var mode by remember { mutableStateOf(TransferScreenMode.HUB) }
    var pendingPayloads by remember { mutableStateOf<List<TransferPayloadItem>>(emptyList()) }
    var showQrScanner by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        TransferHistoryStore.ensureLoaded(context)
        NxTransferEngine.inspectRadio(context)
    }

    if (showQrScanner && pendingPayloads.isNotEmpty()) {
        TransferQrScannerDialog(
            selectedCount = pendingPayloads.size,
            onPeerSelected = { peer ->
                showQrScanner = false
                NxTransferEngine.startSendingPayloads(
                    context = context,
                    targetIp = peer.ip,
                    payloads = pendingPayloads,
                    port = peer.port,
                    peerName = peer.deviceName
                )
                onShowMessage("Sending ${pendingPayloads.size} file(s) to ${peer.deviceName}")
                pendingPayloads = emptyList()
                mode = TransferScreenMode.HUB
            },
            onDismiss = { showQrScanner = false }
        )
    }

    when (mode) {
        TransferScreenMode.SEND -> {
            TransferSendScreen(
                videos = videos,
                audioTracks = audioTracks,
                onBack = { mode = TransferScreenMode.HUB },
                onSendSelected = { selected ->
                    pendingPayloads = selected
                    showQrScanner = true
                }
            )
            return
        }

        TransferScreenMode.RECEIVE -> {
            TransferReceiveScreen(
                onBack = { mode = TransferScreenMode.HUB },
                onPlayMedia = onPlayMedia,
                onShowMessage = onShowMessage
            )
            return
        }

        TransferScreenMode.HUB -> Unit
    }

    BackHandler(onBack = onBack)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 10.dp,
            bottom = bottomPaddingDp.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header Row
        item(key = "hub_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("transfer_hub_back_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = tokens.textPrimary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "NX Transfer",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = tokens.textPrimary
                    )
                    Text(
                        text = "${transferState.radio.standardLabel} · ${transferState.radio.bandLabel} · Zero Data",
                        style = MaterialTheme.typography.labelSmall,
                        color = SendOceanStart
                    )
                }
                IconButton(
                    onClick = { ShareHelper.openWifiDirectSettings(context) },
                    modifier = Modifier.testTag("transfer_hub_wifi_btn")
                ) {
                    Icon(Icons.Rounded.Wifi, contentDescription = "Wi-Fi Direct", tint = SendOceanStart)
                }
            }
        }

        // Top Frosted Glass Card with Two Large Vibrant Buttons: Send & Receive
        item(key = "hub_actions_card") {
            GlassContainer(
                shape = RoundedCornerShape(26.dp),
                accentBorder = true,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // SEND — Ocean-Blue / Cyan gradient with Up-Arrow
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(132.dp)
                                .shadow(
                                    elevation = 12.dp,
                                    shape = RoundedCornerShape(22.dp),
                                    ambientColor = SendCyanEnd.copy(alpha = 0.45f),
                                    spotColor = SendOceanStart.copy(alpha = 0.45f)
                                )
                                .clip(RoundedCornerShape(22.dp))
                                .background(
                                    Brush.linearGradient(listOf(SendOceanStart, SendCyanEnd))
                                )
                                .border(1.2.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
                                .clickable { mode = TransferScreenMode.SEND }
                                .testTag("transfer_hub_send_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.24f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ArrowUpward,
                                        contentDescription = "Send",
                                        tint = Color.White,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                                Text(
                                    text = "Send",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                                Text(
                                    text = "Videos · Apps · Files",
                                    fontSize = 10.sp,
                                    color = Color.White.copy(alpha = 0.9f),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        // RECEIVE — Emerald-Teal gradient with Down-Arrow
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(132.dp)
                                .shadow(
                                    elevation = 12.dp,
                                    shape = RoundedCornerShape(22.dp),
                                    ambientColor = ReceiveTealEnd.copy(alpha = 0.45f),
                                    spotColor = ReceiveEmeraldStart.copy(alpha = 0.45f)
                                )
                                .clip(RoundedCornerShape(22.dp))
                                .background(
                                    Brush.linearGradient(listOf(ReceiveEmeraldStart, ReceiveTealEnd))
                                )
                                .border(1.2.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
                                .clickable { mode = TransferScreenMode.RECEIVE }
                                .testTag("transfer_hub_receive_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.24f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ArrowDownward,
                                        contentDescription = "Receive",
                                        tint = Color.White,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                                Text(
                                    text = "Receive",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                                Text(
                                    text = "Show QR & Radar",
                                    fontSize = 10.sp,
                                    color = Color.White.copy(alpha = 0.9f),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    // Capability chip row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MiniSpecPill("No Size Limit")
                        MiniSpecPill("512KB Turbo NIO")
                        MiniSpecPill("QR Pairing")
                    }
                }
            }
        }

        // Futuristic Crystal Light Glass Speedometer Gauge & Frosted File Queue Cards
        if (transferState.isActive && transferState.items.isNotEmpty() || transferState.items.isNotEmpty()) {
            item(key = "hub_speedometer") {
                FuturisticSpeedometerCard(
                    state = transferState,
                    onStop = { NxTransferEngine.cancelActiveTransfer() },
                    onClearCompleted = { NxTransferEngine.clearCompletedSession() }
                )
            }
            items(transferState.items, key = { "live_${it.id}" }) { item ->
                FrostedTransferQueueCard(
                    item = item,
                    onPlay = {
                        item.savedUriString?.let { uri ->
                            onPlayMedia(uri, item.payloadType == TransferPayloadType.AUDIO)
                        }
                    },
                    onInstallApk = {
                        val ok = ShareHelper.installApk(context, item.localFilePath, item.savedUriString)
                        if (!ok) onShowMessage("Unable to open APK installer")
                    },
                    onOpenFile = {
                        val ok = ShareHelper.openReceivedFile(context, item.localFilePath, item.savedUriString, item.mimeType)
                        if (!ok) onShowMessage("No app found to open this file")
                    }
                )
            }
        }

        // Bottom Frosted Glass Card: Transfer History (Sent & Received)
        item(key = "hub_history_header") {
            GlassContainer(
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.History, null, tint = SendOceanStart, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Transfer History",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = tokens.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        if (history.isNotEmpty()) {
                            TextButton(onClick = { TransferHistoryStore.clearAll(context) }) {
                                Icon(Icons.Rounded.DeleteOutline, null, tint = tokens.textSecondary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Clear", color = tokens.textSecondary, fontSize = 12.sp)
                            }
                        }
                    }

                    if (history.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                tint = tokens.textTertiary.copy(alpha = 0.6f),
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "No transfers yet",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.textSecondary
                            )
                            Text(
                                text = "Tap Send or Receive above to share videos, photos, audio, apps, and files offline.",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textTertiary
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            history.forEach { entry ->
                                TransferHistoryRow(
                                    entry = entry,
                                    onPlay = {
                                        entry.localUriString?.let { uri ->
                                            onPlayMedia(uri, entry.payloadType == TransferPayloadType.AUDIO)
                                        }
                                    },
                                    onInstallApk = {
                                        val ok = ShareHelper.installApk(context, entry.localFilePath, entry.localUriString)
                                        if (!ok) onShowMessage("Unable to open APK installer")
                                    },
                                    onOpenFile = {
                                        val ok = ShareHelper.openReceivedFile(context, entry.localFilePath, entry.localUriString, entry.mimeType)
                                        if (!ok) onShowMessage("No app found to open this file")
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

@Composable
private fun MiniSpecPill(text: String) {
    val tokens = LocalNxTheme.current
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(tokens.iconContainerBg.copy(alpha = 0.72f))
            .border(0.7.dp, SendCyanEnd.copy(alpha = 0.45f), CircleShape)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(text = text, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = tokens.textPrimary)
    }
}

@Composable
private fun HubProgressRow(
    item: TransferItemState,
    onPlay: () -> Unit,
    onInstallApk: () -> Unit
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
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.fileName,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = tokens.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (item.status == TransferItemStatus.FAILED && item.error != null) item.error
                else "${FormatUtils.formatFileSize(item.transferredBytes)} / ${FormatUtils.formatFileSize(item.totalBytes)}",
                fontSize = 10.sp,
                color = if (item.status == TransferItemStatus.FAILED) DangerColor else tokens.textSecondary
            )
            if (item.status == TransferItemStatus.TRANSFERRING) {
                LinearProgressIndicator(
                    progress = { item.progress },
                    color = SendCyanEnd,
                    trackColor = tokens.textTertiary.copy(alpha = 0.2f),
                    modifier = Modifier.fillMaxWidth().height(3.dp).clip(CircleShape)
                )
            }
        }
        if (item.status == TransferItemStatus.COMPLETED) {
            when (item.payloadType) {
                TransferPayloadType.APP -> {
                    TextButton(onClick = onInstallApk) {
                        Text("Install", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = ReceiveTealEnd)
                    }
                }
                TransferPayloadType.VIDEO, TransferPayloadType.AUDIO -> {
                    IconButton(onClick = onPlay) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = SendOceanStart)
                    }
                }
                else -> Icon(Icons.Rounded.CheckCircle, null, tint = ReceiveTealEnd, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun TransferHistoryRow(
    entry: TransferHistoryEntry,
    onPlay: () -> Unit,
    onInstallApk: () -> Unit,
    onOpenFile: () -> Unit
) {
    val tokens = LocalNxTheme.current
    val (typeIcon, tint) = when (entry.payloadType) {
        TransferPayloadType.VIDEO -> Icons.Rounded.VideoLibrary to SendOceanStart
        TransferPayloadType.PHOTO -> Icons.Rounded.Image to Color(0xFFEC4899)
        TransferPayloadType.AUDIO -> Icons.Rounded.MusicNote to Color(0xFF8B5CF6)
        TransferPayloadType.APP -> Icons.Rounded.Android to ReceiveTealEnd
        TransferPayloadType.FILE -> Icons.AutoMirrored.Rounded.InsertDriveFile to Color(0xFFF59E0B)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = if (tokens.isLight) 0.58f else 0.07f))
            .border(0.6.dp, tokens.glassBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(tint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(typeIcon, contentDescription = null, tint = tint, modifier = Modifier.size(21.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = entry.fileName,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                color = tokens.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (entry.isSent) "Sent" else "Received",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (entry.isSent) SendOceanStart else ReceiveEmeraldStart
                )
                Text(
                    text = "· ${FormatUtils.formatFileSize(entry.sizeBytes)}",
                    fontSize = 10.sp,
                    color = tokens.textSecondary
                )
                if (entry.avgSpeedMbps > 0.0) {
                    Text(
                        text = "· %.1f MB/s".format(entry.avgSpeedMbps),
                        fontSize = 10.sp,
                        color = tokens.textSecondary
                    )
                }
            }
        }
        Spacer(Modifier.width(6.dp))
        when (entry.payloadType) {
            TransferPayloadType.APP -> {
                Button(
                    onClick = onInstallApk,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = ReceiveTealEnd, contentColor = Color.White),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Text("Install APK", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
            TransferPayloadType.VIDEO, TransferPayloadType.AUDIO -> {
                Button(
                    onClick = onPlay,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = SendOceanStart, contentColor = Color.White),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(2.dp))
                    Text("Play", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
            else -> {
                OutlinedButton(
                    onClick = onOpenFile,
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Text("Open", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
