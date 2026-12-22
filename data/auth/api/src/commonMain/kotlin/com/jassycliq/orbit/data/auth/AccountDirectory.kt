package com.jassycliq.orbit.data.auth

import com.jassycliq.orbit.core.model.AccountChange
import com.jassycliq.orbit.core.model.AccountList
import com.jassycliq.orbit.core.model.SourceAccount
import com.jassycliq.orbit.core.model.SourceKind
import kotlinx.coroutines.flow.StateFlow

/**
 * The accounts of every service in one list. [AuthRepository] only knows the active service's; this one also
 * switches between services, so picking an account anywhere is one step.
 */
interface AccountDirectory {
    val accounts: StateFlow<AccountList>

    /** Switches to an account (and its service), signs one out wherever it is, or reorders the list. */
    suspend fun apply(change: AccountChange)

    /** Browses [source] on [instance] (as typed; ignored for Reddit) with whichever account was last active there. */
    suspend fun browse(source: SourceKind, instance: String)

    /**
     * Signs in to a password service without leaving the current one, then switches to the new account. If it fails,
     * nothing changes.
     */
    suspend fun signInWithPassword(
        source: SourceKind,
        instance: String,
        username: String,
        password: String,
        twoFactorCode: String? = null,
    ): Result<SourceAccount>

    /** The page to sign in to a website service on (Reddit). The app stays on the account it's on. */
    suspend fun beginWebsiteSignIn(source: SourceKind): AuthorizationRequest

    /** Finishes [request] from the URL the website went to, then switches to the new account. If it fails, nothing changes. */
    suspend fun completeWebsiteSignIn(source: SourceKind, request: AuthorizationRequest, redirectUrl: String): Result<SourceAccount>
}
