package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.CustomBgCardStyle
import com.example.data.CustomThemeStore
import com.example.data.CustomWallpaperConfig
import com.example.model.AccentColorOption
import com.example.model.AppLanguage
import com.example.model.AppThemePreset

@Immutable
data class NxThemeTokens(
    val preset: AppThemePreset,
    val accent: Color,
    val onAccent: Color,
    val backgroundTop: Color,
    val backgroundBottom: Color,
    val glowPrimary: Color,
    val glowSecondary: Color,
    val glassSurfaceTop: Color,
    val glassSurfaceBottom: Color,
    val glassBorder: Color,
    val glassStrongSurface: Color,
    val iconContainerBg: Color,
    val iconTint: Color,
    val navActiveBg: Color,
    val shadowColor: Color,
    val cardElevation: Dp,
    val isGlass: Boolean,
    val isLight: Boolean,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color
)

val LocalNxTheme = staticCompositionLocalOf {
    buildThemeTokens(AppThemePreset.CRYSTAL_LIGHT_GLASS, AccentColorOption.AURORA_BLUE)
}

fun buildThemeTokens(preset: AppThemePreset, accentOption: AccentColorOption): NxThemeTokens {
    val accent = Color(accentOption.argb)
    return when (preset) {
        AppThemePreset.CRYSTAL_LIGHT_GLASS -> {
            val oceanBlue = if (accentOption == AccentColorOption.CYAN) Color(0xFF1E88E5) else accent
            NxThemeTokens(
                preset = preset,
                accent = oceanBlue,
                onAccent = Color.White,
                backgroundTop = Color(0xFFE8F4FD),
                backgroundBottom = Color(0xFFEFE8FC),
                glowPrimary = Color(0xFFC2E3FB).copy(alpha = 0.72f),
                glowSecondary = Color(0xFFE2D3FA).copy(alpha = 0.65f),
                glassSurfaceTop = Color.White.copy(alpha = 0.65f),
                glassSurfaceBottom = Color.White.copy(alpha = 0.65f),
                glassBorder = Color.White.copy(alpha = 0.92f),
                glassStrongSurface = Color(0xFFF6FAFE).copy(alpha = 0.90f),
                iconContainerBg = Color(0xFFD6ECFA),
                iconTint = Color(0xFF1E88E5),
                navActiveBg = Color(0xFFD6ECFA),
                shadowColor = Color(0xFF6A9ED4).copy(alpha = 0.20f),
                cardElevation = 6.dp,
                isGlass = true,
                isLight = true,
                textPrimary = Color(0xFF1A202C),
                textSecondary = Color(0xFF4A5568),
                textTertiary = Color(0xFF718096)
            )
        }
        AppThemePreset.CYAN_FROST_GLASS -> NxThemeTokens(
            preset = preset,
            accent = accent,
            onAccent = Color(0xFF00141A),
            backgroundTop = Color(0xFF060E1C),
            backgroundBottom = Color(0xFF03070F),
            glowPrimary = accent.copy(alpha = 0.22f),
            glowSecondary = Color(0xFF0B5F8A).copy(alpha = 0.20f),
            glassSurfaceTop = Color(0xFF1A2D46).copy(alpha = 0.56f),
            glassSurfaceBottom = Color(0xFF0D1829).copy(alpha = 0.42f),
            glassBorder = Color(0xFF9EEFFF).copy(alpha = 0.20f),
            glassStrongSurface = Color(0xFF0C1829).copy(alpha = 0.90f),
            iconContainerBg = accent.copy(alpha = 0.16f),
            iconTint = accent,
            navActiveBg = accent.copy(alpha = 0.22f),
            shadowColor = Color.Black.copy(alpha = 0.35f),
            cardElevation = 0.dp,
            isGlass = true,
            isLight = false,
            textPrimary = TextPrimary,
            textSecondary = TextSecondary,
            textTertiary = TextTertiary
        )
        AppThemePreset.MIDNIGHT_AURORA_GLASS -> NxThemeTokens(
            preset = preset,
            accent = accent,
            onAccent = Color(0xFF00141A),
            backgroundTop = Color(0xFF09081E),
            backgroundBottom = Color(0xFF040511),
            glowPrimary = Color(0xFF4F46E5).copy(alpha = 0.25f),
            glowSecondary = accent.copy(alpha = 0.20f),
            glassSurfaceTop = Color(0xFF1E224A).copy(alpha = 0.56f),
            glassSurfaceBottom = Color(0xFF10132C).copy(alpha = 0.44f),
            glassBorder = Color(0xFFA5B4FC).copy(alpha = 0.22f),
            glassStrongSurface = Color(0xFF0E1028).copy(alpha = 0.90f),
            iconContainerBg = accent.copy(alpha = 0.16f),
            iconTint = accent,
            navActiveBg = accent.copy(alpha = 0.22f),
            shadowColor = Color.Black.copy(alpha = 0.35f),
            cardElevation = 0.dp,
            isGlass = true,
            isLight = false,
            textPrimary = TextPrimary,
            textSecondary = TextSecondary,
            textTertiary = TextTertiary
        )
        AppThemePreset.EMERALD_OCEAN_GLASS -> NxThemeTokens(
            preset = preset,
            accent = accent,
            onAccent = Color(0xFF00141A),
            backgroundTop = Color(0xFF04171A),
            backgroundBottom = Color(0xFF020B0D),
            glowPrimary = Color(0xFF059669).copy(alpha = 0.24f),
            glowSecondary = accent.copy(alpha = 0.18f),
            glassSurfaceTop = Color(0xFF113538).copy(alpha = 0.55f),
            glassSurfaceBottom = Color(0xFF071D20).copy(alpha = 0.42f),
            glassBorder = Color(0xFF6EE7B7).copy(alpha = 0.20f),
            glassStrongSurface = Color(0xFF071C1F).copy(alpha = 0.90f),
            iconContainerBg = accent.copy(alpha = 0.16f),
            iconTint = accent,
            navActiveBg = accent.copy(alpha = 0.22f),
            shadowColor = Color.Black.copy(alpha = 0.35f),
            cardElevation = 0.dp,
            isGlass = true,
            isLight = false,
            textPrimary = TextPrimary,
            textSecondary = TextSecondary,
            textTertiary = TextTertiary
        )
        AppThemePreset.SUNSET_PURPLE_GLASS -> NxThemeTokens(
            preset = preset,
            accent = accent,
            onAccent = Color(0xFF00141A),
            backgroundTop = Color(0xFF17091F),
            backgroundBottom = Color(0xFF0A040F),
            glowPrimary = Color(0xFF9333EA).copy(alpha = 0.24f),
            glowSecondary = Color(0xFFF43F5E).copy(alpha = 0.16f),
            glassSurfaceTop = Color(0xFF331B42).copy(alpha = 0.56f),
            glassSurfaceBottom = Color(0xFF1A0D24).copy(alpha = 0.44f),
            glassBorder = Color(0xFFE9D5FF).copy(alpha = 0.20f),
            glassStrongSurface = Color(0xFF1A0C26).copy(alpha = 0.90f),
            iconContainerBg = accent.copy(alpha = 0.16f),
            iconTint = accent,
            navActiveBg = accent.copy(alpha = 0.22f),
            shadowColor = Color.Black.copy(alpha = 0.35f),
            cardElevation = 0.dp,
            isGlass = true,
            isLight = false,
            textPrimary = TextPrimary,
            textSecondary = TextSecondary,
            textTertiary = TextTertiary
        )
        AppThemePreset.PURE_AMOLED_BLACK -> NxThemeTokens(
            preset = preset,
            accent = accent,
            onAccent = Color(0xFF00141A),
            backgroundTop = Color(0xFF000000),
            backgroundBottom = Color(0xFF000000),
            glowPrimary = Color.Transparent,
            glowSecondary = Color.Transparent,
            glassSurfaceTop = Color(0xFF101216),
            glassSurfaceBottom = Color(0xFF0C0D10),
            glassBorder = Color(0xFF262B33),
            glassStrongSurface = Color(0xFF090A0D),
            iconContainerBg = accent.copy(alpha = 0.14f),
            iconTint = accent,
            navActiveBg = accent.copy(alpha = 0.20f),
            shadowColor = Color.Transparent,
            cardElevation = 0.dp,
            isGlass = false,
            isLight = false,
            textPrimary = TextPrimary,
            textSecondary = TextSecondary,
            textTertiary = TextTertiary
        )
        AppThemePreset.CLASSIC_DARK -> NxThemeTokens(
            preset = preset,
            accent = accent,
            onAccent = Color(0xFF00141A),
            backgroundTop = Color(0xFF12151C),
            backgroundBottom = Color(0xFF0D1016),
            glowPrimary = Color.Transparent,
            glowSecondary = Color.Transparent,
            glassSurfaceTop = Color(0xFF1B202B),
            glassSurfaceBottom = Color(0xFF181D26),
            glassBorder = Color(0xFF2B3242),
            glassStrongSurface = Color(0xFF151922),
            iconContainerBg = accent.copy(alpha = 0.14f),
            iconTint = accent,
            navActiveBg = accent.copy(alpha = 0.20f),
            shadowColor = Color.Transparent,
            cardElevation = 0.dp,
            isGlass = false,
            isLight = false,
            textPrimary = TextPrimary,
            textSecondary = TextSecondary,
            textTertiary = TextTertiary
        )
    }
}

