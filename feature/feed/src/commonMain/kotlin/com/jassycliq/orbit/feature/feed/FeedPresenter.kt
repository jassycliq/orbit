@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.jassycliq.orbit.feature.feed

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.jassycliq.orbit.core.navigation.rememberOpenDetail
import com.jassycliq.orbit.core.coroutines.PresenterScopes
import com.jassycliq.orbit.core.coroutines.runSuspendCatching
import com.jassycliq.orbit.core.designsystem.resources.Res as DsRes
import com.jassycliq.orbit.core.designsystem.resources.share_image_failed
import com.jassycliq.orbit.core.designsystem.resources.toast_copied
import com.jassycliq.orbit.core.designsystem.resources.toast_flair_set
import com.jassycliq.orbit.core.designsystem.resources.toast_no_flair
import com.jassycliq.orbit.core.designsystem.resources.toast_marked_nsfw
import com.jassycliq.orbit.core.designsystem.resources.toast_marked_spoiler
import com.jassycliq.orbit.core.designsystem.resources.toast_post_deleted
import com.jassycliq.orbit.core.designsystem.resources.toast_unmarked_nsfw
import com.jassycliq.orbit.core.designsystem.resources.toast_unmarked_spoiler
import com.jassycliq.orbit.core.designsystem.resources.toast_reply_posted
import com.jassycliq.orbit.core.designsystem.resources.toast_reported
import com.jassycliq.orbit.core.designsystem.userMessage
import com.jassycliq.orbit.core.designsystem.components.FlairPicker
import com.jassycliq.orbit.core.model.ApiCredentials
import com.jassycliq.orbit.core.model.CommunityInfo
import com.jassycliq.orbit.core.model.CommunityList
import com.jassycliq.orbit.core.model.ContentRef
import com.jassycliq.orbit.core.model.FeedTarget
import com.jassycliq.orbit.core.model.Multireddit
import com.jassycliq.orbit.core.model.FeedFilters
import com.jassycliq.orbit.core.model.FeedSort
import com.jassycliq.orbit.core.model.FeedSortChoice
import com.jassycliq.orbit.core.model.Page
import com.jassycliq.orbit.core.model.Post
import com.jassycliq.orbit.core.model.SearchSort
import com.jassycliq.orbit.core.model.ReadMarking
import com.jassycliq.orbit.core.model.SourceRequirement
import com.jassycliq.orbit.core.model.TimeRange
import com.jassycliq.orbit.core.model.UpvoteOnSave
import com.jassycliq.orbit.core.model.VoteDirection
import com.jassycliq.orbit.core.model.missingApiKeyService
import com.jassycliq.orbit.core.model.missingSourceRequirement
import com.jassycliq.orbit.data.auth.AuthRepository
import com.jassycliq.orbit.data.settings.AppearanceSettings
import com.jassycliq.orbit.data.settings.CommunityPrefsRepository
import com.jassycliq.orbit.data.settings.DefaultFeed
import com.jassycliq.orbit.data.settings.FeedSettings
import com.jassycliq.orbit.data.settings.ReadHistoryRepository
import com.jassycliq.orbit.data.settings.SavedCategoryRepository
import com.jassycliq.orbit.data.settings.SettingsRepository
import com.jassycliq.orbit.data.source.CacheKey
import com.jassycliq.orbit.data.source.ContentCache
import com.jassycliq.orbit.data.source.ContentRepository
import com.jassycliq.orbit.feature.communities.screen.CommunitiesScreen
import com.jassycliq.orbit.feature.communities.screen.CommunityInfoScreen
import com.jassycliq.orbit.feature.composer.screen.ComposerScreen
import com.jassycliq.orbit.feature.feed.resources.Res
import com.jassycliq.orbit.feature.feed.resources.feed_hide_not_synced
import com.jassycliq.orbit.feature.feed.resources.feed_load_failed
import com.jassycliq.orbit.feature.feed.resources.feed_load_more_failed
import com.jassycliq.orbit.feature.feed.resources.feed_post_hidden
import com.jassycliq.orbit.feature.feed.resources.feed_posts_hidden
import com.jassycliq.orbit.feature.feed.resources.feed_subreddit_filtered
import com.jassycliq.orbit.feature.feed.resources.feed_subreddit_unfiltered
import com.jassycliq.orbit.feature.feed.resources.feed_added_to_multireddit
import com.jassycliq.orbit.feature.feed.resources.feed_subscribed
import com.jassycliq.orbit.feature.feed.resources.feed_title_all
import com.jassycliq.orbit.feature.feed.resources.feed_unsubscribed
import com.jassycliq.orbit.feature.feed.resources.feed_title_home
import com.jassycliq.orbit.feature.feed.resources.feed_title_popular
import com.jassycliq.orbit.feature.feed.resources.feed_title_search
import com.jassycliq.orbit.feature.feed.resources.feed_unknown_error
import com.jassycliq.orbit.feature.feed.screen.FeedScreen
import com.jassycliq.orbit.feature.media.screen.toViewerScreen
import com.jassycliq.orbit.feature.post.screen.PostScreen
import com.jassycliq.orbit.feature.profile.screen.ProfileScreen
import com.jassycliq.orbit.feature.settings.screen.ApiKeysScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.foundation.NavEvent
import com.slack.circuit.foundation.onNavEvent
import com.slack.circuit.retained.collectAsRetainedState
import com.slack.circuit.retained.rememberRetained
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import com.slack.circuit.runtime.rememberAnsweringNavigator
import com.jassycliq.orbit.core.media.MediaSaver
import com.jassycliq.orbit.core.media.message
import com.jassycliq.orbit.core.media.saveAll
import com.jassycliq.orbit.data.media.MediaResolver
import com.jassycliq.orbit.data.media.saveRequests
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock

