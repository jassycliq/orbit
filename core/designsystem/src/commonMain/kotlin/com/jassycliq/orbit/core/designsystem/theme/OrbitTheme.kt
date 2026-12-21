package com.jassycliq.orbit.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextMotion
import com.jassycliq.orbit.core.designsystem.tokens.OrbitColorSchemeTokens
import com.jassycliq.orbit.core.designsystem.tokens.OrbitTokens
import com.jassycliq.orbit.core.designsystem.tokens.OrbitTypeStyleTokens
import com.jassycliq.orbit.core.model.CommentsTheme

/**
 * Orbit's Material 3 Expressive theme, built from the design tokens in `design/orbit.tokens.json` (spec:
 * `design/DESIGN.md`): expressive motion springs, a rounder shape scale, and Material You dynamic color on
 * Android 12+ with the Orbit violet palette as the fallback. Orbit's own semantic colors ([OrbitColors])
 * always come from the tokens, so votes and swipe actions look the same under any wallpaper. The system bar
 * icons follow this theme's background ([SystemBarIcons]).
 *
 * @param dynamicColor use Material You colors where the platform has them.
 * @param pureBlack in dark theme, put surfaces on true black (OLED), under dynamic color too.
 * @param commentsTheme which set of comment depth rails [OrbitColors.rail] returns.
 */
@Composable
fun OrbitTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    pureBlack: Boolean = false,
    commentsTheme: CommentsTheme = CommentsTheme.Spectrum,
    content: @Composable () -> Unit,
) {
    val tokens = when {
        !darkTheme -> OrbitTokens.Color.Scheme.light
        pureBlack -> OrbitTokens.Color.Scheme.darkPureBlack
        else -> OrbitTokens.Color.Scheme.dark
    }
    val dynamicScheme = if (dynamicColor) platformDynamicColorScheme(darkTheme) else null
    val colorScheme = when {
        dynamicScheme == null -> remember(tokens, darkTheme) { tokens.toColorScheme(darkTheme) }
        darkTheme && pureBlack -> remember(dynamicScheme, tokens) { dynamicScheme.withSurfacesFrom(tokens) }
        else -> dynamicScheme
    }
    // Status and navigation bar icons follow this theme's background, not the system's dark mode.
    SystemBarIcons(onDarkBackground = colorScheme.background.luminance() < 0.5f)
    val extendedColors = remember(tokens, commentsTheme) { tokens.toExtendedColors(commentsTheme) }
    CompositionLocalProvider(LocalOrbitExtendedColors provides extendedColors) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = MotionScheme.expressive(),
            shapes = OrbitShapes,
            typography = OrbitTypography,
            content = content,
        )
    }
}

/** Whether this platform has Material You colors (Android 12+), so Settings only offers the switch there. */
expect val isDynamicColorAvailable: Boolean

/** Material You colors where the platform supports them; null falls back to the Orbit palette. */
@Composable
internal expect fun platformDynamicColorScheme(darkTheme: Boolean): ColorScheme?

/** Pure black over wallpaper colors: the background and surface roles come from the pure-black tokens. */
private fun ColorScheme.withSurfacesFrom(tokens: OrbitColorSchemeTokens): ColorScheme = copy(
    background = tokens.background,
    surface = tokens.surface,
    surfaceDim = tokens.surfaceDim,
    surfaceContainerLowest = tokens.surfaceContainerLowest,
    surfaceContainerLow = tokens.surfaceContainerLow,
    surfaceContainer = tokens.surfaceContainer,
)

