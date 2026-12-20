package com.example.model

import androidx.compose.runtime.Immutable

enum class StorageType {
    INTERNAL,
    SD_CARD
}

enum class StorageFilter {
    ALL,
    INTERNAL,
    SD_CARD
}

enum class AppThemePreset(val id: String, val isGlass: Boolean, val isLight: Boolean = false) {
    CRYSTAL_LIGHT_GLASS("crystal_light", true, true),
    CYAN_FROST_GLASS("cyan_frost", true),
    MIDNIGHT_AURORA_GLASS("midnight_aurora", true),
    EMERALD_OCEAN_GLASS("emerald_ocean", true),
    SUNSET_PURPLE_GLASS("sunset_purple", true),
    PURE_AMOLED_BLACK("amoled_black", false),
    CLASSIC_DARK("classic_dark", false);

    companion object {
        fun fromId(id: String?): AppThemePreset =
            entries.firstOrNull { it.id == id } ?: CRYSTAL_LIGHT_GLASS
    }
}

enum class AccentColorOption(val id: String, val argb: Long, val label: String) {
    CYAN("cyan", 0xFF00E5FF, "Cyan"),
    AURORA_BLUE("aurora_blue", 0xFF4C8DFF, "Azure"),
    EMERALD("emerald", 0xFF10E5A8, "Emerald"),
    VIOLET("violet", 0xFFB388FF, "Violet"),
    CORAL("coral", 0xFFFF6B8B, "Coral"),
    AMBER("amber", 0xFFFFC857, "Amber");

    companion object {
        fun fromId(id: String?): AccentColorOption =
            entries.firstOrNull { it.id == id } ?: AURORA_BLUE
    }
}

enum class AppLanguage(val code: String, val nativeName: String, val isRtl: Boolean = false) {
    ENGLISH("en", "English", false),
    BANGLA("bn", "বাংলা", false),
    CHINESE("zh", "中文", false),
    JAPANESE("ja", "日本語", false),
    ARABIC("ar", "العربية", true),
    HINDI("hi", "हिन्दी", false),
    RUSSIAN("ru", "Русский", false);

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: ENGLISH
    }
}

enum class PlayerLayoutSize(val id: String) {
    COMPACT("compact"),
    MEDIUM("medium"),
    MINIMAL("minimal");

    companion object {
        fun fromId(id: String?): PlayerLayoutSize =
            entries.firstOrNull { it.id == id } ?: COMPACT
    }
}

enum class AutoHideDelay(val id: String, val millis: Long?) {
    THREE_SEC("3s", 3000L),
    FIVE_SEC("5s", 5000L),
    NEVER("never", null);

    companion object {
        fun fromId(id: String?): AutoHideDelay =
            entries.firstOrNull { it.id == id } ?: FIVE_SEC
    }
}

enum class AspectRatioMode(val id: String) {
    FIT("fit"),
    FILL("fill"),
    ZOOM("zoom"),
    ORIGINAL_100("100"),
    RATIO_16_9("16_9"),
    RATIO_4_3("4_3");

    fun next(): AspectRatioMode {
        val list = listOf(FIT, FILL, ZOOM, ORIGINAL_100)
        val idx = list.indexOf(this)
        return if (idx >= 0) list[(idx + 1) % list.size] else FIT
    }
}

enum class SortOrder(val id: String) {
    NAME("name"),
    DATE("date"),
    SIZE("size"),
    DURATION("duration");

    companion object {
        fun fromId(id: String?): SortOrder =
            entries.firstOrNull { it.id == id } ?: NAME
    }
}

enum class FolderCardSize(val id: String) {
    COMPACT("compact"),
    MEDIUM("medium"),
    LARGE("large");

    companion object {
        fun fromId(id: String?): FolderCardSize =
            entries.firstOrNull { it.id == id } ?: COMPACT
    }
}

