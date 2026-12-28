package com.notakari.hashiri

// Small helpers the parts of Hashiri share. An app has no need for them, and they may change at any time.
@RequiresOptIn("This is for the parts of Hashiri and may change at any time.")
@Retention(AnnotationRetention.BINARY)
public annotation class HashiriParts

// The wall clock in milliseconds.
public expect fun nowMillis(): Long

// The SHA-256 of some bytes as lower case hex.
public expect fun sha256Hex(bytes: ByteArray): String
