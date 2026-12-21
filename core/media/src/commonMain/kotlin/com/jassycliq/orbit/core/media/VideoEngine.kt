package com.jassycliq.orbit.core.media

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale

/**
 * This platform's video plumbing: it builds the players [SharedVideoPlayers] hands out, and fetches the start of
 * a stream before any player asks for it, the way the image loader fetches a row's picture as the list composes
 * it. Both read and write one disk cache, so a preloaded or already-watched video starts from local bytes instead
 * of the network. Bound per platform in the app graph (AppScope); only [SharedVideoPlayers] calls it.
 */
interface VideoEngine {
    /** A new, paused, prepared player for [source], starting at [startPositionMs]. */
    fun createPlayer(source: VideoSource, loop: Boolean, muted: Boolean, startPositionMs: Long): VideoPlayer

    /**
     * Starts caching the first [PRELOAD_DURATION_MS] of [source] from [startPositionMs]. Main thread only. The
     * returned handle stops it (bytes already fetched stay cached); stopping a finished preload does nothing.
     */
    fun preload(source: VideoSource, startPositionMs: Long): VideoPreload
}

/** A running (or queued) [VideoEngine.preload]; [cancel] stops it once every view that asked has let go. */
fun interface VideoPreload {
    fun cancel()

    companion object {
        val None = VideoPreload {}
    }
}

/** How much of a video a preload fetches: enough to start playing at once and keep going while the player buffers. */
const val PRELOAD_DURATION_MS = 5_000L

/** Where there's no inline player (desktop, previews and tests without the app graph): posters only, nothing to warm. */
internal object UnsupportedVideoEngine : VideoEngine {
    override fun createPlayer(source: VideoSource, loop: Boolean, muted: Boolean, startPositionMs: Long): VideoPlayer =
        UnsupportedVideoPlayer(muted)

    override fun preload(source: VideoSource, startPositionMs: Long): VideoPreload = VideoPreload.None
}

private class UnsupportedVideoPlayer(muted: Boolean) : VideoPlayer() {
    init {
        isMuted = muted
        isBuffering = false
        error = "Inline video isn't supported here" // not-ui-text: diagnostic, never shown
    }

    override fun play() = Unit
    override fun pause() = Unit
    override fun updateMuted(muted: Boolean) {
        isMuted = muted
    }
    override fun seekTo(positionMs: Long) = Unit
    override fun updateSpeed(speed: Float) = Unit
    override fun updateLoop(loop: Boolean) = Unit
    override fun refresh() = Unit
    override fun release() = Unit

    @Composable
    override fun Surface(modifier: Modifier, contentScale: ContentScale, onDrawingChange: (Boolean) -> Unit) = Unit
}
