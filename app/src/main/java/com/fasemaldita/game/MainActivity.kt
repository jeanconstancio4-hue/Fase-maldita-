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
import android.webkit.WebViewClient

class MainActivity : Activity() {
    private lateinit var root: FrameLayout
    private var gameView: WebView? = null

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
            allowFileAccess = true
            allowContentAccess = true
            javaScriptCanOpenWindowsAutomatically = false
            loadWithOverviewMode = true
            useWideViewPort = true
            mediaPlaybackRequiresUserGesture = false
        }
        web.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView, url: String) {
                super.onPageFinished(view, url)
                android.util.Log.i("FaseMaldita", "Página carregada: $url")
            }

            override fun onReceivedError(view: WebView?, errorCode: Int, description: String?, failingUrl: String?) {
                super.onReceivedError(view, errorCode, description, failingUrl)
                android.util.Log.e("FaseMaldita", "Erro WebView: $errorCode $description em $failingUrl")
                if (failingUrl?.endsWith("index.html") == true) runOnUiThread {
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
        web.loadUrl("file:///android_asset/index.html")
    }

    override fun onBackPressed() {
        val web = gameView
        if (web != null && web.canGoBack()) web.goBack() else super.onBackPressed()
    }

    override fun onDestroy() {
        gameView?.apply { stopLoading(); webChromeClient = null; webViewClient = WebViewClient(); destroy() }
        gameView = null
        super.onDestroy()
    }
}
