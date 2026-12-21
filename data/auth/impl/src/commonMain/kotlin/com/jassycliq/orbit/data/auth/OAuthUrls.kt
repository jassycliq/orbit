package com.jassycliq.orbit.data.auth

import io.ktor.http.decodeURLQueryComponent
import io.ktor.http.encodeURLParameter

internal object OAuthUrls {
    const val AUTHORIZE = "https://www.reddit.com/api/v1/authorize.compact"
    const val ACCESS_TOKEN = "https://www.reddit.com/api/v1/access_token"
    const val ME = "https://oauth.reddit.com/api/v1/me"
    const val INSTALLED_CLIENT_GRANT = "https://oauth.reddit.com/grants/installed_client"

    val SCOPES = listOf(
        "identity", "read", "vote", "save", "submit", "subscribe", "history",
        "mysubreddits", "privatemessages", "edit", "report", "flair", "account",
        // Marking your own posts NSFW or spoiler (/api/marknsfw, /api/spoiler) needs modposts, even as the author.
        "modposts",
    )

    fun authorizeUrl(clientId: String, redirectUri: String, state: String): String =
        AUTHORIZE + "?" + listOf(
            "client_id" to clientId,
            "response_type" to "code",
            "state" to state,
            "redirect_uri" to redirectUri,
            "duration" to "permanent",
            "scope" to SCOPES.joinToString(" "),
        ).joinToString("&") { (k, v) -> "$k=${v.encodeURLParameter()}" }

    /** Parses query + fragment params from any redirect URL, including custom schemes. */
    fun redirectParams(url: String): Map<String, String> {
        val query = url.substringAfter('?', "").substringBefore('#')
        val fragment = url.substringAfter('#', "")
        return (query.split('&') + fragment.split('&'))
            .filter { '=' in it }
            .associate { part ->
                val (k, v) = part.split('=', limit = 2)
                k.decodeURLQueryComponent() to v.decodeURLQueryComponent(plusIsSpace = true)
            }
    }
}
