package com.jassycliq.orbit.core.media

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.jassycliq.orbit.core.designsystem.components.RowItemPlace
import com.jassycliq.orbit.core.designsystem.components.isDetailPaneMoving
import com.jassycliq.orbit.core.designsystem.components.isInDetailPane
import com.jassycliq.orbit.core.designsystem.components.onFlightLanded
import com.jassycliq.orbit.core.designsystem.components.rowItemPlace
import com.jassycliq.orbit.core.model.Media
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/*
 * One picture, from the thumbnail to the viewer and back. A shared element can't hold the video's own view (Compose
 * doesn't move platform views between screens), but it can draw what that view shows: while the viewer flies, its
 * video records itself ([videoFlightSource]) and whatever poster is flying, the viewer's on the way in and the
 * row's on the way home, replays the recording at its own size ([videoInFlight]). It's clipped and moved like any
 * other flight, whichever gesture drives it, and the video never stops. An inline video in a detail pane does the
 * same while its post grows out of its row ([paneFlightSource]); there the row keeps its own picture.
 */

/**
 * [video]'s view as a picture other layouts can draw. [inPane]: it's a detail pane's inline view, which the video fills
 * (cropped), and only the pane's own poster draws it.
 */
@Stable
internal class VideoFlight(val layer: GraphicsLayer, private val video: SharedVideo, val inPane: Boolean = false) {
    var flying by mutableStateOf(false)

    /**
     * The view's size, from its layout rather than the recording: a poster drawn before the view (it sits under the
     * viewer) must not find an empty page and miss the video, as nothing would draw it again while a swipe is held.
     */
    var page by mutableStateOf(IntSize.Zero)

    /** True once the media has landed in its thumbnail, which from then on shows the video's last frame. */
    var landed by mutableStateOf(false)

    /** There's a moving picture to draw: in flight, and past the video's first frame. */
    val isLive: Boolean get() = flying && !landed && page != IntSize.Zero && video.isDrawing && video.player.aspectRatio != null
    val aspectRatio: Float get() = video.player.aspectRatio ?: 1f
}

/** Marks the full-size view of [video]. While its screen is [flying] it's only recorded; the flying poster draws it. */
@Composable
fun Modifier.videoFlightSource(video: SharedVideo, flying: Boolean): Modifier {
    val players = LocalSharedVideoPlayers.current
    val layer = rememberGraphicsLayer()
    val flight = remember(layer, video) { VideoFlight(layer, video) }
    // Before this frame draws, so the poster that starts flying in it already has the video.
    SideEffect { if (flight.flying != flying) players.redrawingPosters { flight.flying = flying } }
    DisposableEffect(flight, players) {
        players.startFlight(video.key, flight)
        onDispose { players.endFlight(video.key, flight) }
    }
    // Home: the thumbnail is at rest, but this screen stays for another frame or two, in which its picture may be
    // empty (on a phone the original poster showed). So the thumbnail gets the frame it landed on right away.
    val landing = Modifier.onFlightLanded { landed ->
        if (landed) players.land(video) else players.takeOff(video)
        players.redrawingPosters { flight.landed = landed }
    }
    return then(landing).onSizeChanged { flight.page = it }.drawWithContent {
        if (flying) layer.record { this@drawWithContent.drawContent() } else drawContent()
    }
}

/**
 * Marks a detail pane's inline view of [video] while the pane's item is on its way ([isDetailPaneMoving]): it's only
 * recorded, and the pane's flying poster draws it, so the video isn't also waiting where it will land.
 */
@Composable
internal fun Modifier.paneFlightSource(video: SharedVideo): Modifier {
    val players = LocalSharedVideoPlayers.current
    val layer = rememberGraphicsLayer()
    val flight = remember(layer, video) { VideoFlight(layer, video, inPane = true).apply { flying = true } }
    DisposableEffect(flight, players) {
        players.redrawingPosters { players.startFlight(video.key, flight) }
        onDispose { players.endFlight(video.key, flight) }
    }
    return onSizeChanged { flight.page = it }.drawWithContent { layer.record { this@drawWithContent.drawContent() } }
}

/**
 * Draws [media]'s video over this poster while it moves between views: the playing video during the viewer's flight,
 * or the frame it was on until the view taking over has one. If no view takes over (back to a small thumbnail, or a
 * row whose turn to autoplay is over) it stays on that frame, which is where the video picks up again. Put it on every
 * poster that can fly, with null for a blurred one.
 *
 * In a list row whose item is open in the pane beside it, the pane's copy is the one that flies and plays: the row's
 * poster takes no part, and keeps the picture it had when the item left ([RowItemPlace]).
 */
