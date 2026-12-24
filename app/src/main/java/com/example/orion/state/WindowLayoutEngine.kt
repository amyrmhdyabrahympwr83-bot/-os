package com.example.orion.state

import com.example.orion.model.ManagedWindow
import com.example.orion.model.SnapZone
import com.example.orion.model.WindowStateMode

object WindowLayoutEngine {
    const val GAP_DP = 6f
    const val MIN_VISIBLE_TITLE_DP = 36f

    fun minWidthDp(areaWidthDp: Float): Float =
        (areaWidthDp * 0.48f).coerceAtMost(320f).coerceAtLeast(240f)

    fun minHeightDp(areaHeightDp: Float): Float =
        (areaHeightDp * 0.42f).coerceAtMost(240f).coerceAtLeast(180f)

    fun clamp(
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        areaWidthDp: Float,
        areaHeightDp: Float
    ): WindowRect {
        val safeAreaW = areaWidthDp.coerceAtLeast(240f)
        val safeAreaH = areaHeightDp.coerceAtLeast(180f)
        val minW = minWidthDp(safeAreaW)
        val minH = minHeightDp(safeAreaH)
        val w = width.coerceIn(minW, safeAreaW)
        val h = height.coerceIn(minH, safeAreaH)
        val maxX = (safeAreaW - MIN_VISIBLE_TITLE_DP).coerceAtLeast(0f)
        val clampedX = x.coerceIn(-(w - 80f).coerceAtLeast(0f), maxX)
        val maxY = (safeAreaH - MIN_VISIBLE_TITLE_DP).coerceAtLeast(0f)
        val clampedY = y.coerceIn(0f, maxY)
        return WindowRect(clampedX, clampedY, w, h)
    }

    fun defaultRect(
        areaWidthDp: Float,
        areaHeightDp: Float,
        existingCount: Int,
        isPortrait: Boolean
    ): WindowRect {
        val safeW = areaWidthDp.coerceAtLeast(280f)
        val safeH = areaHeightDp.coerceAtLeast(220f)
        val offset = ((existingCount % 6) * 22f)
        val targetW = if (isPortrait) (safeW - 20f).coerceAtLeast(260f) else (safeW * 0.72f).coerceIn(480f, 920f)
        val targetH = if (isPortrait) (safeH * 0.68f).coerceAtLeast(320f) else (safeH * 0.78f).coerceIn(320f, 640f)
        val startX = if (isPortrait) 10f else ((safeW - targetW) / 2f + offset - 30f)
        val startY = if (isPortrait) 16f + offset * 0.5f else ((safeH - targetH) / 2f + offset - 20f)
        return clamp(startX, startY, targetW, targetH, safeW, safeH)
    }

    fun snapRect(zone: SnapZone, areaWidthDp: Float, areaHeightDp: Float): WindowRect {
        val w = areaWidthDp.coerceAtLeast(240f)
        val h = areaHeightDp.coerceAtLeast(180f)
        val g = GAP_DP
        val halfW = ((w - g * 3f) / 2f).coerceAtLeast(120f)
        val halfH = ((h - g * 3f) / 2f).coerceAtLeast(120f)
        val thirdW = ((w - g * 4f) / 3f).coerceAtLeast(100f)
        val fullW = (w - g * 2f).coerceAtLeast(200f)
        val fullH = (h - g * 2f).coerceAtLeast(160f)
        return when (zone) {
            SnapZone.NONE -> WindowRect(g * 3f, g * 3f, fullW * 0.74f, fullH * 0.78f)
            SnapZone.LEFT -> WindowRect(g, g, halfW, fullH)
            SnapZone.RIGHT -> WindowRect(g * 2f + halfW, g, halfW, fullH)
            SnapZone.TOP -> WindowRect(g, g, fullW, halfH)
            SnapZone.BOTTOM -> WindowRect(g, g * 2f + halfH, fullW, halfH)
            SnapZone.TOP_LEFT -> WindowRect(g, g, halfW, halfH)
            SnapZone.TOP_RIGHT -> WindowRect(g * 2f + halfW, g, halfW, halfH)
            SnapZone.BOTTOM_LEFT -> WindowRect(g, g * 2f + halfH, halfW, halfH)
            SnapZone.BOTTOM_RIGHT -> WindowRect(g * 2f + halfW, g * 2f + halfH, halfW, halfH)
            SnapZone.COL_1_3 -> WindowRect(g, g, thirdW, fullH)
            SnapZone.COL_2_3 -> WindowRect(g * 2f + thirdW, g, thirdW, fullH)
            SnapZone.COL_3_3 -> WindowRect(g * 3f + thirdW * 2f, g, thirdW, fullH)
        }
    }

    fun detectEdgeSnapZone(
        pointerXDp: Float,
        pointerYDp: Float,
        areaWidthDp: Float,
        areaHeightDp: Float
    ): SnapZone {
        val edge = 28f
        val cornerY = 76f
        val atLeft = pointerXDp <= edge
        val atRight = pointerXDp >= areaWidthDp - edge
        val atTop = pointerYDp <= edge
        val atBottom = pointerYDp >= areaHeightDp - edge
        return when {
            atLeft && pointerYDp <= cornerY -> SnapZone.TOP_LEFT
            atRight && pointerYDp <= cornerY -> SnapZone.TOP_RIGHT
            atLeft && pointerYDp >= areaHeightDp - cornerY -> SnapZone.BOTTOM_LEFT
            atRight && pointerYDp >= areaHeightDp - cornerY -> SnapZone.BOTTOM_RIGHT
            atLeft -> SnapZone.LEFT
            atRight -> SnapZone.RIGHT
            atTop -> SnapZone.TOP
            atBottom -> SnapZone.BOTTOM
            else -> SnapZone.NONE
        }
    }

    fun applySnap(
        window: ManagedWindow,
        zone: SnapZone,
        areaWidthDp: Float,
        areaHeightDp: Float
    ): ManagedWindow {
        val rect = snapRect(zone, areaWidthDp, areaHeightDp)
        val saveRestore = window.stateMode == WindowStateMode.NORMAL
        return window.copy(
            xDp = rect.xDp,
            yDp = rect.yDp,
            widthDp = rect.widthDp,
            heightDp = rect.heightDp,
            restoreXDp = if (saveRestore) window.xDp else window.restoreXDp,
            restoreYDp = if (saveRestore) window.yDp else window.restoreYDp,
            restoreWidthDp = if (saveRestore) window.widthDp else window.restoreWidthDp,
            restoreHeightDp = if (saveRestore) window.heightDp else window.restoreHeightDp,
            stateMode = if (zone == SnapZone.NONE) WindowStateMode.NORMAL else WindowStateMode.SNAPPED,
            snapZone = zone
        )
    }

    data class WindowRect(
        val xDp: Float,
        val yDp: Float,
        val widthDp: Float,
        val heightDp: Float
    )
}
