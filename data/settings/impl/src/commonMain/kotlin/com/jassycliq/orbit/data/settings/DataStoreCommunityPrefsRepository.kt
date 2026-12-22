package com.jassycliq.orbit.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.jassycliq.orbit.core.model.FeedSortChoice
import com.jassycliq.orbit.core.model.CommunityList
import com.jassycliq.orbit.data.source.ActiveUserScope
import com.jassycliq.orbit.data.source.ActiveUserScoped
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

// One per account session (see ActiveUserScope), on that account's own DataStore.
@ContributesBinding(ActiveUserScope::class, binding = binding<@ActiveUserScoped CommunityPrefsRepository>())
@SingleIn(ActiveUserScope::class)
internal class DataStoreCommunityPrefsRepository(
    @ActiveUserScoped private val dataStore: DataStore<Preferences>,
) : CommunityPrefsRepository {

    override val favorites: Flow<List<String>> = dataStore.data.map { it.favorites() }.distinctUntilChanged()

    override val defaultFeed: Flow<DefaultFeed> =
        dataStore.data.map { DefaultFeed(it[DEFAULT_FEED]?.takeIf(String::isNotBlank), it[DEFAULT_FEED_TITLE]) }.distinctUntilChanged()

    override suspend fun setFavorite(name: String, favorite: Boolean) {
        dataStore.edit { it.setFavorites(CommunityList.toggleFavorite(it.favorites(), name, favorite)) }
    }

    override suspend fun moveFavorite(from: Int, to: Int) {
        dataStore.edit { it.setFavorites(CommunityList.move(it.favorites(), from, to)) }
    }

    override suspend fun setDefaultFeed(feed: DefaultFeed) {
        dataStore.edit { prefs ->
            feed.community.let { if (it == null) prefs.remove(DEFAULT_FEED) else prefs[DEFAULT_FEED] = it }
            feed.title.let { if (it == null) prefs.remove(DEFAULT_FEED_TITLE) else prefs[DEFAULT_FEED_TITLE] = it }
        }
    }

    override val sorts: Flow<Map<String, FeedSortChoice>> = dataStore.data.map { prefs ->
        prefs[FEED_SORTS].orEmpty().mapNotNull { entry ->
            val feed = entry.substringBeforeLast('=', "")
            FeedSortChoice.decode(entry.substringAfterLast('=')).takeIf { feed.isNotEmpty() }?.let { feed to it }
        }.toMap()
    }.distinctUntilChanged()

    override suspend fun rememberSort(feedKey: String, choice: FeedSortChoice) {
        dataStore.edit { prefs ->
            val others = prefs[FEED_SORTS].orEmpty().filterNot { it.substringBeforeLast('=', "") == feedKey }
            prefs[FEED_SORTS] = others.toSet() + "$feedKey=${choice.encode()}"
        }
    }

    // An ordered list, so one newline-separated string (names never contain newlines) rather than a set.
    private fun Preferences.favorites(): List<String> = this[FAVORITES].orEmpty().split('\n').filter { it.isNotBlank() }

    private fun MutablePreferences.setFavorites(names: List<String>) {
        this[FAVORITES] = names.joinToString("\n")
    }

    internal companion object {
        private val FAVORITES = stringPreferencesKey("community_favorites")
        private val DEFAULT_FEED = stringPreferencesKey("community_default_feed")
        private val DEFAULT_FEED_TITLE = stringPreferencesKey("community_default_feed_title")
        private val FEED_SORTS = stringSetPreferencesKey("community_feed_sorts")

        /** What an account takes over from its server's store (see AccountStorageBindings). */
        val KEYS: List<Preferences.Key<*>> = listOf(FAVORITES, DEFAULT_FEED, DEFAULT_FEED_TITLE, FEED_SORTS)
    }
}