enum class FolderIconTheme(
    val id: String,
    val isGlass: Boolean,
    val containerHex: Long,
    val borderHex: Long,
    val tintHex: Long,
    val label: String
) {
    // Glassmorphism Presets
    CYAN_GLASS("cyan_glass", true, 0xFFD6F4FC, 0xFF7DD3FC, 0xFF0284C7, "Cyan Glass"),
    AURORA_PURPLE_GLASS("aurora_purple_glass", true, 0xFFEDE4FA, 0xFFC4B5FD, 0xFF7C3AED, "Aurora Purple"),
    EMERALD_GLASS("emerald_glass", true, 0xFFD8F5EA, 0xFF6EE7B7, 0xFF059669, "Emerald Glass"),
    ROSE_GLASS("rose_glass", true, 0xFFFCE4EC, 0xFFF9A8D4, 0xFFE11D48, "Rose Glass"),
    AMBER_GLASS("amber_glass", true, 0xFFFEF3C7, 0xFFFCD34D, 0xFFD97706, "Amber Glass"),

    // Normal Solid Color Presets
    CLASSIC_BLUE("classic_blue", false, 0xFF2563EB, 0xFF3B82F6, 0xFFFFFFFF, "Classic Blue"),
    OCEAN_TEAL("ocean_teal", false, 0xFF0D9488, 0xFF14B8A6, 0xFFFFFFFF, "Ocean Teal"),
    SUNSET_ORANGE("sunset_orange", false, 0xFFEA580C, 0xFFF97316, 0xFFFFFFFF, "Sunset Orange"),
    FOREST_GREEN("forest_green", false, 0xFF16A34A, 0xFF22C55E, 0xFFFFFFFF, "Forest Green"),
    ROYAL_INDIGO("royal_indigo", false, 0xFF4F46E5, 0xFF6366F1, 0xFFFFFFFF, "Royal Indigo"),
    CHARCOAL("charcoal", false, 0xFF334155, 0xFF475569, 0xFFFFFFFF, "Charcoal");

    companion object {
        val glassPresets: List<FolderIconTheme> = entries.filter { it.isGlass }
        val solidPresets: List<FolderIconTheme> = entries.filter { !it.isGlass }
        fun fromId(id: String?): FolderIconTheme =
            entries.firstOrNull { it.id == id } ?: CYAN_GLASS
    }
}

enum class FolderIconShape(val id: String, val label: String) {
    CLASSIC("classic", "Classic"),
    ROUNDED_MEDIA("rounded_media", "Media"),
    MINIMALIST("minimalist", "Minimal");

    companion object {
        fun fromId(id: String?): FolderIconShape =
            entries.firstOrNull { it.id == id } ?: CLASSIC
    }
}

@Immutable
data class FolderIconConfig(
    val theme: FolderIconTheme = FolderIconTheme.CYAN_GLASS,
    val shape: FolderIconShape = FolderIconShape.CLASSIC
)

enum class EqPreset(val id: String, val bandFactors: List<Float>) {
    NORMAL("normal", listOf(0f, 0f, 0f, 0f, 0f)),
    BASS("bass", listOf(0.8f, 0.5f, 0f, 0.1f, 0.2f)),
    CINEMA("cinema", listOf(0.55f, 0.15f, -0.1f, 0.45f, 0.6f)),
    VOCAL("vocal", listOf(-0.25f, 0.15f, 0.65f, 0.5f, 0.1f)),
    NIGHT("night", listOf(-0.4f, 0.2f, 0.5f, 0.25f, -0.35f)),
    CLEAR("clear", listOf(0.1f, 0f, 0.25f, 0.55f, 0.7f));

    companion object {
        fun fromId(id: String?): EqPreset =
            entries.firstOrNull { it.id == id } ?: NORMAL
    }
}

enum class QuickActionId(val id: String) {
    NIGHT_MODE("night_mode"),
    CUSTOMISE("customise"),
    SHUFFLE("shuffle"),
    MUTE("mute"),
    SLEEP_TIMER("sleep_timer"),
    AB_REPEAT("ab_repeat"),
    AUDIO_EFFECT("audio_effect"),
    EQUALIZER("equalizer"),
    SPEED("speed"),
    SCREENSHOT("screenshot"),
    BG_PLAY("bg_play"),
    ROTATION("rotation"),
    LOOP("loop");

    companion object {
        val defaultOrder: List<QuickActionId> = entries.toList()
        fun fromId(id: String): QuickActionId? = entries.firstOrNull { it.id == id }
    }
}

enum class DecoderMode(val id: String) {
    HW("HW"),
    HW_PLUS("HW+"),
    SW("SW");

    fun next(): DecoderMode = when (this) {
        HW -> HW_PLUS
        HW_PLUS -> SW
        SW -> HW
    }

    companion object {
        fun fromId(id: String?): DecoderMode =
            entries.firstOrNull { it.id == id } ?: HW
    }
}

@Immutable
data class VideoItem(
    val id: Long,
    val uriString: String,
    val title: String,
    val displayName: String,
    val folderId: String,
    val folderName: String,
    val path: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val width: Int,
    val height: Int,
    val dateAddedSec: Long,
    val mimeType: String,
    val storageType: StorageType
) {
    val resolutionLabel: String
        get() = when {
            width >= 3840 || height >= 2160 -> "4K"
            width >= 1920 || height >= 1080 -> "1080p"
            width >= 1280 || height >= 720 -> "720p"
            width > 0 && height > 0 -> "${height}p"
            else -> ""
        }
}

