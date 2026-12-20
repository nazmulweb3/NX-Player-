package com.example.data

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.LruCache
import android.util.Size
import com.example.model.AudioTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Strictly audio-only MediaStore scanner querying MediaStore.Audio.Media.EXTERNAL_CONTENT_URI.
 * Video files are never queried or returned here.
 */
object AudioScannerRepository {

    private val ALLOWED_EXTENSIONS = setOf("mp3", "flac", "wav", "aac", "m4a", "ogg", "opus")
    private val ALBUM_ART_BASE_URI = Uri.parse("content://media/external/audio/albumart")

    suspend fun scanAudioTracks(context: Context): List<AudioTrack> = withContext(Dispatchers.IO) {
        val result = mutableListOf<AudioTrack>()
        val projection = mutableListOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.TRACK,
            MediaStore.Audio.Media.YEAR
        ).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Audio.Media.RELATIVE_PATH)
                add(MediaStore.Audio.Media.DATA)
            } else {
                add(MediaStore.Audio.Media.DATA)
            }
        }.toTypedArray()

        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        val sortOrder = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"

        runCatching {
            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                null,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
                val trackCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
                val yearCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.YEAR)
                val dataCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
                val relPathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
                } else -1

                while (cursor.moveToNext()) {
                    val mime = cursor.getString(mimeCol)?.lowercase().orEmpty()
                    if (mime.startsWith("video/")) continue

                    val displayName = cursor.getString(nameCol).orEmpty()
                    val ext = displayName.substringAfterLast('.', "").lowercase().ifBlank {
                        when {
                            mime.contains("mpeg") || mime.contains("mp3") -> "mp3"
                            mime.contains("flac") -> "flac"
                            mime.contains("wav") || mime.contains("x-wav") -> "wav"
                            mime.contains("aac") -> "aac"
                            mime.contains("mp4") || mime.contains("m4a") -> "m4a"
                            mime.contains("ogg") || mime.contains("vorbis") -> "ogg"
                            mime.contains("opus") -> "opus"
                            else -> ""
                        }
                    }

                    if (ext.isNotEmpty() && ext !in ALLOWED_EXTENSIONS) continue

                    val id = cursor.getLong(idCol)
                    val duration = cursor.getLong(durCol)
                    if (duration < 1000L) continue // skip tiny notification chimes

                    val size = cursor.getLong(sizeCol)
                    val rawPath = if (dataCol >= 0) cursor.getString(dataCol).orEmpty() else ""
                    val relPath = if (relPathCol >= 0) cursor.getString(relPathCol).orEmpty() else ""
                    val folderPath = when {
                        rawPath.isNotBlank() -> File(rawPath).parent.orEmpty()
                        relPath.isNotBlank() -> relPath.trimEnd('/')
                        else -> "Music"
                    }
                    val folderName = folderPath.substringAfterLast('/').ifBlank { "Music" }

                    val rawTitle = cursor.getString(titleCol).orEmpty().trim()
                    val title = rawTitle.ifBlank { displayName.substringBeforeLast('.').ifBlank { "Track $id" } }
                    val rawArtist = cursor.getString(artistCol).orEmpty().trim()
                    val artist = if (rawArtist.isBlank() || rawArtist.equals("<unknown>", ignoreCase = true)) {
                        "Unknown Artist"
                    } else rawArtist
                    val rawAlbum = cursor.getString(albumCol).orEmpty().trim()
                    val album = if (rawAlbum.isBlank() || rawAlbum.equals("<unknown>", ignoreCase = true)) {
                        "Unknown Album"
                    } else rawAlbum

                    val albumId = cursor.getLong(albumIdCol)
                    val contentUri = ContentUris.withAppendedId(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                        id
                    )
                    val artUri = if (albumId > 0L) {
                        ContentUris.withAppendedId(ALBUM_ART_BASE_URI, albumId).toString()
                    } else null

                    // Estimate bitrate if file has duration & size (refined later via MediaExtractor/Retriever)
                    val estBitrate = if (duration > 0L && size > 0L) {
                        ((size * 8L) / duration).toInt().coerceIn(32, 3200)
                    } else 0

                    result.add(
                        AudioTrack(
                            id = id,
                            uriString = contentUri.toString(),
                            title = title,
                            artist = artist,
                            album = album,
                            albumId = albumId,
                            albumArtUri = artUri,
                            folderName = folderName,
                            folderPath = folderPath,
                            durationMs = duration,
                            sizeBytes = size,
                            dateAddedSec = cursor.getLong(dateCol),
                            mimeType = mime.ifBlank { "audio/*" },
                            extension = ext.uppercase().ifBlank { "AUDIO" },
                            bitrateKbps = estBitrate,
                            sampleRateHz = if (ext == "flac" || ext == "wav") 44100 else 0,
                            trackNumber = cursor.getInt(trackCol),
                            year = cursor.getInt(yearCol)
                        )
                    )
                }
            }
        }
        result
    }

    suspend fun resolvePickedAudioUri(context: Context, uri: Uri): AudioTrack = withContext(Dispatchers.IO) {
        var displayName = uri.lastPathSegment?.substringAfterLast('/') ?: "Audio Track"
        var sizeBytes = 0L
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val nameIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = c.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) c.getString(nameIdx)?.let { displayName = it }
                    if (sizeIdx >= 0) sizeBytes = c.getLong(sizeIdx)
                }
            }
        }

        val mime = context.contentResolver.getType(uri).orEmpty()
        val ext = displayName.substringAfterLast('.', "").uppercase().ifBlank {
            mime.substringAfterLast('/').uppercase().take(4).ifBlank { "MP3" }
        }
        var title = displayName.substringBeforeLast('.').ifBlank { displayName }
        var artist = "Unknown Artist"
        var album = "Unknown Album"
        var durationMs = 0L
        var bitrateKbps = 0
        var sampleRateHz = 0
        var year = 0

        val retriever = MediaMetadataRetriever()
        try {
            runCatching {
                retriever.setDataSource(context, uri)
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() }?.let { title = it }
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)?.takeIf { it.isNotBlank() }?.let { artist = it }
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)?.takeIf { it.isNotBlank() }?.let { album = it }
                durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                bitrateKbps = (retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toIntOrNull() ?: 0) / 1000
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    sampleRateHz = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)?.toIntOrNull() ?: 0
                }
                year = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_YEAR)?.toIntOrNull() ?: 0
            }
        } finally {
            runCatching { retriever.release() }
        }

        AudioTrack(
            id = uri.toString().hashCode().toLong(),
            uriString = uri.toString(),
            title = title,
            artist = artist,
            album = album,
            albumId = -1L,
            albumArtUri = null,
            folderName = "Opened Audio",
            folderPath = uri.toString(),
            durationMs = durationMs,
            sizeBytes = sizeBytes,
            dateAddedSec = System.currentTimeMillis() / 1000L,
            mimeType = mime.ifBlank { "audio/*" },
            extension = ext,
            bitrateKbps = bitrateKbps,
            sampleRateHz = sampleRateHz,
            year = year
        )
    }

    suspend fun enrichTechnicalSpecs(context: Context, track: AudioTrack): AudioTrack = withContext(Dispatchers.IO) {
        val uri = Uri.parse(track.uriString)
        var bitrate = track.bitrateKbps
        var sampleRate = track.sampleRateHz
        var year = track.year

        val retriever = MediaMetadataRetriever()
        try {
            runCatching {
                retriever.setDataSource(context, uri)
                val br = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toIntOrNull()
                if (br != null && br > 0) bitrate = br / 1000
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val sr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)?.toIntOrNull()
                    if (sr != null && sr > 0) sampleRate = sr
                }
                if (year == 0) {
                    year = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_YEAR)?.toIntOrNull() ?: 0
                }
            }
        } finally {
            runCatching { retriever.release() }
        }

        if (sampleRate == 0) {
            val extractor = MediaExtractor()
            try {
                runCatching {
                    extractor.setDataSource(context, uri, null)
                    for (i in 0 until extractor.trackCount) {
                        val format = extractor.getTrackFormat(i)
                        val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
                        if (mime.startsWith("audio/")) {
                            if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                                sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                            }
                            if (bitrate == 0 && format.containsKey(MediaFormat.KEY_BIT_RATE)) {
                                bitrate = format.getInteger(MediaFormat.KEY_BIT_RATE) / 1000
                            }
                            break
                        }
                    }
                }
            } finally {
                runCatching { extractor.release() }
            }
        }

        track.copy(bitrateKbps = bitrate, sampleRateHz = sampleRate, year = year)
    }
}

