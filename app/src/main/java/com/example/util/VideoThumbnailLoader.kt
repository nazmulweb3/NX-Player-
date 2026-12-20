package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.LruCache
import android.util.Size
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalNxTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.util.Collections

/**
 * Lightweight, memory-bounded async video thumbnail loader.
 * Strictly decodes off the main thread on Dispatchers.IO with an LRU cache (~16 MB max)
 * so folder video lists scroll smoothly at 60/120fps with zero third-party image dependencies.
 */
object VideoThumbnailCache {
    private const val MAX_CACHE_BYTES = 16 * 1024 * 1024 // 16 MB cap

    private val cache = object : LruCache<String, Bitmap>(MAX_CACHE_BYTES) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    private val decodeSemaphore = Semaphore(permits = 3)
    private val failedUris: MutableSet<String> = Collections.synchronizedSet(HashSet())

    fun get(uriString: String): Bitmap? = cache.get(uriString)

    fun put(uriString: String, bitmap: Bitmap) {
        failedUris.remove(uriString)
        cache.put(uriString, bitmap)
    }

    fun clearFailed() {
        failedUris.clear()
    }

    fun currentCacheBytes(): Long = cache.size().toLong()

    fun clearCache(): Long {
        val freed = cache.size().toLong()
        cache.evictAll()
        failedUris.clear()
        return freed
    }

    suspend fun loadThumbnail(context: Context, uriString: String, videoId: Long): Bitmap? =
        withContext(Dispatchers.IO) {
            cache.get(uriString)?.takeIf { !it.isRecycled }?.let { return@withContext it }
            if (uriString in failedUris) return@withContext null

            decodeSemaphore.withPermit {
                cache.get(uriString)?.takeIf { !it.isRecycled }?.let { return@withPermit it }
                val uri = Uri.parse(uriString)
            val loaded: Bitmap? = runCatching {
                when {
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> {
                        context.contentResolver.loadThumbnail(uri, Size(320, 180), null)
                    }
                    videoId > 0L -> {
                        @Suppress("DEPRECATION")
                        MediaStore.Video.Thumbnails.getThumbnail(
                            context.contentResolver,
                            videoId,
                            MediaStore.Video.Thumbnails.MINI_KIND,
                            null
                        )
                    }
                    else -> null
                }
            }.getOrNull() ?: runCatching {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(context, uri)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                        retriever.getScaledFrameAtTime(
                            1_000_000L,
                            MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                            320,
                            180
                        ) ?: retriever.frameAtTime
                    } else {
                        retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                            ?: retriever.frameAtTime
                    }
                } finally {
                    runCatching { retriever.release() }
                }
            }.getOrNull()

                if (loaded != null && !loaded.isRecycled) {
                    cache.put(uriString, loaded)
                } else {
                    failedUris.add(uriString)
                }
                loaded
            }
        }
}

@Composable
fun VideoThumbnailBox(
    uriString: String,
    videoId: Long,
    showThumbnail: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = LocalNxTheme.current
    val context = LocalContext.current

    if (!showThumbnail) {
        Box(
            modifier = modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(tokens.accent.copy(alpha = 0.16f))
                .border(0.8.dp, tokens.accent.copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = tokens.accent,
                modifier = Modifier.size(24.dp)
            )
        }
        return
    }

    val bitmap by produceState<Bitmap?>(
        initialValue = VideoThumbnailCache.get(uriString)?.takeIf { !it.isRecycled },
        key1 = uriString,
        key2 = videoId
    ) {
        if (value == null) {
            value = VideoThumbnailCache.loadThumbnail(context.applicationContext, uriString, videoId)
        }
    }

    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .width(92.dp)
            .height(54.dp)
            .clip(shape)
            .background(tokens.glassSurfaceTop)
            .border(0.8.dp, tokens.glassBorder, shape),
        contentAlignment = Alignment.Center
    ) {
        val currentBitmap = bitmap
        val imageBitmap = remember(currentBitmap) {
            currentBitmap?.takeIf { !it.isRecycled }?.asImageBitmap()
        }
        if (imageBitmap != null) {
            Image(
                bitmap = imageBitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Crisp subtle translucent play badge overlay
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.52f))
                    .border(0.75.dp, Color.White.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        } else {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = tokens.accent.copy(alpha = 0.85f),
                modifier = Modifier.size(24.dp)
            )
        }
    }
}
