package com.jassycliq.orbit.core.navigation

import com.slack.circuit.runtime.screen.Screen

/** What a detail pane can show; a [PaneListScreen] names the kinds it opens beside itself. */
enum class PaneContent { Post, Message, Settings }

/**
 * A screen that a list opens beside itself on a wide window and as a page of its own on a narrow one. When the window
 * changes between the two (folding and unfolding, resizing), the tab shell moves the open one across, so it stays open.
 */
interface PaneDetailScreen : Screen {
    val paneContent: PaneContent

    /** This screen as it is opened [inPane] (beside its list) or as a page, for screens that tell the two apart. */
    fun opened(inPane: Boolean): PaneDetailScreen = this
}

/** A list that shows its [opensBeside] details in a pane of its own on wide windows (an `OrbitListDetail`). */
interface PaneListScreen : Screen {
    val opensBeside: Set<PaneContent>
}
