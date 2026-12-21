package com.jassycliq.orbit.feature.feed

import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jassycliq.orbit.core.designsystem.components.ErrorState
import com.jassycliq.orbit.core.designsystem.components.LoadingState
import com.jassycliq.orbit.core.designsystem.components.PeekableMedia
import com.jassycliq.orbit.core.designsystem.components.RemoteImage
import com.jassycliq.orbit.core.designsystem.components.SavedCategoryDialog
import com.jassycliq.orbit.core.designsystem.components.rememberHideBarsOnScroll
import com.jassycliq.orbit.core.designsystem.components.SwipeAction
import com.jassycliq.orbit.core.designsystem.components.SwipeActions
import com.jassycliq.orbit.core.designsystem.components.VoteControls
import com.jassycliq.orbit.core.designsystem.components.tint
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.designsystem.theme.OrbitColors
import com.jassycliq.orbit.core.media.InlineVideo
import com.jassycliq.orbit.core.media.rememberOnUnmeteredNetwork
import com.jassycliq.orbit.core.media.VideoSource
import com.jassycliq.orbit.core.model.FeedSort
import com.jassycliq.orbit.core.model.Media
import com.jassycliq.orbit.core.model.MediaHost
import com.jassycliq.orbit.core.model.MediaLinks
import com.jassycliq.orbit.feature.feed.resources.Res
import com.jassycliq.orbit.feature.feed.resources.feed_badge_album
import com.jassycliq.orbit.feature.feed.resources.feed_youtube_video
import com.jassycliq.orbit.feature.media.screen.MediaOrigin
import org.jetbrains.compose.resources.stringResource
import com.jassycliq.orbit.core.model.Post
import com.jassycliq.orbit.core.model.TimeRange
import com.jassycliq.orbit.core.model.VoteDirection
import com.jassycliq.orbit.core.model.compactCount
import com.jassycliq.orbit.core.model.relativeAge
import com.jassycliq.orbit.data.settings.AppearanceSettings
import com.jassycliq.orbit.data.settings.PostLayout
import kotlin.math.abs
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

