package com.example.data

import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.Build
import androidx.camera.core.ImageProxy
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

data class QrPeerInfo(
    val ip: String,
    val port: Int,
    val deviceName: String
)

/**
 * 100% offline ZXing QR Code generator & CameraX YUV frame decoder.
 * Payload format: nxpay://<ip>:<port>?name=<deviceName>
 */
object QrCodeUtils {
    private const val SCHEME = "nxpay"

    fun localDeviceName(): String {
        val mfg = Build.MANUFACTURER?.trim().orEmpty()
        val model = Build.MODEL?.trim().orEmpty()
        val raw = if (model.startsWith(mfg, ignoreCase = true)) model else "$mfg $model".trim()
        return raw.ifBlank { "NX Player Phone" }
    }

    fun encodePeerPayload(ip: String, port: Int, deviceName: String = localDeviceName()): String {
        val encodedName = runCatching {
            URLEncoder.encode(deviceName, StandardCharsets.UTF_8.name())
        }.getOrDefault("NX_Phone")
        return "$SCHEME://$ip:$port?name=$encodedName"
    }

    fun parsePeerPayload(raw: String): QrPeerInfo? {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return null

        // Primary nxpay://ip:port?name=Device format
        if (trimmed.startsWith("$SCHEME://", ignoreCase = true)) {
            return runCatching {
                val uri = Uri.parse(trimmed)
                val host = uri.host?.takeIf { it.isNotBlank() } ?: return@runCatching null
                val port = if (uri.port > 0) uri.port else NxTransferEngine.DATA_PORT
                val name = uri.getQueryParameter("name")?.takeIf { it.isNotBlank() } ?: "NX Player"
                QrPeerInfo(ip = host, port = port, deviceName = name)
            }.getOrNull()
        }

        // Also accept raw "IP" or "IP:PORT" manual entry
        val ipPortRegex = Regex("^(\\d{1,3}(?:\\.\\d{1,3}){3})(?::(\\d{1,5}))?$")
        val match = ipPortRegex.matchEntire(trimmed) ?: return null
        val host = match.groupValues[1]
        val port = match.groupValues[2].toIntOrNull()?.takeIf { it in 1..65535 } ?: NxTransferEngine.DATA_PORT
        return QrPeerInfo(ip = host, port = port, deviceName = "NX Device ($host)")
    }

    fun generateQrBitmap(
        content: String,
        sizePx: Int = 560,
        darkColor: Int = Color.parseColor("#0A2540"),
        lightColor: Int = Color.WHITE
    ): Bitmap? {
        if (content.isBlank() || sizePx <= 0) return null
        return runCatching {
            val hints = mapOf(
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
                EncodeHintType.MARGIN to 2
            )
            val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
            val width = matrix.width
            val height = matrix.height
            val pixels = IntArray(width * height)
            for (y in 0 until height) {
                val offset = y * width
                for (x in 0 until width) {
                    pixels[offset + x] = if (matrix.get(x, y)) darkColor else lightColor
                }
            }
            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
                setPixels(pixels, 0, width, 0, 0, width, height)
            }
        }.getOrNull()
    }

    private val qrReader by lazy {
        MultiFormatReader().apply {
            setHints(
                mapOf(
                    DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
                    DecodeHintType.TRY_HARDER to true
                )
            )
        }
    }

    fun decodeQrFromImageProxy(image: ImageProxy): String? {
        return runCatching {
            val plane = image.planes.firstOrNull() ?: return@runCatching null
            val buffer = plane.buffer
            val data = ByteArray(buffer.remaining())
            buffer.get(data)
            val width = image.width
            val height = image.height
            val source = PlanarYUVLuminanceSource(
                data,
                plane.rowStride.coerceAtLeast(width),
                height,
                0,
                0,
                width,
                height,
                false
            )
            val binaryBitmap = BinaryBitmap(HybridBinarizer(source))
            val result = qrReader.decodeWithState(binaryBitmap)
            qrReader.reset()
            result?.text
        }.getOrNull()
    }
}
