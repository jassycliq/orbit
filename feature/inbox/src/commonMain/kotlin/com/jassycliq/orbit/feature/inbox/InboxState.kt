package com.jassycliq.orbit.feature.inbox

import com.jassycliq.orbit.core.model.InboxBox
import com.jassycliq.orbit.core.model.InboxItem
import com.jassycliq.orbit.core.model.SourceCapabilities
import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.screen.Screen

data class InboxState(
    val isSignedIn: Boolean,
    val box: InboxBox,
    val items: List<InboxItem>,
    val unreadCount: Int,
    val isLoading: Boolean,
    val isRefreshing: Boolean,
    val isAppending: Boolean,
    val endReached: Boolean,
    val error: String?,
    /** The row whose reply sheet is open, if any. */
    val replyingTo: InboxItem?,
    val isSendingReply: Boolean,
    /** What the detail pane shows on two-pane windows: the opened thread or post. */
    val selected: Screen?,
    val selectedId: String?,
    val message: String?,
    /** What the data source supports; hides sorts and actions it lacks. */
    val capabilities: SourceCapabilities = SourceCapabilities.All,
    val eventSink: (InboxEvent) -> Unit,
) : CircuitUiState
