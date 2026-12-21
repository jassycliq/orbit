package com.jassycliq.orbit.di

import com.jassycliq.orbit.data.auth.OAuthLaunchResult
import com.jassycliq.orbit.data.auth.OAuthLauncher
import com.jassycliq.orbit.data.platform.PlatformContext
import com.jassycliq.orbit.feature.post.screen.PostScreen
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
}
