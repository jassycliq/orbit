package com.jassycliq.orbit.core.model

/** A parsed block of Reddit-flavored markdown. */
sealed interface MdBlock {
    data class Paragraph(val inlines: List<MdInline>) : MdBlock
    data class Heading(val level: Int, val inlines: List<MdInline>) : MdBlock
    data class Quote(val blocks: List<MdBlock>) : MdBlock

    /** Each item is its own list of blocks, so items can hold nested lists, quotes or code. */
    data class ListBlock(val ordered: Boolean, val start: Int, val items: List<List<MdBlock>>) : MdBlock
    data class CodeBlock(val code: String) : MdBlock
    data object Rule : MdBlock

    /**
     * A picture or video a paragraph links to, shown in its place. The parser leaves links in their paragraphs;
     * [withLinkedMedia] takes these out for a screen that shows them. [index] counts them through the whole text.
     */
    data class LinkedMedia(val url: String, val media: Media, val label: String, val index: Int) : MdBlock
    data class Table(
        val header: List<List<MdInline>>,
        val alignments: List<MdAlign>,
        val rows: List<List<List<MdInline>>>,
    ) : MdBlock
}

enum class MdAlign { Start, Center, End }

/** A run of inline content inside a block. */
sealed interface MdInline {
    data class Text(val text: String) : MdInline
    data class Styled(val style: MdStyle, val children: List<MdInline>) : MdInline
    data class Code(val code: String) : MdInline

    /** `>!hidden!<`: renders covered until tapped. */
    data class Spoiler(val children: List<MdInline>) : MdInline

    /** A link; [url] is absolute for `r/` and `u/` mentions (https://www.reddit.com/r/...). */
    data class Link(val url: String, val children: List<MdInline>) : MdInline

    /** `![alt](url)`: a picture in the text. [children] is its alt text, or the url without one. */
    data class Image(val url: String, val children: List<MdInline>) : MdInline
    data object LineBreak : MdInline
}

enum class MdStyle { Bold, Italic, Strikethrough, Superscript }

/**
 * A small parser for the markdown Reddit accepts in comments and self posts: paragraphs, headings,
 * quotes, nested lists, fenced/indented code, rules and tables, plus bold, italic, strikethrough,
 * superscript, inline code, spoilers, links, images, bare URLs and r/ and u/ mentions. It never throws: anything
 * it doesn't understand stays as literal text.
 */
object Markdown {

    fun parse(source: String): List<MdBlock> =
        parseBlocks(source.replace("\r\n", "\n").replace('\r', '\n').replace("\t", "    ").split('\n'))

    // region blocks

    private val headingRegex = Regex("^ {0,3}(#{1,6})(?:\\s+|(?=[^#\\s]))(.*?)\\s*#*\\s*$")
    private val ruleRegex = Regex("^ {0,3}([-*_])(?:\\s*\\1){2,}\\s*$")
    private val listRegex = Regex("^( {0,3})([-*+]|\\d{1,9}[.)])( +|$)(.*)$")
    private val fenceRegex = Regex("^ {0,3}(```+|~~~+)(.*)$")
    private val tableSeparatorRegex = Regex("^\\s*\\|?\\s*:?-+:?\\s*(\\|\\s*:?-+:?\\s*)*\\|?\\s*$")

