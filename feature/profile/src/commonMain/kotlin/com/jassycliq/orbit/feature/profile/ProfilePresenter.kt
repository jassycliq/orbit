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
import com.jassycliq.orbit.core.model.Friend
import com.jassycliq.orbit.core.model.Page
import com.jassycliq.orbit.core.model.ProfileItem
import com.jassycliq.orbit.core.model.ProfileSection
import com.jassycliq.orbit.core.model.ProfileSort
import com.jassycliq.orbit.core.model.ReadHistory
import com.jassycliq.orbit.core.model.SavedCategories
import com.jassycliq.orbit.core.model.TimeRange
import com.jassycliq.orbit.core.model.UserProfile
import com.jassycliq.orbit.data.auth.AuthRepository
import com.jassycliq.orbit.data.reddit.InboxRepository
import com.jassycliq.orbit.data.reddit.RedditRepository
import com.jassycliq.orbit.data.settings.AppearanceSettings
import com.jassycliq.orbit.data.settings.ReadHistoryRepository
import com.jassycliq.orbit.data.settings.SavedCategoryRepository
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@AssistedInject
class ProfilePresenter(
    @Assisted private val screen: ProfileScreen,
    @Assisted private val navigator: Navigator,
    private val reddit: RedditRepository,
    private val auth: AuthRepository,
    private val settings: SettingsRepository,
    private val inbox: InboxRepository,
    private val readHistory: ReadHistoryRepository,
    private val savedCategories: SavedCategoryRepository,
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
        val categories by savedCategories.categories.collectAsState(emptyList())
        val categoryOf by savedCategories.assignments.collectAsState(emptyMap())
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
        // Set when the pane shows a comment's thread (Apollo's isolated context view) instead of the whole post.
        var selectedComment by rememberSaveable { mutableStateOf<String?>(null) }
        var friends by remember { mutableStateOf(emptyList<Friend>()) }
        var categoryFilter by rememberSaveable { mutableStateOf<String?>(null) }
        var savedPrompt by remember { mutableStateOf<String?>(null) }
        var dialog by remember { mutableStateOf<ProfileDialog?>(null) }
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

        // One page of the current section. Recently Read pages through the on-device history (the cursor is an
        // offset); every other item section is a Reddit user listing.
        suspend fun fetch(cursor: String?): Page<ProfileItem> = when (section) {
            ProfileSection.RecentlyRead -> {
                val (ids, next) = ReadHistory.page(readHistory.readPostIds.first(), cursor, RECENTLY_READ_PAGE)
                Page(reddit.postsByIds(ids).map { ProfileItem.PostItem(it) }, next)
            }
            else -> reddit.userListing(screen.username, section, sort, timeRange, after = cursor)
        }

        LaunchedEffect(section, sort, timeRange, reloadKey, activeAccount) {
            error = null
            try {
                if (section == ProfileSection.Friends) {
                    friends = reddit.friends()
                    items = emptyList()
                    after = null
                    endReached = true
                    return@LaunchedEffect
                }
                val page = fetch(cursor = null)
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
                    val page = fetch(cursor)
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

        fun launchAction(failure: String, block: suspend () -> Unit) {
            scope.launch {
                try {
                    block()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    message = e.message ?: failure
                }
            }
        }

        /** Optimistically flips a relationship on the header's profile, reverting if Reddit refuses. */
        fun relationship(change: (UserProfile) -> UserProfile, success: String, call: suspend (UserProfile) -> Unit) {
            val before = profile ?: return
            val updated = change(before)
            profile = updated
            scope.launch {
                try {
                    call(updated)
                    message = success
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    profile = before
                    message = e.message ?: "That didn't go through."
                }
            }
        }

        val filter = categoryFilter?.takeIf { section == ProfileSection.Saved && categories.any { c -> c.equals(it, ignoreCase = true) } }
        val loadedVisible = items.filterNot { removed[it.fullname] == true }.map(::current)
        val visible = SavedCategories.filter(loadedVisible, categoryOf, filter) { it.fullname }

        // A category filter can leave few rows on screen, so keep paging until it fills up or the list ends.
        LaunchedEffect(filter, visible.size, items.size, endReached, appending) {
            if (filter != null && !loading && !endReached && !appending && visible.size < FILTER_MIN_ROWS) loadMore()
        }
        val selectedPost = selected?.let { PostScreen(it, commentId = selectedComment) }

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
            isSignedIn = activeAccount != null,
            friends = friends,
            categories = categories,
            categoryOf = categoryOf,
            categoryFilter = filter,
            savedPrompt = savedPrompt,
            dialog = dialog,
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
                    if (event.inline) {
                        selected = event.post.id
                        selectedComment = null
                    } else {
                        navigator.goTo(PostScreen(event.post.id, event.post.subreddit))
                    }
                // A profile comment opens its own thread (with parents), not the top of the post.
                is ProfileEvent.OpenComment -> {
                    val c = event.comment
                    if (event.inline) {
                        selected = c.postId
                        selectedComment = c.id
                    } else {
                        navigator.goTo(PostScreen(c.postId, c.subreddit, commentId = c.id))
                    }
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
                is ProfileEvent.ToggleSave -> {
                    val save = !current(event.item).isSaved
                    mutate(
                        event.item,
                        change = { it.withSaved(save) },
                        call = {
                            reddit.setSaved(it.fullname, save)
                            if (save) savedPrompt = it.fullname else savedCategories.assign(it.fullname, null)
                        },
                    )
                }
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
                ProfileEvent.ToggleFollow -> relationship(
                    change = { it.copy(isFollowing = !it.isFollowing) },
                    success = if (profile?.isFollowing == true) "Unfollowed u/${screen.username}" else "Following u/${screen.username}!",
                    call = { reddit.setFollowing(screen.username, it.isFollowing) },
                )
                ProfileEvent.ToggleFriend -> relationship(
                    change = { it.copy(isFriend = !it.isFriend) },
                    success = if (profile?.isFriend == true) "Removed friend" else "Added friend!",
                    call = { reddit.setFriend(screen.username, it.isFriend) },
                )
                ProfileEvent.ToggleBlock ->
                    if (profile?.isBlocked == true) {
                        relationship(
                            change = { it.copy(isBlocked = false) },
                            success = "Unblocked u/${screen.username}",
                            call = { reddit.setBlocked(screen.username, false) },
                        )
                    } else {
                        dialog = ProfileDialog.ConfirmBlock
                    }
                ProfileEvent.ConfirmBlock -> {
                    dialog = null
                    relationship(
                        change = { it.copy(isBlocked = true, isFriend = false) },
                        success = "Blocked u/${screen.username}",
                        call = { reddit.setBlocked(screen.username, true) },
                    )
                }
                ProfileEvent.ComposeMessage -> dialog = ProfileDialog.Message()
                is ProfileEvent.SendMessage -> {
                    dialog = ProfileDialog.Message(sending = true)
                    scope.launch {
                        try {
                            inbox.sendMessage(screen.username, event.subject.trim(), event.text)
                            dialog = null
                            message = "Message sent!"
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            dialog = ProfileDialog.Message(sending = false)
                            message = e.message ?: "Couldn't send that message."
                        }
                    }
                }
                ProfileEvent.DismissDialog -> if ((dialog as? ProfileDialog.Message)?.sending != true) dialog = null
                is ProfileEvent.OpenUser -> navigator.goTo(ProfileScreen(event.username))
                is ProfileEvent.RemoveFriend -> {
                    val before = friends
                    friends = friends.filterNot { it.name == event.username }
                    scope.launch {
                        try {
                            reddit.setFriend(event.username, false)
                            message = "Removed u/${event.username}"
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            friends = before
                            message = e.message ?: "Couldn't remove that friend."
                        }
                    }
                }
                is ProfileEvent.PickCategory -> dialog = ProfileDialog.CategoryPicker(event.fullname)
                is ProfileEvent.AssignCategory -> {
                    dialog = null
                    launchAction("Couldn't set that category.") { savedCategories.assign(event.fullname, event.category) }
                }
                is ProfileEvent.DeleteCategory -> {
                    if (categoryFilter.equals(event.category, ignoreCase = true)) categoryFilter = null
                    launchAction("Couldn't delete that category.") { savedCategories.delete(event.category) }
                }
                is ProfileEvent.FilterCategory -> categoryFilter = event.category
                ProfileEvent.SavedPromptShown -> savedPrompt = null
                is ProfileEvent.ShowMessage -> message = event.text
                ProfileEvent.MessageShown -> message = null
                ProfileEvent.Back -> navigator.pop()
            }
        }
    }

    private companion object {
        const val RECENTLY_READ_PAGE = 25
        const val FILTER_MIN_ROWS = 15
    }
}
