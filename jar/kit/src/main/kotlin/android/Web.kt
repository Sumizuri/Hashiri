@file:Suppress("PackageDirectoryMismatch")

package android.webkit

import android.content.Context
import android.content.pm.PackageInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.view.MotionEvent
import android.view.ViewGroup
import com.notakari.hashiri.kit.WebPage
import java.io.InputStream

// A web page nobody sees. The app's own browser does the work.
public open class WebView(context: Context) : ViewGroup(context) {
    private val page = WebPage(this)
    private val settings = WebSettings()
    internal var client = WebViewClient()
    internal var chrome = WebChromeClient()

    public open fun getSettings(): WebSettings = settings

    public open fun setWebViewClient(value: WebViewClient) {
        client = value
    }

    public open fun getWebViewClient(): WebViewClient = client

    public open fun setWebChromeClient(value: WebChromeClient?) {
        chrome = value ?: WebChromeClient()
    }

    public open fun addJavascriptInterface(door: Any, name: String): Unit = page.door(name, door)

    public open fun removeJavascriptInterface(name: String): Unit = page.door(name, null)

    public open fun loadUrl(url: String): Unit = page.load(url)

    public open fun loadUrl(url: String, headers: Map<String, String>): Unit = page.load(url)

    public open fun loadData(data: String, kind: String?, encoding: String?): Unit = page.show("about:blank", data)

    public open fun loadDataWithBaseURL(base: String?, data: String, kind: String?, encoding: String?, history: String?): Unit =
        page.show(base ?: "about:blank", data)

    public open fun postUrl(url: String, body: ByteArray): Unit = throw UnsupportedOperationException("A page can not be opened with a body here")

    public open fun evaluateJavascript(code: String, answer: ValueCallback<String>?): Unit = page.eval(code, answer)

    public open fun getUrl(): String? = page.url

    public open fun getOriginalUrl(): String? = page.url

    public open fun getTitle(): String? = null

    public open fun getProgress(): Int = if (page.done) 100 else 10

    public open fun reload() {
        page.url?.let(page::load)
    }

    public open fun stopLoading() {}

    public open fun clearHistory() {}

    public open fun clearCache(files: Boolean) {}

    public open fun onPause() {}

    public open fun onResume() {}

    public open fun setHorizontalScrollBarEnabled(value: Boolean) {}

    public open fun setVerticalScrollBarEnabled(value: Boolean) {}

    public open fun postVisualStateCallback(id: Long, callback: VisualStateCallback) {
        post { callback.onComplete(id) }
    }

    public open fun dispatchTouchEvent(event: MotionEvent): Boolean = false

    public open fun draw(canvas: Canvas): Unit = throw UnsupportedOperationException("A picture of a web page can not be taken here")

    public open fun destroy(): Unit = page.close()

    public abstract class VisualStateCallback {
        public abstract fun onComplete(id: Long)
    }

    public companion object {
        @JvmStatic
        public fun getCurrentWebViewPackage(): PackageInfo? = PackageInfo("com.google.android.webkit", ChromeVersion)

        @JvmStatic
        public fun getWebViewClassLoader(): ClassLoader = WebView::class.java.classLoader

        @JvmStatic
        public fun setWebContentsDebuggingEnabled(value: Boolean) {}

        private const val ChromeVersion = "143.0.7499.52"
    }
}

public fun interface ValueCallback<T> {
    public fun onReceiveValue(value: T)
}

@Retention(AnnotationRetention.RUNTIME)
@Target(AnnotationTarget.FUNCTION)
public annotation class JavascriptInterface

public open class WebViewClient {
    public open fun onPageStarted(view: WebView, url: String, icon: Bitmap?) {}

    public open fun onPageFinished(view: WebView, url: String) {}

    public open fun onLoadResource(view: WebView, url: String) {}

    public open fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? =
        shouldInterceptRequest(view, request.getUrl().toString())

    public open fun shouldInterceptRequest(view: WebView, url: String): WebResourceResponse? = null

    public open fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean = false

    public open fun shouldOverrideUrlLoading(view: WebView, url: String): Boolean = false

    public open fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {}

    public open fun onReceivedHttpError(view: WebView, request: WebResourceRequest, response: WebResourceResponse) {}

    public open fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean = false
}

public open class WebChromeClient {
    public open fun onConsoleMessage(message: ConsoleMessage): Boolean = false

    public open fun onProgressChanged(view: WebView, progress: Int) {}

    public open fun onReceivedTitle(view: WebView, title: String) {}
}

public interface WebResourceRequest {
    public fun getUrl(): Uri

    public fun isForMainFrame(): Boolean

    public fun isRedirect(): Boolean

    public fun hasGesture(): Boolean

    public fun getMethod(): String

    public fun getRequestHeaders(): Map<String, String>
}

public abstract class WebResourceError {
    public abstract fun getErrorCode(): Int

    public abstract fun getDescription(): CharSequence
}

public abstract class RenderProcessGoneDetail {
    public abstract fun didCrash(): Boolean
}

public open class WebResourceResponse(private var kind: String?, private var encoding: String?, private var data: InputStream?) {
    private var status = 200
    private var reason = "OK"
    private var headers: Map<String, String>? = null

    public constructor(kind: String?, encoding: String?, status: Int, reason: String, headers: Map<String, String>?, data: InputStream?) :
        this(kind, encoding, data) {
        this.status = status
        this.reason = reason
        this.headers = headers
    }

    public open fun getMimeType(): String? = kind

    public open fun getEncoding(): String? = encoding

    public open fun getStatusCode(): Int = status

    public open fun getReasonPhrase(): String = reason

    public open fun getResponseHeaders(): Map<String, String>? = headers

    public open fun setResponseHeaders(value: Map<String, String>?) {
        headers = value
    }

    public open fun getData(): InputStream? = data

    public open fun setData(value: InputStream?) {
        data = value
    }
}

public open class ConsoleMessage(private val text: String, private val source: String, private val line: Int, private val level: MessageLevel) {
    public open fun message(): String = text

    public open fun sourceId(): String = source

    public open fun lineNumber(): Int = line

    public open fun messageLevel(): MessageLevel = level

    public enum class MessageLevel { TIP, LOG, WARNING, ERROR, DEBUG }
}
