package com.notakari.hashiri.jar

// Writes the JavaScript of a block, one Java instruction at a time.
internal class CodeWriter(private val file: ClassFile, private val path: ClassPath, private val names: Names, private val stack: Stack) {
    private val calls = CallWriter(file, path, names, stack)

    // What the jump at the end of the block has to know.
    var ask = ""
        private set
    var asked: StackValue? = null
        private set

    fun step(input: Bytes) {
        when (val op = input.u1()) {
            0 -> Unit
            1 -> constant("null")
            in 2..8 -> constant(number(op - 3))
            9, 10 -> constant("${op - 9}n", true)
            in 11..13 -> constant("${op - 11}")
            14, 15 -> constant("${op - 14}", true)
            16 -> constant(number(input.s1()))
            17 -> constant(number(input.s2()))
            18 -> load(file.constant(input.u1()))
            19, 20 -> load(file.constant(input.u2()))
            in 21..25 -> local(input.u1(), op == 22 || op == 24)
            in 26..45 -> local((op - 26) % 4, (op - 26) / 4 == 1 || (op - 26) / 4 == 3)
            in 46..53 -> arrayLoad(op)
            in 54..58 -> store(input.u1())
            in 59..78 -> store((op - 59) % 4)
            in 79..86 -> arrayStore()
            in 87..95 -> shuffle(op)
            in 96..131 -> arithmetic(op)
            132 -> grow(input.u1(), input.s1())
            in 133..147 -> convert(op)
            in 148..152 -> compare(op)
            in 153..158 -> {
                input.at += 2
                val value = stack.pop()
                asked = value
                ask = value.compared?.jump(op) ?: againstZero(op, value)
            }
            in 159..166 -> {
                input.at += 2
                val (a, b) = stack.pop(2)
                asked = StackValue("", acts = a.acts || b.acts, reads = a.reads + b.reads)
                ask = a.js + listOf("===", "!==", "<", ">=", ">", "<=", "===", "!==")[op - 159] + b.js
            }
            167 -> input.at += 2
            200 -> input.at += 4
            170, 171 -> {
                asked = stack.pop()
                ask = asked!!.js
                input.at = Int.MAX_VALUE
            }
            in 172..176 -> stack.pop().let { stack.say("return ${it.js}") }
            177 -> stack.say("return")
            in 178..181 -> field(op, file.member(input.u2()))
            in 182..184 -> calls.call(op, file.member(input.u2()))
            185 -> {
                calls.call(op, file.member(input.u2()))
                input.at += 2
            }
            186 -> {
                calls.dynamic(input.u2())
                input.at += 2
            }
            187 -> {
                val name = file.className(input.u2())
                // Text can not be made first and filled later in JavaScript, so its variable waits for the constructor.
                if (name == "java/lang/String") stack.push(StackValue(stack.newName(), simple = true))
                else stack.acting("new (${names.type(name)}.N)()", emptyList())
            }
            188 -> {
                val size = stack.pop()
                stack.acting("new ${primitiveArray(input.u1())}(${size.js})", listOf(size))
            }
            189 -> {
                val name = file.className(input.u2())
                val size = stack.pop()
                stack.acting("J.array(${quoted(if (name.startsWith("[")) "[$name" else "[L$name;")},${size.js})", listOf(size))
            }
            190 -> stack.pop().let { stack.acting("${it.js}.length", listOf(it)) }
            191 -> stack.pop().let { stack.say("throw J.nn(${it.js})") }
            192 -> input.at += 2
            193 -> {
                val name = file.className(input.u2())
                val value = stack.pop()
                val truth = "J.is(${value.js},${quoted(name)})"
                stack.pure("($truth?1:0)", listOf(value), truth = truth)
            }
            194, 195 -> stack.pop().let { if (!it.simple) stack.say(it.js) }
            196 -> wide(input)
            197 -> {
                val name = file.className(input.u2())
                val sizes = stack.pop(input.u1())
                stack.acting("J.grid(${quoted(name)},[${sizes.joinToString(",") { it.js }}])", sizes)
            }
            198, 199 -> {
                input.at += 2
                asked = stack.pop()
                ask = asked!!.js + if (op == 198) "==null" else "!=null"
            }
            else -> error("unknown instruction $op in ${file.name}")
        }
    }

    private fun number(value: Int): String = if (value < 0) "($value)" else "$value"

    private fun constant(js: String, wide: Boolean = false) = stack.push(StackValue(js, wide, simple = true))

    private fun load(value: Constant) = when (value) {
        is Constant.IntValue -> constant(number(value.value))
        is Constant.FloatValue -> constant(decimal(value.value.toDouble()))
        is Constant.LongValue -> constant(if (value.value < 0) "(${value.value}n)" else "${value.value}n", true)
        is Constant.DoubleValue -> constant(decimal(value.value), true)
        is Constant.Pointer -> when (value.tag) {
            8 -> constant(quoted(file.text(value.first)))
            7 -> stack.acting("J.type(${quoted(file.text(value.first))})", emptyList())
            else -> error("constant ${value.tag} is not supported in ${file.name}")
        }
        is Constant.Text -> error("loose text in ${file.name}")
    }

    private fun local(at: Int, wide: Boolean) = stack.push(StackValue("l$at", wide, reads = setOf(at), simple = true))

    private fun store(at: Int) {
        val value = stack.pop()
        stack.beforeStore(at)
        stack.say("l$at=${value.js}")
    }

    private fun grow(at: Int, by: Int) {
        stack.beforeStore(at)
        stack.say("l$at=l$at+${number(by)}|0")
    }

    private fun wide(input: Bytes) {
        val op = input.u1()
        val at = input.u2()
        when (op) {
            132 -> grow(at, input.s2())
            in 21..25 -> local(at, op == 22 || op == 24)
            in 54..58 -> store(at)
            else -> error("unknown wide instruction $op")
        }
    }

    private fun arrayLoad(op: Int) {
        // An array of objects is filled with null, so nothing at all means the place is outside of it.
        if (op == 50) stack.settleTop(2)
        val (array, at) = stack.pop(2)
        val plain = "${array.js}[${at.js}]"
        stack.acting(if (op == 50) "($plain??J.at(${array.js},${at.js}))" else plain, listOf(array, at), wide = op == 47 || op == 49)
    }

    private fun arrayStore() {
        val (array, at, value) = stack.pop(3)
        stack.say("${array.js}[${at.js}]=${value.js}")
    }

    private fun shuffle(op: Int) {
        // How many entries on top take part, counting a long or a double as two.
        fun entries(slots: Int, below: Int = 0): Int {
            var left = slots
            var count = 0
            while (left > 0) left -= if (stack.peek(below + count++).wide) 2 else 1
            return count
        }
        when (op) {
            87, 88 -> repeat(entries(op - 86)) {
                val value = stack.pop()
                if (value.acts) stack.say(value.js)
            }
            95 -> {
                stack.settleTop(2)
                val (a, b) = stack.pop(2)
                stack.pushAll(listOf(b, a))
            }
            else -> {
                val top = entries(if (op >= 92) 2 else 1)
                val below = when (op) {
                    89, 92 -> 0
                    90, 93 -> entries(1, top)
                    else -> entries(2, top)
                }
                stack.settleTop(top + below)
                val upper = stack.pop(top)
                val lower = stack.pop(below)
                stack.pushAll(upper + lower + upper)
            }
        }
    }

    private fun againstZero(op: Int, value: StackValue): String = when (op) {
        153 -> "!${value.truth ?: "(${value.js})"}"
        154 -> value.truth ?: value.js
        else -> "${value.js}${listOf("<", ">=", ">", "<=")[op - 155]}0"
    }

    private fun arithmetic(op: Int) {
        val kind = (op - 96) % 4
        val group = (op - 96) / 4
        if (op >= 120) return bits(op)
        val wide = kind == 1 || kind == 3
        if (group == 5) {
            val value = stack.pop()
            val js = when (kind) {
                0 -> "(-${value.js}|0)"
                1 -> "BigInt.asIntN(64,-${value.js})"
                else -> "(-${value.js})"
            }
            return stack.pure(js, listOf(value), wide)
        }
        val both = stack.pop(2)
        val (a, b) = both.map { it.js }
        val sign = "+-*/%"[group]
        val js = when (kind) {
            0 -> when (group) {
                2 -> "Math.imul($a,$b)"
                3 -> "J.div($a,$b)"
                4 -> "J.rem($a,$b)"
                else -> "($a$sign$b|0)"
            }
            1 -> "BigInt.asIntN(64,$a$sign$b)"
            2 -> "Math.fround($a$sign$b)"
            else -> "($a$sign$b)"
        }
        // Dividing whole numbers by zero is an error in Java, so its place among other steps counts.
        if (kind < 2 && group >= 3) stack.acting(js, both, wide) else stack.pure(js, both, wide)
    }

    private fun bits(op: Int) {
        val both = stack.pop(2)
        val (a, b) = both.map { it.js }
        val wide = op % 2 == 1
        val js = when (op) {
            120 -> "($a<<$b)"
            121 -> "BigInt.asIntN(64,$a<<BigInt($b&63))"
            122 -> "($a>>$b)"
            123 -> "($a>>BigInt($b&63))"
            124 -> "($a>>>$b|0)"
            125 -> "BigInt.asIntN(64,BigInt.asUintN(64,$a)>>BigInt($b&63))"
            126, 127 -> "($a&$b)"
            128, 129 -> "($a|$b)"
            else -> "($a^$b)"
        }
        stack.pure(js, both, wide)
    }

    private fun convert(op: Int) {
        val value = stack.pop()
        val v = value.js
        val js = when (op) {
            133 -> if (value.simple && v.last().isDigit() && v.toIntOrNull() != null) "${v}n" else "BigInt($v)"
            134, 144 -> "Math.fround($v)"
            135, 141 -> v
            136 -> "Number(BigInt.asIntN(32,$v))"
            137 -> "Math.fround(Number($v))"
            138 -> "Number($v)"
            139, 142 -> "J.whole($v)"
            140, 143 -> "J.long($v)"
            145 -> "($v<<24>>24)"
            146 -> "($v&65535)"
            else -> "($v<<16>>16)"
        }
        stack.pure(js, listOf(value), wide = op in setOf(133, 135, 138, 140, 141, 143))
    }

    private fun compare(op: Int) {
        val both = stack.pop(2)
        val (a, b) = both.map { it.js }
        val kind = when (op) {
            148 -> Compared.Kind.Whole
            149, 151 -> Compared.Kind.LessWhenOdd
            else -> Compared.Kind.MoreWhenOdd
        }
        val odd = if (kind == Compared.Kind.LessWhenOdd) -1 else 1
        stack.pure("J.order($a,$b,$odd)", both, compared = Compared(a, b, kind))
    }

    private fun primitiveArray(kind: Int): String = when (kind) {
        4 -> "J.Bools"
        5 -> "Uint16Array"
        6 -> "Float32Array"
        7 -> "Float64Array"
        8 -> "Int8Array"
        9 -> "Int16Array"
        10 -> "Int32Array"
        else -> "BigInt64Array"
    }

    private fun field(op: Int, member: Member) {
        val key = quoted(path.fieldKey(member))
        val wide = isWide(member.desc)
        val owner = path.fieldOwner(member)?.first?.name ?: member.owner
        when (op) {
            178 -> stack.acting("${names.type(owner)}.s[$key]", emptyList(), wide)
            179 -> stack.pop().let { stack.say("${names.type(owner)}.s[$key]=${it.js}") }
            180 -> stack.pop().let { stack.acting("${it.js}[$key]", listOf(it), wide) }
            else -> stack.pop(2).let { (target, value) -> stack.say("${target.js}[$key]=${value.js}") }
        }
    }
}
