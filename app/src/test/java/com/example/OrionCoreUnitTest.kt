package com.example

import com.example.orion.model.SnapZone
import com.example.orion.state.WindowLayoutEngine
import com.example.orion.system.CalculatorEngine
import com.example.orion.system.PinSecurity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OrionCoreUnitTest {

    @Test
    fun calculator_standardAndScientific_evaluatesCorrectly() {
        assertEquals("14", CalculatorEngine.formatResult(CalculatorEngine.evaluate("2+3×4").getOrThrow()))
        assertEquals("9", CalculatorEngine.formatResult(CalculatorEngine.evaluate("√(81)").getOrThrow()))
        assertEquals("1", CalculatorEngine.formatResult(CalculatorEngine.evaluate("sin(90)", useDegrees = true).getOrThrow()))
        assertEquals("120", CalculatorEngine.formatResult(CalculatorEngine.evaluate("5!").getOrThrow()))
        assertEquals("16", CalculatorEngine.formatResult(CalculatorEngine.evaluate("2^4").getOrThrow()))
        assertTrue(CalculatorEngine.evaluate("10/0").isFailure)
    }

    @Test
    fun windowLayout_clampPreventsDisappearingOffscreen() {
        val clamped = WindowLayoutEngine.clamp(
            x = 2000f,
            y = -120f,
            width = 100f,
            height = 80f,
            areaWidthDp = 800f,
            areaHeightDp = 360f
        )
        assertTrue(clamped.yDp >= 0f)
        assertTrue(clamped.xDp <= 800f - WindowLayoutEngine.MIN_VISIBLE_TITLE_DP)
        assertTrue(clamped.widthDp >= WindowLayoutEngine.minWidthDp(800f))
        assertTrue(clamped.heightDp >= WindowLayoutEngine.minHeightDp(360f))
    }

    @Test
    fun windowLayout_snapZones_computeNonOverlappingHalves() {
        val left = WindowLayoutEngine.snapRect(SnapZone.LEFT, 800f, 400f)
        val right = WindowLayoutEngine.snapRect(SnapZone.RIGHT, 800f, 400f)
        assertTrue(left.xDp + left.widthDp <= right.xDp)
        assertEquals(SnapZone.TOP_LEFT, WindowLayoutEngine.detectEdgeSnapZone(10f, 20f, 800f, 400f))
        assertEquals(SnapZone.RIGHT, WindowLayoutEngine.detectEdgeSnapZone(795f, 200f, 800f, 400f))
        assertEquals(SnapZone.NONE, WindowLayoutEngine.detectEdgeSnapZone(400f, 200f, 800f, 400f))
    }

    @Test
    fun pinSecurity_pbkdf2HashAndVerify() {
        val (salt, hash) = PinSecurity.hashPin("4829")
        assertTrue(PinSecurity.verifyPin("4829", salt, hash))
        assertFalse(PinSecurity.verifyPin("0000", salt, hash))
        assertFalse(PinSecurity.verifyPin("4829", null, hash))
    }
}
