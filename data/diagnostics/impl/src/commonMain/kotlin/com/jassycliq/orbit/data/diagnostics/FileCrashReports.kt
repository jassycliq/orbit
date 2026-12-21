package com.jassycliq.orbit.data.diagnostics

import com.jassycliq.orbit.core.coroutines.AppCoroutineScope
import com.jassycliq.orbit.core.coroutines.OrbitDispatchers
import com.jassycliq.orbit.data.platform.PlatformContext
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Starts recording crashes as soon as the app graph builds it (the root UI injects it at launch) and loads the
 * previous run's report, if one was written.
 */
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
internal class FileCrashReports(
    context: PlatformContext,
    private val dispatchers: OrbitDispatchers,
    @AppCoroutineScope private val scope: CoroutineScope,
) : CrashReports {
    private val log = CrashLog(crashLogPath(context))
    private val _lastCrash = MutableStateFlow<String?>(null)
    override val lastCrash: StateFlow<String?> = _lastCrash.asStateFlow()

    init {
        val version = appVersion(context)
        recordUncaughtExceptions { thread, error -> log.write(CrashReportFormat.format(version, thread, error)) }
        scope.launch(dispatchers.io) { _lastCrash.value = log.read() }
    }

    override fun dismiss() {
        _lastCrash.value = null
        scope.launch(dispatchers.io) { log.clear() }
    }
}
