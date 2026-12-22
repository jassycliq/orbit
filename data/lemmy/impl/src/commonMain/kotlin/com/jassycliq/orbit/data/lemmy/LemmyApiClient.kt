package com.jassycliq.orbit.data.lemmy

import com.jassycliq.orbit.core.model.ApiKeyMissingException
import com.jassycliq.orbit.core.model.SourceRequirement
import com.jassycliq.orbit.data.source.AccountSession
import com.jassycliq.orbit.data.source.ActiveUserScope
import com.jassycliq.orbit.data.source.NotSignedInException
import com.jassycliq.orbit.data.source.SourceSession
import com.jassycliq.orbit.data.source.SourceSessionScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.ktor.client.HttpClient
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.header
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.content.TextContent
import io.ktor.http.encodeURLParameter
import io.ktor.http.isSuccess
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

/**
 * Sends requests to the session's instance's API ([LemmyDialect.apiPath]: Lemmy's `/api/v3`, PieFed's
 * `/api/alpha`) with whichever token it's given: signing in has none yet, and [LemmyApiClient] passes its account's.
 * Without an instance it fails fast with [LemmyInstanceMissingException], which screens show as the shared "set up
 * your source" state.
 */
@Inject
@SingleIn(SourceSessionScope::class)
internal class LemmyHttp(
    private val httpClient: HttpClient,
    private val session: SourceSession,
    private val json: Json,
) {
    /** Which Lemmy-family API this session's instance speaks. */
    val dialect: LemmyDialect = LemmyDialect.of(session.kind)

    /** The instance's base URL (`https://lemmy.world`), or null before one is picked. */
    val baseUrlOrNull: String? get() = session.instanceUrl

    fun baseUrl(): String = baseUrlOrNull ?: throw LemmyInstanceMissingException(dialect.serviceName)

    suspend fun send(
        method: HttpMethod,
        path: String,
        body: JsonObject?,
        query: Map<String, Any?> = emptyMap(),
        token: String? = null,
    ): JsonObject = checkNotNull(sendOrNull(method, path, body, query, token, failOnError = true))

    /** Like [send], but with [failOnError] off an error answer is null instead of an exception. */
    suspend fun sendOrNull(
        method: HttpMethod,
        path: String,
        body: JsonObject?,
        query: Map<String, Any?>,
        token: String?,
        failOnError: Boolean,
    ): JsonObject? {
        val response = httpClient.request(buildUrl(baseUrl(), dialect.apiPath, path, query)) {
            this.method = method
            headers(token)
            body?.let { setBody(TextContent(it.toString(), ContentType.Application.Json)) }
        }
        val text = response.bodyAsText()
        val parsed = runCatching { json.parseToJsonElement(text) as? JsonObject }.getOrNull()
        if (!response.status.isSuccess()) {
            if (!failOnError) return null
            throw LemmyApiException(response.status.value, parsed?.str("error") ?: parsed?.str("message"), dialect.serviceName)
        }
        return parsed ?: JsonObject(emptyMap())
    }

    private fun HttpRequestBuilder.headers(token: String?) {
        header(HttpHeaders.UserAgent, USER_AGENT)
        token?.let { header(HttpHeaders.Authorization, "Bearer $it") }
    }

    /** An error of this instance's, for answers that came back empty (`couldnt_find_post` and so on). */
    fun failure(status: Int, code: String): LemmyApiException = LemmyApiException(status, code, dialect.serviceName)

    internal companion object {
        const val USER_AGENT = "Orbit (Lemmy and PieFed client)"

        fun buildUrl(base: String, apiPath: String, path: String, query: Map<String, Any?>): String {
            val params = query.entries
                .filter { it.value != null }
                .joinToString("&") { (k, v) -> "$k=${v.toString().encodeURLParameter()}" }
            return "$base$apiPath$path" + if (params.isEmpty()) "" else "?$params"
        }
    }
}

/** One account's requests, with its token (so listings carry its votes and saves), or without one signed out. */
@Inject
@SingleIn(ActiveUserScope::class)
internal class LemmyApiClient(
    private val http: LemmyHttp,
    private val accounts: LemmySession,
    private val account: AccountSession,
) {
    val dialect: LemmyDialect get() = http.dialect

    val baseUrlOrNull: String? get() = http.baseUrlOrNull

    fun baseUrl(): String = http.baseUrl()

    fun mapper(): LemmyJson = LemmyJson(baseUrl())

    suspend fun token(): String? = account.username?.let { accounts.token(it) }

    suspend fun personId(): Long? = account.username?.let { accounts.personId(it) }

    suspend fun isSignedIn(): Boolean = token() != null

    suspend fun get(path: String, query: Map<String, Any?> = emptyMap()): JsonObject =
        http.send(HttpMethod.Get, path, body = null, query = query, token = token())

    /** Like [get], but null when Lemmy answers with an error (a missing post, say) instead of throwing. */
    suspend fun getOrNull(path: String, query: Map<String, Any?> = emptyMap()): JsonObject? =
        http.sendOrNull(HttpMethod.Get, path, body = null, query = query, token = token(), failOnError = false)

    /** A signed-in write. [method] is POST or PUT, as each Lemmy endpoint wants. */
    suspend fun write(path: String, body: JsonObject, method: HttpMethod = HttpMethod.Post): JsonObject =
        http.send(method, path, body, token = token() ?: throw NotSignedInException())

    fun failure(status: Int, code: String): LemmyApiException = http.failure(status, code)
}

/**
 * The instance answered with an error; [code] is its own error name (`incorrect_login`, `couldnt_find_post`…)
 * and [service] says which software (Lemmy or PieFed) answered.
 */
internal class LemmyApiException(val status: Int, val code: String?, service: String) :
    IllegalStateException(messageFor(status, code, service)) {
    private companion object {
        fun messageFor(status: Int, code: String?, service: String): String = when (code) {
            "incorrect_login" -> "Wrong username or password."
            "missing_totp_token" -> "This account uses two-factor authentication. Enter your 2FA code."
            "incorrect_totp_token" -> "That 2FA code didn't work."
            "email_not_verified" -> "Verify your email address on this instance first."
            "registration_application_pending", "registration_application_is_pending" -> "Your sign-up is still waiting for approval."
            "not_logged_in" -> "Sign in again: $service no longer accepts your login."
            null -> "$service returned $status for this request."
            else -> "$service said: $code"
        }
    }
}

/** No instance is set: nothing loads until one is entered in Settings › API keys. */
internal class LemmyInstanceMissingException(service: String) :
    ApiKeyMissingException(service, "Pick a $service instance in Settings › API keys.", SourceRequirement.InstanceUrl)
