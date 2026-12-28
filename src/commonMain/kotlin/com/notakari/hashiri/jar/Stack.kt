package com.notakari.hashiri.jar

// The values a block has in hand while it is written, and the lines written so far.
// Values stay as text as long as that is safe, so a call can sit inside another call as a person would write it.
internal class Stack(shape: List<Boolean>) {
    private val values = ArrayList<StackValue>()
    private val lines = StringBuilder()
    var temps = 0
        private set

    init {
        shape.forEachIndexed { i, wide -> values += StackValue("s$i", wide, reads = setOf(-1 - i), simple = true) }
    }

    val size: Int get() = values.size
    val shape: List<Boolean> get() = values.map { it.wide }
    val text: String get() = lines.toString()

    fun peek(down: Int = 0): StackValue = values[values.size - 1 - down]

    fun pop(): StackValue = values.removeAt(values.size - 1)

    fun pop(count: Int): List<StackValue> {
        val from = values.size - count
        val out = values.subList(from, values.size).toList()
        repeat(count) { values.removeAt(values.size - 1) }
        return out
    }

    fun push(value: StackValue) {
        values += value
        if (value.js.length > LongestText) settle(values.size - 1)
    }

    fun pushAll(more: List<StackValue>) = more.forEach { values += it }

    // A value made from others without touching anything outside.
    fun pure(js: String, from: List<StackValue>, wide: Boolean = false, compared: Compared? = null, truth: String? = null) {
        push(StackValue(js, wide, from.any { it.acts }, from.flatMapTo(HashSet()) { it.reads }, compared, truth))
    }

    // A value whose making does something. Everything that acts and came before it has to run first.
    fun acting(js: String, from: List<StackValue>, wide: Boolean = false, truth: String? = null) {
        flush()
        push(StackValue(js, wide, acts = true, reads = from.flatMapTo(HashSet()) { it.reads }, truth = truth))
    }

    fun say(js: String) {
        flush()
        lines.append(js).append(';')
    }

    fun flush() {
        for (i in values.indices) if (values[i].acts) settle(i)
    }

    // Puts a value in a variable of its own.
    fun settle(at: Int) {
        val value = values[at]
        if (value.simple) return
        if (value.acts) for (i in 0 until at) if (values[i].acts) settle(i)
        val name = newName()
        lines.append(name).append('=').append(value.js).append(';')
        values[at] = StackValue(name, value.wide, simple = true)
    }

    fun newName(): String = "t${temps++}"

    fun settleTop(count: Int) {
        for (i in values.size - count until values.size) settle(i)
    }

    fun beforeStore(local: Int) {
        flush()
        for (i in values.indices) {
            if (local !in values[i].reads) continue
            val name = newName()
            lines.append(name).append('=').append(values[i].js).append(';')
            values[i] = StackValue(name, values[i].wide, simple = true)
        }
    }

    // Leaves everything where the next block looks for it, and gives back what the ending asks.
    fun handOver(ask: StackValue?, askJs: String): String {
        flush()
        val moved = values.indices.filter { values[it].js != "s$it" }
        if (moved.isEmpty()) return askJs
        var asked = askJs
        if (ask != null && ask.reads.any { it < 0 }) {
            val name = newName()
            lines.append(name).append('=').append(askJs).append(';')
            asked = name
        }
        val written = HashSet<Int>()
        val clash = moved.any { at -> (values[at].reads.any { it in written }).also { written += -1 - at } }
        if (clash) moved.forEach { at ->
            val name = newName()
            lines.append(name).append('=').append(values[at].js).append(';')
            values[at] = StackValue(name, values[at].wide, simple = true)
        }
        moved.forEach { lines.append("s").append(it).append('=').append(values[it].js).append(';') }
        return asked
    }

    private companion object {
        const val LongestText = 400
    }
}