object AudioArtworkLoader {
    private val cache = object : LruCache<String, Bitmap>(24 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
    }

    suspend fun loadArtwork(
        context: Context,
        trackUri: String,
        albumArtUri: String?,
        sizePx: Int = 512
    ): Bitmap? = withContext(Dispatchers.IO) {
        val key = "$trackUri|$sizePx"
        cache.get(key)?.let { return@withContext it }

        var bitmap: Bitmap? = null

        // 1. Try MediaStore album art thumbnail
        if (!albumArtUri.isNullOrBlank()) {
            val artUri = Uri.parse(albumArtUri)
            bitmap = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    context.contentResolver.loadThumbnail(artUri, Size(sizePx, sizePx), null)
                } else {
                    context.contentResolver.openInputStream(artUri)?.use { stream ->
                        BitmapFactory.decodeStream(stream)
                    }
                }
            }.getOrNull()
        }

        // 2. Fallback: embedded ID3/FLAC artwork via MediaMetadataRetriever
        if (bitmap == null) {
            val retriever = MediaMetadataRetriever()
            try {
                bitmap = runCatching {
                    retriever.setDataSource(context, Uri.parse(trackUri))
                    val artBytes = retriever.embeddedPicture ?: return@runCatching null
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(artBytes, 0, artBytes.size, bounds)
                    var sample = 1
                    while (bounds.outWidth / sample > sizePx * 2 || bounds.outHeight / sample > sizePx * 2) {
                        sample *= 2
                    }
                    BitmapFactory.decodeByteArray(
                        artBytes,
                        0,
                        artBytes.size,
                        BitmapFactory.Options().apply { inSampleSize = sample }
                    )
                }.getOrNull()
            } finally {
                runCatching { retriever.release() }
            }
        }

        if (bitmap != null) {
            cache.put(key, bitmap)
        }
        bitmap
    }
}
