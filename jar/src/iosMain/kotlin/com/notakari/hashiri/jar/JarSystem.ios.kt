package com.notakari.hashiri.jar

import com.notakari.hashiri.toData
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.convert
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.refTo
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.sizeOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.CloseableCoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import platform.CoreCrypto.CC_MD5
import platform.CoreCrypto.CC_SHA1
import platform.CoreCrypto.CC_SHA256
import platform.CoreCrypto.CC_SHA384
import platform.CoreCrypto.CC_SHA512
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.CFStringConvertEncodingToNSStringEncoding
import platform.CoreFoundation.CFStringConvertIANACharSetNameToEncoding
import platform.CoreFoundation.CFStringRef
import platform.CoreFoundation.kCFStringEncodingInvalidId
import platform.Foundation.CFBridgingRetain
import platform.Foundation.NSBundle
import platform.Foundation.NSData
import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSLocale
import platform.Foundation.NSLocaleCountryCode
import platform.Foundation.NSLocaleIdentifier
import platform.Foundation.NSLocaleLanguageCode
import platform.Foundation.NSLocaleScriptCode
import platform.Foundation.NSString
import platform.Foundation.ISOCountryCodes
import platform.Foundation.ISOLanguageCodes
import platform.Foundation.NSTimeZone
import platform.Foundation.abbreviationDictionary
import platform.Foundation.currentLocale
import platform.Foundation.dataUsingEncoding
import platform.Foundation.dataWithContentsOfFile
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.localTimeZone
import platform.Foundation.localeIdentifier
import platform.Foundation.timeZoneWithName
import platform.posix.memcpy
import platform.zlib.ZLIB_VERSION
import platform.zlib.Z_BUF_ERROR
import platform.zlib.Z_NO_FLUSH
import platform.zlib.Z_OK
import platform.zlib.Z_STREAM_END
import platform.zlib.inflate
import platform.zlib.inflateEnd
import platform.zlib.inflateInit2_
import platform.zlib.z_stream

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class, ExperimentalCoroutinesApi::class)
internal actual object JarSystem {
    private const val DeepStack = 32L * 1024 * 1024

    // A library can not carry files on iPhone, so the app has to bring these along.
    actual fun parts(): ByteArray = checkNotNull(brought("java-parts", "zip")) { "java-parts.zip is missing from the app" }

    actual fun starter(): ByteArray? = brought("java-starter", "bin")

    private fun brought(name: String, kind: String): ByteArray? =
        NSBundle.mainBundle.pathForResource(name, kind)?.let { NSData.dataWithContentsOfFile(it) }?.toBytes()

    actual fun thread(): CloseableCoroutineDispatcher = DeepThread(DeepStack)

    actual fun <T> hold(block: suspend () -> T): T = runBlocking { block() }

    private fun encoding(charset: String): ULong? {
        @Suppress("CAST_NEVER_SUCCEEDS", "UNCHECKED_CAST")
        val name = CFBridgingRetain(charset as NSString) as CFStringRef?
        val found = CFStringConvertIANACharSetNameToEncoding(name)
        CFRelease(name)
        return if (found == kCFStringEncodingInvalidId) null else CFStringConvertEncodingToNSStringEncoding(found)
    }

    actual fun encode(charset: String, text: String): ByteArray {
        @Suppress("CAST_NEVER_SUCCEEDS")
        val data = encoding(charset)?.let { (text as NSString).dataUsingEncoding(it, allowLossyConversion = true) }
        return data?.toBytes() ?: text.encodeToByteArray()
    }

    actual fun knowsCharset(charset: String): Boolean = encoding(charset) != null

    actual fun digest(name: String, bytes: ByteArray): ByteArray {
        val from = if (bytes.isEmpty()) null else bytes.refTo(0)
        fun out(size: Int, fill: (UByteArray) -> Unit): ByteArray = UByteArray(size).also(fill).asByteArray()
        return when (name.uppercase()) {
            "MD5" -> out(16) { CC_MD5(from, bytes.size.convert(), it.refTo(0)) }
            "SHA-1", "SHA1", "SHA" -> out(20) { CC_SHA1(from, bytes.size.convert(), it.refTo(0)) }
            "SHA-256" -> out(32) { CC_SHA256(from, bytes.size.convert(), it.refTo(0)) }
            "SHA-384" -> out(48) { CC_SHA384(from, bytes.size.convert(), it.refTo(0)) }
            "SHA-512" -> out(64) { CC_SHA512(from, bytes.size.convert(), it.refTo(0)) }
            else -> error("$name is not known here")
        }
    }

    actual fun inflate(bytes: ByteArray, raw: Boolean, most: Int): ByteArray {
        if (bytes.isEmpty()) return bytes
        val pieces = ArrayList<ByteArray>()
        var size = 0L
        memScoped {
            val stream = alloc<z_stream>()
            check(inflateInit2_(stream.ptr, if (raw) -15 else 15, ZLIB_VERSION, sizeOf<z_stream>().convert()) == Z_OK) { "zlib did not start" }
            try {
                bytes.usePinned { input ->
                    stream.next_in = input.addressOf(0).reinterpret()
                    stream.avail_in = bytes.size.convert()
                    val piece = ByteArray(16 * 1024)
                    piece.usePinned { output ->
                        while (true) {
                            stream.next_out = output.addressOf(0).reinterpret()
                            stream.avail_out = piece.size.convert()
                            val state = inflate(stream.ptr, Z_NO_FLUSH)
                            check(state == Z_OK || state == Z_STREAM_END || state == Z_BUF_ERROR) { "damaged bytes" }
                            val count = piece.size - stream.avail_out.toInt()
                            if (count > 0) pieces += piece.copyOf(count)
                            size += count
                            check(size <= most) { "this unpacks to more than it may" }
                            if (state != Z_OK) break
                        }
                    }
                }
            } finally {
                inflateEnd(stream.ptr)
            }
        }
        val out = ByteArray(pieces.sumOf { it.size })
        var at = 0
        for (piece in pieces) {
            piece.copyInto(out, at)
            at += piece.size
        }
        return out
    }

    actual fun words(kind: String, first: String, second: String): String {
        val locale = NSLocale(localeIdentifier = first)
        val shown = if (second.isEmpty()) NSLocale.currentLocale else NSLocale(localeIdentifier = second)
        fun shownAs(key: String?, value: Any?): String = value?.let { shown.displayNameForKey(key, it) } ?: first
        return when (kind) {
            "default" -> NSLocale.currentLocale.localeIdentifier.replace('_', '-').substringBefore('@')
            "zone" -> NSTimeZone.localTimeZone.name
            "language" -> shownAs(NSLocaleLanguageCode, locale.objectForKey(NSLocaleLanguageCode))
            "country" -> shownAs(NSLocaleCountryCode, locale.objectForKey(NSLocaleCountryCode))
            "name" -> shownAs(NSLocaleIdentifier, first)
            "script" -> shownAs(NSLocaleScriptCode, locale.objectForKey(NSLocaleScriptCode))
            "language3" -> first
            "languages" -> NSLocale.ISOLanguageCodes.filter { it.toString().length == 2 }.joinToString("|")
            "countries" -> NSLocale.ISOCountryCodes.joinToString("|")
            else -> calendar(kind, locale)
        }
    }

    private fun calendar(kind: String, locale: NSLocale): String {
        val dates = NSDateFormatter().apply { this.locale = locale }
        val names = when (kind) {
            "monthLong" -> dates.monthSymbols
            "monthShort" -> dates.shortMonthSymbols
            "dayLong" -> dates.weekdaySymbols.fromMonday()
            "dayShort" -> dates.shortWeekdaySymbols.fromMonday()
            else -> emptyList<Any?>()
        }
        return names.joinToString("|")
    }

    private fun List<*>.fromMonday(): List<*> = drop(1) + take(1)

    actual fun zoneOffset(id: String, at: Long): Int? {
        if (id == "Z") return 0
        val name = NSTimeZone.abbreviationDictionary[id] as? String ?: id
        val zone = NSTimeZone.timeZoneWithName(name) ?: return null
        return zone.secondsFromGMTForDate(NSDate.dateWithTimeIntervalSince1970(at / 1000.0)).toInt() * 1000
    }

    private fun NSData.toBytes(): ByteArray {
        val out = ByteArray(length.toInt())
        if (out.isNotEmpty()) out.usePinned { memcpy(it.addressOf(0), bytes, length) }
        return out
    }
}
