package com.jassycliq.orbit.data.source.session

import com.jassycliq.orbit.data.auth.AuthRepository
import com.jassycliq.orbit.data.source.AccountSession
import com.jassycliq.orbit.data.source.SessionCoroutineScope
import com.jassycliq.orbit.data.source.SessionScoped
import com.jassycliq.orbit.data.source.SourceSession
import com.jassycliq.orbit.data.source.SourceSessionScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.job

/**
 * The graph of the account in use on one source session, following [AuthRepository.accounts]. Like [SourceSessions]
 * does for servers, switching closes the old account's graph and waits for its work to end before making the next.
 * Closing the source session ends it too: its scope is the parent of the account's.
 */
@Inject
@SingleIn(SourceSessionScope::class)
class AccountSessions(
    session: SourceSession,
    @SessionScoped auth: AuthRepository,
    factory: AccountSessionGraph.Factory,
    @SessionCoroutineScope sessionScope: CoroutineScope,
) {
    private var open: AccountSessionGraph? = null

    val current: SharedFlow<AccountSessionGraph> = flow {
        // Before the stored accounts are read the list is empty, which isn't the same as signed out.
        auth.awaitAccounts()
        emitAll(auth.accounts.map { it.active })
    }
        .distinctUntilChanged()
        .map { username ->
            open?.let { graph ->
                graph.close()
                graph.coroutineScope.coroutineContext.job.join()
            }
            factory.createAccountSessionGraph(AccountSession(session, username)).also { open = it }
        }
        .shareIn(sessionScope, SharingStarted.Eagerly, replay = 1)
}
