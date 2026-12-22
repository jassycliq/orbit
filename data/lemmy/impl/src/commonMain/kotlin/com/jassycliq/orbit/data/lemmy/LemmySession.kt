package com.jassycliq.orbit.data.lemmy

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.jassycliq.orbit.core.model.Accounts
import com.jassycliq.orbit.data.platform.SecretCipher
import com.jassycliq.orbit.data.platform.open
import com.jassycliq.orbit.data.source.SessionCoroutineScope
import com.jassycliq.orbit.data.source.SessionScoped
import com.jassycliq.orbit.data.source.SourceSession
import com.jassycliq.orbit.data.source.SourceSessionScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Signed-in accounts and their tokens (JWTs) on this session's Lemmy instance. A session graph exists per
 * instance, so a token can never go to another server. Stored as one JSON blob, encrypted with [SecretCipher],
 * in the session's own DataStore (each instance has its own file).
 */
@Inject
@SingleIn(SourceSessionScope::class)
internal class LemmySession(
    session: SourceSession,
    @SessionScoped private val dataStore: DataStore<Preferences>,
    private val appStore: DataStore<Preferences>,
    private val cipher: SecretCipher,
    private val json: Json,
    @SessionCoroutineScope sessionScope: CoroutineScope,
) {
    /** The instance's base URL (`https://lemmy.world`), or null when none is set. */
    val baseUrl: String? = session.instanceUrl

    private val mutex = Mutex()
    private var loaded = false
    private var stored = StoredInstance()

    private val _accounts = MutableStateFlow(Accounts())

    /** This instance's accounts, loaded as soon as the session starts. */
    val accounts: StateFlow<Accounts> = _accounts.asStateFlow()

    init {
        sessionScope.launch { mutex.withLock { ensureLoaded() } }
    }

    /** [accounts] once they've been read. */
    suspend fun awaitAccounts(): Accounts = read { it.toAccounts() }

    /** The active account's token. */
    suspend fun token(): String? = read { it.active?.let { name -> it.tokens[name.lowercase()] } }

    /** The active account's person id (to tell sent messages apart), cached when it signed in. */
    suspend fun personId(): Long? = read { it.active?.let { name -> it.personIds[name.lowercase()] } }

    suspend fun add(username: String, personId: Long?, token: String) = update { instance ->
        val accounts = instance.toAccounts().add(username)
        instance.copy(
            usernames = accounts.usernames,
            active = accounts.active,
            tokens = instance.tokens + (username.lowercase() to token),
            personIds = personId?.let { instance.personIds + (username.lowercase() to it) } ?: instance.personIds,
        )
    }

    suspend fun switchTo(username: String) = update { it.with(it.toAccounts().switchTo(username)) }

    suspend fun remove(username: String) = update { instance ->
        instance.with(instance.toAccounts().remove(username)).copy(
            tokens = instance.tokens - username.lowercase(),
            personIds = instance.personIds - username.lowercase(),
        )
    }

    suspend fun move(from: Int, to: Int) = update { it.with(it.toAccounts().move(from, to)) }

    private suspend fun update(transform: (StoredInstance) -> StoredInstance) = mutex.withLock {
        ensureLoaded()
        val updated = transform(stored)
        dataStore.edit { it[KEY] = cipher.encrypt(json.encodeToString(StoredInstance.serializer(), updated)) }
        publish(updated)
    }

    private suspend fun <T> read(block: (StoredInstance) -> T): T {
        mutex.withLock { ensureLoaded() }
        return block(stored)
    }

    private suspend fun ensureLoaded() {
        if (loaded) return
        val own = cipher.open(dataStore.data.first()[KEY])
        val instance = if (own != null) {
            runCatching { json.decodeFromString(StoredInstance.serializer(), own) }.getOrNull()
        } else {
            migrateLegacy()
        }
        publish(instance ?: StoredInstance())
        loaded = true
    }

    /**
     * Before sessions, every instance's accounts sat in one blob in the app store, keyed by base URL. Copies
     * this instance's entry into the session's store the first time it loads.
     */
    private suspend fun migrateLegacy(): StoredInstance? {
        val base = baseUrl ?: return null
        val raw = cipher.open(appStore.data.first()[KEY]) ?: return null
        val instance = runCatching { json.decodeFromString(Legacy.serializer(), raw).instances[base] }.getOrNull() ?: return null
        dataStore.edit { it[KEY] = cipher.encrypt(json.encodeToString(StoredInstance.serializer(), instance)) }
        return instance
    }

    private fun publish(instance: StoredInstance) {
        stored = instance
        _accounts.value = instance.toAccounts()
    }

    @Serializable
    private data class Legacy(val instances: Map<String, StoredInstance> = emptyMap())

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
