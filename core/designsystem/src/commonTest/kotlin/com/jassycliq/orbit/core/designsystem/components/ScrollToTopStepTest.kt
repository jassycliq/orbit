package com.jassycliq.orbit.core.designsystem.components

import kotlin.test.Test
import kotlin.test.assertEquals

class ScrollToTopStepTest {
    private val top = ListPosition(0, 0)
    private val deep = ListPosition(42, 120)

    @Test
    fun scrolledDownGoesToTopAndRemembersWhere() {
        assertEquals(ScrollToTopStep.ToTop(deep), ScrollToTopStep.next(deep, saved = null))
    }

    @Test
    fun scrolledDownIgnoresAnOlderSavedSpot() {
        assertEquals(ScrollToTopStep.ToTop(deep), ScrollToTopStep.next(deep, saved = ListPosition(3, 0)))
    }

    @Test
    fun atTopAfterAJumpGoesBack() {
        assertEquals(ScrollToTopStep.Return(deep), ScrollToTopStep.next(top, saved = deep))
    }

    @Test
    fun atTopWithNothingSavedStays() {
        assertEquals(ScrollToTopStep.Stay, ScrollToTopStep.next(top, saved = null))
    }

    @Test
    fun slightlyIntoTheFirstItemIsNotTheTop() {
        assertEquals(ScrollToTopStep.ToTop(ListPosition(0, 8)), ScrollToTopStep.next(ListPosition(0, 8), saved = null))
    }
}
