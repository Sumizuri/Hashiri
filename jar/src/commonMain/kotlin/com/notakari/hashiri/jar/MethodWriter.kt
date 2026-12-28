package com.notakari.hashiri.jar

// Turns one Java method into a JavaScript function.
internal class MethodWriter(private val file: ClassFile, private val method: MethodInfo, private val path: ClassPath) {
    private val code = requireNotNull(method.code) { "${file.name}.${method.key} has no code" }
    private val blocks = Blocks(file, code)
    private val names = Names()
    private val shapes = HashMap<Int, List<Boolean>>()
    private val written = HashMap<Int, WrittenBlock>()
    private var temps = 0
    private var slots = 0

    fun write(): String {
        val order = visitOrder()
        shapes[0] = emptyList()
        for (handler in code.handlers) shapes[blocks.indexAt.getValue(handler.target)] = listOf(false)
        for (block in order) writeBlock(block)
        val body = FlowWriter(blocks, order, written, code).write()

        val params = ArrayList<Int>()
        var slot = if (method.isStatic) 0 else 1
        for (type in Descriptor(method.desc).args) {
            params += slot
            slot += if (isWide(type)) 2 else 1
        }
        val own = (0 until code.maxLocals).filter { it !in params && (method.isStatic || it != 0) }.map { "l$it" }
        val vars = own + List(slots) { "s$it" } + List(temps) { "t$it" }
        return buildString {
            append("(function(J){\"use strict\";")
            if (names.shared.isNotEmpty()) append("var ").append(names.shared.joinToString(",")).append(";")
            append("return function(").append(params.joinToString(",") { "l$it" }).append("){")
            if (!method.isStatic) append("var l0=this;")
            if (vars.isNotEmpty()) append("var ").append(vars.joinToString(",")).append(";")
            append(body).append("}})")
        }
    }

    // Every block that can run, each one after a block that leads to it.
    private fun visitOrder(): List<Int> {
        val seen = HashSet<Int>()
        val done = ArrayList<Int>()
        val guards = code.handlers.map { handler ->
            Triple(blocks.indexAt.getValue(handler.from), blocks.indexAt[handler.until] ?: blocks.list.size, blocks.indexAt.getValue(handler.target))
        }
        fun nextOf(block: Int) = blocks.list[block].ending.next.map(blocks.indexAt::getValue) +
            guards.filter { block >= it.first && block < it.second }.map { it.third }
        val work = ArrayDeque<Pair<Int, Iterator<Int>>>()
        seen += 0
        work.addLast(0 to nextOf(0).iterator())
        while (work.isNotEmpty()) {
            val (block, rest) = work.last()
            val next = if (rest.hasNext()) rest.next() else null
            when {
                next == null -> {
                    done += block
                    work.removeLast()
                }
                seen.add(next) -> work.addLast(next to nextOf(next).iterator())
            }
        }
        return done.reversed()
    }

    private fun writeBlock(index: Int) {
        val block = blocks.list[index]
        val stack = Stack(shapes.getValue(index))
        val writer = CodeWriter(file, path, names, stack)
        val input = Bytes(file.data, code.start + block.from)
        val end = code.start + block.until
        while (input.at < end) writer.step(input)
        val ask = if (block.ending == Ending.Leave) "" else stack.handOver(writer.asked, writer.ask)
        for (next in block.ending.next.map(blocks.indexAt::getValue)) if (next !in shapes) shapes[next] = stack.shape
        slots = maxOf(slots, stack.size, shapes.getValue(index).size)
        temps = maxOf(temps, stack.temps)
        written[index] = WrittenBlock(stack.text, ask)
        if (block.ending is Ending.Choice) return
        check(input.at == end) { "lost its place in ${file.name}.${method.key}" }
    }
}

// The classes a function names, each looked up once and kept beside the function.
internal class Names {
    val shared = ArrayList<String>()
    private val classes = HashMap<String, String>()

    fun type(name: String): String {
        val short = classes.getOrPut(name) { "c${classes.size}".also { shared += it } }
        return "($short||($short=J.c(${quoted(name)})))"
    }

    // A method that can only be this one: a static one, or one asked for by its class. It is looked up once.
    fun fixed(owner: String, key: String): String = once("s$owner.$key", "J.fixed(${quoted(owner)},${quoted(key)})")

    fun own(owner: String, key: String): String = once("p$owner.$key", "J.own(${quoted(owner)},${quoted(key)})")

    private fun once(what: String, js: String): String {
        val short = classes.getOrPut(what) { "m${classes.size}".also { shared += it } }
        return "($short||($short=$js))"
    }

    fun site(): String = "i${shared.size}".also { shared += it }
}
