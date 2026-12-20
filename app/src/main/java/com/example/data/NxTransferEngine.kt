package com.example.data

import android.content.Context
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.Build
import android.os.PowerManager
import android.provider.MediaStore
import com.example.model.VideoItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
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
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket
import java.net.StandardSocketOptions
import java.nio.ByteBuffer
import java.nio.channels.Channels
import java.nio.channels.FileChannel
import java.nio.channels.ServerSocketChannel
import java.nio.channels.SocketChannel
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
    val mimeType: String = "video/*",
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
    val port: Int = NxTransferEngine.DATA_PORT
)

data class TransferEngineState(
    val direction: TransferDirection = TransferDirection.IDLE,
    val isActive: Boolean = false,
    val isServerListening: Boolean = false,
    val radio: RadioCapability = RadioCapability("Auto", "Wi-Fi", 0, "127.0.0.1"),
    val items: List<TransferItemState> = emptyList(),
    val totalBytes: Long = 0L,
    val transferredBytes: Long = 0L,
    val currentSpeedBytesPerSec: Double = 0.0,
    val peakSpeedBytesPerSec: Double = 0.0,
    val activeStreams: Int = 0,
    val statusMessage: String = "",
    val resumeCount: Int = 0
) {
    val speedMbpsFormatted: Double get() = currentSpeedBytesPerSec / (1024.0 * 1024.0)
    val overallProgress: Float
        get() = if (totalBytes > 0L) (transferredBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
}

/**
 * High-throughput offline NX-to-NX transfer engine:
 * - Zero file size limits (64-bit Long byte headers, supports 10GB/50GB+ single 4K files).
 * - Zero file count limits (supports unlimited batch & full folder selection).
 * - Large 512KB direct NIO ByteBuffers + FileChannel.transferTo / transferFrom zero-copy path.
 * - TCP_NODELAY = true + 512KB socket send/receive buffers + up to 4 concurrent data streams.
 * - Resume/retry checkpointing (sends/receives 64-bit resume offset per file ID).
 * - Partial WakeLock + Wi-Fi High-Performance Lock (WIFI_MODE_FULL_HIGH_PERF) while active.
 */
object NxTransferEngine {
    const val DATA_PORT = 45920
    const val MAX_PARALLEL_STREAMS = 4
    private const val MAGIC = 0x4E585432 // "NXT2"
    private const val BUFFER_BYTES = 512 * 1024 // 512 KB direct NIO buffer
    private const val SOCKET_BUF_BYTES = 512 * 1024
    private const val MAX_RETRIES_PER_FILE = 3
    private const val CHECKPOINT_PREFS = "nx_transfer_checkpoints"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow(TransferEngineState())
    val state: StateFlow<TransferEngineState> = _state.asStateFlow()

    private var activeJob: Job? = null
    private var serverChannel: ServerSocketChannel? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var wifiLock: WifiManager.WifiLock? = null

    fun inspectRadio(context: Context): RadioCapability {
        val wifi = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        val info = runCatching { wifi?.connectionInfo }.getOrNull()
        val freqMhz = info?.frequency ?: 0
        val speedMbps = info?.linkSpeed?.coerceAtLeast(0) ?: 0
        val standard = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            when (info?.wifiStandard) {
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
            else -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && wifi?.is6GHzBandSupported == true) "6 GHz Ready"
            else if (wifi?.is5GHzBandSupported == true) "5 GHz Ready"
            else "Auto Band"
        }
        val ip = resolveLocalIpv4()
        val cap = RadioCapability(bandLabel = band, standardLabel = standard, linkSpeedMbps = speedMbps, localIp = ip)
        _state.update { it.copy(radio = cap) }
        return cap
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

    private fun acquirePerformanceLocks(context: Context) {
        releasePerformanceLocks()
        val app = context.applicationContext
        val pm = app.getSystemService(Context.POWER_SERVICE) as? PowerManager
        wakeLock = pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "nxplayer:transfer_wakelock")?.apply {
            setReferenceCounted(false)
            runCatching { acquire(6 * 60 * 60 * 1000L) } // up to 6h for multi-50GB batches
        }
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

    private fun releasePerformanceLocks() {
        runCatching { if (wakeLock?.isHeld == true) wakeLock?.release() }
        runCatching { if (wifiLock?.isHeld == true) wifiLock?.release() }
        wakeLock = null
        wifiLock = null
    }

    private fun saveCheckpoint(context: Context, fileId: String, offsetBytes: Long) {
        context.getSharedPreferences(CHECKPOINT_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putLong(fileId, offsetBytes)
            .apply()
    }

    private fun loadCheckpoint(context: Context, fileId: String): Long {
        return context.getSharedPreferences(CHECKPOINT_PREFS, Context.MODE_PRIVATE)
            .getLong(fileId, 0L)
            .coerceAtLeast(0L)
    }

    private fun clearCheckpoint(context: Context, fileId: String) {
        context.getSharedPreferences(CHECKPOINT_PREFS, Context.MODE_PRIVATE)
            .edit()
            .remove(fileId)
            .apply()
    }

    fun startReceiving(context: Context, port: Int = DATA_PORT) {
        cancelActiveTransfer()
        val app = context.applicationContext
        val radio = inspectRadio(app)
        acquirePerformanceLocks(app)

        _state.value = TransferEngineState(
            direction = TransferDirection.RECEIVING,
            isActive = true,
            isServerListening = true,
            radio = radio.copy(port = port),
            statusMessage = "Listening on ${radio.localIp}:$port"
        )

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
        try {
            socketChannel.configureBlocking(true)
            val socket = socketChannel.socket()
            socket.tcpNoDelay = true
            socket.receiveBufferSize = SOCKET_BUF_BYTES
            socket.sendBufferSize = SOCKET_BUF_BYTES
            socket.soTimeout = 30_000

            val dis = DataInputStream(socket.getInputStream())
            val dos = DataOutputStream(socket.getOutputStream())

            val magic = dis.readInt()
            if (magic != MAGIC) return@withContext

            val fileId = dis.readUTF()
            val fileName = sanitizeFileName(dis.readUTF())
            val mimeType = dis.readUTF().ifBlank { "video/*" }
            val totalSize = dis.readLong() // 64-bit Long: zero 2GB overflow

            val outDir = File(context.getExternalFilesDir("Movies"), "NX Transfer").apply { mkdirs() }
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
                    mimeType = mimeType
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
                // First drain any buffered bytes, then switch to zero-copy transferFrom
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
                        val chunk = minOf(remaining, 8L * 1024L * 1024L)
                        outChannel.transferFrom(socketChannel, received, chunk)
                    }
                    if (count <= 0L) break
                    received += count
                    globalBytesCounter.addAndGet(count)
                    updateItemProgress(fileId, received)
                    if (received % (16L * 1024L * 1024L) < BUFFER_BYTES) {
                        saveCheckpoint(context, fileId, received)
                    }
                }
            }

            if (received >= totalSize && totalSize > 0L) {
                if (finalFile.exists()) finalFile.delete()
                partFile.renameTo(finalFile)
                clearCheckpoint(context, fileId)
                val playUri = Uri.fromFile(finalFile).toString()
                markItemCompleted(fileId, totalSize, playUri)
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
        if (videos.isEmpty()) return
        cancelActiveTransfer()
        val app = context.applicationContext
        val radio = inspectRadio(app)
        acquirePerformanceLocks(app)

        val queueItems = videos.map { v ->
            TransferItemState(
                id = "${v.id}_${v.sizeBytes}",
                fileName = v.displayName.ifBlank { "${v.title}.mp4" },
                totalBytes = v.sizeBytes.coerceAtLeast(0L),
                transferredBytes = 0L,
                status = TransferItemStatus.QUEUED,
                savedUriString = v.uriString,
                mimeType = v.mimeType.ifBlank { "video/*" }
            )
        }
        val grandTotal = queueItems.sumOf { it.totalBytes }

        _state.value = TransferEngineState(
            direction = TransferDirection.SENDING,
            isActive = true,
            radio = radio.copy(port = port),
            items = queueItems,
            totalBytes = grandTotal,
            transferredBytes = 0L,
            statusMessage = "Connecting to $targetIp:$port…"
        )

        activeJob = scope.launch {
            val bytesCounter = AtomicLong(0L)
            val speedJob = launchSpeedMeter(bytesCounter)
            val semaphore = Semaphore(MAX_PARALLEL_STREAMS)
            try {
                coroutineScope {
                    videos.mapIndexed { idx, video ->
                        val itemId = queueItems[idx].id
                        async {
                            semaphore.withPermit {
                                sendSingleVideoWithRetry(app, targetIp, port, itemId, video, bytesCounter)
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
                        statusMessage = "Completed $doneCount / ${s.items.size} files"
                    )
                }
            } finally {
                speedJob.cancel()
                releasePerformanceLocks()
                _state.update { it.copy(isActive = false, activeStreams = 0, currentSpeedBytesPerSec = 0.0) }
            }
        }
    }

    private suspend fun sendSingleVideoWithRetry(
        context: Context,
        targetIp: String,
        port: Int,
        itemId: String,
        video: VideoItem,
        globalBytesCounter: AtomicLong
    ) = withContext(Dispatchers.IO) {
        var attempt = 0
        var lastError: String? = null
        while (attempt < MAX_RETRIES_PER_FILE && isActive) {
            attempt++
            _state.update { it.copy(activeStreams = it.activeStreams + 1) }
            var socketChannel: SocketChannel? = null
            try {
                markItemStatus(itemId, TransferItemStatus.TRANSFERRING)
                socketChannel = SocketChannel.open().apply {
                    configureBlocking(true)
                    setOption(StandardSocketOptions.TCP_NODELAY, true)
                    setOption(StandardSocketOptions.SO_SNDBUF, SOCKET_BUF_BYTES)
                    setOption(StandardSocketOptions.SO_RCVBUF, SOCKET_BUF_BYTES)
                    socket().soTimeout = 30_000
                    socket().connect(InetSocketAddress(targetIp, port), 10_000)
                }
                val socket = socketChannel.socket()
                val dos = DataOutputStream(BufferedOutputStream(socket.getOutputStream(), 16384))
                val dis = DataInputStream(BufferedInputStream(socket.getInputStream(), 16384))

                val uri = Uri.parse(video.uriString)
                val exactSize = resolveExactSize(context, uri, video.sizeBytes)
                val fileName = sanitizeFileName(video.displayName.ifBlank { "${video.title}.mp4" })

                // Write 64-bit header (no 2GB Int cap)
                dos.writeInt(MAGIC)
                dos.writeUTF(itemId)
                dos.writeUTF(fileName)
                dos.writeUTF(video.mimeType.ifBlank { "video/*" })
                dos.writeLong(exactSize)
                dos.flush()

                // Receiver sends back 64-bit checkpoint offset
                val resumeOffset = dis.readLong().coerceIn(0L, exactSize)
                if (resumeOffset > 0L) {
                    _state.update { it.copy(resumeCount = it.resumeCount + 1) }
                    updateItemProgress(itemId, resumeOffset)
                }

                var sent = resumeOffset
                val pfd = context.contentResolver.openFileDescriptor(uri, "r")
                if (pfd != null) {
                    pfd.use { descriptor ->
                        FileInputStream(descriptor.fileDescriptor).use { fis ->
                            val fileChannel: FileChannel = fis.channel
                            if (resumeOffset > 0L) fileChannel.position(resumeOffset)
                            // Zero-copy FileChannel.transferTo fast path over SocketChannel
                            while (sent < exactSize && isActive) {
                                val chunk = minOf(exactSize - sent, 8L * 1024L * 1024L)
                                val count = fileChannel.transferTo(sent, chunk, socketChannel)
                                if (count <= 0L) break
                                sent += count
                                globalBytesCounter.addAndGet(count)
                                updateItemProgress(itemId, sent)
                            }
                        }
                    }
                } else {
                    // Stream fallback for non-FD content URIs
                    val stream = context.contentResolver.openInputStream(uri)
                        ?: error("Cannot open ${video.title}")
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

                markItemCompleted(itemId, exactSize, video.uriString)
                return@withContext
            } catch (e: Exception) {
                lastError = e.localizedMessage ?: "Connection reset"
                if (attempt < MAX_RETRIES_PER_FILE) {
                    _state.update { it.copy(statusMessage = "Retrying ${video.title} ($attempt/$MAX_RETRIES_PER_FILE)…") }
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
        return cleaned.ifBlank { "nx_video_${System.currentTimeMillis()}.mp4" }
    }

    private fun CoroutineScope.launchSpeedMeter(counter: AtomicLong): Job = launch {
        var lastBytes = counter.get()
        var lastTimeNs = System.nanoTime()
        while (isActive) {
            kotlinx.coroutines.delay(400L)
            val nowBytes = counter.get()
            val nowNs = System.nanoTime()
            val dtSec = ((nowNs - lastTimeNs) / 1_000_000_000.0).coerceAtLeast(0.05)
            val speed = (nowBytes - lastBytes).coerceAtLeast(0L) / dtSec
            lastBytes = nowBytes
            lastTimeNs = nowNs
            _state.update { s ->
                s.copy(
                    currentSpeedBytesPerSec = speed,
                    peakSpeedBytesPerSec = maxOf(s.peakSpeedBytesPerSec, speed)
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

    private fun markItemCompleted(itemId: String, totalBytes: Long, uriString: String) {
        _state.update { s ->
            val next = s.items.map {
                if (it.id == itemId) it.copy(
                    transferredBytes = totalBytes,
                    totalBytes = totalBytes,
                    status = TransferItemStatus.COMPLETED,
                    savedUriString = uriString,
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
