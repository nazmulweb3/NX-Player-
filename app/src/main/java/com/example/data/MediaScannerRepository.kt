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
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class ScanResult(
    val folders: List<VideoFolder> = emptyList(),
    val allVideos: List<VideoItem> = emptyList(),
    val foldersById: Map<String, VideoFolder> = emptyMap(),
    val lastScannedMs: Long = 0L
)

class MediaScannerRepository(private val context: Context) {

    private val cacheFile: File by lazy {
        File(context.filesDir, "nx_folder_cache_v1.json")
    }

    @Volatile
    private var memoryCache: ScanResult? = null

    fun getCached(): ScanResult? = memoryCache

    /**
     * Loads the last persisted folder index from internal app storage on Dispatchers.IO
     * so cold-starts show all folders immediately while MediaStore refreshes silently.
     */
    suspend fun loadPersistentCache(): ScanResult? = withContext(Dispatchers.IO) {
        memoryCache?.let { return@withContext it }
        runCatching {
            if (!cacheFile.exists() || cacheFile.length() <= 0L) return@withContext null
            val raw = cacheFile.readText(Charsets.UTF_8)
            val root = JSONObject(raw)
            val lastScanned = root.optLong("lastScannedMs", 0L)
            val videoArray = root.optJSONArray("videos") ?: return@withContext null
            val videos = ArrayList<VideoItem>(videoArray.length())

            for (i in 0 until videoArray.length()) {
                val o = videoArray.optJSONObject(i) ?: continue
                val uri = o.optString("u")
                if (uri.isBlank()) continue
                val storageOrdinal = o.optInt("st", 0)
                val storageType = if (storageOrdinal == StorageType.SD_CARD.ordinal) {
                    StorageType.SD_CARD
                } else {
                    StorageType.INTERNAL
                }
                videos.add(
                    VideoItem(
                        id = o.optLong("id"),
                        uriString = uri,
                        title = o.optString("t", "Video"),
                        displayName = o.optString("dn", "Video"),
                        folderId = o.optString("fid"),
                        folderName = o.optString("fn", "Internal"),
                        path = o.optString("p"),
                        durationMs = o.optLong("dur"),
                        sizeBytes = o.optLong("sz"),
                        width = o.optInt("w"),
                        height = o.optInt("h"),
                        dateAddedSec = o.optLong("da"),
                        mimeType = o.optString("m", "video/*"),
                        storageType = storageType
                    )
                )
            }
            if (videos.isEmpty()) return@withContext null
            buildScanResult(videos, lastScanned).also { memoryCache = it }
        }.getOrNull()
    }

    private fun savePersistentCache(result: ScanResult) {
        runCatching {
            val array = JSONArray()
            val videos = result.allVideos
            for (i in videos.indices) {
                val v = videos[i]
                array.put(
                    JSONObject().apply {
                        put("id", v.id)
                        put("u", v.uriString)
                        put("t", v.title)
                        put("dn", v.displayName)
                        put("fid", v.folderId)
                        put("fn", v.folderName)
                        put("p", v.path)
                        put("dur", v.durationMs)
                        put("sz", v.sizeBytes)
                        put("w", v.width)
                        put("h", v.height)
                        put("da", v.dateAddedSec)
                        put("m", v.mimeType)
                        put("st", v.storageType.ordinal)
                    }
                )
            }
            val root = JSONObject().apply {
                put("lastScannedMs", result.lastScannedMs)
                put("videos", array)
            }
            val tmpFile = File(context.filesDir, "nx_folder_cache_v1.tmp")
            tmpFile.writeText(root.toString(), Charsets.UTF_8)
            if (!tmpFile.renameTo(cacheFile)) {
                cacheFile.writeText(root.toString(), Charsets.UTF_8)
                runCatching { tmpFile.delete() }
            }
        }
    }

