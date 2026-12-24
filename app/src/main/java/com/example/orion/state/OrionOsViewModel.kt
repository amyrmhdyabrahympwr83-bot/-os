package com.example.orion.state

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.orion.data.BrowserBookmarkEntity
import com.example.orion.data.BrowserDownloadEntity
import com.example.orion.data.BrowserHistoryEntity
import com.example.orion.data.CalcHistoryEntity
import com.example.orion.data.CalendarEventEntity
import com.example.orion.data.DesktopShortcutEntity
import com.example.orion.data.FileMetaEntity
import com.example.orion.data.MediaPlaylistItemEntity
import com.example.orion.data.NoteEntity
import com.example.orion.data.NotificationEntity
import com.example.orion.data.OrionDatabase
import com.example.orion.data.OrionPreferences
import com.example.orion.data.OrionRepository
import com.example.orion.data.ShortcutBindingEntity
import com.example.orion.data.StoreModuleEntity
import com.example.orion.data.UserProfileEntity
import com.example.orion.data.VirtualDesktopEntity
import com.example.orion.model.DesktopContextMenuState
import com.example.orion.model.ExternalDisplayInfo
import com.example.orion.model.ManagedWindow
import com.example.orion.model.OrionAppId
import com.example.orion.model.OrionSettingsState
import com.example.orion.model.PerformanceProfile
import com.example.orion.model.SnapZone
import com.example.orion.model.SystemTelemetry
import com.example.orion.model.ThemePreset
import com.example.orion.model.WindowLayoutPreset
import com.example.orion.model.WindowStateMode
import com.example.orion.system.ExternalDisplayManager
import com.example.orion.system.HardwareTelemetry
import com.example.orion.system.OrionNotificationBridge
import com.example.orion.system.PinSecurity
import com.example.orion.system.TerminalInterpreter
import com.example.orion.system.WorkspaceStorage
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

class OrionOsViewModel(application: Application) : AndroidViewModel(application) {

    private val db = OrionDatabase.getInstance(application)
    private val prefs = OrionPreferences(application)
    val repository = OrionRepository(db.orionDao(), prefs)
    val workspaceStorage = WorkspaceStorage(application)
    val hardwareTelemetry = HardwareTelemetry(application)
    val externalDisplayManager = ExternalDisplayManager(application)
    val terminalInterpreter = TerminalInterpreter(workspaceStorage)

