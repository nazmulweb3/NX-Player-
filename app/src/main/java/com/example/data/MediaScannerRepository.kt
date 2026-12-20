package com.example.data

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.storage.StorageManager
import android.provider.MediaStore
import android.provider.OpenableColumns
import com.example.model.StorageType
import com.example.model.VideoFolder
import com.example.model.VideoItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class ScanResult(
    val folders: List<VideoFolder> = emptyList(),
    val allVideos: List<VideoItem> = emptyList(),
    val lastScannedMs: Long = 0L
)

class MediaScannerRepository(private val context: Context) {

    @Volatile
    private var memoryCache: ScanResult? = null

    fun getCached(): ScanResult? = memoryCache

    suspend fun scanDeviceVideos(forceRefresh: Boolean = false): ScanResult =
        withContext(Dispatchers.IO) {
            if (!forceRefresh) {
                memoryCache?.let { return@withContext it }
            }

            val removableVolumeNames = getRemovableVolumeNames()
            val primaryPath = Environment.getExternalStorageDirectory().absolutePath.lowercase()
            val videos = mutableListOf<VideoItem>()

            val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
            } else {
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            }

            val projection = buildList {
                add(MediaStore.Video.Media._ID)
                add(MediaStore.Video.Media.TITLE)
                add(MediaStore.Video.Media.DISPLAY_NAME)
                add(MediaStore.Video.Media.BUCKET_ID)
                add(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
                add(MediaStore.Video.Media.DATA)
                add(MediaStore.Video.Media.DURATION)
                add(MediaStore.Video.Media.SIZE)
                add(MediaStore.Video.Media.WIDTH)
                add(MediaStore.Video.Media.HEIGHT)
                add(MediaStore.Video.Media.DATE_ADDED)
                add(MediaStore.Video.Media.MIME_TYPE)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    add(MediaStore.Video.Media.VOLUME_NAME)
                    add(MediaStore.Video.Media.RELATIVE_PATH)
                }
            }.toTypedArray()

