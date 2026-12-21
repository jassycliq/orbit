package com.jassycliq.orbit.feature.search

import com.jassycliq.orbit.core.model.Subreddit
import com.jassycliq.orbit.core.model.UserProfile
import com.jassycliq.orbit.core.screenshots.Devices
import com.jassycliq.orbit.core.screenshots.Fixtures
import com.jassycliq.orbit.core.screenshots.ScreenshotTest
import com.jassycliq.orbit.core.screenshots.snapshot
import org.junit.Test
import org.robolectric.annotation.Config

class SearchScreenshots : ScreenshotTest() {
    private fun state(
        query: String = "",
        results: List<Subreddit> = emptyList(),
        users: List<UserProfile> = emptyList(),
    ) = SearchState(
        query = query,
        results = results,
        subscriptions = Fixtures.subreddits,
        isLoading = false,
        error = null,
        users = users,
        trending = Fixtures.subreddits.take(2),
        recent = listOf("jetpack compose", "material 3 expressive"),
        eventSink = {},
    )

    /** Before typing: shortcuts, recent searches, trending and subscriptions. */
    @Test
    fun idle() = snapshot("search_subscriptions", content = { SearchUi(state()) })

    @Test
    @Config(qualifiers = Devices.TABLET)
    fun idleTablet() = snapshot("search_idle_tablet", content = { SearchUi(state()) })

    @Test
    fun noMatches() = snapshot("search_no_matches", content = { SearchUi(state(query = "zzqx")) })

    /** While typing: search posts / go-to rows, then subreddits and users. */
    @Test
    fun results() = snapshot(
        "search_results",
        content = { SearchUi(state(query = "android", results = Fixtures.subreddits.take(2), users = users)) },
    )

    /** A source that can't search posts or users keeps the community-only search. */
    @Test
    fun communitiesOnly() = snapshot(
        "search_communities_only",
        content = {
            SearchUi(state(query = "android", results = Fixtures.subreddits.take(2)).copy(canSearchPosts = false, canSearchUsers = false))
        },
    )

    private val users = listOf(
        UserProfile("android_dev", 1200, 3400, 0, null, "Builds apps.", isFriend = false, isSuspended = false),
        UserProfile("androidfan", 10, 20, 0, null, "", isFriend = false, isSuspended = false),
    )
}
