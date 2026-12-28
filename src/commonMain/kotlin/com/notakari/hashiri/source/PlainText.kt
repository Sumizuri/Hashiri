package com.notakari.hashiri.source

private val Mark = Regex("&(#[xX][0-9a-fA-F]{1,6}|#[0-9]{1,7}|[A-Za-z]{2,8});")

private val Named = mapOf(
    "amp" to "&", "lt" to "<", "gt" to ">", "quot" to "\"", "apos" to "'", "nbsp" to " ",
    "lsquo" to "\u2018", "rsquo" to "\u2019", "ldquo" to "\u201C", "rdquo" to "\u201D", "laquo" to "\u00AB", "raquo" to "\u00BB",
    "ndash" to "\u2013", "mdash" to "\u2014", "hellip" to "\u2026", "middot" to "\u00B7", "bull" to "\u2022",
    "times" to "\u00D7", "deg" to "\u00B0", "trade" to "\u2122", "reg" to "\u00AE", "copy" to "\u00A9", "hearts" to "\u2665",
    "eacute" to "\u00E9", "egrave" to "\u00E8", "agrave" to "\u00E0", "ccedil" to "\u00E7", "ntilde" to "\u00F1", "ouml" to "\u00F6", "uuml" to "\u00FC", "auml" to "\u00E4",
)

// A name the way a person reads it, as sites often leave the HTML codes of marks in it. A code nobody knows stays as it is.
internal fun plain(text: String): String {
    if ('&' !in text) return text
    return Mark.replace(text) { found ->
        val code = found.groupValues[1]
        val number = when {
            code.startsWith("#x", ignoreCase = true) -> code.drop(2).toIntOrNull(16)
            code.startsWith("#") -> code.drop(1).toIntOrNull()
            else -> null
        }
        number?.let(::letter) ?: Named[code] ?: found.value
    }
}

private fun letter(code: Int): String? = when (code) {
    in 0..0x1F, in 0xD800..0xDFFF -> null
    in 0x20..0xFFFF -> code.toChar().toString()
    in 0x10000..0x10FFFF -> charArrayOf((0xD800 + ((code - 0x10000) shr 10)).toChar(), (0xDC00 + ((code - 0x10000) and 0x3FF)).toChar()).concatToString()
    else -> null
}
