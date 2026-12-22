package com.jassycliq.orbit.feature.feed

import com.jassycliq.orbit.core.designsystem.components.keyboardCursor
import com.jassycliq.orbit.core.designsystem.components.rememberKeyboardList
import com.jassycliq.orbit.core.keyboard.KeyCommand
import com.jassycliq.orbit.core.designsystem.components.swipeActionOf
import com.jassycliq.orbit.core.model.SwipeCommand
import com.jassycliq.orbit.core.model.SwipeList
import androidx.compose.material.icons.filled.Search
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.text.input.ImeAction
import com.jassycliq.orbit.core.designsystem.components.OrbitTextField
import com.jassycliq.orbit.core.designsystem.components.OrbitTextFieldStyle
import com.jassycliq.orbit.core.model.SearchSort
import com.jassycliq.orbit.feature.feed.resources.feed_search_empty_message
import com.jassycliq.orbit.feature.feed.resources.feed_search_empty_title
import com.jassycliq.orbit.feature.feed.resources.feed_search_hint
import com.jassycliq.orbit.feature.feed.resources.feed_search_hint_in
import com.jassycliq.orbit.feature.feed.resources.feed_search_open
import com.jassycliq.orbit.core.designsystem.resources.action_close
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import com.jassycliq.orbit.core.designsystem.components.ActionSheet
import com.jassycliq.orbit.core.designsystem.components.OrbitIconButton
import com.jassycliq.orbit.core.designsystem.components.ReportDialog
import com.jassycliq.orbit.core.designsystem.components.ShareAsImageSheet
import com.jassycliq.orbit.core.designsystem.components.SharePostCard
import com.jassycliq.orbit.core.designsystem.components.ShareSheet
import com.jassycliq.orbit.core.designsystem.components.shareContent
import com.jassycliq.orbit.core.designsystem.components.throttledCombinedClickable
import com.jassycliq.orbit.core.designsystem.resources.action_author
import com.jassycliq.orbit.core.designsystem.resources.action_report
import com.jassycliq.orbit.core.designsystem.resources.action_set_user_flair
import com.jassycliq.orbit.core.designsystem.resources.action_share
import com.jassycliq.orbit.core.designsystem.resources.action_share_as_image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PlayArrow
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
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jassycliq.orbit.core.designsystem.components.OrbitTextLink
import com.jassycliq.orbit.core.designsystem.components.ActionSheet
import com.jassycliq.orbit.core.designsystem.components.CommunityHeader
import com.jassycliq.orbit.core.designsystem.components.OrbitBottomSheet
import com.jassycliq.orbit.core.designsystem.components.rememberShareText
import com.jassycliq.orbit.core.designsystem.resources.action_favorite
import com.jassycliq.orbit.core.designsystem.resources.action_share
import com.jassycliq.orbit.core.designsystem.resources.action_subscribe
import com.jassycliq.orbit.core.designsystem.resources.action_switch_feed
import com.jassycliq.orbit.core.designsystem.resources.action_unfavorite
import com.jassycliq.orbit.core.designsystem.resources.action_unsubscribe
import com.jassycliq.orbit.core.model.Multireddit
import com.jassycliq.orbit.feature.communities.screen.CommunityInfoScreen
import com.jassycliq.orbit.feature.communities.screen.CommunitySwitcherScreen
import com.jassycliq.orbit.feature.feed.resources.feed_add_to_multireddit
import com.jassycliq.orbit.feature.feed.resources.feed_exclude_subscriptions
import com.jassycliq.orbit.feature.feed.resources.feed_exclude_subscriptions_summary
import com.jassycliq.orbit.feature.feed.resources.feed_include_subscriptions
import com.jassycliq.orbit.feature.feed.resources.feed_no_multireddits
import com.jassycliq.orbit.feature.feed.resources.feed_pick_multireddit
import com.jassycliq.orbit.feature.feed.resources.feed_rules
import com.jassycliq.orbit.feature.feed.resources.feed_sidebar
import com.jassycliq.orbit.feature.feed.resources.feed_view_moderators
import com.slack.circuit.foundation.CircuitContent
import com.slack.circuit.foundation.NavEvent
import com.slack.circuit.runtime.screen.Screen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import com.jassycliq.orbit.core.designsystem.components.ActionSheetButton
import com.jassycliq.orbit.core.designsystem.components.ContentStatsRow
import com.jassycliq.orbit.core.designsystem.components.DeletePostDialog
import com.jassycliq.orbit.core.designsystem.components.FlairPickerSheet
import com.jassycliq.orbit.core.designsystem.components.OwnPostAction
import com.jassycliq.orbit.core.designsystem.components.ownPostActions
import com.jassycliq.orbit.core.designsystem.components.stats
import com.jassycliq.orbit.core.designsystem.components.EmptyState
import com.jassycliq.orbit.core.designsystem.components.ErrorState
import com.jassycliq.orbit.core.designsystem.components.LoadingState
import com.jassycliq.orbit.core.designsystem.components.LocalBarsVisibility
import com.jassycliq.orbit.core.designsystem.components.MissingApiKeyState
import com.jassycliq.orbit.core.designsystem.components.OrbitDivider
import com.jassycliq.orbit.core.designsystem.components.OrbitDividerStyle
import com.jassycliq.orbit.core.designsystem.components.OrbitExtendedFab
import com.jassycliq.orbit.core.designsystem.components.OrbitLoadingRow
import com.jassycliq.orbit.core.designsystem.components.OrbitPullToRefresh
import com.jassycliq.orbit.core.designsystem.components.OrbitNavigation
import com.jassycliq.orbit.core.designsystem.components.OrbitScaffold
import com.jassycliq.orbit.core.designsystem.components.OrbitTagChip
import com.jassycliq.orbit.core.designsystem.components.OrbitTopBar
import com.jassycliq.orbit.core.designsystem.components.OrbitTopBarScroll
import com.jassycliq.orbit.core.designsystem.components.OrbitTopBarSize
import com.jassycliq.orbit.core.designsystem.components.PeekableMedia
import com.jassycliq.orbit.core.designsystem.components.RemoteImage
import com.jassycliq.orbit.core.designsystem.components.SavedCategoryDialog
import com.jassycliq.orbit.core.designsystem.components.LocalSharedElementSources
import com.jassycliq.orbit.core.designsystem.components.FlightFit
import com.jassycliq.orbit.core.designsystem.components.SharedRow
import com.jassycliq.orbit.core.designsystem.components.SharedRowElement
import com.jassycliq.orbit.core.designsystem.components.SheetAction
import com.jassycliq.orbit.core.designsystem.components.SortSheetButton
import com.jassycliq.orbit.core.designsystem.components.SwipeAction
import com.jassycliq.orbit.core.designsystem.components.SwipeActions
import com.jassycliq.orbit.core.designsystem.components.VoteControls
import com.jassycliq.orbit.core.designsystem.components.icon
import com.jassycliq.orbit.core.designsystem.components.label
import com.jassycliq.orbit.core.designsystem.components.orbitSharedBounds
import com.jassycliq.orbit.core.designsystem.components.rememberHideBarsOnScroll
import com.jassycliq.orbit.core.designsystem.components.rememberOrbitTopBarScroll
import com.jassycliq.orbit.core.designsystem.components.throttledClickable
import com.jassycliq.orbit.core.designsystem.components.tint
import com.jassycliq.orbit.core.designsystem.resources.Res as DsRes
import com.jassycliq.orbit.core.designsystem.resources.action_category
import com.jassycliq.orbit.core.designsystem.resources.action_crosspost
import com.jassycliq.orbit.core.designsystem.resources.action_downvote
import com.jassycliq.orbit.core.designsystem.resources.action_go_to_subreddit
import com.jassycliq.orbit.core.designsystem.resources.action_hide
import com.jassycliq.orbit.core.designsystem.resources.action_more
import com.jassycliq.orbit.core.designsystem.resources.action_open_in_browser
import com.jassycliq.orbit.core.designsystem.resources.action_refresh
import com.jassycliq.orbit.core.designsystem.resources.action_reply
import com.jassycliq.orbit.core.designsystem.resources.action_save
import com.jassycliq.orbit.core.designsystem.resources.action_undo_downvote
import com.jassycliq.orbit.core.designsystem.resources.action_undo_upvote
import com.jassycliq.orbit.core.designsystem.resources.action_unsave
import com.jassycliq.orbit.core.designsystem.resources.action_upvote
import com.jassycliq.orbit.core.designsystem.resources.action_view
import com.jassycliq.orbit.core.designsystem.resources.comment_count
import com.jassycliq.orbit.core.designsystem.resources.nsfw
import com.jassycliq.orbit.core.designsystem.resources.pinned
import com.jassycliq.orbit.core.designsystem.resources.sort_with_time_range
import com.jassycliq.orbit.core.designsystem.resources.spoiler
import com.jassycliq.orbit.core.designsystem.resources.toast_saved
import com.jassycliq.orbit.core.designsystem.resources.video
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.designsystem.theme.OrbitColors
import com.jassycliq.orbit.core.designsystem.theme.OrbitCrossfade
import com.jassycliq.orbit.core.designsystem.theme.OrbitPopVisibility
import com.jassycliq.orbit.core.designsystem.theme.animateListItem
import com.jassycliq.orbit.core.media.InlineVideo
import com.jassycliq.orbit.core.media.MediaHoldSheet
import com.jassycliq.orbit.core.media.postMediaActions
import com.jassycliq.orbit.core.model.albumLink
import com.jassycliq.orbit.core.model.mediaLink
import com.jassycliq.orbit.core.model.saveKind
import com.jassycliq.orbit.core.media.toVideoSource
import com.jassycliq.orbit.core.media.videoInFlight
import com.jassycliq.orbit.core.media.warmVideoOnPress
import com.jassycliq.orbit.core.media.PreloadVideo
import com.jassycliq.orbit.core.media.rememberOnUnmeteredNetwork
import com.jassycliq.orbit.core.media.settledAutoplay
import com.jassycliq.orbit.core.model.FeedSort
import com.jassycliq.orbit.core.model.Media
import com.jassycliq.orbit.core.model.MediaHost
import com.jassycliq.orbit.core.model.MediaLinks
import com.jassycliq.orbit.core.model.Post
import com.jassycliq.orbit.core.model.SourceCapabilities
import com.jassycliq.orbit.core.model.TimeRange
import com.jassycliq.orbit.core.model.VoteDirection
import com.jassycliq.orbit.core.model.aspectRatio
import com.jassycliq.orbit.core.model.compactCount
import com.jassycliq.orbit.core.model.peekImageUrl
import com.jassycliq.orbit.core.model.playsInline
import com.jassycliq.orbit.core.model.posterlessStill
import com.jassycliq.orbit.core.model.previewImageUrl
import com.jassycliq.orbit.core.model.rowThumbnailUrl
import com.jassycliq.orbit.core.model.relativeAge
import com.jassycliq.orbit.core.navigation.PostMediaKey
import com.jassycliq.orbit.core.navigation.PostPart
import com.jassycliq.orbit.core.navigation.PostPartKey
import com.jassycliq.orbit.core.navigation.SubredditNameKey
import com.jassycliq.orbit.data.settings.AppearanceSettings
import com.jassycliq.orbit.data.settings.PostLayout
import com.jassycliq.orbit.data.settings.RowSide
import com.jassycliq.orbit.feature.feed.resources.Res
import com.jassycliq.orbit.feature.feed.resources.compact_posts
import com.jassycliq.orbit.feature.feed.resources.feed_badge_album
import com.jassycliq.orbit.feature.feed.resources.feed_badge_gif
import com.jassycliq.orbit.feature.feed.resources.feed_empty_message
import com.jassycliq.orbit.feature.feed.resources.feed_empty_title
import com.jassycliq.orbit.feature.feed.resources.feed_home_shows_all
import com.jassycliq.orbit.feature.feed.resources.feed_no_posts_message
import com.jassycliq.orbit.feature.feed.resources.feed_no_posts_title
import com.jassycliq.orbit.feature.feed.resources.feed_hide_read
import com.jassycliq.orbit.feature.feed.resources.feed_image_count
import com.jassycliq.orbit.feature.feed.resources.feed_options
import com.jassycliq.orbit.feature.feed.resources.feed_posted
import com.jassycliq.orbit.feature.feed.resources.feed_youtube_video
import com.jassycliq.orbit.feature.feed.resources.filter_named_subreddit
import com.jassycliq.orbit.feature.feed.resources.filter_subreddit
import com.jassycliq.orbit.feature.feed.resources.filter_subreddit_summary
import com.jassycliq.orbit.feature.feed.resources.hide_posts_above
import com.jassycliq.orbit.feature.feed.resources.hide_read_posts
import com.jassycliq.orbit.feature.feed.resources.large_posts
import com.jassycliq.orbit.feature.feed.resources.layout_for_home
import com.jassycliq.orbit.feature.feed.resources.layout_for_subreddit
import com.jassycliq.orbit.feature.feed.resources.new_post
import com.jassycliq.orbit.feature.feed.resources.unfilter_subreddit
import kotlin.math.abs
import kotlin.random.Random
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun FeedListPane(state: FeedState, listState: LazyListState, twoPane: Boolean, modifier: Modifier = Modifier) {
    val hideBars = state.feedSettings.hideBarsOnScroll
    // Hide Bars on Scroll: the top bar slides fully away (and the tab bar with it) while scrolling down.
    val scrollBehavior = rememberOrbitTopBarScroll(if (hideBars) OrbitTopBarScroll.EnterAlways else OrbitTopBarScroll.Collapse)
    val barsConnection = rememberHideBarsOnScroll(enabled = hideBars)
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            state.eventSink(FeedEvent.MessageShown)
        }
    }
    LaunchedEffect(state.posted) {
        if (state.posted != null) {
            val result = snackbar.showSnackbar(getString(Res.string.feed_posted), actionLabel = getString(DsRes.string.action_view), duration = SnackbarDuration.Long)
            state.eventSink(if (result == SnackbarResult.ActionPerformed) FeedEvent.OpenPosted else FeedEvent.PostedShown)
        }
    }
    // Apollo's "Saved!" toast carries a button to file the post under a category.
    LaunchedEffect(state.savedPrompt) {
        state.savedPrompt?.let { key ->
            val result = snackbar.showSnackbar(getString(DsRes.string.toast_saved), actionLabel = getString(DsRes.string.action_category), duration = SnackbarDuration.Short)
            if (result == SnackbarResult.ActionPerformed) state.eventSink(FeedEvent.PickCategory(key))
            state.eventSink(FeedEvent.SavedPromptShown)
        }
    }
    state.categoryPicker?.let { key ->
        SavedCategoryDialog(
            categories = state.categories,
            current = state.categoryOf[key],
            onAssign = { state.eventSink(FeedEvent.AssignCategory(key, it)) },
            onDelete = { state.eventSink(FeedEvent.DeleteCategory(it)) },
            onDismiss = { state.eventSink(FeedEvent.DismissCategoryPicker) },
        )
    }
    state.flairPicker?.let { picker ->
        FlairPickerSheet(
            picker = picker,
            onPick = { state.eventSink(FeedEvent.PickFlair(it)) },
            onDismiss = { state.eventSink(FeedEvent.DismissFlairPicker) },
            current = picker.postId?.let { id -> state.posts.firstOrNull { it.id == id }?.flair },
        )
    }
    if (state.showSwitcher) {
        FeedSwitcherSheet(
            onOpen = { state.eventSink(FeedEvent.SwitcherClosed(it)) },
            onDismiss = { state.eventSink(FeedEvent.SwitcherClosed(null)) },
        )
    }
    state.multiredditPicker?.let { multis -> MultiredditPicker(state.subreddit.orEmpty(), multis, state.eventSink) }
    // Mark Read on Scroll: rows that leave through the top of the list are marked read. Each post is
    // exactly one list item, so item indexes are post indexes.
    if (state.feedSettings.markReadOnScroll) {
        val sink by rememberUpdatedState(state.eventSink)
        // The community header or the Home-shows-All note, when shown, come before the posts.
        val headerRows by rememberUpdatedState(state.leadingRows())
        LaunchedEffect(listState) {
            var last = listState.firstVisibleItemIndex
            snapshotFlow { listState.firstVisibleItemIndex }.collect { now ->
                if (now > last) sink(FeedEvent.ScrolledPast((last - headerRows).coerceAtLeast(0), (now - headerRows).coerceAtLeast(0)))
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
    // Wi-Fi only autoplay on a metered network turns preloading off with it: neither spends the user's data.
    // Compact rows don't play, but preload the same way, so their videos open playing.
    val autoplay = state.appearance.autoplayMedia.allows(rememberOnUnmeteredNetwork())
    // Both ids change mid-scroll, so only the rows they name read them (see FeedPlayback), never this whole pane.
    val activeVideoId = rememberActiveVideoId(state.posts, autoplay && state.layout == PostLayout.Large, listState)
    val unmutedVideoId = remember { mutableStateOf<String?>(null) }
    LaunchedEffect(activeVideoId) {
        snapshotFlow { activeVideoId.value }.collect { if (it != unmutedVideoId.value) unmutedVideoId.value = null }
    }
    val showProgress = state.appearance.showMediaProgress
    val playback = remember(activeVideoId, unmutedVideoId, showProgress, autoplay) { FeedPlayback(activeVideoId, unmutedVideoId, showProgress, autoplay) }
    // One sink for every state, so a new state recomposes only the rows it changes.
    val currentSink by rememberUpdatedState(state.eventSink)
    val onRowEvent = remember { { event: FeedEvent -> currentSink(event) } }
    // Hardware keyboard: ↓/↑ walk the posts, Return opens one (in the detail pane on wide windows), M its media.
    val postRows = state.leadingRows()
    val keyboard = rememberKeyboardList(
        listState = listState,
        rows = postRows until postRows + state.posts.size,
        onOpen = { row -> state.posts.getOrNull(row - postRows)?.let { state.eventSink(FeedEvent.OpenPost(it, inline = twoPane)) } },
        onOpenMedia = { row ->
            val post = state.posts.getOrNull(row - postRows)
            val opens = post != null && post.media !is Media.Link && post.media != Media.None
            if (opens) state.eventSink(FeedEvent.OpenMedia(post))
            opens
        },
        onCommand = { command ->
            when (command) {
                KeyCommand.Refresh -> true.also { state.eventSink(FeedEvent.Refresh) }
                // Back closes what's open on this screen before it leaves: the search, then the detail pane.
                KeyCommand.Back -> when {
                    state.search != null -> true.also { state.eventSink(FeedEvent.CloseSearch) }
                    twoPane && state.selectedPost != null -> true.also { state.eventSink(FeedEvent.ClosePostPane) }
                    else -> false
                }
                else -> false
            }
        },
    )

    OrbitScaffold(
        modifier = modifier.fillMaxSize().nestedScroll(barsConnection),
        scrollBehavior = scrollBehavior,
        snackbar = snackbar,
        topBar = {
            // With Hide Bars on Scroll a single-row bar slides all the way off; the large one only collapses.
            OrbitTopBar(
                title = state.title,
                subtitle = state.search?.takeIf { it.query != null }?.let { searchSortLabel(it.sort, it.timeRange) }
                    ?: sortLabel(state.sort, state.timeRange),
                titleModifier = sharedFeedTitle(state.subreddit),
                size = if (hideBars) OrbitTopBarSize.Small else OrbitTopBarSize.Large,
                navigation = if (state.canGoBack) OrbitNavigation.Back else OrbitNavigation.Communities,
                onNavigate = { state.eventSink(if (state.canGoBack) FeedEvent.Back else FeedEvent.OpenCommunities) },
                scrollBehavior = scrollBehavior,
                // Apollo's Jump Bar: tap the title to switch feeds.
                onTitleClick = { state.eventSink(FeedEvent.OpenSwitcher) },
                titleClickLabel = stringResource(DsRes.string.action_switch_feed),
            ) {
                if (state.search == null && state.capabilities.canSearchPosts) {
                    OrbitIconButton(
                        onClick = { state.eventSink(FeedEvent.OpenSearch) },
                        content = { Icon(Icons.Filled.Search, stringResource(Res.string.feed_search_open)) },
                    )
                }
                val search = state.search
                if (search?.query != null) {
                    // Showing a search: the sort button orders the results instead.
                    SortSheetButton(
                        options = state.capabilities.searchSorts,
                        current = search.sort,
                        timeRanges = state.capabilities.timeRanges,
                        label = { it.label() },
                        icon = { it.icon },
                        currentTimeRange = search.timeRange,
                        needsTimeRange = { it.supportsTimeRange },
                        onSelect = { sort, time -> state.eventSink(FeedEvent.ChangeSearchSort(sort, time)) },
                    )
                } else {
                    SortSheetButton(
                        options = state.capabilities.feedSorts,
                        current = state.sort,
                        timeRanges = state.capabilities.timeRanges,
                        label = { it.label() },
                        icon = { it.icon },
                        currentTimeRange = state.timeRange,
                        needsTimeRange = { it.supportsTimeRange },
                        onSelect = { sort, time -> state.eventSink(FeedEvent.ChangeSort(sort, time)) },
                    )
                }
                FeedMenu(state)
            }
        },
        floatingActionButton = {
            // Apollo's "Show Hide Read Button". It grows out of its corner when the first post is read, and
            // folds down to its icon while the bars are hidden on scroll.
            val barsVisible = LocalBarsVisibility.current?.visible ?: true
            OrbitPopVisibility(
                visible = state.feedSettings.showHideReadButton && state.hasReadPosts,
                origin = TransformOrigin(1f, 1f),
            ) {
                val hideReadLabel = stringResource(Res.string.feed_hide_read)
                OrbitExtendedFab(
                    onClick = { state.eventSink(FeedEvent.HideRead) },
                    icon = { Icon(Icons.Filled.Check, contentDescription = null) },
                    text = { Text(stringResource(Res.string.feed_hide_read)) },
                    expanded = barsVisible || !hideBars,
                    // The extended FAB's label doesn't reach the accessibility tree (TalkBack and UI tests
                    // saw an unnamed button), so name the button itself.
                    modifier = Modifier.semantics { contentDescription = hideReadLabel },
                )
            }
        },
    ) { padding ->
        // The search field stays put above the body while results load under it.
        Column(Modifier.padding(padding)) {
            state.search?.let { search ->
                FeedSearchField(
                    search = search,
                    community = state.subreddit,
                    onEvent = state.eventSink,
                    modifier = Modifier.widthIn(max = Dimens.contentMaxWidth).align(Alignment.CenterHorizontally),
                )
            }
            // Loading, error and the list fade into each other instead of cutting.
            OrbitCrossfade(state.bodyKind(), contentAlignment = Alignment.TopCenter) { kind ->
                when (kind) {
                    FeedBody.Loading -> LoadingState(Modifier)
                    FeedBody.MissingKey ->
                        MissingApiKeyState(
                            serviceName = state.missingKeyFor.orEmpty(),
                            onOpenApiKeys = { state.eventSink(FeedEvent.OpenApiKeys) },
                            requirement = state.missingRequirement,
                            modifier = Modifier,
                        )
                    FeedBody.Error ->
                        ErrorState(state.error.orEmpty(), onRetry = { state.eventSink(FeedEvent.Refresh) }, modifier = Modifier)
                    FeedBody.Posts -> OrbitPullToRefresh(
                        isRefreshing = state.isRefreshing,
                        onRefresh = { state.eventSink(FeedEvent.Refresh) },
                        modifier = Modifier,
                    ) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize().then(if (twoPane) Modifier else Modifier.widthIn(max = Dimens.contentMaxWidth)),
                        ) {
                            state.community?.let { info ->
                                item(key = "community-header") {
                                    Column {
                                        CommunityHeader(
                                            info = info,
                                            favorite = state.isFavorite,
                                            onFavorite = { state.eventSink(FeedEvent.ToggleFavorite) },
                                            subscribing = state.subscribing,
                                            onSubscribe = if (state.signedIn && state.capabilities.canSubscribe) ({ state.eventSink(FeedEvent.ToggleSubscribe) }) else null,
                                            onClick = { state.eventSink(FeedEvent.OpenCommunityInfo(CommunityInfoScreen.Section.About)) },
                                        )
                                        OrbitDivider(style = OrbitDividerStyle.ListRow)
                                    }
                                }
                            }
                            if (state.homeShowsAll) {
                                item(key = "home-shows-all") {
                                    Column {
                                        Text(
                                            text = stringResource(Res.string.feed_home_shows_all),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = Dimens.space16, vertical = Dimens.space12),
                                        )
                                        OrbitDivider(style = OrbitDividerStyle.ListRow)
                                    }
                                }
                            }
                            val searched = state.search?.query
                            if (state.posts.isEmpty() && searched != null) {
                                item(key = "empty") {
                                    EmptyState(
                                        title = stringResource(Res.string.feed_search_empty_title),
                                        message = stringResource(Res.string.feed_search_empty_message, searched),
                                        modifier = Modifier.fillParentMaxSize(),
                                    )
                                }
                            } else if (state.emptyReason == FeedEmptyReason.LookingFurther) {
                                // Everything so far was hidden or filtered; the next pages are on their way.
                                item(key = "empty", content = { LoadingState(Modifier.fillParentMaxSize()) })
                            } else if (state.posts.isEmpty()) {
                                val filtered = state.emptyReason == FeedEmptyReason.Filtered
                                // Inside the list so pull to refresh still works.
                                item(key = "empty") {
                                    EmptyState(
                                        title = stringResource(if (filtered) Res.string.feed_empty_title else Res.string.feed_no_posts_title),
                                        message = stringResource(if (filtered) Res.string.feed_empty_message else Res.string.feed_no_posts_message),
                                        actionLabel = stringResource(DsRes.string.action_refresh),
                                        onAction = { state.eventSink(FeedEvent.Refresh) },
                                        modifier = Modifier.fillParentMaxSize(),
                                    )
                                }
                            }
                            itemsIndexed(state.posts, key = { _, post -> post.id }) { index, post ->
                                // Hiding, filtering or swiping a post away slides the rows below up into its place.
                                Column(animateListItem().keyboardCursor(keyboard.isAt(postRows + index))) {
                                    PostRow(
                                        post = post,
                                        appearance = state.appearance,
                                        layout = state.layout,
                                        isRead = post.id in state.readIds,
                                        canFilterSubreddit = state.canFilterSubreddits,
                                        capabilities = state.capabilities,
                                        username = state.username,
                                        playback = playback,
                                        selected = twoPane && state.selectedPost?.postId == post.id,
                                        onEvent = onRowEvent,
                                        twoPane = twoPane,
                                    )
                                    OrbitDivider(style = OrbitDividerStyle.ListRow)
                                }
                            }
                            if (state.isAppending) item(content = { OrbitLoadingRow() })
                        }
                    }
                }
            }
        }
    }
}

