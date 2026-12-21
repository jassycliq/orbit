package com.jassycliq.orbit.core.designsystem.components

/**
 * A still taken from a video file, for media that came without a poster image. Load it through [RemoteImage]. The
 * app's image loader reads it the way videos play (`VideoStillComponents` in `:core:media`); where it can't (desktop),
 * the tile stays blank.
 */
data class VideoFrame(val url: String)
