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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FindReplace
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orion.data.NoteEntity
import com.example.orion.state.OrionOsViewModel
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalOrionVisuals
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun OrionNotesApp(vm: OrionOsViewModel, initialNoteId: Long?) {
    val visuals = LocalOrionVisuals.current
    val scope = rememberCoroutineScope()
    val notes by vm.notes.collectAsState()
    var search by remember { mutableStateOf("") }
    var selectedFolder by remember { mutableStateOf("All") }
    var selectedNoteId by remember { mutableStateOf(initialNoteId) }

    val activeNote = remember(notes, selectedNoteId) {
        notes.firstOrNull { it.id == selectedNoteId } ?: notes.firstOrNull()
    }

    var titleDraft by remember(activeNote?.id) { mutableStateOf(activeNote?.title.orEmpty()) }
    var contentDraft by remember(activeNote?.id) { mutableStateOf(activeNote?.content.orEmpty()) }
    var folderDraft by remember(activeNote?.id) { mutableStateOf(activeNote?.folder ?: "General") }
    var colorDraft by remember(activeNote?.id) { mutableStateOf(activeNote?.colorTag ?: "blue") }
    var saveStatus by remember { mutableStateOf("Saved") }

    // Auto-save debounced
    LaunchedEffect(activeNote?.id, titleDraft, contentDraft, folderDraft, colorDraft) {
        val current = activeNote ?: return@LaunchedEffect
        if (titleDraft != current.title || contentDraft != current.content || folderDraft != current.folder || colorDraft != current.colorTag) {
            saveStatus = "Saving..."
            delay(500L)
            vm.repository.upsertNote(
                current.copy(
                    title = titleDraft.ifBlank { "Untitled Note" },
                    content = contentDraft,
                    folder = folderDraft.ifBlank { "General" },
                    colorTag = colorDraft,
                    updatedAt = System.currentTimeMillis()
                )
            )
            saveStatus = "Auto-saved"
        }
    }

    val folders = remember(notes) { listOf("All") + notes.map { it.folder }.distinct().sorted() }
    val filtered = remember(notes, search, selectedFolder) {
        notes.filter { n ->
            (selectedFolder == "All" || n.folder == selectedFolder) &&
                (search.isBlank() || n.title.contains(search, true) || n.content.contains(search, true))
        }
    }

    Row(modifier = Modifier.fillMaxSize()) {
        // Sidebar note list
        Column(
            modifier = Modifier
                .width(210.dp)
                .fillMaxHeight()
                .background(visuals.chromeBar.copy(alpha = 0.45f))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Notes (${filtered.size})", style = MaterialTheme.typography.titleSmall, color = visuals.textPrimary)
                IconButton(onClick = {
                    scope.launch {
                        val newId = vm.repository.upsertNote(
                            NoteEntity(title = "New Note", content = "", folder = if (selectedFolder == "All") "General" else selectedFolder)
                        )
                        selectedNoteId = newId
                    }
                }) {
                    Icon(Icons.Rounded.Add, contentDescription = "New note", tint = visuals.highlight)
                }
            }
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search notes", style = MaterialTheme.typography.bodySmall) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(16.dp)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                folders.take(3).forEach { f ->
                    FilterChip(
                        selected = selectedFolder == f,
                        onClick = { selectedFolder = f },
                        label = { Text(f, style = MaterialTheme.typography.labelSmall, maxLines = 1) }
                    )
                }
            }
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(filtered, key = { it.id }) { n ->
                    val isSel = activeNote?.id == n.id
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSel) visuals.accent.copy(alpha = 0.24f) else visuals.glassSurfaceSolid.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, if (isSel) visuals.highlight else Color.Transparent),
                        modifier = Modifier.fillMaxWidth().clickable { selectedNoteId = n.id }
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(Modifier.size(8.dp).clip(CircleShape).background(tagColor(n.colorTag)))
                                Text(n.title, style = MaterialTheme.typography.labelLarge, color = visuals.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                if (n.isPinned) Icon(Icons.Rounded.PushPin, contentDescription = "Pinned", tint = visuals.highlight, modifier = Modifier.size(12.dp))
                            }
                            Text(
                                n.content.lineSequence().firstOrNull().orEmpty().ifBlank { "Empty note" },
                                style = MaterialTheme.typography.bodySmall,
                                color = visuals.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Editor pane
        if (activeNote == null) {
            Box(modifier = Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                Button(onClick = {
                    scope.launch {
                        selectedNoteId = vm.repository.upsertNote(NoteEntity(title = "New Note", content = ""))
                    }
                }) { Text("Create Your First Note") }
            }
        } else {
            Column(modifier = Modifier.weight(1f).fillMaxHeight().padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { contentDraft += "\n# Heading" }) {
                            Icon(Icons.Rounded.Title, contentDescription = "Heading", tint = visuals.textPrimary, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { contentDraft += " **bold**" }) {
                            Icon(Icons.Rounded.FormatBold, contentDescription = "Bold", tint = visuals.textPrimary, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { contentDraft += " *italic*" }) {
                            Icon(Icons.Rounded.FormatItalic, contentDescription = "Italic", tint = visuals.textPrimary, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { contentDraft += "\n- Item" }) {
                            Icon(Icons.Rounded.FormatListBulleted, contentDescription = "Bullet list", tint = visuals.textPrimary, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { contentDraft += "\n[ ] Task" }) {
                            Icon(Icons.Rounded.CheckBox, contentDescription = "Checklist", tint = visuals.textPrimary, modifier = Modifier.size(18.dp))
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("blue", "cyan", "emerald", "amber").forEach { tag ->
                            Box(
                                modifier = Modifier
                                    .size(if (colorDraft == tag) 18.dp else 13.dp)
                                    .clip(CircleShape)
                                    .background(tagColor(tag))
                                    .clickable { colorDraft = tag }
                            )
                        }
                        IconButton(onClick = {
                            scope.launch { vm.repository.upsertNote(activeNote.copy(isPinned = !activeNote.isPinned)) }
                        }) {
                            Icon(Icons.Rounded.PushPin, contentDescription = "Pin", tint = if (activeNote.isPinned) visuals.highlight else visuals.textSecondary, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = {
                            scope.launch {
                                vm.repository.deleteNote(activeNote)
                                selectedNoteId = null
                            }
                        }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = Color(0xFFF87171), modifier = Modifier.size(18.dp))
                        }
                    }
                }
                HorizontalDivider(color = visuals.subtleDivider)
                TextField(
                    value = titleDraft,
                    onValueChange = { titleDraft = it },
                    placeholder = { Text("Note title") },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.titleLarge.copy(color = visuals.textPrimary),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                TextField(
                    value = contentDraft,
                    onValueChange = { contentDraft = it },
                    placeholder = { Text("Write notes, checklists, or ideas...") },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = visuals.textPrimary),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    ),
                    modifier = Modifier.weight(1f).fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val words = contentDraft.trim().split(Regex("\\s+")).count { it.isNotEmpty() }
                    Text("$words words · Folder: $folderDraft", style = MaterialTheme.typography.labelSmall, color = visuals.textSecondary)
                    val stamp = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(activeNote.updatedAt))
                    Text("$saveStatus · $stamp", style = MaterialTheme.typography.labelSmall, color = visuals.highlight)
                }
            }
        }
    }
}

