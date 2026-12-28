package com.notakari.hashiri.jar

import com.notakari.hashiri.repo.SettingField
import com.notakari.hashiri.repo.SourceEntry
import com.notakari.hashiri.runtime.EngineOptions
import com.notakari.hashiri.source.SourceBody
import com.notakari.hashiri.source.text
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

// What an extension says about itself. Nothing in it runs to find this out.
public class JarInfo private constructor(
    public val packageName: String,
    public val name: String,
    public val version: String,
    // The class it starts with. Several have a semicolon between them.
    public val entry: String,
    public val adult: Boolean,
) {
    // Starts the extension once and gives an entry for each source inside.
    public suspend fun sources(body: SourceBody.Extension, options: EngineOptions): List<SourceEntry> =
        JarMethods.guarded { JarRuntime.start(packageName, body.jar, entry, options, body.signers) }.use { runtime ->
            runtime.sources.mapIndexed { at, source -> entryOf(source.jsonObject, at, runtime) }
        }

    private suspend fun entryOf(source: JsonObject, at: Int, runtime: JarRuntime): SourceEntry {
        suspend fun asked(what: String) = runCatching { runtime.ask(at, what, JsonObject(emptyMap())) }.getOrNull()
        val narrows = (asked("filters") as? JsonObject)?.values.orEmpty().any { (it as? JsonArray).orEmpty().isNotEmpty() }
        val settings = asked("settings")?.let { runCatching { fields.decodeFromJsonElement(kotlinx.serialization.builtins.ListSerializer(SettingField.serializer()), it) }.getOrNull() }
        return SourceEntry(
            id = source.text("id") ?: "$packageName.$at",
            name = source.text("name") ?: name,
            version = version,
            website = source.text("home"),
            capabilities = if (narrows) listOf("genres") else emptyList(),
            language = source.text("lang"),
            contentRating = if (adult) "adult" else null,
            settingsSchema = settings.orEmpty(),
        )
    }

    public companion object {
        private val fields = Json { ignoreUnknownKeys = true }
        private val Notes = Regex("<!--.*?-->", RegexOption.DOT_MATCHES_ALL)
        private val Tag = Regex("<([\\w-]+)\\s([^>]*)>")
        private val Word = Regex("([\\w:]+)\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)')")

        // Reads the manifest of a JAR, or throws with the reason it is not an extension.
        public fun read(jar: ByteArray): JarInfo {
            val text = ZipReader(jar).read("AndroidManifest.xml")?.decodeToString() ?: throw IllegalArgumentException("This JAR is not an extension, as it has no manifest")
            val tags = Tag.findAll(text.replace(Notes, "")).map { it.groupValues[1] to words(it.groupValues[2]) }.toList()
            val root = tags.firstOrNull { it.first == "manifest" }?.second ?: throw IllegalArgumentException("The manifest of this extension can not be read")
            val app = tags.firstOrNull { it.first == "application" }?.second.orEmpty()
            val notes = tags.filter { it.first == "meta-data" }.associate { (_, words) -> words["android:name"].orEmpty() to words["android:value"].orEmpty() }
            val home = root["package"].orEmpty()
            val entry = notes["tachiyomi.extension.class"]?.takeIf { it.isNotBlank() } ?: throw IllegalArgumentException("This JAR names no class to start with")
            return JarInfo(
                packageName = home,
                name = notes["tachiyomix.name"] ?: app["android:label"]?.substringAfter(": ") ?: home.substringAfterLast('.'),
                version = root["android:versionName"].orEmpty(),
                entry = entry.split(";").joinToString(";") { one -> one.trim().let { if (it.startsWith(".")) home + it else it } },
                adult = notes["tachiyomi.extension.nsfw"] == "1",
            )
        }

        private fun words(text: String): Map<String, String> = Word.findAll(text).associate { found ->
            val value = found.groupValues[2].ifEmpty { found.groupValues[3] }
            found.groupValues[1] to value.replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&apos;", "'").replace("&amp;", "&")
        }
    }
}
