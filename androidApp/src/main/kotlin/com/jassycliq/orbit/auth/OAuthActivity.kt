package com.jassycliq.orbit.auth

import android.annotation.SuppressLint
import android.os.Bundle
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.jassycliq.orbit.OrbitApplication

/** Minimal WebView host for Reddit's OAuth consent page. Finishes as soon as the redirect URI is hit. */
class OAuthActivity : ComponentActivity() {

    private val launcher get() = (application as OrbitApplication).oauthLauncher

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        // Android 15+ draws every app edge to edge. The sign-in page is a web page that follows the system's
        // dark mode, so the bar icons do too (the default), and the page is padded clear of the bars.
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val url = intent.getStringExtra(EXTRA_URL)
        val redirect = intent.getStringExtra(EXTRA_REDIRECT)
        if (url == null || redirect == null) {
            launcher.finish(null)
            finish()
            return
        }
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
        ViewCompat.setOnApplyWindowInsetsListener(webView) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout() or WindowInsetsCompat.Type.ime())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            WindowInsetsCompat.CONSUMED
        }
        setContentView(webView)
        // Another account's sign-in may have left the site signed in. The page waits until that's gone (cookies clear
        // in the background), or it would offer to add the same account again.
        WebStorage.getInstance().deleteAllData()
        CookieManager.getInstance().removeAllCookies { if (!isDestroyed) webView.loadUrl(url) }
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
