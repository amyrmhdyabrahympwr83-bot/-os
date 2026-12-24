package com.example.orion.model

import androidx.compose.runtime.Immutable

enum class OrionAppId(
    val id: String,
    val title: String,
    val shortTitle: String,
    val category: String,
    val latestVersion: String,
    val sizeMb: Float,
    val description: String,
    val isCoreSystem: Boolean = false
) {
    FILE_EXPLORER(
        id = "file_explorer",
        title = "ORION File Explorer",
        shortTitle = "Files",
        category = "System",
        latestVersion = "1.2.0",
        sizeMb = 4.2f,
        description = "Manage authorized workspace folders, SAF locations, favorites, previews, and storage metrics.",
        isCoreSystem = true
    ),
    BROWSER(
        id = "browser",
        title = "ORION Browser",
        shortTitle = "Browser",
        category = "Internet",
        latestVersion = "1.1.4",
        sizeMb = 6.8f,
        description = "Multi-tab WebView browser with bookmarks, history, download log, and full-screen viewing."
    ),
    NOTES(
        id = "notes",
        title = "ORION Notes",
        shortTitle = "Notes",
        category = "Productivity",
        latestVersion = "1.3.0",
        sizeMb = 2.9f,
        description = "Organize rich notes with checklists, tags, folders, color labels, search, and auto-save."
    ),
    TEXT_EDITOR(
        id = "text_editor",
        title = "ORION Text Editor",
        shortTitle = "Editor",
        category = "Productivity",
        latestVersion = "1.0.8",
        sizeMb = 2.1f,
        description = "Create, open, edit, and save plain-text or code files with line numbers and find/replace."
    ),
    CALCULATOR(
        id = "calculator",
        title = "ORION Calculator",
        shortTitle = "Calculator",
        category = "Utilities",
        latestVersion = "1.1.0",
        sizeMb = 1.4f,
        description = "Standard and scientific expression calculator with DEG/RAD support and saved history."
    ),
    PHOTOS(
        id = "photos",
        title = "ORION Photos",
        shortTitle = "Photos",
        category = "Media",
        latestVersion = "1.2.1",
        sizeMb = 3.5f,
        description = "Browse curated wallpapers and imported photos with zoom, rotation, and wallpaper assignment."
    ),
    MEDIA_PLAYER(
        id = "media_player",
        title = "ORION Media Player",
        shortTitle = "Media",
        category = "Media",
        latestVersion = "1.2.0",
        sizeMb = 5.6f,
        description = "Audio and video playback powered by Media3 ExoPlayer with playlists, queue, and speed controls."
    ),
    CALENDAR(
        id = "calendar",
        title = "ORION Calendar",
        shortTitle = "Calendar",
        category = "Productivity",
        latestVersion = "1.0.9",
        sizeMb = 2.6f,
        description = "Plan your schedule across Day, Week, and Month views with persistent local event storage."
    ),
    TERMINAL(
        id = "terminal",
        title = "ORION Terminal",
        shortTitle = "Terminal",
        category = "Utilities",
        latestVersion = "1.0.5",
        sizeMb = 1.8f,
        description = "Internal workspace command interpreter for authorized file operations and device diagnostics."
    ),
    TASK_MANAGER(
        id = "task_manager",
        title = "ORION Task Manager",
        shortTitle = "Tasks",
        category = "System",
        latestVersion = "1.1.2",
        sizeMb = 2.4f,
        description = "Monitor open desktop windows, live memory/battery telemetry, and switch performance modes.",
        isCoreSystem = true
    ),
    STORE(
        id = "store",
        title = "ORION Store",
        shortTitle = "Store",
        category = "System",
        latestVersion = "1.0.3",
        sizeMb = 3.0f,
        description = "Install, update, pin, or manage built-in ORION OS desktop modules safely with zero external APKs.",
        isCoreSystem = true
    ),
    SETTINGS(
        id = "settings",
        title = "ORION Settings",
        shortTitle = "Settings",
        category = "System",
        latestVersion = "1.4.0",
        sizeMb = 3.9f,
        description = "Configure all 19 desktop, display, taskbar, security, input, and hardware categories.",
        isCoreSystem = true
    );

    companion object {
        fun fromId(id: String): OrionAppId? = entries.firstOrNull { it.id == id }
    }
}

enum class ThemePreset(val id: String, val label: String) {
    MIDNIGHT("midnight", "Midnight Aurora"),
    DARK("dark", "Dark Graphite"),
    LIGHT("light", "Frosted Light"),
    DYNAMIC("dynamic", "Dynamic (Material You)"),
    CUSTOM("custom", "Custom Theme");

    companion object {
        fun fromId(id: String): ThemePreset = entries.firstOrNull { it.id == id } ?: MIDNIGHT
    }
}

