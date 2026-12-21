package com.jassycliq.orbit.feature.settings

import com.jassycliq.orbit.core.coroutines.OrbitDispatchers
import com.jassycliq.orbit.core.coroutines.PresenterScopes
import com.jassycliq.orbit.core.model.BlockedUser
import com.jassycliq.orbit.feature.profile.screen.ProfileScreen
import com.jassycliq.orbit.feature.settings.screen.BlockedUsersScreen
import com.slack.circuit.test.FakeNavigator
import com.slack.circuit.test.test
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class BlockedUsersPresenterTest {
    private fun TestScope.presenter(content: FakeContent, navigator: FakeNavigator = FakeNavigator(BlockedUsersScreen)) =
        BlockedUsersPresenter(navigator, content, PresenterScopes.forTest(OrbitDispatchers.single(StandardTestDispatcher(testScheduler))))

    @Test
    fun loadsTheBlockList() = runTest {
        presenter(FakeContent(listOf(BlockedUser("alice"), BlockedUser("bob")))).test {
            val loaded = awaitItem().let { if (it.users == null) awaitItem() else it }
            assertEquals(listOf("alice", "bob"), loaded.users?.map { it.name })
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun unblockDropsTheRowAndTellsTheSource() = runTest {
        val content = FakeContent(listOf(BlockedUser("alice"), BlockedUser("bob")))
        presenter(content).test {
            val loaded = awaitItem().let { if (it.users == null) awaitItem() else it }
            loaded.eventSink(BlockedUsersEvent.Unblock("alice"))
            assertEquals(listOf("bob"), awaitItem().users?.map { it.name })
            testScheduler.advanceUntilIdle()
            assertEquals(listOf("alice"), content.unblocked)
            assertNotNull(expectMostRecentItem().message)
        }
    }

    @Test
    fun aRefusedUnblockPutsTheRowBack() = runTest {
        val content = FakeContent(listOf(BlockedUser("alice"))).apply { failUnblock = true }
        presenter(content).test {
            val loaded = awaitItem().let { if (it.users == null) awaitItem() else it }
            loaded.eventSink(BlockedUsersEvent.Unblock("alice"))
            testScheduler.advanceUntilIdle()
            val after = expectMostRecentItem()
            assertEquals(listOf("alice"), after.users?.map { it.name })
            assertNotNull(after.message)
        }
    }

    @Test
    fun tappingANameOpensTheirProfile() = runTest {
        val navigator = FakeNavigator(BlockedUsersScreen)
        presenter(FakeContent(listOf(BlockedUser("alice"))), navigator).test {
            awaitItem().eventSink(BlockedUsersEvent.OpenUser("alice"))
            assertEquals(ProfileScreen("alice"), navigator.awaitNextScreen())
            cancelAndIgnoreRemainingEvents()
        }
    }
}
