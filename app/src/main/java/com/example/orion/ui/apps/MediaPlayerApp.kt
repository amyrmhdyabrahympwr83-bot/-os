package com.example.orion.ui.apps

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.orion.data.MediaPlaylistItemEntity
import com.example.orion.state.OrionOsViewModel
import com.example.ui.theme.LocalOrionVisuals
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun OrionMediaPlayerApp(vm: OrionOsViewModel, initialPath: String?) {
    val visuals = LocalOrionVisuals.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val playlist by vm.mediaItems.collectAsState()

    val player = remember {
        ExoPlayer.Builder(context).build()
    }
    DisposableEffect(Unit) {
        onDispose {
            player.release()
        }
    }

    var currentItem by remember { mutableStateOf<MediaPlaylistItemEntity?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var speed by remember { mutableFloatStateOf(1.0f) }

    LaunchedEffect(player) {
        while (true) {
            isPlaying = player.isPlaying
            positionMs = player.currentPosition.coerceAtLeast(0L)
            durationMs = player.duration.coerceAtLeast(0L)
            delay(500L)
        }
    }

    fun playItem(item: MediaPlaylistItemEntity) {
        currentItem = item
        player.setMediaItem(MediaItem.fromUri(item.uri))
        player.prepare()
        player.setPlaybackSpeed(speed)
        player.play()
    }

    LaunchedEffect(initialPath) {
        if (!initialPath.isNullOrBlank()) {
            val isVid = initialPath.endsWith(".mp4", true) || initialPath.endsWith(".mkv", true) || initialPath.endsWith(".webm", true)
            playItem(
                MediaPlaylistItemEntity(
                    title = initialPath.substringAfterLast('/'),
                    uri = if (initialPath.startsWith("content://") || initialPath.startsWith("file://")) initialPath else "file://$initialPath",
                    isVideo = isVid
                )
            )
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val item = MediaPlaylistItemEntity(
                    title = uri.lastPathSegment ?: "Video Clip",
                    uri = uri.toString(),
                    mimeType = "video/*",
                    isVideo = true
                )
                val id = vm.repository.addMediaItem(item)
                playItem(item.copy(id = id))
            }
        }
    }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val item = MediaPlaylistItemEntity(
                    title = uri.lastPathSegment ?: "Audio Track",
                    uri = uri.toString(),
                    mimeType = "audio/*",
                    isVideo = false
                )
                val id = vm.repository.addMediaItem(item)
                playItem(item.copy(id = id))
            }
        }
    }

    Row(modifier = Modifier.fillMaxSize().padding(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        // Player pane
        Column(modifier = Modifier.weight(1.6f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF060B15),
                border = BorderStroke(1.dp, visuals.windowBorder)
            ) {
                if (currentItem?.isVideo == true) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                this.player = player
                                useController = true
                            }
                        }
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = visuals.highlight, modifier = Modifier.size(56.dp))
                            Text(
                                currentItem?.title ?: "Select audio or video to play",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text("Powered by AndroidX Media3 ExoPlayer", style = MaterialTheme.typography.bodySmall, color = Color(0xFF94A3B8))
                        }
                    }
                }
            }

            // Seek bar
            val maxDur = durationMs.coerceAtLeast(1L).toFloat()
            Slider(
                value = positionMs.coerceIn(0L, durationMs.coerceAtLeast(1L)).toFloat(),
                onValueChange = { player.seekTo(it.toLong()) },
                valueRange = 0f..maxDur
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatMs(positionMs), style = MaterialTheme.typography.labelSmall, color = visuals.textSecondary)
                Text(formatMs(durationMs), style = MaterialTheme.typography.labelSmall, color = visuals.textSecondary)
            }

            // Transport bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = {
                        val idx = playlist.indexOfFirst { it.id == currentItem?.id }
                        if (idx > 0) playItem(playlist[idx - 1])
                    }) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = visuals.textPrimary)
                    }
                    IconButton(onClick = { if (player.isPlaying) player.pause() else player.play() }) {
                        Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = "Play/Pause", tint = visuals.highlight, modifier = Modifier.size(30.dp))
                    }
                    IconButton(onClick = {
                        val idx = playlist.indexOfFirst { it.id == currentItem?.id }
                        if (idx >= 0 && idx < playlist.lastIndex) playItem(playlist[idx + 1])
                    }) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = visuals.textPrimary)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(0.75f, 1.0f, 1.25f, 1.5f).forEach { s ->
                        FilterChip(
                            selected = speed == s,
                            onClick = { speed = s; player.setPlaybackSpeed(s) },
                            label = { Text("${s}x", style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        }

        // Playlist pane
        Surface(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            shape = RoundedCornerShape(14.dp),
            color = visuals.chromeBar.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, visuals.subtleDivider)
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Playlist (${playlist.size})", style = MaterialTheme.typography.titleSmall, color = visuals.textPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { audioPicker.launch(arrayOf("audio/*")) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("Audio")
                    }
                    OutlinedButton(
                        onClick = { videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Movie, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(2.dp))
                        Text("Video")
                    }
                }
                if (playlist.isEmpty()) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("Add audio or video files via the picker above.", style = MaterialTheme.typography.bodySmall, color = visuals.textSecondary)
                    }
                } else {
                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(playlist, key = { it.id }) { item ->
                            val isNow = currentItem?.id == item.id
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isNow) visuals.accent.copy(alpha = 0.28f) else visuals.glassSurfaceSolid.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth().clickable { playItem(item) }
                            ) {
                                Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(if (item.isVideo) Icons.Rounded.Movie else Icons.Rounded.AudioFile, contentDescription = null, tint = if (isNow) visuals.highlight else visuals.textSecondary, modifier = Modifier.size(18.dp))
                                    Text(item.title, style = MaterialTheme.typography.bodySmall, color = visuals.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                    IconButton(onClick = { scope.launch { vm.repository.deleteMediaItem(item) } }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Remove", tint = Color(0xFFF87171), modifier = Modifier.size(16.dp))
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

private fun formatMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return "%d:%02d".format(min, sec)
}
