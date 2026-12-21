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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalUriHandler
import com.jassycliq.orbit.core.designsystem.components.ActionSheet
import com.jassycliq.orbit.core.designsystem.components.ErrorState
import com.jassycliq.orbit.core.designsystem.components.LoadingState
import com.jassycliq.orbit.core.designsystem.components.OrbitIconButton
import com.jassycliq.orbit.core.designsystem.components.OrbitTextButton
import com.jassycliq.orbit.core.designsystem.components.SavedCategoryDialog
import com.jassycliq.orbit.core.designsystem.resources.Res as DsRes
import com.jassycliq.orbit.core.designsystem.resources.action_back
import com.jassycliq.orbit.core.designsystem.resources.action_cancel
import com.jassycliq.orbit.core.designsystem.resources.action_category
import com.jassycliq.orbit.core.designsystem.resources.action_delete
import com.jassycliq.orbit.core.designsystem.resources.comment_count
import com.jassycliq.orbit.core.designsystem.resources.comments
import com.jassycliq.orbit.core.designsystem.resources.toast_saved
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.designsystem.theme.animateListItem
import com.jassycliq.orbit.core.model.CommentNode
import com.jassycliq.orbit.core.model.CommentRow
import com.jassycliq.orbit.core.model.CommentTree
import com.jassycliq.orbit.core.model.JumpHorizontal
import com.jassycliq.orbit.core.model.JumpMode
import com.jassycliq.orbit.core.model.JumpVertical
import com.jassycliq.orbit.feature.post.resources.Res
import com.jassycliq.orbit.feature.post.resources.comment_sheet_title
import com.jassycliq.orbit.feature.post.resources.post_delete_comment_title
import com.jassycliq.orbit.feature.post.resources.post_delete_message
import com.jassycliq.orbit.feature.post.resources.post_delete_post_title
import com.jassycliq.orbit.feature.post.resources.post_not_found
import com.jassycliq.orbit.feature.post.resources.post_single_thread
import com.jassycliq.orbit.feature.post.screen.PostScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import dev.zacsweers.metro.AppScope
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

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
    // Apollo's "Saved!" toast carries a button to file the item under a category.
    LaunchedEffect(state.savedPrompt) {
        state.savedPrompt?.let { key ->
            val result = snackbar.showSnackbar(getString(DsRes.string.toast_saved), actionLabel = getString(DsRes.string.action_category), duration = SnackbarDuration.Short)
            if (result == SnackbarResult.ActionPerformed) state.eventSink(PostEvent.PickCategory(key))
            state.eventSink(PostEvent.SavedPromptShown)
        }
    }
    state.categoryPicker?.let { key ->
        SavedCategoryDialog(
            categories = state.categories,
            current = state.categoryOf[key],
            onAssign = { state.eventSink(PostEvent.AssignCategory(key, it)) },
            onDelete = { state.eventSink(PostEvent.DeleteCategory(it)) },
            onDismiss = { state.eventSink(PostEvent.DismissCategoryPicker) },
        )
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

    // Context view: land on the linked comment, and again after parents load above it.
    var landedFor by rememberSaveable { mutableStateOf<String?>(null) }
    val topId = state.rows.firstOrNull()?.node?.id
    LaunchedEffect(state.focusedIndex, topId) {
        val index = state.focusedIndex ?: return@LaunchedEffect
        if (landedFor == topId) return@LaunchedEffect
        listState.scrollToItem(index + headerItems)
        landedFor = topId
    }

    fun jump(forward: Boolean) {
        val current = (listState.firstVisibleItemIndex - headerItems).coerceAtLeast(-1)
        val target = CommentTree.jumpTarget(state.rows, current, state.commentSettings.jumpMode, forward)
        when {
            target != null -> scope.launch { listState.animateScrollToItem(target + headerItems) }
            !forward -> scope.launch { listState.animateScrollToItem(0) }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        when {
                            state.isContextView -> stringResource(Res.string.post_single_thread)
                            else -> state.post?.let { pluralStringResource(DsRes.plurals.comment_count, it.commentCount, it.commentCount.toString()) }
                                ?: stringResource(DsRes.string.comments)
                        },
                    )
                },
                navigationIcon = {
                    OrbitIconButton(
                        onClick = { state.eventSink(PostEvent.Back) },
                        content = { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(DsRes.string.action_back)) },
                    )
                },
                actions = { CommentSortMenu(state.sort, state.capabilities.commentSorts) { state.eventSink(PostEvent.ChangeSort(it)) } },
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(padding), contentAlignment = Alignment.TopCenter) {
            val post = state.post
            when {
                state.isLoading && post == null -> LoadingState()
                post == null -> ErrorState(state.error ?: stringResource(Res.string.post_not_found), onRetry = { state.eventSink(PostEvent.Refresh) })
                else -> PullToRefreshBox(
                    isRefreshing = state.isRefreshing,
                    onRefresh = { state.eventSink(PostEvent.Refresh) },
                ) {
                    LazyColumn(state = listState, modifier = Modifier.widthIn(max = Dimens.contentMaxWidth).fillMaxWidth().align(Alignment.TopCenter)) {
                        item(key = "header") {
                            PostHeader(
                                post = post,
                                isMine = state.isMine(post.author),
                                allCollapsed = state.allCollapsed,
                                appearance = state.appearance,
                                onEvent = state.eventSink,
                                onRequestDelete = { confirmDeletePost = true },
                            )
                            HorizontalDivider()
                            if (state.isContextView && state.hasMoreParents) {
                                LoadParentsRow(loading = state.isLoadingParents) { state.eventSink(PostEvent.LoadParents) }
                            }
                        }
                        items(state.rows, key = { it.node.id }) { row ->
                            when (val node = row.node) {
                                is CommentNode.Comment -> CommentItem(
                                    row = row,
                                    comment = node,
                                    onEvent = state.eventSink,
                                    onLongPress = { actionsFor = row },
                                    modifier = animateListItem(),
                                )
                                is CommentNode.More -> MoreItem(node, loading = node.id in state.loadingMoreIds, animateListItem()) {
                                    state.eventSink(PostEvent.LoadMore(node))
                                }
                            }
                        }
                        if (state.isContextView) {
                            item(
                                key = "view-all",
                                content = { ViewAllCommentsRow(post.commentCount) { state.eventSink(PostEvent.ViewAllComments) } },
                            )
                        }
                    }
                }
            }
            if (state.commentSettings.showJumpButton && state.rows.isNotEmpty()) {
                val alignment = when (state.commentSettings.jumpVertical) {
                    JumpVertical.Top -> when (state.commentSettings.jumpHorizontal) {
                        JumpHorizontal.Left -> Alignment.TopStart
                        JumpHorizontal.Center -> Alignment.TopCenter
                        JumpHorizontal.Right -> Alignment.TopEnd
                    }
                    JumpVertical.Middle -> when (state.commentSettings.jumpHorizontal) {
                        JumpHorizontal.Left -> Alignment.CenterStart
                        JumpHorizontal.Center -> Alignment.Center
                        JumpHorizontal.Right -> Alignment.CenterEnd
                    }
                    JumpVertical.Bottom -> when (state.commentSettings.jumpHorizontal) {
                        JumpHorizontal.Left -> Alignment.BottomStart
                        JumpHorizontal.Center -> Alignment.BottomCenter
                        JumpHorizontal.Right -> Alignment.BottomEnd
                    }
                }
                JumpButton(
                    newCount = if (state.commentSettings.jumpMode == JumpMode.NewComments) state.newCount else 0,
                    onJump = { jump(forward = true) },
                    onJumpBack = { jump(forward = false) },
                    modifier = Modifier.align(alignment).padding(Dimens.space16),
                )
            }
        }
    }

    actionsFor?.let { row ->
        val comment = row.node as? CommentNode.Comment
        if (comment != null) {
            ActionSheet(
                title = stringResource(Res.string.comment_sheet_title, comment.author),
                onDismiss = { actionsFor = null },
                actions = commentActions(
                    comment = comment,
                    topLevelId = row.topLevelId,
                    isMine = state.isMine(comment.author),
                    onEvent = state.eventSink,
                    onRequestDelete = { confirmDeleteComment = comment },
                ),
            )
        }
    }
    confirmDeleteComment?.let { comment ->
        DeleteDialog(
            title = stringResource(Res.string.post_delete_comment_title),
            onConfirm = {
                confirmDeleteComment = null
                state.eventSink(PostEvent.DeleteComment(comment))
            },
            onDismiss = { confirmDeleteComment = null },
        )
    }
    if (confirmDeletePost) {
        DeleteDialog(
            title = stringResource(Res.string.post_delete_post_title),
            onConfirm = {
                confirmDeletePost = false
                state.eventSink(PostEvent.DeletePost)
            },
            onDismiss = { confirmDeletePost = false },
        )
    }
}

@Composable
private fun DeleteDialog(title: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(stringResource(Res.string.post_delete_message)) },
        confirmButton = { OrbitTextButton(onClick = onConfirm, content = { Text(stringResource(DsRes.string.action_delete)) }) },
        dismissButton = { OrbitTextButton(onClick = onDismiss, content = { Text(stringResource(DsRes.string.action_cancel)) }) },
    )
}
