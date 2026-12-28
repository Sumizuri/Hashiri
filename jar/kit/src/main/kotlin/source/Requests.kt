@file:JvmName("RequestsKt")
@file:Suppress("PackageDirectoryMismatch", "FunctionName")

package eu.kanade.tachiyomi.network

import java.util.concurrent.TimeUnit
import okhttp3.CacheControl
import okhttp3.FormBody
import okhttp3.Headers
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Request
import okhttp3.RequestBody

private val TenMinutes = CacheControl.Builder().maxAge(10, TimeUnit.MINUTES).build()
private val NoHeaders = Headers.Builder().build()
private val NoBody: RequestBody = FormBody.Builder().build()

public fun GET(url: String, headers: Headers = NoHeaders, cache: CacheControl = TenMinutes): Request = GET(url.toHttpUrl(), headers, cache)

public fun GET(url: HttpUrl, headers: Headers = NoHeaders, cache: CacheControl = TenMinutes): Request =
    Request.Builder().url(url).headers(headers).cacheControl(cache).build()

public fun POST(url: String, headers: Headers = NoHeaders, body: RequestBody = NoBody, cache: CacheControl = TenMinutes): Request =
    Request.Builder().url(url).post(body).headers(headers).cacheControl(cache).build()
