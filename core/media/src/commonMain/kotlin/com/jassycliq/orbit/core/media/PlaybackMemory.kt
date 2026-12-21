package com.jassycliq.orbit.core.media

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn

/**
 * Playback positions for the app's lifetime, touched from the main thread only. [SharedVideoPlayers] saves
 * a stream's position when its last view lets the player go, so scrolling back to a video (or reopening it)
 * continues from there; views that are on screen together share the live player instead. (The viewer's last
 * mute choice is a setting, `AppearanceSettings.viewerMuted`, so it survives a restart.)
 */
@Inject
@SingleIn(AppScope::class)
class PlaybackMemory {
    private val positions = LinkedHashMap<String, Long>()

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

