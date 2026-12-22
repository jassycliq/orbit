package com.jassycliq.orbit.core.model

/** How the app's layout changes when a foldable is folded or unfolded, or its window crosses the same width. */
enum class FoldAnimation {
    /** What you were looking at slides aside as the list and the tab rail slide in from the left, and back. */
    SlideOpen,

    /** The new layout fades in while it grows the last bit to full size. */
    SettleIn,

    /** The two halves swing flat from the hinge. */
    Book,

    /** The new layout is just there. */
    None,
}
