package com.notakari.hashiri.jar

import kotlin.experimental.xor

// Two ways to use a block cipher that not every system offers by itself. Only whole blocks are asked of the cipher.
internal object BlockModes {
    private const val Block = 16

    // A run of counting blocks, hidden and laid over the text. The same step hides and shows.
    fun counted(hide: (ByteArray) -> ByteArray, start: ByteArray, text: ByteArray, wide: Boolean = true): ByteArray {
        if (text.isEmpty()) return text
        val count = (text.size + Block - 1) / Block
        val blocks = ByteArray(count * Block)
        val now = start.copyOf()
        for (at in 0 until count) {
            now.copyInto(blocks, at * Block)
            var digit = Block - 1
            while (digit >= (if (wide) 0 else Block - 4) && ++now[digit] == 0.toByte()) digit--
        }
        val cover = hide(blocks)
        return ByteArray(text.size) { text[it] xor cover[it] }
    }

    // Counting blocks with a seal at the end that shows whether anything was changed.
    fun sealed(
        hide: (ByteArray) -> ByteArray,
        hides: Boolean,
        iv: ByteArray,
        beside: ByteArray,
        size: Int,
        text: ByteArray,
    ): ByteArray {
        val by = hide(ByteArray(Block))
        val first = if (iv.size == 12) iv + byteArrayOf(0, 0, 0, 1) else hash(by, ByteArray(0), iv)
        val next = first.copyOf().also { start ->
            var digit = Block - 1
            while (digit >= Block - 4 && ++start[digit] == 0.toByte()) digit--
        }
        fun seal(hidden: ByteArray): ByteArray {
            val sum = hash(by, beside, hidden)
            val cover = hide(first)
            return ByteArray(size) { sum[it] xor cover[it] }
        }
        if (hides) {
            val hidden = counted(hide, next, text, wide = false)
            return hidden + seal(hidden)
        }
        val end = text.size - size
        val hidden = if (end >= 0) text.copyOf(end) else ByteArray(0)
        if (end < 0 || !seal(hidden).contentEquals(text.copyOfRange(end, text.size))) {
            throw SecretFailure("javax.crypto.AEADBadTagException", "Tag mismatch")
        }
        return counted(hide, next, hidden, wide = false)
    }

    // The sum over both texts and their lengths, multiplied block by block in the field the seal is defined in.
    private fun hash(by: ByteArray, beside: ByteArray, text: ByteArray): ByteArray {
        val high = long(by, 0)
        val low = long(by, 8)
        val sum = longArrayOf(0, 0)
        for (part in listOf(beside, text)) {
            for (at in part.indices step Block) {
                val block = part.copyOfRange(at, minOf(at + Block, part.size)).copyOf(Block)
                step(sum, long(block, 0), long(block, 8), high, low)
            }
        }
        step(sum, beside.size * 8L, text.size * 8L, high, low)
        return ByteArray(Block) { (sum[it / 8] ushr (56 - it % 8 * 8)).toByte() }
    }

    private fun step(sum: LongArray, a: Long, b: Long, high: Long, low: Long) {
        val left = longArrayOf(sum[0] xor a, sum[1] xor b)
        var vHigh = high
        var vLow = low
        var outHigh = 0L
        var outLow = 0L
        for (bit in 0 until 128) {
            if ((left[bit / 64] ushr (63 - bit % 64)) and 1L != 0L) {
                outHigh = outHigh xor vHigh
                outLow = outLow xor vLow
            }
            val falls = vLow and 1L != 0L
            vLow = (vLow ushr 1) or (vHigh shl 63)
            vHigh = vHigh ushr 1
            if (falls) vHigh = vHigh xor (0xE1L shl 56)
        }
        sum[0] = outHigh
        sum[1] = outLow
    }

    private fun long(from: ByteArray, at: Int): Long {
        var out = 0L
        for (i in 0 until 8) out = (out shl 8) or (from[at + i].toLong() and 0xff)
        return out
    }
}
