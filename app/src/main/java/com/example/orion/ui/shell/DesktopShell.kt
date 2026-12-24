package com.example.orion.ui.shell

import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.orion.data.DesktopShortcutEntity
import com.example.orion.model.ContextMenuEntry
import com.example.orion.model.DesktopContextMenuState
import com.example.orion.model.ManagedWindow
import com.example.orion.model.OrionAppId
import com.example.orion.model.SettingsCategory
import com.example.orion.model.SnapZone
import com.example.orion.model.TaskbarAlignment
import com.example.orion.model.WindowLayoutPreset
import com.example.orion.model.WindowStateMode
import com.example.orion.state.OrionOsViewModel
import com.example.orion.state.WindowLayoutEngine
import com.example.ui.theme.LocalOrionVisuals
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun OrionDesktopShell(
    vm: OrionOsViewModel,
    windowContentProvider: @Composable (ManagedWindow) -> Unit
) {
    val visuals = LocalOrionVisuals.current
    val density = LocalDensity.current

    val settings by vm.settings.collectAsState()
    val desktops by vm.desktops.collectAsState()
    val shortcuts by vm.shortcuts.collectAsState()
    val windows by vm.windows.collectAsState()
    val activeWindowId by vm.activeWindowId.collectAsState()
    val startMenuOpen by vm.startMenuOpen.collectAsState()
    val startFocusSearch by vm.startMenuFocusSearch.collectAsState()
    val taskViewOpen by vm.taskViewOpen.collectAsState()
    val controlCenterOpen by vm.controlCenterOpen.collectAsState()
    val notifCenterOpen by vm.notificationCenterOpen.collectAsState()
    val runDialogOpen by vm.runDialogOpen.collectAsState()
    val powerMenuOpen by vm.powerMenuOpen.collectAsState()
    val contextMenu by vm.contextMenu.collectAsState()
    val snapPreviewZone by vm.snapPreviewZone.collectAsState()
    val toastMessage by vm.toastMessage.collectAsState()
    val telemetry by vm.telemetry.collectAsState()
    val profiles by vm.profiles.collectAsState()
    val notes by vm.notes.collectAsState()
    val events by vm.events.collectAsState()
    val notifications by vm.notifications.collectAsState()
    val storeModules by vm.storeModules.collectAsState()
    val isLocked by vm.isLocked.collectAsState()

    val activeDesktop = desktops.firstOrNull { it.id == settings.activeDesktopId } ?: desktops.firstOrNull()
    val activeProfile = profiles.firstOrNull { it.id == settings.activeProfileId } ?: profiles.firstOrNull()
    val activeDesktopId = activeDesktop?.id ?: 1L
    val activeDesktopWindows = remember(windows, activeDesktopId) {
        windows.filter { it.desktopId == activeDesktopId }.sortedBy { it.zIndex }
    }
    val hasFullscreenWindow = activeDesktopWindows.any { it.stateMode == WindowStateMode.FULLSCREEN }

    var renameShortcutTarget by remember { mutableStateOf<DesktopShortcutEntity?>(null) }
    var renameText by remember { mutableStateOf("") }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }
    var openFolderShortcut by remember { mutableStateOf<DesktopShortcutEntity?>(null) }

    var taskbarRevealed by remember { mutableStateOf(true) }
    LaunchedEffect(settings.taskbarAutoHide) {
        taskbarRevealed = !settings.taskbarAutoHide
    }

    val wallpaperPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            vm.setWallpaper("custom", uri.toString())
        }
    }

    // Lock screen gate
    if (isLocked) {
        Box(modifier = Modifier.fillMaxSize()) {
            OrionLockScreen(
                wallpaperKey = activeDesktop?.wallpaperKey ?: "aurora",
                wallpaperUri = activeDesktop?.wallpaperUri,
                profile = activeProfile,
                telemetry = telemetry,
                onUnlock = { pin -> vm.unlockSession(pin) }
            )
            if (settings.appBrightness < 0.99f) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = (1f - settings.appBrightness).coerceIn(0f, 0.72f)))
                )
            }
        }
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Wallpaper full-bleed
        WallpaperBackground(
            wallpaperKey = activeDesktop?.wallpaperKey ?: "aurora",
            wallpaperUri = activeDesktop?.wallpaperUri,
            scrimAlpha = if (visuals.isLight) 0.04f else 0.14f
        )

        // Safe-area desktop container
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            val fullW = maxWidth.value
            val fullH = maxHeight.value
            val isPortrait = fullH > fullW
            val taskbarHeightDp = settings.taskbarSize.heightDp
            val showTaskbarBar = !hasFullscreenWindow && (!settings.taskbarAutoHide || taskbarRevealed || startMenuOpen || controlCenterOpen || notifCenterOpen || taskViewOpen)
            val usableH = if (hasFullscreenWindow) fullH else (fullH - (if (showTaskbarBar) taskbarHeightDp + 14f else 8f)).coerceAtLeast(180f)

            LaunchedEffect(fullW, usableH, isPortrait) {
                vm.updateDesktopBounds(fullW, usableH, isPortrait)
            }

            // Desktop canvas (icons + widgets + context menu)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(usableH.dp)
                    .desktopTapAndContext(
                        onTap = { vm.closeAllOverlays() },
                        onContextMenu = { offset ->
                            val xDp = with(density) { offset.x.toDp().value }
                            val yDp = with(density) { offset.y.toDp().value }
                            vm.showContextMenu(
                                DesktopContextMenuState(
                                    xDp = xDp,
                                    yDp = yDp,
                                    title = activeDesktop?.name ?: "Desktop",
                                    items = listOf(
                                        ContextMenuEntry("refresh", "Refresh Desktop") { vm.refreshDesktop() },
                                        ContextMenuEntry("new_folder", "New Folder") {
                                            newFolderName = ""
                                            showNewFolderDialog = true
                                        },
                                        ContextMenuEntry("new_note", "New Note") { vm.openApp(OrionAppId.NOTES) },
                                        ContextMenuEntry("change_wp", "Change Wallpaper", isDividerBefore = true) {
                                            wallpaperPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                        },
                                        ContextMenuEntry("widgets", if (settings.showDesktopWidgets) "Hide Widgets" else "Show Widgets") {
                                            vm.updateSettings { it.copy(showDesktopWidgets = !it.showDesktopWidgets) }
                                        },
                                        ContextMenuEntry("icons", if (settings.showDesktopIcons) "Hide Desktop Icons" else "Show Desktop Icons") {
                                            vm.updateSettings { it.copy(showDesktopIcons = !it.showDesktopIcons) }
                                        },
                                        ContextMenuEntry("split", "Arrange: Split Screen", isDividerBefore = true) {
                                            vm.applyWindowLayoutPreset(WindowLayoutPreset.SPLIT_SCREEN)
                                        },
                                        ContextMenuEntry("desktops", "Manage Virtual Desktops") { vm.toggleTaskView() },
                                        ContextMenuEntry("settings", "Display & Personalization", isDividerBefore = true) {
                                            vm.openApp(OrionAppId.SETTINGS, SettingsCategory.PERSONALIZATION.id)
                                        }
                                    )
                                )
                            )
                        }
                    )
            ) {
                // Desktop Icons Grid (draggable)
                if (settings.showDesktopIcons) {
                    val cellW = (84f * settings.iconScale).coerceIn(72f, 108f)
                    val cellH = (86f * settings.iconScale).coerceIn(76f, 108f)
                    val desktopShortcuts = remember(shortcuts, activeDesktopId) {
                        shortcuts.filter { it.desktopId == activeDesktopId && it.folderParentId == null }
                    }
                    desktopShortcuts.forEach { sc ->
                        key(sc.id) {
                            var dragOffsetX by remember(sc.gridX) { mutableFloatStateOf(sc.gridX * cellW + 12f) }
                            var dragOffsetY by remember(sc.gridY) { mutableFloatStateOf(sc.gridY * cellH + 12f) }
                            val iconHover = remember { MutableInteractionSource() }
                            val isHovered by iconHover.collectIsHoveredAsState()

                            Column(
                                modifier = Modifier
                                    .offset { IntOffset(dragOffsetX.dp.roundToPx(), dragOffsetY.dp.roundToPx()) }
                                    .width(cellW.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (visuals.enableHoverFx && isHovered) Color.White.copy(alpha = 0.14f)
                                        else Color.Transparent
                                    )
                                    .hoverable(iconHover)
                                    .pointerInput(sc.id, cellW, cellH) {
                                        detectDragGestures(
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                dragOffsetX = (dragOffsetX + with(density) { dragAmount.x.toDp().value }).coerceIn(4f, (fullW - cellW).coerceAtLeast(4f))
                                                dragOffsetY = (dragOffsetY + with(density) { dragAmount.y.toDp().value }).coerceIn(4f, (usableH - cellH).coerceAtLeast(4f))
                                            },
                                            onDragEnd = {
                                                vm.moveShortcut(sc, (dragOffsetX - 12f) / cellW, (dragOffsetY - 12f) / cellH)
                                            }
                                        )
                                    }
                                    .desktopTapAndContext(
                                        onTap = {
                                            when (sc.targetType) {
                                                "app" -> OrionAppId.fromId(sc.targetRef)?.let { vm.openApp(it) }
                                                "folder" -> openFolderShortcut = sc
                                                "file" -> vm.openApp(OrionAppId.TEXT_EDITOR, sc.targetRef)
                                            }
                                        },
                                        onDoubleTap = {
                                            when (sc.targetType) {
                                                "app" -> OrionAppId.fromId(sc.targetRef)?.let { vm.openApp(it) }
                                                "folder" -> openFolderShortcut = sc
                                            }
                                        },
                                        onContextMenu = { offset ->
                                            val menuX = dragOffsetX + with(density) { offset.x.toDp().value }
                                            val menuY = dragOffsetY + with(density) { offset.y.toDp().value }
                                            vm.showContextMenu(
                                                DesktopContextMenuState(
                                                    xDp = menuX,
                                                    yDp = menuY,
                                                    title = sc.label,
                                                    items = listOf(
                                                        ContextMenuEntry("open", "Open") {
                                                            when (sc.targetType) {
                                                                "app" -> OrionAppId.fromId(sc.targetRef)?.let { vm.openApp(it) }
                                                                "folder" -> openFolderShortcut = sc
                                                            }
                                                        },
                                                        ContextMenuEntry("rename", "Rename") {
                                                            renameShortcutTarget = sc
                                                            renameText = sc.label
                                                        },
                                                        ContextMenuEntry("pin", "Toggle Pin to Taskbar") {
                                                            if (sc.targetType == "app") {
                                                                OrionAppId.fromId(sc.targetRef)?.let { vm.togglePinTaskbar(it) }
                                                            }
                                                        },
                                                        ContextMenuEntry("delete", "Remove Shortcut", isDestructive = true, isDividerBefore = true) {
                                                            vm.deleteShortcut(sc)
                                                        }
                                                    )
                                                )
                                            )
                                        }
                                    )
                                    .padding(vertical = 6.dp, horizontal = 4.dp)
                                    .testTag("desktop_shortcut_${sc.targetRef}"),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                val appId = OrionAppId.fromId(sc.targetRef)
                                if (sc.targetType == "app" && appId != null) {
                                    OrionAppIconBadge(appId = appId, size = (44f * settings.iconScale).dp)
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size((44f * settings.iconScale).dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color(0xFFEAB308).copy(alpha = 0.88f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Folder, contentDescription = sc.label, tint = Color.White, modifier = Modifier.size(26.dp))
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = sc.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (visuals.isLight) Color(0xFF0F172A) else Color(0xFFF0F5FF),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                // Desktop Widgets (right side on landscape, compact top-right or hidden on tiny portrait)
                if (settings.showDesktopWidgets && !isPortrait) {
                    DesktopWidgetsColumn(
                        telemetry = telemetry,
                        upcomingEventTitle = events.firstOrNull { it.startMillis >= System.currentTimeMillis() - 86400_000L }?.title,
                        onOpenTaskManager = { vm.openApp(OrionAppId.TASK_MANAGER) },
                        onOpenCalendar = { vm.openApp(OrionAppId.CALENDAR) },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 14.dp, end = 16.dp)
                    )
                }

                // Snap preview ghost while dragging window near edge
                if (snapPreviewZone != SnapZone.NONE) {
                    val snapRect = WindowLayoutEngine.snapRect(snapPreviewZone, fullW, usableH)
                    Surface(
                        modifier = Modifier
                            .zIndex(8000f)
                            .offset { IntOffset(snapRect.xDp.dp.roundToPx(), snapRect.yDp.dp.roundToPx()) }
                            .size(snapRect.widthDp.dp, snapRect.heightDp.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = visuals.accent.copy(alpha = 0.22f),
                        border = BorderStroke(2.dp, visuals.highlight)
                    ) {}
                }

                // Managed Window Layer
                activeDesktopWindows.forEach { win ->
                    key(win.instanceId) {
                        ManagedWindowFrame(
                            window = win,
                            isFocused = win.instanceId == activeWindowId,
                            areaWidthDp = fullW,
                            areaHeightDp = usableH,
                            fullAreaHeightDp = fullH,
                            onFocus = { vm.focusWindow(win.instanceId) },
                            onClose = { vm.closeWindow(win.instanceId) },
                            onMinimize = { vm.minimizeWindow(win.instanceId) },
                            onToggleMaximize = { vm.toggleMaximizeWindow(win.instanceId) },
                            onToggleFullscreen = { vm.toggleFullscreenWindow(win.instanceId) },
                            onSnap = { zone -> vm.snapWindow(win.instanceId, zone) },
                            onMoveBy = { dx, dy -> vm.moveWindowBy(win.instanceId, dx, dy) },
                            onResizeBy = { dw, dh -> vm.resizeWindowBy(win.instanceId, dw, dh) },
                            onUpdateSnapPreview = { px, py -> vm.updateSnapPreview(px, py) },
                            onFinishDrag = { px, py -> vm.finishWindowDrag(win.instanceId, px, py) },
                            onTitleContextMenu = { items, mx, my ->
                                vm.showContextMenu(DesktopContextMenuState(mx, my, win.title, items))
                            }
                        ) {
                            windowContentProvider(win)
                        }
                    }
                }
            }

            // Overlays above windows, anchored above taskbar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(usableH.dp)
                    .zIndex(9200f)
            ) {
                StartMenuOverlay(
                    visible = startMenuOpen,
                    focusSearch = startFocusSearch,
                    profile = activeProfile,
                    storeModules = storeModules,
                    notes = notes,
                    searchWorkspaceFiles = { q -> vm.workspaceStorage.searchRecursive(q) },
                    powerMenuOpen = powerMenuOpen,
                    onTogglePowerMenu = { vm.togglePowerMenu() },
                    onLaunchApp = { app, payload -> vm.openApp(app, payload) },
                    onOpenSettingsCategory = { cat -> vm.openApp(OrionAppId.SETTINGS, cat.id) },
                    onRunCommand = { cmd -> vm.executeRunCommand(cmd) },
                    onLock = { vm.lockSession() },
                    onRefreshDesktop = { vm.refreshDesktop(); vm.closeAllOverlays() },
                    onShowDesktop = { vm.showDesktopToggle(); vm.closeAllOverlays() },
                    onDismiss = { vm.closeAllOverlays() }
                )

                ControlCenterOverlay(
                    visible = controlCenterOpen,
                    settings = settings,
                    telemetry = telemetry,
                    onSetVolume = { vm.setMediaVolume(it) },
                    onUpdateSettings = { vm.updateSettings(it) },
                    onOpenSystemIntent = { vm.hardwareTelemetry.openSystemSettings(it) },
                    onOpenSettingsCategory = { cat -> vm.openApp(OrionAppId.SETTINGS, cat.id) },
                    onDismiss = { vm.closeAllOverlays() }
                )

                NotificationCenterOverlay(
                    visible = notifCenterOpen,
                    notifications = notifications,
                    listenerEnabled = vm.hardwareTelemetry.isNotificationListenerEnabled(),
                    onOpenListenerSettings = { vm.hardwareTelemetry.openSystemSettings(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS) },
                    onDeleteNotification = { id -> vm.deleteNotifById(id) },
                    onClearAll = { vm.clearAllNotifications() },
                    onDismiss = { vm.closeAllOverlays() }
                )

                TaskViewOverlay(
                    visible = taskViewOpen,
                    desktops = desktops,
                    activeDesktopId = activeDesktopId,
                    windows = windows,
                    onSwitchDesktop = { vm.switchDesktop(it) },
                    onCreateDesktop = { vm.createDesktop(it) },
                    onDeleteDesktop = { vm.deleteDesktop(it) },
                    onFocusWindow = { vm.focusWindow(it) },
                    onCloseWindow = { vm.closeWindow(it) },
                    onApplyLayout = { vm.applyWindowLayoutPreset(it) },
                    onDismiss = { vm.closeAllOverlays() }
                )

                RunCommandDialog(
                    visible = runDialogOpen,
                    onRun = { vm.executeRunCommand(it) },
                    onDismiss = { vm.dismissRunDialog() }
                )

                contextMenu?.let { menu ->
                    FluentContextMenuOverlay(
                        menu = menu,
                        maxWidthDp = fullW,
                        maxHeightDp = usableH,
                        onDismiss = { vm.dismissContextMenu() }
                    )
                }
            }

            // Floating Taskbar
            if (showTaskbarBar) {
                FloatingTaskbar(
                    settings = settings,
                    storeModules = storeModules,
                    activeDesktopWindows = activeDesktopWindows,
                    activeWindowId = activeWindowId,
                    telemetry = telemetry,
                    unreadNotifCount = notifications.count { !it.isRead },
                    startMenuOpen = startMenuOpen,
                    onStartClick = { vm.toggleStartMenu(false) },
                    onSearchClick = { vm.toggleStartMenu(true) },
                    onTaskViewClick = { vm.toggleTaskView() },
                    onAppClick = { app ->
                        val existing = activeDesktopWindows.firstOrNull { it.appId == app }
                        if (existing == null) vm.openApp(app)
                        else if (existing.instanceId == activeWindowId && existing.stateMode != WindowStateMode.MINIMIZED) vm.minimizeWindow(existing.instanceId)
                        else vm.focusWindow(existing.instanceId)
                    },
                    onTogglePin = { app -> vm.togglePinTaskbar(app) },
                    onCloseAppWindow = { id -> vm.closeWindow(id) },
                    onControlCenterClick = { vm.toggleControlCenter() },
                    onNotificationClick = { vm.toggleNotificationCenter() },
                    onShowDesktopClick = { vm.showDesktopToggle() },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .zIndex(9500f)
                )
            } else if (!hasFullscreenWindow && settings.taskbarAutoHide) {
                // Thin hover/tap strip to reveal auto-hidden taskbar
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth(0.35f)
                        .height(14.dp)
                        .zIndex(9500f)
                        .clickable { taskbarRevealed = true },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(72.dp)
                            .height(4.dp)
                            .background(visuals.highlight.copy(alpha = 0.65f), RoundedCornerShape(2.dp))
                    )
                }
            }

            // Transient toast banner
            AnimatedVisibility(
                visible = toastMessage != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 12.dp)
                    .zIndex(9900f)
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = visuals.glassSurfaceSolid.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, visuals.highlight.copy(alpha = 0.6f)),
                    shadowElevation = 10.dp
                ) {
                    Text(
                        text = toastMessage.orEmpty(),
                        style = MaterialTheme.typography.labelLarge,
                        color = visuals.textPrimary,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // App-level brightness dimmer overlay
        if (settings.appBrightness < 0.99f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = (1f - settings.appBrightness).coerceIn(0f, 0.72f)))
            )
        }
    }

    // Rename shortcut dialog
    renameShortcutTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameShortcutTarget = null },
            title = { Text("Rename Shortcut") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    label = { Text("Label") }
                )
            },
            confirmButton = {
                Button(onClick = {
                    vm.renameShortcut(target, renameText)
                    renameShortcutTarget = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { renameShortcutTarget = null }) { Text("Cancel") }
            }
        )
    }

    // New Desktop Folder dialog
    if (showNewFolderDialog) {
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            title = { Text("New Desktop Folder") },
            text = {
                OutlinedTextField(
                    value = newFolderName,
                    onValueChange = { newFolderName = it },
                    singleLine = true,
                    placeholder = { Text("Folder name") }
                )
            },
            confirmButton = {
                Button(onClick = {
                    val clean = newFolderName.trim().ifEmpty { "New Folder" }
                    vm.createShortcutOnActiveDesktop(clean, "folder", "folder_${System.currentTimeMillis()}")
                    showNewFolderDialog = false
                }) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showNewFolderDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Folder content popover dialog
    openFolderShortcut?.let { folder ->
        val children = shortcuts.filter { it.folderParentId == folder.id }
        AlertDialog(
            onDismissRequest = { openFolderShortcut = null },
            title = { Text(folder.label) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (children.isEmpty()) {
                        Text("This desktop folder is empty. Add shortcuts from the Store or File Explorer.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        children.forEach { child ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        openFolderShortcut = null
                                        OrionAppId.fromId(child.targetRef)?.let { vm.openApp(it) }
                                    }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OrionAppId.fromId(child.targetRef)?.let { OrionAppIconBadge(it, 28.dp) }
                                Text(child.label)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.openApp(OrionAppId.FILE_EXPLORER, "Desktop")
                    openFolderShortcut = null
                }) { Text("Open in Files") }
            },
            dismissButton = {
                TextButton(onClick = { openFolderShortcut = null }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun DesktopWidgetsColumn(
    telemetry: com.example.orion.model.SystemTelemetry,
    upcomingEventTitle: String?,
    onOpenTaskManager: () -> Unit,
    onOpenCalendar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val visuals = LocalOrionVisuals.current
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            delay(30_000L)
        }
    }
    val timeStr = remember(now) { SimpleDateFormat("HH:mm", Locale.getDefault()).format(now) }
    val dateStr = remember(now) { SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(now) }

    Column(
        modifier = modifier.width(204.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Clock widget
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = visuals.glassSurface.copy(alpha = 0.72f),
            border = BorderStroke(1.dp, visuals.windowBorder),
            modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenCalendar)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(timeStr, style = MaterialTheme.typography.headlineMedium, color = visuals.textPrimary, fontWeight = FontWeight.Light)
                Text(dateStr, style = MaterialTheme.typography.bodySmall, color = visuals.highlight)
                if (!upcomingEventTitle.isNullOrBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = visuals.accent, modifier = Modifier.size(13.dp))
                        Text(upcomingEventTitle, style = MaterialTheme.typography.labelSmall, color = visuals.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        // Real telemetry widget
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = visuals.glassSurface.copy(alpha = 0.72f),
            border = BorderStroke(1.dp, visuals.windowBorder),
            modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenTaskManager)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Rounded.Memory, contentDescription = null, tint = visuals.highlight, modifier = Modifier.size(14.dp))
                        Text("System", style = MaterialTheme.typography.labelMedium, color = visuals.textPrimary)
                    }
                    Text("${telemetry.cpuCores} cores", style = MaterialTheme.typography.labelSmall, color = visuals.textSecondary)
                }
                val ramPct = if (telemetry.ramTotalMb > 0) telemetry.ramUsedMb.toFloat() / telemetry.ramTotalMb.toFloat() else 0f
                Text("RAM  ${telemetry.ramUsedMb} / ${telemetry.ramTotalMb} MB", style = MaterialTheme.typography.labelSmall, color = visuals.textSecondary)
                LinearProgressIndicator(
                    progress = { ramPct.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
                    color = visuals.highlight,
                    trackColor = visuals.subtleDivider
                )
                Text(
                    "Display: ${"%.0f".format(telemetry.displayRefreshHz)} Hz · Battery: ${telemetry.batteryPercent}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = visuals.textSecondary
                )
            }
        }
    }
}

