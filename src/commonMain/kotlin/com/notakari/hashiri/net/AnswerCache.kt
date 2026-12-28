package com.notakari.hashiri.net

import com.notakari.hashiri.nowMillis
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

// Keeps good answers for a short while, and lets the same request made twice at once go out only one time.
internal class AnswerCache(private val keepMillis: Long) {
    class Found(val response: HttpResponse, val kept: Boolean)

    private class Kept(val response: HttpResponse, val until: Long)

    private val lock = Mutex()
    private val answers = LinkedHashMap<String, Kept>()
    private val underway = HashMap<String, CompletableDeferred<Unit>>()

    suspend fun answer(key: String, ask: suspend () -> HttpResponse): Found {
        while (true) {
            var mine: CompletableDeferred<Unit>? = null
            val before = lock.withLock {
                fresh(key)?.let { return Found(it, kept = true) }
                underway[key] ?: null.also { mine = CompletableDeferred<Unit>().also { underway[key] = it } }
            }
            // Someone else is asking. Their answer is kept if it was good, and if not this one asks for itself.
            if (before != null) {
                before.await()
                continue
            }
            try {
                return Found(ask().also { if (it.status in 200..299) keep(key, it) }, kept = false)
            } finally {
                withContext(NonCancellable) { lock.withLock { underway.remove(key) } }
                mine?.complete(Unit)
            }
        }
    }

    private fun fresh(key: String): HttpResponse? {
        val found = answers[key] ?: return null
        if (found.until > nowMillis()) return found.response
        answers.remove(key)
        return null
    }

    private suspend fun keep(key: String, response: HttpResponse) {
        if (response.data.length > LongestText) return
        lock.withLock {
            val now = nowMillis()
            answers.remove(key)
            answers[key] = Kept(response, now + keepMillis)
            answers.entries.removeAll { it.value.until <= now }
            while (answers.size > MostAnswers) answers.remove(answers.keys.first())
        }
    }

    private companion object {
        const val MostAnswers = 64
        const val LongestText = 2_000_000
    }
}
