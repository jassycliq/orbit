package com.jassycliq.orbit.core.media

import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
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
import com.jassycliq.orbit.core.designsystem.theme.OrbitMotion
import com.jassycliq.orbit.core.model.Media
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/*
 * One picture, from the thumbnail to the viewer and back. A shared element can't hold the video's own view (Compose
 * doesn't move platform views between screens), but it can draw what that view shows: while the viewer flies, its
 * video records itself ([videoFlightSource]) and whatever poster is flying, the viewer's on the way in and the
 * row's on the way home, replays the recording at its own size ([videoInFlight]). It's clipped and moved like any
 * other flight, whichever gesture drives it, and the video never stops.
 */

/** [video]'s view as a picture other layouts can draw. */
@Stable
internal class VideoFlight(val layer: GraphicsLayer, private val video: SharedVideo) {
    var flying by mutableStateOf(false)

    /**
     * The view's size, from its layout rather than the recording: a poster drawn before the view (it sits under the
     * viewer) must not find an empty page and miss the video, as nothing would draw it again while a swipe is held.
     */
    var page by mutableStateOf(IntSize.Zero)

    /** There's a moving picture to draw: in flight, and past the video's first frame. */
    val isLive: Boolean get() = flying && page != IntSize.Zero && video.isDrawing && video.player.aspectRatio != null
    val aspectRatio: Float get() = video.player.aspectRatio ?: 1f
}

/** Marks the full-size view of [video]. While its screen is [flying] it's only recorded; the flying poster draws it. */
@Composable
fun Modifier.videoFlightSource(video: SharedVideo, flying: Boolean): Modifier {
    val players = LocalSharedVideoPlayers.current
    val layer = rememberGraphicsLayer()
    val flight = remember(layer, video) { VideoFlight(layer, video) }
    // Before this frame draws, so the poster that starts flying in it already has the video.
    SideEffect { flight.flying = flying }
    DisposableEffect(flight, players) {
        players.startFlight(video.key, flight)
        onDispose { players.endFlight(video.key, flight) }
    }
    return onSizeChanged { flight.page = it }.drawWithContent {
        if (flying) layer.record { this@drawWithContent.drawContent() } else drawContent()
    }
}

/**
 * Draws [media]'s video over this poster while it moves between views: the playing video during the viewer's flight,
 * or the frame it was on until the view taking over has one. At rest it draws nothing. If no view took over (back
 * to a small thumbnail) the last frame dissolves into the poster. Put it on every poster that can fly, with null for
 * a blurred one.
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
    val leftBehind by remember(key, players) { derivedStateOf { players.leftBehind == key } }
    val dissolve = remember(key, players) { Animatable(1f) }
    val fade = OrbitMotion.defaultEffects<Float>()
    LaunchedEffect(key, players, leftBehind) {
        dissolve.snapTo(1f)
        if (leftBehind) {
            dissolve.animateTo(0f, fade)
            players.clearStill(key)
        }
    }
    // All read while drawing, so a flight that starts in this frame shows the video in this frame.
    return drawWithContent {
        drawContent()
        val flight = if (live) players.flight(key) else null
        val still = players.still(key)
        when {
            flight != null -> drawFlight(flight)
            still != null -> drawStill(still, contentScale, alpha = if (leftBehind) dissolve.value else 1f)
        }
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

/** The recorded view holds the video fitted in its middle; this crops that part to fill the layout. */
private fun DrawScope.drawFlight(flight: VideoFlight) {
    val page = flight.page
    val width = min(page.width.toFloat(), page.height * flight.aspectRatio)
    val height = width / flight.aspectRatio
    val fill = max(size.width / width, size.height / height)
    clipRect {
        translate((size.width - page.width) / 2f, (size.height - page.height) / 2f) {
            scale(fill, pivot = Offset(page.width / 2f, page.height / 2f)) { drawLayer(flight.layer) }
        }
    }
}

/** [image] centered at [contentScale]; what falls outside this layout is cut from the source, so nothing spills. */
private fun DrawScope.drawStill(image: ImageBitmap, contentScale: ContentScale, alpha: Float) {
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
        alpha = alpha,
    )
}
