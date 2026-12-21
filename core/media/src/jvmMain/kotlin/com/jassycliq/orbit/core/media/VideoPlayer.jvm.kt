package com.jassycliq.orbit.core.media

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding

// Desktop is for hot reload and fast iteration; it has no bundled video decoder, so media shows its
// poster and the viewer offers "open in browser".
actual val inlineVideoSupported: Boolean = false

/** No player and nothing to preload on desktop. */
@ContributesBinding(AppScope::class)
internal class DesktopVideoEngine : VideoEngine by UnsupportedVideoEngine

@Composable
actual fun VideoSurface(player: VideoPlayer, modifier: Modifier, contentScale: ContentScale, shutter: @Composable () -> Unit) {
    Box(modifier, content = { shutter() })
}
