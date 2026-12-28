@file:Suppress("PackageDirectoryMismatch")

package android.text

import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode

public interface Spanned : CharSequence {
    public fun getSpanStart(what: Any): Int = -1

    public fun getSpanEnd(what: Any): Int = -1
}

public interface Spannable : Spanned {
    public fun setSpan(what: Any, from: Int, to: Int, flags: Int)

    public fun removeSpan(what: Any)
}

// Text that would have styles in it. Only the words are kept.
public open class SpannableString(from: CharSequence) : Spannable {
    private val text = from.toString()

    override val length: Int get() = text.length

    override fun get(index: Int): Char = text[index]

    override fun subSequence(startIndex: Int, endIndex: Int): CharSequence = SpannableString(text.substring(startIndex, endIndex))

    override fun setSpan(what: Any, from: Int, to: Int, flags: Int) {}

    override fun removeSpan(what: Any) {}

    override fun toString(): String = text
}

public interface Editable : Spannable {
    public fun append(text: CharSequence): Editable

    public fun replace(from: Int, to: Int, text: CharSequence): Editable

    public fun insert(at: Int, text: CharSequence): Editable

    public fun delete(from: Int, to: Int): Editable

    public fun clear()

    public class Plain internal constructor() : Editable {
        private val text = StringBuilder()

        internal fun put(new: String) {
            text.setLength(0)
            text.append(new)
        }

        override val length: Int get() = text.length

        override fun get(index: Int): Char = text[index]

        override fun subSequence(startIndex: Int, endIndex: Int): CharSequence = text.substring(startIndex, endIndex)

        override fun append(text: CharSequence): Editable = apply { this.text.append(text.toString()) }

        override fun replace(from: Int, to: Int, text: CharSequence): Editable = apply { this.text.replace(from, to, text.toString()) }

        override fun insert(at: Int, text: CharSequence): Editable = apply { this.text.insert(at, text.toString()) }

        override fun delete(from: Int, to: Int): Editable = apply { text.delete(from, to) }

        override fun clear(): Unit = text.setLength(0)

        override fun setSpan(what: Any, from: Int, to: Int, flags: Int) {}

        override fun removeSpan(what: Any) {}

        override fun toString(): String = text.toString()
    }
}

public interface TextWatcher {
    public fun beforeTextChanged(text: CharSequence, start: Int, count: Int, after: Int)

    public fun onTextChanged(text: CharSequence, start: Int, before: Int, count: Int)

    public fun afterTextChanged(text: Editable)
}

public interface InputType {
    public companion object {
        public const val TYPE_CLASS_TEXT: Int = 1
    }
}

public object TextUtils {
    @JvmStatic
    public fun isEmpty(text: CharSequence?): Boolean = text.isNullOrEmpty()

    @JvmStatic
    public fun join(between: CharSequence, parts: Iterable<*>): String = parts.joinToString(between)

    @JvmStatic
    public fun htmlEncode(text: String): String =
        text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("'", "&#39;").replace("\"", "&quot;")
}

public object Html {
    private val Apart = setOf("p", "h1", "h2", "h3", "h4", "h5", "h6", "blockquote", "ul", "ol")

    @JvmStatic
    public fun fromHtml(text: String): Spanned = fromHtml(text, 0)

    @JvmStatic
    public fun fromHtml(text: String, flags: Int): Spanned = SpannableString(StringBuilder().also { write(Jsoup.parse(text).body(), it) })

    private fun write(node: Node, out: StringBuilder) {
        if (node is TextNode) {
            // A run of white space counts as one space, and none at the start of a line.
            for (letter in node.getWholeText()) {
                if (letter != ' ' && letter != '\n' && letter != '\t' && letter != '\r') out.append(letter) else if (out.isNotEmpty() && out.last() != ' ' && out.last() != '\n') out.append(' ')
            }
            return
        }
        if (node !is Element) return
        val name = node.normalName()
        if (name == "br") {
            out.append('\n')
            return
        }
        val lines = if (name in Apart) 2 else if (name == "div" || name == "li") 1 else 0
        gap(out, lines)
        if (name == "img") out.append('\uFFFC')
        node.childNodes().forEach { write(it, out) }
        gap(out, lines)
    }

    private fun gap(out: StringBuilder, lines: Int) {
        if (out.isEmpty()) return
        val there = out.length - out.trimEnd('\n').length
        repeat(lines - there) { out.append('\n') }
    }

    @JvmStatic
    public fun escapeHtml(text: CharSequence): String = buildString {
        for (letter in text) {
            when {
                letter == '<' -> append("&lt;")
                letter == '>' -> append("&gt;")
                letter == '&' -> append("&amp;")
                letter.code > 126 || letter < ' ' -> append("&#").append(letter.code).append(';')
                else -> append(letter)
            }
        }
    }
}
