package com.example.orion.ui.shell

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.HorizontalRule
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.orion.model.ContextMenuEntry
import com.example.orion.model.ManagedWindow
import com.example.orion.model.PerformanceProfile
import com.example.orion.model.SnapZone
import com.example.orion.model.WindowStateMode
import com.example.ui.theme.LocalOrionVisuals
import kotlin.math.roundToInt

@Composable
fun ManagedWindowFrame(
    window: ManagedWindow,
    isFocused: Boolean,
    areaWidthDp: Float,
    areaHeightDp: Float,
    fullAreaHeightDp: Float,
    onFocus: () -> Unit,
    onClose: () -> Unit,
    onMinimize: () -> Unit,
    onToggleMaximize: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onSnap: (SnapZone) -> Unit,
    onMoveBy: (Float, Float) -> Unit,
    onResizeBy: (Float, Float) -> Unit,
    onUpdateSnapPreview: (Float, Float) -> Unit,
    onFinishDrag: (Float, Float) -> Unit,
    onTitleContextMenu: (List<ContextMenuEntry>, Float, Float) -> Unit,
    content: @Composable () -> Unit
) {
    val visuals = LocalOrionVisuals.current
    val density = LocalDensity.current
    val isMinimized = window.stateMode == WindowStateMode.MINIMIZED
    val isMaximized = window.stateMode == WindowStateMode.MAXIMIZED
    val isFullscreen = window.stateMode == WindowStateMode.FULLSCREEN

    val targetX = if (isMaximized || isFullscreen) 0f else window.xDp
    val targetY = if (isMaximized || isFullscreen) 0f else window.yDp
    val targetW = if (isMaximized || isFullscreen) areaWidthDp else window.widthDp
    val targetH = when {
        isFullscreen -> fullAreaHeightDp
        isMaximized -> areaHeightDp
        else -> window.heightDp
    }

    var snapMenuOpen by remember { mutableStateOf(false) }
    var dragPointerX by remember { mutableFloatStateOf(0f) }
    var dragPointerY by remember { mutableFloatStateOf(0f) }
    val hoverSource = remember { MutableInteractionSource() }
    val isHovered by hoverSource.collectIsHoveredAsState()

    val shape = if (isMaximized || isFullscreen) RoundedCornerShape(0.dp) else RoundedCornerShape(visuals.cornerRadius)
    val borderColor = when {
        !visuals.showBorder || isFullscreen -> Color.Transparent
        isFocused -> visuals.activeWindowBorder
        visuals.enableHoverFx && isHovered -> visuals.accent.copy(alpha = 0.55f)
        else -> visuals.windowBorder
    }

    val shadowElev = when {
        visuals.performanceProfile == PerformanceProfile.BATTERY_SAVER || isMaximized || isFullscreen -> 0.dp
        isFocused -> 16.dp
        else -> 6.dp
    }

    // Keep composition alive when minimized while taking zero space/draw/touch.
    val visibilityModifier = if (isMinimized) {
        Modifier
            .layout { _, _ -> layout(0, 0) {} }
            .alpha(0f)
    } else {
        Modifier
            .zIndex(if (isFullscreen) 9000f else window.zIndex.toFloat())
            .offset { IntOffset(targetX.dp.roundToPx(), targetY.dp.roundToPx()) }
            .size(targetW.dp, targetH.dp)
    }

    Surface(
        modifier = visibilityModifier
            .hoverable(hoverSource)
            .pointerInput(window.instanceId) {
                detectTapGestures(onPress = {
                    onFocus()
                    tryAwaitRelease()
                })
            }
            .testTag("window_${window.appId.id}"),
        shape = shape,
        color = visuals.glassSurface,
        border = if (borderColor != Color.Transparent) BorderStroke(if (isFocused) 1.5.dp else 1.dp, borderColor) else null,
        shadowElevation = shadowElev
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Title bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .background(
                            if (isFocused) visuals.chromeBar
                            else visuals.chromeBar.copy(alpha = 0.78f)
                        )
                        .pointerSecondaryClick { offset ->
                            onFocus()
                            val entries = listOf(
                                ContextMenuEntry("restore", if (isMaximized) "Restore Down" else "Maximize") { onToggleMaximize() },
                                ContextMenuEntry("min", "Minimize") { onMinimize() },
                                ContextMenuEntry("full", if (isFullscreen) "Exit Fullscreen" else "Fullscreen") { onToggleFullscreen() },
                                ContextMenuEntry("snap_l", "Snap Left Half", isDividerBefore = true) { onSnap(SnapZone.LEFT) },
                                ContextMenuEntry("snap_r", "Snap Right Half") { onSnap(SnapZone.RIGHT) },
                                ContextMenuEntry("snap_tl", "Snap Top-Left") { onSnap(SnapZone.TOP_LEFT) },
                                ContextMenuEntry("snap_tr", "Snap Top-Right") { onSnap(SnapZone.TOP_RIGHT) },
                                ContextMenuEntry("snap_bl", "Snap Bottom-Left") { onSnap(SnapZone.BOTTOM_LEFT) },
                                ContextMenuEntry("snap_br", "Snap Bottom-Right") { onSnap(SnapZone.BOTTOM_RIGHT) },
                                ContextMenuEntry("close", "Close Window", isDestructive = true, isDividerBefore = true) { onClose() }
                            )
                            onTitleContextMenu(entries, targetX + with(density) { offset.x.toDp().value }, targetY + with(density) { offset.y.toDp().value })
                        }
                        .pointerInput(window.instanceId, isMaximized, isFullscreen) {
                            detectTapGestures(
                                onTap = { onFocus() },
                                onDoubleTap = { onToggleMaximize() }
                            )
                        }
                        .pointerInput(window.instanceId) {
                            detectDragGestures(
                                onDragStart = { startOffset ->
                                    onFocus()
                                    dragPointerX = targetX + with(density) { startOffset.x.toDp().value }
                                    dragPointerY = targetY + with(density) { startOffset.y.toDp().value }
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    val dxDp = with(density) { dragAmount.x.toDp().value }
                                    val dyDp = with(density) { dragAmount.y.toDp().value }
                                    dragPointerX += dxDp
                                    dragPointerY += dyDp
                                    onMoveBy(dxDp, dyDp)
                                    onUpdateSnapPreview(dragPointerX, dragPointerY)
                                },
                                onDragEnd = {
                                    onFinishDrag(dragPointerX, dragPointerY)
                                },
                                onDragCancel = {
                                    onFinishDrag(areaWidthDp / 2f, areaHeightDp / 2f)
                                }
                            )
                        }
                        .padding(start = 10.dp, end = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OrionAppIconBadge(appId = window.appId, size = 22.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = window.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = visuals.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = if (isFocused) FontWeight.SemiBold else FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                    )

                    // Snap layout button
                    Box {
                        IconButton(onClick = { snapMenuOpen = true }) {
                            Icon(
                                Icons.Rounded.DashboardCustomize,
                                contentDescription = "Snap layout",
                                tint = visuals.textSecondary,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = snapMenuOpen,
                            onDismissRequest = { snapMenuOpen = false }
                        ) {
                            listOf(
                                SnapZone.LEFT,
                                SnapZone.RIGHT,
                                SnapZone.TOP,
                                SnapZone.BOTTOM,
                                SnapZone.TOP_LEFT,
                                SnapZone.TOP_RIGHT,
                                SnapZone.BOTTOM_LEFT,
                                SnapZone.BOTTOM_RIGHT,
                                SnapZone.COL_1_3,
                                SnapZone.COL_2_3,
                                SnapZone.COL_3_3
                            ).forEach { zone ->
                                DropdownMenuItem(
                                    text = { Text(zone.label) },
                                    onClick = {
                                        snapMenuOpen = false
                                        onSnap(zone)
                                    }
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onMinimize,
                        modifier = Modifier.testTag("win_min_${window.appId.id}")
                    ) {
                        Icon(
                            Icons.Rounded.HorizontalRule,
                            contentDescription = "Minimize",
                            tint = visuals.textSecondary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    IconButton(
                        onClick = onToggleMaximize,
                        modifier = Modifier.testTag("win_max_${window.appId.id}")
                    ) {
                        Icon(
                            imageVector = if (isMaximized) Icons.Rounded.OpenInFull else Icons.Rounded.CropSquare,
                            contentDescription = if (isMaximized) "Restore" else "Maximize",
                            tint = visuals.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    IconButton(
                        onClick = onToggleFullscreen,
                        modifier = Modifier.testTag("win_full_${window.appId.id}")
                    ) {
                        Icon(
                            imageVector = if (isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                            contentDescription = if (isFullscreen) "Exit Fullscreen" else "Fullscreen",
                            tint = visuals.textSecondary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("win_close_${window.appId.id}")
                    ) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = if (isFocused) Color(0xFFF87171) else visuals.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Content host
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(visuals.glassSurfaceSolid.copy(alpha = if (visuals.isLight) 0.94f else 0.88f))
                ) {
                    content()
                }
            }

            // Bottom-right corner resize grip (hidden in maximized/fullscreen)
            if (!isMaximized && !isFullscreen) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(28.dp)
                        .pointerInput(window.instanceId) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                val dw = with(density) { dragAmount.x.toDp().value }
                                val dh = with(density) { dragAmount.y.toDp().value }
                                onResizeBy(dw, dh)
                            }
                        },
                    contentAlignment = Alignment.BottomEnd
                ) {
                    Box(
                        modifier = Modifier
                            .padding(5.dp)
                            .size(10.dp)
                            .background(visuals.highlight.copy(alpha = if (isFocused) 0.55f else 0.25f), RoundedCornerShape(3.dp))
                    )
                }
            }
        }
    }
}
