package com.jassycliq.orbit.checks

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PointerInputLambdaKeyTest {
    @Test
    fun `a callback as a key fails`() {
        val result = compile(
            """
            fun tap(url: String, onOpen: () -> Unit, onHold: ((Int) -> Unit)?, onTap: Click) {
                Modifier.pointerInput(onOpen) { onOpen() }
                Modifier.pointerInput(url, onHold) { }
                Modifier.pointerInput(url, url, onOpen) { }
                Modifier.pointerInput(key1 = onTap) { }
            }
            """,
        )
        assertEquals(listOf(2, 3, 4, 5), result.errorLines, result.messages)
        assertTrue("rememberUpdatedState" in result.messages, result.messages)
    }

    @Test
    fun `values as keys and callbacks elsewhere pass`() {
        val result = compile(
            """
            fun tap(url: String, onOpen: () -> Unit) {
                Modifier.pointerInput(Unit) { onOpen() }
                Modifier.pointerInput(url, null) { onOpen() }
                Modifier.pointerInput(url, url, url) { onOpen() }
                effect(onOpen) { }
            }
            """,
        )
        assertEquals(emptyList(), result.errorLines, result.messages)
    }

    private fun compile(code: String) = CheckHarness.compile(code, header = PRELUDE)

    private companion object {
        val PRELUDE = """
            package test
            import androidx.compose.ui.input.pointer.Modifier
            import androidx.compose.ui.input.pointer.pointerInput
            typealias Click = () -> Unit
            fun effect(key1: Any?, block: suspend () -> Unit) {}

        """
    }
}
