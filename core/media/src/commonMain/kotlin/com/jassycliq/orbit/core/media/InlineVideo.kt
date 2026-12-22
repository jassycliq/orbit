package com.jassycliq.orbit.core.media

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.jassycliq.orbit.core.designsystem.components.isDetailPaneMoving
import com.jassycliq.orbit.core.media.resources.Res
import com.jassycliq.orbit.core.media.resources.media_mute
import com.jassycliq.orbit.core.media.resources.media_unmute
import org.jetbrains.compose.resources.stringResource

/**
 * Apollo's inline feed video/GIF: autoplays muted and looping, a thin progress bar along the bottom
 * ("Show GIF Progress"), and a volume button that unmutes this one video. The caller decides which video
 * is active (only one plays at a time) and which one is audible.
 *
 * Lay it over the poster (with [videoInFlight]), which shows through wherever this draws nothing: until the first
 * frame, without an inline player, when the stream fails, and while another view of the same stream is on top (the
 * viewer, or the detail pane next to the list), which has the playback then. While [active] is false the video
 * stays loaded but paused on its frame, without its controls (the comments header once scrolled out of view, a feed
 * row whose turn is over).
 */
@Composable
fun InlineVideo(
    source: VideoSource,
    muted: Boolean,
    onToggleMute: () -> Unit,
    showProgress: Boolean,
    modifier: Modifier = Modifier,
    active: Boolean = true,
) {
    if (!inlineVideoSupported) return
    // Shared with every other view of this stream (the post header, the fullscreen viewer), so opening one
    // carries on playing instead of starting a new player.
    val video = rememberSharedVideoPlayer(source, active = active, loop = true, muted = muted)
    val player = video.player
    // Its poster is flying between the list and this pane, and shows the video on the way.
    val flying = isDetailPaneMoving

    Box(modifier) {
        if (player.error != null) return@Box
        VideoSurface(
            video = video,
            modifier = Modifier.fillMaxSize().then(if (flying) Modifier.paneFlightSource(video) else Modifier),
            contentScale = ContentScale.Crop,
            // Only while it's about to play here: once another view has it, the poster below flies there alone.
            shutter = { if (video.isOwner) Box(Modifier.fillMaxSize().videoStill(source, ContentScale.Crop)) },
        )
        if (flying) return@Box
        MediaLoadingIndicator(active && player.isBuffering && video.isOwner && !video.isDrawing, Modifier.align(Alignment.Center))
        // The controls go with the picture: while it's in another view (or on its way back) there's nothing to control.
        if (!video.isOwner || !active) return@Box
        if (showProgress) VideoProgressLine(player.progress)
        if (!source.isGif) {
            Surface(
                onClick = onToggleMute,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.8f),
                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                modifier = Modifier.align(Alignment.BottomStart).padding(8.dp).size(36.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        if (muted) MediaIcons.VolumeOff else MediaIcons.VolumeUp,
                        contentDescription = stringResource(if (muted) Res.string.media_unmute else Res.string.media_mute),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

/** The 3dp progress line pinned to the bottom of inline media. */
@Composable
fun BoxScope.VideoProgressLine(progress: Float, modifier: Modifier = Modifier) {
    Box(modifier.align(Alignment.BottomCenter).fillMaxWidth().height(3.dp).background(Color.Black.copy(alpha = 0.35f))) {
        Box(
            Modifier.fillMaxWidth(progress).height(3.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
        )
    }
}
