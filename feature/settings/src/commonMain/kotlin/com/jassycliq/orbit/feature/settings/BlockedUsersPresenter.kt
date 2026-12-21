package com.jassycliq.orbit.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.jassycliq.orbit.core.coroutines.PresenterScopes
import com.jassycliq.orbit.core.designsystem.userMessage
import com.jassycliq.orbit.core.model.BlockedUser
import com.jassycliq.orbit.data.source.ContentRepository
import com.jassycliq.orbit.feature.profile.screen.ProfileScreen
import com.jassycliq.orbit.feature.settings.resources.Res
import com.jassycliq.orbit.feature.settings.resources.blocked_unblock_failed
import com.jassycliq.orbit.feature.settings.resources.blocked_unblocked
import com.jassycliq.orbit.feature.settings.screen.BlockedUsersScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.retained.rememberRetained
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import org.jetbrains.compose.resources.getString

/** Loads the active source's block list; Unblock drops the row at once and puts it back if the source refuses. */
@CircuitInject(BlockedUsersScreen::class, AppScope::class)
@Inject
class BlockedUsersPresenter(
    private val navigator: Navigator,
    private val content: ContentRepository,
    private val scopes: PresenterScopes,
) : Presenter<BlockedUsersState> {
    @Composable
    override fun present(): BlockedUsersState {
        var users by rememberRetained { mutableStateOf<List<BlockedUser>?>(null) }
        var refreshing by remember { mutableStateOf(false) } // presenter-state-ok: in flight, cancelled with the screen
        var error by rememberRetained { mutableStateOf<String?>(null) }
        var message by rememberRetained { mutableStateOf<String?>(null) }
        var reloadKey by rememberRetained { mutableIntStateOf(0) }
        val scope = scopes.rememberScope { message = it.userMessage() }

        scope.LaunchedRetainedEffect(
            reloadKey,
            onError = {
                error = it.userMessage()
                refreshing = false
            },
        ) {
            error = null
            users = content.blockedUsers()
            refreshing = false
        }

        return BlockedUsersState(users, refreshing, error, message) { event ->
            when (event) {
                BlockedUsersEvent.Back -> navigator.pop()
                BlockedUsersEvent.Refresh -> {
                    refreshing = true
                    reloadKey++
                }
                is BlockedUsersEvent.OpenUser -> navigator.goTo(ProfileScreen(event.name))
                is BlockedUsersEvent.Unblock -> {
                    val before = users
                    users = before?.filterNot { it.name == event.name }
                    scope.launch(
                        onError = {
                            users = before
                            message = getString(Res.string.blocked_unblock_failed, event.name)
                        },
                    ) {
                        content.setBlocked(event.name, blocked = false)
                        message = getString(Res.string.blocked_unblocked, event.name)
                    }
                }
                BlockedUsersEvent.MessageShown -> message = null
            }
        }
    }
}