@Composable
fun FeedListPane(state: FeedState, listState: LazyListState, twoPane: Boolean, modifier: Modifier = Modifier) {
    val hideBars = state.feedSettings.hideBarsOnScroll
    // Hide Bars on Scroll: the top bar slides fully away (and the tab bar with it) while scrolling down.
    val scrollBehavior = if (hideBars) TopAppBarDefaults.enterAlwaysScrollBehavior() else TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val barsConnection = rememberHideBarsOnScroll(enabled = hideBars)
    val snackbar = remember { SnackbarHostState() }
    val refreshState = rememberPullToRefreshState()
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            state.eventSink(FeedEvent.MessageShown)
        }
    }
    LaunchedEffect(state.posted) {
        if (state.posted != null) {
            val result = snackbar.showSnackbar("Posted!", actionLabel = "View", duration = SnackbarDuration.Long)
            state.eventSink(if (result == SnackbarResult.ActionPerformed) FeedEvent.OpenPosted else FeedEvent.PostedShown)
        }
    }
    // Apollo's "Saved!" toast carries a button to file the post under a category.
    LaunchedEffect(state.savedPrompt) {
        state.savedPrompt?.let { fullname ->
            val result = snackbar.showSnackbar("Saved!", actionLabel = "Category", duration = SnackbarDuration.Short)
            if (result == SnackbarResult.ActionPerformed) state.eventSink(FeedEvent.PickCategory(fullname))
            state.eventSink(FeedEvent.SavedPromptShown)
        }
    }
    state.categoryPicker?.let { fullname ->
        SavedCategoryDialog(
            categories = state.categories,
            current = state.categoryOf[fullname],
            onAssign = { state.eventSink(FeedEvent.AssignCategory(fullname, it)) },
            onDelete = { state.eventSink(FeedEvent.DeleteCategory(it)) },
            onDismiss = { state.eventSink(FeedEvent.DismissCategoryPicker) },
        )
    }
    // Mark Read on Scroll: rows that leave through the top of the list are marked read. Each post is
    // exactly one list item, so item indexes are post indexes.
    if (state.feedSettings.markReadOnScroll) {
        val sink by rememberUpdatedState(state.eventSink)
        LaunchedEffect(listState) {
            var last = listState.firstVisibleItemIndex
            snapshotFlow { listState.firstVisibleItemIndex }.collect { now ->
                if (now > last) sink(FeedEvent.ScrolledPast(last, now))
                last = now
            }
        }
    }
    // Infinite scroll: ask for the next page when the last few rows come into view.
    val nearEnd by remember {
        derivedStateOf {
            val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            last >= listState.layoutInfo.totalItemsCount - 6
        }
    }
    LaunchedEffect(nearEnd, state.posts.size) {
        if (nearEnd && state.posts.isNotEmpty() && !state.endReached) state.eventSink(FeedEvent.LoadMore)
    }
    // Apollo autoplays feed videos muted; Orbit plays only the one nearest the middle of the list, and at
    // most one is audible (unmuting another, or scrolling the audible one out of focus, mutes it).
    val activeVideoId by rememberActiveVideoId(state, listState)
    var unmutedVideoId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(activeVideoId) { if (activeVideoId != unmutedVideoId) unmutedVideoId = null }
    val onToggleMute = remember { { id: String -> unmutedVideoId = if (unmutedVideoId == id) null else id } }
    val playback = FeedPlayback(activeVideoId, unmutedVideoId, state.appearance.showMediaProgress, onToggleMute)

    Scaffold(
        modifier = modifier.fillMaxSize().nestedScroll(barsConnection).nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            val navigationIcon = @Composable {
                if (state.canGoBack) {
                    IconButton(onClick = { state.eventSink(FeedEvent.Back) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                }
            }
            val actions: @Composable RowScope.() -> Unit = {
                IconButton(onClick = { state.eventSink(FeedEvent.NewPost) }) { Icon(Icons.Filled.Add, "New post") }
                SortMenu(state.sort) { sort, time -> state.eventSink(FeedEvent.ChangeSort(sort, time)) }
                FeedMenu(state)
            }
            if (hideBars) {
                // A single-row bar can slide all the way off; the large one only collapses.
                TopAppBar(
                    title = {
                        Column {
                            Text(state.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                sortLabel(state.sort, state.timeRange),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    },
                    navigationIcon = navigationIcon,
                    actions = actions,
                    scrollBehavior = scrollBehavior,
                )
            } else {
                LargeFlexibleTopAppBar(
                    title = { Text(state.title) },
                    subtitle = { Text(sortLabel(state.sort, state.timeRange)) },
                    navigationIcon = navigationIcon,
                    actions = actions,
                    scrollBehavior = scrollBehavior,
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            // Apollo's "Show Hide Read Button".
            if (state.feedSettings.showHideReadButton && state.hasReadPosts) {
                ExtendedFloatingActionButton(
                    onClick = { state.eventSink(FeedEvent.HideRead) },
                    icon = { Icon(Icons.Filled.Check, contentDescription = null) },
                    text = { Text("Hide read") },
                    // The extended FAB's label doesn't reach the accessibility tree (TalkBack and UI tests
                    // saw an unnamed button), so name the button itself.
                    modifier = Modifier.semantics { contentDescription = "Hide read" },
                )
            }
        },
    ) { padding ->
        when {
            state.isLoading -> LoadingState(Modifier.padding(padding))
            state.error != null && state.posts.isEmpty() ->
                ErrorState(state.error, onRetry = { state.eventSink(FeedEvent.Refresh) }, modifier = Modifier.padding(padding))
            else -> PullToRefreshBox(
                isRefreshing = state.isRefreshing,
                onRefresh = { state.eventSink(FeedEvent.Refresh) },
                state = refreshState,
                indicator = {
                    PullToRefreshDefaults.LoadingIndicator(
                        state = refreshState,
                        isRefreshing = state.isRefreshing,
                        modifier = Modifier.align(Alignment.TopCenter),
                    )
                },
                modifier = Modifier.padding(padding),
                contentAlignment = Alignment.TopCenter,
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize().then(if (twoPane) Modifier else Modifier.widthIn(max = Dimens.contentMaxWidth)),
                ) {
                    itemsIndexed(state.posts, key = { _, post -> post.id }) { _, post ->
                        PostRow(
                            post = post,
                            appearance = state.appearance,
                            layout = state.layout,
                            isRead = post.id in state.readIds,
                            canFilterSubreddit = state.canFilterSubreddits,
                            playback = playback,
                            selected = twoPane && state.selectedPost?.postId == post.id,
                            onEvent = state.eventSink,
                            twoPane = twoPane,
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainerHighest)
                    }
                    if (state.isAppending) {
                        item { Box(Modifier.fillMaxWidth().padding(Dimens.space16), contentAlignment = Alignment.Center) { LoadingIndicator() } }
                    }
                }
            }
        }
    }
}

/** A feed row with Apollo's default post swipes: drag right = upvote (long: downvote), left = reply (long: save). */
@Composable
fun PostRow(
    post: Post,
    appearance: AppearanceSettings,
    layout: PostLayout,
    isRead: Boolean,
    canFilterSubreddit: Boolean,
    playback: FeedPlayback,
    selected: Boolean,
    twoPane: Boolean,
    modifier: Modifier = Modifier,
    onEvent: (FeedEvent) -> Unit,
) {
    SwipeActions(
        modifier = modifier,
        leadingShort = SwipeAction(Icons.Filled.KeyboardArrowUp, "Upvote", OrbitColors.Upvote) {
            onEvent(FeedEvent.Vote(post, post.vote.toggled(VoteDirection.Up)))
        },
        leadingLong = SwipeAction(Icons.Filled.KeyboardArrowDown, "Downvote", OrbitColors.Downvote) {
            onEvent(FeedEvent.Vote(post, post.vote.toggled(VoteDirection.Down)))
        },
        trailingShort = SwipeAction(Icons.Filled.Edit, "Reply", OrbitColors.Reply) { onEvent(FeedEvent.Reply(post)) },
        trailingLong = SwipeAction(Icons.Filled.Star, if (post.isSaved) "Unsave" else "Save", OrbitColors.Save) {
            onEvent(FeedEvent.ToggleSave(post))
        },
    ) {
        Surface(
            color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth().clickable { onEvent(FeedEvent.OpenPost(post, inline = twoPane)) },
        ) {
            val menu = PostMenuOptions(canFilterSubreddit)
            when (layout) {
                PostLayout.Large -> LargePost(post, isRead, appearance, playback, menu, onEvent)
                PostLayout.Compact -> CompactPost(post, isRead, appearance, onEvent)
            }
        }
    }
}

@Composable
private fun LargePost(
    post: Post,
    isRead: Boolean,
    appearance: AppearanceSettings,
    playback: FeedPlayback,
    menu: PostMenuOptions,
    onEvent: (FeedEvent) -> Unit,
) {
    Column(Modifier.padding(horizontal = Dimens.pagePadding, vertical = Dimens.space12), verticalArrangement = Arrangement.spacedBy(Dimens.space8)) {
        Text(
            post.title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = if (isRead) FontWeight.Normal else FontWeight.SemiBold,
            color = titleColor(isRead),
        )
        PostFlags(post)
        PostMediaPreview(post, appearance, playback, onEvent)
        if (post.isSelf && post.selfText.isNotBlank()) {
            Text(
                post.selfText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
        PostFooter(post, menu, onEvent)
    }
}

/** Read posts get a dimmed, regular-weight title, as in Apollo. */
@Composable
private fun titleColor(isRead: Boolean): Color =
    if (isRead) MaterialTheme.colorScheme.onSurface.copy(alpha = READ_ALPHA) else MaterialTheme.colorScheme.onSurface

private const val READ_ALPHA = 0.5f

@Composable
private fun CompactPost(post: Post, isRead: Boolean, appearance: AppearanceSettings, onEvent: (FeedEvent) -> Unit) {
    Row(Modifier.padding(horizontal = Dimens.pagePadding, vertical = Dimens.space12), horizontalArrangement = Arrangement.spacedBy(Dimens.space12)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.space4)) {
            Text(post.title, style = MaterialTheme.typography.titleSmall, color = titleColor(isRead), maxLines = 3, overflow = TextOverflow.Ellipsis)
            PostMeta(post)
            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.space12)) {
                Text(compactCount(post.score), style = MaterialTheme.typography.labelMedium, color = post.vote.tint(MaterialTheme.colorScheme.onSurfaceVariant))
                Text("${compactCount(post.commentCount)} comments", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        val thumb = post.thumbnailUrl ?: previewUrl(post.media)
        if (thumb != null) {
            PeekableMedia(peekUrl = fullUrl(post.media) ?: thumb, onOpen = { openMedia(post, onEvent, it) }) {
                RemoteImage(
                    url = thumb,
                    contentDescription = null,
                    blurred = shouldBlur(post, appearance),
                    modifier = Modifier.size(Dimens.compactThumbnail).clip(MaterialTheme.shapes.medium),
                )
            }
        }
    }
}

@Composable
private fun PostMediaPreview(post: Post, appearance: AppearanceSettings, playback: FeedPlayback, onEvent: (FeedEvent) -> Unit) {
    val uriHandler = LocalUriHandler.current
    when (val media = post.media) {
        Media.None -> Unit
        is Media.Link -> Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth().clickable { uriHandler.openUri(media.url) },
        ) {
            Row(Modifier.padding(Dimens.space12), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Dimens.space12)) {
                if (media.previewUrl != null) {
                    Box(contentAlignment = Alignment.Center) {
                        RemoteImage(media.previewUrl, null, Modifier.size(56.dp).clip(MaterialTheme.shapes.medium), blurred = shouldBlur(post, appearance))
                        // YouTube links hand off to the YouTube app: mark them as playable.
                        if (MediaLinks.isYouTube(media.url)) {
                            Icon(
                                Icons.Filled.PlayArrow,
                                stringResource(Res.string.feed_youtube_video),
                                tint = MaterialTheme.colorScheme.inverseOnSurface,
                                modifier = Modifier.clip(MaterialTheme.shapes.extraLarge).background(MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.8f)),
                            )
                        }
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text(post.domain, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Text(media.url, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        else -> {
            val aspect = aspectOf(media).coerceIn(0.6f, 2.2f)
            val blurred = shouldBlur(post, appearance)
            // Blurred (NSFW/spoiler) media never autoplays: it stays hidden until opened.
            val playing = media is Media.Video && playback.activeId == post.id && !blurred
            PeekableMedia(peekUrl = fullUrl(media), onOpen = { openMedia(post, onEvent, it) }) {
                Box(Modifier.fillMaxWidth().heightIn(max = 520.dp).aspectRatio(aspect).clip(MaterialTheme.shapes.large)) {
                    val poster = @Composable {
                        RemoteImage(
                            url = previewUrl(media),
                            contentDescription = post.title,
                            contentScale = ContentScale.Crop,
                            blurred = blurred,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    if (playing) {
                        InlineVideo(
                            source = media.toVideoSource(),
                            muted = playback.unmutedId != post.id,
                            onToggleMute = { playback.onToggleMute(post.id) },
                            showProgress = playback.showProgress,
                            modifier = Modifier.fillMaxSize(),
                            poster = poster,
                        )
                    } else {
                        poster()
                    }
                    MediaBadge(media, playing, Modifier.align(Alignment.BottomEnd).padding(Dimens.space8))
                }
            }
        }
    }
}

@Composable
private fun MediaBadge(media: Media, playing: Boolean, modifier: Modifier = Modifier) {
    val label = when (media) {
        is Media.Gallery -> "${media.images.size} images"
        is Media.Video -> if (media.isGif) "GIF" else null
        is Media.Hosted -> if (media.host == MediaHost.ImgurAlbum) stringResource(Res.string.feed_badge_album) else null
        else -> null
    }
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(Dimens.space4)) {
        if ((media is Media.Video && !media.isGif && !playing) || (media is Media.Hosted && media.host != MediaHost.ImgurAlbum)) {
            Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.8f)) {
                Icon(Icons.Filled.PlayArrow, "Video", Modifier.padding(Dimens.space8), tint = MaterialTheme.colorScheme.inverseOnSurface)
            }
        }
        if (label != null) {
            Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.8f)) {
                Text(label, Modifier.padding(horizontal = Dimens.space8, vertical = Dimens.space4), color = MaterialTheme.colorScheme.inverseOnSurface, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun PostFooter(post: Post, menu: PostMenuOptions, onEvent: (FeedEvent) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { PostMeta(post, showSubreddit = true) { onEvent(FeedEvent.OpenSubreddit(post.subreddit)) } }
        VoteControls(post.score, post.vote, onVote = { onEvent(FeedEvent.Vote(post, it)) })
        PostOverflowMenu(post, menu, onEvent)
    }
}

@OptIn(ExperimentalTime::class)
@Composable
private fun PostMeta(post: Post, showSubreddit: Boolean = true, onSubredditClick: (() -> Unit)? = null) {
    val now = Clock.System.now().epochSeconds
    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.space4), verticalAlignment = Alignment.CenterVertically) {
        if (showSubreddit) {
            Text(
                "r/${post.subreddit}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = if (onSubredditClick != null) Modifier.clickable(onClick = onSubredditClick) else Modifier,
            )
        }
        Text(
            "· ${post.author} · ${relativeAge(post.createdUtcSeconds, now)} · ${compactCount(post.commentCount)} 💬",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun PostFlags(post: Post) {
    val flags = buildList {
        if (post.isStickied) add("Pinned")
        if (post.isNsfw) add("NSFW")
        if (post.isSpoiler) add("Spoiler")
        post.flair?.let(::add)
    }
    if (flags.isEmpty()) return
    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.space8)) {
        flags.forEach { AssistChip(onClick = {}, label = { Text(it, maxLines = 1) }) }
    }
}

@Composable
private fun PostOverflowMenu(post: Post, menu: PostMenuOptions, onEvent: (FeedEvent) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current
    Box {
        IconButton(onClick = { open = true }) { Icon(Icons.Filled.MoreVert, "More") }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text(if (post.vote == VoteDirection.Up) "Undo upvote" else "Upvote") },
                onClick = { open = false; onEvent(FeedEvent.Vote(post, post.vote.toggled(VoteDirection.Up))) },
            )
            DropdownMenuItem(
                text = { Text(if (post.vote == VoteDirection.Down) "Undo downvote" else "Downvote") },
                onClick = { open = false; onEvent(FeedEvent.Vote(post, post.vote.toggled(VoteDirection.Down))) },
            )
            DropdownMenuItem(
                text = { Text(if (post.isSaved) "Unsave" else "Save") },
                onClick = { open = false; onEvent(FeedEvent.ToggleSave(post)) },
            )
            DropdownMenuItem(text = { Text("Hide") }, onClick = { open = false; onEvent(FeedEvent.Hide(post)) })
            DropdownMenuItem(text = { Text("Hide posts above") }, onClick = { open = false; onEvent(FeedEvent.HidePostsAbove(post)) })
            DropdownMenuItem(text = { Text("Crosspost") }, onClick = { open = false; onEvent(FeedEvent.Crosspost(post)) })
            if (menu.canFilterSubreddit) {
                DropdownMenuItem(
                    text = { Text("Filter r/${post.subreddit}") },
                    onClick = { open = false; onEvent(FeedEvent.SetSubredditFiltered(post.subreddit, filtered = true)) },
                )
            }
            DropdownMenuItem(text = { Text("Go to r/${post.subreddit}") }, onClick = { open = false; onEvent(FeedEvent.OpenSubreddit(post.subreddit)) })
            DropdownMenuItem(text = { Text("Open in browser") }, onClick = { open = false; uriHandler.openUri("https://www.reddit.com${post.permalink}") })
        }
    }
}

/** What a post's ••• menu offers beyond the defaults, which depends on the feed it's in. */
@Immutable
data class PostMenuOptions(val canFilterSubreddit: Boolean)

/** The feed's own ••• menu: Hide Read Posts, the per-subreddit Compact/Large toggle and Filter Subreddit. */
@Composable
private fun FeedMenu(state: FeedState) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) { Icon(Icons.Filled.MoreVert, "Feed options") }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text("Hide read posts") },
                enabled = state.hasReadPosts,
                onClick = { open = false; state.eventSink(FeedEvent.HideRead) },
            )
            val other = if (state.layout == PostLayout.Large) PostLayout.Compact else PostLayout.Large
            DropdownMenuItem(
                text = { Text(if (other == PostLayout.Compact) "Compact posts" else "Large posts") },
                onClick = { open = false; state.eventSink(FeedEvent.SetLayout(other)) },
            )
            state.subreddit?.let { sub ->
                val filtered = state.feedSettings.filters.isSubredditFiltered(sub)
                DropdownMenuItem(
                    text = { Text(if (filtered) "Unfilter subreddit" else "Filter subreddit") },
                    onClick = { open = false; state.eventSink(FeedEvent.SetSubredditFiltered(sub, filtered = !filtered)) },
                )
            }
        }
    }
}

