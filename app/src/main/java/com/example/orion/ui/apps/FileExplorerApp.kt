package com.example.orion.ui.apps

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.orion.data.FileMetaEntity
import com.example.orion.model.OrionAppId
import com.example.orion.state.OrionOsViewModel
import com.example.orion.system.WorkspaceEntry
import com.example.orion.system.WorkspaceStorage
import com.example.ui.theme.LocalOrionVisuals
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun OrionFileExplorerApp(vm: OrionOsViewModel, initialSection: String?) {
    val visuals = LocalOrionVisuals.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val storage = vm.workspaceStorage
    val telemetry by vm.telemetry.collectAsState()
    val fileMeta by vm.fileMeta.collectAsState()

    var currentRel by remember { mutableStateOf(initialSection ?: "") }
    var virtualView by remember { mutableStateOf<String?>(null) } // "recent", "favorites"
    var search by remember { mutableStateOf("") }
    var gridView by remember { mutableStateOf(true) }
    var sortByName by remember { mutableStateOf(true) }
    var reloadKey by remember { mutableIntStateOf(0) }
    var clipboardPath by remember { mutableStateOf<String?>(null) }
    var clipboardIsCut by remember { mutableStateOf(false) }
    val selectedPaths = remember { mutableStateListOf<String>() }
    var propertiesEntry by remember { mutableStateOf<WorkspaceEntry?>(null) }
    var renameEntry by remember { mutableStateOf<WorkspaceEntry?>(null) }
    var renameDraft by remember { mutableStateOf("") }
    var showCreateDialog by remember { mutableStateOf<Boolean?>(null) } // true=folder, false=file
    var createName by remember { mutableStateOf("") }

    val safFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            } catch (_: Exception) {}
            scope.launch {
                vm.repository.upsertFileMeta(
                    FileMetaEntity(
                        pathOrUri = uri.toString(),
                        displayName = uri.lastPathSegment ?: "Linked SAF Folder",
                        isFavorite = true,
                        isSafUri = true,
                        isDirectory = true
                    )
                )
            }
            vm.showToast("Linked Android SAF folder")
        }
    }

    val rawEntries = remember(currentRel, virtualView, search, reloadKey, fileMeta) {
        when {
            search.isNotBlank() -> storage.searchRecursive(search)
            virtualView == "favorites" -> fileMeta.filter { it.isFavorite && !it.isSafUri }.map {
                val f = storage.resolveSafe(it.pathOrUri)
                WorkspaceEntry(f.name.ifBlank { it.displayName }, f.absolutePath, it.pathOrUri, it.isDirectory, if (f.exists()) f.length() else 0L, it.lastOpenedAt, WorkspaceStorage.guessMimeType(f))
            }
            virtualView == "recent" -> fileMeta.filter { !it.isSafUri }.take(20).map {
                val f = storage.resolveSafe(it.pathOrUri)
                WorkspaceEntry(f.name.ifBlank { it.displayName }, f.absolutePath, it.pathOrUri, it.isDirectory, if (f.exists()) f.length() else 0L, it.lastOpenedAt, WorkspaceStorage.guessMimeType(f))
            }
            else -> storage.listDirectory(currentRel)
        }
    }
    val entries = remember(rawEntries, sortByName) {
        if (sortByName) rawEntries.sortedWith(compareByDescending<WorkspaceEntry> { it.isDirectory }.thenBy { it.name.lowercase() })
        else rawEntries.sortedWith(compareByDescending<WorkspaceEntry> { it.isDirectory }.thenByDescending { it.lastModified })
    }
    val favoriteSet = remember(fileMeta) { fileMeta.filter { it.isFavorite }.map { it.pathOrUri }.toSet() }
    val safFolders = remember(fileMeta) { fileMeta.filter { it.isSafUri } }

    fun openEntry(entry: WorkspaceEntry) {
        scope.launch {
            vm.repository.upsertFileMeta(
                FileMetaEntity(
                    pathOrUri = entry.relativePath,
                    displayName = entry.name,
                    isFavorite = entry.relativePath in favoriteSet,
                    isDirectory = entry.isDirectory,
                    lastOpenedAt = System.currentTimeMillis()
                )
            )
        }
        if (entry.isDirectory) {
            virtualView = null
            currentRel = entry.relativePath
            selectedPaths.clear()
        } else if (entry.mimeType.startsWith("text/")) {
            vm.openApp(OrionAppId.TEXT_EDITOR, entry.relativePath)
        } else if (entry.mimeType.startsWith("image/")) {
            vm.openApp(OrionAppId.PHOTOS, entry.absolutePath)
        } else if (entry.mimeType.startsWith("audio/") || entry.mimeType.startsWith("video/")) {
            vm.openApp(OrionAppId.MEDIA_PLAYER, entry.absolutePath)
        } else {
            propertiesEntry = entry
        }
    }

    Row(modifier = Modifier.fillMaxSize()) {
        // Sidebar navigation
        Column(
            modifier = Modifier
                .width(172.dp)
                .fillMaxHeight()
                .background(visuals.chromeBar.copy(alpha = 0.48f))
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            SidebarNavItem(Icons.Rounded.Home, "Home", virtualView == null && currentRel.isEmpty()) { virtualView = null; currentRel = ""; selectedPaths.clear() }
            SidebarNavItem(Icons.Rounded.Folder, "Desktop", virtualView == null && currentRel == "Desktop") { virtualView = null; currentRel = "Desktop"; selectedPaths.clear() }
            SidebarNavItem(Icons.Rounded.Download, "Downloads", virtualView == null && currentRel == "Downloads") { virtualView = null; currentRel = "Downloads"; selectedPaths.clear() }
            SidebarNavItem(Icons.Rounded.Description, "Documents", virtualView == null && currentRel == "Documents") { virtualView = null; currentRel = "Documents"; selectedPaths.clear() }
            SidebarNavItem(Icons.Rounded.Image, "Pictures", virtualView == null && currentRel == "Pictures") { virtualView = null; currentRel = "Pictures"; selectedPaths.clear() }
            SidebarNavItem(Icons.Rounded.MusicNote, "Music", virtualView == null && currentRel == "Music") { virtualView = null; currentRel = "Music"; selectedPaths.clear() }
            SidebarNavItem(Icons.Rounded.VideoLibrary, "Videos", virtualView == null && currentRel == "Videos") { virtualView = null; currentRel = "Videos"; selectedPaths.clear() }
            HorizontalDivider(color = visuals.subtleDivider, modifier = Modifier.padding(vertical = 4.dp))
            SidebarNavItem(Icons.Rounded.History, "Recent", virtualView == "recent") { virtualView = "recent"; selectedPaths.clear() }
            SidebarNavItem(Icons.Rounded.Star, "Favorites", virtualView == "favorites") { virtualView = "favorites"; selectedPaths.clear() }
            Spacer(Modifier.height(6.dp))
            OutlinedButton(
                onClick = { safFolderLauncher.launch(null) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Link SAF", style = MaterialTheme.typography.labelSmall)
            }
            if (safFolders.isNotEmpty()) {
                Text("SAF (${safFolders.size})", style = MaterialTheme.typography.labelSmall, color = visuals.highlight, modifier = Modifier.padding(top = 4.dp, start = 6.dp))
                safFolders.take(2).forEach { saf ->
                    Text(saf.displayName, style = MaterialTheme.typography.bodySmall, color = visuals.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 6.dp))
                }
            }
            Spacer(Modifier.weight(1f))
            // Storage usage card
            val pct = if (telemetry.storageTotalGb > 0f) telemetry.storageUsedGb / telemetry.storageTotalGb else 0f
            Column(modifier = Modifier.padding(6.dp)) {
                Text("Device Storage", style = MaterialTheme.typography.labelSmall, color = visuals.textSecondary)
                LinearProgressIndicator(progress = { pct.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)), color = visuals.highlight)
                Text("${"%.1f".format(telemetry.storageUsedGb)} / ${"%.1f".format(telemetry.storageTotalGb)} GB", style = MaterialTheme.typography.labelSmall, color = visuals.textPrimary)
            }
        }

        // Main file view
        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
            // Toolbar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(visuals.chromeBar.copy(alpha = 0.35f))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(onClick = {
                    if (currentRel.isNotEmpty()) {
                        currentRel = currentRel.substringBeforeLast('/', "")
                        selectedPaths.clear()
                    }
                    virtualView = null
                }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Up", tint = visuals.textPrimary, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = { createName = ""; showCreateDialog = true }) {
                    Icon(Icons.Rounded.CreateNewFolder, contentDescription = "New folder", tint = visuals.highlight, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = { createName = ""; showCreateDialog = false }) {
                    Icon(Icons.Rounded.NoteAdd, contentDescription = "New file", tint = visuals.textPrimary, modifier = Modifier.size(18.dp))
                }
                if (selectedPaths.size == 1) {
                    val target = entries.firstOrNull { it.relativePath == selectedPaths.first() }
                    IconButton(onClick = { clipboardPath = target?.relativePath; clipboardIsCut = false; vm.showToast("Copied") }) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = visuals.textPrimary, modifier = Modifier.size(17.dp))
                    }
                    IconButton(onClick = { clipboardPath = target?.relativePath; clipboardIsCut = true; vm.showToast("Cut ready") }) {
                        Icon(Icons.Rounded.ContentCut, contentDescription = "Cut", tint = visuals.textPrimary, modifier = Modifier.size(17.dp))
                    }
                    IconButton(onClick = { if (target != null) { renameEntry = target; renameDraft = target.name } }) {
                        Icon(Icons.Rounded.DriveFileRenameOutline, contentDescription = "Rename", tint = visuals.textPrimary, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { propertiesEntry = target }) {
                        Icon(Icons.Rounded.Info, contentDescription = "Properties", tint = visuals.textPrimary, modifier = Modifier.size(17.dp))
                    }
                }
                if (clipboardPath != null) {
                    IconButton(onClick = {
                        val src = clipboardPath ?: return@IconButton
                        val res = if (clipboardIsCut) storage.moveInto(src, currentRel) else storage.copyInto(src, currentRel)
                        res.onSuccess {
                            if (clipboardIsCut) clipboardPath = null
                            reloadKey++
                            vm.showToast("Pasted ${it.name}")
                        }.onFailure { vm.showToast(it.message ?: "Paste failed") }
                    }) {
                        Icon(Icons.Rounded.ContentPaste, contentDescription = "Paste", tint = visuals.highlight, modifier = Modifier.size(18.dp))
                    }
                }
                if (selectedPaths.isNotEmpty()) {
                    IconButton(onClick = {
                        selectedPaths.toList().forEach { storage.delete(it) }
                        selectedPaths.clear()
                        reloadKey++
                        vm.showToast("Deleted selected item(s)")
                    }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = Color(0xFFF87171), modifier = Modifier.size(18.dp))
                    }
                }
                Spacer(Modifier.weight(1f))
                FilterChip(selected = sortByName, onClick = { sortByName = !sortByName }, label = { Text(if (sortByName) "A–Z" else "Recent", style = MaterialTheme.typography.labelSmall) })
                IconButton(onClick = { gridView = !gridView }) {
                    Icon(if (gridView) Icons.AutoMirrored.Rounded.ViewList else Icons.Rounded.GridView, contentDescription = "Toggle view", tint = visuals.textPrimary, modifier = Modifier.size(18.dp))
                }
            }

            // Breadcrumb + search
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = when {
                        virtualView != null -> "ORION / ${virtualView!!.replaceFirstChar { it.uppercase() }}"
                        currentRel.isEmpty() -> "ORION Workspace"
                        else -> "ORION / ${currentRel.replace("/", " / ")}"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = visuals.highlight,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Search", style = MaterialTheme.typography.bodySmall) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(15.dp)) },
                    singleLine = true,
                    modifier = Modifier.width(170.dp)
                )
            }

            if (entries.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = visuals.textSecondary, modifier = Modifier.size(40.dp))
                        Spacer(Modifier.height(6.dp))
                        Text("This folder is empty", style = MaterialTheme.typography.bodyMedium, color = visuals.textSecondary)
                    }
                }
            } else if (gridView) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 112.dp),
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(entries, key = { it.relativePath }) { entry ->
                        val isSel = entry.relativePath in selectedPaths
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSel) visuals.accent.copy(alpha = 0.25f) else visuals.chromeBar.copy(alpha = 0.42f),
                            border = BorderStroke(1.dp, if (isSel) visuals.highlight else Color.Transparent),
                            modifier = Modifier.clickable { openEntry(entry) }
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Checkbox(
                                        checked = isSel,
                                        onCheckedChange = {
                                            if (it) selectedPaths.add(entry.relativePath) else selectedPaths.remove(entry.relativePath)
                                        },
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Icon(
                                        imageVector = if (entry.relativePath in favoriteSet) Icons.Rounded.Favorite else Icons.Rounded.Star,
                                        contentDescription = "Favorite",
                                        tint = if (entry.relativePath in favoriteSet) Color(0xFFF472B6) else visuals.textSecondary.copy(alpha = 0.45f),
                                        modifier = Modifier.size(16.dp).clickable {
                                            scope.launch {
                                                vm.repository.upsertFileMeta(
                                                    FileMetaEntity(
                                                        pathOrUri = entry.relativePath,
                                                        displayName = entry.name,
                                                        isFavorite = entry.relativePath !in favoriteSet,
                                                        isDirectory = entry.isDirectory
                                                    )
                                                )
                                            }
                                        }
                                    )
                                }
                                Icon(
                                    imageVector = if (entry.isDirectory) Icons.Rounded.Folder else Icons.Rounded.Description,
                                    contentDescription = entry.name,
                                    tint = if (entry.isDirectory) Color(0xFFF59E0B) else visuals.highlight,
                                    modifier = Modifier.size(34.dp)
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(entry.name, style = MaterialTheme.typography.labelSmall, color = visuals.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    if (entry.isDirectory) "${entry.childCount} items" else WorkspaceStorage.formatBytes(entry.sizeBytes),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = visuals.textSecondary
                                )
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(entries, key = { it.relativePath }) { entry ->
                        val isSel = entry.relativePath in selectedPaths
                        val dateTxt = SimpleDateFormat("MMM d HH:mm", Locale.getDefault()).format(Date(entry.lastModified))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSel) visuals.accent.copy(alpha = 0.25f) else visuals.chromeBar.copy(alpha = 0.35f),
                            modifier = Modifier.fillMaxWidth().clickable { openEntry(entry) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Checkbox(
                                    checked = isSel,
                                    onCheckedChange = {
                                        if (it) selectedPaths.add(entry.relativePath) else selectedPaths.remove(entry.relativePath)
                                    }
                                )
                                Icon(
                                    if (entry.isDirectory) Icons.Rounded.Folder else Icons.Rounded.Description,
                                    contentDescription = null,
                                    tint = if (entry.isDirectory) Color(0xFFF59E0B) else visuals.highlight,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(entry.name, style = MaterialTheme.typography.bodySmall, color = visuals.textPrimary, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(dateTxt, style = MaterialTheme.typography.labelSmall, color = visuals.textSecondary)
                                Text(
                                    if (entry.isDirectory) "${entry.childCount} items" else WorkspaceStorage.formatBytes(entry.sizeBytes),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = visuals.textSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    showCreateDialog?.let { isFolder ->
        AlertDialog(
            onDismissRequest = { showCreateDialog = null },
            title = { Text(if (isFolder) "New Folder" else "New Text File") },
            text = {
                OutlinedTextField(
                    value = createName,
                    onValueChange = { createName = it },
                    placeholder = { Text(if (isFolder) "Folder name" else "notes.txt") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    val res = if (isFolder) storage.createFolder(currentRel, createName)
                    else storage.createFile(currentRel, createName.ifBlank { "untitled.txt" }, "")
                    res.onSuccess { reloadKey++ }.onFailure { vm.showToast(it.message ?: "Failed") }
                    showCreateDialog = null
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showCreateDialog = null }) { Text("Cancel") } }
        )
    }

    renameEntry?.let { entry ->
        AlertDialog(
            onDismissRequest = { renameEntry = null },
            title = { Text("Rename '${entry.name}'") },
            text = { OutlinedTextField(value = renameDraft, onValueChange = { renameDraft = it }, singleLine = true) },
            confirmButton = {
                Button(onClick = {
                    storage.rename(entry.relativePath, renameDraft).onSuccess {
                        selectedPaths.clear()
                        reloadKey++
                    }.onFailure { vm.showToast(it.message ?: "Rename failed") }
                    renameEntry = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { renameEntry = null }) { Text("Cancel") } }
        )
    }

    propertiesEntry?.let { entry ->
        val sizeBytes = if (entry.isDirectory) storage.folderSizeBytes(entry.relativePath) else entry.sizeBytes
        AlertDialog(
            onDismissRequest = { propertiesEntry = null },
            title = { Text(entry.name) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Path: /orion_workspace/${entry.relativePath}", style = MaterialTheme.typography.bodySmall)
                    Text("Type: ${entry.mimeType}", style = MaterialTheme.typography.bodySmall)
                    Text("Size: ${WorkspaceStorage.formatBytes(sizeBytes)}", style = MaterialTheme.typography.bodySmall)
                    Text("Modified: ${SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(entry.lastModified))}", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = { TextButton(onClick = { propertiesEntry = null }) { Text("Close") } }
        )
    }
}

@Composable
private fun SidebarNavItem(icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    val visuals = LocalOrionVisuals.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) visuals.accent.copy(alpha = 0.25f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(icon, contentDescription = null, tint = if (selected) visuals.highlight else visuals.textSecondary, modifier = Modifier.size(17.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = if (selected) visuals.textPrimary else visuals.textSecondary, maxLines = 1)
    }
}
