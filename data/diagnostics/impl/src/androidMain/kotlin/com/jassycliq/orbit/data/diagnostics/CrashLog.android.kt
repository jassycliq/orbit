package com.jassycliq.orbit.data.diagnostics

import com.jassycliq.orbit.data.platform.PlatformContext
import java.io.File

internal actual fun crashLogPath(context: PlatformContext): String =
    File(context.filesDir, "last-crash.txt").absolutePath

internal actual fun appVersion(context: PlatformContext): String {
    val info = context.packageManager.getPackageInfo(context.packageName, 0)
    return "${info.versionName} (${info.longVersionCode})"
}

internal actual fun readTextOrNull(path: String): String? = File(path).takeIf { it.isFile }?.readText()

internal actual fun writeText(path: String, text: String) {
    File(path).writeText(text)
}

internal actual fun deleteFile(path: String) {
    File(path).delete()
}

internal actual fun recordUncaughtExceptions(record: (threadName: String, error: Throwable) -> Unit) {
    val previous = Thread.getDefaultUncaughtExceptionHandler()
    Thread.setDefaultUncaughtExceptionHandler { thread, error ->
        // A report that can't be written must not hide the crash itself: Android's handler still runs.
        runCatching { record(thread.name, error) }.exceptionOrNull()?.let(error::addSuppressed)
        previous?.uncaughtException(thread, error)
    }
}
