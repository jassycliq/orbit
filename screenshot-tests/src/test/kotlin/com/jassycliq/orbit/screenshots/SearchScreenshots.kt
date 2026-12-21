package com.jassycliq.orbit.screenshots

import com.jassycliq.orbit.feature.search.SearchState
import com.jassycliq.orbit.feature.search.SearchUi
import org.junit.Test

class SearchScreenshots : ScreenshotTest() {
    @Test
    fun subscriptions() = snapshot("search_subscriptions") {
        SearchUi(SearchState(query = "", results = emptyList(), subscriptions = Fixtures.subreddits, isLoading = false, error = null, eventSink = {}))
    }

    @Test
    fun noMatches() = snapshot("search_no_matches") {
        SearchUi(SearchState(query = "zzqx", results = emptyList(), subscriptions = emptyList(), isLoading = false, error = null, eventSink = {}))
    }

    @Test
    fun results() = snapshot("search_results") {
        SearchUi(SearchState(query = "android", results = Fixtures.subreddits.take(2), subscriptions = emptyList(), isLoading = false, error = null, eventSink = {}))
    }
}
