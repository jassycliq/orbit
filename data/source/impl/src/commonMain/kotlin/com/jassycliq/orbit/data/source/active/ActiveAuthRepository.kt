package com.jassycliq.orbit.data.source.active

import com.jassycliq.orbit.core.model.Accounts
import com.jassycliq.orbit.core.model.AuthState
import com.jassycliq.orbit.data.auth.AuthRepository
import com.jassycliq.orbit.data.auth.AuthorizationRequest
import com.jassycliq.orbit.data.source.session.SourceSessions
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.StateFlow

/**
 * The [AuthRepository] features get: sign-in and accounts of the picked source. Each source keeps its own
 * accounts, so switching sources shows that source's accounts (and signed-out state if it has none).
 */
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
internal class ActiveAuthRepository(private val sessions: SourceSessions) : AuthRepository {

    private suspend fun source(): AuthRepository = sessions.active().auth

    override val authState: StateFlow<AuthState> = sessions.follow(AuthState.SignedOut) { it.auth.authState }

    override val accounts: StateFlow<Accounts> = sessions.follow(Accounts()) { it.auth.accounts }

    override suspend fun awaitAccounts(): Accounts = source().awaitAccounts()

    override suspend fun beginAuthorization(): AuthorizationRequest = source().beginAuthorization()

    override suspend fun completeAuthorization(request: AuthorizationRequest, redirectUrl: String): Result<AuthState.SignedIn> =
        source().completeAuthorization(request, redirectUrl)

    override suspend fun signInWithPassword(username: String, password: String, twoFactorCode: String?): Result<AuthState.SignedIn> =
        source().signInWithPassword(username, password, twoFactorCode)

    override suspend fun switchAccount(username: String) = source().switchAccount(username)

    override suspend fun removeAccount(username: String) = source().removeAccount(username)

    override suspend fun moveAccount(from: Int, to: Int) = source().moveAccount(from, to)

    override suspend fun signOut() = source().signOut()
}
