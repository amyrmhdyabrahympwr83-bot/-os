package com.example.orion.data

import com.example.orion.model.ManagedWindow
import com.example.orion.model.OrionAppId
import com.example.orion.model.OrionSettingsState
import com.example.orion.model.SnapZone
import com.example.orion.model.WindowStateMode
import kotlinx.coroutines.flow.Flow

class OrionRepository(
    private val dao: OrionDao,
    private val prefs: OrionPreferences
) {
    val settings: Flow<OrionSettingsState> = prefs.settingsFlow
    val desktops: Flow<List<VirtualDesktopEntity>> = dao.observeDesktops()
    val shortcuts: Flow<List<DesktopShortcutEntity>> = dao.observeAllShortcuts()
    val notes: Flow<List<NoteEntity>> = dao.observeNotes()
    val events: Flow<List<CalendarEventEntity>> = dao.observeEvents()
    val bookmarks: Flow<List<BrowserBookmarkEntity>> = dao.observeBookmarks()
    val history: Flow<List<BrowserHistoryEntity>> = dao.observeHistory()
    val downloads: Flow<List<BrowserDownloadEntity>> = dao.observeDownloads()
    val calcHistory: Flow<List<CalcHistoryEntity>> = dao.observeCalcHistory()
    val mediaItems: Flow<List<MediaPlaylistItemEntity>> = dao.observeMediaItems()
    val fileMeta: Flow<List<FileMetaEntity>> = dao.observeFileMeta()
    val notifications: Flow<List<NotificationEntity>> = dao.observeNotifications()
    val profiles: Flow<List<UserProfileEntity>> = dao.observeProfiles()
    val storeModules: Flow<List<StoreModuleEntity>> = dao.observeStoreModules()
    val shortcutBindings: Flow<List<ShortcutBindingEntity>> = dao.observeShortcutBindings()

    suspend fun initialize() {
        OrionDatabase.seedDefaultsIfEmpty(dao)
    }

    suspend fun updateSettings(transform: (OrionSettingsState) -> OrionSettingsState) =
        prefs.update(transform)

    suspend fun addDesktop(name: String, wallpaperKey: String, sortOrder: Int): Long =
        dao.insertDesktop(VirtualDesktopEntity(name = name, wallpaperKey = wallpaperKey, sortOrder = sortOrder))

    suspend fun updateDesktop(entity: VirtualDesktopEntity) = dao.updateDesktop(entity)

    suspend fun deleteDesktop(entity: VirtualDesktopEntity) {
        dao.deleteShortcutsForDesktop(entity.id)
        dao.deleteSnapshotsForDesktop(entity.id)
        dao.deleteDesktop(entity)
    }

    suspend fun addShortcut(shortcut: DesktopShortcutEntity): Long = dao.insertShortcut(shortcut)
    suspend fun updateShortcut(shortcut: DesktopShortcutEntity) = dao.updateShortcut(shortcut)
    suspend fun deleteShortcut(shortcut: DesktopShortcutEntity) = dao.deleteShortcut(shortcut)

    suspend fun loadWindowSnapshots(): List<ManagedWindow> {
        return dao.getAllWindowSnapshots().mapNotNull { snap ->
            val app = OrionAppId.fromId(snap.appId) ?: return@mapNotNull null
            ManagedWindow(
                instanceId = snap.instanceId,
                desktopId = snap.desktopId,
                appId = app,
                title = snap.title,
                xDp = snap.xDp,
                yDp = snap.yDp,
                widthDp = snap.widthDp,
                heightDp = snap.heightDp,
                restoreXDp = snap.restoreXDp,
                restoreYDp = snap.restoreYDp,
                restoreWidthDp = snap.restoreWidthDp,
                restoreHeightDp = snap.restoreHeightDp,
                zIndex = snap.zIndex,
                stateMode = WindowStateMode.fromId(snap.stateMode),
                snapZone = SnapZone.fromId(snap.snapZone),
                payloadRef = snap.payloadRef
            )
        }
    }

    suspend fun saveWindowSnapshots(windows: List<ManagedWindow>) {
        dao.clearWindowSnapshots()
        if (windows.isNotEmpty()) {
            dao.upsertWindowSnapshots(windows.map {
                WindowSnapshotEntity(
                    instanceId = it.instanceId,
                    desktopId = it.desktopId,
                    appId = it.appId.id,
                    title = it.title,
                    xDp = it.xDp,
                    yDp = it.yDp,
                    widthDp = it.widthDp,
                    heightDp = it.heightDp,
                    restoreXDp = it.restoreXDp,
                    restoreYDp = it.restoreYDp,
                    restoreWidthDp = it.restoreWidthDp,
                    restoreHeightDp = it.restoreHeightDp,
                    zIndex = it.zIndex,
                    stateMode = it.stateMode.id,
                    snapZone = it.snapZone.id,
                    payloadRef = it.payloadRef
                )
            })
        }
    }

    suspend fun upsertNote(note: NoteEntity): Long = dao.upsertNote(note)
    suspend fun deleteNote(note: NoteEntity) = dao.deleteNote(note)

    suspend fun upsertEvent(event: CalendarEventEntity): Long = dao.upsertEvent(event)
    suspend fun deleteEvent(event: CalendarEventEntity) = dao.deleteEvent(event)

    suspend fun addBookmark(title: String, url: String) = dao.insertBookmark(BrowserBookmarkEntity(title = title, url = url))
    suspend fun deleteBookmark(bookmark: BrowserBookmarkEntity) = dao.deleteBookmark(bookmark)
    suspend fun addHistory(title: String, url: String) = dao.insertHistory(BrowserHistoryEntity(title = title, url = url))
    suspend fun clearHistory() = dao.clearHistory()
    suspend fun addDownload(fileName: String, url: String, mimeType: String, status: String) =
        dao.insertDownload(BrowserDownloadEntity(fileName = fileName, url = url, mimeType = mimeType, status = status))
    suspend fun clearDownloads() = dao.clearDownloads()

    suspend fun addCalcHistory(expression: String, result: String) =
        dao.insertCalcHistory(CalcHistoryEntity(expression = expression, result = result))
    suspend fun clearCalcHistory() = dao.clearCalcHistory()

    suspend fun addMediaItem(item: MediaPlaylistItemEntity): Long = dao.insertMediaItem(item)
    suspend fun deleteMediaItem(item: MediaPlaylistItemEntity) = dao.deleteMediaItem(item)

    suspend fun upsertFileMeta(meta: FileMetaEntity) = dao.upsertFileMeta(meta)
    suspend fun deleteFileMeta(meta: FileMetaEntity) = dao.deleteFileMeta(meta)

    suspend fun addNotification(appId: String, title: String, message: String, category: String = "System", source: String = "internal") {
        dao.insertNotification(
            NotificationEntity(
                appId = appId,
                title = title,
                message = message,
                category = category,
                source = source
            )
        )
    }
    suspend fun markAllNotificationsRead() = dao.markAllNotificationsRead()
    suspend fun deleteNotification(id: Long) = dao.deleteNotificationById(id)
    suspend fun clearNotifications() = dao.clearNotifications()

    suspend fun upsertProfile(profile: UserProfileEntity): Long = dao.upsertProfile(profile)
    suspend fun deleteProfile(profile: UserProfileEntity) = dao.deleteProfile(profile)

    suspend fun upsertStoreModule(module: StoreModuleEntity) = dao.upsertStoreModule(module)
    suspend fun upsertShortcutBinding(binding: ShortcutBindingEntity) = dao.upsertShortcutBinding(binding)
}
