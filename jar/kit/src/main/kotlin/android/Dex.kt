@file:Suppress("PackageDirectoryMismatch")

package dalvik.system

// Code made only for Android can not run here, so nothing in such a file is ever found.
public open class DexClassLoader(path: String, room: String?, library: String?, parent: ClassLoader?) : ClassLoader(parent) {
    override fun loadClass(name: String): Class<*> = throw ClassNotFoundException(name)
}
