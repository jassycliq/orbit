package com.jassycliq.orbit.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.jassycliq.orbit.core.model.RecentSearches
import com.jassycliq.orbit.data.source.ActiveUserScope
import com.jassycliq.orbit.data.source.ActiveUserScoped
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

// One per account session (see ActiveUserScope), on that account's own DataStore.
@ContributesBinding(ActiveUserScope::class, binding = binding<@ActiveUserScoped SearchHistoryRepository>())
@SingleIn(ActiveUserScope::class)
internal class DataStoreSearchHistoryRepository(
    @ActiveUserScoped private val dataStore: DataStore<Preferences>,
) : SearchHistoryRepository {

    override val recent: Flow<List<String>> = dataStore.data.map { it.recent() }.distinctUntilChanged()

    override suspend fun add(query: String) = update { RecentSearches.add(it, query) }

    override suspend fun remove(query: String) = update { RecentSearches.remove(it, query) }

    override suspend fun clear() = update { emptyList() }

    private suspend fun update(change: (List<String>) -> List<String>) {
        dataStore.edit { prefs -> prefs[RECENT] = change(prefs.recent()).joinToString("\n") }
    }

    // An ordered list, so one newline-separated string (a search field is single-line) rather than a set.
    private fun Preferences.recent(): List<String> = this[RECENT].orEmpty().split('\n').filter { it.isNotBlank() }

    internal companion object {
        private val RECENT = stringPreferencesKey("search_recent")

        /** What an account takes over from its server's store (see AccountStorageBindings). */
        val KEYS: List<Preferences.Key<*>> = listOf(RECENT)
    }
}
