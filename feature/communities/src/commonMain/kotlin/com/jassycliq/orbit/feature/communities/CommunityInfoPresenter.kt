package com.jassycliq.orbit.feature.communities

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.jassycliq.orbit.core.coroutines.PresenterScopes
import com.jassycliq.orbit.core.designsystem.userMessage
import com.jassycliq.orbit.core.model.CommunityInfo
import com.jassycliq.orbit.core.model.CommunityList
import com.jassycliq.orbit.core.model.CommunityRule
import com.jassycliq.orbit.core.model.LinkTarget
import com.jassycliq.orbit.data.auth.AuthRepository
import com.jassycliq.orbit.data.settings.CommunityPrefsRepository
import com.jassycliq.orbit.data.source.ContentRepository
import com.jassycliq.orbit.feature.communities.resources.Res
import com.jassycliq.orbit.feature.communities.resources.communities_subscribed
import com.jassycliq.orbit.feature.communities.resources.communities_unsubscribed
import com.jassycliq.orbit.feature.communities.resources.community_load_failed
import com.jassycliq.orbit.feature.communities.resources.community_name
import com.jassycliq.orbit.feature.communities.screen.CommunityInfoScreen
import com.jassycliq.orbit.feature.communities.screen.CommunityInfoScreen.Section
import com.jassycliq.orbit.feature.feed.screen.FeedScreen
import com.jassycliq.orbit.feature.post.screen.PostScreen
import com.jassycliq.orbit.feature.profile.screen.ProfileScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.retained.collectAsRetainedState
import com.slack.circuit.retained.rememberRetained
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import org.jetbrains.compose.resources.getString

/** A community's Sidebar screen: about (with Subscribe/Favorite), rules and moderators, each loaded on its own. */
@CircuitInject(CommunityInfoScreen::class, AppScope::class)
@Inject
class CommunityInfoPresenter(
    private val screen: CommunityInfoScreen,
    private val navigator: Navigator,
    private val source: ContentRepository,
    private val prefs: CommunityPrefsRepository,
    private val auth: AuthRepository,
    private val scopes: PresenterScopes,
) : Presenter<CommunityInfoState> {
    @Composable
    override fun present(): CommunityInfoState {
        val capabilities by source.capabilities.collectAsState()
        val accounts by auth.accounts.collectAsState()
        val favorites by prefs.favorites.collectAsRetainedState(emptyList())
        val sections = buildList {
            add(Section.About)
            if (capabilities.hasCommunityRules) add(Section.Rules)
            if (capabilities.hasModerators) add(Section.Moderators)
        }
        var section by rememberSaveable { mutableStateOf(screen.section) }
        var info by rememberRetained { mutableStateOf<CommunityInfo?>(null) }
        var rules by rememberRetained { mutableStateOf<List<CommunityRule>?>(null) }
        var moderators by rememberRetained { mutableStateOf<List<String>?>(null) }
        var loading by rememberRetained { mutableStateOf(true) }
        var error by rememberRetained { mutableStateOf<String?>(null) }
        var subscribing by remember { mutableStateOf(false) } // presenter-state-ok: in flight, cancelled with the screen
        var externalUrl by rememberRetained { mutableStateOf<String?>(null) }
        var message by rememberRetained { mutableStateOf<String?>(null) }
        var reloadKey by rememberRetained { mutableIntStateOf(0) }
        val scope = scopes.rememberScope { message = it.userMessage() }

        scope.LaunchedRetainedEffect(
            accounts.active,
            reloadKey,
            onError = {
                error = it.userMessage(Res.string.community_load_failed)
                loading = false
            },
        ) {
            error = null
            info = source.community(screen.name)
            loading = false
        }
        // Rules and moderators are extras: if one fails the tab just says there's nothing listed.
        scope.LaunchedRetainedEffect(capabilities.hasCommunityRules, reloadKey, onError = { rules = emptyList() }) {
            if (capabilities.hasCommunityRules) rules = source.communityRules(screen.name)
        }
        scope.LaunchedRetainedEffect(capabilities.hasModerators, reloadKey, onError = { moderators = emptyList() }) {
            if (capabilities.hasModerators) moderators = source.communityModerators(screen.name)
        }

        return CommunityInfoState(
            name = info?.community?.name ?: screen.name,
            info = info,
            sections = sections,
            section = section.takeIf { it in sections } ?: Section.About,
            rules = rules,
            moderators = moderators,
            isLoading = loading,
            error = error,
            isFavorite = CommunityList.isFavorite(favorites, screen.name),
            subscribing = subscribing,
            signedIn = accounts.active != null,
            capabilities = capabilities,
            webUrl = source.communityWebUrl(screen.name),
            externalUrl = externalUrl,
            message = message,
        ) { event ->
            when (event) {
                is CommunityInfoEvent.SelectSection -> section = event.section
                CommunityInfoEvent.ToggleSubscribe -> info?.let { current ->
                    val subscribe = !current.isSubscribed
                    subscribing = true
                    scope.launch(
                        onError = {
                            subscribing = false
                            message = it.userMessage()
                        },
                    ) {
                        source.setSubscribed(screen.name, subscribe)
                        info = current.copy(isSubscribed = subscribe)
                        subscribing = false
                        val label = getString(Res.string.community_name, screen.name)
                        message = getString(if (subscribe) Res.string.communities_subscribed else Res.string.communities_unsubscribed, label)
                    }
                }
                CommunityInfoEvent.ToggleFavorite -> scope.launch {
                    prefs.setFavorite(screen.name, !CommunityList.isFavorite(favorites, screen.name))
                }
                CommunityInfoEvent.OpenFeed -> navigator.goTo(FeedScreen(screen.name))
                is CommunityInfoEvent.OpenUser -> navigator.goTo(ProfileScreen(event.name))
                is CommunityInfoEvent.OpenLink -> when (val target = source.route(event.url)) {
                    is LinkTarget.Subreddit -> navigator.goTo(FeedScreen(target.name))
                    is LinkTarget.User -> navigator.goTo(ProfileScreen(target.name))
                    is LinkTarget.Post -> navigator.goTo(PostScreen(target.postId, commentId = target.commentId))
                    else -> externalUrl = event.url
                }
                CommunityInfoEvent.ExternalLinkOpened -> externalUrl = null
                CommunityInfoEvent.Retry -> {
                    loading = true
                    reloadKey++
                }
                CommunityInfoEvent.MessageShown -> message = null
                CommunityInfoEvent.Back -> navigator.pop()
            }
        }
    }
}
