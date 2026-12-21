package com.jassycliq.orbit.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.jassycliq.orbit.data.platform.PlatformContext
import com.jassycliq.orbit.data.platform.createDataStore
import com.jassycliq.orbit.data.source.SessionScoped
import com.jassycliq.orbit.data.source.SourceSession
import com.jassycliq.orbit.data.source.SourceSessionScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn

/**
 * The DataStore a source session keeps its item data in (read history, saved categories, visits). Reddit uses
 * the app's main store, where that data lived before sources existed; each Lemmy instance gets its own file.
 */
@ContributesTo(SourceSessionScope::class)
@BindingContainer
object SessionStorageBindings {
    @Provides
    @SingleIn(SourceSessionScope::class)
    @SessionScoped
    fun sessionDataStore(session: SourceSession, appStore: DataStore<Preferences>, context: PlatformContext): DataStore<Preferences> {
        val scope = session.storageScope ?: return appStore
        return createDataStore(context, sessionFileName(scope))
    }

    /** `source-lemmy@lemmy.world.preferences_pb`; anything but letters, digits, `.`, `-` and `@` becomes `_`. */
    internal fun sessionFileName(storageScope: String): String =
        "source-" + storageScope.replace(Regex("[^A-Za-z0-9.@-]"), "_") + ".preferences_pb"
}
