package com.jassycliq.orbit.checks

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RawFlightStateTest {
    @Test
    fun `reading Compose's own flight state fails`() {
        val result = compile(
            """
            fun landed(shared: SharedTransitionScope, screen: Transition<EnterExitState>): Boolean {
                if (shared.isTransitionActive) return false
                if (screen.targetState == EnterExitState.PostExit) return false
                if (screen.currentState != EnterExitState.Visible) return false
                return !screen.isRunning
            }
            """,
        )
        assertEquals(listOf(2, 3, 4, 5), result.errorLines, result.messages)
        assertTrue("MediaFlight" in result.messages, result.messages)
    }

    @Test
    fun `a module's own transitions and other properties pass`() {
        val result = compile(
            """
            fun moving(tabs: Transition<Int>, screen: Transition<EnterExitState>): Boolean =
                tabs.targetState != tabs.currentState || tabs.isRunning || screen.label == null
            """,
        )
        assertEquals(emptyList(), result.errorLines, result.messages)
    }

    private fun compile(code: String) = CheckHarness.compile(code, header = PRELUDE)

    private companion object {
        val PRELUDE = """
            package test
            import androidx.compose.animation.EnterExitState
            import androidx.compose.animation.SharedTransitionScope
            import androidx.compose.animation.core.Transition

        """
    }
}
