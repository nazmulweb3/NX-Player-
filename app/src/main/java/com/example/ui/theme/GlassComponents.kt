package com.example.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.SdStorage
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.CustomThemeStore
import com.example.model.StorageType

/**
 * Lightweight zero-blur atmospheric mesh backdrop.
 * Crystal Light Glass renders a pastel icy sky-blue (#E8F4FD) to pale lavender (#EFE8FC) mesh.
 */
@Composable
fun NxBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalNxTheme.current
    val customCfg by CustomThemeStore.config.collectAsStateWithLifecycle()
    val customBmp by CustomThemeStore.wallpaperBitmap.collectAsStateWithLifecycle()
    val showCustomWallpaper = customCfg.enabled && customBmp != null

    Box(
        modifier = modifier.drawBehind {
            if (!showCustomWallpaper) {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(tokens.backgroundTop, tokens.backgroundBottom),
                        start = Offset(0f, 0f),
                        end = Offset(size.width, size.height)
                    )
                )
                if (tokens.isGlass) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(tokens.glowPrimary, Color.Transparent),
                            center = Offset(size.width * 0.14f, size.height * 0.10f),
                            radius = size.maxDimension * 0.60f
                        ),
                        radius = size.maxDimension * 0.60f,
                        center = Offset(size.width * 0.14f, size.height * 0.10f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(tokens.glowSecondary, Color.Transparent),
                            center = Offset(size.width * 0.88f, size.height * 0.82f),
                            radius = size.maxDimension * 0.56f
                        ),
                        radius = size.maxDimension * 0.56f,
                        center = Offset(size.width * 0.88f, size.height * 0.82f)
                    )
                    if (tokens.isLight) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color.White.copy(alpha = 0.65f), Color.Transparent),
                                center = Offset(size.width * 0.78f, size.height * 0.18f),
                                radius = size.maxDimension * 0.36f
                            ),
                            radius = size.maxDimension * 0.36f,
                            center = Offset(size.width * 0.78f, size.height * 0.18f)
                        )
                    }
                }
            }
        }
    ) {
        if (showCustomWallpaper) {
            val bmp = customBmp
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                // Live dim / readability tint overlay
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = customCfg.dimPercent.coerceIn(0f, 0.70f)))
                )
            }
        }
        content()
    }
}

/**
 * Translucent frosted glass surface with 1.dp white specular border and soft elevation shadow
 * in Crystal Light Glass mode (zero heavy RenderEffect blur passes).
 * Automatically adapts to Custom Gallery Wallpaper Glass Mode / Normal Mode opacity.
 */
@Composable
fun GlassContainer(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    strong: Boolean = false,
    accentBorder: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalNxTheme.current
    val customCfg by CustomThemeStore.config.collectAsStateWithLifecycle()
    val customActive = customCfg.enabled

    val fillBrush = remember(tokens, strong, customActive) {
        if (customActive) {
            if (strong) {
                Brush.verticalGradient(listOf(tokens.glassStrongSurface, tokens.glassStrongSurface))
            } else {
                Brush.linearGradient(listOf(tokens.glassSurfaceTop, tokens.glassSurfaceBottom))
            }
        } else if (strong) {
            Brush.verticalGradient(
                listOf(
                    tokens.glassStrongSurface,
                    if (tokens.isLight) Color.White.copy(alpha = 0.80f)
                    else tokens.glassStrongSurface.copy(alpha = (tokens.glassStrongSurface.alpha - 0.08f).coerceAtLeast(0.75f))
                )
            )
        } else if (tokens.isLight) {
            // Luminous frosted white-to-icy-blue/lavender glass (zero blur passes)
            Brush.linearGradient(
                0.0f to Color.White.copy(alpha = 0.72f),
                0.55f to Color(0xFFEAF5FF).copy(alpha = 0.60f),
                1.0f to Color(0xFFEEE8FD).copy(alpha = 0.56f)
            )
        } else {
            Brush.linearGradient(
                listOf(tokens.glassSurfaceTop, tokens.glassSurfaceBottom)
            )
        }
    }
    val borderWidth = if (tokens.isLight) 1.2.dp else 0.9.dp
    val borderColor = if (accentBorder) tokens.accent.copy(alpha = 0.55f) else tokens.glassBorder

    val shadowMod = if (tokens.cardElevation > 0.dp) {
        modifier.shadow(
            elevation = tokens.cardElevation,
            shape = shape,
            ambientColor = tokens.shadowColor,
            spotColor = tokens.shadowColor
        )
    } else modifier

    val baseMod = shadowMod
        .clip(shape)
        .background(fillBrush, shape)
        .border(BorderStroke(borderWidth, borderColor), shape)

    val finalMod = if (onClick != null) {
        baseMod.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = ripple(color = tokens.accent.copy(alpha = 0.20f)),
            onClick = onClick
        )
    } else baseMod

    Box(modifier = finalMod, content = content)
}

