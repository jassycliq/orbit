package com.jassycliq.orbit.data.platform

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences

actual fun createDataStore(context: PlatformContext): DataStore<Preferences> =
    createDataStoreWithPath { context.filesDir.resolve(DATASTORE_FILE).absolutePath }
