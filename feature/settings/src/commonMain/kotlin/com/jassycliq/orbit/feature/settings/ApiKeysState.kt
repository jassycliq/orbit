package com.jassycliq.orbit.feature.settings

import com.jassycliq.orbit.core.model.ApiCredentials
import com.slack.circuit.runtime.CircuitUiState

data class ApiKeysState(
    /** The editable draft; saved only on [ApiKeysEvent.Save]. */
    val draft: ApiCredentials,
    val isDirty: Boolean,
    val savedMessage: String?,
    /**
     * False until the stored keys have loaded. The form stays hidden until then: an edit made earlier was
     * overwritten when the load landed (and saving it would have wiped the stored keys it didn't show).
     */
    val isLoaded: Boolean = true,
    /** Shown in the pane beside the category list, so there's no back button. */
    val inPane: Boolean = false,
    val eventSink: (ApiKeysEvent) -> Unit,
) : CircuitUiState
