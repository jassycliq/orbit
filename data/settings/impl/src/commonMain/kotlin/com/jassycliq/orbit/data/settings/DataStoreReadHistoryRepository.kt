package com.jassycliq.orbit.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.jassycliq.orbit.core.model.ReadHistory
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

@Inject
@ContributesBinding(AppScope::class)
@SingleIn(AppScope::class)
internal class DataStoreReadHistoryRepository(
    private val dataStore: DataStore<Preferences>,
) : ReadHistoryRepository {

    // Each source (and Lemmy instance) has its own history: see SourceScope.
    override val readPostIds: Flow<List<String>> =
        dataStore.data.map { decode(it[SourceScope.string(READ_POSTS, it)]) }.distinctUntilChanged()

    override suspend fun markRead(postId: String) {
        dataStore.edit { prefs ->
            val key = SourceScope.string(READ_POSTS, prefs)
            prefs[key] = ReadHistory.append(decode(prefs[key]), postId.removePrefix("t3_")).joinToString(",")
        }
    }

    override suspend fun clear() {
        dataStore.edit { it.remove(SourceScope.string(READ_POSTS, it)) }
    }

    private fun decode(value: String?): List<String> = value?.split(',')?.filter { it.isNotBlank() }.orEmpty()

    private companion object {
        // Comma-joined: 5,000 base-36 ids is ~40 KB, well within a preferences value.
        const val READ_POSTS = "read_post_ids"
    }
}
