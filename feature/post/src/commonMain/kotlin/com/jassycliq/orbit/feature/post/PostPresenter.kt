package com.jassycliq.orbit.feature.post

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.jassycliq.orbit.core.navigation.rememberCarried
import com.jassycliq.orbit.core.navigation.rememberCarriedSaveable
import com.jassycliq.orbit.core.coroutines.PresenterScopes
import com.jassycliq.orbit.core.coroutines.runSuspendCatching
import com.jassycliq.orbit.core.designsystem.components.FlairPicker
import com.jassycliq.orbit.core.designsystem.resources.Res as DsRes
import com.jassycliq.orbit.core.designsystem.resources.share_image_failed
import com.jassycliq.orbit.core.designsystem.resources.toast_copied
import com.jassycliq.orbit.core.designsystem.resources.toast_flair_set
import com.jassycliq.orbit.core.designsystem.resources.toast_no_flair
import com.jassycliq.orbit.core.designsystem.resources.toast_marked_nsfw
import com.jassycliq.orbit.core.designsystem.resources.toast_marked_spoiler
import com.jassycliq.orbit.core.designsystem.resources.toast_reply_posted
import com.jassycliq.orbit.core.designsystem.resources.toast_reported
import com.jassycliq.orbit.core.designsystem.resources.toast_unmarked_nsfw
import com.jassycliq.orbit.core.designsystem.resources.toast_unmarked_spoiler
import com.jassycliq.orbit.core.designsystem.userMessage
import com.jassycliq.orbit.core.model.AuthState
import com.jassycliq.orbit.core.model.CommentFind
import com.jassycliq.orbit.core.model.CommentMarks
import com.jassycliq.orbit.core.model.CommentNode
import com.jassycliq.orbit.core.model.CommentSort
import com.jassycliq.orbit.core.model.CommentSortChoice
import com.jassycliq.orbit.core.model.CommentSortMemory
import com.jassycliq.orbit.core.model.CommentTree
import com.jassycliq.orbit.core.model.ContentRef
import com.jassycliq.orbit.core.model.LinkTarget
import com.jassycliq.orbit.core.model.Post
import com.jassycliq.orbit.core.model.UpvoteOnSave
import com.jassycliq.orbit.core.model.VoteDirection
import com.slack.circuit.retained.collectAsRetainedState
import kotlinx.coroutines.flow.map
import com.jassycliq.orbit.data.auth.AuthRepository
import com.jassycliq.orbit.data.settings.AppearanceSettings
import com.jassycliq.orbit.data.settings.CommentSettings
import com.jassycliq.orbit.data.settings.CommentSortMemoryRepository
import com.jassycliq.orbit.data.settings.PostVisitRepository
import com.jassycliq.orbit.data.settings.ReadHistoryRepository
import com.jassycliq.orbit.data.settings.SavedCategoryRepository
import com.jassycliq.orbit.data.settings.SettingsRepository
import com.jassycliq.orbit.data.source.CacheKey
import com.jassycliq.orbit.data.source.CachedThread
import com.jassycliq.orbit.data.source.ContentCache
import com.jassycliq.orbit.data.source.ContentRepository
import com.jassycliq.orbit.feature.composer.screen.ComposerScreen
import com.jassycliq.orbit.feature.feed.screen.FeedScreen
import com.jassycliq.orbit.feature.link.screen.LinkScreen
import com.jassycliq.orbit.feature.media.screen.mediaViewerScreenFor
import com.jassycliq.orbit.core.media.MediaSaver
import com.jassycliq.orbit.core.model.Media
import com.jassycliq.orbit.core.media.message
import com.jassycliq.orbit.core.media.saveAll
import com.jassycliq.orbit.data.media.MediaResolver
import com.jassycliq.orbit.data.media.saveRequests
import com.jassycliq.orbit.feature.media.screen.toLinkedViewerScreen
import com.jassycliq.orbit.feature.media.screen.toViewerScreen
import com.jassycliq.orbit.feature.post.resources.Res
import com.jassycliq.orbit.feature.post.resources.post_comment_deleted
import com.jassycliq.orbit.feature.post.resources.post_load_failed
import com.jassycliq.orbit.feature.post.resources.post_load_more_failed
import com.jassycliq.orbit.feature.post.resources.post_sign_in_to_reply
import com.jassycliq.orbit.feature.post.screen.PostScreen
import com.jassycliq.orbit.feature.profile.screen.ProfileScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.retained.rememberRetained
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import com.slack.circuit.runtime.rememberAnsweringNavigator
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.getString

