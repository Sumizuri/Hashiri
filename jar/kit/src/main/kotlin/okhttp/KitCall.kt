@file:Suppress("PackageDirectoryMismatch")

package okhttp3

import com.notakari.hashiri.kit.Host
import java.io.IOException
import java.net.Proxy
import java.net.ProxySelector
import java.util.concurrent.TimeUnit
import javax.net.SocketFactory
import javax.net.ssl.HostnameVerifier
import javax.net.ssl.SSLSocketFactory
import javax.net.ssl.X509TrustManager
import kotlin.reflect.KClass
import okhttp3.ResponseBody.Companion.toResponseBody
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okio.Buffer
import okio.Timeout

// One request on its way through the interceptors and out to the app.
internal class KitCall(private val client: OkHttpClient, private val first: Request) : Call {
    private var started = false
    private var canceled = false

    override fun request(): Request = first

    override fun execute(): Response {
        check(!started) { "Already Executed" }
        started = true
        return Step(client, this, client.interceptors, 0, first) { request -> follow(request) }.proceed(first)
    }

    override fun enqueue(responseCallback: Callback) {
        Host.post {
            val response = try {
                execute()
            } catch (error: IOException) {
                responseCallback.onFailure(this, error)
                return@post
            }
            responseCallback.onResponse(this, response)
        }
    }

    override fun cancel() {
        canceled = true
    }

    override fun isExecuted(): Boolean = started

    override fun isCanceled(): Boolean = canceled

    override fun timeout(): Timeout = Timeout.NONE

    override fun addEventListener(eventListener: EventListener) {}

    override fun <T : Any> tag(type: KClass<T>): T? = null

    override fun <T> tag(type: Class<out T>): T? = null

    override fun <T : Any> tag(type: KClass<T>, computeIfAbsent: () -> T): T = computeIfAbsent()

    override fun <T : Any> tag(type: Class<T>, computeIfAbsent: () -> T): T = computeIfAbsent()

    override fun clone(): Call = KitCall(client, first)

    // Follows the answers that only point somewhere else.
    private fun follow(start: Request): Response {
        var request = start
        var before: Response? = null
        repeat(MostRedirects) {
            if (canceled) throw IOException("Canceled")
            var response = Step(client, this, client.networkInterceptors, 0, request) { send(it) }.proceed(bridged(request))
            before?.let { response = response.newBuilder().priorResponse(it.newBuilder().body(Empty).build()).build() }
            val next = redirect(response) ?: return response
            response.close()
            before = response
            request = next
        }
        throw IOException("Too many follow-up requests: $MostRedirects")
    }

    private fun redirect(response: Response): Request? {
        if (!client.followRedirects || response.code !in Redirects) return null
        val to = response.header("Location") ?: return null
        val request = response.request
        val url = request.url.resolve(to) ?: return null
        if (url.scheme != request.url.scheme && !client.followSslRedirects) return null
        val next = request.newBuilder().url(url)
        if (request.method != "GET" && request.method != "HEAD" && response.code !in setOf(307, 308)) {
            next.method("GET", null).removeHeader("Content-Type").removeHeader("Content-Length").removeHeader("Transfer-Encoding")
        }
        if (url.host != request.url.host) next.removeHeader("Authorization")
        return next.removeHeader("Cookie").build()
    }

    private fun bridged(request: Request): Request {
        val out = request.newBuilder()
        request.body?.contentType()?.let { out.header("Content-Type", it.toString()) }
        if (request.header("Cookie") == null) {
            val cookies = client.cookieJar.loadForRequest(request.url)
            if (cookies.isNotEmpty()) out.header("Cookie", cookies.joinToString("; ") { "${it.name}=${it.value}" })
        }
        return out.build()
    }

