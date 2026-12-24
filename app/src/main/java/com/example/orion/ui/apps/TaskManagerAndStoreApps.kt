package com.example.orion.ui.apps

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.orion.model.OrionAppId
import com.example.orion.model.PerformanceProfile
import com.example.orion.state.OrionOsViewModel
import com.example.orion.ui.shell.OrionAppIconBadge
import com.example.ui.theme.LocalOrionVisuals

@Composable
fun OrionTaskManagerApp(vm: OrionOsViewModel) {
    val visuals = LocalOrionVisuals.current
    val windows by vm.windows.collectAsState()
    val telemetry by vm.telemetry.collectAsState()
    val settings by vm.settings.collectAsState()
    var tab by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            FilterChip(selected = tab == 0, onClick = { tab = 0 }, label = { Text("Processes (${windows.size})") })
            FilterChip(selected = tab == 1, onClick = { tab = 1 }, label = { Text("Performance") })
            Spacer(Modifier.weight(1f))
            Text(
                "Profile: ${settings.performanceProfile.label}",
                style = MaterialTheme.typography.labelSmall,
                color = visuals.highlight
            )
        }

        if (tab == 0) {
            if (windows.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("No active desktop windows.", style = MaterialTheme.typography.bodyMedium, color = visuals.textSecondary)
                }
            } else {
                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(windows.sortedByDescending { it.zIndex }, key = { it.instanceId }) { w ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = visuals.chromeBar.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, visuals.subtleDivider),
                            modifier = Modifier.fillMaxWidth().clickable { vm.focusWindow(w.instanceId) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OrionAppIconBadge(w.appId, size = 32.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(w.title, style = MaterialTheme.typography.labelLarge, color = visuals.textPrimary)
                                    Text("State: ${w.stateMode.id} · Desktop #${w.desktopId}", style = MaterialTheme.typography.bodySmall, color = visuals.textSecondary)
                                }
                                OutlinedButton(onClick = { vm.closeWindow(w.instanceId) }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "End task", modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("End")
                                }
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    val ramPct = if (telemetry.ramTotalMb > 0) telemetry.ramUsedMb.toFloat() / telemetry.ramTotalMb.toFloat() else 0f
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = visuals.chromeBar.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.Memory, contentDescription = null, tint = visuals.highlight)
                                Text("System RAM (${telemetry.ramUsedMb} / ${telemetry.ramTotalMb} MB)", style = MaterialTheme.typography.titleSmall, color = visuals.textPrimary)
                            }
                            LinearProgressIndicator(
                                progress = { ramPct.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                                color = visuals.highlight,
                                trackColor = visuals.subtleDivider
                            )
                            // Live sparkline
                            Canvas(modifier = Modifier.fillMaxWidth().height(64.dp).background(Color.Black.copy(alpha = 0.18f), RoundedCornerShape(8.dp))) {
                                val data = telemetry.ramHistory
                                if (data.size >= 2) {
                                    val path = Path()
                                    val stepX = size.width / (data.size - 1).coerceAtLeast(1)
                                    data.forEachIndexed { idx, v ->
                                        val x = idx * stepX
                                        val y = size.height * (1f - v.coerceIn(0.05f, 0.95f))
                                        if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                                    }
                                    drawPath(path, color = visuals.highlight, style = Stroke(width = 3f))
                                    drawCircle(visuals.accent, radius = 5f, center = Offset((data.size - 1) * stepX, size.height * (1f - data.last().coerceIn(0.05f, 0.95f))))
                                }
                            }
                            Text(
                                "ORION Heap: ${telemetry.jvmUsedMb} / ${telemetry.jvmMaxMb} MB · Low-RAM Flag: ${telemetry.isLowRamDevice}",
                                style = MaterialTheme.typography.labelSmall,
                                color = visuals.textSecondary
                            )
                        }
                    }
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Surface(shape = RoundedCornerShape(14.dp), color = visuals.chromeBar.copy(alpha = 0.55f), modifier = Modifier.weight(1f)) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Rounded.Speed, contentDescription = null, tint = visuals.accent, modifier = Modifier.size(18.dp))
                                    Text("CPU & Display", style = MaterialTheme.typography.labelLarge, color = visuals.textPrimary)
                                }
                                Text("${telemetry.cpuCores} cores (${telemetry.hardwareAbi})", style = MaterialTheme.typography.bodySmall, color = visuals.textSecondary)
                                Text(
                                    if (telemetry.cpuMaxFreqMhz > 0) "Max freq: ${telemetry.cpuMaxFreqMhz} MHz" else "Clock freq: OS restricted",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = visuals.textSecondary
                                )
                                Text("${telemetry.displayWidthPx}×${telemetry.displayHeightPx} @ ${"%.0f".format(telemetry.displayRefreshHz)} Hz", style = MaterialTheme.typography.bodySmall, color = visuals.highlight)
                            }
                        }
                        Surface(shape = RoundedCornerShape(14.dp), color = visuals.chromeBar.copy(alpha = 0.55f), modifier = Modifier.weight(1f)) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(
                                        if (telemetry.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                                        contentDescription = null,
                                        tint = if (telemetry.isCharging) Color(0xFF34D399) else visuals.highlight,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text("Battery", style = MaterialTheme.typography.labelLarge, color = visuals.textPrimary)
                                }
                                Text("${telemetry.batteryPercent}% (${if (telemetry.isCharging) "Charging" else "On Battery"})", style = MaterialTheme.typography.bodySmall, color = visuals.textSecondary)
                                Text("Temp: ${telemetry.batteryTempC}°C · ${telemetry.batteryVoltageMv} mV", style = MaterialTheme.typography.bodySmall, color = visuals.textSecondary)
                                Text("Storage: ${"%.1f".format(telemetry.storageUsedGb)} / ${"%.1f".format(telemetry.storageTotalGb)} GB", style = MaterialTheme.typography.bodySmall, color = visuals.highlight)
                            }
                        }
                    }
                }

                item {
                    Text("Performance Mode", style = MaterialTheme.typography.titleSmall, color = visuals.textPrimary)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        PerformanceProfile.entries.forEach { p ->
                            FilterChip(
                                selected = settings.performanceProfile == p,
                                onClick = { vm.setPerformanceProfile(p) },
                                label = { Text(p.label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OrionStoreApp(vm: OrionOsViewModel) {
    val visuals = LocalOrionVisuals.current
    val modules by vm.storeModules.collectAsState()
    var filterCat by remember { mutableStateOf("All") }
    val categories = listOf("All", "System", "Productivity", "Media", "Internet", "Utilities")
    val moduleMap = remember(modules) { modules.associateBy { it.appId } }
    val visibleApps = remember(filterCat) {
        if (filterCat == "All") OrionAppId.entries
        else OrionAppId.entries.filter { it.category == filterCat }
    }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column {
            Text("ORION Module Store", style = MaterialTheme.typography.titleLarge, color = visuals.textPrimary)
            Text(
                "Manage built-in internal desktop modules safely (no external APKs or dynamic code downloads).",
                style = MaterialTheme.typography.bodySmall,
                color = visuals.textSecondary
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            categories.forEach { cat ->
                FilterChip(selected = filterCat == cat, onClick = { filterCat = cat }, label = { Text(cat, style = MaterialTheme.typography.labelSmall) })
            }
        }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 240.dp),
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(visibleApps, key = { it.id }) { app ->
                val state = moduleMap[app.id]
                val installed = app.isCoreSystem || (state?.isInstalled ?: true)
                val pinned = state?.isPinnedTaskbar ?: false
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = visuals.chromeBar.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, visuals.subtleDivider)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OrionAppIconBadge(app, size = 42.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(app.title, style = MaterialTheme.typography.titleSmall, color = visuals.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${app.category} · v${app.latestVersion} · ${app.sizeMb} MB", style = MaterialTheme.typography.labelSmall, color = visuals.highlight)
                            }
                        }
                        Text(app.description, style = MaterialTheme.typography.bodySmall, color = visuals.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (installed) {
                                Button(onClick = { vm.openApp(app) }) { Text("Open") }
                                OutlinedButton(onClick = { vm.togglePinTaskbar(app) }) {
                                    Text(if (pinned) "Unpin" else "Pin")
                                }
                                if (!app.isCoreSystem) {
                                    IconButton(onClick = { vm.installOrRemoveModule(app, false) }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Remove module", tint = Color(0xFFF87171), modifier = Modifier.size(18.dp))
                                    }
                                }
                            } else {
                                Button(onClick = { vm.installOrRemoveModule(app, true) }) { Text("Install") }
                            }
                        }
                    }
                }
            }
        }
    }
}
