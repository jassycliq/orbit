package com.jassycliq.orbit.data.auth

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class OAuthUrlsTest {
    @Test
    fun authorizeUrlEncodesRedirectAndScopes() {
        val url = OAuthUrls.authorizeUrl("abc123", "redreader://rr_oauth_redir", "st8")
        assertTrue(url.startsWith("https://www.reddit.com/api/v1/authorize.compact?client_id=abc123"))
        assertTrue("redirect_uri=redreader%3A%2F%2Frr_oauth_redir" in url, url)
        assertTrue("duration=permanent" in url)
        assertTrue("scope=identity%20read" in url || "scope=identity+read" in url, url)
    }

    @Test
    fun parsesCustomSchemeRedirect() {
        val params = OAuthUrls.redirectParams("orbit://reddit-oauth?state=st8&code=xyz%3D#_")
        assertEquals("st8", params["state"])
        assertEquals("xyz=", params["code"])
    }

    @Test
    fun parsesErrorRedirect() {
        assertEquals("access_denied", OAuthUrls.redirectParams("dystopia://response?error=access_denied")["error"])
    }
}
