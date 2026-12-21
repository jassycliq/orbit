package com.jassycliq.orbit.feature.settings

import com.jassycliq.orbit.data.applock.UnlockResult
import com.jassycliq.orbit.core.model.SwipeList
import com.jassycliq.orbit.core.model.SwipeSlot
import com.jassycliq.orbit.core.model.SwipeCommand
import com.jassycliq.orbit.core.model.SwipeLayouts
import com.jassycliq.orbit.core.model.FeedSortChoice
import com.jassycliq.orbit.core.coroutines.OrbitDispatchers
import com.jassycliq.orbit.core.coroutines.PresenterScopes
import com.jassycliq.orbit.core.mediacache.MediaCache
import com.jassycliq.orbit.core.mediacache.MediaStore
import com.jassycliq.orbit.core.model.MediaCacheSize
import com.jassycliq.orbit.core.model.ApiCredentials
import com.jassycliq.orbit.data.settings.AppearanceSettings
import com.jassycliq.orbit.data.settings.CommentSettings
import com.jassycliq.orbit.data.settings.CommunityPrefsRepository
import com.jassycliq.orbit.data.settings.DefaultFeed
import com.jassycliq.orbit.data.settings.FeedSettings
import com.jassycliq.orbit.data.settings.SettingsRepository
import com.jassycliq.orbit.data.update.AppUpdater
import com.jassycliq.orbit.data.update.UpdateCheck
import com.jassycliq.orbit.data.update.UpdateState
import com.jassycliq.orbit.feature.settings.screen.SettingsCategory
import com.jassycliq.orbit.feature.settings.screen.SettingsCategoryScreen
import com.jassycliq.orbit.feature.settings.screen.SettingsScreen
import com.slack.circuit.foundation.NavEvent
import com.slack.circuit.test.FakeNavigator
import com.slack.circuit.test.test
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class SettingsPresenterTest {
    private fun TestScope.presenter(
        navigator: FakeNavigator,
        settings: SettingsRepository = FakeSettings(),
        updater: AppUpdater = FakeUpdater(version = null),
        appLock: FakeAppLock = FakeAppLock(),
        mediaStore: FakeMediaStore = FakeMediaStore(),
    ) = SettingsPresenter(
        navigator,
        settings,
        FakeCommunityPrefs(),
        updater,
        appLock,
        FakeContent(),
        PresenterScopes.forTest(OrbitDispatchers.single(StandardTestDispatcher(testScheduler))),
        MediaCache(setOf(mediaStore), OrbitDispatchers.single(StandardTestDispatcher(testScheduler))),
    )

    @Test
    fun phonesPushTheCategoryPage() = runTest {
        val navigator = FakeNavigator(SettingsScreen)
        presenter(navigator).test {
            awaitItem().eventSink(SettingsEvent.OpenCategory(SettingsCategory.Media, inline = false))
            assertEquals(SettingsCategoryScreen(SettingsCategory.Media), navigator.awaitNextScreen())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun wideWindowsShowItInThePaneAndAPopClosesIt() = runTest {
        val navigator = FakeNavigator(SettingsScreen)
        presenter(navigator).test {
            awaitItem().eventSink(SettingsEvent.OpenCategory(SettingsCategory.Comments, inline = true))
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
        val settings = FakeSettings()
        presenter(FakeNavigator(SettingsScreen), settings).test {
            awaitItem().eventSink(SettingsEvent.Search("rotation"))
            val searching = awaitItem()
            assertEquals("rotation", searching.query)
            searching.eventSink(SettingsEvent.Change(SettingsChange.Appearance { it.copy(smartRotationLock = true) }))
            testScheduler.advanceUntilIdle()
            assertEquals(true, settings.appearance.value.smartRotationLock)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun checkForUpdatesShowsProgressThenResult() = runTest {
        val updater = FakeUpdater(version = "0.1.41")
        presenter(FakeNavigator(SettingsScreen), updater = updater).test {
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
        presenter(FakeNavigator(SettingsScreen)).test {
            assertNull(awaitItem().values.updates)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun appLockTurnsOnOnlyAfterAnUnlock() = runTest {
        val lock = FakeAppLock(result = UnlockResult.Cancelled)
        presenter(FakeNavigator(SettingsScreen), appLock = lock).test {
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
        val settings = FakeSettings()
        presenter(FakeNavigator(SettingsScreen), settings).test {
            val first = awaitItem()
            first.eventSink(SettingsEvent.Change(SettingsChange.Appearance { it.copy(swipes = it.swipes.with(SwipeList.Posts, SwipeSlot.TrailingShort, SwipeCommand.Hide)) }))
            testScheduler.advanceUntilIdle()
            assertEquals(SwipeCommand.Hide, settings.appearance.value.swipes[SwipeList.Posts].trailingShort)
            first.eventSink(SettingsEvent.Change(SettingsChange.Appearance { it.copy(swipes = SwipeLayouts.Default) }))
            testScheduler.advanceUntilIdle()
            assertEquals(true, settings.appearance.value.swipes.isDefault)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun mediaCacheShowsWhatItHoldsAndClears() = runTest {
        val store = FakeMediaStore(used = 300L * 1024 * 1024)
        presenter(FakeNavigator(SettingsScreen), mediaStore = store).test {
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
        val settings = FakeSettings()
        presenter(FakeNavigator(SettingsScreen), settings).test {
            val first = awaitItem()
            assertEquals(MediaCacheSize.GB1, first.values.appearance.mediaCacheSize)
            first.eventSink(SettingsEvent.Change(SettingsChange.Appearance { it.copy(mediaCacheSize = MediaCacheSize.GB4) }))
            testScheduler.advanceUntilIdle()
            assertEquals(MediaCacheSize.GB4, settings.appearance.value.mediaCacheSize)
            cancelAndIgnoreRemainingEvents()
        }
    }

    private class FakeMediaStore(var used: Long = 0) : MediaStore {
        var clears = 0
        override fun usedBytes(): Long = used
        override fun clear() {
            clears++
            used = 0
        }
    }

    private class FakeUpdater(version: String?) : AppUpdater {
        val result = CompletableDeferred<UpdateCheck>()
        var checks = 0
        override val state = MutableStateFlow<UpdateState>(UpdateState.Idle)
        override val installedVersion = version
        override fun checkOnLaunch() = Unit
        override suspend fun checkNow(): UpdateCheck {
            checks++
            return result.await()
        }
        override fun install() = Unit
        override fun dismiss() = Unit
    }

    private class FakeCommunityPrefs : CommunityPrefsRepository {
        override val favorites = MutableStateFlow(emptyList<String>())
        override val defaultFeed = MutableStateFlow(DefaultFeed())
        override val sorts = MutableStateFlow(emptyMap<String, FeedSortChoice>())
        override suspend fun rememberSort(feedKey: String, choice: FeedSortChoice) {
            sorts.value = sorts.value + (feedKey to choice)
        }
        override suspend fun setFavorite(name: String, favorite: Boolean) = Unit
        override suspend fun moveFavorite(from: Int, to: Int) = Unit
        override suspend fun setDefaultFeed(feed: DefaultFeed) { defaultFeed.value = feed }
    }

    private class FakeSettings : SettingsRepository {
        override val credentials = MutableStateFlow(ApiCredentials())
        override val appearance = MutableStateFlow(AppearanceSettings())
        override val comments = MutableStateFlow(CommentSettings())
        override val feed = MutableStateFlow(FeedSettings())
        override suspend fun updateCredentials(credentials: ApiCredentials) { this.credentials.value = credentials }
        override suspend fun updateAppearance(transform: (AppearanceSettings) -> AppearanceSettings) { appearance.value = transform(appearance.value) }
        override suspend fun updateComments(transform: (CommentSettings) -> CommentSettings) { comments.value = transform(comments.value) }
        override suspend fun updateFeed(transform: (FeedSettings) -> FeedSettings) { feed.value = transform(feed.value) }
    }
}
