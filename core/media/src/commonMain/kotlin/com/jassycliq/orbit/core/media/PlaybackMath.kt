package com.jassycliq.orbit.core.media

/** "m:ss", or "h:mm:ss" past an hour. */
fun formatPlaybackTime(ms: Long): String {
    val totalSeconds = (ms.coerceAtLeast(0L) / 1000)
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    val ss = seconds.toString().padStart(2, '0')
    return if (hours > 0) "$hours:${minutes.toString().padStart(2, '0')}:$ss" else "$minutes:$ss"
}

/**
 * Press-drag scrubbing: a drag across the full [widthPx] spans the whole video, starting from where the
 * drag began. Clamped to the video.
 */
fun scrubTarget(startMs: Long, dragPx: Float, widthPx: Float, durationMs: Long): Long {
    if (durationMs <= 0L || widthPx <= 0f) return startMs.coerceAtLeast(0L)
    val delta = (dragPx / widthPx * durationMs).toLong()
    return (startMs + delta).coerceIn(0L, durationMs)
}

/** Apollo's playback speeds (Normal = 1×), with Apollo-Reborn's 0.75× and 1.25×. */
val PlaybackSpeeds: List<Float> = listOf(0.25f, 0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)

/** Holding the right third of a fullscreen video plays it at this speed until you let go. */
const val HOLD_SPEED: Float = 2f

/** Whether a press at [x] on a [width]-wide video is in the right third, where holding speeds it up. */
fun isFastHoldZone(x: Float, width: Float): Boolean = width > 0f && x >= width * 2f / 3f

/** Which way a double tap on a side of a fullscreen video skips. */
enum class SkipDirection(val sign: Int) { Back(-1), Forward(1) }

/** How far each tap skips. */
const val SKIP_SECONDS: Int = 10

/** Where a double tap at [x] on a [width]-wide video skips: back on the left third, forward on the right, nowhere between. */
fun skipDirection(x: Float, width: Float): SkipDirection? = when {
    width <= 0f -> null
    x < width / 3f -> SkipDirection.Back
    x >= width * 2f / 3f -> SkipDirection.Forward
    else -> null
}

/** One skip from [positionMs], clamped to the video. */
fun skipTarget(positionMs: Long, direction: SkipDirection, durationMs: Long): Long =
    (positionMs + direction.sign * SKIP_SECONDS * 1_000L).coerceIn(0L, durationMs.coerceAtLeast(0L))

/** "0.25×", "2×"; the UI shows its own "Normal" label for 1×. */
fun speedLabel(speed: Float): String = "${speed.toString().removeSuffix(".0")}×"

/** The host for "<host> error :(" cards: `https://v.redd.it/abc/x.m3u8` -> `v.redd.it`. */
fun hostOf(url: String): String = url.substringAfter("://").substringBefore('/').substringBefore('?').removePrefix("www.")
