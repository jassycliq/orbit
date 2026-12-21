package com.jassycliq.orbit.feature.inbox

import com.jassycliq.orbit.core.model.InboxItem
import com.slack.circuit.runtime.CircuitUiEvent

sealed interface MessageThreadEvent : CircuitUiEvent {
    data object Refresh : MessageThreadEvent

    /** Sends [text] as a reply to the latest message; [onSent] clears the reply bar on success. */
    data class Send(val text: String, val onSent: () -> Unit) : MessageThreadEvent
    data class MarkUnread(val message: InboxItem) : MessageThreadEvent
    data object MessageShown : MessageThreadEvent
    data object Back : MessageThreadEvent
}
