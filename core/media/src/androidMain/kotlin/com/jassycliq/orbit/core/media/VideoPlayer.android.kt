package com.jassycliq.orbit.core.media

import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.jassycliq.orbit.core.coil.media3.PlayerStage

actual val inlineVideoSupported: Boolean = true

@OptIn(UnstableApi::class)
internal class ExoVideoPlayer(
    private val pool: ExoPlayerPool,
    source: VideoSource,
    loop: Boolean,
    muted: Boolean,
    startPositionMs: Long,
) : VideoPlayer() {

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(playing: Boolean) {
            isPlaying = playing
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            isBuffering = playbackState == Player.STATE_BUFFERING || playbackState == Player.STATE_IDLE
            refresh()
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

    val exo: ExoPlayer = pool.borrow()

    /** Set once [exo] is on its way back to the [pool], for another video to use: nothing here may touch it any more. */
    private var retired = false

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
     * The player's one lasting surface, which moves between the views that show it. Built before prepare(), so a
     * player warmed by a press decodes its first frame before any view shows it.
     */
    private val stage = PlayerStage(exo).also { it.onPictureLeaving = ::leaveView }

    init {
        exo.prepare()
    }

    private inline fun whileMine(command: () -> Unit) {
        if (!retired) command()
    }

    override fun play() = whileMine {
        if (exo.playbackState == Player.STATE_ENDED) exo.seekTo(0)
        exo.play()
    }

    override fun pause() = whileMine { exo.pause() }

    override fun updateMuted(muted: Boolean) {
        if (retired || muted == isMuted) return
        isMuted = muted
        exo.volume = if (muted) 0f else 1f
        exo.setAudioAttributes(MOVIE_AUDIO, !muted)
    }

    override fun seekTo(positionMs: Long) = whileMine {
        exo.seekTo(positionMs)
        this.positionMs = positionMs
    }

    override fun updateSpeed(speed: Float) = whileMine { exo.setPlaybackSpeed(speed) }

    // Media3's scrubbing mode: tuned for a stream of seeks (it drops stale ones, skips codec flushes where it
    // can and renders each frame it lands on) and holds playback without touching playWhenReady, so a playing
    // video carries on from the new spot once the scrub ends. Without it, each seek cancelled the last one
    // before it drew, and the picture only caught up when the finger lifted.
    override fun updateScrubbingMode(enabled: Boolean) = whileMine { exo.setScrubbingModeEnabled(enabled) }

    override fun updateLoop(loop: Boolean) = whileMine {
        exo.repeatMode = if (loop) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
    }

    override fun refresh() = whileMine {
        positionMs = exo.currentPosition
        val duration = exo.duration
        if (duration != C.TIME_UNSET) durationMs = duration
    }

    // Copied at once on the render thread; capped, as it only stands in for the video.
    override fun captureFrame(): ImageBitmap? = if (retired) null else traced("orbit:copyFrame") { stage.snapshot(STILL_MAX_SIDE)?.asImageBitmap() }

    @Composable
    override fun Surface(modifier: Modifier, contentScale: ContentScale, onDrawingChange: (Boolean) -> Unit) {
        val currentOnDrawingChange by rememberUpdatedState(onDrawingChange)
        stage.Content(modifier, contentScale, onShowing = { currentOnDrawingChange(it) })
        // A place that's gone hears nothing more from the stage.
        DisposableEffect(stage) { onDispose { currentOnDrawingChange(false) } }
    }

    override fun release() = retire(onLastFrame = {})

    /**
     * Copies the last frame, stops [exo] and gives it back to the [pool]. Taking its surface away makes the main
     * thread wait until the playback thread has shut the decoder down, tens of milliseconds in the middle of a
     * scroll. So the playback thread copies and stops first, and by the time the surface goes there's nothing left
     * to wait for.
     *
     * The surface goes with this video: the next one on [exo] gets a new one, which can't have this one's picture.
     */
    override fun retire(onLastFrame: (ImageBitmap?) -> Unit) {
        if (!retired) traced("orbit:retirePlayer") { stopAndHandBack(onLastFrame) }
    }

    private fun stopAndHandBack(onLastFrame: (ImageBitmap?) -> Unit) {
        val main = Handler(Looper.getMainLooper())
        val playback = Handler(exo.playbackLooper)
        exo.removeListener(listener)
        exo.pause()
        retired = true
        val size = stage.pictureSize(STILL_MAX_SIDE)
        playback.post {
            stage.copyPicture(size, main) { frame ->
                onLastFrame(frame?.asImageBitmap())
                exo.stop()
                // Runs after the stop, which the player handles on this same thread.
                playback.post { main.post(::handBack) }
            }
        }
    }

    private fun handBack() = traced("orbit:handBackPlayer") {
        stage.close()
        pool.giveBack(exo)
    }

    private companion object {
        const val STILL_MAX_SIDE = 1280

        val MOVIE_AUDIO: AudioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()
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
