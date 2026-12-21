package com.jassycliq.orbit.data.settings

import kotlinx.coroutines.flow.Flow

/**
 * The Search tab's recent searches for one source session, newest first (see
 * [com.jassycliq.orbit.core.model.RecentSearches]). Per session, like favorites: a search on one source isn't one
 * on another.
 */
interface SearchHistoryRepository {
    val recent: Flow<List<String>>

    suspend fun add(query: String)

    suspend fun remove(query: String)

    suspend fun clear()
}
