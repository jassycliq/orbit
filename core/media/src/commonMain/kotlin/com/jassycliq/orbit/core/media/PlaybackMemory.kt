package com.jassycliq.orbit.core.media

/**
 * Process-wide playback memory, touched from the main thread only.
 *
 * Positions let the fullscreen viewer pick up a feed video where it was (Apollo hands the same player
 * over) and let the feed continue from where the viewer left off. [viewerMuted] is Apollo's "Unmute
 * Videos When Opened: Remember": the viewer reuses the last mute choice made in it.
 */
object PlaybackMemory {
    private const val MAX_ENTRIES = 64
    private val positions = LinkedHashMap<String, Long>()

    var viewerMuted: Boolean = false

    fun position(key: String): Long = positions[key] ?: 0L

    fun save(key: String, positionMs: Long) {
        positions.remove(key)
        positions[key] = positionMs.coerceAtLeast(0L)
        while (positions.size > MAX_ENTRIES) positions.remove(positions.keys.first())
    }
}
