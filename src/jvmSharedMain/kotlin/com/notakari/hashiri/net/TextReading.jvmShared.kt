package com.notakari.hashiri.net

import com.notakari.hashiri.HashiriParts
import java.nio.charset.Charset

@HashiriParts
public actual fun decodeCharset(bytes: ByteArray, charset: String): String? =
    runCatching { String(bytes, Charset.forName(charset)) }.getOrNull()
