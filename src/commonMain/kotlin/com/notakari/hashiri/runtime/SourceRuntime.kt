package com.notakari.hashiri.runtime

import com.notakari.hashiri.HashiriParts
import com.notakari.hashiri.browser.ChallengeStillShowing
import com.notakari.hashiri.browser.PageScripts
import com.notakari.hashiri.browser.RecentPages
import com.dokar.quickjs.QuickJs
import com.dokar.quickjs.QuickJsException
import com.dokar.quickjs.binding.function
import com.notakari.hashiri.net.BotCheckInTheWay
import com.notakari.hashiri.net.HostRules
import com.notakari.hashiri.net.HttpRequest
import com.notakari.hashiri.net.Paces
import com.notakari.hashiri.net.RateLimit
import com.notakari.hashiri.net.SourceHttp
import com.notakari.hashiri.nowMillis
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlin.io.encoding.Base64
import kotlin.time.Duration.Companion.minutes

// One source loaded into its own QuickJS, ready to have its methods called. Calls run side by side.
public class SourceRuntime private constructor(
    public val sourceId: String,
    private val quickJs: QuickJs,
    private val desk: CallDesk,
    private val options: EngineOptions,
    override val methods: List<String>,
    override val leavesOut: Boolean,
) : SourceMethods {
    override val closed: Boolean get() = quickJs.isClosed

    override suspend fun call(method: String, args: List<JsonElement>): CallResult {
        val limit = options.callTimeoutMillis
        val started = nowMillis()
        val text = desk.ask(limit, 'c', "$method\n${JsonArray(args)}") ?: return CallResult.Failure(method, "$method gave no answer in ${limit / 1000} s", null, nowMillis() - started, timedOut = true, startedAt = started)
        return readCall(method, text, started)
    }

    // Here let and const become globals, so they last until the next line.
    override suspend fun evaluate(line: String): EvalResult {
        val limit = options.callTimeoutMillis
        val body = line.trim().replace(Regex("^(const|let|var)\\s+([A-Za-z_$][\\w$]*)\\s*="), "globalThis.$2 =")
        val wrapped = if ("await" in body) "(async () => { return ($body\n) })()" else body
        val text = desk.ask(limit, 'l', wrapped) ?: return EvalResult(false, "no answer in ${limit / 1000} s", null)
        val json = Json.parseToJsonElement(text).jsonObject
        json["error"]?.let { return EvalResult(false, it.jsonPrimitive.content, json["stack"]?.jsonPrimitive?.contentOrNull) }
        return EvalResult(true, json["shown"]?.jsonPrimitive?.contentOrNull ?: "undefined", null)
    }

    override fun close(): Unit = desk.close()

    private fun readCall(method: String, text: String, started: Long): CallResult {
        val millis = nowMillis() - started
        val json = Json.parseToJsonElement(text).jsonObject
        if (json["missing"] != null) return CallResult.Missing(method)
        json["error"]?.let {
            return CallResult.Failure(method, it.jsonPrimitive.content, json["stack"]?.jsonPrimitive?.contentOrNull, millis, startedAt = started)
        }
        return CallResult.Value(
            method = method,
            value = json["value"] ?: JsonPrimitive(null as String?),
            promised = json["promised"]?.jsonPrimitive?.boolean ?: false,
            undefined = json["undef"]?.jsonPrimitive?.boolean ?: false,
            millis = millis,
        )
    }

    public companion object {
        // Reads and compiles the scripts every source needs. An app can do it early, so its first source starts at once.
        public suspend fun prepare() {
            EngineFiles.get()
        }

        // Loads a source file and finds its Source class, or fails with the reason.
        public suspend fun load(sourceId: String, code: String, hosts: List<String>?, options: EngineOptions, fileName: String = "index.js"): SourceRuntime {
            val files = EngineFiles.get()
            val quickJs = QuickJs.create(Dispatchers.Default)
            val desk = CallDesk(quickJs) { options.host.log(LogLine(sourceId, LogLevel.Warn, "An error nobody caught: $it", nowMillis())) }
            try {
                quickJs.memoryLimit = options.memoryLimitBytes
                quickJs.evaluationTimeoutMillis = options.callTimeoutMillis
                desk.bind()
                bind(quickJs, sourceId, hosts, options, desk)
                quickJs.evaluate<Any?>("globalThis.Buffer = { isBuffer: function () { return false; } };", "before.js")
                quickJs.evaluate<Any?>(files.prelude)
                // Cheerio decodes its tables with atob while it loads, so it gets one even when sources do not.
                if (!options.giveAtob) quickJs.evaluate<Any?>("globalThis.atob = globalThis.__hs_atob;", "atob.js")
                quickJs.evaluate<Any?>(files.cheerio)
                quickJs.evaluate<Any?>(files.cryptoJs)
                quickJs.evaluate<Any?>("delete globalThis.Buffer; if (!__hs_gives_atob()) delete globalThis.atob;", "after.js")
                val wrapped = "globalThis.__hs_module = { exports: {} }; (function (module, exports) {$code\n})(globalThis.__hs_module, globalThis.__hs_module.exports);"
                quickJs.evaluate<Any?>(wrapped, fileName)
                val names = quickJs.evaluate<String>("__hs_install(${quote(sourceId)})", "install.js")
                val methods = Json.parseToJsonElement(names).jsonArray.map { it.jsonPrimitive.content }
                // From here on one evaluation stays open for good, so the desk watches the time of each call instead.
                quickJs.evaluationTimeoutMillis = 0
                desk.start()
                return SourceRuntime(sourceId, quickJs, desk, options, methods, leavesOut = "excludedTags" in code)
            } catch (error: Throwable) {
                quickJs.close()
                if (error is QuickJsException) throw SourceLoadException(error.message ?: "the file did not load", error.stack)
                throw error
            }
        }

        private fun bind(quickJs: QuickJs, sourceId: String, hosts: List<String>?, options: EngineOptions, desk: CallDesk) {
            val host = options.host
            val http = SourceHttp(sourceId, options.transport, HostRules(hosts), options.rules, options.listener, options.browser, host)
            val paces = Paces()
            quickJs.function("__hs_gives_atob") { options.giveAtob }
            quickJs.function("__hs_log") { args ->
                val level = when (args.getOrNull(0) as? String) {
                    "warn" -> LogLevel.Warn
                    "error" -> LogLevel.Error
                    "info" -> LogLevel.Info
                    "debug" -> LogLevel.Debug
                    else -> LogLevel.Log
                }
                host.log(LogLine(sourceId, level, args.getOrNull(1)?.toString().orEmpty(), nowMillis()))
                null
            }
            quickJs.function("__hs_manager") { args ->
                val limit = RateLimit((args.getOrNull(0) as? Number)?.toDouble(), (args.getOrNull(1) as? Number)?.toDouble())
                paces.place(limit.gapMillis)
            }
            desk.offer("fetch") { args ->
                val pacer = paces[args.getOrNull(0)?.toDoubleOrNull()?.toInt() ?: 0]
                val request = readRequest(args.getOrNull(1) ?: "{}")
                val answer = http.send(request, pacer)
                buildJsonObject {
                    put("status", answer.status)
                    put("headers", JsonObject(answer.headers.mapValues { JsonPrimitive(it.value) }))
                    put("data", answer.data)
                }.toString()
            }
            quickJs.function("__hs_setting") { args -> host.setting(sourceId, args.getOrNull(0)?.toString().orEmpty()) }
            desk.offer("store") { args ->
                host.store(sourceId, args.getOrNull(0).orEmpty(), args.getOrNull(1) ?: "null")
                null
            }
            desk.offer("retrieve") { args -> host.retrieve(sourceId, args.getOrNull(0).orEmpty()) }
            quickJs.function("__hs_b64_encode") { args -> Base64.encode(args.getOrNull(0)?.toString().orEmpty().encodeToByteArray()) }
            quickJs.function("__hs_b64_decode") { args ->
                val bytes = Loose.decode(args.getOrNull(0)?.toString().orEmpty())
                bytes.decodeToString(throwOnInvalidSequence = true)
            }
            desk.offer("verify") { args ->
                val url = args.getOrNull(0).orEmpty()
                if (!HostRules(hosts).allows(url)) throw IllegalArgumentException("$url is not in the hosts list of this source")
                desk.people.asking { withTimeoutOrNull(PersonLimit) { options.browser?.solve(url) ?: host.verifyInBrowser(sourceId, url) } }
                // What the person passed is known to the browser, so the requests go through it from now on.
                http.preferBrowser()
                null
            }
            val recent = RecentPages()
            desk.offer("page") { args -> runPage(sourceId, hosts, options, recent, args.getOrNull(0) ?: "{}") }
        }

        private suspend fun runPage(sourceId: String, hosts: List<String>?, options: EngineOptions, recent: RecentPages, text: String): String {
            val o = Json.parseToJsonElement(text).jsonObject
            val job = PageJob(
                url = o["url"]?.jsonPrimitive?.contentOrNull,
                html = o["html"]?.jsonPrimitive?.contentOrNull,
                baseUrl = o["baseUrl"]?.jsonPrimitive?.contentOrNull,
                script = o["script"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                timeoutMillis = o["timeoutMs"]?.jsonPrimitive?.contentOrNull?.toLongOrNull() ?: 30_000,
                beforePageScripts = o["runBeforePageScripts"]?.jsonPrimitive?.contentOrNull == "true",
            )
            val target = job.url ?: job.baseUrl
            if (target != null && !HostRules(hosts).allows(target)) {
                return buildJsonObject { put("error", "$target is not in the hosts list of this source") }.toString()
            }
            recent.find(job)?.let { value -> return buildJsonObject { put("value", value) }.toString() }
            val browser = options.browser
            val answer: Result<JsonElement> = if (browser != null) {
                runCatching { PageScripts.answer(browser.render(PageScripts.request(job))).getOrThrow() }.recoverCatching { error ->
                    // Told in the words every bot check has, so the app sees it however the source passes it on.
                    throw if (error is ChallengeStillShowing) BotCheckInTheWay(error.url, "the hidden browser could not get past it") else error
                }
            } else {
                options.host.runPage(sourceId, job).map { text -> runCatching { Json.parseToJsonElement(text) }.getOrElse { JsonPrimitive(text) } }
            }
            answer.getOrNull()?.takeIf { it != JsonNull }?.let { recent.keep(job, it) }
            return answer.fold(
                onSuccess = { value -> buildJsonObject { put("value", value) }.toString() },
                onFailure = { error -> buildJsonObject { put("error", error.message ?: "the page did not run") }.toString() },
            )
        }

        private fun readRequest(text: String): HttpRequest {
            val o = Json.parseToJsonElement(text).jsonObject
            return HttpRequest(
                url = o["url"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                method = o["method"]?.jsonPrimitive?.contentOrNull ?: "GET",
                headers = (o["headers"] as? JsonObject)?.mapValues { it.value.jsonPrimitive.content } ?: emptyMap(),
                body = o["body"]?.jsonPrimitive?.contentOrNull,
            )
        }

        // How long a person may look at a page, as the format says.
        private val PersonLimit = 3.minutes

        // Decodes like the format does, which skips line breaks and other signs that are not base64.
        private val Loose = Base64.Mime.withPadding(Base64.PaddingOption.ABSENT_OPTIONAL)

        @HashiriParts
        public fun quote(text: String): String = JsonPrimitive(text).toString()
    }
}

// A source file that could not be loaded, with the JS stack when there is one.
public open class SourceLoadException(message: String, public val stack: String?) : Exception(message)

// What a line in the console gave back.
public data class EvalResult(val ok: Boolean, val text: String, val stack: String?)
