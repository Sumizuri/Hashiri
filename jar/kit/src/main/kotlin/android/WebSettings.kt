@file:Suppress("PackageDirectoryMismatch")

package android.webkit

import com.notakari.hashiri.kit.Host
import com.notakari.hashiri.kit.HostCookies
import okhttp3.Cookie
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

// The app's browser has settings of its own, so most of these only remember their value.
public open class WebSettings {
    private var agent: String? = null
    private var javaScript = false
    private var storage = false
    private var blockImages = false
    private var wide = false
    private var overview = false
    private var mixed = 1
    private var cacheMode = -1

    internal val chosenAgent: String? get() = agent

    public open fun getUserAgentString(): String = agent ?: Host.userAgent()

    public open fun setUserAgentString(value: String?) {
        agent = value
    }

    public open fun getJavaScriptEnabled(): Boolean = javaScript

    public open fun setJavaScriptEnabled(value: Boolean) {
        javaScript = value
    }

    public open fun getDomStorageEnabled(): Boolean = storage

    public open fun setDomStorageEnabled(value: Boolean) {
        storage = value
    }

    public open fun getBlockNetworkImage(): Boolean = blockImages

    public open fun setBlockNetworkImage(value: Boolean) {
        blockImages = value
    }

    public open fun getUseWideViewPort(): Boolean = wide

    public open fun setUseWideViewPort(value: Boolean) {
        wide = value
    }

    public open fun getLoadWithOverviewMode(): Boolean = overview

    public open fun setLoadWithOverviewMode(value: Boolean) {
        overview = value
    }

    public open fun getMixedContentMode(): Int = mixed

    public open fun setMixedContentMode(value: Int) {
        mixed = value
    }

    public open fun getCacheMode(): Int = cacheMode

    public open fun setCacheMode(value: Int) {
        cacheMode = value
    }

    public open fun setJavaScriptCanOpenWindowsAutomatically(value: Boolean) {}

    public open fun setSupportMultipleWindows(value: Boolean) {}

    public open fun setLoadsImagesAutomatically(value: Boolean) {}

    public open fun setMediaPlaybackRequiresUserGesture(value: Boolean) {}

    public open fun setDatabaseEnabled(value: Boolean) {}

    public open fun setAllowFileAccess(value: Boolean) {}

    public open fun setAllowContentAccess(value: Boolean) {}

    public open fun setBuiltInZoomControls(value: Boolean) {}

    public open fun setDisplayZoomControls(value: Boolean) {}

    public open fun setSupportZoom(value: Boolean) {}

    public open fun setTextZoom(value: Int) {}

    public companion object {
        public const val MIXED_CONTENT_ALWAYS_ALLOW: Int = 0
        public const val LOAD_DEFAULT: Int = -1

        @JvmStatic
        public fun getDefaultUserAgent(context: android.content.Context): String = Host.userAgent()
    }
}

// The same cookies the requests of this source go out with.
public open class CookieManager private constructor() {
    public open fun getCookie(url: String): String? =
        url.toHttpUrlOrNull()?.let(HostCookies::loadForRequest)?.takeIf { it.isNotEmpty() }?.joinToString("; ") { "${it.name}=${it.value}" }

    public open fun setCookie(url: String, value: String) {
        val at = url.toHttpUrlOrNull() ?: ("https://" + url.trimStart('.')).toHttpUrlOrNull() ?: return
        Cookie.parse(at, value)?.let { HostCookies.saveFromResponse(at, listOf(it)) }
    }

    public open fun setCookie(url: String, value: String, answer: ValueCallback<Boolean>?) {
        setCookie(url, value)
        answer?.onReceiveValue(true)
    }

    public open fun setAcceptCookie(value: Boolean) {}

    public open fun acceptCookie(): Boolean = true

    public open fun setAcceptThirdPartyCookies(view: WebView, value: Boolean) {}

    public open fun acceptThirdPartyCookies(view: WebView): Boolean = true

    public open fun hasCookies(): Boolean = HostCookies.any()

    public open fun flush() {}

    public open fun removeAllCookies(answer: ValueCallback<Boolean>?) {
        val had = HostCookies.any()
        HostCookies.clear()
        answer?.onReceiveValue(had)
    }

    public open fun removeSessionCookies(answer: ValueCallback<Boolean>?) {
        answer?.onReceiveValue(false)
    }

    public companion object {
        private val Only = CookieManager()

        @JvmStatic
        public fun getInstance(): CookieManager = Only
    }
}

public object URLUtil {
    @JvmStatic
    public fun isValidUrl(url: String?): Boolean =
        !url.isNullOrEmpty() && listOf("http://", "https://", "file:", "about:", "data:", "javascript:", "content:").any { url.startsWith(it, true) }

    @JvmStatic
    public fun isNetworkUrl(url: String?): Boolean = !url.isNullOrEmpty() && (isHttpUrl(url) || isHttpsUrl(url))

    @JvmStatic
    public fun isHttpUrl(url: String?): Boolean = url != null && url.length > 6 && url.startsWith("http://", true)

    @JvmStatic
    public fun isHttpsUrl(url: String?): Boolean = url != null && url.length > 7 && url.startsWith("https://", true)
}
