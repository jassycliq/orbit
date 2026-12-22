package com.jassycliq.orbit.data.source.session

import com.jassycliq.orbit.core.model.SourceKind
import com.jassycliq.orbit.data.source.SourceSession
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotSame
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

class SourceSessionsTest {
    private val reddit = SourceSession(SourceKind.Reddit, null)
    private val world = SourceSession(SourceKind.Lemmy, "lemmy@lemmy.world")

    @Test
    fun eachSessionHasItsOwnStores() = runTest {
        val active = MutableStateFlow(reddit)
        val sessions = SourceSessions(active, { FakeSessionGraph(it, backgroundScope) }, backgroundScope)
        val history = ActiveReadHistoryRepository(sessions)

        history.markRead("a")
        active.value = world
        runCurrent()
        history.markRead("b")
        assertEquals(listOf("b"), (sessions.account() as FakeAccountGraph).readHistory.readPostIds.value)
    }

    @Test
    fun switchingClosesTheOldSessionAndWaitsForItsWorkBeforeOpeningTheNext() = runTest {
        val active = MutableStateFlow(reddit)
        val made = mutableListOf<SourceSession>()
        val graphs = mutableListOf<FakeSessionGraph>()
        val sessions = SourceSessions(
            active,
            { session ->
                // The previous session's work must be over before the next one can reopen its files.
                assertTrue(graphs.all { it.closed && it.coroutineScope.coroutineContext.job.isCompleted })
                made += session
                FakeSessionGraph(session, backgroundScope).also { graphs += it }
            },
            backgroundScope,
        )
        val redditGraph = sessions.active() as FakeSessionGraph
        val work = redditGraph.coroutineScope.launch { awaitCancellation() }

        active.value = world
        runCurrent()
        assertTrue(redditGraph.closed)
        assertTrue(work.isCancelled)
        assertFalse((sessions.active() as FakeSessionGraph).closed)

        active.value = reddit
        runCurrent()
        assertNotSame(redditGraph, sessions.active())
        assertEquals(listOf(reddit, world, reddit), made)
    }

    @Test
    fun anotherSessionOpensForOneCallAndTheActiveOneIsReused() = runTest {
        val graphs = mutableListOf<FakeSessionGraph>()
        val sessions = SourceSessions(MutableStateFlow(reddit), { session -> FakeSessionGraph(session, backgroundScope).also { graphs += it } }, backgroundScope)
        val active = sessions.active()
        assertSame(active, sessions.withSession(reddit) { it })
        val other = sessions.withSession(world) { it as FakeSessionGraph }
        assertTrue(other.closed)
        assertSame(active, sessions.active())
        assertEquals(listOf(reddit, world), graphs.map { it.session })
    }
}
