package com.jassycliq.orbit.data.diagnostics

import com.jassycliq.orbit.data.platform.PlatformContext
import java.io.File

internal actual fun crashLogPath(context: PlatformContext): String =
    File(System.getProperty("user.home"), ".orbit/last-crash.txt").absolutePath

internal actual fun appVersion(context: PlatformContext): String = "desktop"

internal actual fun readTextOrNull(path: String): String? = File(path).takeIf { it.isFile }?.readText()

internal actual fun writeText(path: String, text: String) {
    val file = File(path)
    file.parentFile?.mkdirs()
    file.writeText(text)
}

internal actual fun deleteFile(path: String) {
    File(path).delete()
}

internal actual fun recordUncaughtExceptions(record: (threadName: String, error: Throwable) -> Unit) {
    val previous = Thread.getDefaultUncaughtExceptionHandler()
    Thread.setDefaultUncaughtExceptionHandler { thread, error ->
        // A report that can't be written must not hide the crash itself.
        runCatching { record(thread.name, error) }.exceptionOrNull()?.let(error::addSuppressed)
        previous?.uncaughtException(thread, error)
    }
}
