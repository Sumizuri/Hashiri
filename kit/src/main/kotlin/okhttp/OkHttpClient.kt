@file:Suppress("PackageDirectoryMismatch")

package okhttp3

import com.notakari.hashiri.kit.HostCookies
import java.net.Proxy
import java.net.ProxySelector
import java.security.cert.CertificateException
import java.security.cert.X509Certificate
import java.time.Duration
import java.util.concurrent.TimeUnit
import javax.net.SocketFactory
import javax.net.ssl.HostnameVerifier
import javax.net.ssl.SSLSocketFactory
import javax.net.ssl.X509TrustManager

// The app checks every certificate itself, so nothing an extension puts here is ever asked.
private object Checked : X509TrustManager {
    override fun checkClientTrusted(chain: Array<X509Certificate>, kind: String): Unit = throw CertificateException("The app checks certificates itself")

    override fun checkServerTrusted(chain: Array<X509Certificate>, kind: String): Unit = throw CertificateException("The app checks certificates itself")

    override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
}

// The client extensions change and call. The app does the real sending, so most switches only remember their value.
public open class OkHttpClient internal constructor(private val from: Builder) : Call.Factory, WebSocket.Factory {
    public constructor() : this(Builder())

    @get:JvmName("interceptors")
    public val interceptors: List<Interceptor> = from.interceptors.toList()

    @get:JvmName("networkInterceptors")
    public val networkInterceptors: List<Interceptor> = from.networkInterceptors.toList()

    @get:JvmName("cookieJar")
    public val cookieJar: CookieJar = from.cookieJar

    @get:JvmName("followRedirects")
    public val followRedirects: Boolean = from.followRedirects

    @get:JvmName("followSslRedirects")
    public val followSslRedirects: Boolean = from.followSslRedirects

    @get:JvmName("retryOnConnectionFailure")
    public val retryOnConnectionFailure: Boolean = from.retryOnConnectionFailure

    @get:JvmName("dispatcher")
    public val dispatcher: Dispatcher = from.dispatcher ?: Dispatcher()

    @get:JvmName("cache")
    public val cache: Cache? = null

    @get:JvmName("dns")
    public val dns: Dns get() = from.dns ?: Dns.SYSTEM

    @get:JvmName("protocols")
    public val protocols: List<Protocol> = from.protocols

    @get:JvmName("callTimeoutMillis")
    public val callTimeoutMillis: Int = from.callTimeout

    @get:JvmName("connectTimeoutMillis")
    public val connectTimeoutMillis: Int = from.connectTimeout

    @get:JvmName("readTimeoutMillis")
    public val readTimeoutMillis: Int = from.readTimeout

    @get:JvmName("writeTimeoutMillis")
    public val writeTimeoutMillis: Int = from.writeTimeout

    @get:JvmName("authenticator")
    public val authenticator: Authenticator = Authenticator.NONE

    @get:JvmName("proxyAuthenticator")
    public val proxyAuthenticator: Authenticator = Authenticator.NONE

    @get:JvmName("certificatePinner")
    public val certificatePinner: CertificatePinner get() = CertificatePinner.DEFAULT

    @get:JvmName("hostnameVerifier")
    public val hostnameVerifier: HostnameVerifier get() = HostnameVerifier { _, _ -> false }

    @get:JvmName("proxy")
    public val proxy: Proxy? = null

    @get:JvmName("proxySelector")
    public val proxySelector: ProxySelector get() = ProxySelector.getDefault()

    @get:JvmName("sslSocketFactory")
    public val sslSocketFactory: SSLSocketFactory get() = SSLSocketFactory.getDefault() as SSLSocketFactory

    @get:JvmName("x509TrustManager")
    public val x509TrustManager: X509TrustManager? get() = Checked

    override fun newCall(request: Request): Call = KitCall(this, request)

    override fun newWebSocket(request: Request, listener: WebSocketListener): WebSocket =
        throw java.io.IOException("Web sockets do not work here")

    public fun newBuilder(): Builder = Builder(this)

    public class Builder() {
        internal val interceptors = ArrayList<Interceptor>()
        internal val networkInterceptors = ArrayList<Interceptor>()
        internal var cookieJar: CookieJar = HostCookies
        internal var followRedirects = true
        internal var followSslRedirects = true
        internal var retryOnConnectionFailure = true
        internal var dispatcher: Dispatcher? = null
        internal var dns: Dns? = null
        internal var protocols: List<Protocol> = listOf(Protocol.HTTP_2, Protocol.HTTP_1_1)
        internal var callTimeout = 0
        internal var connectTimeout = 30_000
        internal var readTimeout = 30_000
        internal var writeTimeout = 30_000

