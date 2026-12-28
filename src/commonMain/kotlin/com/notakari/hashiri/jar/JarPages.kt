package com.notakari.hashiri.jar

import com.notakari.hashiri.browser.PageBrowser
import com.notakari.hashiri.browser.PageLoadException
import com.notakari.hashiri.browser.RenderPage
import com.notakari.hashiri.browser.decodePageAnswer
import com.notakari.hashiri.browser.quoteForScript
import com.notakari.hashiri.browser.text
import com.notakari.hashiri.runtime.readEngineFile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import kotlin.concurrent.Volatile
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

// The web pages an extension opens by itself. It gives orders that never wait, and hears what happened as short lists of words.
internal class JarPages(private val browser: PageBrowser?) {
    private class Open(val ready: CompletableDeferred<RenderPage>) {
        var watch: Job? = null
        var loading: Job? = null
        var document = ""
        var finished = false
        var cookies = ""

        @Volatile
        var closed = false
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val news = Channel<List<String>>(Channel.UNLIMITED)
    private val pages = HashMap<Int, Open>()
    private var made = 0

    fun order(what: String, number: Int, with: JsonObject): Int {
        if (what == "open") return open(with.text("agent"))
        val page = pages[number] ?: return 0
        when (what) {
            "load" -> load(number, page, with)
            "eval" -> scope.launch { eval(number, page, with) }
            "answer" -> scope.launch { answer(page, with) }
            "close" -> {
                pages.remove(number)
                close(page)
            }
        }
        return number
    }

    // Everything that happened, or nothing once the time is over.
    suspend fun wait(millis: Long): JsonArray {
        val first = withTimeoutOrNull(millis.milliseconds) { news.receive() } ?: return JsonArray(emptyList())
        val all = mutableListOf(first)
        while (true) all += news.tryReceive().getOrNull() ?: break
        return JsonArray(all.map { line -> JsonArray(line.map(::JsonPrimitive)) })
    }

    fun closeAll() {
        val left = pages.values.toList()
        pages.clear()
        left.forEach(::close)
        scope.launch {
            delay(CloseLimit)
            scope.cancel()
        }
    }

    private fun open(agent: String?): Int {
        val browser = browser ?: throw PageLoadException("This source opens web pages, and the browser is off or missing")
        val number = ++made
        val page = Open(CompletableDeferred())
        pages[number] = page
        scope.launch {
            try {
                page.ready.complete(browser.page(agent) ?: throw PageLoadException("This browser can not open pages for a source"))
            } catch (error: Throwable) {
                page.ready.completeExceptionally(error)
            }
        }
        return number
    }

    private fun load(number: Int, page: Open, with: JsonObject) {
        val url = with.text("url").orEmpty()
        page.loading?.cancel()
        page.loading = scope.launch {
            try {
                val shown = page.ready.await()
                shown.runFirst("(" + readEngineFile("page.js") + ")(" + with["setup"] + ");")
                page.document = ""
                page.watch = page.watch ?: scope.launch { watch(number, page, shown) }
                val html = with.text("html")
                if (html == null) shown.load(url) else shown.loadMarkup(html, url)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                say(number, page, "failed", url, error.message ?: "The page could not be loaded")
            }
        }
    }

    // Asks the page again and again what is new. Each document that starts there has a mark of its own.
    private suspend fun watch(number: Int, page: Open, shown: RenderPage) {
        while (true) {
            delay(Pause)
            val seen = withTimeoutOrNull(AnswerLimit) { runCatching { decodePageAnswer(shown.eval(Ask)) }.getOrNull() } ?: continue
            val document = seen.text("document") ?: continue
            val url = seen.text("url").orEmpty()
            if (document != page.document) {
                page.document = document
                page.finished = false
                say(number, page, "started", url)
            }
            val cookies = seen.text("cookies").orEmpty()
            if (cookies != page.cookies) {
                page.cookies = cookies
                say(number, page, "cookies", url, cookies)
            }
            for (line in seen["news"]?.jsonArray.orEmpty()) say(number, page, *line.jsonArray.map { it.jsonPrimitive.contentOrNull.orEmpty() }.toTypedArray())
            if (!page.finished && seen.text("state") == "complete") {
                page.finished = true
                say(number, page, "finished", url)
            }
        }
    }

    private suspend fun answer(page: Open, with: JsonObject) {
        runCatching { page.ready.await().eval("window.__hashiriPage && window.__hashiriPage.answer(${with["answer"]})") }
    }

    // Android gives the value as JSON and does not wait for promises. A page may forbid eval, so an expression is placed in the script as it is.
    private suspend fun eval(number: Int, page: Open, with: JsonObject) {
        val code = with.text("code").orEmpty()
        val value = if (with["plain"]?.jsonPrimitive?.contentOrNull == "true") {
            "($code\n)"
        } else {
            "(function () { try { return (0, eval)(${quoteForScript(code)}); } catch (e) { if (e instanceof EvalError) return (function () { $code\n })(); throw e; } })()"
        }
        val script = "(function () { var v; try { v = $value; } catch (e) { console.error(String(e)); } var t = JSON.stringify(v); " +
            "return btoa(unescape(encodeURIComponent(JSON.stringify({ v: t === undefined ? \"null\" : t })))); })()"
        val answer = runCatching { decodePageAnswer(page.ready.await().eval(script)).text("v") }.getOrNull()
        say(number, page, "value", with.text("id").orEmpty(), answer ?: "null")
    }

    private fun close(page: Open) {
        page.closed = true
        page.watch?.cancel()
        page.loading?.cancel()
        scope.launch { withTimeoutOrNull(CloseLimit) { runCatching { page.ready.await().close() } } }
    }

    private fun say(number: Int, page: Open, vararg words: String) {
        if (!page.closed) news.trySend(listOf(number.toString(), *words))
    }

    private companion object {
        val Pause = 50.milliseconds
        val AnswerLimit = 3.seconds
        val CloseLimit = 10.seconds
        const val Ask = "(function () { var p = window.__hashiriPage; return p ? p.news() : ''; })()"
    }
}
