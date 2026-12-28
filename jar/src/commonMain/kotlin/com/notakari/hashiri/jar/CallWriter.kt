package com.notakari.hashiri.jar

// Writes calls, and the small functions Java makes on the spot.
internal class CallWriter(private val file: ClassFile, private val path: ClassPath, private val names: Names, private val stack: Stack) {
    fun call(op: Int, member: Member) {
        val desc = Descriptor(member.desc)
        val args = stack.pop(desc.args.size)
        if (op == 184) {
            if (builtIn(member, args)) return
            return done(desc, "${names.fixed(member.owner, member.key)}(${list(args)})", args)
        }
        val target = stack.pop()
        val all = listOf(target) + args
        if (member.name == "<init>") return construct(member, target, args, all)
        if (member.owner == "java/lang/String" && member.key == "length()I") return stack.acting("${target.js}.length", all)
        val direct = if (op == 183) member.owner else path.privateOwner(member)
        val simple = path.accessor(member, direct)
        if (simple != null) {
            return if (args.isEmpty()) stack.acting("${target.js}[${quoted(simple)}]", all, isWide(desc.result))
            else stack.say("${target.js}[${quoted(simple)}]=${args[0].js}")
        }
        if (direct != null) {
            val rest = args.joinToString("") { "," + it.js }
            return done(desc, "${names.own(direct, member.key)}.call(${target.js}$rest)", all)
        }
        done(desc, "${target.js}[${key(member)}](${list(args)})", all)
    }

    private val Member.key: String get() = name + desc

    private fun key(member: Member): String = quoted(member.name + member.desc)

    private fun list(args: List<StackValue>): String = args.joinToString(",") { it.js }

    private fun done(desc: Descriptor, js: String, from: List<StackValue>) {
        if (desc.result == "V") stack.say(js) else stack.acting(js, from, isWide(desc.result))
    }

    private fun construct(member: Member, target: StackValue, args: List<StackValue>, all: List<StackValue>) {
        when {
            member.owner == "java/lang/Object" -> all.filter { !it.simple }.forEach { stack.say(it.js) }
            member.owner == "java/lang/String" -> {
                stack.say("${target.js}=J.text[${quoted(member.desc)}](${list(args)})")
                if (stack.size > 0) stack.peek().let { if (it.simple && it.js != target.js && it.js[0] in "st") stack.say("${it.js}=${target.js}") }
            }
            target.js == "l0" -> {
                val rest = args.joinToString("") { "," + it.js }
                if (path.doesNothing(member)) args.filter { it.acts }.forEach { stack.say(it.js) }
                else stack.say("${names.own(member.owner, member.key)}.call(l0$rest)")
            }
            // A copy of the object itself on its way to its parent, which has to be the constructor of exactly that class.
            member.owner == file.superName || member.owner == file.name -> {
                val rest = args.joinToString("") { "," + it.js }
                stack.say("${names.own(member.owner, member.key)}.call(${target.js}$rest)")
            }
            else -> stack.say("${target.js}[${key(member)}](${list(args)})")
        }
    }

    // Checks the Kotlin compiler adds everywhere, which would only cost time here.
    private fun builtIn(member: Member, args: List<StackValue>): Boolean {
        if (member.owner != "kotlin/jvm/internal/Intrinsics") return false
        when (member.key) {
            "checkNotNullParameter(Ljava/lang/Object;Ljava/lang/String;)V",
            "checkNotNullExpressionValue(Ljava/lang/Object;Ljava/lang/String;)V",
            -> args.filter { it.acts }.forEach { stack.say(it.js) }
            "areEqual(Ljava/lang/Object;Ljava/lang/Object;)Z" -> stack.acting("J.same(${list(args)})", args)
            else -> return false
        }
        return true
    }

