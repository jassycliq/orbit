package com.jassycliq.orbit.core.media

import android.content.Context
import android.view.TextureView
import androidx.annotation.OptIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.ui.compose.modifiers.resizeWithContentScale
import androidx.media3.ui.compose.state.rememberPresentationState
import com.jassycliq.orbit.core.coil.media3.PlayerStage

actual val inlineVideoSupported: Boolean = true

@OptIn(UnstableApi::class)
internal class ExoVideoPlayer(
    context: Context,
    mediaSources: MediaSource.Factory,
    source: VideoSource,
    loop: Boolean,
    muted: Boolean,
    startPositionMs: Long,
    sharedSurface: Boolean = false,
) : VideoPlayer() {

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(playing: Boolean) {
            isPlaying = playing
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            isBuffering = playbackState == Player.STATE_BUFFERING || playbackState == Player.STATE_IDLE
            refresh()
        }

        override fun onRenderedFirstFrame() {
            surfaceHasFrame = true
        }

        override fun onVideoSizeChanged(videoSize: VideoSize) {
            if (videoSize.width > 0 && videoSize.height > 0) {
                aspectRatio = videoSize.width * videoSize.pixelWidthHeightRatio / videoSize.height
            }
        }

        override fun onPlayerError(e: PlaybackException) {
            error = e.errorCodeName
        }

        override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
            speed = playbackParameters.speed
        }
    }

    // [mediaSources] reads through the engine's video cache (preloaded and already-watched bytes).
    val exo: ExoPlayer = ExoPlayer.Builder(context)
        .setMediaSourceFactory(mediaSources)
        .setLoadControl(quickStart())
        .build()

    /** The view the video draws in, and whether it has drawn there yet. */
    private var surface: TextureView? = null
    private var surfaceHasFrame = false

    // Set up only once `exo` is assigned: prepare() tells the listener about the new state right away, and the
    // listener reads `exo` (doing this inside the initializer above crashed every inline video with a NPE).
    init {
        isMuted = muted
        positionMs = startPositionMs
        exo.setMediaItem(source.toMediaItem(), startPositionMs)
        updateLoop(loop)
        exo.volume = if (muted) 0f else 1f
        // Muted inline videos must not take audio focus (and pause the user's music).
        exo.setAudioAttributes(MOVIE_AUDIO, !muted)
        exo.playWhenReady = false
        exo.addListener(listener)
    }

    /**
     * The player's one lasting surface when the shared surface is on; null draws in a view of its own per place.
     * Built before prepare(), so a player warmed by a press decodes its first frame before any view shows it.
     */
    private val stage: PlayerStage? = if (sharedSurface) PlayerStage(exo).also { it.onPictureLeaving = ::leaveView } else null

    init {
        exo.prepare()
    }

    override fun play() {
        if (exo.playbackState == Player.STATE_ENDED) exo.seekTo(0)
        exo.play()
    }

    override fun pause() = exo.pause()

    override fun updateMuted(muted: Boolean) {
        if (muted == isMuted) return
        isMuted = muted
        exo.volume = if (muted) 0f else 1f
        exo.setAudioAttributes(MOVIE_AUDIO, !muted)
    }

    override fun seekTo(positionMs: Long) {
        exo.seekTo(positionMs)
        this.positionMs = positionMs
    }

    override fun updateSpeed(speed: Float) = exo.setPlaybackSpeed(speed)

    // Media3's scrubbing mode: tuned for a stream of seeks (it drops stale ones, skips codec flushes where it
    // can and renders each frame it lands on) and holds playback without touching playWhenReady, so a playing
    // video carries on from the new spot once the scrub ends. Without it, each seek cancelled the last one
    // before it drew, and the picture only caught up when the finger lifted.
    override fun updateScrubbingMode(enabled: Boolean) = exo.setScrubbingModeEnabled(enabled)

    override fun updateLoop(loop: Boolean) {
        exo.repeatMode = if (loop) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
    }

    override fun refresh() {
        positionMs = exo.currentPosition
        val duration = exo.duration
        if (duration != C.TIME_UNSET) durationMs = duration
    }

    override fun captureFrame(): ImageBitmap? {
        if (stage != null) return stage.snapshot(STILL_MAX_SIDE.toInt())?.asImageBitmap()
        val view = surface?.takeIf { surfaceHasFrame && it.isAvailable && it.width > 0 && it.height > 0 } ?: return null
        // Copied at once on the render thread; capped, as it only stands in for a moment.
        val scale = (STILL_MAX_SIDE / maxOf(view.width, view.height)).coerceAtMost(1f)
        return view.getBitmap((view.width * scale).toInt().coerceAtLeast(1), (view.height * scale).toInt().coerceAtLeast(1))?.asImageBitmap()
    }

    @Composable
    override fun Surface(modifier: Modifier, contentScale: ContentScale, onDrawingChange: (Boolean) -> Unit) {
        if (stage != null) StageSurface(stage, modifier, contentScale, onDrawingChange) else ViewSurface(modifier, contentScale, onDrawingChange)
    }

    @Composable
    private fun StageSurface(stage: PlayerStage, modifier: Modifier, contentScale: ContentScale, onDrawingChange: (Boolean) -> Unit) {
        val currentOnDrawingChange by rememberUpdatedState(onDrawingChange)
        stage.Content(modifier, contentScale, onShowing = { currentOnDrawingChange(it) })
        // A place that's gone hears nothing more from the stage.
        DisposableEffect(stage) { onDispose { currentOnDrawingChange(false) } }
    }

    // Media3's ContentFrame, with two differences: no shutter, which cuts away (VideoSurface dissolves its own), and
    // a view that says when it's leaving, so its last frame can stand in while the next view starts. TextureView, not
    // SurfaceView: the frame has to clip, scale (pinch zoom) and scroll inside lazy lists.
    @Composable
    private fun ViewSurface(modifier: Modifier, contentScale: ContentScale, onDrawingChange: (Boolean) -> Unit) {
        val currentOnDrawingChange by rememberUpdatedState(onDrawingChange)
        val presentation = rememberPresentationState(exo)
        AndroidView(
            factory = { context -> LeavingTextureView(context, onLeaving = { view -> if (view === surface) leaveView() }).also(::drawIn) },
            modifier = modifier.resizeWithContentScale(contentScale, presentation.videoSizeDp),
        )
        val drawing = !presentation.coverSurface
        DisposableEffect(drawing) {
            currentOnDrawingChange(drawing)
            onDispose { currentOnDrawingChange(false) }
        }
    }

    // The view before it isn't cleared first: the player goes straight from one to the other, without a stop at a
    // placeholder surface.
    private fun drawIn(view: TextureView) {
        surface = view
        surfaceHasFrame = false
        exo.setVideoTextureView(view)
    }

    override fun release() {
        exo.removeListener(listener)
        stage?.close()
        exo.release()
    }

    private companion object {
        const val STILL_MAX_SIDE = 1280f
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

        val MOVIE_AUDIO: AudioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()
    }
}

/** Calls [onLeaving] as it leaves the window, while its frame can still be read. */
private class LeavingTextureView(context: Context, private val onLeaving: (TextureView) -> Unit) : TextureView(context) {
    override fun onDetachedFromWindow() {
        onLeaving(this)
        super.onDetachedFromWindow()
    }
}

/** The item a player plays and a preload caches: the same URI (the cache key) and type for both. */
internal fun VideoSource.toMediaItem(): MediaItem {
    val hls = hlsUrl
    return MediaItem.Builder()
        .setMediaId(key)
        .setUri(hls ?: url)
        .apply { if (hls != null) setMimeType(MimeTypes.APPLICATION_M3U8) }
        .build()
}
