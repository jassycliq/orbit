package com.jassycliq.orbit.feature.home

import androidx.compose.runtime.mutableStateOf
import com.jassycliq.orbit.feature.account.screen.AddAccountScreen
import com.jassycliq.orbit.feature.communities.screen.CommunitiesScreen
import com.jassycliq.orbit.feature.communities.screen.CommunityInfoScreen
import com.jassycliq.orbit.feature.feed.screen.FeedScreen
import com.jassycliq.orbit.feature.settings.screen.SettingsScreen
import com.slack.circuit.foundation.navstack.SaveableNavStack
import com.slack.circuit.runtime.navigation.isAtRoot
import com.slack.circuit.runtime.screen.Screen
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The Posts tab: rooted at the default feed, with the community list as a page to its left. */
class TabStackTest {
    private val stack = TabStack(
        main = SaveableNavStack(HOME),
        side = SaveableNavStack(CommunitiesScreen),
        sideShowing = mutableStateOf(false),
        opensOnMain = { it is FeedScreen },
    )

    private val showing: Screen? get() = stack.currentRecord?.screen

    /** The row of screens the swipes move along, left to right. */
    private val row: List<Screen> get() = stack.snapshot()!!.map { it.screen }.asReversed()

    @Test
    fun opensOnTheFeedWithTheListBesideIt() {
        assertEquals(HOME, showing)
        assertTrue(stack.isAtRoot)
        assertEquals(listOf(CommunitiesScreen, HOME), row)
    }

    @Test
    fun swipesShowAndHideTheList() {
        assertTrue(stack.backward())
        assertEquals(CommunitiesScreen, showing)
        assertFalse(stack.isAtRoot)
        assertFalse(stack.backward())
        assertTrue(stack.forward())
        assertEquals(HOME, showing)
        assertFalse(stack.forward())
    }

    @Test
    fun retappingTheTabStopsAtTheFeed() {
        stack.push(POST)
        stack.popToRoot()
        assertEquals(HOME, showing)
        assertTrue(stack.isAtRoot)
        // From the list too.
        stack.backward()
        stack.popToRoot()
        assertEquals(HOME, showing)
        assertEquals(listOf(CommunitiesScreen, HOME), row)
    }

    @Test
    fun backOnTheListHidesIt() {
        stack.backward()
        assertEquals(CommunitiesScreen, stack.pop()?.screen)
        assertEquals(HOME, showing)
    }

    @Test
    fun aFeedPickedFromTheListOpensOverTheRoot() {
        stack.backward()
        stack.push(KOTLIN)
        assertEquals(listOf(CommunitiesScreen, HOME, KOTLIN), row)
        assertEquals(KOTLIN, showing)
        stack.pop()
        assertEquals(HOME, showing)
    }

    @Test
    fun pickingTheDefaultFeedOnlyUncoversIt() {
        stack.backward()
        stack.push(HOME)
        assertEquals(listOf(CommunitiesScreen, HOME), row)
        assertEquals(HOME, showing)
    }

    @Test
    fun otherScreensFromTheListComeBackToIt() {
        val root = stack.currentRecord
        stack.backward()
        stack.push(ABOUT)
        assertEquals(listOf(CommunitiesScreen, ABOUT, HOME), row)
        stack.pop()
        assertEquals(CommunitiesScreen, showing)
        stack.forward()
        // The feed kept its record, so its posts and scroll position too.
        assertEquals(root, stack.currentRecord)
    }

    @Test
    fun hidingTheListDropsWhatWasSwipedBackFromOnIt() {
        stack.backward()
        stack.push(ABOUT)
        stack.backward()
        stack.pop()
        assertEquals(listOf(CommunitiesScreen, HOME), row)
    }

    @Test
    fun openingTheListFromTheFeedKeepsForwardHistory() {
        stack.push(POST)
        stack.backward()
        assertTrue(stack.push(CommunitiesScreen))
        assertEquals(CommunitiesScreen, showing)
        assertEquals(listOf(CommunitiesScreen, HOME, POST), row)
    }

    @Test
    fun aTabWithoutASidePageStopsAtItsRoot() {
        val plain = TabStack(SaveableNavStack(SettingsScreen), side = null, sideShowing = mutableStateOf(false), opensOnMain = { false })
        assertFalse(plain.backward())
        assertTrue(plain.isAtRoot)
    }

    @Test
    fun switchingAccountsClosesTheScreensOpenedOverTheFirst() {
        val root = stack.currentRecord
        stack.push(KOTLIN)
        stack.push(PROFILE)
        stack.backward()
        stack.leaveAccount()
        assertEquals(root, stack.currentRecord)
        // Nothing of the old account is left to swipe forward to either.
        assertEquals(listOf(CommunitiesScreen, HOME), row)
    }

    @Test
    fun switchingAccountsOnTheListStaysOnIt() {
        stack.push(KOTLIN)
        stack.push(CommunitiesScreen)
        stack.leaveAccount()
        assertEquals(CommunitiesScreen, showing)
        assertEquals(listOf(CommunitiesScreen, HOME), row)
    }

    /** Add account, opened from a post, switches to the new account while it's still up. */
    @Test
    fun whatWasUnderAScreenThatStaysGoesWithIt() {
        stack.push(KOTLIN)
        stack.push(AddAccountScreen)
        stack.leaveAccount()
        assertEquals(AddAccountScreen, showing)
        stack.pop()
        assertEquals(HOME, showing)
        assertEquals(listOf(CommunitiesScreen, HOME), row)
    }

    private companion object {
        val PROFILE = CommunityInfoScreen("someone")
        val HOME = FeedScreen(isDefaultFeed = true)
        val KOTLIN = FeedScreen("kotlin")
        val ABOUT = CommunityInfoScreen("kotlin")
        val POST = SettingsScreen // Any screen that isn't a feed.
    }
}
