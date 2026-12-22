package com.jassycliq.orbit.data.reddit

import com.jassycliq.orbit.core.model.ApiKeyMissingException
import com.jassycliq.orbit.data.auth.AccessToken
import com.jassycliq.orbit.data.auth.AccessTokenProvider
import com.jassycliq.orbit.data.settings.SettingsRepository
import com.jassycliq.orbit.data.source.AccountSession
import com.jassycliq.orbit.data.source.ActiveUserScope
import com.jassycliq.orbit.data.source.NotSignedInException
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.ktor.client.HttpClient
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.forms.FormDataContent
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
 * Sends Reddit requests to oauth.reddit.com with this account's token, or an app-only token when signed out.
 * Without a client id it fails fast with [RedditClientIdMissingException]: Reddit blocks the keyless
 * www.reddit.com `.json` endpoints Apollo-Reborn fell back to (403 since May 2026). Always sends the user's
 * configured User-Agent, and retries once with a fresh token after a 401.
 */
@Inject
@SingleIn(ActiveUserScope::class)
internal class RedditApiClient(
    private val httpClient: HttpClient,
    private val account: AccountSession,
    private val tokens: AccessTokenProvider,
    private val settings: SettingsRepository,
    private val json: Json,
) {
    suspend fun get(path: String, query: Map<String, String?> = emptyMap()): JsonElement {
        val response = withToken(requireUser = false) { token, userAgent ->
            httpClient.get(buildUrl(path, query)) { headers(token, userAgent) }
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

    /** A signed-in form request with another verb (PUT/DELETE), for `/api/multi` style endpoints. */
    suspend fun sendForm(method: HttpMethod, path: String, form: Map<String, String> = emptyMap()): JsonElement {
        val response = withToken(requireUser = true) { token, userAgent ->
            httpClient.request(OAUTH_HOST + path) {
                this.method = method
                headers(token, userAgent)
                if (form.isNotEmpty()) setBody(FormDataContent(parameters { form.forEach { (k, v) -> append(k, v) } }))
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

    suspend fun isSignedIn(): Boolean = tokens.currentToken(account.username)?.isUser == true

    /** The signed-in user's current access token, to key per-account caches on (null signed out). */
    suspend fun userToken(): String? = tokens.currentToken(account.username)?.takeIf { it.isUser }?.value

    private suspend fun withToken(
        requireUser: Boolean,
        request: suspend (token: AccessToken?, userAgent: String) -> HttpResponse,
    ): HttpResponse {
        val credentials = settings.credentials.first()
        if (!credentials.hasRedditClient) throw RedditClientIdMissingException()
        val userAgent = credentials.effectiveUserAgent()
        var token = tokens.currentToken(account.username)
        if (requireUser && token?.isUser != true) throw NotSignedInException()
        if (token == null) throw RedditApiException(HttpStatusCode.Unauthorized.value, "Couldn't get a Reddit token. Check your client ID in Settings › API keys.")
        var response = request(token, userAgent)
        if (response.status == HttpStatusCode.Unauthorized && token != null) {
            tokens.invalidate(token)
            token = tokens.currentToken(account.username)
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
        const val MAX_REDIRECTS = 5

        fun buildUrl(path: String, query: Map<String, String?>): String {
            val base = OAUTH_HOST + path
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

/**
 * No Reddit client id is configured. Reddit closed its keyless `.json` endpoints (May 2026) and RSS
 * (November 2026), so nothing on Reddit works without one; screens show a pointer to Settings › API keys.
 * Matches [RedditRepositoryImpl.status] reporting `NotConfigured([ClientId])`.
 */
internal class RedditClientIdMissingException :
    ApiKeyMissingException("Reddit", "Add a Reddit client ID in Settings › API keys to use Reddit.")
