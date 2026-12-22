package com.jassycliq.orbit.feature.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import com.jassycliq.orbit.core.navigation.AccountFreeScreen
import com.jassycliq.orbit.data.source.ActiveAccountSession
import com.slack.circuit.foundation.LocalRecordLifecycle
import com.slack.circuit.runtime.CircuitContext
import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import com.slack.circuit.runtime.screen.Screen

/**
 * Runs [delegate] once per account: when the user switches, everything it remembered, retained and had running goes
 * with the account it was for, and it starts again for the new one. So a screen can't keep showing (or act on) what
 * another account loaded, without its presenter knowing about accounts. [AccountFreeScreen]s aren't wrapped.
 */
class PerAccountPresenter<S : CircuitUiState>(
    val delegate: Presenter<S>,
    private val session: ActiveAccountSession,
) : Presenter<S> {
    @Composable
    override fun present(): S {
        val current by session.current.collectAsState()
        // Not snapshot state: it only changes along with what's read here, so writing it needs no second pass.
        val shown = remember { ShownAccount(current?.key) }
        // A screen on its way out (closed by the switch) stays as it was while it animates away.
        if (LocalRecordLifecycle.current.isActive) shown.key = current?.key
        return key(shown.key, block = { delegate.present() })
    }

    private class ShownAccount(var key: String?)
}

/** Wraps what [delegate] creates in [PerAccountPresenter], for screens that belong to an account. */
internal class PerAccountPresenterFactory(
    private val delegate: Presenter.Factory,
    private val session: ActiveAccountSession,
) : Presenter.Factory {
    override fun create(screen: Screen, navigator: Navigator, context: CircuitContext): Presenter<*>? {
        val presenter = delegate.create(screen, navigator, context) ?: return null
        return if (screen is AccountFreeScreen) presenter else PerAccountPresenter(presenter, session)
    }
}
