package com.jassycliq.orbit.core.coroutines

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import com.slack.circuit.retained.LocalRetainedStateRegistry
import com.slack.circuit.retained.RetainedStateRegistry
import com.slack.circuit.retained.rememberRetained
import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.presenter.Presenter
import com.slack.circuit.test.test
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest

/**
 * A screen leaves composition while another one covers it and comes back over the same retained values (that's
 * what the nav stack does). Its loads must not run again then, or it reloads and loses its place.
 */
class LaunchedRetainedEffectTest {
    private data class Loads(val count: Int, val reload: () -> Unit) : CircuitUiState

    /** A presenter that "loads" once per reload key, counting the runs in [runs]. */
    private class LoadingPresenter(private val scopes: PresenterScopes, private val runs: IntArray, private val fail: Boolean = false) : Presenter<Loads> {
        @Composable
        override fun present(): Loads {
            var reloadKey by rememberRetained { mutableIntStateOf(0) }
            val scope = scopes.rememberScope()
            scope.LaunchedRetainedEffect(reloadKey, onError = {}) {
                runs[0]++
                if (fail) error("offline")
            }
            return Loads(runs[0]) { reloadKey++ }
        }
    }

    @Test
    fun comingBackDoesNotRunItAgain() = runTest {
        val scopes = PresenterScopes.forTest(OrbitDispatchers.single(UnconfinedTestDispatcher(testScheduler)))
        val runs = IntArray(1)
        val registry = RetainedStateRegistry()
        LoadingPresenter(scopes, runs).test(LocalRetainedStateRegistry provides registry) {
            awaitItem()
            // Leaving: the nav stack saves the screen's retained values before it leaves composition.
            registry.saveAll()
            cancelAndIgnoreRemainingEvents()
        }
        LoadingPresenter(scopes, runs).test(LocalRetainedStateRegistry provides registry) {
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(1, runs[0])
    }

    @Test
    fun newKeysRunItAgain() = runTest {
        val scopes = PresenterScopes.forTest(OrbitDispatchers.single(UnconfinedTestDispatcher(testScheduler)))
        val runs = IntArray(1)
        LoadingPresenter(scopes, runs).test {
            awaitItem().reload()
            testScheduler.advanceUntilIdle()
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(2, runs[0])
    }

    @Test
    fun aFailedRunIsTriedAgainOnTheWayBack() = runTest {
        val scopes = PresenterScopes.forTest(OrbitDispatchers.single(UnconfinedTestDispatcher(testScheduler)))
        val runs = IntArray(1)
        val registry = RetainedStateRegistry()
        LoadingPresenter(scopes, runs, fail = true).test(LocalRetainedStateRegistry provides registry) {
            awaitItem()
            // Leaving: the nav stack saves the screen's retained values before it leaves composition.
            registry.saveAll()
            cancelAndIgnoreRemainingEvents()
        }
        LoadingPresenter(scopes, runs, fail = true).test(LocalRetainedStateRegistry provides registry) {
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(2, runs[0])
    }
}
