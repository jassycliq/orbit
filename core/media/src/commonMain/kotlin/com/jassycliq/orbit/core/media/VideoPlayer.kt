package com.jassycliq.orbit.core.media

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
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

    /** True between [startScrubbing] and [stopScrubbing]: a seek bar or press-drag is moving through the video. */
    var isScrubbing by mutableStateOf(false)
        private set

    val progress: Float get() = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f

    abstract fun play()
    abstract fun pause()
    fun togglePlay() = if (isPlaying) pause() else play()
    abstract fun updateMuted(muted: Boolean)
    abstract fun seekTo(positionMs: Long)
    abstract fun updateSpeed(speed: Float)

    /**
     * Starts a scrub: from here until [stopScrubbing], [scrubTo] shows the frame at each new position as the
     * finger moves (the platform player switches to a fast-seek mode and holds playback), so the user can
     * land on an exact frame. Every seek bar and drag-to-seek gesture goes through these three calls.
     */
    fun startScrubbing() {
        if (isScrubbing) return
        isScrubbing = true
        updateScrubbingMode(true)
    }

    fun scrubTo(positionMs: Long) {
        if (!isScrubbing) startScrubbing()
        seekTo(positionMs)
    }

    /** Ends the scrub; playback carries on from the new position if it was playing before. */
    fun stopScrubbing() {
        if (!isScrubbing) return
        isScrubbing = false
        updateScrubbingMode(false)
    }

    /** Platform hook for [startScrubbing]/[stopScrubbing]; players without a scrubbing mode just seek. */
    protected open fun updateScrubbingMode(enabled: Boolean) = Unit
    abstract fun updateLoop(loop: Boolean)

    /** Pulls the current position/duration from the platform player (it has no position callbacks). */
    internal abstract fun refresh()
    internal abstract fun release()
}

/** False where there's no inline player (desktop for now): callers show the poster and open the browser. */
expect val inlineVideoSupported: Boolean

/** Builds this platform's player for a stream; [SharedVideoPlayers] calls it the first time a stream is leased. */
internal fun interface PlatformPlayerFactory {
    fun create(source: VideoSource, loop: Boolean, muted: Boolean, startPositionMs: Long): VideoPlayer
}

@Composable
internal expect fun rememberPlatformPlayerFactory(): PlatformPlayerFactory

/** The video frame. [shutter] (usually the poster) shows until the first frame renders. */
@Composable
expect fun VideoSurface(
    player: VideoPlayer,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
    shutter: @Composable () -> Unit = {},
)

/**
 * The frame of a shared player: the picture while this call site owns [video] (a player draws on one
 * surface at a time, so every other view of the same stream shows [shutter], usually the poster).
 */
@Composable
fun VideoSurface(
    video: SharedVideo,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
    shutter: @Composable () -> Unit = {},
) {
    if (video.isOwner) {
        VideoSurface(video.player, modifier, contentScale, shutter)
    } else {
        Box(modifier, content = { shutter() })
    }
}

/**
 * The app's one player for [source], borrowed for as long as the call site. Every view of the same stream
 * (feed row, post header, the detail pane, the fullscreen viewer) gets the same player, so moving between
 * them carries on without rebuilding or rebuffering. The view composed last owns it: it shows the picture
 * and its [active], [loop], [muted] and [speed] apply; the others show their poster and wait. When the
 * owner leaves (the viewer closes), the previous view takes over again with its own settings. The player
 * is released, and its position remembered, when the last view of the stream goes away.
 *
 * It starts paused (callers decide when to play with [active]), pauses while the app is in the background
 * and resumes after if it was playing. [muted] and [speed] are applied whenever they change or this view
 * takes ownership; callers may still change mute or speed on the player directly in between.
 */
@Composable
fun rememberSharedVideoPlayer(
    source: VideoSource,
    active: Boolean,
    loop: Boolean,
    muted: Boolean,
    speed: Float = 1f,
): SharedVideo {
    val players = LocalSharedVideoPlayers.current
    val factory = rememberPlatformPlayerFactory()
    val video = remember(source, players) {
        players.lease(source.key) { start -> factory.create(source, loop, muted, start) }
    }
    val owner = video.isOwner
    val player = video.player
    LaunchedEffect(video, owner, active) {
        if (owner) if (active) player.play() else player.pause()
    }
    LaunchedEffect(video, owner, loop) { if (owner) player.updateLoop(loop) }
    LaunchedEffect(video, owner, muted) { if (owner) player.updateMuted(muted) }
    LaunchedEffect(video, owner, speed) { if (owner) player.updateSpeed(speed) }
    // The player has no position callbacks; the owner polls it for the progress line and the controls.
    LaunchedEffect(video, owner) {
        while (owner) {
            player.refresh()
            delay(if (player.isPlaying) 100 else 500)
        }
    }
    var resumeOnForeground by remember(video) { mutableStateOf(false) }
    // Lifecycle events only: leaving composition must not pause a player that another view is taking over.
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        resumeOnForeground = video.isOwner && player.isPlaying
        if (resumeOnForeground) player.pause()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (resumeOnForeground && video.isOwner) player.play()
        resumeOnForeground = false
    }
    return video
}
