package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

enum class CustomBgCardStyle(val label: String) {
    GLASS("Glass Mode"),
    NORMAL("Normal Mode")
}

enum class CustomTextContrast(val label: String) {
    AUTO("Auto"),
    WHITE("White Text"),
    DARK("Dark Text")
}

data class CustomWallpaperConfig(
    val enabled: Boolean = false,
    val cardStyle: CustomBgCardStyle = CustomBgCardStyle.GLASS,
    val cardOpacity: Float = 0.55f, // 0.20f..0.85f
    val dimPercent: Float = 0.28f,  // 0.00f..0.70f
    val textContrast: CustomTextContrast = CustomTextContrast.AUTO,
    val imageLuminance: Float = 0.45f,
    val version: Long = 0L
) {
    fun resolveUseDarkText(): Boolean = when (textContrast) {
        CustomTextContrast.WHITE -> false
        CustomTextContrast.DARK -> true
        CustomTextContrast.AUTO -> {
            if (cardStyle == CustomBgCardStyle.NORMAL) {
                true
            } else {
                val effectiveLum = imageLuminance * (1f - dimPercent)
                effectiveLum > 0.48f
            }
        }
    }
}

object CustomThemeStore {
    private const val PREFS_NAME = "nx_custom_theme"
    private const val BG_FILE_NAME = "custom_bg.jpg"

    private val _config = MutableStateFlow(CustomWallpaperConfig())
    val config: StateFlow<CustomWallpaperConfig> = _config.asStateFlow()

    private val _wallpaperBitmap = MutableStateFlow<Bitmap?>(null)
    val wallpaperBitmap: StateFlow<Bitmap?> = _wallpaperBitmap.asStateFlow()

    @Volatile
    private var initialized = false

    fun ensureInitialized(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            initialized = true
            val appCtx = context.applicationContext
            val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val file = File(appCtx.filesDir, BG_FILE_NAME)
            val hasFile = file.exists() && file.length() > 0L

            val styleName = prefs.getString("card_style", CustomBgCardStyle.GLASS.name)
            val style = CustomBgCardStyle.entries.firstOrNull { it.name == styleName } ?: CustomBgCardStyle.GLASS
            val contrastName = prefs.getString("text_contrast", CustomTextContrast.AUTO.name)
            val contrast = CustomTextContrast.entries.firstOrNull { it.name == contrastName } ?: CustomTextContrast.AUTO
            val enabled = hasFile && prefs.getBoolean("enabled", false)
            val loaded = CustomWallpaperConfig(
                enabled = enabled,
                cardStyle = style,
                cardOpacity = prefs.getFloat("card_opacity", 0.55f).coerceIn(0.20f, 0.85f),
                dimPercent = prefs.getFloat("dim_percent", 0.28f).coerceIn(0f, 0.70f),
                textContrast = contrast,
                imageLuminance = prefs.getFloat("image_luminance", 0.45f).coerceIn(0f, 1f),
                version = prefs.getLong("version", 0L)
            )
            _config.value = loaded
            if (hasFile) {
                runCatching {
                    _wallpaperBitmap.value = decodeSampledBitmap(file, 1440, 2560)
                }
            }
        }
    }

    suspend fun saveGalleryImage(context: Context, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val outFile = File(appCtx.filesDir, BG_FILE_NAME)
        val tmpFile = File(appCtx.filesDir, "$BG_FILE_NAME.tmp")
        val copied = runCatching {
            appCtx.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tmpFile).use { output ->
                    input.copyTo(output, bufferSize = 64 * 1024)
                    output.fd.sync()
                }
            } ?: return@runCatching false
            if (tmpFile.length() <= 0L) return@runCatching false
            if (outFile.exists()) outFile.delete()
            tmpFile.renameTo(outFile)
        }.getOrDefault(false)

        if (!copied) {
            tmpFile.delete()
            return@withContext false
        }

        val bitmap = runCatching { decodeSampledBitmap(outFile, 1440, 2560) }.getOrNull()
        val lum = if (bitmap != null) computeAverageLuminance(bitmap) else 0.45f
        val newVersion = System.currentTimeMillis()
        _wallpaperBitmap.value = bitmap

        val next = _config.value.copy(
            enabled = true,
            imageLuminance = lum,
            version = newVersion
        )
        persist(appCtx, next)
        _config.value = next
        true
    }

    fun updateStyle(context: Context, style: CustomBgCardStyle) {
        val next = _config.value.copy(cardStyle = style)
        persist(context.applicationContext, next)
        _config.value = next
    }

    fun updateOpacity(context: Context, opacity: Float) {
        val next = _config.value.copy(cardOpacity = opacity.coerceIn(0.20f, 0.85f))
        persist(context.applicationContext, next)
        _config.value = next
    }

    fun updateDim(context: Context, dim: Float) {
        val next = _config.value.copy(dimPercent = dim.coerceIn(0f, 0.70f))
        persist(context.applicationContext, next)
        _config.value = next
    }

    fun updateTextContrast(context: Context, contrast: CustomTextContrast) {
        val next = _config.value.copy(textContrast = contrast)
        persist(context.applicationContext, next)
        _config.value = next
    }

    fun setEnabled(context: Context, enabled: Boolean) {
        val file = File(context.applicationContext.filesDir, BG_FILE_NAME)
        val finalEnabled = enabled && file.exists() && file.length() > 0L
        val next = _config.value.copy(enabled = finalEnabled)
        persist(context.applicationContext, next)
        _config.value = next
    }

    fun resetToDefault(context: Context) {
        val appCtx = context.applicationContext
        val next = _config.value.copy(enabled = false)
        persist(appCtx, next)
        _config.value = next
    }

    fun hasSavedImage(context: Context): Boolean {
        val f = File(context.applicationContext.filesDir, BG_FILE_NAME)
        return f.exists() && f.length() > 0L
    }

    private fun persist(context: Context, cfg: CustomWallpaperConfig) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean("enabled", cfg.enabled)
            .putString("card_style", cfg.cardStyle.name)
            .putFloat("card_opacity", cfg.cardOpacity)
            .putFloat("dim_percent", cfg.dimPercent)
            .putString("text_contrast", cfg.textContrast.name)
            .putFloat("image_luminance", cfg.imageLuminance)
            .putLong("version", cfg.version)
            .apply()
    }

    private fun decodeSampledBitmap(file: File, reqW: Int, reqH: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        var sample = 1
        while (bounds.outWidth / sample > reqW * 2 || bounds.outHeight / sample > reqH * 2) {
            sample *= 2
        }
        return BitmapFactory.decodeFile(
            file.absolutePath,
            BitmapFactory.Options().apply { inSampleSize = sample }
        )
    }

    private fun computeAverageLuminance(bitmap: Bitmap): Float {
        val sample = Bitmap.createScaledBitmap(bitmap, 24, 24, true)
        var sum = 0.0
        var count = 0
        for (y in 0 until sample.height) {
            for (x in 0 until sample.width) {
                val px = sample.getPixel(x, y)
                val r = AndroidColor.red(px) / 255.0
                val g = AndroidColor.green(px) / 255.0
                val b = AndroidColor.blue(px) / 255.0
                sum += 0.2126 * r + 0.7152 * g + 0.0722 * b
                count++
            }
        }
        if (sample !== bitmap) sample.recycle()
        return if (count > 0) (sum / count).toFloat().coerceIn(0f, 1f) else 0.45f
    }
}
