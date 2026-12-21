package com.jassycliq.orbit.data.diagnostics

import kotlin.test.Test
import kotlin.test.assertTrue

class CrashReportFormatTest {
    @Test
    fun theReportNamesTheBuildTheThreadAndEveryCause() {
        val error = IllegalStateException("outer", IllegalArgumentException("root cause"))
        val report = CrashReportFormat.format("0.1.3 (13)", "main", error)
        assertTrue(report.startsWith("Orbit 0.1.3 (13)\nThread: main\n"))
        assertTrue("IllegalStateException: outer" in report)
        assertTrue("Caused by: java.lang.IllegalArgumentException: root cause" in report)
    }

    @Test
    fun hugeTracesAreCappedForTheShareSheet() {
        val error = RuntimeException("x".repeat(CrashReportFormat.MAX_CHARS * 2))
        assertTrue(CrashReportFormat.format("1", "main", error).length <= CrashReportFormat.MAX_CHARS)
    }
}
