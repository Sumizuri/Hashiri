package com.notakari.hashiri.jar

import com.notakari.hashiri.nowMillis
import com.notakari.hashiri.repo.SourceEntry
import com.notakari.hashiri.runtime.CallResult
import com.notakari.hashiri.runtime.EngineOptions
import com.notakari.hashiri.runtime.EvalResult
import com.notakari.hashiri.runtime.SourceLoadException
import com.notakari.hashiri.runtime.SourceMethods
import com.notakari.hashiri.source.at
import com.notakari.hashiri.source.flag
import com.notakari.hashiri.source.items
import com.notakari.hashiri.source.number
import com.notakari.hashiri.source.text
import kotlin.io.encoding.Base64
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject

// Lets one source of an extension be asked like an Inkstone file, so everything built on the format works with both.
internal class JarMethods private constructor(private val runtime: JarRuntime, private val at: Int, private val limit: Long, override val leavesOut: Boolean) : SourceMethods {
    private val about = runtime.sources[at]
    private val headers = about.at("headers") as? JsonObject ?: JsonObject(emptyMap())
    private val latest = about.flag("latest")

    // An app hands back only an address, and some extensions want the whole title or chapter they gave before.
    private val titles = Kept<JsonObject>(2000)
    private val chapters = Kept<JsonObject>(5000)
    private val pages = Kept<List<JsonElement>>(8)

    // The chapters that came along with the details, so asking for both is one round.
    private var together: Together? = null

    private class Together(val title: String, val chapters: List<JsonElement>, val at: Long)

    override val methods: List<String> =
        listOf("getSourceFeeds", "getSearchResults", "getMangaDetails", "getChapters", "getChapterDetails", "getPageData", "getSettings") + if (leavesOut) listOf("getSearchTags", "getSortOptions") else emptyList()

    override val closed: Boolean get() = runtime.closed

    override fun close(): Unit = runtime.close()

    override suspend fun evaluate(line: String): EvalResult = EvalResult(false, "An extension runs translated, so it has nothing to talk to here", null)

