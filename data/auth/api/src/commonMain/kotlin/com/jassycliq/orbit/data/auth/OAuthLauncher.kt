package com.jassycliq.orbit.data.auth

/**
 * Platform hook that shows Reddit's consent page. Android uses an in-app WebView that intercepts the
 * redirect for any redirect URI the user configured (so borrowed client ids with foreign schemes work);
 * desktop opens the system browser and the user pastes the final URL back.
 */
fun interface OAuthLauncher {
    suspend fun launch(request: AuthorizationRequest): OAuthLaunchResult
}

sealed interface OAuthLaunchResult {
    data class Redirected(val url: String) : OAuthLaunchResult
    data object OpenedExternally : OAuthLaunchResult
    data object Cancelled : OAuthLaunchResult
}
