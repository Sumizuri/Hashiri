package com.notakari.hashiri.net

import com.notakari.hashiri.browser.BrowserFetchRequest
import com.notakari.hashiri.browser.ChallengeCheck
import com.notakari.hashiri.browser.ChallengeStillShowing
import com.notakari.hashiri.browser.PageBrowser
import com.notakari.hashiri.nowMillis
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout
import kotlin.concurrent.atomics.AtomicLong
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.concurrent.atomics.incrementAndFetch

// The network rules every source gets, with the defaults the format describes.
public data class HttpRules(
    val userAgent: String? = IphoneWebViewAgent,
    val maxRedirects: Int = 5,
    val maxRetries: Int = 3,
    val cacheMillis: Long = 90_000,
    val longestWaitMillis: Long = 30_000,
    val timeoutMillis: Long = 30_000,
    val keepBodyChars: Int = 512_000,
) {
    public companion object {
        public const val IphoneWebViewAgent: String =
            "Mozilla/5.0 (iPhone; CPU iPhone OS 18_5 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Mobile/15E148"
    }
}

// The network of one source: hosts, redirects, retries, a short cache, pacing and a record of every exchange.
@OptIn(ExperimentalAtomicApi::class)
public class SourceHttp(
    private val sourceId: String,
    private val transport: Transport,
    private val hosts: HostRules,
    private val rules: HttpRules = HttpRules(),
    private val listener: ExchangeListener? = null,
    private val browser: PageBrowser? = null,
) {
    // Set once the hidden browser got past a bot check here, so later requests go through it first.
    private var browserFirst = false

    // When the browser last met a check it could not pass. For a minute after, requests fail at once instead of waiting again.
    private var browserStuckAt = 0L

    private class Cached(val response: HttpResponse, val until: Long)

    private val cache = HashMap<String, Cached>()
    private val cacheLock = Mutex()

    public suspend fun send(request: HttpRequest, pacer: Pacer? = null): HttpResponse {
        val method = request.method.uppercase()
        val headers = withAgent(request.headers)
        val first = request.copy(method = method, headers = headers)
        val key = if (method == "GET" && request.body == null) cacheKey(first) else null
        if (key != null) {
            cached(key)?.let { hit ->
                record(first, ExchangeKind.Cache, nowMillis(), hit.status, hit.headers, hit.data, note = "from the 90 second cache")
                return hit
            }
        }
        val answer = if (browser != null && browserFirst) viaBrowser(browser, first, "this source goes through the browser first") else checked(first, pacer)
        if (key != null && answer.status in 200..299) {
            cacheLock.withLock { cache[key] = Cached(answer, nowMillis() + rules.cacheMillis) }
        }
        return answer
    }

    // One request for code that follows redirects and waits by itself. The answer stays bytes, as it may be a picture.
    // Only a bot check is asked again from inside the site.
    public suspend fun sendOnce(request: HttpRequest): RawResponse {
        val first = request.copy(method = request.method.uppercase(), headers = withAgent(request.headers))
        val (raw, text) = attempt(first, 1) { null }
        val engine = browser ?: return raw
        val why = ChallengeCheck.reason(raw.status, raw.headers, text) ?: return raw
        if (request.bytes != null || nowMillis() - browserStuckAt < 60_000) return raw
        val answer = viaBrowser(engine, first, "bot check ($why), asked again in the browser")
        // The browser already read the text, so it is written again in one known way.
        val type = answer.headers["content-type"]?.substringBefore(';') ?: "text/html"
        return RawResponse(answer.status, answer.headers - "content-encoding" - "content-length" + ("content-type" to "$type; charset=utf-8"), answer.data.encodeToByteArray())
    }

    // A plain request, and when it meets a bot check, the same request again from inside a hidden page of the site.
    private suspend fun checked(request: HttpRequest, pacer: Pacer?): HttpResponse {
        val plain = follow(request, pacer)
        val engine = browser ?: return plain
        val why = ChallengeCheck.reason(plain.status, plain.headers, plain.data) ?: return plain
        if (nowMillis() - browserStuckAt < 60_000) return plain
        val answer = viaBrowser(engine, request, "bot check ($why), asked again in the browser")
        browserFirst = true
        return answer
    }

    private suspend fun viaBrowser(engine: PageBrowser, request: HttpRequest, note: String): HttpResponse {
        if (!hosts.allows(request.url)) throw SourceNetworkException("${HostRules.hostOf(request.url)} is not in the hosts list of this source")
        val started = nowMillis()
        val result = try {
            engine.fetch(BrowserFetchRequest(request.url, request.method, request.headers.filterKeys { !it.equals("user-agent", true) }, request.body))
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (error: Exception) {
            if (error is ChallengeStillShowing) {
                browserStuckAt = nowMillis()
                browserFirst = false
            }
            record(request, ExchangeKind.Failed, started, note = "browser: ${error.message}")
            throw SourceNetworkException("the browser could not get ${request.url}: ${error.message}")
        }
        val headers = result.headers.mapKeys { it.key.lowercase() }
        record(request, ExchangeKind.Browser, started, result.statusCode, headers, result.body, note = note)
        return HttpResponse(result.statusCode, headers, result.body, result.url.ifEmpty { request.url })
    }

    private suspend fun follow(start: HttpRequest, pacer: Pacer?): HttpResponse {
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
            if (!redirect || postKept) return toResponse(current, raw)
            if (hops >= rules.maxRedirects) throw SourceNetworkException("more than ${rules.maxRedirects} redirects from ${start.url}")
            hops++
            val next = resolveUrl(current.url, location)
            current = if (raw.status == 303 || ((raw.status == 301 || raw.status == 302) && current.method != "GET")) {
                current.copy(url = next, method = "GET", body = null, headers = current.headers.filterKeys { !it.equals("content-type", true) })
            } else {
                current.copy(url = next)
            }
        }
    }

    private suspend fun withRetries(request: HttpRequest, pacer: Pacer?): RawResponse {
        var attempt = 1
        while (true) {
            pacer?.await()
            var wait: Long? = null
            val (raw) = attempt(request, attempt) { raw ->
                val retryable = raw.status == 429 || (raw.status == 503 && raw.headers["retry-after"] != null)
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
        val type = raw.headers["content-type"]
        val text = if (type.orEmpty().startsWith("image/")) "" else readBody(raw.body, type)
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

    private fun toResponse(request: HttpRequest, raw: RawResponse): HttpResponse =
        HttpResponse(raw.status, raw.headers, readBody(raw.body, raw.headers["content-type"]), request.url)

    private fun withAgent(headers: Map<String, String>): Map<String, String> {
        val agent = rules.userAgent ?: return headers
        return if (headers.keys.any { it.equals("user-agent", true) }) headers else headers + ("User-Agent" to agent)
    }

    private fun cacheKey(request: HttpRequest): String =
        request.url + "\n" + request.headers.entries.sortedBy { it.key.lowercase() }.joinToString("\n") { "${it.key.lowercase()}:${it.value}" }

    private suspend fun cached(key: String): HttpResponse? = cacheLock.withLock {
        val hit = cache[key] ?: return@withLock null
        if (hit.until < nowMillis()) {
            cache.remove(key)
            null
        } else {
            hit.response
        }
    }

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

    private companion object {
        val ids = AtomicLong(0)
    }
}
