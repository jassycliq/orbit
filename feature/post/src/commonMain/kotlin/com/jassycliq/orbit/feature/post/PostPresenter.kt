package com.jassycliq.orbit.feature.post

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.jassycliq.orbit.core.model.CommentNode
import com.jassycliq.orbit.core.model.CommentSort
import com.jassycliq.orbit.core.model.CommentTree
import com.jassycliq.orbit.core.model.Post
import com.jassycliq.orbit.data.reddit.RedditRepository
import com.jassycliq.orbit.feature.feed.screen.FeedScreen
import com.jassycliq.orbit.feature.media.screen.MediaViewerScreen
import com.jassycliq.orbit.feature.media.screen.toViewerItems
import com.jassycliq.orbit.feature.post.screen.PostScreen
import com.jassycliq.orbit.feature.profile.screen.ProfileScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.runtime.Navigator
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
        var reloadKey by remember { mutableIntStateOf(0) }
        var post by remember { mutableStateOf<Post?>(null) }
        var tree by remember { mutableStateOf(emptyList<CommentNode>()) }
        var collapsed by rememberSaveable { mutableStateOf(emptySet<String>()) }
        var loading by remember { mutableStateOf(true) }
        var refreshing by remember { mutableStateOf(false) }
        var loadingMore by remember { mutableStateOf(emptySet<String>()) }
        var error by remember { mutableStateOf<String?>(null) }
        var message by remember { mutableStateOf<String?>(null) }

        LaunchedEffect(sort, reloadKey) {
            try {
                val result = reddit.postWithComments(screen.postId, sort)
                post = result.post
                tree = result.comments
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

        return PostState(post, rows, sort, loading, refreshing, loadingMore, error, message) { event ->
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
                is PostEvent.Reply -> message = "Replying is coming in a later update."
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
