package com.jassycliq.orbit.feature.media

import com.jassycliq.orbit.core.model.Post
import com.jassycliq.orbit.core.model.SourceCapabilities
import com.jassycliq.orbit.core.navigation.PostMediaKey
import com.jassycliq.orbit.data.media.MediaFailure
import com.jassycliq.orbit.feature.media.screen.HostedSource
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
    /** The key of what the media flies out of and back into (a shared element): a post's thumbnail, a comment's image. */
    val sharedKey: Any? = null,
    /** The host page being shown (Imgur album, RedGIFs, Streamable); its cover stands in while [hostedLoading]. */
    val hosted: HostedSource? = null,
    val hostedLoading: Boolean = false,
    /** Why it couldn't load, e.g. no Imgur client ID or a removed video. */
    val hostedFailure: MediaFailure? = null,
    /** Apollo's General › Media options; null until the settings load (the pages wait for them). */
    val playback: ViewerPlayback? = null,
    /** The post whose self text linked here (Apollo's linked albums keep its toolbar); null until it loads. */
    val linkedPost: Post? = null,
    val capabilities: SourceCapabilities = SourceCapabilities.All,
    val eventSink: (MediaViewerEvent) -> Unit,
) : CircuitUiState {
    /** The key of the album picture on [page] itself; [sharedKey] where the pictures have no places of their own. */
    fun sharedKeyOf(page: Int): Any? = (sharedKey as? PostMediaKey)?.copy(image = page) ?: sharedKey
}

/**
 * How the viewer plays and shows media: whether the chrome and video controls start visible ("Show Controls
 * When Opened"), whether videos start muted ("Unmute Videos When Opened") and whether videos with sound loop.
 */
data class ViewerPlayback(
    val showControls: Boolean = true,
    val startMuted: Boolean = false,
    val loopWithAudio: Boolean = true,
)
