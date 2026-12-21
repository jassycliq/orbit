package com.jassycliq.orbit.data.update

import kotlinx.coroutines.flow.StateFlow

/**
 * Self-updates for builds published by CI (GitHub Releases on main). Nothing polls: the app looks once per
 * launch ([checkOnLaunch]) and again only when the user asks ([checkNow]). An offer shows up in [state].
 * Desktop and debug builds stay [UpdateState.Idle].
 */
interface AppUpdater {
    val state: StateFlow<UpdateState>

    /** This build's version name, or null when it can't self-update (desktop, debug builds), so update UI hides. */
    val installedVersion: String?

    /**
     * The automatic check: returns right away and runs at most once per app process, however many windows open.
     * A failed check (offline, rate-limited) stays quiet, and a build the user put off with [dismiss] isn't offered again.
     */
    fun checkOnLaunch()

    /** A check the user asked for: offers a newer build through [state] even if they put it off before. */
    suspend fun checkNow(): UpdateCheck

    /** Downloads the offered build and hands it to the system installer. */
    fun install()

    /** "Later": hides the offer, across restarts, until a check finds a newer build than this one. */
    fun dismiss()
}
