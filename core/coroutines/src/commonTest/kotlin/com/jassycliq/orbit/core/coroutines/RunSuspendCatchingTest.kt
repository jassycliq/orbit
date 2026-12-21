package com.jassycliq.orbit.core.coroutines

import kotlin.coroutines.cancellation.CancellationException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.test.runTest

class RunSuspendCatchingTest {
    @Test
    fun wrapsResultsAndFailures() = runTest {
        assertEquals(2, runSuspendCatching { 1 + 1 }.getOrNull())
        assertEquals("nope", runSuspendCatching<Int> { error("nope") }.exceptionOrNull()?.message)
    }

    @Test
    fun letsCancellationThrough() = runTest {
        assertFailsWith<CancellationException> { runSuspendCatching { throw CancellationException("gone") } }
    }
}