    private fun parseBlocks(lines: List<String>): List<MdBlock> {
        val blocks = ArrayList<MdBlock>()
        var i = 0
        while (i < lines.size) {
            val line = lines[i]
            when {
                line.isBlank() -> i++

                fenceRegex.matches(line) -> {
                    val fence = fenceRegex.find(line)!!.groupValues[1]
                    val code = ArrayList<String>()
                    i++
                    while (i < lines.size && !lines[i].trimStart().startsWith(fence)) code += lines[i++]
                    i++ // closing fence (or end of input)
                    blocks += MdBlock.CodeBlock(code.joinToString("\n"))
                }

                line.startsWith("    ") -> {
                    val code = ArrayList<String>()
                    while (i < lines.size && (lines[i].startsWith("    ") || lines[i].isBlank())) code += lines[i++].drop(4)
                    blocks += MdBlock.CodeBlock(code.dropLastWhile { it.isBlank() }.joinToString("\n"))
                }

                headingRegex.matches(line) -> {
                    val match = headingRegex.find(line)!!
                    blocks += MdBlock.Heading(match.groupValues[1].length, parseInline(match.groupValues[2]))
                    i++
                }

                ruleRegex.matches(line) -> {
                    blocks += MdBlock.Rule
                    i++
                }

                isQuoteLine(line) -> {
                    val inner = ArrayList<String>()
                    while (i < lines.size && isQuoteLine(lines[i])) {
                        inner += lines[i].trimStart().removePrefix(">").removePrefix(" ")
                        i++
                    }
                    blocks += MdBlock.Quote(parseBlocks(inner))
                }

                listRegex.matches(line) -> i = parseList(lines, i, blocks)

                i + 1 < lines.size && '|' in line && tableSeparatorRegex.matches(lines[i + 1]) && '-' in lines[i + 1] -> {
                    val header = splitRow(line)
                    val alignments = splitRow(lines[i + 1]).map { cell ->
                        val c = cell.trim()
                        when {
                            c.startsWith(':') && c.endsWith(':') -> MdAlign.Center
                            c.endsWith(':') -> MdAlign.End
                            else -> MdAlign.Start
                        }
                    }
                    i += 2
                    val rows = ArrayList<List<List<MdInline>>>()
                    while (i < lines.size && '|' in lines[i] && lines[i].isNotBlank()) {
                        rows += splitRow(lines[i]).map { parseInline(it.trim()) }
                        i++
                    }
                    blocks += MdBlock.Table(header.map { parseInline(it.trim()) }, alignments, rows)
                }

                else -> {
                    val para = ArrayList<String>()
                    para += line
                    i++
                    while (i < lines.size && !interruptsParagraph(lines[i])) para += lines[i++]
                    blocks += MdBlock.Paragraph(parseInline(para.joinToString("\n") { it.trimStart() }))
                }
            }
        }
        return blocks
    }

    /** `>!spoiler!<` at the start of a line is a spoiler, not a quote. */
    private fun isQuoteLine(line: String): Boolean {
        val t = line.trimStart()
        if (!t.startsWith(">") || line.length - t.length > 3) return false
        return !(t.startsWith(">!") && "!<" in t)
    }

    private fun interruptsParagraph(line: String): Boolean =
        line.isBlank() ||
            fenceRegex.matches(line) ||
            headingRegex.matches(line) ||
            ruleRegex.matches(line) ||
            isQuoteLine(line) ||
            listRegex.find(line)?.let { it.groupValues[4].isNotBlank() } == true

    /** Parses the list starting at [start] into [out]; returns the index after it. */
    private fun parseList(lines: List<String>, start: Int, out: MutableList<MdBlock>): Int {
        val first = listRegex.find(lines[start])!!
        val baseIndent = first.groupValues[1].length
        val ordered = first.groupValues[2].first().isDigit()
        val startNumber = if (ordered) first.groupValues[2].dropLast(1).toIntOrNull() ?: 1 else 1
        val items = ArrayList<List<MdBlock>>()
        var i = start
        while (i < lines.size) {
            val match = listRegex.find(lines[i]) ?: break
            if (match.groupValues[1].length != baseIndent || match.groupValues[2].first().isDigit() != ordered) break
            val contentIndent = baseIndent + match.groupValues[2].length + match.groupValues[3].length.coerceAtLeast(1)
            val itemLines = arrayListOf(match.groupValues[4])
            i++
            while (i < lines.size) {
                val next = lines[i]
                if (next.isBlank()) {
                    // A blank line continues the item only if indented content follows.
                    val following = lines.getOrNull(i + 1)
                    if (following != null && following.isNotBlank() && indentOf(following) > baseIndent) {
                        itemLines += ""
                        i++
                        continue
                    }
                    break
                }
                val indent = indentOf(next)
                if (indent > baseIndent) {
                    itemLines += next.drop(minOf(indent, contentIndent))
                    i++
                } else if (!interruptsParagraph(next) && listRegex.find(next) == null) {
                    itemLines += next.trimStart() // lazy continuation
                    i++
                } else {
                    break
                }
            }
            items += parseBlocks(itemLines)
            // Skip blank lines between items of the same list.
            var j = i
            while (j < lines.size && lines[j].isBlank()) j++
            val nextMatch = lines.getOrNull(j)?.let { listRegex.find(it) }
            if (j != i && nextMatch != null && nextMatch.groupValues[1].length == baseIndent) i = j
        }
        out += MdBlock.ListBlock(ordered, startNumber, items)
        return i
    }

    private fun indentOf(line: String): Int = line.length - line.trimStart().length

