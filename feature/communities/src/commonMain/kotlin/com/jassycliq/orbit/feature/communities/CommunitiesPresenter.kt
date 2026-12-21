package com.jassycliq.orbit.feature.communities

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.jassycliq.orbit.core.coroutines.PresenterScopes
import com.jassycliq.orbit.core.designsystem.userMessage
import com.jassycliq.orbit.core.model.CommunityList
import com.jassycliq.orbit.core.model.FeedTarget
import com.jassycliq.orbit.core.model.Multireddit
import com.jassycliq.orbit.core.model.SourceKind
import com.jassycliq.orbit.core.model.Subreddit
import com.jassycliq.orbit.core.model.missingApiKeyService
import com.jassycliq.orbit.data.auth.AccountDirectory
import com.jassycliq.orbit.data.auth.AuthRepository
import com.jassycliq.orbit.data.settings.CommunityPrefsRepository
import com.jassycliq.orbit.data.settings.DefaultFeed
import com.jassycliq.orbit.data.settings.SettingsRepository
import com.jassycliq.orbit.data.source.ContentRepository
import com.jassycliq.orbit.feature.account.screen.AddAccountScreen
import com.jassycliq.orbit.feature.communities.resources.Res
import com.jassycliq.orbit.feature.communities.resources.communities_default_set
import com.jassycliq.orbit.feature.communities.resources.communities_load_failed
import com.jassycliq.orbit.feature.communities.resources.communities_multireddit_deleted
import com.jassycliq.orbit.feature.communities.resources.communities_unsubscribed
import com.jassycliq.orbit.feature.communities.resources.community_name
import com.jassycliq.orbit.feature.communities.screen.CommunitiesScreen
import com.jassycliq.orbit.feature.communities.screen.CommunityInfoScreen
import com.jassycliq.orbit.feature.feed.screen.FeedScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.retained.collectAsRetainedState
import com.slack.circuit.retained.rememberRetained
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import org.jetbrains.compose.resources.getString

