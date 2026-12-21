package com.jassycliq.orbit.auth

import android.annotation.SuppressLint
import android.os.Bundle
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity

/** Minimal WebView host for Reddit's OAuth consent page. Finishes as soon as the redirect URI is hit. */
class OAuthActivity : ComponentActivity() {

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val url = intent.getStringExtra(EXTRA_URL)
        val redirect = intent.getStringExtra(EXTRA_REDIRECT)
        if (url == null || redirect == null) {
            OAuthBroker.finish(null)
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
                        OAuthBroker.finish(target)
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
        if (isFinishing) OAuthBroker.finish(null)
        super.onDestroy()
    }

    companion object {
        const val EXTRA_URL = "url"
        const val EXTRA_REDIRECT = "redirect"
    }
}