enum class PerformanceProfile(val id: String, val label: String, val summary: String) {
    PERFORMANCE("performance", "Performance", "Smooth spring motion, layered shadows, full glass depth"),
    BALANCED("balanced", "Balanced", "Recommended for Redmi 14C — subtle glass & efficient multitasking"),
    BATTERY_SAVER("battery_saver", "Battery Saver", "Minimal animations, opaque surfaces, reduced telemetry polling");

    companion object {
        fun fromId(id: String): PerformanceProfile = entries.firstOrNull { it.id == id } ?: BALANCED
    }
}

enum class TaskbarAlignment(val id: String, val label: String) {
    LEFT("left", "Left"),
    CENTER("center", "Center"),
    RIGHT("right", "Right");

    companion object {
        fun fromId(id: String): TaskbarAlignment = entries.firstOrNull { it.id == id } ?: CENTER
    }
}

enum class TaskbarSize(val id: String, val label: String, val heightDp: Float) {
    COMPACT("compact", "Compact", 46f),
    STANDARD("standard", "Standard", 54f),
    LARGE("large", "Large", 62f);

    companion object {
        fun fromId(id: String): TaskbarSize = entries.firstOrNull { it.id == id } ?: STANDARD
    }
}

enum class OrientationPolicy(val id: String, val label: String) {
    LANDSCAPE_DEFAULT("landscape_default", "Landscape Default"),
    AUTO("auto", "Auto Rotate"),
    PORTRAIT("portrait", "Portrait");

    companion object {
        fun fromId(id: String): OrientationPolicy = entries.firstOrNull { it.id == id } ?: LANDSCAPE_DEFAULT
    }
}

enum class PointerStyle(val id: String, val label: String) {
    FLUENT_CYAN("fluent_cyan", "Cyan Fluent"),
    CLASSIC_WHITE("classic_white", "Crisp White"),
    PRECISION_RING("precision_ring", "Precision Ring");

    companion object {
        fun fromId(id: String): PointerStyle = entries.firstOrNull { it.id == id } ?: FLUENT_CYAN
    }
}

enum class WindowStateMode(val id: String) {
    NORMAL("normal"),
    MINIMIZED("minimized"),
    MAXIMIZED("maximized"),
    SNAPPED("snapped"),
    FULLSCREEN("fullscreen");

    companion object {
        fun fromId(id: String): WindowStateMode = entries.firstOrNull { it.id == id } ?: NORMAL
    }
}

enum class SnapZone(val id: String, val label: String) {
    NONE("none", "Freeform"),
    LEFT("left", "Left Half"),
    RIGHT("right", "Right Half"),
    TOP("top", "Top Half"),
    BOTTOM("bottom", "Bottom Half"),
    TOP_LEFT("top_left", "Top-Left Quarter"),
    TOP_RIGHT("top_right", "Top-Right Quarter"),
    BOTTOM_LEFT("bottom_left", "Bottom-Left Quarter"),
    BOTTOM_RIGHT("bottom_right", "Bottom-Right Quarter"),
    COL_1_3("col_1_3", "Left Column (1/3)"),
    COL_2_3("col_2_3", "Center Column (1/3)"),
    COL_3_3("col_3_3", "Right Column (1/3)");

    companion object {
        fun fromId(id: String): SnapZone = entries.firstOrNull { it.id == id } ?: NONE
    }
}

enum class WindowLayoutPreset(val label: String) {
    SPLIT_SCREEN("Split Screen"),
    THREE_COLUMN("Three Column"),
    FOUR_WINDOW("Four Window Grid"),
    CASCADE("Cascade Freeform")
}

enum class SettingsCategory(val id: String, val label: String) {
    SYSTEM("system", "System"),
    DISPLAY("display", "Display"),
    PERSONALIZATION("personalization", "Personalization"),
    DESKTOP("desktop", "Desktop"),
    TASKBAR("taskbar", "Taskbar"),
    APPLICATIONS("applications", "Applications"),
    STORAGE("storage", "Storage"),
    SOUND("sound", "Sound"),
    NOTIFICATIONS("notifications", "Notifications"),
    PRIVACY("privacy", "Privacy"),
    SECURITY("security", "Security"),
    ACCOUNTS("accounts", "Accounts"),
    ACCESSIBILITY("accessibility", "Accessibility"),
    BATTERY("battery", "Battery"),
    LANGUAGE("language", "Language"),
    KEYBOARD("keyboard", "Keyboard"),
    MOUSE("mouse", "Mouse"),
    EXTERNAL_DISPLAYS("external_displays", "External Displays"),
    ABOUT("about", "About ORION OS")
}

