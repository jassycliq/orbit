package com.jassycliq.orbit.core.navigation

import com.slack.circuit.runtime.screen.Screen

/**
 * Picks the screen a link from another app opens as the root of its task, or null when the link belongs in
 * the browser. `:feature:link` contributes the implementation, so entry points only see this interface.
 */
fun interface DeepLinkResolver {
    fun screenFor(url: String): Screen?
}
