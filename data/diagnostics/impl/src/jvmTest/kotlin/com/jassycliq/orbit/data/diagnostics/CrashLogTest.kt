package com.jassycliq.orbit.data.diagnostics

import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.concurrent.thread

class CrashLogTest {
    private val log = CrashLog(Files.createTempDirectory("crash").resolve("last-crash.txt").toString())

    @Test
    fun aWrittenReportIsReadBackUntilCleared() {
        assertNull(log.read())
        log.write("boom")
        assertEquals("boom", log.read())
        log.clear()
        assertNull(log.read())
    }

    @Test
    fun anUncaughtExceptionIsRecordedThenPassedToThePreviousHandler() {
        val original = Thread.getDefaultUncaughtExceptionHandler()
        var passedOn: Throwable? = null
        Thread.setDefaultUncaughtExceptionHandler { _, error -> passedOn = error }
        try {
            var recorded: Pair<String, Throwable>? = null
            recordUncaughtExceptions { name, error -> recorded = name to error }
            val boom = IllegalStateException("boom")
            thread(name = "feed-worker") { throw boom }.join()
            assertEquals("feed-worker", recorded?.first)
            assertSame(boom, recorded?.second)
            assertSame(boom, passedOn)
        } finally {
            Thread.setDefaultUncaughtExceptionHandler(original)
        }
    }
}
