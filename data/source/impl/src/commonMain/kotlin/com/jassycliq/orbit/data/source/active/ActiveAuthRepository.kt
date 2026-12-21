package com.jassycliq.orbit.data.source.active

import com.jassycliq.orbit.core.model.Accounts
import com.jassycliq.orbit.core.model.AuthState
import com.jassycliq.orbit.core.model.SourceKind
import com.jassycliq.orbit.data.auth.AuthRepository
import com.jassycliq.orbit.data.auth.AuthorizationRequest
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.StateFlow

/**
 * The [AuthRepository] features get: sign-in and accounts of the picked source. Each source keeps its own
 * accounts, so switching sources shows that source's accounts (and signed-out state if it has none).
 */
@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
internal class ActiveAuthRepository(
    private val sources: Map<SourceKind, AuthRepository>,
    private val active: ActiveSource,
) : AuthRepository {

    private suspend fun source(): AuthRepository = sources.pick(active.current())

    override val authState: StateFlow<AuthState> = active.follow(sources, AuthState.SignedOut) { it.authState }

    override val accounts: StateFlow<Accounts> = active.follow(sources, Accounts()) { it.accounts }

    override suspend fun beginAuthorization(): AuthorizationRequest = source().beginAuthorization()

    override suspend fun completeAuthorization(redirectUrl: String): Result<AuthState.SignedIn> =
        source().completeAuthorization(redirectUrl)

    override suspend fun signInWithPassword(username: String, password: String, twoFactorCode: String?): Result<AuthState.SignedIn> =
        source().signInWithPassword(username, password, twoFactorCode)

    override suspend fun switchAccount(username: String) = source().switchAccount(username)

    override suspend fun removeAccount(username: String) = source().removeAccount(username)

    override suspend fun moveAccount(from: Int, to: Int) = source().moveAccount(from, to)

    override suspend fun signOut() = source().signOut()
}
