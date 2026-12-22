package com.jassycliq.orbit.data.source.session

import com.jassycliq.orbit.core.coroutines.AppCoroutineScope
import com.jassycliq.orbit.data.settings.SettingsRepository
import com.jassycliq.orbit.data.source.AccountSession
import com.jassycliq.orbit.data.source.SourceSession
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.job
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * The active source session's graph, following Settings › API keys. Switching source closes the old session's
 * graph, which cancels its work, and waits for that work to end before making the next one; so an inactive
 * session holds nothing, and switching back reopens its DataStore file only after the old one let go of it.
 */
@SingleIn(AppScope::class)
class SourceSessions internal constructor(
    private val sessions: Flow<SourceSession>,
    private val factory: SourceSessionGraph.Factory,
    private val appScope: CoroutineScope,
) {
    @Inject
    constructor(settings: SettingsRepository, factory: SourceSessionGraph.Factory, @AppCoroutineScope appScope: CoroutineScope) :
        this(settings.credentials.map(SourceSession::of), factory, appScope)

    // One graph per session at a time: the active one and those [withSession] opens take turns on this.
    private val mutex = Mutex()
    private var open: SourceSessionGraph? = null

    val current: SharedFlow<SourceSessionGraph> = sessions
        .distinctUntilChanged()
        .map { session ->
            mutex.withLock {
                open?.let { closeAndAwait(it) }
                factory.createSourceSessionGraph(session).also { open = it }
            }
        }
        .shareIn(appScope, SharingStarted.Eagerly, replay = 1)

    /** The active session's graph right now, for one-shot calls. */
    suspend fun active(): SourceSessionGraph = current.first()

    /** The graph of the account in use, following switches between accounts and between servers. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val accounts: SharedFlow<AccountSessionGraph> = current
        .flatMapLatest { it.accounts.current }
        .shareIn(appScope, SharingStarted.Eagerly, replay = 1)

    val activeAccount: StateFlow<AccountSession?> = accounts.map { it.account }.stateIn(appScope, SharingStarted.Eagerly, null)

    /**
     * The active account's graph, for one-shot calls. During a switch it waits for the new account's, so a call made
     * right after one never runs as the account being left.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    suspend fun account(): AccountSessionGraph = combine(sessions, accounts) { wanted, graph -> graph.takeIf { it.account.source == wanted } }
        .flatMapLatest { graph -> graph?.auth?.accounts?.map { now -> graph.takeIf { it.account.username == now.active } } ?: flowOf(null) }
        .filterNotNull()
        .first()

    /** The active account's graph if there is one yet, for calls that can't suspend (routing a tapped link). */
    fun accountNow(): AccountSessionGraph? = accounts.replayCache.lastOrNull()

    /**
     * Runs [block] on [session]'s graph without switching to it: the active graph if that's the one, otherwise one
     * opened for the call and closed after it. Switches wait for [block], so it mustn't ask for one.
     */
    suspend fun <T> withSession(session: SourceSession, block: suspend (SourceSessionGraph) -> T): T = mutex.withLock {
        open?.takeIf { it.session == session }?.let { return@withLock block(it) }
        val graph = factory.createSourceSessionGraph(session)
        try {
            block(graph)
        } finally {
            withContext(NonCancellable) { closeAndAwait(graph) }
        }
    }

    private suspend fun closeAndAwait(graph: SourceSessionGraph) {
        graph.close()
        graph.coroutineScope.coroutineContext.job.join()
    }

    /** [select]'s flow on the active session's graph, following switches, as a hot StateFlow. */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun <T> follow(initial: T, select: (SourceSessionGraph) -> StateFlow<T>): StateFlow<T> =
        current.flatMapLatest { select(it) }.stateIn(appScope, SharingStarted.Eagerly, initial)

    /** [follow] for the active account's graph. */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun <T> followAccount(initial: T, select: (AccountSessionGraph) -> StateFlow<T>): StateFlow<T> =
        accounts.flatMapLatest { select(it) }.stateIn(appScope, SharingStarted.Eagerly, initial)
}
