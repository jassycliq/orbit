package com.jassycliq.orbit.core.model

import kotlin.test.Test
import kotlin.test.assertEquals

class MarkdownFormatterTest {
    private fun apply(action: MarkdownAction, text: String, start: Int, end: Int = start) =
        MarkdownFormatter.apply(action, TextSelection(text, start, end))

    @Test
    fun wrapsSelectionAndKeepsItSelected() {
        val result = apply(MarkdownAction.Bold, "say hi now", 4, 6)
        assertEquals(TextSelection("say **hi** now", 6, 8), result)
    }

    @Test
    fun wrappingTwiceUnwraps() {
        val once = apply(MarkdownAction.Bold, "say hi now", 4, 6)
        assertEquals(TextSelection("say hi now", 4, 6), MarkdownFormatter.apply(MarkdownAction.Bold, once))
    }

    @Test
    fun emptySelectionDropsCaretBetweenDelimiters() {
        assertEquals(TextSelection("a >!!<", 4), apply(MarkdownAction.Spoiler, "a ", 2))
        assertEquals(TextSelection("^()", 2), apply(MarkdownAction.Superscript, "", 0))
    }

    @Test
    fun linkWrapsLabelOrUrl() {
        assertEquals(TextSelection("[docs](https://)", 15), apply(MarkdownAction.Link, "docs", 0, 4))
        assertEquals(TextSelection("[](https://x.io)", 1), apply(MarkdownAction.Link, "https://x.io", 0, 12))
        assertEquals(TextSelection("[](https://)", 1), apply(MarkdownAction.Link, "", 0))
    }

    @Test
    fun mentionsAddASpaceAfterAWord() {
        assertEquals(TextSelection("hey r/", 6), apply(MarkdownAction.SubredditMention, "hey", 3))
        assertEquals(TextSelection("u/", 2), apply(MarkdownAction.UserMention, "", 0))
    }

    @Test
    fun linePrefixesApplyToEverySelectedLineAndToggle() {
        val quoted = apply(MarkdownAction.Quote, "one\ntwo\nthree", 1, 5)
        assertEquals(TextSelection("> one\n> two\nthree", 0, 11), quoted)
        assertEquals(TextSelection("one\ntwo\nthree", 0, 7), MarkdownFormatter.apply(MarkdownAction.Quote, quoted))
    }

    @Test
    fun numberedListCountsUpAndCaretFollowsPrefix() {
        assertEquals(TextSelection("1. a\n2. b", 0, 9), apply(MarkdownAction.NumberedList, "a\nb", 0, 3))
        assertEquals(TextSelection("x\n- item", 8), apply(MarkdownAction.BulletList, "x\nitem", 6))
        assertEquals(TextSelection("# Title", 4), apply(MarkdownAction.Heading, "Title", 2))
    }

    @Test
    fun codeBlockGoesOnItsOwnLines() {
        assertEquals(TextSelection("a\n```\nb\n```\nc", 6, 7), apply(MarkdownAction.CodeBlock, "abc", 1, 2))
    }
}
