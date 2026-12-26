package com.notakari.hashiri.browser

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.view.View
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.ScriptHandler
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

// Hidden pages in the web view of Android. They share their cookies with every other web view of the app, so a check a person passed counts here too.
public class WebViewRenderPageFactory(context: Context) : RenderPageFactory {
    private val app = context.applicationContext

    override suspend fun open(userAgent: String?): RenderPage = withContext(Dispatchers.Main) {
        val view = try {
            WebView(app)
        } catch (error: RuntimeException) {
            throw BrowserUnavailableException("The web view of Android could not start: ${error.message}")
        }
        WebViewRenderPage(view, userAgent)
    }
}

// Settings a page of a site needs, for hidden pages and for ones a person sees.
@SuppressLint("SetJavaScriptEnabled")
public fun WebView.readyForSites(userAgent: String? = null) {
    settings.javaScriptEnabled = true
    settings.domStorageEnabled = true
    settings.loadWithOverviewMode = true
    settings.useWideViewPort = true
    settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
    settings.allowFileAccess = false
    settings.allowContentAccess = false
    if (userAgent != null) settings.userAgentString = userAgent
    CookieManager.getInstance().setAcceptCookie(true)
    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
}

internal class WebViewRenderPage(private val view: WebView, userAgent: String?) : RenderPage {
    private var loading: CompletableDeferred<Unit>? = null
    private var gone = false
    private var first: ScriptHandler? = null

    // The script for older web views, which is run as soon as a new page starts.
    private var firstByHand: String? = null

    init {
        view.readyForSites(userAgent)
        view.settings.mediaPlaybackRequiresUserGesture = true
        // A page nobody sees still needs a size, or sites think nothing of it is on screen and load no pictures.
        view.measure(exactly(Width), exactly(Height))
        view.layout(0, 0, Width, Height)
        view.webViewClient = Client()
    }

    private fun exactly(size: Int) = View.MeasureSpec.makeMeasureSpec(size, View.MeasureSpec.EXACTLY)

    override suspend fun load(url: String): Unit = go { view.loadUrl(url) }

    override suspend fun loadMarkup(html: String, baseUrl: String): Unit = go { view.loadDataWithBaseURL(baseUrl, html, "text/html", "utf-8", baseUrl) }

    private suspend fun go(start: () -> Unit) {
        val wait = CompletableDeferred<Unit>()
        withContext(Dispatchers.Main) {
            if (gone) throw PageLoadException("The web view was stopped by Android")
            loading = wait
            start()
        }
        wait.await()
    }

    override suspend fun eval(script: String): String = withContext(Dispatchers.Main) {
        if (gone) throw PageAnswerException("The web view was stopped by Android")
        suspendCancellableCoroutine { next -> view.evaluateJavascript(script) { if (next.isActive) next.resume(it ?: "null") } }
    }

    override suspend fun runFirst(script: String): Unit = withContext(Dispatchers.Main) {
        first?.remove()
        first = null
        if (WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
            first = WebViewCompat.addDocumentStartJavaScript(view, script, setOf("*"))
        } else {
            firstByHand = script
        }
    }

    override suspend fun close(): Unit = withContext(NonCancellable + Dispatchers.Main) {
        if (gone) return@withContext
        gone = true
        view.stopLoading()
        view.loadUrl("about:blank")
        view.destroy()
    }

    private inner class Client : WebViewClient() {
        override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
            firstByHand?.let { view.evaluateJavascript(it, null) }
        }

        override fun onPageFinished(view: WebView, url: String?) {
            loading?.complete(Unit)
        }

        override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
            if (!request.isForMainFrame) return
            loading?.completeExceptionally(PageLoadException("The page could not be loaded: ${error.description}"))
        }

        // Android stops a web view that uses too much. The app has to let go of it then, or it is stopped too.
        override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail?): Boolean {
            gone = true
            loading?.completeExceptionally(PageLoadException("The web view was stopped by Android"))
            view.destroy()
            return true
        }

        // Links into other apps stay unopened in a page nobody sees.
        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean = request.url.scheme !in setOf("http", "https", "about", "data", "blob")
    }

    private companion object {
        const val Width = 1080
        const val Height = 2200
    }
}
