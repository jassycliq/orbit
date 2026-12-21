package com.jassycliq.orbit.data.settings.testing

import com.jassycliq.orbit.core.model.CommunityList
import com.jassycliq.orbit.core.model.FeedSortChoice
import com.jassycliq.orbit.data.settings.CommunityPrefsRepository
import com.jassycliq.orbit.data.settings.DefaultFeed
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

@Inject
@SingleIn(AppScope::class)
class InMemoryCommunityPrefsRepository : CommunityPrefsRepository {
    override val favorites = MutableStateFlow(emptyList<String>())
    override val defaultFeed = MutableStateFlow(DefaultFeed())
    override val sorts = MutableStateFlow(emptyMap<String, FeedSortChoice>())

    override suspend fun setFavorite(name: String, favorite: Boolean) = favorites.update { CommunityList.toggleFavorite(it, name, favorite) }

    override suspend fun moveFavorite(from: Int, to: Int) = favorites.update { CommunityList.move(it, from, to) }

    override suspend fun setDefaultFeed(feed: DefaultFeed) {
        defaultFeed.value = feed
    }

    override suspend fun rememberSort(feedKey: String, choice: FeedSortChoice) = sorts.update { it + (feedKey to choice) }
}
