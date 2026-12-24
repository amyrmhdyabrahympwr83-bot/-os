package com.example.orion.ui.shell

import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DisplaySettings
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.orion.data.NoteEntity
import com.example.orion.data.NotificationEntity
import com.example.orion.data.StoreModuleEntity
import com.example.orion.data.UserProfileEntity
import com.example.orion.data.VirtualDesktopEntity
import com.example.orion.model.ManagedWindow
import com.example.orion.model.OrientationPolicy
import com.example.orion.model.OrionAppId
import com.example.orion.model.OrionSettingsState
import com.example.orion.model.SettingsCategory
import com.example.orion.model.SystemTelemetry
import com.example.orion.model.ThemePreset
import com.example.orion.model.WindowLayoutPreset
import com.example.orion.system.WorkspaceEntry
import com.example.ui.theme.LocalOrionVisuals
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun StartMenuOverlay(
    visible: Boolean,
    focusSearch: Boolean,
    profile: UserProfileEntity?,
    storeModules: List<StoreModuleEntity>,
    notes: List<NoteEntity>,
    searchWorkspaceFiles: (String) -> List<WorkspaceEntry>,
    powerMenuOpen: Boolean,
    onTogglePowerMenu: () -> Unit,
    onLaunchApp: (OrionAppId, String?) -> Unit,
    onOpenSettingsCategory: (SettingsCategory) -> Unit,
    onRunCommand: (String) -> Unit,
    onLock: () -> Unit,
    onRefreshDesktop: () -> Unit,
    onShowDesktop: () -> Unit,
    onDismiss: () -> Unit
) {
    val visuals = LocalOrionVisuals.current
    var query by remember { mutableStateOf("") }
    var showAllApps by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(visible, focusSearch) {
        if (!visible) {
            query = ""
            showAllApps = false
        } else if (focusSearch) {
            try {
                focusRequester.requestFocus()
            } catch (_: Exception) {}
        }
    }

    val installedMap = remember(storeModules) { storeModules.associateBy { it.appId } }
    val installedApps = remember(installedMap) {
        OrionAppId.entries.filter { app ->
            app.isCoreSystem || (installedMap[app.id]?.isInstalled ?: true)
        }
    }
    val pinnedApps = remember(installedApps, installedMap) {
        installedApps.filter { installedMap[it.id]?.isPinnedStart ?: true }
    }

    val q = query.trim().lowercase()
    val matchingApps = remember(q, installedApps) {
        if (q.isEmpty()) emptyList()
        else installedApps.filter {
            it.title.lowercase().contains(q) || it.shortTitle.lowercase().contains(q) || it.category.lowercase().contains(q)
        }
    }
    val matchingNotes = remember(q, notes) {
        if (q.isEmpty()) emptyList()
        else notes.filter { it.title.lowercase().contains(q) || it.content.lowercase().contains(q) }.take(4)
    }
    val matchingFiles = remember(q) {
        if (q.length < 2) emptyList() else searchWorkspaceFiles(q).take(4)
    }
    val matchingSettings = remember(q) {
        if (q.isEmpty()) emptyList()
        else SettingsCategory.entries.filter { it.label.lowercase().contains(q) }.take(4)
    }
    val systemCommands = remember(q) {
        val cmds = listOf("lock" to "Lock ORION Session", "desktop" to "Toggle Show Desktop", "refresh" to "Refresh Desktop", "taskmgr" to "Open Task Manager", "calc" to "Open Calculator")
        if (q.isEmpty()) emptyList() else cmds.filter { it.first.contains(q) || it.second.lowercase().contains(q) }
    }

    AnimatedVisibility(
        visible = visible,
        enter = if (visuals.reduceMotion) fadeIn() else fadeIn() + slideInVertically { it / 8 },
        exit = if (visuals.reduceMotion) fadeOut() else fadeOut() + slideOutVertically { it / 8 }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(interactionSource = null, indication = null, onClick = onDismiss)
                .padding(bottom = 12.dp, start = 12.dp, end = 12.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                modifier = Modifier
                    .widthIn(min = 320.dp, max = 560.dp)
                    .heightIn(max = 460.dp)
                    .fillMaxWidth()
                    .clickable(interactionSource = null, indication = null) {}
                    .testTag("start_menu_panel"),
                shape = RoundedCornerShape(22.dp),
                color = visuals.glassSurfaceSolid.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, visuals.activeWindowBorder.copy(alpha = 0.55f)),
                shadowElevation = 22.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Search box
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Search apps, files, notes, settings, or commands...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = visuals.highlight) },
                        trailingIcon = {
                            if (query.isNotEmpty()) {
                                IconButton(onClick = { query = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .focusRequester(focusRequester)
                            .testTag("start_search_input")
                    )

                    if (q.isNotEmpty()) {
                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            contentPadding = PaddingValues(bottom = 10.dp)
                        ) {
                            if (matchingApps.isNotEmpty()) {
                                item { Text("Applications", style = MaterialTheme.typography.labelMedium, color = visuals.highlight) }
                                items(matchingApps) { app ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { onLaunchApp(app, null) }
                                            .padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        OrionAppIconBadge(app, size = 32.dp)
                                        Column {
                                            Text(app.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = visuals.textPrimary)
                                            Text(app.category, style = MaterialTheme.typography.bodySmall, color = visuals.textSecondary)
                                        }
                                    }
                                }
                            }
                            if (matchingNotes.isNotEmpty()) {
                                item { Text("Recent Notes", style = MaterialTheme.typography.labelMedium, color = visuals.highlight, modifier = Modifier.padding(top = 6.dp)) }
                                items(matchingNotes) { note ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { onLaunchApp(OrionAppId.NOTES, note.id.toString()) }
                                            .padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(Icons.Rounded.Description, contentDescription = null, tint = visuals.accent, modifier = Modifier.size(22.dp))
                                        Text(note.title, style = MaterialTheme.typography.bodyMedium, color = visuals.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                            if (matchingFiles.isNotEmpty()) {
                                item { Text("Workspace Files", style = MaterialTheme.typography.labelMedium, color = visuals.highlight, modifier = Modifier.padding(top = 6.dp)) }
                                items(matchingFiles) { entry ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                if (entry.isDirectory) onLaunchApp(OrionAppId.FILE_EXPLORER, entry.relativePath)
                                                else onLaunchApp(OrionAppId.TEXT_EDITOR, entry.relativePath)
                                            }
                                            .padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        OrionAppIconBadge(if (entry.isDirectory) OrionAppId.FILE_EXPLORER else OrionAppId.TEXT_EDITOR, size = 28.dp)
                                        Column {
                                            Text(entry.name, style = MaterialTheme.typography.bodyMedium, color = visuals.textPrimary)
                                            Text(entry.relativePath, style = MaterialTheme.typography.bodySmall, color = visuals.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                            if (matchingSettings.isNotEmpty()) {
                                item { Text("Settings", style = MaterialTheme.typography.labelMedium, color = visuals.highlight, modifier = Modifier.padding(top = 6.dp)) }
                                items(matchingSettings) { cat ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { onOpenSettingsCategory(cat) }
                                            .padding(horizontal = 8.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(Icons.Rounded.Settings, contentDescription = null, tint = visuals.textSecondary, modifier = Modifier.size(20.dp))
                                        Text("Settings · ${cat.label}", style = MaterialTheme.typography.bodyMedium, color = visuals.textPrimary)
                                    }
                                }
                            }
                            if (systemCommands.isNotEmpty()) {
                                item { Text("System Commands", style = MaterialTheme.typography.labelMedium, color = visuals.highlight, modifier = Modifier.padding(top = 6.dp)) }
                                items(systemCommands) { (cmd, label) ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                when (cmd) {
                                                    "lock" -> onLock()
                                                    "desktop" -> onShowDesktop()
                                                    "refresh" -> onRefreshDesktop()
                                                    else -> onRunCommand(cmd)
                                                }
                                            }
                                            .padding(horizontal = 8.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(label, style = MaterialTheme.typography.bodyMedium, color = visuals.textPrimary)
                                        Text(cmd, style = MaterialTheme.typography.labelSmall, color = visuals.highlight)
                                    }
                                }
                            }
                            if (matchingApps.isEmpty() && matchingNotes.isEmpty() && matchingFiles.isEmpty() && matchingSettings.isEmpty() && systemCommands.isEmpty()) {
                                item {
                                    Text(
                                        text = "No local results for '$query'",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = visuals.textSecondary,
                                        modifier = Modifier.padding(vertical = 20.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        // Header row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (showAllApps) "All Applications" else "Pinned & Recommended",
                                style = MaterialTheme.typography.titleSmall,
                                color = visuals.textPrimary
                            )
                            TextButton(onClick = { showAllApps = !showAllApps }) {
                                Text(if (showAllApps) "Back to Pinned" else "All Apps (${installedApps.size})")
                            }
                        }

                        val displayApps = if (showAllApps) installedApps else pinnedApps
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 84.dp),
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .heightIn(min = 120.dp, max = 230.dp)
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(vertical = 6.dp)
                        ) {
                            items(displayApps, key = { it.id }) { app ->
                                Column(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onLaunchApp(app, null) }
                                        .padding(vertical = 8.dp, horizontal = 4.dp)
                                        .testTag("start_app_${app.id}"),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    OrionAppIconBadge(appId = app, size = 40.dp)
                                    Spacer(Modifier.height(5.dp))
                                    Text(
                                        text = app.shortTitle,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = visuals.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }

                        if (!showAllApps && notes.isNotEmpty()) {
                            HorizontalDivider(color = visuals.subtleDivider, modifier = Modifier.padding(horizontal = 16.dp))
                            Text(
                                text = "Recent Documents",
                                style = MaterialTheme.typography.labelMedium,
                                color = visuals.textSecondary,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .padding(bottom = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                notes.take(2).forEach { note ->
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { onLaunchApp(OrionAppId.NOTES, note.id.toString()) },
                                        color = visuals.chromeBar.copy(alpha = 0.65f),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(Icons.Rounded.Description, contentDescription = null, tint = visuals.highlight, modifier = Modifier.size(18.dp))
                                            Text(note.title, style = MaterialTheme.typography.bodySmall, color = visuals.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Bottom bar: profile + settings + power menu
                    HorizontalDivider(color = visuals.subtleDivider)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(visuals.chromeBar.copy(alpha = 0.55f))
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onOpenSettingsCategory(SettingsCategory.ACCOUNTS) }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(visuals.accent, visuals.highlight))),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                            Text(profile?.displayName ?: "Orion User", style = MaterialTheme.typography.labelLarge, color = visuals.textPrimary)
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { onOpenSettingsCategory(SettingsCategory.SYSTEM) }) {
                                Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = visuals.textPrimary)
                            }
                            Box {
                                IconButton(
                                    onClick = onTogglePowerMenu,
                                    modifier = Modifier.testTag("start_power_button")
                                ) {
                                    Icon(Icons.Rounded.PowerSettingsNew, contentDescription = "Power menu", tint = Color(0xFFF87171))
                                }
                                if (powerMenuOpen) {
                                    Surface(
                                        modifier = Modifier.padding(top = 48.dp).align(Alignment.BottomEnd),
                                        shape = RoundedCornerShape(12.dp),
                                        color = visuals.glassSurfaceSolid,
                                        border = BorderStroke(1.dp, visuals.windowBorder),
                                        shadowElevation = 12.dp
                                    ) {
                                        Column(modifier = Modifier.width(168.dp).padding(4.dp)) {
                                            PowerMenuItem(Icons.Rounded.Lock, "Lock Session") { onLock() }
                                            PowerMenuItem(Icons.Rounded.Refresh, "Refresh Desktop") { onRefreshDesktop() }
                                            PowerMenuItem(Icons.Rounded.Close, "Show Desktop") { onShowDesktop() }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PowerMenuItem(icon: ImageVector, label: String, onClick: () -> Unit) {
    val visuals = LocalOrionVisuals.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 42.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(icon, contentDescription = null, tint = visuals.textPrimary, modifier = Modifier.size(16.dp))
        Text(label, style = MaterialTheme.typography.bodySmall, color = visuals.textPrimary)
    }
}

@Composable
fun TaskViewOverlay(
    visible: Boolean,
    desktops: List<VirtualDesktopEntity>,
    activeDesktopId: Long,
    windows: List<ManagedWindow>,
    onSwitchDesktop: (Long) -> Unit,
    onCreateDesktop: (String) -> Unit,
    onDeleteDesktop: (VirtualDesktopEntity) -> Unit,
    onFocusWindow: (String) -> Unit,
    onCloseWindow: (String) -> Unit,
    onApplyLayout: (WindowLayoutPreset) -> Unit,
    onDismiss: () -> Unit
) {
    val visuals = LocalOrionVisuals.current
    var newName by remember { mutableStateOf("") }
    var showCreate by remember { mutableStateOf(false) }

    AnimatedVisibility(visible = visible, enter = fadeIn(), exit = fadeOut()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xC2050912))
                .clickable(interactionSource = null, indication = null, onClick = onDismiss)
                .padding(20.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Header + Layout presets
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Task View & Virtual Desktops",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        WindowLayoutPreset.entries.forEach { preset ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White.copy(alpha = 0.12f),
                                modifier = Modifier.clickable {
                                    onApplyLayout(preset)
                                    onDismiss()
                                }
                            ) {
                                Text(
                                    preset.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close Task View", tint = Color.White)
                        }
                    }
                }

                // Active desktop open windows
                val activeWins = windows.filter { it.desktopId == activeDesktopId }
                if (activeWins.isEmpty()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("No open windows on this desktop", style = MaterialTheme.typography.titleMedium, color = Color.White.copy(alpha = 0.7f))
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 180.dp),
                        modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(activeWins, key = { it.instanceId }) { w ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = visuals.glassSurfaceSolid.copy(alpha = 0.90f),
                                border = BorderStroke(1.dp, visuals.activeWindowBorder.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .height(118.dp)
                                    .clickable {
                                        onFocusWindow(w.instanceId)
                                        onDismiss()
                                    }
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize().padding(12.dp),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OrionAppIconBadge(w.appId, size = 26.dp)
                                            Text(w.title, style = MaterialTheme.typography.labelLarge, color = visuals.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        IconButton(onClick = { onCloseWindow(w.instanceId) }) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Close", tint = visuals.textSecondary, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    Text(
                                        text = "State: ${w.stateMode.id.replaceFirstChar { it.uppercase() }}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = visuals.highlight
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom strip: virtual desktops
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xCC0E1729),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    LazyRow(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(desktops, key = { it.id }) { desk ->
                            val isActive = desk.id == activeDesktopId
                            val count = windows.count { it.desktopId == desk.id }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isActive) visuals.accent.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.08f),
                                border = BorderStroke(
                                    if (isActive) 2.dp else 1.dp,
                                    if (isActive) visuals.highlight else Color.White.copy(alpha = 0.16f)
                                ),
                                modifier = Modifier
                                    .width(154.dp)
                                    .height(74.dp)
                                    .clickable { onSwitchDesktop(desk.id) }
                            ) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    WallpaperBackground(desk.wallpaperKey, desk.wallpaperUri, scrimAlpha = 0.40f)
                                    Column(
                                        modifier = Modifier.fillMaxSize().padding(10.dp),
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(desk.name, style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                            if (desktops.size > 1) {
                                                Icon(
                                                    Icons.Rounded.Close,
                                                    contentDescription = "Delete desktop",
                                                    tint = Color.White.copy(alpha = 0.8f),
                                                    modifier = Modifier
                                                        .size(16.dp)
                                                        .clickable { onDeleteDesktop(desk) }
                                                )
                                            }
                                        }
                                        Text("$count window(s)", style = MaterialTheme.typography.bodySmall, color = Color(0xFFBAE6FD))
                                    }
                                }
                            }
                        }

                        item {
                            if (showCreate) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedTextField(
                                        value = newName,
                                        onValueChange = { newName = it },
                                        placeholder = { Text("Desktop name") },
                                        singleLine = true,
                                        modifier = Modifier.width(150.dp)
                                    )
                                    Button(onClick = {
                                        onCreateDesktop(newName)
                                        newName = ""
                                        showCreate = false
                                    }) { Text("Add") }
                                }
                            } else {
                                OutlinedButton(
                                    onClick = { showCreate = true },
                                    modifier = Modifier.height(74.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White)
                                    Spacer(Modifier.width(4.dp))
                                    Text("New Desktop", color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ControlCenterOverlay(
    visible: Boolean,
    settings: OrionSettingsState,
    telemetry: SystemTelemetry,
    onSetVolume: (Int) -> Unit,
    onUpdateSettings: ((OrionSettingsState) -> OrionSettingsState) -> Unit,
    onOpenSystemIntent: (String) -> Unit,
    onOpenSettingsCategory: (SettingsCategory) -> Unit,
    onDismiss: () -> Unit
) {
    val visuals = LocalOrionVisuals.current
    AnimatedVisibility(
        visible = visible,
        enter = if (visuals.reduceMotion) fadeIn() else fadeIn() + slideInVertically { it / 10 },
        exit = if (visuals.reduceMotion) fadeOut() else fadeOut() + slideOutVertically { it / 10 }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(interactionSource = null, indication = null, onClick = onDismiss)
                .padding(12.dp),
            contentAlignment = Alignment.BottomEnd
        ) {
            Surface(
                modifier = Modifier
                    .widthIn(min = 290.dp, max = 356.dp)
                    .clickable(interactionSource = null, indication = null) {}
                    .testTag("control_center_panel"),
                shape = RoundedCornerShape(22.dp),
                color = visuals.glassSurfaceSolid.copy(alpha = 0.95f),
                border = BorderStroke(1.dp, visuals.windowBorder),
                shadowElevation = 20.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Control Center", style = MaterialTheme.typography.titleMedium, color = visuals.textPrimary)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { onOpenSettingsCategory(SettingsCategory.DISPLAY) }) {
                                Icon(Icons.Rounded.Tune, contentDescription = "Settings", tint = visuals.textSecondary, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = onDismiss) {
                                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = visuals.textSecondary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    // Quick tiles grid (2 rows x 3)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        QuickToggleTile(Icons.Rounded.Wifi, telemetry.networkLabel, telemetry.isWifiConnected, Modifier.weight(1f)) {
                            onOpenSystemIntent(Settings.ACTION_WIFI_SETTINGS)
                        }
                        QuickToggleTile(Icons.Rounded.Bluetooth, "Bluetooth", false, Modifier.weight(1f)) {
                            onOpenSystemIntent(Settings.ACTION_BLUETOOTH_SETTINGS)
                        }
                        QuickToggleTile(Icons.Rounded.AirplanemodeActive, "Airplane", false, Modifier.weight(1f)) {
                            onOpenSystemIntent(Settings.ACTION_AIRPLANE_MODE_SETTINGS)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        QuickToggleTile(Icons.Rounded.DarkMode, if (settings.themePreset == ThemePreset.LIGHT) "Light" else "Dark", settings.themePreset != ThemePreset.LIGHT, Modifier.weight(1f)) {
                            onUpdateSettings {
                                it.copy(themePreset = if (it.themePreset == ThemePreset.LIGHT) ThemePreset.MIDNIGHT else ThemePreset.LIGHT)
                            }
                        }
                        QuickToggleTile(Icons.Rounded.DoNotDisturbOn, "DND", settings.dndEnabled, Modifier.weight(1f)) {
                            onUpdateSettings { it.copy(dndEnabled = !it.dndEnabled) }
                        }
                        val nextRot = when (settings.orientationPolicy) {
                            OrientationPolicy.LANDSCAPE_DEFAULT -> OrientationPolicy.AUTO
                            OrientationPolicy.AUTO -> OrientationPolicy.PORTRAIT
                            OrientationPolicy.PORTRAIT -> OrientationPolicy.LANDSCAPE_DEFAULT
                        }
                        QuickToggleTile(
                            Icons.Rounded.ScreenRotation,
                            when (settings.orientationPolicy) {
                                OrientationPolicy.LANDSCAPE_DEFAULT -> "Land."
                                OrientationPolicy.AUTO -> "Auto"
                                OrientationPolicy.PORTRAIT -> "Port."
                            },
                            settings.orientationPolicy == OrientationPolicy.AUTO,
                            Modifier.weight(1f)
                        ) {
                            onUpdateSettings { it.copy(orientationPolicy = nextRot) }
                        }
                    }

                    // Brightness (app overlay level)
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.Brightness6, contentDescription = null, tint = visuals.highlight, modifier = Modifier.size(16.dp))
                                Text("Desktop Brightness", style = MaterialTheme.typography.labelMedium, color = visuals.textSecondary)
                            }
                            Text("${(settings.appBrightness * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = visuals.textPrimary)
                        }
                        Slider(
                            value = settings.appBrightness,
                            onValueChange = { v -> onUpdateSettings { it.copy(appBrightness = v) } },
                            valueRange = 0.25f..1.0f
                        )
                    }

                    // Volume (real Android AudioManager media stream)
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = visuals.highlight, modifier = Modifier.size(16.dp))
                                Text("Media Volume", style = MaterialTheme.typography.labelMedium, color = visuals.textSecondary)
                            }
                            Text("${telemetry.mediaVolume} / ${telemetry.mediaMaxVolume}", style = MaterialTheme.typography.labelSmall, color = visuals.textPrimary)
                        }
                        Slider(
                            value = telemetry.mediaVolume.toFloat(),
                            onValueChange = { v -> onSetVolume(v.toInt()) },
                            valueRange = 0f..telemetry.mediaMaxVolume.coerceAtLeast(1).toFloat()
                        )
                    }

                    HorizontalDivider(color = visuals.subtleDivider)

                    // Real battery & display shortcut row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(
                                imageVector = if (telemetry.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                                contentDescription = null,
                                tint = if (telemetry.isCharging) Color(0xFF34D399) else visuals.textPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                "${telemetry.batteryPercent}% · ${telemetry.batteryTempC}°C",
                                style = MaterialTheme.typography.labelMedium,
                                color = visuals.textPrimary
                            )
                        }
                        TextButton(onClick = { onOpenSystemIntent(Settings.ACTION_DISPLAY_SETTINGS) }) {
                            Icon(Icons.Rounded.DisplaySettings, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Display")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickToggleTile(
    icon: ImageVector,
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val visuals = LocalOrionVisuals.current
    Surface(
        modifier = modifier
            .height(58.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        color = if (active) visuals.accent.copy(alpha = 0.28f) else visuals.chromeBar.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, if (active) visuals.highlight else visuals.subtleDivider),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = label, tint = if (active) visuals.highlight else visuals.textPrimary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.height(3.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = visuals.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun NotificationCenterOverlay(
    visible: Boolean,
    notifications: List<NotificationEntity>,
    listenerEnabled: Boolean,
    onOpenListenerSettings: () -> Unit,
    onDeleteNotification: (Long) -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val visuals = LocalOrionVisuals.current
    var selectedCategory by remember { mutableStateOf("All") }
    val categories = listOf("All", "System", "Android", "Store", "Hardware")
    val filtered = remember(notifications, selectedCategory) {
        if (selectedCategory == "All") notifications else notifications.filter { it.category == selectedCategory }
    }

    AnimatedVisibility(visible = visible, enter = fadeIn(), exit = fadeOut()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(interactionSource = null, indication = null, onClick = onDismiss)
                .padding(12.dp),
            contentAlignment = Alignment.BottomEnd
        ) {
            Surface(
                modifier = Modifier
                    .widthIn(min = 290.dp, max = 360.dp)
                    .fillMaxHeight(0.84f)
                    .clickable(interactionSource = null, indication = null) {}
                    .testTag("notification_center_panel"),
                shape = RoundedCornerShape(22.dp),
                color = visuals.glassSurfaceSolid.copy(alpha = 0.95f),
                border = BorderStroke(1.dp, visuals.windowBorder),
                shadowElevation = 20.dp
            ) {
                Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Notifications, contentDescription = null, tint = visuals.highlight)
                            Text("Notifications", style = MaterialTheme.typography.titleMedium, color = visuals.textPrimary)
                        }
                        Row {
                            IconButton(onClick = onClearAll) {
                                Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear all", tint = visuals.textSecondary, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = onDismiss) {
                                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = visuals.textSecondary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    if (!listenerEnabled) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = visuals.accent.copy(alpha = 0.14f),
                            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "Mirror Android notifications?",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = visuals.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = onOpenListenerSettings) {
                                    Text("Enable")
                                }
                            }
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                        items(categories) { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    if (filtered.isEmpty()) {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Text("No notifications in $selectedCategory", style = MaterialTheme.typography.bodyMedium, color = visuals.textSecondary)
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(filtered, key = { it.id }) { n ->
                                val timeText = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(n.timestamp))
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = visuals.chromeBar.copy(alpha = 0.58f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(n.title, style = MaterialTheme.typography.labelLarge, color = visuals.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text("${n.category} · $timeText", style = MaterialTheme.typography.labelSmall, color = visuals.textSecondary)
                                                IconButton(onClick = { onDeleteNotification(n.id) }) {
                                                    Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = visuals.textSecondary, modifier = Modifier.size(14.dp))
                                                }
                                            }
                                        }
                                        Text(n.message, style = MaterialTheme.typography.bodySmall, color = visuals.textSecondary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RunCommandDialog(
    visible: Boolean,
    onRun: (String) -> Unit,
    onDismiss: () -> Unit
) {
    if (!visible) return
    val visuals = LocalOrionVisuals.current
    var command by remember { mutableStateOf("") }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(interactionSource = null, indication = null, onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(min = 300.dp, max = 420.dp)
                .clickable(interactionSource = null, indication = null) {},
            shape = RoundedCornerShape(20.dp),
            color = visuals.glassSurfaceSolid,
            border = BorderStroke(1.dp, visuals.activeWindowBorder),
            shadowElevation = 20.dp
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Run ORION Command", style = MaterialTheme.typography.titleMedium, color = visuals.textPrimary)
                Text(
                    "Type an app name (files, terminal, calc, browser), command (lock, desktop), or URL.",
                    style = MaterialTheme.typography.bodySmall,
                    color = visuals.textSecondary
                )
                OutlinedTextField(
                    value = command,
                    onValueChange = { command = it },
                    placeholder = { Text("e.g. terminal, calc, wikipedia.org") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { onRun(command) },
                        colors = ButtonDefaults.buttonColors(containerColor = visuals.accent)
                    ) { Text("Run") }
                }
            }
        }
    }
}
