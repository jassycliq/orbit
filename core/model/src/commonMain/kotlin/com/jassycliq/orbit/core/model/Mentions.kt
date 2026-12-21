package com.jassycliq.orbit.core.model

enum class MentionKind(val prefix: String) { Subreddit("r/"), User("u/") }

/**
 * An `r/…` or `u/…` mention being typed: [start] is where the mention (including a leading `/`) begins,
 * [end] the caret, and [query] the name typed so far (may be empty right after the prefix).
 */
data class MentionQuery(val kind: MentionKind, val query: String, val start: Int, val end: Int)

/**
 * Inline r/ and u/ autocomplete, as Apollo's composer does it: the mention right before the caret is
 * found, and picking a suggestion replaces it with the full name plus a trailing space.
 */
object Mentions {

    /** The mention ending at [caret], or null when the caret isn't inside one. */
    fun find(text: String, caret: Int): MentionQuery? {
        if (caret < 2 || caret > text.length) return null
        var nameStart = caret
        while (nameStart > 0 && text[nameStart - 1].isNameChar()) nameStart--
        if (nameStart < 2 || text[nameStart - 1] != '/') return null
        val kind = when (text[nameStart - 2].lowercaseChar()) {
            'r' -> MentionKind.Subreddit
            'u' -> MentionKind.User
            else -> return null
        }
        var start = nameStart - 2
        if (start > 0 && text[start - 1] == '/') start--
        // Must stand on its own: "bar/r/foo" or "user/x" are paths, not mentions.
        if (start > 0 && !text[start - 1].isBoundary()) return null
        val query = text.substring(nameStart, caret)
        if (query.length > MAX_NAME) return null
        return MentionQuery(kind, query, start, caret)
    }

    /** Replaces [mention] in [text] with the picked [name]; the caret lands after the added space. */
    fun complete(text: String, mention: MentionQuery, name: String): TextSelection {
        val after = text.substring(mention.end)
        val insert = mention.kind.prefix + name + if (after.startsWith(" ")) "" else " "
        val newText = text.substring(0, mention.start) + insert + after
        val caret = mention.start + insert.length + if (after.startsWith(" ")) 1 else 0
        return TextSelection(newText, caret)
    }

    /** Local suggestions: names starting with [query] first, then names containing it, case-insensitive. */
    fun rank(names: List<String>, query: String, limit: Int = 8): List<String> {
        if (query.isEmpty()) return names.take(limit)
        val q = query.lowercase()
        val prefix = names.filter { it.lowercase().startsWith(q) }
        val contains = names.filter { it.lowercase().contains(q) && it !in prefix }
        return (prefix + contains).take(limit)
    }

    private fun Char.isNameChar() = isLetterOrDigit() || this == '_' || this == '-'
    private fun Char.isBoundary() = isWhitespace() || this in "([*_~>^\"'"

    private const val MAX_NAME = 21
}
