package com.jassycliq.orbit.di

import com.jassycliq.orbit.core.navigation.DeepLinkResolver
import com.jassycliq.orbit.data.auth.OAuthLauncher
import com.jassycliq.orbit.data.platform.PlatformContext
import com.jassycliq.orbit.feature.app.OrbitApp
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.createGraphFactory

/**
 * App-lifetime graph, and the only thing in the composition root. Every binding is contributed to
 * [AppScope] by the module that owns it (`@ContributesBinding`, `@ContributesTo` binding containers,
 * `@CircuitInject` factories); the `orbit.app-root` plugin puts those modules on this module's classpath.
 * Platform entry points supply the context and the OAuth launcher, and read [app] and [deepLinks].
 */
@DependencyGraph(AppScope::class)
interface AppGraph {
    val app: OrbitApp
    val deepLinks: DeepLinkResolver

    @DependencyGraph.Factory
    fun interface Factory {
        fun create(@Provides context: PlatformContext, @Provides oauthLauncher: OAuthLauncher): AppGraph
    }
}

fun createAppGraph(context: PlatformContext, oauthLauncher: OAuthLauncher): AppGraph =
    createGraphFactory<AppGraph.Factory>().create(context, oauthLauncher)
