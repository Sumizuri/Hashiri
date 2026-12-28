package com.notakari.hashiri

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.refTo
import kotlinx.cinterop.usePinned
import platform.CoreCrypto.CC_SHA256
import platform.CoreCrypto.CC_SHA256_DIGEST_LENGTH
import platform.Foundation.NSData
import platform.Foundation.NSDate
import platform.Foundation.create
import platform.Foundation.timeIntervalSince1970

public actual fun nowMillis(): Long = (NSDate().timeIntervalSince1970 * 1000).toLong()

@OptIn(ExperimentalForeignApi::class)
public actual fun sha256Hex(bytes: ByteArray): String {
    val out = UByteArray(CC_SHA256_DIGEST_LENGTH)
    // An empty array has no first byte to point at.
    CC_SHA256(if (bytes.isEmpty()) null else bytes.refTo(0), bytes.size.convert(), out.refTo(0))
    return out.joinToString("") { it.toString(16).padStart(2, '0') }
}

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
@HashiriParts
public fun ByteArray.toData(): NSData =
    if (isEmpty()) NSData() else usePinned { NSData.create(bytes = it.addressOf(0), length = size.convert()) }
