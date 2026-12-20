package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.NxTransferEngine
import com.example.data.QrCodeUtils
import com.example.data.QrPeerInfo
import com.example.ui.theme.GlassContainer
import com.example.ui.theme.LocalNxTheme
import com.example.util.ShareHelper
import java.util.concurrent.Executors

private val ScanCyan = Color(0xFF00E5FF)
private val ScanOcean = Color(0xFF0284C7)

@Composable
fun TransferQrScannerDialog(
    selectedCount: Int,
    onPeerSelected: (QrPeerInfo) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val tokens = LocalNxTheme.current
    val transferState by NxTransferEngine.state.collectAsStateWithLifecycle()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var torchOn by remember { mutableStateOf(false) }
    var cameraRef by remember { mutableStateOf<Camera?>(null) }
    var manualIp by remember { mutableStateOf("") }
    var errorHint by remember { mutableStateOf<String?>(null) }
    var alreadyMatched by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted -> hasCameraPermission = granted }

    LaunchedEffect(Unit) {
        NxTransferEngine.startNearbyDiscovery(context)
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            NxTransferEngine.stopNearbyDiscovery()
            runCatching { cameraRef?.cameraControl?.enableTorch(false) }
        }
    }

    val scanAnim = rememberInfiniteTransition(label = "qr_scan")
    val lineFraction by scanAnim.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(
            animation = tween(1700, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "qr_line"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(tokens.backgroundBottom.copy(alpha = 0.96f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("qr_scanner_close_btn")) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close scanner", tint = tokens.textPrimary)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Scan Receiver QR",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = tokens.textPrimary
                        )
                        Text(
                            text = "Ready to send $selectedCount file${if (selectedCount == 1) "" else "s"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ScanOcean
                        )
                    }
                    if (hasCameraPermission) {
                        IconButton(
                            onClick = {
                                val next = !torchOn
                                torchOn = next
                                runCatching { cameraRef?.cameraControl?.enableTorch(next) }
                            }
                        ) {
                            Icon(
                                imageVector = if (torchOn) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                                contentDescription = "Toggle flash",
                                tint = if (torchOn) Color(0xFFF59E0B) else tokens.textPrimary
                            )
                        }
                    }
                    IconButton(onClick = { ShareHelper.openWifiDirectSettings(context) }) {
                        Icon(Icons.Rounded.Wifi, contentDescription = "Wi-Fi Direct", tint = ScanOcean)
                    }
                }

                // Live CameraX QR Scanner Viewport
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.12f)
                        .clip(RoundedCornerShape(26.dp))
                        .background(Color(0xFF0A192F))
                        .border(1.5.dp, ScanCyan.copy(alpha = 0.65f), RoundedCornerShape(26.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (hasCameraPermission) {
                        val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
                        DisposableEffect(analysisExecutor) {
                            onDispose { runCatching { analysisExecutor.shutdown() } }
                        }
                        AndroidView(
                            factory = { ctx ->
                                val previewView = PreviewView(ctx).apply {
                                    scaleType = PreviewView.ScaleType.FILL_CENTER
                                }
                                val providerFuture = ProcessCameraProvider.getInstance(ctx)
                                providerFuture.addListener({
                                    runCatching {
                                        val provider = providerFuture.get()
                                        val preview = Preview.Builder().build().apply {
                                            setSurfaceProvider(previewView.surfaceProvider)
                                        }
                                        val analysis = ImageAnalysis.Builder()
                                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                            .build()
                                        analysis.setAnalyzer(analysisExecutor) { proxy ->
                                            try {
                                                if (!alreadyMatched) {
                                                    val decoded = QrCodeUtils.decodeQrFromImageProxy(proxy)
                                                    val parsed = decoded?.let { QrCodeUtils.parsePeerPayload(it) }
                                                    if (parsed != null) {
                                                        alreadyMatched = true
                                                        previewView.post { onPeerSelected(parsed) }
                                                    }
                                                }
                                            } finally {
                                                proxy.close()
                                            }
                                        }
                                        provider.unbindAll()
                                        cameraRef = provider.bindToLifecycle(
                                            lifecycleOwner,
                                            CameraSelector.DEFAULT_BACK_CAMERA,
                                            preview,
                                            analysis
                                        )
                                    }
                                }, ContextCompat.getMainExecutor(ctx))
                                previewView
                            },
                            modifier = Modifier.fillMaxSize()
                        )

                        // Glowing corner brackets + animated scan beam
                        Canvas(modifier = Modifier.fillMaxSize().padding(36.dp)) {
                            val w = size.width
                            val h = size.height
                            val cornerLen = 32.dp.toPx()
                            val stroke = 4.dp.toPx()
                            // Top-left
                            drawLine(ScanCyan, Offset(0f, 0f), Offset(cornerLen, 0f), stroke)
                            drawLine(ScanCyan, Offset(0f, 0f), Offset(0f, cornerLen), stroke)
                            // Top-right
                            drawLine(ScanCyan, Offset(w, 0f), Offset(w - cornerLen, 0f), stroke)
                            drawLine(ScanCyan, Offset(w, 0f), Offset(w, cornerLen), stroke)
                            // Bottom-left
                            drawLine(ScanCyan, Offset(0f, h), Offset(cornerLen, h), stroke)
                            drawLine(ScanCyan, Offset(0f, h), Offset(0f, h - cornerLen), stroke)
                            // Bottom-right
                            drawLine(ScanCyan, Offset(w, h), Offset(w - cornerLen, h), stroke)
                            drawLine(ScanCyan, Offset(w, h), Offset(w, h - cornerLen), stroke)

                            val y = h * lineFraction
                            drawLine(
                                brush = Brush.horizontalGradient(
                                    listOf(Color.Transparent, ScanCyan, Color.White, ScanCyan, Color.Transparent)
                                ),
                                start = Offset(6f, y),
                                end = Offset(w - 6f, y),
                                strokeWidth = 3.dp.toPx()
                            )
                        }
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.QrCodeScanner,
                                contentDescription = null,
                                tint = ScanCyan,
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = "Camera permission is needed to scan the receiver's QR code.",
                                color = Color.White.copy(alpha = 0.9f),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Button(
                                onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                                colors = ButtonDefaults.buttonColors(containerColor = ScanCyan, contentColor = Color(0xFF042032)),
                                shape = CircleShape
                            ) {
                                Text("Enable Camera", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Live Nearby Radar Devices (UDP Discovery)
                GlassContainer(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth().weight(1f)) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF10B981))
                            )
                            Text(
                                text = "Nearby Radar (${transferState.nearbyPeers.size})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = tokens.textPrimary
                            )
                        }

                        if (transferState.nearbyPeers.isEmpty()) {
                            Text(
                                text = "Open Receive on the other NX Player phone (same Wi-Fi or Hotspot) — it will appear here automatically or scan its QR code.",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textSecondary
                            )
                        } else {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(transferState.nearbyPeers, key = { it.ip }) { peer ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(tokens.iconContainerBg.copy(alpha = 0.8f))
                                            .border(0.8.dp, ScanCyan.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                            .clickable {
                                                onPeerSelected(QrPeerInfo(peer.ip, peer.port, peer.deviceName))
                                            }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    Brush.linearGradient(listOf(ScanOcean, ScanCyan))
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Rounded.PhoneAndroid, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = peer.deviceName,
                                                fontWeight = FontWeight.Bold,
                                                color = tokens.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${peer.ip}:${peer.port}",
                                                fontSize = 11.sp,
                                                color = tokens.textSecondary
                                            )
                                        }
                                        Text(
                                            text = "Send",
                                            fontWeight = FontWeight.Bold,
                                            color = ScanOcean,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.weight(1f, fill = true))

                        // Manual IP fallback
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = manualIp,
                                onValueChange = {
                                    manualIp = it
                                    errorHint = null
                                },
                                singleLine = true,
                                label = { Text("Or enter Receiver IP") },
                                placeholder = { Text("192.168.49.1") },
                                isError = errorHint != null,
                                modifier = Modifier.weight(1f).testTag("qr_manual_ip_input")
                            )
                            OutlinedButton(
                                onClick = {
                                    val parsed = QrCodeUtils.parsePeerPayload(manualIp)
                                    if (parsed != null) {
                                        onPeerSelected(parsed)
                                    } else {
                                        errorHint = "Invalid IP"
                                    }
                                },
                                shape = CircleShape,
                                modifier = Modifier.height(52.dp).testTag("qr_manual_connect_btn")
                            ) {
                                Text("Connect", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
