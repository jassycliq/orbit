package com.jassycliq.orbit.core.model

/** Apollo's "Autoplay GIFs/Videos" choices (default Always). */
enum class AutoplayMode {
    Always,
    WifiOnly,
    Never,
    ;

    /** Whether inline media may autoplay right now; Wi-Fi Only means "on an unmetered network". */
    fun allows(onUnmeteredNetwork: Boolean): Boolean = when (this) {
        Always -> true
        WifiOnly -> onUnmeteredNetwork
        Never -> false
    }

    val label: String
        get() = when (this) {
            Always -> "Always"
            WifiOnly -> "Wi-Fi only"
            Never -> "Never"
        }
}
