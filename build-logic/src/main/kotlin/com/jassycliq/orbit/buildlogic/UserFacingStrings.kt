package com.jassycliq.orbit.buildlogic

/**
 * Finds string literals in Kotlin source that read like user-facing text, so UI copy goes through
 * Compose resources (`composeResources/values/strings.xml`) instead of being hard-coded.
 *
 * A literal counts as text when, after dropping string templates and Reddit's `r/` / `u/` prefixes, it has a
 * word of two or more letters and is either several words, or one capitalized or sentence-ending word.
 * That leaves out keys, paths, URLs, MIME types, file names and API values, which are single tokens that are
 * lower-case or carry identifier characters (`_ . / - :` or digits).
 * Lines that build errors for developers (`error(`, `require(`, `throw`, ...) and annotations are skipped.
 * Anything else that is deliberately literal (an icon's vector name, a header value) takes a
 * `// not-ui-text` comment at the end of its line or on the line above.
 */
object UserFacingStrings {
    const val MARKER = "not-ui-text"

    data class Finding(val line: Int, val literal: String) {
        override fun toString() = "$line: \"$literal\""
    }

    private val skippedLine = Regex(
        """^\s*@|\b(error|require|requireNotNull|check|checkNotNull|TODO|println|assert)\(|\bthrow\b|Exception\(|""" +
            """\bLog\.|\bconst val\b|\btestTag\(""",
    )
    private val letterRun = Regex("""\p{L}{2,}""")
    private val wordGap = Regex("""\p{L}[\s\u00A0]+\p{L}""")
    private val redditPrefix = Regex("""(?<![\p{L}/])[ru]/""")

    fun scan(source: String): List<Finding> {
        val findings = mutableListOf<Finding>()
        val lines = source.lines()
        for (literal in literals(source)) {
            val line = lines.getOrElse(literal.line - 1) { "" }
            val above = lines.getOrElse(literal.line - 2) { "" }
            if (MARKER in line || above.trimStart().startsWith("//") && MARKER in above || skippedLine.containsMatchIn(line)) continue
            if (looksLikeText(literal.text)) findings += Finding(literal.line, literal.text)
        }
        return findings
    }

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

    private const val IDENTIFIER_CHARS = "_./\\-:@#=&%+"
    private val camelHump = Regex("""\p{Ll}\p{Lu}""")

    private class Literal(val line: Int, val text: String)

    /** Every string literal in [source] with templates replaced by "x", skipping comments and chars. */
    private fun literals(source: String): List<Literal> = Lexer(source).run()

    private class Lexer(private val source: String) {
        private val out = mutableListOf<Literal>()
        private var i = 0
        private var line = 1
        private val n = source.length

        fun run(): List<Literal> {
            while (i < n) {
                when {
                    at("//") -> while (i < n && source[i] != '\n') advance()
                    at("/*") -> skipBlockComment()
                    source[i] == '\'' -> skipChar()
                    at("\"\"\"") -> {
                        val start = line
                        advance(3)
                        out += Literal(start, readString(raw = true))
                    }
                    source[i] == '"' -> {
                        val start = line
                        advance()
                        out += Literal(start, readString(raw = false))
                    }
                    else -> advance()
                }
            }
            return out
        }

        private fun at(token: String) = source.startsWith(token, i)

        private fun advance(count: Int = 1) {
            repeat(count) {
                if (i < n && source[i] == '\n') line++
                i++
            }
        }

        private fun skipBlockComment() {
            advance(2)
            var depth = 1
            while (i < n && depth > 0) {
                when {
                    at("/*") -> { depth++; advance(2) }
                    at("*/") -> { depth--; advance(2) }
                    else -> advance()
                }
            }
        }

        private fun skipChar() {
            advance()
            while (i < n && source[i] != '\'') advance(if (source[i] == '\\') 2 else 1)
            advance()
        }

        /** Reads a string body after its opening quote(s); each template becomes a lower-case placeholder word. */
        private fun readString(raw: Boolean): String {
            val text = StringBuilder()
            while (i < n) {
                val c = source[i]
                when {
                    raw && at("\"\"\"") -> {
                        // Extra quotes before the closing delimiter belong to the string.
                        var extra = 0
                        while (i + 3 + extra < n && source[i + 3 + extra] == '"') extra++
                        text.append("\"".repeat(extra))
                        advance(extra + 3)
                        return text.toString()
                    }
                    !raw && c == '"' -> {
                        advance()
                        return text.toString()
                    }
                    !raw && c == '\\' -> {
                        advance(2)
                        text.append('x')
                    }
                    c == '$' && i + 1 < n && source[i + 1] == '{' -> {
                        advance(2)
                        skipTemplate()
                        text.append('x')
                    }
                    c == '$' && i + 1 < n && (source[i + 1].isLetter() || source[i + 1] == '_') -> {
                        advance()
                        while (i < n && (source[i].isLetterOrDigit() || source[i] == '_')) advance()
                        text.append('x')
                    }
                    !raw && c == '\n' -> return text.toString() // unterminated; the compiler reports it
                    else -> {
                        text.append(c)
                        advance()
                    }
                }
            }
            return text.toString()
        }

        /** Skips a `${...}` body, including strings nested inside it. */
        private fun skipTemplate() {
            var depth = 1
            while (i < n && depth > 0) {
                when {
                    at("\"\"\"") -> { advance(3); readString(raw = true) }
                    source[i] == '"' -> { advance(); readString(raw = false) }
                    source[i] == '{' -> { depth++; advance() }
                    source[i] == '}' -> { depth--; advance() }
                    else -> advance()
                }
            }
        }
    }
}
