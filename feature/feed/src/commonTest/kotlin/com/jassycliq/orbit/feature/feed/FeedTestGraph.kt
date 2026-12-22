package com.jassycliq.orbit.feature.feed

import com.jassycliq.orbit.core.coroutines.CoroutinesBindings
import com.jassycliq.orbit.core.coroutines.OrbitDispatchers
import com.jassycliq.orbit.core.media.MediaSaver
import com.jassycliq.orbit.core.model.Accounts
import com.jassycliq.orbit.core.model.AuthState
import com.jassycliq.orbit.core.model.HostedMedia
import com.jassycliq.orbit.core.model.SaveRequest
import com.jassycliq.orbit.data.auth.AuthRepository
import com.jassycliq.orbit.data.auth.AuthorizationRequest
import com.jassycliq.orbit.data.media.MediaResolver
import com.jassycliq.orbit.data.media.ResolvedMedia
import com.jassycliq.orbit.data.settings.testing.InMemoryCommunityPrefsRepository
import com.jassycliq.orbit.data.settings.testing.InMemoryReadHistoryRepository
import com.jassycliq.orbit.data.settings.testing.InMemorySettingsRepository
import com.jassycliq.orbit.data.source.testing.InMemoryContentCache
import com.jassycliq.orbit.data.source.testing.InMemoryContentRepository
import com.jassycliq.orbit.feature.feed.screen.FeedScreen
import com.slack.circuit.runtime.CircuitContext
import com.slack.circuit.runtime.presenter.Presenter
import com.slack.circuit.test.FakeNavigator
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Binds
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Builds the feed's presenter the way the app does, from what's contributed to [AppScope]. The app's data
 * implementations aren't on this module's classpath, so the in-memory ones from the `:data:*:testing` modules and
 * the stand-ins below take their place, one instance each per graph. A new presenter dependency needs a stand-in here
 * only if none is contributed yet. The app's dispatchers are left out for the test's own.
 */
// The feed's UI factory and the media cache also contribute to AppScope; a presenter test reads neither.
@Suppress("SUSPICIOUS_UNUSED_MULTIBINDING")
@DependencyGraph(AppScope::class, excludes = [CoroutinesBindings::class])
internal interface FeedTestGraph {
    val presenters: Set<Presenter.Factory>
    val content: InMemoryContentRepository
    val cache: InMemoryContentCache
    val settings: InMemorySettingsRepository
    val communityPrefs: InMemoryCommunityPrefsRepository
    val readHistory: InMemoryReadHistoryRepository
    val auth: FakeAuth

    @Binds val FakeAuth.bindAuth: AuthRepository

    @DependencyGraph.Factory
    fun interface Factory {
        fun create(@Provides dispatchers: OrbitDispatchers): FeedTestGraph
    }
}

@Suppress("UNCHECKED_CAST")
internal fun FeedTestGraph.presenter(screen: FeedScreen = FeedScreen(null), navigator: FakeNavigator = FakeNavigator(screen)): Presenter<FeedState> =
    presenters.firstNotNullOf { it.create(screen, navigator, CircuitContext.EMPTY) } as Presenter<FeedState>

@Inject
@SingleIn(AppScope::class)
internal class FakeAuth : AuthRepository {
    override val authState = MutableStateFlow<AuthState>(AuthState.SignedOut)
    override val accounts = MutableStateFlow(Accounts())
    override suspend fun beginAuthorization(): AuthorizationRequest = unused()
    override suspend fun completeAuthorization(request: AuthorizationRequest, redirectUrl: String): Result<AuthState.SignedIn> = unused()
    override suspend fun switchAccount(username: String) = unused()
    override suspend fun removeAccount(username: String) = unused()
    override suspend fun moveAccount(from: Int, to: Int) = unused()
    override suspend fun signOut() = unused()
}

@ContributesBinding(AppScope::class)
internal object NoMediaLookups : MediaResolver {
    override suspend fun resolve(media: HostedMedia): List<ResolvedMedia> = unused()
}

/** Wins over the platform saver `:core:media` contributes, so a test never writes to the disk. */
@ContributesBinding(AppScope::class, priority = 1)
internal object NoMediaSaver : MediaSaver {
    override suspend fun save(request: SaveRequest) = unused()
}

internal fun unused(): Nothing = error("Not used by the feed tests")
