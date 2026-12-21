package com.jassycliq.orbit.di

import com.jassycliq.orbit.OrbitNavHost
import com.jassycliq.orbit.core.coroutines.OrbitDispatchers
import com.jassycliq.orbit.data.auth.OAuthLauncher
import com.jassycliq.orbit.data.platform.PlatformContext
import com.jassycliq.orbit.data.settings.SettingsRepository
import com.slack.circuit.foundation.Circuit
import com.slack.circuit.runtime.presenter.Presenter
import com.slack.circuit.runtime.ui.Ui
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.createGraphFactory

/** App-lifetime graph. Platform entry points supply the context and the OAuth launcher. */
@DependencyGraph(AppScope::class, bindingContainers = [InfraModule::class])
interface AppGraph {
    val settings: SettingsRepository
    val navHost: OrbitNavHost
    val dispatchers: OrbitDispatchers

    /** One Circuit built from every feature's @CircuitInject presenter/UI factories. */
    @Provides
    @SingleIn(AppScope::class)
    fun provideCircuit(presenterFactories: Set<Presenter.Factory>, uiFactories: Set<Ui.Factory>): Circuit =
        Circuit.Builder()
            .addPresenterFactories(presenterFactories)
            .addUiFactories(uiFactories)
            .build()

    @DependencyGraph.Factory
    fun interface Factory {
        fun create(@Provides context: PlatformContext, @Provides oauthLauncher: OAuthLauncher): AppGraph
    }
}

fun createAppGraph(context: PlatformContext, oauthLauncher: OAuthLauncher): AppGraph =
    createGraphFactory<AppGraph.Factory>().create(context, oauthLauncher)
