package com.jassycliq.orbit.core.model

/** Text plus a selection, independent of any UI toolkit. [selectionStart] <= [selectionEnd]. */
data class TextSelection(val text: String, val selectionStart: Int, val selectionEnd: Int = selectionStart) {
    val selected: String get() = text.substring(selectionStart, selectionEnd)
}

/** The composer's markdown bar buttons. */
enum class MarkdownAction(val label: String) {
    Bold("Bold"),
    Italic("Italic"),
    Link("Link"),
    SubredditMention("r/"),
    UserMention("u/"),
    Strikethrough("Strikethrough"),
    Spoiler("Spoiler"),
    Superscript("Superscript"),
    InlineCode("Code"),
    Heading("Heading"),
    Quote("Quote"),
    BulletList("Bulleted list"),
    NumberedList("Numbered list"),
    CodeBlock("Code block"),
}

/**
 * Applies a [MarkdownAction] to the composer text the way Apollo's bar does: inline styles wrap (or
 * unwrap) the selection, or drop an empty pair with the caret inside; block styles prefix (or un-prefix)
 * every selected line.
 */
object MarkdownFormatter {

    fun apply(action: MarkdownAction, input: TextSelection): TextSelection = when (action) {
        MarkdownAction.Bold -> wrap(input, "**", "**")
        MarkdownAction.Italic -> wrap(input, "*", "*")
        MarkdownAction.Strikethrough -> wrap(input, "~~", "~~")
        MarkdownAction.Spoiler -> wrap(input, ">!", "!<")
        MarkdownAction.Superscript -> wrap(input, "^(", ")")
        MarkdownAction.InlineCode -> wrap(input, "`", "`")
        MarkdownAction.Link -> link(input)
        MarkdownAction.SubredditMention -> mention(input, "r/")
        MarkdownAction.UserMention -> mention(input, "u/")
        MarkdownAction.Heading -> prefixLines(input) { "# " }
        MarkdownAction.Quote -> prefixLines(input) { "> " }
        MarkdownAction.BulletList -> prefixLines(input) { "- " }
        MarkdownAction.NumberedList -> prefixLines(input) { n -> "${n + 1}. " }
        MarkdownAction.CodeBlock -> codeBlock(input)
    }

    private fun wrap(input: TextSelection, prefix: String, suffix: String): TextSelection {
        val (text, start, end) = input
        // Toggle off when the selection is already wrapped.
        val before = text.substring(0, start)
        val after = text.substring(end)
        if (before.endsWith(prefix) && after.startsWith(suffix)) {
            val newText = before.dropLast(prefix.length) + input.selected + after.drop(suffix.length)
            return TextSelection(newText, start - prefix.length, end - prefix.length)
        }
        val newText = before + prefix + input.selected + suffix + after
        return TextSelection(newText, start + prefix.length, end + prefix.length)
    }

    private fun link(input: TextSelection): TextSelection {
        val (text, start, end) = input
        val selected = input.selected
        val looksLikeUrl = selected.startsWith("http://") || selected.startsWith("https://")
        return if (looksLikeUrl) {
            // A selected URL becomes the target; the caret lands in the empty label.
            val newText = text.substring(0, start) + "[](" + selected + ")" + text.substring(end)
            TextSelection(newText, start + 1)
        } else {
            val placeholder = "https://"
            val newText = text.substring(0, start) + "[" + selected + "](" + placeholder + ")" + text.substring(end)
            val caret = start + 1 + selected.length + 2 + placeholder.length
            if (selected.isEmpty()) TextSelection(newText, start + 1) else TextSelection(newText, caret)
        }
    }

    private fun mention(input: TextSelection, prefix: String): TextSelection {
        val (text, start, end) = input
        val needsSpace = start > 0 && !text[start - 1].isWhitespace()
        val insert = (if (needsSpace) " " else "") + prefix
        val newText = text.substring(0, start) + insert + input.selected + text.substring(end)
        return TextSelection(newText, start + insert.length + (end - start))
    }

    private fun prefixLines(input: TextSelection, prefixFor: (index: Int) -> String): TextSelection {
        val (text, start, end) = input
        val firstLineStart = text.lastIndexOf('\n', (start - 1).coerceAtLeast(0)).let { if (start == 0 || it < 0) 0 else it + 1 }
        val lastLineEnd = text.indexOf('\n', end).let { if (it < 0) text.length else it }
        val lines = text.substring(firstLineStart, lastLineEnd).split('\n')
        val prefixes = lines.indices.map(prefixFor)
        val alreadyPrefixed = lines.withIndex().all { (i, line) -> hasPrefix(line, prefixes[i]) }

        val newLines = lines.mapIndexed { i, line ->
            if (alreadyPrefixed) line.removePrefix(existingPrefix(line, prefixes[i])) else prefixes[i] + line
        }
        val block = newLines.joinToString("\n")
        val newText = text.substring(0, firstLineStart) + block + text.substring(lastLineEnd)
        return if (start == end) {
            val delta = newLines[0].length - lines[0].length
            TextSelection(newText, (start + delta).coerceIn(firstLineStart, firstLineStart + newLines[0].length))
        } else {
            TextSelection(newText, firstLineStart, firstLineStart + block.length)
        }
    }

    private val numberedPrefix = Regex("^\\d+\\. ")

    private fun hasPrefix(line: String, prefix: String): Boolean =
        if (numberedPrefix.matches(prefix)) numberedPrefix.containsMatchIn(line) else line.startsWith(prefix)

    private fun existingPrefix(line: String, prefix: String): String =
        if (numberedPrefix.matches(prefix)) numberedPrefix.find(line)?.value.orEmpty() else prefix

    private fun codeBlock(input: TextSelection): TextSelection {
        val (text, start, end) = input
        val lead = if (start > 0 && text[start - 1] != '\n') "\n" else ""
        val trail = if (end < text.length && text[end] != '\n') "\n" else ""
        val open = "$lead```\n"
        val newText = text.substring(0, start) + open + input.selected + "\n```" + trail + text.substring(end)
        return TextSelection(newText, start + open.length, end + open.length)
    }
}
