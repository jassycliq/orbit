package com.jassycliq.orbit.data.diagnostics

import kotlinx.coroutines.flow.StateFlow

/**
 * The report of the crash that ended the previous run, if any: what was running, where, and the stack trace.
 * It stays until [dismiss], so the user can share it from their phone instead of digging through logcat.
 */
interface CrashReports {
    val lastCrash: StateFlow<String?>

    /** Forgets the last crash (shared or not); the next crash starts a new report. */
    fun dismiss()
}
