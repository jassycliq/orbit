package com.jassycliq.orbit.data.auth

/** Supplies bearer tokens to the API layer. */
interface AccessTokenProvider {
    /**
     * The signed-in user's token when there is one, otherwise an app-only ("installed client") token when a
     * client id is configured, otherwise null (the API layer then fails: Reddit has no keyless access anymore).
     */
    suspend fun currentToken(): AccessToken?

    /** Drops a token the server rejected so the next [currentToken] refreshes it. */
    suspend fun invalidate(token: AccessToken)
}

data class AccessToken(val value: String, val isUser: Boolean)
