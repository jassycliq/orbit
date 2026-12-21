package com.jassycliq.orbit.feature.media

import com.jassycliq.orbit.core.coroutines.CoroutinesBindings
import com.jassycliq.orbit.core.coroutines.OrbitDispatchers
import com.jassycliq.orbit.core.media.MediaSaver
import com.jassycliq.orbit.core.model.SaveRequest
import com.jassycliq.orbit.data.media.MediaResolver
import com.jassycliq.orbit.data.settings.testing.InMemorySettingsRepository
import com.jassycliq.orbit.data.source.testing.InMemoryContentRepository
import com.jassycliq.orbit.feature.media.screen.MediaViewerScreen
import com.slack.circuit.runtime.CircuitContext
import com.slack.circuit.runtime.presenter.Presenter
import com.slack.circuit.test.FakeNavigator
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides

/** Builds the viewer's presenter from what's contributed to [AppScope], over the in-memory `:data:*:testing` stand-ins. */
// The viewer's UI factory and the media cache also contribute to AppScope; a presenter test reads neither.
@Suppress("SUSPICIOUS_UNUSED_MULTIBINDING")
@DependencyGraph(AppScope::class, excludes = [CoroutinesBindings::class])
internal interface MediaViewerTestGraph {
    val presenters: Set<Presenter.Factory>
    val content: InMemoryContentRepository
    val settings: InMemorySettingsRepository

    @DependencyGraph.Factory
    fun interface Factory {
        fun create(@Provides resolver: MediaResolver, @Provides dispatchers: OrbitDispatchers): MediaViewerTestGraph
    }
}

@Suppress("UNCHECKED_CAST")
internal fun MediaViewerTestGraph.presenter(screen: MediaViewerScreen, navigator: FakeNavigator = FakeNavigator(screen)): Presenter<MediaViewerState> =
    presenters.firstNotNullOf { it.create(screen, navigator, CircuitContext.EMPTY) } as Presenter<MediaViewerState>

/** Wins over the platform saver `:core:media` contributes, so a test never writes to the disk. */
@ContributesBinding(AppScope::class, priority = 1)
internal object NoMediaSaver : MediaSaver {
    override suspend fun save(request: SaveRequest) = error("Not used by the viewer tests")
}
