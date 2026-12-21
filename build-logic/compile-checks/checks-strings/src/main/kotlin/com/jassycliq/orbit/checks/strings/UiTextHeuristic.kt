package com.jassycliq.orbit.checks.strings

/**
 * Whether a string literal reads like user-facing text. Template parts arrive as a lower-case placeholder word.
 *
 * After dropping Reddit's `r/` / `u/` prefixes, text has a word of two or more letters and is either several
 * words, or one capitalized or sentence-ending word. That leaves out keys, paths, URLs, MIME types, file names
 * and API values, which are single tokens that are lower-case or carry identifier characters (`_ . / - :` or
 * digits).
 */
object UiTextHeuristic {
    /** What a string template part (`$name`, `${expr}`) reads as. */
    const val PLACEHOLDER = "x"

    private val letterRun = Regex("""\p{L}{2,}""")
    private val wordGap = Regex("""\p{L}[\s\u00A0]+\p{L}""")
    private val redditPrefix = Regex("""(?<![\p{L}/])[ru]/""")
    private const val IDENTIFIER_CHARS = "_./\\-:@#=&%+"
    private val camelHump = Regex("""\p{Ll}\p{Lu}""")

    fun looksLikeText(raw: String): Boolean {
        val text = redditPrefix.replace(raw, " ").trim()
        if (!letterRun.containsMatchIn(text)) return false
        if (wordGap.containsMatchIn(text)) return true
        // One token: a word unless it reads like an identifier, path, file name or header ("DASH_audio.mp4",
        // "www.", "User-Agent", "VolumeUp").
        val word = text.trimEnd('.', '!', '?', '…')
        if (word.any { it.isWhitespace() || it in IDENTIFIER_CHARS || it.isDigit() } || camelHump.containsMatchIn(word)) return false
        return word.first().isUpperCase() || text.last() in "!?…"
    }
}
