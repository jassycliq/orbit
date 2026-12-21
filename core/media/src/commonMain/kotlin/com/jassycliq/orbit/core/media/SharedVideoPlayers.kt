package com.jassycliq.orbit.core.media

import androidx.compose.runtime.RememberObserver
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn

/**
 * The app's live players, one per stream, shared by every view that shows it (Apollo hands the feed's
 * player to the fullscreen viewer the same way). Views borrow a player through a [SharedVideo] lease;
 * the view that joined last owns it. A player lives exactly as long as its leases: when the last one goes,
 * it is released and its position saved in [memory], so a later view of the stream starts where this one
 * stopped. Touched from the main thread only (composition and its effects). The app graph holds the one
 * instance and OrbitApp provides it as [LocalSharedVideoPlayers].
 */
@Inject
@SingleIn(AppScope::class)
class SharedVideoPlayers(private val memory: PlaybackMemory) {
    private val streams = HashMap<String, Stream>()

    /** How many streams have a live player right now. */
    internal val liveCount: Int get() = streams.size

    /**
     * Borrows [key]'s player, building it with [create] (given the remembered start position) if no view
     * has it. The lease takes ownership once it is remembered, and gives the player back when forgotten.
     */
    internal fun lease(key: String, create: (startPositionMs: Long) -> VideoPlayer): SharedVideo {
        val stream = streams.getOrPut(key) { Stream(create(memory.position(key))) }
        return SharedVideo(key, stream.player, this).also { stream.leases += it }
    }

    /** [video] becomes the owner: the view on top (composed last) is the one the user is looking at. */
    internal fun claim(video: SharedVideo) {
        val stream = streams[video.key]?.takeIf { video in it.leases } ?: return
        stream.leases.remove(video)
        stream.leases += video
        stream.updateOwner()
    }

    internal fun giveBack(video: SharedVideo) {
        val stream = streams[video.key] ?: return
        if (!stream.leases.remove(video)) return
        video.isOwner = false
        if (stream.leases.isEmpty()) {
            streams.remove(video.key)
            stream.player.refresh()
            memory.save(video.key, stream.player.positionMs)
            stream.player.release()
        } else {
            stream.updateOwner()
        }
    }

    private class Stream(val player: VideoPlayer) {
        val leases = ArrayList<SharedVideo>()

        fun updateOwner() {
            val owner = leases.lastOrNull()
            leases.forEach { it.isOwner = it === owner }
        }
    }
}

/**
 * One view's borrowed [player]. Only the [isOwner] view draws the picture and drives playback; the rest
 * show their poster. Remembering it claims ownership; forgetting (or abandoning) it gives the player back.
 */
@Stable
class SharedVideo internal constructor(
    internal val key: String,
    val player: VideoPlayer,
    private val players: SharedVideoPlayers,
) : RememberObserver {
    var isOwner by mutableStateOf(false)
        internal set

    override fun onRemembered() = players.claim(this)
    override fun onForgotten() = players.giveBack(this)
    override fun onAbandoned() = players.giveBack(this)
}

/** The app's [SharedVideoPlayers]. Without OrbitApp around it (tests, previews) each read gets its own. */
val LocalSharedVideoPlayers = staticCompositionLocalOf { SharedVideoPlayers(PlaybackMemory()) }
