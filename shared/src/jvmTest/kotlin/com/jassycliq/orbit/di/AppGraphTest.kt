package com.jassycliq.orbit.di

import com.jassycliq.orbit.data.auth.OAuthLaunchResult
import com.jassycliq.orbit.data.auth.OAuthLauncher
import com.jassycliq.orbit.data.platform.PlatformContext
import com.jassycliq.orbit.feature.inbox.InboxPresenter
import com.jassycliq.orbit.feature.inbox.screen.InboxScreen
import com.jassycliq.orbit.feature.post.PostPresenter
import com.jassycliq.orbit.feature.post.screen.PostScreen
import com.slack.circuit.runtime.Navigator
import kotlin.test.Test
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** The root only declares the graph, so these check that contributed bindings actually reach it. */
class AppGraphTest {
    private val graph = createAppGraph(PlatformContext(), OAuthLauncher { OAuthLaunchResult.OpenedExternally })

    @Test
    fun appIsBuiltFromContributedBindings() {
        assertNotNull(graph.app)
    }

    @Test
    fun deepLinksComeFromTheLinkFeature() {
        assertIs<PostScreen>(graph.deepLinks.screenFor("https://www.reddit.com/r/androiddev/comments/abc123/title/"))
        assertNull(graph.deepLinks.screenFor("https://example.com/"))
    }

    // Presenters are plain @Inject classes that take Navigator/Screen in their constructor; Metro's Circuit
    // codegen passes those from Presenter.Factory.create() and injects the rest.
    @Test
    fun presentersAreBuiltFromCircuitProvidedParameters() {
        val circuit = (graph as AppGraph).circuit
        assertIs<InboxPresenter>(circuit.presenter(InboxScreen, Navigator.NoOp))
        assertIs<PostPresenter>(circuit.presenter(PostScreen("abc123"), Navigator.NoOp))
    }
}
