package com.jassycliq.orbit.core.designsystem.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.jassycliq.orbit.core.designsystem.tokens.OrbitColorSchemeTokens
import com.jassycliq.orbit.core.designsystem.tokens.OrbitTokens
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Checks the generated colors the app actually ships against WCAG 2.x, independently of the build-time
 * token lint: text pairs need 4.5:1, non-text UI (icons, rails, outlines) 3:1.
 */
class OrbitTokenContrastTest {
    private val schemes = mapOf(
        "light" to OrbitTokens.Color.Scheme.light,
        "dark" to OrbitTokens.Color.Scheme.dark,
        "darkPureBlack" to OrbitTokens.Color.Scheme.darkPureBlack,
    )

    @Test
    fun materialTextRolesAreReadableOnTheirContainers() = forEachScheme { name, s ->
        listOf(
            "onPrimary" to (s.onPrimary to s.primary),
            "onPrimaryContainer" to (s.onPrimaryContainer to s.primaryContainer),
            "onSecondary" to (s.onSecondary to s.secondary),
            "onSecondaryContainer" to (s.onSecondaryContainer to s.secondaryContainer),
            "onTertiary" to (s.onTertiary to s.tertiary),
            "onTertiaryContainer" to (s.onTertiaryContainer to s.tertiaryContainer),
            "onError" to (s.onError to s.error),
            "onErrorContainer" to (s.onErrorContainer to s.errorContainer),
            "inverseOnSurface" to (s.inverseOnSurface to s.inverseSurface),
        ).forEach { (role, pair) -> assertContrast("$name.$role", pair.first, pair.second, TEXT) }
    }

    @Test
    fun textIsReadableOnEverySurface() = forEachScheme { name, s ->
        for ((surfaceName, surface) in s.surfaces()) {
            assertContrast("$name.onSurface on $surfaceName", s.onSurface, surface, TEXT)
            assertContrast("$name.onSurfaceVariant on $surfaceName", s.onSurfaceVariant, surface, TEXT)
            assertContrast("$name.primary on $surfaceName", s.primary, surface, NON_TEXT)
            assertContrast("$name.outline on $surfaceName", s.outline, surface, NON_TEXT)
        }
    }

    @Test
    fun voteAndActionColorsWorkAsTintAndAsFill() = forEachScheme { name, s ->
        listOf(
            Triple("upvote", s.upvote, s.onUpvote),
            Triple("downvote", s.downvote, s.onDownvote),
            Triple("save", s.save, s.onSave),
            Triple("reply", s.reply, s.onReply),
            Triple("collapse", s.collapse, s.onCollapse),
        ).forEach { (role, fill, onFill) ->
            assertContrast("$name.$role on surface", fill, s.surface, TEXT)
            assertContrast("$name.$role on surfaceContainerHigh", fill, s.surfaceContainerHigh, NON_TEXT)
            assertContrast("$name.on-$role on $role", onFill, fill, TEXT)
        }
    }

    @Test
    fun threadRailsAreVisibleOnSurface() = forEachScheme { name, s ->
        listOf(s.rail1, s.rail2, s.rail3, s.rail4, s.rail5, s.rail6, s.rail7).forEachIndexed { index, rail ->
            assertContrast("$name.rail${index + 1}", rail, s.surface, NON_TEXT)
        }
    }

    @Test
    fun readTitlesStayReadableButDimmerThanUnread() = forEachScheme { name, s ->
        assertContrast("$name.onSurfaceRead on surface", s.onSurfaceRead, s.surface, TEXT)
        assertContrast("$name.onSurfaceRead on secondaryContainer", s.onSurfaceRead, s.secondaryContainer, NON_TEXT)
        assertTrue(
            contrast(s.onSurfaceRead, s.surface) < contrast(s.onSurfaceVariant, s.surface),
            "$name: a read title should be dimmer than secondary text",
        )
    }

    private fun forEachScheme(block: (String, OrbitColorSchemeTokens) -> Unit) = schemes.forEach { (name, scheme) -> block(name, scheme) }

    private fun OrbitColorSchemeTokens.surfaces() = listOf(
        "surface" to surface,
        "background" to background,
        "surfaceDim" to surfaceDim,
        "surfaceBright" to surfaceBright,
        "surfaceContainerLowest" to surfaceContainerLowest,
        "surfaceContainerLow" to surfaceContainerLow,
        "surfaceContainer" to surfaceContainer,
        "surfaceContainerHigh" to surfaceContainerHigh,
        "surfaceContainerHighest" to surfaceContainerHighest,
    )

    private fun assertContrast(what: String, foreground: Color, background: Color, minimum: Double) {
        val ratio = contrast(foreground, background)
        assertTrue(ratio >= minimum, "$what: contrast ${(ratio * 100).toInt() / 100.0}:1 is below $minimum:1")
    }

    private fun contrast(a: Color, b: Color): Double {
        val la = a.luminance().toDouble()
        val lb = b.luminance().toDouble()
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    private companion object {
        const val TEXT = 4.5
        const val NON_TEXT = 3.0
    }
}
