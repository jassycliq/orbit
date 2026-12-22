package com.jassycliq.orbit.data.source.session

import com.jassycliq.orbit.core.coroutines.childScope
import com.jassycliq.orbit.data.auth.AuthRepository
import com.jassycliq.orbit.data.settings.CommentSortMemoryRepository
import com.jassycliq.orbit.data.settings.CommunityPrefsRepository
import com.jassycliq.orbit.data.settings.PostVisitRepository
import com.jassycliq.orbit.data.settings.SearchHistoryRepository
import com.jassycliq.orbit.data.settings.testing.InMemoryReadHistoryRepository
import com.jassycliq.orbit.data.settings.testing.InMemorySavedCategoryRepository
import com.jassycliq.orbit.data.source.ContentRepository
import com.jassycliq.orbit.data.source.InboxRepository
import com.jassycliq.orbit.data.source.SourceSession
import com.jassycliq.orbit.data.source.SubmitRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel

    /** A session graph with only the parts the tests use. */
internal class FakeSessionGraph(
    override val session: SourceSession,
    parent: CoroutineScope,
    private val accounts: AuthRepository? = null,
) : SourceSessionGraph {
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
        override val auth: AuthRepository get() = accounts ?: error("unused")
    }
