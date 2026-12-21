package com.jassycliq.orbit.feature.profile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.jassycliq.orbit.core.model.ProfileItem
import com.jassycliq.orbit.core.model.ProfileSection
import com.jassycliq.orbit.core.model.ProfileSort
import com.jassycliq.orbit.core.model.TimeRange
import com.jassycliq.orbit.core.model.UserProfile
import com.jassycliq.orbit.data.auth.AuthRepository
import com.jassycliq.orbit.data.reddit.RedditRepository
import com.jassycliq.orbit.data.settings.AppearanceSettings
import com.jassycliq.orbit.data.settings.SettingsRepository
import com.jassycliq.orbit.feature.feed.screen.FeedScreen
import com.jassycliq.orbit.feature.media.screen.MediaViewerScreen
import com.jassycliq.orbit.feature.media.screen.toViewerItems
import com.jassycliq.orbit.feature.post.screen.PostScreen
import com.jassycliq.orbit.feature.profile.screen.ProfileScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.foundation.NavEvent
import com.slack.circuit.foundation.onNavEvent
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@AssistedInject
class ProfilePresenter(
    @Assisted private val screen: ProfileScreen,
    @Assisted private val navigator: Navigator,
    private val reddit: RedditRepository,
    private val auth: AuthRepository,
    private val settings: SettingsRepository,
) : Presenter<ProfileState> {

    @CircuitInject(ProfileScreen::class, AppScope::class)
    @AssistedFactory
    fun interface Factory {
        fun create(screen: ProfileScreen, navigator: Navigator): ProfilePresenter
    }

    @Composable
    override fun present(): ProfileState {
        val scope = rememberCoroutineScope()
        val appearance by settings.appearance.collectAsState(AppearanceSettings())
        val accounts by auth.accounts.collectAsState()
        val activeAccount = accounts.active
        val isSelf = activeAccount?.equals(screen.username, ignoreCase = true) == true
        val sections = ProfileSection.visibleFor(isSelf)

        var requestedSection by rememberSaveable { mutableStateOf(screen.section) }
        // Private lists vanish if you switch away from this account while looking at them.
        val section = requestedSection.takeIf { it in sections } ?: ProfileSection.Overview
        var sort by rememberSaveable { mutableStateOf(ProfileSort.New) }
        var timeRange by rememberSaveable { mutableStateOf<TimeRange?>(null) }
        var reloadKey by remember { mutableIntStateOf(0) }
        var profile by remember { mutableStateOf<UserProfile?>(null) }
        var items by remember { mutableStateOf(emptyList<ProfileItem>()) }
        var after by remember { mutableStateOf<String?>(null) }
        var endReached by remember { mutableStateOf(false) }
        var loading by remember { mutableStateOf(true) }
        var refreshing by remember { mutableStateOf(false) }
        var appending by remember { mutableStateOf(false) }
        var error by remember { mutableStateOf<String?>(null) }
        var message by remember { mutableStateOf<String?>(null) }
        var selected by rememberSaveable { mutableStateOf<String?>(null) }
        // Optimistic vote/save/hide edits layered over the loaded pages, by item id.
        val overrides = remember { mutableStateMapOf<String, ProfileItem>() }
        val removed = remember { mutableStateMapOf<String, Boolean>() }

        LaunchedEffect(screen.username, reloadKey, activeAccount) {
            profile = try {
                reddit.user(screen.username)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
        }

        LaunchedEffect(section, sort, timeRange, reloadKey, activeAccount) {
            error = null
            try {
                val page = reddit.userListing(screen.username, section, sort, timeRange, after = null)
                items = page.items
                after = page.after
                endReached = page.after == null
                overrides.clear()
                removed.clear()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                items = emptyList()
                error = e.message ?: "Couldn't load ${section.label.lowercase()}."
            } finally {
                loading = false
                refreshing = false
            }
        }

        fun loadMore() {
            val cursor = after ?: return
            if (appending || endReached) return
            appending = true
            scope.launch {
                try {
                    val page = reddit.userListing(screen.username, section, sort, timeRange, after = cursor)
                    val known = items.mapTo(HashSet()) { it.fullname }
                    items = items + page.items.filter { it.fullname !in known }
                    after = page.after
                    endReached = page.after == null
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    message = e.message ?: "Couldn't load more."
                } finally {
                    appending = false
                }
            }
        }

        fun current(item: ProfileItem): ProfileItem = overrides[item.fullname] ?: item

        fun mutate(item: ProfileItem, change: (ProfileItem) -> ProfileItem, call: suspend (ProfileItem) -> Unit) {
            val before = current(item)
            val updated = change(before)
            overrides[item.fullname] = updated
            scope.launch {
                try {
                    call(updated)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    overrides[item.fullname] = before
                    removed.remove(item.fullname)
                    message = e.message ?: "That didn't go through."
                }
            }
        }

        val visible = items.filterNot { removed[it.fullname] == true }.map(::current)
        val selectedPost = selected?.let { PostScreen(it) }

        return ProfileState(
            username = screen.username,
            profile = profile,
            isSelf = isSelf,
            sections = sections,
            section = section,
            sort = sort,
            timeRange = timeRange,
            items = visible,
            isLoading = loading,
            isRefreshing = refreshing,
            isAppending = appending,
            endReached = endReached,
            error = error,
            appearance = appearance,
            selectedPost = selectedPost,
            message = message,
        ) { event ->
            when (event) {
                ProfileEvent.Refresh -> {
                    refreshing = true
                    reloadKey++
                }
                ProfileEvent.LoadMore -> loadMore()
                is ProfileEvent.SelectSection -> {
                    if (event.section != section) {
                        loading = true
                        items = emptyList()
                        requestedSection = event.section
                    }
                }
                is ProfileEvent.ChangeSort -> {
                    loading = true
                    items = emptyList()
                    sort = event.sort
                    timeRange = event.timeRange
                }
                is ProfileEvent.OpenPost ->
                    if (event.inline) selected = event.post.id else navigator.goTo(PostScreen(event.post.id, event.post.subreddit))
                is ProfileEvent.OpenComment ->
                    if (event.inline) {
                        selected = event.comment.postId
                    } else {
                        navigator.goTo(PostScreen(event.comment.postId, event.comment.subreddit))
                    }
                ProfileEvent.ClosePostPane -> selected = null
                is ProfileEvent.OpenMedia -> {
                    val viewerItems = event.post.media.toViewerItems()
                    if (viewerItems != null) navigator.goTo(MediaViewerScreen(viewerItems, 0, event.post.id))
                }
                is ProfileEvent.OpenSubreddit -> navigator.goTo(FeedScreen(event.name))
                is ProfileEvent.Vote -> mutate(
                    event.item,
                    change = { it.withVote(event.direction) },
                    call = { reddit.vote(it.fullname, event.direction) },
                )
                is ProfileEvent.ToggleSave -> mutate(
                    event.item,
                    change = { it.withSaved(!it.isSaved) },
                    call = { reddit.setSaved(it.fullname, it.isSaved) },
                )
                is ProfileEvent.ToggleHidden -> {
                    val hide = !(current(event.item) as ProfileItem.PostItem).isHidden
                    // Unhiding from the Hidden list takes the post off that list.
                    if (!hide && section == ProfileSection.Hidden) removed[event.item.fullname] = true
                    mutate(
                        event.item,
                        change = { (it as ProfileItem.PostItem).copy(isHidden = hide) },
                        call = { reddit.setHidden(it.fullname, hide) },
                    )
                }
                // The embedded post's "back" closes the pane instead of popping the profile.
                is ProfileEvent.PaneNavigation ->
                    if (event.event is NavEvent.Pop) selected = null else navigator.onNavEvent(event.event)
                ProfileEvent.MessageShown -> message = null
                ProfileEvent.Back -> navigator.pop()
            }
        }
    }
}
