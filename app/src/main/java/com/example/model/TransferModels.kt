package com.example.model

enum class TransferPayloadType(val id: String, val folderName: String) {
    VIDEO("video", "Videos"),
    PHOTO("photo", "Photos"),
    AUDIO("audio", "Audio"),
    APP("app", "Apps"),
    FILE("file", "Files");

    companion object {
        fun fromId(id: String?): TransferPayloadType =
            entries.firstOrNull { it.id == id } ?: FILE

        fun fromMimeAndName(mimeType: String, fileName: String): TransferPayloadType {
            val lowerMime = mimeType.lowercase()
            val lowerName = fileName.lowercase()
            return when {
                lowerName.endsWith(".apk") || lowerMime.contains("android.package-archive") -> APP
                lowerMime.startsWith("video/") || lowerName.endsWith(".mp4") || lowerName.endsWith(".mkv") || lowerName.endsWith(".mov") || lowerName.endsWith(".webm") -> VIDEO
                lowerMime.startsWith("audio/") || lowerName.endsWith(".mp3") || lowerName.endsWith(".flac") || lowerName.endsWith(".wav") || lowerName.endsWith(".m4a") || lowerName.endsWith(".ogg") || lowerName.endsWith(".aac") -> AUDIO
                lowerMime.startsWith("image/") || lowerName.endsWith(".jpg") || lowerName.endsWith(".jpeg") || lowerName.endsWith(".png") || lowerName.endsWith(".webp") || lowerName.endsWith(".heic") -> PHOTO
                else -> FILE
            }
        }
    }
}

data class TransferPayloadItem(
    val id: String,
    val title: String,
    val fileName: String,
    val uriString: String,
    val sizeBytes: Long,
    val mimeType: String,
    val payloadType: TransferPayloadType,
    val localFilePath: String? = null
)

data class TransferHistoryEntry(
    val id: String,
    val fileName: String,
    val sizeBytes: Long,
    val avgSpeedMbps: Double,
    val payloadType: TransferPayloadType,
    val isSent: Boolean,
    val timestampMs: Long,
    val localUriString: String?,
    val localFilePath: String? = null,
    val mimeType: String = "*/*"
)

data class NearbyPeer(
    val ip: String,
    val port: Int,
    val deviceName: String,
    val lastSeenMs: Long
)

data class InstalledAppInfo(
    val packageName: String,
    val appName: String,
    val versionName: String,
    val apkPath: String,
    val sizeBytes: Long
)

data class PhotoItem(
    val id: Long,
    val uriString: String,
    val displayName: String,
    val sizeBytes: Long,
    val dateAddedSec: Long,
    val mimeType: String
)

data class FileEntry(
    val name: String,
    val path: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val lastModifiedMs: Long,
    val mimeType: String,
    val childCount: Int = 0
)

enum class SendCategoryTab {
    VIDEOS, PHOTOS, AUDIO, APPS, FILES
}

enum class TransferScreenMode {
    HUB, SEND, RECEIVE
}
