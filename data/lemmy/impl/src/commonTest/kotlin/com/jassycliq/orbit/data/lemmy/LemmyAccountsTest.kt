package com.jassycliq.orbit.data.lemmy

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.jassycliq.orbit.core.model.SourceKind
import com.jassycliq.orbit.data.platform.SecretCipher
import com.jassycliq.orbit.data.source.AccountSession
import com.jassycliq.orbit.data.source.NotSignedInException
import com.jassycliq.orbit.data.source.SourceSession
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

class LemmyAccountsTest {
    private val sent = mutableListOf<String?>()
    private val engine = MockEngine { request ->
        sent += request.headers[HttpHeaders.Authorization]
        respond("{}")
    }
    private val server = SourceSession(SourceKind.Lemmy, "lemmy@lemmy.world", "https://lemmy.world")

    /** Each account's requests carry its own token, whichever account is active by the time they're sent. */
    @Test
    fun requestsUseTheTokenOfTheAccountThatMadeThem() = runTest {
        val store = MemoryDataStore()
        val accounts = LemmySession(server, store, store, PlainText, Json, backgroundScope)
        accounts.add("Jose", personId = 1, token = "jose-token")
        accounts.add("alt", personId = 2, token = "alt-token")
        val http = LemmyHttp(HttpClient(engine), server, Json)
        fun client(username: String?) = LemmyApiClient(http, accounts, AccountSession(server, username))

        client("Jose").write("/post/like", EMPTY)
        client("alt").write("/post/like", EMPTY)
        client(null).get("/post/list")
        assertEquals(listOf("Bearer jose-token", "Bearer alt-token", null), sent)
        assertEquals(1L, client("Jose").personId())

        // Signed out while a screen of its still had something to send: it isn't sent as the other account.
        accounts.remove("Jose")
        assertFailsWith<NotSignedInException> { client("Jose").write("/post/like", EMPTY) }
    }

    private object PlainText : SecretCipher {
        override fun encrypt(plaintext: String): String = plaintext
        override fun decrypt(stored: String): String? = stored
    }

    private class MemoryDataStore : DataStore<Preferences> {
        override val data = MutableStateFlow(emptyPreferences())
        override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences =
            transform(data.value).also { data.value = it }
    }

    private companion object {
        val EMPTY = JsonObject(emptyMap())
    }
}
