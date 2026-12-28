package com.notakari.hashiri.jar

// A block turned into JavaScript, with what its ending has to ask.
internal class WrittenBlock(val body: String, val ask: String)

// Puts the blocks of a method back together as loops and conditions, or as one big switch when they do not fit.
internal class FlowWriter(private val blocks: Blocks, private val order: List<Int>, private val written: Map<Int, WrittenBlock>, private val code: MethodCode) {
    private val rank = IntArray(blocks.list.size) { -1 }.also { rank -> order.forEachIndexed { i, block -> rank[block] = i } }

    fun write(): String {
        if (order.size == 1 && code.handlers.isEmpty()) return written.getValue(order[0]).body
        if (code.handlers.isEmpty()) structured()?.let { return it }
        return switched()
    }

    private fun nextOf(block: Int): List<Int> = blocks.list[block].ending.next.map(blocks.indexAt::getValue).distinct()

    private class TooDeep : Exception()

    // Follows the tree of which block always comes before which, as described by Norman Ramsey in "Beyond Relooper".
    private fun structured(): String? {
        val before = HashMap<Int, MutableList<Int>>()
        for (block in order) for (next in nextOf(block)) before.getOrPut(next) { ArrayList() } += block
        val parent = parents(before)
        val loops = HashSet<Int>()
        for (block in order) {
            for (next in nextOf(block)) {
                if (rank[next] > rank[block]) continue
                var up = block
                while (rank[up] > rank[next]) up = parent.getValue(up)
                if (up != next) return null
                loops += next
            }
        }
        val meets = order.filter { block -> before[block].orEmpty().count { rank[it] < rank[block] } > 1 }.toSet()
        val children = order.drop(1).groupBy { parent.getValue(it) }
        val out = StringBuilder()
        try {
            tree(order[0], loops, meets, children, out, 0)
        } catch (_: TooDeep) {
            return null
        }
        return out.toString()
    }

    private fun parents(before: Map<Int, List<Int>>): Map<Int, Int> {
        val parent = HashMap<Int, Int>()
        parent[order[0]] = order[0]
        var changed = true
        while (changed) {
            changed = false
            for (block in order.drop(1)) {
                var found = -1
                for (other in before.getValue(block)) {
                    if (other !in parent) continue
                    found = if (found == -1) other else common(found, other, parent)
                }
                if (parent[block] != found) {
                    parent[block] = found
                    changed = true
                }
            }
        }
        return parent
    }

    private fun common(first: Int, second: Int, parent: Map<Int, Int>): Int {
        var a = first
        var b = second
        while (a != b) {
            while (rank[a] > rank[b]) a = parent.getValue(a)
            while (rank[b] > rank[a]) b = parent.getValue(b)
        }
        return a
    }

    private fun tree(block: Int, loops: Set<Int>, meets: Set<Int>, children: Map<Int, List<Int>>, out: StringBuilder, depth: Int) {
        if (depth > DeepestNest) throw TooDeep()
        val inside = children[block].orEmpty().filter { it in meets }.sortedByDescending { rank[it] }
        val loop = block in loops
        if (loop) out.append("L").append(block).append(":for(;;){")
        inside.forEach { out.append("B").append(it).append(":{") }
        val own = written.getValue(block)
        out.append(own.body)
        val deeper = depth + inside.size + 1
        fun go(to: Int) {
            val next = blocks.indexAt.getValue(to)
            when {
                rank[next] <= rank[block] -> out.append("continue L").append(next).append(";")
                next in meets -> out.append("break B").append(next).append(";")
                else -> tree(next, loops, meets, children, out, deeper)
            }
        }
        when (val ending = blocks.list[block].ending) {
            is Ending.Go -> go(ending.to)
            is Ending.Branch -> {
                out.append("if(").append(own.ask).append("){")
                go(ending.yes)
                out.append("}")
                go(ending.no)
            }
            is Ending.Choice -> {
                out.append("switch(").append(own.ask).append("){")
                for ((to, cases) in ending.cases.groupBy({ it.second }, { it.first })) {
                    if (to == ending.other) continue
                    cases.forEach { out.append("case ").append(it).append(":") }
                    out.append("{")
                    go(to)
                    out.append("}")
                }
                out.append("default:{")
                go(ending.other)
                out.append("}}")
            }
            Ending.Leave -> Unit
        }
        for (child in inside.reversed()) {
            out.append("}")
            tree(child, loops, meets, children, out, depth + 1)
        }
        if (loop) out.append("}")
    }

    // One loop around a switch, where every block names the one that runs next.
    private fun switched(): String {
        val guarded = code.handlers.isNotEmpty()
        val out = StringBuilder("var p=").append(order[0]).append(";L:for(;;){")
        if (guarded) out.append("try{")
        out.append("switch(p){")
        for (block in order.sorted()) {
            val own = written.getValue(block)
            out.append("case ").append(block).append(":").append(if (guarded) "p=$block;" else "").append(own.body)
            fun go(to: Int): String = "{p=${blocks.indexAt.getValue(to)};continue L;}"
            when (val ending = blocks.list[block].ending) {
                is Ending.Go -> if (blocks.indexAt.getValue(ending.to) != nextWritten(block)) out.append(go(ending.to))
                is Ending.Branch -> {
                    out.append("if(").append(own.ask).append(")").append(go(ending.yes))
                    if (blocks.indexAt.getValue(ending.no) != nextWritten(block)) out.append(go(ending.no))
                }
                is Ending.Choice -> {
                    out.append("switch(").append(own.ask).append("){")
                    for ((to, cases) in ending.cases.groupBy({ it.second }, { it.first })) {
                        cases.forEach { out.append("case ").append(it).append(":") }
                        out.append(go(to))
                    }
                    out.append("default:").append(go(ending.other)).append("}")
                }
                Ending.Leave -> Unit
            }
            out.append("\n")
        }
        out.append("}")
        if (guarded) out.append(catches())
        return out.append("}").toString()
    }

    private val sorted = order.sorted()

    private fun nextWritten(block: Int): Int? = sorted.getOrNull(sorted.binarySearch(block) + 1)

    private fun catches(): String {
        val out = StringBuilder("}catch(e){e=J.caught(e);")
        for (handler in code.handlers) {
            val target = blocks.indexAt.getValue(handler.target)
            if (rank[target] < 0) continue
            val from = blocks.indexAt.getValue(handler.from)
            val until = blocks.indexAt[handler.until] ?: blocks.list.size
            val kind = handler.type?.let { "&&J.is(e,${quoted(it)})" }.orEmpty()
            out.append("if(p>=").append(from).append("&&p<").append(until).append(kind).append("){s0=e;p=").append(target).append(";continue L;}")
        }
        return out.append("throw e;}").toString()
    }

    private companion object {
        const val DeepestNest = 90
    }
}
