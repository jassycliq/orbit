package com.jassycliq.orbit.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.jassycliq.orbit.core.model.RecentSearches
import com.jassycliq.orbit.data.source.SessionScoped
import com.jassycliq.orbit.data.source.SourceSessionScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

// One per source session (Reddit, or a Lemmy instance), on that session's own DataStore.
@ContributesBinding(SourceSessionScope::class, binding = binding<@SessionScoped SearchHistoryRepository>())
@SingleIn(SourceSessionScope::class)
internal class DataStoreSearchHistoryRepository(
    @SessionScoped private val dataStore: DataStore<Preferences>,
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

    private companion object {
        val RECENT = stringPreferencesKey("search_recent")
    }
}
