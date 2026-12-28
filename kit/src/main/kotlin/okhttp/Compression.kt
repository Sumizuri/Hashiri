@file:Suppress("PackageDirectoryMismatch")

package okhttp3

import okio.BufferedSource
import okio.Source

// The app unpacks every answer before it gets here, so these only have to exist.
public open class CompressionInterceptor(public vararg val algorithms: DecompressionAlgorithm) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response = chain.proceed(chain.request())

    public interface DecompressionAlgorithm {
        public val encoding: String

        public fun decompress(compressedSource: BufferedSource): Source
    }
}

public object Gzip : CompressionInterceptor.DecompressionAlgorithm {
    override val encoding: String get() = "gzip"

    override fun decompress(compressedSource: BufferedSource): Source = compressedSource
}

public object Deflate : CompressionInterceptor.DecompressionAlgorithm {
    override val encoding: String get() = "deflate"

    override fun decompress(compressedSource: BufferedSource): Source = compressedSource
}
