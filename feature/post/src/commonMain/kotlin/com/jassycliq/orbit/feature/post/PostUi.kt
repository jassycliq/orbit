package com.jassycliq.orbit.feature.post

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalUriHandler
import com.jassycliq.orbit.core.designsystem.components.ErrorState
import com.jassycliq.orbit.core.designsystem.components.LoadingState
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.model.CommentNode
import com.jassycliq.orbit.core.model.CommentRow
import com.jassycliq.orbit.core.model.CommentTree
import com.jassycliq.orbit.feature.post.screen.PostScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import dev.zacsweers.metro.AppScope
import kotlinx.coroutines.launch

@CircuitInject(PostScreen::class, AppScope::class)
@Composable
fun PostUi(state: PostState, modifier: Modifier = Modifier) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            state.eventSink(PostEvent.MessageShown)
        }
    }
    val uriHandler = LocalUriHandler.current
    LaunchedEffect(state.externalUrl) {
        state.externalUrl?.let { url ->
            runCatching { uriHandler.openUri(url) }
            state.eventSink(PostEvent.ExternalLinkOpened)
        }
    }
    var actionsFor by remember { mutableStateOf<CommentRow?>(null) }
    var confirmDeleteComment by remember { mutableStateOf<CommentNode.Comment?>(null) }
    var confirmDeletePost by remember { mutableStateOf(false) }

    // The post header occupies list index 0; comment rows start at 1.
    val headerItems = 1

    Scaffold(
        modifier = modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = { Text(state.post?.let { "${it.commentCount} comments" } ?: "Comments") },
                navigationIcon = {
                    IconButton(onClick = { state.eventSink(PostEvent.Back) }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                },
                actions = { CommentSortMenu(state.sort) { state.eventSink(PostEvent.ChangeSort(it)) } },
                scrollBehavior = scrollBehavior,
            )
        },
        floatingActionButton = {
            if (state.rows.isNotEmpty()) {
                // Apollo's jump button: next top-level comment.
                FloatingActionButton(onClick = {
                    val current = (listState.firstVisibleItemIndex - headerItems).coerceAtLeast(-1)
                    val next = CommentTree.nextTopLevelIndex(state.rows, current)
                    if (next != null) scope.launch { listState.animateScrollToItem(next + headerItems) }
                }) { Icon(Icons.Filled.KeyboardArrowDown, "Next comment") }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(padding), contentAlignment = Alignment.TopCenter) {
            val post = state.post
            when {
                state.isLoading && post == null -> LoadingState()
                post == null -> ErrorState(state.error ?: "Post not found.", onRetry = { state.eventSink(PostEvent.Refresh) })
                else -> PullToRefreshBox(
                    isRefreshing = state.isRefreshing,
                    onRefresh = { state.eventSink(PostEvent.Refresh) },
                ) {
                    LazyColumn(state = listState, modifier = Modifier.widthIn(max = Dimens.contentMaxWidth).fillMaxWidth().align(Alignment.TopCenter)) {
                        item(key = "header") {
                            PostHeader(
                                post = post,
                                isMine = state.isMine(post.author),
                                onEvent = state.eventSink,
                                onRequestDelete = { confirmDeletePost = true },
                            )
                            HorizontalDivider()
                        }
                        items(state.rows, key = { it.node.id }) { row ->
                            when (val node = row.node) {
                                is CommentNode.Comment -> CommentItem(
                                    row = row,
                                    comment = node,
                                    onEvent = state.eventSink,
                                    onLongPress = { actionsFor = row },
                                    modifier = Modifier.animateItem(),
                                )
                                is CommentNode.More -> MoreItem(node, loading = node.id in state.loadingMoreIds, Modifier.animateItem()) {
                                    state.eventSink(PostEvent.LoadMore(node))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    actionsFor?.let { row ->
        val comment = row.node as? CommentNode.Comment
        if (comment != null) {
            ModalBottomSheet(onDismissRequest = { actionsFor = null }) {
                CommentActions(
                    comment = comment,
                    topLevelId = row.topLevelId,
                    isMine = state.isMine(comment.author),
                    onEvent = state.eventSink,
                    onRequestDelete = { confirmDeleteComment = comment },
                    onDismiss = { actionsFor = null },
                )
            }
        }
    }
    confirmDeleteComment?.let { comment ->
        DeleteDialog(
            what = "comment",
            onConfirm = {
                confirmDeleteComment = null
                state.eventSink(PostEvent.DeleteComment(comment))
            },
            onDismiss = { confirmDeleteComment = null },
        )
    }
    if (confirmDeletePost) {
        DeleteDialog(
            what = "post",
            onConfirm = {
                confirmDeletePost = false
                state.eventSink(PostEvent.DeletePost)
            },
            onDismiss = { confirmDeletePost = false },
        )
    }
}

@Composable
private fun DeleteDialog(what: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete this $what?") },
        text = { Text("This can't be undone.") },
        confirmButton = { TextButton(onClick = onConfirm) { Text("Delete") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
