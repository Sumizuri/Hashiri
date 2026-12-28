package com.notakari.hashiri.jar

import com.dokar.quickjs.QuickJs

// Translated code that is ready to run, with the names of what is inside.
// It belongs to the exact files and the exact translator it was made from, which the mark tells apart.
internal class CodePack(val mark: String, val parts: List<Part>) {
    class Part(val names: List<String>, val code: ByteArray)

    val names: Set<String> get() = parts.flatMapTo(LinkedHashSet()) { it.names }

    fun bytes(): ByteArray {
        val texts = parts.map { it.names.joinToString("\n").encodeToByteArray() }
        val head = mark.encodeToByteArray()
        val out = ByteArray(Start.size + 8 + head.size + parts.indices.sumOf { 8 + texts[it].size + parts[it].code.size })
        var at = 0
        fun put(bytes: ByteArray) {
            bytes.copyInto(out, at)
            at += bytes.size
        }
        fun put(number: Int) = repeat(4) { out[at++] = (number shr (it * 8)).toByte() }
        put(Start)
        put(head.size)
        put(head)
        put(parts.size)
        parts.forEachIndexed { i, part ->
            put(texts[i].size)
            put(texts[i])
            put(part.code.size)
            put(part.code)
        }
        return out + JarSystem.digest(Sum, out)
    }

    companion object {
        private val Start = "HJP1".encodeToByteArray()
        private const val Sum = "SHA-256"
        private const val SumSize = 32

        // Stops code that was made on a machine where numbers are kept in another way.
        const val Same = "if(1311768467463790320n!==BigInt(\"1311768467463790320\")||0.1!==Number(\"0.1\"))throw new Error(\"not made for this device\");"

        // Null for anything that is not a whole pack, as a file may be cut off when an app is stopped.
        fun read(bytes: ByteArray): CodePack? = runCatching {
            val end = bytes.size - SumSize
            require(JarSystem.digest(Sum, bytes.copyOf(end)).contentEquals(bytes.copyOfRange(end, bytes.size)))
            var at = 0
            fun take(size: Int): ByteArray {
                require(size >= 0 && size <= end - at)
                return bytes.copyOfRange(at, at + size).also { at += size }
            }
            fun number(): Int = take(4).foldIndexed(0) { i, sum, byte -> sum or ((byte.toInt() and 255) shl (i * 8)) }
            require(take(Start.size).contentEquals(Start))
            val mark = take(number()).decodeToString()
            val parts = List(number()) {
                val names = take(number()).decodeToString()
                Part(if (names.isEmpty()) emptyList() else names.split('\n'), take(number()))
            }
            require(at == end)
            CodePack(mark, parts)
        }.getOrNull()

        // Classes go by their name, and methods by the name of their class and their own, with a space between.
        fun make(names: Collection<String>, classes: ClassWriter, js: QuickJs): Part {
            val byClass = LinkedHashMap<String, MutableList<String>>()
            for (name in names) {
                val methods = byClass.getOrPut(name.substringBefore(' ')) { ArrayList() }
                if (' ' in name) methods += name.substringAfter(' ')
            }
            val asked = names.toHashSet()
            val texts = ArrayList<String>()
            val text = buildString {
                append(Same).append("J.pack({")
                for ((name, methods) in byClass) {
                    append(quoted(name)).append(":[")
                    if (name in asked) {
                        val about = classes.classText(name)?.let { "()=>($it)" }
                        about?.let(texts::add)
                        append(about ?: "null")
                    }
                    append(",{")
                    for (key in methods) {
                        val method = classes.methodText(name, key)
                        texts += functionsOf(method)
                        append(quoted(key)).append(':').append(method).append(',')
                    }
                    append("}],\n")
                }
                append("})")
            }
            return Part(names.toList(), slimCode(js.compile(text, "pack.js"), texts))
        }
    }
}
