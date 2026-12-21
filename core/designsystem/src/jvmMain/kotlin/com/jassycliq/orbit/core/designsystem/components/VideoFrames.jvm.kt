package com.jassycliq.orbit.core.designsystem.components

import coil3.fetch.Fetcher

// Skia has no video decoder; the desktop shell leaves posterless videos as a blank tile with a play badge.
internal actual fun videoFrameFetcher(): Fetcher.Factory<VideoFrame>? = null
