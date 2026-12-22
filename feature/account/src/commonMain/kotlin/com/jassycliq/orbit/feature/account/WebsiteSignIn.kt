package com.jassycliq.orbit.feature.account

import com.jassycliq.orbit.core.model.SourceKind
import com.jassycliq.orbit.data.auth.AccountDirectory
import com.jassycliq.orbit.data.auth.AuthorizationRequest
import com.jassycliq.orbit.data.auth.OAuthLaunchResult
import com.jassycliq.orbit.data.auth.OAuthLauncher
import dev.zacsweers.metro.Inject

/** Signing in on a service's own page (Reddit): the same steps from the Profile tab and from Add account. */
@Inject
class WebsiteSignIn(private val directory: AccountDirectory, private val launcher: OAuthLauncher) {
    /** Opens the page and finishes when it comes back. Throws when signing in fails, the app then being as it was. */
    suspend fun start(source: SourceKind): Outcome {
        val request = directory.beginWebsiteSignIn(source)
        return when (val result = launcher.launch(request)) {
            is OAuthLaunchResult.Redirected -> finish(Pending(source, request), result.url)
            OAuthLaunchResult.OpenedExternally -> Outcome.NeedsUrl(Pending(source, request))
            OAuthLaunchResult.Cancelled -> Outcome.Cancelled
        }
    }

    /** Finishes a sign-in whose page opened in the system browser, from the URL the user pasted back. */
    suspend fun finish(pending: Pending, redirectUrl: String): Outcome {
        directory.completeWebsiteSignIn(pending.source, pending.request, redirectUrl).getOrThrow()
        return Outcome.Added
    }

    data class Pending(val source: SourceKind, val request: AuthorizationRequest)

    sealed interface Outcome {
        data object Added : Outcome
        data class NeedsUrl(val pending: Pending) : Outcome
        data object Cancelled : Outcome
    }
}
