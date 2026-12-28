package com.notakari.hashiri.jar

// A place in a class file, read from front to back.
internal class Bytes(val data: ByteArray, var at: Int = 0) {
    fun u1(): Int = data[at++].toInt() and 255
    fun s1(): Int = data[at++].toInt()
    fun u2(): Int = (u1() shl 8) or u1()
    fun s2(): Int = u2().toShort().toInt()
    fun s4(): Int = (u2() shl 16) or u2()
    fun s8(): Long = (s4().toLong() shl 32) or (s4().toLong() and 0xffffffffL)
}

// One entry of the table of names and values a class file starts with.
internal sealed interface Constant {
    data class Text(val value: String) : Constant
    data class IntValue(val value: Int) : Constant
    data class FloatValue(val value: Float) : Constant
    data class LongValue(val value: Long) : Constant
    data class DoubleValue(val value: Double) : Constant
    data class Pointer(val tag: Int, val first: Int, val second: Int) : Constant
}

// A field or method another class owns.
internal data class Member(val owner: String, val name: String, val desc: String, val ofInterface: Boolean = false)

internal class FieldInfo(val access: Int, val name: String, val desc: String, val constant: Constant?) {
    val isStatic: Boolean get() = access and 8 != 0
}

internal class Handler(val from: Int, val until: Int, val target: Int, val type: String?)

internal class MethodCode(val maxLocals: Int, val start: Int, val length: Int, val handlers: List<Handler>)

internal class MethodInfo(val access: Int, val name: String, val desc: String, val code: MethodCode?) {
    val isStatic: Boolean get() = access and 8 != 0
    val isPrivate: Boolean get() = access and 2 != 0
    val isFinal: Boolean get() = access and 16 != 0
    val key: String get() = name + desc
}

internal class Bootstrap(val handle: Int, val args: List<Int>)

// A compiled Java class with its fields, methods and code.
internal class ClassFile(val data: ByteArray) {
    val access: Int
    val name: String
    val superName: String?
    val interfaces: List<String>
    val fields: List<FieldInfo>
    val methods: List<MethodInfo>
    // The types a class was made for, such as the T of its parent.
    var signature: String? = null
        private set
    private val pool: Array<Constant?>
    private var bootstraps: List<Bootstrap> = emptyList()

    val isInterface: Boolean get() = access and 0x200 != 0
    val isFinal: Boolean get() = access and 16 != 0

    init {
        val input = Bytes(data)
        require(input.s4() == -0x35014542) { "this is not a class file" }
        input.at += 4
        pool = readPool(input)
        access = input.u2()
        name = className(input.u2())
        superName = input.u2().takeIf { it != 0 }?.let(::className)
        interfaces = List(input.u2()) { className(input.u2()) }
        fields = List(input.u2()) { readField(input) }
        methods = List(input.u2()) { readMethod(input) }
        attributes(input) { kind, _ ->
            if (kind == "BootstrapMethods") {
                bootstraps = List(input.u2()) { Bootstrap(input.u2(), List(input.u2()) { input.u2() }) }
            }
            if (kind == "Signature") signature = text(input.u2())
        }
    }

    fun constant(index: Int): Constant = pool[index] ?: error("empty constant $index in $name")

    fun text(index: Int): String = (constant(index) as Constant.Text).value

    fun className(index: Int): String = text((constant(index) as Constant.Pointer).first)

    fun member(index: Int): Member {
        val pointer = constant(index) as Constant.Pointer
        val (name, desc) = nameAndType(pointer.second)
        return Member(className(pointer.first), name, desc, pointer.tag == 11)
    }

    fun nameAndType(index: Int): Pair<String, String> {
        val pointer = constant(index) as Constant.Pointer
        return text(pointer.first) to text(pointer.second)
    }

    fun bootstrap(index: Int): Bootstrap = bootstraps[index]

    private fun readPool(input: Bytes): Array<Constant?> {
        val count = input.u2()
        val out = arrayOfNulls<Constant>(count)
        var i = 1
        while (i < count) {
            val tag = input.u1()
            out[i] = when (tag) {
                1 -> Constant.Text(readText(input))
                3 -> Constant.IntValue(input.s4())
                4 -> Constant.FloatValue(Float.fromBits(input.s4()))
                5 -> Constant.LongValue(input.s8())
                6 -> Constant.DoubleValue(Double.fromBits(input.s8()))
                7, 8, 16, 19, 20 -> Constant.Pointer(tag, input.u2(), 0)
                9, 10, 11, 12, 17, 18 -> Constant.Pointer(tag, input.u2(), input.u2())
                15 -> Constant.Pointer(tag, input.u1(), input.u2())
                else -> error("unknown constant $tag")
            }
            i += if (tag == 5 || tag == 6) 2 else 1
        }
        return out
    }

    // Java writes its text in a form close to UTF-8, with every half of a pair on its own.
    private fun readText(input: Bytes): String {
        val length = input.u2()
        val end = input.at + length
        return buildString(length) {
            while (input.at < end) {
                val a = input.u1()
                append(
                    when {
                        a < 0x80 -> a
                        a shr 5 == 6 -> ((a and 31) shl 6) or (input.u1() and 63)
                        else -> ((a and 15) shl 12) or ((input.u1() and 63) shl 6) or (input.u1() and 63)
                    }.toChar(),
                )
            }
        }
    }

    private inline fun attributes(input: Bytes, read: (kind: String, end: Int) -> Unit) {
        repeat(input.u2()) {
            val kind = text(input.u2())
            val length = input.s4()
            val end = input.at + length
            read(kind, end)
            input.at = end
        }
    }

    private fun readField(input: Bytes): FieldInfo {
        val access = input.u2()
        val name = text(input.u2())
        val desc = text(input.u2())
        var constant: Constant? = null
        attributes(input) { kind, _ -> if (kind == "ConstantValue") constant = constant(input.u2()) }
        return FieldInfo(access, name, desc, constant)
    }

    // Of all notes on a method only this one matters here, and it has no values, so it is known by its first name.
    private fun opensToPages(input: Bytes): Boolean = input.u2() > 0 && text(input.u2()) == "Landroid/webkit/JavascriptInterface;"

    private fun readMethod(input: Bytes): MethodInfo {
        var access = input.u2()
        val name = text(input.u2())
        val desc = text(input.u2())
        var code: MethodCode? = null
        attributes(input) { kind, _ ->
            if (kind == "Code") {
                input.at += 2
                val locals = input.u2()
                val length = input.s4()
                val start = input.at
                input.at += length
                val handlers = List(input.u2()) {
                    Handler(input.u2(), input.u2(), input.u2(), input.u2().takeIf { it != 0 }?.let(::className))
                }
                code = MethodCode(locals, start, length, handlers)
            }
            if (kind == "RuntimeVisibleAnnotations" && opensToPages(input)) access = access or OpenToPages
        }
        return MethodInfo(access, name, desc, code)
    }

    private companion object {
        // A mark of our own above the ones Java has: a web page may call this method.
        const val OpenToPages = 0x10000
    }
}
