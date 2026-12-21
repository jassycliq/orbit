package com.jassycliq.orbit.feature.profile

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.ListItem
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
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
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.jassycliq.orbit.core.designsystem.components.rememberShareText
import com.jassycliq.orbit.core.designsystem.components.tint
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.designsystem.theme.OrbitColors
import com.jassycliq.orbit.core.model.Friend
import com.jassycliq.orbit.core.model.Media
import com.jassycliq.orbit.core.model.Post
import com.jassycliq.orbit.core.model.ProfileItem
import com.jassycliq.orbit.core.model.ProfileSection
import com.jassycliq.orbit.core.model.ProfileSort
import com.jassycliq.orbit.core.model.SavedCategories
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
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            state.eventSink(ProfileEvent.MessageShown)
        }
    }
    // Apollo's "Saved!" toast carries a button to file the item under a category.
    LaunchedEffect(state.savedPrompt) {
        state.savedPrompt?.let { fullname ->
            val result = snackbar.showSnackbar("Saved!", actionLabel = "Category", duration = SnackbarDuration.Short)
            if (result == SnackbarResult.ActionPerformed) state.eventSink(ProfileEvent.PickCategory(fullname))
            state.eventSink(ProfileEvent.SavedPromptShown)
        }
    }
    ProfileDialogs(state)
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
                    ProfileMoreMenu(state)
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
                if (state.section == ProfileSection.Saved && state.categories.isNotEmpty()) {
                    item(key = "categories") { CategoryFilterRow(state.categories, state.categoryFilter, state.eventSink) }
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
                    state.section == ProfileSection.Friends && state.friends.isNotEmpty() ->
                        items(state.friends, key = { "friend_${it.name}" }) { friend ->
                            FriendRow(friend, state.eventSink)
                            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainerHighest)
                        }
                    state.items.isEmpty() -> item(key = "empty") {
                        CenteredBox {
                            Text(
                                emptyLabel(state),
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
                                ProfilePostRow(item, state.appearance, selected, twoPane, state.categoryOf[item.fullname], state.eventSink)
                            is ProfileItem.CommentItem ->
                                ProfileCommentRow(item, selected, twoPane, state.categoryOf[item.fullname], state.eventSink)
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
                    val badges = listOfNotNull(
                        "Blocked".takeIf { profile.isBlocked },
                        "Friend".takeIf { profile.isFriend },
                        "Following".takeIf { profile.isFollowing },
                    )
                    if (badges.isNotEmpty()) {
                        Text(
                            badges.joinToString(" · "),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (profile.isBlocked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        )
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
    category: String?,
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
                        if (item.isSaved) SavedLabel(category)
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
fun ProfileCommentRow(
    item: ProfileItem.CommentItem,
    selected: Boolean,
    twoPane: Boolean,
    category: String?,
    onEvent: (ProfileEvent) -> Unit,
) {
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
                        if (item.isSaved) SavedLabel(category)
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
            if (item.isSaved) {
                DropdownMenuItem(
                    text = { Text("Saved category…") },
                    onClick = { open = false; onEvent(ProfileEvent.PickCategory(item.fullname)) },
                )
            }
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
    if (state.section == ProfileSection.Saved) return listOfNotNull(state.section.label, state.categoryFilter).joinToString(" · ")
    if (!state.section.sortable) return state.section.label
    val time = state.timeRange
    val sort = if (time != null && state.sort.supportsTimeRange) "${state.sort.label} · ${time.label}" else state.sort.label
    return "${state.section.label} · $sort"
}

private fun emptyLabel(state: ProfileState): String = when {
    state.section == ProfileSection.Friends -> "No friends yet"
    state.section == ProfileSection.RecentlyRead -> "Posts you open show up here"
    state.categoryFilter != null -> "Nothing saved in ${state.categoryFilter}"
    else -> "Nothing ${state.section.label.lowercase()} yet"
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

/**
 * The profile ••• menu (Apollo's ProfileMoreMenu). On someone else's profile, when signed in: Message, Follow,
 * Add Friend and Block, each flipping its label once done. Share and Open in browser are always there.
 */
@Composable
private fun ProfileMoreMenu(state: ProfileState) {
    var open by remember { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current
    val share = rememberShareText()
    val profile = state.profile
    val link = "https://www.reddit.com/user/${profile?.name ?: state.username}"
    Box {
        IconButton(onClick = { open = true }) { Icon(Icons.Filled.MoreVert, "More") }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            if (!state.isSelf && state.isSignedIn && profile != null && !profile.isSuspended) {
                DropdownMenuItem(
                    text = { Text("Private message") },
                    leadingIcon = { Icon(Icons.Filled.Email, null) },
                    enabled = !profile.isBlocked,
                    onClick = { open = false; state.eventSink(ProfileEvent.ComposeMessage) },
                )
                DropdownMenuItem(
                    text = { Text(if (profile.isFollowing) "Unfollow" else "Follow") },
                    leadingIcon = { Icon(Icons.Filled.Notifications, null) },
                    onClick = { open = false; state.eventSink(ProfileEvent.ToggleFollow) },
                )
                DropdownMenuItem(
                    text = { Text(if (profile.isFriend) "Remove friend" else "Add friend") },
                    leadingIcon = { Icon(Icons.Filled.Face, null) },
                    enabled = !profile.isBlocked,
                    onClick = { open = false; state.eventSink(ProfileEvent.ToggleFriend) },
                )
                DropdownMenuItem(
                    text = { Text(if (profile.isBlocked) "Unblock" else "Block") },
                    leadingIcon = { Icon(Icons.Filled.Lock, null) },
                    onClick = { open = false; state.eventSink(ProfileEvent.ToggleBlock) },
                )
                HorizontalDivider()
            }
            DropdownMenuItem(
                text = { Text("Share") },
                leadingIcon = { Icon(Icons.Filled.Share, null) },
                onClick = {
                    open = false
                    if (share(link)) state.eventSink(ProfileEvent.ShowMessage("Link copied"))
                },
            )
            DropdownMenuItem(
                text = { Text("Open in browser") },
                leadingIcon = { Icon(Icons.Filled.AccountCircle, null) },
                onClick = { open = false; uriHandler.openUri(link) },
            )
        }
    }
}

@Composable
private fun ProfileDialogs(state: ProfileState) {
    when (val dialog = state.dialog) {
        null -> Unit
        is ProfileDialog.Message -> MessageDialog(state.profile?.name ?: state.username, dialog.sending, state.eventSink)
        ProfileDialog.ConfirmBlock -> AlertDialog(
            onDismissRequest = { state.eventSink(ProfileEvent.DismissDialog) },
            title = { Text("Block u/${state.profile?.name ?: state.username}?") },
            text = { Text("You won't see their posts, comments or messages, and they can't message you.") },
            confirmButton = {
                TextButton(
                    onClick = { state.eventSink(ProfileEvent.ConfirmBlock) },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text("Block") }
            },
            dismissButton = { TextButton(onClick = { state.eventSink(ProfileEvent.DismissDialog) }) { Text("Cancel") } },
        )
        is ProfileDialog.CategoryPicker ->
            CategoryPickerDialog(dialog.fullname, state.categories, state.categoryOf[dialog.fullname], state.eventSink)
    }
}

@Composable
private fun MessageDialog(username: String, sending: Boolean, onEvent: (ProfileEvent) -> Unit) {
    var subject by rememberSaveable { mutableStateOf("") }
    var body by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = { onEvent(ProfileEvent.DismissDialog) },
        title = { Text("Message u/$username") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.space12)) {
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it.take(MAX_SUBJECT) },
                    label = { Text("Subject") },
                    singleLine = true,
                    enabled = !sending,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("Message") },
                    minLines = 4,
                    maxLines = 10,
                    enabled = !sending,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            if (sending) {
                LoadingIndicator(Modifier.size(40.dp))
            } else {
                TextButton(
                    enabled = subject.isNotBlank() && body.isNotBlank(),
                    onClick = { onEvent(ProfileEvent.SendMessage(subject, body)) },
                ) { Text("Send") }
            }
        },
        dismissButton = {
            TextButton(enabled = !sending, onClick = { onEvent(ProfileEvent.DismissDialog) }) { Text("Cancel") }
        },
    )
}

/** Pick a category for a saved item, make a new one, or delete one (its items stay saved). */
@Composable
private fun CategoryPickerDialog(fullname: String, categories: List<String>, current: String?, onEvent: (ProfileEvent) -> Unit) {
    var newName by rememberSaveable { mutableStateOf("") }
    val normalized = SavedCategories.normalize(newName)
    AlertDialog(
        onDismissRequest = { onEvent(ProfileEvent.DismissDialog) },
        title = { Text("Saved category") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                CategoryOption("None", selected = current == null) { onEvent(ProfileEvent.AssignCategory(fullname, null)) }
                categories.forEach { category ->
                    CategoryOption(
                        category,
                        selected = current.equals(category, ignoreCase = true),
                        onDelete = { onEvent(ProfileEvent.DeleteCategory(category)) },
                    ) { onEvent(ProfileEvent.AssignCategory(fullname, category)) }
                }
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it.take(SavedCategories.MAX_LENGTH) },
                    label = { Text("New category") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(top = Dimens.space12),
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = normalized != null,
                onClick = { onEvent(ProfileEvent.AssignCategory(fullname, normalized)) },
            ) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = { onEvent(ProfileEvent.DismissDialog) }) { Text("Cancel") } },
    )
}

