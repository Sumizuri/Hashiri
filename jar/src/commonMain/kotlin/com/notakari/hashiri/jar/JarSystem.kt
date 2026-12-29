package com.notakari.hashiri.jar

import kotlinx.coroutines.CloseableCoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi

// Everything a running extension needs that only the system can give.
@OptIn(ExperimentalCoroutinesApi::class)
internal expect object JarSystem {
    // The Java parts packed with Hashiri: our own, the kit and the open source libraries extensions are built on.
    fun parts(): ByteArray

    // The code of those parts that nearly every extension uses, already translated. Null when the app was built without it.
    fun starter(): ByteArray?

    // A thread of its own, as translated code goes deep and waits for its requests.
    fun thread(): CloseableCoroutineDispatcher

    // Runs something that waits, and holds this thread until it is done.
    fun <T> hold(block: suspend () -> T): T

    fun encode(charset: String, text: String): ByteArray

    fun knowsCharset(charset: String): Boolean

    fun digest(name: String, bytes: ByteArray): ByteArray

    // Stops with an error once more than this many bytes came out.
    fun inflate(bytes: ByteArray, raw: Boolean, most: Int = Int.MAX_VALUE): ByteArray

    // The language, country, zone and calendar words of the system.
    fun words(kind: String, first: String, second: String): String

    // How far a time zone is from UTC at a moment, or null when the zone is not known.
    fun zoneOffset(id: String, at: Long): Int?
}
