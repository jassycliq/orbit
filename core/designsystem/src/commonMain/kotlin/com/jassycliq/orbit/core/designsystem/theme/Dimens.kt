package com.jassycliq.orbit.core.designsystem.theme

import com.jassycliq.orbit.core.designsystem.tokens.OrbitTokens

/** Spacing and sizes, backed by the design tokens (8dp grid with a 4dp half step). See design/DESIGN.md. */
object Dimens {
    val space2 = OrbitTokens.Space.x2
    val space4 = OrbitTokens.Space.x4
    val space8 = OrbitTokens.Space.x8
    val space12 = OrbitTokens.Space.x12
    val space16 = OrbitTokens.Space.x16
    val space24 = OrbitTokens.Space.x24
    val space32 = OrbitTokens.Space.x32
    val space48 = OrbitTokens.Space.x48
    val pagePadding = OrbitTokens.Space.page
    val threadIndent = OrbitTokens.Space.threadIndent
    val compactThumbnail = OrbitTokens.Size.thumbnail
    val compactThumbnailLarge = OrbitTokens.Size.thumbnailLarge

    /** Minimum size of anything tappable. */
    val touchTarget = OrbitTokens.Size.touchTarget
    val icon = OrbitTokens.Size.icon
    val iconSmall = OrbitTokens.Size.iconSmall
    val iconInline = OrbitTokens.Size.iconInline
    val threadRail = OrbitTokens.Size.rail
    val squiggleAmplitude = OrbitTokens.Size.squiggleAmplitude
    val squiggleStroke = OrbitTokens.Size.squiggleStroke
    val tabIndicatorHeight = OrbitTokens.Size.tabIndicatorHeight
    val loadingIndicator = OrbitTokens.Size.loadingIndicator
    /** The narrowest light that sweeps a busy button's content, so it still reads on a lone icon. */
    val shimmerBandMin = OrbitTokens.Size.icon
    val loadingIndicatorInline = OrbitTokens.Size.loadingIndicatorInline

    /** Readable line length for single-pane content on wide windows. */
    val contentMaxWidth = OrbitTokens.Size.contentMaxWidth
}
