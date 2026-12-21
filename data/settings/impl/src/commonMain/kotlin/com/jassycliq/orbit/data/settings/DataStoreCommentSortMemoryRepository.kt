package com.jassycliq.orbit.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.jassycliq.orbit.core.model.CommentSort
import com.jassycliq.orbit.core.model.SortMemoryLog
import com.jassycliq.orbit.data.source.SessionScoped
import com.jassycliq.orbit.data.source.SourceSessionScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import kotlinx.coroutines.flow.first

/**
 * The last [SortMemoryLog.MAX] subreddits' and posts' comment sorts, one preference each. One per source session
 * (Reddit, or a Lemmy instance), on that session's own DataStore.
 */
@ContributesBinding(SourceSessionScope::class, binding = binding<@SessionScoped CommentSortMemoryRepository>())
@SingleIn(SourceSessionScope::class)
internal class DataStoreCommentSortMemoryRepository(
    @SessionScoped private val dataStore: DataStore<Preferences>,
) : CommentSortMemoryRepository {

    // Subreddit names are case-insensitive.
    override suspend fun forSubreddit(name: String): CommentSort? = read(BY_SUBREDDIT, name.lowercase())

    override suspend fun forPost(postId: String): CommentSort? = read(BY_POST, postId)

    override suspend fun rememberForSubreddit(name: String, sort: CommentSort) = write(BY_SUBREDDIT, name.lowercase(), sort)

    override suspend fun rememberForPost(postId: String, sort: CommentSort) = write(BY_POST, postId, sort)

    private suspend fun read(key: Preferences.Key<String>, item: String): CommentSort? =
        SortMemoryLog.decode(dataStore.data.first()[key])[item]

    private suspend fun write(key: Preferences.Key<String>, item: String, sort: CommentSort) {
        if (item.isBlank()) return
        dataStore.edit { it[key] = SortMemoryLog.record(it[key], item, sort) }
    }

    private companion object {
        val BY_SUBREDDIT = stringPreferencesKey("comment_sort_by_subreddit")
        val BY_POST = stringPreferencesKey("comment_sort_by_post")
    }
}
