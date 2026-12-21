package com.jassycliq.orbit.data.settings

import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.jassycliq.orbit.core.model.ApiCredentials
import com.jassycliq.orbit.core.model.SourceKind

/**
 * Keeps on-device data about source items apart per source: a Lemmy post id and a Reddit post id can be the
 * same string, and so can two Lemmy instances' ids. The active source is read from the same preferences the
 * data lives in, so a read and the scope it uses always agree. Reddit keeps the original key names
 * ([ApiCredentials.storageScope] is null), so nothing saved before sources existed moves.
 */
internal object SourceScope {
    val DATA_SOURCE = stringPreferencesKey("data_source")
    val LEMMY_INSTANCE = stringPreferencesKey("lemmy_instance")

    fun of(prefs: Preferences): String? {
        val source = SourceKind.entries.firstOrNull { it.name == prefs[DATA_SOURCE] } ?: SourceKind.Reddit
        return ApiCredentials.storageScope(source, prefs[LEMMY_INSTANCE].orEmpty())
    }

    fun string(name: String, prefs: Preferences): Preferences.Key<String> = stringPreferencesKey(scoped(name, of(prefs)))

    fun stringSet(name: String, prefs: Preferences): Preferences.Key<Set<String>> = stringSetPreferencesKey(scoped(name, of(prefs)))

    /** `name` for Reddit, `name@lemmy@host` for a Lemmy instance. */
    fun scoped(name: String, scope: String?): String = if (scope == null) name else "$name@$scope"
}
