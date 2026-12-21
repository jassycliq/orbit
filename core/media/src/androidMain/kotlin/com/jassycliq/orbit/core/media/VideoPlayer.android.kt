package com.jassycliq.orbit.core.media

import android.content.Context
import androidx.annotation.OptIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import com.jassycliq.orbit.core.model.MediaLinks
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.compose.ContentFrame
import androidx.media3.ui.compose.SURFACE_TYPE_TEXTURE_VIEW

actual val inlineVideoSupported: Boolean = true

@Composable
internal actual fun rememberPlatformPlayerFactory(): PlatformPlayerFactory {
    val context = LocalContext.current.applicationContext
    // Loop/mute are only the starting configuration; the owning view changes them through the player afterwards.
    return remember(context) { PlatformPlayerFactory { source, loop, muted, start -> ExoVideoPlayer(context, source, loop, muted, start) } }
}

@OptIn(UnstableApi::class)
@Composable
actual fun VideoSurface(player: VideoPlayer, modifier: Modifier, contentScale: ContentScale, shutter: @Composable () -> Unit) {
    // TextureView, not SurfaceView: the frame has to clip, scale (pinch zoom) and scroll inside lazy lists.
    ContentFrame(
        player = (player as? ExoVideoPlayer)?.exo,
        modifier = modifier,
        surfaceType = SURFACE_TYPE_TEXTURE_VIEW,
        contentScale = contentScale,
        shutter = shutter,
    )
}

@OptIn(UnstableApi::class)
internal class ExoVideoPlayer(
    context: Context,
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

        override fun onRenderedFirstFrame() {
            hasFirstFrame = true
        }

        override fun onPlayerError(e: PlaybackException) {
            error = e.errorCodeName
        }

        override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
            speed = playbackParameters.speed
        }
    }

    // RedGIFs signs its file links for the user agent that looked them up, so the player sends the same one.
    val exo: ExoPlayer = ExoPlayer.Builder(context)
        .setMediaSourceFactory(
            DefaultMediaSourceFactory(context).setDataSourceFactory(
                DefaultDataSource.Factory(context, DefaultHttpDataSource.Factory().setUserAgent(MediaLinks.MEDIA_USER_AGENT)),
            ),
        )
        .build()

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

    override fun release() {
        exo.removeListener(listener)
        exo.release()
    }

    private companion object {
        val MOVIE_AUDIO: AudioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()

        fun VideoSource.toMediaItem(): MediaItem {
            val hls = hlsUrl
            return if (hls != null) {
                MediaItem.Builder().setUri(hls).setMimeType(MimeTypes.APPLICATION_M3U8).build()
            } else {
                MediaItem.fromUri(url)
            }
        }
    }
}
