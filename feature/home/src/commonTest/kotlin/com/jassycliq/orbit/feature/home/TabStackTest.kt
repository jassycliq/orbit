package com.jassycliq.orbit.feature.home

import androidx.compose.runtime.mutableStateOf
import com.jassycliq.orbit.feature.account.screen.AddAccountScreen
import com.jassycliq.orbit.feature.communities.screen.CommunitiesScreen
import com.jassycliq.orbit.feature.communities.screen.CommunityInfoScreen
import com.jassycliq.orbit.feature.feed.screen.FeedScreen
import com.jassycliq.orbit.core.navigation.OpenDetails
import com.jassycliq.orbit.feature.inbox.screen.InboxScreen
import com.jassycliq.orbit.feature.inbox.screen.MessageThreadScreen
import com.jassycliq.orbit.feature.settings.screen.ApiKeysScreen
import com.jassycliq.orbit.feature.settings.screen.SettingsCategory
import com.jassycliq.orbit.feature.settings.screen.SettingsCategoryScreen
import com.jassycliq.orbit.feature.settings.screen.SettingsScreen
import com.slack.circuit.foundation.navstack.SaveableNavStack
import com.slack.circuit.runtime.navigation.isAtRoot
import com.slack.circuit.runtime.screen.Screen
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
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

    @Test
    fun aWideWindowTakesThePageIntoTheListsPane() {
        val inbox = inbox()
        inbox.push(THREAD)
        val listKey = inbox.rootRecord!!.key
        val carried = details.page(inbox.currentRecord!!.key)
        assertTrue(inbox.arrange(twoPane = true, details))
        assertTrue(inbox.isAtRoot)
        assertEquals(THREAD, details.beside(listKey).screen)
        assertSame(carried, details.beside(listKey).carried)
        // And back out again, with what it had loaded.
        assertTrue(inbox.arrange(twoPane = false, details))
        assertEquals(THREAD, inbox.currentRecord?.screen)
        assertSame(carried, details.page(inbox.currentRecord!!.key))
        assertNull(details.beside(listKey).screen)
    }

    @Test
    fun settingsPagesKnowWhichOneTheyAre() {
        val settings = tab(SettingsScreen)
        settings.push(SettingsCategoryScreen(SettingsCategory.Media))
        settings.arrange(twoPane = true, details)
        assertEquals(SettingsCategoryScreen(SettingsCategory.Media, inPane = true), details.beside(settings.rootRecord!!.key).screen)
        settings.arrange(twoPane = false, details)
        assertEquals(SettingsCategoryScreen(SettingsCategory.Media), settings.currentRecord?.screen)
    }

    @Test
    fun onlyTakesInWhatTheListOpensBesideItself() {
        val inbox = inbox()
        // Nothing open.
        assertFalse(inbox.arrange(twoPane = true, details))
        assertFalse(inbox.arrange(twoPane = false, details))
        // A settings page over the inbox stays a page, and so does a conversation over a screen that isn't a list.
        inbox.push(ApiKeysScreen())
        assertFalse(inbox.arrange(twoPane = true, details))
        assertEquals(ApiKeysScreen(), inbox.currentRecord?.screen)
        inbox.push(THREAD)
        assertFalse(inbox.arrange(twoPane = true, details))
        assertEquals(THREAD, inbox.currentRecord?.screen)
        assertEquals(0, inbox.arrangement)
    }

    @Test
    fun leavingTheAccountClosesItsDetails() {
        val inbox = inbox()
        inbox.push(THREAD)
        inbox.arrange(twoPane = true, details)
        val settings = tab(SettingsScreen)
        settings.push(ApiKeysScreen())
        settings.arrange(twoPane = true, details)
        details.leaveAccount()
        assertNull(details.beside(inbox.rootRecord!!.key).screen)
        assertEquals(ApiKeysScreen(inPane = true), details.beside(settings.rootRecord!!.key).screen)
    }

    private val details = OpenDetails()

    private fun inbox() = tab(InboxScreen)

    private fun tab(root: Screen) = TabStack(main = SaveableNavStack(root), side = null, sideShowing = mutableStateOf(false), opensOnMain = { false })

    private companion object {
        val PROFILE = CommunityInfoScreen("someone")
        val HOME = FeedScreen(isDefaultFeed = true)
        val KOTLIN = FeedScreen("kotlin")
        val ABOUT = CommunityInfoScreen("kotlin")
        val THREAD = MessageThreadScreen("t1")
        val POST = SettingsScreen // Any screen that isn't a feed.
    }
}
