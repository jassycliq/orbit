package com.jassycliq.orbit.core.coil.media3

import android.content.Context
import android.graphics.Bitmap
import android.graphics.SurfaceTexture
import android.os.Handler
import android.view.PixelCopy
import android.view.Surface
import android.view.TextureView
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.createBitmap
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.compose.modifiers.resizeWithContentScale
import kotlin.math.roundToInt

/**
 * [player]'s picture, on one surface for as long as the stage lives. The player is given that surface once and never
 * hears about views: when the picture moves, the surface leaves one TextureView and joins the next in the same step,
 * so the decoder keeps going and no new "first frame" is needed.
 *
 * Main thread only. Whoever builds it calls [close] before releasing the player.
 */
@Stable
class PlayerStage(private val player: Player) : VideoStage, AutoCloseable {
    // Starts detached from any GL context, which is what TextureView.setSurfaceTexture takes.
    private val texture = SurfaceTexture(false)
    private val surface = Surface(texture)
    private val places = ArrayList<StagePlace>()
    private var closed = false

    /** Called as the picture's place leaves the window (or loses the picture), while [snapshot] can still read it. */
    var onPictureLeaving: (() -> Unit)? = null

    /** The place holding the picture: the one that joined last. */
    internal var current by mutableStateOf<StagePlace?>(null)
        private set

    /** True once the surface has a frame of the player's current video. */
    var hasFrame by mutableStateOf(false)
        private set

    private var videoSize by mutableStateOf(player.videoSize.toSquarePixels())

    private val listener = object : Player.Listener {
        override fun onRenderedFirstFrame() {
            hasFrame = true
        }

        override fun onVideoSizeChanged(size: VideoSize) {
            // Players report an unknown size as they stop; the last frame is still there at its own size.
            size.toSquarePixels()?.let { videoSize = it }
        }

        // A loop keeps its last frame until the next; another video must not start behind this one's.
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            if (reason != Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT) hasFrame = false
        }

        override fun onTracksChanged(tracks: Tracks) {
            if (!tracks.isEmpty && !tracks.isTypeSelected(C.TRACK_TYPE_VIDEO)) hasFrame = false
        }
    }

    init {
        player.addListener(listener)
        player.setVideoSurface(surface)
    }

    @OptIn(UnstableApi::class)
    @Composable
    override fun Content(modifier: Modifier, contentScale: ContentScale, onShowing: (Boolean) -> Unit) {
        // Compose the view even without a frame, so the surface is in place when the first one comes.
        val report by rememberUpdatedState(onShowing)
        AndroidView(
            factory = { context -> StagePlace(context) },
            modifier = modifier.clipToBounds().resizeWithContentScale(contentScale, videoSize),
            update = { place -> place.join(this) { report(it) } },
            onRelease = { place -> place.leave() },
        )
        LaunchedEffect(this, current, hasFrame) { places.forEach { it.report(it === current && hasFrame) } }
    }

    /** Puts the picture in [place]; a place already in the list keeps its turn. */
    internal fun join(place: StagePlace) {
        if (closed || place in places) return
        places += place
        moveToLast()
    }

    internal fun leave(place: StagePlace) {
        if (places.remove(place)) moveToLast()
    }

    private fun moveToLast() {
        val next = places.lastOrNull()
        if (next === current) return
        // The old view has to let go first: a SurfaceTexture can only be in one.
        current?.dropPicture()
        next?.takePicture(texture)
        current = next
    }

    /** The frame on screen right now, no longer than [maxSide] on its longest side; null when no place shows one. */
    fun snapshot(maxSide: Int): Bitmap? = if (hasFrame) current?.snapshot(maxSide) else null

    /** The picture's own size, no longer than [maxSide] on its longest side; null while there's no frame. */
    fun pictureSize(maxSide: Int): IntSize? {
        val size = videoSize?.takeIf { hasFrame && !closed } ?: return null
        val scale = (maxSide / size.maxDimension).coerceAtMost(1f)
        return IntSize((size.width * scale).roundToInt().coerceAtLeast(1), (size.height * scale).roundToInt().coerceAtLeast(1))
    }

    /**
     * Copies the last frame the player drew, at [size] ([pictureSize]), and hands it to [onCopied] on [callback]'s
     * thread; null if there's none. It reads the surface itself, so it works with no place left, and unlike
     * [snapshot] nothing waits on the main thread. Call it from another thread, before [close]: older Android
     * versions copy before returning.
     */
    fun copyPicture(size: IntSize?, callback: Handler, onCopied: (Bitmap?) -> Unit) {
        if (size == null || !surface.isValid) {
            callback.post { onCopied(null) }
            return
        }
        val copy = createBitmap(size.width, size.height)
        try {
            PixelCopy.request(surface, copy, { result -> onCopied(copy.takeIf { result == PixelCopy.SUCCESS }) }, callback)
        } catch (_: IllegalArgumentException) {
            // The surface went away in between.
            callback.post { onCopied(null) }
        }
    }

    internal fun pictureLeaving(place: StagePlace) {
        if (!closed && place === current) onPictureLeaving?.invoke()
    }

    override fun close() {
        if (closed) return
        closed = true
        player.removeListener(listener)
        player.clearVideoSurface(surface)
        places.clear()
        moveToLast()
        surface.release()
        texture.release()
    }
}

/** One place a [PlayerStage]'s picture can be. Its TextureView exists only while the picture is here. */
internal class StagePlace(context: Context) : FrameLayout(context) {
    private var stage: PlayerStage? = null
    private var onShowing: (Boolean) -> Unit = {}
    private var picture: PictureView? = null

    fun join(stage: PlayerStage, onShowing: (Boolean) -> Unit) {
        this.onShowing = onShowing
        if (this.stage === stage) return
        leave()
        this.stage = stage
        stage.join(this)
    }

    fun leave() {
        stage?.leave(this)
        stage = null
    }

    fun report(showing: Boolean) = onShowing(showing)

    fun takePicture(texture: SurfaceTexture) {
        val view = PictureView(context, onLeaving = { stage?.pictureLeaving(this) })
        view.setSurfaceTexture(texture)
        picture = view
        addView(view, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
    }

    /** Detaches the TextureView right away, which makes it let go of the surface. */
    fun dropPicture() {
        removeAllViews()
        picture = null
    }

    fun snapshot(maxSide: Int): Bitmap? = picture?.snapshot(maxSide)
}

/** Shows the stage's surface, and says when it's [onLeaving] the window while its frame can still be read. */
private class PictureView(context: Context, private val onLeaving: () -> Unit) :
    TextureView(context),
    TextureView.SurfaceTextureListener {
    /** Until its first draw this view has nothing to copy, whatever the surface holds. */
    private var hasDrawn = false

    init {
        surfaceTextureListener = this
    }

    fun snapshot(maxSide: Int): Bitmap? {
        if (!hasDrawn || width == 0 || height == 0) return null
        val scale = (maxSide.toFloat() / maxOf(width, height)).coerceAtMost(1f)
        return getBitmap((width * scale).toInt().coerceAtLeast(1), (height * scale).toInt().coerceAtLeast(1))
    }

    override fun onDetachedFromWindow() {
        onLeaving()
        super.onDetachedFromWindow()
    }

    // The stage owns the surface, so a view going away must not release it.
    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean = false
    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) {
        hasDrawn = true
    }
    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) = Unit
    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) = Unit
}

/** The picture's shape with square pixels, or null while the player doesn't know it. */
private fun VideoSize.toSquarePixels(): Size? =
    if (width == 0 || height == 0) null else Size(width * pixelWidthHeightRatio, height.toFloat())
