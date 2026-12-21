package com.jassycliq.orbit.core.model

/**
 * Apollo's separate "Comments Theme": which set of seven depth rails the comment threads use, apart from
 * the app's light/dark theme. Display names live with the settings screen.
 */
enum class CommentsTheme {
    /** Warm to cool around the color wheel: neighboring depths differ the most. */
    Spectrum,

    /** Greens through blues to violet: a calmer gradient for long threads. */
    Ocean,
}
