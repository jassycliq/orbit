package com.jassycliq.orbit.data.lemmy

import com.jassycliq.orbit.core.model.FeedSort
import com.jassycliq.orbit.core.model.ProfileSort
import com.jassycliq.orbit.core.model.SearchSort
import com.jassycliq.orbit.core.model.SignInMethod
import com.jassycliq.orbit.core.model.SourceFeature
import com.jassycliq.orbit.core.model.TimeRange
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LemmyParamsTest {
    @Test
    fun topSortsFoldInTheTimeRange() {
        assertEquals("TopWeek", sortType(FeedSort.Top, TimeRange.Week))
        assertEquals("TopDay", sortType(FeedSort.Top, null))
        assertEquals("Scaled", sortType(FeedSort.Best, TimeRange.Week))
        assertEquals("TopAll", sortType(ProfileSort.Top, TimeRange.All))
    }

    @Test
    fun searchSortsMapToLemmysNames() {
        assertEquals("TopAll", sortType(SearchSort.Top, null))
        assertEquals("TopMonth", sortType(SearchSort.Top, TimeRange.Month))
        assertEquals("MostComments", sortType(SearchSort.Comments, null))
        assertEquals("Relevance", sortType(SearchSort.Relevance, TimeRange.Week))
        // Lemmy can't rank by relevance; PieFed can, but has no "most comments".
        assertFalse(SearchSort.Relevance in LemmyDialect.Lemmy.capabilities.searchSorts)
        assertEquals(SearchSort.Relevance, LemmyDialect.PieFed.capabilities.searchSorts.first())
        assertFalse(SearchSort.Comments in LemmyDialect.PieFed.capabilities.searchSorts)
    }

    @Test
    fun pagesByNumber() {
        assertEquals(1, LemmyPaging.pageOf(null))
        assertEquals(3, LemmyPaging.pageOf("3"))
        assertEquals("4", LemmyPaging.nextPage(3, returned = LemmyPaging.LIMIT))
        assertNull(LemmyPaging.nextPage(3, returned = 2))
    }

    @Test
    fun capabilitiesHideWhatLemmyLacks() {
        assertFalse(SourceFeature.Friends in LemmyCapabilities)
        assertFalse(SourceFeature.PostFlair in LemmyCapabilities)
        assertTrue(SourceFeature.Vote in LemmyCapabilities)
        assertTrue(SourceFeature.Inbox in LemmyCapabilities)
        assertEquals(SignInMethod.Password, LemmyCapabilities.signIn)
    }

    @Test
    fun buildsApiUrls() {
        assertEquals(
            "https://lemmy.world/api/v3/post/list?sort=Hot&community_name=linux%40lemmy.ml",
            LemmyApiClient.buildUrl("https://lemmy.world", LemmyDialect.Lemmy.apiPath, "/post/list", mapOf("sort" to "Hot", "page" to null, "community_name" to "linux@lemmy.ml")),
        )
    }
}
