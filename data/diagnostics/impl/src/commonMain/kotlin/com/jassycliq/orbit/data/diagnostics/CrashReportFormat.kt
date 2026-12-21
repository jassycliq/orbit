package com.jassycliq.orbit.data.diagnostics

/** The plain-text crash report: build, thread, then the full stack trace with its causes. */
internal object CrashReportFormat {
    // Share sheets and chat apps choke on huge texts; the top of the trace and its causes are what matter.
    const val MAX_CHARS = 60_000

    fun format(appVersion: String, threadName: String, error: Throwable): String = buildString {
        appendLine("Orbit $appVersion")
        appendLine("Thread: $threadName")
        appendLine()
        append(error.stackTraceToString())
    }.take(MAX_CHARS)
}
