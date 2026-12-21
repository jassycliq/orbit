package com.jassycliq.orbit.di

import androidx.tracing.Tracer
import com.jassycliq.orbit.core.navigation.DeepLinkResolver
import com.jassycliq.orbit.data.auth.OAuthLauncher
import com.jassycliq.orbit.data.platform.PlatformContext
import com.jassycliq.orbit.feature.app.OrbitApp
import com.slack.circuit.foundation.Circuit
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.createGraphFactory

/**
 * App-lifetime graph, and the only thing in the composition root. Every binding is contributed to
 * [AppScope] by the module that owns it (`@ContributesBinding`, `@ContributesTo` binding containers,
 * `@CircuitInject` factories); the `orbit.app-root` plugin puts those modules on this module's classpath.
 * Platform entry points supply the context and the OAuth launcher, and see it only as [OrbitRoot].
 *
 * The [Tracer] is for Metro's runtime tracing, which profiling builds turn on (`-Porbit.metroTracing=true`).
 */
@DependencyGraph(AppScope::class)
interface AppGraph : OrbitRoot {
    /** The app's [Circuit], exposed so AppGraphTest can check that generated presenter/UI factories resolve. */
    val circuit: Circuit

    @DependencyGraph.Factory
    fun interface Factory {
        fun create(
            @Provides context: PlatformContext,
            @Provides oauthLauncher: OAuthLauncher,
            @Provides tracer: Tracer,
        ): AppGraph
    }
}

/**
 * What the platform entry points read from the graph. They get this rather than [AppGraph] because Metro
 * adds contributed interfaces (graph extension factories, say) to AppGraph's supertypes, and those live in
 * modules the app shells don't depend on.
 */
interface OrbitRoot {
    val app: OrbitApp
    val deepLinks: DeepLinkResolver
}

/** [Tracer.global] is a no-op unless a trace driver registered itself first (profiling builds on Android). */
fun createAppGraph(context: PlatformContext, oauthLauncher: OAuthLauncher): OrbitRoot =
    createGraphFactory<AppGraph.Factory>().create(context, oauthLauncher, Tracer.global)
