package com.jassycliq.orbit.feature.media

import com.jassycliq.orbit.feature.media.screen.MediaItem
import com.slack.circuit.runtime.CircuitUiEvent

sealed interface MediaViewerEvent : CircuitUiEvent {
    data object Dismiss : MediaViewerEvent
    data object OpenComments : MediaViewerEvent

    /** Save to the gallery: one item, or a whole album ("Save All"). */
    data class Save(val items: List<MediaItem>) : MediaViewerEvent
    data object MessageShown : MediaViewerEvent

    /** Look the hosted media up again after a failure. */
    data object RetryHosted : MediaViewerEvent
}
