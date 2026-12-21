package com.jassycliq.orbit.core.media

import androidx.compose.runtime.staticCompositionLocalOf
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn

/**
 * Playback memory for the app's lifetime, touched from the main thread only. The app graph holds the one
 * instance and OrbitApp provides it as [LocalPlaybackMemory].
 *
 * Positions let the fullscreen viewer pick up a feed video where it was (Apollo hands the same player
 * over) and let the feed continue from where the viewer left off. [viewerMuted] is Apollo's "Unmute
 * Videos When Opened: Remember": the viewer reuses the last mute choice made in it.
 */
@Inject
@SingleIn(AppScope::class)
class PlaybackMemory {
    private val positions = LinkedHashMap<String, Long>()

    var viewerMuted: Boolean = false

    fun position(key: String): Long = positions[key] ?: 0L

    fun save(key: String, positionMs: Long) {
        positions.remove(key)
        positions[key] = positionMs.coerceAtLeast(0L)
        while (positions.size > MAX_ENTRIES) positions.remove(positions.keys.first())
    }

    private companion object {
        const val MAX_ENTRIES = 64
    }
}

/** The app's [PlaybackMemory]. Without OrbitApp around it (tests, previews) each read gets an empty one. */
val LocalPlaybackMemory = staticCompositionLocalOf { PlaybackMemory() }
