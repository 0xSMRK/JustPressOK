package justpressok.tv

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.TextView

/** Shows the official page of a broadcaster whose stream only runs there. Back returns to the tiles. */
class WebActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())
    private var web: WebView? = null
    private var fullScreen: View? = null
    private var attempt = 0
    private var failed = false
    private lateinit var root: FrameLayout
    private lateinit var message: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContentView(R.layout.web)
        root = findViewById(R.id.root)
        message = findViewById(R.id.message)
    }

    /** A new WebView each time, so that the page is live again after standby and silent in the background. */
    @SuppressLint("SetJavaScriptEnabled")
    override fun onStart() {
        super.onStart()
        attempt = 0
        web = WebView(this).apply {
            setBackgroundColor(getColor(R.color.background))
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.mediaPlaybackRequiresUserGesture = false
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            webViewClient = pageClient
            webChromeClient = fullScreenClient
            root.addView(this, 0, matchParent())
            requestFocus()
        }
        say(R.string.please_wait)
        load()
    }

    override fun onStop() {
        handler.removeCallbacksAndMessages(null)
        CookieManager.getInstance().flush()
        closeFullScreen()
        web?.let {
            root.removeView(it)
            it.destroy()
        }
        web = null
        super.onStop()
    }

    private fun load() {
        failed = false
        web?.loadUrl(intent.dataString.orEmpty())
    }

    private fun retryLater() {
        failed = true
        val online = getSystemService(ConnectivityManager::class.java).activeNetwork != null
        say(if (online) R.string.stream_problem else R.string.no_internet)
        handler.removeCallbacksAndMessages(null)
        handler.postDelayed(::load, RetryDelay.millis(attempt++))
    }

    private val pageClient = object : WebViewClient() {
        /** Pages must not open other apps or unencrypted addresses. */
        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) =
            request.isForMainFrame && request.url.scheme != "https"

        override fun onPageFinished(view: WebView, url: String?) {
            if (failed) return
            attempt = 0
            message.visibility = View.GONE
        }

        override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
            if (request.isForMainFrame) retryLater()
        }

        override fun onReceivedHttpError(view: WebView, request: WebResourceRequest, response: WebResourceResponse) {
            if (request.isForMainFrame) retryLater()
        }

        /** Without this, a crash of the page would end this process, and Android may show an error. */
        override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
            finish()
            return true
        }
    }

    private val fullScreenClient = object : WebChromeClient() {
        override fun onShowCustomView(view: View, callback: CustomViewCallback) {
            closeFullScreen()
            fullScreen = view
            root.addView(view, matchParent())
        }

        override fun onHideCustomView() = closeFullScreen()
    }

    private fun closeFullScreen() {
        fullScreen?.let(root::removeView)
        fullScreen = null
    }

    private fun matchParent() =
        FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)

    private fun say(text: Int) {
        message.setText(text)
        message.visibility = View.VISIBLE
    }

    companion object {
        fun intent(context: Context, url: String): Intent =
            Intent(context, WebActivity::class.java).setData(Uri.parse(url))
    }
}
