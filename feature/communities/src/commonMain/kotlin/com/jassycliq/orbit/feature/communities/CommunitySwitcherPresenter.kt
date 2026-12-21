package com.jassycliq.orbit.feature.communities

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.jassycliq.orbit.core.coroutines.PresenterScopes
import com.jassycliq.orbit.core.model.CommunityList
import com.jassycliq.orbit.core.model.FeedTarget
import com.jassycliq.orbit.core.model.Subreddit
import com.jassycliq.orbit.data.settings.CommunityPrefsRepository
import com.jassycliq.orbit.data.source.ContentRepository
import com.jassycliq.orbit.feature.communities.screen.CommunitySwitcherScreen
import com.jassycliq.orbit.feature.feed.screen.FeedScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.retained.collectAsRetainedState
import com.slack.circuit.retained.rememberRetained
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.delay

/**
 * The Jump Bar. Typing filters your favorites and subscriptions at once (inline autocomplete), then adds the
 * source's community search after a short pause. Picks go out as `goTo(FeedScreen)`; the host places them.
 */
@CircuitInject(CommunitySwitcherScreen::class, AppScope::class)
@Inject
class CommunitySwitcherPresenter(
    private val navigator: Navigator,
    private val source: ContentRepository,
    private val prefs: CommunityPrefsRepository,
    private val scopes: PresenterScopes,
) : Presenter<CommunitySwitcherState> {
    @Composable
    override fun present(): CommunitySwitcherState {
        val favoriteNames by prefs.favorites.collectAsRetainedState(emptyList())
        var query by rememberSaveable { mutableStateOf("") }
        var subscriptions by rememberRetained { mutableStateOf(emptyList<Subreddit>()) }
        var results by rememberRetained { mutableStateOf(emptyList<Subreddit>()) }
        var searching by remember { mutableStateOf(false) } // presenter-state-ok: in flight, cancelled with the screen
        // Suggestions are a convenience: a failed lookup just leaves them out.
        val scope = scopes.rememberScope { searching = false }

        scope.LaunchedRetainedEffect(Unit) { subscriptions = source.subscriptions() }
        scope.LaunchedRetainedEffect(query) {
            results = emptyList()
            val q = FeedTarget.normalize(query)
            if (q == null) {
                searching = false
                return@LaunchedRetainedEffect
            }
            searching = true
            delay(SEARCH_DEBOUNCE_MS)
            results = source.searchCommunities(q)
            searching = false
        }

        val known = subscriptions.associateBy { it.name.lowercase() }
        val favorites = favoriteNames.map { known[it.lowercase()] ?: Subreddit(it, "", 0, null, false, "") }
        val quick = if (query.isBlank()) {
            favorites
        } else {
            val favoriteKeys = favoriteNames.mapTo(HashSet()) { it.lowercase() }
            CommunityList.filter(favorites + subscriptions.filterNot { it.name.lowercase() in favoriteKeys }, query)
        }
        val listed = quick.mapTo(HashSet()) { it.name.lowercase() }

        return CommunitySwitcherState(
            query = query,
            quick = quick,
            favoriteNames = favoriteNames.mapTo(HashSet()) { it.lowercase() },
            results = results.filterNot { it.name.lowercase() in listed },
            isSearching = searching,
        ) { event ->
            when (event) {
                is CommunitySwitcherEvent.QueryChanged -> query = event.query
                is CommunitySwitcherEvent.Open -> navigator.goTo(FeedScreen(event.feed))
                CommunitySwitcherEvent.Go -> FeedTarget.normalize(query)?.let { navigator.goTo(FeedScreen(it)) }
                CommunitySwitcherEvent.Close -> navigator.pop()
            }
        }
    }

    private companion object {
        const val SEARCH_DEBOUNCE_MS = 300L
    }
}
