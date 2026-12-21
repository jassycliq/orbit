package com.jassycliq.orbit.data.source.session

import com.jassycliq.orbit.data.settings.PostVisitRepository
import com.jassycliq.orbit.data.settings.ReadHistoryRepository
import com.jassycliq.orbit.data.settings.SavedCategoryRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest

// What features inject: each forwards to the active source session's own instance (see SourceSessionGraph).

@OptIn(ExperimentalCoroutinesApi::class)
@Inject
@ContributesBinding(AppScope::class)
internal class ActiveReadHistoryRepository(private val sessions: SourceSessions) : ReadHistoryRepository {
    override val readPostIds: Flow<List<String>> = sessions.current.flatMapLatest { it.readHistory.readPostIds }

    override suspend fun markRead(postId: String) = sessions.active().readHistory.markRead(postId)

    override suspend fun clear() = sessions.active().readHistory.clear()
}

@OptIn(ExperimentalCoroutinesApi::class)
@Inject
@ContributesBinding(AppScope::class)
internal class ActiveSavedCategoryRepository(private val sessions: SourceSessions) : SavedCategoryRepository {
    override val categories: Flow<List<String>> = sessions.current.flatMapLatest { it.savedCategories.categories }

    override val assignments: Flow<Map<String, String>> = sessions.current.flatMapLatest { it.savedCategories.assignments }

    override suspend fun assign(key: String, category: String?) = sessions.active().savedCategories.assign(key, category)

    override suspend fun delete(category: String) = sessions.active().savedCategories.delete(category)
}

@Inject
@ContributesBinding(AppScope::class)
internal class ActivePostVisitRepository(private val sessions: SourceSessions) : PostVisitRepository {
    override suspend fun recordVisit(postId: String, nowSeconds: Long): Long? = sessions.active().postVisits.recordVisit(postId, nowSeconds)
}
