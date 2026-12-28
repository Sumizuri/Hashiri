package com.notakari.hashiri.jar

// QuickJS keeps the text of every function next to its code, and a function inside another one twice.
// Nothing here reads it, so the texts given are taken out. What stays is the code and the line numbers.
// They have to come in the order they start in, which is the order QuickJS writes them.
internal fun slimCode(code: ByteArray, texts: List<String>): ByteArray {
    val out = ByteArray(code.size)
    var written = 0
    var copied = 0
    for (text in texts) {
        val whole = sized(text.encodeToByteArray())
        val at = code.find(whole, copied)
        if (at < 0) continue
        code.copyInto(out, written, copied, at)
        written += at - copied
        out[written++] = 0
        copied = at + whole.size
    }
    code.copyInto(out, written, copied, code.size)
    return out.copyOf(written + code.size - copied)
}

// The functions in the text of a method: the one that holds what it remembers, and the method itself.
internal fun functionsOf(method: String): List<String> {
    val outer = method.removeSurrounding("(", ")")
    val inner = outer.indexOf("return function(")
    return if (inner < 0) listOf(outer) else listOf(outer, outer.substring(inner + 7, outer.length - 1))
}

// A text the way QuickJS writes it: its size, seven bits in a byte, and then the letters.
private fun sized(text: ByteArray): ByteArray {
    val size = ArrayList<Byte>()
    var left = text.size
    while (left > 127) {
        size += (left and 127 or 128).toByte()
        left = left shr 7
    }
    size += left.toByte()
    return size.toByteArray() + text
}

private fun ByteArray.find(what: ByteArray, from: Int): Int {
    for (at in from..size - what.size) {
        if (this[at] != what[0]) continue
        var same = 1
        while (same < what.size && this[at + same] == what[same]) same++
        if (same == what.size) return at
    }
    return -1
}
