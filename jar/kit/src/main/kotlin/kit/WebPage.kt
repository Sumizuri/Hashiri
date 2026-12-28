package com.notakari.hashiri.kit

import android.net.Uri
import android.webkit.ConsoleMessage
import android.webkit.JavascriptInterface
import android.webkit.ValueCallback
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.Cookie
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

// What stands behind a web view: the page in the app's browser and what happens in it.
internal class WebPage(private val view: WebView) : Hearer {
    private val doors = LinkedHashMap<String, Any>()
    private val waiting = HashMap<String, ValueCallback<String>>()
    private var number = 0
    private var asked = 0
    private var closed = false
    var url: String? = null
        private set
    var done = false
        private set

    fun door(name: String, value: Any?) {
        if (value == null) doors.remove(name) else doors[name] = value
    }

    // The page itself is offered to the extension first, as it may want to give its own.
    fun load(url: String) {
        if (url.startsWith("javascript:")) return eval(url.removePrefix("javascript:"), null)
        this.url = url
        Host.due({ offer(url) }, false)
    }

    private fun offer(url: String) {
        if (closed) return
        val own = if (url.startsWith("http")) view.client.shouldInterceptRequest(view, Asked(url, "GET", emptyMap(), true)) else null
        val data = own?.getData()
        open(url, data?.let { String(it.readAllBytes(), charset(own.getEncoding() ?: "UTF-8")) })
    }

    fun show(base: String, html: String) {
        url = base
        open(if (base.startsWith("http")) base else "https://localhost/", html)
    }

    fun eval(code: String, answer: ValueCallback<String>?) {
        if (closed) return
        val id = (++asked).toString()
        if (answer != null) waiting[id] = answer
        Host.evalPage(start(), id, code)
    }

    fun close() {
        if (closed) return
        closed = true
        waiting.clear()
        if (number != 0) Host.closePage(number)
    }

    private fun start(): Int {
        if (number == 0) number = Host.openPage(view.getSettings().chosenAgent, this)
        return number
    }

    private fun open(url: String, html: String?) {
        if (closed) return
        done = false
        val setup = buildJsonObject {
            put("doors", JsonArray(doors.map { (name, door) -> JsonArray(listOf(JsonPrimitive(name), JsonArray(methods(door).map { JsonPrimitive(it.name) }))) }))
            put("cookies", JsonArray(url.toHttpUrlOrNull()?.let(HostCookies::loadForRequest).orEmpty().map { JsonArray(listOf(it.domain, it.name, it.value).map(::JsonPrimitive)) }))
            put("watch", true)
        }
        Host.loadPage(start(), url, html, setup.toString())
    }

    private fun methods(door: Any) = door.javaClass.methods.filter { it.isAnnotationPresent(JavascriptInterface::class.java) }

    override fun hear(words: Array<String>) {
        if (closed) return
        when (words[0]) {
            "started" -> {
                url = words[1]
                view.client.onPageStarted(view, words[1], null)
            }
            "finished" -> {
                done = true
                view.chrome.onProgressChanged(view, 100)
                view.client.onPageFinished(view, words[1])
            }
            "failed" -> {
                view.client.onReceivedError(view, Asked(words[1], "GET", emptyMap(), true), Failed(words[2]))
                view.client.onPageFinished(view, words[1])
            }
            "cookies" -> words[1].toHttpUrlOrNull()?.let { at ->
                HostCookies.saveFromResponse(at, words[2].split("; ").mapNotNull { Cookie.parse(at, "$it; path=/") })
            }
            "value" -> waiting.remove(words[1])?.onReceiveValue(words[2])
            "console" -> view.chrome.onConsoleMessage(ConsoleMessage(words[2], words[3], words[4].toInt(), ConsoleMessage.MessageLevel.valueOf(words[1])))
            "call" -> call(words[1], words[2], Json.parseToJsonElement(words[3]).jsonArray.map { it.jsonPrimitive.contentOrNull })
            "asks" -> answer(words[1], Asked(words[3], words[2], pairs(words[4]), false))
        }
    }

    private fun pairs(text: String): Map<String, String> = Json.parseToJsonElement(text).jsonArray.map { it.jsonPrimitive.content }.chunked(2).associate { it[0] to it[1] }

    // A page calls a door by its name and gives text, which is turned into what the method takes.
    private fun call(name: String, method: String, given: List<String?>) {
        val door = doors[name] ?: return
        val found = methods(door).firstOrNull { it.name == method && it.parameterTypes.size == given.size } ?: return
        val args = found.parameterTypes.mapIndexed<Class<*>, Any?> { at, kind ->
            val text = given[at]
            when (kind.name) {
                "int" -> text?.toDoubleOrNull()?.toInt() ?: 0
                "long" -> text?.toDoubleOrNull()?.toLong() ?: 0L
                "float" -> text?.toFloatOrNull() ?: 0f
                "double" -> text?.toDoubleOrNull() ?: 0.0
                "boolean" -> text == "true"
                else -> text
            }
        }
        found.invoke(door, *args.toTypedArray<Any?>())
    }

    private fun answer(id: String, request: Asked) {
        view.client.onLoadResource(view, request.getUrl().toString())
        val own = try {
            view.client.shouldInterceptRequest(view, request)
        } catch (error: Exception) {
            Host.log("warn", "A request of the page could not be answered: $error")
            null
        }
        if (id == "0") return
        val answer = buildJsonObject {
            put("id", id)
            if (own == null) put("none", true) else written(own)
        }
        Host.answerPage(number, answer.toString())
    }

    private fun kotlinx.serialization.json.JsonObjectBuilder.written(own: WebResourceResponse) {
        put("status", own.getStatusCode())
        put("reason", own.getReasonPhrase())
        val headers = LinkedHashMap(own.getResponseHeaders().orEmpty())
        own.getMimeType()?.let { kind -> if (headers.keys.none { it.equals("content-type", true) }) headers["Content-Type"] = kind }
        put("headers", JsonArray(headers.map { (name, value) -> JsonArray(listOf(JsonPrimitive(name), JsonPrimitive(value))) }))
        put("body", java.util.Base64.getEncoder().encodeToString(own.getData()?.readAllBytes() ?: ByteArray(0)))
    }

    private class Asked(private val url: String, private val method: String, private val headers: Map<String, String>, private val main: Boolean) : WebResourceRequest {
        override fun getUrl(): Uri = Uri.parse(url)

        override fun isForMainFrame(): Boolean = main

        override fun isRedirect(): Boolean = false

        override fun hasGesture(): Boolean = false

        override fun getMethod(): String = method

        override fun getRequestHeaders(): Map<String, String> = headers
    }

    private class Failed(private val text: String) : WebResourceError() {
        override fun getErrorCode(): Int = -1

        override fun getDescription(): CharSequence = text
    }
}