        internal constructor(client: OkHttpClient) : this() {
            interceptors += client.interceptors
            networkInterceptors += client.networkInterceptors
            cookieJar = client.cookieJar
            followRedirects = client.followRedirects
            followSslRedirects = client.followSslRedirects
            retryOnConnectionFailure = client.retryOnConnectionFailure
            dispatcher = client.dispatcher
            dns = client.from.dns
            protocols = client.protocols
            callTimeout = client.callTimeoutMillis
            connectTimeout = client.connectTimeoutMillis
            readTimeout = client.readTimeoutMillis
            writeTimeout = client.writeTimeoutMillis
        }

        public fun interceptors(): MutableList<Interceptor> = interceptors

        public fun networkInterceptors(): MutableList<Interceptor> = networkInterceptors

        public fun addInterceptor(interceptor: Interceptor): Builder = apply { interceptors += interceptor }

        public fun addNetworkInterceptor(interceptor: Interceptor): Builder = apply { networkInterceptors += interceptor }

        public fun cookieJar(cookieJar: CookieJar): Builder = apply { this.cookieJar = cookieJar }

        public fun followRedirects(followRedirects: Boolean): Builder = apply { this.followRedirects = followRedirects }

        public fun followSslRedirects(followProtocolRedirects: Boolean): Builder = apply { followSslRedirects = followProtocolRedirects }

        public fun retryOnConnectionFailure(retryOnConnectionFailure: Boolean): Builder =
            apply { this.retryOnConnectionFailure = retryOnConnectionFailure }

        public fun dispatcher(dispatcher: Dispatcher): Builder = apply { this.dispatcher = dispatcher }

        public fun dns(dns: Dns): Builder = apply { this.dns = dns }

        public fun protocols(protocols: List<Protocol>): Builder = apply { this.protocols = protocols }

        public fun cache(cache: Cache?): Builder = this

        public fun connectionPool(connectionPool: ConnectionPool): Builder = this

        public fun connectionSpecs(connectionSpecs: List<ConnectionSpec>): Builder = this

        public fun authenticator(authenticator: Authenticator): Builder = this

        public fun proxyAuthenticator(proxyAuthenticator: Authenticator): Builder = this

        public fun proxy(proxy: Proxy?): Builder = this

        public fun proxySelector(proxySelector: ProxySelector): Builder = this

        public fun socketFactory(socketFactory: SocketFactory): Builder = this

        public fun sslSocketFactory(sslSocketFactory: SSLSocketFactory, trustManager: X509TrustManager): Builder = this

        public fun hostnameVerifier(hostnameVerifier: HostnameVerifier): Builder = this

        public fun certificatePinner(certificatePinner: CertificatePinner): Builder = this

        public fun eventListener(eventListener: EventListener): Builder = this

        public fun eventListenerFactory(eventListenerFactory: EventListener.Factory): Builder = this

        public fun fastFallback(fastFallback: Boolean): Builder = this

        public fun callTimeout(timeout: Long, unit: TimeUnit): Builder = apply { callTimeout = unit.toMillis(timeout).toInt() }

        public fun connectTimeout(timeout: Long, unit: TimeUnit): Builder = apply { connectTimeout = unit.toMillis(timeout).toInt() }

        public fun readTimeout(timeout: Long, unit: TimeUnit): Builder = apply { readTimeout = unit.toMillis(timeout).toInt() }

        public fun writeTimeout(timeout: Long, unit: TimeUnit): Builder = apply { writeTimeout = unit.toMillis(timeout).toInt() }

        public fun callTimeout(duration: Duration): Builder = callTimeout(duration.toMillis(), TimeUnit.MILLISECONDS)

        public fun connectTimeout(duration: Duration): Builder = connectTimeout(duration.toMillis(), TimeUnit.MILLISECONDS)

        public fun readTimeout(duration: Duration): Builder = readTimeout(duration.toMillis(), TimeUnit.MILLISECONDS)

        public fun writeTimeout(duration: Duration): Builder = writeTimeout(duration.toMillis(), TimeUnit.MILLISECONDS)

        public fun callTimeout(duration: kotlin.time.Duration): Builder = callTimeout(duration.inWholeMilliseconds, TimeUnit.MILLISECONDS)

        public fun connectTimeout(duration: kotlin.time.Duration): Builder = connectTimeout(duration.inWholeMilliseconds, TimeUnit.MILLISECONDS)

        public fun readTimeout(duration: kotlin.time.Duration): Builder = readTimeout(duration.inWholeMilliseconds, TimeUnit.MILLISECONDS)

        public fun writeTimeout(duration: kotlin.time.Duration): Builder = writeTimeout(duration.inWholeMilliseconds, TimeUnit.MILLISECONDS)

        public fun pingInterval(interval: Long, unit: TimeUnit): Builder = this

        public fun pingInterval(interval: Duration): Builder = this

        public fun pingInterval(interval: kotlin.time.Duration): Builder = this

        public fun build(): OkHttpClient = OkHttpClient(this)
    }
}