@Composable
fun SoftIconBox(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    boxSize: Dp = 42.dp,
    iconSize: Dp = 22.dp,
    cornerRadius: Dp = 13.dp,
    containerColor: Color = LocalNxTheme.current.iconContainerBg,
    iconTint: Color = LocalNxTheme.current.iconTint
) {
    val tokens = LocalNxTheme.current
    Box(
        modifier = modifier
            .size(boxSize)
            .clip(RoundedCornerShape(cornerRadius))
            .background(containerColor)
            .then(
                if (tokens.isLight) Modifier.border(0.75.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(cornerRadius))
                else Modifier.border(0.75.dp, iconTint.copy(alpha = 0.32f), RoundedCornerShape(cornerRadius))
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun GlowingFolderIcon(
    modifier: Modifier = Modifier,
    size: Dp = 46.dp,
    tint: Color = LocalNxTheme.current.iconTint,
    icon: ImageVector = Icons.Rounded.Folder
) {
    val tokens = LocalNxTheme.current
    if (tokens.isLight) {
        SoftIconBox(
            icon = icon,
            modifier = modifier,
            boxSize = size,
            iconSize = size * 0.52f,
            cornerRadius = 14.dp,
            containerColor = tokens.iconContainerBg,
            iconTint = tint
        )
        return
    }
    Box(
        modifier = modifier
            .size(size)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(tint.copy(alpha = 0.34f), Color.Transparent),
                        radius = this.size.maxDimension * 0.62f
                    )
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(size * 0.84f)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    Brush.linearGradient(
                        listOf(tint.copy(alpha = 0.22f), tint.copy(alpha = 0.08f))
                    )
                )
                .border(0.8.dp, tint.copy(alpha = 0.42f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(size * 0.52f)
            )
        }
    }
}

@Composable
fun StorageBadge(
    storageType: StorageType,
    modifier: Modifier = Modifier
) {
    val tokens = LocalNxTheme.current
    val isSd = storageType == StorageType.SD_CARD
    val badgeColor = when {
        tokens.isLight && isSd -> Color(0xFF0284C7)
        tokens.isLight && !isSd -> Color(0xFF0284C7)
        isSd -> SdCardBadgeColor
        else -> InternalBadgeColor
    }
    val pillBg = when {
        tokens.isLight -> Color(0xFFD6F3FC).copy(alpha = 0.92f)
        else -> badgeColor.copy(alpha = 0.14f)
    }
    val borderCol = when {
        tokens.isLight -> Color(0xFF7DD3FC).copy(alpha = 0.85f)
        else -> badgeColor.copy(alpha = 0.38f)
    }
    val label = (if (isSd) stringResource(R.string.badge_sd_card) else stringResource(R.string.badge_internal)).uppercase()

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(pillBg)
            .border(0.9.dp, borderCol, RoundedCornerShape(999.dp))
            .padding(horizontal = 8.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = badgeColor,
            maxLines = 1
        )
    }
}

@Composable
fun GlassFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    val tokens = LocalNxTheme.current
    val bgBrush = when {
        selected && tokens.isLight -> Brush.horizontalGradient(
            listOf(Color(0xFF1D8BFF), Color(0xFF5B55F6))
        )
        selected -> Brush.linearGradient(
            listOf(tokens.accent.copy(alpha = 0.28f), tokens.accent.copy(alpha = 0.14f))
        )
        tokens.isLight -> Brush.linearGradient(
            listOf(Color.White.copy(alpha = 0.72f), Color(0xFFEAF4FF).copy(alpha = 0.56f))
        )
        else -> Brush.linearGradient(listOf(tokens.glassSurfaceTop, tokens.glassSurfaceBottom))
    }
    val borderColor = when {
        selected && tokens.isLight -> Color.White.copy(alpha = 0.40f)
        selected -> tokens.accent.copy(alpha = 0.65f)
        tokens.isLight -> Color.White.copy(alpha = 0.95f)
        else -> tokens.glassBorder
    }
    val iconColor = when {
        selected && tokens.isLight -> Color.White
        selected -> tokens.iconTint
        else -> tokens.textSecondary
    }
    val textColor = when {
        selected -> Color.White
        tokens.isLight -> Color(0xFF1E293B)
        else -> tokens.textSecondary
    }

    Box(
        modifier = modifier
            .height(24.dp)
            .then(
                if (tokens.isLight && selected) Modifier.shadow(3.dp, CircleShape, ambientColor = Color(0xFF3B82F6).copy(alpha = 0.28f), spotColor = Color(0xFF4F46E5).copy(alpha = 0.28f))
                else if (tokens.isLight) Modifier.shadow(2.dp, CircleShape, ambientColor = tokens.shadowColor, spotColor = tokens.shadowColor)
                else Modifier
            )
            .clip(CircleShape)
            .background(bgBrush, CircleShape)
            .border(if (tokens.isLight) 0.8.dp else 0.75.dp, borderColor, CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = tokens.accent.copy(alpha = 0.22f)),
                onClick = onClick
            )
            .padding(horizontal = 10.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(12.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    lineHeight = 12.sp
                ),
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = textColor,
                maxLines = 1
            )
        }
    }
}

@Composable
fun PlayerGlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    tint: Color? = null,
    circleSize: Dp = 36.dp,
    iconSize: Dp = 18.dp
) {
    val tokens = LocalNxTheme.current
    val effectiveTint = tint ?: if (active) tokens.accent else Color.White.copy(alpha = 0.92f)
    val bg = if (active) tokens.accent.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.10f)
    val border = if (active) tokens.accent.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.18f)

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(circleSize)
            .clip(CircleShape)
            .background(bg, CircleShape)
            .border(0.8.dp, border, CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = tokens.accent.copy(alpha = 0.3f)),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = effectiveTint,
            modifier = Modifier.size(iconSize)
        )
    }
}
