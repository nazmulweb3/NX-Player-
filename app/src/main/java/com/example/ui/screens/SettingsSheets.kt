package com.example.ui.screens

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.widget.Toast
import android.provider.DocumentsContract
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.SdStorage
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AccentColorOption
import com.example.model.AppLanguage
import com.example.model.AppPreferences
import com.example.model.AppThemePreset
import com.example.model.SortOrder
import com.example.model.StorageType
import com.example.model.VideoFolder
import com.example.model.VideoItem
import com.example.ui.theme.DangerColor
import com.example.ui.theme.GlassContainer
import com.example.ui.theme.LocalNxTheme
import com.example.ui.theme.SoftIconBox
import com.example.ui.theme.buildThemeTokens
import androidx.compose.foundation.Image
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.CustomBgCardStyle
import com.example.data.CustomTextContrast
import com.example.data.CustomThemeStore
import com.example.util.FormatUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun themePresetLabel(preset: AppThemePreset): String = when (preset) {
    AppThemePreset.CRYSTAL_LIGHT_GLASS -> stringResource(R.string.theme_crystal_light)
    AppThemePreset.CYAN_FROST_GLASS -> stringResource(R.string.theme_cyan_frost)
    AppThemePreset.MIDNIGHT_AURORA_GLASS -> stringResource(R.string.theme_midnight_aurora)
    AppThemePreset.EMERALD_OCEAN_GLASS -> stringResource(R.string.theme_emerald_ocean)
    AppThemePreset.SUNSET_PURPLE_GLASS -> stringResource(R.string.theme_sunset_purple)
    AppThemePreset.PURE_AMOLED_BLACK -> stringResource(R.string.theme_amoled_black)
    AppThemePreset.CLASSIC_DARK -> stringResource(R.string.theme_classic_dark)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppThemeSheet(
    preferences: AppPreferences,
    onSelectTheme: (AppThemePreset) -> Unit,
    onSelectAccent: (AccentColorOption) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalNxTheme.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        CustomThemeStore.ensureInitialized(context)
    }
    val customCfg by CustomThemeStore.config.collectAsStateWithLifecycle()
    val customBmp by CustomThemeStore.wallpaperBitmap.collectAsStateWithLifecycle()
    var statusNote by remember { mutableStateOf<String?>(null) }

    val galleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val ok = CustomThemeStore.saveGalleryImage(context, uri)
                statusNote = if (ok) "Custom gallery wallpaper applied" else "Failed to load selected image"
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = tokens.glassStrongSurface,
        contentColor = tokens.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(stringResource(R.string.theme_preset_title), style = MaterialTheme.typography.headlineSmall, color = tokens.textPrimary)

            // Custom Gallery Wallpaper Card
            GlassContainer(
                shape = RoundedCornerShape(20.dp),
                accentBorder = customCfg.enabled && customBmp != null,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom_wallpaper_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(tokens.iconContainerBg)
                                .border(1.dp, tokens.glassBorder, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            val bmp = customBmp
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Custom wallpaper preview",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                )
                            } else {
                                Icon(Icons.Rounded.PhotoLibrary, null, tint = tokens.iconTint, modifier = Modifier.size(22.dp))
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Custom Gallery Wallpaper",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = tokens.textPrimary
                            )
                            Text(
                                text = when {
                                    customCfg.enabled && customBmp != null -> "Active • ${customCfg.cardStyle.label}"
                                    customBmp != null -> "Saved in app • Tap to enable"
                                    else -> "Use any gallery photo as live background"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textSecondary
                            )
                        }
                        if (customBmp != null) {
                            Switch(
                                checked = customCfg.enabled,
                                onCheckedChange = { CustomThemeStore.setEnabled(context, it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = Color(0xFF1E88E5)
                                ),
                                modifier = Modifier.testTag("custom_wallpaper_toggle")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { galleryPicker.launch("image/*") },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E88E5)),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("choose_gallery_photo_btn")
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Choose Photo", color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = {
                                CustomThemeStore.resetToDefault(context)
                                onSelectTheme(AppThemePreset.CRYSTAL_LIGHT_GLASS)
                                statusNote = "Reset to Crystal Light Glass"
                            },
                            modifier = Modifier.testTag("reset_crystal_light_btn")
                        ) {
                            Icon(Icons.Rounded.RestartAlt, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Reset", maxLines = 1)
                        }
                    }

                    statusNote?.let { note ->
                        Text(
                            text = note,
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.iconTint,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    // Dual Style Switcher + Sliders + Text Contrast (shown whenever photo is active or saved)
                    if (customBmp != null && customCfg.enabled) {
                        HorizontalDivider(color = tokens.glassBorder.copy(alpha = 0.5f))

                        // Segmented Dual Style Switcher: Glass Mode vs Normal Mode
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (tokens.isLight) Color(0xFFE2EEFA) else Color.White.copy(alpha = 0.12f))
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            CustomBgCardStyle.entries.forEach { style ->
                                val selected = customCfg.cardStyle == style
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(if (selected) Color(0xFF1E88E5) else Color.Transparent)
                                        .clickable { CustomThemeStore.updateStyle(context, style) }
                                        .padding(vertical = 7.dp)
                                        .testTag("custom_style_${style.name.lowercase()}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (style == CustomBgCardStyle.GLASS) "Glass Mode" else "Normal Mode",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) Color.White else tokens.textPrimary
                                    )
                                }
                            }
                        }

                        // Card Opacity Slider (20% - 85%)
                        Column {
                            Text(
                                text = if (customCfg.cardStyle == CustomBgCardStyle.GLASS) {
                                    "Glass Card Opacity: ${(customCfg.cardOpacity * 100).toInt()}%"
                                } else {
                                    "Card Surface Density: ${(customCfg.cardOpacity * 100).toInt()}%"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.textPrimary
                            )
                            Slider(
                                value = customCfg.cardOpacity,
                                onValueChange = { CustomThemeStore.updateOpacity(context, it) },
                                valueRange = 0.20f..0.85f,
                                colors = SliderDefaults.colors(
                                    thumbColor = Color(0xFF1E88E5),
                                    activeTrackColor = Color(0xFF1E88E5)
                                ),
                                modifier = Modifier.testTag("custom_opacity_slider")
                            )
                        }

                        // Photo Dim / Overlay Tint Slider (0% - 70%)
                        Column {
                            Text(
                                text = "Background Dim / Tint: ${(customCfg.dimPercent * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.textPrimary
                            )
                            Slider(
                                value = customCfg.dimPercent,
                                onValueChange = { CustomThemeStore.updateDim(context, it) },
                                valueRange = 0f..0.70f,
                                colors = SliderDefaults.colors(
                                    thumbColor = Color(0xFF00B8D4),
                                    activeTrackColor = Color(0xFF00B8D4)
                                ),
                                modifier = Modifier.testTag("custom_dim_slider")
                            )
                        }

                        // Text Contrast Mode: Auto | White Text | Dark Text
                        Text(
                            text = "Text Color Mode",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.textPrimary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CustomTextContrast.entries.forEach { mode ->
                                val selected = customCfg.textContrast == mode
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (selected) Color(0xFF1E88E5)
                                            else if (tokens.isLight) Color.White.copy(alpha = 0.65f)
                                            else Color.White.copy(alpha = 0.12f)
                                        )
                                        .border(
                                            0.8.dp,
                                            if (selected) Color.Transparent else tokens.glassBorder,
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable { CustomThemeStore.updateTextContrast(context, mode) }
                                        .padding(vertical = 7.dp)
                                        .testTag("custom_text_${mode.name.lowercase()}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) Color.White else tokens.textPrimary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(AppThemePreset.entries, key = { it.id }) { preset ->
                    val preview = remember(preset, preferences.accentColor) { buildThemeTokens(preset, preferences.accentColor) }
                    val selected = !customCfg.enabled && preferences.themePreset == preset
                    Column(
                        modifier = Modifier
                            .width(120.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Brush.linearGradient(listOf(preview.backgroundTop, preview.backgroundBottom)))
                            .border(
                                width = if (selected) 2.2.dp else 1.dp,
                                color = if (selected) preview.accent else preview.glassBorder,
                                shape = RoundedCornerShape(18.dp)
                            )
                            .clickable {
                                CustomThemeStore.setEnabled(context, false)
                                onSelectTheme(preset)
                            }
                            .padding(12.dp)
                            .testTag("theme_${preset.id}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(preview.iconContainerBg)
                                    .border(0.8.dp, preview.glassBorder, RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(preview.iconTint)
                                )
                            }
                            if (selected) {
                                Icon(Icons.Rounded.Check, null, tint = preview.accent, modifier = Modifier.size(18.dp))
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = themePresetLabel(preset),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = preview.textPrimary,
                            maxLines = 2
                        )
                    }
                }
            }
            Text(stringResource(R.string.accent_color_title), style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AccentColorOption.entries.forEach { accent ->
                    val c = Color(accent.argb)
                    val isSelected = preferences.accentColor == accent
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(c)
                            .border(
                                width = if (isSelected) 2.5.dp else 1.dp,
                                color = if (isSelected) tokens.textPrimary else Color.White.copy(alpha = 0.45f),
                                shape = CircleShape
                            )
                            .clickable { onSelectAccent(accent) }
                            .testTag("accent_${accent.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(Icons.Rounded.Check, accent.label, tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
            Spacer(Modifier.height(22.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GeneralSettingsSheet(
    preferences: AppPreferences,
    hiddenFolders: List<VideoFolder>,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectFolderCardSize: (com.example.model.FolderCardSize) -> Unit = {},
    onToggleVideoCounts: (Boolean) -> Unit,
    onToggleFolderSize: (Boolean) -> Unit = {},
    onToggleFolderDate: (Boolean) -> Unit = {},
    onToggleStorageBadges: (Boolean) -> Unit,
    onToggleVideoThumbnails: (Boolean) -> Unit,
    onToggleHiddenFolders: (Boolean) -> Unit,
    onUnhideFolder: (String) -> Unit,
    onSetGridView: (Boolean) -> Unit,
    onOpenCustomizePlayer: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalNxTheme.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = tokens.glassStrongSurface,
        contentColor = tokens.textPrimary
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 580.dp)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "title") {
                Text(stringResource(R.string.menu_general_settings), style = MaterialTheme.typography.headlineSmall, color = tokens.textPrimary)
            }
            // App Language
            item(key = "lang") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Language, null, tint = tokens.iconTint, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.app_language_title), style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AppLanguage.entries, key = { it.code }) { lang ->
                            val selected = lang == preferences.language
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectLanguage(lang) },
                                label = { Text(lang.nativeName) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = tokens.iconContainerBg,
                                    selectedLabelColor = tokens.textPrimary
                                ),
                                modifier = Modifier.testTag("lang_${lang.code}")
                            )
                        }
                    }
                }
            }
            item(key = "div1") { HorizontalDivider(color = tokens.textTertiary.copy(alpha = 0.16f)) }
            // Folder Card Size customizer
            item(key = "folder_card_size") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.folder_layout_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.textPrimary
                    )
                    Text(
                        text = stringResource(R.string.folder_card_size),
                        style = MaterialTheme.typography.labelMedium,
                        color = tokens.textSecondary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val sizeOptions = listOf(
                            com.example.model.FolderCardSize.COMPACT to R.string.folder_size_compact,
                            com.example.model.FolderCardSize.MEDIUM to R.string.folder_size_medium,
                            com.example.model.FolderCardSize.LARGE to R.string.folder_size_large
                        )
                        items(sizeOptions, key = { it.first.id }) { (size, labelRes) ->
                            val selected = preferences.folderCardSize == size
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectFolderCardSize(size) },
                                label = { Text(stringResource(labelRes)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = tokens.iconContainerBg,
                                    selectedLabelColor = tokens.textPrimary
                                ),
                                modifier = Modifier.testTag("folder_size_${size.id}")
                            )
                        }
                    }
                }
            }
            item(key = "switches") {
                Column {
                    SheetSwitchItem(stringResource(R.string.show_video_counts), preferences.showVideoCounts, onToggleVideoCounts, "toggle_video_counts")
                    SheetSwitchItem(stringResource(R.string.show_folder_size), preferences.showFolderSize, onToggleFolderSize, "toggle_folder_size")
                    SheetSwitchItem(stringResource(R.string.show_folder_date), preferences.showFolderDate, onToggleFolderDate, "toggle_folder_date")
                    SheetSwitchItem(stringResource(R.string.show_storage_badges), preferences.showStorageBadges, onToggleStorageBadges, "toggle_storage_badges")
                    SheetSwitchItem(stringResource(R.string.show_video_thumbnails), preferences.showVideoThumbnails, onToggleVideoThumbnails, "toggle_video_thumbnails")
                    SheetSwitchItem(stringResource(R.string.show_hidden_folders), preferences.showHiddenFolders, onToggleHiddenFolders, "toggle_hidden_folders")
                    if (hiddenFolders.isNotEmpty() && preferences.showHiddenFolders) {
                        hiddenFolders.forEach { hf ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.VisibilityOff, null, tint = tokens.textTertiary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(hf.name, style = MaterialTheme.typography.bodyMedium, color = tokens.textSecondary, modifier = Modifier.weight(1f))
                                TextButton(onClick = { onUnhideFolder(hf.id) }) {
                                    Text(stringResource(R.string.unhide_folder), color = tokens.iconTint)
                                }
                            }
                        }
                    }
                }
            }
            item(key = "view_mode") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.view_mode_title), style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary, modifier = Modifier.weight(1f))
                    FilterChip(
                        selected = !preferences.isGridView,
                        onClick = { onSetGridView(false) },
                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.ViewList, null, modifier = Modifier.size(16.dp)) },
                        label = { Text(stringResource(R.string.view_list)) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = tokens.iconContainerBg, selectedLabelColor = tokens.textPrimary)
                    )
                    Spacer(Modifier.width(8.dp))
                    FilterChip(
                        selected = preferences.isGridView,
                        onClick = { onSetGridView(true) },
                        leadingIcon = { Icon(Icons.Rounded.GridView, null, modifier = Modifier.size(16.dp)) },
                        label = { Text(stringResource(R.string.view_grid)) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = tokens.iconContainerBg, selectedLabelColor = tokens.textPrimary)
                    )
                }
            }
            item(key = "customize_player") {
                GlassContainer(
                    shape = RoundedCornerShape(16.dp),
                    onClick = { onDismiss(); onOpenCustomizePlayer() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SoftIconBox(Icons.Rounded.Tune, boxSize = 40.dp, iconSize = 20.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.customize_title), style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                            Text(stringResource(R.string.customize_player_subtitle), style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = tokens.textTertiary)
                    }
                }
            }
            item(key = "sp") { Spacer(Modifier.height(22.dp)) }
        }
    }
}

