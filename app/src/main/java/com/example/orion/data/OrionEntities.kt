package com.example.orion.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "virtual_desktops")
data class VirtualDesktopEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val wallpaperKey: String = "aurora",
    val wallpaperUri: String? = null,
    val sortOrder: Int = 0
)

@Entity(tableName = "desktop_shortcuts")
data class DesktopShortcutEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val desktopId: Long,
    val label: String,
    val targetType: String, // "app", "folder", "file"
    val targetRef: String,  // appId or file path
    val folderParentId: Long? = null,
    val gridX: Float = 0f,
    val gridY: Float = 0f
)

@Entity(tableName = "window_snapshots")
data class WindowSnapshotEntity(
    @PrimaryKey val instanceId: String,
    val desktopId: Long,
    val appId: String,
    val title: String,
    val xDp: Float,
    val yDp: Float,
    val widthDp: Float,
    val heightDp: Float,
    val restoreXDp: Float,
    val restoreYDp: Float,
    val restoreWidthDp: Float,
    val restoreHeightDp: Float,
    val zIndex: Int,
    val stateMode: String,
    val snapZone: String,
    val payloadRef: String? = null
)

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val content: String,
    val folder: String = "General",
    val colorTag: String = "blue",
    val isPinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "calendar_events")
data class CalendarEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val description: String = "",
    val startMillis: Long,
    val endMillis: Long,
    val allDay: Boolean = false,
    val colorTag: String = "blue",
    val location: String = ""
)

@Entity(tableName = "browser_bookmarks")
data class BrowserBookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val url: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "browser_history")
data class BrowserHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val url: String,
    val visitedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "browser_downloads")
data class BrowserDownloadEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val fileName: String,
    val url: String,
    val mimeType: String,
    val status: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "calc_history")
data class CalcHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val expression: String,
    val result: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "media_playlist_items")
data class MediaPlaylistItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val playlistName: String = "My Playlist",
    val title: String,
    val uri: String,
    val mimeType: String = "audio/*",
    val isVideo: Boolean = false,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "file_meta")
data class FileMetaEntity(
    @PrimaryKey val pathOrUri: String,
    val displayName: String,
    val isFavorite: Boolean = false,
    val isSafUri: Boolean = false,
    val isDirectory: Boolean = false,
    val lastOpenedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val appId: String,
    val title: String,
    val message: String,
    val category: String = "System",
    val timestamp: Long = System.currentTimeMillis(),
    val isRead: Boolean = false,
    val source: String = "internal"
)

@Entity(tableName = "user_profiles")
data class UserProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val displayName: String,
    val avatarKey: String = "aurora",
    val avatarUri: String? = null,
    val pinSalt: String? = null,
    val pinHash: String? = null,
    val lastActiveAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "store_modules")
data class StoreModuleEntity(
    @PrimaryKey val appId: String,
    val isInstalled: Boolean = true,
    val installedVersion: String,
    val isPinnedTaskbar: Boolean = false,
    val isPinnedStart: Boolean = true
)

@Entity(tableName = "shortcut_bindings")
data class ShortcutBindingEntity(
    @PrimaryKey val actionId: String,
    val label: String,
    val comboKey: String,
    val isEnabled: Boolean = true
)
