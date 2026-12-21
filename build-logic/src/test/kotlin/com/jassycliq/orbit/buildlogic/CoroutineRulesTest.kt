package com.jassycliq.orbit.buildlogic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CoroutineRulesTest {
    private fun lines(source: String, file: String = "Thing.kt") = CoroutineRules.scan(file, source).map { it.line }

    @Test
    fun flagsSelfMadeScopesAndDispatchers() {
        val source = """
            val a = CoroutineScope(SupervisorJob() + Dispatchers.Default)
            val b = MainScope()
            GlobalScope.launch { }
            withContext(Dispatchers.IO) { }
        """.trimIndent()
        assertEquals(listOf(1, 1, 1, 2, 3, 4), lines(source))
    }

    @Test
    fun flagsRememberCoroutineScopeOnlyInPresenters() {
        val source = "val scope = rememberCoroutineScope()"
        assertEquals(listOf(1), lines(source, "FeedPresenter.kt"))
        assertTrue(lines(source, "FeedUi.kt").isEmpty())
    }

    @Test
    fun flagsHandRolledCancellationCatches() {
        val source = """
            try { load() } catch (e: CancellationException) { throw e } catch (e: Exception) { }
            try { parse() } catch (e: Exception) { }
        """.trimIndent()
        assertEquals(listOf(1), lines(source))
    }

    @Test
    fun skipsCommentsImportsTypesAndMarkedLines() {
        val source = """
            import kotlinx.coroutines.Dispatchers
            // CoroutineScope(Dispatchers.IO) in a comment
            fun take(scope: CoroutineScope) = scope.coroutineContext
            val ok = withContext(Dispatchers.IO) { } // coroutines-ok: not DI-built
            // coroutines-ok: platform callback
            val also = CoroutineScope(Dispatchers.Main)
        """.trimIndent()
        assertTrue(lines(source).isEmpty())
    }
}
