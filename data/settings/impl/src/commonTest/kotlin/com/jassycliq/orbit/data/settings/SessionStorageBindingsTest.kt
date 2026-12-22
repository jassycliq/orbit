package com.jassycliq.orbit.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.jassycliq.orbit.core.model.SourceKind
import com.jassycliq.orbit.data.source.AccountSession
import com.jassycliq.orbit.data.source.SourceSession
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class SessionStorageBindingsTest {
    @Test
    fun eachLemmyInstanceGetsASafeFileOfItsOwn() {
        assertEquals("source-lemmy@lemmy.world.preferences_pb", SessionStorageBindings.sessionFileName("lemmy@lemmy.world"))
        assertEquals("source-lemmy@host_8536.preferences_pb", SessionStorageBindings.sessionFileName("lemmy@host:8536"))
        assertEquals("source-lemmy@.._.._x.preferences_pb", SessionStorageBindings.sessionFileName("lemmy@../../x"))
    }

    @Test
    fun eachAccountGetsAFileOfItsOwn() {
        fun file(session: SourceSession, name: String) = AccountStorageBindings.accountFileName(AccountSession(session, name))
        assertEquals("account-reddit@jose.preferences_pb", file(SourceSession(SourceKind.Reddit, null), "Jose"))
        assertEquals("account-lemmy@lemmy.world@jose.preferences_pb", file(SourceSession(SourceKind.Lemmy, "lemmy@lemmy.world"), "jose"))
    }

    /** Data from before accounts had their own stores goes to the first one opened, and only to that one. */
    @Test
    fun theFirstAccountTakesOverTheServersData() = runTest {
        val token = stringPreferencesKey("some_token")
        val server = MemoryDataStore()
        server.edit { it[token] = "secret" }
        DataStoreReadHistoryRepository(server).markRead("a")
        DataStoreCommunityPrefsRepository(server).setFavorite("kotlin", favorite = true)

        val first = migrated(server, "jose")
        assertEquals(listOf("a"), DataStoreReadHistoryRepository(first).readPostIds.first())
        assertEquals(listOf("kotlin"), DataStoreCommunityPrefsRepository(first).favorites.first())
        assertNull(first.data.first()[token])

        val second = migrated(server, "alt")
        assertEquals(emptyList(), DataStoreReadHistoryRepository(second).readPostIds.first())
        // Still there for browsing signed out.
        assertEquals(listOf("a"), DataStoreReadHistoryRepository(server).readPostIds.first())
    }

    private suspend fun migrated(server: DataStore<Preferences>, username: String): DataStore<Preferences> {
        val migration = TakeOverSourceData(server, username)
        val store = MemoryDataStore()
        if (migration.shouldMigrate(store.data.first())) {
            store.updateData { migration.migrate(it) }
            migration.cleanUp()
        }
        return store
    }

    private class MemoryDataStore : DataStore<Preferences> {
        override val data = MutableStateFlow(emptyPreferences())
        override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences =
            transform(data.value).also { data.value = it }
    }
}
