package com.jassycliq.orbit.feature.media

import com.jassycliq.orbit.feature.media.screen.MediaItem
import com.slack.circuit.runtime.CircuitUiState

data class MediaViewerState(
    val items: List<MediaItem>,
    val startIndex: Int,
    val hasComments: Boolean,
    val eventSink: (MediaViewerEvent) -> Unit,
) : CircuitUiState
