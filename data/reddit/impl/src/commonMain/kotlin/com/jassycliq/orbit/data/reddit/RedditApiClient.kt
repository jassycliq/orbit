package com.jassycliq.orbit.data.reddit

import com.jassycliq.orbit.data.auth.AccessToken
import com.jassycliq.orbit.data.auth.AccessTokenProvider
import com.jassycliq.orbit.data.settings.SettingsRepository
import com.jassycliq.orbit.data.source.NotSignedInException
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.ktor.client.HttpClient
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.forms.submitForm
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.URLBuilder
import io.ktor.http.content.TextContent
import io.ktor.http.encodeURLParameter
import io.ktor.http.isSuccess
import io.ktor.http.parameters
import io.ktor.http.takeFrom
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

/**
 * Routes Reddit requests the way Apollo-Reborn does: oauth.reddit.com with a bearer token when one is
 * available, otherwise the keyless www.reddit.com `.json` endpoints (read-only). Always sends the user's
 * configured User-Agent, and retries once with a fresh token after a 401.
 */
@Inject
@SingleIn(AppScope::class)
internal class RedditApiClient(
    private val httpClient: HttpClient,
    private val tokens: AccessTokenProvider,
    private val settings: SettingsRepository,
    private val json: Json,
) {
    suspend fun get(path: String, query: Map<String, String?> = emptyMap()): JsonElement {
        val response = withToken(requireUser = false) { token, userAgent ->
            val url = buildUrl(path, query, keyless = token == null)
            httpClient.get(url) { headers(token, userAgent) }
        }
        return json.parseToJsonElement(response.bodyAsText())
    }

    suspend fun post(path: String, form: Map<String, String>): JsonElement {
        val response = withToken(requireUser = true) { token, userAgent ->
            httpClient.submitForm(
                url = OAUTH_HOST + path,
                formParameters = parameters { form.forEach { (k, v) -> append(k, v) } },
            ) { headers(token, userAgent) }
        }
        val body = response.bodyAsText()
        return if (body.isBlank()) json.parseToJsonElement("{}") else json.parseToJsonElement(body)
    }

    /** A signed-in request with a raw JSON body, for the `/api/v1/me/friends` style PUT/DELETE endpoints. */
    suspend fun sendJson(method: HttpMethod, path: String, body: String): JsonElement {
        val response = withToken(requireUser = true) { token, userAgent ->
            httpClient.request(OAUTH_HOST + path) {
                this.method = method
                headers(token, userAgent)
                setBody(TextContent(body, ContentType.Application.Json))
            }
        }
        val text = response.bodyAsText()
        return if (text.isBlank()) json.parseToJsonElement("{}") else json.parseToJsonElement(text)
    }

    /**
     * Follows HTTP redirects from [url] by hand (up to [MAX_REDIRECTS]) and returns where they end, without
     * downloading the final page. Share links answer with a 301 to the real permalink.
     */
    suspend fun resolveRedirects(url: String): String {
        val userAgent = settings.credentials.first().effectiveUserAgent()
        var current = url
        repeat(MAX_REDIRECTS) {
            val response = noRedirectClient.get(current) { header(HttpHeaders.UserAgent, userAgent) }
            val location = response.headers[HttpHeaders.Location]
            if (response.status.value !in 300..399 || location == null) {
                if (current != url) return current
                throw RedditApiException(response.status.value, "Reddit didn't say where this link goes.")
            }
            current = URLBuilder(current).takeFrom(location).buildString()
        }
        return current
    }

    private val noRedirectClient by lazy { httpClient.config { followRedirects = false } }

    suspend fun isSignedIn(): Boolean = tokens.currentToken()?.isUser == true

    private suspend fun withToken(
        requireUser: Boolean,
        request: suspend (token: AccessToken?, userAgent: String) -> HttpResponse,
    ): HttpResponse {
        val userAgent = settings.credentials.first().effectiveUserAgent()
        var token = tokens.currentToken()
        if (requireUser && token?.isUser != true) throw NotSignedInException()
        var response = request(token, userAgent)
        if (response.status == HttpStatusCode.Unauthorized && token != null) {
            tokens.invalidate(token)
            token = tokens.currentToken()
            response = request(token, userAgent)
        }
        if (!response.status.isSuccess()) {
            throw RedditApiException(response.status.value, "Reddit returned ${response.status.value} for this request.")
        }
        return response
    }

    private fun HttpRequestBuilder.headers(token: AccessToken?, userAgent: String) {
        header(HttpHeaders.UserAgent, userAgent)
        token?.let { header(HttpHeaders.Authorization, "Bearer ${it.value}") }
    }

    internal companion object {
        const val OAUTH_HOST = "https://oauth.reddit.com"
        const val KEYLESS_HOST = "https://www.reddit.com"
        const val MAX_REDIRECTS = 5

        fun buildUrl(path: String, query: Map<String, String?>, keyless: Boolean): String {
            val base = if (keyless) "$KEYLESS_HOST${path.trimEnd('/')}.json" else OAUTH_HOST + path
            val params = (query + ("raw_json" to "1"))
                .filterValues { it != null }
                .entries
                .joinToString("&") { (k, v) -> "$k=${v!!.encodeURLParameter()}" }
            return "$base?$params"
        }
    }
}

/** Reddit answered with an error; [message] is Reddit's own wording where it gave one. */
internal class RedditApiException(val status: Int, message: String) : IllegalStateException(message)
