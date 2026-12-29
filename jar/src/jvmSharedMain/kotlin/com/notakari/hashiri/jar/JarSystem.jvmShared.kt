package com.notakari.hashiri.jar

import java.io.ByteArrayOutputStream
import java.nio.charset.Charset
import java.security.MessageDigest
import java.text.DateFormatSymbols
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.Executors
import java.util.zip.Inflater
import kotlinx.coroutines.CloseableCoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.runBlocking

@OptIn(ExperimentalCoroutinesApi::class)
internal actual object JarSystem {
    private const val DeepStack = 32L * 1024 * 1024

    actual fun parts(): ByteArray {
        val stream = checkNotNull(JarSystem::class.java.getResourceAsStream("/hashiri/java-parts.zip")) { "The Java parts are missing from the build" }
        return stream.use { it.readBytes() }
    }

    actual fun starter(): ByteArray? = JarSystem::class.java.getResourceAsStream("/hashiri/java-starter.bin")?.use { it.readBytes() }

    actual fun thread(): CloseableCoroutineDispatcher =
        Executors.newSingleThreadExecutor { work -> Thread(null, work, "hashiri-jar", DeepStack).apply { isDaemon = true } }.asCoroutineDispatcher()

    actual fun <T> hold(block: suspend () -> T): T = runBlocking { block() }

    actual fun encode(charset: String, text: String): ByteArray = text.toByteArray(Charset.forName(charset))

    actual fun knowsCharset(charset: String): Boolean = runCatching { Charset.isSupported(charset) }.getOrDefault(false)

    actual fun digest(name: String, bytes: ByteArray): ByteArray = MessageDigest.getInstance(name).digest(bytes)

    actual fun inflate(bytes: ByteArray, raw: Boolean, most: Int): ByteArray {
        val inflater = Inflater(raw)
        try {
            inflater.setInput(bytes)
            val out = ByteArrayOutputStream(bytes.size * 4)
            val piece = ByteArray(16 * 1024)
            while (!inflater.finished()) {
                val count = inflater.inflate(piece)
                if (count == 0 && (inflater.needsInput() || inflater.needsDictionary())) break
                out.write(piece, 0, count)
                check(out.size() <= most) { "this unpacks to more than it may" }
            }
            return out.toByteArray()
        } finally {
            inflater.end()
        }
    }

    actual fun words(kind: String, first: String, second: String): String {
        val locale = Locale.forLanguageTag(first)
        val shown = if (second.isEmpty()) Locale.getDefault() else Locale.forLanguageTag(second)
        return when (kind) {
            "default" -> Locale.getDefault().toLanguageTag()
            "zone" -> TimeZone.getDefault().id
            "language" -> locale.getDisplayLanguage(shown)
            "country" -> locale.getDisplayCountry(shown)
            "name" -> locale.getDisplayName(shown)
            "script" -> locale.getDisplayScript(shown)
            "language3" -> runCatching { locale.isO3Language }.getOrDefault(first)
            "languages" -> Locale.getISOLanguages().joinToString("|")
            "countries" -> Locale.getISOCountries().joinToString("|")
            "monthLong" -> DateFormatSymbols(locale).months.take(12).joinToString("|")
            "monthShort" -> DateFormatSymbols(locale).shortMonths.take(12).joinToString("|")
            "dayLong" -> fromMonday(DateFormatSymbols(locale).weekdays)
            "dayShort" -> fromMonday(DateFormatSymbols(locale).shortWeekdays)
            else -> ""
        }
    }

    private fun fromMonday(days: Array<String>): String = List(7) { days[(it + 1) % 7 + Calendar.SUNDAY] }.joinToString("|")

    actual fun zoneOffset(id: String, at: Long): Int? {
        val zone = TimeZone.getTimeZone(id)
        return if (zone.id == "GMT" && id !in setOf("GMT", "UTC", "Z")) null else zone.getOffset(at)
    }
}
