package com.jassycliq.orbit.data.source.session

import com.jassycliq.orbit.data.auth.AuthRepository
import com.jassycliq.orbit.data.source.SessionCoroutineScope
import com.jassycliq.orbit.data.source.SessionScoped
import com.jassycliq.orbit.data.source.SourceSession
import com.jassycliq.orbit.data.source.SourceSessionScope
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.CloseableGraph
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.GraphExtension
import dev.zacsweers.metro.OnGraphClose
import dev.zacsweers.metro.Provides
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel

/**
 * One source session's graph (Metro graph extension of the app graph): what's bound in
 * [SourceSessionScope] for that [SourceSession], which is what a server's accounts share. Each account has a graph of
 * its own inside this one ([AccountSessionGraph]). [SourceSessions] makes one per session. The source's own sign-in
 * comes from [SessionSourceBindings], which picks the session's kind out of what each source module contributes.
 *
 * [SourceSessions] closes a session's graph when the user switches away from it. Closing runs [cancelSessionWork],
 * which stops everything the session launched in its [coroutineScope], its DataStore included.
 */
@GraphExtension(SourceSessionScope::class)
interface SourceSessionGraph : CloseableGraph {
    /** What this graph was made for. */
    val session: SourceSession

    /** The session's own scope; [SourceSessions] waits for it to finish after closing the graph. */
    @SessionCoroutineScope val coroutineScope: CoroutineScope

    /** This server's sign-in and list of accounts. */
    @SessionScoped val auth: AuthRepository

    /** The graph of the account in use here. Made when first asked for, so a session opened only to sign in has none. */
    val accounts: AccountSessions

    @OnGraphClose
    fun cancelSessionWork(@SessionCoroutineScope scope: CoroutineScope) {
        scope.cancel()
    }

    @ContributesTo(AppScope::class)
    @GraphExtension.Factory
    fun interface Factory {
        fun createSourceSessionGraph(@Provides session: SourceSession): SourceSessionGraph
    }
}
