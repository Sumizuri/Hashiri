@file:Suppress("PackageDirectoryMismatch")

package eu.kanade.tachiyomi.network

import android.content.Context
import com.notakari.hashiri.kit.Host
import com.notakari.hashiri.kit.PlainClient
import okhttp3.OkHttpClient

public class NetworkHelper(context: Context) {
    public val client: OkHttpClient get() = PlainClient

    public val cloudflareClient: OkHttpClient get() = PlainClient

    public fun defaultUserAgentProvider(): String = Host.userAgent()
}

public class HttpException(public val code: Int) : IllegalStateException("HTTP error $code")

public class JavaScriptEngine(context: Context) {
    @Suppress("RedundantSuspendModifier", "UNCHECKED_CAST")
    public suspend fun <T> evaluate(script: String): T {
        val number = Host.openEngine()
        try {
            return Host.runEngine(number, script) as T
        } finally {
            Host.closeEngine(number)
        }
    }
}
