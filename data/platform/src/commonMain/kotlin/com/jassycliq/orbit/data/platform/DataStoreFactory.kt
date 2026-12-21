package com.jassycliq.orbit.data.platform

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import okio.Path.Companion.toPath

internal const val DATASTORE_FILE = "orbit.preferences_pb"

/** The single app-wide preferences DataStore. Only the file location differs per platform. */
expect fun createDataStore(context: PlatformContext): DataStore<Preferences>

internal fun createDataStoreWithPath(producePath: () -> String): DataStore<Preferences> =
    PreferenceDataStoreFactory.createWithPath(produceFile = { producePath().toPath() })
