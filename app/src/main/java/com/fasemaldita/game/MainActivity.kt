package com.fasemaldita.game

import android.app.Activity
import android.content.pm.ActivityInfo
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.webkit.ConsoleMessage
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.widget.FrameLayout
import android.widget.TextView
import androidx.webkit.WebResourceErrorCompat
import androidx.webkit.WebViewAssetLoader
import androidx.webkit.WebViewClientCompat

class MainActivity : Activity() {
    private lateinit var root: FrameLayout
    private var gameView: WebView? = null
    private lateinit var assetLoader: WebViewAssetLoader

    @Suppress("DEPRECATION")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        window.statusBarColor = Color.BLACK
        window.navigationBarColor = Color.BLACK
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        )
        root = FrameLayout(this).apply { setBackgroundColor(Color.rgb(21, 15, 36)) }
        setContentView(root)
        openGameSafely()
    }

    private fun showError(message: String) {
        root.removeAllViews()
        val error = TextView(this).apply {
            text = "Não foi possível abrir o jogo.\n\n$message"
            setTextColor(Color.WHITE)
            textSize = 17f
            gravity = Gravity.CENTER
            setPadding(32, 24, 32, 24)
        }
        val retry = TextView(this).apply {
            text = "TENTAR NOVAMENTE"
            setTextColor(Color.WHITE)
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(24, 18, 24, 18)
            setBackgroundColor(Color.rgb(123, 63, 228))
            setOnClickListener { openGameSafely() }
        }
        val panel = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(24, 24, 24, 24)
            addView(error, android.widget.LinearLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, 0, 1f))
            addView(retry, android.widget.LinearLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT))
        }
        root.addView(panel, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
    }

    private fun openGameSafely() {
        try {
            assetLoader = WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this))
                .build()
            openGame()
        } catch (error: Throwable) {
            android.util.Log.e("FaseMaldita", "Falha ao iniciar WebView", error)
            showError(error.message ?: error.javaClass.simpleName)
        }
    }

    @Suppress("DEPRECATION")
    private fun openGame() {
        gameView?.apply { stopLoading(); destroy() }
        gameView = null
        root.removeAllViews()
        val web = WebView(this)
        gameView = web
        web.setBackgroundColor(Color.rgb(21, 15, 36))
        web.isFocusable = true
        web.isFocusableInTouchMode = true
        web.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = false
            allowContentAccess = false
            javaScriptCanOpenWindowsAutomatically = false
            loadWithOverviewMode = true
            useWideViewPort = true
            mediaPlaybackRequiresUserGesture = false
        }
        web.webViewClient = object : WebViewClientCompat() {
            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest) =
                assetLoader.shouldInterceptRequest(request.url)

            override fun shouldInterceptRequest(view: WebView, url: String) =
                assetLoader.shouldInterceptRequest(android.net.Uri.parse(url))

            override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceErrorCompat) {
                super.onReceivedError(view, request, error)
                if (request.isForMainFrame) runOnUiThread {
                    if (!isFinishing && gameView === view) showError(error.description?.toString() ?: "Falha ao carregar o jogo.")
                }
            }

            override fun onReceivedError(view: WebView?, errorCode: Int, description: String?, failingUrl: String?) {
                super.onReceivedError(view, errorCode, description, failingUrl)
                if (failingUrl?.endsWith("/assets/index.html") == true) runOnUiThread {
                    if (!isFinishing && gameView === view) showError(description ?: "Falha ao carregar o jogo.")
                }
            }

            override fun onRenderProcessGone(view: WebView, detail: android.webkit.RenderProcessGoneDetail): Boolean {
                android.util.Log.e("FaseMaldita", "Processo WebView encerrado. crash=" + detail.didCrash())
                runOnUiThread {
                    if (!isFinishing && gameView === view) {
                        gameView = null
                        view.destroy()
                        showError("O mecanismo do navegador do Android foi encerrado. Tente novamente.")
                    }
                }
                return true
            }
        }
        web.webChromeClient = object : WebChromeClient() {
            override fun onConsoleMessage(message: ConsoleMessage): Boolean {
                android.util.Log.e("FaseMaldita", message.message())
                return true
            }
        }
        root.addView(web, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        web.loadUrl("https://appassets.androidplatform.net/assets/index.html")
    }

    override fun onBackPressed() {
        val web = gameView
        if (web != null && web.canGoBack()) web.goBack() else super.onBackPressed()
    }

    override fun onDestroy() {
        gameView?.apply { stopLoading(); webChromeClient = null; webViewClient = WebViewClientCompat(); destroy() }
        gameView = null
        super.onDestroy()
    }
}
