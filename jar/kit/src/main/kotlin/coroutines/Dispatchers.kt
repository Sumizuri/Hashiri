@file:JvmName("DefaultExecutorKt")
@file:Suppress("PackageDirectoryMismatch", "RedundantVisibilityModifier")

package kotlinx.coroutines

import com.notakari.hashiri.kit.Host
import kotlin.coroutines.CoroutineContext

// Everything runs on one thread here, so both dispatchers share one line of waiting work. Only the main one says it is the main thread.
private class Line(private val main: Boolean) : MainCoroutineDispatcher(), Delay {
    override val immediate: MainCoroutineDispatcher get() = this

    override fun dispatch(context: CoroutineContext, block: Runnable) = if (main) Host.main(block) else Host.post(block)

    override fun limitedParallelism(parallelism: Int, name: String?): CoroutineDispatcher = this

    override fun scheduleResumeAfterDelay(timeMillis: Long, continuation: CancellableContinuation<Unit>) {
        val timer = Host.later(timeMillis, { with(continuation) { resumeUndispatched(Unit) } }, main)
        continuation.invokeOnCancellation { Host.forget(timer) }
    }

    override fun invokeOnTimeout(timeMillis: Long, block: Runnable, context: CoroutineContext): DisposableHandle {
        val timer = Host.later(timeMillis, block, main)
        return DisposableHandle { Host.forget(timer) }
    }

    override fun toString(): String = if (main) "Main" else "Line"
}

private val Side = Line(false)
private val Front = Line(true)

public val DefaultDelay: Delay get() = Side

public object Dispatchers {
    @JvmStatic
    public val Default: CoroutineDispatcher get() = Side

    @JvmStatic
    public val Main: MainCoroutineDispatcher get() = Front

    @JvmStatic
    public val Unconfined: CoroutineDispatcher get() = Side

    @JvmStatic
    public val IO: CoroutineDispatcher get() = Side

    public fun shutdown() {}
}
