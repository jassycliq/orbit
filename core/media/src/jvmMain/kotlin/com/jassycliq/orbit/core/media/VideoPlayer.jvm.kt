package com.jassycliq.orbit.core.media

import coil3.ComponentRegistry
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding

// Desktop is for hot reload and fast iteration; it has no bundled video decoder, so media shows its
// poster and the viewer offers "open in browser".
actual val inlineVideoSupported: Boolean = false

/** No player and nothing to preload on desktop. */
@ContributesBinding(AppScope::class)
internal class DesktopVideoEngine : VideoEngine by UnsupportedVideoEngine

/** No video decoder on desktop, so no stills either. */
@ContributesBinding(AppScope::class)
internal class DesktopVideoStills : VideoStillComponents {
    override fun addTo(components: ComponentRegistry.Builder) = Unit
}
