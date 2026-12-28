package com.notakari.hashiri.jar

// Every class an extension can reach. The JARs of Hashiri come first, so an extension can not swap a part of them.
internal class ClassPath(private val jars: List<Lazy<FileReader>>) {
    private val classes = HashMap<String, ClassFile?>()

    fun find(name: String): ClassFile? = classes.getOrPut(name) {
        jars.firstNotNullOfOrNull { it.value.read("$name.class") }?.let(::ClassFile)
    }

    // A file that is no class, such as the words an extension carries.
    fun file(name: String): ByteArray? = jars.firstNotNullOfOrNull { it.value.read(name) }

    // The class that really holds a field, as code may name a child of it.
    fun fieldOwner(member: Member): Pair<ClassFile, FieldInfo>? {
        val start = find(member.owner) ?: return null
        start.fields.firstOrNull { it.name == member.name && it.desc == member.desc }?.let { return start to it }
        for (parent in start.interfaces + listOfNotNull(start.superName)) {
            fieldOwner(member.copy(owner = parent))?.let { return it }
        }
        return null
    }

    // The name a field has in JavaScript. A parent and a child may both have a field of the same name, so it carries its class.
    fun fieldKey(member: Member): String {
        val (owner, field) = fieldOwner(member) ?: return "${member.owner}.${member.name}"
        return fieldKey(owner, field)
    }

    fun fieldKey(owner: ClassFile, field: FieldInfo): String {
        val twins = owner.fields.count { it.name == field.name } > 1
        return if (twins) "${owner.name}.${field.name}:${field.desc}" else "${owner.name}.${field.name}"
    }

    // The class whose own private method a call means, or null when the call goes by the object.
    fun privateOwner(member: Member): String? {
        var at = find(member.owner)
        while (at != null) {
            val method = at.methods.firstOrNull { it.name == member.name && it.desc == member.desc }
            if (method != null) return if (method.isPrivate) at.name else null
            at = at.superName?.let(::find)
        }
        return null
    }

    // The field a method only hands out or fills, when no child of its class can have another method in its place.
    fun accessor(member: Member, direct: String?): String? {
        val (owner, method) = methodOwner(direct ?: member.owner, member) ?: return null
        val code = method.code ?: return null
        val sure = direct != null || method.isFinal || owner.isFinal
        if (!sure || method.isStatic || code.handlers.isNotEmpty()) return null
        val body = Bytes(owner.data, code.start)
        val reads = code.length == 5
        val fills = code.length == 6 || code.length == 7 && isWide(Descriptor(member.desc).args.firstOrNull() ?: "I")
        if (!reads && !fills || body.u1() != LoadThis) return null
        if (fills && body.u1() !in FirstValues) return null
        if (body.u1() != if (reads) GetField else PutField) return null
        val field = owner.member(body.u2())
        return if (body.u1() in if (reads) 172..176 else 177..177) fieldKey(field) else null
    }

    private fun methodOwner(from: String, member: Member): Pair<ClassFile, MethodInfo>? {
        var at = find(from)
        while (at != null) {
            at.methods.firstOrNull { it.name == member.name && it.desc == member.desc }?.let { return at to it }
            at = at.superName?.let(::find)
        }
        return null
    }

    // A constructor that only calls the one of its parent, all the way up.
    fun doesNothing(member: Member): Boolean {
        if (member.owner == "java/lang/Object") return true
        val file = find(member.owner) ?: return false
        val code = file.methods.firstOrNull { it.name == member.name && it.desc == member.desc }?.code ?: return false
        if (code.length != 5) return false
        val body = Bytes(file.data, code.start)
        if (body.u1() != LoadThis || body.u1() != CallSpecial) return false
        val next = file.member(body.u2())
        return next.name == "<init>" && next.owner == file.superName && doesNothing(next)
    }

    private companion object {
        const val LoadThis = 0x2a
        const val GetField = 0xb4
        const val PutField = 0xb5
        const val CallSpecial = 0xb7
        val FirstValues = setOf(0x1b, 0x1f, 0x23, 0x27, 0x2b)
    }
}
