package com.jassycliq.orbit.feature.inbox

import com.jassycliq.orbit.core.model.InboxItem
import com.slack.circuit.runtime.CircuitUiState

data class MessageThreadState(
    /** The conversation's id; its subject is a shared element with the inbox row that opened it. */
    val threadId: String,
    val subject: String,
    /** The other person in the conversation, once loaded. */
    val partner: String?,
    /** The signed-in username, so the UI can put your own messages on the right. */
    val me: String?,
    val messages: List<InboxItem>,
    val isLoading: Boolean,
    val isSending: Boolean,
    val error: String?,
    val message: String?,
    val eventSink: (MessageThreadEvent) -> Unit,
) : CircuitUiState
