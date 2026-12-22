package com.jassycliq.orbit.feature.inbox

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.jassycliq.orbit.core.navigation.rememberOpenDetail
import com.jassycliq.orbit.core.coroutines.PresenterScopes
import com.jassycliq.orbit.core.designsystem.resources.Res as DsRes
import com.jassycliq.orbit.core.designsystem.resources.error_load_more
import com.jassycliq.orbit.core.designsystem.userMessage
import com.jassycliq.orbit.core.model.AuthState
import com.jassycliq.orbit.core.model.InboxBox
import com.jassycliq.orbit.core.model.InboxItem
import com.jassycliq.orbit.core.model.withRead
import com.jassycliq.orbit.data.auth.AuthRepository
import com.jassycliq.orbit.data.source.ContentRepository
import com.jassycliq.orbit.data.source.CacheKey
import com.jassycliq.orbit.data.source.ContentCache
import com.jassycliq.orbit.data.source.InboxRepository
import com.jassycliq.orbit.feature.account.screen.AccountScreen
import com.jassycliq.orbit.feature.inbox.resources.Res
import com.jassycliq.orbit.feature.inbox.resources.inbox_cant_open
import com.jassycliq.orbit.feature.inbox.resources.inbox_load_failed
import com.jassycliq.orbit.feature.inbox.resources.inbox_reply_failed
import com.jassycliq.orbit.feature.inbox.resources.inbox_reply_sent
import com.jassycliq.orbit.feature.inbox.screen.InboxScreen
import com.jassycliq.orbit.feature.inbox.screen.MessageThreadScreen
import com.jassycliq.orbit.feature.post.screen.PostScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.foundation.NavEvent
import com.slack.circuit.foundation.onNavEvent
import com.slack.circuit.retained.rememberRetained
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import com.slack.circuit.runtime.screen.Screen
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import org.jetbrains.compose.resources.getString

