package com.jassycliq.orbit.core.mediacache

/**
 * One on-disk store of media bytes (the image loader's disk cache, the video cache). Each contributes itself into
 * the app graph's `Set<MediaStore>` so [MediaCache] reaches all of them. Both calls block on disk: callers use the
 * IO dispatcher.
 */
interface MediaStore {
    /** Bytes on disk right now. */
    fun usedBytes(): Long

    /** Deletes everything cached. Anything playing or loading falls back to the network. */
    fun clear()
}
