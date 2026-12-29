package com.notakari.hashiri.jar

import java.util.IdentityHashMap
import org.jsoup.Jsoup
import org.jsoup.nodes.CDataNode
import org.jsoup.nodes.Comment
import org.jsoup.nodes.DataNode
import org.jsoup.nodes.DocumentType
import org.jsoup.nodes.Element
import org.jsoup.nodes.FormElement
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode

// The same version of the library that is packed for the extensions, so the page comes out exactly the same.
internal actual fun readPage(html: String, address: String, piece: Boolean): String {
    val page = if (piece) Jsoup.parseBodyFragment(html, address) else Jsoup.parse(html, address)
    val out = PageText(html.length)
    val seen = ArrayList<Element>()
    writeElement(page, out, seen)
    if (!out.whole) return ""
    val forms = seen.filterIsInstance<FormElement>()
    val places = IdentityHashMap<Element, Int>()
    if (forms.isNotEmpty()) seen.forEachIndexed { at, element -> places[element] = at }
    val fields = forms.associate { form -> places.getValue(form) to form.elements().mapNotNull(places::get) }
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
        is CDataNode -> out.leaf(PageText.CharacterData, node.wholeText)
        is TextNode -> out.leaf(PageText.Text, node.wholeText)
        is DataNode -> out.leaf(PageText.Data, node.wholeData)
        is Comment -> out.leaf(PageText.Comment, node.data)
        is DocumentType -> out.leaf(PageText.Kind, node.name(), node.publicId(), node.systemId(), node.attr("pubSysKey"))
        else -> out.whole = false
    }
}

// The library keeps this number to itself.
private const val SeenSelfClosed = 1 shl 5