    private fun splitRow(line: String): List<String> {
        var t = line.trim()
        if (t.startsWith('|')) t = t.drop(1)
        if (t.endsWith('|') && !t.endsWith("\\|")) t = t.dropLast(1)
        val cells = ArrayList<String>()
        val cell = StringBuilder()
        var k = 0
        while (k < t.length) {
            val ch = t[k]
            if (ch == '\\' && k + 1 < t.length && t[k + 1] == '|') {
                cell.append('|')
                k += 2
                continue
            }
            if (ch == '|') {
                cells += cell.toString()
                cell.clear()
            } else {
                cell.append(ch)
            }
            k++
        }
        cells += cell.toString()
        return cells
    }

    // endregion

    // region inlines

    fun parseInline(text: String): List<MdInline> = InlineParser(text).parse(0, text.length)

    private class InlineParser(private val src: String) {
        fun parse(from: Int, to: Int): List<MdInline> {
            val nodes = ArrayList<MdInline>()
            val text = StringBuilder()
            fun flush() {
                if (text.isNotEmpty()) {
                    nodes += MdInline.Text(decodeEntities(text.toString()))
                    text.clear()
                }
            }
            fun emit(node: MdInline) {
                flush()
                nodes += node
            }

            var i = from
            while (i < to) {
                val c = src[i]
                when {
                    c == '\\' && i + 1 < to && src[i + 1] in ESCAPABLE -> {
                        text.append(src[i + 1])
                        i += 2
                    }

                    c == '\\' && i + 1 < to && src[i + 1] == '\n' -> {
                        emit(MdInline.LineBreak)
                        i += 2
                    }

                    c == '\n' -> {
                        if (text.endsWith("  ")) {
                            while (text.endsWith(" ")) text.setLength(text.length - 1)
                            emit(MdInline.LineBreak)
                        } else {
                            while (text.endsWith(" ")) text.setLength(text.length - 1)
                            text.append(' ')
                        }
                        i++
                    }

                    c == '`' -> {
                        val run = runLength(i, to, '`')
                        val close = src.indexOf("`".repeat(run), i + run).takeIf { it in 0 until to }
                        if (close != null) {
                            emit(MdInline.Code(src.substring(i + run, close).replace('\n', ' ').trim()))
                            i = close + run
                        } else {
                            text.appendRange(src, i, i + run)
                            i += run
                        }
                    }

                    src.startsWith(">!", i) -> {
                        val close = src.indexOf("!<", i + 2).takeIf { it in 0 until to - 1 }
                        if (close != null && close > i + 2) {
                            emit(MdInline.Spoiler(parse(i + 2, close)))
                            i = close + 2
                        } else {
                            text.append(c)
                            i++
                        }
                    }

                    src.startsWith("~~", i) -> {
                        val close = findCloser(i + 2, to, "~~")
                        if (close != null) {
                            emit(MdInline.Styled(MdStyle.Strikethrough, parse(i + 2, close)))
                            i = close + 2
                        } else {
                            text.append("~~")
                            i += 2
                        }
                    }

                    c == '*' || c == '_' -> {
                        val consumed = emphasis(i, to, c)
                        if (consumed != null) {
                            emit(consumed.first)
                            i = consumed.second
                        } else {
                            val run = runLength(i, to, c)
                            text.appendRange(src, i, i + run)
                            i += run
                        }
                    }

                    c == '^' -> {
                        val sup = superscript(i, to)
                        if (sup != null) {
                            emit(sup.first)
                            i = sup.second
                        } else {
                            text.append(c)
                            i++
                        }
                    }

                    c == '!' && i + 1 < to && src[i + 1] == '[' -> {
                        val image = image(i, to)
                        if (image != null) {
                            emit(image.first)
                            i = image.second
                        } else {
                            text.append(c)
                            i++
                        }
                    }

                    c == '[' -> {
                        val link = link(i, to)
                        if (link != null) {
                            emit(link.first)
                            i = link.second
                        } else {
                            text.append(c)
                            i++
                        }
                    }

                    (c == 'h' || c == 'w') && atWordStart(i) -> {
                        val end = autolinkEnd(i, to)
                        if (end != null) {
                            val raw = src.substring(i, end)
                            val url = if (raw.startsWith("www.")) "https://$raw" else raw
                            emit(MdInline.Link(url, listOf(MdInline.Text(raw))))
                            i = end
                        } else {
                            text.append(c)
                            i++
                        }
                    }

                    (c == 'r' || c == 'u' || c == '/') && atWordStart(i) -> {
                        val mention = mention(i, to)
                        if (mention != null) {
                            emit(mention.first)
                            i = mention.second
                        } else {
                            text.append(c)
                            i++
                        }
                    }

                    else -> {
                        text.append(c)
                        i++
                    }
                }
            }
            flush()
            return nodes
        }

