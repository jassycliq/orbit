package com.jassycliq.orbit.core.model

/**
 * Where Orbit gets its content and the user-supplied keys for every external service (Reddit no longer
 * issues new keys, so these are bring-your-own). Blank values mean "not configured".
 */
data class ApiCredentials(
    /** The data source the app browses. */
    val source: SourceKind = SourceKind.Reddit,
    /** The Lemmy server to use, as the user typed it (see [lemmyBaseUrl]). */
    val lemmyInstance: String = "",
    val redditClientId: String = "",
    val redditRedirectUri: String = DEFAULT_REDIRECT_URI,
    val redditUserAgent: String = "",
    val imgurClientId: String = "",
) {
    val hasRedditClient: Boolean get() = redditClientId.isNotBlank()

    /** `https://host` for [lemmyInstance] ("lemmy.world", "https://lemmy.world/" and so on), or null when blank. */
    val lemmyBaseUrl: String? get() = normalizeInstance(lemmyInstance)

    /**
     * Where on-device data that refers to source items (read history, saved categories, visit times) is kept
     * apart: ids from different sources, or different Lemmy instances, mean different things. Reddit returns
     * null and keeps the original, unscoped keys, so history saved before sources existed stays put.
     */
    val storageScope: String? get() = storageScope(source, lemmyInstance)

    /** Reddit asks for a unique, descriptive UA; fall back to a generic one if the user left it blank. */
    fun effectiveUserAgent(): String = redditUserAgent.ifBlank { DEFAULT_USER_AGENT }

    companion object {
        const val DEFAULT_REDIRECT_URI = "orbit://reddit-oauth"
        const val DEFAULT_USER_AGENT = "android:com.jassycliq.orbit:v0.1 (personal client)"

        /** [storageScope] for a source and the Lemmy instance as typed: `null` (Reddit) or `lemmy@host`. */
        fun storageScope(source: SourceKind, lemmyInstance: String): String? = when (source) {
            SourceKind.Reddit -> null
            SourceKind.Lemmy -> "lemmy@" + normalizeInstance(lemmyInstance)?.substringAfter("://").orEmpty()
        }

        /** Turns what the user typed into `https://host[:port]`, dropping any path; null when there's no host. */
        fun normalizeInstance(input: String): String? {
            val trimmed = input.trim()
            if (trimmed.isEmpty()) return null
            val scheme = if (trimmed.startsWith("http://", ignoreCase = true)) "http://" else "https://"
            val host = trimmed.substringAfter("://").substringBefore('/').substringBefore('?').substringAfter('@').trim().lowercase()
            return if (host.isEmpty() || host.any { it.isWhitespace() }) null else scheme + host
        }
    }
}
