package com.notakari.hashiri.jar

// Reads Base64 text as strictly as the class an extension used, since some try one kind and take the other when it fails.
internal class Base64Reader(private val kind: Kind) {
    enum class Kind(val url: Boolean, val skips: Boolean) {
        Plain(false, false),
        Url(true, false),
        Mail(false, true),
        Phone(false, true),
        PhoneUrl(true, true),
    }

    private val beforeLast = if (kind.url) '-' else '+'
    private val last = if (kind.url) '_' else '/'

    private fun valueOf(c: Char): Int = when (c) {
        in 'A'..'Z' -> c - 'A'
        in 'a'..'z' -> c - 'a' + 26
        in '0'..'9' -> c - '0' + 52
        beforeLast -> 62
        last -> 63
        else -> -1
    }

    // Letters come in fours that make three bytes. What is wrong with the text is thrown as an argument error.
    fun read(text: String): ByteArray {
        val out = ByteArray(text.length / 4 * 3 + 3)
        var size = 0
        var bits = 0
        var held = 0
        var at = 0
        while (at < text.length && text[at] != '=') {
            val c = text[at++]
            val value = valueOf(c)
            if (value < 0) {
                require(kind.skips) { "Illegal base64 character ${byteOf(c).toString(16)}" }
                continue
            }
            bits = (bits shl 6) or value
            if (++held < 4) continue
            for (shift in 16 downTo 0 step 8) out[size++] = (bits shr shift).toByte()
            bits = 0
            held = 0
        }
        require(held != 1) { "Last unit does not have enough valid bits" }
        checkEnd(text, at, held)
        if (held == 2) out[size++] = (bits shr 4).toByte()
        if (held == 3) {
            out[size++] = (bits shr 10).toByte()
            out[size++] = (bits shr 2).toByte()
        }
        return out.copyOf(size)
    }

    // The signs at the end may be left out, but when they are there they have to be the right number.
    private fun checkEnd(text: String, from: Int, held: Int) {
        if (from == text.length) return
        val end = text.substring(from)
        val needed = if (held == 0) 0 else 4 - held
        // Java wants both signs next to each other, but looks past more of them in a mail. A phone counts them and looks past the rest.
        val rest = when (kind) {
            Kind.Mail -> end.take(needed) + end.drop(needed).filter { valueOf(it) >= 0 }
            Kind.Phone, Kind.PhoneUrl -> end.filter { it == '=' || valueOf(it) >= 0 }
            else -> end
        }
        require(needed > 0 && rest.startsWith("=".repeat(needed))) { "Input byte array has wrong 4-byte ending unit" }
        require(rest.length == needed) { "Input byte array has incorrect ending byte at ${from + needed}" }
    }

    // The letter as the signed byte Java names in its message. One that fits in no byte becomes a question mark first.
    private fun byteOf(c: Char): Int = if (c.code > 255) '?'.code else c.code.toByte().toInt()
}