@Composable
private fun CategoryOption(label: String, selected: Boolean, onDelete: (() -> Unit)? = null, onSelect: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).clickable(onClick = onSelect),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = onSelect)
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (onDelete != null) {
            IconButton(onClick = onDelete) { Icon(Icons.Filled.Delete, "Delete $label") }
        }
    }
}

/** Filters the Saved list by category, "All" first. */
@Composable
private fun CategoryFilterRow(categories: List<String>, selected: String?, onEvent: (ProfileEvent) -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = Dimens.pagePadding, vertical = Dimens.space8),
        horizontalArrangement = Arrangement.spacedBy(Dimens.space8),
    ) {
        FilterChip(selected = selected == null, onClick = { onEvent(ProfileEvent.FilterCategory(null)) }, label = { Text("All") })
        categories.forEach { category ->
            FilterChip(
                selected = selected.equals(category, ignoreCase = true),
                onClick = { onEvent(ProfileEvent.FilterCategory(category)) },
                label = { Text(category) },
            )
        }
    }
}

@OptIn(ExperimentalTime::class)
@Composable
private fun FriendRow(friend: Friend, onEvent: (ProfileEvent) -> Unit) {
    val now = Clock.System.now().epochSeconds
    ListItem(
        headlineContent = { Text("u/${friend.name}") },
        supportingContent = if (friend.sinceUtcSeconds > 0) {
            { Text("Friends for ${relativeAge(friend.sinceUtcSeconds, now)}") }
        } else {
            null
        },
        leadingContent = { Icon(Icons.Filled.Face, null, tint = MaterialTheme.colorScheme.primary) },
        trailingContent = {
            IconButton(onClick = { onEvent(ProfileEvent.RemoveFriend(friend.name)) }) {
                Icon(Icons.Filled.Close, "Remove u/${friend.name} from friends")
            }
        },
        modifier = Modifier.clickable { onEvent(ProfileEvent.OpenUser(friend.name)) },
    )
}

@Composable
private fun SavedLabel(category: String?) {
    Text(
        if (category != null) "Saved · $category" else "Saved",
        style = MaterialTheme.typography.labelMedium,
        color = OrbitColors.Save,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

private const val MAX_SUBJECT = 100
