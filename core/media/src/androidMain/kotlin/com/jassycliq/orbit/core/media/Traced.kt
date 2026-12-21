package com.jassycliq.orbit.core.media

import android.os.Trace

/** Runs [block] as the section [name] of a system trace, where the scroll benchmark (`:baselineprofile`) reads its cost. */
internal inline fun <T> traced(name: String, block: () -> T): T {
    Trace.beginSection(name)
    try {
        return block()
    } finally {
        Trace.endSection()
    }
}
