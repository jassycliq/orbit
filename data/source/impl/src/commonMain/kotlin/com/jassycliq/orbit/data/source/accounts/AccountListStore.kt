package com.jassycliq.orbit.data.source.accounts

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.jassycliq.orbit.core.model.SourceAccount
import com.jassycliq.orbit.core.model.SourceKind
import com.jassycliq.orbit.data.platform.SecretCipher
import com.jassycliq.orbit.data.platform.open
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Remembers which accounts exist where, so ones on inactive services can be listed. Tokens stay with each service. */
internal interface AccountListStore {
    /** Null when nothing was ever saved. */
    suspend fun load(): List<SourceAccount>?

    suspend fun save(accounts: List<SourceAccount>)
}

/** One JSON blob in the app store, encrypted like the services' own account lists. */
@ContributesBinding(AppScope::class)
internal class DataStoreAccountListStore(
    private val dataStore: DataStore<Preferences>,
    private val cipher: SecretCipher,
    private val json: Json,
) : AccountListStore {
    override suspend fun load(): List<SourceAccount>? {
        val raw = cipher.open(dataStore.data.first()[KEY]) ?: return null
        val stored = runCatching { json.decodeFromString(Stored.serializer(), raw) }.getOrNull() ?: return null
        return stored.accounts.mapNotNull { entry ->
            SourceKind.entries.firstOrNull { it.name == entry.source }?.let { SourceAccount(it, entry.instance, entry.username) }
        }
    }

    override suspend fun save(accounts: List<SourceAccount>) {
        val stored = Stored(accounts.map { Entry(it.source.name, it.instance, it.username) })
        dataStore.edit { it[KEY] = cipher.encrypt(json.encodeToString(Stored.serializer(), stored)) }
    }

    @Serializable
    private data class Stored(val accounts: List<Entry>)

    @Serializable
    private data class Entry(val source: String, val instance: String, val username: String)

    private companion object {
        val KEY = stringPreferencesKey("account_directory")
    }
}
