package com.jassycliq.orbit.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AccountsTest {
    @Test
    fun addingMakesTheAccountActiveAndKeepsOrder() {
        val accounts = Accounts().add("alice").add("bob")
        assertEquals(listOf("alice", "bob"), accounts.usernames)
        assertEquals("bob", accounts.active)
    }

    @Test
    fun reAddingIsCaseInsensitiveAndKeepsPosition() {
        val accounts = Accounts().add("alice").add("bob").add("ALICE")
        assertEquals(listOf("ALICE", "bob"), accounts.usernames)
        assertEquals("ALICE", accounts.active)
    }

    @Test
    fun switchingUsesTheStoredCasingAndIgnoresUnknownNames() {
        val accounts = Accounts().add("Alice").add("bob")
        assertEquals("Alice", accounts.switchTo("alice").active)
        assertEquals(accounts, accounts.switchTo("carol"))
    }

    @Test
    fun removingTheActiveAccountFallsBackToTheFirst() {
        val accounts = Accounts().add("alice").add("bob").add("carol").switchTo("bob")
        val removed = accounts.remove("bob")
        assertEquals(listOf("alice", "carol"), removed.usernames)
        assertEquals("alice", removed.active)
    }

    @Test
    fun removingAnotherAccountKeepsTheActiveOne() {
        val accounts = Accounts().add("alice").add("bob")
        assertEquals("bob", accounts.remove("alice").active)
    }

    @Test
    fun removingTheLastAccountSignsOut() {
        val accounts = Accounts().add("alice").remove("alice")
        assertTrue(accounts.isEmpty)
        assertNull(accounts.active)
    }

    @Test
    fun moveReorders() {
        val accounts = Accounts().add("a").add("b").add("c")
        assertEquals(listOf("c", "a", "b"), accounts.move(2, 0).usernames)
        assertEquals(listOf("b", "c", "a"), accounts.move(0, 9).usernames)
        assertEquals(accounts, accounts.move(5, 0))
    }

    @Test
    fun ownProfileShowsPrivateSections() {
        assertEquals(
            listOf(ProfileSection.Overview, ProfileSection.Posts, ProfileSection.Comments),
            ProfileSection.visibleFor(isSelf = false),
        )
        assertEquals(ProfileSection.entries, ProfileSection.visibleFor(isSelf = true))
    }

    @Test
    fun friendsAndRecentlyReadAreNotUserListings() {
        assertEquals(
            listOf(ProfileSection.Friends, ProfileSection.RecentlyRead),
            ProfileSection.entries.filterNot { it.isUserListing },
        )
    }
}
