package com.jassycliq.orbit.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TestTimeSource

class ThrottleFirstTest {
    private val time = TestTimeSource()
    private val gate = ThrottleFirst(window = 400.milliseconds, timeSource = time)

    @Test
    fun firstCallPassesAtOnce() {
        assertTrue(gate.tryPass())
    }

    @Test
    fun callsInsideTheWindowAreDropped() {
        var runs = 0
        gate { runs++ }
        time += 100.milliseconds
        gate { runs++ }
        time += 299.milliseconds
        gate { runs++ }
        assertEquals(1, runs)
    }

    @Test
    fun windowReopensOnceItHasPassed() {
        assertTrue(gate.tryPass())
        time += 400.milliseconds
        assertTrue(gate.tryPass())
    }

    @Test
    fun droppedCallsDoNotExtendTheWindow() {
        assertTrue(gate.tryPass())
        time += 300.milliseconds
        assertFalse(gate.tryPass())
        time += 100.milliseconds
        assertTrue(gate.tryPass())
    }
}
