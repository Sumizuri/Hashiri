@file:Suppress("PackageDirectoryMismatch")

package android.net

import java.net.URLDecoder
import java.net.URLEncoder

// An address, taken apart only when asked.
public class Uri private constructor(private val text: String) {
    private val parts = Regex("^(?:([^:/?#]+):)?(?://([^/?#]*))?([^?#]*)(?:\\?([^#]*))?(?:#(.*))?$").find(text)!!.groups

    public fun getScheme(): String? = parts[1]?.value

    public fun getHost(): String? = parts[2]?.value?.substringAfterLast('@')?.substringBefore(':')

    public fun getAuthority(): String? = parts[2]?.value

    public fun getEncodedPath(): String? = parts[3]?.value

    public fun getPath(): String? = getEncodedPath()?.let(::decode)

    public fun getEncodedQuery(): String? = parts[4]?.value

    public fun getQuery(): String? = getEncodedQuery()?.let(::decode)

    public fun getFragment(): String? = parts[5]?.value?.let(::decode)

    public fun getPathSegments(): List<String> = getEncodedPath().orEmpty().split('/').filter { it.isNotEmpty() }.map(::decode)

    public fun getLastPathSegment(): String? = getPathSegments().lastOrNull()

    public fun getQueryParameter(name: String): String? =
        getEncodedQuery()?.split('&')?.firstOrNull { decode(it.substringBefore('=')) == name }?.let { decode(it.substringAfter('=', "")) }

    public fun buildUpon(): Builder = Builder(text.substringBefore('#').substringBefore('?'), getEncodedQuery().orEmpty(), getFragment())

    override fun toString(): String = text

    override fun equals(other: Any?): Boolean = other is Uri && other.text == text

    override fun hashCode(): Int = text.hashCode()

    public class Builder internal constructor(private var start: String, private var query: String, private var fragment: String?) {
        public constructor() : this("", "", null)

        public fun appendPath(part: String): Builder = apply { start = start.trimEnd('/') + "/" + encode(part) }

        public fun appendEncodedPath(part: String): Builder = apply { start = start.trimEnd('/') + "/" + part }

        public fun appendQueryParameter(name: String, value: String?): Builder =
            apply { query += (if (query.isEmpty()) "" else "&") + encode(name) + "=" + encode(value ?: "null") }

        public fun clearQuery(): Builder = apply { query = "" }

        public fun fragment(value: String?): Builder = apply { fragment = value }

        public fun build(): Uri = Uri(start + (if (query.isEmpty()) "" else "?$query") + (fragment?.let { "#" + encode(it) } ?: ""))

        override fun toString(): String = build().toString()
    }

    public companion object {
        @JvmField
        public val EMPTY: Uri = Uri("")

        @JvmStatic
        public fun parse(text: String): Uri = Uri(text)

        @JvmStatic
        public fun encode(text: String?): String = URLEncoder.encode(text.orEmpty(), "UTF-8").replace("+", "%20").replace("%7E", "~")

        @JvmStatic
        public fun encode(text: String?, allow: String?): String? = text?.map { letter ->
            if (allow != null && letter in allow) letter.toString() else null
        }?.let { kept ->
            // Letters next to each other are packed together, since some need two of them.
            val out = StringBuilder()
            var from = 0
            for (at in text.indices) {
                val same = kept[at] ?: continue
                out.append(encode(text.substring(from, at))).append(same)
                from = at + 1
            }
            out.append(encode(text.substring(from))).toString()
        }

        @JvmStatic
        public fun fromFile(file: java.io.File): Uri = Uri("file://" + file.getAbsolutePath())

        @JvmStatic
        public fun decode(text: String?): String = URLDecoder.decode(text.orEmpty().replace("+", "%2B"), "UTF-8")
    }
}