@CircuitInject(PostScreen::class, AppScope::class)
@Inject
class PostPresenter(
    private val screen: PostScreen,
    private val navigator: Navigator,
    private val source: ContentRepository,
    private val cache: ContentCache,
    private val auth: AuthRepository,
    private val settings: SettingsRepository,
    private val visits: PostVisitRepository,
    private val readHistory: ReadHistoryRepository,
    private val savedCategories: SavedCategoryRepository,
    private val sortMemory: CommentSortMemoryRepository,
    private val mediaResolver: MediaResolver,
    private val mediaSaver: MediaSaver,
    private val scopes: PresenterScopes,
) : Presenter<PostState> {
    @OptIn(ExperimentalTime::class)
    @Composable
    override fun present(): PostState {
        val capabilities by source.capabilities.collectAsState()
        val isContextView = screen.commentId != null
        // Null until the opening sort is worked out (remembered, suggested or default; see CommentSortChoice).
        var chosenSort by rememberCarriedSaveable("sort") { mutableStateOf<CommentSort?>(null) }
        // What's loaded and shown, which moves with the post when it goes in or out of the pane beside a list (a fold).
        // It starts with what was loaded before, there from the first frame: the whole thread if this post was opened
        // before, else the post as its row had it. The load below still runs and brings it up to date. A comment's
        // context view waits for its thread, as it opens on the comment rather than the header.
        val thread = rememberCarried {
            val anchor = screen.commentId?.let { Anchor(it, screen.context) }
            PostThread(
                opening = cache.latestThread(screen.postId, chosenSort, screen.commentId, anchor?.context ?: 0),
                knownPost = if (isContextView) null else cache.post(screen.postId),
                anchor = anchor,
            )
        }
        // You picked a sort here, so a suggested sort that arrives with the thread doesn't override it.
        var sortPicked by rememberCarriedSaveable("sortPicked") { mutableStateOf(false) }
        var suggestionChecked by rememberCarriedSaveable("suggestionChecked") { mutableStateOf(false) }
        // Find in Comments (null = closed) and the Live sort's additions.
        var find by thread::find
        var liveIds by thread::liveIds
        var liveArrivals by thread::liveArrivals
        val categories by savedCategories.categories.collectAsRetainedState(emptyList())
        val categoryOf by savedCategories.assignments.collectAsRetainedState(emptyMap())
        // "Saved!" toast with its Category button, and the category picker it opens.
        var savedPrompt by rememberRetained { mutableStateOf<String?>(null) }
        var categoryPicker by rememberRetained { mutableStateOf<String?>(null) }
        var flairPicker by rememberRetained { mutableStateOf<FlairPicker?>(null) }
        // Retained so returning from the composer or media viewer keeps the thread (and the reply we
        // just inserted) instead of refetching it.
        var reloadKey by thread::reloadKey
        // Context view: the comment the request is anchored on and how many parents to fetch above it.
        // "Load parent comments" re-anchors on the topmost one, so any depth can be reached.
        var anchor by thread::anchor
        var loadedKey by thread::loadedKey
        // The sort of the comments in [tree]; null until there are any to show.
        var shownSort by thread::shownSort
        var shownFromCache by thread::shownFromCache
        // Comments posted since the cached thread: they wait for a tap, so nothing moves while you read.
        var waiting by thread::waiting
        var arrivedId by thread::arrivedId
        var hasMoreParents by thread::hasMoreParents
        var loadingParents by remember { mutableStateOf(false) } // presenter-state-ok: in flight, cancelled with the screen
        var post by thread::post
        var tree by thread::tree
        var collapsed by rememberCarriedSaveable("collapsed") { mutableStateOf(emptySet<String>()) }
        var loading by thread::loading
        var refreshing by remember { mutableStateOf(false) } // presenter-state-ok: in flight, cancelled with the screen
        var loadingMore by remember { mutableStateOf(emptySet<String>()) } // presenter-state-ok: in flight, cancelled with the screen
        var error by thread::error
        var message by rememberRetained { mutableStateOf<String?>(null) }
        val scope = scopes.rememberScope { message = it.userMessage() }
        var externalUrl by rememberRetained { mutableStateOf<String?>(null) }
        var savingMedia by remember { mutableStateOf(false) } // presenter-state-ok: in flight, cancelled with the screen
        val authState by auth.authState.collectAsState()
        val username = (authState as? AuthState.SignedIn)?.username
        val commentSettings by settings.comments.collectAsRetainedState(null)
        val appearance by settings.appearance.collectAsRetainedState(AppearanceSettings())
        val upvoteOnSave by remember { settings.feed.map { it.upvoteOnSave } }.collectAsRetainedState(false)

        // The opening sort, from what's known before the thread loads: per-post or per-subreddit memory, else
        // the default. Once the thread arrives, its suggested sort (and its subreddit, for links) may change it.
        suspend fun openingSort(cs: CommentSettings, subreddit: String, suggested: CommentSort?): CommentSort = CommentSortChoice.resolve(
            default = cs.defaultSort,
            offered = capabilities.commentSorts,
            suggested = suggested,
            ignoreSuggested = cs.ignoreSuggestedSort,
            rememberedForPost = if (cs.sortMemory == CommentSortMemory.Post) sortMemory.forPost(screen.postId) else null,
            rememberedForSubreddit = if (cs.sortMemory == CommentSortMemory.Subreddit && subreddit.isNotBlank()) sortMemory.forSubreddit(subreddit) else null,
        )
        // A failed lookup just means nothing was remembered.
        scope.LaunchedEffect(commentSettings, onError = { if (chosenSort == null) chosenSort = (commentSettings ?: CommentSettings()).defaultSort }) {
            val cs = commentSettings ?: return@LaunchedEffect
            if (chosenSort == null) chosenSort = openingSort(cs, post?.subreddit ?: screen.subreddit, suggested = thread.openingSuggestedSort)
        }

        // New Comments Highlightifier: snapshot the previous visit once per screen, then record this one.
        // The context view doesn't count as a visit, so opening the full thread afterwards still highlights.
        var previousVisit by thread::previousVisit
        var visitRecorded by thread::visitRecorded
        // Without a stored visit nothing is highlighted, which is also what a failed lookup should show.
        scope.LaunchedEffect(Unit, onError = { visitRecorded = true }) {
            if (visitRecorded || isContextView) return@LaunchedEffect
            previousVisit = visits.recordVisit(screen.postId, Clock.System.now().epochSeconds)
            visitRecorded = true
        }

        // Opening a post's comments counts as reading it (feeds Recently Read and, later, read dimming). Read
        // history is a nicety, so a failed write stays quiet.
        scope.LaunchedRetainedEffect(screen.postId, onError = {}) {
            readHistory.markRead(screen.postId)
        }

        fun loaded() {
            loading = false
            refreshing = false
            loadingParents = false
        }

        scope.LaunchedEffect(
            chosenSort,
            reloadKey,
            anchor,
            onError = {
                // Comments already on screen stay there.
                val failure = it.userMessage(Res.string.post_load_failed)
                if (shownSort == null) error = failure else message = failure
                loaded()
            },
        ) {
            val sort = chosenSort ?: return@LaunchedEffect
            val key = LoadKey(sort, reloadKey, anchor)
            if (loadedKey == key) return@LaunchedEffect
            val at = anchor
            // Not in memory, or in another sort: an earlier run of the app may have left it on disk.
            if (shownSort != sort && reloadKey == 0 && loadedKey == null) {
                cache.get(CacheKey.Thread(screen.postId, sort, at?.commentId, at?.context ?: 0))?.let {
                    post = it.post
                    tree = it.comments
                    hasMoreParents = it.hasMoreParents
                    shownSort = sort
                    shownFromCache = true
                    loading = false
                }
            }
            val result = source.postWithComments(screen.postId, sort, at?.commentId, at?.context ?: 0)
            // First load: the thread's suggested sort, or its subreddit's remembered one (links don't name the
            // subreddit up front), may beat the sort it opened with. Then it loads again in that sort before
            // showing anything, so the comments don't reorder under you.
            val cs = commentSettings
            if (!suggestionChecked && !sortPicked && cs != null) {
                suggestionChecked = true
                val better = runSuspendCatching { openingSort(cs, result.post.subreddit, result.suggestedSort) }.getOrNull()
                if (better != null && better != sort) {
                    chosenSort = better
                    return@LaunchedEffect
                }
            }
            post = result.post
            waiting = null
            // Catching up with a cached thread leaves every comment where it is; anything you asked for (another sort,
            // a refresh, parents) shows the new thread as it came.
            val catchingUp = shownFromCache && shownSort == sort && reloadKey == 0 && loadedKey == null && tree.isNotEmpty()
            when {
                catchingUp && sort == CommentSort.Live -> {
                    val (merged, added) = CommentTree.mergeNewest(CommentTree.refresh(tree, result.comments).tree, result.comments)
                    tree = merged
                    liveIds = added.toSet()
                    liveArrivals += added.size
                }
                catchingUp -> {
                    val refreshed = CommentTree.refresh(tree, result.comments)
                    tree = refreshed.tree
                    liveIds = emptySet()
                    if (refreshed.newIds.isNotEmpty()) waiting = WaitingComments(result.comments, refreshed.newIds)
                }
                else -> {
                    tree = result.comments
                    liveIds = emptySet()
                }
            }
            hasMoreParents = result.hasMoreParents
            shownSort = sort
            shownFromCache = false
            loadedKey = key
            error = null
            loaded()
        }

        // Live Update: every 10 s, add the newest top-level comments above the rest. The list keeps your place, and
        // they count as new for the jump button and the "N new" pill. A failed poll waits for the next one.
        scope.LaunchedEffect(chosenSort, loadedKey, onError = {}) {
            if (chosenSort != CommentSort.Live || loadedKey == null || isContextView) return@LaunchedEffect
            while (true) {
                delay(LIVE_INTERVAL)
                val newest = runSuspendCatching { source.newestComments(screen.postId, LIVE_BATCH) }.getOrNull() ?: continue
                val (merged, added) = CommentTree.mergeNewest(tree, newest.comments)
                post = post?.copy(commentCount = maxOf(newest.post.commentCount, post?.commentCount ?: 0))
                if (added.isNotEmpty()) {
                    tree = merged
                    liveIds = liveIds + added
                    liveArrivals += added.size
                }
            }
        }

        // Find in Comments follows the thread as it changes (more replies loaded, Live additions).
        LaunchedEffect(tree) {
            find = find?.let { it.search(tree, it.query) }
        }

        // Selecting a match opens the threads hiding it.
        fun select(next: CommentFind) {
            find = next
            next.currentId?.let { id -> collapsed = collapsed - CommentTree.revealIds(tree, id) }
        }

        // Apollo's auto-collapse settings apply once, when the full thread first loads.
        var autoCollapsed by rememberCarriedSaveable("autoCollapsed") { mutableStateOf(false) }
        val hasComments = shownSort != null
        LaunchedEffect(hasComments, commentSettings) {
            val cs = commentSettings ?: return@LaunchedEffect
            if (autoCollapsed || !hasComments || isContextView) return@LaunchedEffect
            collapsed = collapsed +
                CommentTree.autoCollapsedIds(tree, cs.collapseAutoModerator, cs.collapseStickied, cs.collapseBlockedUsers) +
                (if (cs.autoCollapseChildren) CommentTree.topLevelParentIds(tree) else emptySet())
            autoCollapsed = true
        }

        val composer = rememberAnsweringNavigator<ComposerScreen.Result>(navigator) { result ->
            when (result) {
                is ComposerScreen.Replied -> {
                    val parentId = (ContentRef.parse(result.parentKey) as? ContentRef.Comment)?.id
                    val reply = CommentNode.Comment(
                        id = result.commentId,
                        depth = 0,
                        author = result.author,
                        body = result.body,
                        score = 1,
                        createdUtcSeconds = result.createdUtcSeconds,
                        isSubmitter = post?.author.equals(result.author, ignoreCase = true),
                        isStickied = false,
                        vote = VoteDirection.Up,
                        isSaved = false,
                        flair = null,
                        replies = emptyList(),
                    )
                    tree = CommentTree.insertReply(tree, parentId, reply)
                    if (parentId != null) collapsed = collapsed - parentId
                    post = post?.let { it.copy(commentCount = it.commentCount + 1) }
                    scope.launch { message = getString(DsRes.string.toast_reply_posted) }
                }
                is ComposerScreen.Edited ->
                    when (val edited = ContentRef.parse(result.key)) {
                        // The edited pencil shows right away, as it will on the next load.
                        is ContentRef.Post -> post = post?.copy(selfText = result.body, editedUtcSeconds = Clock.System.now().epochSeconds)
                        is ContentRef.Comment -> tree = CommentTree.update(tree, edited.id) {
                            it.copy(body = result.body, editedUtcSeconds = Clock.System.now().epochSeconds)
                        }
                        else -> Unit
                    }
                // A crosspost from this post's menu: open the new post.
                is ComposerScreen.Submitted -> navigator.goTo(PostScreen(result.postId, result.subreddit))
            }
        }

        // Saving offers a category; unsaving drops the item's category.
        suspend fun savedChanged(target: ContentRef, saved: Boolean) {
            source.setSaved(target, saved)
            if (saved) savedPrompt = target.key else savedCategories.assign(target.key, null)
        }

        fun guarded(rollback: () -> Unit, block: suspend () -> Unit) {
            scope.launch(
                onError = {
                    rollback()
                    message = it.userMessage()
                },
            ) { block() }
        }

        fun saveMedia(media: Media) {
            if (savingMedia) return
            savingMedia = true
            scope.launch(
                onError = {
                    savingMedia = false
                    message = it.userMessage()
                },
            ) {
                message = mediaSaver.saveAll(mediaResolver.saveRequests(media)).message()
                savingMedia = false
            }
        }

        val cs = commentSettings ?: CommentSettings()
        val marks = CommentMarks(
            newSinceSeconds = previousVisit.takeIf { cs.highlightNewComments },
            me = username,
            focusedId = screen.commentId,
            alsoNew = liveIds,
        )
        val rows = remember(tree, collapsed, marks) { CommentTree.flatten(tree, collapsed, marks) }
        val newCount = remember(tree, marks) { CommentTree.flatten(tree, emptySet(), marks).count { it.isNew } }
        val parentIds = remember(tree) { CommentTree.topLevelParentIds(tree) }
        val allCollapsed = parentIds.isNotEmpty() && collapsed.containsAll(parentIds)

        val sort = chosenSort ?: shownSort ?: cs.defaultSort
        return PostState(
            capabilities = capabilities,
            find = find,
            findIndex = find?.currentId?.let { id -> rows.indexOfFirst { it.node.id == id }.takeIf { it >= 0 } },
            liveArrivals = liveArrivals,
            waitingCount = waiting?.newIds?.size ?: 0,
            arrivedIndex = arrivedId?.let { id -> rows.indexOfFirst { it.node.id == id }.takeIf { it >= 0 } },
            post = post,
            rows = rows,
            comments = tree,
            sort = sort,
            isLoading = loading,
            isRefreshing = refreshing,
            loadingMoreIds = loadingMore,
            error = error,
            message = message,
            username = username,
            externalUrl = externalUrl,
            isContextView = isContextView,
            hasMoreParents = hasMoreParents,
            isLoadingParents = loadingParents,
            focusedIndex = rows.indexOfFirst { it.isFocused }.takeIf { it >= 0 },
            allCollapsed = allCollapsed,
            newCount = newCount,
            savedPrompt = savedPrompt,
            categoryPicker = categoryPicker,
            flairPicker = flairPicker,
            categories = categories,
            categoryOf = categoryOf,
            commentSettings = cs,
            appearance = appearance,
            isSavingMedia = savingMedia,
        ) { event ->
            when (event) {
                PostEvent.Refresh -> {
                    refreshing = true
                    reloadKey++
                }
                is PostEvent.ChangeSort -> if (event.sort != chosenSort) {
                    loading = true
                    sortPicked = true
                    chosenSort = event.sort
                    val subreddit = post?.subreddit ?: screen.subreddit
                    scope.launch(onError = {}) {
                        when (cs.sortMemory) {
                            CommentSortMemory.Off -> Unit
                            CommentSortMemory.Post -> sortMemory.rememberForPost(screen.postId, event.sort)
                            // Live everywhere would poll every thread in the subreddit, so it isn't remembered there.
                            CommentSortMemory.Subreddit -> if (event.sort != CommentSort.Live) sortMemory.rememberForSubreddit(subreddit, event.sort)
                        }
                    }
                }
                PostEvent.ShowWaitingComments -> waiting?.let { arrived ->
                    waiting = null
                    tree = arrived.comments
                    liveIds = liveIds + arrived.newIds
                    val first = arrived.newIds.first()
                    collapsed = collapsed - CommentTree.revealIds(arrived.comments, first)
                    arrivedId = first
                }
                PostEvent.WaitingCommentsShown -> arrivedId = null
                PostEvent.OpenFind -> if (find == null) find = CommentFind()
                is PostEvent.FindQuery -> select((find ?: CommentFind()).search(tree, event.query))
                PostEvent.FindNext -> find?.let { select(it.next()) }
                PostEvent.FindPrevious -> find?.let { select(it.previous()) }
                PostEvent.CloseFind -> find = null
                is PostEvent.ToggleCollapse ->
                    collapsed = if (event.commentId in collapsed) collapsed - event.commentId else collapsed + event.commentId
                is PostEvent.CollapseToTop -> collapsed = collapsed + event.topLevelId
                PostEvent.ToggleCollapseAll -> collapsed = if (allCollapsed) collapsed - parentIds else collapsed + parentIds
                PostEvent.LoadParents -> {
                    val top = tree.firstOrNull { it is CommentNode.Comment }
                    if (top != null && !loadingParents) {
                        loadingParents = true
                        anchor = Anchor(top.id, MAX_CONTEXT)
                    }
                }
                PostEvent.ViewAllComments -> navigator.goTo(PostScreen(screen.postId, screen.subreddit))
                is PostEvent.LoadMore -> {
                    val more = event.more
                    loadingMore = loadingMore + more.id
                    scope.launch(
                        onError = {
                            message = it.userMessage(Res.string.post_load_more_failed)
                            loadingMore = loadingMore - more.id
                        },
                    ) {
                        val loaded = source.moreComments(screen.postId, more, sort)
                        tree = CommentTree.replaceMore(tree, more.id, loaded)
                        loadingMore = loadingMore - more.id
                    }
                }
                is PostEvent.Report -> {
                    val target = ContentRef.parse(event.key)
                    if (target != null) {
                        scope.launch {
                            source.report(target, event.reason)
                            message = getString(DsRes.string.toast_reported)
                        }
                    }
                }
                is PostEvent.ViewReplies -> navigator.goTo(PostScreen(screen.postId, screen.subreddit, commentId = event.comment.id, context = 0))
                PostEvent.Copied -> scope.launch { message = getString(DsRes.string.toast_copied) }
                PostEvent.ShareImageFailed -> scope.launch { message = getString(DsRes.string.share_image_failed) }
                is PostEvent.VotePost -> post?.let { before ->
                    post = before.copy(vote = event.direction, score = before.score + before.vote.scoreDeltaTo(event.direction))
                    guarded({ post = before }) { source.vote(before.ref, event.direction) }
                }
                PostEvent.ToggleSavePost -> post?.let { before ->
                    val upvote = UpvoteOnSave.applies(!before.isSaved, upvoteOnSave, capabilities.canVote, before.vote)
                    post = before.copy(isSaved = !before.isSaved).let {
                        if (upvote) it.copy(vote = VoteDirection.Up, score = it.score + it.vote.scoreDeltaTo(VoteDirection.Up)) else it
                    }
                    guarded({ post = before }) {
                        if (upvote) source.vote(before.ref, VoteDirection.Up)
                        savedChanged(before.ref, saved = !before.isSaved)
                    }
                }
                is PostEvent.VoteComment -> {
                    val before = tree
                    val c = event.comment
                    tree = CommentTree.update(tree, c.id) {
                        it.copy(vote = event.direction, score = it.score + it.vote.scoreDeltaTo(event.direction))
                    }
                    guarded({ tree = before }) { source.vote(c.ref, event.direction) }
                }
                is PostEvent.ToggleSaveComment -> {
                    val before = tree
                    val c = event.comment
                    val upvote = UpvoteOnSave.applies(!c.isSaved, upvoteOnSave, capabilities.canVote, c.vote)
                    tree = CommentTree.update(tree, c.id) {
                        val saved = it.copy(isSaved = !it.isSaved)
                        if (upvote) saved.copy(vote = VoteDirection.Up, score = saved.score + saved.vote.scoreDeltaTo(VoteDirection.Up)) else saved
                    }
                    guarded({ tree = before }) {
                        if (upvote) source.vote(c.ref, VoteDirection.Up)
                        savedChanged(c.ref, saved = !c.isSaved)
                    }
                }
                is PostEvent.Reply -> {
                    val target = event.comment
                    val p = post
                    when {
                        username == null -> scope.launch { message = getString(Res.string.post_sign_in_to_reply) }
                        target != null -> composer.goTo(ComposerScreen(ComposerScreen.Reply(target.ref.key, target.author, target.body)))
                        p != null -> composer.goTo(
                            ComposerScreen(ComposerScreen.Reply(p.ref.key, p.author, listOf(p.title, p.selfText).filter { it.isNotBlank() }.joinToString("\n\n"))),
                        )
                    }
                }
                is PostEvent.EditComment -> composer.goTo(ComposerScreen(ComposerScreen.Edit(event.comment.ref.key, event.comment.body)))
                is PostEvent.DeleteComment -> {
                    val before = tree
                    tree = CommentTree.delete(tree, event.comment.id)
                    post = post?.let { it.copy(commentCount = (it.commentCount - 1).coerceAtLeast(0)) }
                    guarded({ tree = before; post = post?.let { it.copy(commentCount = it.commentCount + 1) } }) {
                        source.delete(event.comment.ref)
                        message = getString(Res.string.post_comment_deleted)
                    }
                }
                PostEvent.EditPost -> post?.let { composer.goTo(ComposerScreen(ComposerScreen.Edit(it.ref.key, it.selfText))) }
                PostEvent.Crosspost -> post?.let {
                    composer.goTo(ComposerScreen(ComposerScreen.Crosspost(it.id, it.title, it.subreddit, it.author, it.isNsfw)))
                }
                is PostEvent.SetNsfw -> post?.let { before ->
                    post = before.copy(isNsfw = event.nsfw)
                    guarded({ post = before }) {
                        source.setNsfw(before.ref, event.nsfw)
                        message = getString(if (event.nsfw) DsRes.string.toast_marked_nsfw else DsRes.string.toast_unmarked_nsfw)
                    }
                }
                is PostEvent.SetSpoiler -> post?.let { before ->
                    post = before.copy(isSpoiler = event.spoiler)
                    guarded({ post = before }) {
                        source.setSpoiler(before.ref, event.spoiler)
                        message = getString(if (event.spoiler) DsRes.string.toast_marked_spoiler else DsRes.string.toast_unmarked_spoiler)
                    }
                }
                PostEvent.OpenFlairPicker -> post?.let { p ->
                    scope.launch {
                        val templates = source.flairTemplates(p.subreddit, forUser = false)
                        if (templates.isEmpty()) message = getString(DsRes.string.toast_no_flair) else flairPicker = FlairPicker(p.subreddit, templates, p.id)
                    }
                }
                is PostEvent.PickFlair -> flairPicker?.let { picker ->
                    flairPicker = null
                    post?.let { before ->
                        post = before.copy(flair = event.template.text)
                        guarded({ post = before }) {
                            source.setPostFlair(before.ref, picker.community, event.template)
                            message = getString(DsRes.string.toast_flair_set)
                        }
                    }
                }
                PostEvent.DismissFlairPicker -> flairPicker = null
                PostEvent.DeletePost -> post?.let { p ->
                    guarded({}) {
                        source.delete(p.ref)
                        navigator.pop()
                    }
                }
                is PostEvent.OpenLink -> when (val target = source.route(event.url)) {
                    is LinkTarget.Subreddit -> navigator.goTo(FeedScreen(target.name))
                    is LinkTarget.Post -> navigator.goTo(PostScreen(target.postId, commentId = target.commentId))
                    // Images, Imgur, Giphy, RedGIFs and Streamable links open in the viewer.
                    // From the self text, the viewer keeps this post's toolbar (Apollo's linked albums).
                    is LinkTarget.Image, is LinkTarget.Video, is LinkTarget.Hosted ->
                        mediaViewerScreenFor(event.url, linkedPostId = screen.postId.takeIf { event.fromSelfText })?.let { navigator.goTo(it) }
                    is LinkTarget.User -> navigator.goTo(ProfileScreen(target.name))
                    is LinkTarget.ShareLink -> navigator.goTo(LinkScreen(target.url))
                    is LinkTarget.External -> externalUrl = target.url
                }
                PostEvent.ExternalLinkOpened -> externalUrl = null
                is PostEvent.OpenMedia -> post?.let { p ->
                    p.media.toViewerScreen(event.index, p.id)?.let { navigator.goTo(it) }
                }
                is PostEvent.OpenLinkedMedia ->
                    event.media.toLinkedViewerScreen(event.from, linkedPostId = screen.postId.takeIf { event.fromSelfText })?.let { navigator.goTo(it) }
                is PostEvent.OpenSubreddit -> navigator.goTo(FeedScreen(event.name))
                is PostEvent.OpenUser -> {
                    if (event.username != "[deleted]") navigator.goTo(ProfileScreen(event.username))
                }
                is PostEvent.PickCategory -> categoryPicker = event.key
                is PostEvent.AssignCategory -> {
                    categoryPicker = null
                    scope.launch { savedCategories.assign(event.key, event.category) }
                }
                is PostEvent.DeleteCategory -> scope.launch { savedCategories.delete(event.category) }
                PostEvent.DismissCategoryPicker -> categoryPicker = null
                PostEvent.SavedPromptShown -> savedPrompt = null
                PostEvent.MessageShown -> message = null
                // Save Image / Save GIF / Download Video from the post menu or the header media's hold menu.
                PostEvent.SaveMedia -> post?.let { saveMedia(it.media) }
                is PostEvent.SaveLinkedMedia -> saveMedia(event.media)
                PostEvent.Back -> navigator.pop()
            }
        }
    }
}

