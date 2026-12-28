package com.notakari.hashiri.jar

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.convert
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.sizeOf
import kotlinx.cinterop.usePinned
import platform.zlib.Z_FINISH
import platform.zlib.Z_OK
import platform.zlib.Z_STREAM_END
import platform.zlib.ZLIB_VERSION
import platform.zlib.inflate
import platform.zlib.inflateEnd
import platform.zlib.inflateInit2_
import platform.zlib.z_stream

@OptIn(ExperimentalForeignApi::class)
internal actual fun inflateRaw(bytes: ByteArray, from: Int, length: Int, size: Int): ByteArray {
    val out = ByteArray(size)
    if (size == 0) return out
    memScoped {
        val stream = alloc<z_stream>()
        check(inflateInit2_(stream.ptr, -15, ZLIB_VERSION, sizeOf<z_stream>().convert()) == Z_OK) { "zlib did not start" }
        try {
            bytes.usePinned { input ->
                out.usePinned { output ->
                    stream.next_in = input.addressOf(from).reinterpret()
                    stream.avail_in = length.convert()
                    stream.next_out = output.addressOf(0).reinterpret()
                    stream.avail_out = size.convert()
                    check(inflate(stream.ptr, Z_FINISH) == Z_STREAM_END) { "damaged JAR" }
                }
            }
        } finally {
            inflateEnd(stream.ptr)
        }
    }
    return out
}
