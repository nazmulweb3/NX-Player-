package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.DashboardCustomize
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeviceHub
import androidx.compose.material.icons.outlined.FolderSpecial
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PictureInPictureAlt
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AppPreferences
import com.example.ui.theme.GlassContainer
import com.example.ui.theme.LocalNxTheme

@Composable
fun SettingsScreen(
    preferences: AppPreferences,
    onOpenFileTransfer: () -> Unit,
    onOpenPrivateFolder: () -> Unit,
    onOpenPlaylists: () -> Unit,
    onOpenMediaManager: () -> Unit,
    onOpenLocalNetwork: () -> Unit,
    onOpenMusicPlayer: () -> Unit,
    onOpenCloudDrive: () -> Unit,
    onOpenRecycleBin: () -> Unit,
    onOpenStatusSaver: () -> Unit,
    onOpenAppTheme: () -> Unit,
    onOpenCustomizePlayer: () -> Unit = {},
    onOpenFolderIconStyle: () -> Unit = {},
    onOpenGeneralSettings: () -> Unit,
    onTogglePopupPlay: (Boolean) -> Unit,
    onOpenLegalHelp: () -> Unit,
    bottomPaddingDp: Int = 120
) {
    val tokens = LocalNxTheme.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .testTag("settings_list"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 10.dp,
            bottom = maxOf(bottomPaddingDp, 100).dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "header") {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.ExtraBold,
                color = tokens.textPrimary,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
            )
        }

        // Compact Top 3-Column Frosted Glass Tools Card
        item(key = "tools_grid") {
            GlassContainer(
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        ToolGridCell(Icons.Outlined.SwapHoriz, stringResource(R.string.tool_file_transfer), onOpenFileTransfer, Modifier.weight(1f).testTag("tool_file_transfer"))
                        ToolGridCell(Icons.Outlined.Lock, stringResource(R.string.tool_private_folder), onOpenPrivateFolder, Modifier.weight(1f).testTag("tool_private_folder"))
                        ToolGridCell(Icons.AutoMirrored.Outlined.PlaylistPlay, stringResource(R.string.tool_playlists), onOpenPlaylists, Modifier.weight(1f).testTag("tool_playlists"))
                    }
                    Row(modifier = Modifier.fillMaxWidth()) {
                        ToolGridCell(Icons.Outlined.CreateNewFolder, stringResource(R.string.tool_media_manager), onOpenMediaManager, Modifier.weight(1f).testTag("tool_media_manager"))
                        ToolGridCell(Icons.Outlined.DeviceHub, stringResource(R.string.tool_local_network), onOpenLocalNetwork, Modifier.weight(1f).testTag("tool_local_network"))
                        ToolGridCell(Icons.Outlined.MusicNote, stringResource(R.string.tool_music_player), onOpenMusicPlayer, Modifier.weight(1f).testTag("tool_music_player"))
                    }
                    Row(modifier = Modifier.fillMaxWidth()) {
                        ToolGridCell(Icons.Outlined.Cloud, stringResource(R.string.tool_cloud_drive), onOpenCloudDrive, Modifier.weight(1f).testTag("tool_cloud_drive"))
                        ToolGridCell(Icons.Outlined.DeleteOutline, stringResource(R.string.tool_recycle_bin), onOpenRecycleBin, Modifier.weight(1f).testTag("tool_recycle_bin"))
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        // Bottom Frosted Glass Menu Card
        item(key = "menu_card") {
            GlassContainer(
                shape = RoundedCornerShape(26.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    MenuActionRow(
                        icon = Icons.Outlined.Image,
                        title = stringResource(R.string.menu_status_saver),
                        onClick = onOpenStatusSaver,
                        testTag = "menu_status_saver"
                    )
                    GlassMenuDivider()
                    MenuActionRow(
                        icon = Icons.Outlined.Palette,
                        title = stringResource(R.string.theme_preset_title),
                        trailingValue = themePresetLabel(preferences.themePreset),
                        onClick = onOpenAppTheme,
                        testTag = "menu_app_theme"
                    )
                    GlassMenuDivider()
                    MenuActionRow(
                        icon = Icons.Outlined.FolderSpecial,
                        title = stringResource(R.string.folder_icon_style_title),
                        trailingValue = if (preferences.applyFolderIconToAll) preferences.folderIconTheme.label else null,
                        onClick = onOpenFolderIconStyle,
                        testTag = "menu_folder_icon_style"
                    )
                    GlassMenuDivider()
                    MenuActionRow(
                        icon = Icons.Outlined.DashboardCustomize,
                        title = stringResource(R.string.menu_customize_player_layout),
                        onClick = onOpenCustomizePlayer,
                        testTag = "menu_customize_player_layout"
                    )
                    GlassMenuDivider()
                    MenuActionRow(
                        icon = Icons.Outlined.WbSunny,
                        title = stringResource(R.string.menu_general_settings),
                        onClick = onOpenGeneralSettings,
                        testTag = "menu_general_settings"
                    )
                    GlassMenuDivider()
                    MenuSwitchRow(
                        icon = Icons.Outlined.PictureInPictureAlt,
                        title = stringResource(R.string.menu_popup_play),
                        checked = preferences.popupPlayEnabled,
                        onCheckedChange = onTogglePopupPlay,
                        testTag = "menu_popup_play"
                    )
                    GlassMenuDivider()
                    MenuActionRow(
                        icon = Icons.AutoMirrored.Outlined.HelpOutline,
                        title = stringResource(R.string.menu_legal_help),
                        subtitle = stringResource(R.string.menu_legal_help_desc),
                        onClick = onOpenLegalHelp,
                        testTag = "menu_legal_help"
                    )
                }
            }
        }
    }
}

