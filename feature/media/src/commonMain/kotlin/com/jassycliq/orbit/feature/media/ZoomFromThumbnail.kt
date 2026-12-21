package com.jassycliq.orbit.feature.media

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.max

/**
 * Apollo's zoom-from-thumbnail opening: at [progress] 0 the media sits exactly over [origin] (the tapped
 * thumbnail, in this layout's pixels), cropped to it like the thumbnail was; at 1 it fills the viewer,
 * fitted. Without an origin (a link in a comment) the media fades and grows in instead. [contentAspect]
 * is the media's width / height when known.
 */
internal fun Modifier.zoomFromThumbnail(origin: Rect?, contentAspect: Float?, progress: () -> Float): Modifier =
    if (origin == null || origin.isEmpty) {
        graphicsLayer {
            val p = progress()
            alpha = p
            scaleX = lerp(FADE_START_SCALE, 1f, p)
            scaleY = scaleX
        }
    } else {
        val aspect = contentAspect?.takeIf { it > 0f } ?: (origin.width / origin.height)
        drawWithContent {
            val p = progress()
            if (p >= 1f) {
                drawContent()
            } else {
                val clip = zoomFrame(origin, size, aspect, p).clip
                clipRect(clip.left, clip.top, clip.right, clip.bottom) { this@drawWithContent.drawContent() }
            }
        }.graphicsLayer {
            val p = progress()
            if (p < 1f) {
                val frame = zoomFrame(origin, size, aspect, p)
                scaleX = frame.scale
                scaleY = frame.scale
                translationX = frame.translation.x
                translationY = frame.translation.y
            }
        }
    }

/** One frame of the opening: scale about the viewer's center, then shift, then clip (in viewer pixels). */
internal data class ZoomFrame(val scale: Float, val translation: Offset, val clip: Rect)

internal fun zoomFrame(origin: Rect, container: Size, contentAspect: Float, progress: Float): ZoomFrame {
    val fitted = fittedSize(container, contentAspect)
    // Cover the thumbnail (it was center-cropped), so no letterbox shows at the start.
    val startScale = max(origin.width / fitted.width, origin.height / fitted.height)
    val center = Offset(container.width / 2f, container.height / 2f)
    val full = Rect(Offset.Zero, container)
    return ZoomFrame(
        scale = lerp(startScale, 1f, progress),
        translation = (origin.center - center) * (1f - progress),
        clip = Rect(
            lerp(origin.left, full.left, progress),
            lerp(origin.top, full.top, progress),
            lerp(origin.right, full.right, progress),
            lerp(origin.bottom, full.bottom, progress),
        ),
    )
}

/** The size of media with [aspect] (width / height) fitted inside [container]. */
internal fun fittedSize(container: Size, aspect: Float): Size =
    if (aspect >= container.width / container.height) Size(container.width, container.width / aspect)
    else Size(container.height * aspect, container.height)

private fun lerp(start: Float, stop: Float, fraction: Float) = start + (stop - start) * fraction

private const val FADE_START_SCALE = 0.92f
