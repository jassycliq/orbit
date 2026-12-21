package com.jassycliq.orbit.core.designsystem.components

import coil3.Extras
import coil3.ImageLoader
import coil3.decode.Decoder
import coil3.getExtra
import coil3.request.ImageRequest

/**
 * Animated images (GIF, animated WebP) decode as animations only where a request asks with [animate]: the
 * viewer, and the one feed row or post header that autoplay picked. Everywhere else (thumbnails, previews,
 * rows that aren't playing) they decode as their first frame, so a feed full of GIFs doesn't animate them all.
 */
fun ImageRequest.Builder.animate(enabled: Boolean): ImageRequest.Builder = apply {
    extras[AnimateKey] = enabled
    // An animation and a still of the same URL are different results: keep them apart in the memory cache.
    if (enabled) memoryCacheKeyExtra(ANIMATE_CACHE_KEY, "1") // not-ui-text: cache key
}

/** Adds this platform's animated-image decoder to [ImageLoader] for requests that ask with [animate]. */
fun ImageLoader.Builder.animatedImages(): ImageLoader.Builder = apply {
    val decoder = animatedImageDecoder() ?: return@apply
    components { add(Decoder.Factory { result, options, loader -> if (options.getExtra(AnimateKey)) decoder.create(result, options, loader) else null }) }
}

/** The platform's animated-image decoder, or null where Orbit shows animated images as stills. */
internal expect fun animatedImageDecoder(): Decoder.Factory?

private val AnimateKey = Extras.Key(default = false)
private const val ANIMATE_CACHE_KEY = "orbit.animate" // not-ui-text: cache key
