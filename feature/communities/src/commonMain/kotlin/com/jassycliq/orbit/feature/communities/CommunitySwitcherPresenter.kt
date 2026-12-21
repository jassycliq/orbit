package com.jassycliq.orbit.feature.communities

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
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
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import kotlinx.coroutines.delay

/**
 * The Jump Bar. Typing filters your favorites and subscriptions at once (inline autocomplete), then adds the
 * source's community search after a short pause. Picks go out as `goTo(FeedScreen)`; the host places them.
 */
@AssistedInject
class CommunitySwitcherPresenter(
    @Assisted private val navigator: Navigator,
    private val source: ContentRepository,
    private val prefs: CommunityPrefsRepository,
    private val scopes: PresenterScopes,
) : Presenter<CommunitySwitcherState> {

    @CircuitInject(CommunitySwitcherScreen::class, AppScope::class)
    @AssistedFactory
    fun interface Factory {
        fun create(navigator: Navigator): CommunitySwitcherPresenter
    }

    @Composable
    override fun present(): CommunitySwitcherState {
        val favoriteNames by prefs.favorites.collectAsState(emptyList())
        var query by rememberSaveable { mutableStateOf("") }
        var subscriptions by remember { mutableStateOf(emptyList<Subreddit>()) }
        var results by remember { mutableStateOf(emptyList<Subreddit>()) }
        var searching by remember { mutableStateOf(false) }
        // Suggestions are a convenience: a failed lookup just leaves them out.
        val scope = scopes.rememberScope { searching = false }

        scope.LaunchedEffect(Unit) { subscriptions = source.subscriptions() }
        scope.LaunchedEffect(query) {
            results = emptyList()
            val q = FeedTarget.normalize(query)
            if (q == null) {
                searching = false
                return@LaunchedEffect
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
