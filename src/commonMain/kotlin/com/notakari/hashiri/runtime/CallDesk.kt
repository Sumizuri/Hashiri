package com.notakari.hashiri.runtime

import com.dokar.quickjs.QuickJs
import com.dokar.quickjs.binding.asyncFunction
import com.dokar.quickjs.binding.function
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.concurrent.Volatile
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

// Lets many calls on one source run side by side. QuickJS takes one evaluation at a time, so a single one stays open:
// a script that waits for letters. A letter is a call to start, or the answer to something a call asked the app for.
// Nothing a call waits for belongs to the evaluation, so when an error nobody caught ends it, the next one goes on where it stopped.
internal class CallDesk(private val js: QuickJs, private val onLooseError: (String) -> Unit) {
    private class Letter(val number: Long, val text: String)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    // Timers of the same length have to end in the order they were set.
    private val inOrder = Dispatchers.Default.limitedParallelism(1)
    private val lock = Mutex()
    private val letters = ArrayDeque<Letter>()
    private val arrived = Channel<Unit>(Channel.CONFLATED)
    private val works = HashMap<String, suspend (List<String?>) -> String?>()
    private val calls = MutableStateFlow<Map<Int, CompletableDeferred<String>>>(emptyMap())
    private var lastNumber = 0L
    private var lastCall = 0

    @Volatile
    private var read = 0L

    @Volatile
    private var closed = false

    // Set while a person looks at a page a source showed them. The clocks of the calls stand still then.
    val people = People()

    // Names something the script can ask for. It runs beside the script, and its text comes back as a letter.
    fun offer(name: String, work: suspend (List<String?>) -> String?) {
        works[name] = work
    }

    // Has to come before the scripts that use it are run.
    fun bind() {
        js.asyncFunction("__hs_letter") { args -> next((args[0] as Number).toLong()) }
        js.function("__hs_answer") { args ->
            calls.value[(args[0] as Number).toInt()]?.complete(args[1] as String)
            null
        }
        js.function("__hs_begin") { args ->
            val id = (args[0] as Number).toInt()
            val work = works.getValue(args[1] as String)
            val given = args.drop(2).map { it?.toString() }
            scope.launch { answer(id) { work(given) } }
            null
        }
        js.function("__hs_sleep") { args ->
            val id = (args[0] as Number).toInt()
            val millis = (args[1] as Number).toLong().coerceIn(0, LongestSleep)
            scope.launch(inOrder, CoroutineStart.UNDISPATCHED) {
                delay(millis)
                post("n $id", "")
            }
            null
        }
    }

    private suspend fun answer(id: Int, work: suspend () -> String?) {
        try {
            val text = work()
            if (text == null) post("n $id", "") else post("v $id", text)
        } catch (error: Throwable) {
            currentCoroutineContext().ensureActive()
            post("e $id", error.message ?: "it did not work")
        }
    }

    private suspend fun post(head: String, text: String) {
        lock.withLock {
            val number = ++lastNumber
            letters.addLast(Letter(number, "$number $head\n$text"))
        }
        arrived.trySend(Unit)
    }

    // The letter after the one the script read last. A letter stays here until the script asks for the one after it, so none is lost.
    private suspend fun next(after: Long): String {
        read = after
        while (true) {
            lock.withLock {
                while (letters.isNotEmpty() && letters.first().number <= after) letters.removeFirst()
                letters.firstOrNull()
            }?.let { return it.text }
            arrived.receive()
        }
    }

    // Starts the script that reads the letters, and starts it again whenever a source brings it down.
    fun start() {
        scope.launch {
            var fruitless = 0
            while (!js.isClosed) {
                val before = read
                try {
                    js.evaluate<Any?>("__hs_serve()", "serve.js")
                } catch (cancel: CancellationException) {
                    throw cancel
                } catch (error: Exception) {
                    val reason = error.message ?: "the source stopped"
                    if (!closed) onLooseError(reason)
                    // A source that can not even read a letter any more answers nobody.
                    fruitless = if (read == before) fruitless + 1 else 0
                    if (fruitless >= 3) {
                        failAll(reason)
                        delay(200.milliseconds)
                    }
                }
            }
        }
    }

    // Starts a call or runs a line, and waits for the answer. Gives null once the time is up.
    suspend fun ask(limitMillis: Long, kind: Char, text: String): String? {
        val answer = CompletableDeferred<String>()
        val id = lock.withLock { ++lastCall }
        calls.update { it + (id to answer) }
        try {
            if (closed) return failure(Closed)
            post("$kind $id", text)
            val given = people.within(limitMillis) { answer.await() }
            if (given == null) wake()
            return given
        } finally {
            calls.update { it - id }
        }
    }

    // A script that turns in circles answers nobody. It is stopped, so the next call finds the source working again.
    private suspend fun wake() {
        val ping = CompletableDeferred<String>()
        val id = lock.withLock { ++lastCall }
        calls.update { it + (id to ping) }
        post("p $id", "")
        val awake = withTimeoutOrNull(1.seconds) { ping.await() } != null
        calls.update { it - id }
        if (!awake && !js.isClosed) js.interruptEvaluation()
    }

    private fun failAll(reason: String) {
        calls.value.values.forEach { it.complete(failure(reason)) }
    }

    private fun failure(reason: String) = buildJsonObject { put("error", reason) }.toString()

    // Closing waits for a script that is still busy, so it is done beside the one who asked.
    fun close() {
        if (closed) return
        closed = true
        scope.cancel()
        failAll(Closed)
        CoroutineScope(Dispatchers.IO).launch {
            if (!js.isClosed) {
                js.interruptEvaluation()
                js.close()
            }
        }
    }

    private companion object {
        const val Closed = "the source was closed"
        const val LongestSleep = 600_000L
    }
}
