package com.jassycliq.orbit.data.reddit

import com.jassycliq.orbit.core.model.ApiCredentials
import com.jassycliq.orbit.core.model.missingApiKeyService
import com.jassycliq.orbit.data.auth.AccessToken
import com.jassycliq.orbit.data.auth.AccessTokenProvider
import com.jassycliq.orbit.data.settings.AppearanceSettings
import com.jassycliq.orbit.data.settings.CommentSettings
import com.jassycliq.orbit.data.settings.FeedSettings
import com.jassycliq.orbit.data.settings.SettingsRepository
import com.jassycliq.orbit.data.source.NotSignedInException
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json

class RedditApiClientTest {
    private val requests = mutableListOf<String>()
    private val engine = MockEngine { request ->
        requests += request.url.toString()
        respond("""{"ok":true}""", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
    }

    private fun client(clientId: String, token: AccessToken?) =
        RedditApiClient(HttpClient(engine) { expectSuccess = false }, FakeTokens(token), FakeSettings(clientId), Json)

    @Test
    fun withoutClientIdFailsFastWithoutTouchingTheNetwork() = runTest {
        val api = client(clientId = "", token = null)
        val read = assertFailsWith<RedditClientIdMissingException> { api.get("/r/android/hot") }
        assertEquals("Reddit", read.missingApiKeyService())
        assertFailsWith<RedditClientIdMissingException> { api.post("/api/vote", mapOf("id" to "t3_a", "dir" to "1")) }
        assertTrue(requests.isEmpty())
    }

    @Test
    fun withClientIdReadsGoToOauthHost() = runTest {
        client(clientId = "abc", token = AccessToken("t", isUser = false)).get("/r/android/hot", mapOf("limit" to "1"))
        assertEquals(listOf("https://oauth.reddit.com/r/android/hot?limit=1&raw_json=1"), requests)
    }

    @Test
    fun signedOutWritesStillAskToSignIn() = runTest {
        val api = client(clientId = "abc", token = AccessToken("t", isUser = false))
        assertFailsWith<NotSignedInException> { api.post("/api/vote", mapOf("id" to "t3_a", "dir" to "1")) }
    }

    private class FakeTokens(private val token: AccessToken?) : AccessTokenProvider {
        override suspend fun currentToken(): AccessToken? = token
        override suspend fun invalidate(token: AccessToken) = Unit
    }

    private class FakeSettings(clientId: String) : SettingsRepository {
        override val credentials: Flow<ApiCredentials> = flowOf(ApiCredentials(redditClientId = clientId))
        override val appearance: Flow<AppearanceSettings> = flowOf(AppearanceSettings())
        override suspend fun updateCredentials(credentials: ApiCredentials) = Unit
        override val comments: Flow<CommentSettings> = flowOf(CommentSettings())
        override suspend fun updateAppearance(transform: (AppearanceSettings) -> AppearanceSettings) = Unit
        override suspend fun updateComments(transform: (CommentSettings) -> CommentSettings) = Unit
        override val feed: Flow<FeedSettings> = flowOf(FeedSettings())
        override suspend fun updateFeed(transform: (FeedSettings) -> FeedSettings) = Unit
    }
}
