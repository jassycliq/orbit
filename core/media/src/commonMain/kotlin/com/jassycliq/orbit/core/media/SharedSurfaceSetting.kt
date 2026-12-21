package com.jassycliq.orbit.core.media

import kotlinx.coroutines.flow.Flow

/**
 * Whether videos use the shared surface (Settings › Media, off by default while it's being tried out): each player
 * keeps one surface that moves between its views, and stills are read through the video cache. Bound by the app.
 */
interface SharedSurfaceSetting {
    val enabled: Flow<Boolean>
}
