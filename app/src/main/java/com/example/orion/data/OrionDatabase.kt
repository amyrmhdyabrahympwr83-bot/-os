package com.example.orion.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.orion.model.OrionAppId
import java.util.Calendar

@Database(
    entities = [
        VirtualDesktopEntity::class,
        DesktopShortcutEntity::class,
        WindowSnapshotEntity::class,
        NoteEntity::class,
        CalendarEventEntity::class,
        BrowserBookmarkEntity::class,
        BrowserHistoryEntity::class,
        BrowserDownloadEntity::class,
        CalcHistoryEntity::class,
        MediaPlaylistItemEntity::class,
        FileMetaEntity::class,
        NotificationEntity::class,
        UserProfileEntity::class,
        StoreModuleEntity::class,
        ShortcutBindingEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class OrionDatabase : RoomDatabase() {
    abstract fun orionDao(): OrionDao

    companion object {
        @Volatile
        private var INSTANCE: OrionDatabase? = null

        fun getInstance(context: Context): OrionDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    OrionDatabase::class.java,
                    "orion_os_12.db"
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }

        suspend fun seedDefaultsIfEmpty(dao: OrionDao) {
            if (dao.countDesktops() == 0) {
                val personalId = dao.insertDesktop(
                    VirtualDesktopEntity(
                        name = "Personal",
                        wallpaperKey = "aurora",
                        sortOrder = 0
                    )
                )
                val workId = dao.insertDesktop(
                    VirtualDesktopEntity(
                        name = "Work",
                        wallpaperKey = "midnight",
                        sortOrder = 1
                    )
                )
                val gamingId = dao.insertDesktop(
                    VirtualDesktopEntity(
                        name = "Gaming",
                        wallpaperKey = "cyan",
                        sortOrder = 2
                    )
                )

                val personalShortcuts = listOf(
                    OrionAppId.FILE_EXPLORER to (0f to 0f),
                    OrionAppId.BROWSER to (0f to 1f),
                    OrionAppId.NOTES to (0f to 2f),
                    OrionAppId.PHOTOS to (0f to 3f),
                    OrionAppId.MEDIA_PLAYER to (1f to 0f),
                    OrionAppId.CALCULATOR to (1f to 1f),
                    OrionAppId.TERMINAL to (1f to 2f),
                    OrionAppId.SETTINGS to (1f to 3f)
                )
                personalShortcuts.forEach { (app, pos) ->
                    dao.insertShortcut(
                        DesktopShortcutEntity(
                            desktopId = personalId,
                            label = app.shortTitle,
                            targetType = "app",
                            targetRef = app.id,
                            gridX = pos.first,
                            gridY = pos.second
                        )
                    )
                }

                listOf(
                    OrionAppId.FILE_EXPLORER,
                    OrionAppId.TEXT_EDITOR,
                    OrionAppId.NOTES,
                    OrionAppId.CALENDAR,
                    OrionAppId.BROWSER,
                    OrionAppId.TASK_MANAGER
                ).forEachIndexed { idx, app ->
                    dao.insertShortcut(
                        DesktopShortcutEntity(
                            desktopId = workId,
                            label = app.shortTitle,
                            targetType = "app",
                            targetRef = app.id,
                            gridX = (idx / 4).toFloat(),
                            gridY = (idx % 4).toFloat()
                        )
                    )
                }

                listOf(
                    OrionAppId.MEDIA_PLAYER,
                    OrionAppId.PHOTOS,
                    OrionAppId.TASK_MANAGER,
                    OrionAppId.STORE,
                    OrionAppId.SETTINGS
                ).forEachIndexed { idx, app ->
                    dao.insertShortcut(
                        DesktopShortcutEntity(
                            desktopId = gamingId,
                            label = app.shortTitle,
                            targetType = "app",
                            targetRef = app.id,
                            gridX = (idx / 4).toFloat(),
                            gridY = (idx % 4).toFloat()
                        )
                    )
                }

                // Seed welcome note
                dao.upsertNote(
                    NoteEntity(
                        title = "Welcome to ORION OS 12",
                        content = "# Quick Guide\n- Drag any window title bar to reposition or snap to screen edges.\n- Resize from the bottom-right handle or corner borders.\n- Press Right-Click or Long-Press on the desktop for context menus.\n- Use Task View to switch between Personal, Work, and Gaming desktops.\n\n[ ] Customize theme in Settings > Personalization\n[ ] Set an optional local PIN in Settings > Security\n[ ] Pair a Bluetooth mouse or keyboard for full PC shortcuts",
                        folder = "Getting Started",
                        colorTag = "cyan",
                        isPinned = true
                    )
                )

                // Seed sample calendar event for today
                val cal = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, 14)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                }
                dao.upsertEvent(
                    CalendarEventEntity(
                        title = "Explore ORION Workspace",
                        description = "Review Settings, File Explorer SAF folders, and window snapping layouts.",
                        startMillis = cal.timeInMillis,
                        endMillis = cal.timeInMillis + 3600_000L,
                        colorTag = "cyan",
                        location = "Local Desktop"
                    )
                )

                // Seed default browser bookmarks
                dao.insertBookmark(BrowserBookmarkEntity(title = "Wikipedia", url = "https://www.wikipedia.org"))
                dao.insertBookmark(BrowserBookmarkEntity(title = "MDN Web Docs", url = "https://developer.mozilla.org"))
                dao.insertBookmark(BrowserBookmarkEntity(title = "DuckDuckGo", url = "https://duckduckgo.com"))

                // Seed welcome notification
                dao.insertNotification(
                    NotificationEntity(
                        appId = OrionAppId.SETTINGS.id,
                        title = "ORION OS 12 Ready",
                        message = "Running in Balanced mode for optimal Redmi 14C responsiveness. Open Settings to customize your desktop.",
                        category = "System"
                    )
                )
            }

            if (dao.countProfiles() == 0) {
                dao.upsertProfile(
                    UserProfileEntity(
                        displayName = "Orion User",
                        avatarKey = "aurora"
                    )
                )
            }

            if (dao.countStoreModules() == 0) {
                val pinnedTaskbar = setOf(
                    OrionAppId.FILE_EXPLORER,
                    OrionAppId.BROWSER,
                    OrionAppId.NOTES,
                    OrionAppId.MEDIA_PLAYER,
                    OrionAppId.TERMINAL,
                    OrionAppId.SETTINGS
                )
                OrionAppId.entries.forEach { app ->
                    dao.upsertStoreModule(
                        StoreModuleEntity(
                            appId = app.id,
                            isInstalled = true,
                            installedVersion = app.latestVersion,
                            isPinnedTaskbar = app in pinnedTaskbar,
                            isPinnedStart = true
                        )
                    )
                }
            }

            if (dao.countShortcutBindings() == 0) {
                val defaults = listOf(
                    ShortcutBindingEntity("open_explorer", "Open File Explorer", "WIN+E"),
                    ShortcutBindingEntity("show_desktop", "Show / Restore Desktop", "WIN+D"),
                    ShortcutBindingEntity("open_run", "Open Run Dialog", "WIN+R"),
                    ShortcutBindingEntity("lock_session", "Lock ORION Session", "WIN+L"),
                    ShortcutBindingEntity("open_task_mgr", "Open Task Manager", "CTRL+SHIFT+ESC"),
                    ShortcutBindingEntity("close_window", "Close Active Window", "ALT+F4"),
                    ShortcutBindingEntity("switch_window", "Switch Windows", "ALT+TAB"),
                    ShortcutBindingEntity("open_search", "Toggle Start Search", "WIN+S")
                )
                defaults.forEach { dao.upsertShortcutBinding(it) }
            }
        }
    }
}
