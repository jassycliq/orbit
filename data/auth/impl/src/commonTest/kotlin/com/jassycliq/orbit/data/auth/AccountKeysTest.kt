package com.jassycliq.orbit.data.auth

import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import com.jassycliq.orbit.core.model.Accounts
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AccountKeysTest {
    @Test
    fun legacySingleAccountMigratesToPerAccountKeys() {
        val prefs = mutablePreferencesOf(
            stringPreferencesKey("auth_username") to "Alice",
            stringPreferencesKey("auth_refresh_token") to "refresh",
            stringPreferencesKey("auth_access_token") to "access",
            longPreferencesKey("auth_expires_at") to 42L,
        )
        AccountKeys.migrateLegacy(prefs) { "sealed:$it" }

        assertEquals(Accounts(listOf("Alice"), "Alice"), AccountKeys.read(prefs))
        assertEquals("sealed:refresh", prefs[AccountKeys.refresh("alice")])
        assertEquals("sealed:access", prefs[AccountKeys.access("ALICE")])
        assertEquals(42L, prefs[AccountKeys.expiresAt("Alice")])
        assertNull(prefs[stringPreferencesKey("auth_username")])
        assertNull(prefs[stringPreferencesKey("auth_refresh_token")])
    }

    @Test
    fun roundTripsOrderAndActiveAccount() {
        val prefs = mutablePreferencesOf()
        val accounts = Accounts(listOf("bob", "alice"), "alice")
        accounts.usernames.forEach { prefs[AccountKeys.refresh(it)] = "token-$it" }
        AccountKeys.write(prefs, accounts)
        assertEquals(accounts, AccountKeys.read(prefs))
    }

    @Test
    fun accountsWithoutTokensAreDropped() {
        val prefs = mutablePreferencesOf()
        prefs[AccountKeys.refresh("bob")] = "token"
        AccountKeys.write(prefs, Accounts(listOf("alice", "bob"), "alice"))
        assertEquals(Accounts(listOf("bob"), "bob"), AccountKeys.read(prefs))
    }

    @Test
    fun forgettingRemovesTheTokens() {
        val prefs = mutablePreferencesOf()
        prefs[AccountKeys.refresh("bob")] = "r"
        prefs[AccountKeys.access("bob")] = "a"
        prefs[AccountKeys.expiresAt("bob")] = 1L
        AccountKeys.forget(prefs, "Bob")
        assertNull(prefs[AccountKeys.refresh("bob")])
        assertNull(prefs[AccountKeys.access("bob")])
        assertNull(prefs[AccountKeys.expiresAt("bob")])
    }
}
