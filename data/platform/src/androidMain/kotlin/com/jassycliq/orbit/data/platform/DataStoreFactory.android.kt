package com.jassycliq.orbit.data.platform

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import kotlinx.coroutines.CoroutineScope

actual fun createDataStore(context: PlatformContext, fileName: String, scope: CoroutineScope?): DataStore<Preferences> =
    createDataStoreWithPath(scope) { context.filesDir.resolve(fileName).absolutePath }
