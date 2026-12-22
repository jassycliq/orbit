package com.jassycliq.orbit.feature.settings

import com.slack.circuit.runtime.presenter.Presenter
import com.jassycliq.orbit.core.navigation.LocalDetailsBeside
import com.jassycliq.orbit.data.applock.UnlockResult
import com.jassycliq.orbit.core.model.SwipeList
import com.jassycliq.orbit.core.model.SwipeSlot
import com.jassycliq.orbit.core.model.SwipeCommand
import com.jassycliq.orbit.core.model.SwipeLayouts
import com.jassycliq.orbit.core.model.MediaCacheSize
import com.jassycliq.orbit.data.update.UpdateCheck
import com.jassycliq.orbit.feature.settings.screen.SettingsCategory
import com.jassycliq.orbit.feature.settings.screen.SettingsCategoryScreen
import com.jassycliq.orbit.feature.settings.screen.SettingsScreen
import com.slack.circuit.foundation.NavEvent
import com.slack.circuit.test.FakeNavigator
import com.slack.circuit.test.test
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest

class SettingsPresenterTest {
    @Test
    fun phonesPushTheCategoryPage() = runTest {
        val navigator = FakeNavigator(SettingsScreen)
        settingsGraph().presenter(navigator).test {
            awaitItem().eventSink(SettingsEvent.OpenCategory(SettingsCategory.Media))
            assertEquals(SettingsCategoryScreen(SettingsCategory.Media), navigator.awaitNextScreen())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun wideWindowsShowItInThePaneAndAPopClosesIt() = runTest {
        val navigator = FakeNavigator(SettingsScreen)
        settingsGraph().presenter(navigator).test(LocalDetailsBeside provides true) {
            awaitItem().eventSink(SettingsEvent.OpenCategory(SettingsCategory.Comments))
            val open = awaitItem()
            assertEquals(SettingsCategoryScreen(SettingsCategory.Comments, inPane = true), open.selected)
            open.eventSink(SettingsEvent.PaneNavigation(NavEvent.Pop()))
            assertNull(awaitItem().selected)
            navigator.expectNoEvents()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun searchResultsChangeTheSetting() = runTest {
        val graph = settingsGraph()
        graph.presenter().test {
            awaitItem().eventSink(SettingsEvent.Search("rotation"))
            val searching = awaitItem()
            assertEquals("rotation", searching.query)
            searching.eventSink(SettingsEvent.Change(SettingsChange.Appearance { it.copy(smartRotationLock = true) }))
            testScheduler.advanceUntilIdle()
            assertEquals(true, graph.settings.appearance.value.smartRotationLock)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun checkForUpdatesShowsProgressThenResult() = runTest {
        val graph = settingsGraph()
        val updater = graph.updater
        updater.installedVersion = "0.1.41"
        graph.presenter().test {
            assertEquals(UpdateCheckStatus("0.1.41"), awaitItem().values.updates)
            // Let the page's first media cache measurement land, so the next states are the check's.
            testScheduler.advanceUntilIdle()
            expectMostRecentItem().eventSink(SettingsEvent.CheckForUpdates)
            assertEquals(UpdateCheckProgress.Checking, awaitItem().values.updates?.progress)
            updater.result.complete(UpdateCheck.UpToDate)
            assertEquals(UpdateCheckProgress.UpToDate, awaitItem().values.updates?.progress)
            assertEquals(1, updater.checks)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun buildsThatCantUpdateHideTheRow() = runTest {
        settingsGraph().presenter().test {
            assertNull(awaitItem().values.updates)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun appLockTurnsOnOnlyAfterAnUnlock() = runTest {
        val graph = settingsGraph()
        val lock = graph.appLock
        lock.result = UnlockResult.Cancelled
        graph.presenter().test {
            val first = awaitItem()
            first.eventSink(SettingsEvent.Change(SettingsChange.AppLockEnabled(true)))
            testScheduler.advanceUntilIdle()
            assertEquals(false, lock.settings.value.enabled)
            lock.result = UnlockResult.Unlocked
            first.eventSink(SettingsEvent.Change(SettingsChange.AppLockEnabled(true)))
            testScheduler.advanceUntilIdle()
            assertEquals(true, lock.settings.value.enabled)
            assertEquals(2, lock.prompts.size)
            assertEquals(true, expectMostRecentItem().values.appLock.enabled)
        }
    }

    @Test
    fun swipeSlotsChangeAndRestore() = runTest {
        val graph = settingsGraph()
        graph.presenter().test {
            val first = awaitItem()
            first.eventSink(SettingsEvent.Change(SettingsChange.Appearance { it.copy(swipes = it.swipes.with(SwipeList.Posts, SwipeSlot.TrailingShort, SwipeCommand.Hide)) }))
            testScheduler.advanceUntilIdle()
            assertEquals(SwipeCommand.Hide, graph.settings.appearance.value.swipes[SwipeList.Posts].trailingShort)
            first.eventSink(SettingsEvent.Change(SettingsChange.Appearance { it.copy(swipes = SwipeLayouts.Default) }))
            testScheduler.advanceUntilIdle()
            assertEquals(true, graph.settings.appearance.value.swipes.isDefault)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun mediaCacheShowsWhatItHoldsAndClears() = runTest {
        val graph = settingsGraph()
        val store = graph.mediaStore
        store.used = 300L * 1024 * 1024
        graph.presenter().test {
            testScheduler.advanceUntilIdle()
            val measured = expectMostRecentItem()
            assertEquals(300L * 1024 * 1024, measured.values.mediaCacheUsedBytes)
            measured.eventSink(SettingsEvent.Change(SettingsChange.ClearMediaCache))
            testScheduler.advanceUntilIdle()
            assertEquals(1, store.clears)
            assertEquals(0L, expectMostRecentItem().values.mediaCacheUsedBytes)
        }
    }

    @Test
    fun mediaCacheSizeDefaultsToOneGigabyteAndChanges() = runTest {
        val graph = settingsGraph()
        graph.presenter().test {
            val first = awaitItem()
            assertEquals(MediaCacheSize.GB1, first.values.appearance.mediaCacheSize)
            first.eventSink(SettingsEvent.Change(SettingsChange.Appearance { it.copy(mediaCacheSize = MediaCacheSize.GB4) }))
            testScheduler.advanceUntilIdle()
            assertEquals(MediaCacheSize.GB4, graph.settings.appearance.value.mediaCacheSize)
            cancelAndIgnoreRemainingEvents()
        }
    }
}

@Suppress("UNCHECKED_CAST")
private fun SettingsTestGraph.presenter(navigator: FakeNavigator = FakeNavigator(SettingsScreen)): Presenter<SettingsState> =
    presenter(SettingsScreen, navigator) as Presenter<SettingsState>
