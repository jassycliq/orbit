package com.jassycliq.orbit.data.platform

import androidx.datastore.core.DataMigration
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import kotlinx.coroutines.CoroutineScope

actual fun createDataStore(
    context: PlatformContext,
    fileName: String,
    scope: CoroutineScope?,
    migrations: List<DataMigration<Preferences>>,
): DataStore<Preferences> =
    createDataStoreWithPath(scope, migrations) { context.filesDir.resolve(fileName).absolutePath }