    override suspend fun call(method: String, args: List<JsonElement>): CallResult {
        val started = nowMillis()
        fun failure(message: String?, stack: String?) =
            (nowMillis() - started).let { CallResult.Failure(method, message ?: "the call failed", stack, it, timedOut = it >= limit, startedAt = started) }
        return try {
            if (method !in methods) return CallResult.Missing(method)
            CallResult.Value(method, answer(method, args), promised = false, undefined = false, nowMillis() - started)
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (error: JarException) {
            failure(error.message, listOf(error.kind, error.stack).filter { it.isNotBlank() }.joinToString("\n"))
        } catch (error: Exception) {
            failure(error.message, null)
        }
    }

    private suspend fun answer(method: String, args: List<JsonElement>): JsonElement {
        fun id(place: Int) = (args.getOrNull(place) as? JsonPrimitive)?.content ?: throw IllegalArgumentException("$method needs an id")
        return when (method) {
            "getSourceFeeds" -> feeds()
            "getSearchResults" -> list(args.getOrNull(0), args.getOrNull(1))
            "getSearchTags" -> runtime.ask(at, "filters", JsonObject(emptyMap())).at("tags") ?: JsonArray(emptyList())
            "getSortOptions" -> runtime.ask(at, "filters", JsonObject(emptyMap())).at("orders") ?: JsonArray(emptyList())
            "getSettings" -> runtime.ask(at, "settings", JsonObject(emptyMap()))
            "getMangaDetails" -> details(id(0))
            "getChapters" -> JsonArray(chapterList(id(0)).map(::shownChapter))
            "getChapterDetails" -> content(id(0), id(1))
            else -> picture(id(1), id(2).toInt())
        }
    }

    private fun feeds(): JsonElement = buildJsonArray {
        fun feed(id: String, name: String) = addJsonObject {
            put("id", id)
            put("name", name)
            put("role", id)
        }
        feed("popular", "Popular")
        if (latest) feed("latest", "Latest")
    }

    private suspend fun list(request: JsonElement?, after: JsonElement?): JsonElement {
        val page = after.number("page")?.toInt() ?: 1
        val query = request.text("title").orEmpty()
        val with = ids(request.at("includedTags"))
        val without = ids(request.at("excludedTags"))
        val order = request.text("sortId")
        val what = when {
            query.isNotEmpty() || with.isNotEmpty() || without.isNotEmpty() || order != null -> "search"
            latest && request.text("feed") != "popular" -> "latest"
            else -> "popular"
        }
        val answer = runtime.ask(at, what, buildJsonObject {
            put("page", page)
            put("query", query)
            put("with", with)
            put("without", without)
            put("order", order)
        })
        val found = answer.at("titles").items().filterIsInstance<JsonObject>()
        return buildJsonObject {
            put("results", JsonArray(found.map { title ->
                titles[title.text("url").orEmpty()] = title
                buildJsonObject {
                    put("mangaId", title.text("url"))
                    put("title", title.text("title"))
                    cover(title)
                }
            }))
            if (answer.flag("more")) putJsonObject("metadata") { put("page", page + 1) }
        }
    }

    private fun ids(tags: JsonElement?) = JsonArray(tags.items().mapNotNull { tag -> (tag as? JsonPrimitive ?: tag.at("id") as? JsonPrimitive) })

    private suspend fun details(id: String): JsonElement {
        val answer = whole(id)
        together = Together(id, answer.at("chapters").items(), nowMillis())
        val title = answer.at("title")
        return buildJsonObject {
            putJsonObject("mangaInfo") {
                put("title", title.text("title") ?: titles[id].text("title"))
                cover(title.takeIf { it.text("cover") != null } ?: titles[id])
                put("desc", title.text("about"))
                put("author", listOfNotNull(title.text("author"), title.text("artist")).distinct().joinToString(", ").ifEmpty { null })
                put("status", Statuses[title.number("status")?.toInt() ?: 0] ?: "UNKNOWN")
                put("tags", JsonArray(title.at("genres").items()))
                put("altTitles", JsonArray(title.at("otherNames").items()))
                put("webURL", answer.text("link"))
            }
        }
    }

    // The title with its chapters, which an extension gives at once.
    private suspend fun whole(id: String): JsonElement {
        val known = titles[id] ?: buildJsonObject { put("url", id) }
        val answer = runtime.ask(at, "details", buildJsonObject { put("title", known) })
        val title = answer.at("title") as? JsonObject
        // The address stays the one the app knows, and the extension may have added notes for itself.
        if (title != null) titles[id] = JsonObject(known + title.filterValues { it !is JsonNull && it != JsonPrimitive("") } + ("url" to JsonPrimitive(id)))
        return answer
    }

    private suspend fun chapterList(id: String): List<JsonElement> {
        val came = together?.takeIf { it.title == id && nowMillis() - it.at < TogetherMillis }?.chapters
        together = null
        val list = came ?: whole(id).at("chapters").items()
        for (chapter in list) if (chapter is JsonObject) chapters[chapter.text("url").orEmpty()] = chapter
        return list
    }

    private fun shownChapter(chapter: JsonElement): JsonElement = buildJsonObject {
        put("id", chapter.text("url"))
        put("name", chapter.text("name"))
        chapter.number("number")?.let { put("number", it) }
        put("volume", chapter.text("volume"))
        put("group", chapter.text("group"))
        put("language", chapter.text("lang") ?: about.text("lang"))
        chapter.number("at")?.toLong()?.takeIf { it > 0 }?.let { put("time", it) }
        if (chapter.flag("locked")) put("isLocked", true)
    }

    // Every page is asked for alone, as an extension may change the picture on its way. One it leaves alone also says how to fetch it, which an app may do by itself.
    private suspend fun content(title: String, chapter: String): JsonElement = buildJsonObject {
        val list = pageList(chapter)
        pages[chapter] = list
        put("id", chapter)
        put("mangaId", title)
        put("pages", buildJsonArray {
            list.forEachIndexed { index, page ->
                addJsonObject {
                    put("index", index)
                    page.at("plain")?.let { put("plain", it) }
                }
            }
        })
    }

    private suspend fun pageList(chapter: String): List<JsonElement> {
        val known = chapters[chapter] ?: buildJsonObject { put("url", chapter) }
        return runtime.ask(at, "pages", buildJsonObject { put("chapter", known) }).items()
    }

    private suspend fun picture(chapter: String, index: Int): JsonElement {
        val list = pages[chapter] ?: pageList(chapter).also { pages[chapter] = it }
        val page = list.getOrNull(index) ?: throw IllegalArgumentException("This chapter has no page ${index + 1}")
        val bytes = runtime.picture(at, page.text("url").orEmpty(), page.text("image").orEmpty())
        return buildJsonObject {
            put("mimeType", kindOf(bytes))
            put("base64", Base64.encode(bytes))
        }
    }

    private fun JsonObjectBuilder.cover(title: JsonElement?) {
        val cover = title.text("cover") ?: return
        put("image", cover)
        put("headers", headers)
    }

    // The first bytes of a picture say what kind it is.
    private fun kindOf(bytes: ByteArray): String {
        val start = bytes.copyOf(12).map { (it.toInt() and 255).toChar() }.joinToString("")
        return when {
            start.startsWith("\u0089PNG") -> "image/png"
            start.startsWith("GIF8") -> "image/gif"
            start.startsWith("RIFF") && start.endsWith("WEBP") -> "image/webp"
            start.substring(4).startsWith("ftypavi") -> "image/avif"
            else -> "image/jpeg"
        }
    }

    // Keeps the newest of something by its address.
    private class Kept<T : Any>(private val most: Int) {
        private val all = LinkedHashMap<String, T>()

        operator fun get(key: String): T? = all[key]

        operator fun set(key: String, value: T) {
            all.remove(key)
            all[key] = value
            if (all.size > most) all.remove(all.keys.first())
        }
    }

    companion object {
        private const val TogetherMillis = 60_000L
        private val Statuses = mapOf(1 to "ONGOING", 2 to "COMPLETED", 4 to "COMPLETED", 5 to "CANCELLED", 6 to "HIATUS", 7 to "CANCELLED")

        suspend fun start(entry: SourceEntry, body: JarBody, options: EngineOptions): SourceMethods = guarded {
            val info = JarInfo.read(body.jar)
            val runtime = JarRuntime.start(entry.id, body, info.entry, options, info.packageName)
            val place = runtime.sources.indexOfFirst { it.text("id") == entry.id }
            if (place < 0) {
                runtime.close()
                throw SourceLoadException("${info.name} has no source ${entry.id} any more", null)
            }
            JarMethods(runtime, place, options.callTimeoutMillis, "genres" in entry.capabilities)
        }

        // Whatever is wrong with a JAR, the reason comes out in one way.
        suspend fun <T> guarded(block: suspend () -> T): T = try {
            block()
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (error: SourceLoadException) {
            throw error
        } catch (error: JarException) {
            throw SourceLoadException(error.message ?: "the extension did not start", error.stack)
        } catch (error: Exception) {
            throw SourceLoadException(error.message ?: "the extension did not start", null)
        }
    }
}
