package com.jassycliq.orbit.core.mediacache

import okio.Path

/**
 * The folder media stores keep their files under: the app's cache folder on Android (which the system may also
 * clear when storage runs low), `~/.orbit/cache` on desktop. Bound per platform.
 */
class MediaCacheDirectory(val path: Path)
