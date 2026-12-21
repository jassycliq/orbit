package com.jassycliq.orbit.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class MarkdownTest {
    private fun inline(s: String) = Markdown.parseInline(s)
    private fun text(s: String) = MdInline.Text(s)

    @Test
    fun boldItalicStrikeAndCode() {
        assertEquals(
            listOf(
                MdInline.Styled(MdStyle.Bold, listOf(text("bold"))),
                text(" and "),
                MdInline.Styled(MdStyle.Italic, listOf(text("it"))),
                text(" "),
                MdInline.Styled(MdStyle.Strikethrough, listOf(text("gone"))),
                text(" "),
                MdInline.Code("a**b"),
            ),
            inline("**bold** and *it* ~~gone~~ `a**b`"),
        )
    }

    @Test
    fun boldItalicTogetherAndNested() {
        assertEquals(
            listOf(MdInline.Styled(MdStyle.Bold, listOf(MdInline.Styled(MdStyle.Italic, listOf(text("both")))))),
            inline("***both***"),
        )
        assertEquals(
            listOf(MdInline.Styled(MdStyle.Italic, listOf(text("a "), MdInline.Styled(MdStyle.Bold, listOf(text("b"))), text(" c")))),
            inline("*a **b** c*"),
        )
    }

    @Test
    fun underscoresInsideWordsStayLiteral() {
        assertEquals(listOf(text("snake_case_name")), inline("snake_case_name"))
        assertEquals(listOf(MdInline.Styled(MdStyle.Italic, listOf(text("it")))), inline("_it_"))
    }

    @Test
    fun unmatchedDelimitersStayLiteral() {
        assertEquals("2 * 3 = 6 and **open", inline("2 * 3 = 6 and **open").plainText())
        assertEquals("[not a link]", inline("[not a link]").plainText())
    }

    @Test
    fun spoilerAndSuperscript() {
        assertEquals(listOf(MdInline.Spoiler(listOf(text("Snape")))), inline(">!Snape!<"))
        assertEquals(
            listOf(text("x"), MdInline.Styled(MdStyle.Superscript, listOf(text("2"))), text(" and "), MdInline.Styled(MdStyle.Superscript, listOf(text("two words"))), text(" end")),
            inline("x^2 and ^(two words) end"),
        )
    }

    @Test
    fun linksAutolinksAndMentions() {
        assertEquals(
            listOf(MdInline.Link("https://example.com/a_(b)", listOf(text("site")))),
            inline("[site](https://example.com/a_(b))"),
        )
        val auto = inline("see https://example.com/x.")
        assertEquals(MdInline.Link("https://example.com/x", listOf(text("https://example.com/x"))), auto[1])
        assertEquals(text("."), auto[2])
        val mentions = inline("ask r/Android or /u/spez_")
        assertEquals(MdInline.Link("https://www.reddit.com/r/Android", listOf(text("r/Android"))), mentions[1])
        assertEquals(MdInline.Link("https://www.reddit.com/u/spez_", listOf(text("/u/spez_"))), mentions[3])
        // Not a mention inside a word or URL path.
        assertEquals(listOf(text("bar/baz")), inline("bar/baz"))
        assertEquals("/r/x", (inline("[x](/r/x)")[0] as MdInline.Link).url.removePrefix("https://www.reddit.com"))
    }

    @Test
    fun escapesEntitiesAndLineBreaks() {
        assertEquals(listOf(text("*not italic* & <b>")), inline("\\*not italic\\* &amp; &lt;b&gt;"))
        assertEquals(listOf(text("one two")), inline("one\ntwo"))
        assertEquals(listOf(text("one"), MdInline.LineBreak, text("two")), inline("one  \ntwo"))
    }

    @Test
    fun blocks() {
        val doc = Markdown.parse(
            """
            # Title

            Some *text*
            continues here.

            > quoted
            > more

            - one
            - two
              - nested
            3. three

            ---

                code line

            ```
            fenced **raw**
            ```
            """.trimIndent(),
        )
        assertEquals(MdBlock.Heading(1, listOf(text("Title"))), doc[0])
        assertEquals("Some text continues here.", assertIs<MdBlock.Paragraph>(doc[1]).inlines.plainText())
        val quote = assertIs<MdBlock.Quote>(doc[2])
        assertEquals("quoted more", assertIs<MdBlock.Paragraph>(quote.blocks.single()).inlines.plainText())
        val list = assertIs<MdBlock.ListBlock>(doc[3])
        assertEquals(false, list.ordered)
        assertEquals(2, list.items.size)
        val nested = assertIs<MdBlock.ListBlock>(list.items[1][1])
        assertEquals("nested", assertIs<MdBlock.Paragraph>(nested.items[0][0]).inlines.plainText())
        val ordered = assertIs<MdBlock.ListBlock>(doc[4])
        assertEquals(true, ordered.ordered)
        assertEquals(3, ordered.start)
        assertEquals(MdBlock.Rule, doc[5])
        assertEquals(MdBlock.CodeBlock("code line"), doc[6])
        assertEquals(MdBlock.CodeBlock("fenced **raw**"), doc[7])
        assertEquals(8, doc.size)
    }

    @Test
    fun spoilerAtLineStartIsNotAQuote() {
        val doc = Markdown.parse(">!hidden!< text")
        val para = assertIs<MdBlock.Paragraph>(doc.single())
        assertIs<MdInline.Spoiler>(para.inlines[0])
    }

    @Test
    fun tables() {
        val doc = Markdown.parse(
            """
            | Name | Score |
            |:--|--:|
            | a | 1 |
            | b \| c | 2 |
            """.trimIndent(),
        )
        val table = assertIs<MdBlock.Table>(doc.single())
        assertEquals(listOf("Name", "Score"), table.header.map { it.plainText() })
        assertEquals(listOf(MdAlign.Start, MdAlign.End), table.alignments)
        assertEquals(listOf(listOf("a", "1"), listOf("b | c", "2")), table.rows.map { r -> r.map { it.plainText() } })
    }

    @Test
    fun looseListWithBlankLinesStaysOneList() {
        val doc = Markdown.parse("1. a\n\n2. b\n\nafter")
        val list = assertIs<MdBlock.ListBlock>(doc[0])
        assertEquals(2, list.items.size)
        assertIs<MdBlock.Paragraph>(doc[1])
    }
}
