package com.notakari.hashiri.jar

// Unpacks raw deflate bytes with what the system has.
internal expect fun inflateRaw(bytes: ByteArray, from: Int, length: Int, size: Int): ByteArray

// Reads the files inside a JAR, each one only when it is asked for.
internal class ZipReader(private val bytes: ByteArray) : FileReader {
    private class Entry(val method: Int, val packed: Int, val size: Int, val header: Int)

    private val entries = readDirectory()

    val names: Set<String> get() = entries.keys

    override fun read(name: String): ByteArray? {
        val entry = entries[name] ?: return null
        require(int(entry.header) == 0x04034b50) { "damaged JAR at $name" }
        val from = entry.header + 30 + short(entry.header + 26) + short(entry.header + 28)
        require(from >= 0 && entry.packed >= 0 && from.toLong() + entry.packed <= bytes.size) { "damaged JAR at $name" }
        return when (entry.method) {
            0 -> bytes.copyOfRange(from, from + entry.packed)
            8 -> inflateRaw(bytes, from, entry.packed, entry.size)
            else -> error("$name is packed in a way that is not known")
        }
    }

    private fun readDirectory(): Map<String, Entry> {
        var end = bytes.size - 22
        while (end >= 0 && int(end) != 0x06054b50) end--
        require(end >= 0) { "this is not a JAR" }
        val count = short(end + 10)
        var at = int(end + 16)
        val found = LinkedHashMap<String, Entry>(count * 2)
        repeat(count) {
            require(int(at) == 0x02014b50) { "damaged JAR" }
            val nameLength = short(at + 28)
            val size = int(at + 24)
            require(size in 0..LargestFile) { "a file in the JAR is too large" }
            val name = bytes.decodeToString(at + 46, at + 46 + nameLength)
            require(name !in found) { "the JAR holds $name twice" }
            found[name] = Entry(short(at + 10), int(at + 20), size, int(at + 42))
            at += 46 + nameLength + short(at + 30) + short(at + 32)
        }
        return found
    }

    private fun short(at: Int): Int = (bytes[at].toInt() and 255) or ((bytes[at + 1].toInt() and 255) shl 8)

    private fun int(at: Int): Int = short(at) or (short(at + 2) shl 16)

    private companion object {
        const val LargestFile = 32 * 1024 * 1024
    }
}
