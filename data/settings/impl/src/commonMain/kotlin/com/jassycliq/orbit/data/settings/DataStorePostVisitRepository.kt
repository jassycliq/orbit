package com.jassycliq.orbit.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.jassycliq.orbit.core.model.VisitLog
import com.jassycliq.orbit.data.source.SessionScoped
import com.jassycliq.orbit.data.source.SourceSessionScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding

/**
 * Keeps the last [VisitLog.MAX] post visits in a single preference. One per source session (Reddit, or a
 * Lemmy instance), on that session's own DataStore.
 */
@Inject
@ContributesBinding(SourceSessionScope::class, binding = binding<@SessionScoped PostVisitRepository>())
@SingleIn(SourceSessionScope::class)
internal class DataStorePostVisitRepository(@SessionScoped private val dataStore: DataStore<Preferences>) : PostVisitRepository {

    override suspend fun recordVisit(postId: String, nowSeconds: Long): Long? {
        var previous: Long? = null
        dataStore.edit { prefs ->
            val raw = prefs[VISITS]
            previous = VisitLog.decode(raw)[postId]
            prefs[VISITS] = VisitLog.record(raw, postId, nowSeconds)
        }
        return previous
    }

    private companion object {
        val VISITS = stringPreferencesKey("comment_visits")
    }
}
