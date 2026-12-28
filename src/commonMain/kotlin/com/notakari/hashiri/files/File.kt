package com.notakari.hashiri.files

import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

// A file or folder. On a computer and on Android this is the one of Java, and iPhone brings its own.
public expect class File(path: String) {
    public constructor(parent: File?, child: String)

    public fun exists(): Boolean
    public fun mkdirs(): Boolean
    public fun delete(): Boolean
    public fun renameTo(to: File): Boolean
    public fun lastModified(): Long
    public fun length(): Long
}

public expect val File.name: String
public expect val File.path: String
public expect val File.absolutePath: String
public expect val File.absoluteFile: File
public expect val File.canonicalFile: File
public expect val File.parentFile: File?
public expect val File.isFile: Boolean
public expect val File.isDirectory: Boolean

// Everything directly inside a folder, or null when it is none.
public expect fun File.listFiles(): Array<File>?

public expect fun File.readBytes(): ByteArray
public expect fun File.writeBytes(bytes: ByteArray)

// Puts this file where another one is, in one step, so nobody ever sees half of it.
public expect fun File.moveOver(target: File)

public val File.extension: String get() = name.substringAfterLast('.', "")
public val File.nameWithoutExtension: String get() = name.substringBeforeLast('.')

// The path with the same slashes on every system.
public val File.invariantSeparatorsPath: String get() = path.replace('\\', '/')

public fun File.readText(): String = readBytes().decodeToString()

public fun File.writeText(text: String): Unit = writeBytes(text.encodeToByteArray())

public fun File.list(): Array<String>? = listFiles()?.map { it.name }?.toTypedArray()

public fun File.listFiles(keep: (File) -> Boolean): Array<File>? = listFiles()?.filter(keep)?.toTypedArray()

// A folder and all that is in it, each folder before what it holds. Folders that are not entered are left out.
public fun File.walkTopDown(enter: (File) -> Boolean = { true }): Sequence<File> = sequence {
    if (!isDirectory) {
        if (exists()) yield(this@walkTopDown)
        return@sequence
    }
    if (!enter(this@walkTopDown)) return@sequence
    yield(this@walkTopDown)
    for (inside in listFiles().orEmpty()) yieldAll(inside.walkTopDown(enter))
}

private fun File.steps(): List<String> = invariantSeparatorsPath.split('/').filter { it.isNotEmpty() && it != "." }

public fun File.startsWith(folder: File): Boolean = steps().let { mine -> folder.steps().let { it.size <= mine.size && mine.subList(0, it.size) == it } }

// This path as seen from a folder above it, or null when it lies elsewhere.
public fun File.relativeToOrNull(folder: File): File? = if (startsWith(folder)) File(steps().drop(folder.steps().size).joinToString("/")) else null

public fun File.relativeTo(folder: File): File = requireNotNull(relativeToOrNull(folder)) { "$path is not inside ${folder.path}" }

public fun File.copyTo(target: File, overwrite: Boolean = false): File {
    require(overwrite || !target.exists()) { "${target.path} is already there" }
    target.parentFile?.mkdirs()
    target.writeBytes(readBytes())
    return target
}

public fun File.copyRecursively(target: File): Boolean = runCatching {
    walkTopDown().forEach { from ->
        val to = if (from == this) target else File(target, from.relativeTo(this).path)
        if (from.isDirectory) to.mkdirs() else from.copyTo(to, overwrite = true)
    }
}.isSuccess

public fun File.deleteRecursively(): Boolean {
    if (isDirectory) listFiles()?.forEach { it.deleteRecursively() }
    return !exists() || delete()
}

// Where a download is written until all of it is there.
@OptIn(ExperimentalUuidApi::class)
public fun File.unfinished(): File = File(this, "new${Uuid.random().toHexString()}.tmp")
