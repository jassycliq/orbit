package com.jassycliq.orbit.feature.search

import com.jassycliq.orbit.core.screenshots.Fixtures
import com.jassycliq.orbit.core.screenshots.ScreenshotTest
import com.jassycliq.orbit.core.screenshots.snapshot
import org.junit.Test

class SearchScreenshots : ScreenshotTest() {
    @Test
    fun subscriptions() = snapshot(
        "search_subscriptions",
        content = { SearchUi(SearchState(query = "", results = emptyList(), subscriptions = Fixtures.subreddits, isLoading = false, error = null, eventSink = {})) },
    )

    @Test
    fun noMatches() = snapshot(
        "search_no_matches",
        content = { SearchUi(SearchState(query = "zzqx", results = emptyList(), subscriptions = emptyList(), isLoading = false, error = null, eventSink = {})) },
    )

    @Test
    fun results() = snapshot(
        "search_results",
        content = { SearchUi(SearchState(query = "android", results = Fixtures.subreddits.take(2), subscriptions = emptyList(), isLoading = false, error = null, eventSink = {})) },
    )
}
