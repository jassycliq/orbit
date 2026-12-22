package com.jassycliq.orbit.data.lemmy

import com.jassycliq.orbit.core.coroutines.runSuspendCatching
import com.jassycliq.orbit.core.model.Accounts
import com.jassycliq.orbit.core.model.AuthState
import com.jassycliq.orbit.core.model.SourceKind
import com.jassycliq.orbit.data.auth.AuthRepository
import com.jassycliq.orbit.data.auth.AuthorizationRequest
import com.jassycliq.orbit.data.source.SessionCoroutineScope
import com.jassycliq.orbit.data.source.SourceSessionScope
import com.jassycliq.orbit.data.source.UnsupportedBySourceException
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.ktor.http.HttpMethod
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Lemmy sign-in: username (or email) and password, plus a 2FA code when the account has one, exchanged for a
 * token at `/user/login`. Each instance has its own session graph, so [LemmySession] holds only its accounts.
 */
@Inject
@SingleIn(SourceSessionScope::class)
internal class LemmyAuthRepository(
    private val http: LemmyHttp,
    private val session: LemmySession,
    @SessionCoroutineScope sessionScope: CoroutineScope,
) : AuthRepository {

    override val accounts: StateFlow<Accounts> = session.accounts

    override suspend fun awaitAccounts(): Accounts = session.awaitAccounts()

    override val authState: StateFlow<AuthState> = session.accounts
        .map { accounts -> accounts.active?.let(AuthState::SignedIn) ?: AuthState.SignedOut }
        .stateIn(sessionScope, SharingStarted.Eagerly, AuthState.SignedOut)

    override suspend fun beginAuthorization(): AuthorizationRequest = throw UnsupportedBySourceException("Browser sign-in")

    override suspend fun completeAuthorization(request: AuthorizationRequest, redirectUrl: String): Result<AuthState.SignedIn> =
        Result.failure(UnsupportedBySourceException("Browser sign-in"))

    override suspend fun signInWithPassword(username: String, password: String, twoFactorCode: String?): Result<AuthState.SignedIn> =
        runSuspendCatching {
            val login = http.send(
                HttpMethod.Post,
                "/user/login",
                buildJsonObject {
                    put(http.dialect.loginNameField, username.trim())
                    put("password", password)
                    // PieFed's login takes no 2FA code (and checks for unknown fields), so only Lemmy gets one.
                    twoFactorCode?.trim()?.takeIf { it.isNotEmpty() && http.dialect == LemmyDialect.Lemmy }?.let { put("totp_2fa_token", it) }
                },
            )
            val token = login.str("jwt") ?: throw http.failure(400, login.str("error") ?: "incorrect_login")
            // The token alone doesn't say who you are; the site's my_user does (with the name's real casing).
            val person = http.send(HttpMethod.Get, "/site", body = null, token = token)
                .obj("my_user")?.obj("local_user_view")?.obj("person")
            val name = person?.let(LemmyJson::actorName) ?: username.trim()
            session.add(name, person?.long("id"), token)
            AuthState.SignedIn(name)
        }

    override suspend fun switchAccount(username: String) = session.switchTo(username)

    override suspend fun removeAccount(username: String) = session.remove(username)

    override suspend fun moveAccount(from: Int, to: Int) = session.move(from, to)

    override suspend fun signOut() {
        session.accounts.value.active?.let { session.remove(it) }
    }
}
