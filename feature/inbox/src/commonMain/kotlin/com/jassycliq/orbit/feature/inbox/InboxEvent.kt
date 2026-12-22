package com.jassycliq.orbit.feature.inbox

import com.jassycliq.orbit.core.model.InboxBox
import com.jassycliq.orbit.core.model.InboxItem
import com.jassycliq.orbit.core.model.VoteDirection
import com.slack.circuit.foundation.NavEvent
import com.slack.circuit.runtime.CircuitUiEvent

sealed interface InboxEvent : CircuitUiEvent {
    data class SelectBox(val box: InboxBox) : InboxEvent
    data object Refresh : InboxEvent
    data object LoadMore : InboxEvent

    /** Opens a message thread or a reply's post; [inline] puts it in the detail pane. */
    data class Open(val item: InboxItem, val inline: Boolean) : InboxEvent

    /** Empties the detail pane (back on wide windows). */
    data object CloseDetail : InboxEvent
    data class ToggleRead(val item: InboxItem) : InboxEvent
    data object MarkAllRead : InboxEvent
    data class Vote(val item: InboxItem, val direction: VoteDirection) : InboxEvent
    data class StartReply(val item: InboxItem) : InboxEvent
    data class SendReply(val text: String) : InboxEvent
    data object CancelReply : InboxEvent

    /** Navigation from the detail pane's content. */
    data class PaneNavigation(val event: NavEvent) : InboxEvent
    data object SignIn : InboxEvent
    data object MessageShown : InboxEvent
}
