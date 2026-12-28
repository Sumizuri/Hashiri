package com.notakari.hashiri.jar

// One piece of the packed form that certificates and signatures are written in.
internal class Der private constructor(private val bytes: ByteArray, private val start: Int, val tag: Int, private val from: Int, private val end: Int) {
    val content: ByteArray get() = bytes.copyOfRange(from, end)

    // The piece with its tag and length, which is what a signature or a fingerprint is made from.
    val whole: ByteArray get() = bytes.copyOfRange(start, end)

    val parts: List<Der>
        get() {
            val out = ArrayList<Der>()
            var at = from
            while (at < end) out += read(bytes, at, end).also { at = it.end }
            return out
        }

    // The dotted number that names an algorithm or a kind of content.
    val id: String
        get() {
            expect(ObjectId)
            val numbers = ArrayList<Long>()
            var value = 0L
            for (at in from until end) {
                val byte = bytes[at].toInt()
                require(value < (1L shl 48)) { "a name is too long" }
                value = (value shl 7) or (byte and 127).toLong()
                if (byte >= 0) {
                    numbers += value
                    value = 0
                }
            }
            val first = numbers.first()
            val top = minOf(first / 40, 2)
            return (listOf(top, first - top * 40) + numbers.drop(1)).joinToString(".")
        }

    fun expect(tag: Int): Der = apply { require(this.tag == tag) { "the signature is written in an unknown way" } }

    companion object {
        const val Number = 0x02
        const val Bits = 0x03
        const val Octets = 0x04
        const val ObjectId = 0x06
        const val Sequence = 0x30
        const val Group = 0x31
        const val First = 0xa0

        fun read(bytes: ByteArray): Der = read(bytes, 0, bytes.size)

        private fun read(bytes: ByteArray, start: Int, limit: Int): Der {
            require(start + 2 <= limit) { "the signature is cut off" }
            var at = start + 2
            var length = bytes[start + 1].toInt() and 255
            if (length > 127) {
                val count = length and 127
                require(count in 1..4 && at + count <= limit) { "the signature is written in an unknown way" }
                length = 0
                repeat(count) { length = (length shl 8) or (bytes[at++].toInt() and 255) }
            }
            require(length >= 0 && length <= limit - at) { "the signature is cut off" }
            return Der(bytes, start, bytes[start].toInt() and 255, at, at + length)
        }
    }
}
