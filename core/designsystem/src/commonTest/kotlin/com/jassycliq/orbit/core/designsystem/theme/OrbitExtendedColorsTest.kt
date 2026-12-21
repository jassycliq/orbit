package com.jassycliq.orbit.core.designsystem.theme

import androidx.compose.ui.graphics.Color
import com.jassycliq.orbit.core.designsystem.tokens.OrbitTokens
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class OrbitExtendedColorsTest {
    private val colors = LocalOrbitExtendedColorsDefault

    @Test
    fun railsWrapAfterTheLastDepth() {
        assertEquals(colors.threadRails.first(), colors.rail(1))
        assertEquals(colors.threadRails.last(), colors.rail(7))
        assertEquals(colors.rail(1), colors.rail(8))
        assertEquals(colors.rail(1), colors.rail(0))
    }

    @Test
    fun actionFillsMapToTheirContentColor() {
        assertEquals(colors.onUpvote, colors.contentColorFor(colors.upvote))
        assertEquals(colors.onDownvote, colors.contentColorFor(colors.downvote))
        assertEquals(colors.onSave, colors.contentColorFor(colors.save))
        assertEquals(colors.onReply, colors.contentColorFor(colors.reply))
        assertEquals(colors.onCollapse, colors.contentColorFor(colors.collapse))
        assertEquals(Color.Unspecified, colors.contentColorFor(Color.Magenta))
    }

    @Test
    fun pureBlackOnlyChangesSurfaces() {
        val dark = OrbitTokens.Color.Scheme.dark
        val black = OrbitTokens.Color.Scheme.darkPureBlack
        assertEquals(Color.Black, black.surface)
        assertNotEquals(dark.surface, black.surface)
        assertEquals(dark.primary, black.primary)
        assertEquals(dark.onSurface, black.onSurface)
        assertEquals(dark.upvote, black.upvote)
        assertEquals(dark.onSurfaceRead, black.onSurfaceRead)
    }
}