@Composable
private fun SortMenu(current: FeedSort, onSelect: (FeedSort, TimeRange?) -> Unit) {
    var open by remember { mutableStateOf(false) }
    var timeFor by remember { mutableStateOf<FeedSort?>(null) }
    Box {
        IconButton(onClick = { open = true }) { Icon(Icons.Filled.KeyboardArrowDown, "Sort") }
        DropdownMenu(expanded = open, onDismissRequest = { open = false; timeFor = null }) {
            val pending = timeFor
            if (pending == null) {
                FeedSort.entries.forEach { sort ->
                    DropdownMenuItem(
                        text = { Text(sort.label, fontWeight = if (sort == current) FontWeight.Bold else null) },
                        onClick = {
                            if (sort.supportsTimeRange) timeFor = sort else { open = false; onSelect(sort, null) }
                        },
                    )
                }
            } else {
                TimeRange.entries.forEach { range ->
                    DropdownMenuItem(text = { Text(range.label) }, onClick = { open = false; timeFor = null; onSelect(pending, range) })
                }
            }
        }
    }
}

private fun sortLabel(sort: FeedSort, time: TimeRange?): String =
    if (time != null && sort.supportsTimeRange) "${sort.label} · ${time.label}" else sort.label

private fun shouldBlur(post: Post, appearance: AppearanceSettings): Boolean =
    (post.isNsfw && appearance.blurNsfw) || (post.isSpoiler && appearance.blurSpoilers)

