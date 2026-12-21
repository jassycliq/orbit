package com.jassycliq.orbit.data.update

import kotlinx.coroutines.flow.StateFlow

/**
 * Self-updates for builds published by CI (GitHub Releases on main). Every call returns right away; the work
 * runs on the app scope and shows up in [state]. Desktop and debug builds stay [UpdateState.Idle].
 */
interface AppUpdater {
    val state: StateFlow<UpdateState>

    /** Looks for a newer published build. A failed check (offline, rate-limited) leaves the state [UpdateState.Idle]. */
    fun check()

    /** Downloads the offered build and hands it to the system installer. */
    fun install()

    /** Hides the offer until the next check finds a newer build than this one. */
    fun dismiss()
}
