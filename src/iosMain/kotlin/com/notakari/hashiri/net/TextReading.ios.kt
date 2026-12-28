package com.notakari.hashiri.net

import com.notakari.hashiri.HashiriParts
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import platform.CoreFoundation.CFStringConvertEncodingToNSStringEncoding
import platform.CoreFoundation.CFStringConvertIANACharSetNameToEncoding
import platform.CoreFoundation.kCFStringEncodingInvalidId
import platform.Foundation.CFBridgingRetain
import platform.Foundation.NSString
import platform.Foundation.create
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.CFStringRef
import com.notakari.hashiri.toData

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
@HashiriParts
public actual fun decodeCharset(bytes: ByteArray, charset: String): String? {
    @Suppress("CAST_NEVER_SUCCEEDS", "UNCHECKED_CAST")
    val name = CFBridgingRetain(charset as NSString) as CFStringRef?
    val encoding = CFStringConvertIANACharSetNameToEncoding(name)
    CFRelease(name)
    if (encoding == kCFStringEncodingInvalidId) return null
    return NSString.create(data = bytes.toData(), encoding = CFStringConvertEncodingToNSStringEncoding(encoding))?.toString()
}
