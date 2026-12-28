package com.notakari.hashiri.files

import java.nio.file.Files
import java.nio.file.StandardCopyOption

public actual typealias File = java.io.File

public actual val File.name: String get() = getName()
public actual val File.path: String get() = getPath()
public actual val File.absolutePath: String get() = getAbsolutePath()
public actual val File.absoluteFile: File get() = getAbsoluteFile()
public actual val File.canonicalFile: File get() = getCanonicalFile()
public actual val File.parentFile: File? get() = getParentFile()
public actual val File.isFile: Boolean get() = isFile()
public actual val File.isDirectory: Boolean get() = isDirectory()

public actual fun File.listFiles(): Array<File>? = (this as java.io.File).listFiles()

public actual fun File.readBytes(): ByteArray = inputStream().use { it.readBytes() }

public actual fun File.writeBytes(bytes: ByteArray): Unit = outputStream().use { it.write(bytes) }

public actual fun File.moveOver(target: File) {
    try {
        Files.move(toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
    } catch (_: LinkageError) {
        // Android 7 has none of this.
        copyTo(target, overwrite = true)
        delete()
    }
}
