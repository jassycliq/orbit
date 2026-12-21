package com.jassycliq.orbit.core.media

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.UriHandler

/**
 * Wraps [fallback] so YouTube video links follow Apollo's "Open Videos in YouTube App": with
 * [openYouTubeInApp] they go to the YouTube app (or another app that plays YouTube links), otherwise to the
 * browser even when the YouTube app claims the link. Every other link, and any handoff that finds no app,
 * goes to [fallback]. Provide the result as `LocalUriHandler` at the app root.
 */
@Composable
expect fun rememberLinkHandoff(openYouTubeInApp: Boolean, fallback: UriHandler): UriHandler
