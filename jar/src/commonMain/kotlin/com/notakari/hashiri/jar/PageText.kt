package com.notakari.hashiri.jar

// Reads a page with a parser of the system instead of a translated one, which is many times faster. Empty when the page has a piece that can not be handed over.
// A piece is what stands inside the body of a page.
internal expect fun readPage(html: String, address: String, piece: Boolean): String

// Writes a page that was read as one run of values, so it crosses to JavaScript in a single trip.
// Names that come back again and again are written once and pointed at by their place.
internal class PageText(size: Int) {
    private val nodes = StringBuilder(size + size / 4 + 64)
    private val names = LinkedHashMap<String, Int>()
    private val tags = LinkedHashMap<TagName, Int>()

    // Whether every piece of the page could be written down.
    var whole: Boolean = true

    data class TagName(val name: String, val normal: String, val space: String, val closed: Boolean)

    fun element(tag: TagName, attributes: Int) {
        next().append(tags.getOrPut(tag) { tags.size }).append(',').append(attributes)
    }

    // A name without a value is not the same as one with an empty value.
    fun attribute(name: String, value: String?) {
        nodes.append(',').append(names.getOrPut(name) { names.size }).append(',')
        if (value == null) nodes.append("null") else quote(value)
    }

    fun children(count: Int) {
        nodes.append(',').append(count)
    }

    fun leaf(kind: Int, vararg texts: String) {
        next().append(kind)
        for (text in texts) {
            nodes.append(',')
            quote(text)
        }
    }

    // The fields a form was tied to while the page was read, by the number of their element.
    fun finish(base: String, quirks: String, forms: Map<Int, List<Int>>): String {
        val body = nodes.toString()
        nodes.clear()
        nodes.append("{\"base\":")
        quote(base)
        nodes.append(",\"quirks\":\"").append(quirks).append("\",\"names\":[")
        names.keys.forEachIndexed { at, name ->
            if (at > 0) nodes.append(',')
            quote(name)
        }
        nodes.append("],\"tags\":[")
        tags.keys.forEachIndexed { at, tag ->
            if (at > 0) nodes.append(',')
            for (part in listOf(tag.name, tag.normal, tag.space)) {
                quote(part)
                nodes.append(',')
            }
            nodes.append(if (tag.closed) 1 else 0)
        }
        nodes.append("],\"forms\":[")
        nodes.append(forms.entries.joinToString(",") { "[${it.key},[${it.value.joinToString(",")}]]" })
        return nodes.append("],\"nodes\":[").append(body).append("]}").toString()
    }

    private fun next(): StringBuilder {
        if (nodes.isNotEmpty()) nodes.append(',')
        return nodes
    }

    private fun quote(text: String) {
        nodes.append('"')
        var from = 0
        for (at in text.indices) {
            val c = text[at]
            if (c >= ' ' && c != '"' && c != '\\' && !c.isSurrogate()) continue
            nodes.append(text, from, at)
            from = at + 1
            when (c) {
                '"' -> nodes.append("\\\"")
                '\\' -> nodes.append("\\\\")
                '\n' -> nodes.append("\\n")
                else -> nodes.append("\\u").append(c.code.toString(16).padStart(4, '0'))
            }
        }
        nodes.append(text, from, text.length).append('"')
    }

    companion object {
        const val Text = -1
        const val Data = -2
        const val Comment = -3
        const val Kind = -4
        const val CharacterData = -5
    }
}
