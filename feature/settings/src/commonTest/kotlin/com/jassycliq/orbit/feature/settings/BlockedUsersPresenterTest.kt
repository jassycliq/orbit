package com.jassycliq.orbit.feature.settings

import com.slack.circuit.runtime.presenter.Presenter
import com.jassycliq.orbit.core.model.BlockedUser
import com.jassycliq.orbit.feature.profile.screen.ProfileScreen
import com.jassycliq.orbit.feature.settings.screen.BlockedUsersScreen
import com.slack.circuit.test.FakeNavigator
import com.slack.circuit.test.test
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class BlockedUsersPresenterTest {
    @Test
    fun loadsTheBlockList() = runTest {
        val graph = settingsGraph()
        graph.content.blockedUsers = listOf(BlockedUser("alice"), BlockedUser("bob"))
        graph.presenter().test {
            val loaded = awaitItem().let { if (it.users == null) awaitItem() else it }
            assertEquals(listOf("alice", "bob"), loaded.users?.map { it.name })
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun unblockDropsTheRowAndTellsTheSource() = runTest {
        val graph = settingsGraph()
        graph.content.blockedUsers = listOf(BlockedUser("alice"), BlockedUser("bob"))
        graph.presenter().test {
            val loaded = awaitItem().let { if (it.users == null) awaitItem() else it }
            loaded.eventSink(BlockedUsersEvent.Unblock("alice"))
            assertEquals(listOf("bob"), awaitItem().users?.map { it.name })
            testScheduler.advanceUntilIdle()
            assertEquals(listOf("alice" to false), graph.content.blocks)
            assertNotNull(expectMostRecentItem().message)
        }
    }

    @Test
    fun aRefusedUnblockPutsTheRowBack() = runTest {
        val graph = settingsGraph()
        graph.content.blockedUsers = listOf(BlockedUser("alice"))
        graph.content.writeFailure = IllegalStateException("Reddit said no")
        graph.presenter().test {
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
        val graph = settingsGraph()
        graph.content.blockedUsers = listOf(BlockedUser("alice"))
        graph.presenter(navigator).test {
            awaitItem().eventSink(BlockedUsersEvent.OpenUser("alice"))
            assertEquals(ProfileScreen("alice"), navigator.awaitNextScreen())
            cancelAndIgnoreRemainingEvents()
        }
    }
}

@Suppress("UNCHECKED_CAST")
private fun SettingsTestGraph.presenter(navigator: FakeNavigator = FakeNavigator(BlockedUsersScreen)): Presenter<BlockedUsersState> =
    presenter(BlockedUsersScreen, navigator) as Presenter<BlockedUsersState>
