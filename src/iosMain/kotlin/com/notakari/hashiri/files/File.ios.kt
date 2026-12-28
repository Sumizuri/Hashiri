package com.notakari.hashiri.files

import com.notakari.hashiri.toData
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.toKString
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.NSDate
import platform.Foundation.NSFileManager
import platform.Foundation.NSFileModificationDate
import platform.Foundation.NSFileSize
import platform.Foundation.NSFileType
import platform.Foundation.NSFileTypeDirectory
import platform.Foundation.NSFileTypeRegular
import platform.Foundation.NSHomeDirectory
import platform.Foundation.NSNumber
import platform.Foundation.dataWithContentsOfFile
import platform.Foundation.timeIntervalSince1970
import platform.Foundation.writeToFile
import platform.posix.errno
import platform.posix.memcpy
import platform.posix.rename
import platform.posix.strerror

@OptIn(ExperimentalForeignApi::class)
public actual class File actual constructor(path: String) {
    internal val place: String = home(tidy(path))

    public actual constructor(parent: File?, child: String) : this(if (parent == null) child else "${parent.place.trimEnd('/')}/${child.trimStart('/')}")

    internal val facts: Map<Any?, *>? get() = disk.attributesOfItemAtPath(full, null)

    // A path without a first slash starts in the folder of the app.
    internal val full: String get() = if (place.startsWith('/')) place else "${NSHomeDirectory()}/$place".trimEnd('/')

    public actual fun exists(): Boolean = disk.fileExistsAtPath(full)

    public actual fun mkdirs(): Boolean = !exists() && disk.createDirectoryAtPath(full, true, null, null)

    // A folder with something in it stays, as it does on the other systems.
    public actual fun delete(): Boolean = listFiles().isNullOrEmpty() && disk.removeItemAtPath(full, null)

    public actual fun renameTo(to: File): Boolean = rename(full, to.full) == 0

    public actual fun lastModified(): Long = ((facts?.get(NSFileModificationDate) as? NSDate)?.timeIntervalSince1970 ?: 0.0).times(1000).toLong()

    public actual fun length(): Long = (facts?.get(NSFileSize) as? NSNumber)?.longLongValue ?: 0L

    override fun equals(other: Any?): Boolean = other is File && other.place == place

    override fun hashCode(): Int = place.hashCode()

    override fun toString(): String = place

    internal companion object {
        val disk: NSFileManager get() = NSFileManager.defaultManager

        private val container = Regex("^(/private)?/var/mobile/Containers/Data/Application/[^/]+")

        fun tidy(path: String): String = path.replace(Regex("/+"), "/").let { if (it.length > 1) it.trimEnd('/') else it }

        // Every update of an app gives its folder a new name, so a path that was saved before is pointed at the folder of today.
        private fun home(path: String): String = container.find(path)?.let { NSHomeDirectory() + path.substring(it.range.last + 1) } ?: path
    }
}

public actual val File.name: String get() = place.substringAfterLast('/')
public actual val File.path: String get() = place
public actual val File.absolutePath: String get() = full
public actual val File.absoluteFile: File get() = File(full)
public actual val File.parentFile: File? get() = if ('/' !in place || place == "/") null else File(place.substringBeforeLast('/').ifEmpty { "/" })
public actual val File.isFile: Boolean get() = facts?.get(NSFileType) == NSFileTypeRegular
public actual val File.isDirectory: Boolean get() = facts?.get(NSFileType) == NSFileTypeDirectory

public actual val File.canonicalFile: File
    get() {
        val steps = ArrayList<String>()
        for (step in full.split('/')) if (step == "..") steps.removeLastOrNull() else if (step.isNotEmpty() && step != ".") steps += step
        return File("/" + steps.joinToString("/"))
    }

@OptIn(ExperimentalForeignApi::class)
public actual fun File.listFiles(): Array<File>? {
    if (!isDirectory) return null
    return File.disk.contentsOfDirectoryAtPath(full, null)?.map { File(this, it.toString()) }?.toTypedArray()
}

@OptIn(ExperimentalForeignApi::class)
public actual fun File.readBytes(): ByteArray {
    val data = checkNotNull(NSData.dataWithContentsOfFile(full)) { "$place could not be read" }
    val out = ByteArray(data.length.toInt())
    if (out.isNotEmpty()) out.usePinned { memcpy(it.addressOf(0), data.bytes, data.length) }
    return out
}

public actual fun File.writeBytes(bytes: ByteArray) {
    check(bytes.toData().writeToFile(full, atomically = true)) { "$place could not be written" }
}

@OptIn(ExperimentalForeignApi::class)
public actual fun File.moveOver(target: File) {
    check(rename(full, target.full) == 0) { "$place could not be moved: ${strerror(errno)?.toKString()}" }
}