        private fun runLength(i: Int, to: Int, ch: Char): Int {
            var n = 0
            while (i + n < to && src[i + n] == ch) n++
            return n
        }

        private fun atWordStart(i: Int): Boolean = i == 0 || !src[i - 1].isLetterOrDigit() && src[i - 1] != '/' && src[i - 1] != '_'

        /** Next [delimiter] in [from, to) whose content is non-blank and not space-padded. */
        private fun findCloser(from: Int, to: Int, delimiter: String): Int? {
            if (from >= to || src[from].isWhitespace()) return null
            var k = from
            while (k <= to - delimiter.length) {
                if (src[k] == '\\') {
                    k += 2
                    continue
                }
                if (src[k] == '`') {
                    // Skip code spans so `**` inside code doesn't close emphasis.
                    val run = runLength(k, to, '`')
                    val close = src.indexOf("`".repeat(run), k + run)
                    if (close in 0 until to) {
                        k = close + run
                        continue
                    }
                }
                if (delimiter.length == 1 && src[k] == delimiter[0]) {
                    // A single delimiter never closes inside a longer run (`*a **b** c*`).
                    val run = runLength(k, to, src[k])
                    if (run > 1) {
                        k += run
                        continue
                    }
                }
                if (src.startsWith(delimiter, k) && k > from && !src[k - 1].isWhitespace()) return k
                k++
            }
            return null
        }

        private fun emphasis(i: Int, to: Int, ch: Char): Pair<MdInline, Int>? {
            val run = runLength(i, to, ch)
            // `_` only opens at a word boundary, so snake_case_names stay literal.
            if (ch == '_' && i > 0 && src[i - 1].isLetterOrDigit()) return null
            fun closesOk(close: Int, len: Int) =
                ch != '_' || close + len >= to || !src[close + len].isLetterOrDigit()

            if (run >= 3) {
                val d = ch.toString().repeat(3)
                val close = findCloser(i + 3, to, d)
                if (close != null && closesOk(close, 3)) {
                    return MdInline.Styled(MdStyle.Bold, listOf(MdInline.Styled(MdStyle.Italic, parse(i + 3, close)))) to close + 3
                }
            }
            if (run >= 2) {
                val d = ch.toString().repeat(2)
                val close = findCloser(i + 2, to, d)
                if (close != null && closesOk(close, 2)) return MdInline.Styled(MdStyle.Bold, parse(i + 2, close)) to close + 2
            }
            if (run == 1) {
                val close = findCloser(i + 1, to, ch.toString())
                if (close != null && closesOk(close, 1)) return MdInline.Styled(MdStyle.Italic, parse(i + 1, close)) to close + 1
            }
            return null
        }

        private fun superscript(i: Int, to: Int): Pair<MdInline, Int>? {
            if (i + 1 >= to) return null
            if (src[i + 1] == '(') {
                var depth = 0
                var k = i + 1
                while (k < to) {
                    when (src[k]) {
                        '(' -> depth++
                        ')' -> if (--depth == 0) return MdInline.Styled(MdStyle.Superscript, parse(i + 2, k)) to k + 1
                    }
                    k++
                }
                return null
            }
            var end = i + 1
            while (end < to && !src[end].isWhitespace() && src[end] != '^') end++
            if (end == i + 1) return null
            return MdInline.Styled(MdStyle.Superscript, parse(i + 1, end)) to end
        }

