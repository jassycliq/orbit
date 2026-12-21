package com.jassycliq.orbit.data.settings

import com.jassycliq.orbit.core.model.FeedSortChoice
import kotlinx.coroutines.flow.Flow

/**
 * The subreddit list's on-device state for one source session: your favorites (in your order) and the feed the
 * Posts tab opens on ("Default Reddit to Load"). Kept per session because community names only mean something
 * on their own source.
 */
interface CommunityPrefsRepository {
    /** Favorite community names, in the order you arranged them. */
    val favorites: Flow<List<String>>

    val defaultFeed: Flow<DefaultFeed>

    suspend fun setFavorite(name: String, favorite: Boolean)

    /** Moves the favorite at [from] to [to] (Edit mode on the subreddit list). */
    suspend fun moveFavorite(from: Int, to: Int)

    suspend fun setDefaultFeed(feed: DefaultFeed)

    /**
     * "Remember Subreddit Sort": the sort last picked on each feed, by [FeedSettings.feedKey]. Per session, since
     * a source's sorts and community names are its own.
     */
    val sorts: Flow<Map<String, FeedSortChoice>>

    suspend fun rememberSort(feedKey: String, choice: FeedSortChoice)
}

/**
 * "Default Reddit to Load": the feed pushed over the subreddit list at launch. [community] uses the data API's
 * feed spec (null = Home, "popular", "all", a community, or `a+b` for a multireddit); [title] names a multireddit.
 */
data class DefaultFeed(val community: String? = null, val title: String? = null)
