@file:Suppress("PackageDirectoryMismatch")

package android.util

import com.notakari.hashiri.kit.Host

public object Base64 {
    public const val DEFAULT: Int = 0
    public const val NO_PADDING: Int = 1
    public const val NO_WRAP: Int = 2
    public const val CRLF: Int = 4
    public const val URL_SAFE: Int = 8

    @JvmStatic
    public fun decode(text: String, flags: Int): ByteArray = Host.base64(text, if (flags and URL_SAFE != 0) 4 else 3)

    @JvmStatic
    public fun decode(bytes: ByteArray, flags: Int): ByteArray = decode(String(bytes), flags)

    @JvmStatic
    public fun encodeToString(bytes: ByteArray, flags: Int): String {
        var maker = if (flags and URL_SAFE != 0) java.util.Base64.getUrlEncoder() else java.util.Base64.getEncoder()
        if (flags and NO_PADDING != 0) maker = maker.withoutPadding()
        val text = maker.encodeToString(bytes)
        // Without a flag against it, Android breaks the text after 76 letters and ends it with a new line.
        return if (flags and NO_WRAP != 0) text else text.chunked(76).joinToString("") { it + if (flags and CRLF != 0) "\r\n" else "\n" }
    }

    @JvmStatic
    public fun encode(bytes: ByteArray, flags: Int): ByteArray = encodeToString(bytes, flags).toByteArray()
}

public object Log {
    private fun say(level: String, tag: String?, text: String?, error: Throwable?): Int {
        if (older(error)) Host.log("debug", "$tag: The newer parts of a web view are not here, so the extension takes the older way")
        else Host.log(level, listOfNotNull(tag, text, error?.toString()).joinToString(": "))
        return 0
    }

    // Extensions look for these parts first and go on fine without them, so it is no error.
    private fun older(error: Throwable?): Boolean = error is ClassNotFoundException && error.message?.contains("org.chromium.support_lib_glue") == true

    @JvmStatic
    public fun println(level: Int, tag: String?, text: String): Int =
        say(when { level >= 6 -> "error"; level == 5 -> "warn"; level == 4 -> "info"; else -> "debug" }, tag, text, null)

    @JvmStatic
    public fun getStackTraceString(error: Throwable?): String = error?.stackTraceToString().orEmpty()

    @JvmStatic
    public fun isLoggable(tag: String?, level: Int): Boolean = true

    @JvmStatic
    @JvmOverloads
    public fun d(tag: String?, text: String?, error: Throwable? = null): Int = say("debug", tag, text, error)

    @JvmStatic
    @JvmOverloads
    public fun v(tag: String?, text: String?, error: Throwable? = null): Int = say("debug", tag, text, error)

    @JvmStatic
    @JvmOverloads
    public fun i(tag: String?, text: String?, error: Throwable? = null): Int = say("info", tag, text, error)

    @JvmStatic
    @JvmOverloads
    public fun w(tag: String?, text: String?, error: Throwable? = null): Int = say("warn", tag, text, error)

    @JvmStatic
    @JvmOverloads
    public fun e(tag: String?, text: String?, error: Throwable? = null): Int = say("error", tag, text, error)
}

// Reads Base64 text while it is read itself.
public open class Base64InputStream(from: java.io.InputStream, flags: Int) : java.io.FilterInputStream(from) {
    private val plain by lazy { Base64.decode(from.readAllBytes(), flags).inputStream() }

    override fun read(): Int = plain.read()

    override fun read(out: ByteArray, at: Int, length: Int): Int = plain.read(out, at, length)

    override fun available(): Int = plain.available()

    override fun skip(count: Long): Long = plain.skip(count)

    override fun markSupported(): Boolean = false
}

public open class DisplayMetrics {
    @JvmField
    public var density: Float = 2.75f

    @JvmField
    public var scaledDensity: Float = 2.75f

    @JvmField
    public var densityDpi: Int = 440

    @JvmField
    public var widthPixels: Int = 1080

    @JvmField
    public var heightPixels: Int = 2340

    @JvmField
    public var xdpi: Float = 440f

    @JvmField
    public var ydpi: Float = 440f
}

// Keeps what was used last and lets go of the oldest once it is full.
public open class LruCache<K : Any, V : Any>(private var most: Int) {
    private val all = LinkedHashMap<K, V>(0, 0.75f, true)
    private var filled = 0

    protected open fun sizeOf(key: K, value: V): Int = 1

    protected open fun create(key: K): V? = null

    protected open fun entryRemoved(evicted: Boolean, key: K, old: V, new: V?) {}

    public fun get(key: K): V? = all[key] ?: create(key)?.also { put(key, it) }

    public fun put(key: K, value: V): V? {
        filled += sizeOf(key, value)
        val old = all.put(key, value)
        if (old != null) {
            filled -= sizeOf(key, old)
            entryRemoved(false, key, old, value)
        }
        trimToSize(most)
        return old
    }

    public fun remove(key: K): V? {
        val old = all.remove(key) ?: return null
        filled -= sizeOf(key, old)
        entryRemoved(false, key, old, null)
        return old
    }

    public open fun trimToSize(size: Int) {
        while (filled > size && all.isNotEmpty()) {
            val (key, value) = all.entries.first()
            all.remove(key)
            filled -= sizeOf(key, value)
            entryRemoved(true, key, value, null)
        }
    }

    public open fun resize(size: Int) {
        most = size
        trimToSize(size)
    }

    public fun evictAll(): Unit = trimToSize(-1)

    public fun size(): Int = filled

    public fun maxSize(): Int = most

    public fun snapshot(): Map<K, V> = LinkedHashMap(all)
}
