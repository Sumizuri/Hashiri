package com.notakari.hashiri.jar

import com.notakari.hashiri.net.resolveUrl
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

// One source inside an extension, as a list names it before anything is downloaded.
public class ListedSource(public val id: String, public val name: String, public val language: String, public val home: String?)

// One extension a list offers.
public class ListedJar(
    public val name: String,
    public val packageName: String,
    public val version: String,
    public val adult: Boolean,
    public val jarUrl: String,
    public val iconUrl: String?,
    public val sources: List<ListedSource>,
) {
    public val languages: List<String> get() = sources.map { it.language }.distinct()
}

// A list of extensions on the web, with the key it says they are signed with. It comes as JSON or in a packed form, and both say the same.
public class JarList(public val name: String, public val signer: String?, public val items: List<ListedJar>) {
    public companion object {
        // Reads what came back from an address. Null when it is no list of extensions, and an empty one when it has extensions but none in a JAR.
        public fun read(bytes: ByteArray, url: String): JarList? {
            val plain = PackedList.unzipped(bytes)
            val first = plain.firstOrNull { it > Space } ?: return null
            val found = when (first) {
                '{'.code.toByte() -> written(plain.decodeToString(), url)
                '['.code.toByte() -> old(plain.decodeToString())
                else -> PackedList.read(plain) { resolveUrl(url, it) }
            }
            return found?.let { JarList(it.name, it.signer?.filter { letter -> letter != ':' }?.lowercase(), it.items) }
        }

        private fun written(text: String, url: String): JarList? {
            val root = runCatching { Json.parseToJsonElement(text) }.getOrNull() as? JsonObject ?: return null
            val all = (root["extensionList"] as? JsonObject)?.get("extensions") as? JsonArray ?: return null
            return JarList(root.word("name").orEmpty(), root.word("signingKey"), all.mapNotNull { item(it, url) })
        }

        // The list older phone apps read names packages only for them, so nothing in it can be used here.
        private fun old(text: String): JarList? {
            val all = runCatching { Json.parseToJsonElement(text) }.getOrNull() as? JsonArray ?: return null
            val first = all.firstOrNull() as? JsonObject ?: return null
            return if (first.word("pkg") != null && first.word("apk") != null) JarList("", null, emptyList()) else null
        }

        private fun item(from: JsonElement, list: String): ListedJar? {
            val it = from as? JsonObject ?: return null
            val files = it["resources"] as? JsonObject
            return ListedJar(
                name = it.word("name") ?: return null,
                packageName = it.word("packageName") ?: return null,
                version = it.word("versionName").orEmpty(),
                adult = it.word("contentWarning").orEmpty().let { word -> word.endsWith("NSFW") || word.endsWith("ADULT") },
                jarUrl = resolveUrl(list, files?.word("jarUrl") ?: return null),
                iconUrl = files.word("iconUrl")?.let { icon -> resolveUrl(list, icon) },
                sources = (it["sources"] as? JsonArray).orEmpty().mapNotNull { source ->
                    val one = source as? JsonObject ?: return@mapNotNull null
                    ListedSource(one.word("id") ?: return@mapNotNull null, one.word("name").orEmpty(), one.word("language").orEmpty(), one.word("homeUrl"))
                },
            )
        }

        private fun JsonObject.word(key: String): String? = (this[key] as? JsonPrimitive)?.takeIf { it.isString }?.content?.takeIf { it.isNotBlank() }

        private const val Space = 32.toByte()
    }
}
