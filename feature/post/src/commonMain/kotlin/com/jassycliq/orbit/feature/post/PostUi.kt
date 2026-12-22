package com.jassycliq.orbit.feature.post

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.unit.dp
import com.jassycliq.orbit.core.designsystem.components.orbitSharedPage
import com.jassycliq.orbit.core.designsystem.components.OrbitLoadingRow
import com.jassycliq.orbit.core.designsystem.components.orbitSharedBounds
import com.jassycliq.orbit.core.navigation.PostPartKey
import com.jassycliq.orbit.core.navigation.PostPart
import com.jassycliq.orbit.core.model.CommentSort
import com.jassycliq.orbit.core.model.Media
import com.jassycliq.orbit.core.keyboard.KeyCommand
import com.jassycliq.orbit.core.designsystem.components.keyboardCursor
import com.jassycliq.orbit.core.designsystem.components.rememberKeyboardList
import com.jassycliq.orbit.core.navigation.OrbitBackHandler
import com.jassycliq.orbit.core.designsystem.components.DeletePostDialog
import com.jassycliq.orbit.core.designsystem.components.FlairPickerSheet
import com.jassycliq.orbit.core.designsystem.components.ScrollToTopEffect
import com.jassycliq.orbit.core.designsystem.components.ReportDialog
import com.jassycliq.orbit.core.designsystem.components.SelectTextSheet
import com.jassycliq.orbit.core.designsystem.components.ShareAsImageSheet
import com.jassycliq.orbit.core.designsystem.components.ShareCommentCard
import com.jassycliq.orbit.core.designsystem.components.ShareImageParts
import com.jassycliq.orbit.core.designsystem.components.SharePostCard
import com.jassycliq.orbit.core.designsystem.components.ShareSheet
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import com.jassycliq.orbit.core.designsystem.components.OrbitLoadingRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import com.jassycliq.orbit.core.designsystem.components.ActionSheet
import com.jassycliq.orbit.core.designsystem.components.ErrorState
import com.jassycliq.orbit.core.designsystem.components.LoadingState
import com.jassycliq.orbit.core.designsystem.components.OrbitAlertDialog
import com.jassycliq.orbit.core.designsystem.components.OrbitDivider
import com.jassycliq.orbit.core.designsystem.components.OrbitPullToRefresh
import com.jassycliq.orbit.core.designsystem.components.OrbitScaffold
import com.jassycliq.orbit.core.designsystem.components.OrbitTopBar
import com.jassycliq.orbit.core.designsystem.components.OrbitTopBarScroll
import com.jassycliq.orbit.core.designsystem.components.SavedCategoryDialog
import com.jassycliq.orbit.core.designsystem.components.rememberOrbitTopBarScroll
import com.jassycliq.orbit.core.designsystem.resources.Res as DsRes
import com.jassycliq.orbit.core.designsystem.resources.action_cancel
import com.jassycliq.orbit.core.designsystem.resources.action_category
import com.jassycliq.orbit.core.designsystem.resources.action_delete
import com.jassycliq.orbit.core.designsystem.resources.comment_count
import com.jassycliq.orbit.core.designsystem.resources.comments
import com.jassycliq.orbit.core.designsystem.resources.toast_saved
import com.jassycliq.orbit.core.designsystem.theme.BodyPhase
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.designsystem.theme.OrbitCrossfade
import com.jassycliq.orbit.core.designsystem.theme.animateListItem
import com.jassycliq.orbit.core.designsystem.theme.jumpToItem
import com.jassycliq.orbit.core.designsystem.theme.rememberInsertOrder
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
    // Re-tapping the tab or tapping the top bar scrolls this list to the top (and back).
    ScrollToTopEffect(listState)
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val scrollBehavior = rememberOrbitTopBarScroll(OrbitTopBarScroll.EnterAlways)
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
    state.flairPicker?.let { picker ->
        FlairPickerSheet(
            picker = picker,
            onPick = { state.eventSink(PostEvent.PickFlair(it)) },
            onDismiss = { state.eventSink(PostEvent.DismissFlairPicker) },
            current = state.post?.flair,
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
    var followUp by remember { mutableStateOf<PostFollowUp?>(null) }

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

    // Hardware keyboard: ↓/↑ walk the comments, Return collapses or expands one (or loads a "more" row), M opens
    // the post's media, Ctrl+F / slash opens Find in Comments.
    val keyboard = rememberKeyboardList(
        listState = listState,
        rows = headerItems until headerItems + state.rows.size,
        onOpen = { row ->
            when (val node = state.rows.getOrNull(row - headerItems)?.node) {
                is CommentNode.Comment -> state.eventSink(PostEvent.ToggleCollapse(node.id))
                is CommentNode.More -> state.eventSink(PostEvent.LoadMore(node))
                null -> Unit
            }
        },
        onCommand = { command ->
            when (command) {
                KeyCommand.OpenMedia -> when (val media = state.post?.media) {
                    null, Media.None -> false
                    is Media.Link -> true.also { state.eventSink(PostEvent.OpenLink(media.url)) }
                    else -> true.also { state.eventSink(PostEvent.OpenMedia()) }
                }
                KeyCommand.FindInComments -> state.post != null && true.also { state.eventSink(PostEvent.OpenFind) }
                KeyCommand.Refresh -> true.also { state.eventSink(PostEvent.Refresh) }
                KeyCommand.Back -> state.find != null && true.also { state.eventSink(PostEvent.CloseFind) }
                else -> false
            }
        },
    )

    // Back closes Find in Comments before it leaves the post.
    OrbitBackHandler(enabled = state.find != null) { state.eventSink(PostEvent.CloseFind) }
    // Find in Comments: bring the selected match into view.
    LaunchedEffect(state.find?.currentId, state.findIndex) {
        val index = state.findIndex ?: return@LaunchedEffect
        listState.jumpToItem(index + headerItems)
    }
    LaunchedEffect(state.arrivedIndex) {
        val index = state.arrivedIndex ?: return@LaunchedEffect
        listState.jumpToItem(index + headerItems)
        state.eventSink(PostEvent.WaitingCommentsShown)
    }
    val matchIds = remember(state.find?.matchIds) { state.find?.matchIds.orEmpty().toSet() }

    // Live sort: what arrived while you were away from the top counts toward the "N new" pill.
    var seenArrivals by rememberSaveable { mutableIntStateOf(state.liveArrivals) }
    val atTop by remember { derivedStateOf { listState.firstVisibleItemIndex == 0 } }
    LaunchedEffect(atTop, state.liveArrivals) {
        if (atTop) seenArrivals = state.liveArrivals
    }

    fun jump(forward: Boolean) {
        val current = (listState.firstVisibleItemIndex - headerItems).coerceAtLeast(-1)
        val target = CommentTree.jumpTarget(state.rows, current, state.commentSettings.jumpMode, forward)
        when {
            // Long jumps snap most of the way and animate the last rows, so every jump lands quickly.
            target != null -> scope.launch { listState.jumpToItem(target + headerItems) }
            !forward -> scope.launch { listState.jumpToItem(0) }
        }
    }

    OrbitScaffold(
        modifier = modifier.fillMaxSize().then(state.post?.let { Modifier.orbitSharedPage(PostPartKey(it.id, PostPart.Card)) } ?: Modifier),
        scrollBehavior = scrollBehavior,
        snackbar = snackbar,
        topBar = {
            OrbitTopBar(
                title = when {
                    state.isContextView -> stringResource(Res.string.post_single_thread)
                    else -> state.post?.let { pluralStringResource(DsRes.plurals.comment_count, it.commentCount, it.commentCount.toString()) }
                        ?: stringResource(DsRes.string.comments)
                },
                titleModifier = state.post?.takeUnless { state.isContextView }
                    ?.let { Modifier.orbitSharedBounds(PostPartKey(it.id, PostPart.CommentCount)) } ?: Modifier,
                onNavigate = { state.eventSink(PostEvent.Back) },
                scrollBehavior = scrollBehavior,
                actions = { CommentSortMenu(state.sort, state.capabilities.commentSorts) { state.eventSink(PostEvent.ChangeSort(it)) } },
            )
        },
    ) { padding ->
        Box(
            Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(padding).consumeWindowInsets(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            val post = state.post
            val phase = when {
                state.isLoading && post == null -> BodyPhase.Loading
                post == null -> BodyPhase.Error
                else -> BodyPhase.Content
            }
            // Replies that a "load more" brings in cascade in, a few tens of milliseconds apart.
            val insertOrder = rememberInsertOrder(state.rows.map { it.node.id })
            OrbitCrossfade(phase, Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) { shown ->
                when {
                    shown == BodyPhase.Loading -> LoadingState()
                    shown == BodyPhase.Error || post == null ->
                        ErrorState(state.error ?: stringResource(Res.string.post_not_found), onRetry = { state.eventSink(PostEvent.Refresh) })
                    else -> OrbitPullToRefresh(isRefreshing = state.isRefreshing, onRefresh = { state.eventSink(PostEvent.Refresh) }) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.widthIn(max = Dimens.contentMaxWidth).fillMaxWidth().align(Alignment.TopCenter),
                            // Room to scroll the last comments above the find bar.
                            contentPadding = PaddingValues(bottom = if (state.find != null) Dimens.space48 + Dimens.space16 else 0.dp),
                        ) {
                            item(key = "header") {
                                PostHeader(
                                    post = post,
                                    isMine = state.isMine(post.author),
                                    allCollapsed = state.allCollapsed,
                                    appearance = state.appearance,
                                    capabilities = state.capabilities,
                                    onEvent = state.eventSink,
                                    onRequestDelete = { confirmDeletePost = true },
                                    onFollowUp = { followUp = it },
                                    showMedia = state.showMedia,
                                    isSavingMedia = state.isSavingMedia,
                                )
                                OrbitDivider()
                                if (state.isContextView && state.hasMoreParents) {
                                    LoadParentsRow(loading = state.isLoadingParents) { state.eventSink(PostEvent.LoadParents) }
                                }
                            }
                            // Opened from a list, the header is here before the comments.
                            if (state.rows.isEmpty()) {
                                when {
                                    state.isLoading -> item(key = "comments-loading", content = { OrbitLoadingRow() })
                                    state.error != null -> item(
                                        key = "comments-error",
                                        content = { ErrorState(state.error, onRetry = { state.eventSink(PostEvent.Refresh) }, modifier = Modifier.fillMaxWidth()) },
                                    )
                                }
                            }
                            itemsIndexed(state.rows, key = { _, row -> row.node.id }) { rowIndex, row ->
                                when (val node = row.node) {
                                    is CommentNode.Comment -> CommentItem(
                                        row = row,
                                        comment = node,
                                        capabilities = state.capabilities,
                                        onEvent = state.eventSink,
                                        onLongPress = { actionsFor = row },
                                        modifier = animateListItem(insertOrder[node.id]).keyboardCursor(keyboard.isAt(headerItems + rowIndex)),
                                        tapTarget = state.commentSettings.collapseTapTarget,
                                        findMark = when {
                                            node.id == state.find?.currentId -> FindMark.Current
                                            node.id in matchIds -> FindMark.Match
                                            else -> FindMark.None
                                        },
                                    )
                                    is CommentNode.More -> MoreItem(
                                        node,
                                        loading = node.id in state.loadingMoreIds,
                                        animateListItem(insertOrder[node.id]).keyboardCursor(keyboard.isAt(headerItems + rowIndex)),
                                    ) {
                                        state.eventSink(PostEvent.LoadMore(node))
                                    }
                                }
                            }
                            // The post is here before its comments when only its row was loaded.
                            if (state.rows.isEmpty() && state.isLoading) {
                                item(key = "loading", content = { OrbitLoadingRow() })
                            } else if (state.rows.isEmpty() && state.error != null) {
                                item(key = "error", content = { ErrorState(state.error, onRetry = { state.eventSink(PostEvent.Refresh) }) })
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
            }
            // The jump button steps aside while Find in Comments is open, as in Apollo.
            if (state.commentSettings.showJumpButton && state.rows.isNotEmpty() && state.find == null) {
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
            if (state.sort != CommentSort.Live) {
                // At the bottom, since a post opens at its title; above the jump button when that sits there too.
                val aboveJump = state.commentSettings.showJumpButton && state.commentSettings.jumpVertical == JumpVertical.Bottom &&
                    state.commentSettings.jumpHorizontal == JumpHorizontal.Center
                NewCommentsPill(
                    count = if (state.find == null) state.waitingCount else 0,
                    onClick = { state.eventSink(PostEvent.ShowWaitingComments) },
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = if (aboveJump) Dimens.space48 + Dimens.space32 else Dimens.space16),
                )
            } else {
                NewCommentsPill(
                    icon = Icons.Filled.KeyboardArrowUp,
                    count = if (atTop) 0 else state.liveArrivals - seenArrivals,
                    onClick = { scope.launch { listState.jumpToItem(0) } },
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = Dimens.space8),
                )
            }
            state.find?.let { find ->
                FindInCommentsBar(find, state.eventSink, Modifier.align(Alignment.BottomCenter).imePadding().widthIn(max = Dimens.contentMaxWidth))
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
                    capabilities = state.capabilities,
                    onEvent = state.eventSink,
                    onRequestDelete = { confirmDeleteComment = comment },
                    onFollowUp = { followUp = it },
                    onParent = CommentTree.parentIndex(state.rows, state.rows.indexOf(row))?.let { parent ->
                        { scope.launch { listState.jumpToItem(parent + headerItems) } }
                    },
                    // Not on the comment this context view is already about.
                    canViewReplies = comment.replies.any { it is CommentNode.Comment } && !row.isFocused,
                ),
            )
        }
    }
    PostFollowUpSheet(state, followUp, onDismiss = { followUp = null })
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
        DeletePostDialog(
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
    OrbitAlertDialog(
        title = title,
        message = stringResource(Res.string.post_delete_message),
        confirmLabel = stringResource(DsRes.string.action_delete),
        onConfirm = onConfirm,
        dismissLabel = stringResource(DsRes.string.action_cancel),
        onDismiss = onDismiss,
        destructive = true,
    )
}

@Composable
private fun PostFollowUpSheet(state: PostState, followUp: PostFollowUp?, onDismiss: () -> Unit) {
    val onCopied = { state.eventSink(PostEvent.Copied) }
    val onFailed = { state.eventSink(PostEvent.ShareImageFailed) }
    when (followUp) {
        null -> Unit
        is PostFollowUp.Share -> ShareSheet(followUp.content, onDismiss = onDismiss, onCopied = onCopied, title = followUp.title)
        is PostFollowUp.SelectText -> SelectTextSheet(followUp.text, onDismiss = onDismiss)
        is PostFollowUp.Report -> ReportDialog(
            onReport = { reason ->
                onDismiss()
                state.eventSink(PostEvent.Report(followUp.key, reason))
            },
            onDismiss = onDismiss,
        )
        PostFollowUp.PostImage -> state.post?.let { post ->
            ShareAsImageSheet(onDismiss = onDismiss, onCopied = onCopied, onFailed = onFailed, card = { SharePostCard(post) })
        }
        is PostFollowUp.CommentImage -> {
            val id = followUp.comment.id
            ShareAsImageSheet(
                onDismiss = onDismiss,
                onCopied = onCopied,
                onFailed = onFailed,
                offerParts = ShareImageParts(
                    post = state.post != null,
                    parents = followUp.comment.depth > 0,
                    replyDepth = CommentTree.replyLevels(state.comments, id),
                ),
            ) { parts ->
                val comments = CommentTree.shareThread(state.comments, id, parts.parents, parts.replyDepth).ifEmpty { listOf(followUp.comment) }
                ShareCommentCard(comments, focusedId = id, post = state.post.takeIf { parts.post })
            }
        }
    }
}
