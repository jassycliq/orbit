package com.jassycliq.orbit.data.auth

import com.jassycliq.orbit.core.model.Accounts
import com.jassycliq.orbit.core.model.AuthState
import kotlinx.coroutines.flow.StateFlow

/**
 * Reddit sign-in (OAuth2 "installed app" code flow, using the user's own client id). Several accounts can
 * be signed in at once; [authState] follows the active one.
 */
interface AuthRepository {
    val authState: StateFlow<AuthState>

    /** Every signed-in account, in the user's order, and which one is active. */
    val accounts: StateFlow<Accounts>

    /** Builds the authorize URL. Throws [MissingApiKeyException] when no Reddit client id is set. */
    suspend fun beginAuthorization(): AuthorizationRequest

    /**
     * Finishes sign-in from the URL Reddit redirected to (contains `code` + `state`, or `error`). The account
     * is added (or its tokens replaced) and becomes active.
     */
    suspend fun completeAuthorization(redirectUrl: String): Result<AuthState.SignedIn>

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
