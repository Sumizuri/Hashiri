package com.notakari.hashiri.jar

import com.dokar.quickjs.QuickJs
import com.notakari.hashiri.runtime.readEngineFile
import java.io.File
import kotlinx.coroutines.Dispatchers

// Runs while Hashiri is built, never in an app. Writes the starter: the engine files and the code most extensions use, ready to run.
// The list has the name of a class on a line, and under it the methods of it, each after a space.
internal fun main(args: Array<String>) {
    val (list, out) = args.map(::File)
    val parts = JarSystem.parts()
    val path = ClassPath(listOf(lazy { PartsReader(parts) }))
    var name = ""
    val names = list.readLines().filter { it.isNotBlank() }.mapNotNull { line ->
        if (line[0] != ' ') name = line
        val file = path.find(name) ?: return@mapNotNull null
        if (line[0] != ' ') return@mapNotNull name
        val key = line.trim()
        if (file.methods.any { it.name + it.desc == key && it.code != null }) "$name $key" else null
    }
    val js = QuickJs.create(Dispatchers.Default)
    val code = try {
        listOf(js.compile(CodePack.Same, "same.js")) +
            JarRuntime.Files.map { file ->
                val text = readEngineFile(file)
                slimCode(js.compile(text, file), listOf(text.substring(text.indexOf("(function") + 1, text.lastIndexOf('}') + 1)))
            } +
            CodePack.make(names, ClassWriter(path), js).code
    } finally {
        js.close()
    }
    val translator = File(ClassWriter::class.java.protectionDomain.codeSource.location.toURI())
        .resolve("com/notakari/hashiri/jar").listFiles().orEmpty().sortedBy { it.name }.map { it.readBytes() }
    val mark = (translator + code + listOf(parts)).fold(ByteArray(0)) { sum, bytes -> JarSystem.digest("SHA-256", sum + bytes) }
    val pack = CodePack(mark.joinToString("") { "%02x".format(it) }, code.map { CodePack.Part(emptyList(), it) })
    out.parentFile.mkdirs()
    out.writeBytes(pack.bytes())
}
