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
import androidx.compose.ui.text.TextStyle
import com.jassycliq.orbit.core.designsystem.tokens.OrbitColorSchemeTokens
import com.jassycliq.orbit.core.designsystem.tokens.OrbitTokens
import com.jassycliq.orbit.core.designsystem.tokens.OrbitTypeStyleTokens

/**
 * Orbit's Material 3 Expressive theme, built from the design tokens in `design/orbit.tokens.json` (spec:
 * `design/DESIGN.md`): expressive motion springs, a rounder shape scale, and Material You dynamic color on
 * Android 12+ with the Orbit violet palette as the fallback. Orbit's own semantic colors ([OrbitColors])
 * always come from the tokens, so votes and swipe actions look the same under any wallpaper.
 *
 * @param dynamicColor use Material You colors where the platform has them.
 * @param pureBlack in dark theme, put surfaces on true black (OLED). Ignored under dynamic color.
 */
@Composable
fun OrbitTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    pureBlack: Boolean = false,
    content: @Composable () -> Unit,
) {
    val tokens = when {
        !darkTheme -> OrbitTokens.Color.Scheme.light
        pureBlack -> OrbitTokens.Color.Scheme.darkPureBlack
        else -> OrbitTokens.Color.Scheme.dark
    }
    val colorScheme = (if (dynamicColor) platformDynamicColorScheme(darkTheme) else null)
        ?: tokens.toColorScheme(darkTheme)
    CompositionLocalProvider(LocalOrbitExtendedColors provides tokens.toExtendedColors()) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = MotionScheme.expressive(),
            shapes = OrbitShapes,
            typography = OrbitTypography,
            content = content,
        )
    }
}

/** Material You colors where the platform supports them; null falls back to the Orbit palette. */
@Composable
internal expect fun platformDynamicColorScheme(darkTheme: Boolean): ColorScheme?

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

private fun TextStyle.with(tokens: OrbitTypeStyleTokens) = copy(
    fontSize = tokens.size,
    lineHeight = tokens.lineHeight,
    letterSpacing = tokens.tracking,
    fontWeight = tokens.weight,
)

/** The token type scale over Material's defaults, which keep the platform font and the emphasized styles. */
private val OrbitTypography = with(OrbitTokens.Typescale) {
    val base = Typography()
    base.copy(
        displayLarge = base.displayLarge.with(displayLarge),
        displayMedium = base.displayMedium.with(displayMedium),
        displaySmall = base.displaySmall.with(displaySmall),
        headlineLarge = base.headlineLarge.with(headlineLarge),
        headlineMedium = base.headlineMedium.with(headlineMedium),
        headlineSmall = base.headlineSmall.with(headlineSmall),
        titleLarge = base.titleLarge.with(titleLarge),
        titleMedium = base.titleMedium.with(titleMedium),
        titleSmall = base.titleSmall.with(titleSmall),
        bodyLarge = base.bodyLarge.with(bodyLarge),
        bodyMedium = base.bodyMedium.with(bodyMedium),
        bodySmall = base.bodySmall.with(bodySmall),
        labelLarge = base.labelLarge.with(labelLarge),
        labelMedium = base.labelMedium.with(labelMedium),
        labelSmall = base.labelSmall.with(labelSmall),
    )
}
