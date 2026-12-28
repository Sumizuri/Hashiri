package com.notakari.hashiri.jar

// How a stretch of code ends.
internal sealed interface Ending {
    val next: List<Int>

    data class Go(val to: Int) : Ending {
        override val next: List<Int> get() = listOf(to)
    }

    data class Branch(val yes: Int, val no: Int) : Ending {
        override val next: List<Int> get() = listOf(yes, no)
    }

    data class Choice(val cases: List<Pair<Int, Int>>, val other: Int) : Ending {
        override val next: List<Int> get() = cases.map { it.second } + other
    }

    data object Leave : Ending {
        override val next: List<Int> get() = emptyList()
    }
}

// A stretch of code that always runs from its start to its end.
internal class Block(val from: Int, val until: Int, val ending: Ending)

// Cuts the code of a method where it jumps or is jumped to.
internal class Blocks(file: ClassFile, code: MethodCode) {
    val list: List<Block>
    val indexAt: Map<Int, Int>

    init {
        val input = Bytes(file.data)
        val cuts = sortedInts()
        cuts += 0
        val endings = HashMap<Int, Pair<Int, Ending>>()
        input.at = code.start
        while (input.at < code.start + code.length) {
            val at = input.at - code.start
            val ending = readEnding(input, code.start, at)
            val after = input.at - code.start
            if (ending != null) {
                endings[after] = at to ending
                cuts += ending.next
                cuts += after
            }
        }
        for (handler in code.handlers) cuts += listOf(handler.from, handler.until, handler.target)
        val places = cuts.filter { it < code.length }.distinct().sorted()
        indexAt = places.withIndex().associate { it.value to it.index }
        list = places.mapIndexed { i, from ->
            val until = places.getOrElse(i + 1) { code.length }
            Block(from, until, endings[until]?.second ?: Ending.Go(until))
        }
    }

    private fun sortedInts() = ArrayList<Int>()

    companion object {
        // Steps over one instruction and tells where it leads, or null when it just goes on.
        fun readEnding(input: Bytes, start: Int, at: Int): Ending? {
            val op = input.u1()
            when (op) {
                in 153..166, 198, 199 -> {
                    val to = at + input.s2()
                    return Ending.Branch(to, input.at - start)
                }
                167 -> return Ending.Go(at + input.s2())
                200 -> return Ending.Go(at + input.s4())
                in 172..177, 191 -> return Ending.Leave
                170 -> {
                    align(input, start)
                    val other = at + input.s4()
                    val low = input.s4()
                    val high = input.s4()
                    return Ending.Choice(List(high - low + 1) { low + it to at + input.s4() }, other)
                }
                171 -> {
                    align(input, start)
                    val other = at + input.s4()
                    return Ending.Choice(List(input.s4()) { input.s4() to at + input.s4() }, other)
                }
                168, 169, 201 -> error("old style jumps are not supported")
                196 -> {
                    val long = input.u1()
                    input.at += if (long == 132) 4 else 2
                }
                else -> input.at += operandBytes(op)
            }
            return null
        }

        private fun align(input: Bytes, start: Int) {
            while ((input.at - start) % 4 != 0) input.at++
        }

        private fun operandBytes(op: Int): Int = when (op) {
            16, 18, in 21..25, in 54..58, 188 -> 1
            17, 19, 20, 132, in 178..184, 187, 189, 192, 193 -> 2
            197 -> 3
            185, 186 -> 4
            else -> 0
        }
    }
}
