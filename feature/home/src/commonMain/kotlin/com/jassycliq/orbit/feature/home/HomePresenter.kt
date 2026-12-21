package com.jassycliq.orbit.feature.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.jassycliq.orbit.core.model.AuthState
import com.jassycliq.orbit.data.auth.AuthRepository
import com.jassycliq.orbit.data.reddit.InboxRepository
import com.jassycliq.orbit.feature.home.screen.HomeScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.foundation.onNavEvent
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

@AssistedInject
class HomePresenter(
    @Assisted private val navigator: Navigator,
    private val inbox: InboxRepository,
    private val auth: AuthRepository,
) : Presenter<HomeState> {

    @CircuitInject(HomeScreen::class, AppScope::class)
    @AssistedFactory
    fun interface Factory {
        fun create(navigator: Navigator): HomePresenter
    }

    @Composable
    override fun present(): HomeState {
        var tab by rememberSaveable { mutableStateOf(HomeTab.Posts) }
        val authState by auth.authState.collectAsState()
        val unread by inbox.unreadCount.collectAsState()

        // Keep the Inbox badge fresh while the app is open; restarts on sign-in/out.
        LaunchedEffect(authState is AuthState.SignedIn) {
            while (true) {
                try {
                    inbox.refreshUnreadCount()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // Offline or rate-limited: keep the last count and try again next tick.
                }
                if (authState !is AuthState.SignedIn) break
                delay(UNREAD_POLL)
            }
        }

        return HomeState(tab, unread) { event ->
            when (event) {
                is HomeEvent.SelectTab -> tab = event.tab
                is HomeEvent.ChildNavigation -> navigator.onNavEvent(event.event)
            }
        }
    }

    private companion object {
        val UNREAD_POLL = 2.minutes
    }
}