    fun dynamic(index: Int) {
        val pointer = file.constant(index) as Constant.Pointer
        val (name, text) = file.nameAndType(pointer.second)
        val desc = Descriptor(text)
        val bootstrap = file.bootstrap(pointer.first)
        val handle = file.constant(bootstrap.handle) as Constant.Pointer
        val maker = file.member(handle.second)
        val args = stack.pop(desc.args.size)
        when (maker.owner) {
            "java/lang/invoke/StringConcatFactory" -> stack.acting(joined(bootstrap, desc, args), args)
            "java/lang/invoke/LambdaMetafactory" -> stack.acting(function(name, desc, bootstrap, args), args)
            else -> error("${maker.owner} is not supported")
        }
    }

    private fun joined(bootstrap: Bootstrap, desc: Descriptor, args: List<StackValue>): String {
        val recipe = file.text((file.constant(bootstrap.args[0]) as Constant.Pointer).first)
        val out = StringBuilder("(\"\"")
        val plain = StringBuilder()
        fun flush() {
            if (plain.isNotEmpty()) out.append('+').append(quoted(plain.toString()))
            plain.clear()
        }
        var arg = 0
        var constant = 1
        for (c in recipe) {
            when (c) {
                '\u0001' -> {
                    flush()
                    out.append('+').append(asText(desc.args[arg], args[arg].js))
                    arg++
                }
                '\u0002' -> plain.append(file.text((file.constant(bootstrap.args[constant++]) as Constant.Pointer).first))
                else -> plain.append(c)
            }
        }
        flush()
        return out.append(')').toString()
    }

    private fun asText(type: String, js: String): String = when (type) {
        "Z" -> "($js?\"true\":\"false\")"
        "C" -> "String.fromCharCode($js)"
        "F" -> "J.floatText($js)"
        "D" -> "J.doubleText($js)"
        "I", "S", "B", "J", "Ljava/lang/String;" -> js
        else -> "J.str($js)"
    }

    // An object with one method, which hands its values over to another method.
    private fun function(name: String, desc: Descriptor, bootstrap: Bootstrap, args: List<StackValue>): String {
        fun type(at: Int) = file.text((file.constant(bootstrap.args[at]) as Constant.Pointer).first)
        val asked = Descriptor(type(0))
        val exact = Descriptor(type(2))
        val handle = file.constant(bootstrap.args[1]) as Constant.Pointer
        val target = file.member(handle.second)
        val own = Descriptor(target.desc)
        val held = args.indices.map { "h$it" }
        val given = asked.args.indices.map { "a$it" }
        val wanted = if (handle.first == 6 || handle.first == 8) own.args else listOf("L${target.owner};") + own.args
        val values = held + given.mapIndexed { i, js -> converted(js, asked.args[i], exact.args[i], wanted[held.size + i]) }
        val rest = values.drop(1).joinToString(",")
        val key = quoted(target.name + target.desc)
        val direct = handle.first == 7 || path.privateOwner(target) != null
        val call = when {
            handle.first == 6 -> "${names.fixed(target.owner, target.key)}(${values.joinToString(",")})"
            handle.first == 8 -> "J.make(${names.type(target.owner)},$key,[${values.joinToString(",")}])"
            direct -> "${names.own(target.owner, target.key)}.call(${values.joinToString(",")})"
            else -> "${values[0]}[$key]($rest)"
        }
        val result = if (handle.first == 8) "L${target.owner};" else own.result
        val answer = when {
            asked.result == "V" -> call
            result == "V" -> "return $call,null"
            else -> "return " + converted(call, result, result, asked.result)
        }
        val site = names.site()
        val face = desc.result.substring(1, desc.result.length - 1)
        val kind = "($site||($site=J.face(${quoted(face)},${quoted(name + type(0))})))"
        return "(function(${held.joinToString(",")}){return $kind(function(${given.joinToString(",")}){$answer})})(${list(args)})"
    }

    // Numbers travel as objects when the other side does not know their type.
    private fun converted(js: String, from: String, exact: String, to: String): String {
        val loose = from[0] == 'L' || from[0] == '['
        val plain = to[0] != 'L' && to[0] != '['
        return when {
            loose && plain -> "J.unbox($js,\"${if (exact[0] == 'L') to else exact}\")"
            !loose && !plain -> "J.box($js,\"$from\")"
            !loose && to == "J" && from != "J" -> "BigInt($js)"
            else -> js
        }
    }
}
