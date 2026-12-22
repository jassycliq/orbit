package com.jassycliq.orbit.feature.inbox

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.jassycliq.orbit.core.navigation.rememberCarried
import com.jassycliq.orbit.core.coroutines.PresenterScopes
import com.jassycliq.orbit.core.designsystem.userMessage
import com.jassycliq.orbit.core.model.AuthState
import com.jassycliq.orbit.core.model.InboxItem
import com.jassycliq.orbit.core.model.MessageThread
import com.jassycliq.orbit.core.model.withRead
import com.jassycliq.orbit.data.auth.AuthRepository
import com.jassycliq.orbit.data.source.CacheKey
import com.jassycliq.orbit.data.source.ContentCache
import com.jassycliq.orbit.data.source.InboxRepository
import com.jassycliq.orbit.feature.inbox.resources.Res
import com.jassycliq.orbit.feature.inbox.resources.inbox_load_conversation_failed
import com.jassycliq.orbit.feature.inbox.resources.inbox_marked_unread
import com.jassycliq.orbit.feature.inbox.resources.inbox_send_message_failed
import com.jassycliq.orbit.feature.inbox.screen.MessageThreadScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.retained.rememberRetained
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import org.jetbrains.compose.resources.getString

@CircuitInject(MessageThreadScreen::class, AppScope::class)
@Inject
class MessageThreadPresenter(
    private val screen: MessageThreadScreen,
    private val navigator: Navigator,
    private val inbox: InboxRepository,
    private val cache: ContentCache,
    private val auth: AuthRepository,
    private val scopes: PresenterScopes,
) : Presenter<MessageThreadState> {
    @Composable
    override fun present(): MessageThreadState {
        val authState by auth.authState.collectAsState()
        val me = (authState as? AuthState.SignedIn)?.username
        var reloadKey by rememberRetained { mutableIntStateOf(0) }
        // Goes along when the conversation moves in or out of the pane beside the inbox.
        val conversation = rememberCarried { Conversation() }
        var thread by conversation::thread
        var loading by conversation::loading
        var sending by remember { mutableStateOf(false) } // presenter-state-ok: in flight, cancelled with the screen
        var error by rememberRetained { mutableStateOf<String?>(null) }
        var message by rememberRetained { mutableStateOf<String?>(null) }
        val scope = scopes.rememberScope { message = it.userMessage() }

        scope.LaunchedRetainedEffect(
            reloadKey,
            onError = {
                // A failed refresh keeps the conversation on screen and says so.
                if (thread == null) error = it.userMessage(Res.string.inbox_load_conversation_failed) else message = it.message
                loading = false
            },
        ) {
            if (thread == null) {
                cache.get(CacheKey.Conversation(screen.threadId))?.let {
                    thread = it
                    loading = false
                }
            }
            val loaded = inbox.thread(screen.threadId)
            // Opening a conversation reads everything in it.
            val unread = loaded.unreadIds
            thread = loaded.copy(messages = loaded.messages.map { it.copy(isUnread = false) })
            error = null
            loading = false
            if (unread.isNotEmpty()) inbox.setRead(unread, read = true, unreadDelta = -unread.size)
        }

        val current = thread
        return MessageThreadState(
            threadId = screen.threadId,
            subject = current?.subject ?: screen.subject,
            partner = current?.partner(me),
            me = me,
            messages = current?.messages.orEmpty(),
            isLoading = loading,
            isSending = sending,
            error = error,
            message = message,
        ) { event ->
            when (event) {
                MessageThreadEvent.Refresh -> reloadKey++
                is MessageThreadEvent.Send -> {
                    val latest = current?.messages?.lastOrNull()
                    if (latest != null && event.text.isNotBlank() && !sending) {
                        sending = true
                        scope.launch(
                            onError = {
                                message = it.userMessage(Res.string.inbox_send_message_failed)
                                sending = false
                            },
                        ) {
                            val posted = inbox.reply(latest.ref, event.text.trim())
                            sending = false
                            event.onSent()
                            val now = thread
                            if (posted != null && now != null) {
                                thread = now.copy(messages = now.messages + posted)
                            } else {
                                reloadKey++
                            }
                        }
                    }
                }
                is MessageThreadEvent.MarkUnread -> {
                    val now = thread
                    val (updated, delta) = now?.messages.orEmpty().withRead(setOf(event.message.ref), read = false)
                    if (now != null && delta != 0) {
                        thread = now.copy(messages = updated)
                        scope.launch(
                            onError = {
                                thread = now
                                message = it.userMessage()
                            },
                        ) {
                            inbox.setRead(listOf(event.message.ref), read = false, unreadDelta = delta)
                            message = getString(Res.string.inbox_marked_unread)
                        }
                    }
                }
                MessageThreadEvent.MessageShown -> message = null
                MessageThreadEvent.Back -> navigator.pop()
            }
        }
    }
}

/** What a [MessageThreadPresenter] has loaded; see its `rememberCarried`. */
@Stable
private class Conversation {
    var thread by mutableStateOf<MessageThread?>(null)
    var loading by mutableStateOf(true)
}
