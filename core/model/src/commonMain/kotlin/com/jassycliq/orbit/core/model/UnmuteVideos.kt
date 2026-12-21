package com.jassycliq.orbit.core.model

/** Apollo's General › Media "Unmute Videos When Opened" (default Remember). */
enum class UnmuteVideos {
    Never,
    Remember,
    Always,
    ;

    /** Whether a video opened in the viewer starts muted; Remember reuses the last choice made there. */
    fun startsMuted(lastViewerMuted: Boolean): Boolean = when (this) {
        Never -> true
        Remember -> lastViewerMuted
        Always -> false
    }
}
