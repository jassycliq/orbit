package com.jassycliq.orbit.core.navigation

/**
 * Marks a screen that opens over the screen it came from instead of replacing it (the media viewer). The
 * screen underneath stays composed while it's up, so closing is a single motion: its shared elements fly
 * straight home, from wherever a drag or a back swipe left them, onto a screen that's already there.
 * Elements of the screen underneath join through `OverlayUnderlay` in the design system.
 */
interface OverlayScreen
