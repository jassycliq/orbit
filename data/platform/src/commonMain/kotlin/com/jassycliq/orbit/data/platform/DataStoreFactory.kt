package com.jassycliq.orbit.data.platform

import androidx.datastore.core.DataMigration
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import kotlinx.coroutines.CoroutineScope
import okio.Path.Companion.toPath

internal const val DATASTORE_FILE = "orbit.preferences_pb"

/**
 * A preferences DataStore in the app's files: [fileName] defaults to the app-wide store. Only the folder
 * differs per platform. Only one store may be open on a file at a time (DataStore refuses a second). A store
 * that lives for the whole process can leave [scope] null; one that closes earlier passes a scope it cancels,
 * which releases the file once that scope's work has ended. [migrations] run before the first read.
 */
expect fun createDataStore(
    context: PlatformContext,
    fileName: String = DATASTORE_FILE,
    scope: CoroutineScope? = null,
    migrations: List<DataMigration<Preferences>> = emptyList(),
): DataStore<Preferences>

internal fun createDataStoreWithPath(
    scope: CoroutineScope?,
    migrations: List<DataMigration<Preferences>>,
    producePath: () -> String,
): DataStore<Preferences> =
    if (scope == null) {
        PreferenceDataStoreFactory.createWithPath(migrations = migrations, produceFile = { producePath().toPath() })
    } else {
        PreferenceDataStoreFactory.createWithPath(migrations = migrations, scope = scope, produceFile = { producePath().toPath() })
    }