@Composable
private fun SheetSwitchItem(label: String, checked: Boolean, onChange: (Boolean) -> Unit, tag: String) {
    val tokens = LocalNxTheme.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onChange(!checked) }
            .padding(vertical = 6.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = tokens.textPrimary, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = tokens.iconTint
            )
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediaManagerSheet(
    folders: List<VideoFolder>,
    preferences: AppPreferences,
    onSetSortOrder: (SortOrder) -> Unit,
    onToggleVideoCounts: (Boolean) -> Unit,
    onToggleStorageBadges: (Boolean) -> Unit,
    onToggleVideoThumbnails: (Boolean) -> Unit,
    onOpenFolder: (VideoFolder) -> Unit = {},
    onDismiss: () -> Unit
) {
    val tokens = LocalNxTheme.current
    val internalFolders = folders.filter { it.storageType == StorageType.INTERNAL }
    val sdFolders = folders.filter { it.storageType == StorageType.SD_CARD }
    val internalBytes = internalFolders.sumOf { it.totalSizeBytes }
    val sdBytes = sdFolders.sumOf { it.totalSizeBytes }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = tokens.glassStrongSurface,
        contentColor = tokens.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(stringResource(R.string.tool_media_manager), style = MaterialTheme.typography.headlineSmall, color = tokens.textPrimary)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassContainer(shape = RoundedCornerShape(18.dp), modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        SoftIconBox(Icons.Rounded.Smartphone, boxSize = 36.dp, iconSize = 18.dp)
                        Spacer(Modifier.height(2.dp))
                        Text(stringResource(R.string.filter_internal), style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                        Text("${internalFolders.sumOf { it.videoCount }} · ${FormatUtils.formatFileSize(internalBytes)}", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                    }
                }
                GlassContainer(shape = RoundedCornerShape(18.dp), modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        SoftIconBox(Icons.Rounded.SdStorage, boxSize = 36.dp, iconSize = 18.dp)
                        Spacer(Modifier.height(2.dp))
                        Text(stringResource(R.string.filter_sd_card), style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                        Text("${sdFolders.sumOf { it.videoCount }} · ${FormatUtils.formatFileSize(sdBytes)}", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                    }
                }
            }
            if (folders.isNotEmpty()) {
                Text(stringResource(R.string.storage_folders), style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 200.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(items = folders, key = { it.id }) { folder ->
                        GlassContainer(
                            shape = RoundedCornerShape(14.dp),
                            onClick = { onOpenFolder(folder) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SoftIconBox(Icons.Rounded.FolderOpen, boxSize = 36.dp, iconSize = 18.dp, cornerRadius = 11.dp)
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = folder.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = tokens.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${folder.videoCount} · ${FormatUtils.formatFileSize(folder.totalSizeBytes)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = tokens.textSecondary,
                                        maxLines = 1
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = tokens.textTertiary
                                )
                            }
                        }
                    }
                }
            }
            Text(stringResource(R.string.sort_by), style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(
                    listOf(
                        SortOrder.NAME to R.string.sort_name,
                        SortOrder.DATE to R.string.sort_date,
                        SortOrder.SIZE to R.string.sort_size,
                        SortOrder.DURATION to R.string.sort_duration
                    )
                ) { (order, labelRes) ->
                    FilterChip(
                        selected = preferences.sortOrder == order,
                        onClick = { onSetSortOrder(order) },
                        label = { Text(stringResource(labelRes)) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = tokens.iconContainerBg, selectedLabelColor = tokens.textPrimary)
                    )
                }
            }
            SheetSwitchItem(stringResource(R.string.show_video_counts), preferences.showVideoCounts, onToggleVideoCounts, "mm_counts")
            SheetSwitchItem(stringResource(R.string.show_storage_badges), preferences.showStorageBadges, onToggleStorageBadges, "mm_badges")
            SheetSwitchItem(stringResource(R.string.show_video_thumbnails), preferences.showVideoThumbnails, onToggleVideoThumbnails, "mm_thumbs")
            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocalNetworkSheet(
    savedUrls: List<String>,
    onAddAndPlay: (String) -> Unit,
    onRemoveUrl: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalNxTheme.current
    var urlInput by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = tokens.glassStrongSurface,
        contentColor = tokens.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(stringResource(R.string.tool_local_network), style = MaterialTheme.typography.headlineSmall, color = tokens.textPrimary)
            OutlinedTextField(
                value = urlInput,
                onValueChange = { urlInput = it },
                placeholder = { Text(stringResource(R.string.network_url_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("network_url_input")
            )
            Button(
                onClick = {
                    val trimmed = urlInput.trim()
                    if (trimmed.isNotBlank()) {
                        onAddAndPlay(trimmed)
                        onDismiss()
                    }
                },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = tokens.iconTint, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.network_play), fontWeight = FontWeight.Bold)
            }
            if (savedUrls.isEmpty()) {
                Text(stringResource(R.string.network_empty), style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 200.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(savedUrls, key = { it }) { url ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(tokens.iconContainerBg.copy(alpha = 0.45f))
                                .clickable { onAddAndPlay(url); onDismiss() }
                                .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Lan, null, tint = tokens.iconTint, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(url, style = MaterialTheme.typography.bodySmall, color = tokens.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            IconButton(onClick = { onRemoveUrl(url) }) {
                                Icon(Icons.Rounded.Delete, stringResource(R.string.delete), tint = tokens.textTertiary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CloudDriveSheet(
    onOpenPickedUri: (Uri) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalNxTheme.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            onOpenPickedUri(uri)
            onDismiss()
        }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = tokens.glassStrongSurface,
        contentColor = tokens.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SoftIconBox(Icons.Rounded.Cloud, boxSize = 58.dp, iconSize = 28.dp, cornerRadius = 18.dp)
            Text(stringResource(R.string.tool_cloud_drive), style = MaterialTheme.typography.headlineSmall, color = tokens.textPrimary)
            Text(stringResource(R.string.cloud_desc), style = MaterialTheme.typography.bodyMedium, color = tokens.textSecondary)
            Button(
                onClick = { launcher.launch(arrayOf("video/*")) },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = tokens.iconTint, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Icon(Icons.Rounded.FolderOpen, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.cloud_open_button), fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecycleBinSheet(
    trashedVideos: List<VideoItem>,
    onRestore: (String) -> Unit,
    onPermanentDelete: (String) -> Unit = {},
    onPlayVideo: (VideoItem) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalNxTheme.current
    var deleteConfirmVideo by remember { mutableStateOf<VideoItem?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = tokens.glassStrongSurface,
        contentColor = tokens.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(stringResource(R.string.tool_recycle_bin), style = MaterialTheme.typography.headlineSmall, color = tokens.textPrimary)
            if (trashedVideos.isEmpty()) {
                Text(stringResource(R.string.recycle_empty), style = MaterialTheme.typography.bodyMedium, color = tokens.textSecondary, modifier = Modifier.padding(vertical = 20.dp))
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 320.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(trashedVideos, key = { it.uriString }) { video ->
                        GlassContainer(shape = RoundedCornerShape(16.dp), onClick = { onPlayVideo(video); onDismiss() }, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SoftIconBox(Icons.Rounded.Delete, boxSize = 38.dp, iconSize = 18.dp, iconTint = DangerColor, containerColor = DangerColor.copy(alpha = 0.14f))
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(video.title, style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(FormatUtils.formatFileSize(video.sizeBytes), style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                                }
                                IconButton(
                                    onClick = { onRestore(video.uriString) },
                                    modifier = Modifier.testTag("recycle_restore_${video.id}")
                                ) {
                                    Icon(Icons.Rounded.Restore, stringResource(R.string.restore), tint = tokens.iconTint, modifier = Modifier.size(20.dp))
                                }
                                IconButton(
                                    onClick = { deleteConfirmVideo = video },
                                    modifier = Modifier.testTag("recycle_perm_delete_${video.id}")
                                ) {
                                    Icon(Icons.Rounded.DeleteForever, stringResource(R.string.permanent_delete), tint = DangerColor, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    deleteConfirmVideo?.let { video ->
        AlertDialog(
            onDismissRequest = { deleteConfirmVideo = null },
            containerColor = tokens.glassStrongSurface,
            title = { Text(stringResource(R.string.permanent_delete), color = tokens.textPrimary) },
            text = {
                Text(
                    stringResource(R.string.permanent_delete_confirm, video.title),
                    color = tokens.textSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onPermanentDelete(video.uriString)
                    deleteConfirmVideo = null
                }) {
                    Text(stringResource(R.string.permanent_delete), color = DangerColor, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmVideo = null }) {
                    Text(stringResource(R.string.cancel), color = tokens.textSecondary)
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatusSaverSheet(
    onPlayUri: (Uri) -> Unit,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalNxTheme.current
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    var foundVideos by remember { mutableStateOf<List<Pair<Uri, String>>>(emptyList()) }
    var pickedTree by remember { mutableStateOf(false) }

    val treeLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { treeUri ->
        if (treeUri != null) {
            pickedTree = true
            scope.launch {
                val results = withContext(Dispatchers.IO) { queryVideosInTree(context, treeUri) }
                foundVideos = results
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = tokens.glassStrongSurface,
        contentColor = tokens.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(stringResource(R.string.menu_status_saver), style = MaterialTheme.typography.headlineSmall, color = tokens.textPrimary)
            Text(stringResource(R.string.status_desc), style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
            Button(
                onClick = { treeLauncher.launch(null) },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = tokens.iconTint, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Rounded.FolderOpen, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.status_pick_folder), fontWeight = FontWeight.Bold)
            }
            if (pickedTree && foundVideos.isEmpty()) {
                Text(stringResource(R.string.status_empty), style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
            } else if (foundVideos.isNotEmpty()) {
                LazyColumn(modifier = Modifier.heightIn(max = 260.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(foundVideos, key = { it.first.toString() }) { (uri, name) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(tokens.iconContainerBg.copy(alpha = 0.45f))
                                .clickable { onPlayUri(uri); onDismiss() }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null, tint = tokens.iconTint, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(name, style = MaterialTheme.typography.bodyMedium, color = tokens.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            TextButton(onClick = {
                                scope.launch {
                                    val saved = saveVideoCopyToMovies(context, uri, name)
                                    if (saved) onShowMessage(resources.getString(R.string.status_saved))
                                }
                            }) {
                                Icon(Icons.Rounded.Download, null, tint = tokens.iconTint, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.save_copy), color = tokens.iconTint)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LegalHelpSheet(onDismiss: () -> Unit) {
    val tokens = LocalNxTheme.current
    val context = LocalContext.current
    val linkErrorMsg = stringResource(R.string.could_not_open_link)

    fun openExternalLink(url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, linkErrorMsg, Toast.LENGTH_SHORT).show()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = tokens.glassStrongSurface,
        contentColor = tokens.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(stringResource(R.string.menu_legal_help), style = MaterialTheme.typography.headlineSmall, color = tokens.textPrimary)
            GlassContainer(shape = RoundedCornerShape(20.dp), accentBorder = true, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.about_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = tokens.textPrimary
                        )
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(tokens.iconContainerBg)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.app_version_label),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = tokens.iconTint
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.developer_credit),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.iconTint,
                        modifier = Modifier.testTag("developer_credit_text")
                    )
                    Text(
                        text = stringResource(R.string.legal_version),
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                }
            }
            SocialContactCard(
                icon = Icons.Rounded.AlternateEmail,
                iconTint = if (tokens.isLight) Color(0xFF0F1419) else Color.White,
                iconBg = if (tokens.isLight) Color(0xFF0F1419).copy(alpha = 0.08f) else Color.White.copy(alpha = 0.14f),
                label = stringResource(R.string.follow_on_x_label),
                onClick = { openExternalLink("https://x.com") },
                modifier = Modifier.testTag("legal_social_x_button")
            )
            SocialContactCard(
                icon = Icons.AutoMirrored.Rounded.Send,
                iconTint = Color(0xFF0088CC),
                iconBg = Color(0xFF0088CC).copy(alpha = 0.13f),
                label = stringResource(R.string.contact_telegram_label),
                onClick = { openExternalLink("https://t.me") },
                modifier = Modifier.testTag("legal_social_telegram_button")
            )
            GlassContainer(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.legal_privacy_body), style = MaterialTheme.typography.bodySmall, color = tokens.textPrimary)
                }
            }
            GlassContainer(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.tutorial_title), style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                    Text(stringResource(R.string.legal_gestures_body), style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                }
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
private fun SocialContactCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    iconBg: Color,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalNxTheme.current
    GlassContainer(
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = tokens.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = null,
                tint = tokens.textTertiary,
                modifier = Modifier.size(17.dp)
            )
        }
    }
}

private fun queryVideosInTree(context: Context, treeUri: Uri): List<Pair<Uri, String>> {
    val results = mutableListOf<Pair<Uri, String>>()
    runCatching {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(
            treeUri,
            DocumentsContract.getTreeDocumentId(treeUri)
        )
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE
        )
        context.contentResolver.query(childrenUri, projection, null, null, null)?.use { c ->
            while (c.moveToNext()) {
                val id = c.getString(0) ?: continue
                val name = c.getString(1) ?: "status.mp4"
                val mime = c.getString(2) ?: ""
                if (mime.startsWith("video/") || name.endsWith(".mp4", true) || name.endsWith(".mkv", true)) {
                    val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, id)
                    results.add(docUri to name)
                }
            }
        }
    }
    return results
}

private suspend fun saveVideoCopyToMovies(context: Context, sourceUri: Uri, fileName: String): Boolean =
    withContext(Dispatchers.IO) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/NX Player")
                }
                val destUri = context.contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return@runCatching false
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    context.contentResolver.openOutputStream(destUri)?.use { output ->
                        input.copyTo(output)
                    }
                }
                true
            } else {
                false
            }
        }.getOrDefault(false)
    }
