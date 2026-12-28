@file:Suppress("PackageDirectoryMismatch")

package android.os

import com.notakari.hashiri.kit.Host
import java.util.Locale

public class Bundle {
    private val values = HashMap<String, Any?>()

    public constructor()

    public constructor(from: Bundle) {
        values.putAll(from.values)
    }

    public fun containsKey(key: String): Boolean = key in values

    public fun keySet(): Set<String> = values.keys

    public fun isEmpty(): Boolean = values.isEmpty()

    public fun getString(key: String): String? = values[key] as? String

    public fun getString(key: String, default: String?): String? = getString(key) ?: default

    public fun getInt(key: String): Int = getInt(key, 0)

    public fun getInt(key: String, default: Int): Int = values[key] as? Int ?: default

    public fun putInt(key: String, value: Int) {
        values[key] = value
    }

    public fun getLong(key: String): Long = values[key] as? Long ?: 0L

    public fun putLong(key: String, value: Long) {
        values[key] = value
    }

    public fun getBoolean(key: String): Boolean = getBoolean(key, false)

    public fun getBoolean(key: String, default: Boolean): Boolean = values[key] as? Boolean ?: default

    public fun putBoolean(key: String, value: Boolean) {
        values[key] = value
    }

    public fun getBundle(key: String): Bundle? = values[key] as? Bundle

    public fun putBundle(key: String, value: Bundle?) {
        values[key] = value
    }

    public fun putString(key: String, value: String?) {
        values[key] = value
    }
}

public class LocaleList(private vararg val list: Locale) {
    public fun get(index: Int): Locale? = list.getOrNull(index)

    public fun size(): Int = list.size

    public fun isEmpty(): Boolean = list.isEmpty()

    public companion object {
        @JvmStatic
        public fun getDefault(): LocaleList = LocaleList(Locale.getDefault())
    }
}

public class Build {
    public class VERSION {
        public companion object {
            @JvmField
            public val SDK_INT: Int = 34

            @JvmField
            public val RELEASE: String = "14"
        }
    }

    public companion object {
        @JvmField
        public val ID: String = "UQ1A.240205.004"

        @JvmField
        public val FINGERPRINT: String = "google/pixel/pixel:14/UQ1A.240205.004/1:user/release-keys"

        @JvmField
        public val BRAND: String = "google"

        @JvmField
        public val DEVICE: String = "pixel"

        @JvmField
        public val PRODUCT: String = "pixel"

        @JvmField
        public val HARDWARE: String = "pixel"

        @JvmField
        public val MODEL: String = "Pixel"

        @JvmField
        public val MANUFACTURER: String = "Google"
    }
}

public object SystemClock {
    @JvmStatic
    public fun elapsedRealtime(): Long = System.currentTimeMillis()

    @JvmStatic
    public fun uptimeMillis(): Long = System.currentTimeMillis()

    @JvmStatic
    public fun sleep(millis: Long): Unit = Thread.sleep(millis)
}

public class Process {
    public companion object {
        private val started = System.currentTimeMillis()

        @JvmStatic
        public fun getStartElapsedRealtime(): Long = started

        @JvmStatic
        public fun myPid(): Int = 1
    }
}

// Work beside the main thread has no looper, as on a phone.
public class Looper private constructor(internal val main: Boolean) {
    private val own by lazy { Thread(if (main) "main" else "looper") }

    public fun getThread(): Thread = if (isCurrentThread()) Thread.currentThread() else own

    public fun isCurrentThread(): Boolean = main == Host.onMain()

    public fun quit() {}

    public fun quitSafely() {}

    public companion object {
        private val Main = Looper(true)
        internal val Side = Looper(false)

        @JvmStatic
        public fun getMainLooper(): Looper = Main

        @JvmStatic
        public fun myLooper(): Looper? = if (Host.onMain()) Main else null

        @JvmStatic
        public fun prepare() {}

        @JvmStatic
        public fun loop() {}
    }
}

public open class Handler(private val looper: Looper = Looper.getMainLooper()) {
    private val waiting = HashMap<Runnable, Any>()

    public fun post(run: Runnable): Boolean {
        Host.due(run, looper.main)
        return true
    }

    public fun postDelayed(run: Runnable, millis: Long): Boolean {
        waiting[run] = Host.later(millis, run, looper.main)
        return true
    }

    public fun postAtFrontOfQueue(run: Runnable): Boolean = post(run)

    public fun getLooper(): Looper = looper

    public fun removeCallbacksAndMessages(token: Any?) {
        waiting.values.forEach(Host::forget)
        waiting.clear()
    }

    public fun removeCallbacks(run: Runnable) {
        waiting.remove(run)?.let(Host::forget)
    }
}

// There is one line of work here, so a thread of its own shares it.
public open class HandlerThread(name: String) : Thread(name) {
    public open fun getLooper(): Looper = Looper.Side

    override fun start() {}

    public open fun quit(): Boolean = true

    public open fun quitSafely(): Boolean = true
}

public class ParcelFileDescriptor private constructor(internal val file: java.io.File) : java.io.Closeable {
    public fun getFd(): Int = 0

    override fun close() {}

    public companion object {
        public const val MODE_READ_ONLY: Int = 268435456

        @JvmStatic
        public fun open(file: java.io.File, mode: Int): ParcelFileDescriptor = ParcelFileDescriptor(file)
    }
}
