package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.NxTransferEngine
import com.example.data.QrCodeUtils
import com.example.data.TransferItemState
import com.example.data.TransferItemStatus
import com.example.model.TransferPayloadType
import com.example.ui.theme.DangerColor
import com.example.ui.theme.GlassContainer
import com.example.ui.theme.LocalNxTheme
import com.example.util.FormatUtils
import com.example.util.ShareHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val EmeraldTeal = Color(0xFF0D9488)
private val EmeraldBright = Color(0xFF10B981)
private val OceanBlue = Color(0xFF0284C7)

@Composable
fun TransferReceiveScreen(
    onBack: () -> Unit,
    onPlayMedia: (uriString: String, isAudio: Boolean) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalNxTheme.current
    val transferState by NxTransferEngine.state.collectAsStateWithLifecycle()

    var qrBitmap by remember { mutableStateOf<Bitmap?>(null) }

    // Immediately start local high-speed ServerSocket + UDP Radar Beacon when opening Receive
    LaunchedEffect(Unit) {
        NxTransferEngine.startReceiving(context)
    }

    val payload = remember(transferState.radio.localIp, transferState.radio.port, transferState.radio.deviceName) {
        QrCodeUtils.encodePeerPayload(
            ip = transferState.radio.localIp,
            port = transferState.radio.port,
            deviceName = transferState.radio.deviceName
        )
    }

    LaunchedEffect(payload) {
        qrBitmap = withContext(Dispatchers.Default) {
            QrCodeUtils.generateQrBitmap(payload, sizePx = 560)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            // Keep running only if files are actively mid-transfer
            if (NxTransferEngine.state.value.activeStreams == 0) {
                NxTransferEngine.cancelActiveTransfer()
            }
        }
    }

    BackHandler {
        if (transferState.activeStreams == 0) NxTransferEngine.cancelActiveTransfer()
        onBack()
    }

    val radarAnim = rememberInfiniteTransition(label = "receive_radar")
    val ring1 by radarAnim.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Restart),
        label = "ring1"
    )
    val ring2 by radarAnim.animateFloat(
        initialValue = 0.0f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Restart),
        label = "ring2"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    if (transferState.activeStreams == 0) NxTransferEngine.cancelActiveTransfer()
                    onBack()
                },
                modifier = Modifier.testTag("receive_back_btn")
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = tokens.textPrimary)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Receive Files",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = tokens.textPrimary
                )
                Text(
                    text = "${transferState.radio.standardLabel} · ${transferState.radio.bandLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldTeal
                )
            }
            IconButton(onClick = { ShareHelper.openWifiDirectSettings(context) }) {
                Icon(Icons.Rounded.Wifi, contentDescription = "Wi-Fi Direct Settings", tint = EmeraldTeal)
            }
        }

        if (transferState.items.isNotEmpty()) {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(key = "recv_speedometer") {
                    FuturisticSpeedometerCard(
                        state = transferState,
                        onStop = { NxTransferEngine.cancelActiveTransfer() },
                        onClearCompleted = {
                            NxTransferEngine.clearCompletedSession()
                            NxTransferEngine.startReceiving(context)
                        }
                    )
                }
                items(transferState.items, key = { it.id }) { item ->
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
        } else {
            // Large Crisp QR Code Card with Live Animated Radar Rings while waiting for Sender
            GlassContainer(
                shape = RoundedCornerShape(26.dp),
                accentBorder = true,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp, horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(256.dp)) {
                        val maxR = size.minDimension / 2f
                        drawCircle(
                            color = EmeraldBright.copy(alpha = (1f - ring1) * 0.42f),
                            radius = maxR * ring1,
                            style = Stroke(width = 3.dp.toPx())
                        )
                        drawCircle(
                            color = OceanBlue.copy(alpha = (1f - ring2) * 0.30f),
                            radius = maxR * ((ring2 + 0.5f) % 1f),
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .size(196.dp)
                                .shadow(12.dp, RoundedCornerShape(22.dp), ambientColor = EmeraldBright.copy(alpha = 0.35f))
                                .clip(RoundedCornerShape(22.dp))
                                .background(Color.White)
                                .border(2.dp, EmeraldBright.copy(alpha = 0.65f), RoundedCornerShape(22.dp))
                                .padding(8.dp)
                                .testTag("receive_qr_code"),
                            contentAlignment = Alignment.Center
                        ) {
                            val bmp = qrBitmap
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Receiver QR Code",
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }

                        Text(
                            text = transferState.radio.deviceName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = tokens.textPrimary
                        )
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(EmeraldBright.copy(alpha = 0.14f))
                                .border(0.8.dp, EmeraldBright.copy(alpha = 0.55f), CircleShape)
                                .padding(horizontal = 14.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "${transferState.radio.localIp}:${transferState.radio.port}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldTeal
                            )
                        }
                        Text(
                            text = "Scan this QR from Sender's NX Player to connect instantly",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary
                        )
                    }
                }
            }

            // Waiting Status Card
            GlassContainer(
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth().weight(1f)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Speed, null, tint = EmeraldTeal, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = transferState.formattedLiveSpeed,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = EmeraldTeal
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = if (transferState.isServerListening) "Radar Active" else "Idle",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (transferState.isServerListening) EmeraldBright else tokens.textSecondary
                        )
                    }

                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "Waiting for incoming videos, photos, audio, APKs or files…\n4× NIO · 1MB Zero-Copy Ready",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            if (transferState.isServerListening) {
                                NxTransferEngine.cancelActiveTransfer()
                            } else {
                                NxTransferEngine.startReceiving(context)
                            }
                        },
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth().height(46.dp).testTag("receive_toggle_btn")
                    ) {
                        Icon(
                            imageVector = if (transferState.isServerListening) Icons.Rounded.Close else Icons.Rounded.Wifi,
                            contentDescription = null,
                            tint = if (transferState.isServerListening) DangerColor else EmeraldTeal,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (transferState.isServerListening) "Stop Receiver" else "Restart Receiver",
                            color = if (transferState.isServerListening) DangerColor else EmeraldTeal,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReceivedLiveItemRow(
    item: TransferItemState,
    onPlay: () -> Unit,
    onInstallApk: () -> Unit,
    onOpenFile: () -> Unit
) {
    val tokens = LocalNxTheme.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = if (tokens.isLight) 0.65f else 0.08f))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = item.fileName,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = tokens.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (item.status == TransferItemStatus.FAILED && item.error != null) item.error
                else "${FormatUtils.formatFileSize(item.transferredBytes)} / ${FormatUtils.formatFileSize(item.totalBytes)}" +
                    if (item.avgSpeedMbps > 0.0) " · %.1f MB/s".format(item.avgSpeedMbps) else "",
                fontSize = 10.sp,
                color = if (item.status == TransferItemStatus.FAILED) DangerColor else tokens.textSecondary
            )
            if (item.status == TransferItemStatus.TRANSFERRING) {
                LinearProgressIndicator(
                    progress = { item.progress },
                    color = EmeraldBright,
                    trackColor = tokens.textTertiary.copy(alpha = 0.2f),
                    modifier = Modifier.fillMaxWidth().height(3.dp).clip(CircleShape)
                )
            }
        }
        if (item.status == TransferItemStatus.COMPLETED) {
            Spacer(Modifier.width(8.dp))
            when (item.payloadType) {
                TransferPayloadType.APP -> {
                    Button(
                        onClick = onInstallApk,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldBright, contentColor = Color.White),
                        modifier = Modifier.height(34.dp).testTag("receive_install_${item.id}")
                    ) {
                        Icon(Icons.Rounded.Android, null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Install", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                TransferPayloadType.VIDEO, TransferPayloadType.AUDIO -> {
                    Button(
                        onClick = onPlay,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = OceanBlue, contentColor = Color.White),
                        modifier = Modifier.height(34.dp).testTag("receive_play_${item.id}")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(2.dp))
                        Text("Play", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                else -> {
                    OutlinedButton(
                        onClick = onOpenFile,
                        shape = CircleShape,
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text("Open", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(Modifier.width(4.dp))
            Icon(Icons.Rounded.CheckCircle, null, tint = EmeraldBright, modifier = Modifier.size(16.dp))
        }
    }
}
