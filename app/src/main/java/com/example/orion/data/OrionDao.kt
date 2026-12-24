package com.example.orion.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface OrionDao {

    // Virtual Desktops
    @Query("SELECT * FROM virtual_desktops ORDER BY sortOrder ASC, id ASC")
    fun observeDesktops(): Flow<List<VirtualDesktopEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDesktop(entity: VirtualDesktopEntity): Long

    @Update
    suspend fun updateDesktop(entity: VirtualDesktopEntity)

    @Delete
    suspend fun deleteDesktop(entity: VirtualDesktopEntity)

    @Query("SELECT COUNT(*) FROM virtual_desktops")
    suspend fun countDesktops(): Int

    // Desktop Shortcuts
    @Query("SELECT * FROM desktop_shortcuts ORDER BY id ASC")
    fun observeAllShortcuts(): Flow<List<DesktopShortcutEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShortcut(entity: DesktopShortcutEntity): Long

    @Update
    suspend fun updateShortcut(entity: DesktopShortcutEntity)

    @Delete
    suspend fun deleteShortcut(entity: DesktopShortcutEntity)

    @Query("DELETE FROM desktop_shortcuts WHERE desktopId = :desktopId")
    suspend fun deleteShortcutsForDesktop(desktopId: Long)

    // Window Snapshots
    @Query("SELECT * FROM window_snapshots ORDER BY zIndex ASC")
    suspend fun getAllWindowSnapshots(): List<WindowSnapshotEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWindowSnapshots(items: List<WindowSnapshotEntity>)

    @Query("DELETE FROM window_snapshots")
    suspend fun clearWindowSnapshots()

    @Query("DELETE FROM window_snapshots WHERE desktopId = :desktopId")
    suspend fun deleteSnapshotsForDesktop(desktopId: Long)

    // Notes
    @Query("SELECT * FROM notes ORDER BY isPinned DESC, updatedAt DESC")
    fun observeNotes(): Flow<List<NoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNote(note: NoteEntity): Long

    @Delete
    suspend fun deleteNote(note: NoteEntity)

    // Calendar Events
    @Query("SELECT * FROM calendar_events ORDER BY startMillis ASC")
    fun observeEvents(): Flow<List<CalendarEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEvent(event: CalendarEventEntity): Long

    @Delete
    suspend fun deleteEvent(event: CalendarEventEntity)

    // Browser
    @Query("SELECT * FROM browser_bookmarks ORDER BY createdAt DESC")
    fun observeBookmarks(): Flow<List<BrowserBookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(bookmark: BrowserBookmarkEntity): Long

    @Delete
    suspend fun deleteBookmark(bookmark: BrowserBookmarkEntity)

    @Query("SELECT * FROM browser_history ORDER BY visitedAt DESC LIMIT 120")
    fun observeHistory(): Flow<List<BrowserHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(item: BrowserHistoryEntity)

    @Query("DELETE FROM browser_history")
    suspend fun clearHistory()

    @Query("SELECT * FROM browser_downloads ORDER BY timestamp DESC")
    fun observeDownloads(): Flow<List<BrowserDownloadEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDownload(item: BrowserDownloadEntity)

    @Query("DELETE FROM browser_downloads")
    suspend fun clearDownloads()

    // Calculator History
    @Query("SELECT * FROM calc_history ORDER BY timestamp DESC LIMIT 60")
    fun observeCalcHistory(): Flow<List<CalcHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCalcHistory(item: CalcHistoryEntity)

    @Query("DELETE FROM calc_history")
    suspend fun clearCalcHistory()

    // Media Playlist
    @Query("SELECT * FROM media_playlist_items ORDER BY addedAt DESC")
    fun observeMediaItems(): Flow<List<MediaPlaylistItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMediaItem(item: MediaPlaylistItemEntity): Long

    @Delete
    suspend fun deleteMediaItem(item: MediaPlaylistItemEntity)

    // File Metadata (Favorites, Recents, SAF roots)
    @Query("SELECT * FROM file_meta ORDER BY lastOpenedAt DESC")
    fun observeFileMeta(): Flow<List<FileMetaEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFileMeta(meta: FileMetaEntity)

    @Delete
    suspend fun deleteFileMeta(meta: FileMetaEntity)

    // Notifications
    @Query("SELECT * FROM notifications ORDER BY timestamp DESC LIMIT 150")
    fun observeNotifications(): Flow<List<NotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(entity: NotificationEntity): Long

    @Query("UPDATE notifications SET isRead = 1")
    suspend fun markAllNotificationsRead()

    @Query("DELETE FROM notifications WHERE id = :id")
    suspend fun deleteNotificationById(id: Long)

    @Query("DELETE FROM notifications")
    suspend fun clearNotifications()

    // User Profiles
    @Query("SELECT * FROM user_profiles ORDER BY id ASC")
    fun observeProfiles(): Flow<List<UserProfileEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: UserProfileEntity): Long

    @Delete
    suspend fun deleteProfile(profile: UserProfileEntity)

    @Query("SELECT COUNT(*) FROM user_profiles")
    suspend fun countProfiles(): Int

    // Store Modules
    @Query("SELECT * FROM store_modules ORDER BY appId ASC")
    fun observeStoreModules(): Flow<List<StoreModuleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStoreModule(module: StoreModuleEntity)

    @Query("SELECT COUNT(*) FROM store_modules")
    suspend fun countStoreModules(): Int

    // Shortcut Bindings
    @Query("SELECT * FROM shortcut_bindings ORDER BY actionId ASC")
    fun observeShortcutBindings(): Flow<List<ShortcutBindingEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertShortcutBinding(binding: ShortcutBindingEntity)

    @Query("SELECT COUNT(*) FROM shortcut_bindings")
    suspend fun countShortcutBindings(): Int
}
