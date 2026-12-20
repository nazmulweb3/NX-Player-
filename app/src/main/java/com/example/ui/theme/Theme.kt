package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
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

@Composable
fun NXPlayerTheme(
    preset: AppThemePreset = AppThemePreset.CRYSTAL_LIGHT_GLASS,
    accentOption: AccentColorOption = AccentColorOption.AURORA_BLUE,
    language: AppLanguage = AppLanguage.ENGLISH,
    content: @Composable () -> Unit
) {
    val tokens = remember(preset, accentOption) { buildThemeTokens(preset, accentOption) }
    val colorScheme = remember(tokens) {
        if (tokens.isLight) {
            lightColorScheme(
                primary = tokens.accent,
                onPrimary = tokens.onAccent,
                secondary = tokens.iconTint,
                onSecondary = Color.White,
                background = tokens.backgroundBottom,
                onBackground = tokens.textPrimary,
                surface = Color.White.copy(alpha = 0.85f),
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
