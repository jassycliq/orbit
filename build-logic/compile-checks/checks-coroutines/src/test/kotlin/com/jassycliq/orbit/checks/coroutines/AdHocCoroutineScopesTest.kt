package com.jassycliq.orbit.checks.coroutines

import com.jassycliq.orbit.checks.CheckHarness
import kotlin.test.Test
import kotlin.test.assertEquals

class AdHocCoroutineScopesTest {
    @Test
    fun `self-made scopes and dispatchers fail`() {
        val result = compile(
            """
            suspend fun load() {
                val a = CoroutineScope(SupervisorJob() + Dispatchers.Default)
                val b = MainScope()
                GlobalScope.launch { }
                withContext(Dispatchers.IO) { }
                withContext(Dispatchers.Main) { }
            }
            """,
        )
        assertEquals(listOf(2, 2, 2, 3, 4, 5, 6), result.errorLines, result.messages)
    }

    @Test
    fun `rememberCoroutineScope fails only in presenters`() {
        val code = "fun present() { val scope = rememberCoroutineScope() }"
        assertEquals(listOf(1), compile(code, fileName = "FeedPresenter.kt").errorLines)
        assertEquals(emptyList(), compile(code, fileName = "FeedUi.kt").errorLines)
    }

    @Test
    fun `catching CancellationException fails`() {
        val result = compile(
            """
            fun load(work: () -> Unit) {
                try { work() } catch (e: CancellationException) { throw e } catch (e: Exception) { }
                try { work() } catch (e: kotlin.coroutines.cancellation.CancellationException) { }
                try { work() } catch (e: TimeoutCancellationException) { }
                try { work() } catch (e: Exception) { }
            }
            """,
        )
        assertEquals(listOf(2, 3, 4), result.errorLines, result.messages)
    }

    @Test
    fun `types, comments, marked lines, suppressions and tests pass`() {
        val code = """
            // CoroutineScope(Dispatchers.IO) in a comment
            fun take(scope: CoroutineScope, dispatcher: CoroutineDispatcher) = scope.coroutineContext
            suspend fun run() {
                withContext(Dispatchers.IO) { } // coroutines-ok: not DI-built
                // coroutines-ok: platform callback
                val also = CoroutineScope(Dispatchers.Main)
                @Suppress("ORBIT_AD_HOC_COROUTINES")
                val suppressed = MainScope()
            }
            """
        assertEquals(emptyList(), compile(code).errorLines, compile(code).messages)
        assertEquals(emptyList(), compile("fun t() { MainScope() }", tests = true).errorLines)
        assertEquals(emptyList(), compile("fun t() { MainScope() }", disable = listOf("coroutine-scopes")).errorLines)
    }

    private fun compile(code: String, fileName: String = "Test.kt", tests: Boolean = false, disable: List<String> = emptyList()) =
        CheckHarness.compile(code, header = HEADER, fileName = fileName, tests = tests, disable = disable)

    private companion object {
        val HEADER = """
            package test
            import androidx.compose.runtime.rememberCoroutineScope
            import kotlinx.coroutines.*
        """
    }
}
