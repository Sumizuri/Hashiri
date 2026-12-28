package com.notakari.hashiri.jar

import java.util.zip.Inflater

internal actual fun inflateRaw(bytes: ByteArray, from: Int, length: Int, size: Int): ByteArray {
    val inflater = Inflater(true)
    try {
        inflater.setInput(bytes, from, length)
        val out = ByteArray(size)
        var done = 0
        while (done < size) {
            val count = inflater.inflate(out, done, size - done)
            check(count > 0) { "damaged JAR" }
            done += count
        }
        return out
    } finally {
        inflater.end()
    }
}
