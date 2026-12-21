package com.jassycliq.orbit.feature.profile

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jassycliq.orbit.core.designsystem.components.PeekableMedia
import com.jassycliq.orbit.core.designsystem.components.RemoteImage
import com.jassycliq.orbit.core.designsystem.components.SwipeAction
import com.jassycliq.orbit.core.designsystem.components.SwipeActions
import com.jassycliq.orbit.core.designsystem.components.tint
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.designsystem.theme.OrbitColors
import com.jassycliq.orbit.core.model.Media
import com.jassycliq.orbit.core.model.Post
import com.jassycliq.orbit.core.model.ProfileItem
import com.jassycliq.orbit.core.model.ProfileSort
import com.jassycliq.orbit.core.model.TimeRange
import com.jassycliq.orbit.core.model.UserProfile
import com.jassycliq.orbit.core.model.VoteDirection
import com.jassycliq.orbit.core.model.compactCount
import com.jassycliq.orbit.core.model.relativeAge
import com.jassycliq.orbit.data.settings.AppearanceSettings
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

@Composable
fun ProfileListPane(state: ProfileState, listState: LazyListState, twoPane: Boolean, modifier: Modifier = Modifier) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val snackbar = remember { SnackbarHostState() }
    val refreshState = rememberPullToRefreshState()
    val uriHandler = LocalUriHandler.current
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            state.eventSink(ProfileEvent.MessageShown)
        }
    }
    // Infinite scroll: ask for the next page when the last few rows come into view.
    val nearEnd by remember {
        derivedStateOf {
            val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            last >= listState.layoutInfo.totalItemsCount - 6
        }
    }
    LaunchedEffect(nearEnd, state.items.size) {
        if (nearEnd && state.items.isNotEmpty() && !state.endReached) state.eventSink(ProfileEvent.LoadMore)
    }

    Scaffold(
        modifier = modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text("u/${state.username}", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                subtitle = { Text(sortLabel(state)) },
                navigationIcon = {
                    IconButton(onClick = { state.eventSink(ProfileEvent.Back) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                },
                actions = {
                    if (state.section.sortable) {
                        ProfileSortMenu { sort, time -> state.eventSink(ProfileEvent.ChangeSort(sort, time)) }
                    }
                    IconButton(onClick = { uriHandler.openUri("https://www.reddit.com/user/${state.username}") }) {
                        Icon(Icons.Filled.AccountCircle, "Open profile in browser")
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { state.eventSink(ProfileEvent.Refresh) },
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
                item(key = "header") { ProfileHeader(state.username, state.profile) }
                item(key = "sections") {
                    val index = state.sections.indexOf(state.section).coerceAtLeast(0)
                    PrimaryScrollableTabRow(selectedTabIndex = index, edgePadding = Dimens.pagePadding) {
                        state.sections.forEach { section ->
                            Tab(
                                selected = section == state.section,
                                onClick = { state.eventSink(ProfileEvent.SelectSection(section)) },
                                text = { Text(section.label) },
                            )
                        }
                    }
                }
                when {
                    state.isLoading -> item(key = "loading") { CenteredBox { LoadingIndicator() } }
                    state.error != null && state.items.isEmpty() -> item(key = "error") {
                        CenteredBox {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(state.error.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                TextButton(onClick = { state.eventSink(ProfileEvent.Refresh) }) { Text("Retry") }
                            }
                        }
                    }
                    state.items.isEmpty() -> item(key = "empty") {
                        CenteredBox {
                            Text(
                                "Nothing ${state.section.label.lowercase()} yet",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    else -> items(state.items, key = { it.fullname }) { item ->
                        val selected = twoPane && when (item) {
                            is ProfileItem.PostItem -> state.selectedPost?.postId == item.post.id
                            is ProfileItem.CommentItem -> state.selectedPost?.postId == item.comment.postId
                        }
                        when (item) {
                            is ProfileItem.PostItem ->
                                ProfilePostRow(item, state.appearance, selected, twoPane, state.eventSink)
                            is ProfileItem.CommentItem ->
                                ProfileCommentRow(item, selected, twoPane, state.eventSink)
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainerHighest)
                    }
                }
                if (state.isAppending) {
                    item(key = "appending") { CenteredBox { LoadingIndicator() } }
                }
            }
        }
    }
}

@OptIn(ExperimentalTime::class)
@Composable
fun ProfileHeader(username: String, profile: UserProfile?, modifier: Modifier = Modifier) {
    val now = Clock.System.now().epochSeconds
    Card(
        modifier.fillMaxWidth().padding(Dimens.pagePadding),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Row(
            Modifier.padding(Dimens.space16),
            horizontalArrangement = Arrangement.spacedBy(Dimens.space16),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (profile?.iconUrl != null) {
                RemoteImage(profile.iconUrl, contentDescription = null, modifier = Modifier.size(64.dp).clip(CircleShape))
            } else {
                Icon(Icons.Filled.AccountCircle, null, Modifier.size(64.dp), tint = MaterialTheme.colorScheme.primary)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.space4)) {
                Text("u/${profile?.name ?: username}", style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (profile != null) {
                    if (profile.isSuspended) {
                        Text("Suspended", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error)
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.space16)) {
                            KarmaStat(profile.postKarma, "post karma")
                            KarmaStat(profile.commentKarma, "comment karma")
                            KarmaStat(null, "${relativeAge(profile.createdUtcSeconds, now)} old")
                        }
                    }
                    if (profile.description.isNotBlank()) {
                        Text(profile.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun KarmaStat(value: Int?, label: String) {
    Column {
        if (value != null) Text(compactCount(value), style = MaterialTheme.typography.titleMedium)
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Apollo's default Profile Posts swipes: right = upvote (long: downvote), left = reply (long: save). */
@Composable
fun ProfilePostRow(
    item: ProfileItem.PostItem,
    appearance: AppearanceSettings,
    selected: Boolean,
    twoPane: Boolean,
    onEvent: (ProfileEvent) -> Unit,
) {
    val post = item.post
    SwipeActions(
        leadingShort = SwipeAction(Icons.Filled.KeyboardArrowUp, "Upvote", OrbitColors.Upvote) {
            onEvent(ProfileEvent.Vote(item, item.vote.toggled(VoteDirection.Up)))
        },
        leadingLong = SwipeAction(Icons.Filled.KeyboardArrowDown, "Downvote", OrbitColors.Downvote) {
            onEvent(ProfileEvent.Vote(item, item.vote.toggled(VoteDirection.Down)))
        },
        trailingShort = SwipeAction(Icons.Filled.Edit, "Reply", OrbitColors.Reply) { onEvent(ProfileEvent.OpenPost(post, inline = false)) },
        trailingLong = SwipeAction(Icons.Filled.Star, if (item.isSaved) "Unsave" else "Save", OrbitColors.Save) {
            onEvent(ProfileEvent.ToggleSave(item))
        },
    ) {
        Surface(
            color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth().clickable { onEvent(ProfileEvent.OpenPost(post, inline = twoPane)) },
        ) {
            Row(
                Modifier.padding(start = Dimens.pagePadding, top = Dimens.space12, bottom = Dimens.space12),
                horizontalArrangement = Arrangement.spacedBy(Dimens.space12),
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.space4)) {
                    Text(post.title, style = MaterialTheme.typography.titleSmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    ItemMeta(post.subreddit, post.author, post.createdUtcSeconds) { onEvent(ProfileEvent.OpenSubreddit(post.subreddit)) }
                    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.space12)) {
                        Text(compactCount(post.score), style = MaterialTheme.typography.labelMedium, color = post.vote.tint(MaterialTheme.colorScheme.onSurfaceVariant))
                        Text("${compactCount(post.commentCount)} comments", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (item.isSaved) Text("Saved", style = MaterialTheme.typography.labelMedium, color = OrbitColors.Save)
                        if (item.isHidden) Text("Hidden", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                val thumb = post.thumbnailUrl ?: previewUrl(post.media)
                if (thumb != null) {
                    PeekableMedia(peekUrl = fullUrl(post.media) ?: thumb, onOpen = { openMedia(post, onEvent) }) {
                        RemoteImage(
                            url = thumb,
                            contentDescription = null,
                            blurred = (post.isNsfw && appearance.blurNsfw) || (post.isSpoiler && appearance.blurSpoilers),
                            modifier = Modifier.size(Dimens.compactThumbnail).clip(MaterialTheme.shapes.medium),
                        )
                    }
                }
                ItemMenu(item, onEvent)
            }
        }
    }
}

/** Apollo's default Profile Comments swipes: right = upvote (long: downvote), left = save (long: reply). */
@Composable
fun ProfileCommentRow(item: ProfileItem.CommentItem, selected: Boolean, twoPane: Boolean, onEvent: (ProfileEvent) -> Unit) {
    val comment = item.comment
    SwipeActions(
        leadingShort = SwipeAction(Icons.Filled.KeyboardArrowUp, "Upvote", OrbitColors.Upvote) {
            onEvent(ProfileEvent.Vote(item, item.vote.toggled(VoteDirection.Up)))
        },
        leadingLong = SwipeAction(Icons.Filled.KeyboardArrowDown, "Downvote", OrbitColors.Downvote) {
            onEvent(ProfileEvent.Vote(item, item.vote.toggled(VoteDirection.Down)))
        },
        trailingShort = SwipeAction(Icons.Filled.Star, if (item.isSaved) "Unsave" else "Save", OrbitColors.Save) {
            onEvent(ProfileEvent.ToggleSave(item))
        },
        trailingLong = SwipeAction(Icons.Filled.Edit, "Reply", OrbitColors.Reply) { onEvent(ProfileEvent.OpenComment(comment, inline = false)) },
    ) {
        Surface(
            color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth().clickable { onEvent(ProfileEvent.OpenComment(comment, inline = twoPane)) },
        ) {
            Row(Modifier.padding(start = Dimens.pagePadding, top = Dimens.space12, bottom = Dimens.space12)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.space4)) {
                    Text(
                        comment.postTitle,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    ItemMeta(comment.subreddit, comment.author, comment.createdUtcSeconds) { onEvent(ProfileEvent.OpenSubreddit(comment.subreddit)) }
                    Text(comment.body, style = MaterialTheme.typography.bodyMedium, maxLines = 8, overflow = TextOverflow.Ellipsis)
                    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.space12)) {
                        Text(compactCount(comment.score), style = MaterialTheme.typography.labelMedium, color = comment.vote.tint(MaterialTheme.colorScheme.onSurfaceVariant))
                        if (item.isSaved) Text("Saved", style = MaterialTheme.typography.labelMedium, color = OrbitColors.Save)
                    }
                }
                ItemMenu(item, onEvent)
            }
        }
    }
}

@OptIn(ExperimentalTime::class)
@Composable
private fun ItemMeta(subreddit: String, author: String, createdUtcSeconds: Long, onSubredditClick: () -> Unit) {
    val now = Clock.System.now().epochSeconds
    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.space4), verticalAlignment = Alignment.CenterVertically) {
        Text(
            "r/$subreddit",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.clickable(onClick = onSubredditClick),
        )
        Text(
            "· u/$author · ${relativeAge(createdUtcSeconds, now)}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Post/comment ••• menu. Toggle rows flip their label (Save ↔ Unsave, Hide ↔ Unhide). */
@Composable
private fun ItemMenu(item: ProfileItem, onEvent: (ProfileEvent) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current
    Box {
        IconButton(onClick = { open = true }) { Icon(Icons.Filled.MoreVert, "More") }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text(if (item.vote == VoteDirection.Up) "Undo upvote" else "Upvote") },
                onClick = { open = false; onEvent(ProfileEvent.Vote(item, item.vote.toggled(VoteDirection.Up))) },
            )
            DropdownMenuItem(
                text = { Text(if (item.vote == VoteDirection.Down) "Undo downvote" else "Downvote") },
                onClick = { open = false; onEvent(ProfileEvent.Vote(item, item.vote.toggled(VoteDirection.Down))) },
            )
            DropdownMenuItem(
                text = { Text(if (item.isSaved) "Unsave" else "Save") },
                onClick = { open = false; onEvent(ProfileEvent.ToggleSave(item)) },
            )
            if (item is ProfileItem.PostItem) {
                DropdownMenuItem(
                    text = { Text(if (item.isHidden) "Unhide" else "Hide") },
                    onClick = { open = false; onEvent(ProfileEvent.ToggleHidden(item)) },
                )
            }
            val (subreddit, permalink) = when (item) {
                is ProfileItem.PostItem -> item.post.subreddit to item.post.permalink
                is ProfileItem.CommentItem -> item.comment.subreddit to item.comment.permalink
            }
            DropdownMenuItem(text = { Text("Go to r/$subreddit") }, onClick = { open = false; onEvent(ProfileEvent.OpenSubreddit(subreddit)) })
            DropdownMenuItem(text = { Text("Open in browser") }, onClick = { open = false; uriHandler.openUri("https://www.reddit.com$permalink") })
        }
    }
}

@Composable
private fun ProfileSortMenu(onSelect: (ProfileSort, TimeRange?) -> Unit) {
    var open by remember { mutableStateOf(false) }
    var timeFor by remember { mutableStateOf<ProfileSort?>(null) }
    Box {
        TextButton(onClick = { open = true }) { Text("Sort") }
        DropdownMenu(expanded = open, onDismissRequest = { open = false; timeFor = null }) {
            val pending = timeFor
            if (pending == null) {
                ProfileSort.entries.forEach { sort ->
                    DropdownMenuItem(
                        text = { Text(sort.label) },
                        onClick = { if (sort.supportsTimeRange) timeFor = sort else { open = false; onSelect(sort, null) } },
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

@Composable
private fun CenteredBox(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxWidth().padding(Dimens.space24), contentAlignment = Alignment.Center) { content() }
}

private fun sortLabel(state: ProfileState): String {
    if (!state.section.sortable) return state.section.label
    val time = state.timeRange
    val sort = if (time != null && state.sort.supportsTimeRange) "${state.sort.label} · ${time.label}" else state.sort.label
    return "${state.section.label} · $sort"
}

private fun openMedia(post: Post, onEvent: (ProfileEvent) -> Unit) {
    if (post.media is Media.Link || post.media == Media.None) onEvent(ProfileEvent.OpenPost(post, inline = false)) else onEvent(ProfileEvent.OpenMedia(post))
}

private fun previewUrl(media: Media): String? = when (media) {
    is Media.Image -> media.previewUrl ?: media.url
    is Media.Gallery -> media.images.firstOrNull()?.let { it.previewUrl ?: it.url }
    is Media.Video -> media.posterUrl
    is Media.Link -> media.previewUrl
    Media.None -> null
}

private fun fullUrl(media: Media): String? = when (media) {
    is Media.Image -> media.url
    is Media.Gallery -> media.images.firstOrNull()?.url
    is Media.Video -> media.posterUrl
    else -> null
}