/**
 * A feed row with the Posts swipes from Settings › Gestures (Apollo's default: drag right = upvote, long:
 * downvote; left = reply, long: save).
 * Swipes, buttons and menu rows the source can't do ([capabilities]) aren't offered.
 */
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
    capabilities: SourceCapabilities = SourceCapabilities.All,
    username: String? = null,
    onEvent: (FeedEvent) -> Unit,
) {
    SwipeActions(
        list = SwipeList.Posts,
        modifier = modifier,
        actionFor = { command ->
            when (command) {
                SwipeCommand.Upvote -> swipeActionOf(command, onTrigger = { onEvent(FeedEvent.Vote(post, post.vote.toggled(VoteDirection.Up))) }).takeIf { capabilities.canVote }
                SwipeCommand.Downvote -> swipeActionOf(command, onTrigger = { onEvent(FeedEvent.Vote(post, post.vote.toggled(VoteDirection.Down))) }).takeIf { capabilities.canDownvote }
                SwipeCommand.Reply -> swipeActionOf(command, onTrigger = { onEvent(FeedEvent.Reply(post)) }).takeIf { capabilities.canComment }
                SwipeCommand.Save -> swipeActionOf(command, on = post.isSaved, onTrigger = { onEvent(FeedEvent.ToggleSave(post)) }).takeIf { capabilities.canSave }
                // Hiding works without the source too: the post leaves this feed either way.
                SwipeCommand.Hide -> swipeActionOf(command, onTrigger = { onEvent(FeedEvent.Hide(post)) })
                else -> null
            }
        },
    ) {
        val menu = PostMenuOptions(canFilterSubreddit, capabilities, isMine = username != null && post.author.equals(username, ignoreCase = true))
        // The ••• sheet opens from the button and from a long-press anywhere on the row (media keeps its peek).
        var menuOpen by remember { mutableStateOf(false) }
        var followUp by remember { mutableStateOf<PostFollowUp?>(null) }
        // Blurred NSFW/spoiler media: the first tap shows it in place, the next one opens it.
        var revealed by rememberSaveable(post.id) { mutableStateOf(false) }
        val blur = MediaBlur(blurred = shouldBlur(post, appearance) && !revealed, onReveal = { revealed = true })
        Surface(
            color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth().throttledCombinedClickable(onLongClick = { menuOpen = true }) {
                onEvent(FeedEvent.OpenPost(post, inline = twoPane))
            },
        ) {
            // In a two-pane layout everything the row shares with the post flies into the pane beside it.
            SharedRow(openInPane = if (twoPane) selected else null, card = PostPartKey(post.id, PostPart.Card)) {
                when (layout) {
                    PostLayout.Large -> LargePost(post, isRead, blur, playback, menu, onEvent, onMenu = { menuOpen = true })
                    PostLayout.Compact -> CompactPost(post, isRead, appearance, blur, menu, playback.autoplay, onEvent)
                }
            }
        }
        if (menuOpen) {
            ActionSheet(
                title = post.title,
                onDismiss = { menuOpen = false },
                actions = postActions(post, menu, onEvent, onFollowUp = { followUp = it }),
            )
        }
        PostFollowUpSheet(post, followUp, onEvent, onDismiss = { followUp = null })
    }
}

