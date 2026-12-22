package com.jassycliq.orbit.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class LinkedMediaTest {
    private fun split(text: String) = Markdown.parse(text).withLinkedMedia()
    private fun paragraph(text: String) = MdBlock.Paragraph(listOf(MdInline.Text(text)))
    private fun MdBlock.text() = assertIs<MdBlock.Paragraph>(this).inlines.plainText()

    /** The report: a Lemmy comment that is only an image showed as "!" and a link. */
    @Test
    fun anImageIsShownInsteadOfItsLink() {
        val url = "https://lemmy.world/pictrs/image/7d844613-2668-402b-8173-9b10301b4168.webp"
        val shown = assertIs<MdBlock.LinkedMedia>(split("![]($url)").single())
        assertEquals(url, shown.url)
        assertEquals(url, assertIs<Media.Image>(shown.media).url)
        assertEquals(shown.copy(label = "a meme"), split("![a meme]($url)").single())
        assertEquals(shown.media, assertIs<MdBlock.LinkedMedia>(split(url).single()).media)
    }

    /** Markdown says it's an image, whatever its address looks like. */
    @Test
    fun anImageNeedsNoFileName() {
        assertIs<Media.Image>(assertIs<MdBlock.LinkedMedia>(split("![](https://example.com/render?id=4)").single()).media)
        assertEquals(1, split("https://example.com/render?id=4").size)
        assertIs<MdBlock.Paragraph>(split("https://example.com/render?id=4").single())
    }

    @Test
    fun everyKindOfMediaIsShown() {
        fun media(url: String) = assertIs<MdBlock.LinkedMedia>(split(url).single(), url).media
        assertTrue(assertIs<Media.Image>(media("https://piefed.social/a.gif")).animated)
        assertTrue(assertIs<Media.Video>(media("https://i.imgur.com/AbCdEf1.gifv")).isGif)
        assertEquals("https://example.com/a.mp4", assertIs<Media.Video>(media("https://example.com/a.mp4")).url)
        assertEquals(MediaHost.RedGifs, assertIs<Media.Hosted>(media("https://www.redgifs.com/watch/quickbrownfox")).host)
        assertIs<Media.Image>(media("https://preview.redd.it/abc.jpg?width=640&s=1"))
        // Reddit's Giphy picker.
        assertIs<Media.Video>(media("![gif](giphy|3o7TKSjRrfIPjeiVyM|downsized)"))
    }

    @Test
    fun textAroundABareLinkStays() {
        val blocks = split("Look: https://i.redd.it/a.png and\nhttps://i.redd.it/b.png wow")
        assertEquals(paragraph("Look:"), blocks[0])
        assertEquals(paragraph("and"), blocks[2])
        assertEquals(paragraph("wow"), blocks[4])
        assertEquals(listOf(0, 1), blocks.linkedMedia().map { it.index })
        assertEquals(5, blocks.size)
    }

    @Test
    fun aLinkWithWordsStaysInItsSentenceAboveItsMedia() {
        val blocks = split("I made [this one](https://i.redd.it/a.png) today")
        assertEquals("I made this one today", blocks[0].text())
        assertEquals("this one", assertIs<MdBlock.LinkedMedia>(blocks[1]).label)
        assertEquals(2, blocks.size)
    }

    /** The same link twice is two places to fly from. */
    @Test
    fun eachPlaceHasItsOwnIndex() {
        val blocks = split("https://i.redd.it/a.png\n\n> https://i.redd.it/a.png\n\n- https://i.redd.it/a.png")
        assertEquals(listOf(0, 1, 2), blocks.linkedMedia().map { it.index })
    }

    @Test
    fun spoilersCodeAndOtherLinksShowNothing() {
        listOf(
            ">!https://i.redd.it/a.png!<",
            "`https://i.redd.it/a.png`",
            "https://example.com/story and r/pics",
            "![img](emote|t5_2th52|4271)",
            "No links!",
        ).forEach { text ->
            assertEquals(Markdown.parse(text), split(text), text)
        }
    }
}
