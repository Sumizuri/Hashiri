package com.notakari.hashiri.kit

import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response

// The cookies this source was given or made up itself.
internal object HostCookies : CookieJar {
    private val kept = LinkedHashMap<String, Cookie>()

    fun any(): Boolean = kept.isNotEmpty()

    fun clear(): Unit = kept.clear()

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        for (cookie in cookies) {
            val key = "${cookie.name}|${cookie.domain}|${cookie.path}"
            if (cookie.expiresAt < System.currentTimeMillis()) kept.remove(key) else kept[key] = cookie
        }
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val now = System.currentTimeMillis()
        return kept.values.filter { it.expiresAt >= now && it.matches(url) }
    }
}

// Extensions look for these three by name to find their own place in the line.
private class UncaughtExceptionInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response = chain.proceed(chain.request())
}

private class UserAgentInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (!request.header("User-Agent").isNullOrEmpty()) return chain.proceed(request)
        return chain.proceed(request.newBuilder().header("User-Agent", Host.userAgent()).build())
    }
}

private class CloudflareInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response = chain.proceed(chain.request())
}

internal val PlainClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
        .addInterceptor(UncaughtExceptionInterceptor())
        .addInterceptor(UserAgentInterceptor())
        .addInterceptor(CloudflareInterceptor())
        .build()
}
