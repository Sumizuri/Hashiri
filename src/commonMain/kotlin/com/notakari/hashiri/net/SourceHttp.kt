package com.notakari.hashiri.net

import com.notakari.hashiri.browser.BrowserFetchRequest
import com.notakari.hashiri.browser.ChallengeCheck
import com.notakari.hashiri.browser.ChallengeStillShowing
import com.notakari.hashiri.browser.PageBrowser
import com.notakari.hashiri.nowMillis
import com.notakari.hashiri.runtime.EngineHost
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeout
import kotlin.concurrent.Volatile
import kotlin.concurrent.atomics.AtomicLong
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.concurrent.atomics.incrementAndFetch
import kotlin.io.encoding.Base64

// The network rules every source gets, with the defaults the format describes.
public data class HttpRules(
    val userAgent: String? = IphoneWebViewAgent,
    val maxRedirects: Int = 5,
    val maxRetries: Int = 3,
    val cacheMillis: Long = 90_000,
    val longestWaitMillis: Long = 30_000,
    val timeoutMillis: Long = 30_000,
    val keepBodyChars: Int = 512_000,
    // Fails a request that ends at a bot check nobody passed. Off hands the page of the check to the source, as the format does.
    val failOnCheck: Boolean = false,
) {
    public companion object {
        public const val IphoneWebViewAgent: String =
            "Mozilla/5.0 (iPhone; CPU iPhone OS 18_5 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Mobile/15E148"
    }
}

// The headers that sign in to a site.
private val signInHeaders = setOf("authorization", "proxy-authorization", "cookie")

