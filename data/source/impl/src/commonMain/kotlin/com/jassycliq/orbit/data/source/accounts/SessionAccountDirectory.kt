package com.jassycliq.orbit.data.source.accounts

import com.jassycliq.orbit.core.coroutines.AppCoroutineScope
import com.jassycliq.orbit.core.coroutines.OrbitDispatchers
import com.jassycliq.orbit.core.coroutines.runSuspendCatching
import com.jassycliq.orbit.core.model.AccountChange
import com.jassycliq.orbit.core.model.AccountList
import com.jassycliq.orbit.core.model.ApiCredentials
import com.jassycliq.orbit.core.model.AuthState
import com.jassycliq.orbit.core.model.SourceAccount
import com.jassycliq.orbit.core.model.SourceKind
import com.jassycliq.orbit.data.auth.AccountDirectory
import com.jassycliq.orbit.data.auth.AuthRepository
import com.jassycliq.orbit.data.auth.AuthorizationRequest
import com.jassycliq.orbit.data.settings.SettingsRepository
import com.jassycliq.orbit.data.source.AccountSession
import com.jassycliq.orbit.data.source.SourceSession
import com.jassycliq.orbit.data.source.cache.ContentDisk
import com.jassycliq.orbit.data.source.session.SourceSessions
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Follows the active session's accounts and remembers the others'. An account on an inactive service is reached
 * through [SourceSessions.withSession], so signing it out or picking it goes through that service's own repository.
 */
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
internal class SessionAccountDirectory(
    private val sessions: SourceSessions,
    private val settings: SettingsRepository,
    private val store: AccountListStore,
    private val disk: ContentDisk,
    private val dispatchers: OrbitDispatchers,
    @AppCoroutineScope private val appScope: CoroutineScope,
) : AccountDirectory {
    private val _accounts = MutableStateFlow(AccountList())
    override val accounts: StateFlow<AccountList> = _accounts.asStateFlow()

    private val mutex = Mutex()
    private val loaded = CompletableDeferred<Unit>()

    init {
        appScope.launch {
            val stored = store.load()
            if (stored != null) _accounts.value = AccountList(stored)
            loaded.complete(Unit)
            // The first run with this list: ask the services that were set up before it existed.
            if (stored == null) settings.credentials.first().configuredSessions().forEach { onService(it, block = {}) }
        }
        appScope.launch {
            loaded.await()
            sessions.current.collectLatest { graph ->
                graph.auth.awaitAccounts()
                graph.auth.accounts.collect { accounts ->
                    val at = graph.session
                    update { list ->
                        list.merge(at.kind, at.instance, accounts.usernames).copy(
                            source = at.kind,
                            instance = at.instance,
                            active = accounts.active?.let { SourceAccount(at.kind, at.instance, it) },
                        )
                    }
                }
            }
        }
    }

    override suspend fun apply(change: AccountChange) = finishing {
        when (change) {
            is AccountChange.SwitchTo -> {
                val account = change.account
                // The account first, so the service opens on it rather than on the one it was left on.
                onService(session(account.source, account.instance), block = { it.switchAccount(account.username) })
                open(account.source, account.instance)
            }
            is AccountChange.SignOut -> {
                val account = change.account
                onService(session(account.source, account.instance), block = { it.removeAccount(account.username) })
            }
            is AccountChange.Move -> update { it.move(change.from, change.to) }
        }
    }

    override suspend fun browse(source: SourceKind, instance: String) = finishing { open(source, instance) }

    override suspend fun signInWithPassword(
        source: SourceKind,
        instance: String,
        username: String,
        password: String,
        twoFactorCode: String?,
    ): Result<SourceAccount> = add(source, instance) { it.signInWithPassword(username, password, twoFactorCode) }

    override suspend fun beginWebsiteSignIn(source: SourceKind): AuthorizationRequest =
        finishing { onService(session(source, instance = ""), block = { it.beginAuthorization() }) }

    override suspend fun completeWebsiteSignIn(source: SourceKind, request: AuthorizationRequest, redirectUrl: String): Result<SourceAccount> =
        add(source, instance = "") { it.completeAuthorization(request, redirectUrl) }

    /** Signs in on a service with [signIn], beside the accounts already there, and switches to the account only once it worked. */
    private suspend fun add(
        source: SourceKind,
        instance: String,
        signIn: suspend (AuthRepository) -> Result<AuthState.SignedIn>,
    ): Result<SourceAccount> = finishing {
        val session = session(source, instance)
        onService(session, signIn)
            .onSuccess { open(source, instance) }
            .map { SourceAccount(source, session.instance, it.username) }
    }

    /** Runs in the app scope: leaving the screen half way mustn't leave a switch half done. */
    private suspend fun <T> finishing(block: suspend () -> T): T {
        loaded.await()
        return appScope.async { runSuspendCatching { block() } }.await().getOrThrow()
    }

    private suspend fun <T> onService(session: SourceSession, block: suspend (AuthRepository) -> T): T {
        val (result, usernames) = sessions.withSession(session) { graph ->
            // Changes made before the stored accounts are read would be made to an empty list.
            graph.auth.awaitAccounts()
            block(graph.auth) to graph.auth.accounts.value.usernames
        }
        update { it.merge(session.kind, session.instance, usernames) }
        return result
    }

    /** Points the app at a service and waits until its account is the one in use. */
    private suspend fun open(source: SourceKind, instance: String) {
        val credentials = settings.credentials.first()
        val target = session(source, instance)
        if (SourceSession.of(credentials) != target) settings.updateCredentials(credentials.copy(source = source).withInstance(source, instance))
        sessions.current.first { it.session == target }
        sessions.account()
    }

    private suspend fun update(transform: (AccountList) -> AccountList) = mutex.withLock {
        val before = _accounts.value
        val after = transform(before)
        _accounts.value = after
        if (after.accounts != before.accounts) store.save(after.accounts)
        // Signed out, here or on the service's own page: what the account read goes with it.
        val gone = before.accounts - after.accounts.toSet()
        if (gone.isNotEmpty()) withContext(dispatchers.io) { gone.forEach { disk.signOut(AccountSession(session(it.source, it.instance), it.username)) } }
    }
}

private fun session(source: SourceKind, instance: String): SourceSession =
    SourceSession.of(ApiCredentials(source = source).withInstance(source, instance))

/** The server without its scheme ("lemmy.world"); an http one keeps it, so it opens as http again. */
private val SourceSession.instance: String get() = instanceUrl.orEmpty().removePrefix("https://")

/** A session for each service that has what it needs to hold accounts. */
private fun ApiCredentials.configuredSessions(): List<SourceSession> =
    SourceKind.entries.map { session(it, instanceFor(it)) }.filter { it.kind == SourceKind.Reddit || it.instanceUrl != null }
