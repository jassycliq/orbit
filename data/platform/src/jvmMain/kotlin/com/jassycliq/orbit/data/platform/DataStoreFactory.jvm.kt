package com.jassycliq.orbit.data.platform

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import java.io.File
import java.io.IOException

actual fun createDataStore(context: PlatformContext): DataStore<Preferences> =
    createDataStoreWithPath {
        val dir = File(System.getProperty("user.home"), ".orbit")
        if (!dir.exists() && !dir.mkdirs()) throw IOException("Failed to create ${dir.absolutePath}")
        File(dir, DATASTORE_FILE).absolutePath
    }