private fun openMedia(post: Post, onEvent: (FeedEvent) -> Unit, thumbnail: Rect) {
    if (post.media is Media.Link || post.media == Media.None) {
        onEvent(FeedEvent.OpenPost(post, inline = false))
    } else {
        onEvent(FeedEvent.OpenMedia(post, origin = MediaOrigin(thumbnail.left, thumbnail.top, thumbnail.width, thumbnail.height)))
    }
}

private fun previewUrl(media: Media): String? = when (media) {
    is Media.Image -> media.previewUrl ?: media.url
    is Media.Gallery -> media.images.firstOrNull()?.let { it.previewUrl ?: it.url }
    is Media.Video -> media.posterUrl
    is Media.Link -> media.previewUrl
    is Media.Hosted -> media.previewUrl
    Media.None -> null
}

private fun fullUrl(media: Media): String? = when (media) {
    is Media.Image -> media.url
    is Media.Gallery -> media.images.firstOrNull()?.url
    is Media.Video -> media.posterUrl
    is Media.Hosted -> media.previewUrl
    else -> null
}

private fun aspectOf(media: Media): Float {
    val (w, h) = when (media) {
        is Media.Image -> media.width to media.height
        is Media.Gallery -> media.images.firstOrNull()?.let { it.width to it.height } ?: (0 to 0)
        is Media.Video -> media.width to media.height
        is Media.Hosted -> media.width to media.height
        else -> 0 to 0
    }
    return if (w > 0 && h > 0) w.toFloat() / h else 16f / 9f
}

