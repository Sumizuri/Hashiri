package com.notakari.hashiri.jar

// The types a method takes and gives back, read from their short written form.
internal class Descriptor(desc: String) {
    val args: List<String>
    val result: String

    init {
        val found = ArrayList<String>()
        var at = 1
        while (desc[at] != ')') {
            val start = at
            while (desc[at] == '[') at++
            at = if (desc[at] == 'L') desc.indexOf(';', at) + 1 else at + 1
            found += desc.substring(start, at)
        }
        args = found
        result = desc.substring(at + 1)
    }
}

internal fun isWide(type: String): Boolean = type == "J" || type == "D"

// Text as JavaScript writes it, with every odd letter spelled out.
internal fun quoted(text: String): String = buildString(text.length + 2) {
    append('"')
    for (c in text) {
        when {
            c == '"' || c == '\\' -> append('\\').append(c)
            c == '\n' -> append("\\n")
            c < ' ' || c.code in 0x7f..0xa0 || c.code == 0x2028 || c.code == 0x2029 || c.code == 0xfeff || c.isSurrogate() ->
                append("\\u").append(c.code.toString(16).padStart(4, '0'))
            else -> append(c)
        }
    }
    append('"')
}

// A number with a point, as JavaScript writes it.
internal fun decimal(value: Double): String = when {
    value.isNaN() -> "NaN"
    value == Double.POSITIVE_INFINITY -> "Infinity"
    value == Double.NEGATIVE_INFINITY -> "(-Infinity)"
    value == 0.0 && 1.0 / value < 0 -> "(-0)"
    value < 0 -> "($value)"
    else -> "$value"
}
