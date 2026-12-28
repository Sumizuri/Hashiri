package com.notakari.hashiri.jar

import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.CloseableCoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Runnable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.runBlocking
import platform.Foundation.NSThread

// One thread with a deep stack, as threads on iPhone start with half a megabyte.
@OptIn(ExperimentalCoroutinesApi::class)
internal class DeepThread(stackBytes: Long) : CloseableCoroutineDispatcher() {
    private val work = Channel<Runnable>(Channel.UNLIMITED)

    init {
        val thread = NSThread { runBlocking { for (next in work) next.run() } }
        thread.stackSize = stackBytes.toULong()
        thread.name = "hashiri-jar"
        thread.start()
    }

    override fun dispatch(context: CoroutineContext, block: Runnable) {
        work.trySend(block)
    }

    override fun close() {
        work.close()
    }
}
