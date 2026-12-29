package com.notakari.hashiri.jar

import com.fleeksoft.ksoup.Ksoup
import com.fleeksoft.ksoup.nodes.CDataNode
import com.fleeksoft.ksoup.nodes.Comment
import com.fleeksoft.ksoup.nodes.DataNode
import com.fleeksoft.ksoup.nodes.DocumentType
import com.fleeksoft.ksoup.nodes.Element
import com.fleeksoft.ksoup.nodes.FormElement
import com.fleeksoft.ksoup.nodes.Node
import com.fleeksoft.ksoup.nodes.TextNode

// The same library written for iPhone, a few small fixes behind the one that is packed for the extensions.
internal actual fun readPage(html: String, address: String, piece: Boolean): String {
    val page = if (piece) Ksoup.parseBodyFragment(html, address) else Ksoup.parse(html, address)
    val out = PageText(html.length)
    val seen = ArrayList<Element>()
    writeElement(page, out, seen)
    if (!out.whole) return ""
    val forms = seen.filterIsInstance<FormElement>()
    val fields = forms.associate { form ->
        seen.indexOfFirst { it === form } to form.elements().map { field -> seen.indexOfFirst { it === field } }.filter { it >= 0 }
    }
    return out.finish(page.baseUri(), page.quirksMode().name, fields)
}

private fun writeElement(element: Element, out: PageText, seen: MutableList<Element>) {
    seen.add(element)
    val tag = element.tag()
    val count = if (element.attributesSize() == 0 || seen.size == 1) 0 else element.attributesSize()
    out.element(PageText.TagName(tag.name(), tag.normalName(), tag.namespace(), tag.`is`(SeenSelfClosed)), count)
    if (count > 0) for (attribute in element.attributes()) out.attribute(attribute.key, attribute.value.takeIf { attribute.hasDeclaredValue() })
    val size = element.childNodeSize()
    out.children(size)
    for (at in 0 until size) writeNode(element.childNode(at), out, seen)
}

private fun writeNode(node: Node, out: PageText, seen: MutableList<Element>) {
    when (node) {
        is Element -> writeElement(node, out, seen)
        is CDataNode -> out.leaf(PageText.CharacterData, node.getWholeText())
        is TextNode -> out.leaf(PageText.Text, node.getWholeText())
        is DataNode -> out.leaf(PageText.Data, node.getWholeData())
        is Comment -> out.leaf(PageText.Comment, node.getData())
        is DocumentType -> out.leaf(PageText.Kind, node.name(), node.publicId(), node.systemId(), node.attr("pubSysKey"))
        else -> out.whole = false
    }
}

// The library keeps this number to itself.
private const val SeenSelfClosed = 1 shl 5
