package com.jassycliq.orbit.core.designsystem.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.jassycliq.orbit.core.designsystem.tokens.OrbitColorSchemeTokens
import com.jassycliq.orbit.core.designsystem.tokens.OrbitTokens
import com.jassycliq.orbit.core.model.CommentsTheme

/**
 * Orbit's semantic colors that Material's scheme doesn't have: vote states, swipe actions, comment thread
 * rails and the read state. Each action color is legible as a tint on surfaces (4.5:1) and as a fill under
 * its `on*` color; the token lint enforces both. Values differ between light and dark.
 */
@Immutable
class OrbitExtendedColors(
    val upvote: Color,
    val onUpvote: Color,
    val downvote: Color,
    val onDownvote: Color,
    val save: Color,
    val onSave: Color,
    val reply: Color,
    val onReply: Color,
    val collapse: Color,
    val onCollapse: Color,
    /** Title of a post that has been read: dimmer than `onSurface` but still 4.5:1 on `surface`. */
    val onSurfaceRead: Color,
    /** Colored indentation rails, one per depth (wraps), like Apollo's threaded comments; set by the [CommentsTheme]. */
    val threadRails: List<Color>,
) {
    fun rail(depth: Int): Color = threadRails[(depth - 1).coerceAtLeast(0) % threadRails.size]

    /** The color for icons and text on top of [fill], or [Color.Unspecified] if it isn't an Orbit color. */
    fun contentColorFor(fill: Color): Color = when (fill) {
        upvote -> onUpvote
        downvote -> onDownvote
        save -> onSave
        reply -> onReply
        collapse -> onCollapse
        else -> Color.Unspecified
    }
}

internal fun OrbitColorSchemeTokens.toExtendedColors(commentsTheme: CommentsTheme = CommentsTheme.Spectrum) = OrbitExtendedColors(
    upvote = upvote,
    onUpvote = onUpvote,
    downvote = downvote,
    onDownvote = onDownvote,
    save = save,
    onSave = onSave,
    reply = reply,
    onReply = onReply,
    collapse = collapse,
    onCollapse = onCollapse,
    onSurfaceRead = onSurfaceRead,
    threadRails = when (commentsTheme) {
        CommentsTheme.Spectrum -> listOf(rail1, rail2, rail3, rail4, rail5, rail6, rail7)
        CommentsTheme.Ocean -> listOf(oceanRail1, oceanRail2, oceanRail3, oceanRail4, oceanRail5, oceanRail6, oceanRail7)
    },
)

/** Light-theme colors, used outside an [OrbitTheme] (previews, tests). */
internal val LocalOrbitExtendedColorsDefault = OrbitTokens.Color.Scheme.light.toExtendedColors()

internal val LocalOrbitExtendedColors = staticCompositionLocalOf { LocalOrbitExtendedColorsDefault }

/** Accessors for the current theme's [OrbitExtendedColors], next to `MaterialTheme.colorScheme`. */
object OrbitColors {
    val current: OrbitExtendedColors
        @Composable @ReadOnlyComposable get() = LocalOrbitExtendedColors.current

    val Upvote: Color @Composable @ReadOnlyComposable get() = current.upvote
    val Downvote: Color @Composable @ReadOnlyComposable get() = current.downvote
    val Save: Color @Composable @ReadOnlyComposable get() = current.save
    val Reply: Color @Composable @ReadOnlyComposable get() = current.reply
    val Collapse: Color @Composable @ReadOnlyComposable get() = current.collapse
    val OnSurfaceRead: Color @Composable @ReadOnlyComposable get() = current.onSurfaceRead

    @Composable @ReadOnlyComposable
    fun rail(depth: Int): Color = current.rail(depth)

    @Composable @ReadOnlyComposable
    fun contentColorFor(fill: Color): Color = current.contentColorFor(fill)
}
