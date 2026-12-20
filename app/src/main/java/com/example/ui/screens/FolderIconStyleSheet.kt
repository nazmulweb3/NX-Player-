package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppPreferences
import com.example.model.FolderIconConfig
import com.example.model.FolderIconShape
import com.example.model.FolderIconTheme
import com.example.model.VideoFolder
import com.example.ui.theme.GlassContainer
import com.example.ui.theme.LocalNxTheme

/**
 * Shared renderer for both Glassmorphism and Normal Solid Color folder icons,
 * honoring the selected icon shape (Classic, Media, Minimalist).
 */
@Composable
fun CustomFolderIconBadge(
    config: FolderIconConfig,
    boxSize: Dp,
    iconSize: Dp,
    cornerRadius: Dp,
    isHidden: Boolean = false,
    modifier: Modifier = Modifier
) {
    val tokens = LocalNxTheme.current
    val theme = config.theme
    val glyph = when (config.shape) {
        FolderIconShape.CLASSIC -> Icons.Rounded.Folder
        FolderIconShape.ROUNDED_MEDIA -> Icons.Rounded.VideoLibrary
        FolderIconShape.MINIMALIST -> Icons.Outlined.Folder
    }
    val outerShape = RoundedCornerShape(cornerRadius)
    val innerShape = RoundedCornerShape((cornerRadius - 3.dp).coerceAtLeast(7.dp))

    val baseContainer = Color(theme.containerHex)
    val baseBorder = Color(theme.borderHex)
    val baseTint = Color(theme.tintHex)

    if (isHidden) {
        Box(
            modifier = modifier
                .size(boxSize)
                .clip(outerShape)
                .background(tokens.textTertiary.copy(alpha = 0.14f))
                .border(1.dp, tokens.textTertiary.copy(alpha = 0.25f), outerShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(glyph, null, tint = tokens.textTertiary, modifier = Modifier.size(iconSize))
        }
        return
    }

    if (theme.isGlass) {
        val outerFill = if (tokens.isLight) baseContainer.copy(alpha = 0.55f) else baseTint.copy(alpha = 0.12f)
        val outerBorder = if (tokens.isLight) Color.White.copy(alpha = 0.88f) else baseBorder.copy(alpha = 0.35f)
        val innerFill = if (tokens.isLight) {
            Brush.linearGradient(listOf(Color.White.copy(alpha = 0.65f), baseContainer))
        } else {
            Brush.linearGradient(listOf(baseTint.copy(alpha = 0.28f), baseTint.copy(alpha = 0.14f)))
        }
        val innerBorder = if (tokens.isLight) baseBorder else baseTint.copy(alpha = 0.52f)
        val iconColor = if (tokens.isLight) baseTint else baseContainer

        Box(
            modifier = modifier
                .size(boxSize)
                .then(
                    if (tokens.isLight) {
                        Modifier.shadow(
                            elevation = 5.dp,
                            shape = outerShape,
                            ambientColor = baseTint.copy(alpha = 0.22f),
                            spotColor = baseTint.copy(alpha = 0.22f)
                        )
                    } else Modifier
                )
                .clip(outerShape)
                .background(outerFill)
                .border(1.dp, outerBorder, outerShape)
                .padding(3.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(innerShape)
                    .background(innerFill, innerShape)
                    .border(1.dp, innerBorder, innerShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(glyph, null, tint = iconColor, modifier = Modifier.size(iconSize))
            }
        }
    } else {
        // Normal Solid Color Folder Icon
        Box(
            modifier = modifier
                .size(boxSize)
                .shadow(
                    elevation = if (tokens.isLight) 4.dp else 0.dp,
                    shape = outerShape,
                    ambientColor = baseContainer.copy(alpha = 0.35f),
                    spotColor = baseContainer.copy(alpha = 0.35f)
                )
                .clip(outerShape)
                .background(
                    Brush.verticalGradient(listOf(baseBorder, baseContainer)),
                    outerShape
                )
                .border(0.9.dp, Color.White.copy(alpha = 0.35f), outerShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(glyph, null, tint = baseTint, modifier = Modifier.size(iconSize))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FolderIconStyleSheet(
    preferences: AppPreferences,
    targetFolder: VideoFolder? = null,
    onSelectGlobalTheme: (FolderIconTheme) -> Unit,
    onSelectGlobalShape: (FolderIconShape) -> Unit,
    onToggleApplyToAll: (Boolean) -> Unit,
    onApplyToAllNow: (FolderIconTheme, FolderIconShape) -> Unit,
    onSaveFolderCustomIcon: (String, FolderIconConfig?) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalNxTheme.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isSingleFolder = targetFolder != null

    val initialConfig = remember(targetFolder?.id, preferences) {
        if (targetFolder != null) {
            preferences.customFolderIcons[targetFolder.id]
                ?: FolderIconConfig(preferences.folderIconTheme, preferences.folderIconShape)
        } else {
            FolderIconConfig(preferences.folderIconTheme, preferences.folderIconShape)
        }
    }

    var selectedTheme by remember(targetFolder?.id) { mutableStateOf(initialConfig.theme) }
    var selectedShape by remember(targetFolder?.id) { mutableStateOf(initialConfig.shape) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = tokens.glassStrongSurface,
        contentColor = tokens.textPrimary
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "header") {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (isSingleFolder) {
                            stringResource(R.string.folder_icon_custom_title, targetFolder!!.name)
                        } else {
                            stringResource(R.string.folder_icon_style_title)
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isSingleFolder) stringResource(R.string.folder_icon_single_hint)
                        else stringResource(R.string.folder_icon_global_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                }
            }

            // Live Preview Card
            item(key = "preview") {
                GlassContainer(
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        CustomFolderIconBadge(
                            config = FolderIconConfig(selectedTheme, selectedShape),
                            boxSize = 54.dp,
                            iconSize = 27.dp,
                            cornerRadius = 16.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = targetFolder?.name ?: stringResource(R.string.folder_icon_preview_name),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = tokens.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${if (selectedTheme.isGlass) stringResource(R.string.folder_style_glass) else stringResource(R.string.folder_style_solid)} · ${selectedTheme.label} · ${selectedShape.label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Global Apply-to-All toggle (or hint in single-folder mode if global override is on)
            item(key = "apply_mode") {
                if (!isSingleFolder) {
                    GlassContainer(
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleApplyToAll(!preferences.applyFolderIconToAll) }
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                .testTag("toggle_apply_folder_icon_all"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.folder_icon_apply_all_toggle),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tokens.textPrimary
                                )
                                Text(
                                    text = stringResource(R.string.folder_icon_apply_all_desc),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = tokens.textSecondary
                                )
                            }
                            Switch(
                                checked = preferences.applyFolderIconToAll,
                                onCheckedChange = onToggleApplyToAll,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = tokens.iconTint
                                )
                            )
                        }
                    }
                } else if (preferences.applyFolderIconToAll) {
                    GlassContainer(
                        shape = RoundedCornerShape(16.dp),
                        accentBorder = true,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.folder_icon_global_override_notice),
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textSecondary,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { onToggleApplyToAll(false) }) {
                                Text(stringResource(R.string.turn_off), color = tokens.iconTint, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Glassmorphism Folder Icons
            item(key = "glass_section") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.folder_style_glass_header),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.textPrimary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(FolderIconTheme.glassPresets, key = { it.id }) { preset ->
                            FolderPresetTile(
                                theme = preset,
                                shape = selectedShape,
                                selected = selectedTheme == preset,
                                onClick = {
                                    selectedTheme = preset
                                    if (!isSingleFolder) onSelectGlobalTheme(preset)
                                }
                            )
                        }
                    }
                }
            }

            // Normal Solid Color Folder Icons
            item(key = "solid_section") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.folder_style_solid_header),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.textPrimary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(FolderIconTheme.solidPresets, key = { it.id }) { preset ->
                            FolderPresetTile(
                                theme = preset,
                                shape = selectedShape,
                                selected = selectedTheme == preset,
                                onClick = {
                                    selectedTheme = preset
                                    if (!isSingleFolder) onSelectGlobalTheme(preset)
                                }
                            )
                        }
                    }
                }
            }

            item(key = "div_shape") { HorizontalDivider(color = tokens.textTertiary.copy(alpha = 0.16f)) }

            // Icon Shapes
            item(key = "shape_section") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.folder_icon_shape_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.textPrimary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FolderIconShape.entries.forEach { shape ->
                            val labelRes = when (shape) {
                                FolderIconShape.CLASSIC -> R.string.folder_shape_classic
                                FolderIconShape.ROUNDED_MEDIA -> R.string.folder_shape_media
                                FolderIconShape.MINIMALIST -> R.string.folder_shape_minimal
                            }
                            FilterChip(
                                selected = selectedShape == shape,
                                onClick = {
                                    selectedShape = shape
                                    if (!isSingleFolder) onSelectGlobalShape(shape)
                                },
                                label = { Text(stringResource(labelRes), maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = tokens.iconContainerBg,
                                    selectedLabelColor = tokens.textPrimary
                                ),
                                modifier = Modifier.weight(1f).testTag("folder_shape_${shape.id}")
                            )
                        }
                    }
                }
            }

            // Action Buttons
            item(key = "actions") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isSingleFolder) {
                        OutlinedButton(
                            onClick = {
                                onSaveFolderCustomIcon(targetFolder!!.id, null)
                                onDismiss()
                            },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text(stringResource(R.string.reset_default), color = tokens.textPrimary)
                        }
                        Button(
                            onClick = {
                                onSaveFolderCustomIcon(
                                    targetFolder!!.id,
                                    FolderIconConfig(selectedTheme, selectedShape)
                                )
                                if (preferences.applyFolderIconToAll) {
                                    onToggleApplyToAll(false)
                                }
                                onDismiss()
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = tokens.iconTint, contentColor = Color.White),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("save_single_folder_icon")
                        ) {
                            Text(stringResource(R.string.save))
                        }
                    } else {
                        Button(
                            onClick = {
                                onApplyToAllNow(selectedTheme, selectedShape)
                                onDismiss()
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = tokens.iconTint, contentColor = Color.White),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("apply_folder_icon_all_button")
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.folder_icon_apply_all_btn))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FolderPresetTile(
    theme: FolderIconTheme,
    shape: FolderIconShape,
    selected: Boolean,
    onClick: () -> Unit
) {
    val tokens = LocalNxTheme.current
    Column(
        modifier = Modifier
            .width(74.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) tokens.iconContainerBg.copy(alpha = 0.7f) else Color.Transparent)
            .border(
                width = if (selected) 1.5.dp else 0.7.dp,
                color = if (selected) tokens.iconTint else tokens.textTertiary.copy(alpha = 0.18f),
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp)
            .testTag("folder_preset_${theme.id}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            CustomFolderIconBadge(
                config = FolderIconConfig(theme, shape),
                boxSize = 46.dp,
                iconSize = 23.dp,
                cornerRadius = 13.dp
            )
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(tokens.iconTint)
                        .border(1.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(11.dp))
                }
            }
        }
        Text(
            text = theme.label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = tokens.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}
