package com.jassycliq.orbit.data.auth

/** Supplies bearer tokens to the API layer. */
interface AccessTokenProvider {
    /**
     * [username]'s token when that account is signed in, otherwise an app-only ("installed client") token when a
     * client id is configured, otherwise null (the API layer then fails: Reddit has no keyless access anymore).
     */
    suspend fun currentToken(username: String?): AccessToken?

    /** Drops a token the server rejected so the next [currentToken] refreshes it. */
    suspend fun invalidate(token: AccessToken)
}

/** A bearer token: [username]'s, or an app-only one when null. */
data class AccessToken(val value: String, val username: String?) {
    val isUser: Boolean get() = username != null
}