/**
 * Apollo's hold menu for a feed video or GIF (Copy Link, Save GIF / Download Video, Share): the hold action
 * that opens it, or null for other media (images peek instead). The sheet shows while it's open.
 */
@Composable
private fun rememberMediaHold(post: Post, onEvent: (FeedEvent) -> Unit): (() -> Unit)? {
    val media = post.media
    val isVideo = media.playsInline() || (media is Media.Hosted && media.host != MediaHost.ImgurAlbum)
    val link = media.mediaLink()
    val kind = media.saveKind()
    if (!isVideo || link == null || kind == null) return null
    var open by remember { mutableStateOf(false) }
    if (open) {
        MediaHoldSheet(
            link = link,
            kind = kind,
            title = post.title,
            onSave = { onEvent(FeedEvent.SaveMedia(post)) },
            onCopied = { onEvent(FeedEvent.Copied) },
            onDismiss = { open = false },
        )
    }
    return remember { { open = true } }
}

/** A sheet or dialog that a post's ••• menu leads to. */
private enum class PostFollowUp { Share, ShareImage, Report, Delete }

@Composable
private fun PostFollowUpSheet(post: Post, followUp: PostFollowUp?, onEvent: (FeedEvent) -> Unit, onDismiss: () -> Unit) {
    when (followUp) {
        null -> Unit
        PostFollowUp.Share -> ShareSheet(post.shareContent(), onDismiss = onDismiss, onCopied = { onEvent(FeedEvent.Copied) }, title = post.title)
        PostFollowUp.ShareImage -> ShareAsImageSheet(
            onDismiss = onDismiss,
            onCopied = { onEvent(FeedEvent.Copied) },
            onFailed = { onEvent(FeedEvent.ShareImageFailed) },
            card = { SharePostCard(post) },
        )
        PostFollowUp.Delete -> DeletePostDialog(
            onConfirm = {
                onDismiss()
                onEvent(FeedEvent.DeletePost(post))
            },
            onDismiss = onDismiss,
        )
        PostFollowUp.Report -> ReportDialog(
            onReport = { reason ->
                onDismiss()
                onEvent(FeedEvent.Report(post, reason))
            },
            onDismiss = onDismiss,
        )
    }
}

