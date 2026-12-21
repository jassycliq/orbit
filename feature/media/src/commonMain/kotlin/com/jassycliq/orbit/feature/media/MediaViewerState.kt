package com.jassycliq.orbit.feature.media

import com.jassycliq.orbit.data.media.MediaFailure
import com.jassycliq.orbit.feature.media.screen.HostedSource
import com.jassycliq.orbit.feature.media.screen.MediaItem
import com.jassycliq.orbit.feature.media.screen.MediaOrigin
import com.slack.circuit.runtime.CircuitUiState

data class MediaViewerState(
    val items: List<MediaItem>,
    val startIndex: Int,
    val hasComments: Boolean,
    /** A save is in flight; further saves wait for it. */
    val isSaving: Boolean,
    /** Banner text such as Apollo's "Saved!". */
    val message: String?,
    /** The thumbnail the viewer zooms out of when it opens, if it was opened from one. */
    val origin: MediaOrigin? = null,
    /** The host page being shown (Imgur album, RedGIFs, Streamable); its cover stands in while [hostedLoading]. */
    val hosted: HostedSource? = null,
    val hostedLoading: Boolean = false,
    /** Why it couldn't load, e.g. no Imgur client ID or a removed video. */
    val hostedFailure: MediaFailure? = null,
    val eventSink: (MediaViewerEvent) -> Unit,
) : CircuitUiState
