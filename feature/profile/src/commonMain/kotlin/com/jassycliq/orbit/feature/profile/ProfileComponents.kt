package com.jassycliq.orbit.feature.profile

import androidx.compose.foundation.layout.Box
import com.jassycliq.orbit.core.media.PreloadVideo
import com.jassycliq.orbit.core.media.rememberOnUnmeteredNetwork
import com.jassycliq.orbit.core.media.videoInFlight
import com.jassycliq.orbit.core.media.warmVideoOnPress
import com.jassycliq.orbit.core.designsystem.components.swipeActionOf
import com.jassycliq.orbit.core.model.SwipeCommand
import com.jassycliq.orbit.core.model.SwipeList
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import com.jassycliq.orbit.core.designsystem.components.keyboardCursor
import com.jassycliq.orbit.core.designsystem.components.rememberKeyboardList
import com.jassycliq.orbit.core.keyboard.KeyCommand
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.jassycliq.orbit.core.designsystem.resources.delete_post_text
import com.jassycliq.orbit.core.designsystem.resources.delete_comment_title
import com.jassycliq.orbit.core.designsystem.resources.action_edit
import com.jassycliq.orbit.core.designsystem.resources.action_delete
import com.jassycliq.orbit.core.designsystem.components.throttledCombinedClickable
import com.jassycliq.orbit.core.designsystem.components.ownPostActions
import com.jassycliq.orbit.core.designsystem.components.OwnPostAction
import com.jassycliq.orbit.core.designsystem.components.DeletePostDialog
import com.jassycliq.orbit.core.designsystem.components.ActionSheet
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Delete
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jassycliq.orbit.core.designsystem.components.OrbitTextLink
import com.jassycliq.orbit.core.designsystem.components.ActionSheetButton
import com.jassycliq.orbit.core.designsystem.components.EmptyState
import com.jassycliq.orbit.core.designsystem.components.ErrorState
import com.jassycliq.orbit.core.designsystem.components.OrbitAlertDialog
import com.jassycliq.orbit.core.designsystem.components.OrbitCard
import com.jassycliq.orbit.core.designsystem.components.OrbitCardTone
import com.jassycliq.orbit.core.designsystem.components.OrbitDivider
import com.jassycliq.orbit.core.designsystem.components.OrbitDividerStyle
import com.jassycliq.orbit.core.designsystem.components.OrbitFilterChip
import com.jassycliq.orbit.core.designsystem.components.OrbitIconButton
import com.jassycliq.orbit.core.designsystem.components.OrbitListItem
import com.jassycliq.orbit.core.designsystem.components.OrbitLoadingRow
import com.jassycliq.orbit.core.designsystem.components.OrbitPullToRefresh
import com.jassycliq.orbit.core.designsystem.components.OrbitScaffold
import com.jassycliq.orbit.core.designsystem.components.OrbitTabRow
import com.jassycliq.orbit.core.designsystem.components.OrbitTextField
import com.jassycliq.orbit.core.designsystem.components.OrbitTopBar
import com.jassycliq.orbit.core.designsystem.components.OrbitTopBarSize
import com.jassycliq.orbit.core.designsystem.components.PeekableMedia
import com.jassycliq.orbit.core.designsystem.components.RemoteImage
import com.jassycliq.orbit.core.designsystem.components.SavedCategoryDialog
import com.jassycliq.orbit.core.designsystem.components.FlightFit
import com.jassycliq.orbit.core.designsystem.components.SharedRow
import com.jassycliq.orbit.core.designsystem.components.SharedRowElement
import com.jassycliq.orbit.core.designsystem.components.SheetAction
import com.jassycliq.orbit.core.designsystem.components.SortSheetButton
import com.jassycliq.orbit.core.designsystem.components.SwipeAction
import com.jassycliq.orbit.core.designsystem.components.SwipeActions
import com.jassycliq.orbit.core.designsystem.components.icon
import com.jassycliq.orbit.core.designsystem.components.label
import com.jassycliq.orbit.core.designsystem.components.orbitSharedBounds
import com.jassycliq.orbit.core.designsystem.components.rememberOrbitTopBarScroll
import com.jassycliq.orbit.core.designsystem.components.rememberShareText
import com.jassycliq.orbit.core.designsystem.components.tint
import com.jassycliq.orbit.core.designsystem.resources.Res as DsRes
import com.jassycliq.orbit.core.designsystem.resources.action_block
import com.jassycliq.orbit.core.designsystem.resources.action_cancel
import com.jassycliq.orbit.core.designsystem.resources.action_category
import com.jassycliq.orbit.core.designsystem.resources.action_downvote
import com.jassycliq.orbit.core.designsystem.resources.action_go_to_subreddit
import com.jassycliq.orbit.core.designsystem.resources.action_hide
import com.jassycliq.orbit.core.designsystem.resources.action_more
import com.jassycliq.orbit.core.designsystem.resources.action_open_in_browser
import com.jassycliq.orbit.core.designsystem.resources.action_reply
import com.jassycliq.orbit.core.designsystem.resources.action_save
import com.jassycliq.orbit.core.designsystem.resources.action_send
import com.jassycliq.orbit.core.designsystem.resources.action_share
import com.jassycliq.orbit.core.designsystem.resources.action_undo_downvote
import com.jassycliq.orbit.core.designsystem.resources.action_undo_upvote
import com.jassycliq.orbit.core.designsystem.resources.action_unhide
import com.jassycliq.orbit.core.designsystem.resources.action_unsave
import com.jassycliq.orbit.core.designsystem.resources.action_upvote
import com.jassycliq.orbit.core.designsystem.resources.comment_count
import com.jassycliq.orbit.core.designsystem.resources.saved
import com.jassycliq.orbit.core.designsystem.resources.sort_with_time_range
import com.jassycliq.orbit.core.designsystem.resources.toast_saved
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.designsystem.theme.OrbitColors
import com.jassycliq.orbit.core.designsystem.theme.animateListItem
import com.jassycliq.orbit.core.model.Friend
import com.jassycliq.orbit.core.model.Media
import com.jassycliq.orbit.core.model.Post
import com.jassycliq.orbit.core.model.ProfileItem
import com.jassycliq.orbit.core.model.ProfileSection
import com.jassycliq.orbit.core.model.SourceCapabilities
import com.jassycliq.orbit.core.model.SourceFeature
import com.jassycliq.orbit.core.model.UserProfile
import com.jassycliq.orbit.core.model.VoteDirection
import com.jassycliq.orbit.core.model.compactCount
import com.jassycliq.orbit.core.model.peekImageUrl
import com.jassycliq.orbit.core.model.posterlessStill
import com.jassycliq.orbit.core.model.rowThumbnailUrl
import com.jassycliq.orbit.core.model.relativeAge
import com.jassycliq.orbit.core.model.webUrlOf
import com.jassycliq.orbit.core.navigation.PostMediaKey
import com.jassycliq.orbit.core.navigation.PostPart
import com.jassycliq.orbit.core.navigation.PostPartKey
import com.jassycliq.orbit.core.navigation.UserNameKey
import com.jassycliq.orbit.data.settings.AppearanceSettings
import com.jassycliq.orbit.feature.profile.resources.Res
import com.jassycliq.orbit.feature.profile.resources.profile_account_age
import com.jassycliq.orbit.feature.profile.resources.profile_add_friend
import com.jassycliq.orbit.feature.profile.resources.profile_badge_blocked
import com.jassycliq.orbit.feature.profile.resources.profile_badge_following
import com.jassycliq.orbit.feature.profile.resources.profile_badge_friend
import com.jassycliq.orbit.feature.profile.resources.profile_block
import com.jassycliq.orbit.feature.profile.resources.profile_block_message
import com.jassycliq.orbit.feature.profile.resources.profile_block_title
import com.jassycliq.orbit.feature.profile.resources.profile_category_all
import com.jassycliq.orbit.feature.profile.resources.profile_comment_karma
import com.jassycliq.orbit.feature.profile.resources.profile_empty_category
import com.jassycliq.orbit.feature.profile.resources.profile_empty_friends
import com.jassycliq.orbit.feature.profile.resources.profile_empty_recently_read
import com.jassycliq.orbit.feature.profile.resources.profile_empty_section
import com.jassycliq.orbit.feature.profile.resources.profile_follow
import com.jassycliq.orbit.feature.profile.resources.profile_friends_for
import com.jassycliq.orbit.feature.profile.resources.profile_hidden
import com.jassycliq.orbit.feature.profile.resources.profile_label_pair
import com.jassycliq.orbit.feature.profile.resources.profile_link_copied
import com.jassycliq.orbit.feature.profile.resources.profile_message_body
import com.jassycliq.orbit.feature.profile.resources.profile_message_subject
import com.jassycliq.orbit.feature.profile.resources.profile_message_title
import com.jassycliq.orbit.feature.profile.resources.profile_post_karma
import com.jassycliq.orbit.feature.profile.resources.profile_private_message
import com.jassycliq.orbit.feature.profile.resources.profile_remove_friend
import com.jassycliq.orbit.feature.profile.resources.profile_remove_friend_named
import com.jassycliq.orbit.feature.profile.resources.profile_saved_category
import com.jassycliq.orbit.feature.profile.resources.profile_saved_in_category
import com.jassycliq.orbit.feature.profile.resources.profile_sheet_title
import com.jassycliq.orbit.feature.profile.resources.profile_suspended
import com.jassycliq.orbit.feature.profile.resources.profile_unblock
import com.jassycliq.orbit.feature.profile.resources.profile_unfollow
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun ProfileListPane(state: ProfileState, listState: LazyListState, twoPane: Boolean, modifier: Modifier = Modifier) {
    // Hardware keyboard: ↓/↑ walk the posts and comments (or friends), Return opens one, M opens a post's media.
    // Rows start after the header, the section tabs and (on Saved) the category filter.
    val firstRow = 2 + if (state.section == ProfileSection.Saved && state.categories.isNotEmpty()) 1 else 0
    val showsFriends = state.section == ProfileSection.Friends && state.friends.isNotEmpty()
    val rowCount = if (showsFriends) state.friends.size else state.items.size
    val keyboard = rememberKeyboardList(
        listState = listState,
        rows = if (state.isLoading) IntRange.EMPTY else firstRow until firstRow + rowCount,
        onOpen = { row ->
            if (showsFriends) {
                state.friends.getOrNull(row - firstRow)?.let { state.eventSink(ProfileEvent.OpenUser(it.name)) }
            } else {
                when (val item = state.items.getOrNull(row - firstRow)) {
                    is ProfileItem.PostItem -> state.eventSink(ProfileEvent.OpenPost(item.post, inline = twoPane))
                    is ProfileItem.CommentItem -> state.eventSink(ProfileEvent.OpenComment(item.comment, inline = twoPane))
                    null -> Unit
                }
            }
        },
        onOpenMedia = { row ->
            val post = (state.items.getOrNull(row - firstRow) as? ProfileItem.PostItem)?.post
            val opens = !showsFriends && post != null && post.media !is Media.Link && post.media != Media.None
            if (opens) state.eventSink(ProfileEvent.OpenMedia(post))
            opens
        },
        onCommand = { command -> command == KeyCommand.Refresh && true.also { state.eventSink(ProfileEvent.Refresh) } },
    )
    val scrollBehavior = rememberOrbitTopBarScroll()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            state.eventSink(ProfileEvent.MessageShown)
        }
    }
    // Apollo's "Saved!" toast carries a button to file the item under a category.
    LaunchedEffect(state.savedPrompt) {
        state.savedPrompt?.let { key ->
            val result = snackbar.showSnackbar(getString(DsRes.string.toast_saved), actionLabel = getString(DsRes.string.action_category), duration = SnackbarDuration.Short)
            if (result == SnackbarResult.ActionPerformed) state.eventSink(ProfileEvent.PickCategory(key))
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

    OrbitScaffold(
        modifier = modifier.fillMaxSize(),
        scrollBehavior = scrollBehavior,
        snackbar = snackbar,
        topBar = {
            OrbitTopBar(
                title = "u/${state.username}",
                subtitle = sortLabel(state),
                size = OrbitTopBarSize.Large,
                onNavigate = { state.eventSink(ProfileEvent.Back) },
                actions = {
                    if (state.section.sortable) {
                        SortSheetButton(
                            options = state.capabilities.profileSorts,
                            current = state.sort,
                            timeRanges = state.capabilities.timeRanges,
                            label = { it.label() },
                            icon = { it.icon },
                            currentTimeRange = state.timeRange,
                            needsTimeRange = { it.supportsTimeRange },
                            onSelect = { sort, time -> state.eventSink(ProfileEvent.ChangeSort(sort, time)) },
                        )
                    }
                    ProfileMoreMenu(state)
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        OrbitPullToRefresh(
            isRefreshing = state.isRefreshing,
            onRefresh = { state.eventSink(ProfileEvent.Refresh) },
            modifier = Modifier.padding(padding),
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().then(if (twoPane) Modifier else Modifier.widthIn(max = Dimens.contentMaxWidth)),
            ) {
                item(key = "header", content = { ProfileHeader(state.username, state.profile) })
                item(key = "sections") {
                    OrbitTabRow(
                        tabs = state.sections,
                        selected = state.section,
                        label = { it.label() },
                        onSelect = { state.eventSink(ProfileEvent.SelectSection(it)) },
                    )
                }
                if (state.section == ProfileSection.Saved && state.categories.isNotEmpty()) {
                    item(key = "categories", content = { CategoryFilterRow(state.categories, state.categoryFilter, state.eventSink) })
                }
                when {
                    state.isLoading -> item(key = "loading", content = { OrbitLoadingRow() })
                    state.error != null && state.items.isEmpty() -> item(
                        key = "error",
                        content = { ErrorState(state.error, onRetry = { state.eventSink(ProfileEvent.Refresh) }) },
                    )
                    state.section == ProfileSection.Friends && state.friends.isNotEmpty() ->
                        itemsIndexed(state.friends, key = { _, friend -> "friend_${friend.name}" }) { index, friend ->
                            Column(animateListItem().keyboardCursor(keyboard.isAt(firstRow + index))) {
                                FriendRow(friend, state.eventSink)
                                OrbitDivider(style = OrbitDividerStyle.ListRow)
                            }
                        }
                    state.items.isEmpty() -> item(key = "empty", content = { EmptyState(title = emptyLabel(state)) })
                    else -> itemsIndexed(state.items, key = { _, item -> item.ref.key }) { index, item ->
                        val selected = twoPane && when (item) {
                            is ProfileItem.PostItem -> state.selectedPost?.postId == item.post.id
                            is ProfileItem.CommentItem -> state.selectedPost?.postId == item.comment.postId
                        }
                        // Unsaving, hiding or deleting slides the rows below up instead of jumping.
                        Column(animateListItem().keyboardCursor(keyboard.isAt(firstRow + index))) {
                            when (item) {
                                is ProfileItem.PostItem ->
                                    ProfilePostRow(item, state.appearance, selected, twoPane, state.categoryOf[item.ref.key], state.capabilities, state.eventSink, me = state.me)
                                is ProfileItem.CommentItem ->
                                    ProfileCommentRow(item, selected, twoPane, state.categoryOf[item.ref.key], state.capabilities, state.eventSink, me = state.me)
                            }
                            OrbitDivider(style = OrbitDividerStyle.ListRow)
                        }
                    }
                }
                if (state.isAppending) {
                    item(key = "appending", content = { OrbitLoadingRow() })
                }
            }
        }
    }
}

@OptIn(ExperimentalTime::class)
@Composable
fun ProfileHeader(username: String, profile: UserProfile?, modifier: Modifier = Modifier) {
    val now = Clock.System.now().epochSeconds
    OrbitCard(modifier.fillMaxWidth().padding(Dimens.pagePadding), tone = OrbitCardTone.High) {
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
                Text(
                    "u/${profile?.name ?: username}",
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    // Where the tapped u/ name lands.
                    modifier = Modifier.orbitSharedBounds(UserNameKey(username)),
                )
                if (profile != null) {
                    if (profile.isSuspended) {
                        Text(stringResource(Res.string.profile_suspended), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error)
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.space16)) {
                            KarmaStat(profile.postKarma, stringResource(Res.string.profile_post_karma))
                            KarmaStat(profile.commentKarma, stringResource(Res.string.profile_comment_karma))
                            KarmaStat(null, stringResource(Res.string.profile_account_age, relativeAge(profile.createdUtcSeconds, now)))
                        }
                    }
                    val badges = listOfNotNull(
                        stringResource(Res.string.profile_badge_blocked).takeIf { profile.isBlocked },
                        stringResource(Res.string.profile_badge_friend).takeIf { profile.isFriend },
                        stringResource(Res.string.profile_badge_following).takeIf { profile.isFollowing },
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

/**
 * The Profile Posts swipes from Settings › Gestures (Apollo's default: right = upvote, long: downvote; left =
 * reply, long: save), each only where the source has it.
 */
@Composable
fun ProfilePostRow(
    item: ProfileItem.PostItem,
    appearance: AppearanceSettings,
    selected: Boolean,
    twoPane: Boolean,
    category: String?,
    capabilities: SourceCapabilities = SourceCapabilities.All,
    onEvent: (ProfileEvent) -> Unit,
    me: String? = null,
) {
    val post = item.post
    // The ••• sheet opens from the button and from a long-press anywhere on the row (media keeps its peek).
    var menuOpen by remember { mutableStateOf(false) }
    SwipeActions(
        list = SwipeList.ProfilePosts,
        actionFor = { command ->
            when (command) {
                SwipeCommand.Upvote -> swipeActionOf(command, onTrigger = { onEvent(ProfileEvent.Vote(item, item.vote.toggled(VoteDirection.Up))) }).takeIf { capabilities.canVote }
                SwipeCommand.Downvote -> swipeActionOf(command, onTrigger = { onEvent(ProfileEvent.Vote(item, item.vote.toggled(VoteDirection.Down))) }).takeIf { capabilities.canDownvote }
                SwipeCommand.Reply -> swipeActionOf(command, onTrigger = { onEvent(ProfileEvent.OpenPost(post, inline = false)) }).takeIf { capabilities.canComment }
                SwipeCommand.Save -> swipeActionOf(command, on = item.isSaved, onTrigger = { onEvent(ProfileEvent.ToggleSave(item)) }).takeIf { capabilities.canSave }
                SwipeCommand.Hide -> swipeActionOf(command, on = item.isHidden, onTrigger = { onEvent(ProfileEvent.ToggleHidden(item)) }).takeIf { capabilities.canHide }
                else -> null
            }
        },
    ) {
        Surface(
            color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth().throttledCombinedClickable(onLongClick = { menuOpen = true }) {
                onEvent(ProfileEvent.OpenPost(post, inline = twoPane))
            },
        ) {
            SharedRow(openInPane = if (twoPane) selected else null, card = PostPartKey(post.id, PostPart.Card)) {
                Row(
                    Modifier.padding(start = Dimens.pagePadding, top = Dimens.space12, bottom = Dimens.space12),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.space12),
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.space4)) {
                        SharedPart(post, PostPart.Title) {
                            Text(
                                post.title,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        ItemMeta(post.subreddit, post.author, post.createdUtcSeconds, post) { onEvent(ProfileEvent.OpenSubreddit(post.subreddit)) }
                        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.space12)) {
                            SharedPart(
                                post,
                                PostPart.Votes,
                                fit = FlightFit.Own,
                                content = { Text(compactCount(post.score), style = MaterialTheme.typography.labelMedium, color = post.vote.tint(MaterialTheme.colorScheme.onSurfaceVariant)) },
                            )
                            SharedPart(
                                post,
                                PostPart.CommentCount,
                                content = { Text(pluralStringResource(DsRes.plurals.comment_count, post.commentCount, compactCount(post.commentCount)), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) },
                            )
                            if (item.isSaved) SavedLabel(category)
                            if (item.isHidden) Text(stringResource(Res.string.profile_hidden), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    val thumb = post.media.rowThumbnailUrl(post.thumbnailUrl)
                    // Media with no poster shows a frame from the video or its host's cover.
                    val still = post.media.posterlessStill()
                    if (thumb != null || still != null) {
                        val blurred = (post.isNsfw && appearance.blurNsfw) || (post.isSpoiler && appearance.blurSpoilers)
                        // The row's video opens playing: its start is fetched with the row, its player built on the press.
                        if (!blurred && appearance.autoplayMedia.allows(rememberOnUnmeteredNetwork())) PreloadVideo(post.media)
                        PeekableMedia(
                            peekUrl = post.media.peekImageUrl() ?: thumb,
                            onOpen = { openMedia(post, onEvent) },
                            modifier = Modifier.warmVideoOnPress(post.media),
                        ) {
                            // A link's picture has no twin on the post page, so it goes to the link's card there.
                            val link = post.media is Media.Link
                            SharedRowElement(
                                key = if (link) PostPartKey(post.id, PostPart.Link) else PostMediaKey(post.id, blurred),
                                crossfade = FlightFit.Whole.takeIf { link },
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.size(Dimens.compactThumbnail).clip(MaterialTheme.shapes.medium),
                                content = { RemoteImage(url = thumb, contentDescription = null, blurred = blurred, still = still, modifier = Modifier.fillMaxSize().videoInFlight(post.media.takeIf { !blurred })) },
                            )
                        }
                    }
                    ItemMenu(item, capabilities, isMine = me != null && item.author.equals(me, ignoreCase = true), open = menuOpen, onOpenChange = { menuOpen = it }, onEvent = onEvent)
                }
            }
        }
    }
}

/**
 * A [part] of the row that the post's page shows too, in its own style: it flies there in a two-pane layout.
 * [post] is null in a comment's row, which opens a thread and has nothing in common with its header.
 */
@Composable
private fun SharedPart(post: Post?, part: PostPart, modifier: Modifier = Modifier, fit: FlightFit = FlightFit.Whole, content: @Composable () -> Unit) {
    if (post == null) Box(modifier, content = { content() }) else SharedRowElement(PostPartKey(post.id, part), modifier, crossfade = fit, content = content)
}

/**
 * The Profile Comments swipes from Settings › Gestures (Apollo's default: right = upvote, long: downvote; left
 * = save, long: reply), each only where the source has it.
 */
@Composable
fun ProfileCommentRow(
    item: ProfileItem.CommentItem,
    selected: Boolean,
    twoPane: Boolean,
    category: String?,
    capabilities: SourceCapabilities = SourceCapabilities.All,
    onEvent: (ProfileEvent) -> Unit,
    me: String? = null,
) {
    val comment = item.comment
    // The ••• sheet opens from the button and from a long-press anywhere on the row.
    var menuOpen by remember { mutableStateOf(false) }
    SwipeActions(
        list = SwipeList.ProfileComments,
        actionFor = { command ->
            when (command) {
                SwipeCommand.Upvote -> swipeActionOf(command, onTrigger = { onEvent(ProfileEvent.Vote(item, item.vote.toggled(VoteDirection.Up))) }).takeIf { capabilities.canVote }
                SwipeCommand.Downvote -> swipeActionOf(command, onTrigger = { onEvent(ProfileEvent.Vote(item, item.vote.toggled(VoteDirection.Down))) }).takeIf { capabilities.canDownvote }
                SwipeCommand.Save -> swipeActionOf(command, on = item.isSaved, onTrigger = { onEvent(ProfileEvent.ToggleSave(item)) }).takeIf { capabilities.canSave }
                SwipeCommand.Reply -> swipeActionOf(command, onTrigger = { onEvent(ProfileEvent.OpenComment(comment, inline = false)) }).takeIf { capabilities.canComment }
                else -> null
            }
        },
    ) {
        Surface(
            color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth().throttledCombinedClickable(onLongClick = { menuOpen = true }) {
                onEvent(ProfileEvent.OpenComment(comment, inline = twoPane))
            },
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
                ItemMenu(item, capabilities, isMine = me != null && item.author.equals(me, ignoreCase = true), open = menuOpen, onOpenChange = { menuOpen = it }, onEvent = onEvent)
            }
        }
    }
}

@OptIn(ExperimentalTime::class)
@Composable
private fun ItemMeta(subreddit: String, author: String, createdUtcSeconds: Long, post: Post? = null, onSubredditClick: () -> Unit) {
    val now = Clock.System.now().epochSeconds
    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.space4), verticalAlignment = Alignment.CenterVertically) {
        // Inline reach (AUDIT T2): a tap beside the link opens the item, not the subreddit.
        OrbitTextLink(text = "r/$subreddit", textFrame = { text -> SharedPart(post, PostPart.Community, content = text) }, onClick = onSubredditClick)
        SharedPart(post, PostPart.Author, Modifier.weight(1f, fill = false)) {
            Text(
                "· u/$author",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        SharedPart(post, PostPart.Age) {
            Text(
                "· ${relativeAge(createdUtcSeconds, now)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

private val ProfileItem.author: String
    get() = when (this) {
        is ProfileItem.PostItem -> post.author
        is ProfileItem.CommentItem -> comment.author
    }

/**
 * Post/comment ••• sheet, from its button or a long-press on the row. Toggle rows flip their label (Save ↔
 * Unsave, Hide ↔ Unhide); your own items add Edit, Mark NSFW / Spoiler (posts) and Delete.
 */
@Composable
private fun ItemMenu(
    item: ProfileItem,
    capabilities: SourceCapabilities,
    isMine: Boolean,
    open: Boolean,
    onOpenChange: (Boolean) -> Unit,
    onEvent: (ProfileEvent) -> Unit,
) {
    SharedPart(
        (item as? ProfileItem.PostItem)?.post,
        PostPart.Menu,
        content = { OrbitIconButton(onClick = { onOpenChange(true) }, content = { Icon(Icons.Filled.MoreVert, stringResource(DsRes.string.action_more)) }) },
    )
    if (open) ActionSheet(actions = itemActions(item, capabilities, isMine, onEvent), onDismiss = { onOpenChange(false) })
}

@Composable
private fun itemActions(item: ProfileItem, capabilities: SourceCapabilities, isMine: Boolean, onEvent: (ProfileEvent) -> Unit): List<SheetAction> {
    val uriHandler = LocalUriHandler.current
    val (subreddit, permalink) = when (item) {
        is ProfileItem.PostItem -> item.post.subreddit to item.post.permalink
        is ProfileItem.CommentItem -> item.comment.subreddit to item.comment.permalink
    }
    return buildList {
        if (capabilities.canVote) add(
            SheetAction(if (item.vote == VoteDirection.Up) stringResource(DsRes.string.action_undo_upvote) else stringResource(DsRes.string.action_upvote), Icons.Filled.KeyboardArrowUp) {
                onEvent(ProfileEvent.Vote(item, item.vote.toggled(VoteDirection.Up)))
            },
        )
        if (capabilities.canDownvote) add(
            SheetAction(if (item.vote == VoteDirection.Down) stringResource(DsRes.string.action_undo_downvote) else stringResource(DsRes.string.action_downvote), Icons.Filled.KeyboardArrowDown) {
                onEvent(ProfileEvent.Vote(item, item.vote.toggled(VoteDirection.Down)))
            },
        )
        if (capabilities.canSave) add(SheetAction(if (item.isSaved) stringResource(DsRes.string.action_unsave) else stringResource(DsRes.string.action_save), Icons.Filled.Star) { onEvent(ProfileEvent.ToggleSave(item)) })
        if (item.isSaved) add(SheetAction(stringResource(Res.string.profile_saved_category), Icons.Filled.Edit) { onEvent(ProfileEvent.PickCategory(item.ref.key)) })
        if (item is ProfileItem.PostItem && capabilities.canHide) {
            add(SheetAction(if (item.isHidden) stringResource(DsRes.string.action_unhide) else stringResource(DsRes.string.action_hide), Icons.Filled.Close) { onEvent(ProfileEvent.ToggleHidden(item)) })
        }
        add(SheetAction(stringResource(DsRes.string.action_go_to_subreddit, subreddit), Icons.AutoMirrored.Filled.ArrowForward) { onEvent(ProfileEvent.OpenSubreddit(subreddit)) })
        add(SheetAction(stringResource(DsRes.string.action_open_in_browser), Icons.AutoMirrored.Filled.ExitToApp) { uriHandler.openUri(webUrlOf(permalink)) })
        when (item) {
            is ProfileItem.PostItem -> addAll(
                // Set Flair stays on the post page and the feed, where the post's community is loaded.
                ownPostActions(item.post, isMine, capabilities.without(listOf(SourceFeature.PostFlair))) { action ->
                    when (action) {
                        OwnPostAction.Edit -> onEvent(ProfileEvent.EditItem(item))
                        OwnPostAction.RequestDelete -> onEvent(ProfileEvent.RequestDelete(item))
                        is OwnPostAction.SetNsfw -> onEvent(ProfileEvent.SetNsfw(item, action.nsfw))
                        is OwnPostAction.SetSpoiler -> onEvent(ProfileEvent.SetSpoiler(item, action.spoiler))
                        OwnPostAction.SetFlair -> Unit
                    }
                },
            )
            is ProfileItem.CommentItem -> if (isMine && capabilities.canEditOwn) {
                add(SheetAction(stringResource(DsRes.string.action_edit), Icons.Filled.Edit) { onEvent(ProfileEvent.EditItem(item)) })
                add(SheetAction(stringResource(DsRes.string.action_delete), Icons.Filled.Delete, destructive = true) { onEvent(ProfileEvent.RequestDelete(item)) })
            }
        }
    }
}

@Composable
private fun sortLabel(state: ProfileState): String {
    val section = state.section.label()
    val category = state.categoryFilter
    if (state.section == ProfileSection.Saved) {
        return if (category != null) stringResource(Res.string.profile_label_pair, section, category) else section
    }
    if (!state.section.sortable) return section
    val time = state.timeRange
    val sort = if (time != null && state.sort.supportsTimeRange) {
        stringResource(DsRes.string.sort_with_time_range, state.sort.label(), time.label())
    } else {
        state.sort.label()
    }
    return stringResource(Res.string.profile_label_pair, section, sort)
}

@Composable
private fun emptyLabel(state: ProfileState): String = when {
    state.section == ProfileSection.Friends -> stringResource(Res.string.profile_empty_friends)
    state.section == ProfileSection.RecentlyRead -> stringResource(Res.string.profile_empty_recently_read)
    state.categoryFilter != null -> stringResource(Res.string.profile_empty_category, state.categoryFilter)
    else -> stringResource(Res.string.profile_empty_section, state.section.label().lowercase())
}

private fun openMedia(post: Post, onEvent: (ProfileEvent) -> Unit) {
    if (post.media is Media.Link || post.media == Media.None) {
        onEvent(ProfileEvent.OpenPost(post, inline = false))
    } else {
        onEvent(ProfileEvent.OpenMedia(post))
    }
}



/**
 * The profile ••• sheet (Apollo's ProfileMoreMenu). On someone else's profile, when signed in: Message,
 * Follow, Add Friend and Block, each flipping its label once done (a blocked user can't be messaged or
 * friended, so those rows leave). Share and Open in browser are always there.
 */
@Composable
private fun ProfileMoreMenu(state: ProfileState) {
    val uriHandler = LocalUriHandler.current
    val share = rememberShareText()
    val profile = state.profile
    val link = state.webUrl
    val linkCopied = stringResource(Res.string.profile_link_copied)
    ActionSheetButton(contentDescription = stringResource(DsRes.string.action_more), title = stringResource(Res.string.profile_sheet_title, profile?.name ?: state.username)) {
        buildList {
            if (!state.isSelf && state.isSignedIn && profile != null && !profile.isSuspended) {
                val can = state.capabilities
                if (SourceFeature.PrivateMessages in can && !profile.isBlocked) add(SheetAction(stringResource(Res.string.profile_private_message), Icons.Filled.Email) { state.eventSink(ProfileEvent.ComposeMessage) })
                if (SourceFeature.FollowUsers in can) add(SheetAction(if (profile.isFollowing) stringResource(Res.string.profile_unfollow) else stringResource(Res.string.profile_follow), Icons.Filled.Notifications) { state.eventSink(ProfileEvent.ToggleFollow) })
                if (SourceFeature.Friends in can && !profile.isBlocked) {
                    add(SheetAction(if (profile.isFriend) stringResource(Res.string.profile_remove_friend) else stringResource(Res.string.profile_add_friend), Icons.Filled.Face) { state.eventSink(ProfileEvent.ToggleFriend) })
                }
                if (SourceFeature.BlockUsers in can) add(
                    SheetAction(if (profile.isBlocked) stringResource(Res.string.profile_unblock) else stringResource(Res.string.profile_block), Icons.Filled.Lock, destructive = !profile.isBlocked) {
                        state.eventSink(ProfileEvent.ToggleBlock)
                    },
                )
            }
            add(SheetAction(stringResource(DsRes.string.action_share), Icons.Filled.Share) { if (share(link)) state.eventSink(ProfileEvent.ShowMessage(linkCopied)) })
            add(SheetAction(stringResource(DsRes.string.action_open_in_browser), Icons.AutoMirrored.Filled.ExitToApp) { uriHandler.openUri(link) })
        }
    }
}

@Composable
private fun ProfileDialogs(state: ProfileState) {
    when (val dialog = state.dialog) {
        null -> Unit
        is ProfileDialog.Message -> MessageDialog(state.profile?.name ?: state.username, dialog.sending, state.eventSink)
        ProfileDialog.ConfirmBlock -> OrbitAlertDialog(
            title = stringResource(Res.string.profile_block_title, state.profile?.name ?: state.username),
            message = stringResource(Res.string.profile_block_message),
            confirmLabel = stringResource(DsRes.string.action_block),
            onConfirm = { state.eventSink(ProfileEvent.ConfirmBlock) },
            dismissLabel = stringResource(DsRes.string.action_cancel),
            onDismiss = { state.eventSink(ProfileEvent.DismissDialog) },
            destructive = true,
        )
        is ProfileDialog.ConfirmDelete -> when (dialog.item) {
            is ProfileItem.PostItem -> DeletePostDialog(
                onConfirm = { state.eventSink(ProfileEvent.DeleteItem(dialog.item)) },
                onDismiss = { state.eventSink(ProfileEvent.DismissDialog) },
            )
            is ProfileItem.CommentItem -> OrbitAlertDialog(
                title = stringResource(DsRes.string.delete_comment_title),
                message = stringResource(DsRes.string.delete_post_text),
                confirmLabel = stringResource(DsRes.string.action_delete),
                onConfirm = { state.eventSink(ProfileEvent.DeleteItem(dialog.item)) },
                dismissLabel = stringResource(DsRes.string.action_cancel),
                onDismiss = { state.eventSink(ProfileEvent.DismissDialog) },
                destructive = true,
            )
        }
        is ProfileDialog.CategoryPicker ->
            SavedCategoryDialog(
                categories = state.categories,
                current = state.categoryOf[dialog.key],
                onAssign = { state.eventSink(ProfileEvent.AssignCategory(dialog.key, it)) },
                onDelete = { state.eventSink(ProfileEvent.DeleteCategory(it)) },
                onDismiss = { state.eventSink(ProfileEvent.DismissDialog) },
            )
    }
}

@Composable
private fun MessageDialog(username: String, sending: Boolean, onEvent: (ProfileEvent) -> Unit) {
    var subject by rememberSaveable { mutableStateOf("") }
    var body by rememberSaveable { mutableStateOf("") }
    OrbitAlertDialog(
        title = stringResource(Res.string.profile_message_title, username),
        confirmLabel = stringResource(DsRes.string.action_send),
        onConfirm = { onEvent(ProfileEvent.SendMessage(subject, body)) },
        confirmEnabled = subject.isNotBlank() && body.isNotBlank(),
        confirmLoading = sending,
        dismissLabel = stringResource(DsRes.string.action_cancel),
        dismissEnabled = !sending,
        onDismiss = { onEvent(ProfileEvent.DismissDialog) },
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.space12)) {
                OrbitTextField(
                    value = subject,
                    onValueChange = { subject = it.take(MAX_SUBJECT) },
                    label = stringResource(Res.string.profile_message_subject),
                    singleLine = true,
                    enabled = !sending,
                    modifier = Modifier.fillMaxWidth(),
                )
                OrbitTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = stringResource(Res.string.profile_message_body),
                    minLines = 4,
                    maxLines = 10,
                    enabled = !sending,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
    )
}

/** Filters the Saved list by category, "All" first. */
@Composable
private fun CategoryFilterRow(categories: List<String>, selected: String?, onEvent: (ProfileEvent) -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = Dimens.pagePadding, vertical = Dimens.space8),
        horizontalArrangement = Arrangement.spacedBy(Dimens.space8),
    ) {
        OrbitFilterChip(
            label = stringResource(Res.string.profile_category_all),
            selected = selected == null,
            onClick = { onEvent(ProfileEvent.FilterCategory(null)) },
        )
        categories.forEach { category ->
            OrbitFilterChip(
                label = category,
                selected = selected.equals(category, ignoreCase = true),
                onClick = { onEvent(ProfileEvent.FilterCategory(category)) },
            )
        }
    }
}

@OptIn(ExperimentalTime::class)
@Composable
private fun FriendRow(friend: Friend, onEvent: (ProfileEvent) -> Unit) {
    val now = Clock.System.now().epochSeconds
    OrbitListItem(
        headline = "u/${friend.name}",
        supporting = if (friend.sinceUtcSeconds > 0) stringResource(Res.string.profile_friends_for, relativeAge(friend.sinceUtcSeconds, now)) else null,
        leading = { Icon(Icons.Filled.Face, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        trailing = {
            OrbitIconButton(
                onClick = { onEvent(ProfileEvent.RemoveFriend(friend.name)) },
                content = { Icon(Icons.Filled.Close, stringResource(Res.string.profile_remove_friend_named, friend.name)) },
            )
        },
        onClick = { onEvent(ProfileEvent.OpenUser(friend.name)) },
    )
}

@Composable
private fun SavedLabel(category: String?) {
    Text(
        if (category != null) stringResource(Res.string.profile_saved_in_category, category) else stringResource(DsRes.string.saved),
        style = MaterialTheme.typography.labelMedium,
        color = OrbitColors.Save,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

private const val MAX_SUBJECT = 100
