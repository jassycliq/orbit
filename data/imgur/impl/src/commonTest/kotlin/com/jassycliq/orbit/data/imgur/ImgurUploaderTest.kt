package com.jassycliq.orbit.data.imgur

import com.jassycliq.orbit.core.model.ApiCredentials
import com.jassycliq.orbit.core.model.PickedImage
import com.jassycliq.orbit.data.settings.AppearanceSettings
import com.jassycliq.orbit.data.settings.CommentSettings
import com.jassycliq.orbit.data.settings.FeedSettings
import com.jassycliq.orbit.data.settings.SettingsRepository
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json

class ImgurUploaderTest {
    private val json = Json { ignoreUnknownKeys = true }
    private val image = PickedImage(byteArrayOf(1, 2, 3), "cat.jpg", "image/jpeg")

    @Test
    fun uploadsWithClientIdAndReturnsLink() = runTest {
        var auth: String? = null
        val engine = MockEngine { request ->
            auth = request.headers[HttpHeaders.Authorization]
            respond(
                """{"data":{"id":"abc","link":"https://i.imgur.com/abc.jpg"},"success":true,"status":200}""",
                HttpStatusCode.OK,
                headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        val uploader = ImgurUploader(HttpClient(engine), FakeSettings("my-id"), json)
        assertEquals("https://i.imgur.com/abc.jpg", uploader.upload(image))
        assertEquals("Client-ID my-id", auth)
    }

    @Test
    fun missingKeyFailsBeforeAnyRequest() = runTest {
        val engine = MockEngine { error("should not be called") }
        val uploader = ImgurUploader(HttpClient(engine), FakeSettings(""), json)
        assertFailsWith<ImgurKeyMissingException> { uploader.upload(image) }
    }

    @Test
    fun explainsErrors() = runTest {
        val engine = MockEngine {
            respond("""{"data":{"error":"Bad client"},"success":false,"status":403}""", HttpStatusCode.Forbidden)
        }
        val uploader = ImgurUploader(HttpClient(engine) { expectSuccess = false }, FakeSettings("bad"), json)
        val e = assertFailsWith<ImgurUploadException> { uploader.upload(image) }
        assertEquals("Imgur didn't accept your client ID. Check it in Settings › API keys.", e.message)

        val generic = assertFailsWith<ImgurUploadException> {
            ImgurUploader.parseLink(json.parseToJsonElement("""{"data":{"error":{"message":"File type invalid"}}}"""), HttpStatusCode.BadRequest)
        }
        assertEquals("Imgur: File type invalid", generic.message)
    }

    private class FakeSettings(imgur: String) : SettingsRepository {
        override val credentials: Flow<ApiCredentials> = MutableStateFlow(ApiCredentials(imgurClientId = imgur))
        override val appearance: Flow<AppearanceSettings> = flowOf(AppearanceSettings())
        override suspend fun updateCredentials(credentials: ApiCredentials) = Unit
        override val comments: Flow<CommentSettings> = flowOf(CommentSettings())
        override suspend fun updateAppearance(transform: (AppearanceSettings) -> AppearanceSettings) = Unit
        override suspend fun updateComments(transform: (CommentSettings) -> CommentSettings) = Unit
        override val feed: Flow<FeedSettings> = flowOf(FeedSettings())
        override suspend fun updateFeed(transform: (FeedSettings) -> FeedSettings) = Unit
    }
}
