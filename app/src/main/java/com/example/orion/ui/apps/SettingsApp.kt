package com.example.orion.ui.apps

import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.orion.model.CuratedWallpapers
import com.example.orion.model.OrientationPolicy
import com.example.orion.model.PerformanceProfile
import com.example.orion.model.PointerStyle
import com.example.orion.model.SettingsCategory
import com.example.orion.model.TaskbarAlignment
import com.example.orion.model.TaskbarSize
import com.example.orion.model.ThemePreset
import com.example.orion.state.OrionOsViewModel
import com.example.orion.system.WorkspaceStorage
import com.example.ui.theme.LocalOrionVisuals

@Composable
fun OrionSettingsApp(vm: OrionOsViewModel, initialCategoryId: String?) {
    val visuals = LocalOrionVisuals.current
    val context = LocalContext.current
    val settings by vm.settings.collectAsState()
    val telemetry by vm.telemetry.collectAsState()
    val profiles by vm.profiles.collectAsState()
    val bindings by vm.shortcutBindings.collectAsState()
    val storeModules by vm.storeModules.collectAsState()
    val externalDisplays by vm.externalDisplays.collectAsState()
    val activePresentationId by vm.activePresentationDisplayId.collectAsState()

    val startCat = remember(initialCategoryId) {
        SettingsCategory.entries.firstOrNull { it.id == initialCategoryId } ?: SettingsCategory.SYSTEM
    }
    var selected by remember(initialCategoryId) { mutableStateOf(startCat) }

    val wpPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) vm.setWallpaper("custom", uri.toString())
    }

    Row(modifier = Modifier.fillMaxSize()) {
        // 19-category sidebar
        LazyColumn(
            modifier = Modifier
                .width(188.dp)
                .fillMaxHeight()
                .background(visuals.chromeBar.copy(alpha = 0.48f))
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            items(SettingsCategory.entries) { cat ->
                val active = cat == selected
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (active) visuals.accent.copy(alpha = 0.28f) else Color.Transparent)
                        .clickable { selected = cat }
                        .padding(horizontal = 10.dp, vertical = 9.dp)
                ) {
                    Text(
                        cat.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (active) visuals.textPrimary else visuals.textSecondary,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }

        // Detail pane
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(selected.label, style = MaterialTheme.typography.headlineMedium, color = visuals.textPrimary)
            HorizontalDivider(color = visuals.subtleDivider)

            when (selected) {
                SettingsCategory.SYSTEM -> {
                    SettingsInfoCard("Host Device", "${telemetry.deviceManufacturer} ${telemetry.deviceModel} · Android ${telemetry.androidVersion} (API ${telemetry.sdkInt})")
                    SettingsInfoCard("Performance Optimization", "Runtime hardware detection configures memory-safe defaults for Redmi 14C MediaTek devices.")
                    Text("Performance Profile", style = MaterialTheme.typography.titleSmall, color = visuals.textPrimary)
                    PerformanceProfile.entries.forEach { p ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (settings.performanceProfile == p) visuals.accent.copy(alpha = 0.22f) else visuals.chromeBar.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, if (settings.performanceProfile == p) visuals.highlight else visuals.subtleDivider),
                            modifier = Modifier.fillMaxWidth().clickable { vm.setPerformanceProfile(p) }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(p.label, style = MaterialTheme.typography.labelLarge, color = visuals.textPrimary)
                                Text(p.summary, style = MaterialTheme.typography.bodySmall, color = visuals.textSecondary)
                            }
                        }
                    }
                    SettingsSwitchRow("Live telemetry polling", settings.telemetryPollingEnabled) {
                        vm.updateSettings { s -> s.copy(telemetryPollingEnabled = it) }
                    }
                }

                SettingsCategory.DISPLAY -> {
                    SettingsInfoCard("Primary Display", "${telemetry.displayWidthPx} × ${telemetry.displayHeightPx} px @ ${"%.1f".format(telemetry.displayRefreshHz)} Hz")
                    Text("Orientation Policy", style = MaterialTheme.typography.titleSmall, color = visuals.textPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OrientationPolicy.entries.forEach { pol ->
                            FilterChip(
                                selected = settings.orientationPolicy == pol,
                                onClick = { vm.updateSettings { s -> s.copy(orientationPolicy = pol) } },
                                label = { Text(pol.label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    Text("Desktop Brightness Overlay (${(settings.appBrightness * 100).toInt()}%)", style = MaterialTheme.typography.labelLarge, color = visuals.textPrimary)
                    Slider(
                        value = settings.appBrightness,
                        onValueChange = { v -> vm.updateSettings { s -> s.copy(appBrightness = v) } },
                        valueRange = 0.25f..1.0f
                    )
                    OutlinedButton(onClick = { vm.hardwareTelemetry.openSystemSettings(Settings.ACTION_DISPLAY_SETTINGS) }) {
                        Text("Open Android Display Settings")
                    }
                }

                SettingsCategory.PERSONALIZATION -> {
                    Text("Theme Preset", style = MaterialTheme.typography.titleSmall, color = visuals.textPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        ThemePreset.entries.forEach { preset ->
                            FilterChip(
                                selected = settings.themePreset == preset,
                                onClick = { vm.updateSettings { s -> s.copy(themePreset = preset) } },
                                label = { Text(preset.label.substringBefore(" "), style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    Text("Custom Theme Accent", style = MaterialTheme.typography.labelLarge, color = visuals.textPrimary)
                    val accents = listOf(0xFF3B82F6L, 0xFF22D3EEL, 0xFF10B981L, 0xFF8B5CF6L, 0xFFF59E0BL, 0xFFEC4899L)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        accents.forEach { argb ->
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color(argb.toInt()))
                                    .clickable {
                                        vm.updateSettings { s -> s.copy(themePreset = ThemePreset.CUSTOM, customAccentArgb = argb) }
                                    }
                            )
                        }
                    }
                    Text("Glass Opacity (${(settings.glassOpacity * 100).toInt()}%)", style = MaterialTheme.typography.labelLarge, color = visuals.textPrimary)
                    Slider(value = settings.glassOpacity, onValueChange = { v -> vm.updateSettings { s -> s.copy(glassOpacity = v) } }, valueRange = 0.45f..1.0f)
                    Text("Window Corner Radius (${settings.cornerRadiusDp.toInt()} dp)", style = MaterialTheme.typography.labelLarge, color = visuals.textPrimary)
                    Slider(value = settings.cornerRadiusDp, onValueChange = { v -> vm.updateSettings { s -> s.copy(cornerRadiusDp = v) } }, valueRange = 4f..28f)
                    SettingsSwitchRow("Show window borders", settings.windowBorderEnabled) {
                        vm.updateSettings { s -> s.copy(windowBorderEnabled = it) }
                    }
                    Text("Wallpapers", style = MaterialTheme.typography.titleSmall, color = visuals.textPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CuratedWallpapers.forEach { wp ->
                            FilterChip(selected = false, onClick = { vm.setWallpaper(wp.key) }, label = { Text(wp.title, style = MaterialTheme.typography.labelSmall) })
                        }
                    }
                    OutlinedButton(onClick = { wpPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                        Text("Pick Custom Wallpaper")
                    }
                }

                SettingsCategory.DESKTOP -> {
                    SettingsSwitchRow("Show desktop shortcuts", settings.showDesktopIcons) {
                        vm.updateSettings { s -> s.copy(showDesktopIcons = it) }
                    }
                    SettingsSwitchRow("Show desktop widgets", settings.showDesktopWidgets) {
                        vm.updateSettings { s -> s.copy(showDesktopWidgets = it) }
                    }
                    SettingsSwitchRow("Snap shortcuts to grid", settings.desktopGridSnap) {
                        vm.updateSettings { s -> s.copy(desktopGridSnap = it) }
                    }
                    Text("Icon Scale (${(settings.iconScale * 100).toInt()}%)", style = MaterialTheme.typography.labelLarge, color = visuals.textPrimary)
                    Slider(value = settings.iconScale, onValueChange = { v -> vm.updateSettings { s -> s.copy(iconScale = v) } }, valueRange = 0.8f..1.25f)
                }

                SettingsCategory.TASKBAR -> {
                    Text("Alignment", style = MaterialTheme.typography.titleSmall, color = visuals.textPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TaskbarAlignment.entries.forEach { al ->
                            FilterChip(
                                selected = settings.taskbarAlignment == al,
                                onClick = { vm.updateSettings { s -> s.copy(taskbarAlignment = al) } },
                                label = { Text(al.label) }
                            )
                        }
                    }
                    Text("Taskbar Size", style = MaterialTheme.typography.titleSmall, color = visuals.textPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TaskbarSize.entries.forEach { sz ->
                            FilterChip(
                                selected = settings.taskbarSize == sz,
                                onClick = { vm.updateSettings { s -> s.copy(taskbarSize = sz) } },
                                label = { Text(sz.label) }
                            )
                        }
                    }
                    Text("Taskbar Opacity (${(settings.taskbarOpacity * 100).toInt()}%)", style = MaterialTheme.typography.labelLarge, color = visuals.textPrimary)
                    Slider(value = settings.taskbarOpacity, onValueChange = { v -> vm.updateSettings { s -> s.copy(taskbarOpacity = v) } }, valueRange = 0.45f..1.0f)
                    SettingsSwitchRow("Auto-hide taskbar", settings.taskbarAutoHide) {
                        vm.updateSettings { s -> s.copy(taskbarAutoHide = it) }
                    }
                }

                SettingsCategory.APPLICATIONS -> {
                    SettingsInfoCard("Installed ORION Modules", "${storeModules.count { it.isInstalled }} active built-in modules.")
                    Button(onClick = { vm.openApp(com.example.orion.model.OrionAppId.STORE) }) { Text("Open ORION Store") }
                    OutlinedButton(onClick = { vm.hardwareTelemetry.openAppDetails() }) { Text("Android App Info") }
                }

                SettingsCategory.STORAGE -> {
                    SettingsInfoCard("Host Device Storage", "${"%.1f".format(telemetry.storageUsedGb)} GB used of ${"%.1f".format(telemetry.storageTotalGb)} GB")
                    SettingsInfoCard("ORION Workspace Usage", WorkspaceStorage.formatBytes(vm.workspaceStorage.totalWorkspaceSizeBytes()) + " in authorized app storage.")
                    OutlinedButton(onClick = { vm.hardwareTelemetry.openSystemSettings(Settings.ACTION_INTERNAL_STORAGE_SETTINGS) }) {
                        Text("Open Android Storage Settings")
                    }
                }

                SettingsCategory.SOUND -> {
                    Text("Media Volume (${telemetry.mediaVolume} / ${telemetry.mediaMaxVolume})", style = MaterialTheme.typography.labelLarge, color = visuals.textPrimary)
                    Slider(
                        value = telemetry.mediaVolume.toFloat(),
                        onValueChange = { vm.setMediaVolume(it.toInt()) },
                        valueRange = 0f..telemetry.mediaMaxVolume.coerceAtLeast(1).toFloat()
                    )
                    SettingsSwitchRow("ORION UI sound effects", settings.soundEffectsEnabled) {
                        vm.updateSettings { s -> s.copy(soundEffectsEnabled = it) }
                    }
                    OutlinedButton(onClick = { vm.hardwareTelemetry.openSystemSettings(Settings.ACTION_SOUND_SETTINGS) }) {
                        Text("Open Android Sound Settings")
                    }
                }

                SettingsCategory.NOTIFICATIONS -> {
                    SettingsSwitchRow("Enable ORION notifications", settings.notificationsEnabled) {
                        vm.updateSettings { s -> s.copy(notificationsEnabled = it) }
                    }
                    SettingsSwitchRow("Show notification previews", settings.showNotificationPreviews) {
                        vm.updateSettings { s -> s.copy(showNotificationPreviews = it) }
                    }
                    SettingsSwitchRow("Bridge Android notifications (requires permission)", settings.systemNotifListenerOptIn) {
                        vm.updateSettings { s -> s.copy(systemNotifListenerOptIn = it) }
                    }
                    val granted = vm.hardwareTelemetry.isNotificationListenerEnabled()
                    SettingsInfoCard("Android Listener Status", if (granted) "Connected and authorized" else "Not enabled in Android Settings")
                    OutlinedButton(onClick = { vm.hardwareTelemetry.openSystemSettings(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS) }) {
                        Text("Manage Notification Access")
                    }
                }

                SettingsCategory.PRIVACY -> {
                    SettingsInfoCard("Local-Only Privacy", "All notes, files, profiles, and browser history stay on your device. No broad storage permissions are requested.")
                    OutlinedButton(onClick = { vm.hardwareTelemetry.openSystemSettings(Settings.ACTION_PRIVACY_SETTINGS) }) {
                        Text("Open Android Privacy Settings")
                    }
                }

                SettingsCategory.SECURITY -> {
                    val activeProf = profiles.firstOrNull { it.id == settings.activeProfileId } ?: profiles.firstOrNull()
                    var pinDraft by remember { mutableStateOf("") }
                    SettingsSwitchRow("Open ORION lock screen on launch", settings.lockOnLaunch) {
                        vm.updateSettings { s -> s.copy(lockOnLaunch = it) }
                    }
                    SettingsInfoCard(
                        "Local Session PIN",
                        if (!activeProf?.pinHash.isNullOrBlank()) "Configured (salted PBKDF2 hash). Note: does not replace Android's device lock screen."
                        else "Not set. Add a 4–6 digit PIN below to lock your ORION session."
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = pinDraft,
                            onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) pinDraft = it },
                            label = { Text("4–6 digit PIN") },
                            singleLine = true,
                            modifier = Modifier.width(180.dp)
                        )
                        Button(onClick = {
                            if (activeProf != null && pinDraft.length >= 4) {
                                vm.setProfilePin(activeProf, pinDraft)
                                pinDraft = ""
                            } else {
                                vm.showToast("Enter at least 4 digits")
                            }
                        }) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Set PIN")
                        }
                        if (!activeProf?.pinHash.isNullOrBlank()) {
                            OutlinedButton(onClick = { vm.setProfilePin(activeProf!!, null) }) { Text("Remove") }
                        }
                    }
                }

                SettingsCategory.ACCOUNTS -> {
                    var newProfName by remember { mutableStateOf("") }
                    profiles.forEach { p ->
                        val active = p.id == settings.activeProfileId
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) visuals.accent.copy(alpha = 0.22f) else visuals.chromeBar.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth().clickable { vm.switchProfile(p.id) }
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Column {
                                    Text(p.displayName, style = MaterialTheme.typography.titleSmall, color = visuals.textPrimary)
                                    Text(if (!p.pinHash.isNullOrBlank()) "PIN Protected" else "No PIN", style = MaterialTheme.typography.bodySmall, color = visuals.textSecondary)
                                }
                                if (active) Icon(Icons.Rounded.CheckCircle, contentDescription = "Active", tint = visuals.highlight)
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = newProfName, onValueChange = { newProfName = it }, label = { Text("New profile name") }, singleLine = true, modifier = Modifier.weight(1f))
                        Button(onClick = {
                            vm.createProfile(newProfName)
                            newProfName = ""
                        }) {
                            Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add")
                        }
                    }
                }

                SettingsCategory.ACCESSIBILITY -> {
                    SettingsSwitchRow("Reduce motion & animations", settings.reduceMotion) {
                        vm.updateSettings { s -> s.copy(reduceMotion = it) }
                    }
                    SettingsSwitchRow("High-contrast window borders", settings.highContrastBorders) {
                        vm.updateSettings { s -> s.copy(highContrastBorders = it) }
                    }
                    Text("UI Text Scale (${(settings.fontScaleMultiplier * 100).toInt()}%)", style = MaterialTheme.typography.labelLarge, color = visuals.textPrimary)
                    Slider(value = settings.fontScaleMultiplier, onValueChange = { v -> vm.updateSettings { s -> s.copy(fontScaleMultiplier = v) } }, valueRange = 0.85f..1.25f)
                }

                SettingsCategory.BATTERY -> {
                    SettingsInfoCard("Live Battery Status", "${telemetry.batteryPercent}% · ${if (telemetry.isCharging) "Charging" else "Discharging"} · ${telemetry.batteryTempC}°C · ${telemetry.batteryVoltageMv} mV")
                    Button(onClick = { vm.setPerformanceProfile(PerformanceProfile.BATTERY_SAVER) }) { Text("Enable Battery Saver Profile") }
                    OutlinedButton(onClick = { vm.hardwareTelemetry.openSystemSettings(Settings.ACTION_BATTERY_SAVER_SETTINGS) }) {
                        Text("Android Battery Settings")
                    }
                }

                SettingsCategory.LANGUAGE -> {
                    Text("Preferred Locale", style = MaterialTheme.typography.titleSmall, color = visuals.textPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("en" to "English", "es" to "Español", "de" to "Deutsch", "fr" to "Français").forEach { (code, name) ->
                            FilterChip(
                                selected = settings.languageCode == code,
                                onClick = { vm.updateSettings { s -> s.copy(languageCode = code) } },
                                label = { Text(name) }
                            )
                        }
                    }
                    OutlinedButton(onClick = { vm.hardwareTelemetry.openSystemSettings(Settings.ACTION_LOCALE_SETTINGS) }) {
                        Text("Android Language Settings")
                    }
                }

                SettingsCategory.KEYBOARD -> {
                    Text("Hardware Keyboard Shortcuts", style = MaterialTheme.typography.titleSmall, color = visuals.textPrimary)
                    bindings.forEach { b ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(b.label, style = MaterialTheme.typography.bodyMedium, color = visuals.textPrimary)
                                Text(b.comboKey, style = MaterialTheme.typography.labelSmall, color = visuals.highlight)
                            }
                            Switch(checked = b.isEnabled, onCheckedChange = { vm.updateShortcutBinding(b.copy(isEnabled = it)) })
                        }
                    }
                }

                SettingsCategory.MOUSE -> {
                    Text("Pointer Style", style = MaterialTheme.typography.titleSmall, color = visuals.textPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PointerStyle.entries.forEach { st ->
                            FilterChip(
                                selected = settings.pointerStyle == st,
                                onClick = { vm.updateSettings { s -> s.copy(pointerStyle = st) } },
                                label = { Text(st.label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    Text("Pointer Scale (${(settings.pointerScale * 100).toInt()}%)", style = MaterialTheme.typography.labelLarge, color = visuals.textPrimary)
                    Slider(value = settings.pointerScale, onValueChange = { v -> vm.updateSettings { s -> s.copy(pointerScale = v) } }, valueRange = 0.75f..1.6f)
                    SettingsSwitchRow("Mouse hover glow effects", settings.enableMouseHoverFx) {
                        vm.updateSettings { s -> s.copy(enableMouseHoverFx = it) }
                    }
                }

                SettingsCategory.EXTERNAL_DISPLAYS -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { vm.externalDisplayManager.refreshDisplays() }) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Scan Displays")
                        }
                        OutlinedButton(onClick = { vm.hardwareTelemetry.openSystemSettings(Settings.ACTION_CAST_SETTINGS) }) {
                            Icon(Icons.Rounded.Cast, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Wireless Cast")
                        }
                    }
                    if (externalDisplays.isEmpty()) {
                        SettingsInfoCard(
                            "No External Display Detected",
                            "This device currently reports only its built-in screen. Many budget phones (including Redmi 14C) do not support native wired USB-C DisplayPort video output. Use Wireless Cast above or a compatible wireless display receiver; ORION will automatically detect and launch Presentation Mode when a real secondary display connects."
                        )
                    } else {
                        externalDisplays.forEach { d ->
                            val isActive = activePresentationId == d.displayId
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = visuals.chromeBar.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(d.name, style = MaterialTheme.typography.titleSmall, color = visuals.textPrimary)
                                        Text("${d.widthPx}×${d.heightPx} @ ${"%.0f".format(d.refreshHz)} Hz · Presentation: ${d.isPresentationSupported}", style = MaterialTheme.typography.bodySmall, color = visuals.highlight)
                                    }
                                    if (isActive) {
                                        OutlinedButton(onClick = { vm.dismissExternalDisplay() }) { Text("Disconnect") }
                                    } else {
                                        Button(onClick = { vm.launchExternalDisplay(context, d.displayId) }) { Text("Launch Desktop") }
                                    }
                                }
                            }
                        }
                    }
                }

                SettingsCategory.ABOUT -> {
                    SettingsInfoCard("ORION OS 12", "Version 1.0 · Codename: ORION · Native Kotlin & Jetpack Compose Desktop Environment")
                    SettingsInfoCard("Runtime Hardware Summary", "Device: ${telemetry.deviceManufacturer} ${telemetry.deviceModel}\nRAM: ${telemetry.ramTotalMb} MB\nCPU Cores: ${telemetry.cpuCores}\nABI: ${telemetry.hardwareAbi}\nDisplay: ${telemetry.displayWidthPx}×${telemetry.displayHeightPx} @ ${"%.0f".format(telemetry.displayRefreshHz)} Hz")
                    SettingsInfoCard("Known Platform Limitations", "No root, no bootloader unlock, no firmware modification. System settings requiring privileged Android signatures open the corresponding HyperOS/Android Settings screen. Terminal runs strictly inside authorized app-private workspace storage.")
                }
            }
        }
    }
}

@Composable
private fun SettingsInfoCard(title: String, body: String) {
    val visuals = LocalOrionVisuals.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = visuals.chromeBar.copy(alpha = 0.52f),
        border = BorderStroke(1.dp, visuals.subtleDivider),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = visuals.highlight)
            Text(body, style = MaterialTheme.typography.bodySmall, color = visuals.textPrimary)
        }
    }
}

@Composable
private fun SettingsSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val visuals = LocalOrionVisuals.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = visuals.textPrimary, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
