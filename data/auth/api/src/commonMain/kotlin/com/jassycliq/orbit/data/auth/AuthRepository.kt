package com.jassycliq.orbit.data.auth

import com.jassycliq.orbit.core.model.Accounts
import com.jassycliq.orbit.core.model.AuthState
import kotlinx.coroutines.flow.StateFlow

/**
 * Sign-in for the active data source. Reddit uses an OAuth2 consent page ([beginAuthorization] and
 * [completeAuthorization], with the user's own client id); Lemmy takes a username and password
 * ([signInWithPassword]). `SourceCapabilities.signIn` says which one the source wants. Several accounts can be
 * signed in at once per source; [authState] follows the active one. Each source keeps its own accounts.
 */
interface AuthRepository {
    val authState: StateFlow<AuthState>

    /** Every signed-in account, in the user's order, and which one is active. */
    val accounts: StateFlow<Accounts>

    /** [accounts] once they've been read from storage; before that the flow is empty. */
    suspend fun awaitAccounts(): Accounts = accounts.value

    /** Builds the authorize URL. Throws [MissingApiKeyException] when no Reddit client id is set. */
    suspend fun beginAuthorization(): AuthorizationRequest

    /**
     * Finishes [request] from the URL Reddit redirected to (contains `code` + `state`, or `error`). The account
     * is added (or its tokens replaced) and becomes active.
     */
    suspend fun completeAuthorization(request: AuthorizationRequest, redirectUrl: String): Result<AuthState.SignedIn>

    /**
     * Signs in with a username (or email) and password, plus [twoFactorCode] when the account has 2FA on. The
     * account is added (or its token replaced) and becomes active. Only for password sources.
     */
    suspend fun signInWithPassword(username: String, password: String, twoFactorCode: String? = null): Result<AuthState.SignedIn> =
        Result.failure(UnsupportedOperationException("This source signs in through its website."))

    /** Makes [username] the active account. Requests from then on use its token. */
    suspend fun switchAccount(username: String)

    /** Signs [username] out and forgets its tokens. If it was active, the next account takes over. */
    suspend fun removeAccount(username: String)

    /** Reorders the account list (the order the switcher shows). */
    suspend fun moveAccount(from: Int, to: Int)

    /** Signs the active account out. */
    suspend fun signOut()
}

data class AuthorizationRequest(val url: String, val redirectUri: String, val state: String)

class MissingApiKeyException(message: String) : IllegalStateException(message)
