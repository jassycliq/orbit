package com.jassycliq.orbit.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FeedFiltersTest {
    @Test
    fun keywordsMatchTitleLinkAndFlairIgnoringCase() {
        val filters = FeedFilters(keywords = listOf("spoiler"))
        assertTrue(filters.hides(feedPost("1", title = "Big SPOILER inside"), null))
        assertTrue(filters.hides(feedPost("2", url = "https://spoilers.net/x"), "movies"))
        assertTrue(filters.hides(feedPost("3", flair = "Spoiler"), "all"))
        assertFalse(filters.hides(feedPost("4", title = "Nothing here"), null))
    }

    @Test
    fun filteredSubredditsOnlyApplyToAllAndPopular() {
        val filters = FeedFilters(subreddits = listOf("Politics"))
        val post = feedPost("1", subreddit = "politics")
        assertTrue(filters.hides(post, "all"))
        assertTrue(filters.hides(post, "Popular"))
        assertFalse(filters.hides(post, null))
        assertFalse(filters.hides(post, "politics"))
    }

    @Test
    fun addingNormalizesAndSkipsDuplicates() {
        val filters = FeedFilters()
            .withSubreddit("r/pics").withSubreddit("/r/Pics/").withSubreddit("aww").withSubreddit("not valid!")
            .withKeyword("  cats ").withKeyword("CATS").withKeyword("   ")
        assertEquals(listOf("aww", "pics"), filters.subreddits)
        assertEquals(listOf("cats"), filters.keywords)
        assertEquals(listOf("pics"), filters.withoutSubreddit("AWW").subreddits)
        assertTrue(filters.withoutKeyword("Cats").keywords.isEmpty())
        assertNull(FeedFilters.normalizeSubreddit("r/"))
    }
}
