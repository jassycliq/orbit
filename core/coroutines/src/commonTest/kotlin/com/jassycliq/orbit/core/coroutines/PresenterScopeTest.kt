package com.jassycliq.orbit.core.coroutines

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest

class PresenterScopeTest {
    private fun scope(dispatcher: TestDispatcher, onError: suspend (Throwable) -> Unit) =
        PresenterScope(OrbitDispatchers.single(dispatcher), CoroutineErrors(), onError)

    @Test
    fun aFailureGoesToTheScreenHandlerAndSparesSiblings() = runTest {
        val seen = mutableListOf<String?>()
        val scope = scope(UnconfinedTestDispatcher(testScheduler)) { seen += it.message }
        val sibling = scope.launch { awaitCancellation() }
        scope.launch { error("boom") }
        assertEquals(listOf<String?>("boom"), seen)
        assertTrue(sibling.isActive)
        // The scope still takes new work after a failure.
        scope.launch { error("again") }
        assertEquals(listOf<String?>("boom", "again"), seen)
        scope.close()
    }

    @Test
    fun aCallsOwnHandlerReplacesTheScreenHandler() = runTest {
        val screen = mutableListOf<Throwable>()
        val local = mutableListOf<String?>()
        val scope = scope(UnconfinedTestDispatcher(testScheduler)) { screen += it }
        scope.launch(onError = { local += it.message }) { error("rollback") }
        assertEquals(listOf<String?>("rollback"), local)
        assertTrue(screen.isEmpty())
        scope.close()
    }

    @Test
    fun cancellationIsNotAFailure() = runTest {
        val screen = mutableListOf<Throwable>()
        val local = mutableListOf<Throwable>()
        val scope = scope(UnconfinedTestDispatcher(testScheduler)) { screen += it }
        val plain = scope.launch { awaitCancellation() }
        val handled = scope.launch(onError = { local += it }) { awaitCancellation() }
        plain.cancel()
        handled.cancel()
        scope.close()
        assertTrue(screen.isEmpty())
        assertTrue(local.isEmpty())
    }

    @Test
    fun aThrowingHandlerIsOnlyLogged() = runTest {
        var calls = 0
        val scope = scope(UnconfinedTestDispatcher(testScheduler)) {
            calls++
            error("handler broke")
        }
        scope.launch { error("boom") }
        assertEquals(1, calls)
        scope.close()
    }
}
