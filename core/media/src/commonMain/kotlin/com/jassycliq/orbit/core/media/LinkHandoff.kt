package com.jassycliq.orbit.core.media

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.UriHandler

/**
 * Wraps [fallback] for Apollo's link settings. YouTube video links follow "Open Videos in YouTube App": with
 * [openYouTubeInApp] they go to the YouTube app (or another app that plays YouTube links). Other web links follow
 * "Open Links in": with [inAppBrowser] they open in a browser tab over Orbit (Android's Custom Tabs) and
 * [onInAppBrowser] runs first, so the app lock knows Orbit is only stepping out briefly. Everything else, and any
 * handoff that finds no app, goes to [fallback]. Provide the result as `LocalUriHandler` at the app root.
 */
@Composable
expect fun rememberLinkHandoff(
    openYouTubeInApp: Boolean,
    inAppBrowser: Boolean,
    fallback: UriHandler,
    onInAppBrowser: () -> Unit = {},
): UriHandler