    val settings: StateFlow<OrionSettingsState> = repository.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, OrionSettingsState())

    val desktops: StateFlow<List<VirtualDesktopEntity>> = repository.desktops
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val shortcuts: StateFlow<List<DesktopShortcutEntity>> = repository.shortcuts
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val notes: StateFlow<List<NoteEntity>> = repository.notes
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val events: StateFlow<List<CalendarEventEntity>> = repository.events
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val bookmarks: StateFlow<List<BrowserBookmarkEntity>> = repository.bookmarks
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val history: StateFlow<List<BrowserHistoryEntity>> = repository.history
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val downloads: StateFlow<List<BrowserDownloadEntity>> = repository.downloads
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val calcHistory: StateFlow<List<CalcHistoryEntity>> = repository.calcHistory
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val mediaItems: StateFlow<List<MediaPlaylistItemEntity>> = repository.mediaItems
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val fileMeta: StateFlow<List<FileMetaEntity>> = repository.fileMeta
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val notifications: StateFlow<List<NotificationEntity>> = repository.notifications
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val profiles: StateFlow<List<UserProfileEntity>> = repository.profiles
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val storeModules: StateFlow<List<StoreModuleEntity>> = repository.storeModules
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val shortcutBindings: StateFlow<List<ShortcutBindingEntity>> = repository.shortcutBindings
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val externalDisplays: StateFlow<List<ExternalDisplayInfo>> = externalDisplayManager.externalDisplays
    val activePresentationDisplayId: StateFlow<Int?> = externalDisplayManager.activePresentationDisplayId

    private val _isLocked = MutableStateFlow(true)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    private val _windows = MutableStateFlow<List<ManagedWindow>>(emptyList())
    val windows: StateFlow<List<ManagedWindow>> = _windows.asStateFlow()

    private val _activeWindowId = MutableStateFlow<String?>(null)
    val activeWindowId: StateFlow<String?> = _activeWindowId.asStateFlow()

    private val _startMenuOpen = MutableStateFlow(false)
    val startMenuOpen: StateFlow<Boolean> = _startMenuOpen.asStateFlow()

    private val _startMenuFocusSearch = MutableStateFlow(false)
    val startMenuFocusSearch: StateFlow<Boolean> = _startMenuFocusSearch.asStateFlow()

    private val _taskViewOpen = MutableStateFlow(false)
    val taskViewOpen: StateFlow<Boolean> = _taskViewOpen.asStateFlow()

    private val _controlCenterOpen = MutableStateFlow(false)
    val controlCenterOpen: StateFlow<Boolean> = _controlCenterOpen.asStateFlow()

    private val _notificationCenterOpen = MutableStateFlow(false)
    val notificationCenterOpen: StateFlow<Boolean> = _notificationCenterOpen.asStateFlow()

    private val _runDialogOpen = MutableStateFlow(false)
    val runDialogOpen: StateFlow<Boolean> = _runDialogOpen.asStateFlow()

    private val _powerMenuOpen = MutableStateFlow(false)
    val powerMenuOpen: StateFlow<Boolean> = _powerMenuOpen.asStateFlow()

    private val _contextMenu = MutableStateFlow<DesktopContextMenuState?>(null)
    val contextMenu: StateFlow<DesktopContextMenuState?> = _contextMenu.asStateFlow()

    private val _snapPreviewZone = MutableStateFlow(SnapZone.NONE)
    val snapPreviewZone: StateFlow<SnapZone> = _snapPreviewZone.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _telemetry = MutableStateFlow(hardwareTelemetry.readSnapshot())
    val telemetry: StateFlow<SystemTelemetry> = _telemetry.asStateFlow()

    private val _refreshEpoch = MutableStateFlow(0)
    val refreshEpoch: StateFlow<Int> = _refreshEpoch.asStateFlow()

    private var desktopAreaW = 800f
    private var desktopAreaH = 360f
    private var isPortraitMode = false
    private var saveSnapshotJob: Job? = null
    private var toastJob: Job? = null
    private var zCounter = 10

    init {
        externalDisplayManager.start()
        viewModelScope.launch {
            repository.initialize()
            val savedSettings = repository.settings.first()
            _isLocked.value = savedSettings.lockOnLaunch
            val restored = repository.loadWindowSnapshots()
            if (restored.isNotEmpty()) {
                _windows.value = restored
                zCounter = (restored.maxOfOrNull { it.zIndex } ?: 10) + 1
                _activeWindowId.value = restored
                    .filter { it.desktopId == savedSettings.activeDesktopId && it.stateMode != WindowStateMode.MINIMIZED }
                    .maxByOrNull { it.zIndex }?.instanceId
            }
        }
        viewModelScope.launch {
            while (true) {
                val cfg = settings.value
                if (cfg.telemetryPollingEnabled) {
                    _telemetry.value = hardwareTelemetry.readSnapshot()
                }
                val intervalMs = when (cfg.performanceProfile) {
                    PerformanceProfile.PERFORMANCE -> 2000L
                    PerformanceProfile.BALANCED -> 3500L
                    PerformanceProfile.BATTERY_SAVER -> 8000L
                }
                delay(intervalMs)
            }
        }
        viewModelScope.launch {
            OrionNotificationBridge.events.collect { incoming ->
                if (settings.value.notificationsEnabled && settings.value.systemNotifListenerOptIn && !settings.value.dndEnabled) {
                    repository.addNotification(
                        appId = incoming.packageName,
                        title = incoming.title,
                        message = incoming.message,
                        category = "Android",
                        source = "android"
                    )
                }
            }
        }
    }

    override fun onCleared() {
        externalDisplayManager.stop()
        super.onCleared()
    }

    fun updateDesktopBounds(widthDp: Float, heightDp: Float, isPortrait: Boolean) {
        if (widthDp < 100f || heightDp < 100f) return
        val changed = kotlin.math.abs(widthDp - desktopAreaW) > 12f || kotlin.math.abs(heightDp - desktopAreaH) > 12f
        desktopAreaW = widthDp
        desktopAreaH = heightDp
        isPortraitMode = isPortrait
        if (changed) {
            _windows.value = _windows.value.map { w ->
                when (w.stateMode) {
                    WindowStateMode.SNAPPED -> WindowLayoutEngine.applySnap(w, w.snapZone, desktopAreaW, desktopAreaH)
                    WindowStateMode.NORMAL -> {
                        val clamped = WindowLayoutEngine.clamp(w.xDp, w.yDp, w.widthDp, w.heightDp, desktopAreaW, desktopAreaH)
                        w.copy(xDp = clamped.xDp, yDp = clamped.yDp, widthDp = clamped.widthDp, heightDp = clamped.heightDp)
                    }
                    else -> w
                }
            }
            scheduleSnapshotSave()
        }
    }

    fun activeDesktop(): VirtualDesktopEntity? {
        val list = desktops.value
        val targetId = settings.value.activeDesktopId
        return list.firstOrNull { it.id == targetId } ?: list.firstOrNull()
    }

    fun activeProfile(): UserProfileEntity? {
        val list = profiles.value
        val targetId = settings.value.activeProfileId
        return list.firstOrNull { it.id == targetId } ?: list.firstOrNull()
    }

    fun activeDesktopWindows(): List<ManagedWindow> {
        val desktopId = activeDesktop()?.id ?: 1L
        return _windows.value.filter { it.desktopId == desktopId }.sortedBy { it.zIndex }
    }

    fun showToast(message: String) {
        _toastMessage.value = message
        toastJob?.cancel()
        toastJob = viewModelScope.launch {
            delay(2600L)
            _toastMessage.value = null
        }
    }

    fun refreshDesktop() {
        _telemetry.value = hardwareTelemetry.readSnapshot()
        externalDisplayManager.refreshDisplays()
        _refreshEpoch.value++
        showToast("Desktop refreshed")
    }

    fun closeAllOverlays() {
        _startMenuOpen.value = false
        _startMenuFocusSearch.value = false
        _taskViewOpen.value = false
        _controlCenterOpen.value = false
        _notificationCenterOpen.value = false
        _powerMenuOpen.value = false
        _contextMenu.value = null
    }

    fun toggleStartMenu(focusSearch: Boolean = false) {
        val next = if (focusSearch) true else !_startMenuOpen.value
        closeAllOverlays()
        _startMenuOpen.value = next
        _startMenuFocusSearch.value = next && focusSearch
    }

    fun toggleTaskView() {
        val next = !_taskViewOpen.value
        closeAllOverlays()
        _taskViewOpen.value = next
    }

    fun toggleControlCenter() {
        val next = !_controlCenterOpen.value
        closeAllOverlays()
        if (next) _telemetry.value = hardwareTelemetry.readSnapshot()
        _controlCenterOpen.value = next
    }

    fun toggleNotificationCenter() {
        val next = !_notificationCenterOpen.value
        closeAllOverlays()
        _notificationCenterOpen.value = next
        if (next) {
            viewModelScope.launch { repository.markAllNotificationsRead() }
        }
    }

    fun togglePowerMenu() {
        val next = !_powerMenuOpen.value
        _powerMenuOpen.value = next
    }

    fun openRunDialog() {
        closeAllOverlays()
        _runDialogOpen.value = true
    }

    fun dismissRunDialog() {
        _runDialogOpen.value = false
    }

    fun showContextMenu(menu: DesktopContextMenuState) {
        _contextMenu.value = menu
    }

    fun dismissContextMenu() {
        _contextMenu.value = null
    }

    fun unlockSession(pinAttempt: String? = null): Boolean {
        val profile = activeProfile()
        if (profile?.pinHash != null) {
            if (pinAttempt.isNullOrEmpty() || !PinSecurity.verifyPin(pinAttempt, profile.pinSalt, profile.pinHash)) {
                return false
            }
        }
        _isLocked.value = false
        if (profile != null) {
            viewModelScope.launch {
                repository.upsertProfile(profile.copy(lastActiveAt = System.currentTimeMillis()))
            }
        }
        return true
    }

    fun lockSession() {
        closeAllOverlays()
        _isLocked.value = true
    }

    fun switchDesktop(desktopId: Long) {
        closeAllOverlays()
        viewModelScope.launch {
            repository.updateSettings { it.copy(activeDesktopId = desktopId) }
            _activeWindowId.value = _windows.value
                .filter { it.desktopId == desktopId && it.stateMode != WindowStateMode.MINIMIZED }
                .maxByOrNull { it.zIndex }?.instanceId
        }
        val name = desktops.value.firstOrNull { it.id == desktopId }?.name ?: "Desktop"
        showToast("Switched to $name")
    }

    fun createDesktop(name: String, wallpaperKey: String = "aurora") {
        val clean = name.trim().ifEmpty { "Desktop ${desktops.value.size + 1}" }
        viewModelScope.launch {
            val newId = repository.addDesktop(clean, wallpaperKey, desktops.value.size)
            listOf(OrionAppId.FILE_EXPLORER, OrionAppId.BROWSER, OrionAppId.NOTES, OrionAppId.SETTINGS)
                .forEachIndexed { idx, app ->
                    repository.addShortcut(
                        DesktopShortcutEntity(
                            desktopId = newId,
                            label = app.shortTitle,
                            targetType = "app",
                            targetRef = app.id,
                            gridX = 0f,
                            gridY = idx.toFloat()
                        )
                    )
                }
            switchDesktop(newId)
        }
    }

    fun renameDesktop(desktop: VirtualDesktopEntity, newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            repository.updateDesktop(desktop.copy(name = clean))
        }
    }

    fun deleteDesktop(desktop: VirtualDesktopEntity) {
        if (desktops.value.size <= 1) {
            showToast("At least one desktop is required")
            return
        }
        viewModelScope.launch {
            val fallback = desktops.value.first { it.id != desktop.id }
            _windows.value = _windows.value.filter { it.desktopId != desktop.id }
            repository.deleteDesktop(desktop)
            if (settings.value.activeDesktopId == desktop.id) {
                repository.updateSettings { it.copy(activeDesktopId = fallback.id) }
            }
            scheduleSnapshotSave()
        }
    }

    fun setWallpaper(wallpaperKey: String, customUri: String? = null) {
        val desktop = activeDesktop() ?: return
        viewModelScope.launch {
            repository.updateDesktop(desktop.copy(wallpaperKey = wallpaperKey, wallpaperUri = customUri))
        }
        showToast("Wallpaper updated")
    }

    fun openApp(appId: OrionAppId, payloadRef: String? = null, forceNewInstance: Boolean = false) {
        closeAllOverlays()
        val module = storeModules.value.firstOrNull { it.appId == appId.id }
        if (module != null && !module.isInstalled && !appId.isCoreSystem) {
            showToast("${appId.title} is uninstalled — reinstall in ORION Store")
            return
        }

        val desktopId = activeDesktop()?.id ?: 1L
        val existing = if (!forceNewInstance) {
            _windows.value.firstOrNull { it.desktopId == desktopId && it.appId == appId && (payloadRef == null || it.payloadRef == payloadRef) }
        } else null

        if (existing != null) {
            val updatedPayload = payloadRef ?: existing.payloadRef
            _windows.value = _windows.value.map {
                if (it.instanceId == existing.instanceId) {
                    it.copy(
                        stateMode = if (it.stateMode == WindowStateMode.MINIMIZED) WindowStateMode.NORMAL else it.stateMode,
                        zIndex = ++zCounter,
                        payloadRef = updatedPayload
                    )
                } else it
            }
            _activeWindowId.value = existing.instanceId
            scheduleSnapshotSave()
            return
        }

        val currentCount = _windows.value.count { it.desktopId == desktopId }
        val rect = WindowLayoutEngine.defaultRect(desktopAreaW, desktopAreaH, currentCount, isPortraitMode)
        val instanceId = UUID.randomUUID().toString()
        val newWindow = ManagedWindow(
            instanceId = instanceId,
            desktopId = desktopId,
            appId = appId,
            title = appId.title,
            xDp = rect.xDp,
            yDp = rect.yDp,
            widthDp = rect.widthDp,
            heightDp = rect.heightDp,
            zIndex = ++zCounter,
            stateMode = if (isPortraitMode && currentCount >= 0 && appId == OrionAppId.BROWSER) WindowStateMode.MAXIMIZED else WindowStateMode.NORMAL,
            payloadRef = payloadRef
        )
        _windows.value = _windows.value + newWindow
        _activeWindowId.value = instanceId
        scheduleSnapshotSave()
    }

    fun focusWindow(instanceId: String) {
        _contextMenu.value = null
        val target = _windows.value.firstOrNull { it.instanceId == instanceId } ?: return
        _windows.value = _windows.value.map {
            if (it.instanceId == instanceId) {
                it.copy(
                    zIndex = ++zCounter,
                    stateMode = if (it.stateMode == WindowStateMode.MINIMIZED) WindowStateMode.NORMAL else it.stateMode
                )
            } else it
        }
        _activeWindowId.value = instanceId
        scheduleSnapshotSave()
    }

    fun closeWindow(instanceId: String) {
        _windows.value = _windows.value.filterNot { it.instanceId == instanceId }
        if (_activeWindowId.value == instanceId) {
            _activeWindowId.value = activeDesktopWindows()
                .filter { it.stateMode != WindowStateMode.MINIMIZED }
                .maxByOrNull { it.zIndex }?.instanceId
        }
        scheduleSnapshotSave()
    }

    fun minimizeWindow(instanceId: String) {
        _windows.value = _windows.value.map {
            if (it.instanceId == instanceId) it.copy(stateMode = WindowStateMode.MINIMIZED) else it
        }
        if (_activeWindowId.value == instanceId) {
            _activeWindowId.value = activeDesktopWindows()
                .filter { it.stateMode != WindowStateMode.MINIMIZED }
                .maxByOrNull { it.zIndex }?.instanceId
        }
        scheduleSnapshotSave()
    }

    fun toggleMaximizeWindow(instanceId: String) {
        _windows.value = _windows.value.map { w ->
            if (w.instanceId != instanceId) return@map w
            if (w.stateMode == WindowStateMode.MAXIMIZED || w.stateMode == WindowStateMode.FULLSCREEN) {
                w.copy(
                    xDp = w.restoreXDp,
                    yDp = w.restoreYDp,
                    widthDp = w.restoreWidthDp,
                    heightDp = w.restoreHeightDp,
                    stateMode = WindowStateMode.NORMAL,
                    snapZone = SnapZone.NONE,
                    zIndex = ++zCounter
                )
            } else {
                val saveRestore = w.stateMode == WindowStateMode.NORMAL
                w.copy(
                    restoreXDp = if (saveRestore) w.xDp else w.restoreXDp,
                    restoreYDp = if (saveRestore) w.yDp else w.restoreYDp,
                    restoreWidthDp = if (saveRestore) w.widthDp else w.restoreWidthDp,
                    restoreHeightDp = if (saveRestore) w.heightDp else w.restoreHeightDp,
                    stateMode = WindowStateMode.MAXIMIZED,
                    snapZone = SnapZone.NONE,
                    zIndex = ++zCounter
                )
            }
        }
        _activeWindowId.value = instanceId
        scheduleSnapshotSave()
    }

    fun toggleFullscreenWindow(instanceId: String) {
        _windows.value = _windows.value.map { w ->
            if (w.instanceId != instanceId) return@map w
            if (w.stateMode == WindowStateMode.FULLSCREEN) {
                w.copy(stateMode = WindowStateMode.NORMAL, zIndex = ++zCounter)
            } else {
                w.copy(stateMode = WindowStateMode.FULLSCREEN, zIndex = ++zCounter)
            }
        }
        _activeWindowId.value = instanceId
        scheduleSnapshotSave()
    }

    fun snapWindow(instanceId: String, zone: SnapZone) {
        _snapPreviewZone.value = SnapZone.NONE
        _windows.value = _windows.value.map { w ->
            if (w.instanceId == instanceId) {
                WindowLayoutEngine.applySnap(w, zone, desktopAreaW, desktopAreaH).copy(zIndex = ++zCounter)
            } else w
        }
        _activeWindowId.value = instanceId
        scheduleSnapshotSave()
    }

    fun moveWindowBy(instanceId: String, dxDp: Float, dyDp: Float) {
        _windows.value = _windows.value.map { w ->
            if (w.instanceId != instanceId) return@map w
            val baseX = if (w.stateMode == WindowStateMode.NORMAL) w.xDp else w.restoreXDp
            val baseY = if (w.stateMode == WindowStateMode.NORMAL) w.yDp else w.restoreYDp
            val baseW = if (w.stateMode == WindowStateMode.NORMAL) w.widthDp else w.restoreWidthDp
            val baseH = if (w.stateMode == WindowStateMode.NORMAL) w.heightDp else w.restoreHeightDp
            val clamped = WindowLayoutEngine.clamp(baseX + dxDp, baseY + dyDp, baseW, baseH, desktopAreaW, desktopAreaH)
            w.copy(
                xDp = clamped.xDp,
                yDp = clamped.yDp,
                widthDp = clamped.widthDp,
                heightDp = clamped.heightDp,
                stateMode = WindowStateMode.NORMAL,
                snapZone = SnapZone.NONE,
                zIndex = ++zCounter
            )
        }
        _activeWindowId.value = instanceId
    }

    fun resizeWindowBy(instanceId: String, dwDp: Float, dhDp: Float, dxDp: Float = 0f, dyDp: Float = 0f) {
        _windows.value = _windows.value.map { w ->
            if (w.instanceId != instanceId) return@map w
            val clamped = WindowLayoutEngine.clamp(
                w.xDp + dxDp,
                w.yDp + dyDp,
                w.widthDp + dwDp,
                w.heightDp + dhDp,
                desktopAreaW,
                desktopAreaH
            )
            w.copy(
                xDp = clamped.xDp,
                yDp = clamped.yDp,
                widthDp = clamped.widthDp,
                heightDp = clamped.heightDp,
                stateMode = WindowStateMode.NORMAL,
                snapZone = SnapZone.NONE
            )
        }
    }

    fun finishWindowDrag(instanceId: String, pointerXDp: Float, pointerYDp: Float) {
        val zone = WindowLayoutEngine.detectEdgeSnapZone(pointerXDp, pointerYDp, desktopAreaW, desktopAreaH)
        if (zone != SnapZone.NONE) {
            snapWindow(instanceId, zone)
        } else {
            _snapPreviewZone.value = SnapZone.NONE
            scheduleSnapshotSave()
        }
    }

    fun updateSnapPreview(pointerXDp: Float, pointerYDp: Float) {
        _snapPreviewZone.value = WindowLayoutEngine.detectEdgeSnapZone(pointerXDp, pointerYDp, desktopAreaW, desktopAreaH)
    }

    fun clearSnapPreview() {
        _snapPreviewZone.value = SnapZone.NONE
    }

    fun applyWindowLayoutPreset(preset: WindowLayoutPreset) {
        val desktopId = activeDesktop()?.id ?: 1L
        val current = _windows.value.filter { it.desktopId == desktopId && it.stateMode != WindowStateMode.MINIMIZED }
        if (current.isEmpty()) {
            showToast("Open a window first to arrange layout")
            return
        }
        val zones = when (preset) {
            WindowLayoutPreset.SPLIT_SCREEN -> listOf(SnapZone.LEFT, SnapZone.RIGHT)
            WindowLayoutPreset.THREE_COLUMN -> listOf(SnapZone.COL_1_3, SnapZone.COL_2_3, SnapZone.COL_3_3)
            WindowLayoutPreset.FOUR_WINDOW -> listOf(SnapZone.TOP_LEFT, SnapZone.TOP_RIGHT, SnapZone.BOTTOM_LEFT, SnapZone.BOTTOM_RIGHT)
            WindowLayoutPreset.CASCADE -> emptyList()
        }
        val sortedIds = current.sortedByDescending { it.zIndex }.map { it.instanceId }
        _windows.value = _windows.value.map { w ->
            val idx = sortedIds.indexOf(w.instanceId)
            if (idx == -1) w
            else if (preset == WindowLayoutPreset.CASCADE) {
                val rect = WindowLayoutEngine.defaultRect(desktopAreaW, desktopAreaH, idx, isPortraitMode)
                w.copy(xDp = rect.xDp, yDp = rect.yDp, widthDp = rect.widthDp, heightDp = rect.heightDp, stateMode = WindowStateMode.NORMAL, snapZone = SnapZone.NONE)
            } else {
                val z = zones[idx % zones.size]
                WindowLayoutEngine.applySnap(w, z, desktopAreaW, desktopAreaH)
            }
        }
        scheduleSnapshotSave()
        showToast("Applied ${preset.label}")
    }

    fun showDesktopToggle() {
        val desktopId = activeDesktop()?.id ?: 1L
        val desktopWins = _windows.value.filter { it.desktopId == desktopId }
        val anyVisible = desktopWins.any { it.stateMode != WindowStateMode.MINIMIZED }
        _windows.value = _windows.value.map { w ->
            if (w.desktopId != desktopId) w
            else w.copy(stateMode = if (anyVisible) WindowStateMode.MINIMIZED else WindowStateMode.NORMAL)
        }
        if (anyVisible) _activeWindowId.value = null
        else _activeWindowId.value = desktopWins.maxByOrNull { it.zIndex }?.instanceId
        scheduleSnapshotSave()
    }

    fun cycleWindowsAltTab() {
        val desktopWins = activeDesktopWindows()
        if (desktopWins.isEmpty()) return
        val ordered = desktopWins.sortedByDescending { it.zIndex }
        val currentIdx = ordered.indexOfFirst { it.instanceId == _activeWindowId.value }
        val next = ordered[(currentIdx + 1) % ordered.size]
        focusWindow(next.instanceId)
    }

    fun handleGlobalShortcut(combo: String): Boolean {
        val normalized = combo.uppercase()
        val bindings = shortcutBindings.value.associateBy { it.comboKey.uppercase() }
        val actionId = bindings[normalized]?.takeIf { it.isEnabled }?.actionId
            ?: when (normalized) {
                "WIN+E" -> "open_explorer"
                "WIN+D" -> "show_desktop"
                "WIN+R" -> "open_run"
                "WIN+L" -> "lock_session"
                "WIN+S" -> "open_search"
                "CTRL+SHIFT+ESC" -> "open_task_mgr"
                "ALT+F4" -> "close_window"
                "ALT+TAB" -> "switch_window"
                else -> null
            } ?: return false

        when (actionId) {
            "open_explorer" -> openApp(OrionAppId.FILE_EXPLORER)
            "show_desktop" -> showDesktopToggle()
            "open_run" -> openRunDialog()
            "lock_session" -> lockSession()
            "open_search" -> toggleStartMenu(focusSearch = true)
            "open_task_mgr" -> openApp(OrionAppId.TASK_MANAGER)
            "close_window" -> _activeWindowId.value?.let { closeWindow(it) }
            "switch_window" -> cycleWindowsAltTab()
            else -> return false
        }
        return true
    }

    fun executeRunCommand(command: String) {
        val clean = command.trim()
        _runDialogOpen.value = false
        if (clean.isEmpty()) return
        val lower = clean.lowercase()
        val appMatch = OrionAppId.entries.firstOrNull {
            it.id == lower || it.shortTitle.lowercase() == lower || it.title.lowercase().contains(lower)
        }
        when {
            appMatch != null -> openApp(appMatch)
            lower == "lock" -> lockSession()
            lower == "desktop" -> showDesktopToggle()
            lower.startsWith("http://") || lower.startsWith("https://") -> openApp(OrionAppId.BROWSER, payloadRef = clean)
            lower.contains(".") && !lower.contains(" ") -> openApp(OrionAppId.BROWSER, payloadRef = "https://$clean")
            lower == "cmd" || lower == "powershell" || lower == "wt" -> openApp(OrionAppId.TERMINAL)
            lower == "explorer" || lower == "files" -> openApp(OrionAppId.FILE_EXPLORER)
            lower == "calc" -> openApp(OrionAppId.CALCULATOR)
            lower == "notepad" || lower == "edit" -> openApp(OrionAppId.TEXT_EDITOR)
            lower == "taskmgr" -> openApp(OrionAppId.TASK_MANAGER)
            lower == "control" || lower == "settings" -> openApp(OrionAppId.SETTINGS)
            else -> showToast("Cannot find '$clean'. Try 'files', 'terminal', 'calc', or a URL.")
        }
    }

    fun updateSettings(transform: (OrionSettingsState) -> OrionSettingsState) {
        viewModelScope.launch { repository.updateSettings(transform) }
    }

    fun setMediaVolume(level: Int) {
        hardwareTelemetry.setMediaVolume(level)
        _telemetry.value = hardwareTelemetry.readSnapshot()
    }

    fun pushNotification(appId: String, title: String, message: String, category: String = "System") {
        if (!settings.value.notificationsEnabled) return
        viewModelScope.launch {
            repository.addNotification(appId, title, message, category)
        }
    }

    fun deleteNotifById(id: Long) {
        viewModelScope.launch { repository.deleteNotification(id) }
    }

    fun clearAllNotifications() {
        viewModelScope.launch { repository.clearNotifications() }
    }

    fun togglePinTaskbar(appId: OrionAppId) {
        val current = storeModules.value.firstOrNull { it.appId == appId.id }
            ?: StoreModuleEntity(appId = appId.id, isInstalled = true, installedVersion = appId.latestVersion)
        viewModelScope.launch {
            repository.upsertStoreModule(current.copy(isPinnedTaskbar = !current.isPinnedTaskbar))
        }
    }

    fun togglePinStart(appId: OrionAppId) {
        val current = storeModules.value.firstOrNull { it.appId == appId.id }
            ?: StoreModuleEntity(appId = appId.id, isInstalled = true, installedVersion = appId.latestVersion)
        viewModelScope.launch {
            repository.upsertStoreModule(current.copy(isPinnedStart = !current.isPinnedStart))
        }
    }

    fun installOrRemoveModule(appId: OrionAppId, install: Boolean) {
        if (!install && appId.isCoreSystem) {
            showToast("${appId.shortTitle} is a core ORION module")
            return
        }
        val current = storeModules.value.firstOrNull { it.appId == appId.id }
            ?: StoreModuleEntity(appId = appId.id, isInstalled = install, installedVersion = appId.latestVersion)
        viewModelScope.launch {
            repository.upsertStoreModule(
                current.copy(isInstalled = install, installedVersion = appId.latestVersion)
            )
            if (!install) {
                _windows.value = _windows.value.filterNot { it.appId == appId }
                scheduleSnapshotSave()
            }
            pushNotification(OrionAppId.STORE.id, if (install) "Module Installed" else "Module Removed", "${appId.title} ${if (install) "is ready to launch." else "was removed from this workspace."}", "Store")
        }
    }

    fun createShortcutOnActiveDesktop(label: String, targetType: String, targetRef: String, folderParentId: Long? = null) {
        val desktopId = activeDesktop()?.id ?: return
        val existingCount = shortcuts.value.count { it.desktopId == desktopId && it.folderParentId == folderParentId }
        viewModelScope.launch {
            repository.addShortcut(
                DesktopShortcutEntity(
                    desktopId = desktopId,
                    label = label.trim().ifEmpty { "New Item" },
                    targetType = targetType,
                    targetRef = targetRef,
                    folderParentId = folderParentId,
                    gridX = (existingCount / 4).toFloat(),
                    gridY = (existingCount % 4).toFloat()
                )
            )
        }
    }

    fun moveShortcut(shortcut: DesktopShortcutEntity, newGridX: Float, newGridY: Float) {
        val snap = settings.value.desktopGridSnap
        val finalX = if (snap) kotlin.math.round(newGridX).coerceAtLeast(0f) else newGridX.coerceAtLeast(0f)
        val finalY = if (snap) kotlin.math.round(newGridY).coerceAtLeast(0f) else newGridY.coerceAtLeast(0f)
        viewModelScope.launch {
            repository.updateShortcut(shortcut.copy(gridX = finalX, gridY = finalY))
        }
    }

    fun renameShortcut(shortcut: DesktopShortcutEntity, newLabel: String) {
        val clean = newLabel.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            repository.updateShortcut(shortcut.copy(label = clean))
        }
    }

    fun deleteShortcut(shortcut: DesktopShortcutEntity) {
        viewModelScope.launch { repository.deleteShortcut(shortcut) }
    }

    fun launchExternalDisplay(hostContext: Context, displayId: Int) {
        val name = activeDesktop()?.name ?: "Personal"
        val ok = externalDisplayManager.launchPresentation(hostContext, displayId, name, activeDesktopWindows().size)
        if (ok) {
            showToast("External desktop presentation launched")
            pushNotification(OrionAppId.SETTINGS.id, "External Display Active", "Secondary desktop output is active on display #$displayId.", "Hardware")
        } else {
            showToast("Could not launch presentation on this display")
        }
    }

    fun dismissExternalDisplay() {
        externalDisplayManager.dismissPresentation()
        showToast("External display disconnected")
    }

    fun setProfilePin(profile: UserProfileEntity, newPin: String?) {
        viewModelScope.launch {
            if (newPin.isNullOrBlank()) {
                repository.upsertProfile(profile.copy(pinSalt = null, pinHash = null))
                showToast("Local PIN removed")
            } else {
                val (salt, hash) = PinSecurity.hashPin(newPin)
                repository.upsertProfile(profile.copy(pinSalt = salt, pinHash = hash))
                showToast("Local PIN saved securely")
            }
        }
    }

    fun createProfile(displayName: String, avatarKey: String = "aurora") {
        val clean = displayName.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val id = repository.upsertProfile(UserProfileEntity(displayName = clean, avatarKey = avatarKey))
            repository.updateSettings { it.copy(activeProfileId = id) }
            showToast("Switched to $clean")
        }
    }

    fun switchProfile(profileId: Long) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(activeProfileId = profileId) }
        }
        showToast("Active profile updated")
    }

    fun updateShortcutBinding(binding: ShortcutBindingEntity) {
        viewModelScope.launch {
            repository.upsertShortcutBinding(binding)
        }
    }

    fun setThemeQuick(preset: ThemePreset) = updateSettings { it.copy(themePreset = preset) }
    fun setPerformanceProfile(profile: PerformanceProfile) = updateSettings {
        it.copy(
            performanceProfile = profile,
            enableGlassTint = profile != PerformanceProfile.BATTERY_SAVER,
            reduceMotion = profile == PerformanceProfile.BATTERY_SAVER
        )
    }

    private fun scheduleSnapshotSave() {
        saveSnapshotJob?.cancel()
        saveSnapshotJob = viewModelScope.launch {
            delay(400L)
            repository.saveWindowSnapshots(_windows.value)
        }
    }
}
