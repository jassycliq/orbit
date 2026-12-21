package com.jassycliq.orbit.data.diagnostics

import com.jassycliq.orbit.data.platform.PlatformContext

/** The one-report crash file. Every call is blocking file I/O: the crash handler has no time for anything else. */
internal class CrashLog(private val path: String) {
    fun read(): String? = readTextOrNull(path)?.takeIf { it.isNotBlank() }

    fun write(report: String) = writeText(path, report)

    fun clear() = deleteFile(path)
}

/** Where the crash report lives: app-private storage on Android, `~/.orbit` on desktop. */
internal expect fun crashLogPath(context: PlatformContext): String

/** The installed build, for the report's header. */
internal expect fun appVersion(context: PlatformContext): String

internal expect fun readTextOrNull(path: String): String?

internal expect fun writeText(path: String, text: String)

internal expect fun deleteFile(path: String)

/**
 * Calls [record] for every uncaught exception, on the dying thread, then hands the exception to the handler that
 * was there before (Android's, which shows the crash and ends the process).
 */
internal expect fun recordUncaughtExceptions(record: (threadName: String, error: Throwable) -> Unit)