/** Where a context-view request is anchored: a comment and how many parents to fetch above it. */
private data class Anchor(val commentId: String, val context: Int)

/** A fresh thread held back because it has comments, [newIds], that the one on screen doesn't. */
private data class WaitingComments(val comments: List<CommentNode>, val newIds: List<String>)

private data class LoadKey(val sort: CommentSort, val reload: Int, val anchor: Anchor?)

/** What a [PostPresenter] has loaded and is showing; see its `rememberCarried`. */
@Stable
private class PostThread(opening: CachedThread?, knownPost: Post?, anchor: Anchor?) {
    val openingSuggestedSort: CommentSort? = opening?.thread?.suggestedSort
    var find by mutableStateOf<CommentFind?>(null)
    var liveIds by mutableStateOf(emptySet<String>())
    var liveArrivals by mutableIntStateOf(0)
    var reloadKey by mutableIntStateOf(0)
    var anchor by mutableStateOf(anchor)
    var loadedKey by mutableStateOf<LoadKey?>(null)
    var shownSort by mutableStateOf(opening?.sort)
    var shownFromCache by mutableStateOf(opening != null)
    var waiting by mutableStateOf<WaitingComments?>(null)
    var arrivedId by mutableStateOf<String?>(null)
    var hasMoreParents by mutableStateOf(opening?.thread?.hasMoreParents ?: false)
    var post by mutableStateOf(opening?.thread?.post ?: knownPost)
    var tree by mutableStateOf(opening?.thread?.comments.orEmpty())
    var loading by mutableStateOf(opening == null)
    var error by mutableStateOf<String?>(null)
    var previousVisit by mutableStateOf<Long?>(null)
    var visitRecorded by mutableStateOf(false)
}

/** How often the Live sort looks for new comments, and how many it asks for (Apollo: 10 s, 20). */
private val LIVE_INTERVAL = 10.seconds
private const val LIVE_BATCH = 20

/** Reddit's cap on `context`. */
private const val MAX_CONTEXT = 8
