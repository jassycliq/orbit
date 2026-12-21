package com.jassycliq.orbit.core.model

/** Whether search text could be a community or user name, so the Search tab can offer "Go to r/…" and "Go to u/…". */
object SearchNames {
    private val allowed = Regex("[A-Za-z0-9_.\\-]+(@[A-Za-z0-9.\\-]+)?")

    /** Letters, digits, `_`, `-` and `.`, with an optional `@instance` (Lemmy/PieFed); no spaces. */
    fun looksLikeName(text: String): Boolean = text.length in 2..MAX_LENGTH && allowed.matches(text)

    private const val MAX_LENGTH = 100
}
