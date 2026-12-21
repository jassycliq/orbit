package com.jassycliq.orbit.checks.presenters

import com.jassycliq.orbit.checks.CheckHarness
import kotlin.test.Test
import kotlin.test.assertEquals

class PresenterRetainedStateTest {
    @Test
    fun `state that starts over fails in presenters`() {
        val result = compile(
            """
            fun present(flow: Flow<Int>) {
                val a = remember { mutableStateOf(0) }
                val b = remember { mutableIntStateOf(0) }
                val c = remember { mutableStateListOf<String>() }
                val d = flow.collectAsState(0)
                val e = produceState(0) { }
            }
            """,
        )
        assertEquals(listOf(2, 3, 4, 5, 6), result.errorLines, result.messages)
    }

    @Test
    fun `derived values, StateFlows and other files pass`() {
        val code = """
            fun present(items: List<Int>, state: StateFlow<Int>) {
                val sorted = remember(items) { items.sorted() }
                val big = remember { derivedStateOf { items.size > 3 } }
                val current = state.collectAsState()
            }
            """
        assertEquals(emptyList(), compile(code).errorLines, compile(code).messages)
        assertEquals(emptyList(), compile("fun ui() { val a = remember { mutableStateOf(0) } }", fileName = "FeedUi.kt").errorLines)
    }

    @Test
    fun `marked lines, suppressions, disabled rules and tests pass`() {
        val code = """
            fun present() {
                val a = remember { mutableStateOf(0) } // presenter-state-ok: a fresh picker each visit
                @Suppress("ORBIT_PRESENTER_STATE")
                val b = remember { mutableStateOf(0) }
            }
            """
        assertEquals(emptyList(), compile(code).errorLines, compile(code).messages)
        val plain = "fun present() { val a = remember { mutableStateOf(0) } }"
        assertEquals(emptyList(), compile(plain, tests = true).errorLines)
        assertEquals(emptyList(), compile(plain, disable = listOf("presenter-state")).errorLines)
    }

    private fun compile(code: String, fileName: String = "FeedPresenter.kt", tests: Boolean = false, disable: List<String> = emptyList()) =
        CheckHarness.compile(code, header = HEADER, fileName = fileName, tests = tests, disable = disable)

    private companion object {
        val HEADER = """
            package test
            import androidx.compose.runtime.*
            import kotlinx.coroutines.flow.Flow
            import kotlinx.coroutines.flow.StateFlow
        """
    }
}
