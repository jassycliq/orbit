package com.jassycliq.orbit.data.auth

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.jassycliq.orbit.core.model.ApiCredentials
import com.jassycliq.orbit.core.model.AuthState
import com.jassycliq.orbit.data.platform.SecretCipher
import com.jassycliq.orbit.data.platform.encryptLegacySecrets
import com.jassycliq.orbit.data.platform.open
import com.jassycliq.orbit.data.settings.SettingsRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.ktor.client.HttpClient
import io.ktor.client.request.forms.submitForm
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess
import io.ktor.http.parameters
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.random.Random
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json

/**
 * Reddit OAuth2 for an "installed app" (no client secret). Handles the user code flow, refresh, and the
 * app-only `installed_client` grant used for browsing while signed out. Tokens live in the app DataStore,
 * encrypted with [SecretCipher].
 */
@OptIn(ExperimentalTime::class)
@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class, binding = dev.zacsweers.metro.binding<AuthRepository>())
@ContributesBinding(AppScope::class, binding = dev.zacsweers.metro.binding<AccessTokenProvider>())
internal class RedditAuthRepository(
    private val httpClient: HttpClient,
    private val dataStore: DataStore<Preferences>,
    private val settings: SettingsRepository,
    private val json: Json,
    private val cipher: SecretCipher,
    appScope: CoroutineScope,
) : AuthRepository, AccessTokenProvider {

    private val mutex = Mutex()
    private val _authState = MutableStateFlow<AuthState>(AuthState.SignedOut)
    override val authState: StateFlow<AuthState> = _authState.asStateFlow()

    private var pendingState: String? = null
    private var userToken: CachedToken? = null
    private var appToken: CachedToken? = null

    init {
        appScope.launch {
            // Tokens saved before encryption existed are re-written encrypted.
            runCatching { dataStore.encryptLegacySecrets(cipher, SECRET_KEYS) }
            val prefs = dataStore.data.first()
            val username = prefs[USERNAME]
            if (username != null && cipher.open(prefs[REFRESH_TOKEN]) != null) {
                _authState.value = AuthState.SignedIn(username)
            }
        }
    }

    override suspend fun beginAuthorization(): AuthorizationRequest {
        val creds = settings.credentials.first()
        if (!creds.hasRedditClient) {
            throw MissingApiKeyException("Add your Reddit client ID in Settings › API keys to sign in.")
        }
        val state = randomString(24)
        pendingState = state
        return AuthorizationRequest(
            url = OAuthUrls.authorizeUrl(creds.redditClientId, creds.redditRedirectUri, state),
            redirectUri = creds.redditRedirectUri,
            state = state,
        )
    }

    override suspend fun completeAuthorization(redirectUrl: String): Result<AuthState.SignedIn> = runCatching {
        val params = OAuthUrls.redirectParams(redirectUrl)
        params["error"]?.let { error("Reddit returned: $it") }
        val code = params["code"] ?: error("That URL has no authorization code in it.")
        val expected = pendingState
        if (expected != null && params["state"] != expected) error("Sign-in state didn't match. Try again.")

        val creds = settings.credentials.first()
        val token = requestToken(
            creds,
            "grant_type" to "authorization_code",
            "code" to code,
            "redirect_uri" to creds.redditRedirectUri,
        )
        val access = token.accessToken ?: error(token.error ?: "No access token returned.")
        val refresh = token.refreshToken ?: error("Reddit didn't return a refresh token.")
        val username = fetchUsername(access, creds)

        mutex.withLock {
            userToken = CachedToken(access, expiryFrom(token.expiresIn))
            dataStore.edit {
                it[REFRESH_TOKEN] = cipher.encrypt(refresh)
                it[ACCESS_TOKEN] = cipher.encrypt(access)
                it[EXPIRES_AT] = expiryFrom(token.expiresIn)
                it[USERNAME] = username
            }
        }
        pendingState = null
        AuthState.SignedIn(username).also { _authState.value = it }
    }

    override suspend fun signOut() {
        mutex.withLock {
            userToken = null
            dataStore.edit {
                it.remove(REFRESH_TOKEN)
                it.remove(ACCESS_TOKEN)
                it.remove(EXPIRES_AT)
                it.remove(USERNAME)
            }
        }
        _authState.value = AuthState.SignedOut
    }

    override suspend fun currentToken(): AccessToken? = mutex.withLock {
        val creds = settings.credentials.first()
        if (!creds.hasRedditClient) return@withLock null
        userAccessToken(creds)?.let { return@withLock AccessToken(it, isUser = true) }
        appAccessToken(creds)?.let { AccessToken(it, isUser = false) }
    }

    override suspend fun invalidate(token: AccessToken): Unit = mutex.withLock {
        if (token.isUser) {
            userToken = null
            dataStore.edit { it.remove(ACCESS_TOKEN); it.remove(EXPIRES_AT) }
        } else {
            appToken = null
        }
    }

    private suspend fun userAccessToken(creds: ApiCredentials): String? {
        userToken?.takeIf { it.isFresh() }?.let { return it.value }
        val prefs = dataStore.data.first()
        val refresh = cipher.open(prefs[REFRESH_TOKEN]) ?: return null
        val stored = cipher.open(prefs[ACCESS_TOKEN])
        val storedExpiry = prefs[EXPIRES_AT] ?: 0
        if (stored != null && CachedToken(stored, storedExpiry).isFresh()) {
            return stored.also { userToken = CachedToken(stored, storedExpiry) }
        }
        val response = runCatching {
            requestToken(creds, "grant_type" to "refresh_token", "refresh_token" to refresh)
        }.getOrNull()
        val access = response?.accessToken
        if (access == null) {
            // Refresh token revoked (e.g. the client id was rotated): treat as signed out.
            if (response?.error != null) {
                dataStore.edit { it.remove(REFRESH_TOKEN); it.remove(USERNAME) }
                _authState.value = AuthState.SignedOut
            }
            return null
        }
        val expiresAt = expiryFrom(response.expiresIn)
        userToken = CachedToken(access, expiresAt)
        dataStore.edit {
            it[ACCESS_TOKEN] = cipher.encrypt(access)
            it[EXPIRES_AT] = expiresAt
            response.refreshToken?.let { r -> it[REFRESH_TOKEN] = cipher.encrypt(r) }
        }
        return access
    }

    private suspend fun appAccessToken(creds: ApiCredentials): String? {
        appToken?.takeIf { it.isFresh() }?.let { return it.value }
        val deviceId = dataStore.data.first()[DEVICE_ID] ?: randomString(30).also { id ->
            dataStore.edit { it[DEVICE_ID] = id }
        }
        val response = runCatching {
            requestToken(creds, "grant_type" to OAuthUrls.INSTALLED_CLIENT_GRANT, "device_id" to deviceId)
        }.getOrNull()
        val access = response?.accessToken ?: return null
        appToken = CachedToken(access, expiryFrom(response.expiresIn))
        return access
    }

    @OptIn(ExperimentalEncodingApi::class)
    private suspend fun requestToken(creds: ApiCredentials, vararg form: Pair<String, String>): TokenResponse {
        val basic = Base64.encode("${creds.redditClientId}:".encodeToByteArray())
        val response = httpClient.submitForm(
            url = OAuthUrls.ACCESS_TOKEN,
            formParameters = parameters { form.forEach { (k, v) -> append(k, v) } },
        ) {
            header(HttpHeaders.Authorization, "Basic $basic")
            header(HttpHeaders.UserAgent, creds.effectiveUserAgent())
        }
        val body = response.bodyAsText()
        if (!response.status.isSuccess()) error("Token request failed (${response.status.value}): $body")
        return json.decodeFromString(TokenResponse.serializer(), body)
    }

    private suspend fun fetchUsername(access: String, creds: ApiCredentials): String {
        val response = httpClient.get(OAuthUrls.ME) {
            header(HttpHeaders.Authorization, "Bearer $access")
            header(HttpHeaders.UserAgent, creds.effectiveUserAgent())
        }
        return json.decodeFromString(MeResponse.serializer(), response.bodyAsText()).name
    }

    private fun nowSeconds(): Long = Clock.System.now().epochSeconds

    private fun expiryFrom(expiresIn: Long): Long = nowSeconds() + expiresIn

    private inner class CachedToken(val value: String, val expiresAtSeconds: Long) {
        // Refresh a minute early so in-flight requests don't race the expiry.
        fun isFresh(): Boolean = nowSeconds() < expiresAtSeconds - 60
    }

    private companion object {
        val REFRESH_TOKEN = stringPreferencesKey("auth_refresh_token")
        val ACCESS_TOKEN = stringPreferencesKey("auth_access_token")
        val EXPIRES_AT = longPreferencesKey("auth_expires_at")
        val USERNAME = stringPreferencesKey("auth_username")
        val DEVICE_ID = stringPreferencesKey("auth_device_id")

        /** Stored encrypted via [SecretCipher]. Username and device id are not secrets. */
        val SECRET_KEYS = listOf(REFRESH_TOKEN, ACCESS_TOKEN)

        private const val ALPHABET = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"

        fun randomString(length: Int): String = buildString { repeat(length) { append(ALPHABET[Random.nextInt(ALPHABET.length)]) } }
    }
}
