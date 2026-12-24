package com.example.orion.ui.shell

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.orion.model.DesktopContextMenuState
import com.example.orion.model.OrionAppId
import com.example.ui.theme.LocalOrionVisuals
import kotlin.math.roundToInt

fun wallpaperResForKey(key: String): Int = when (key) {
    "midnight" -> R.drawable.img_wallpaper_midnight
    "cyan" -> R.drawable.img_wallpaper_cyan
    "light" -> R.drawable.img_wallpaper_light
    else -> R.drawable.img_wallpaper_aurora
}

@Composable
fun WallpaperBackground(
    wallpaperKey: String,
    wallpaperUri: String?,
    modifier: Modifier = Modifier,
    scrimAlpha: Float = 0.08f
) {
    val resId = wallpaperResForKey(wallpaperKey)
    val previewPainter = if (LocalInspectionMode.current) painterResource(resId) else null
    val model: Any = if (!wallpaperUri.isNullOrBlank()) wallpaperUri else resId

    Box(modifier = modifier.fillMaxSize()) {
        AsyncImage(
            model = model,
            contentDescription = "Desktop wallpaper",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        if (scrimAlpha > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = scrimAlpha))
            )
        }
    }
}

fun appVectorIcon(appId: OrionAppId): ImageVector = when (appId) {
    OrionAppId.FILE_EXPLORER -> Icons.Rounded.Folder
    OrionAppId.BROWSER -> Icons.Rounded.Public
    OrionAppId.NOTES -> Icons.Rounded.EditNote
    OrionAppId.TEXT_EDITOR -> Icons.Rounded.Description
    OrionAppId.CALCULATOR -> Icons.Rounded.Calculate
    OrionAppId.PHOTOS -> Icons.Rounded.PhotoLibrary
    OrionAppId.MEDIA_PLAYER -> Icons.Rounded.PlayCircle
    OrionAppId.CALENDAR -> Icons.Rounded.CalendarMonth
    OrionAppId.TERMINAL -> Icons.Rounded.Terminal
    OrionAppId.TASK_MANAGER -> Icons.Rounded.Memory
    OrionAppId.STORE -> Icons.Rounded.Apps
    OrionAppId.SETTINGS -> Icons.Rounded.Settings
}

fun appGradientColors(appId: OrionAppId): List<Color> = when (appId) {
    OrionAppId.FILE_EXPLORER -> listOf(Color(0xFFF59E0B), Color(0xFFD97706))
    OrionAppId.BROWSER -> listOf(Color(0xFF3B82F6), Color(0xFF06B6D4))
    OrionAppId.NOTES -> listOf(Color(0xFF22D3EE), Color(0xFF0284C7))
    OrionAppId.TEXT_EDITOR -> listOf(Color(0xFF64748B), Color(0xFF334155))
    OrionAppId.CALCULATOR -> listOf(Color(0xFF10B981), Color(0xFF047857))
    OrionAppId.PHOTOS -> listOf(Color(0xFFEC4899), Color(0xFF8B5CF6))
    OrionAppId.MEDIA_PLAYER -> listOf(Color(0xFF6366F1), Color(0xFF2563EB))
    OrionAppId.CALENDAR -> listOf(Color(0xFFEF4444), Color(0xFFB91C1C))
    OrionAppId.TERMINAL -> listOf(Color(0xFF1E293B), Color(0xFF0F172A))
    OrionAppId.TASK_MANAGER -> listOf(Color(0xFF0EA5E9), Color(0xFF0369A1))
    OrionAppId.STORE -> listOf(Color(0xFF14B8A6), Color(0xFF0D9488))
    OrionAppId.SETTINGS -> listOf(Color(0xFF475569), Color(0xFF1E293B))
}

@Composable
fun OrionAppIconBadge(
    appId: OrionAppId,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val colors = appGradientColors(appId)
    val shape = RoundedCornerShape(size * 0.28f)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(Brush.linearGradient(colors)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = appVectorIcon(appId),
            contentDescription = appId.title,
            tint = Color.White,
            modifier = Modifier.size(size * 0.56f)
        )
    }
}

@Composable
fun OrionLogoMark(
    size: Dp = 26.dp,
    modifier: Modifier = Modifier
) {
    val visuals = LocalOrionVisuals.current
    Canvas(modifier = modifier.size(size)) {
        val stroke = this.size.minDimension * 0.16f
        val inset = stroke * 0.7f
        val arcSize = androidx.compose.ui.geometry.Size(
            this.size.width - inset * 2f,
            this.size.height - inset * 2f
        )
        drawArc(
            brush = Brush.sweepGradient(listOf(visuals.accent, visuals.highlight, visuals.accent)),
            startAngle = -45f,
            sweepAngle = 310f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        drawCircle(
            color = visuals.highlight,
            radius = this.size.minDimension * 0.12f,
            center = Offset(this.size.width * 0.80f, this.size.height * 0.24f)
        )
    }
}

fun Modifier.pointerSecondaryClick(
    onSecondaryClick: (Offset) -> Unit
): Modifier = this.pointerInput(onSecondaryClick) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent()
            if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
                val pos = event.changes.firstOrNull()?.position ?: Offset.Zero
                event.changes.forEach { it.consume() }
                onSecondaryClick(pos)
            }
        }
    }
}

fun Modifier.desktopTapAndContext(
    onTap: (() -> Unit)? = null,
    onDoubleTap: (() -> Unit)? = null,
    onContextMenu: (Offset) -> Unit
): Modifier = this
    .pointerSecondaryClick(onContextMenu)
    .pointerInput(onTap, onDoubleTap, onContextMenu) {
        detectTapGestures(
            onTap = { onTap?.invoke() },
            onDoubleTap = { onDoubleTap?.invoke() },
            onLongPress = { offset -> onContextMenu(offset) }
        )
    }

@Composable
fun FluentContextMenuOverlay(
    menu: DesktopContextMenuState,
    maxWidthDp: Float,
    maxHeightDp: Float,
    onDismiss: () -> Unit
) {
    val visuals = LocalOrionVisuals.current
    val menuWidth = 224f
    val estHeight = (menu.items.size * 44f + if (menu.title != null) 34f else 12f).coerceAtMost(maxHeightDp - 16f)
    val clampedX = menu.xDp.coerceIn(8f, (maxWidthDp - menuWidth - 8f).coerceAtLeast(8f))
    val clampedY = menu.yDp.coerceIn(8f, (maxHeightDp - estHeight - 8f).coerceAtLeast(8f))

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(interactionSource = null, indication = null, onClick = onDismiss)
    ) {
        Surface(
            modifier = Modifier
                .offset { IntOffset(clampedX.dp.roundToPx(), clampedY.dp.roundToPx()) }
                .widthIn(min = 196.dp, max = 236.dp),
            shape = RoundedCornerShape(14.dp),
            color = visuals.glassSurfaceSolid.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, visuals.windowBorder),
            shadowElevation = 14.dp
        ) {
            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                if (!menu.title.isNullOrBlank()) {
                    Text(
                        text = menu.title,
                        style = MaterialTheme.typography.labelMedium,
                        color = visuals.textSecondary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                    HorizontalDivider(color = visuals.subtleDivider)
                }
                menu.items.forEach { entry ->
                    if (entry.isDividerBefore) {
                        HorizontalDivider(
                            color = visuals.subtleDivider,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 42.dp)
                            .clickable {
                                onDismiss()
                                entry.onSelect()
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = entry.label,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = if (entry.isDestructive) MaterialTheme.colorScheme.error else visuals.textPrimary
                        )
                    }
                }
            }
        }
    }
}
