package com.jassycliq.orbit.data.source.session

import com.jassycliq.orbit.core.model.SourceKind
import com.jassycliq.orbit.data.auth.AuthRepository
import com.jassycliq.orbit.data.settings.CommunityPrefsRepository
import com.jassycliq.orbit.data.settings.PostVisitRepository
import com.jassycliq.orbit.data.settings.ReadHistoryRepository
import com.jassycliq.orbit.data.settings.SavedCategoryRepository
import com.jassycliq.orbit.data.source.ContentRepository
import com.jassycliq.orbit.data.source.InboxRepository
import com.jassycliq.orbit.data.source.SourceSession
import com.jassycliq.orbit.data.source.SubmitRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

class SourceSessionsTest {
    private val reddit = SourceSession(SourceKind.Reddit, null)
    private val world = SourceSession(SourceKind.Lemmy, "lemmy@lemmy.world")

    @Test
    fun eachSessionHasItsOwnStoresAndSwitchingBackReusesThem() = runTest {
        val active = MutableStateFlow(reddit)
        val made = mutableListOf<SourceSession>()
        val sessions = SourceSessions(active, { session -> made += session; FakeGraph(session) }, backgroundScope)
        val history = ActiveReadHistoryRepository(sessions)

        history.markRead("a")
        active.value = world
        runCurrent()
        history.markRead("b")
        assertEquals(listOf("b"), (sessions.active() as FakeGraph).read.value)

        val worldGraph = sessions.active()
        active.value = reddit
        runCurrent()
        assertEquals(listOf("a"), (sessions.active() as FakeGraph).read.value)
        active.value = world
        runCurrent()
        assertSame(worldGraph, sessions.active())
        assertEquals(listOf(reddit, world), made)
    }

    private class FakeGraph(session: SourceSession) : SourceSessionGraph {
        val read = MutableStateFlow(emptyList<String>())
        override val readHistory = object : ReadHistoryRepository {
            override val readPostIds: Flow<List<String>> = read
            override suspend fun markRead(postId: String) { read.value += postId }
            override suspend fun clear() { read.value = emptyList() }
        }
        override val savedCategories = object : SavedCategoryRepository {
            override val categories: Flow<List<String>> = read.map { emptyList() }
            override val assignments: Flow<Map<String, String>> = read.map { emptyMap() }
            override suspend fun assign(key: String, category: String?) = Unit
            override suspend fun delete(category: String) = Unit
        }
        override val postVisits = object : PostVisitRepository {
            override suspend fun recordVisit(postId: String, nowSeconds: Long): Long? = null
        }
        override val communityPrefs: CommunityPrefsRepository get() = error("unused")
        override val content: ContentRepository get() = error("unused")
        override val inbox: InboxRepository get() = error("unused")
        override val submit: SubmitRepository get() = error("unused")
        override val auth: AuthRepository get() = error("unused")
    }
}
