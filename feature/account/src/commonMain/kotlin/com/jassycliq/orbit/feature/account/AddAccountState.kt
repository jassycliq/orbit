package com.jassycliq.orbit.feature.account

import com.jassycliq.orbit.core.model.SourceKind
import com.slack.circuit.runtime.CircuitUiState

data class AddAccountState(
    /** The service to sign in to; starts on the one in use. */
    val source: SourceKind,
    /** The server, as typed, for services that have one. */
    val instance: String,
    /** Reddit signs in on its own page, and needs the user's client id for it. */
    val hasRedditClient: Boolean,
    /** Who's signed in there already. They stay; and with any, there's no browsing it without an account. */
    val accountsThere: List<String> = emptyList(),
    val isWorking: Boolean,
    /** True after the consent page opened in an external browser: the user pastes the final URL back. */
    val awaitingPastedUrl: Boolean,
    val error: String?,
    val eventSink: (AddAccountEvent) -> Unit,
) : CircuitUiState {
    val hasInstance: Boolean get() = source != SourceKind.Reddit
    val isInstanceSet: Boolean get() = !hasInstance || instance.isNotBlank()
}