@CircuitInject(CommunitiesScreen::class, AppScope::class)
@Inject
class CommunitiesPresenter(
    private val navigator: Navigator,
    private val source: ContentRepository,
    private val prefs: CommunityPrefsRepository,
    private val settings: SettingsRepository,
    private val auth: AuthRepository,
    private val directory: AccountDirectory,
    private val scopes: PresenterScopes,
) : Presenter<CommunitiesState> {
    @Composable
    override fun present(): CommunitiesState {
        val capabilities by source.capabilities.collectAsState()
        val status by source.status.collectAsState()
        val accounts by auth.accounts.collectAsState()
        val allAccounts by directory.accounts.collectAsState()
        // Adding keys in Settings › API keys reloads the list.
        val credentials by settings.credentials.collectAsRetainedState(null)
        val favoriteNames by prefs.favorites.collectAsRetainedState(emptyList())
        val defaultFeed by prefs.defaultFeed.collectAsRetainedState(DefaultFeed())
        var query by rememberSaveable { mutableStateOf("") }
        var editing by rememberSaveable { mutableStateOf(false) }
        var subscriptions by rememberRetained { mutableStateOf(emptyList<Subreddit>()) }
        var multireddits by rememberRetained { mutableStateOf(emptyList<Multireddit>()) }
        var moderated by rememberRetained { mutableStateOf(emptyList<Subreddit>()) }
        var loading by rememberRetained { mutableStateOf(true) }
        var error by rememberRetained { mutableStateOf<String?>(null) }
        var message by rememberRetained { mutableStateOf<String?>(null) }
        var reloadKey by rememberRetained { mutableIntStateOf(0) }
        val scope = scopes.rememberScope { message = it.userMessage() }
        val signedIn = accounts.active != null

        scope.LaunchedRetainedEffect(
            accounts.active,
            credentials,
            reloadKey,
            onError = {
                // A missing key is the feed's to explain; here it just leaves the list short.
                error = if (it.missingApiKeyService() != null) null else it.userMessage(Res.string.communities_load_failed)
                loading = false
            },
        ) {
            error = null
            subscriptions = source.subscriptions()
            multireddits = if (signedIn && capabilities.hasMultireddits) source.multireddits() else emptyList()
            loading = false
        }
        // The Moderator section is extra: if it can't load, the rest of the list still shows.
        scope.LaunchedRetainedEffect(accounts.active, credentials, reloadKey, capabilities.hasModeratedCommunities, onError = { moderated = emptyList() }) {
            moderated = if (signedIn && capabilities.hasModeratedCommunities) source.moderatedCommunities() else emptyList()
        }

        val filtered = CommunityList.filter(subscriptions, query)
        val known = subscriptions.associateBy { it.name.lowercase() }
        val favorites = favoriteNames
            .map { known[it.lowercase()] ?: Subreddit(it, "", 0, null, false, "") }
            .let { CommunityList.filter(it, query) }
        val shownMultis = if (query.isBlank()) multireddits else multireddits.filter { it.name.contains(query.trim(), ignoreCase = true) }

        return CommunitiesState(
            isReddit = status.kind == SourceKind.Reddit,
            query = query,
            accounts = allAccounts,
            favorites = favorites,
            favoriteNames = favoriteNames.mapTo(HashSet()) { it.lowercase() },
            multireddits = shownMultis,
            moderated = CommunityList.filter(moderated, query),
            sections = CommunityList.sections(filtered),
            isLoading = loading,
            error = error,
            signedIn = signedIn,
            editing = editing,
            defaultFeed = defaultFeed,
            capabilities = capabilities,
            message = message,
        ) { event ->
            when (event) {
                is CommunitiesEvent.QueryChanged -> query = event.query
                // The default feed is the tab's root already: go to it instead of opening a second one.
                is CommunitiesEvent.Open ->
                    navigator.goTo(if (event.feed == defaultFeed.community) FeedScreen(isDefaultFeed = true) else FeedScreen(event.feed, event.title))
                CommunitiesEvent.GoToQuery -> FeedTarget.normalize(query)?.let { navigator.goTo(FeedScreen(it)) }
                is CommunitiesEvent.OpenAbout -> navigator.goTo(CommunityInfoScreen(event.name))
                is CommunitiesEvent.SetFavorite -> scope.launch { prefs.setFavorite(event.name, event.favorite) }
                is CommunitiesEvent.MoveFavorite -> scope.launch { prefs.moveFavorite(event.from, event.to) }
                is CommunitiesEvent.Unsubscribe -> {
                    // Optimistic: the row leaves now and comes back if the source refuses.
                    val before = subscriptions
                    subscriptions = subscriptions.filterNot { it.name.equals(event.community.name, ignoreCase = true) }
                    scope.launch(
                        onError = {
                            subscriptions = before
                            message = it.userMessage()
                        },
                    ) {
                        source.setSubscribed(event.community.name, subscribed = false)
                        message = getString(Res.string.communities_unsubscribed, getString(Res.string.community_name, event.community.name))
                    }
                }
                is CommunitiesEvent.DeleteMultireddit -> {
                    val before = multireddits
                    multireddits = multireddits - event.multireddit
                    scope.launch(
                        onError = {
                            multireddits = before
                            message = it.userMessage()
                        },
                    ) {
                        source.deleteMultireddit(event.multireddit)
                        message = getString(Res.string.communities_multireddit_deleted, event.multireddit.name)
                    }
                }
                is CommunitiesEvent.SetDefault -> scope.launch {
                    prefs.setDefaultFeed(event.feed)
                    message = getString(Res.string.communities_default_set, event.label)
                }
                is CommunitiesEvent.ChangeAccount -> scope.launch { directory.apply(event.change) }
                CommunitiesEvent.AddAccount -> navigator.goTo(AddAccountScreen)
                CommunitiesEvent.ToggleEditing -> editing = !editing
                CommunitiesEvent.Refresh -> {
                    loading = true
                    reloadKey++
                }
                CommunitiesEvent.MessageShown -> message = null
            }
        }
    }
}
