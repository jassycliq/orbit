package com.jassycliq.orbit.feature.settings

import com.jassycliq.orbit.core.coroutines.AppCoroutineScope
import com.jassycliq.orbit.core.coroutines.CoroutinesBindings
import com.jassycliq.orbit.core.coroutines.OrbitDispatchers
import com.jassycliq.orbit.core.mediacache.ImageDiskCacheBinding
import com.jassycliq.orbit.core.mediacache.MediaStore
import com.jassycliq.orbit.data.applock.AppLock
import com.jassycliq.orbit.data.settings.testing.InMemorySettingsRepository
import com.jassycliq.orbit.data.source.testing.InMemoryContentRepository
import com.jassycliq.orbit.data.update.AppUpdater
import com.slack.circuit.runtime.CircuitContext
import com.slack.circuit.runtime.presenter.Presenter
import com.slack.circuit.runtime.screen.Screen
import com.slack.circuit.test.FakeNavigator
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Binds
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.IntoSet
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.createGraphFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope

/**
 * Builds Settings' presenters from what's contributed to [AppScope], over the in-memory `:data:*:testing`
 * stand-ins. The media cache measures and clears [mediaStore] instead of the image cache on disk.
 */
// Settings' UI factories also contribute to AppScope; a presenter test doesn't read them.
@Suppress("SUSPICIOUS_UNUSED_MULTIBINDING")
@DependencyGraph(AppScope::class, excludes = [CoroutinesBindings::class, ImageDiskCacheBinding::class])
internal interface SettingsTestGraph {
    val presenters: Set<Presenter.Factory>
    val content: InMemoryContentRepository
    val settings: InMemorySettingsRepository
    val appLock: FakeAppLock
    val updater: FakeUpdater
    val mediaStore: FakeMediaStore

    @Binds val FakeAppLock.bindAppLock: AppLock

    @Binds val FakeUpdater.bindUpdater: AppUpdater

    @Binds
    @IntoSet
    val FakeMediaStore.bindMediaStore: MediaStore

    @DependencyGraph.Factory
    fun interface Factory {
        fun create(@Provides dispatchers: OrbitDispatchers, @Provides @AppCoroutineScope appScope: CoroutineScope): SettingsTestGraph
    }
}

internal fun TestScope.settingsGraph(): SettingsTestGraph =
    createGraphFactory<SettingsTestGraph.Factory>().create(OrbitDispatchers.single(StandardTestDispatcher(testScheduler)), backgroundScope)

internal fun SettingsTestGraph.presenter(screen: Screen, navigator: FakeNavigator): Presenter<*> =
    presenters.firstNotNullOf { it.create(screen, navigator, CircuitContext.EMPTY) }
