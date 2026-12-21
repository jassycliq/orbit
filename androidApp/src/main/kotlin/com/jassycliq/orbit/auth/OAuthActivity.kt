package com.jassycliq.orbit.auth

import android.annotation.SuppressLint
import android.os.Bundle
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import com.jassycliq.orbit.OrbitApplication

/** Minimal WebView host for Reddit's OAuth consent page. Finishes as soon as the redirect URI is hit. */
class OAuthActivity : ComponentActivity() {

    private val launcher get() = (application as OrbitApplication).oauthLauncher

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val url = intent.getStringExtra(EXTRA_URL)
        val redirect = intent.getStringExtra(EXTRA_REDIRECT)
        if (url == null || redirect == null) {
            launcher.finish(null)
            finish()
            return
        }
        // Start from a clean session so switching accounts works.
        CookieManager.getInstance().removeAllCookies(null)
        val webView = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                    val target = request.url.toString()
                    if (target.startsWith(redirect)) {
                        launcher.finish(target)
                        finish()
                        return true
                    }
                    return false
                }
            }
        }
        setContentView(webView)
        webView.loadUrl(url)
    }

    override fun onDestroy() {
        // Back out of the page without finishing = cancelled (no-op if already completed).
        if (isFinishing) launcher.finish(null)
        super.onDestroy()
    }

    companion object {
        const val EXTRA_URL = "url"
        const val EXTRA_REDIRECT = "redirect"
    }
}
