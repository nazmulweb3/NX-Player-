package com.example.data

import android.content.ContentUris
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.LruCache
import android.util.Size
import android.webkit.MimeTypeMap
import com.example.model.FileEntry
import com.example.model.InstalledAppInfo
import com.example.model.PhotoItem
import com.example.model.TransferPayloadItem
import com.example.model.TransferPayloadType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Asynchronous IO scanners for the SHAREit-style P2P Send screen:
 * - Photos (MediaStore.Images.Media)
 * - User-installed Apps & real APK sourceDir (PackageManager.getInstalledApplications)
 * - Local Storage File Browser
 */
object TransferMediaScanner {

    private val appIconCache = LruCache<String, Bitmap>(120)
    private val photoThumbCache = object : LruCache<String, Bitmap>(18 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
    }

    suspend fun scanPhotos(context: Context): List<PhotoItem> = withContext(Dispatchers.IO) {
        val list = mutableListOf<PhotoItem>()
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.SIZE,
            MediaStore.Images.Media.DATE_ADDED,
            MediaStore.Images.Media.MIME_TYPE
        )
        runCatching {
            context.contentResolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                projection,
                null,
                null,
                "${MediaStore.Images.Media.DATE_ADDED} DESC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.MIME_TYPE)
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val uri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id)
                    val name = cursor.getString(nameCol)?.takeIf { it.isNotBlank() } ?: "IMG_$id.jpg"
                    val size = cursor.getLong(sizeCol).coerceAtLeast(0L)
                    val mime = cursor.getString(mimeCol)?.takeIf { it.isNotBlank() } ?: "image/jpeg"
                    list.add(
                        PhotoItem(
                            id = id,
                            uriString = uri.toString(),
                            displayName = name,
                            sizeBytes = size,
                            dateAddedSec = cursor.getLong(dateCol),
                            mimeType = mime
                        )
                    )
                }
            }
        }
        list
    }

    suspend fun resolvePickedPhotoUris(context: Context, uris: List<Uri>): List<PhotoItem> = withContext(Dispatchers.IO) {
        uris.mapIndexedNotNull { idx, uri ->
            runCatching {
                var name = uri.lastPathSegment?.substringAfterLast('/') ?: "Photo_${idx + 1}.jpg"
                var size = 0L
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
                    if (c.moveToFirst()) {
                        val nameIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIdx = c.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIdx >= 0) c.getString(nameIdx)?.takeIf { it.isNotBlank() }?.let { name = it }
                        if (sizeIdx >= 0) size = c.getLong(sizeIdx).coerceAtLeast(0L)
                    }
                }
                val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
                PhotoItem(
                    id = uri.toString().hashCode().toLong(),
                    uriString = uri.toString(),
                    displayName = name,
                    sizeBytes = size,
                    dateAddedSec = System.currentTimeMillis() / 1000L,
                    mimeType = mime
                )
            }.getOrNull()
        }
    }

    suspend fun loadPhotoThumbnail(context: Context, uriString: String, sizePx: Int = 240): Bitmap? =
        withContext(Dispatchers.IO) {
            val key = "$uriString|$sizePx"
            photoThumbCache.get(key)?.let { return@withContext it }
            val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return@withContext null
            val bmp = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    context.contentResolver.loadThumbnail(uri, Size(sizePx, sizePx), null)
                } else {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        val opts = android.graphics.BitmapFactory.Options().apply { inSampleSize = 4 }
                        android.graphics.BitmapFactory.decodeStream(stream, null, opts)
                    }
                }
            }.getOrNull()
            if (bmp != null) photoThumbCache.put(key, bmp)
            bmp
        }

    suspend fun scanInstalledApps(context: Context): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val list = mutableListOf<InstalledAppInfo>()
        runCatching {
            val apps = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.getInstalledApplications(0)
            }
            for (info in apps) {
                // Filter strictly to user-installed apps (or updated system apps) with readable APK sourceDir
                val isUserApp = (info.flags and ApplicationInfo.FLAG_SYSTEM) == 0 ||
                    (info.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
                if (!isUserApp) continue
                val apkPath = info.sourceDir ?: continue
                val apkFile = File(apkPath)
                if (!apkFile.exists() || !apkFile.canRead()) continue
                val label = runCatching { pm.getApplicationLabel(info).toString() }
                    .getOrDefault(info.packageName)
                    .ifBlank { info.packageName }
                val version = runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        pm.getPackageInfo(info.packageName, PackageManager.PackageInfoFlags.of(0L)).versionName
                    } else {
                        @Suppress("DEPRECATION")
                        pm.getPackageInfo(info.packageName, 0).versionName
                    }
                }.getOrNull().orEmpty()
                list.add(
                    InstalledAppInfo(
                        packageName = info.packageName,
                        appName = label,
                        versionName = version,
                        apkPath = apkPath,
                        sizeBytes = apkFile.length().coerceAtLeast(0L)
                    )
                )
            }
        }
        list.sortedBy { it.appName.lowercase() }
    }

    suspend fun loadAppIconBitmap(context: Context, packageName: String, sizePx: Int = 96): Bitmap? =
        withContext(Dispatchers.IO) {
            appIconCache.get(packageName)?.let { return@withContext it }
            val drawable = runCatching { context.packageManager.getApplicationIcon(packageName) }.getOrNull()
                ?: return@withContext null
            val bmp = drawableToBitmap(drawable, sizePx)
            if (bmp != null) appIconCache.put(packageName, bmp)
            bmp
        }

    private fun drawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap? = runCatching {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return@runCatching Bitmap.createScaledBitmap(drawable.bitmap, sizePx, sizePx, true)
        }
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        bmp
    }.getOrNull()

    fun defaultRootDirectory(): File {
        return runCatching { Environment.getExternalStorageDirectory() }
            .getOrNull()
            ?.takeIf { it.exists() && it.canRead() }
            ?: File("/")
    }

    suspend fun listDirectory(dirPath: String): List<FileEntry> = withContext(Dispatchers.IO) {
        val dir = File(dirPath)
        val children = runCatching { dir.listFiles() }.getOrNull() ?: return@withContext emptyList()
        children
            .filter { !it.name.startsWith(".") }
            .mapNotNull { file ->
                runCatching {
                    val isDir = file.isDirectory
                    val mime = if (isDir) "inode/directory" else guessMimeType(file.name)
                    val count = if (isDir) runCatching { file.list()?.size ?: 0 }.getOrDefault(0) else 0
                    FileEntry(
                        name = file.name,
                        path = file.absolutePath,
                        isDirectory = isDir,
                        sizeBytes = if (isDir) 0L else file.length().coerceAtLeast(0L),
                        lastModifiedMs = file.lastModified(),
                        mimeType = mime,
                        childCount = count
                    )
                }.getOrNull()
            }
            .sortedWith(compareByDescending<FileEntry> { it.isDirectory }.thenBy { it.name.lowercase() })
    }

    suspend fun expandFileEntryToPayloads(entry: FileEntry): List<TransferPayloadItem> = withContext(Dispatchers.IO) {
        val target = File(entry.path)
        if (!target.exists()) return@withContext emptyList()
        if (!target.isDirectory) {
            val mime = guessMimeType(target.name)
            return@withContext listOf(
                TransferPayloadItem(
                    id = "file_${target.absolutePath.hashCode()}_${target.length()}",
                    title = target.name,
                    fileName = target.name,
                    uriString = Uri.fromFile(target).toString(),
                    sizeBytes = target.length().coerceAtLeast(0L),
                    mimeType = mime,
                    payloadType = TransferPayloadType.fromMimeAndName(mime, target.name),
                    localFilePath = target.absolutePath
                )
            )
        }
        val out = mutableListOf<TransferPayloadItem>()
        runCatching {
            target.walkTopDown()
                .maxDepth(4)
                .filter { it.isFile && it.canRead() && !it.name.startsWith(".") }
                .forEach { f ->
                    val mime = guessMimeType(f.name)
                    out.add(
                        TransferPayloadItem(
                            id = "file_${f.absolutePath.hashCode()}_${f.length()}",
                            title = f.name,
                            fileName = f.name,
                            uriString = Uri.fromFile(f).toString(),
                            sizeBytes = f.length().coerceAtLeast(0L),
                            mimeType = mime,
                            payloadType = TransferPayloadType.fromMimeAndName(mime, f.name),
                            localFilePath = f.absolutePath
                        )
                    )
                }
        }
        out
    }

    fun guessMimeType(fileName: String): String {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        if (ext == "apk") return "application/vnd.android.package-archive"
        if (ext.isBlank()) return "application/octet-stream"
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
    }
}