    private fun buildScanResult(videos: List<VideoItem>, lastScannedMs: Long): ScanResult {
        val grouped = LinkedHashMap<String, MutableList<VideoItem>>(32)
        for (i in videos.indices) {
            val v = videos[i]
            val bucket = grouped.getOrPut(v.folderId) { ArrayList(16) }
            bucket.add(v)
        }
        val folders = ArrayList<VideoFolder>(grouped.size)
        val byId = HashMap<String, VideoFolder>(grouped.size * 2)
        for ((folderId, items) in grouped) {
            val first = items[0]
            val folder = VideoFolder(
                id = folderId,
                name = first.folderName,
                path = first.path.substringBeforeLast('/', missingDelimiterValue = first.folderName),
                storageType = first.storageType,
                videos = items
            )
            folders.add(folder)
            byId[folderId] = folder
        }
        folders.sortWith(compareBy<VideoFolder> { it.storageType.ordinal }.thenBy { it.name.lowercase() })
        return ScanResult(
            folders = folders,
            allVideos = videos,
            foldersById = byId,
            lastScannedMs = lastScannedMs
        )
    }

    suspend fun scanDeviceVideos(forceRefresh: Boolean = false): ScanResult =
        withContext(Dispatchers.IO) {
            if (!forceRefresh) {
                memoryCache?.let { return@withContext it }
            }

            val removableVolumeNames = runCatching { getRemovableVolumeNames() }.getOrDefault(emptySet())
            val primaryPath = runCatching {
                Environment.getExternalStorageDirectory().absolutePath.lowercase()
            }.getOrDefault("/storage/emulated/0")
            val videos = ArrayList<VideoItem>(128)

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
                    val idCol = cursor.getColumnIndex(MediaStore.Video.Media._ID)
                    if (idCol < 0) return@use
                    val titleCol = cursor.getColumnIndex(MediaStore.Video.Media.TITLE)
                    val nameCol = cursor.getColumnIndex(MediaStore.Video.Media.DISPLAY_NAME)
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

                        val displayName = (if (nameCol >= 0) cursor.getString(nameCol) else null) ?: "Video"
                        val title = (if (titleCol >= 0) cursor.getString(titleCol) else null)
                            ?.takeIf { it.isNotBlank() }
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

                        val contentUri = runCatching {
                            ContentUris.withAppendedId(
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && volumeName.isNotBlank()) {
                                    MediaStore.Video.Media.getContentUri(volumeName)
                                } else {
                                    MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                                },
                                id
                            )
                        }.getOrNull() ?: continue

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
                                mimeType = (if (mimeCol >= 0) cursor.getString(mimeCol) else null) ?: "video/*",
                                storageType = storageType
                            )
                        )
                    }
                }
            }

            val result = buildScanResult(videos, System.currentTimeMillis())
            memoryCache = result
            savePersistentCache(result)
            result
        }

    suspend fun resolveSingleUri(uri: Uri): VideoItem = withContext(Dispatchers.IO) {
        var displayName = uri.lastPathSegment?.substringAfterLast('/') ?: "Video"
        var size = 0L
        val mimeType = runCatching { context.contentResolver.getType(uri) }.getOrNull() ?: "video/*"

        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { c ->
                if (c.moveToFirst()) {
                    val nameIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = c.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) c.getString(nameIdx)?.let { displayName = it }
                    if (sizeIdx >= 0) size = c.getLong(sizeIdx)
                }
            }
        }

        val uriStr = uri.toString()
        val storage = if (uriStr.contains("sd", ignoreCase = true) ||
            (!uriStr.contains("primary", ignoreCase = true) && uriStr.contains("-"))
        ) StorageType.SD_CARD else StorageType.INTERNAL

        VideoItem(
            id = uriStr.hashCode().toLong(),
            uriString = uriStr,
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

    /**
     * Zero-I/O storage classification (no blocking File.exists() calls inside cursor loop).
     */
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
        }
        return StorageType.INTERNAL
    }
}