    private fun send(request: Request): Response {
        val headers = ArrayList<String>()
        for ((name, value) in request.headers) {
            // The app asks for packed answers by itself and hands them over unpacked.
            if (name.equals("Accept-Encoding", true)) continue
            headers += name
            headers += value
        }
        val body = request.body?.let { from -> Buffer().also { from.writeTo(it) }.readByteArray() }
        val sentAt = System.currentTimeMillis()
        val answer = Host.send(request.method, request.url.toString(), headers.toTypedArray(), body)
        val got = Headers.Builder()
        for (i in 1 until answer.size step 2) {
            if (answer[i].equals("Content-Encoding", true) || answer[i].equals("Content-Length", true)) continue
            got.addUnsafeNonAscii(answer[i], answer[i + 1])
        }
        val all = got.build()
        val cookies = Cookie.parseAll(request.url, all)
        if (cookies.isNotEmpty()) client.cookieJar.saveFromResponse(request.url, cookies)
        val bytes = Host.received()
        return Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(answer[0].toInt())
            .message("")
            .headers(all)
            .body(bytes.toResponseBody(all["Content-Type"]?.toMediaTypeOrNull()))
            .sentRequestAtMillis(sentAt)
            .receivedResponseAtMillis(System.currentTimeMillis())
            .build()
    }

    private companion object {
        const val MostRedirects = 20
        val Redirects = setOf(300, 301, 302, 303, 307, 308)
        val Empty = ByteArray(0).toResponseBody()
    }
}

// Where a request stands in the line of interceptors.
private class Step(
    private val client: OkHttpClient,
    private val call: Call,
    private val line: List<Interceptor>,
    private val at: Int,
    private val request: Request,
    private val end: (Request) -> Response,
) : Interceptor.Chain {
    override fun request(): Request = request

    override fun proceed(request: Request): Response =
        if (at < line.size) line[at].intercept(Step(client, call, line, at + 1, request, end)) else end(request)

    override fun connection(): Connection? = null

    override fun call(): Call = call

    override fun connectTimeoutMillis(): Int = client.connectTimeoutMillis

    override fun readTimeoutMillis(): Int = client.readTimeoutMillis

    override fun writeTimeoutMillis(): Int = client.writeTimeoutMillis

    override fun withConnectTimeout(timeout: Int, unit: TimeUnit): Interceptor.Chain = this

    override fun withReadTimeout(timeout: Int, unit: TimeUnit): Interceptor.Chain = this

    override fun withWriteTimeout(timeout: Int, unit: TimeUnit): Interceptor.Chain = this

    override val followSslRedirects: Boolean get() = client.followSslRedirects
    override val followRedirects: Boolean get() = client.followRedirects
    override val dns: Dns get() = client.dns
    override val socketFactory: SocketFactory get() = none()
    override val retryOnConnectionFailure: Boolean get() = client.retryOnConnectionFailure
    override val authenticator: Authenticator get() = none()
    override val cookieJar: CookieJar get() = client.cookieJar
    override val cache: Cache? get() = null
    override val proxy: Proxy? get() = null
    override val proxySelector: ProxySelector get() = none()
    override val proxyAuthenticator: Authenticator get() = none()
    override val sslSocketFactoryOrNull: SSLSocketFactory? get() = null
    override val x509TrustManagerOrNull: X509TrustManager? get() = null
    override val hostnameVerifier: HostnameVerifier get() = none()
    override val certificatePinner: CertificatePinner get() = none()
    override val connectionPool: ConnectionPool get() = none()
    override val eventListener: EventListener get() = none()

    private fun none(): Nothing = throw UnsupportedOperationException("The app does the sending, so this part is not here")

    override fun withDns(dns: Dns): Interceptor.Chain = this

    override fun withSocketFactory(socketFactory: SocketFactory): Interceptor.Chain = this

    override fun withRetryOnConnectionFailure(retryOnConnectionFailure: Boolean): Interceptor.Chain = this

    override fun withAuthenticator(authenticator: Authenticator): Interceptor.Chain = this

    override fun withCookieJar(cookieJar: CookieJar): Interceptor.Chain = this

    override fun withCache(cache: Cache?): Interceptor.Chain = this

    override fun withProxy(proxy: Proxy?): Interceptor.Chain = this

    override fun withProxySelector(proxySelector: ProxySelector): Interceptor.Chain = this

    override fun withProxyAuthenticator(proxyAuthenticator: Authenticator): Interceptor.Chain = this

    override fun withSslSocketFactory(sslSocketFactory: SSLSocketFactory?, x509TrustManager: X509TrustManager?): Interceptor.Chain = this

    override fun withHostnameVerifier(hostnameVerifier: HostnameVerifier): Interceptor.Chain = this

    override fun withCertificatePinner(certificatePinner: CertificatePinner): Interceptor.Chain = this

    override fun withConnectionPool(connectionPool: ConnectionPool): Interceptor.Chain = this
}
