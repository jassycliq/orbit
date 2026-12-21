package com.jassycliq.orbit.feature.post

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.jassycliq.orbit.core.model.AuthState
import com.jassycliq.orbit.core.model.CommentNode
import com.jassycliq.orbit.core.model.CommentSort
import com.jassycliq.orbit.core.model.CommentTree
import com.jassycliq.orbit.core.model.LinkRouter
import com.jassycliq.orbit.core.model.LinkTarget
import com.jassycliq.orbit.core.model.Post
import com.jassycliq.orbit.core.model.VoteDirection
import com.jassycliq.orbit.data.auth.AuthRepository
import com.jassycliq.orbit.data.reddit.RedditRepository
import com.jassycliq.orbit.data.settings.ReadHistoryRepository
import com.jassycliq.orbit.feature.composer.screen.ComposerScreen
import com.jassycliq.orbit.feature.feed.screen.FeedScreen
import com.jassycliq.orbit.feature.media.screen.MediaItem
import com.jassycliq.orbit.feature.media.screen.MediaViewerScreen
import com.jassycliq.orbit.feature.media.screen.toViewerItems
import com.jassycliq.orbit.feature.post.screen.PostScreen
import com.jassycliq.orbit.feature.profile.screen.ProfileScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.retained.rememberRetained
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
class PostPresenter(
    @Assisted private val screen: PostScreen,
    @Assisted private val navigator: Navigator,
    private val reddit: RedditRepository,
    private val auth: AuthRepository,
    private val readHistory: ReadHistoryRepository,
) : Presenter<PostState> {

    @CircuitInject(PostScreen::class, AppScope::class)
    @AssistedFactory
    fun interface Factory {
        fun create(screen: PostScreen, navigator: Navigator): PostPresenter
    }

    @Composable
    override fun present(): PostState {
        val scope = rememberCoroutineScope()
        var sort by rememberSaveable { mutableStateOf(CommentSort.Confidence) }
        // Retained so returning from the composer or media viewer keeps the thread (and the reply we
        // just inserted) instead of refetching it.
        var reloadKey by rememberRetained { mutableIntStateOf(0) }
        var loadedKey by rememberRetained { mutableStateOf<Pair<CommentSort, Int>?>(null) }
        var post by rememberRetained { mutableStateOf<Post?>(null) }
        var tree by rememberRetained { mutableStateOf(emptyList<CommentNode>()) }
        var collapsed by rememberSaveable { mutableStateOf(emptySet<String>()) }
        var loading by rememberRetained { mutableStateOf(true) }
        var refreshing by remember { mutableStateOf(false) }
        var loadingMore by remember { mutableStateOf(emptySet<String>()) }
        var error by remember { mutableStateOf<String?>(null) }
        var message by remember { mutableStateOf<String?>(null) }
        var externalUrl by remember { mutableStateOf<String?>(null) }
        val authState by auth.authState.collectAsState()
        val username = (authState as? AuthState.SignedIn)?.username

        // Opening a post's comments counts as reading it (feeds Recently Read and, later, read dimming).
        LaunchedEffect(screen.postId) {
            runCatching { readHistory.markRead(screen.postId) }
        }

        LaunchedEffect(sort, reloadKey) {
            val key = sort to reloadKey
            if (loadedKey == key) return@LaunchedEffect
            try {
                val result = reddit.postWithComments(screen.postId, sort)
                post = result.post
                tree = result.comments
                loadedKey = key
                error = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.message ?: "Couldn't load comments."
            } finally {
                loading = false
                refreshing = false
            }
        }

        val composer = rememberAnsweringNavigator<ComposerScreen.Result>(navigator) { result ->
            when (result) {
                is ComposerScreen.Replied -> {
                    val parentId = result.parentFullname.takeIf { it.startsWith("t1_") }?.removePrefix("t1_")
                    val reply = CommentNode.Comment(
                        id = result.commentId,
                        depth = 0,
                        author = result.author,
                        body = result.body,
                        score = 1,
                        createdUtcSeconds = result.createdUtcSeconds,
                        isSubmitter = post?.author.equals(result.author, ignoreCase = true),
                        isStickied = false,
                        vote = VoteDirection.Up,
                        isSaved = false,
                        flair = null,
                        replies = emptyList(),
                    )
                    tree = CommentTree.insertReply(tree, parentId, reply)
                    if (parentId != null) collapsed = collapsed - parentId
                    post = post?.let { it.copy(commentCount = it.commentCount + 1) }
                    message = "Reply posted"
                }
                is ComposerScreen.Edited ->
                    if (result.fullname.startsWith("t3_")) {
                        post = post?.copy(selfText = result.body)
                    } else {
                        tree = CommentTree.update(tree, result.fullname.removePrefix("t1_")) { it.copy(body = result.body) }
                    }
                // A crosspost from this post's menu: open the new post.
                is ComposerScreen.Submitted -> navigator.goTo(PostScreen(result.postId, result.subreddit))
            }
        }

        fun guarded(rollback: () -> Unit, block: suspend () -> Unit) {
            scope.launch {
                try {
                    block()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    rollback()
                    message = e.message ?: "That didn't go through."
                }
            }
        }

        val rows = remember(tree, collapsed) { CommentTree.flatten(tree, collapsed) }

        return PostState(post, rows, sort, loading, refreshing, loadingMore, error, message, username, externalUrl) { event ->
            when (event) {
                PostEvent.Refresh -> {
                    refreshing = true
                    reloadKey++
                }
                is PostEvent.ChangeSort -> {
                    loading = true
                    sort = event.sort
                }
                is PostEvent.ToggleCollapse ->
                    collapsed = if (event.commentId in collapsed) collapsed - event.commentId else collapsed + event.commentId
                is PostEvent.CollapseToTop -> collapsed = collapsed + event.topLevelId
                is PostEvent.LoadMore -> {
                    val more = event.more
                    loadingMore = loadingMore + more.id
                    scope.launch {
                        try {
                            val loaded = reddit.moreComments(screen.postId, more, sort)
                            tree = CommentTree.replaceMore(tree, more.id, loaded)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            message = e.message ?: "Couldn't load more comments."
                        } finally {
                            loadingMore = loadingMore - more.id
                        }
                    }
                }
                is PostEvent.VotePost -> post?.let { before ->
                    post = before.copy(vote = event.direction, score = before.score + before.vote.scoreDeltaTo(event.direction))
                    guarded({ post = before }) { reddit.vote(before.fullname, event.direction) }
                }
                PostEvent.ToggleSavePost -> post?.let { before ->
                    post = before.copy(isSaved = !before.isSaved)
                    guarded({ post = before }) { reddit.setSaved(before.fullname, !before.isSaved) }
                }
                is PostEvent.VoteComment -> {
                    val before = tree
                    val c = event.comment
                    tree = CommentTree.update(tree, c.id) {
                        it.copy(vote = event.direction, score = it.score + it.vote.scoreDeltaTo(event.direction))
                    }
                    guarded({ tree = before }) { reddit.vote(c.fullname, event.direction) }
                }
                is PostEvent.ToggleSaveComment -> {
                    val before = tree
                    val c = event.comment
                    tree = CommentTree.update(tree, c.id) { it.copy(isSaved = !it.isSaved) }
                    guarded({ tree = before }) { reddit.setSaved(c.fullname, !c.isSaved) }
                }
                is PostEvent.Reply -> {
                    val target = event.comment
                    val p = post
                    when {
                        username == null -> message = "Sign in to reply."
                        target != null -> composer.goTo(ComposerScreen(ComposerScreen.Reply(target.fullname, target.author, target.body)))
                        p != null -> composer.goTo(
                            ComposerScreen(ComposerScreen.Reply(p.fullname, p.author, listOf(p.title, p.selfText).filter { it.isNotBlank() }.joinToString("\n\n"))),
                        )
                    }
                }
                is PostEvent.EditComment -> composer.goTo(ComposerScreen(ComposerScreen.Edit(event.comment.fullname, event.comment.body)))
                is PostEvent.DeleteComment -> {
                    val before = tree
                    tree = CommentTree.delete(tree, event.comment.id)
                    post = post?.let { it.copy(commentCount = (it.commentCount - 1).coerceAtLeast(0)) }
                    guarded({ tree = before; post = post?.let { it.copy(commentCount = it.commentCount + 1) } }) {
                        reddit.delete(event.comment.fullname)
                        message = "Comment deleted"
                    }
                }
                PostEvent.EditPost -> post?.let { composer.goTo(ComposerScreen(ComposerScreen.Edit(it.fullname, it.selfText))) }
                PostEvent.Crosspost -> post?.let {
                    composer.goTo(ComposerScreen(ComposerScreen.Crosspost(it.fullname, it.title, it.subreddit, it.author, it.isNsfw)))
                }
                PostEvent.DeletePost -> post?.let { p ->
                    guarded({}) {
                        reddit.delete(p.fullname)
                        navigator.pop()
                    }
                }
                is PostEvent.OpenLink -> when (val target = LinkRouter.route(event.url)) {
                    is LinkTarget.Subreddit -> navigator.goTo(FeedScreen(target.name))
                    is LinkTarget.Post -> navigator.goTo(PostScreen(target.postId))
                    is LinkTarget.Image -> navigator.goTo(MediaViewerScreen(listOf(MediaItem(target.url, isVideo = false, width = 0, height = 0))))
                    is LinkTarget.User -> externalUrl = "https://www.reddit.com/user/${target.name}"
                    is LinkTarget.External -> externalUrl = target.url
                }
                PostEvent.ExternalLinkOpened -> externalUrl = null
                is PostEvent.OpenMedia -> post?.let { p ->
                    p.media.toViewerItems()?.let { navigator.goTo(MediaViewerScreen(it, event.index, p.id)) }
                }
                is PostEvent.OpenSubreddit -> navigator.goTo(FeedScreen(event.name))
                is PostEvent.OpenUser -> {
                    if (event.username != "[deleted]") navigator.goTo(ProfileScreen(event.username))
                }
                PostEvent.MessageShown -> message = null
                PostEvent.Back -> navigator.pop()
            }
        }
    }
}
