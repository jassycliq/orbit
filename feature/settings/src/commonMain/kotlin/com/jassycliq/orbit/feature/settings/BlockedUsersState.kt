package com.jassycliq.orbit.feature.settings

import com.jassycliq.orbit.core.model.BlockedUser
import com.slack.circuit.runtime.CircuitUiState

data class BlockedUsersState(
    /** Null until the first load finishes. */
    val users: List<BlockedUser>?,
    val refreshing: Boolean,
    /** Why the list couldn't load (signed out, offline); shown in place of the list. */
    val error: String?,
    /** A one-off confirmation or failure for the snackbar ("Unblocked u/name"). */
    val message: String?,
    val eventSink: (BlockedUsersEvent) -> Unit,
) : CircuitUiState
