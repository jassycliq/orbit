package com.jassycliq.orbit.feature.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.jassycliq.orbit.data.auth.AuthRepository
import com.jassycliq.orbit.data.source.InboxRepository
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
import kotlinx.coroutines.launch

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
        val scope = rememberCoroutineScope()
        val accounts by auth.accounts.collectAsState()
        var tab by rememberSaveable { mutableStateOf(HomeTab.Posts) }
        var showSwitcher by remember { mutableStateOf(false) }
        val unread by inbox.unreadCount.collectAsState()

        // Keep the Inbox badge fresh while the app is open; restarts on sign-in/out and account switches.
        LaunchedEffect(accounts.active) {
            while (true) {
                try {
                    inbox.refreshUnreadCount()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // Offline or rate-limited: keep the last count and try again next tick.
                }
                if (accounts.active == null) break
                delay(UNREAD_POLL)
            }
        }

        return HomeState(tab, accounts.active, accounts, showSwitcher, unread) { event ->
            when (event) {
                is HomeEvent.SelectTab -> tab = event.tab
                is HomeEvent.ChildNavigation -> navigator.onNavEvent(event.event)
                HomeEvent.TabRootBack -> if (tab != HomeTab.Posts) tab = HomeTab.Posts else navigator.pop()
                HomeEvent.OpenAccountSwitcher -> {
                    // Signed out there's nothing to switch: the tab's own sign-in splash is the way in.
                    if (accounts.isEmpty) tab = HomeTab.Account else showSwitcher = true
                }
                HomeEvent.DismissAccountSwitcher -> showSwitcher = false
                is HomeEvent.SwitchAccount -> {
                    showSwitcher = false
                    scope.launch { auth.switchAccount(event.username) }
                }
                HomeEvent.AddAccount -> {
                    showSwitcher = false
                    tab = HomeTab.Account
                }
                is HomeEvent.MoveAccount -> scope.launch { auth.moveAccount(event.from, event.to) }
                is HomeEvent.RemoveAccount -> scope.launch { auth.removeAccount(event.username) }
            }
        }
    }

    private companion object {
        val UNREAD_POLL = 2.minutes
    }
}
