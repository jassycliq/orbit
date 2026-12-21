package com.jassycliq.orbit.core.navigation

/**
 * Marks a screen that covers the whole window, tab bar included (the media viewer, the composer). Opened
 * from a tab, it goes to the app's root stack instead of the tab's own stack; one that still lands on a
 * tab stack (an answering navigator pushes there) hides the tab bar while it's on top.
 */
interface FullWindowScreen
