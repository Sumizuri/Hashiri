@file:Suppress("PackageDirectoryMismatch")

package okhttp3.brotli

import okhttp3.CompressionInterceptor
import okio.BufferedSource
import okio.Source

public object Brotli : CompressionInterceptor.DecompressionAlgorithm {
    override val encoding: String get() = "br"

    override fun decompress(compressedSource: BufferedSource): Source = compressedSource
}
