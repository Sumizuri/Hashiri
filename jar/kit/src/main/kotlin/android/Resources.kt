@file:Suppress("PackageDirectoryMismatch")

package android.content.res

import android.util.DisplayMetrics
import java.io.FileNotFoundException
import java.io.InputStream

public open class Configuration {
    @JvmField
    public var uiMode: Int = 17

    @JvmField
    public var orientation: Int = 1

    @JvmField
    public var locale: java.util.Locale = java.util.Locale.getDefault()
}

// The screen of an ordinary phone.
public open class Resources {
    private val metrics = DisplayMetrics()
    private val configuration = Configuration()

    public open fun getDisplayMetrics(): DisplayMetrics = metrics

    public open fun getConfiguration(): Configuration = configuration

    public open fun getString(id: Int): String = ""

    public companion object {
        private val Only = Resources()

        @JvmStatic
        public fun getSystem(): Resources = Only
    }
}

public open class AssetManager {
    public open fun open(name: String): InputStream = throw FileNotFoundException(name)
}
