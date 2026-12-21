package com.jassycliq.orbit.feature.search

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.jassycliq.orbit.core.coroutines.PresenterScopes
import com.jassycliq.orbit.core.designsystem.userMessage
import com.jassycliq.orbit.core.model.Subreddit
import com.jassycliq.orbit.core.model.UserProfile
import com.jassycliq.orbit.data.auth.AuthRepository
import com.jassycliq.orbit.data.settings.SearchHistoryRepository
import com.jassycliq.orbit.data.source.ContentRepository
import com.jassycliq.orbit.feature.feed.screen.FeedScreen
import com.jassycliq.orbit.feature.profile.screen.ProfileScreen
import com.jassycliq.orbit.feature.search.screen.SearchScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.retained.collectAsRetainedState
import com.slack.circuit.retained.rememberRetained
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.delay

/**
 * Apollo's Search tab: before you type, shortcuts, recent searches, trending communities and your subscriptions;
 * while you type, matching communities and users plus a row that searches posts. Submitting searches posts (or
 * opens the community by name where the source can't search posts). What each source offers comes from its
 * capabilities.
 */
@CircuitInject(SearchScreen::class, AppScope::class)
@Inject
class SearchPresenter(
    private val navigator: Navigator,
    private val source: ContentRepository,
    private val auth: AuthRepository,
    private val history: SearchHistoryRepository,
    private val scopes: PresenterScopes,
) : Presenter<SearchState> {
    @Composable
    override fun present(): SearchState {
        val capabilities by source.capabilities.collectAsState()
        val account = auth.accounts.collectAsState().value.active
        val recent by history.recent.collectAsRetainedState(emptyList())
        var query by rememberSaveable { mutableStateOf("") }
        var results by rememberRetained { mutableStateOf(emptyList<Subreddit>()) }
        var users by rememberRetained { mutableStateOf(emptyList<UserProfile>()) }
        var subscriptions by rememberRetained { mutableStateOf(emptyList<Subreddit>()) }
        var trending by rememberRetained { mutableStateOf(emptyList<Subreddit>()) }
        var loading by remember { mutableStateOf(false) } // presenter-state-ok: in flight, cancelled with the screen
        var error by rememberRetained { mutableStateOf<String?>(null) }

        val scope = scopes.rememberScope {
            error = it.userMessage()
            loading = false
        }

        // Subscriptions and trending only fill the empty state, so a failure there stays quiet.
        scope.LaunchedRetainedEffect(account, onError = {}) {
            subscriptions = source.subscriptions()
        }
        scope.LaunchedRetainedEffect(capabilities.hasTrendingCommunities, account, onError = { trending = emptyList() }) {
            trending = if (capabilities.hasTrendingCommunities) source.trendingCommunities() else emptyList()
        }
        scope.LaunchedRetainedEffect(query) {
            if (query.isBlank()) {
                results = emptyList()
                loading = false
                return@LaunchedRetainedEffect
            }
            delay(DEBOUNCE_MS)
            loading = true
            results = source.searchCommunities(query)
            error = null
            loading = false
        }
        // Users come in beside communities; a failed user search leaves the community results standing.
        scope.LaunchedRetainedEffect(query, capabilities.canSearchUsers, onError = { users = emptyList() }) {
            users = emptyList()
            if (query.isBlank() || !capabilities.canSearchUsers) return@LaunchedRetainedEffect
            delay(DEBOUNCE_MS)
            users = source.searchUsers(query.trim().removePrefix("u/")).take(MAX_USERS)
        }

        return SearchState(
            query = query,
            results = results,
            subscriptions = subscriptions,
            isLoading = loading,
            error = error,
            users = users,
            trending = trending,
            recent = recent,
            canSearchPosts = capabilities.canSearchPosts,
            canSearchUsers = capabilities.canSearchUsers,
        ) { event ->
            when (event) {
                is SearchEvent.QueryChanged -> query = event.query
                is SearchEvent.Open -> navigator.goTo(FeedScreen(event.subreddit))
                is SearchEvent.SearchPosts -> {
                    val q = event.query.trim()
                    if (q.isNotEmpty()) {
                        // Saved before leaving: this presenter's scope ends once the results cover the tab.
                        scope.launch(onError = { navigator.goTo(FeedScreen(query = q)) }) {
                            history.add(q)
                            navigator.goTo(FeedScreen(query = q))
                        }
                    }
                }
                is SearchEvent.OpenUser -> navigator.goTo(ProfileScreen(event.username))
                is SearchEvent.RemoveRecent -> scope.launch { history.remove(event.query) }
                SearchEvent.ClearRecent -> scope.launch { history.clear() }
            }
        }
    }

    private companion object {
        const val DEBOUNCE_MS = 300L
        const val MAX_USERS = 8
    }
}