@CircuitInject(InboxScreen::class, AppScope::class)
@Inject
class InboxPresenter(
    private val navigator: Navigator,
    private val inbox: InboxRepository,
    private val cache: ContentCache,
    private val source: ContentRepository,
    private val auth: AuthRepository,
    private val scopes: PresenterScopes,
) : Presenter<InboxState> {
    @Composable
    override fun present(): InboxState {
        val capabilities by source.capabilities.collectAsState()
        val authState by auth.authState.collectAsState()
        val unread by inbox.unreadCount.collectAsState()
        val signedIn = authState is AuthState.SignedIn
        var box by rememberSaveable { mutableStateOf(InboxBox.All) }
        var reloadKey by rememberRetained { mutableIntStateOf(0) }
        var items by rememberRetained { mutableStateOf(emptyList<InboxItem>()) }
        var after by rememberRetained { mutableStateOf<String?>(null) }
        var endReached by rememberRetained { mutableStateOf(false) }
        var loading by rememberRetained { mutableStateOf(true) }
        var refreshing by remember { mutableStateOf(false) } // presenter-state-ok: in flight, cancelled with the screen
        var appending by remember { mutableStateOf(false) } // presenter-state-ok: in flight, cancelled with the screen
        var error by rememberRetained { mutableStateOf<String?>(null) }
        var message by rememberRetained { mutableStateOf<String?>(null) }
        var replyingTo by rememberRetained { mutableStateOf<InboxItem?>(null) }
        var sending by remember { mutableStateOf(false) } // presenter-state-ok: in flight, cancelled with the screen
        val openDetail = rememberOpenDetail()
        val scope = scopes.rememberScope { message = it.userMessage() }

        scope.LaunchedRetainedEffect(
            box,
            reloadKey,
            signedIn,
            onError = {
                error = it.userMessage(Res.string.inbox_load_failed)
                if (items.isNotEmpty()) message = error
                loading = false
                refreshing = false
            },
        ) {
            if (!signedIn) {
                items = emptyList()
                loading = false
                refreshing = false
                return@LaunchedRetainedEffect
            }
            error = null
            val cached = if (loading) cache.get(CacheKey.Inbox(box)) else null
            if (cached != null) {
                items = cached.items
                after = cached.after
                endReached = cached.after == null
                loading = false
            }
            val page = inbox.inbox(box, after = null)
            if (cached != null && items.size > cached.items.size) {
                // Already scrolled on to later pages: rows stay where they are and only their state changes.
                val fresh = page.items.associateBy { it.ref }
                items = items.map { fresh[it.ref] ?: it }
            } else {
                items = page.items
                after = page.after
                endReached = page.after == null
            }
            loading = false
            refreshing = false
            inbox.refreshUnreadCount()
        }

        /** Runs an optimistic edit's call; on failure [rollback] undoes it and the error shows. */
        fun launchGuarded(rollback: () -> Unit = {}, block: suspend () -> Unit) {
            scope.launch(
                onError = {
                    rollback()
                    message = it.userMessage()
                },
            ) { block() }
        }

        fun setRead(item: InboxItem, read: Boolean) {
            val before = items
            val (updated, delta) = items.withRead(setOf(item.ref), read)
            if (delta == 0) return
            items = updated
            launchGuarded({ items = before }) { inbox.setRead(listOf(item.ref), read, delta) }
        }

        fun detailFor(item: InboxItem): Screen? =
            item.threadId?.let { MessageThreadScreen(it, item.subject) }
                ?: item.target?.let { PostScreen(it.postId, it.subreddit, commentId = it.commentId) }

        val selected = openDetail.screen

        return InboxState(
            capabilities = capabilities,
            isSignedIn = signedIn,
            box = box,
            items = items,
            unreadCount = unread,
            isLoading = loading && signedIn,
            isRefreshing = refreshing,
            isAppending = appending,
            endReached = endReached,
            error = error,
            replyingTo = replyingTo,
            isSendingReply = sending,
            selected = selected,
            selectedId = selected?.let { open -> items.firstOrNull { detailFor(it) == open } }?.ref?.key,
            message = message,
        ) { event ->
            when (event) {
                is InboxEvent.SelectBox -> if (event.box != box) {
                    loading = true
                    items = emptyList()
                    openDetail.screen = null
                    box = event.box
                }
                InboxEvent.Refresh -> {
                    refreshing = true
                    reloadKey++
                }
                InboxEvent.LoadMore -> {
                    val cursor = after
                    if (cursor != null && !appending && !endReached) {
                        appending = true
                        scope.launch(
                            onError = {
                                message = it.userMessage(DsRes.string.error_load_more)
                                appending = false
                            },
                        ) {
                            val page = inbox.inbox(box, cursor)
                            val known = items.mapTo(HashSet()) { it.ref }
                            items = items + page.items.filter { it.ref !in known }
                            after = page.after
                            endReached = page.after == null
                            appending = false
                        }
                    }
                }
                is InboxEvent.Open -> {
                    // Opening a message or reply reads it, like Apollo.
                    setRead(event.item, read = true)
                    val screen = detailFor(event.item)
                    when {
                        screen == null -> scope.launch { message = getString(Res.string.inbox_cant_open) }
                        event.inline -> openDetail.screen = screen
                        else -> navigator.goTo(screen)
                    }
                }
                is InboxEvent.ToggleRead -> setRead(event.item, read = event.item.isUnread)
                InboxEvent.MarkAllRead -> {
                    val before = items
                    items = items.map { it.copy(isUnread = false) }
                    launchGuarded({ items = before }) { inbox.markAllRead() }
                }
                is InboxEvent.Vote -> {
                    val target = event.item
                    if (target.isComment) {
                        val before = items
                        items = items.map {
                            if (it.ref == target.ref) {
                                it.copy(vote = event.direction, score = it.score + it.vote.scoreDeltaTo(event.direction))
                            } else {
                                it
                            }
                        }
                        launchGuarded({ items = before }) { source.vote(target.ref, event.direction) }
                    }
                }
                is InboxEvent.StartReply -> replyingTo = event.item
                InboxEvent.CancelReply -> if (!sending) replyingTo = null
                is InboxEvent.SendReply -> {
                    val target = replyingTo
                    if (target != null && event.text.isNotBlank() && !sending) {
                        sending = true
                        scope.launch(
                            onError = {
                                message = it.userMessage(Res.string.inbox_reply_failed)
                                sending = false
                            },
                        ) {
                            inbox.reply(target.ref, event.text.trim())
                            replyingTo = null
                            sending = false
                            message = getString(Res.string.inbox_reply_sent)
                            setRead(target, read = true)
                        }
                    }
                }
                InboxEvent.CloseDetail -> openDetail.screen = null
                is InboxEvent.PaneNavigation ->
                    if (event.event is NavEvent.Pop) openDetail.screen = null else navigator.onNavEvent(event.event)
                InboxEvent.SignIn -> navigator.goTo(AccountScreen)
                InboxEvent.MessageShown -> message = null
            }
        }
    }
}
