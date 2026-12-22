package com.jassycliq.orbit.feature.app

import androidx.compose.runtime.Composable
import com.jassycliq.orbit.core.model.SourceKind
import com.jassycliq.orbit.data.source.AccountSession
import com.jassycliq.orbit.data.source.ActiveAccountSession
import com.jassycliq.orbit.data.source.SourceSession
import com.slack.circuit.retained.rememberRetained
import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.presenter.Presenter
import com.slack.circuit.test.test
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest

class PerAccountPresenterTest {
    private data class Loaded(val number: Int) : CircuitUiState

    @Test
    fun anotherAccountStartsThePresenterAgain() = runTest {
        val session = object : ActiveAccountSession {
            override val current = MutableStateFlow<AccountSession?>(account("jose", "lemmy.world"))
        }
        var starts = 0
        val screen = object : Presenter<Loaded> {
            // What a screen retains, like the posts it loaded.
            @Composable
            override fun present() = Loaded(rememberRetained { ++starts })
        }
        PerAccountPresenter(screen, session).test {
            assertEquals(1, awaitItem().number)
            session.current.value = account("alt", "lemmy.world")
            assertEquals(2, awaitItem().number)
            // The same name on another server is another account.
            session.current.value = account("alt", "lemmy.ml")
            assertEquals(3, awaitItem().number)
        }
    }

    private fun account(username: String, host: String) = AccountSession(SourceSession(SourceKind.Lemmy, "lemmy@$host"), username)
}
