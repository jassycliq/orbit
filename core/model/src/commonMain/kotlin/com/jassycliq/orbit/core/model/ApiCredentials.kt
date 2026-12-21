package com.jassycliq.orbit.core.model

/**
 * User-supplied keys for every external service (Reddit no longer issues new keys, so these are
 * bring-your-own). Blank values mean "not configured".
 */
data class ApiCredentials(
    val redditClientId: String = "",
    val redditRedirectUri: String = DEFAULT_REDIRECT_URI,
    val redditUserAgent: String = "",
    val imgurClientId: String = "",
) {
    val hasRedditClient: Boolean get() = redditClientId.isNotBlank()

    /** Reddit asks for a unique, descriptive UA; fall back to a generic one if the user left it blank. */
    fun effectiveUserAgent(): String = redditUserAgent.ifBlank { DEFAULT_USER_AGENT }

    companion object {
        const val DEFAULT_REDIRECT_URI = "orbit://reddit-oauth"
        const val DEFAULT_USER_AGENT = "android:com.jassycliq.orbit:v0.1 (personal client)"
    }
}
