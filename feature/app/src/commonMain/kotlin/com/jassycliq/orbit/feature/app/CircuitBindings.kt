package com.jassycliq.orbit.feature.app

import com.slack.circuit.foundation.Circuit
import com.slack.circuit.runtime.presenter.Presenter
import com.slack.circuit.runtime.ui.Ui
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn

/**
 * One Circuit built from every feature's `@CircuitInject` presenter and UI factories, which Metro's Circuit
 * codegen contributes to AppScope's `Set<Presenter.Factory>` / `Set<Ui.Factory>` multibindings.
 */
@ContributesTo(AppScope::class)
@BindingContainer
object CircuitBindings {
    @Provides
    @SingleIn(AppScope::class)
    fun circuit(presenterFactories: Set<Presenter.Factory>, uiFactories: Set<Ui.Factory>): Circuit =
        Circuit.Builder()
            .addPresenterFactories(presenterFactories)
            .addUiFactories(uiFactories)
            .build()
}
