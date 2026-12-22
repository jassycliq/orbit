package com.jassycliq.orbit.data.platform

import androidx.datastore.core.DataMigration
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CoroutineScope

actual fun createDataStore(
    context: PlatformContext,
    fileName: String,
    scope: CoroutineScope?,
    migrations: List<DataMigration<Preferences>>,
): DataStore<Preferences> =
    createDataStoreWithPath(scope, migrations) { File(orbitDataDir(), fileName).absolutePath }

/** `~/.orbit`, created on first use. */
internal fun orbitDataDir(): File {
    val dir = File(System.getProperty("user.home"), ".orbit")
    if (!dir.exists() && !dir.mkdirs()) throw IOException("Failed to create ${dir.absolutePath}")
    return dir
}
