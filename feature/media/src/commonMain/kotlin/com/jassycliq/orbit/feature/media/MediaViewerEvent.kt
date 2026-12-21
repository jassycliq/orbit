package com.jassycliq.orbit.feature.media

import com.jassycliq.orbit.core.model.VoteDirection
import com.jassycliq.orbit.feature.media.screen.MediaItem
import com.slack.circuit.runtime.CircuitUiEvent
import com.slack.circuit.runtime.screen.Screen

sealed interface MediaViewerEvent : CircuitUiEvent {
    data object Dismiss : MediaViewerEvent
    data object OpenComments : MediaViewerEvent

    /** Save to the gallery: one item, or a whole album ("Save All"). */
    data class Save(val items: List<MediaItem>) : MediaViewerEvent
    data object MessageShown : MediaViewerEvent

    /** Look the hosted media up again after a failure. */
    data object RetryHosted : MediaViewerEvent

    /** You muted or unmuted a video: Unmute Videos When Opened's Remember keeps the choice. */
    data class MuteChosen(val muted: Boolean) : MediaViewerEvent

    /** The comments sheet (an upward flick) opened a screen: the viewer closes and it opens in the tab. */
    data class GoTo(val screen: Screen) : MediaViewerEvent

    /** The linked post's toolbar (an album opened from its self text). */
    data class VoteLinkedPost(val direction: VoteDirection) : MediaViewerEvent
    data object ToggleSaveLinkedPost : MediaViewerEvent
    data object LinkCopied : MediaViewerEvent
}
