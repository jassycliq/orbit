package com.jassycliq.orbit.feature.inbox

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.jassycliq.orbit.core.designsystem.resources.error_generic
import com.jassycliq.orbit.core.designsystem.resources.error_load_more
import com.jassycliq.orbit.core.model.AuthState
import com.jassycliq.orbit.core.model.InboxBox
import com.jassycliq.orbit.core.model.InboxItem
import com.jassycliq.orbit.core.model.withRead
import com.jassycliq.orbit.data.auth.AuthRepository
import com.jassycliq.orbit.data.source.ContentRepository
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
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import com.slack.circuit.runtime.screen.Screen
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import com.jassycliq.orbit.core.designsystem.resources.Res as DsRes

@AssistedInject
class InboxPresenter(
    @Assisted private val navigator: Navigator,
    private val inbox: InboxRepository,
    private val source: ContentRepository,
    private val auth: AuthRepository,
) : Presenter<InboxState> {

    @CircuitInject(InboxScreen::class, AppScope::class)
    @AssistedFactory
    fun interface Factory {
        fun create(navigator: Navigator): InboxPresenter
    }

    @Composable
    override fun present(): InboxState {
        val capabilities by source.capabilities.collectAsState()
        val scope = rememberCoroutineScope()
        val authState by auth.authState.collectAsState()
        val unread by inbox.unreadCount.collectAsState()
        val signedIn = authState is AuthState.SignedIn
        var box by rememberSaveable { mutableStateOf(InboxBox.All) }
        var reloadKey by remember { mutableIntStateOf(0) }
        var items by remember { mutableStateOf(emptyList<InboxItem>()) }
        var after by remember { mutableStateOf<String?>(null) }
        var endReached by remember { mutableStateOf(false) }
        var loading by remember { mutableStateOf(true) }
        var refreshing by remember { mutableStateOf(false) }
        var appending by remember { mutableStateOf(false) }
        var error by remember { mutableStateOf<String?>(null) }
        var message by remember { mutableStateOf<String?>(null) }
        var replyingTo by remember { mutableStateOf<InboxItem?>(null) }
        var sending by remember { mutableStateOf(false) }
        var selectedId by rememberSaveable { mutableStateOf<String?>(null) }

        LaunchedEffect(box, reloadKey, signedIn) {
            if (!signedIn) {
                items = emptyList()
                loading = false
                refreshing = false
                return@LaunchedEffect
            }
            error = null
            try {
                val page = inbox.inbox(box, after = null)
                items = page.items
                after = page.after
                endReached = page.after == null
                inbox.refreshUnreadCount()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.message ?: getString(Res.string.inbox_load_failed)
            } finally {
                loading = false
                refreshing = false
            }
        }

        fun launchGuarded(rollback: () -> Unit = {}, block: suspend () -> Unit) {
            scope.launch {
                try {
                    block()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    rollback()
                    message = e.message ?: getString(DsRes.string.error_generic)
                }
            }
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

        val selected = selectedId?.let { id -> items.firstOrNull { it.ref.key == id } }?.let(::detailFor)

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
            selectedId = selectedId,
            message = message,
        ) { event ->
            when (event) {
                is InboxEvent.SelectBox -> if (event.box != box) {
                    loading = true
                    items = emptyList()
                    selectedId = null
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
                        scope.launch {
                            try {
                                val page = inbox.inbox(box, cursor)
                                val known = items.mapTo(HashSet()) { it.ref }
                                items = items + page.items.filter { it.ref !in known }
                                after = page.after
                                endReached = page.after == null
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                message = e.message ?: getString(DsRes.string.error_load_more)
                            } finally {
                                appending = false
                            }
                        }
                    }
                }
                is InboxEvent.Open -> {
                    // Opening a message or reply reads it, like Apollo.
                    setRead(event.item, read = true)
                    val screen = detailFor(event.item)
                    when {
                        screen == null -> scope.launch { message = getString(Res.string.inbox_cant_open) }
                        event.inline -> selectedId = event.item.ref.key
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
                        scope.launch {
                            try {
                                inbox.reply(target.ref, event.text.trim())
                                replyingTo = null
                                message = getString(Res.string.inbox_reply_sent)
                                setRead(target, read = true)
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                message = e.message ?: getString(Res.string.inbox_reply_failed)
                            } finally {
                                sending = false
                            }
                        }
                    }
                }
                is InboxEvent.PaneNavigation ->
                    if (event.event is NavEvent.Pop) selectedId = null else navigator.onNavEvent(event.event)
                InboxEvent.SignIn -> navigator.goTo(AccountScreen)
                InboxEvent.MessageShown -> message = null
            }
        }
    }
}
