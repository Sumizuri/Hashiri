package com.notakari.hashiri.jar

import com.dokar.quickjs.QuickJs
import com.dokar.quickjs.binding.function
import com.notakari.hashiri.net.HostRules
import com.notakari.hashiri.net.HttpRequest
import com.notakari.hashiri.net.HttpRules
import com.notakari.hashiri.net.SourceHttp
import com.notakari.hashiri.net.decodeCharset
import com.notakari.hashiri.nowMillis
import com.notakari.hashiri.runtime.EngineOptions
import com.notakari.hashiri.runtime.LogLevel
import com.notakari.hashiri.runtime.LogLine
import kotlin.concurrent.Volatile
import kotlin.io.encoding.Base64
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

// Answers what the translated code asks for from outside: its own classes, the network, settings and the system.
internal class JarHost(
    private val sourceId: String,
    private val path: ClassPath,
    private val options: EngineOptions,
    pictures: PictureTool?,
    private val thread: CoroutineDispatcher,
    private val keeper: PackKeeper?,
) {
    private val pictures = pictures ?: systemPictures()
    private val classes = ClassWriter(path)
    private var received = ByteArray(0)
    private val kept = HashMap<String, String?>()
    private val pages = JarPages(options.browser)
    private val engines = HashMap<Int, QuickJs>()
    private var enginesMade = 0
    private val http = SourceHttp(sourceId, options.transport, HostRules(null), options.rules, options.listener, options.browser, options.host)

    // Set when nobody waits for the extension any more, so it stops at its next request.
    @Volatile
    var closed = false

    fun bind(js: QuickJs) {
        js.function("__jar_class") { args ->
            keeper?.use(text(args, 0))
            classes.classText(text(args, 0))
        }
        js.function("__jar_method") { args ->
            keeper?.use(text(args, 0) + " " + text(args, 1))
            classes.methodText(text(args, 0), text(args, 1))
        }
        js.function("__jar_file") { args -> path.file(text(args, 0)) }
        js.function("__jar_wait") { args ->
            JarSystem.hold { delay(number(args, 0).coerceIn(0, 600_000)) }
            null
        }
        bindTexts(js)
        bindPages(js)
        js.function("__jar_page") { args -> readPage(text(args, 0), text(args, 1), args.getOrNull(2) == true) }
        js.function("__jar_inflate") { args -> JarSystem.inflate(bytes(args, 0), args[1] == true) }
        js.function("__jar_send") { args -> send(text(args, 0), args.getOrNull(1) as? ByteArray) }
        js.function("__jar_received") { received }
        js.function("__jar_agent") { options.rules.userAgent ?: HttpRules.IphoneWebViewAgent }
        js.function("__jar_setting") { args ->
            setting(text(args, 0))
        }
        js.function("__jar_keep") { args ->
            val value = args.getOrNull(1) as? String
            kept[text(args, 0)] = value
            JarSystem.hold { options.host.store(sourceId, text(args, 0), JsonPrimitive(value).toString()) }
            null
        }
        js.function("__jar_log") { args ->
            val level = LogLevel.entries.firstOrNull { it.name.equals(text(args, 0), ignoreCase = true) } ?: LogLevel.Log
            options.host.log(LogLine(sourceId, level, text(args, 1), nowMillis()))
            null
        }
        js.function("__jar_open_picture") { args -> pictures?.open(bytes(args, 0))?.let(::flat) }
        js.function("__jar_pack_picture") { args ->
            val picture = OpenPicture(number(args, 1).toInt(), number(args, 2).toInt(), bytes(args, 0))
            checkNotNull(pictures) { "this app can not write pictures" }.pack(picture, text(args, 3), number(args, 4).toInt())
        }
        js.function("__jar_draw_words") { args ->
            pictures?.words(text(args, 0), (args[1] as Number).toFloat(), args[2] == true, (args[3] as Number).toFloat())?.let(::flat)
        }
        js.function("__jar_measure") { args -> pictures?.measure(text(args, 0), (args[1] as Number).toFloat(), args[2] == true)?.toList() }
    }

    // Web pages, and scripts an extension runs by itself, apart from the machine it runs in.
    private fun bindPages(js: QuickJs) {
        js.function("__jar_web") { args -> pages.order(text(args, 0), number(args, 1).toInt(), Json.parseToJsonElement(text(args, 2)).jsonObject) }
        js.function("__jar_web_wait") { args -> JarSystem.hold { pages.wait(number(args, 0).coerceIn(0, 600_000)) }.toString() }
        js.function("__jar_engine_open") {
            val engine = QuickJs.create(thread)
            engine.memoryLimit = options.memoryLimitBytes
            engine.evaluationTimeoutMillis = options.callTimeoutMillis
            engines[++enginesMade] = engine
            enginesMade
        }
        js.function("__jar_engine") { args ->
            val engine = checkNotNull(engines[number(args, 0).toInt()]) { "this engine was closed" }
            JarSystem.hold { engine.evaluate<Any?>(text(args, 1), "script.js") }
        }
        js.function("__jar_engine_close") { args ->
            engines.remove(number(args, 0).toInt())?.close()
            null
        }
    }

    // Ends what an extension left open.
    fun end() {
        pages.closeAll()
        engines.values.forEach { it.close() }
        engines.clear()
    }

    private fun bindTexts(js: QuickJs) {
        js.function("__jar_encode") { args -> JarSystem.encode(text(args, 0), text(args, 1)) }
        js.function("__jar_decode") { args -> decodeCharset(bytes(args, 1), text(args, 0)).orEmpty() }
        js.function("__jar_charset") { args -> JarSystem.knowsCharset(text(args, 0)) }
        js.function("__jar_b64") { args ->
            val base = if (args[1] == true) Base64.UrlSafe else Base64.Default
            val padding = if (args[2] == true) Base64.PaddingOption.PRESENT else Base64.PaddingOption.ABSENT
            base.withPadding(padding).encode(bytes(args, 0))
        }
        js.function("__jar_unb64") { args ->
            // What is wrong comes back as text.
            try {
                Base64Reader(Base64Reader.Kind.entries[number(args, 1).toInt()]).read(text(args, 0))
            } catch (error: IllegalArgumentException) {
                error.message
            }
        }
        js.function("__jar_digest") { args -> JarSystem.digest(text(args, 0), bytes(args, 1)) }
        js.function("__jar_secret") { args ->
            try {
                JarSecrets.run(text(args, 0), text(args, 1), args.drop(2).map { it as? ByteArray })
            } catch (failed: SecretFailure) {
                failed.kind + "|" + failed.message
            }
        }
        js.function("__jar_locale") { args -> JarSystem.words(text(args, 0), text(args, 1), text(args, 2)) }
        js.function("__jar_zone") { args -> JarSystem.zoneOffset(text(args, 0), number(args, 1)) }
    }

    // A setting the person picked, or a text the extension kept for itself.
    private fun setting(name: String): String? {
        if (name.startsWith("pick:")) return options.host.setting(sourceId, name.substringAfter(':'))
        return kept.getOrPut(name) {
            JarSystem.hold { options.host.retrieve(sourceId, name) }?.let { (Json.parseToJsonElement(it) as? JsonPrimitive)?.contentOrNull }
        }
    }

    // Sends a request while the translated code waits. The body of the answer is fetched after it, so its bytes stay bytes.
    private fun send(asked: String, body: ByteArray?): String {
        if (closed) return buildJsonObject { put("error", "Canceled") }.toString()
        val json = Json.parseToJsonElement(asked).jsonObject
        val list = json.getValue("headers").jsonArray.map { it.jsonPrimitive.content }
        val headers = list.chunked(2).groupBy({ it[0].lowercase() }) { it }
            .values.associate { same -> same.first()[0] to same.joinToString(", ") { it[1] } }
        val request = HttpRequest(
            url = json.getValue("url").jsonPrimitive.content,
            method = json.getValue("method").jsonPrimitive.content,
            headers = headers,
            bytes = body,
        )
        val answer = runCatching { JarSystem.hold { http.sendOnce(request) } }
            .getOrElse { error -> return buildJsonObject { put("error", error.message ?: "the request failed") }.toString() }
        received = answer.body
        val head = listOf(answer.status.toString()) + answer.headers.flatMap { listOf(it.key, it.value) }
        return buildJsonObject { put("head", JsonArray(head.map(::JsonPrimitive))) }.toString()
    }

    // The size and the pixels in one run of bytes, which is one trip instead of three.
    private fun flat(picture: OpenPicture): ByteArray {
        val out = ByteArray(8 + picture.pixels.size)
        listOf(picture.width, picture.height).forEachIndexed { at, value ->
            repeat(4) { out[at * 4 + it] = (value shr (it * 8)).toByte() }
        }
        picture.pixels.copyInto(out, 8)
        return out
    }

    private fun text(args: Array<Any?>, at: Int): String = args.getOrNull(at)?.toString().orEmpty()

    private fun number(args: Array<Any?>, at: Int): Long = (args.getOrNull(at) as? Number)?.toLong() ?: 0

    private fun bytes(args: Array<Any?>, at: Int): ByteArray = args[at] as ByteArray
}
