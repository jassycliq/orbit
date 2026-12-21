package com.jassycliq.orbit.feature.feed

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
import com.jassycliq.orbit.core.model.FeedSort
import com.jassycliq.orbit.core.model.Post
import com.jassycliq.orbit.core.model.TimeRange
import com.jassycliq.orbit.data.auth.AuthRepository
import com.jassycliq.orbit.data.reddit.RedditRepository
import com.jassycliq.orbit.data.settings.AppearanceSettings
import com.jassycliq.orbit.data.settings.SettingsRepository
import com.jassycliq.orbit.feature.composer.screen.ComposerScreen
import com.jassycliq.orbit.feature.feed.screen.FeedScreen
import com.jassycliq.orbit.feature.media.screen.MediaViewerScreen
import com.jassycliq.orbit.feature.media.screen.toViewerItems
import com.jassycliq.orbit.feature.post.screen.PostScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.foundation.NavEvent
import com.slack.circuit.foundation.onNavEvent
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.rememberAnsweringNavigator
import com.slack.circuit.runtime.presenter.Presenter
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@AssistedInject
class FeedPresenter(
    @Assisted private val screen: FeedScreen,
    @Assisted private val navigator: Navigator,
    private val reddit: RedditRepository,
    private val settings: SettingsRepository,
    private val auth: AuthRepository,
) : Presenter<FeedState> {

    @CircuitInject(FeedScreen::class, AppScope::class)
    @AssistedFactory
    fun interface Factory {
        fun create(screen: FeedScreen, navigator: Navigator): FeedPresenter
    }

    @Composable
    override fun present(): FeedState {
        val scope = rememberCoroutineScope()
        val appearance by settings.appearance.collectAsState(AppearanceSettings())
        // Switching accounts reloads from page 1 (subscriptions, votes and hidden posts are per account).
        val accounts by auth.accounts.collectAsState()
        val activeAccount = accounts.active
        var sort by rememberSaveable { mutableStateOf(if (screen.subreddit == null) FeedSort.Best else FeedSort.Hot) }
        var timeRange by rememberSaveable { mutableStateOf<TimeRange?>(null) }
        var reloadKey by remember { mutableIntStateOf(0) }
        var posts by remember { mutableStateOf(emptyList<Post>()) }
        var after by remember { mutableStateOf<String?>(null) }
        var endReached by remember { mutableStateOf(false) }
        var loading by remember { mutableStateOf(true) }
        var refreshing by remember { mutableStateOf(false) }
        var appending by remember { mutableStateOf(false) }
        var error by remember { mutableStateOf<String?>(null) }
        var message by remember { mutableStateOf<String?>(null) }
        var selected by rememberSaveable { mutableStateOf<String?>(null) }
        // Optimistic vote/save edits layered over the loaded pages.
        val overrides = remember { mutableStateMapOf<String, Post>() }
        var posted by remember { mutableStateOf<PostScreen?>(null) }

        LaunchedEffect(sort, timeRange, reloadKey, activeAccount) {
            error = null
            try {
                val page = reddit.feed(screen.subreddit, sort, timeRange, after = null)
                posts = page.items
                after = page.after
                endReached = page.after == null
                overrides.clear()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.message ?: "Couldn't load posts."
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
                    val page = reddit.feed(screen.subreddit, sort, timeRange, after = cursor)
                    val known = posts.mapTo(HashSet()) { it.id }
                    posts = posts + page.items.filter { it.id !in known }
                    after = page.after
                    endReached = page.after == null
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    message = e.message ?: "Couldn't load more posts."
                } finally {
                    appending = false
                }
            }
        }

        fun current(post: Post): Post = overrides[post.id] ?: post

        fun mutate(post: Post, change: (Post) -> Post, call: suspend (Post) -> Unit) {
            val before = current(post)
            val updated = change(before)
            overrides[post.id] = updated
            scope.launch {
                try {
                    call(updated)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    overrides[post.id] = before
                    message = e.message ?: "That didn't go through."
                }
            }
        }

        val composer = rememberAnsweringNavigator<ComposerScreen.Result>(navigator) { result ->
            when (result) {
                is ComposerScreen.Replied -> {
                    val id = result.parentFullname.removePrefix("t3_")
                    posts.firstOrNull { it.id == id }?.let { p ->
                        val now = current(p)
                        overrides[p.id] = now.copy(commentCount = now.commentCount + 1)
                    }
                    message = "Reply posted"
                }
                is ComposerScreen.Submitted -> posted = PostScreen(result.postId, result.subreddit)
                is ComposerScreen.Edited -> Unit
            }
        }

        val visible = posts.map(::current)
        val selectedPost = selected?.let { id -> visible.firstOrNull { it.id == id } }?.let { PostScreen(it.id, it.subreddit) }

        return FeedState(
            title = when (val sub = screen.subreddit) {
                null -> "Home"
                "all", "popular" -> sub.replaceFirstChar { it.uppercase() }
                else -> "r/$sub"
            },
            sort = sort,
            timeRange = timeRange,
            posts = visible,
            isLoading = loading,
            isRefreshing = refreshing,
            isAppending = appending,
            endReached = endReached,
            error = error,
            appearance = appearance,
            selectedPost = selectedPost,
            canGoBack = !screen.isTabRoot,
            message = message,
            posted = posted,
        ) { event ->
            when (event) {
                FeedEvent.Refresh -> {
                    refreshing = true
                    reloadKey++
                }
                FeedEvent.LoadMore -> loadMore()
                is FeedEvent.ChangeSort -> {
                    loading = true
                    posts = emptyList()
                    sort = event.sort
                    timeRange = event.timeRange
                }
                is FeedEvent.OpenPost ->
                    if (event.inline) selected = event.post.id else navigator.goTo(PostScreen(event.post.id, event.post.subreddit))
                FeedEvent.ClosePostPane -> selected = null
                is FeedEvent.OpenMedia -> {
                    val items = event.post.media.toViewerItems()
                    if (items != null) navigator.goTo(MediaViewerScreen(items, event.index, event.post.id))
                }
                is FeedEvent.OpenSubreddit -> navigator.goTo(FeedScreen(event.name))
                is FeedEvent.Vote -> mutate(
                    event.post,
                    change = { it.copy(vote = event.direction, score = it.score + it.vote.scoreDeltaTo(event.direction)) },
                    call = { reddit.vote(it.fullname, event.direction) },
                )
                is FeedEvent.ToggleSave -> mutate(
                    event.post,
                    change = { it.copy(isSaved = !it.isSaved) },
                    call = { reddit.setSaved(it.fullname, it.isSaved) },
                )
                is FeedEvent.Reply -> {
                    val p = event.post
                    val context = listOf(p.title, p.selfText).filter { it.isNotBlank() }.joinToString("\n\n")
                    composer.goTo(ComposerScreen(ComposerScreen.Reply(p.fullname, p.author, context)))
                }
                is FeedEvent.Crosspost -> {
                    val p = event.post
                    composer.goTo(ComposerScreen(ComposerScreen.Crosspost(p.fullname, p.title, p.subreddit, p.author, p.isNsfw)))
                }
                FeedEvent.NewPost -> {
                    val sub = screen.subreddit?.takeIf { it.isNotBlank() && '+' !in it && it !in setOf("all", "popular") }
                    composer.goTo(ComposerScreen(ComposerScreen.NewPost(sub.orEmpty())))
                }
                FeedEvent.OpenPosted -> posted?.let {
                    posted = null
                    navigator.goTo(it)
                }
                FeedEvent.PostedShown -> posted = null
                // The embedded post's "back" closes the pane instead of popping the feed.
                is FeedEvent.PaneNavigation ->
                    if (event.event is NavEvent.Pop) selected = null else navigator.onNavEvent(event.event)
                FeedEvent.MessageShown -> message = null
                FeedEvent.Back -> navigator.pop()
            }
        }
    }
}
