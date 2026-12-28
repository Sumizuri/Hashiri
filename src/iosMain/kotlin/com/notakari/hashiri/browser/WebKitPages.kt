package com.notakari.hashiri.browser

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCSignatureOverride
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSError
import platform.Foundation.NSURL
import platform.Foundation.NSURLErrorCancelled
import platform.Foundation.NSURLErrorCannotFindHost
import platform.Foundation.NSURLErrorDNSLookupFailed
import platform.Foundation.NSURLErrorDomain
import platform.Foundation.NSURLErrorNotConnectedToInternet
import platform.Foundation.NSURLRequest
import platform.UIKit.UIApplication
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import platform.WebKit.WKAudiovisualMediaTypeAll
import platform.WebKit.WKErrorDomain
import platform.WebKit.WKErrorJavaScriptExceptionOccurred
import platform.WebKit.WKErrorJavaScriptResultTypeIsUnsupported
import platform.WebKit.WKNavigation
import platform.WebKit.WKNavigationAction
import platform.WebKit.WKNavigationActionPolicy
import platform.WebKit.WKNavigationDelegateProtocol
import platform.WebKit.WKUserScript
import platform.WebKit.WKUserScriptInjectionTime
import platform.WebKit.WKWebView
import platform.WebKit.WKWebViewConfiguration
import platform.WebKit.javaScriptEnabled
import platform.darwin.NSObject
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

// Hidden pages in the web view of iPhone. They share their cookies with every other web view of the app, so a check a person passed counts here too.
public class WebKitPageFactory : RenderPageFactory {
    override suspend fun open(userAgent: String?): RenderPage = withContext(Dispatchers.Main) { WebKitPage(userAgent) }
}

@OptIn(ExperimentalForeignApi::class)
internal class WebKitPage(userAgent: String?) : RenderPage {
    private var loading: CompletableDeferred<Unit>? = null
    private var gone = false

    // The view only borrows what listens to it, so it is held here.
    private val listener = Listener()

    private val view = WKWebView(
        CGRectMake(0.0, 0.0, Width, Height),
        WKWebViewConfiguration().apply {
            preferences.javaScriptEnabled = true
            mediaTypesRequiringUserActionForPlayback = WKAudiovisualMediaTypeAll
        },
    )

    init {
        view.navigationDelegate = listener
        view.userInteractionEnabled = false
        if (userAgent != null) view.customUserAgent = userAgent
        // A page outside of any window runs its timers slowly, so it lies under everything else the app shows.
        window()?.insertSubview(view, atIndex = 0)
    }

    private fun window(): UIWindow? = UIApplication.sharedApplication.connectedScenes.firstNotNullOfOrNull { (it as? UIWindowScene)?.windows?.firstOrNull() as? UIWindow }

    override suspend fun load(url: String): Unit = go {
        val address = NSURL.URLWithString(url) ?: throw PageLoadException("\"$url\" is not an address")
        view.loadRequest(NSURLRequest(uRL = address))
    }

    override suspend fun loadMarkup(html: String, baseUrl: String): Unit = go { view.loadHTMLString(html, NSURL.URLWithString(baseUrl)) }

    private suspend fun go(start: () -> Unit) {
        val wait = CompletableDeferred<Unit>()
        withContext(Dispatchers.Main) {
            if (gone) throw PageLoadException("The web view was stopped by iOS")
            loading = wait
            start()
        }
        wait.await()
    }

    override suspend fun eval(script: String): String = withContext(Dispatchers.Main) {
        if (gone) throw PageAnswerException("The web view was stopped by iOS")
        suspendCancellableCoroutine { next ->
            view.evaluateJavaScript(script) { value, error ->
                if (!next.isActive) return@evaluateJavaScript
                // A script that failed or gave nothing answers null, the same as on Android.
                val quiet = error == null || (error.domain == WKErrorDomain && error.code in setOf(WKErrorJavaScriptExceptionOccurred, WKErrorJavaScriptResultTypeIsUnsupported))
                if (quiet) next.resume(value?.toString() ?: "null") else next.resumeWithException(PageAnswerException("The page did not answer: ${error.localizedDescription}"))
            }
        }
    }

    override suspend fun runFirst(script: String): Unit = withContext(Dispatchers.Main) {
        val scripts = view.configuration.userContentController
        scripts.removeAllUserScripts()
        scripts.addUserScript(WKUserScript(script, WKUserScriptInjectionTime.WKUserScriptInjectionTimeAtDocumentStart, forMainFrameOnly = false))
    }

    override suspend fun close(): Unit = withContext(NonCancellable + Dispatchers.Main) {
        if (gone) return@withContext
        end()
    }

    private fun end() {
        gone = true
        view.navigationDelegate = null
        view.stopLoading()
        view.configuration.userContentController.removeAllUserScripts()
        view.removeFromSuperview()
    }

    private fun failed(error: NSError) {
        if (error.domain == NSURLErrorDomain && error.code == NSURLErrorCancelled) return
        val word = if (error.domain != NSURLErrorDomain) "" else when (error.code) {
            NSURLErrorCannotFindHost, NSURLErrorDNSLookupFailed -> "ERR_NAME_NOT_RESOLVED, "
            NSURLErrorNotConnectedToInternet -> "ERR_INTERNET_DISCONNECTED, "
            else -> ""
        }
        loading?.completeExceptionally(PageLoadException("The page could not be loaded: $word${error.localizedDescription}"))
    }

    private inner class Listener : NSObject(), WKNavigationDelegateProtocol {
        override fun webView(webView: WKWebView, didFinishNavigation: WKNavigation?) {
            loading?.complete(Unit)
        }

        @ObjCSignatureOverride
        override fun webView(webView: WKWebView, didFailNavigation: WKNavigation?, withError: NSError) = failed(withError)

        @ObjCSignatureOverride
        override fun webView(webView: WKWebView, didFailProvisionalNavigation: WKNavigation?, withError: NSError) = failed(withError)

        // Links into other apps stay unopened in a page nobody sees.
        override fun webView(webView: WKWebView, decidePolicyForNavigationAction: WKNavigationAction, decisionHandler: (WKNavigationActionPolicy) -> Unit) {
            val scheme = decidePolicyForNavigationAction.request.URL?.scheme?.lowercase()
            val stays = scheme in setOf("http", "https", "about", "data", "blob")
            decisionHandler(if (stays) WKNavigationActionPolicy.WKNavigationActionPolicyAllow else WKNavigationActionPolicy.WKNavigationActionPolicyCancel)
        }

        // The system stops a page that uses too much.
        override fun webViewWebContentProcessDidTerminate(webView: WKWebView) {
            loading?.completeExceptionally(PageLoadException("The web view was stopped by iOS"))
            end()
        }
    }

    private companion object {
        const val Width = 412.0
        const val Height = 880.0
    }
}
