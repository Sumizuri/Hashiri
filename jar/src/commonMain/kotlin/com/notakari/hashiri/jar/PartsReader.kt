package com.notakari.hashiri.jar

import kotlin.concurrent.Volatile

// Files that can be asked for by name.
internal interface FileReader {
    fun read(name: String): ByteArray?
}

// The Java parts Hashiri brings. Small files that look alike sit together in blocks, which packs them much tighter.
// A list says for each name which block it is in, where it starts and how long it is.
internal class PartsReader(bytes: ByteArray) : FileReader {
    private class Place(val block: String, val from: Int, val size: Int)

    private val blocks = ZipReader(bytes)
    private val places = HashMap<String, Place>()

    @Volatile
    private var last = "" to ByteArray(0)

    init {
        for (line in checkNotNull(blocks.read("names")) { "the Java parts are damaged" }.decodeToString().lineSequence()) {
            val (name, block, from, size) = line.split(' ')
            places[name] = Place(block, from.toInt(), size.toInt())
        }
    }

    override fun read(name: String): ByteArray? {
        val place = places[name] ?: return null
        val block = block(place.block)
        return block.copyOfRange(place.from, place.from + place.size)
    }

    // Classes that belong together are often asked for one after another, so the last block stays open.
    // Every extension shares these parts, so two may ask at once. Each one works on the block it got.
    private fun block(name: String): ByteArray {
        val last = last
        if (last.first == name) return last.second
        return checkNotNull(blocks.read(name)) { "the Java parts are damaged" }.also { this.last = name to it }
    }
}
