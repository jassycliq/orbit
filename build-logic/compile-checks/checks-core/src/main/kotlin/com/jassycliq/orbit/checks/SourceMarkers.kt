package com.jassycliq.orbit.checks

import org.jetbrains.kotlin.KtSourceElement
import org.jetbrains.kotlin.KtSourceFile
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext

/**
 * Line-comment escape hatches for rules (`// not-ui-text: <why>`, `// ds-wrapper`, ...): a site is exempt when
 * its first line holds the marker, or the line above is a comment that does. Cheaper to write than `@Suppress`
 * and it reads as a reason next to the code.
 */
context(context: CheckerContext)
fun KtSourceElement?.hasMarker(marker: String): Boolean {
    val element = this ?: return false
    val file = context.containingFile ?: return false
    val text = FileText.of(file) ?: return false
    val line = text.lineAt(element.startOffset)
    if (marker in text.line(line)) return true
    val above = text.line(line - 1).trimStart()
    return above.startsWith("//") && marker in above
}

/** The source text of the file a checker is in, split into lines. */
private class FileText(val file: KtSourceFile, private val text: String) {
    private val lineStarts: IntArray = buildList {
        add(0)
        text.forEachIndexed { index, c -> if (c == '\n') add(index + 1) }
    }.toIntArray()

    /** 0-based line holding [offset]. */
    fun lineAt(offset: Int): Int {
        val found = lineStarts.binarySearch(offset)
        return if (found >= 0) found else -found - 2
    }

    fun line(index: Int): String {
        if (index !in lineStarts.indices) return ""
        val end = if (index + 1 < lineStarts.size) lineStarts[index + 1] - 1 else text.length
        return text.substring(lineStarts[index], end)
    }

    companion object {
        // Checkers run file by file, so the last file read per thread is almost always the one asked for. Keyed
        // by identity: a daemon's next compile of the same path is a new KtSourceFile with fresh contents.
        private val last = ThreadLocal<FileText?>()

        fun of(file: KtSourceFile): FileText? {
            last.get()?.takeIf { it.file === file }?.let { return it }
            val text = runCatching { file.getContentsAsStream().reader().use { it.readText() } }.getOrNull() ?: return null
            // FIR offsets count "\r\n" as one character, like the lexer.
            return FileText(file, text.replace("\r\n", "\n")).also(last::set)
        }
    }
}
