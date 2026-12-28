@file:Suppress("PackageDirectoryMismatch")

package android.content.pm

public open class PackageInfo {
    @JvmField
    public var packageName: String = "com.notakari.hashiri"

    @JvmField
    public var versionName: String? = "1.0"

    @JvmField
    public var versionCode: Int = 1

    @JvmField
    public var applicationInfo: ApplicationInfo? = ApplicationInfo()

    public constructor()

    internal constructor(name: String, version: String) {
        packageName = name
        versionName = version
    }

    public open fun getLongVersionCode(): Long = versionCode.toLong()
}

public open class ApplicationInfo {
    @JvmField
    public var dataDir: String = "/data"

    @JvmField
    public var packageName: String = "com.notakari.hashiri"

    @JvmField
    public var flags: Int = 0
}

public open class PackageManager {
    public open fun getPackageInfo(name: String, flags: Int): PackageInfo = if (name == "com.notakari.hashiri") PackageInfo() else throw NameNotFoundException(name)

    public open fun hasSystemFeature(name: String): Boolean = false

    public open class NameNotFoundException(name: String?) : Exception(name)
}
