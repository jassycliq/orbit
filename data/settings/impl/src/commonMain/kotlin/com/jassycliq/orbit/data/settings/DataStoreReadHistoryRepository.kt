package com.jassycliq.orbit.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.jassycliq.orbit.core.model.ReadHistory
import com.jassycliq.orbit.data.source.ActiveUserScope
import com.jassycliq.orbit.data.source.ActiveUserScoped
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

// One per account session (see ActiveUserScope), on that account's own DataStore.
@ContributesBinding(ActiveUserScope::class, binding = binding<@ActiveUserScoped ReadHistoryRepository>())
@SingleIn(ActiveUserScope::class)
internal class DataStoreReadHistoryRepository(
    @ActiveUserScoped private val dataStore: DataStore<Preferences>,
) : ReadHistoryRepository {

    override val readPostIds: Flow<List<String>> = dataStore.data.map { decode(it[READ_POSTS]) }.distinctUntilChanged()

    override suspend fun markRead(postId: String) {
        dataStore.edit { prefs ->
            prefs[READ_POSTS] = ReadHistory.append(decode(prefs[READ_POSTS]), postId.removePrefix("t3_")).joinToString(",")
        }
    }

    override suspend fun clear() {
        dataStore.edit { it.remove(READ_POSTS) }
    }

    private fun decode(value: String?): List<String> = value?.split(',')?.filter { it.isNotBlank() }.orEmpty()

    internal companion object {
        // Comma-joined: 5,000 base-36 ids is ~40 KB, well within a preferences value.
        private val READ_POSTS = stringPreferencesKey("read_post_ids")

        /** What an account takes over from its server's store (see AccountStorageBindings). */
        val KEYS: List<Preferences.Key<*>> = listOf(READ_POSTS)
    }
}
