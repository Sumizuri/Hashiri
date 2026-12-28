@file:Suppress("PackageDirectoryMismatch")

package app.cash.quickjs

import com.notakari.hashiri.kit.Host
import java.io.Closeable

public class QuickJsException(message: String?) : RuntimeException(message)

// A small script engine that keeps what a script made for the next one.
public class QuickJs private constructor(private val number: Int) : Closeable {
    public fun evaluate(script: String): Any? = evaluate(script, "?")

    public fun evaluate(script: String, name: String): Any? = try {
        Host.runEngine(number, script)
    } catch (error: RuntimeException) {
        throw QuickJsException(error.message)
    }

    // The script itself stands in for what the real one makes of it.
    public fun compile(script: String, name: String): ByteArray = script.toByteArray()

    public fun execute(made: ByteArray): Any? = evaluate(String(made))

    override fun close(): Unit = Host.closeEngine(number)

    public companion object {
        @JvmStatic
        public fun create(): QuickJs = QuickJs(Host.openEngine())
    }
}