@Composable
private fun GlowingAquaIconBox(
    icon: ImageVector,
    boxSize: Dp,
    iconSize: Dp,
    cornerRadius: Dp
) {
    val tokens = LocalNxTheme.current
    val shape = RoundedCornerShape(cornerRadius)
    val bgBrush = if (tokens.isLight) {
        Brush.linearGradient(
            listOf(Color(0xFFE6FAFF).copy(alpha = 0.94f), Color(0xFFD6F1FE).copy(alpha = 0.88f))
        )
    } else {
        Brush.linearGradient(listOf(tokens.iconContainerBg, tokens.iconContainerBg))
    }
    val borderColor = if (tokens.isLight) Color(0xFF9BDFF9) else tokens.iconTint.copy(alpha = 0.38f)
    val glyphTint = if (tokens.isLight) Color(0xFF0284C7) else tokens.iconTint

    Box(
        modifier = Modifier
            .size(boxSize)
            .then(
                if (tokens.isLight) {
                    Modifier.shadow(
                        elevation = 8.dp,
                        shape = shape,
                        ambientColor = Color(0xFF38BDF8).copy(alpha = 0.32f),
                        spotColor = Color(0xFF38BDF8).copy(alpha = 0.32f)
                    )
                } else Modifier
            )
            .clip(shape)
            .background(bgBrush, shape)
            .border(1.1.dp, borderColor, shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = glyphTint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
private fun ToolGridCell(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalNxTheme.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        GlowingAquaIconBox(
            icon = icon,
            boxSize = 40.dp,
            iconSize = 20.dp,
            cornerRadius = 12.dp
        )
        Text(
            text = label,
            fontSize = 11.sp,
            lineHeight = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = tokens.textPrimary,
            maxLines = 1,
            textAlign = TextAlign.Center,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MenuActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    trailingValue: String? = null,
    onClick: () -> Unit,
    testTag: String
) {
    val tokens = LocalNxTheme.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        GlowingAquaIconBox(icon = icon, boxSize = 44.dp, iconSize = 22.dp, cornerRadius = 13.dp)
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = tokens.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (trailingValue != null) {
            Spacer(Modifier.width(8.dp))
            Text(
                text = trailingValue,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = tokens.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.width(4.dp))
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = tokens.textSecondary
        )
    }
}

@Composable
private fun MenuSwitchRow(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val tokens = LocalNxTheme.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 18.dp, vertical = 13.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        GlowingAquaIconBox(icon = icon, boxSize = 44.dp, iconSize = 22.dp, cornerRadius = 13.dp)
        Spacer(Modifier.width(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = tokens.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = if (tokens.isLight) Color(0xFF0284C7) else tokens.iconTint,
                uncheckedThumbColor = if (tokens.isLight) Color(0xFF526681) else tokens.textSecondary,
                uncheckedTrackColor = if (tokens.isLight) Color(0xFFDCE8F4) else tokens.glassStrongSurface,
                uncheckedBorderColor = if (tokens.isLight) Color.White.copy(alpha = 0.9f) else tokens.glassBorder
            )
        )
    }
}

@Composable
private fun GlassMenuDivider() {
    val tokens = LocalNxTheme.current
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 18.dp),
        thickness = 0.85.dp,
        color = if (tokens.isLight) Color.White.copy(alpha = 0.72f)
        else tokens.glassBorder.copy(alpha = 0.45f)
    )
}
