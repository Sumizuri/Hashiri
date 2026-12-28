package com.notakari.hashiri.jar

import kotlin.io.encoding.Base64

// The list of files in a JAR with a fingerprint for each, or the signed note about that list.
internal class JarManifest private constructor(val main: Map<String, String>, val files: Map<String, Map<String, String>>) {
    companion object {
        // Only fingerprints nobody can fake today.
        private val Strong = listOf("SHA-512", "SHA-384", "SHA-256")

        // True when every strong fingerprint fits. There has to be at least one.
        fun fits(words: Map<String, String>, ending: String, bytes: ByteArray): Boolean {
            val known = Strong.mapNotNull { name -> words["$name-$ending".lowercase()]?.let { name to it } }
            require(known.isNotEmpty()) { "the signature uses a method that is too old" }
            return known.all { (name, text) ->
                runCatching { Base64.decode(text) }.getOrNull()?.contentEquals(JarSystem.digest(name, bytes)) == true
            }
        }

        fun read(bytes: ByteArray): JarManifest {
            val sections = ArrayList<LinkedHashMap<String, String>>()
            var open: LinkedHashMap<String, String>? = null
            for (line in lines(bytes)) {
                if (line.isEmpty()) {
                    open = null
                    continue
                }
                val at = line.indexOf(": ")
                require(at > 0) { "the file list is written in an unknown way" }
                val section = open ?: LinkedHashMap<String, String>().also {
                    open = it
                    sections += it
                }
                require(section.put(line.substring(0, at).lowercase(), line.substring(at + 2)) == null) { "the file list says something twice" }
            }
            val files = LinkedHashMap<String, Map<String, String>>()
            for (section in sections.drop(1)) {
                val name = requireNotNull(section["name"]) { "the file list has a part without a name" }
                require(files.put(name, section) == null) { "the file list names $name twice" }
            }
            return JarManifest(sections.firstOrNull().orEmpty(), files)
        }

        // A long line goes on in the next one after a space, and it may be cut in the middle of a letter.
        private fun lines(bytes: ByteArray): List<String> {
            val out = ArrayList<String>()
            var line = ByteArray(0)
            var any = false
            var at = 0
            while (at < bytes.size) {
                var end = at
                while (end < bytes.size && bytes[end] != Return && bytes[end] != Feed) end++
                if (any && at < end && bytes[at] == Space) {
                    line += bytes.copyOfRange(at + 1, end)
                } else {
                    if (any) out += line.decodeToString()
                    line = bytes.copyOfRange(at, end)
                    any = true
                }
                at = if (end + 1 < bytes.size && bytes[end] == Return && bytes[end + 1] == Feed) end + 2 else end + 1
            }
            if (any) out += line.decodeToString()
            return out
        }

        private const val Return = 13.toByte()
        private const val Feed = 10.toByte()
        private const val Space = 32.toByte()
    }
}