@Composable
private fun FloatingTaskbar(
    settings: com.example.orion.model.OrionSettingsState,
    storeModules: List<com.example.orion.data.StoreModuleEntity>,
    activeDesktopWindows: List<ManagedWindow>,
    activeWindowId: String?,
    telemetry: com.example.orion.model.SystemTelemetry,
    unreadNotifCount: Int,
    startMenuOpen: Boolean,
    onStartClick: () -> Unit,
    onSearchClick: () -> Unit,
    onTaskViewClick: () -> Unit,
    onAppClick: (OrionAppId) -> Unit,
    onTogglePin: (OrionAppId) -> Unit,
    onCloseAppWindow: (String) -> Unit,
    onControlCenterClick: () -> Unit,
    onNotificationClick: () -> Unit,
    onShowDesktopClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val visuals = LocalOrionVisuals.current
    val horizontalAlign = when (settings.taskbarAlignment) {
        TaskbarAlignment.LEFT -> Arrangement.Start
        TaskbarAlignment.CENTER -> Arrangement.Center
        TaskbarAlignment.RIGHT -> Arrangement.End
    }

    val pinnedIds = remember(storeModules) {
        val fromDb = storeModules.filter { it.isPinnedTaskbar && it.isInstalled }.mapNotNull { OrionAppId.fromId(it.appId) }
        if (fromDb.isEmpty()) listOf(OrionAppId.FILE_EXPLORER, OrionAppId.BROWSER, OrionAppId.NOTES, OrionAppId.SETTINGS)
        else fromDb
    }
    val taskbarApps = remember(pinnedIds, activeDesktopWindows) {
        (pinnedIds + activeDesktopWindows.map { it.appId }).distinct()
    }

    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            delay(15_000L)
        }
    }
    val timeStr = remember(now) { SimpleDateFormat("HH:mm", Locale.getDefault()).format(now) }
    val dateStr = remember(now) { SimpleDateFormat("M/d", Locale.getDefault()).format(now) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(settings.taskbarSize.heightDp.dp)
            .testTag("floating_taskbar"),
        shape = RoundedCornerShape((settings.taskbarSize.heightDp * 0.42f).dp),
        color = visuals.taskbarSurface,
        border = BorderStroke(1.dp, visuals.windowBorder),
        shadowElevation = 14.dp
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left / Center core taskbar apps
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = horizontalAlign
            ) {
                IconButton(
                    onClick = onStartClick,
                    modifier = Modifier.testTag("taskbar_start_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (startMenuOpen) visuals.accent.copy(alpha = 0.28f) else Color.Transparent),
                        contentAlignment = Alignment.Center
                    ) {
                        OrionLogoMark(size = 24.dp)
                    }
                }
                IconButton(onClick = onSearchClick, modifier = Modifier.testTag("taskbar_search_button")) {
                    Icon(Icons.Rounded.Search, contentDescription = "Search", tint = visuals.textPrimary, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = onTaskViewClick, modifier = Modifier.testTag("taskbar_taskview_button")) {
                    Icon(Icons.Rounded.Layers, contentDescription = "Task View", tint = visuals.textPrimary, modifier = Modifier.size(20.dp))
                }

                Spacer(Modifier.width(4.dp))
                Box(modifier = Modifier.width(1.dp).height(24.dp).background(visuals.subtleDivider))
                Spacer(Modifier.width(4.dp))

                LazyRow(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items(taskbarApps, key = { it.id }) { app ->
                        val matchingWin = activeDesktopWindows.firstOrNull { it.appId == app }
                        val isRunning = matchingWin != null
                        val isActive = matchingWin?.instanceId == activeWindowId && matchingWin?.stateMode != WindowStateMode.MINIMIZED
                        var menuOpen by remember { mutableStateOf(false) }

                        Box {
                            Column(
                                modifier = Modifier
                                    .size(width = 48.dp, height = settings.taskbarSize.heightDp.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isActive) visuals.accent.copy(alpha = 0.22f)
                                        else Color.Transparent
                                    )
                                    .desktopTapAndContext(
                                        onTap = { onAppClick(app) },
                                        onContextMenu = { menuOpen = true }
                                    )
                                    .testTag("taskbar_app_${app.id}"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                OrionAppIconBadge(appId = app, size = (settings.taskbarSize.heightDp * 0.56f).dp)
                                Spacer(Modifier.height(2.dp))
                                Box(
                                    modifier = Modifier
                                        .width(if (isActive) 16.dp else if (isRunning) 6.dp else 0.dp)
                                        .height(3.dp)
                                        .background(if (isActive) visuals.highlight else visuals.textSecondary, RoundedCornerShape(2.dp))
                                )
                            }
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                DropdownMenuItem(
                                    text = { Text(if (isRunning) "Focus ${app.shortTitle}" else "Open ${app.shortTitle}") },
                                    onClick = {
                                        menuOpen = false
                                        onAppClick(app)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (pinnedIds.contains(app)) "Unpin from Taskbar" else "Pin to Taskbar") },
                                    onClick = {
                                        menuOpen = false
                                        onTogglePin(app)
                                    }
                                )
                                if (matchingWin != null) {
                                    DropdownMenuItem(
                                        text = { Text("Close Window", color = MaterialTheme.colorScheme.error) },
                                        onClick = {
                                            menuOpen = false
                                            onCloseAppWindow(matchingWin.instanceId)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Right system tray
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onControlCenterClick)
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .testTag("taskbar_control_center"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (telemetry.isNetworkConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                        contentDescription = telemetry.networkLabel,
                        tint = visuals.textPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Icon(Icons.Rounded.VolumeUp, contentDescription = "Volume", tint = visuals.textPrimary, modifier = Modifier.size(16.dp))
                    Icon(
                        imageVector = if (telemetry.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                        contentDescription = "Battery",
                        tint = if (telemetry.isCharging) Color(0xFF34D399) else visuals.textPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text("${telemetry.batteryPercent}%", style = MaterialTheme.typography.labelSmall, color = visuals.textPrimary)
                }

                // Clock + notification access
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onNotificationClick)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("taskbar_notifications"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(timeStr, style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp), color = visuals.textPrimary, fontWeight = FontWeight.SemiBold)
                        Text(dateStr, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = visuals.textSecondary)
                    }
                    Box {
                        Icon(Icons.Rounded.Notifications, contentDescription = "Notifications", tint = visuals.textPrimary, modifier = Modifier.size(17.dp))
                        if (unreadNotifCount > 0) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .align(Alignment.TopEnd)
                                    .clip(CircleShape)
                                    .background(visuals.highlight)
                            )
                        }
                    }
                }

                // Thin Show Desktop corner button
                Box(
                    modifier = Modifier
                        .width(10.dp)
                        .height(28.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .clickable(onClick = onShowDesktopClick)
                        .background(visuals.subtleDivider)
                )
            }
        }
    }
}