// The network of one source: hosts, redirects, retries, a short cache, pacing and a record of every exchange.
@OptIn(ExperimentalAtomicApi::class)
public class SourceHttp(
    private val sourceId: String,
    private val transport: Transport,
    private val hosts: HostRules,
    private val rules: HttpRules = HttpRules(),
    private val listener: ExchangeListener? = null,
    private val browser: PageBrowser? = null,
    private val host: EngineHost? = null,
) {
    // Set once the hidden browser got past a bot check here, so later requests go through it first.
    @Volatile
    private var browserFirst: Boolean? = null

    // When the browser last met a check it could not pass, or broke by itself. For a minute after, nobody waits for it again.
    @Volatile
    private var browserStuckAt = 0L

    @Volatile
    private var browserBrokeAt = 0L

    private val cache = AnswerCache(rules.cacheMillis)

    // One request whose answer is read as text, with its redirects and waits, and through the browser when a bot check is in the way.
    public suspend fun send(request: HttpRequest, pacer: Pacer? = null): HttpResponse {
        val first = ready(request)
        if (first.method != "GET" || first.body != null || rules.cacheMillis <= 0) return ask(first, pacer, binary = false).text()
        val found = cache.answer(cacheKey(first)) { ask(first, pacer, binary = false).text() }
        if (found.kept) found.response.let { record(first, ExchangeKind.Cache, nowMillis(), it.status, it.headers, it.data, note = "from the 90 second cache") }
        return found.response
    }

    // The same for something that is not text, such as a picture. Nothing is kept for later.
    public suspend fun load(request: HttpRequest): RawResponse = ask(ready(request), null, binary = true).bytes()

    // One request for code that follows redirects and waits by itself. Only a bot check is asked again from inside the site.
    public suspend fun sendOnce(request: HttpRequest): RawResponse {
        val first = ready(request)
        val (raw, text) = attempt(first, 1) { null }
        val engine = browser ?: return raw
        val why = ChallengeCheck.reason(raw.status, raw.headers, text) ?: return raw
        if (request.bytes != null || quiet()) return raw
        return viaBrowser(engine, first, "bot check ($why), asked again in the browser", binary = true).bytes()
    }

    // Sends the requests of this source through the browser from now on, as it has something the plain ones lack.
    public suspend fun preferBrowser() {
        if (browser == null || browserFirst == true) return
        browserFirst = true
        host?.rememberBrowser(sourceId)
    }

    // What came back, from the network or from the browser, which hands bytes over as base64 text.
    private inner class Got(val url: String, val status: Int, val headers: Map<String, String>, val raw: ByteArray?, val written: String, val packed: Boolean) {
        fun text() = HttpResponse(status, headers, if (raw != null) readBody(raw, headers["content-type"]) else written, url)

        // The browser unpacked the answer already, so its size and packing say nothing any more.
        fun bytes(): RawResponse = when {
            raw != null -> RawResponse(status, headers, raw)
            else -> RawResponse(status, headers - "content-encoding" - "content-length", if (packed) Base64.decode(written) else written.encodeToByteArray())
        }
    }

    private fun ready(request: HttpRequest) = request.copy(method = request.method.uppercase(), headers = withAgent(request.headers))

    private fun quiet() = recent(maxOf(browserStuckAt, browserBrokeAt))

    private fun recent(trouble: Long) = trouble > (browser?.passedAt ?: 0) && nowMillis() - trouble < QuietMillis

    private suspend fun ask(request: HttpRequest, pacer: Pacer?, binary: Boolean): Got {
        val engine = browser ?: return checked(request, pacer, binary)
        val first = browserFirst ?: (host?.needsBrowser(sourceId) == true).also { browserFirst = it }
        if (!first || request.bytes != null || recent(browserBrokeAt)) return checked(request, pacer, binary)
        return try {
            viaBrowser(engine, request, "this source goes through the browser first", binary)
        } catch (broken: BrowserBroke) {
            // The browser broke and not the check, so the plain request may still get through.
            checked(request, pacer, binary)
        }
    }

    // A plain request, and when it meets a bot check, the same request again from inside a hidden page of the site.
    private suspend fun checked(request: HttpRequest, pacer: Pacer?, binary: Boolean): Got {
        val (last, raw) = follow(request, pacer)
        val plain = Got(last.url, raw.status, raw.headers, raw.body, "", packed = false)
        val why = ChallengeCheck.reason(raw.status, raw.headers, readable(raw)) ?: return plain
        val engine = browser
        if (engine == null || request.bytes != null || quiet()) {
            if (rules.failOnCheck) throw BotCheckInTheWay(request.url, why)
            return plain
        }
        return try {
            viaBrowser(engine, request, "bot check ($why), asked again in the browser", binary).also { preferBrowser() }
        } catch (broken: BrowserBroke) {
            throw if (rules.failOnCheck) BotCheckInTheWay(request.url, broken.message ?: why) else broken
        }
    }

    private suspend fun viaBrowser(engine: PageBrowser, request: HttpRequest, note: String, binary: Boolean): Got {
        if (!hosts.allows(request.url)) throw SourceNetworkException("${HostRules.hostOf(request.url)} is not in the hosts list of this source")
        val started = nowMillis()
        val result = try {
            engine.fetch(BrowserFetchRequest(request.url, request.method, request.headers.filterKeys { !it.equals("user-agent", true) }, request.body, binary))
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (error: Exception) {
            val stuck = error is ChallengeStillShowing
            if (stuck) browserStuckAt = nowMillis() else browserBrokeAt = nowMillis()
            if (stuck) browserFirst = false
            record(request, ExchangeKind.Failed, started, note = "browser: ${error.message}")
            throw if (stuck) BotCheckInTheWay(request.url, "the hidden browser could not get past it") else BrowserBroke("the browser could not get ${request.url}: ${error.message}")
        }
        val headers = result.headers.mapKeys { it.key.lowercase() }
        record(request, ExchangeKind.Browser, started, result.statusCode, headers, if (result.binary) "" else result.body, bytes = result.body.length, note = note)
        return Got(result.url.ifEmpty { request.url }, result.statusCode, headers, null, result.body, result.binary)
    }

    // Follows redirects and gives the last request with its answer.
    private suspend fun follow(start: HttpRequest, pacer: Pacer?): Pair<HttpRequest, RawResponse> {
        var current = start
        var hops = 0
        while (true) {
            if (!hosts.allows(current.url)) {
                val host = HostRules.hostOf(current.url) ?: current.url
                record(current, ExchangeKind.Blocked, nowMillis(), note = "$host is not in hosts")
                throw SourceNetworkException("$host is not in the hosts list of this source")
            }
            val raw = withRetries(current, pacer)
            val location = raw.headers["location"]
            val redirect = location != null && raw.status in 300..399 && raw.status != 304
            val postKept = current.method == "POST" && (raw.status == 301 || raw.status == 302)
            if (!redirect || postKept) return current to raw
            if (hops >= rules.maxRedirects) throw SourceNetworkException("more than ${rules.maxRedirects} redirects from ${start.url}")
            hops++
            val next = resolveUrl(current.url, location)
            if (leavesSite(current.url, next)) {
                current = current.copy(headers = current.headers.filterKeys { it.lowercase() !in signInHeaders })
            }
            current = if (raw.status == 303 || ((raw.status == 301 || raw.status == 302) && current.method != "GET")) {
                current.copy(url = next, method = "GET", body = null, headers = current.headers.filterKeys { !it.equals("content-type", true) })
            } else {
                current.copy(url = next)
            }
        }
    }

    // Whether a redirect goes to another host, or from https to plain http. What signs in to the first site is not sent there.
    private fun leavesSite(from: String, to: String): Boolean {
        val open = from.startsWith("https:", ignoreCase = true) && !to.startsWith("https:", ignoreCase = true)
        return open || HostRules.hostOf(from) != HostRules.hostOf(to)
    }

    private suspend fun withRetries(request: HttpRequest, pacer: Pacer?): RawResponse {
        var attempt = 1
        while (true) {
            pacer?.await()
            var wait: Long? = null
            val (raw) = attempt(request, attempt) { raw ->
                // A bot check does not go away by waiting.
                val retryable = raw.headers["cf-mitigated"] == null && (raw.status == 429 || (raw.status == 503 && raw.headers["retry-after"] != null))
                wait = if (retryable && attempt <= rules.maxRetries) waitFor(raw, attempt) else null
                wait?.let { "waiting ${it / 1000.0} s, then retry $attempt" }
            }
            delay(wait ?: return raw)
            attempt++
        }
    }

    // Sends a request one time and records it, with a note about what comes next. Gives the answer and its text.
    private suspend fun attempt(request: HttpRequest, attempt: Int, note: (RawResponse) -> String?): Pair<RawResponse, String> {
        val started = nowMillis()
        val raw = try {
            withTimeout(rules.timeoutMillis) { transport.send(request) }
        } catch (cancel: CancellationException) {
            if (nowMillis() - started >= rules.timeoutMillis) {
                record(request, ExchangeKind.Failed, started, attempt = attempt, note = "no answer in ${rules.timeoutMillis / 1000} s")
                throw SourceNetworkException("${request.url} gave no answer in ${rules.timeoutMillis / 1000} s")
            }
            throw cancel
        } catch (error: Exception) {
            record(request, ExchangeKind.Failed, started, attempt = attempt, note = error.message ?: error.toString())
            throw SourceNetworkException(error.message ?: "the request to ${request.url} failed")
        }
        val text = readable(raw)
        record(
            request, ExchangeKind.Network, started, raw.status, raw.headers, text, raw.body.size, attempt,
            redirectedTo = raw.headers["location"]?.let { resolveUrl(request.url, it) },
            note = note(raw),
        )
        return raw to text
    }

    private fun waitFor(raw: RawResponse, attempt: Int): Long {
        val asked = raw.headers["retry-after"]?.trim()?.toDoubleOrNull()?.let { (it * 1000).toLong() }
        val backoff = 1000L shl (attempt - 1)
        return (asked ?: backoff).coerceIn(0, rules.longestWaitMillis)
    }

    // The text of an answer for a look inside, where a picture has none.
    private fun readable(raw: RawResponse): String {
        val type = raw.headers["content-type"]
        return if (type.orEmpty().startsWith("image/")) "" else readBody(raw.body, type)
    }

    private fun withAgent(headers: Map<String, String>): Map<String, String> {
        val agent = rules.userAgent ?: return headers
        return if (headers.keys.any { it.equals("user-agent", true) }) headers else headers + ("User-Agent" to agent)
    }

    private fun cacheKey(request: HttpRequest): String =
        request.url + "\n" + request.headers.entries.sortedBy { it.key.lowercase() }.joinToString("\n") { "${it.key.lowercase()}:${it.value}" }

    private fun record(
        request: HttpRequest,
        kind: ExchangeKind,
        started: Long,
        status: Int? = null,
        headers: Map<String, String> = emptyMap(),
        body: String? = null,
        bytes: Int = body?.length ?: 0,
        attempt: Int = 1,
        redirectedTo: String? = null,
        note: String? = null,
    ) {
        val watcher = listener ?: return
        watcher.onExchange(
            Exchange(
                id = ids.incrementAndFetch(),
                sourceId = sourceId,
                request = request,
                kind = kind,
                status = status,
                responseHeaders = headers,
                responseBody = body?.take(rules.keepBodyChars),
                responseBytes = bytes,
                startedAt = started,
                millis = nowMillis() - started,
                attempt = attempt,
                redirectedTo = redirectedTo,
                note = note,
            ),
        )
    }

    // The browser itself failed, which says nothing about the site.
    private class BrowserBroke(message: String) : SourceNetworkException(message)

    private companion object {
        const val QuietMillis = 60_000L
        val ids = AtomicLong(0)
    }
}