@Composable
private fun LargePost(
    post: Post,
    isRead: Boolean,
    blur: MediaBlur,
    playback: FeedPlayback,
    menu: PostMenuOptions,
    onEvent: (FeedEvent) -> Unit,
    onMenu: () -> Unit,
) {
    Column(Modifier.padding(horizontal = Dimens.pagePadding, vertical = Dimens.space12), verticalArrangement = Arrangement.spacedBy(Dimens.space8)) {
        SharedPart(post, PostPart.Title) {
            Text(
                post.title,
                // Unread titles use the emphasized style; read ones drop back to the regular weight.
                style = if (isRead) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleMediumEmphasized,
                color = titleColor(isRead),
            )
        }
        PostFlags(post)
        PostMediaPreview(post, blur, playback, onEvent)
        if (post.isSelf && post.selfText.isNotBlank()) {
            SharedPart(post, PostPart.Body, fit = FlightFit.Top) {
                Text(
                    post.selfText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        PostFooter(post, menu, onEvent, onMenu)
    }
}

/** Read posts get a dimmed title (the `onSurfaceRead` role, which keeps 4.5:1 contrast), as in Apollo. */
@Composable
private fun titleColor(isRead: Boolean): Color =
    if (isRead) OrbitColors.OnSurfaceRead else MaterialTheme.colorScheme.onSurface

@Composable
private fun CompactPost(
    post: Post,
    isRead: Boolean,
    appearance: AppearanceSettings,
    blur: MediaBlur,
    menu: PostMenuOptions,
    preloadVideo: Boolean,
    onEvent: (FeedEvent) -> Unit,
) {
    // Apollo's Compact Posts options: thumbnail size and side, a text icon for self posts, and vote buttons.
    val thumbSize = compactThumbnailSize(appearance.compactThumbnailSize)
    val thumb = post.media.rowThumbnailUrl(post.thumbnailUrl)
    // Media with no poster (common on Lemmy/PieFed) shows a frame from the video or its host's cover instead of no thumbnail.
    val still = post.media.posterlessStill()
    val thumbnail: (@Composable () -> Unit)? = when {
        thumb != null || still != null -> {
            {
                val hold = rememberMediaHold(post, onEvent)
                if (preloadVideo && !blur.blurred) PreloadVideo(post.media)
                PeekableMedia(
                    modifier = Modifier.warmVideoOnPress(post.media.takeIf { !blur.blurred }),
                    peekUrl = if (blur.blurred || hold != null) null else post.media.peekImageUrl() ?: thumb,
                    onOpen = { if (blur.blurred) blur.onReveal() else openMedia(post, onEvent) },
                    onHold = hold?.takeIf { !blur.blurred },
                ) {
                    // A link's picture has no twin on the post page, so it goes to the link's card there.
                    val link = post.media is Media.Link
                    SharedRowElement(
                        key = if (link) PostPartKey(post.id, PostPart.Link) else PostMediaKey(post.id, blur.blurred),
                        crossfade = FlightFit.Whole.takeIf { link },
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.size(thumbSize).clip(MaterialTheme.shapes.medium),
                        content = { RemoteImage(url = thumb, contentDescription = null, blurred = blur.blurred, still = still, modifier = Modifier.fillMaxSize().videoInFlight(post.media.takeIf { !blur.blurred })) },
                    )
                }
            }
        }
        post.isSelf && appearance.compactSelfThumbnails -> {
            { SelfPostThumbnail(Modifier.size(thumbSize)) }
        }
        else -> null
    }
    val votes: (@Composable () -> Unit)? = if (appearance.compactVoteButtons && menu.capabilities.canVote) {
        {
            SharedPart(post, PostPart.Votes, fit = FlightFit.Own) {
                VoteControls(
                    post.score,
                    post.vote,
                    canVote = true,
                    canDownvote = menu.capabilities.canDownvote,
                    vertical = true,
                    onVote = { onEvent(FeedEvent.Vote(post, it)) },
                )
            }
        }
    } else {
        null
    }
    Row(
        Modifier.padding(horizontal = Dimens.pagePadding, vertical = Dimens.space12),
        horizontalArrangement = Arrangement.spacedBy(Dimens.space12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (appearance.compactVoteSide == RowSide.Left) votes?.invoke()
        if (appearance.compactThumbnailSide == RowSide.Left) thumbnail?.invoke()
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.space4)) {
            SharedPart(post, PostPart.Title) {
                Text(
                    post.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = titleColor(isRead),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            // Without vote buttons the row below says how many comments there are too; one of the two flies.
            PostMeta(post, sharesCommentCount = votes != null)
            // With vote buttons beside the row the score is already there.
            if (votes == null) {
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
                }
            }
        }
        if (appearance.compactThumbnailSide == RowSide.Right) thumbnail?.invoke()
        if (appearance.compactVoteSide == RowSide.Right) votes?.invoke()
    }
}

/** Whether a row's media is blurred right now, and how a tap shows it in place. */
private class MediaBlur(val blurred: Boolean, val onReveal: () -> Unit)

@Composable
private fun PostMediaPreview(
    post: Post,
    blur: MediaBlur,
    playback: FeedPlayback,
    onEvent: (FeedEvent) -> Unit,
) {
    val uriHandler = LocalUriHandler.current
    when (val media = post.media) {
        Media.None -> Unit
        is Media.Link -> SharedPart(post, PostPart.Link, shape = MaterialTheme.shapes.large) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth().throttledClickable { uriHandler.openUri(media.url) },
            ) {
                Row(Modifier.padding(Dimens.space12), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Dimens.space12)) {
                    if (media.previewUrl != null) {
                        Box(contentAlignment = Alignment.Center) {
                            RemoteImage(media.previewUrl, null, Modifier.size(56.dp).clip(MaterialTheme.shapes.medium), blurred = blur.blurred)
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
        }
        else -> {
            val aspect = media.aspectRatio().coerceIn(0.6f, 2.2f)
            val blurred = blur.blurred
            // Blurred (NSFW/spoiler) media never autoplays: it stays hidden until revealed.
            val isActive by remember(playback, post.id) { derivedStateOf { playback.isActive(post.id) } }
            val playing = media.playsInline() && isActive && !blurred
            // A video that has played stays in its row, paused on its frame, until the row scrolls away. Putting the
            // thumbnail back while it's still in view would need a copy of that frame at once, in the middle of a scroll.
            var hasPlayed by remember(media) { mutableStateOf(false) }
            SideEffect { if (playing) hasPlayed = true }
            val showsVideo = playing || (hasPlayed && playback.autoplay && !blurred)
            // Like the poster image, the video starts loading as soon as the list composes the row (just before
            // it scrolls in), so it plays at once when it reaches the middle instead of buffering then.
            if (playback.autoplay && !blurred) PreloadVideo(media)
            val poster = @Composable { posterModifier: Modifier ->
                RemoteImage(
                    url = media.previewImageUrl(),
                    still = media.posterlessStill(),
                    contentDescription = post.title,
                    contentScale = ContentScale.Crop,
                    blurred = blurred,
                    modifier = posterModifier.videoInFlight(media.takeIf { !blurred }),
                )
            }
            // The poster is what flies to the post or the viewer: a playing video's surface can't fly itself,
            // so the poster sits under it and goes in its place, showing the video as it goes (videoInFlight).
            val sharedPoster = @Composable { sharedModifier: Modifier, shape: Shape ->
                SharedRowElement(
                    key = PostMediaKey(post.id, blurred),
                    shape = shape,
                    modifier = sharedModifier,
                    content = { poster(Modifier.fillMaxSize()) },
                )
            }
            if (media is Media.Gallery && media.images.size >= 2) {
                // Apollo's 2–3 tile mosaic; each tile opens the viewer at its own image.
                Box(Modifier.clip(MaterialTheme.shapes.large)) {
                    GalleryMosaic(
                        gallery = media,
                        blurred = blurred,
                        onOpen = { index -> if (blurred) blur.onReveal() else onEvent(FeedEvent.OpenMedia(post, index)) },
                        first = { sharedPoster(it, mosaicFirstTileShape()) },
                    )
                    if (blurred) RevealPill(post, Modifier.align(Alignment.Center))
                }
                return
            }
            // Images peek on hold; videos and GIFs open Apollo's Copy Link / Save / Share menu instead.
            val hold = rememberMediaHold(post, onEvent)
            PeekableMedia(
                peekUrl = if (blurred || hold != null) null else media.peekImageUrl(),
                onOpen = { if (blurred) blur.onReveal() else openMedia(post, onEvent) },
                onHold = hold?.takeIf { !blurred },
                modifier = Modifier.warmVideoOnPress(media.takeIf { !blurred }),
            ) {
                Box(Modifier.fillMaxWidth().heightIn(max = 520.dp).aspectRatio(aspect).clip(MaterialTheme.shapes.large)) {
                    sharedPoster(Modifier.fillMaxSize(), MaterialTheme.shapes.large)
                    if (playing && media is Media.Image) {
                        // A GIF file plays as an animated image over its still poster.
                        RemoteImage(media.url, post.title, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, animate = true)
                    } else if (showsVideo && media is Media.Video) {
                        InlineVideo(
                            source = media.toVideoSource(),
                            muted = !playback.isUnmuted(post.id),
                            onToggleMute = { playback.toggleMute(post.id) },
                            showProgress = playback.showProgress,
                            active = playing,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    if (blurred) RevealPill(post, Modifier.align(Alignment.Center))
                    MediaBadge(media, playing, Modifier.align(Alignment.BottomEnd).padding(Dimens.space8))
                }
            }
        }
    }
}

@Composable
private fun MediaBadge(media: Media, playing: Boolean, modifier: Modifier = Modifier) {
    val label = when (media) {
        is Media.Gallery -> pluralStringResource(Res.plurals.feed_image_count, media.images.size, media.images.size)
        is Media.Video -> if (media.isGif) stringResource(Res.string.feed_badge_gif) else null
        is Media.Image -> if (media.animated) stringResource(Res.string.feed_badge_gif) else null
        is Media.Hosted -> if (media.host == MediaHost.ImgurAlbum) stringResource(Res.string.feed_badge_album) else null
        else -> null
    }
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(Dimens.space4)) {
        if ((media is Media.Video && !media.isGif && !playing) || (media is Media.Hosted && media.host != MediaHost.ImgurAlbum)) {
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.8f),
                content = { Icon(Icons.Filled.PlayArrow, stringResource(DsRes.string.video), Modifier.padding(Dimens.space8), tint = MaterialTheme.colorScheme.inverseOnSurface) },
            )
        }
        if (label != null) {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.8f),
                content = { Text(label, Modifier.padding(horizontal = Dimens.space8, vertical = Dimens.space4), color = MaterialTheme.colorScheme.inverseOnSurface, style = MaterialTheme.typography.labelMedium) },
            )
        }
    }
}

@Composable
private fun PostFooter(post: Post, menu: PostMenuOptions, onEvent: (FeedEvent) -> Unit, onMenu: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        // Several rows show the same r/ name: only the tapped one flies into the subreddit's title.
        val source = rememberSaveable { Random.nextLong() }
        val sources = LocalSharedElementSources.current
        Column(Modifier.weight(1f)) {
            PostMeta(post, showSubreddit = true, subredditSource = source) {
                sources.claim(SubredditNameKey(post.subreddit), source)
                onEvent(FeedEvent.OpenSubreddit(post.subreddit))
            }
        }
        SharedPart(post, PostPart.Votes, fit = FlightFit.Own) {
            VoteControls(
                post.score,
                post.vote,
                canVote = menu.capabilities.canVote,
                canDownvote = menu.capabilities.canDownvote,
                onVote = { onEvent(FeedEvent.Vote(post, it)) },
            )
        }
        SharedPart(
            post,
            PostPart.Menu,
            content = { OrbitIconButton(onClick = onMenu, content = { Icon(Icons.Filled.MoreVert, stringResource(DsRes.string.action_more)) }) },
        )
    }
}

