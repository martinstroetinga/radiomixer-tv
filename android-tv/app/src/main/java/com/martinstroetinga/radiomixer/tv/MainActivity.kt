package com.martinstroetinga.radiomixer.tv

import android.annotation.SuppressLint
import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast

class MainActivity : Activity() {

    private lateinit var webView: WebView
    private var lastBackPressMs: Long = 0L

    companion object {
        private const val TV_APP_URL = "https://martinstroetinga.github.io/radiomixer-tv/"
        // Desktop-class Chrome UA so Spotify Web Playback SDK & OAuth work cleanly on Android TV
        private const val CHROME_TV_UA =
            "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Keep Philips TV awake (no screensaver while listening!) and fill entire 16:9 Ambilight screen
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        applyImmersiveFullscreen()

        webView = WebView(this).apply {
            setBackgroundColor(Color.BLACK)
            isFocusable = true
            isFocusableInTouchMode = true
        }
        setContentView(webView)

        val settings: WebSettings = webView.settings
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.databaseEnabled = true
        settings.mediaPlaybackRequiresUserGesture = false
        settings.useWideViewPort = true
        settings.loadWithOverviewMode = true
        settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
        settings.cacheMode = WebSettings.LOAD_DEFAULT
        settings.userAgentString = CHROME_TV_UA

        val cookies = CookieManager.getInstance()
        cookies.setAcceptCookie(true)
        cookies.setAcceptThirdPartyCookies(webView, true)

        webView.webChromeClient = object : WebChromeClient() {
            override fun onPermissionRequest(request: PermissionRequest?) {
                if (request == null) return
                // Auto-grant Widevine Protected Media ID for Spotify Web Playback SDK on Android TV
                val allowed = request.resources.filter {
                    it == PermissionRequest.RESOURCE_PROTECTED_MEDIA_ID
                }.toTypedArray()
                runOnUiThread {
                    if (allowed.isNotEmpty()) request.grant(allowed) else request.deny()
                }
            }
        }

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                // Keep all app & Spotify OAuth navigation smoothly inside the TV app
                return false
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                CookieManager.getInstance().flush()
                webView.requestFocus()
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                if (request != null && request.isForMainFrame) {
                    val offlineHtml = """
                        <!DOCTYPE html><html lang="nl"><head><meta charset="utf-8"><style>
                        body{margin:0;height:100vh;display:flex;flex-direction:column;align-items:center;justify-content:center;
                        background:#0b0416;color:#fff6fa;font-family:sans-serif;text-align:center;gap:18px;}
                        h1{color:#ffe855;font-size:2.4rem;margin:0;}
                        p{color:#c9d6ea;font-size:1.25rem;max-width:680px;margin:0;}
                        button{padding:16px 34px;font-size:1.25rem;font-weight:700;border-radius:999px;border:3px solid #ffe855;
                        background:#ff2a78;color:#fff;cursor:pointer;}
                        </style></head><body>
                        <h1>📻 Martin's Radio Mixer TV</h1>
                        <p>Geen internetverbinding op je Philips TV (misschien start Wi-Fi nog even op).</p>
                        <button id="retry" onclick="location.replace('$TV_APP_URL')">↻ Opnieuw proberen (OK)</button>
                        <script>
                        document.getElementById('retry').focus();
                        setTimeout(function(){ location.replace('$TV_APP_URL'); }, 5000);
                        </script></body></html>
                    """.trimIndent()
                    view?.loadDataWithBaseURL(null, offlineHtml, "text/html", "UTF-8", null)
                }
            }
        }

        if (savedInstanceState != null) {
            webView.restoreState(savedInstanceState)
        } else {
            webView.loadUrl(TV_APP_URL)
        }
        webView.requestFocus()
    }

    private fun applyImmersiveFullscreen() {
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_FULLSCREEN
            )
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            applyImmersiveFullscreen()
            if (::webView.isInitialized) webView.requestFocus()
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
                KeyEvent.KEYCODE_MEDIA_PLAY,
                KeyEvent.KEYCODE_MEDIA_PAUSE -> {
                    sendRemoteAction("play_pause")
                    return true
                }
                KeyEvent.KEYCODE_MEDIA_NEXT,
                KeyEvent.KEYCODE_MEDIA_FAST_FORWARD,
                KeyEvent.KEYCODE_CHANNEL_UP -> {
                    sendRemoteAction("next")
                    return true
                }
                KeyEvent.KEYCODE_MEDIA_PREVIOUS,
                KeyEvent.KEYCODE_MEDIA_REWIND,
                KeyEvent.KEYCODE_CHANNEL_DOWN -> {
                    sendRemoteAction("prev")
                    return true
                }
                KeyEvent.KEYCODE_PROG_YELLOW -> {
                    sendRemoteAction("yellow")
                    return true
                }
                KeyEvent.KEYCODE_PROG_BLUE -> {
                    sendRemoteAction("blue")
                    return true
                }
                KeyEvent.KEYCODE_PROG_RED -> {
                    sendRemoteAction("red")
                    return true
                }
                KeyEvent.KEYCODE_PROG_GREEN -> {
                    sendRemoteAction("green")
                    return true
                }
                KeyEvent.KEYCODE_BACK -> {
                    handleBackPress()
                    return true
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    private fun sendRemoteAction(action: String) {
        webView.evaluateJavascript("window.onTvRemoteKey && window.onTvRemoteKey('$action');", null)
    }

    private fun handleBackPress() {
        webView.evaluateJavascript("window.onTvRemoteKey ? window.onTvRemoteKey('back') : false;") { result ->
            val handled = result == "true"
            if (!handled) {
                val now = System.currentTimeMillis()
                if (now - lastBackPressMs < 2500L) {
                    finish()
                } else {
                    lastBackPressMs = now
                    Toast.makeText(this, "Druk nogmaals op Terug om af te sluiten", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        if (::webView.isInitialized) webView.saveState(outState)
    }

    override fun onDestroy() {
        if (::webView.isInitialized) {
            webView.loadUrl("about:blank")
            webView.destroy()
        }
        super.onDestroy()
    }
}
