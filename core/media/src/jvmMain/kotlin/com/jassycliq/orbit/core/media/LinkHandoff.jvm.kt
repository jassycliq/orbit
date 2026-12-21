package com.jassycliq.orbit.core.media

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.UriHandler

/** Desktop has no YouTube app: links open in the browser. */
@Composable
actual fun rememberLinkHandoff(openYouTubeInApp: Boolean, fallback: UriHandler): UriHandler = fallback
