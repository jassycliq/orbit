package com.jassycliq.orbit.data.source.active

import com.jassycliq.orbit.core.coroutines.AppCoroutineScope
import com.jassycliq.orbit.core.model.SourceKind
import com.jassycliq.orbit.data.settings.SettingsRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Which source the user picked in Settings › API keys, for the routing repositories in this package. */
@Inject
@SingleIn(AppScope::class)
internal class ActiveSource(private val settings: SettingsRepository, @AppCoroutineScope private val appScope: CoroutineScope) {

    val kind: Flow<SourceKind> = settings.credentials.map { it.source }.distinctUntilChanged()

    suspend fun current(): SourceKind = kind.first()

    /** [select]'s flow on the active source's implementation, following switches, as a hot StateFlow. */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun <R, T> follow(sources: Map<SourceKind, R>, initial: T, select: (R) -> StateFlow<T>): StateFlow<T> =
        kind.flatMapLatest { select(sources.pick(it)) }.stateIn(appScope, SharingStarted.Eagerly, initial)
}

/** The implementation for [kind]; a source picked without one in the graph is a wiring bug. */
internal fun <R> Map<SourceKind, R>.pick(kind: SourceKind): R =
    get(kind) ?: error("No implementation for $kind: add its :data module to the app")
