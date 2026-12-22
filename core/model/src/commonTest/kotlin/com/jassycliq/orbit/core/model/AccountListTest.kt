package com.jassycliq.orbit.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AccountListTest {
    private val reddit = SourceAccount(SourceKind.Reddit, "", "jose")
    private val world = SourceAccount(SourceKind.Lemmy, "lemmy.world", "jose")
    private val ml = SourceAccount(SourceKind.Lemmy, "lemmy.ml", "jose")
    private val list = AccountList(listOf(world, reddit, ml), SourceKind.Lemmy, "lemmy.world", world)

    @Test
    fun mergeTouchesOnlyThatServicesInstance() {
        val merged = list.merge(SourceKind.Lemmy, "lemmy.world", listOf("jose", "alt"))
        assertEquals(listOf(world, reddit, ml, world.copy(username = "alt")), merged.accounts)
        assertEquals(world, merged.active)
    }

    @Test
    fun mergeDropsSignedOutAccounts() {
        val merged = list.merge(SourceKind.Lemmy, "lemmy.world", emptyList())
        assertEquals(listOf(reddit, ml), merged.accounts)
        assertNull(merged.active)
    }

    @Test
    fun findsAccountsOnAServerAsTyped() {
        assertTrue(list.accountsOn(SourceKind.Lemmy, "https://Lemmy.World/").isNotEmpty())
        assertTrue(list.accountsOn(SourceKind.Reddit, "").isNotEmpty())
        assertTrue(list.accountsOn(SourceKind.PieFed, "lemmy.world").isEmpty())
    }

    @Test
    fun moveKeepsEveryAccount() {
        assertEquals(listOf(reddit, ml, world), list.move(0, 5).accounts)
        assertEquals(list, list.move(9, 0))
    }
}