@Immutable
data class ManagedWindow(
    val instanceId: String,
    val desktopId: Long,
    val appId: OrionAppId,
    val title: String,
    val xDp: Float,
    val yDp: Float,
    val widthDp: Float,
    val heightDp: Float,
    val restoreXDp: Float = xDp,
    val restoreYDp: Float = yDp,
    val restoreWidthDp: Float = widthDp,
    val restoreHeightDp: Float = heightDp,
    val zIndex: Int,
    val stateMode: WindowStateMode = WindowStateMode.NORMAL,
    val snapZone: SnapZone = SnapZone.NONE,
    val payloadRef: String? = null
)

@Immutable
data class OrionSettingsState(
    val themePreset: ThemePreset = ThemePreset.MIDNIGHT,
    val customAccentArgb: Long = 0xFF3B82F6,
    val customSecondaryArgb: Long = 0xFF22D3EE,
    val glassOpacity: Float = 0.78f,
    val cornerRadiusDp: Float = 16f,
    val windowBorderEnabled: Boolean = true,
    val performanceProfile: PerformanceProfile = PerformanceProfile.BALANCED,
    val reduceMotion: Boolean = false,
    val enableGlassTint: Boolean = true,
    val taskbarAlignment: TaskbarAlignment = TaskbarAlignment.CENTER,
    val taskbarSize: TaskbarSize = TaskbarSize.STANDARD,
    val taskbarOpacity: Float = 0.80f,
    val taskbarAutoHide: Boolean = false,
    val showDesktopWidgets: Boolean = true,
    val showDesktopIcons: Boolean = true,
    val iconScale: Float = 1.0f,
    val desktopGridSnap: Boolean = true,
    val orientationPolicy: OrientationPolicy = OrientationPolicy.LANDSCAPE_DEFAULT,
    val lockOnLaunch: Boolean = true,
    val pointerStyle: PointerStyle = PointerStyle.FLUENT_CYAN,
    val pointerScale: Float = 1.0f,
    val enableMouseHoverFx: Boolean = true,
    val highContrastBorders: Boolean = false,
    val fontScaleMultiplier: Float = 1.0f,
    val languageCode: String = "en",
    val notificationsEnabled: Boolean = true,
    val showNotificationPreviews: Boolean = true,
    val systemNotifListenerOptIn: Boolean = false,
    val dndEnabled: Boolean = false,
    val telemetryPollingEnabled: Boolean = true,
    val appBrightness: Float = 1.0f,
    val soundEffectsEnabled: Boolean = true,
    val activeDesktopId: Long = 1L,
    val activeProfileId: Long = 1L
)

@Immutable
data class SystemTelemetry(
    val ramUsedMb: Long = 0L,
    val ramTotalMb: Long = 0L,
    val isLowRamDevice: Boolean = false,
    val jvmUsedMb: Long = 0L,
    val jvmMaxMb: Long = 0L,
    val storageUsedGb: Float = 0f,
    val storageTotalGb: Float = 0f,
    val batteryPercent: Int = 100,
    val isCharging: Boolean = false,
    val batteryTempC: Float = 0f,
    val batteryVoltageMv: Int = 0,
    val cpuCores: Int = 1,
    val cpuMaxFreqMhz: Int = 0,
    val displayWidthPx: Int = 0,
    val displayHeightPx: Int = 0,
    val displayRefreshHz: Float = 60f,
    val networkLabel: String = "Offline",
    val isWifiConnected: Boolean = false,
    val isNetworkConnected: Boolean = false,
    val mediaVolume: Int = 0,
    val mediaMaxVolume: Int = 15,
    val androidVersion: String = "",
    val sdkInt: Int = 0,
    val deviceManufacturer: String = "",
    val deviceModel: String = "",
    val hardwareAbi: String = "",
    val ramHistory: List<Float> = emptyList()
)

@Immutable
data class ExternalDisplayInfo(
    val displayId: Int,
    val name: String,
    val widthPx: Int,
    val heightPx: Int,
    val refreshHz: Float,
    val isPresentationSupported: Boolean
)

@Immutable
data class ContextMenuEntry(
    val id: String,
    val label: String,
    val isDestructive: Boolean = false,
    val isDividerBefore: Boolean = false,
    val onSelect: () -> Unit
)

@Immutable
data class DesktopContextMenuState(
    val xDp: Float,
    val yDp: Float,
    val title: String? = null,
    val items: List<ContextMenuEntry>
)

@Immutable
data class WallpaperPreset(
    val key: String,
    val title: String,
    val subtitle: String
)

val CuratedWallpapers = listOf(
    WallpaperPreset("aurora", "Glass Aurora", "Deep navy translucent waves"),
    WallpaperPreset("midnight", "Midnight Strata", "Architectural graphite fins"),
    WallpaperPreset("cyan", "Cyan Horizon", "Luminous ocean arc glow"),
    WallpaperPreset("light", "Frosted Studio", "Airy pearl-white glass petals")
)
