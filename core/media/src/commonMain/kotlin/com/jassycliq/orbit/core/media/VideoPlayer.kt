package com.jassycliq.orbit.core.media

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.delay

/** Observable playback state plus the commands the UI needs. Platform players fill in the state. */
@Stable
abstract class VideoPlayer {
    var isPlaying by mutableStateOf(false)
        protected set
    var isBuffering by mutableStateOf(true)
        protected set
    var hasFirstFrame by mutableStateOf(false)
        protected set
    var positionMs by mutableLongStateOf(0L)
        protected set
    var durationMs by mutableLongStateOf(0L)
        protected set
    var isMuted by mutableStateOf(true)
        protected set
    var speed by mutableFloatStateOf(1f)
        protected set

    /** Non-null once the stream failed to load; the UI shows Apollo's "<host> error :(" card. */
    var error by mutableStateOf<String?>(null)
        protected set

    val progress: Float get() = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f

    abstract fun play()
    abstract fun pause()
    fun togglePlay() = if (isPlaying) pause() else play()
    abstract fun updateMuted(muted: Boolean)
    abstract fun seekTo(positionMs: Long)
    abstract fun updateSpeed(speed: Float)

    /** Pulls the current position/duration from the platform player (it has no position callbacks). */
    internal abstract fun refresh()
    internal abstract fun release()
}

/** False where there's no inline player (desktop for now): callers show the poster and open the browser. */
expect val inlineVideoSupported: Boolean

@Composable
internal expect fun rememberPlatformVideoPlayer(source: VideoSource, loop: Boolean, muted: Boolean, startPositionMs: Long): VideoPlayer

/** The video frame. [shutter] (usually the poster) shows until the first frame renders. */
@Composable
expect fun VideoSurface(
    player: VideoPlayer,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
    shutter: @Composable () -> Unit = {},
)

/**
 * A player for [source] that lives as long as the call site. It starts paused (callers decide when to
 * play), resumes from wherever this stream was last left (so opening the viewer continues the feed's
 * playback), pauses while the app is in the background and resumes after if it was playing.
 */
@Composable
fun rememberVideoPlayer(source: VideoSource, loop: Boolean, muted: Boolean): VideoPlayer {
    val memory = LocalPlaybackMemory.current
    val startPosition = remember(source) { memory.position(source.key) }
    val player = rememberPlatformVideoPlayer(source, loop, muted, startPosition)
    DisposableEffect(player) {
        onDispose {
            player.refresh()
            memory.save(source.key, player.positionMs)
            player.release()
        }
    }
    LaunchedEffect(player) {
        while (true) {
            player.refresh()
            if (player.isPlaying) memory.save(source.key, player.positionMs)
            delay(if (player.isPlaying) 100 else 500)
        }
    }
    var resumeOnForeground by remember(player) { mutableStateOf(false) }
    LifecycleResumeEffect(player) {
        if (resumeOnForeground) player.play()
        onPauseOrDispose {
            resumeOnForeground = player.isPlaying
            player.pause()
        }
    }
    return player
}
