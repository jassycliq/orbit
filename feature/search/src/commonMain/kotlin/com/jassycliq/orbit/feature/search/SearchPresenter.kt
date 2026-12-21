package com.jassycliq.orbit.feature.search

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.jassycliq.orbit.core.coroutines.PresenterScopes
import com.jassycliq.orbit.core.model.Subreddit
import com.jassycliq.orbit.data.source.ContentRepository
import com.jassycliq.orbit.feature.feed.screen.FeedScreen
import com.jassycliq.orbit.feature.search.screen.SearchScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import kotlinx.coroutines.delay

@AssistedInject
class SearchPresenter(
    @Assisted private val navigator: Navigator,
    private val source: ContentRepository,
    private val scopes: PresenterScopes,
) : Presenter<SearchState> {

    @CircuitInject(SearchScreen::class, AppScope::class)
    @AssistedFactory
    fun interface Factory {
        fun create(navigator: Navigator): SearchPresenter
    }

    @Composable
    override fun present(): SearchState {
        var query by rememberSaveable { mutableStateOf("") }
        var results by remember { mutableStateOf(emptyList<Subreddit>()) }
        var subscriptions by remember { mutableStateOf(emptyList<Subreddit>()) }
        var loading by remember { mutableStateOf(false) }
        var error by remember { mutableStateOf<String?>(null) }

        val scope = scopes.rememberScope {
            error = it.message
            loading = false
        }

        // Subscriptions only seed the empty state, so a failure there stays quiet.
        scope.LaunchedEffect(Unit, onError = {}) {
            subscriptions = source.subscriptions()
        }
        scope.LaunchedEffect(query) {
            if (query.isBlank()) {
                results = emptyList()
                loading = false
                return@LaunchedEffect
            }
            delay(300) // debounce typing
            loading = true
            results = source.searchCommunities(query)
            error = null
            loading = false
        }

        return SearchState(query, results, subscriptions, loading, error) { event ->
            when (event) {
                is SearchEvent.QueryChanged -> query = event.query
                is SearchEvent.Open -> navigator.goTo(FeedScreen(event.subreddit))
            }
        }
    }
}
