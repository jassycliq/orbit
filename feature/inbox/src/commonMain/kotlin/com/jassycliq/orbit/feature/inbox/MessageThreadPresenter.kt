package com.jassycliq.orbit.feature.inbox

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.jassycliq.orbit.core.designsystem.resources.Res as DsRes
import com.jassycliq.orbit.core.designsystem.resources.error_generic
import com.jassycliq.orbit.core.model.AuthState
import com.jassycliq.orbit.core.model.InboxItem
import com.jassycliq.orbit.core.model.MessageThread
import com.jassycliq.orbit.core.model.withRead
import com.jassycliq.orbit.data.auth.AuthRepository
import com.jassycliq.orbit.data.reddit.InboxRepository
import com.jassycliq.orbit.feature.inbox.resources.Res
import com.jassycliq.orbit.feature.inbox.resources.inbox_load_conversation_failed
import com.jassycliq.orbit.feature.inbox.resources.inbox_marked_unread
import com.jassycliq.orbit.feature.inbox.resources.inbox_send_message_failed
import com.jassycliq.orbit.feature.inbox.screen.MessageThreadScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString

@AssistedInject
class MessageThreadPresenter(
    @Assisted private val screen: MessageThreadScreen,
    @Assisted private val navigator: Navigator,
    private val inbox: InboxRepository,
    private val auth: AuthRepository,
) : Presenter<MessageThreadState> {

    @CircuitInject(MessageThreadScreen::class, AppScope::class)
    @AssistedFactory
    fun interface Factory {
        fun create(screen: MessageThreadScreen, navigator: Navigator): MessageThreadPresenter
    }

    @Composable
    override fun present(): MessageThreadState {
        val scope = rememberCoroutineScope()
        val authState by auth.authState.collectAsState()
        val me = (authState as? AuthState.SignedIn)?.username
        var reloadKey by remember { mutableIntStateOf(0) }
        var thread by remember { mutableStateOf<MessageThread?>(null) }
        var loading by remember { mutableStateOf(true) }
        var sending by remember { mutableStateOf(false) }
        var error by remember { mutableStateOf<String?>(null) }
        var message by remember { mutableStateOf<String?>(null) }

        LaunchedEffect(reloadKey) {
            try {
                val loaded = inbox.thread(screen.threadId)
                // Opening a conversation reads everything in it.
                val unread = loaded.unreadIds
                thread = loaded.copy(messages = loaded.messages.map { it.copy(isUnread = false) })
                error = null
                if (unread.isNotEmpty()) inbox.setRead(unread, read = true, unreadDelta = -unread.size)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (thread == null) error = e.message ?: getString(Res.string.inbox_load_conversation_failed) else message = e.message
            } finally {
                loading = false
            }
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
                        scope.launch {
                            try {
                                val posted = inbox.reply(latest.fullname, event.text.trim())
                                event.onSent()
                                val now = thread
                                if (posted != null && now != null) {
                                    thread = now.copy(messages = now.messages + posted)
                                } else {
                                    reloadKey++
                                }
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                message = e.message ?: getString(Res.string.inbox_send_message_failed)
                            } finally {
                                sending = false
                            }
                        }
                    }
                }
                is MessageThreadEvent.MarkUnread -> {
                    val now = thread
                    val (updated, delta) = now?.messages.orEmpty().withRead(setOf(event.message.fullname), read = false)
                    if (now != null && delta != 0) {
                        thread = now.copy(messages = updated)
                        scope.launch {
                            try {
                                inbox.setRead(listOf(event.message.fullname), read = false, unreadDelta = delta)
                                message = getString(Res.string.inbox_marked_unread)
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                thread = now
                                message = e.message ?: getString(DsRes.string.error_generic)
                            }
                        }
                    }
                }
                MessageThreadEvent.MessageShown -> message = null
                MessageThreadEvent.Back -> navigator.pop()
            }
        }
    }
}
