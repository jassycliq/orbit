package com.jassycliq.orbit.data.lemmy

import com.jassycliq.orbit.core.model.Accounts
import com.jassycliq.orbit.core.model.AuthState
import com.jassycliq.orbit.core.model.SourceKind
import com.jassycliq.orbit.data.auth.AuthRepository
import com.jassycliq.orbit.data.auth.AuthorizationRequest
import com.jassycliq.orbit.data.source.SourceKey
import com.jassycliq.orbit.data.source.UnsupportedBySourceException
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import io.ktor.http.HttpMethod
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Lemmy sign-in: username (or email) and password, plus a 2FA code when the account has one, exchanged for a
 * token at `/user/login`. Accounts are kept per instance by [LemmySession].
 */
@Inject
@SingleIn(AppScope::class)
@ContributesIntoMap(AppScope::class, binding = binding<AuthRepository>())
@SourceKey(SourceKind.Lemmy)
internal class LemmyAuthRepository(
    private val api: LemmyApiClient,
    private val session: LemmySession,
    appScope: CoroutineScope,
) : AuthRepository {

    override val accounts: StateFlow<Accounts> = session.accounts

    override val authState: StateFlow<AuthState> = session.accounts
        .map { accounts -> accounts.active?.let(AuthState::SignedIn) ?: AuthState.SignedOut }
        .stateIn(appScope, SharingStarted.Eagerly, AuthState.SignedOut)

    override suspend fun beginAuthorization(): AuthorizationRequest = throw UnsupportedBySourceException("Browser sign-in")

    override suspend fun completeAuthorization(redirectUrl: String): Result<AuthState.SignedIn> =
        Result.failure(UnsupportedBySourceException("Browser sign-in"))

    override suspend fun signInWithPassword(username: String, password: String, twoFactorCode: String?): Result<AuthState.SignedIn> =
        resultOf {
            val base = api.baseUrl()
            val login = api.anonymous(
                HttpMethod.Post,
                "/user/login",
                buildJsonObject {
                    put("username_or_email", username.trim())
                    put("password", password)
                    twoFactorCode?.trim()?.takeIf { it.isNotEmpty() }?.let { put("totp_2fa_token", it) }
                },
            )
            val token = login.str("jwt") ?: throw LemmyApiException(400, login.str("error") ?: "incorrect_login")
            // The token alone doesn't say who you are; the site's my_user does (with the name's real casing).
            val person = api.anonymous(HttpMethod.Get, "/site", body = null, token = token)
                .obj("my_user")?.obj("local_user_view")?.obj("person")
            val name = person?.str("name") ?: username.trim()
            session.add(base, name, person?.long("id"), token)
            AuthState.SignedIn(name)
        }

    override suspend fun switchAccount(username: String) = session.switchTo(username)

    override suspend fun removeAccount(username: String) = session.remove(username)

    override suspend fun moveAccount(from: Int, to: Int) = session.move(from, to)

    override suspend fun signOut() {
        session.accounts.value.active?.let { session.remove(it) }
    }

    /** [runCatching] that lets cancellation through. */
    private inline fun <T> resultOf(block: () -> T): Result<T> = runCatching(block).onFailure { if (it is CancellationException) throw it }
}
