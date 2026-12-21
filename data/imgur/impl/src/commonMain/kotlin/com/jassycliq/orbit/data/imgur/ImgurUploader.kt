package com.jassycliq.orbit.data.imgur

import com.jassycliq.orbit.core.model.PickedImage
import com.jassycliq.orbit.data.settings.SettingsRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.ktor.client.HttpClient
import io.ktor.client.request.forms.formData
import io.ktor.client.request.forms.submitFormWithBinaryData
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
internal class ImgurUploader(
    private val httpClient: HttpClient,
    private val settings: SettingsRepository,
    private val json: Json,
) : ImageUploader {

    override suspend fun upload(image: PickedImage): String {
        val clientId = settings.credentials.first().imgurClientId.trim()
        if (clientId.isBlank()) throw ImgurKeyMissingException()
        val response = httpClient.submitFormWithBinaryData(
            url = UPLOAD_URL,
            formData = formData {
                append(
                    "image",
                    image.bytes,
                    Headers.build {
                        append(HttpHeaders.ContentType, image.mimeType)
                        append(HttpHeaders.ContentDisposition, "filename=\"${image.fileName.replace("\"", "")}\"")
                    },
                )
                append("type", "file")
            },
        ) {
            header(HttpHeaders.Authorization, "Client-ID $clientId")
        }
        val body = runCatching { json.parseToJsonElement(response.bodyAsText()) }.getOrNull()
        return parseLink(body, response.status)
    }

    internal companion object {
        const val UPLOAD_URL = "https://api.imgur.com/3/image"

        fun parseLink(body: JsonElement?, status: HttpStatusCode): String {
            val data = (body as? JsonObject)?.get("data") as? JsonObject
            val link = (data?.get("link") as? JsonPrimitive)?.contentOrNull
            if (status.value in 200..299 && link != null) return link
            throw ImgurUploadException(
                when (status) {
                    HttpStatusCode.Unauthorized, HttpStatusCode.Forbidden -> "Imgur didn't accept your client ID. Check it in Settings › API keys."
                    HttpStatusCode.TooManyRequests -> "Imgur's upload limit was reached. Try again later."
                    HttpStatusCode.PayloadTooLarge -> "That image is too big for Imgur."
                    else -> errorMessage(data) ?: "Imgur couldn't upload the image (${status.value})."
                },
            )
        }

        /** `data.error` is a string, or an object with a `message`. */
        private fun errorMessage(data: JsonObject?): String? = when (val error = data?.get("error")) {
            is JsonPrimitive -> error.contentOrNull
            is JsonObject -> (error["message"] as? JsonPrimitive)?.contentOrNull
            else -> null
        }?.let { "Imgur: $it" }
    }
}
