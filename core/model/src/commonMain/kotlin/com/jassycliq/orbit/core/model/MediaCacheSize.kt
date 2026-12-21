package com.jassycliq.orbit.core.model

/**
 * How much disk the media cache (pictures, GIFs and videos from every feed, post and the viewer) may use. Once it's
 * full the least recently used files go first. Default 1 GB.
 */
enum class MediaCacheSize(val bytes: Long) {
    MB256(256 * MEGABYTE),
    MB512(512 * MEGABYTE),
    GB1(GIGABYTE),
    GB2(2 * GIGABYTE),
    GB4(4 * GIGABYTE),
    GB8(8 * GIGABYTE),
    ;

    /** This budget split between the stores that hold media. */
    val limits: MediaCacheLimits get() = MediaCacheLimits.of(bytes)

    companion object {
        val Default: MediaCacheSize = GB1
    }
}

/**
 * One media cache budget split between the image loader's disk cache and the video cache. They are separate
 * stores that can't evict each other's files, so each gets a fixed share: a quarter for pictures and GIFs (small
 * files, many of them), the rest for video, which is most of what fills a cache.
 */
data class MediaCacheLimits(val imageBytes: Long, val videoBytes: Long) {
    val totalBytes: Long get() = imageBytes + videoBytes

    companion object {
        fun of(totalBytes: Long): MediaCacheLimits {
            val images = totalBytes / IMAGE_SHARE_DIVISOR
            return MediaCacheLimits(imageBytes = images, videoBytes = totalBytes - images)
        }

        private const val IMAGE_SHARE_DIVISOR = 4
    }
}

/**
 * A byte count rounded for people: whole megabytes below 1 GB (a non-zero amount never shows as 0), else
 * gigabytes with one decimal when it isn't whole. [amount] is the number to show and [unit] says which unit.
 */
data class ByteSize(val amount: String, val unit: Unit) {
    enum class Unit { MB, GB }

    companion object {
        fun of(bytes: Long): ByteSize {
            if (bytes < GIGABYTE) {
                val mb = (bytes + MEGABYTE / 2) / MEGABYTE
                return ByteSize((if (bytes > 0) maxOf(mb, 1) else 0).toString(), Unit.MB)
            }
            val tenths = (bytes * 10 + GIGABYTE / 2) / GIGABYTE
            val text = if (tenths % 10 == 0L) "${tenths / 10}" else "${tenths / 10}.${tenths % 10}"
            return ByteSize(text, Unit.GB)
        }
    }
}

private const val MEGABYTE = 1024L * 1024L
private const val GIGABYTE = 1024L * MEGABYTE
