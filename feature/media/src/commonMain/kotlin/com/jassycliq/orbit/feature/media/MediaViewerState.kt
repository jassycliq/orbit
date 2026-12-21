package com.jassycliq.orbit.feature.media

import com.jassycliq.orbit.feature.media.screen.MediaItem
import com.slack.circuit.runtime.CircuitUiState

data class MediaViewerState(
    val items: List<MediaItem>,
    val startIndex: Int,
    val hasComments: Boolean,
    /** A save is in flight; further saves wait for it. */
    val isSaving: Boolean,
    /** Banner text such as Apollo's "Saved!". */
    val message: String?,
    val eventSink: (MediaViewerEvent) -> Unit,
) : CircuitUiState