@Composable
fun Modifier.videoInFlight(media: Media?): Modifier {
    val players = LocalSharedVideoPlayers.current
    return videoInFlight(media?.let(players::keyOf), ContentScale.Crop)
}

/** [videoInFlight] for a stream that's already known. */
@Composable
fun Modifier.videoInFlight(source: VideoSource?): Modifier = videoInFlight(source?.key, ContentScale.Crop)

/**
 * Only the frame [source]'s video was on, for what covers a video's own view until it draws. Never the live picture:
 * that view is what gets recorded, so it would be drawing itself.
 */
@Composable
fun Modifier.videoStill(source: VideoSource, contentScale: ContentScale): Modifier = videoInFlight(source.key, contentScale, live = false)

@Composable
private fun Modifier.videoInFlight(key: String?, contentScale: ContentScale, live: Boolean = true): Modifier {
    if (key == null) return this
    val players = LocalSharedVideoPlayers.current
    val inPane = isInDetailPane
    val place = rowItemPlace
    val held = remember(key, players) { HeldStill() }
    // All read while drawing, so a flight that starts in this frame shows the video in this frame.
    return drawWithContent {
        drawContent()
        val ownsFlight = place == RowItemPlace.Row || place == RowItemPlace.Returning
        val flight = if (live && ownsFlight) players.flight(key)?.takeIf { inPane || !it.inPane } else null
        val still = held.update(place, players.still(key))
        // The still stays under the moving picture, so a frame where that has nothing to show isn't the poster.
        if (still != null) drawStill(still, contentScale)
        if (flight != null) drawFlight(flight)
    }
}

/** The frame a row's poster rests on while its item is in the pane, whatever the video goes on to show there. */
internal class HeldStill {
    private var frame: ImageBitmap? = null

    /** What to draw, given the stream's [latest] still. */
    fun update(place: RowItemPlace, latest: ImageBitmap?): ImageBitmap? {
        when (place) {
            RowItemPlace.Row -> frame = null
            // The row's own video hands over in these frames; the first still is the one it stopped on.
            RowItemPlace.Leaving -> if (frame == null) frame = latest
            RowItemPlace.Pane -> Unit
            RowItemPlace.Returning -> return latest ?: frame
        }
        return if (place == RowItemPlace.Row) latest else frame
    }
}

/**
 * Keeps the frame [source]'s video is on right now, wherever it plays, for a flight that starts in this frame
 * (before the view it flies to has borrowed the player).
 */
@Composable
fun HoldVideoStill(source: VideoSource?) {
    if (source == null) return
    val players = LocalSharedVideoPlayers.current
    DisposableEffect(source.key, players) {
        players.captureStill(source.key)
        onDispose {}
    }
}

/** The recorded view holds the video fitted in its middle, or filling it in a pane; this crops that part to fill the layout. */
private fun DrawScope.drawFlight(flight: VideoFlight) {
    val page = flight.page
    val aspectRatio = if (flight.inPane) page.width.toFloat() / page.height else flight.aspectRatio
    val width = min(page.width.toFloat(), page.height * aspectRatio)
    val height = width / aspectRatio
    val fill = max(size.width / width, size.height / height)
    clipRect {
        translate((size.width - page.width) / 2f, (size.height - page.height) / 2f) {
            scale(fill, pivot = Offset(page.width / 2f, page.height / 2f)) { drawLayer(flight.layer) }
        }
    }
}

/** [image] centered at [contentScale]; what falls outside this layout is cut from the source, so nothing spills. */
private fun DrawScope.drawStill(image: ImageBitmap, contentScale: ContentScale) {
    if (size.minDimension <= 0f) return
    val scale = contentScale.computeScaleFactor(Size(image.width.toFloat(), image.height.toFloat()), size)
    val srcWidth = (size.width / scale.scaleX).roundToInt().coerceIn(1, image.width)
    val srcHeight = (size.height / scale.scaleY).roundToInt().coerceIn(1, image.height)
    val dst = IntSize((srcWidth * scale.scaleX).roundToInt(), (srcHeight * scale.scaleY).roundToInt())
    drawImage(
        image = image,
        srcOffset = IntOffset((image.width - srcWidth) / 2, (image.height - srcHeight) / 2),
        srcSize = IntSize(srcWidth, srcHeight),
        dstOffset = IntOffset(((size.width - dst.width) / 2f).roundToInt(), ((size.height - dst.height) / 2f).roundToInt()),
        dstSize = dst,
    )
}
