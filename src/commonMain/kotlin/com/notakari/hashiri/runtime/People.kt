package com.notakari.hashiri.runtime

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.selects.select

// Knows when a source waits for a person, who may take longer than any call may.
internal class People {
    private val asked = MutableStateFlow(0)

    suspend fun <T> asking(block: suspend () -> T): T {
        asked.update { it + 1 }
        try {
            return block()
        } finally {
            asked.update { it - 1 }
        }
    }

    // Runs the block and gives null when it took too long. The time a person needed does not count.
    suspend fun <T : Any> within(limitMillis: Long, block: suspend () -> T): T? = coroutineScope {
        val late = CompletableDeferred<Unit>()
        val work = async(start = CoroutineStart.UNDISPATCHED) { block() }
        val clock = launch {
            var left = limitMillis
            while (left > 0) {
                asked.first { it == 0 }
                val step = minOf(left, Step)
                delay(step)
                if (asked.value == 0) left -= step
            }
            late.complete(Unit)
        }
        select<T?> {
            work.onAwait { it }
            late.onAwait { null }
        }.also {
            clock.cancel()
            work.cancel()
        }
    }

    private companion object {
        const val Step = 500L
    }
}
