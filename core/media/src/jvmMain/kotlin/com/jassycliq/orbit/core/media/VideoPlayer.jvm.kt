package com.jassycliq.orbit.core.media

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale

// Desktop is for hot reload and fast iteration; it has no bundled video decoder, so media shows its
// poster and the viewer offers "open in browser".
actual val inlineVideoSupported: Boolean = false

@Composable
internal actual fun rememberPlatformPlayerFactory(): PlatformPlayerFactory = UnsupportedPlayerFactory

private val UnsupportedPlayerFactory = PlatformPlayerFactory { _, _, muted, _ -> UnsupportedVideoPlayer(muted) }

@Composable
actual fun VideoSurface(player: VideoPlayer, modifier: Modifier, contentScale: ContentScale, shutter: @Composable () -> Unit) {
    Box(modifier, content = { shutter() })
}

private class UnsupportedVideoPlayer(muted: Boolean) : VideoPlayer() {
    init {
        isMuted = muted
        isBuffering = false
        error = "Inline video isn't supported on desktop" // not-ui-text: diagnostic, never shown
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
}
