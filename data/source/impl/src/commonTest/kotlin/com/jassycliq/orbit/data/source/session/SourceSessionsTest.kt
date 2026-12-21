package com.jassycliq.orbit.data.source.session

import com.jassycliq.orbit.data.settings.testing.InMemoryReadHistoryRepository
import com.jassycliq.orbit.data.settings.testing.InMemorySavedCategoryRepository
import com.jassycliq.orbit.core.coroutines.childScope
import com.jassycliq.orbit.core.model.SourceKind
import com.jassycliq.orbit.data.auth.AuthRepository
import com.jassycliq.orbit.data.settings.CommentSortMemoryRepository
import com.jassycliq.orbit.data.settings.CommunityPrefsRepository
import com.jassycliq.orbit.data.settings.PostVisitRepository
import com.jassycliq.orbit.data.settings.SearchHistoryRepository
import com.jassycliq.orbit.data.source.ContentRepository
import com.jassycliq.orbit.data.source.InboxRepository
import com.jassycliq.orbit.data.source.SourceSession
import com.jassycliq.orbit.data.source.SubmitRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotSame
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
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
        val sessions = SourceSessions(active, { FakeGraph(backgroundScope) }, backgroundScope)
        val history = ActiveReadHistoryRepository(sessions)

        history.markRead("a")
        active.value = world
        runCurrent()
        history.markRead("b")
        assertEquals(listOf("b"), (sessions.active() as FakeGraph).readHistory.readPostIds.value)
    }

    @Test
    fun switchingClosesTheOldSessionAndWaitsForItsWorkBeforeOpeningTheNext() = runTest {
        val active = MutableStateFlow(reddit)
        val made = mutableListOf<SourceSession>()
        val graphs = mutableListOf<FakeGraph>()
        val sessions = SourceSessions(
            active,
            { session ->
                // The previous session's work must be over before the next one can reopen its files.
                assertTrue(graphs.all { it.closed && it.coroutineScope.coroutineContext.job.isCompleted })
                made += session
                FakeGraph(backgroundScope).also { graphs += it }
            },
            backgroundScope,
        )
        val redditGraph = sessions.active() as FakeGraph
        val work = redditGraph.coroutineScope.launch { awaitCancellation() }

        active.value = world
        runCurrent()
        assertTrue(redditGraph.closed)
        assertTrue(work.isCancelled)
        assertFalse((sessions.active() as FakeGraph).closed)

        active.value = reddit
        runCurrent()
        assertNotSame(redditGraph, sessions.active())
        assertEquals(listOf(reddit, world, reddit), made)
    }

    private class FakeGraph(parent: CoroutineScope) : SourceSessionGraph {
        var closed = false
        override val coroutineScope = parent.childScope()
        override fun close() {
            closed = true
            coroutineScope.cancel()
        }

        override val readHistory = InMemoryReadHistoryRepository()
        override val savedCategories = InMemorySavedCategoryRepository()
        override val postVisits = object : PostVisitRepository {
            override suspend fun recordVisit(postId: String, nowSeconds: Long): Long? = null
        }
        override val communityPrefs: CommunityPrefsRepository get() = error("unused")
        override val commentSorts: CommentSortMemoryRepository get() = error("unused")
        override val searchHistory: SearchHistoryRepository get() = error("unused")
        override val content: ContentRepository get() = error("unused")
        override val inbox: InboxRepository get() = error("unused")
        override val submit: SubmitRepository get() = error("unused")
        override val auth: AuthRepository get() = error("unused")
    }
}
