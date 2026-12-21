package com.jassycliq.orbit.auth

import android.content.Context
import android.content.Intent
import com.jassycliq.orbit.data.auth.AuthorizationRequest
import com.jassycliq.orbit.data.auth.OAuthLaunchResult
import com.jassycliq.orbit.data.auth.OAuthLauncher
import kotlinx.coroutines.CompletableDeferred

/**
 * Shows Reddit's consent page in [OAuthActivity]'s WebView and waits for it to hit the configured
 * redirect URI. Intercepting in-app means any redirect scheme works, including ones registered by other
 * apps' client IDs, without manifest changes. One instance lives as long as the app (it is the app graph's
 * [OAuthLauncher]); the activity finds it through the application and reports back with [finish].
 */
class AndroidOAuthLauncher(private val context: Context) : OAuthLauncher {
    @Volatile
    private var pending: CompletableDeferred<String?>? = null

    override suspend fun launch(request: AuthorizationRequest): OAuthLaunchResult {
        val result = CompletableDeferred<String?>()
        pending?.complete(null)
        pending = result
        context.startActivity(
            Intent(context, OAuthActivity::class.java)
                .putExtra(OAuthActivity.EXTRA_URL, request.url)
                .putExtra(OAuthActivity.EXTRA_REDIRECT, request.redirectUri)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        val url = result.await()
        return if (url == null) OAuthLaunchResult.Cancelled else OAuthLaunchResult.Redirected(url)
    }

    /** The redirect URL the consent page reached, or null when the user backed out. */
    fun finish(url: String?) {
        pending?.complete(url)
        pending = null
    }
}
