package com.jassycliq.orbit.feature.settings

import com.jassycliq.orbit.core.model.ApiCredentials
import com.slack.circuit.runtime.CircuitUiEvent

sealed interface ApiKeysEvent : CircuitUiEvent {
    data class Edit(val credentials: ApiCredentials) : ApiKeysEvent
    data object Save : ApiKeysEvent
    data object MessageShown : ApiKeysEvent
    data object Back : ApiKeysEvent
}
