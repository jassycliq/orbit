package com.jassycliq.orbit.data.update

/** Where the self-update flow stands. Only [Available], [Downloading] and [Failed] need the user. */
sealed interface UpdateState {
    /** Nothing to offer: not checked yet, up to date, dismissed, or this build can't self-update. */
    data object Idle : UpdateState

    data class Available(val update: AppUpdate) : UpdateState

    /** The APK is streaming into the installer; the system's install prompt follows. */
    data class Downloading(val update: AppUpdate) : UpdateState

    /** Download, checksum or install hand-off failed; the user can retry. */
    data class Failed(val update: AppUpdate) : UpdateState
}