@OptIn(ExperimentalTime::class)
@Composable
private fun PostMeta(
    post: Post,
    showSubreddit: Boolean = true,
    subredditSource: Any? = null,
    sharesCommentCount: Boolean = true,
    onSubredditClick: (() -> Unit)? = null,
) {
    val now = Clock.System.now().epochSeconds
    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.space4), verticalAlignment = Alignment.CenterVertically) {
        if (showSubreddit && onSubredditClick != null) {
            // Inline reach (AUDIT T2): a tap beside the link opens the post, not the subreddit.
            OrbitTextLink(
                text = "r/${post.subreddit}",
                textModifier = Modifier.orbitSharedBounds(SubredditNameKey(post.subreddit), source = subredditSource),
                textFrame = { text -> SharedPart(post, PostPart.Community, content = text) },
                onClick = onSubredditClick,
            )
        } else if (showSubreddit) {
            SharedPart(
                post,
                PostPart.Community,
                content = { Text("r/${post.subreddit}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary) },
            )
        }
        // A long username gives way first; the age, stats and comment count always show.
        SharedPart(post, PostPart.Author, Modifier.weight(1f, fill = false)) {
            Text(
                "· ${post.author}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        SharedPart(post, PostPart.Age) {
            Text(
                "· ${relativeAge(post.createdUtcSeconds, now)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
        val stats = post.stats()
        if (!stats.isPlain) SharedPart(post, PostPart.Stats, content = { ContentStatsRow(stats, now) })
        val comments = @Composable {
            Text(
                "· ${compactCount(post.commentCount)} 💬",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
        if (sharesCommentCount) SharedPart(post, PostPart.CommentCount, content = comments) else comments()
    }
}

@Composable
private fun PostFlags(post: Post) {
    val pinned = stringResource(DsRes.string.pinned)
    val nsfw = stringResource(DsRes.string.nsfw)
    val spoiler = stringResource(DsRes.string.spoiler)
    val flags = buildList {
        if (post.isStickied) add(pinned)
        if (post.isNsfw) add(nsfw)
        if (post.isSpoiler) add(spoiler)
        post.flair?.let(::add)
    }
    if (flags.isEmpty()) return
    Row(
        horizontalArrangement = Arrangement.spacedBy(Dimens.space8),
        content = { flags.forEach { OrbitTagChip(it) } },
    )
}

/**
 * A post's ••• sheet (button or long-press), in Apollo's order: votes, Save, Reply, Author, Subreddit, Hide,
 * Hide Posts Above, Share, Share as Image, Crosspost, Report, then Filter and Open in browser. Only what
 * the source can do.
 */
@Composable
private fun postActions(post: Post, menu: PostMenuOptions, onEvent: (FeedEvent) -> Unit, onFollowUp: (PostFollowUp) -> Unit): List<SheetAction> {
    val uriHandler = LocalUriHandler.current
    val can = menu.capabilities
    return buildList {
        if (can.canVote) add(
            SheetAction(if (post.vote == VoteDirection.Up) stringResource(DsRes.string.action_undo_upvote) else stringResource(DsRes.string.action_upvote), Icons.Filled.KeyboardArrowUp) {
                onEvent(FeedEvent.Vote(post, post.vote.toggled(VoteDirection.Up)))
            },
        )
        if (can.canDownvote) add(
            SheetAction(if (post.vote == VoteDirection.Down) stringResource(DsRes.string.action_undo_downvote) else stringResource(DsRes.string.action_downvote), Icons.Filled.KeyboardArrowDown) {
                onEvent(FeedEvent.Vote(post, post.vote.toggled(VoteDirection.Down)))
            },
        )
        if (can.canSave) add(SheetAction(if (post.isSaved) stringResource(DsRes.string.action_unsave) else stringResource(DsRes.string.action_save), Icons.Filled.Star) { onEvent(FeedEvent.ToggleSave(post)) })
        if (can.canComment) add(SheetAction(stringResource(DsRes.string.action_reply), Icons.Filled.Edit) { onEvent(FeedEvent.Reply(post)) })
        add(SheetAction(stringResource(DsRes.string.action_author, post.author), Icons.Filled.Person) { onEvent(FeedEvent.OpenUser(post.author)) })
        add(SheetAction(stringResource(DsRes.string.action_go_to_subreddit, post.subreddit), Icons.AutoMirrored.Filled.ArrowForward) { onEvent(FeedEvent.OpenSubreddit(post.subreddit)) })
        add(SheetAction(stringResource(DsRes.string.action_hide), Icons.Filled.Close) { onEvent(FeedEvent.Hide(post)) })
        add(SheetAction(stringResource(Res.string.hide_posts_above), Icons.Filled.KeyboardArrowUp) { onEvent(FeedEvent.HidePostsAbove(post)) })
        add(SheetAction(stringResource(DsRes.string.action_share), Icons.Filled.Share) { onFollowUp(PostFollowUp.Share) })
        add(SheetAction(stringResource(DsRes.string.action_share_as_image), Icons.Filled.Face) { onFollowUp(PostFollowUp.ShareImage) })
        // Apollo's Save Image / Save GIF / Download Video and Share Album Link.
        addAll(postMediaActions(post.media, post.albumLink(), onSave = { onEvent(FeedEvent.SaveMedia(post)) }))
        if (can.canCrosspost) add(SheetAction(stringResource(DsRes.string.action_crosspost), Icons.Filled.Refresh) { onEvent(FeedEvent.Crosspost(post)) })
        // Edit, Mark NSFW / Spoiler and Delete on your own post.
        addAll(
            ownPostActions(post, menu.isMine, can) { action ->
                when (action) {
                    OwnPostAction.Edit -> onEvent(FeedEvent.EditPost(post))
                    OwnPostAction.RequestDelete -> onFollowUp(PostFollowUp.Delete)
                    is OwnPostAction.SetNsfw -> onEvent(FeedEvent.SetNsfw(post, action.nsfw))
                    is OwnPostAction.SetSpoiler -> onEvent(FeedEvent.SetSpoiler(post, action.spoiler))
                    OwnPostAction.SetFlair -> onEvent(FeedEvent.OpenFlairPicker(post))
                }
            },
        )
        if (can.canReport) add(SheetAction(stringResource(DsRes.string.action_report), Icons.Filled.Warning, destructive = true) { onFollowUp(PostFollowUp.Report) })
        if (menu.canFilterSubreddit) {
            add(SheetAction(stringResource(Res.string.filter_named_subreddit, post.subreddit), Icons.Filled.Clear) { onEvent(FeedEvent.SetSubredditFiltered(post.subreddit, filtered = true)) })
        }
        add(SheetAction(stringResource(DsRes.string.action_open_in_browser), Icons.AutoMirrored.Filled.ExitToApp) { uriHandler.openUri(post.webUrl) })
    }
}

/** What a post's ••• menu offers: depends on the feed it's in and on what the source can do. */
@Immutable
data class PostMenuOptions(
    val canFilterSubreddit: Boolean,
    val capabilities: SourceCapabilities = SourceCapabilities.All,
    /** Your own post: Edit, Mark NSFW / Spoiler and Delete join the menu. */
    val isMine: Boolean = false,
)

/**
 * The feed's own ••• sheet. New post comes first, as in Apollo (and keeps the top bar to two actions),
 * then Hide Read Posts, the per-subreddit Compact/Large toggle and Filter Subreddit.
 */
@Composable
private fun FeedMenu(state: FeedState) {
    ActionSheetButton(contentDescription = stringResource(Res.string.feed_options), title = state.title) {
        buildList {
            if (state.capabilities.canSubmit) add(SheetAction(stringResource(Res.string.new_post), Icons.Filled.Add) { state.eventSink(FeedEvent.NewPost) })
            if (state.hasReadPosts) add(SheetAction(stringResource(Res.string.hide_read_posts), Icons.Filled.Check) { state.eventSink(FeedEvent.HideRead) })
            val other = if (state.layout == PostLayout.Large) PostLayout.Compact else PostLayout.Large
            add(
                SheetAction(
                    label = if (other == PostLayout.Compact) stringResource(Res.string.compact_posts) else stringResource(Res.string.large_posts),
                    icon = Icons.AutoMirrored.Filled.List,
                    supportingText = state.subreddit?.let { stringResource(Res.string.layout_for_subreddit, it) } ?: stringResource(Res.string.layout_for_home),
                ) { state.eventSink(FeedEvent.SetLayout(other)) },
            )
            communityActions(state)
            if (state.isAggregate && state.signedIn && state.capabilities.canSubscribe) {
                val excluding = state.feedSettings.excludeSubscriptions
                add(
                    SheetAction(
                        label = stringResource(if (excluding) Res.string.feed_include_subscriptions else Res.string.feed_exclude_subscriptions),
                        icon = Icons.Filled.Clear,
                        supportingText = if (excluding) null else stringResource(Res.string.feed_exclude_subscriptions_summary),
                    ) { state.eventSink(FeedEvent.SetExcludeSubscriptions(!excluding)) },
                )
            }
            state.subreddit?.let { sub ->
                val filtered = state.feedSettings.filters.isSubredditFiltered(sub)
                add(
                    SheetAction(
                        label = if (filtered) stringResource(Res.string.unfilter_subreddit) else stringResource(Res.string.filter_subreddit),
                        icon = Icons.Filled.Clear,
                        supportingText = if (filtered) null else stringResource(Res.string.filter_subreddit_summary, sub),
                    ) { state.eventSink(FeedEvent.SetSubredditFiltered(sub, filtered = !filtered)) },
                )
            }
        }
    }
}

/**
 * Apollo's subreddit ••• rows, in its order: Subscribe, Favorite (after New post), then Sidebar, Rules, Add to
 * Multireddit, View Moderators and Share. Each needs its source feature; Subscribe also needs an account.
 */
@Composable
private fun MutableList<SheetAction>.communityActions(state: FeedState) {
    if (state.subreddit == null) return
    val caps = state.capabilities
    val info = state.community
    if (info != null && state.signedIn && caps.canSubscribe) {
        add(
            SheetAction(stringResource(if (info.isSubscribed) DsRes.string.action_unsubscribe else DsRes.string.action_subscribe), Icons.Filled.Add) {
                state.eventSink(FeedEvent.ToggleSubscribe)
            },
        )
    }
    add(
        SheetAction(stringResource(if (state.isFavorite) DsRes.string.action_unfavorite else DsRes.string.action_favorite), Icons.Filled.Star) {
            state.eventSink(FeedEvent.ToggleFavorite)
        },
    )
    if (caps.hasCommunityInfo) {
        add(SheetAction(stringResource(Res.string.feed_sidebar), Icons.Filled.Info) { state.eventSink(FeedEvent.OpenCommunityInfo(CommunityInfoScreen.Section.About)) })
    }
    if (caps.hasCommunityRules) {
        add(SheetAction(stringResource(Res.string.feed_rules), Icons.AutoMirrored.Filled.List) { state.eventSink(FeedEvent.OpenCommunityInfo(CommunityInfoScreen.Section.Rules)) })
    }
    if (caps.hasMultireddits && state.signedIn) {
        add(SheetAction(stringResource(Res.string.feed_add_to_multireddit), Icons.Filled.Add) { state.eventSink(FeedEvent.PickMultireddit) })
    }
    if (caps.canSetUserFlair && state.signedIn) {
        add(SheetAction(stringResource(DsRes.string.action_set_user_flair), Icons.Filled.Face) { state.eventSink(FeedEvent.OpenFlairPicker(post = null)) })
    }
    if (caps.hasModerators) {
        add(SheetAction(stringResource(Res.string.feed_view_moderators), Icons.Filled.Person) { state.eventSink(FeedEvent.OpenCommunityInfo(CommunityInfoScreen.Section.Moderators)) })
    }
    state.webUrl?.takeIf { it.isNotBlank() }?.let { url ->
        val share = rememberShareText()
        add(SheetAction(stringResource(DsRes.string.action_share), Icons.Filled.Share) { share(url) })
    }
}

/** "Add to Multireddit": your multireddits, or a note when there are none. */
@Composable
private fun MultiredditPicker(community: String, multireddits: List<Multireddit>, onEvent: (FeedEvent) -> Unit) {
    if (multireddits.isEmpty()) {
        OrbitBottomSheet(onDismiss = { onEvent(FeedEvent.DismissMultiredditPicker) }, title = stringResource(Res.string.feed_add_to_multireddit)) {
            Text(
                stringResource(Res.string.feed_no_multireddits),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(Dimens.pagePadding),
            )
        }
        return
    }
    ActionSheet(
        actions = multireddits.map { multi ->
            SheetAction(multi.name, Icons.AutoMirrored.Filled.List, selected = multi.communities.any { it.equals(community, ignoreCase = true) }) {
                onEvent(FeedEvent.AddToMultireddit(multi))
            }
        },
        onDismiss = { onEvent(FeedEvent.DismissMultiredditPicker) },
        title = stringResource(Res.string.feed_pick_multireddit, community),
    )
}

/** The Jump Bar in a sheet: a picked feed goes to [onOpen]; closing it calls [onDismiss]. */
@Composable
private fun FeedSwitcherSheet(onOpen: (Screen) -> Unit, onDismiss: () -> Unit) {
    OrbitBottomSheet(onDismiss = onDismiss, fullHeight = true) {
        CircuitContent(
            screen = CommunitySwitcherScreen,
            onNavEvent = { event -> if (event is NavEvent.GoTo) onOpen(event.screen) else onDismiss() },
        )
    }
}

@Composable
private fun searchSortLabel(sort: SearchSort, time: TimeRange?): String =
    if (time != null && sort.supportsTimeRange) stringResource(DsRes.string.sort_with_time_range, sort.label(), time.label()) else sort.label()

/** Apollo's in-feed search: searches this feed's community (or everything on Home/Popular/All) on submit. */
@Composable
private fun FeedSearchField(search: FeedSearch, community: String?, onEvent: (FeedEvent) -> Unit, modifier: Modifier = Modifier) {
    val focus = remember { FocusRequester() }
    // Opening the field puts the cursor in it; the Search tab's results arrive already searched, so they don't.
    LaunchedEffect(Unit) { if (search.query == null) focus.requestFocus() }
    OrbitTextField(
        value = search.text,
        onValueChange = { onEvent(FeedEvent.SearchTextChanged(it)) },
        style = OrbitTextFieldStyle.Search,
        leadingIcon = Icons.Filled.Search,
        placeholder = community?.let { stringResource(Res.string.feed_search_hint_in, "r/$it") } ?: stringResource(Res.string.feed_search_hint),
        singleLine = true,
        trailing = if (!search.canClose) null else {
            {
                OrbitIconButton(
                    onClick = { onEvent(FeedEvent.CloseSearch) },
                    content = { Icon(Icons.Filled.Close, stringResource(DsRes.string.action_close)) },
                )
            }
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onEvent(FeedEvent.SubmitSearch) }),
        modifier = modifier.fillMaxWidth().padding(horizontal = Dimens.pagePadding, vertical = Dimens.space8).focusRequester(focus),
    )
}

@Composable
private fun sortLabel(sort: FeedSort, time: TimeRange?): String =
    if (time != null && sort.supportsTimeRange) stringResource(DsRes.string.sort_with_time_range, sort.label(), time.label()) else sort.label()

private fun shouldBlur(post: Post, appearance: AppearanceSettings): Boolean =
    (post.isNsfw && appearance.blurNsfw) || (post.isSpoiler && appearance.blurSpoilers)

/** A subreddit's feed title is where the tapped r/ name (or search result) lands. */
@Composable
private fun sharedFeedTitle(subreddit: String?): Modifier =
    if (subreddit != null) Modifier.orbitSharedBounds(SubredditNameKey(subreddit)) else Modifier

/** A [part] of the row that the post's page shows too, in its own style: it flies there in a two-pane layout. */
@Composable
private fun SharedPart(
    post: Post,
    part: PostPart,
    modifier: Modifier = Modifier,
    shape: Shape = RectangleShape,
    fit: FlightFit = FlightFit.Whole,
    content: @Composable () -> Unit,
) {
    SharedRowElement(PostPartKey(post.id, part), modifier, shape, crossfade = fit, content = content)
}

private fun openMedia(post: Post, onEvent: (FeedEvent) -> Unit) {
    if (post.media is Media.Link || post.media == Media.None) {
        onEvent(FeedEvent.OpenPost(post, inline = false))
    } else {
        onEvent(FeedEvent.OpenMedia(post))
    }
}




/**
 * Which feed video plays inline and which one (if any) has its sound on. The ids stay behind their states: a row asks
 * about itself, so a video starting or stopping recomposes its own row and not every row on screen.
 */
@Stable
class FeedPlayback(
    private val activeId: State<String?>,
    private val unmutedId: MutableState<String?>,
    val showProgress: Boolean,
    /** Autoplay is on (and allowed on this network): rows preload their video so it starts as soon as it plays. */
    val autoplay: Boolean,
) {
    fun isActive(postId: String): Boolean = activeId.value == postId

    fun isUnmuted(postId: String): Boolean = unmutedId.value == postId

    fun toggleMute(postId: String) {
        unmutedId.value = if (isUnmuted(postId)) null else postId
    }
}

/**
 * The id of the video or GIF post that plays inline: the one whose row is closest to the middle of the list viewport,
 * once it has stayed there for a moment ([settledAutoplay]), so a fling past many videos never builds a player
 * per row. Null when autoplay is off (or set to Wi-Fi only while on a metered network) or the feed uses compact
 * rows (thumbnails only). Blurred posts are skipped by the row itself.
 */
@Composable
private fun rememberActiveVideoId(posts: List<Post>, enabled: Boolean, listState: LazyListState): State<String?> {
    val videoIds = remember(posts) { posts.filter { it.media.playsInline() }.mapTo(HashSet<Any>()) { it.id } }
    val nearestMiddle = remember(videoIds, enabled) {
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
    return remember(nearestMiddle) { snapshotFlow { nearestMiddle.value }.settledAutoplay() }.collectAsState(null)
}

/** The feed's whole-body states, which [OrbitCrossfade] fades between. */
/** List rows above the first post: the community header, or the note that Home is showing All. */
private fun FeedState.leadingRows(): Int = (if (community != null) 1 else 0) + (if (homeShowsAll) 1 else 0)

private enum class FeedBody { Loading, MissingKey, Error, Posts }

private fun FeedState.bodyKind(): FeedBody = when {
    isLoading -> FeedBody.Loading
    missingKeyFor != null && posts.isEmpty() -> FeedBody.MissingKey
    error != null && posts.isEmpty() -> FeedBody.Error
    else -> FeedBody.Posts
}
