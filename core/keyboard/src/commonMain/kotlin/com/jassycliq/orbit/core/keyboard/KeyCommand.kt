package com.jassycliq.orbit.core.keyboard

/**
 * What a hardware-keyboard shortcut asks for, independent of the keys that trigger it ([KeyBindings]). Apollo's
 * iPad set: next/previous cell, go into the cell, back/forward, page up/down, scroll to top, the Jump Bar, open
 * media and search comments, plus ⌘1–5 for the tabs. Screens handle the ones that make sense for them
 * ([KeyCommandHandler]); the rest fall through to the screen's parents and the app.
 */
sealed interface KeyCommand {
    /** Move the list cursor down one row (Apollo's "next cell"). */
    data object NextItem : KeyCommand

    /** Move the list cursor up one row. */
    data object PreviousItem : KeyCommand

    /** Open the row under the cursor (a post, a comment's thread, a message). */
    data object Open : KeyCommand

    /** Open the media of the row under the cursor (or the post's media on a post page) in the viewer. */
    data object OpenMedia : KeyCommand

    /** Go back, keeping the screen as forward history like a back swipe. */
    data object Back : KeyCommand

    /** Go forward to the screen a back left behind. */
    data object Forward : KeyCommand

    data object PageDown : KeyCommand
    data object PageUp : KeyCommand
    data object ScrollToTop : KeyCommand
    data object ScrollToBottom : KeyCommand

    /** Apollo's Jump Bar: the feed switcher. */
    data object JumpBar : KeyCommand

    /** Find in Comments on a post page. */
    data object FindInComments : KeyCommand

    data object Refresh : KeyCommand

    /** The list of shortcuts. */
    data object ShowShortcuts : KeyCommand

    /** Switch to the tab at [index] (0-based, in tab bar order). */
    data class SelectTab(val index: Int) : KeyCommand
}
