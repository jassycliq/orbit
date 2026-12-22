package com.jassycliq.orbit.core.media

import com.jassycliq.orbit.core.model.HostedMedia

/**
 * Finds what's behind a host's page (RedGIFs, Streamable, an Imgur album) before the viewer opens it, so a
 * thumbnail can show its cover and prepare its video like any other. Bound in `:feature:media`, on top of the same
 * lookups the viewer uses.
 */
fun interface HostedVideoLookup {
    /** The one video behind [media]; null for an album or images, or when the host refuses (the viewer says why). */
    suspend fun videoOf(media: HostedMedia): VideoSource?

    /** The picture to show for [media] before it opens; null when the host has none or refuses. */
    suspend fun coverOf(media: HostedMedia): String? = null

    companion object {
        val None = HostedVideoLookup { null }
    }
}