private val NxShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

fun applyCustomWallpaperTokens(
    base: NxThemeTokens,
    cfg: CustomWallpaperConfig
): NxThemeTokens {
    if (!cfg.enabled) return base
    val useDarkText = cfg.resolveUseDarkText()
    val isGlass = cfg.cardStyle == CustomBgCardStyle.GLASS
    val op = cfg.cardOpacity.coerceIn(0.20f, 0.85f)

    val surfTop: Color
    val surfBottom: Color
    val strongSurf: Color
    val border: Color

    if (isGlass) {
        if (useDarkText) {
            surfTop = Color.White.copy(alpha = op)
            surfBottom = Color(0xFFEAF5FF).copy(alpha = (op * 0.90f).coerceIn(0.18f, 0.85f))
            strongSurf = Color(0xFFF6FAFE).copy(alpha = (op + 0.14f).coerceIn(0.42f, 0.94f))
            border = Color.White.copy(alpha = 0.88f)
        } else {
            surfTop = Color(0xFF0F172A).copy(alpha = op)
            surfBottom = Color(0xFF1E293B).copy(alpha = (op * 0.90f).coerceIn(0.18f, 0.85f))
            strongSurf = Color(0xFF0F172A).copy(alpha = (op + 0.18f).coerceIn(0.48f, 0.94f))
            border = Color.White.copy(alpha = 0.32f)
        }
    } else {
        // Normal Mode (Clean Solid Material 3 cards over wallpaper)
        val solidAlpha = (0.86f + (op - 0.20f) * 0.20f).coerceIn(0.86f, 0.98f)
        if (useDarkText) {
            surfTop = Color(0xFFFFFFFF).copy(alpha = solidAlpha)
            surfBottom = Color(0xFFF8FAFC).copy(alpha = solidAlpha)
            strongSurf = Color(0xFFFFFFFF)
            border = Color(0xFFCBD5E1).copy(alpha = 0.70f)
        } else {
            surfTop = Color(0xFF1E293B).copy(alpha = solidAlpha)
            surfBottom = Color(0xFF0F172A).copy(alpha = solidAlpha)
            strongSurf = Color(0xFF0F172A)
            border = Color(0xFF475569).copy(alpha = 0.55f)
        }
    }

    return base.copy(
        glassSurfaceTop = surfTop,
        glassSurfaceBottom = surfBottom,
        glassStrongSurface = strongSurf,
        glassBorder = border,
        isGlass = isGlass,
        isLight = useDarkText,
        iconContainerBg = if (useDarkText) Color(0xFFD6ECFA).copy(alpha = if (isGlass) 0.85f else 1f) else Color(0xFF1E88E5).copy(alpha = 0.24f),
        iconTint = if (useDarkText) Color(0xFF1E88E5) else Color(0xFF40C4FF),
        navActiveBg = if (useDarkText) Color(0xFFD6ECFA) else Color(0xFF1E88E5).copy(alpha = 0.30f),
        textPrimary = if (useDarkText) Color(0xFF111827) else Color(0xFFF8FAFC),
        textSecondary = if (useDarkText) Color(0xFF334155) else Color(0xFFCBD5E1),
        textTertiary = if (useDarkText) Color(0xFF475569) else Color(0xFF94A3B8)
    )
}

