package com.jassycliq.orbit.core.media

import com.jassycliq.orbit.core.model.HostedMedia

/**
 * Finds the video behind a host's page (RedGIFs, Streamable) before the viewer opens it, so a thumbnail can
 * prepare it like any other video. Bound in `:feature:media`, on top of the same lookups the viewer uses.
 */
fun interface HostedVideoLookup {
    /** The one video behind [media]; null for an album or images, or when the host refuses (the viewer says why). */
    suspend fun videoOf(media: HostedMedia): VideoSource?

    companion object {
        val None = HostedVideoLookup { null }
    }
}
