package com.jassycliq.orbit.data.auth

import com.jassycliq.orbit.core.model.AuthState
import kotlinx.coroutines.flow.StateFlow

/** Reddit sign-in (OAuth2 "installed app" code flow, using the user's own client id). */
interface AuthRepository {
    val authState: StateFlow<AuthState>

    /** Builds the authorize URL. Throws [MissingApiKeyException] when no Reddit client id is set. */
    suspend fun beginAuthorization(): AuthorizationRequest

    /** Finishes sign-in from the URL Reddit redirected to (contains `code` + `state`, or `error`). */
    suspend fun completeAuthorization(redirectUrl: String): Result<AuthState.SignedIn>

    suspend fun signOut()
}

data class AuthorizationRequest(val url: String, val redirectUri: String, val state: String)

class MissingApiKeyException(message: String) : IllegalStateException(message)