@Composable
fun NXPlayerTheme(
    preset: AppThemePreset = AppThemePreset.CRYSTAL_LIGHT_GLASS,
    accentOption: AccentColorOption = AccentColorOption.AURORA_BLUE,
    language: AppLanguage = AppLanguage.ENGLISH,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        CustomThemeStore.ensureInitialized(context)
    }
    val customCfg by CustomThemeStore.config.collectAsStateWithLifecycle()
    val customBmp by CustomThemeStore.wallpaperBitmap.collectAsStateWithLifecycle()

    val tokens = remember(preset, accentOption, customCfg, customBmp != null) {
        val base = buildThemeTokens(preset, accentOption)
        if (customCfg.enabled && customBmp != null) {
            applyCustomWallpaperTokens(base, customCfg)
        } else base
    }
    val colorScheme = remember(tokens) {
        if (tokens.isLight) {
            lightColorScheme(
                primary = tokens.accent,
                onPrimary = tokens.onAccent,
                secondary = tokens.iconTint,
                onSecondary = Color.White,
                background = tokens.backgroundBottom,
                onBackground = tokens.textPrimary,
                surface = tokens.glassStrongSurface,
                onSurface = tokens.textPrimary,
                surfaceVariant = tokens.iconContainerBg,
                onSurfaceVariant = tokens.textSecondary,
                outline = Color(0xFFCBD5E1),
                error = Color(0xFFDC2626)
            )
        } else {
            darkColorScheme(
                primary = tokens.accent,
                onPrimary = tokens.onAccent,
                secondary = tokens.accent.copy(alpha = 0.85f),
                onSecondary = tokens.onAccent,
                background = tokens.backgroundBottom,
                onBackground = tokens.textPrimary,
                surface = tokens.glassSurfaceBottom,
                onSurface = tokens.textPrimary,
                surfaceVariant = tokens.glassSurfaceTop,
                onSurfaceVariant = tokens.textSecondary,
                outline = tokens.glassBorder,
                error = DangerColor
            )
        }
    }
    val layoutDirection = if (language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalNxTheme provides tokens,
        LocalLayoutDirection provides layoutDirection
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = NxTypography,
            shapes = NxShapes,
            content = content
        )
    }
}
