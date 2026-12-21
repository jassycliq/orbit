package com.jassycliq.orbit.core.media

import coil3.ComponentRegistry

/** What the app's image loader needs to take stills from videos the way this platform's [VideoEngine] plays them. */
interface VideoStillComponents {
    fun addTo(components: ComponentRegistry.Builder)
}
