package com.jassycliq.orbit.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CommunityTest {
    private fun sub(name: String, title: String = "") = Subreddit(name, title, 0, null, false, "")

    @Test
    fun feedTargetsTellAggregatesFromCommunities() {
        assertTrue(FeedTarget.isAggregate("All"))
        assertTrue(FeedTarget.isAggregate("popular"))
        assertFalse(FeedTarget.isAggregate(null))
        assertFalse(FeedTarget.isAggregate("kotlin"))
        assertEquals("kotlin", FeedTarget.singleCommunity("kotlin"))
        assertNull(FeedTarget.singleCommunity("a+b"))
        assertNull(FeedTarget.singleCommunity("all"))
        assertNull(FeedTarget.singleCommunity(null))
    }

    @Test
    fun normalizeAcceptsRedditAndLemmyPrefixes() {
        assertEquals("kotlin", FeedTarget.normalize(" /r/kotlin/ "))
        assertEquals("kotlin", FeedTarget.normalize("c/kotlin"))
        assertEquals("kotlin@lemmy.ml", FeedTarget.normalize("!kotlin@lemmy.ml"))
        assertNull(FeedTarget.normalize("r/"))
        assertNull(FeedTarget.normalize("two words"))
    }

    @Test
    fun sectionsGroupByLetterWithSymbolsFirst() {
        val sections = CommunityList.sections(listOf(sub("kotlin"), sub("Android"), sub("3dprinting"), sub("aww"), sub("_underscore")))
        assertEquals(listOf('#', 'A', 'K', 'U'), sections.map { it.first })
        assertEquals(listOf("Android", "aww"), sections[1].second.map { it.name })
    }

    @Test
    fun filterMatchesNameOrTitle() {
        val all = listOf(sub("kotlin", "Kotlin language"), sub("android", "Android dev"), sub("pics"))
        assertEquals(listOf("kotlin"), CommunityList.filter(all, "r/kot").map { it.name })
        assertEquals(listOf("android"), CommunityList.filter(all, "dev").map { it.name })
        assertEquals(all, CommunityList.filter(all, "  "))
    }

    @Test
    fun favoritesToggleAndMove() {
        var favs = CommunityList.toggleFavorite(emptyList(), "Kotlin", favorite = true)
        favs = CommunityList.toggleFavorite(favs, "kotlin", favorite = true)
        assertEquals(listOf("Kotlin"), favs)
        favs = CommunityList.toggleFavorite(favs, "android", favorite = true)
        assertEquals(listOf("android", "Kotlin"), CommunityList.move(favs, 1, 0))
        assertEquals(favs, CommunityList.move(favs, 0, 5))
        assertEquals(listOf("android"), CommunityList.toggleFavorite(favs, "KOTLIN", favorite = false))
    }

    @Test
    fun excludeSubscriptionsOnlyOnPopularAndAll() {
        val post = feedPost(id = "1", subreddit = "Kotlin")
        assertTrue(CommunityList.excludes(post, "all", setOf("kotlin")))
        assertFalse(CommunityList.excludes(post, null, setOf("kotlin")))
        assertFalse(CommunityList.excludes(post, "popular", setOf("android")))
    }

    @Test
    fun multiredditFeedJoinsCommunities() {
        assertEquals("a+b", Multireddit("/user/x/m/m", "m", listOf("a", "b")).feed)
        assertNull(Multireddit("/user/x/m/m", "m", emptyList()).feed)
    }

    @Test
    fun communityActionsNeedTheirFeatures() {
        val all = SourceCapabilities.All
        assertTrue(all.canSubscribe && all.hasCommunityRules && all.hasMultireddits && all.hasModerators)
        val readOnly = all.without(SourceFeature.NeedsAccount)
        assertFalse(readOnly.canSubscribe)
        assertFalse(readOnly.hasMultireddits)
        assertTrue(readOnly.hasCommunityInfo)
        assertFalse(all.without(listOf(SourceFeature.Communities)).hasCommunityInfo)
    }
}
