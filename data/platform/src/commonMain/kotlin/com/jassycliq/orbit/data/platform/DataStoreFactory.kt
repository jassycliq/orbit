package com.jassycliq.orbit.data.platform

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import okio.Path.Companion.toPath

internal const val DATASTORE_FILE = "orbit.preferences_pb"

/**
 * A preferences DataStore in the app's files: [fileName] defaults to the app-wide store. Only the folder
 * differs per platform. Create each file's store once per process (DataStore refuses two on one file).
 */
expect fun createDataStore(context: PlatformContext, fileName: String = DATASTORE_FILE): DataStore<Preferences>

internal fun createDataStoreWithPath(producePath: () -> String): DataStore<Preferences> =
    PreferenceDataStoreFactory.createWithPath(produceFile = { producePath().toPath() })
