package com.jassycliq.orbit.feature.link

import com.slack.circuit.runtime.CircuitUiState

data class LinkState(
    /** True once the lookup failed; the UI offers a retry and the browser. */
    val failed: Boolean,
    /** Set when the link should leave the app; the UI opens it once and reports back. */
    val externalUrl: String?,
    val eventSink: (LinkEvent) -> Unit,
) : CircuitUiState