@Immutable
data class VideoFolder(
    val id: String,
    val name: String,
    val path: String,
    val storageType: StorageType,
    val videos: List<VideoItem>
) {
    val videoCount: Int get() = videos.size
    val totalSizeBytes: Long get() = videos.sumOf { it.sizeBytes }
    val latestDateSec: Long get() = videos.maxOfOrNull { it.dateAddedSec } ?: 0L
}

@Immutable
data class Playlist(
    val id: String,
    val name: String,
    val videoUris: List<String>,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Immutable
data class TrackOption(
    val groupIndex: Int,
    val trackIndex: Int,
    val label: String,
    val language: String,
    val isSelected: Boolean
)

@Immutable
data class AppPreferences(
    val themePreset: AppThemePreset = AppThemePreset.CRYSTAL_LIGHT_GLASS,
    val accentColor: AccentColorOption = AccentColorOption.AURORA_BLUE,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val showVideoCounts: Boolean = true,
    val showFolderSize: Boolean = true,
    val showFolderDate: Boolean = true,
    val showStorageBadges: Boolean = true,
    val showVideoThumbnails: Boolean = true,
    val showHiddenFolders: Boolean = false,
    val isGridView: Boolean = false,
    val folderCardSize: FolderCardSize = FolderCardSize.COMPACT,
    val folderIconTheme: FolderIconTheme = FolderIconTheme.CYAN_GLASS,
    val folderIconShape: FolderIconShape = FolderIconShape.CLASSIC,
    val applyFolderIconToAll: Boolean = false,
    val customFolderIcons: Map<String, FolderIconConfig> = emptyMap(),
    val sortOrder: SortOrder = SortOrder.NAME,
    val hiddenFolderIds: Set<String> = emptySet(),
    val popupPlayEnabled: Boolean = true,
    val recycleBinUris: Set<String> = emptySet(),
    val permanentlyDeletedUris: Set<String> = emptySet(),
    val folderAliases: Map<String, String> = emptyMap(),
    val videoAliases: Map<String, String> = emptyMap(),
    val localNetworkUrls: List<String> = emptyList(),
    // Player layout customization
    val layoutSize: PlayerLayoutSize = PlayerLayoutSize.COMPACT,
    val quickActionOrder: List<QuickActionId> = QuickActionId.defaultOrder,
    val hiddenQuickActions: Set<QuickActionId> = emptySet(),
    val showSkipButtons: Boolean = true,
    val showAudioOnlyButton: Boolean = true,
    val showLockShortcut: Boolean = true,
    val showShortcutsBar: Boolean = true,
    val autoHideDelay: AutoHideDelay = AutoHideDelay.FIVE_SEC,
    // Player defaults & audio
    val playbackSpeed: Float = 1.0f,
    val loopEnabled: Boolean = false,
    val shuffleEnabled: Boolean = false,
    val nightModeEnabled: Boolean = false,
    val nightModeIntensity: Float = 0.45f,
    val bgPlayEnabled: Boolean = true,
    val decoderMode: DecoderMode = DecoderMode.HW,
    val eqEnabled: Boolean = false,
    val eqPreset: EqPreset = EqPreset.NORMAL,
    val eqBands: List<Float> = listOf(0f, 0f, 0f, 0f, 0f),
    val bassBoostStrength: Int = 0, // 0..1000
    val loudnessGainMb: Int = 0,    // 0..1500
    val virtualizerStrength: Int = 0, // 0..1000
    // Private Folder
    val privatePinHash: String? = null,
    val privateFolderIds: Set<String> = emptySet(),
    val privateVideoUris: Set<String> = emptySet(),
    // Favorites, bookmarks, playlists & resume positions
    val favoriteVideoUris: Set<String> = emptySet(),
    val bookmarks: Map<String, List<Long>> = emptyMap(),
    val playlists: List<Playlist> = emptyList(),
    val resumePositions: Map<String, Long> = emptyMap()
)

sealed class AppDestination {
    data object Home : AppDestination()
    data object Settings : AppDestination()
    data class FolderVideos(val folderId: String) : AppDestination()
    data class Player(
        val initialUri: String,
        val queueUris: List<String>,
        val startInAudioOnly: Boolean = false,
        val isFromPrivate: Boolean = false
    ) : AppDestination()
    data object Playlists : AppDestination()
    data object PrivateFolder : AppDestination()
    data object MusicPlayer : AppDestination()
    data object Transfer : AppDestination()
}