        private fun link(i: Int, to: Int): Pair<MdInline, Int>? {
            var depth = 0
            var k = i
            var closeBracket = -1
            while (k < to) {
                when (src[k]) {
                    '\\' -> k++
                    '[' -> depth++
                    ']' -> if (--depth == 0) {
                        closeBracket = k
                        break
                    }
                }
                k++
            }
            if (closeBracket < 0 || closeBracket + 1 >= to || src[closeBracket + 1] != '(') return null
            var parens = 0
            var j = closeBracket + 1
            var closeParen = -1
            while (j < to) {
                when (src[j]) {
                    '\\' -> j++
                    '(' -> parens++
                    ')' -> if (--parens == 0) {
                        closeParen = j
                        break
                    }
                    '\n' -> return null
                }
                j++
            }
            if (closeParen < 0) return null
            var target = src.substring(closeBracket + 2, closeParen).trim()
            // Drop an optional "title".
            val titleStart = target.indexOf(" \"")
            if (titleStart > 0 && target.endsWith('"')) target = target.substring(0, titleStart).trim()
            target = target.removePrefix("<").removeSuffix(">")
            if (target.isEmpty()) return null
            val url = when {
                target.startsWith("/r/") || target.startsWith("/u/") || target.startsWith("/user/") -> "https://www.reddit.com$target"
                target.startsWith("r/") || target.startsWith("u/") -> "https://www.reddit.com/$target"
                target.startsWith("www.") -> "https://$target"
                else -> target
            }
            val label = parse(i + 1, closeBracket).ifEmpty { listOf(MdInline.Text(target)) }
            return MdInline.Link(url, label) to closeParen + 1
        }

        /** `![alt](https://...)`, and the Giphy picker's `![gif](giphy|<id>)`. Null for what has no address of its own (emotes). */
        private fun image(i: Int, to: Int): Pair<MdInline, Int>? {
            val (link, end) = link(i + 1, to) ?: return null
            if (link !is MdInline.Link) return null
            val giphy = link.url.takeIf { it.startsWith("giphy|") }?.split('|')?.get(1)
            val url = if (giphy != null) "https://giphy.com/gifs/$giphy" else link.url
            if (!url.startsWith("https://") && !url.startsWith("http://")) return null
            return MdInline.Image(url, link.children) to end
        }

        private fun autolinkEnd(i: Int, to: Int): Int? {
            val rest = src.substring(i, to)
            if (!rest.startsWith("https://") && !rest.startsWith("http://") && !rest.startsWith("www.")) return null
            var end = i
            while (end < to && !src[end].isWhitespace() && src[end] != '<' && src[end] != '>') end++
            // Trailing punctuation belongs to the sentence, and a ')' only if it's unbalanced.
            while (end > i) {
                val last = src[end - 1]
                if (last in ".,;:!?*_~\"'") {
                    end--
                } else if (last == ')' && src.substring(i, end).count { it == '(' } < src.substring(i, end).count { it == ')' }) {
                    end--
                } else {
                    break
                }
            }
            val minLength = if (rest.startsWith("www.")) 5 else 9
            return end.takeIf { it - i >= minLength }
        }

        private fun mention(i: Int, to: Int): Pair<MdInline, Int>? {
            val start = if (src[i] == '/') i + 1 else i
            if (start + 2 >= to) return null
            val kind = src[start]
            if ((kind != 'r' && kind != 'u') || src[start + 1] != '/') return null
            var end = start + 2
            while (end < to && (src[end].isLetterOrDigit() || src[end] == '_' || src[end] == '-' || (kind == 'r' && src[end] == '+'))) end++
            if (end - (start + 2) < 2) return null
            val name = src.substring(start + 2, end)
            val raw = src.substring(i, end)
            return MdInline.Link("https://www.reddit.com/$kind/$name", listOf(MdInline.Text(raw))) to end
        }
    }

    private const val ESCAPABLE = "\\`*_{}[]()#+-.!|>~^<\"'"

    private val entities = mapOf(
        "&amp;" to "&", "&lt;" to "<", "&gt;" to ">", "&quot;" to "\"", "&#39;" to "'",
        "&apos;" to "'", "&nbsp;" to "\u00A0", "&#x200B;" to "", "&#x200b;" to "", "&#8203;" to "",
    )

    private fun decodeEntities(text: String): String {
        if ('&' !in text) return text
        var result = text
        entities.forEach { (k, v) -> result = result.replace(k, v) }
        return result
    }

    // endregion
}

/** Plain text of inline content (for accessibility, previews and tests). */
fun List<MdInline>.plainText(): String = buildString {
    fun visit(node: MdInline) {
        when (node) {
            is MdInline.Text -> append(node.text)
            is MdInline.Code -> append(node.code)
            is MdInline.Styled -> node.children.forEach(::visit)
            is MdInline.Spoiler -> node.children.forEach(::visit)
            is MdInline.Link -> node.children.forEach(::visit)
            is MdInline.Image -> node.children.forEach(::visit)
            MdInline.LineBreak -> append('\n')
        }
    }
    this@plainText.forEach(::visit)
}
