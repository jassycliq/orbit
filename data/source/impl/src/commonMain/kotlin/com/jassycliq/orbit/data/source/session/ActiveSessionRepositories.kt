package com.jassycliq.orbit.data.source.session

import com.jassycliq.orbit.core.model.FeedSortChoice
import com.jassycliq.orbit.core.model.CommentSort
import com.jassycliq.orbit.data.settings.CommentSortMemoryRepository
import com.jassycliq.orbit.data.settings.CommunityPrefsRepository
import com.jassycliq.orbit.data.settings.DefaultFeed
import com.jassycliq.orbit.data.settings.PostVisitRepository
import com.jassycliq.orbit.data.settings.ReadHistoryRepository
import com.jassycliq.orbit.data.settings.SavedCategoryRepository
import com.jassycliq.orbit.data.settings.SearchHistoryRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest

// What features inject: each forwards to the active source session's own instance (see SourceSessionGraph).

@OptIn(ExperimentalCoroutinesApi::class)
@ContributesBinding(AppScope::class)
internal class ActiveReadHistoryRepository(private val sessions: SourceSessions) : ReadHistoryRepository {
    override val readPostIds: Flow<List<String>> = sessions.current.flatMapLatest { it.readHistory.readPostIds }

    override suspend fun markRead(postId: String) = sessions.active().readHistory.markRead(postId)

    override suspend fun clear() = sessions.active().readHistory.clear()
}

@OptIn(ExperimentalCoroutinesApi::class)
@ContributesBinding(AppScope::class)
internal class ActiveSavedCategoryRepository(private val sessions: SourceSessions) : SavedCategoryRepository {
    override val categories: Flow<List<String>> = sessions.current.flatMapLatest { it.savedCategories.categories }

    override val assignments: Flow<Map<String, String>> = sessions.current.flatMapLatest { it.savedCategories.assignments }

    override suspend fun assign(key: String, category: String?) = sessions.active().savedCategories.assign(key, category)

    override suspend fun delete(category: String) = sessions.active().savedCategories.delete(category)
}

@ContributesBinding(AppScope::class)
internal class ActivePostVisitRepository(private val sessions: SourceSessions) : PostVisitRepository {
    override suspend fun recordVisit(postId: String, nowSeconds: Long): Long? = sessions.active().postVisits.recordVisit(postId, nowSeconds)
}

@OptIn(ExperimentalCoroutinesApi::class)
@ContributesBinding(AppScope::class)
internal class ActiveCommunityPrefsRepository(private val sessions: SourceSessions) : CommunityPrefsRepository {
    override val favorites: Flow<List<String>> = sessions.current.flatMapLatest { it.communityPrefs.favorites }

    override val defaultFeed: Flow<DefaultFeed> = sessions.current.flatMapLatest { it.communityPrefs.defaultFeed }

    override suspend fun setFavorite(name: String, favorite: Boolean) = sessions.active().communityPrefs.setFavorite(name, favorite)

    override suspend fun moveFavorite(from: Int, to: Int) = sessions.active().communityPrefs.moveFavorite(from, to)

    override suspend fun setDefaultFeed(feed: DefaultFeed) = sessions.active().communityPrefs.setDefaultFeed(feed)

    override val sorts: Flow<Map<String, FeedSortChoice>> = sessions.current.flatMapLatest { it.communityPrefs.sorts }

    override suspend fun rememberSort(feedKey: String, choice: FeedSortChoice) = sessions.active().communityPrefs.rememberSort(feedKey, choice)
}

@ContributesBinding(AppScope::class)
internal class ActiveCommentSortMemoryRepository(private val sessions: SourceSessions) : CommentSortMemoryRepository {
    override suspend fun forSubreddit(name: String): CommentSort? = sessions.active().commentSorts.forSubreddit(name)

    override suspend fun forPost(postId: String): CommentSort? = sessions.active().commentSorts.forPost(postId)

    override suspend fun rememberForSubreddit(name: String, sort: CommentSort) = sessions.active().commentSorts.rememberForSubreddit(name, sort)

    override suspend fun rememberForPost(postId: String, sort: CommentSort) = sessions.active().commentSorts.rememberForPost(postId, sort)
}

@OptIn(ExperimentalCoroutinesApi::class)
@ContributesBinding(AppScope::class)
internal class ActiveSearchHistoryRepository(private val sessions: SourceSessions) : SearchHistoryRepository {
    override val recent: Flow<List<String>> = sessions.current.flatMapLatest { it.searchHistory.recent }

    override suspend fun add(query: String) = sessions.active().searchHistory.add(query)

    override suspend fun remove(query: String) = sessions.active().searchHistory.remove(query)

    override suspend fun clear() = sessions.active().searchHistory.clear()
}
