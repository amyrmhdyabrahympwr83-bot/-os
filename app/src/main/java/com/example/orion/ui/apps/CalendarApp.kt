package com.example.orion.ui.apps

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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.orion.data.CalendarEventEntity
import com.example.orion.state.OrionOsViewModel
import com.example.ui.theme.LocalOrionVisuals
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class CalViewMode(val label: String) { DAY("Day"), WEEK("Week"), MONTH("Month") }

@Composable
fun OrionCalendarApp(vm: OrionOsViewModel) {
    val visuals = LocalOrionVisuals.current
    val scope = rememberCoroutineScope()
    val events by vm.events.collectAsState()

    var mode by remember { mutableStateOf(CalViewMode.MONTH) }
    var monthOffset by remember { mutableIntStateOf(0) }
    var selectedDayMillis by remember { mutableStateOf(startOfDay(System.currentTimeMillis())) }
    var showAddDialog by remember { mutableStateOf(false) }

    val displayMonthCal = remember(monthOffset) {
        Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, monthOffset)
        }
    }
    val monthTitle = remember(displayMonthCal) {
        SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(displayMonthCal.time)
    }

    val daysInMonth = remember(displayMonthCal) {
        val c = displayMonthCal.clone() as Calendar
        val firstDow = c.get(Calendar.DAY_OF_WEEK) - 1
        val maxDay = c.getActualMaximum(Calendar.DAY_OF_MONTH)
        val cells = mutableListOf<Long?>()
        repeat(firstDow) { cells.add(null) }
        for (d in 1..maxDay) {
            c.set(Calendar.DAY_OF_MONTH, d)
            cells.add(startOfDay(c.timeInMillis))
        }
        cells
    }

    val selectedDayEvents = remember(events, selectedDayMillis) {
        events.filter { startOfDay(it.startMillis) == selectedDayMillis }
    }

    Row(modifier = Modifier.fillMaxSize().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(modifier = Modifier.weight(1.5f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { monthOffset-- }) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous month", tint = visuals.textPrimary)
                    }
                    Text(monthTitle, style = MaterialTheme.typography.titleMedium, color = visuals.textPrimary)
                    IconButton(onClick = { monthOffset++ }) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next month", tint = visuals.textPrimary)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    CalViewMode.entries.forEach { m ->
                        FilterChip(selected = mode == m, onClick = { mode = m }, label = { Text(m.label, style = MaterialTheme.typography.labelSmall) })
                    }
                }
            }

            when (mode) {
                CalViewMode.MONTH -> {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        listOf("S", "M", "T", "W", "T", "F", "S").forEach { d ->
                            Text(d, style = MaterialTheme.typography.labelSmall, color = visuals.textSecondary, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                        }
                    }
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(7),
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(daysInMonth) { cellMillis ->
                            if (cellMillis == null) {
                                Box(Modifier.height(42.dp))
                            } else {
                                val cal = Calendar.getInstance().apply { timeInMillis = cellMillis }
                                val dayNum = cal.get(Calendar.DAY_OF_MONTH)
                                val isSel = cellMillis == selectedDayMillis
                                val isToday = cellMillis == startOfDay(System.currentTimeMillis())
                                val hasEvt = events.any { startOfDay(it.startMillis) == cellMillis }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = when {
                                        isSel -> visuals.accent.copy(alpha = 0.36f)
                                        isToday -> visuals.chromeBar
                                        else -> Color.Transparent
                                    },
                                    border = if (isSel || isToday) BorderStroke(1.dp, visuals.highlight) else null,
                                    modifier = Modifier.height(42.dp).clickable { selectedDayMillis = cellMillis }
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                        Text("$dayNum", style = MaterialTheme.typography.labelMedium, color = visuals.textPrimary)
                                        if (hasEvt) Box(Modifier.size(5.dp).clip(CircleShape).background(visuals.highlight))
                                    }
                                }
                            }
                        }
                    }
                }
                CalViewMode.WEEK -> {
                    val weekDays = remember(selectedDayMillis) {
                        (0..6).map { offset -> selectedDayMillis + (offset - 3) * 86_400_000L }
                    }
                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(weekDays) { d ->
                            val label = SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(d))
                            val dayEvts = events.filter { startOfDay(it.startMillis) == d }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (d == selectedDayMillis) visuals.accent.copy(alpha = 0.22f) else visuals.chromeBar.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth().clickable { selectedDayMillis = d }
                            ) {
                                Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(label, style = MaterialTheme.typography.labelLarge, color = visuals.textPrimary)
                                    Text(
                                        if (dayEvts.isEmpty()) "Free" else "${dayEvts.size} event(s)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (dayEvts.isEmpty()) visuals.textSecondary else visuals.highlight
                                    )
                                }
                            }
                        }
                    }
                }
                CalViewMode.DAY -> {
                    val dayStr = SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(Date(selectedDayMillis))
                    Text(dayStr, style = MaterialTheme.typography.titleSmall, color = visuals.highlight)
                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(selectedDayEvents, key = { it.id }) { e ->
                            val timeStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(e.startMillis))
                            Surface(shape = RoundedCornerShape(12.dp), color = visuals.chromeBar.copy(alpha = 0.55f), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("$timeStr · ${e.title}", style = MaterialTheme.typography.titleSmall, color = visuals.textPrimary)
                                    if (e.description.isNotBlank()) Text(e.description, style = MaterialTheme.typography.bodySmall, color = visuals.textSecondary)
                                }
                            }
                        }
                        if (selectedDayEvents.isEmpty()) {
                            item {
                                Text("No events scheduled for this day.", style = MaterialTheme.typography.bodySmall, color = visuals.textSecondary, modifier = Modifier.padding(vertical = 20.dp))
                            }
                        }
                    }
                }
            }
        }

        // Right agenda panel
        Surface(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            shape = RoundedCornerShape(16.dp),
            color = visuals.chromeBar.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, visuals.subtleDivider)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(selectedDayMillis)),
                        style = MaterialTheme.typography.titleMedium,
                        color = visuals.textPrimary
                    )
                    Button(onClick = { showAddDialog = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Event")
                    }
                }
                if (selectedDayEvents.isEmpty()) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("No events on this day", style = MaterialTheme.typography.bodySmall, color = visuals.textSecondary)
                    }
                } else {
                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(selectedDayEvents, key = { it.id }) { evt ->
                            val t = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(evt.startMillis))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = visuals.glassSurfaceSolid.copy(alpha = 0.65f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(evt.title, style = MaterialTheme.typography.labelLarge, color = visuals.textPrimary, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("$t${if (evt.location.isNotBlank()) " · ${evt.location}" else ""}", style = MaterialTheme.typography.bodySmall, color = visuals.highlight)
                                        if (evt.description.isNotBlank()) Text(evt.description, style = MaterialTheme.typography.bodySmall, color = visuals.textSecondary, maxLines = 2)
                                    }
                                    IconButton(onClick = { scope.launch { vm.repository.deleteEvent(evt) } }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete event", tint = Color(0xFFF87171), modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var title by remember { mutableStateOf("") }
        var location by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("New Calendar Event") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true)
                    OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Location (optional)") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Notes (optional)") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    val start = selectedDayMillis + 10 * 3600_000L
                    scope.launch {
                        vm.repository.upsertEvent(
                            CalendarEventEntity(
                                title = title.trim().ifEmpty { "Untitled Event" },
                                description = desc.trim(),
                                location = location.trim(),
                                startMillis = start,
                                endMillis = start + 3600_000L
                            )
                        )
                    }
                    showAddDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Cancel") } }
        )
    }
}

private fun startOfDay(millis: Long): Long {
    val c = Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return c.timeInMillis
}
