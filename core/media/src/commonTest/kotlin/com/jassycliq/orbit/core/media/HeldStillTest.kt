package com.jassycliq.orbit.core.media

import com.jassycliq.orbit.core.designsystem.components.RowItemPlace
import kotlin.test.Test
import kotlin.test.assertNull
import kotlin.test.assertSame

class HeldStillTest {
    private val stopped = SharedVideoPlayersTest.Frame()
    private val later = SharedVideoPlayersTest.Frame()

    @Test
    fun keepsTheFrameItHadWhenItsItemLeft() {
        val held = HeldStill()
        assertNull(held.update(RowItemPlace.Leaving, null))
        assertSame(stopped, held.update(RowItemPlace.Leaving, stopped))
        assertSame(stopped, held.update(RowItemPlace.Leaving, null))
        assertSame(stopped, held.update(RowItemPlace.Pane, later))
        assertSame(stopped, held.update(RowItemPlace.Returning, null))
        assertSame(later, held.update(RowItemPlace.Returning, later))
        assertNull(held.update(RowItemPlace.Row, null))
    }

    @Test
    fun takesNothingThatPlayedInThePane() {
        val held = HeldStill()
        held.update(RowItemPlace.Leaving, null)
        assertNull(held.update(RowItemPlace.Pane, later))
    }
}
