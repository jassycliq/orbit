package com.jassycliq.orbit.feature.settings

import androidx.compose.runtime.Composable

/**
 * Whether the system opens Reddit links in Orbit: [enabledHosts] of the [totalHosts] link domains Orbit
 * declares are switched on, and [openSettings] jumps to the page where the user changes that.
 */
class LinkHandling(val enabledHosts: Int, val totalHosts: Int, val openSettings: () -> Unit)

/** The current [LinkHandling], refreshed whenever the app resumes; null where the platform has no such setting. */
@Composable
expect fun rememberLinkHandling(): LinkHandling?
