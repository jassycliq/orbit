package com.jassycliq.orbit.data.auth

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.jassycliq.orbit.core.model.Accounts
import com.jassycliq.orbit.core.model.ApiCredentials
import com.jassycliq.orbit.core.model.AuthState
import com.jassycliq.orbit.core.model.SourceKind
import com.jassycliq.orbit.data.platform.SecretCipher
import com.jassycliq.orbit.data.platform.isEncryptedSecret
import com.jassycliq.orbit.data.platform.open
import com.jassycliq.orbit.data.settings.SettingsRepository
import com.jassycliq.orbit.data.source.SessionCoroutineScope
import com.jassycliq.orbit.data.source.SourceKey
import com.jassycliq.orbit.data.source.SourceSessionScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.ContributesIntoMap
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
import kotlinx.coroutines.CompletableDeferred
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
 * app-only `installed_client` grant used for browsing while signed out. Several accounts can be signed in;
 * each keeps its own tokens in the app DataStore under [AccountKeys], encrypted with [SecretCipher], and
 * requests use the active one.
 */
@OptIn(ExperimentalTime::class)
@SingleIn(SourceSessionScope::class)
@ContributesIntoMap(SourceSessionScope::class, binding = dev.zacsweers.metro.binding<AuthRepository>())
@SourceKey(SourceKind.Reddit)
@ContributesBinding(SourceSessionScope::class, binding = dev.zacsweers.metro.binding<AccessTokenProvider>())
internal class RedditAuthRepository(
    private val httpClient: HttpClient,
    private val dataStore: DataStore<Preferences>,
    private val settings: SettingsRepository,
    private val json: Json,
    private val cipher: SecretCipher,
    @SessionCoroutineScope sessionScope: CoroutineScope,
) : AuthRepository, AccessTokenProvider {

    private val mutex = Mutex()
    private val _accounts = MutableStateFlow(Accounts())
    override val accounts: StateFlow<Accounts> = _accounts.asStateFlow()
    private val _authState = MutableStateFlow<AuthState>(AuthState.SignedOut)
    override val authState: StateFlow<AuthState> = _authState.asStateFlow()

    private val loaded = CompletableDeferred<Unit>()

    override suspend fun awaitAccounts(): Accounts {
        loaded.await()
        return accounts.value
    }

    private var pendingState: String? = null

    /** The active account's access token, cached in memory; keyed by username so a switch never reuses it. */
    private var userToken: CachedToken? = null
    private var appToken: CachedToken? = null

    init {
        sessionScope.launch {
            mutex.withLock {
                // Old single-account tokens (plaintext or encrypted) move to per-account keys, sealed if needed.
                dataStore.edit { prefs ->
                    AccountKeys.migrateLegacy(prefs) { if (isEncryptedSecret(it)) it else cipher.encrypt(it) }
                }
                publish(AccountKeys.read(dataStore.data.first()))
            }
            loaded.complete(Unit)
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
        val expiresAt = expiryFrom(token.expiresIn)

        mutex.withLock {
            val updated = _accounts.value.add(username)
            dataStore.edit {
                it[AccountKeys.refresh(username)] = cipher.encrypt(refresh)
                it[AccountKeys.access(username)] = cipher.encrypt(access)
                it[AccountKeys.expiresAt(username)] = expiresAt
                AccountKeys.write(it, updated)
            }
            userToken = CachedToken(username, access, expiresAt)
            publish(updated)
        }
        pendingState = null
        AuthState.SignedIn(username)
    }

    override suspend fun switchAccount(username: String) = mutex.withLock {
        val updated = _accounts.value.switchTo(username)
        if (updated == _accounts.value) return@withLock
        dataStore.edit { AccountKeys.write(it, updated) }
        userToken = null
        publish(updated)
    }

    override suspend fun removeAccount(username: String) = mutex.withLock {
        val updated = _accounts.value.remove(username)
        dataStore.edit {
            AccountKeys.forget(it, username)
            AccountKeys.write(it, updated)
        }
        if (userToken?.username.equals(username, ignoreCase = true) || updated.active != _accounts.value.active) {
            userToken = null
        }
        publish(updated)
    }

    override suspend fun moveAccount(from: Int, to: Int) = mutex.withLock {
        val updated = _accounts.value.move(from, to)
        dataStore.edit { AccountKeys.write(it, updated) }
        publish(updated)
    }

    override suspend fun signOut() {
        val active = _accounts.value.active ?: return
        removeAccount(active)
    }

    override suspend fun currentToken(): AccessToken? = mutex.withLock {
        val creds = settings.credentials.first()
        if (!creds.hasRedditClient) return@withLock null
        userAccessToken(creds)?.let { return@withLock AccessToken(it, isUser = true) }
        appAccessToken(creds)?.let { AccessToken(it, isUser = false) }
    }

    override suspend fun invalidate(token: AccessToken): Unit = mutex.withLock {
        if (token.isUser) {
            val username = userToken?.username ?: _accounts.value.active
            userToken = null
            if (username != null) {
                dataStore.edit { it.remove(AccountKeys.access(username)); it.remove(AccountKeys.expiresAt(username)) }
            }
        } else {
            appToken = null
        }
    }

    private fun publish(accounts: Accounts) {
        _accounts.value = accounts
        _authState.value = accounts.active?.let(AuthState::SignedIn) ?: AuthState.SignedOut
    }

    private suspend fun userAccessToken(creds: ApiCredentials): String? {
        val username = _accounts.value.active ?: return null
        userToken?.takeIf { it.username == username && it.isFresh() }?.let { return it.value }
        val prefs = dataStore.data.first()
        val refresh = cipher.open(prefs[AccountKeys.refresh(username)]) ?: return null
        val stored = cipher.open(prefs[AccountKeys.access(username)])
        val storedExpiry = prefs[AccountKeys.expiresAt(username)] ?: 0
        if (stored != null && CachedToken(username, stored, storedExpiry).isFresh()) {
            return stored.also { userToken = CachedToken(username, stored, storedExpiry) }
        }
        val response = runCatching {
            requestToken(creds, "grant_type" to "refresh_token", "refresh_token" to refresh)
        }.getOrNull()
        val access = response?.accessToken
        if (access == null) {
            // Refresh token revoked (e.g. the client id was rotated): drop this account.
            if (response?.error != null) {
                val updated = _accounts.value.remove(username)
                dataStore.edit {
                    AccountKeys.forget(it, username)
                    AccountKeys.write(it, updated)
                }
                publish(updated)
            }
            return null
        }
        val expiresAt = expiryFrom(response.expiresIn)
        userToken = CachedToken(username, access, expiresAt)
        dataStore.edit {
            it[AccountKeys.access(username)] = cipher.encrypt(access)
            it[AccountKeys.expiresAt(username)] = expiresAt
            response.refreshToken?.let { r -> it[AccountKeys.refresh(username)] = cipher.encrypt(r) }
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
        appToken = CachedToken(null, access, expiryFrom(response.expiresIn))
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

    private inner class CachedToken(val username: String?, val value: String, val expiresAtSeconds: Long) {
        // Refresh a minute early so in-flight requests don't race the expiry.
        fun isFresh(): Boolean = nowSeconds() < expiresAtSeconds - 60
    }

    private companion object {
        val DEVICE_ID = stringPreferencesKey("auth_device_id")

        private const val ALPHABET = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"

        fun randomString(length: Int): String = buildString { repeat(length) { append(ALPHABET[Random.nextInt(ALPHABET.length)]) } }
    }
}