private fun OrbitColorSchemeTokens.toColorScheme(dark: Boolean): ColorScheme {
    val base = if (dark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        inversePrimary = inversePrimary,
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = tertiary,
        onTertiary = onTertiary,
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = onTertiaryContainer,
        background = background,
        onBackground = onBackground,
        surface = surface,
        onSurface = onSurface,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = onSurfaceVariant,
        surfaceTint = surfaceTint,
        inverseSurface = inverseSurface,
        inverseOnSurface = inverseOnSurface,
        error = error,
        onError = onError,
        errorContainer = errorContainer,
        onErrorContainer = onErrorContainer,
        outline = outline,
        outlineVariant = outlineVariant,
        scrim = scrim,
        surfaceBright = surfaceBright,
        surfaceDim = surfaceDim,
        surfaceContainer = surfaceContainer,
        surfaceContainerHigh = surfaceContainerHigh,
        surfaceContainerHighest = surfaceContainerHighest,
        surfaceContainerLow = surfaceContainerLow,
        surfaceContainerLowest = surfaceContainerLowest,
        primaryFixed = primaryFixed,
        primaryFixedDim = primaryFixedDim,
        onPrimaryFixed = onPrimaryFixed,
        onPrimaryFixedVariant = onPrimaryFixedVariant,
        secondaryFixed = secondaryFixed,
        secondaryFixedDim = secondaryFixedDim,
        onSecondaryFixed = onSecondaryFixed,
        onSecondaryFixedVariant = onSecondaryFixedVariant,
        tertiaryFixed = tertiaryFixed,
        tertiaryFixedDim = tertiaryFixedDim,
        onTertiaryFixed = onTertiaryFixed,
        onTertiaryFixedVariant = onTertiaryFixedVariant,
    )
}

private val OrbitShapes = with(OrbitTokens.Shape.Corner) {
    Shapes(
        extraSmall = RoundedCornerShape(extraSmall),
        small = RoundedCornerShape(small),
        medium = RoundedCornerShape(medium),
        large = RoundedCornerShape(large),
        extraLarge = RoundedCornerShape(extraLarge),
    )
}

private fun TextStyle.scaledTo(tokens: OrbitTypeStyleTokens) = copy(
    fontSize = tokens.size,
    lineHeight = tokens.lineHeight,
    letterSpacing = tokens.tracking,
    fontWeight = tokens.weight,
).animated()

/**
 * Every style lays text out for motion: glyphs keep sub-pixel positions and linear metrics, so text that a
 * shared element scales, a collapsing bar shrinks or predictive back moves glides instead of snapping to the
 * pixel grid frame by frame (Compose's default, [TextMotion.Static], is tuned for text that never moves).
 */
private fun TextStyle.animated() = copy(textMotion = TextMotion.Animated)

/** The token type scale over Material's defaults, which keep the platform font and the emphasized styles (made animated too). */
private val OrbitTypography = with(OrbitTokens.Typescale) {
    val base = Typography()
    base.copy(
        displayLarge = base.displayLarge.scaledTo(displayLarge),
        displayMedium = base.displayMedium.scaledTo(displayMedium),
        displaySmall = base.displaySmall.scaledTo(displaySmall),
        headlineLarge = base.headlineLarge.scaledTo(headlineLarge),
        headlineMedium = base.headlineMedium.scaledTo(headlineMedium),
        headlineSmall = base.headlineSmall.scaledTo(headlineSmall),
        titleLarge = base.titleLarge.scaledTo(titleLarge),
        titleMedium = base.titleMedium.scaledTo(titleMedium),
        titleSmall = base.titleSmall.scaledTo(titleSmall),
        bodyLarge = base.bodyLarge.scaledTo(bodyLarge),
        bodyMedium = base.bodyMedium.scaledTo(bodyMedium),
        bodySmall = base.bodySmall.scaledTo(bodySmall),
        labelLarge = base.labelLarge.scaledTo(labelLarge),
        labelMedium = base.labelMedium.scaledTo(labelMedium),
        labelSmall = base.labelSmall.scaledTo(labelSmall),
        displayLargeEmphasized = base.displayLargeEmphasized.animated(),
        displayMediumEmphasized = base.displayMediumEmphasized.animated(),
        displaySmallEmphasized = base.displaySmallEmphasized.animated(),
        headlineLargeEmphasized = base.headlineLargeEmphasized.animated(),
        headlineMediumEmphasized = base.headlineMediumEmphasized.animated(),
        headlineSmallEmphasized = base.headlineSmallEmphasized.animated(),
        titleLargeEmphasized = base.titleLargeEmphasized.animated(),
        titleMediumEmphasized = base.titleMediumEmphasized.animated(),
        titleSmallEmphasized = base.titleSmallEmphasized.animated(),
        bodyLargeEmphasized = base.bodyLargeEmphasized.animated(),
        bodyMediumEmphasized = base.bodyMediumEmphasized.animated(),
        bodySmallEmphasized = base.bodySmallEmphasized.animated(),
        labelLargeEmphasized = base.labelLargeEmphasized.animated(),
        labelMediumEmphasized = base.labelMediumEmphasized.animated(),
        labelSmallEmphasized = base.labelSmallEmphasized.animated(),
    )
}
