package com.jassycliq.orbit.feature.settings

import com.jassycliq.orbit.core.coroutines.OrbitDispatchers
import com.jassycliq.orbit.core.coroutines.PresenterScopes
import com.jassycliq.orbit.core.model.ApiCredentials
import com.jassycliq.orbit.core.model.SourceKind
import com.jassycliq.orbit.data.settings.AppearanceSettings
import com.jassycliq.orbit.data.settings.CommentSettings
import com.jassycliq.orbit.data.settings.FeedSettings
import com.jassycliq.orbit.data.settings.SettingsRepository
import com.jassycliq.orbit.feature.settings.screen.ApiKeysScreen
import com.slack.circuit.test.FakeNavigator
import com.slack.circuit.test.test
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest

class ApiKeysPresenterTest {
    @Test
    fun backingOutRightAfterSaveStillSaves() = runTest {
        val settings = SlowSettings()
        val navigator = FakeNavigator(ApiKeysScreen())
        val scopes = PresenterScopes.forTest(OrbitDispatchers.single(StandardTestDispatcher(testScheduler)))
        val lemmy = ApiCredentials(source = SourceKind.Lemmy, lemmyInstance = "lemmy.world")
        ApiKeysPresenter(ApiKeysScreen(), navigator, settings, scopes, appScope = backgroundScope).test {
            var state = awaitItem()
            while (state.draft != settings.credentials.value) state = awaitItem()
            state.eventSink(ApiKeysEvent.Edit(lemmy))
            state = awaitItem()
            state.eventSink(ApiKeysEvent.Save)
            state.eventSink(ApiKeysEvent.Back)
            navigator.awaitPop()
            cancelAndIgnoreRemainingEvents()
        }
        // The screen is gone; the write it started still lands (advanceUntilIdle skips background work).
        testScheduler.advanceTimeBy(2_000)
        testScheduler.runCurrent()
        assertEquals(lemmy, settings.credentials.value)
    }

    @Test
    fun formWaitsForTheStoredKeys() = runTest {
        val stored = ApiCredentials(redditClientId = "stored-id")
        val settings = object : SettingsRepository by SlowSettings() {
            // A cold DataStore read on a slow device: the screen is up well before the keys are.
            override val credentials: Flow<ApiCredentials> = flow {
                delay(500)
                emit(stored)
            }
        }
        val scopes = PresenterScopes.forTest(OrbitDispatchers.single(StandardTestDispatcher(testScheduler)))
        ApiKeysPresenter(ApiKeysScreen(), FakeNavigator(ApiKeysScreen()), settings, scopes, appScope = backgroundScope).test {
            var state = awaitItem()
            // Nothing to edit yet, so an early tap can't be overwritten by (or save over) the stored keys.
            assertFalse(state.isLoaded)
            while (!state.isLoaded) state = awaitItem()
            assertEquals(stored, state.draft)
            assertFalse(state.isDirty)
            assertTrue(state.isLoaded)
            cancelAndIgnoreRemainingEvents()
        }
    }

    /** Settings whose credential write takes a while, like a DataStore write on a busy disk. */
    private class SlowSettings : SettingsRepository {
        override val credentials = MutableStateFlow(ApiCredentials())
        override val appearance: Flow<AppearanceSettings> = flowOf(AppearanceSettings())
        override val comments: Flow<CommentSettings> = flowOf(CommentSettings())
        override val feed: Flow<FeedSettings> = flowOf(FeedSettings())

        override suspend fun updateCredentials(credentials: ApiCredentials) {
            delay(1_000)
            this.credentials.value = credentials
        }

        override suspend fun updateAppearance(transform: (AppearanceSettings) -> AppearanceSettings) = Unit
        override suspend fun updateComments(transform: (CommentSettings) -> CommentSettings) = Unit
        override suspend fun updateFeed(transform: (FeedSettings) -> FeedSettings) = Unit
    }
}
