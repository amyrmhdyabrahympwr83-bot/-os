package com.example.orion.ui.apps

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.orion.model.CuratedWallpapers
import com.example.orion.state.OrionOsViewModel
import com.example.orion.ui.shell.wallpaperResForKey
import com.example.ui.theme.LocalOrionVisuals

private data class PhotoGalleryItem(
    val id: String,
    val title: String,
    val model: Any,
    val wallpaperKey: String? = null,
    val customUri: String? = null
)

@Composable
fun OrionPhotosApp(vm: OrionOsViewModel, initialPath: String?) {
    val visuals = LocalOrionVisuals.current
    val imported = remember { mutableStateListOf<PhotoGalleryItem>() }
    val gallery = remember(imported.size, initialPath) {
        val builtins = CuratedWallpapers.map {
            PhotoGalleryItem(it.key, it.title, wallpaperResForKey(it.key), wallpaperKey = it.key)
        }
        val extra = if (!initialPath.isNullOrBlank()) {
            listOf(PhotoGalleryItem("init_$initialPath", initialPath.substringAfterLast('/'), initialPath, customUri = initialPath))
        } else emptyList()
        extra + imported + builtins
    }

    var viewing by remember { mutableStateOf<PhotoGalleryItem?>(if (!initialPath.isNullOrBlank()) gallery.firstOrNull() else null) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var rotation by remember { mutableFloatStateOf(0f) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val item = PhotoGalleryItem("uri_${System.currentTimeMillis()}", "Imported Photo", uri.toString(), customUri = uri.toString())
            imported.add(0, item)
            viewing = item
            zoom = 1f
            rotation = 0f
        }
    }

    if (viewing != null) {
        val item = viewing!!
        Column(modifier = Modifier.fillMaxSize().background(Color(0xFF060911))) {
            Row(
                modifier = Modifier.fillMaxWidth().background(visuals.chromeBar.copy(alpha = 0.75f)).padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { viewing = null; zoom = 1f; rotation = 0f }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = visuals.textPrimary)
                    }
                    Text(item.title, style = MaterialTheme.typography.titleSmall, color = visuals.textPrimary)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { zoom = (zoom - 0.25f).coerceAtLeast(1f) }) {
                        Icon(Icons.Rounded.ZoomOut, contentDescription = "Zoom out", tint = visuals.textPrimary)
                    }
                    IconButton(onClick = { zoom = (zoom + 0.25f).coerceAtMost(4f) }) {
                        Icon(Icons.Rounded.ZoomIn, contentDescription = "Zoom in", tint = visuals.textPrimary)
                    }
                    IconButton(onClick = { rotation = (rotation + 90f) % 360f }) {
                        Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = "Rotate 90 degrees", tint = visuals.textPrimary)
                    }
                    Button(onClick = {
                        vm.setWallpaper(item.wallpaperKey ?: "custom", item.customUri)
                    }) {
                        Icon(Icons.Rounded.Wallpaper, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Set Wallpaper")
                    }
                }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectTransformGestures { _, _, gestureZoom, gestureRotation ->
                            zoom = (zoom * gestureZoom).coerceIn(1f, 4f)
                            rotation += gestureRotation
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = item.model,
                    contentDescription = item.title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp)
                        .graphicsLayer(
                            scaleX = zoom,
                            scaleY = zoom,
                            rotationZ = rotation
                        )
                )
            }
        }
    } else {
        Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("ORION Photos", style = MaterialTheme.typography.titleLarge, color = visuals.textPrimary)
                    Text("Curated wallpapers and images chosen via Android Photo Picker", style = MaterialTheme.typography.bodySmall, color = visuals.textSecondary)
                }
                Button(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Import Photo")
                }
            }
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 180.dp),
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(gallery, key = { it.id }) { item ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = visuals.chromeBar.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, visuals.subtleDivider),
                        modifier = Modifier.clickable { viewing = item; zoom = 1f; rotation = 0f }
                    ) {
                        Column {
                            AsyncImage(
                                model = item.model,
                                contentDescription = item.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
                            )
                            Text(item.title, style = MaterialTheme.typography.labelLarge, color = visuals.textPrimary, modifier = Modifier.padding(10.dp))
                        }
                    }
                }
            }
        }
    }
}
