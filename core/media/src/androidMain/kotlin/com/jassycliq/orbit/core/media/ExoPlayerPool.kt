package com.jassycliq.orbit.core.media

import android.app.Application
import android.content.ComponentCallbacks2
import android.content.res.Configuration
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer

/**
 * The app's ExoPlayers. A video borrows one and hands it back once it has stopped, and the next video plays on it, so
 * scrolling past videos doesn't keep building players and taking them down. Never makes a video wait: with none free
 * it builds another, and up to [MAX_FREE] stay once their videos are gone. A free player has no video, no surface and
 * no decoder (phones have few to share). They all go when the app leaves the screen.
 *
 * Main thread only.
 */
@OptIn(UnstableApi::class)
internal class ExoPlayerPool(private val context: Application, private val streams: VideoStreams) {
    private val free = ArrayDeque<ExoPlayer>()

    init {
        context.registerComponentCallbacks(
            object : ComponentCallbacks2 {
                // Hidden, or short of memory while still on screen.
                override fun onTrimMemory(level: Int) = releaseFree()
                override fun onConfigurationChanged(newConfig: Configuration) = Unit

                @Deprecated("Deprecated in Java")
                override fun onLowMemory() = releaseFree()
            },
        )
    }

    /** A stopped player with nothing on it, at normal speed. Sound, looping and play/pause are the borrower's to set. */
    fun borrow(): ExoPlayer = free.removeLastOrNull() ?: traced("orbit:buildPlayer") {
        // Reads through the engine's video cache (preloaded and already-watched bytes).
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(streams.newMediaSources())
            .setLoadControl(quickStart())
            .build()
    }

    /** Takes [player] back. The borrower has stopped it and removed its own listeners and surface. */
    fun giveBack(player: ExoPlayer) {
        // One that failed isn't worth trusting with the next video.
        if (player.playerError != null || free.size >= MAX_FREE) {
            release(player)
            return
        }
        player.playWhenReady = false
        player.setPlaybackSpeed(1f)
        player.setScrubbingModeEnabled(false)
        player.clearMediaItems()
        free += player
    }

    private fun releaseFree() {
        while (free.isNotEmpty()) release(free.removeLast())
    }

    private fun release(player: ExoPlayer) = traced("orbit:releasePlayer") { player.release() }

    private companion object {
        /** A feed row, the one taking over from it, and one more still stopping. */
        const val MAX_FREE = 3
        const val START_BUFFER_MS = 500

        /** Plays once half a second is loaded (Media3 waits for a whole one); otherwise Media3's own buffering. */
        fun quickStart(): DefaultLoadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                DefaultLoadControl.DEFAULT_MIN_BUFFER_MS,
                DefaultLoadControl.DEFAULT_MAX_BUFFER_MS,
                START_BUFFER_MS,
                DefaultLoadControl.DEFAULT_BUFFER_FOR_PLAYBACK_AFTER_REBUFFER_MS,
            )
            .build()
    }
}
