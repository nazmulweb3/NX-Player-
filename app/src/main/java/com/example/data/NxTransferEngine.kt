package com.example.data

import android.content.Context
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.Build
import android.os.PowerManager
import android.provider.MediaStore
import com.example.model.NearbyPeer
import com.example.model.TransferHistoryEntry
import com.example.model.TransferPayloadItem
import com.example.model.TransferPayloadType
import com.example.model.VideoItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.RandomAccessFile
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.StandardSocketOptions
import java.nio.ByteBuffer
import java.nio.channels.Channels
import java.nio.channels.FileChannel
import java.nio.channels.ServerSocketChannel
import java.nio.channels.SocketChannel
import java.nio.charset.StandardCharsets
import java.util.concurrent.atomic.AtomicLong

enum class TransferDirection { IDLE, SENDING, RECEIVING }

enum class TransferItemStatus { QUEUED, TRANSFERRING, COMPLETED, FAILED }

data class TransferItemState(
    val id: String,
    val fileName: String,
    val totalBytes: Long,
    val transferredBytes: Long = 0L,
    val status: TransferItemStatus = TransferItemStatus.QUEUED,
    val savedUriString: String? = null,
    val localFilePath: String? = null,
    val mimeType: String = "video/*",
    val payloadType: TransferPayloadType = TransferPayloadType.VIDEO,
    val avgSpeedMbps: Double = 0.0,
    val error: String? = null
) {
    val progress: Float
        get() = if (totalBytes > 0L) (transferredBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
}

data class RadioCapability(
    val bandLabel: String,
    val standardLabel: String,
    val linkSpeedMbps: Int,
    val localIp: String,
    val port: Int = NxTransferEngine.DATA_PORT,
    val deviceName: String = QrCodeUtils.localDeviceName()
)

data class TransferEngineState(
    val direction: TransferDirection = TransferDirection.IDLE,
    val isActive: Boolean = false,
    val isServerListening: Boolean = false,
    val connectedPeerName: String = "",
    val radio: RadioCapability = RadioCapability("Auto", "Wi-Fi", 0, "127.0.0.1"),
    val nearbyPeers: List<NearbyPeer> = emptyList(),
    val items: List<TransferItemState> = emptyList(),
    val totalBytes: Long = 0L,
    val transferredBytes: Long = 0L,
    val currentSpeedBytesPerSec: Double = 0.0,
    val peakSpeedBytesPerSec: Double = 0.0,
    val activeStreams: Int = 0,
    val statusMessage: String = "",
    val resumeCount: Int = 0,
    val etaSeconds: Long = -1L
) {
    val speedMbpsFormatted: Double get() = currentSpeedBytesPerSec / (1024.0 * 1024.0)
    val overallProgress: Float
        get() = if (totalBytes > 0L) (transferredBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
    val formattedLiveSpeed: String get() = NxTransferEngine.formatSpeed(currentSpeedBytesPerSec)
    val formattedPeakSpeed: String get() = NxTransferEngine.formatSpeed(peakSpeedBytesPerSec)
    val formattedEta: String get() = NxTransferEngine.formatEta(etaSeconds)
}

/**
 * High-throughput offline NX-to-NX P2P transfer engine:
 * - Zero file size limits (64-bit Long byte headers, supports 10GB/50GB+ single 4K files).
 * - Zero file count limits (supports unlimited Videos, Photos, Audio, APKs, and Files/Folders).
 * - 512KB direct NIO ByteBuffers + FileChannel.transferTo / transferFrom zero-copy path.
 * - TCP_NODELAY = true + 512KB socket buffers + up to 4 concurrent data streams.
 * - Built-in UDP Nearby Radar Discovery Beacon (port 45921) for instant zero-config pairing.
 * - Auto-saves completed Sent/Received entries to TransferHistoryStore with real MB/s speed.
 * - Partial WakeLock + Wi-Fi Low-Latency / High-Perf Lock while active.
 */
object NxTransferEngine {
    const val DATA_PORT = 45920
    const val DISCOVERY_PORT = 45921
    const val MAX_PARALLEL_STREAMS = 4
    private const val MAGIC = 0x4E585432 // "NXT2"
    private const val BUFFER_BYTES = 1024 * 1024 // 1 MB direct NIO buffer for peak throughput
    private const val SOCKET_BUF_BYTES = 2 * 1024 * 1024 // 2 MB socket buffer (kernel-clamped)
    private const val ZERO_COPY_CHUNK_BYTES = 16L * 1024L * 1024L // 16 MB transferTo/transferFrom burst
    private const val CHECKPOINT_INTERVAL_BYTES = 64L * 1024L * 1024L // every 64 MB to avoid UFS stalls
    private const val MAX_RETRIES_PER_FILE = 3
    private const val CHECKPOINT_PREFS = "nx_transfer_checkpoints"
    private const val BEACON_PREFIX = "NX_PEER_V1"

    fun formatSpeed(bytesPerSec: Double): String {
        val mbps = (bytesPerSec / (1024.0 * 1024.0)).coerceAtLeast(0.0)
        return if (mbps >= 1024.0) {
            "%.2f GB/s".format(mbps / 1024.0)
        } else {
            "%.1f MB/s".format(mbps)
        }
    }

    fun formatEta(seconds: Long): String {
        if (seconds < 0L) return "--:--"
        val hrs = seconds / 3600L
        val mins = (seconds % 3600L) / 60L
        val secs = seconds % 60L
        return if (hrs > 0L) {
            "%d:%02d:%02d".format(hrs, mins, secs)
        } else {
            "%02d:%02ds".format(mins, secs)
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow(TransferEngineState())
    val state: StateFlow<TransferEngineState> = _state.asStateFlow()

    private var activeJob: Job? = null
    private var discoveryListenJob: Job? = null
    private var discoveryBroadcastJob: Job? = null
    private var serverChannel: ServerSocketChannel? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var wifiLock: WifiManager.WifiLock? = null

    fun inspectRadio(context: Context): RadioCapability {
        return runCatching {
            val wifi = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            val info = runCatching { wifi?.connectionInfo }.getOrNull()
            val freqMhz = info?.frequency ?: 0
            val speedMbps = info?.linkSpeed?.coerceAtLeast(0) ?: 0
            val standard = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                when (runCatching { info?.wifiStandard }.getOrNull()) {
                    7 -> "Wi-Fi 7 (802.11be)"
                    6 -> "Wi-Fi 6/6E (802.11ax)"
                    5 -> "Wi-Fi 5 (802.11ac)"
                    4 -> "Wi-Fi 4 (802.11n)"
                    else -> "Wi-Fi Direct / LAN"
                }
            } else {
                if (freqMhz >= 5000) "Wi-Fi 5/6" else "Wi-Fi"
            }
            val band = when {
                freqMhz in 5925..7125 -> "6 GHz"
                freqMhz in 4900..5924 -> "5 GHz"
                freqMhz in 2400..2500 -> "2.4 GHz"
                else -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && runCatching { wifi?.is6GHzBandSupported == true }.getOrDefault(false)) "6 GHz Ready"
                else if (runCatching { wifi?.is5GHzBandSupported == true }.getOrDefault(false)) "5 GHz Ready"
                else "Auto Band"
            }
            val ip = resolveLocalIpv4()
            val cap = RadioCapability(
                bandLabel = band,
                standardLabel = standard,
                linkSpeedMbps = speedMbps,
                localIp = ip,
                deviceName = QrCodeUtils.localDeviceName()
            )
            _state.update { it.copy(radio = cap) }
            cap
        }.getOrElse {
            val fallback = RadioCapability("Auto Band", "Wi-Fi Direct / LAN", 0, resolveLocalIpv4())
            _state.update { it.copy(radio = fallback) }
            fallback
        }
    }

    private fun resolveLocalIpv4(): String {
        return runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            var fallback: String? = null
            while (interfaces != null && interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                if (!iface.isUp || iface.isLoopback) continue
                val addrs = iface.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val ip = addr.hostAddress ?: continue
                        if (iface.name.contains("p2p", true) || iface.name.contains("wlan", true) || iface.name.contains("ap", true)) {
                            return@runCatching ip
                        }
                        if (fallback == null) fallback = ip
                    }
                }
            }
            fallback ?: "0.0.0.0"
        }.getOrDefault("0.0.0.0")
    }

    fun startNearbyDiscovery(context: Context) {
        if (discoveryListenJob?.isActive == true) return
        val myIp = inspectRadio(context).localIp
        discoveryListenJob = scope.launch {
            var socket: DatagramSocket? = null
            try {
                socket = DatagramSocket(null).apply {
                    reuseAddress = true
                    broadcast = true
                    soTimeout = 2000
                    bind(InetSocketAddress(DISCOVERY_PORT))
                }
                val buf = ByteArray(512)
                while (isActive) {
                    val packet = DatagramPacket(buf, buf.size)
                    val got = runCatching { socket.receive(packet); true }.getOrDefault(false)
                    val now = System.currentTimeMillis()
                    if (got) {
                        val msg = String(packet.data, 0, packet.length, StandardCharsets.UTF_8)
                        val parts = msg.split("|")
                        if (parts.size >= 4 && parts[0] == BEACON_PREFIX) {
                            val ip = parts[1].trim()
                            val port = parts[2].toIntOrNull() ?: DATA_PORT
                            val name = parts[3].trim().ifBlank { "NX Player" }
                            if (ip.isNotBlank() && ip != "0.0.0.0" && ip != myIp) {
                                _state.update { s ->
                                    val filtered = s.nearbyPeers.filterNot { it.ip == ip || now - it.lastSeenMs > 8_000L }
                                    s.copy(nearbyPeers = (listOf(NearbyPeer(ip, port, name, now)) + filtered).take(8))
                                }
                            }
                        }
                    } else {
                        _state.update { s ->
                            val fresh = s.nearbyPeers.filter { now - it.lastSeenMs <= 8_000L }
                            if (fresh.size == s.nearbyPeers.size) s else s.copy(nearbyPeers = fresh)
                        }
                    }
                }
            } catch (_: Exception) {
                // Socket closed cleanly
            } finally {
                runCatching { socket?.close() }
            }
        }
    }

    fun stopNearbyDiscovery() {
        discoveryListenJob?.cancel()
        discoveryListenJob = null
    }

    private fun startReceiverBeacon(radio: RadioCapability) {
        discoveryBroadcastJob?.cancel()
        discoveryBroadcastJob = scope.launch {
            var socket: DatagramSocket? = null
            try {
                socket = DatagramSocket().apply { broadcast = true }
                val payload = "$BEACON_PREFIX|${radio.localIp}|${radio.port}|${radio.deviceName}"
                    .toByteArray(StandardCharsets.UTF_8)
                val bcast = InetAddress.getByName("255.255.255.255")
                while (isActive) {
                    runCatching {
                        socket.send(DatagramPacket(payload, payload.size, bcast, DISCOVERY_PORT))
                    }
                    // Also send to subnet broadcast (e.g. 192.168.49.255 for Wi-Fi Direct/Hotspot)
                    val dot = radio.localIp.lastIndexOf('.')
                    if (dot > 0 && radio.localIp != "0.0.0.0") {
                        runCatching {
                            val subAddr = InetAddress.getByName("${radio.localIp.substring(0, dot)}.255")
                            socket.send(DatagramPacket(payload, payload.size, subAddr, DISCOVERY_PORT))
                        }
                    }
                    delay(1500L)
                }
            } catch (_: Exception) {
                // Closed on stop
            } finally {
                runCatching { socket?.close() }
            }
        }
    }

    private fun stopReceiverBeacon() {
        discoveryBroadcastJob?.cancel()
        discoveryBroadcastJob = null
    }

    private fun acquirePerformanceLocks(context: Context) {
        releasePerformanceLocks()
        val app = context.applicationContext
        runCatching {
            val pm = app.getSystemService(Context.POWER_SERVICE) as? PowerManager
            wakeLock = pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "nxplayer:transfer_wakelock")?.apply {
                setReferenceCounted(false)
                runCatching { acquire(6 * 60 * 60 * 1000L) }
            }
        }
        runCatching {
            val wm = app.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            @Suppress("DEPRECATION")
            val lockMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                WifiManager.WIFI_MODE_FULL_LOW_LATENCY
            } else {
                WifiManager.WIFI_MODE_FULL_HIGH_PERF
            }
            wifiLock = wm?.createWifiLock(lockMode, "nxplayer:transfer_wifilock")?.apply {
                setReferenceCounted(false)
                runCatching { acquire() }
            }
        }
    }

    private fun releasePerformanceLocks() {
        runCatching { if (wakeLock?.isHeld == true) wakeLock?.release() }
        runCatching { if (wifiLock?.isHeld == true) wifiLock?.release() }
        wakeLock = null
        wifiLock = null
    }

    private fun saveCheckpoint(context: Context, fileId: String, offsetBytes: Long) {
        runCatching {
            context.getSharedPreferences(CHECKPOINT_PREFS, Context.MODE_PRIVATE)
                .edit()
                .putLong(fileId, offsetBytes)
                .apply()
        }
    }

    private fun loadCheckpoint(context: Context, fileId: String): Long {
        return runCatching {
            context.getSharedPreferences(CHECKPOINT_PREFS, Context.MODE_PRIVATE)
                .getLong(fileId, 0L)
                .coerceAtLeast(0L)
        }.getOrDefault(0L)
    }

    private fun clearCheckpoint(context: Context, fileId: String) {
        runCatching {
            context.getSharedPreferences(CHECKPOINT_PREFS, Context.MODE_PRIVATE)
                .edit()
                .remove(fileId)
                .apply()
        }
    }

    fun startReceiving(context: Context, port: Int = DATA_PORT) {
        cancelActiveTransfer()
        val app = context.applicationContext
        TransferHistoryStore.ensureLoaded(app)
        val radio = inspectRadio(app).copy(port = port)
        acquirePerformanceLocks(app)

        _state.value = TransferEngineState(
            direction = TransferDirection.RECEIVING,
            isActive = true,
            isServerListening = true,
            radio = radio,
            statusMessage = "Waiting for sender on ${radio.localIp}:$port"
        )
        startReceiverBeacon(radio)

        activeJob = scope.launch {
            val bytesCounter = AtomicLong(0L)
            val speedJob = launchSpeedMeter(bytesCounter)
            try {
                val ssc = ServerSocketChannel.open().apply {
                    setOption(StandardSocketOptions.SO_REUSEADDR, true)
                    setOption(StandardSocketOptions.SO_RCVBUF, SOCKET_BUF_BYTES)
                    bind(InetSocketAddress(port))
                }
                serverChannel = ssc
                while (isActive && ssc.isOpen) {
                    val clientChannel = runCatching { ssc.accept() }.getOrNull() ?: break
                    launch {
                        handleIncomingConnection(app, clientChannel, bytesCounter)
                    }
                }
            } catch (_: Exception) {
                // Channel closed on cancel/stop
            } finally {
                stopReceiverBeacon()
                speedJob.cancel()
                runCatching { serverChannel?.close() }
                serverChannel = null
                releasePerformanceLocks()
                _state.update {
                    it.copy(
                        isActive = false,
                        isServerListening = false,
                        currentSpeedBytesPerSec = 0.0,
                        activeStreams = 0
                    )
                }
            }
        }
    }

    private suspend fun handleIncomingConnection(
        context: Context,
        socketChannel: SocketChannel,
        globalBytesCounter: AtomicLong
    ) = withContext(Dispatchers.IO) {
        _state.update { it.copy(activeStreams = it.activeStreams + 1) }
        val startNs = System.nanoTime()
        try {
            socketChannel.configureBlocking(true)
            val socket = socketChannel.socket()
            socket.tcpNoDelay = true
            socket.keepAlive = true
            runCatching { socket.trafficClass = 0x10 or 0x08 } // IPTOS_LOWDELAY | IPTOS_THROUGHPUT
            runCatching { socket.receiveBufferSize = SOCKET_BUF_BYTES }
            runCatching { socket.sendBufferSize = SOCKET_BUF_BYTES }
            socket.soTimeout = 30_000

            val dis = DataInputStream(socket.getInputStream())
            val dos = DataOutputStream(socket.getOutputStream())

            val magic = dis.readInt()
            if (magic != MAGIC) return@withContext

            val fileId = dis.readUTF()
            val fileName = sanitizeFileName(dis.readUTF())
            val mimeType = dis.readUTF().ifBlank { "application/octet-stream" }
            val totalSize = dis.readLong() // 64-bit Long: zero 2GB overflow
            val payloadType = TransferPayloadType.fromMimeAndName(mimeType, fileName)

            val baseDir = context.getExternalFilesDir(null) ?: context.filesDir
            val outDir = File(baseDir, "NX Transfer/${payloadType.folderName}").apply { mkdirs() }
            val partFile = File(outDir, "$fileName.nxpart")
            val finalFile = File(outDir, fileName)

            val savedOffset = if (partFile.exists()) {
                minOf(partFile.length(), loadCheckpoint(context, fileId).coerceAtLeast(partFile.length()))
            } else {
                0L
            }

            // Send 64-bit resume offset back to sender
            dos.writeLong(savedOffset)
            dos.flush()

            registerOrUpdateItem(
                TransferItemState(
                    id = fileId,
                    fileName = fileName,
                    totalBytes = totalSize,
                    transferredBytes = savedOffset,
                    status = TransferItemStatus.TRANSFERRING,
                    mimeType = mimeType,
                    payloadType = payloadType
                )
            )
            _state.update { s ->
                s.copy(
                    totalBytes = s.items.sumOf { it.totalBytes },
                    transferredBytes = s.items.sumOf { it.transferredBytes },
                    statusMessage = "Receiving $fileName"
                )
            }

            var received = savedOffset
            RandomAccessFile(partFile, "rw").use { raf ->
                raf.seek(savedOffset)
                val outChannel = raf.channel
                val directBuf = ByteBuffer.allocateDirect(BUFFER_BYTES)
                val inChannel = Channels.newChannel(dis)
                while (received < totalSize && isActive) {
                    val remaining = totalSize - received
                    val count = if (dis.available() > 0) {
                        directBuf.clear()
                        if (remaining < directBuf.capacity()) directBuf.limit(remaining.toInt())
                        val read = inChannel.read(directBuf)
                        if (read <= 0) -1L else {
                            directBuf.flip()
                            while (directBuf.hasRemaining()) outChannel.write(directBuf)
                            read.toLong()
                        }
                    } else {
                        val chunk = minOf(remaining, ZERO_COPY_CHUNK_BYTES)
                        outChannel.transferFrom(socketChannel, received, chunk)
                    }
                    if (count <= 0L) break
                    received += count
                    globalBytesCounter.addAndGet(count)
                    updateItemProgress(fileId, received)
                    if (received % CHECKPOINT_INTERVAL_BYTES < BUFFER_BYTES) {
                        saveCheckpoint(context, fileId, received)
                    }
                }
            }

            if (received >= totalSize && totalSize >= 0L) {
                if (finalFile.exists()) finalFile.delete()
                if (partFile.exists()) partFile.renameTo(finalFile)
                clearCheckpoint(context, fileId)
                val elapsedSec = ((System.nanoTime() - startNs) / 1_000_000_000.0).coerceAtLeast(0.05)
                val avgMbps = ((totalSize - savedOffset).coerceAtLeast(0L) / (1024.0 * 1024.0)) / elapsedSec
                val localUri = Uri.fromFile(finalFile).toString()
                markItemCompleted(fileId, totalSize, localUri, finalFile.absolutePath, avgMbps)
                TransferHistoryStore.record(
                    context,
                    TransferHistoryEntry(
                        id = fileId,
                        fileName = fileName,
                        sizeBytes = totalSize,
                        avgSpeedMbps = avgMbps,
                        payloadType = payloadType,
                        isSent = false,
                        timestampMs = System.currentTimeMillis(),
                        localUriString = localUri,
                        localFilePath = finalFile.absolutePath,
                        mimeType = mimeType
                    )
                )
            } else {
                saveCheckpoint(context, fileId, received)
                markItemFailed(fileId, "Paused at ${com.example.util.FormatUtils.formatFileSize(received)} — ready to resume")
            }
        } catch (e: Exception) {
            _state.update { it.copy(statusMessage = e.localizedMessage ?: "Transfer paused") }
        } finally {
            runCatching { socketChannel.close() }
            _state.update { it.copy(activeStreams = (it.activeStreams - 1).coerceAtLeast(0)) }
        }
    }

    fun startSending(
        context: Context,
        targetIp: String,
        videos: List<VideoItem>,
        port: Int = DATA_PORT
    ) {
        val payloads = videos.map { v ->
            TransferPayloadItem(
                id = "${v.id}_${v.sizeBytes}",
                title = v.title,
                fileName = v.displayName.ifBlank { "${v.title}.mp4" },
                uriString = v.uriString,
                sizeBytes = v.sizeBytes.coerceAtLeast(0L),
                mimeType = v.mimeType.ifBlank { "video/*" },
                payloadType = TransferPayloadType.VIDEO
            )
        }
        startSendingPayloads(context, targetIp, payloads, port)
    }

    fun startSendingPayloads(
        context: Context,
        targetIp: String,
        payloads: List<TransferPayloadItem>,
        port: Int = DATA_PORT,
        peerName: String = ""
    ) {
        if (payloads.isEmpty()) return
        cancelActiveTransfer()
        val app = context.applicationContext
        TransferHistoryStore.ensureLoaded(app)
        val radio = inspectRadio(app).copy(port = port)
        acquirePerformanceLocks(app)

        val queueItems = payloads.map { p ->
            TransferItemState(
                id = p.id,
                fileName = p.fileName,
                totalBytes = p.sizeBytes.coerceAtLeast(0L),
                transferredBytes = 0L,
                status = TransferItemStatus.QUEUED,
                savedUriString = p.uriString,
                localFilePath = p.localFilePath,
                mimeType = p.mimeType,
                payloadType = p.payloadType
            )
        }
        val grandTotal = queueItems.sumOf { it.totalBytes }

        _state.value = TransferEngineState(
            direction = TransferDirection.SENDING,
            isActive = true,
            connectedPeerName = peerName.ifBlank { targetIp },
            radio = radio,
            nearbyPeers = _state.value.nearbyPeers,
            items = queueItems,
            totalBytes = grandTotal,
            transferredBytes = 0L,
            statusMessage = "Connecting to ${peerName.ifBlank { targetIp }}…"
        )

        activeJob = scope.launch {
            val bytesCounter = AtomicLong(0L)
            val speedJob = launchSpeedMeter(bytesCounter)
            val semaphore = Semaphore(MAX_PARALLEL_STREAMS)
            try {
                coroutineScope {
                    payloads.mapIndexed { idx, payload ->
                        val itemId = queueItems[idx].id
                        async {
                            semaphore.withPermit {
                                sendSinglePayloadWithRetry(app, targetIp, port, itemId, payload, bytesCounter)
                            }
                        }
                    }.awaitAll()
                }
                _state.update { s ->
                    val doneCount = s.items.count { it.status == TransferItemStatus.COMPLETED }
                    s.copy(
                        isActive = false,
                        currentSpeedBytesPerSec = 0.0,
                        activeStreams = 0,
                        statusMessage = "Sent $doneCount / ${s.items.size} files"
                    )
                }
            } finally {
                speedJob.cancel()
                releasePerformanceLocks()
                _state.update { it.copy(isActive = false, activeStreams = 0, currentSpeedBytesPerSec = 0.0) }
            }
        }
    }

    private suspend fun sendSinglePayloadWithRetry(
        context: Context,
        targetIp: String,
        port: Int,
        itemId: String,
        payload: TransferPayloadItem,
        globalBytesCounter: AtomicLong
    ) = withContext(Dispatchers.IO) {
        var attempt = 0
        var lastError: String? = null
        while (attempt < MAX_RETRIES_PER_FILE && isActive) {
            attempt++
            val startNs = System.nanoTime()
            _state.update { it.copy(activeStreams = it.activeStreams + 1) }
            var socketChannel: SocketChannel? = null
            try {
                markItemStatus(itemId, TransferItemStatus.TRANSFERRING)
                socketChannel = SocketChannel.open().apply {
                    configureBlocking(true)
                    setOption(StandardSocketOptions.TCP_NODELAY, true)
                    setOption(StandardSocketOptions.SO_KEEPALIVE, true)
                    runCatching { setOption(StandardSocketOptions.SO_SNDBUF, SOCKET_BUF_BYTES) }
                    runCatching { setOption(StandardSocketOptions.SO_RCVBUF, SOCKET_BUF_BYTES) }
                    runCatching { socket().trafficClass = 0x10 or 0x08 } // IPTOS_LOWDELAY | IPTOS_THROUGHPUT
                    socket().soTimeout = 30_000
                    socket().connect(InetSocketAddress(targetIp, port), 10_000)
                }
                val socket = socketChannel.socket()
                val dos = DataOutputStream(BufferedOutputStream(socket.getOutputStream(), 16384))
                val dis = DataInputStream(BufferedInputStream(socket.getInputStream(), 16384))

                val localFile = payload.localFilePath?.let { File(it) }?.takeIf { it.exists() && it.canRead() }
                val uri = Uri.parse(payload.uriString)
                val exactSize = localFile?.length() ?: resolveExactSize(context, uri, payload.sizeBytes)
                val fileName = sanitizeFileName(payload.fileName)

                // Write 64-bit header (zero 2GB overflow)
                dos.writeInt(MAGIC)
                dos.writeUTF(itemId)
                dos.writeUTF(fileName)
                dos.writeUTF(payload.mimeType.ifBlank { "application/octet-stream" })
                dos.writeLong(exactSize)
                dos.flush()

                // Receiver sends back 64-bit checkpoint offset
                val resumeOffset = dis.readLong().coerceIn(0L, exactSize)
                if (resumeOffset > 0L) {
                    _state.update { it.copy(resumeCount = it.resumeCount + 1) }
                    updateItemProgress(itemId, resumeOffset)
                }

                var sent = resumeOffset
                if (localFile != null) {
                    FileInputStream(localFile).use { fis ->
                        val fileChannel: FileChannel = fis.channel
                        if (resumeOffset > 0L) fileChannel.position(resumeOffset)
                        while (sent < exactSize && isActive) {
                            val chunk = minOf(exactSize - sent, ZERO_COPY_CHUNK_BYTES)
                            val count = fileChannel.transferTo(sent, chunk, socketChannel)
                            if (count <= 0L) break
                            sent += count
                            globalBytesCounter.addAndGet(count)
                            updateItemProgress(itemId, sent)
                        }
                    }
                } else {
                    val pfd = runCatching { context.contentResolver.openFileDescriptor(uri, "r") }.getOrNull()
                    if (pfd != null) {
                        pfd.use { descriptor ->
                            FileInputStream(descriptor.fileDescriptor).use { fis ->
                                val fileChannel: FileChannel = fis.channel
                                if (resumeOffset > 0L) fileChannel.position(resumeOffset)
                                while (sent < exactSize && isActive) {
                                    val chunk = minOf(exactSize - sent, ZERO_COPY_CHUNK_BYTES)
                                    val count = fileChannel.transferTo(sent, chunk, socketChannel)
                                    if (count <= 0L) break
                                    sent += count
                                    globalBytesCounter.addAndGet(count)
                                    updateItemProgress(itemId, sent)
                                }
                            }
                        }
                    } else {
                        val stream = context.contentResolver.openInputStream(uri)
                            ?: error("Cannot open ${payload.title}")
                        stream.use { input ->
                            if (resumeOffset > 0L) skipFully(input, resumeOffset)
                            val buffer = ByteArray(BUFFER_BYTES)
                            while (isActive) {
                                val read = input.read(buffer)
                                if (read <= 0) break
                                dos.write(buffer, 0, read)
                                sent += read.toLong()
                                globalBytesCounter.addAndGet(read.toLong())
                                updateItemProgress(itemId, sent)
                            }
                            dos.flush()
                        }
                    }
                }

                val elapsedSec = ((System.nanoTime() - startNs) / 1_000_000_000.0).coerceAtLeast(0.05)
                val avgMbps = ((exactSize - resumeOffset).coerceAtLeast(0L) / (1024.0 * 1024.0)) / elapsedSec
                markItemCompleted(itemId, exactSize, payload.uriString, payload.localFilePath, avgMbps)
                TransferHistoryStore.record(
                    context,
                    TransferHistoryEntry(
                        id = itemId,
                        fileName = fileName,
                        sizeBytes = exactSize,
                        avgSpeedMbps = avgMbps,
                        payloadType = payload.payloadType,
                        isSent = true,
                        timestampMs = System.currentTimeMillis(),
                        localUriString = payload.uriString,
                        localFilePath = payload.localFilePath,
                        mimeType = payload.mimeType
                    )
                )
                return@withContext
            } catch (e: Exception) {
                lastError = e.localizedMessage ?: "Connection reset"
                if (attempt < MAX_RETRIES_PER_FILE) {
                    _state.update { it.copy(statusMessage = "Retrying ${payload.title} ($attempt/$MAX_RETRIES_PER_FILE)…") }
                }
            } finally {
                runCatching { socketChannel?.close() }
                _state.update { it.copy(activeStreams = (it.activeStreams - 1).coerceAtLeast(0)) }
            }
        }
        markItemFailed(itemId, lastError ?: "Failed after $MAX_RETRIES_PER_FILE attempts")
    }

    private fun resolveExactSize(context: Context, uri: Uri, fallback: Long): Long {
        if (fallback > 0L) return fallback
        return runCatching {
            context.contentResolver.query(uri, arrayOf(MediaStore.MediaColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getLong(0) else 0L
            } ?: 0L
        }.getOrDefault(fallback.coerceAtLeast(0L))
    }

    private fun skipFully(input: java.io.InputStream, bytes: Long) {
        var remaining = bytes
        while (remaining > 0L) {
            val skipped = input.skip(remaining)
            if (skipped <= 0L) break
            remaining -= skipped
        }
    }

    private fun sanitizeFileName(name: String): String {
        val cleaned = name.replace(Regex("[\\\\/:*?\"<>|]"), "_").trim()
        return cleaned.ifBlank { "nx_file_${System.currentTimeMillis()}" }
    }

    private fun CoroutineScope.launchSpeedMeter(counter: AtomicLong): Job = launch {
        var lastBytes = counter.get()
        var lastTimeNs = System.nanoTime()
        var smoothedSpeed = 0.0
        while (isActive) {
            delay(250L) // Crisp 4Hz telemetry updates for smooth speedometer arc
            val nowBytes = counter.get()
            val nowNs = System.nanoTime()
            val dtSec = ((nowNs - lastTimeNs) / 1_000_000_000.0).coerceAtLeast(0.05)
            val instantSpeed = (nowBytes - lastBytes).coerceAtLeast(0L) / dtSec
            smoothedSpeed = if (smoothedSpeed <= 0.0) instantSpeed else smoothedSpeed * 0.45 + instantSpeed * 0.55
            lastBytes = nowBytes
            lastTimeNs = nowNs
            _state.update { s ->
                val remaining = (s.totalBytes - s.transferredBytes).coerceAtLeast(0L)
                val eta = if (smoothedSpeed > 1024.0 && remaining > 0L) {
                    (remaining / smoothedSpeed).toLong().coerceAtLeast(0L)
                } else if (remaining == 0L && s.totalBytes > 0L) {
                    0L
                } else {
                    -1L
                }
                s.copy(
                    currentSpeedBytesPerSec = smoothedSpeed,
                    peakSpeedBytesPerSec = maxOf(s.peakSpeedBytesPerSec, instantSpeed),
                    etaSeconds = eta
                )
            }
        }
    }

    fun clearCompletedSession() {
        if (!_state.value.isActive) {
            _state.update {
                it.copy(
                    items = emptyList(),
                    totalBytes = 0L,
                    transferredBytes = 0L,
                    currentSpeedBytesPerSec = 0.0,
                    peakSpeedBytesPerSec = 0.0,
                    etaSeconds = -1L,
                    statusMessage = "",
                    direction = TransferDirection.IDLE
                )
            }
        }
    }

    private fun registerOrUpdateItem(item: TransferItemState) {
        _state.update { s ->
            val exists = s.items.any { it.id == item.id }
            val next = if (exists) s.items.map { if (it.id == item.id) item else it } else listOf(item) + s.items
            s.copy(items = next, totalBytes = next.sumOf { it.totalBytes }, transferredBytes = next.sumOf { it.transferredBytes })
        }
    }

    private fun updateItemProgress(itemId: String, transferred: Long) {
        _state.update { s ->
            val next = s.items.map { if (it.id == itemId) it.copy(transferredBytes = transferred, status = TransferItemStatus.TRANSFERRING) else it }
            s.copy(items = next, transferredBytes = next.sumOf { it.transferredBytes })
        }
    }

    private fun markItemStatus(itemId: String, status: TransferItemStatus) {
        _state.update { s ->
            s.copy(items = s.items.map { if (it.id == itemId) it.copy(status = status) else it })
        }
    }

    private fun markItemCompleted(
        itemId: String,
        totalBytes: Long,
        uriString: String,
        localFilePath: String?,
        avgMbps: Double
    ) {
        _state.update { s ->
            val next = s.items.map {
                if (it.id == itemId) it.copy(
                    transferredBytes = totalBytes,
                    totalBytes = totalBytes,
                    status = TransferItemStatus.COMPLETED,
                    savedUriString = uriString,
                    localFilePath = localFilePath ?: it.localFilePath,
                    avgSpeedMbps = avgMbps,
                    error = null
                ) else it
            }
            s.copy(items = next, transferredBytes = next.sumOf { it.transferredBytes })
        }
    }

    private fun markItemFailed(itemId: String, error: String) {
        _state.update { s ->
            s.copy(items = s.items.map { if (it.id == itemId) it.copy(status = TransferItemStatus.FAILED, error = error) else it })
        }
    }

    fun cancelActiveTransfer() {
        stopReceiverBeacon()
        activeJob?.cancel()
        activeJob = null
        runCatching { serverChannel?.close() }
        serverChannel = null
        releasePerformanceLocks()
        _state.update {
            it.copy(
                isActive = false,
                isServerListening = false,
                currentSpeedBytesPerSec = 0.0,
                activeStreams = 0,
                direction = TransferDirection.IDLE
            )
        }
    }
}
