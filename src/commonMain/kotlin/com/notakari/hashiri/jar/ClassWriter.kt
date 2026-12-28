package com.notakari.hashiri.jar

// Tells the machine what a class is made of. The code of a method follows when it is first called.
internal class ClassWriter(private val path: ClassPath) {
    fun classText(name: String): String? {
        val file = path.find(name) ?: return null
        return buildString {
            append("{n:").append(quoted(file.name)).append(",a:").append(file.access)
            file.superName?.let { append(",s:").append(quoted(it)) }
            append(",i:[").append(file.interfaces.joinToString(",", transform = ::quoted)).append(']')
            file.signature?.let { append(",g:").append(quoted(it)) }
            append(",m:[").append(file.methods.joinToString(",") { "[${quoted(it.key)},${it.access}]" })
            append("],f:[").append(file.fields.joinToString(",") { field(file, it) }).append("]}")
        }
    }

    fun methodText(name: String, key: String): String {
        val file = requireNotNull(path.find(name)) { "$name is not here" }
        val method = requireNotNull(file.methods.firstOrNull { it.key == key }) { "$name has no $key" }
        return MethodWriter(file, method, path).write()
    }

    private fun field(file: ClassFile, field: FieldInfo): String {
        val start = "[${quoted(path.fieldKey(file, field))},${field.access},${quoted(field.desc)}"
        val value = when (val constant = field.constant) {
            is Constant.IntValue -> constant.value.toString()
            is Constant.LongValue -> "${constant.value}n"
            is Constant.FloatValue -> decimal(constant.value.toDouble())
            is Constant.DoubleValue -> decimal(constant.value)
            is Constant.Pointer -> quoted(file.text(constant.first))
            else -> return "$start]"
        }
        return "$start,$value]"
    }
}
