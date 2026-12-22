package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FlightOutlineTest {
    private val ends = FlightEnds()
    private val row = end(Rect(16f, 600f, 384f, 800f), RoundedCornerShape(24f))
    private val viewer = end(Rect(0f, 300f, 400f, 520f), RectangleShape)

    private fun end(rest: Rect, shape: Shape?) = FlightEnd("media", shape, ends, preview = null, isPage = false).also {
        it.rest = rest
        ends.add(it)
    }

    private fun radius(end: FlightEnd, bounds: Rect): Float =
        when (val outline = flightOutline(end, end.shape!!, bounds, LayoutDirection.Ltr, Density(1f))) {
            is Outline.Rounded -> outline.roundRect.topLeftCornerRadius.x
            else -> 0f
        }

    @Test
    fun cornersFollowTheDistanceCovered() {
        listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { t ->
            val bounds = lerp(row.rest!!, viewer.rest!!, t)
            assertEquals(24f * (1f - t), radius(viewer, bounds), 0.1f)
            assertEquals(24f * (1f - t), radius(row, bounds), 0.1f)
        }
    }

    /** Two panes: the row, the open post's header and the viewer all carry the media. */
    @Test
    fun thirdEndNeverMakesThemJump() {
        val header = end(Rect(420f, 100f, 1000f, 460f), RoundedCornerShape(16f))
        val radii = (0..100).map { radius(header, lerp(viewer.rest!!, header.rest!!, it / 100f)) }
        assertEquals(0f, radii.first(), 0.1f)
        assertEquals(16f, radii.last(), 0.1f)
        assertTrue(radii.zipWithNext { a, b -> abs(b - a) }.max() < 1f, "$radii")
    }

    @Test
    fun unclippedEndHasNoSay() {
        end(row.rest!!, shape = null)
        assertEquals(24f, radius(row, row.rest!!), 0.1f)
    }
}