@CircuitInject(FeedScreen::class, AppScope::class)
@Inject
class FeedPresenter(
    private val screen: FeedScreen,
    private val navigator: Navigator,
    private val source: ContentRepository,
    private val cache: ContentCache,
    private val settings: SettingsRepository,
    private val auth: AuthRepository,
    private val readHistory: ReadHistoryRepository,
    private val savedCategories: SavedCategoryRepository,
    private val communityPrefs: CommunityPrefsRepository,
    private val mediaResolver: MediaResolver,
    private val mediaSaver: MediaSaver,
    private val scopes: PresenterScopes,
) : Presenter<FeedState> {
    @Composable
    override fun present(): FeedState {
        if (!screen.isDefaultFeed) return present(remember { DefaultFeed(screen.subreddit, screen.title) })
        // The Posts tab's root. Null until read; a new default (or source) starts a fresh feed.
        val feed by communityPrefs.defaultFeed.collectAsRetainedState(null)
        return key(feed?.community, block = { present(feed) })
    }

    /** The screen's state on [feed]; null while the default feed is still being read, which loads nothing yet. */
    @Composable
    private fun present(feed: DefaultFeed?): FeedState {
        val feedSpec = feed?.community
        val capabilities by source.capabilities.collectAsState()
        val savedAppearance by settings.appearance.collectAsRetainedState(AppearanceSettings())
        // Null until read: the feed's first sort depends on them, and loading with a placeholder would load twice.
        val loadedFeedSettings: FeedSettings? by settings.feed.collectAsRetainedState(null)
        val feedSettings = loadedFeedSettings ?: FeedSettings()
        val rememberedSorts: Map<String, FeedSortChoice>? by communityPrefs.sorts.collectAsRetainedState(null)
        // Adding keys in Settings › API keys reloads the feed on the way back. Retained so coming back to the
        // feed starts from the keys it loaded with instead of null, which would look like a change and reload.
        val credentials by settings.credentials.collectAsRetainedState(null)
        val readList by readHistory.readPostIds.collectAsRetainedState(emptyList())
        val readIds = remember(readList) { readList.toHashSet() }
        // Page loads run in long-lived effects; read the latest history there, not the one they started with.
        val latestReadIds by rememberUpdatedState(readIds)
        val categories by savedCategories.categories.collectAsRetainedState(emptyList())
        val categoryOf by savedCategories.assignments.collectAsRetainedState(emptyMap())
        // Switching accounts reloads from page 1 (subscriptions, votes and hidden posts are per account).
        val accounts by auth.accounts.collectAsState()
        val activeAccount = accounts.active
        val feedKey = FeedSettings.feedKey(feedSpec)
        // The sort the feed opens on (remembered for this feed, else the default posts sort), fixed once settings are
        // read; a sort picked here replaces it.
        val sortsReady = feed != null && loadedFeedSettings != null && rememberedSorts != null
        val openingSort by rememberRetained(sortsReady) {
            val remembered = rememberedSorts?.get(feedKey)?.takeIf { feedSettings.rememberSubredditSort }
            mutableStateOf(if (sortsReady) FeedSortChoice.initial(remembered, feedSettings.defaultSort, capabilities.feedSorts) else null)
        }
        var pickedSort by rememberSaveable { mutableStateOf<FeedSort?>(null) }
        var pickedRange by rememberSaveable { mutableStateOf<TimeRange?>(null) }
        val sortChoice = pickedSort?.let { FeedSortChoice(it, pickedRange) } ?: openingSort
        // In-feed search (Apollo's search in place): the field's text, and the query the feed shows once it's
        // submitted. A screen opened with a query (the Search tab's post results) starts on it.
        var searchOpen by rememberSaveable { mutableStateOf(screen.query != null) }
        var searchText by rememberSaveable { mutableStateOf(screen.query.orEmpty()) }
        var activeQuery by rememberSaveable { mutableStateOf(screen.query?.trim()?.takeIf { it.isNotEmpty() }) }
        var pickedSearchSort by rememberSaveable { mutableStateOf<SearchSort?>(null) }
        var pickedSearchRange by rememberSaveable { mutableStateOf<TimeRange?>(null) }
        val searchSort = pickedSearchSort?.takeIf { it in capabilities.searchSorts } ?: capabilities.searchSorts.firstOrNull() ?: SearchSort.Relevance
        val searchRange = pickedSearchRange?.takeIf { searchSort.supportsTimeRange }
        val searchKey = activeQuery?.takeIf { capabilities.canSearchPosts }?.let { FeedSearchKey(it, searchSort, searchRange) }
        // The loaded pages are retained: the feed leaves composition whenever something covers it (the media
        // viewer, the composer, another tab) and must come back with the same posts, not reload from page 1.
        var reloadKey by rememberRetained { mutableIntStateOf(0) }
        var loadedKey by rememberRetained { mutableStateOf<FeedLoadKey?>(null) }
        var posts by rememberRetained { mutableStateOf(emptyList<Post>()) }
        var after by rememberRetained { mutableStateOf<String?>(null) }
        var endReached by rememberRetained { mutableStateOf(false) }
        var loading by rememberRetained { mutableStateOf(true) }
        var refreshing by remember { mutableStateOf(false) } // presenter-state-ok: in flight, cancelled with the screen
        var appending by remember { mutableStateOf(false) } // presenter-state-ok: in flight, cancelled with the screen
        var error by rememberRetained { mutableStateOf<String?>(null) }
        var missingKeyFor by rememberRetained { mutableStateOf<String?>(null) }
        var missingRequirement by rememberRetained { mutableStateOf(SourceRequirement.ClientId) }
        var message by rememberRetained { mutableStateOf<String?>(null) }
        val scope = scopes.rememberScope { message = it.userMessage() }
        var savingMedia by remember { mutableStateOf(false) } // presenter-state-ok: in flight, cancelled with the screen
        val openDetail = rememberOpenDetail()
        // Optimistic vote/save edits layered over the loaded pages.
        val overrides = rememberRetained { mutableStateMapOf<String, Post>() }
        var posted by rememberRetained { mutableStateOf<PostScreen?>(null) }
        var savedPrompt by rememberRetained { mutableStateOf<String?>(null) }
        var categoryPicker by rememberRetained { mutableStateOf<String?>(null) }
        var flairPicker by rememberRetained { mutableStateOf<FlairPicker?>(null) }
        // Posts hidden this session (Hide, Hide Posts Above, Hide Read). Signed in, they're hidden on Reddit
        // too, so they stay gone after a reload.
        var hiddenIds by rememberRetained { mutableStateOf(emptySet<String>()) }
        val signedIn = activeAccount != null
        val singleCommunity = FeedTarget.singleCommunity(feedSpec)
        val isAggregate = FeedTarget.isAggregate(feedSpec)
        val favorites by communityPrefs.favorites.collectAsRetainedState(emptyList())
        var community by rememberRetained { mutableStateOf<CommunityInfo?>(null) }
        var subscribing by remember { mutableStateOf(false) } // presenter-state-ok: in flight, cancelled with the screen
        var multiPicker by rememberRetained { mutableStateOf<List<Multireddit>?>(null) }
        var showSwitcher by rememberRetained { mutableStateOf(false) }
        // Names (lowercase) of your subscriptions, for "Exclude Subscriptions" on Popular/All.
        var subscribedNames by rememberRetained { mutableStateOf(emptySet<String>()) }

        // The header and the ••• menu's Subscribe come from the community's about page; without it the feed
        // simply has no header.
        scope.LaunchedEffect(singleCommunity, activeAccount, credentials, capabilities.hasCommunityInfo, onError = {}) {
            community = if (singleCommunity != null && capabilities.hasCommunityInfo) source.community(singleCommunity) else null
        }
        val excluding = isAggregate && feedSettings.excludeSubscriptions && signedIn
        scope.LaunchedEffect(excluding, activeAccount, onError = {}) {
            subscribedNames = if (excluding) source.subscriptions().mapTo(HashSet()) { it.name.lowercase() } else emptySet()
        }

        fun hide(toHide: List<Post>, announce: Boolean = true) {
            if (toHide.isEmpty()) return
            hiddenIds = hiddenIds + toHide.map { it.id }
            // Hiding the post you have open closes it.
            if (announce && toHide.any { it.id == (openDetail.screen as? PostScreen)?.postId }) openDetail.screen = null
            if (announce) {
                scope.launch {
                    message = if (toHide.size == 1) getString(Res.string.feed_post_hidden) else getPluralString(Res.plurals.feed_posts_hidden, toHide.size, toHide.size)
                }
            }
            // Hidden here either way; synced to the source only where it can hide posts.
            if (signedIn && capabilities.canHide) {
                scope.launch(onError = { message = getString(Res.string.feed_hide_not_synced, it.userMessage(Res.string.feed_unknown_error)) }) {
                    source.hideAll(toHide.map { it.ref })
                }
            }
        }

        // Auto Hide Read Posts: read posts are dropped whenever a page loads (not while you read, so a post
        // marked read on scroll doesn't vanish under your thumb).
        // "Disable in Subreddits" leaves single communities alone; Home, Popular, All and multireddits still hide.
        val autoHides = feedSettings.autoHideRead && !(feedSettings.autoHideReadOffInSubreddits && singleCommunity != null)
        fun autoHide(page: List<Post>) {
            if (autoHides) hide(ReadMarking.readPosts(page, latestReadIds), announce = false)
        }

        // "Blur NSFW" follows the account's own preference where the source shares it.
        var accountBlur by rememberRetained { mutableStateOf<Boolean?>(null) }
        val followAccountBlur = savedAppearance.nsfwBlurFollowsAccount && signedIn
        scope.LaunchedEffect(followAccountBlur, activeAccount, credentials, onError = { accountBlur = null }) {
            accountBlur = if (followAccountBlur) source.accountBlursNsfw() else null
        }
        val appearance = accountBlur?.takeIf { followAccountBlur }?.let { savedAppearance.copy(blurNsfw = it) } ?: savedAppearance

        // Page 1 loads once per key; returning to the feed with the same key keeps what's already loaded.
        val loadKey = FeedLoadKey(sortChoice, reloadKey, activeAccount, credentials, searchKey)

        // Home on Lemmy and PieFed lists only your subscriptions, so a new account's Home is empty (Reddit fills
        // an empty front page itself). With no subscriptions Home shows All instead, and says so.
        var homeShowsAll by rememberRetained { mutableStateOf(false) }
        val shownFeed = if (homeShowsAll) FeedTarget.ALL else feedSpec
        // Pages in a row that filters and hides left empty, so looking further for posts stops somewhere.
        var emptyPages by rememberRetained { mutableIntStateOf(0) }

        // A page of the feed, or of the search it's showing.
        suspend fun page(key: FeedLoadKey, choice: FeedSortChoice, cursor: String?, feed: String? = shownFeed): Page<Post> = when (val search = key.search) {
            null -> source.feed(feed, choice.sort, choice.timeRange, after = cursor)
            else -> source.searchPosts(search.query, feedSpec, search.sort, search.timeRange, after = cursor)
        }

        /** Swaps what the feed shows (a new search or sort): the list empties and page 1 loads for the new key. */
        fun startOver() {
            loading = true
            posts = emptyList()
        }
        scope.LaunchedEffect(
            loadKey,
            onError = {
                missingKeyFor = it.missingApiKeyService()
                missingRequirement = it.missingSourceRequirement() ?: SourceRequirement.ClientId
                error = it.userMessage(Res.string.feed_load_failed)
                // Cached posts stay on screen, where the error itself doesn't show.
                if (posts.isNotEmpty()) message = error
                loading = false
                refreshing = false
            },
        ) {
            // Settings haven't been read yet: the first real value is moments away, so load once with it.
            val choice = loadKey.sort
            if (loadKey.credentials == null || choice == null || loadedKey == loadKey) return@LaunchedEffect
            error = null
            missingKeyFor = null
            emptyPages = 0
            // What this feed showed last time, until the source answers. A refresh keeps what's on screen instead.
            val cached = if (posts.isEmpty() && loadKey.search == null) cache.get(CacheKey.Feed(feedSpec, choice.sort, choice.timeRange)) else null
            if (cached != null && cached.items.isNotEmpty()) {
                posts = cached.items
                autoHide(cached.items)
                after = cached.after
                endReached = cached.after == null
                loading = false
            }
            var page = page(loadKey, choice, cursor = null, feed = feedSpec)
            val fallBack = feedSpec == null && loadKey.search == null && loadKey.account != null && page.items.isEmpty() &&
                capabilities.canSubscribe && runSuspendCatching { source.subscriptions().isEmpty() }.getOrDefault(false)
            if (fallBack) page = page(loadKey, choice, cursor = null, feed = FeedTarget.ALL)
            homeShowsAll = fallBack
            if (cached != null && posts.size > cached.items.size) {
                // Already scrolled on to later pages: the posts stay where they are and only their numbers change.
                val fresh = page.items.associateBy { it.id }
                posts = posts.map { fresh[it.id] ?: it }
            } else {
                posts = page.items
                autoHide(page.items)
                after = page.after
                endReached = page.after == null
            }
            overrides.clear()
            loading = false
            refreshing = false
            loadedKey = loadKey
        }

        fun loadMore() {
            val cursor = after ?: return
            if (appending || endReached) return
            appending = true
            scope.launch(
                onError = {
                    message = it.userMessage(Res.string.feed_load_more_failed)
                    appending = false
                },
            ) {
                val choice = sortChoice ?: return@launch
                val page = page(loadKey, choice, cursor)
                val known = posts.mapTo(HashSet()) { it.id }
                val fresh = page.items.filter { it.id !in known }
                posts = posts + fresh
                autoHide(fresh)
                after = page.after
                endReached = page.after == null
                appending = false
            }
        }

        fun current(post: Post): Post = overrides[post.id] ?: post

        fun mutate(post: Post, change: (Post) -> Post, call: suspend (Post) -> Unit) {
            val before = current(post)
            val updated = change(before)
            overrides[post.id] = updated
            scope.launch(
                onError = {
                    overrides[post.id] = before
                    message = it.userMessage()
                },
            ) { call(updated) }
        }

        val composer = rememberAnsweringNavigator<ComposerScreen.Result>(navigator) { result ->
            when (result) {
                is ComposerScreen.Replied -> {
                    val parent = ContentRef.parse(result.parentKey)
                    posts.firstOrNull { it.ref == parent }?.let { p ->
                        val now = current(p)
                        overrides[p.id] = now.copy(commentCount = now.commentCount + 1)
                    }
                    scope.launch { message = getString(DsRes.string.toast_reply_posted) }
                }
                is ComposerScreen.Submitted -> posted = PostScreen(result.postId, result.subreddit)
                // An edit from a post's menu: show the new text (and the edited pencil) without a reload.
                is ComposerScreen.Edited -> {
                    val edited = ContentRef.parse(result.key)
                    posts.firstOrNull { it.ref == edited }?.let { p ->
                        overrides[p.id] = current(p).copy(selfText = result.body, editedUtcSeconds = Clock.System.now().epochSeconds)
                    }
                }
            }
        }

        val filters = feedSettings.filters
        val visible = posts
            .filter { it.id !in hiddenIds && !filters.hides(it, shownFeed) && !CommunityList.excludes(it, shownFeed, subscribedNames) }
            .map(::current)
        // Everything loaded was hidden or filtered: the list has nothing to scroll to the end of, so load the next
        // pages here until one shows something (or a few in a row don't).
        val looksFurther = visible.isEmpty() && posts.isNotEmpty() && !endReached && !loading && emptyPages < MAX_EMPTY_PAGES
        scope.LaunchedEffect(looksFurther, after, onError = {}) {
            if (looksFurther && !appending) {
                emptyPages++
                loadMore()
            }
        }
        val showsSomething = visible.isNotEmpty()
        scope.LaunchedEffect(showsSomething, onError = {}) { if (showsSomething) emptyPages = 0 }
        val emptyReason = when {
            visible.isNotEmpty() -> null
            posts.isEmpty() -> FeedEmptyReason.NoPosts
            looksFurther || appending -> FeedEmptyReason.LookingFurther
            else -> FeedEmptyReason.Filtered
        }
        val singleSubreddit = singleCommunity

        return FeedState(
            capabilities = capabilities,
            title = feed?.title ?: when (val sub = feedSpec) {
                null if feed == null -> ""
                null if screen.query != null -> stringResource(Res.string.feed_title_search)
                null -> stringResource(Res.string.feed_title_home)
                "all" -> stringResource(Res.string.feed_title_all)
                "popular" -> stringResource(Res.string.feed_title_popular)
                else -> "r/$sub"
            },
            sort = (sortChoice ?: FeedSortChoice.Default).sort,
            timeRange = sortChoice?.timeRange,
            posts = visible,
            emptyReason = emptyReason,
            homeShowsAll = homeShowsAll && activeQuery == null,
            isLoading = loading,
            isRefreshing = refreshing,
            isAppending = appending,
            endReached = endReached,
            error = error,
            missingKeyFor = missingKeyFor,
            missingRequirement = missingRequirement,
            appearance = appearance,
            layout = feedSettings.layoutFor(feedKey, appearance.postLayout),
            feedSettings = feedSettings,
            readIds = readIds,
            hasReadPosts = ReadMarking.readPosts(visible, readIds).isNotEmpty(),
            subreddit = singleSubreddit,
            canFilterSubreddits = FeedFilters.appliesSubredditFilters(feedSpec),
            selectedPost = openDetail.screen as? PostScreen,
            canGoBack = !screen.isDefaultFeed,
            community = community,
            isFavorite = singleCommunity != null && CommunityList.isFavorite(favorites, singleCommunity),
            subscribing = subscribing,
            signedIn = signedIn,
            username = activeAccount,
            flairPicker = flairPicker,
            isAggregate = isAggregate,
            multiredditPicker = multiPicker,
            showSwitcher = showSwitcher,
            webUrl = singleCommunity?.let(source::communityWebUrl),
            message = message,
            posted = posted,
            savedPrompt = savedPrompt,
            categoryPicker = categoryPicker,
            categories = categories,
            categoryOf = categoryOf,
            search = if (searchOpen) FeedSearch(searchText, searchKey?.query, searchSort, searchRange, canClose = screen.query == null) else null,
        ) { event ->
            when (event) {
                FeedEvent.Refresh -> {
                    refreshing = true
                    reloadKey++
                }
                FeedEvent.LoadMore -> loadMore()
                FeedEvent.OpenApiKeys -> navigator.goTo(ApiKeysScreen())
                FeedEvent.OpenSearch -> searchOpen = true
                is FeedEvent.SearchTextChanged -> searchText = event.text
                FeedEvent.SubmitSearch -> {
                    val query = searchText.trim()
                    if (query.isNotEmpty() && query != activeQuery) {
                        startOver()
                        activeQuery = query
                    }
                }
                FeedEvent.CloseSearch -> {
                    if (activeQuery != null) {
                        startOver()
                        activeQuery = null
                    }
                    searchOpen = false
                    searchText = ""
                }
                is FeedEvent.ChangeSearchSort -> {
                    startOver()
                    pickedSearchSort = event.sort
                    pickedSearchRange = event.timeRange
                }
                is FeedEvent.ChangeSort -> {
                    startOver()
                    pickedSort = event.sort
                    pickedRange = event.timeRange
                    if (feedSettings.rememberSubredditSort) {
                        scope.launch { communityPrefs.rememberSort(feedKey, FeedSortChoice(event.sort, event.timeRange)) }
                    }
                }
                is FeedEvent.OpenPost -> {
                    val screen = PostScreen(event.post.id, event.post.subreddit)
                    if (event.inline) openDetail.screen = screen else navigator.goTo(screen)
                }
                FeedEvent.ClosePostPane -> openDetail.screen = null
                is FeedEvent.OpenMedia ->
                    // Only the first image flies from its tile; a later mosaic tile opens without the flight.
                    event.post.media.toViewerScreen(event.index, event.post.id)
                        ?.let { if (event.index == 0) it else it.copy(fromPostMedia = false) }
                        ?.let { navigator.goTo(it) }
                is FeedEvent.OpenSubreddit -> navigator.goTo(FeedScreen(event.name))
                is FeedEvent.Vote -> mutate(
                    event.post,
                    change = { it.copy(vote = event.direction, score = it.score + it.vote.scoreDeltaTo(event.direction)) },
                    call = { source.vote(it.ref, event.direction) },
                )
                is FeedEvent.ToggleSave -> {
                    val now = current(event.post)
                    val upvote = UpvoteOnSave.applies(saving = !now.isSaved, enabled = feedSettings.upvoteOnSave, canVote = capabilities.canVote, current = now.vote)
                    mutate(
                        event.post,
                        change = { p ->
                            val saved = p.copy(isSaved = !p.isSaved)
                            if (upvote) saved.copy(vote = VoteDirection.Up, score = saved.score + saved.vote.scoreDeltaTo(VoteDirection.Up)) else saved
                        },
                        call = {
                            if (upvote) source.vote(it.ref, VoteDirection.Up)
                            source.setSaved(it.ref, it.isSaved)
                            if (it.isSaved) savedPrompt = it.ref.key else savedCategories.assign(it.ref.key, null)
                        },
                    )
                }
                is FeedEvent.OpenUser -> if (event.username != "[deleted]") navigator.goTo(ProfileScreen(event.username))
                is FeedEvent.Report -> scope.launch {
                    source.report(event.post.ref, event.reason)
                    message = getString(DsRes.string.toast_reported)
                }
                FeedEvent.Copied -> scope.launch { message = getString(DsRes.string.toast_copied) }
                // Save Image / Save GIF / Download Video from a post's menu or a video's hold menu; one at a time.
                is FeedEvent.SaveMedia -> if (!savingMedia) {
                    savingMedia = true
                    scope.launch(
                        onError = {
                            savingMedia = false
                            message = it.userMessage()
                        },
                    ) {
                        message = mediaSaver.saveAll(mediaResolver.saveRequests(event.post.media)).message()
                        savingMedia = false
                    }
                }
                FeedEvent.ShareImageFailed -> scope.launch { message = getString(DsRes.string.share_image_failed) }
                is FeedEvent.ScrolledPast -> if (feedSettings.markReadOnScroll) {
                    val passed = ReadMarking.scrolledPast(visible, event.fromIndex, event.toIndex, readIds)
                    if (passed.isNotEmpty()) scope.launch { passed.forEach { readHistory.markRead(it.id) } }
                }
                FeedEvent.HideRead -> hide(ReadMarking.readPosts(visible, readIds))
                is FeedEvent.Hide -> hide(listOf(event.post))
                is FeedEvent.HidePostsAbove -> hide(ReadMarking.postsAbove(visible, event.post))
                is FeedEvent.SetLayout -> scope.launch {
                    settings.updateFeed { it.copy(layoutByFeed = it.layoutByFeed + (feedKey to event.layout)) }
                }
                is FeedEvent.SetSubredditFiltered -> {
                    scope.launch {
                        settings.updateFeed {
                            it.copy(filters = if (event.filtered) it.filters.withSubreddit(event.subreddit) else it.filters.withoutSubreddit(event.subreddit))
                        }
                    }
                    scope.launch {
                        message = getString(if (event.filtered) Res.string.feed_subreddit_filtered else Res.string.feed_subreddit_unfiltered, event.subreddit)
                    }
                }
                is FeedEvent.PickCategory -> categoryPicker = event.key
                is FeedEvent.AssignCategory -> {
                    categoryPicker = null
                    scope.launch { savedCategories.assign(event.key, event.category) }
                }
                is FeedEvent.DeleteCategory -> scope.launch { savedCategories.delete(event.category) }
                FeedEvent.DismissCategoryPicker -> categoryPicker = null
                FeedEvent.SavedPromptShown -> savedPrompt = null
                is FeedEvent.Reply -> {
                    val p = event.post
                    val context = listOf(p.title, p.selfText).filter { it.isNotBlank() }.joinToString("\n\n")
                    composer.goTo(ComposerScreen(ComposerScreen.Reply(p.ref.key, p.author, context)))
                }
                is FeedEvent.EditPost -> composer.goTo(ComposerScreen(ComposerScreen.Edit(event.post.ref.key, current(event.post).selfText)))
                // Gone from the feed at once; back in place if the source refuses.
                is FeedEvent.DeletePost -> {
                    val id = event.post.id
                    hiddenIds = hiddenIds + id
                    scope.launch(
                        onError = {
                            hiddenIds = hiddenIds - id
                            message = it.userMessage()
                        },
                    ) {
                        source.delete(event.post.ref)
                        message = getString(DsRes.string.toast_post_deleted)
                    }
                }
                is FeedEvent.SetNsfw -> mutate(
                    event.post,
                    change = { it.copy(isNsfw = event.nsfw) },
                    call = {
                        source.setNsfw(it.ref, event.nsfw)
                        message = getString(if (event.nsfw) DsRes.string.toast_marked_nsfw else DsRes.string.toast_unmarked_nsfw)
                    },
                )
                is FeedEvent.SetSpoiler -> mutate(
                    event.post,
                    change = { it.copy(isSpoiler = event.spoiler) },
                    call = {
                        source.setSpoiler(it.ref, event.spoiler)
                        message = getString(if (event.spoiler) DsRes.string.toast_marked_spoiler else DsRes.string.toast_unmarked_spoiler)
                    },
                )
                is FeedEvent.OpenFlairPicker -> {
                    val community = event.post?.subreddit ?: singleCommunity
                    if (community != null) {
                        scope.launch {
                            val templates = source.flairTemplates(community, forUser = event.post == null)
                            if (templates.isEmpty()) {
                                message = getString(DsRes.string.toast_no_flair)
                            } else {
                                flairPicker = FlairPicker(community, templates, event.post?.id)
                            }
                        }
                    }
                }
                is FeedEvent.PickFlair -> flairPicker?.let { picker ->
                    flairPicker = null
                    val target = picker.postId?.let { id -> posts.firstOrNull { it.id == id } }
                    if (target != null) {
                        mutate(
                            target,
                            change = { it.copy(flair = event.template.text) },
                            call = {
                                source.setPostFlair(it.ref, picker.community, event.template)
                                message = getString(DsRes.string.toast_flair_set)
                            },
                        )
                    } else if (picker.postId == null && activeAccount != null) {
                        scope.launch {
                            source.setUserFlair(picker.community, activeAccount, event.template)
                            message = getString(DsRes.string.toast_flair_set)
                        }
                    }
                }
                FeedEvent.DismissFlairPicker -> flairPicker = null
                is FeedEvent.Crosspost -> {
                    val p = event.post
                    composer.goTo(ComposerScreen(ComposerScreen.Crosspost(p.id, p.title, p.subreddit, p.author, p.isNsfw)))
                }
                FeedEvent.NewPost -> {
                    val sub = feedSpec?.takeIf { it.isNotBlank() && '+' !in it && it !in setOf("all", "popular") }
                    composer.goTo(ComposerScreen(ComposerScreen.NewPost(sub.orEmpty())))
                }
                FeedEvent.OpenPosted -> posted?.let {
                    posted = null
                    navigator.goTo(it)
                }
                FeedEvent.PostedShown -> posted = null
                // The embedded post's "back" closes the pane instead of popping the feed.
                is FeedEvent.PaneNavigation ->
                    if (event.event is NavEvent.Pop) openDetail.screen = null else navigator.onNavEvent(event.event)
                FeedEvent.ToggleSubscribe -> {
                    val current = community
                    if (current != null && singleCommunity != null) {
                        val subscribe = !current.isSubscribed
                        subscribing = true
                        scope.launch(
                            onError = {
                                subscribing = false
                                message = it.userMessage()
                            },
                        ) {
                            source.setSubscribed(singleCommunity, subscribe)
                            community = current.copy(isSubscribed = subscribe)
                            subscribing = false
                            message = getString(if (subscribe) Res.string.feed_subscribed else Res.string.feed_unsubscribed, singleCommunity)
                        }
                    }
                }
                FeedEvent.ToggleFavorite -> singleCommunity?.let { name ->
                    scope.launch { communityPrefs.setFavorite(name, !CommunityList.isFavorite(favorites, name)) }
                }
                is FeedEvent.OpenCommunityInfo -> singleCommunity?.let { navigator.goTo(CommunityInfoScreen(it, event.section)) }
                FeedEvent.PickMultireddit -> scope.launch { multiPicker = source.multireddits() }
                is FeedEvent.AddToMultireddit -> {
                    multiPicker = null
                    singleCommunity?.let { name ->
                        scope.launch {
                            source.addToMultireddit(event.multireddit, name)
                            message = getString(Res.string.feed_added_to_multireddit, name, event.multireddit.name)
                        }
                    }
                }
                FeedEvent.DismissMultiredditPicker -> multiPicker = null
                is FeedEvent.SetExcludeSubscriptions -> scope.launch { settings.updateFeed { it.copy(excludeSubscriptions = event.exclude) } }
                FeedEvent.OpenSwitcher -> showSwitcher = true
                is FeedEvent.SwitcherClosed -> {
                    showSwitcher = false
                    event.picked?.let(navigator::goTo)
                }
                FeedEvent.MessageShown -> message = null
                FeedEvent.Back -> navigator.pop()
                FeedEvent.OpenCommunities -> navigator.goTo(CommunitiesScreen)
            }
        }
    }
}

/**
 * What page 1 of the feed was loaded for; a new key (sort, refresh, account, keys, source or search) loads it
 * again.
 */
/** Pages [FeedPresenter] loads on its own, one after another, while hides and filters leave the feed empty. */
private const val MAX_EMPTY_PAGES = 5

private data class FeedLoadKey(
    val sort: FeedSortChoice?,
    val reload: Int,
    val account: String?,
    val credentials: ApiCredentials?,
    val search: FeedSearchKey? = null,
)

/** A submitted in-feed search and its order. */
private data class FeedSearchKey(val query: String, val sort: SearchSort, val timeRange: TimeRange?)
