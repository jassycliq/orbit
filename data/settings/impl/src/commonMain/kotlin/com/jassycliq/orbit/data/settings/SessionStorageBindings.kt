package com.jassycliq.orbit.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.jassycliq.orbit.core.coroutines.OrbitDispatchers
import com.jassycliq.orbit.data.platform.PlatformContext
import com.jassycliq.orbit.data.platform.createDataStore
import com.jassycliq.orbit.data.source.SessionCoroutineScope
import com.jassycliq.orbit.data.source.SessionScoped
import com.jassycliq.orbit.data.source.SourceSession
import com.jassycliq.orbit.data.source.SourceSessionScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.plus

/**
 * The DataStore a source session keeps what its accounts share in (their list and tokens), and what's remembered
 * while browsing it signed out; each account's own data is in [AccountStorageBindings]. Reddit uses the app's main
 * store, where it lived before sources existed; each Lemmy instance gets its own file, open while its session is.
 */
@ContributesTo(SourceSessionScope::class)
@BindingContainer
object SessionStorageBindings {
    @Provides
    @SingleIn(SourceSessionScope::class)
    @SessionScoped
    fun sessionDataStore(
        session: SourceSession,
        appStore: DataStore<Preferences>,
        context: PlatformContext,
        @SessionCoroutineScope sessionScope: CoroutineScope,
        dispatchers: OrbitDispatchers,
    ): DataStore<Preferences> {
        val scope = session.storageScope ?: return appStore
        // Runs in the session's scope, so closing the session releases the file for the next time it opens.
        return createDataStore(context, sessionFileName(scope), sessionScope + dispatchers.io)
    }

    /** `source-lemmy@lemmy.world.preferences_pb`; anything but letters, digits, `.`, `-` and `@` becomes `_`. */
    internal fun sessionFileName(storageScope: String): String =
        "source-" + safeFileName(storageScope) + ".preferences_pb"
}

internal fun safeFileName(name: String): String = name.replace(Regex("[^A-Za-z0-9.@-]"), "_")
