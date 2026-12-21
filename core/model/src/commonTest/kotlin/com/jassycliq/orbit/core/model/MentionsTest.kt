package com.jassycliq.orbit.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MentionsTest {

    @Test
    fun findsSubredditMentionBeforeCaret() {
        val text = "check out r/kot"
        assertEquals(MentionQuery(MentionKind.Subreddit, "kot", 10, 15), Mentions.find(text, text.length))
    }

    @Test
    fun findsEmptyQueryRightAfterPrefix() {
        assertEquals(MentionQuery(MentionKind.User, "", 0, 2), Mentions.find("u/", 2))
    }

    @Test
    fun includesLeadingSlash() {
        val text = "see /r/and"
        assertEquals(MentionQuery(MentionKind.Subreddit, "and", 4, 10), Mentions.find(text, text.length))
    }

    @Test
    fun ignoresPathsAndPlainWords() {
        assertNull(Mentions.find("https://x.com/r/foo", 19))
        assertNull(Mentions.find("bar/u/foo", 9))
        assertNull(Mentions.find("hello", 5))
        assertNull(Mentions.find("r/foo bar", 9))
    }

    @Test
    fun findsMentionInsideParensAndMidText() {
        assertEquals(MentionKind.User, Mentions.find("(u/sp", 5)?.kind)
        val text = "a r/an b"
        assertEquals(MentionQuery(MentionKind.Subreddit, "an", 2, 6), Mentions.find(text, 6))
    }

    @Test
    fun completeReplacesMentionAndAddsSpace() {
        val text = "see /r/and"
        val mention = Mentions.find(text, text.length)!!
        val result = Mentions.complete(text, mention, "androiddev")
        assertEquals("see r/androiddev ", result.text)
        assertEquals(result.text.length, result.selectionStart)
    }

    @Test
    fun completeReusesExistingSpace() {
        val text = "hi u/sp there"
        val mention = Mentions.find(text, 7)!!
        val result = Mentions.complete(text, mention, "spez")
        assertEquals("hi u/spez there", result.text)
        assertEquals(10, result.selectionStart)
    }

    @Test
    fun rankPutsPrefixMatchesFirst() {
        val names = listOf("Kotlin", "androiddev", "KotlinMultiplatform", "learnkotlin")
        assertEquals(listOf("Kotlin", "KotlinMultiplatform", "learnkotlin"), Mentions.rank(names, "kot"))
        assertEquals(listOf("Kotlin", "androiddev"), Mentions.rank(names, "", limit = 2))
    }
}
