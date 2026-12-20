package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.media.ThumbnailUtils
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.LruCache
import android.util.Size
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.graphics.graphicsLayer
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
 * Memory-bounded async video thumbnail loader tuned for 120Hz/144Hz/170Hz+ scrolling.
 * Decodes strictly off the main thread on Dispatchers.IO at a crisp 240x135 target size
 * inside an OOM-safe LruCache with smooth GPU alpha crossfade.
 */
object VideoThumbnailCache {
    private const val TARGET_WIDTH = 240
    private const val TARGET_HEIGHT = 135

    private val maxCacheBytes: Int = runCatching {
        val maxHeap = Runtime.getRuntime().maxMemory()
        val budget = (maxHeap / 12L).toInt()
        budget.coerceIn(4 * 1024 * 1024, 16 * 1024 * 1024)
    }.getOrDefault(12 * 1024 * 1024)

    private val cache = object : LruCache<String, Bitmap>(maxCacheBytes) {
        override fun sizeOf(key: String, value: Bitmap): Int =
            runCatching { value.allocationByteCount }.getOrDefault(value.byteCount)
    }

    private val decodeSemaphore = Semaphore(permits = 3)
    private val failedUris: MutableSet<String> = Collections.synchronizedSet(HashSet())

    fun get(uriString: String): Bitmap? =
        runCatching { cache.get(uriString)?.takeIf { !it.isRecycled } }.getOrNull()

    fun put(uriString: String, bitmap: Bitmap) {
        if (bitmap.isRecycled) return
        failedUris.remove(uriString)
        runCatching { cache.put(uriString, bitmap) }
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
            get(uriString)?.let { return@withContext it }
            if (uriString in failedUris) return@withContext null

            decodeSemaphore.withPermit {
                get(uriString)?.let { return@withPermit it }
                val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: run {
                    failedUris.add(uriString)
                    return@withPermit null
                }

                val loaded: Bitmap? = try {
                    decodeSafely(context, uri, videoId)
                } catch (_: OutOfMemoryError) {
                    runCatching { cache.trimToSize(maxCacheBytes / 2) }
                    null
                } catch (_: Throwable) {
                    null
                }

                if (loaded != null && !loaded.isRecycled) {
                    runCatching { cache.put(uriString, loaded) }
                } else {
                    failedUris.add(uriString)
                }
                loaded
            }
        }

    private fun decodeSafely(context: Context, uri: Uri, videoId: Long): Bitmap? {
        // 1. Fast OS thumbnail store at fixed 240x135
        runCatching {
            when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> {
                    context.contentResolver.loadThumbnail(uri, Size(TARGET_WIDTH, TARGET_HEIGHT), null)
                }
                videoId > 0L -> {
                    @Suppress("DEPRECATION")
                    MediaStore.Video.Thumbnails.getThumbnail(
                        context.contentResolver,
                        videoId,
                        MediaStore.Video.Thumbnails.MINI_KIND,
                        null
                    )?.let { bmp ->
                        ThumbnailUtils.extractThumbnail(bmp, TARGET_WIDTH, TARGET_HEIGHT, ThumbnailUtils.OPTIONS_RECYCLE_INPUT)
                    }
                }
                else -> null
            }
        }.getOrNull()?.takeIf { !it.isRecycled }?.let { return it }

        // 2. Fallback: MediaMetadataRetriever scaled decode (zero full-frame 4K allocation)
        return runCatching {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, uri)
                val frame = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                    retriever.getScaledFrameAtTime(
                        1_000_000L,
                        MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                        TARGET_WIDTH,
                        TARGET_HEIGHT
                    ) ?: retriever.frameAtTime
                } else {
                    retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                        ?: retriever.frameAtTime
                }
                frame?.let {
                    if (it.width > TARGET_WIDTH * 2 || it.height > TARGET_HEIGHT * 2) {
                        ThumbnailUtils.extractThumbnail(it, TARGET_WIDTH, TARGET_HEIGHT, ThumbnailUtils.OPTIONS_RECYCLE_INPUT)
                    } else {
                        it
                    }
                }
            } finally {
                runCatching { retriever.release() }
            }
        }.getOrNull()?.takeIf { !it.isRecycled }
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

    val cachedInitial = remember(uriString) { VideoThumbnailCache.get(uriString) }
    val bitmap by produceState<Bitmap?>(
        initialValue = cachedInitial,
        key1 = uriString,
        key2 = videoId
    ) {
        if (value == null) {
            value = VideoThumbnailCache.loadThumbnail(context.applicationContext, uriString, videoId)
        }
    }

    val currentBitmap = bitmap
    val imageBitmap = remember(currentBitmap) {
        runCatching { currentBitmap?.takeIf { !it.isRecycled }?.asImageBitmap() }.getOrNull()
    }
    val thumbAlpha by animateFloatAsState(
        targetValue = if (imageBitmap != null) 1f else 0f,
        animationSpec = tween(durationMillis = if (cachedInitial != null) 0 else 180),
        label = "thumb_fade"
    )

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
        if (imageBitmap != null) {
            Image(
                bitmap = imageBitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = thumbAlpha }
            )
            // Subtle translucent play badge overlay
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
