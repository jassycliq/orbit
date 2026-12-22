package com.jassycliq.orbit.data.source.active

import com.jassycliq.orbit.data.source.AccountSession
import com.jassycliq.orbit.data.source.ActiveAccountSession
import com.jassycliq.orbit.data.source.session.SourceSessions
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import kotlinx.coroutines.flow.StateFlow

/** Changes only once the routers hand out the new account's repositories. */
@ContributesBinding(AppScope::class)
internal class ActiveAccount(sessions: SourceSessions) : ActiveAccountSession {
    override val current: StateFlow<AccountSession?> = sessions.activeAccount
}
