package com.jassycliq.orbit.core.media

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.jassycliq.orbit.core.designsystem.components.LocalMediaFlight
import com.jassycliq.orbit.core.designsystem.components.isScreenSettled
import com.jassycliq.orbit.core.designsystem.components.isScreenShowing
import com.jassycliq.orbit.core.designsystem.theme.OrbitMotion
import kotlinx.coroutines.delay

/** Observable playback state plus the commands the UI needs. Platform players fill in the state. */
@Stable
abstract class VideoPlayer {
    var isPlaying by mutableStateOf(false)
        protected set
    var isBuffering by mutableStateOf(true)
        protected set
    var positionMs by mutableLongStateOf(0L)
        protected set
    var durationMs by mutableLongStateOf(0L)
        protected set

    /** The picture's shape (width / height), once known. */
    var aspectRatio by mutableStateOf<Float?>(null)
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
    abstract fun refresh()
    abstract fun release()

    /** Called while the view that draws this player is still attached but about to go (see [leaveView]). */
    internal var onViewLeaving: (() -> Unit)? = null

    /** Platform players call this from their view's detach, the last moment its frame can be read. */
    protected fun leaveView() {
        onViewLeaving?.invoke()
    }

    /**
     * The frame on screen right now, or null when no view shows one. The caller waits while it's copied, which can
     * cost a frame, so it's for a hand-over that needs the picture at once; a player nobody watches any more
     * [retire]s instead.
     */
    open fun captureFrame(): ImageBitmap? = null

    /**
     * Ends this player for good, handing [onLastFrame] the frame it stopped on (null if it has none). Its last
     * view has gone, often because its row scrolled away, so platform players do this without holding up the frame
     * being drawn; [onLastFrame] then comes a little later, on the main thread.
     */
    open fun retire(onLastFrame: (ImageBitmap?) -> Unit) {
        onLastFrame(captureFrame())
        release()
    }

    /**
     * The view this player draws in, one at a time; [VideoSurface] composes it for the stream's owner.
     * [onDrawingChange] says whether this view shows the video yet.
     */
    @Composable
    abstract fun Surface(modifier: Modifier, contentScale: ContentScale, onDrawingChange: (Boolean) -> Unit)
}

/** False where there's no inline player (desktop for now): callers show the poster and open the browser. */
expect val inlineVideoSupported: Boolean

/**
 * The frame of a shared player: the picture while this call site owns [video] (a player draws on one
 * surface at a time, so every other view of the same stream shows [shutter], usually the poster). The
 * shutter covers the surface until it has drawn a frame, then dissolves into the video.
 */
@Composable
fun VideoSurface(
    video: SharedVideo,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
    shutter: @Composable () -> Unit = {},
) {
    val players = LocalSharedVideoPlayers.current
    val drawing = video.isOwner && video.isDrawing
    val fade = OrbitMotion.fastEffects<Float>()
    val shutterAlpha = remember(video) { Animatable(1f) }
    LaunchedEffect(video, drawing) { if (drawing) shutterAlpha.animateTo(0f, fade) else shutterAlpha.snapTo(1f) }
    val open by remember(video) { derivedStateOf { shutterAlpha.value == 0f } }
    // Landed and playing: posters no longer need the frame it left on. In a flight they still do.
    val settled = isScreenSettled
    LaunchedEffect(video, drawing, open, settled) { if (drawing && open && settled) players.clearStill(video.key) }
    Box(modifier) {
        if (video.isOwner) {
            video.player.Surface(Modifier.fillMaxSize(), contentScale, onDrawingChange = { video.isDrawing = it })
        }
        if (!drawing || !open) {
            Box(Modifier.fillMaxSize().graphicsLayer { alpha = if (drawing) shutterAlpha.value else 1f }, content = { shutter() })
        }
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
 * and resumes after if it was playing, and while its screen is covered (a feed video under the media
 * viewer keeps its place but stops playing). [muted] and [speed] are applied whenever they change or this view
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
    val video = remember(source, players) { players.lease(source, loop, muted) }
    val owner = video.isOwner
    val player = video.player
    // A screen on its way out (the viewer flying home) plays until it's gone; the view it hands over to carries on.
    val settled = isScreenSettled
    val flight = LocalMediaFlight.current
    // An overlay's media plays until it has landed, however many screens its overlay is under by then.
    val playing = active && (flight?.isPlaying ?: (isScreenShowing || !settled))
    LaunchedEffect(video, owner, playing) {
        if (owner) if (playing) player.play() else player.pause()
    }
    LaunchedEffect(video, owner, loop) { if (owner) player.updateLoop(loop) }
    LaunchedEffect(video, owner, muted) { if (owner) player.updateMuted(muted) }
    LaunchedEffect(video, owner, speed) { if (owner) player.updateSpeed(speed) }
    // This screen is on its way in or out: keep the frame it's on, taken before the flight's first frame draws.
    DisposableEffect(video, settled) {
        if (!settled && video.isOwner) players.captureStill(video.key)
        onDispose {}
    }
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
