package com.notakari.hashiri.jar

import com.dokar.quickjs.QuickJs
import com.dokar.quickjs.QuickJsException
import com.dokar.quickjs.QuickJsInterruptedException
import com.notakari.hashiri.nowMillis
import com.notakari.hashiri.runtime.EngineOptions
import com.notakari.hashiri.runtime.LogLevel
import com.notakari.hashiri.runtime.LogLine
import com.notakari.hashiri.runtime.SourceLoadException
import com.notakari.hashiri.runtime.SourceRuntime
import kotlinx.coroutines.CloseableCoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive

// What an extension reported when it failed, with the place in the translated code.
public class JarException(message: String, public val kind: String, public val stack: String) : Exception(message)

// An extension made of Java code, read from its JAR and turned into JavaScript piece by piece while it runs.
@OptIn(ExperimentalCoroutinesApi::class)
public class JarRuntime private constructor(
    private val js: QuickJs,
    private val thread: CloseableCoroutineDispatcher,
    private val keeper: PackKeeper?,
    private val host: JarHost,
) : AutoCloseable {
    private val calls = Mutex()

    public val closed: Boolean get() = host.closed

    // The sources inside, in the order the numbers of the other calls mean.
    public var sources: JsonArray = JsonArray(emptyList())
        private set

    // Asks one of the sources something, such as its popular titles or the pages of a chapter.
    public suspend fun ask(source: Int, what: String, args: JsonObject): JsonElement =
        read(run("__jar_ask($source, ${SourceRuntime.quote(what)}, ${SourceRuntime.quote(args.toString())})"))

    // The bytes of one page, after everything the extension does to them.
    public suspend fun picture(source: Int, url: String, image: String): ByteArray {
        val answer = run<Any?>("__jar_picture($source, ${SourceRuntime.quote(url)}, ${SourceRuntime.quote(image)})")
        if (answer is ByteArray) return answer
        read(answer.toString())
        error("the page came back as something else")
    }

    // Work that is still going has to end before the engine under it can go, so that happens on its own thread.
    override fun close() {
        if (host.closed) return
        host.closed = true
        CoroutineScope(thread).launch {
            host.end()
            if (!js.isClosed) js.close()
        }
        thread.close()
    }

    // The engine runs on the thread that calls it, so it is called on its own deep one. On a small thread a long chain of calls would end the whole app.
    private suspend inline fun <reified T> run(code: String): T = calls.withLock {
        check(!closed) { "this extension was closed" }
        try {
            withContext(thread) { js.evaluate<T>(code, "call.js") }
        } catch (_: QuickJsInterruptedException) {
            // The engine names this after whatever it was in the middle of, which tells a person nothing.
            throw JarException("no answer in ${js.evaluationTimeoutMillis / 1000} s", "timeout", "")
        } finally {
            keeper?.saveSoon()
        }
    }

    private fun read(text: String): JsonElement {
        val json = Json.parseToJsonElement(text)
        val error = (json as? JsonObject)?.get("error")?.jsonPrimitive?.contentOrNull ?: return json
        fun part(name: String) = json[name]?.jsonPrimitive?.contentOrNull.orEmpty()
        throw JarException(error, part("kind"), part("stack"))
    }

    public companion object {
        internal val Files = listOf("java-core.js", "java-lang.js", "java-number.js", "java-big.js", "java-mirror.js", "java-more.js", "java-system.js", "java-kit.js", "java-fast.js", "java-page.js")
        private const val DeepStack = 16L * 1024 * 1024

        private val parts = lazy { PartsReader(JarSystem.parts()) }
        private val starter by lazy { JarSystem.starter()?.let(CodePack::read) }

        // Starts the class an extension names as its entry. The parts of Hashiri come first, so a JAR can not replace them.
        // The shelf name is the same for all sources of one extension, so its translated code is kept once.
        public suspend fun start(
            sourceId: String,
            body: JarBody,
            entry: String,
            options: EngineOptions,
            shelfName: String = sourceId,
        ): JarRuntime {
            val jar = body.jar
            if (body.how.check) {
                withContext(Dispatchers.Default) { JarSignature.check(jar, body.signers) }
            } else {
                options.host.log(LogLine(sourceId, LogLevel.Warn, "Started without checking who signed it", nowMillis()))
            }
            val opened = lazy { ZipReader(jar) }
            val path = { ClassPath(listOf(parts, opened)) }
            val ready = starter
            val keeper = if (ready == null) null else body.how.shelf?.let { PackKeeper(it, shelfName, markOf(ready, jar), path) }
            val thread = JarSystem.thread()
            val js = QuickJs.create(thread)
            val host = JarHost(sourceId, path(), options, body.how.pictures, thread, keeper)
            val made = JarRuntime(js, thread, keeper, host)
            try {
                js.memoryLimit = options.memoryLimitBytes
                js.maxStackSize = DeepStack
                js.evaluationTimeoutMillis = options.callTimeoutMillis
                host.bind(js)
                val kept = keeper?.load().orEmpty()
                withContext(thread) {
                    if (ready == null || runCatching { js.evaluate<Any?>(ready.parts.first().code) }.isFailure) {
                        for (file in Files) js.evaluate<Any?>(readJarFile(file), file)
                    } else {
                        for (part in ready.parts.drop(1)) js.evaluate<Any?>(part.code)
                    }
                    for (code in kept) runCatching { js.evaluate<Any?>(code) }.onFailure { keeper?.forget() }
                }
                made.sources = made.read(made.run("__jar_start(${SourceRuntime.quote(entry)})")).jsonArray
                return made
            } catch (error: Throwable) {
                made.close()
                if (error is QuickJsException) throw SourceLoadException(error.message ?: "the extension did not start", error.stack)
                throw error
            }
        }

        private fun markOf(starter: CodePack, jar: ByteArray): String =
            starter.mark + JarSystem.digest("SHA-256", jar).joinToString("") { (it.toInt() and 255).toString(16).padStart(2, '0') }
    }
}
