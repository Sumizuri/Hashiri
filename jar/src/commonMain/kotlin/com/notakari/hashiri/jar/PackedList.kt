package com.notakari.hashiri.jar

// Reads the packed form of an extension list, which phone apps use. It holds the same as the JSON one.
internal object PackedList {
    private const val Largest = 64 * 1024 * 1024

    fun unzipped(bytes: ByteArray): ByteArray {
        if (bytes.size < 18 || bytes[0] != 0x1f.toByte() || bytes[1] != 0x8b.toByte()) return bytes
        return JarSystem.inflate(bytes.copyOfRange(bodyOf(bytes), bytes.size - 8), true, Largest)
    }

    // Where the packed part starts, after a head that may hold a name, a note and more.
    private fun bodyOf(bytes: ByteArray): Int {
        val marks = bytes[3].toInt()
        var at = 10
        if (marks and 4 != 0) at += 2 + (bytes[at].toInt() and 255) + ((bytes[at + 1].toInt() and 255) shl 8)
        repeat((marks shr 3 and 1) + (marks shr 4 and 1)) {
            while (bytes[at] != 0.toByte()) at++
            at++
        }
        if (marks and 2 != 0) at += 2
        return at
    }

    fun read(bytes: ByteArray, address: (String) -> String): JarList? = runCatching {
        val root = Part(bytes, 0, bytes.size)
        val all = root.parts(101).flatMap { it.parts(1) }
        val items = all.mapNotNull { item(it, address) }
        if (all.isEmpty()) null else JarList(root.word(1).orEmpty(), root.word(3), items)
    }.getOrNull()

    private fun item(from: Part, address: (String) -> String): ListedJar? {
        val files = from.parts(3)
        return ListedJar(
            name = from.word(1) ?: return null,
            packageName = from.word(2) ?: return null,
            version = from.word(6).orEmpty(),
            adult = from.number(7) == 3L,
            jarUrl = address(files.firstNotNullOfOrNull { it.word(501) } ?: return null),
            iconUrl = files.firstNotNullOfOrNull { it.word(2) }?.let(address),
            sources = from.parts(8).mapNotNull { source ->
                val id = source.number(1)?.toString() ?: return@mapNotNull null
                ListedSource(id, source.word(2).orEmpty(), source.word(3).orEmpty(), source.word(4))
            },
        )
    }

    // One message of the packed form, with its fields by number.
    private class Part(private val bytes: ByteArray, private var at: Int, private val end: Int) {
        private val numbers = HashMap<Int, Long>()
        private val ranges = HashMap<Int, MutableList<IntRange>>()

        init {
            while (at < end) {
                val tag = varint().toInt()
                val field = tag ushr 3
                when (tag and 7) {
                    0 -> numbers[field] = varint()
                    1 -> at += 8
                    2 -> {
                        val size = varint()
                        require(size in 0..(end - at).toLong())
                        ranges.getOrPut(field) { mutableListOf() } += at until at + size.toInt()
                        at += size.toInt()
                    }
                    5 -> at += 4
                    else -> error("not a list")
                }
            }
            require(at == end)
        }

        fun number(field: Int): Long? = numbers[field]

        fun parts(field: Int): List<Part> = ranges[field].orEmpty().map { Part(bytes, it.first, it.last + 1) }

        fun word(field: Int): String? = ranges[field]?.last()?.let { bytes.decodeToString(it.first, it.last + 1) }?.takeIf { it.isNotBlank() }

        private fun varint(): Long {
            var value = 0L
            for (shift in 0..63 step 7) {
                require(at < end)
                val next = bytes[at++].toInt()
                value = value or ((next and 127).toLong() shl shift)
                if (next >= 0) return value
            }
            error("not a list")
        }
    }
}