            runCatching {
                context.contentResolver.query(
                    collection,
                    projection,
                    null,
                    null,
                    "${MediaStore.Video.Media.DATE_ADDED} DESC"
                )?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                    val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.TITLE)
                    val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                    val bucketIdCol = cursor.getColumnIndex(MediaStore.Video.Media.BUCKET_ID)
                    val bucketNameCol = cursor.getColumnIndex(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
                    val dataCol = cursor.getColumnIndex(MediaStore.Video.Media.DATA)
                    val durCol = cursor.getColumnIndex(MediaStore.Video.Media.DURATION)
                    val sizeCol = cursor.getColumnIndex(MediaStore.Video.Media.SIZE)
                    val widthCol = cursor.getColumnIndex(MediaStore.Video.Media.WIDTH)
                    val heightCol = cursor.getColumnIndex(MediaStore.Video.Media.HEIGHT)
                    val dateCol = cursor.getColumnIndex(MediaStore.Video.Media.DATE_ADDED)
                    val mimeCol = cursor.getColumnIndex(MediaStore.Video.Media.MIME_TYPE)
                    val volumeCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        cursor.getColumnIndex(MediaStore.Video.Media.VOLUME_NAME)
                    } else -1
                    val relPathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        cursor.getColumnIndex(MediaStore.Video.Media.RELATIVE_PATH)
                    } else -1

                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(idCol)
                        val size = if (sizeCol >= 0) cursor.getLong(sizeCol) else 0L
                        if (size <= 0L) continue

                        val displayName = cursor.getString(nameCol) ?: "Video"
                        val title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() }
                            ?: displayName.substringBeforeLast('.')
                        val rawPath = if (dataCol >= 0) cursor.getString(dataCol) ?: "" else ""
                        val relPath = if (relPathCol >= 0) cursor.getString(relPathCol) ?: "" else ""
                        val volumeName = if (volumeCol >= 0) cursor.getString(volumeCol)?.lowercase() ?: "" else ""

                        val storageType = classifyStorage(volumeName, rawPath, primaryPath, removableVolumeNames)

                        val bucketName = (if (bucketNameCol >= 0) cursor.getString(bucketNameCol) else null)
                            ?.takeIf { it.isNotBlank() }
                            ?: relPath.trimEnd('/').substringAfterLast('/').takeIf { it.isNotBlank() }
                            ?: rawPath.substringBeforeLast('/').substringAfterLast('/').takeIf { it.isNotBlank() }
                            ?: if (storageType == StorageType.SD_CARD) "SD Card" else "Internal"

                        val parentPath = rawPath.substringBeforeLast('/', missingDelimiterValue = relPath)
                        val bucketKey = (if (bucketIdCol >= 0) cursor.getString(bucketIdCol) else null)
                            ?: "${storageType.name}_$parentPath"
                        val folderId = "${storageType.name}:$bucketKey"

                        val contentUri = ContentUris.withAppendedId(
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && volumeName.isNotBlank()) {
                                MediaStore.Video.Media.getContentUri(volumeName)
                            } else {
                                MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                            },
                            id
                        )

                        videos.add(
                            VideoItem(
                                id = id,
                                uriString = contentUri.toString(),
                                title = title,
                                displayName = displayName,
                                folderId = folderId,
                                folderName = bucketName,
                                path = rawPath.ifBlank { relPath + displayName },
                                durationMs = if (durCol >= 0) cursor.getLong(durCol) else 0L,
                                sizeBytes = size,
                                width = if (widthCol >= 0) cursor.getInt(widthCol) else 0,
                                height = if (heightCol >= 0) cursor.getInt(heightCol) else 0,
                                dateAddedSec = if (dateCol >= 0) cursor.getLong(dateCol) else 0L,
                                mimeType = if (mimeCol >= 0) cursor.getString(mimeCol) ?: "video/*" else "video/*",
                                storageType = storageType
                            )
                        )
                    }
                }
            }

            val folders = videos
                .groupBy { it.folderId }
                .map { (folderId, items) ->
                    val first = items.first()
                    VideoFolder(
                        id = folderId,
                        name = first.folderName,
                        path = first.path.substringBeforeLast('/', missingDelimiterValue = first.folderName),
                        storageType = first.storageType,
                        videos = items
                    )
                }
                .sortedWith(compareBy<VideoFolder> { it.storageType.ordinal }.thenBy { it.name.lowercase() })

            val result = ScanResult(
                folders = folders,
                allVideos = videos,
                lastScannedMs = System.currentTimeMillis()
            )
            memoryCache = result
            result
        }

    suspend fun resolveSingleUri(uri: Uri): VideoItem = withContext(Dispatchers.IO) {
        var displayName = uri.lastPathSegment?.substringAfterLast('/') ?: "Video"
        var size = 0L
        var mimeType = context.contentResolver.getType(uri) ?: "video/*"

        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                ?.use { c ->
                    if (c.moveToFirst()) {
                        val nameIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIdx = c.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIdx >= 0) c.getString(nameIdx)?.let { displayName = it }
                        if (sizeIdx >= 0) size = c.getLong(sizeIdx)
                    }
                }
        }

        val storage = if (uri.toString().contains("sd", ignoreCase = true) ||
            !uri.toString().contains("primary", ignoreCase = true) && uri.toString().contains("-")
        ) StorageType.SD_CARD else StorageType.INTERNAL

        VideoItem(
            id = uri.toString().hashCode().toLong(),
            uriString = uri.toString(),
            title = displayName.substringBeforeLast('.'),
            displayName = displayName,
            folderId = "external_pick",
            folderName = "Opened Files",
            path = uri.path ?: displayName,
            durationMs = 0L,
            sizeBytes = size,
            width = 0,
            height = 0,
            dateAddedSec = System.currentTimeMillis() / 1000L,
            mimeType = mimeType,
            storageType = storage
        )
    }

    private fun getRemovableVolumeNames(): Set<String> {
        val result = mutableSetOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            val sm = context.getSystemService(Context.STORAGE_SERVICE) as? StorageManager
            sm?.storageVolumes?.forEach { vol ->
                if (vol.isRemovable) {
                    vol.uuid?.lowercase()?.let { result.add(it) }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        vol.mediaStoreVolumeName?.lowercase()?.let { result.add(it) }
                    }
                }
            }
        }
        return result
    }

    private fun classifyStorage(
        volumeName: String,
        rawPath: String,
        primaryPath: String,
        removableVolumes: Set<String>
    ): StorageType {
        if (volumeName.isNotBlank()) {
            if (volumeName == "external_primary") return StorageType.INTERNAL
            if (removableVolumes.contains(volumeName)) return StorageType.SD_CARD
            if (volumeName != "external" && volumeName.contains("-")) return StorageType.SD_CARD
        }
        if (rawPath.isNotBlank()) {
            val lower = rawPath.lowercase()
            if (lower.startsWith(primaryPath) || lower.startsWith("/storage/emulated/0")) {
                return StorageType.INTERNAL
            }
            if (lower.startsWith("/storage/") && !lower.startsWith("/storage/emulated")) {
                return StorageType.SD_CARD
            }
            if (removableVolumes.any { lower.contains(it) }) {
                return StorageType.SD_CARD
            }
            if (File(rawPath).exists() && !lower.contains("emulated/0")) {
                return StorageType.SD_CARD
            }
        }
        return StorageType.INTERNAL
    }
}
