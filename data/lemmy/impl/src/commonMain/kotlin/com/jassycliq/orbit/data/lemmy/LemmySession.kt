package com.jassycliq.orbit.data.lemmy

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.jassycliq.orbit.core.coroutines.AppCoroutineScope
import com.jassycliq.orbit.core.model.Accounts
import com.jassycliq.orbit.data.platform.SecretCipher
import com.jassycliq.orbit.data.platform.open
import com.jassycliq.orbit.data.settings.SettingsRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Signed-in Lemmy accounts and their tokens (JWTs), kept per instance so switching servers never sends a
 * token to the wrong one. Stored as one JSON blob in the app DataStore, encrypted with [SecretCipher].
 * [accounts] is the list for the instance currently in settings.
 */
@Inject
@SingleIn(AppScope::class)
internal class LemmySession(
    private val dataStore: DataStore<Preferences>,
    private val cipher: SecretCipher,
    private val settings: SettingsRepository,
    private val json: Json,
    @AppCoroutineScope appScope: CoroutineScope,
) {
    private val mutex = Mutex()
    private var loaded = false
    private val store = MutableStateFlow<Map<String, StoredInstance>>(emptyMap())

    val accounts: StateFlow<Accounts> = combine(store, settings.credentials.map { it.lemmyBaseUrl }) { all, base ->
        base?.let { all[it]?.toAccounts() } ?: Accounts()
    }.stateIn(appScope, SharingStarted.Eagerly, Accounts())

    /** The instance's base URL, or null when none is set. */
    suspend fun baseUrl(): String? = settings.credentials.first().lemmyBaseUrl

    /** The active account's token on the current instance. */
    suspend fun token(): String? = withStore { all ->
        val base = baseUrl() ?: return@withStore null
        val instance = all[base] ?: return@withStore null
        instance.active?.let { instance.tokens[it.lowercase()] }
    }

    /** The active account's person id (to tell sent messages apart), cached when it signed in. */
    suspend fun personId(): Long? = withStore { all ->
        val instance = baseUrl()?.let { all[it] } ?: return@withStore null
        instance.active?.let { instance.personIds[it.lowercase()] }
    }

    suspend fun add(base: String, username: String, personId: Long?, token: String) = update(base) { instance ->
        val accounts = instance.toAccounts().add(username)
        instance.copy(
            usernames = accounts.usernames,
            active = accounts.active,
            tokens = instance.tokens + (username.lowercase() to token),
            personIds = personId?.let { instance.personIds + (username.lowercase() to it) } ?: instance.personIds,
        )
    }

    suspend fun switchTo(username: String) = updateCurrent { it.with(it.toAccounts().switchTo(username)) }

    suspend fun remove(username: String) = updateCurrent { instance ->
        instance.with(instance.toAccounts().remove(username)).copy(
            tokens = instance.tokens - username.lowercase(),
            personIds = instance.personIds - username.lowercase(),
        )
    }

    suspend fun move(from: Int, to: Int) = updateCurrent { it.with(it.toAccounts().move(from, to)) }

    private suspend fun updateCurrent(transform: (StoredInstance) -> StoredInstance) {
        val base = baseUrl() ?: return
        update(base, transform)
    }

    private suspend fun update(base: String, transform: (StoredInstance) -> StoredInstance) = mutex.withLock {
        ensureLoaded()
        val updated = store.value + (base to transform(store.value[base] ?: StoredInstance()))
        val encoded = cipher.encrypt(json.encodeToString(Stored.serializer(), Stored(updated)))
        dataStore.edit { it[KEY] = encoded }
        store.value = updated
    }

    private suspend fun <T> withStore(block: suspend (Map<String, StoredInstance>) -> T): T {
        mutex.withLock { ensureLoaded() }
        return block(store.value)
    }

    private suspend fun ensureLoaded() {
        if (loaded) return
        val raw = cipher.open(dataStore.data.first()[KEY])
        store.value = raw?.let { runCatching { json.decodeFromString(Stored.serializer(), it).instances }.getOrNull() }.orEmpty()
        loaded = true
    }

    @Serializable
    private data class Stored(val instances: Map<String, StoredInstance> = emptyMap())

    @Serializable
    data class StoredInstance(
        val usernames: List<String> = emptyList(),
        val active: String? = null,
        /** Keyed by lowercased username. */
        val tokens: Map<String, String> = emptyMap(),
        val personIds: Map<String, Long> = emptyMap(),
    ) {
        fun toAccounts(): Accounts = Accounts(usernames, active)

        fun with(accounts: Accounts): StoredInstance = copy(usernames = accounts.usernames, active = accounts.active)
    }

    private companion object {
        val KEY = stringPreferencesKey("lemmy_accounts")
    }
}
