package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.ui.unit.IntSize
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FoldMotionTest {
    @Test
    fun turningTheDeviceIsNotAFold() {
        assertTrue(isRotation(IntSize(1080, 2400), IntSize(2400, 1080)))
        // A foldable's two screens, a split screen, and no change at all.
        assertFalse(isRotation(IntSize(1248, 1972), IntSize(2448, 1848)))
        assertFalse(isRotation(IntSize(2560, 1600), IntSize(1280, 1600)))
        assertFalse(isRotation(IntSize(1600, 1600), IntSize(1600, 1600)))
    }
}
