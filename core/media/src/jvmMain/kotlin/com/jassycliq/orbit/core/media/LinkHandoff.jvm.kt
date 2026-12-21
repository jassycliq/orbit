package com.jassycliq.orbit.core.media

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.UriHandler

/** Desktop has no YouTube app or in-app browser: links open in the browser. */
@Composable
actual fun rememberLinkHandoff(
    openYouTubeInApp: Boolean,
    inAppBrowser: Boolean,
    fallback: UriHandler,
    onInAppBrowser: () -> Unit,
): UriHandler = fallback
