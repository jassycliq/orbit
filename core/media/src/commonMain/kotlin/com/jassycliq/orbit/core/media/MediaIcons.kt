package com.jassycliq.orbit.core.media

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** Playback glyphs with round ends and corners, like the scrub bar's wave. */
object MediaIcons {
    val Play: ImageVector by lazy { icon("Play") { glyph("M8.5 6.5L17.5 12L8.5 17.5Z", stroke = 2.5f, filled = true) } } // not-ui-text: vector name
    val Pause: ImageVector by lazy { icon("Pause") { glyph("M8.25 6.75V17.25M15.75 6.75V17.25", stroke = 3.5f) } } // not-ui-text: vector name
    val VolumeUp: ImageVector by lazy {
        icon("VolumeUp") { // not-ui-text: vector name
            glyph(SPEAKER)
            glyph("M16.35 9.45A3.6 3.6 0 0 1 16.35 14.55M19.45 6.72A7.1 7.1 0 0 1 19.45 17.28")
        }
    }
    val VolumeOff: ImageVector by lazy {
        icon("VolumeOff") { // not-ui-text: vector name
            glyph(SPEAKER)
            glyph("M15.5 9.5L20.5 14.5M20.5 9.5L15.5 14.5")
        }
    }

    val SkipBack: ImageVector by lazy { icon("SkipBack") { glyph("M11.5 6.5L6 12L11.5 17.5M18 6.5L12.5 12L18 17.5", stroke = 2.5f) } } // not-ui-text: vector name
    val SkipForward: ImageVector by lazy { icon("SkipForward") { glyph("M6 6.5L11.5 12L6 17.5M12.5 6.5L18 12L12.5 17.5", stroke = 2.5f) } } // not-ui-text: vector name

    val Save: ImageVector by lazy { icon("Save") { glyph("M12 4.5V14.5M7.5 10.2L12 14.7L16.5 10.2M5 19.5H19", stroke = 2f) } } // not-ui-text: vector name
    val SaveAll: ImageVector by lazy { icon("SaveAll") { glyph("M12 3.5V11.5M7.5 7.2L12 11.7L16.5 7.2M5 16H19M5 20.5H19", stroke = 2f) } } // not-ui-text: vector name

    private const val SPEAKER = "M4 9.7H7L11 6V18L7 14.3H4Z"

    private fun ImageVector.Builder.glyph(pathData: String, stroke: Float = 1.8f, filled: Boolean = false) = addPath(
        pathData = addPathNodes(pathData),
        fill = if (filled) SolidColor(Color.Black) else null,
        stroke = SolidColor(Color.Black),
        strokeLineWidth = stroke,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
    )

    private fun icon(name: String, glyphs: ImageVector.Builder.() -> Unit): ImageVector =
        // not-ui-text: vector name
        ImageVector.Builder(name = "Orbit.$name", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
            .apply(glyphs)
            .build()
}