/** Which feed video plays inline and which one (if any) has its sound on. */
@Immutable
data class FeedPlayback(
    val activeId: String?,
    val unmutedId: String?,
    val showProgress: Boolean,
    val onToggleMute: (postId: String) -> Unit,
)

/**
 * The id of the video post whose row is closest to the middle of the list viewport, or null when autoplay
 * is off (or set to Wi-Fi only while on a metered network) or the feed uses compact rows (thumbnails only). Blurred posts are skipped by the row itself.
 */
@Composable
private fun rememberActiveVideoId(state: FeedState, listState: LazyListState): State<String?> {
    val videoIds = remember(state.posts) { state.posts.filter { it.media is Media.Video }.mapTo(HashSet<Any>()) { it.id } }
    val enabled = state.appearance.autoplayMedia.allows(rememberOnUnmeteredNetwork()) && state.layout == PostLayout.Large
    return remember(videoIds, enabled) {
        derivedStateOf {
            if (!enabled || videoIds.isEmpty()) return@derivedStateOf null
            val info = listState.layoutInfo
            val center = (info.viewportStartOffset + info.viewportEndOffset) / 2
            info.visibleItemsInfo
                .filter { it.key in videoIds }
                .minByOrNull { abs(it.offset + it.size / 2 - center) }
                ?.key as? String
        }
    }
}

private fun Media.Video.toVideoSource() = VideoSource(url = url, hlsUrl = hlsUrl, isGif = isGif)