private fun tagColor(tag: String): Color = when (tag) {
    "cyan" -> Color(0xFF22D3EE)
    "emerald" -> Color(0xFF10B981)
    "amber" -> Color(0xFFF59E0B)
    else -> Color(0xFF3B82F6)
}

@Composable
fun OrionTextEditorApp(vm: OrionOsViewModel, initialRelativePath: String?) {
    val visuals = LocalOrionVisuals.current
    val storage = vm.workspaceStorage

    var filePath by remember { mutableStateOf(initialRelativePath ?: "Documents/README_ORION.txt") }
    var textContent by remember { mutableStateOf("") }
    var statusText by remember { mutableStateOf("Ready") }
    var showLineNumbers by remember { mutableStateOf(true) }
    var showReplaceBar by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var replaceQuery by remember { mutableStateOf("") }
    var showFilePicker by remember { mutableStateOf(false) }

    LaunchedEffect(filePath) {
        val loaded = storage.readText(filePath)
        loaded.onSuccess {
            textContent = it
            statusText = "Opened $filePath"
        }.onFailure {
            statusText = "New buffer: $filePath"
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(visuals.chromeBar.copy(alpha = 0.55f))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedTextField(
                value = filePath,
                onValueChange = { filePath = it },
                singleLine = true,
                label = { Text("Workspace path", style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = { showFilePicker = !showFilePicker }) { Text("Open") }
            Button(onClick = {
                storage.writeText(filePath, textContent).onSuccess {
                    statusText = "Saved ${it.relativePath} (${textContent.length} chars)"
                    vm.showToast("Saved ${it.name}")
                }.onFailure {
                    statusText = "Save error: ${it.message}"
                }
            }) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Save")
            }
            IconButton(onClick = { showReplaceBar = !showReplaceBar }) {
                Icon(Icons.Rounded.FindReplace, contentDescription = "Find & replace", tint = visuals.textPrimary)
            }
        }

        if (showReplaceBar) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(visuals.chromeBar.copy(alpha = 0.35f))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(value = findQuery, onValueChange = { findQuery = it }, placeholder = { Text("Find") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = replaceQuery, onValueChange = { replaceQuery = it }, placeholder = { Text("Replace") }, singleLine = true, modifier = Modifier.weight(1f))
                Button(onClick = {
                    if (findQuery.isNotEmpty()) {
                        val count = textContent.split(findQuery).size - 1
                        textContent = textContent.replace(findQuery, replaceQuery)
                        statusText = "Replaced $count occurrence(s)"
                    }
                }) { Text("Replace All") }
            }
        }

        if (showFilePicker) {
            val allFiles = remember {
                storage.rootDir.walkTopDown().maxDepth(4).filter { it.isFile }.map { storage.relativeOf(it) }.toList()
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(visuals.glassSurfaceSolid)
                    .padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                allFiles.take(5).forEach { rel ->
                    FilterChip(
                        selected = filePath == rel,
                        onClick = {
                            filePath = rel
                            showFilePicker = false
                        },
                        label = { Text(rel.substringAfterLast('/'), maxLines = 1) }
                    )
                }
            }
        }

        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (showLineNumbers) {
                val lineCount = textContent.count { it == '\n' } + 1
                Column(
                    modifier = Modifier
                        .width(42.dp)
                        .fillMaxHeight()
                        .background(visuals.chromeBar.copy(alpha = 0.28f))
                        .padding(top = 14.dp, end = 6.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    (1..lineCount.coerceAtMost(400)).forEach { n ->
                        Text(
                            "$n",
                            style = TextStyle(fontFamily = JetBrainsMonoFamily, fontSize = 11.sp),
                            color = visuals.textSecondary
                        )
                    }
                }
            }
            TextField(
                value = textContent,
                onValueChange = { textContent = it },
                textStyle = TextStyle(fontFamily = JetBrainsMonoFamily, fontSize = 13.sp, color = visuals.textPrimary, lineHeight = 19.sp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                ),
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(visuals.chromeBar.copy(alpha = 0.45f))
                .padding(horizontal = 12.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(statusText, style = MaterialTheme.typography.labelSmall, color = visuals.highlight)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Lines: ${textContent.count { it == '\n' } + 1} · Chars: ${textContent.length}",
                    style = MaterialTheme.typography.labelSmall,
                    color = visuals.textSecondary
                )
                Text(
                    if (showLineNumbers) "Hide #" else "Show #",
                    style = MaterialTheme.typography.labelSmall,
                    color = visuals.accent,
                    modifier = Modifier.clickable { showLineNumbers = !showLineNumbers }
                )
            }
        }
    }
}
