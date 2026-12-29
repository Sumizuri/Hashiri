package com.notakari.hashiri.kit

import eu.kanade.tachiyomi.source.ConfigurableSource
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.SourceFactory
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.MangasPage
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.source.online.HttpSource
import kotlin.coroutines.Continuation
import kotlin.coroutines.startCoroutine
import kotlinx.coroutines.Dispatchers
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

// Answers what the app asks, with JSON on both sides.
public object Runner {
    private const val MostRounds = 16

    private var sources: List<Source> = emptyList()

    // Makes the sources of an extension and says what they are.
    @JvmStatic
    public fun open(className: String): String {
        // One extension may name several classes, with a semicolon between them.
        sources = className.split(";").flatMap { name ->
            val made = Class.forName(name.trim()).getDeclaredConstructor().newInstance()
            if (made is SourceFactory) made.createSources() else listOf(made as Source)
        }
        return JsonArray(
            sources.map { source ->
                buildJsonObject {
                    put("id", source.id.toString())
                    put("name", source.name)
                    put("lang", source.language)
                    put("latest", source.supportsLatest)
                    put("home", (source as? HttpSource)?.getHomeUrl())
                    put("headers", JsonObject((source as? HttpSource)?.headers?.toList().orEmpty().associate { (name, value) -> name to JsonPrimitive(value) }))
                }
            },
        ).toString()
    }

    @JvmStatic
    public fun ask(at: Int, what: String, text: String): String {
        val source = sources[at]
        val args = Json.parseToJsonElement(text).jsonObject
        fun arg(name: String) = args[name]?.jsonPrimitive?.content.orEmpty()
        return when (what) {
            "popular" -> shown(wait { source.getPopularManga(arg("page").toInt()) })
            "latest" -> shown(wait { source.getLatestUpdates(arg("page").toInt()) })
            "search" -> shown(wait { source.getSearchManga(arg("page").toInt(), arg("query"), narrowed(source, args)) })
            "filters" -> Choices.written(filled(source)).toString()
            "settings" -> (source as? ConfigurableSource)?.let { SettingsList.written(it).toString() } ?: "[]"
            "details" -> details(source, mangaOf(args.getValue("title").jsonObject))
            "pages" -> pages(source, chapterOf(args.getValue("chapter").jsonObject))
            else -> throw IllegalArgumentException(what)
        }
    }

    private fun narrowed(source: Source, args: JsonObject): FilterList {
        fun list(name: String) = args[name]?.jsonArray.orEmpty().map { it.jsonPrimitive.content }
        val with = list("with")
        val without = list("without")
        val order = args["order"]?.jsonPrimitive?.content
        val filters = if (with.isEmpty() && without.isEmpty() && order == null) source.getFilterList() else filled(source)
        return filters.also { Choices.pick(it, with, without, order) }
    }

    // Many extensions fetch their genres on the side when their filters are first asked for, and only have them the next time.
    private fun filled(source: Source): FilterList {
        val first = source.getFilterList()
        // Work that was started may start more of it, so this goes round a few times.
        runCatching {
            repeat(MostRounds) {
                var reached = false
                Host.post { reached = true }
                Host.runUntil { reached }
            }
        }
        return runCatching { source.getFilterList() }.getOrDefault(first)
    }

    // One page of a chapter the way the source itself would fetch it, with everything it does to the picture.
    @JvmStatic
    public fun picture(at: Int, url: String, imageUrl: String): ByteArray {
        val source = sources[at] as HttpSource
        val page = Page(0, url, imageUrl.ifEmpty { null })
        if (page.imageUrl == null) page.imageUrl = wait { source.getImageUrl(page) }
        val response = source.client.newCall(source.pictureRequest(page)).execute()
        check(response.isSuccessful) { "HTTP ${response.code}" }
        return response.body.bytes()
    }

    private fun <T> wait(block: suspend () -> T): T {
        var result: Result<T>? = null
        block.startCoroutine(Continuation(Dispatchers.Default) { result = it })
        Host.runUntil { result != null }
        return result!!.getOrThrow()
    }

    private fun shown(page: MangasPage): String = buildJsonObject {
        put("titles", JsonArray(page.mangas.map(::written)))
        put("more", page.hasNextPage)
    }.toString()

    private fun details(source: Source, manga: SManga): String {
        val update = wait { source.getMangaUpdate(manga, emptyList(), true, true) }
        val title = wait { update.manga() }
        val chapters = wait { update.chapters() }
        return buildJsonObject {
            put("title", written(title))
            put("chapters", JsonArray(chapters.map(::written)))
            put("link", (source as? HttpSource)?.getMangaUrl(title))
        }.toString()
    }

    private fun pages(source: Source, chapter: SChapter): String {
        val direct = (source as? HttpSource)?.takeIf(::leavesPictures)
        return JsonArray(
            wait { source.getPageList(chapter) }.map { page ->
                buildJsonObject {
                    put("index", page.index)
                    put("url", page.url)
                    put("image", page.imageUrl)
                    direct?.let { plain(it, page) }?.let { put("plain", it) }
                }
            },
        ).toString()
    }

    // Whether pictures of a source come the way its site sends them. One that looks at its answers may change them or wait between them, so its pictures have to go through it.
    private fun leavesPictures(source: HttpSource): Boolean = runCatching {
        val client = source.client
        val own = HostCookies::class.java.name.substringBeforeLast('.')
        client.networkInterceptors.isEmpty() && client.interceptors.all { it.javaClass.name.startsWith(own) } &&
            client.cookieJar === PlainClient.cookieJar && !HostCookies.any()
    }.getOrDefault(false)

    // The request for a page as it is, so an app can send it by itself. Null when only the source can.
    private fun plain(source: HttpSource, page: Page): JsonObject? = runCatching {
        if (page.imageUrl.isNullOrEmpty()) return null
        val request = source.pictureRequest(page)
        if (request.method != "GET") return null
        buildJsonObject {
            put("url", request.url.toString())
            put("headers", JsonObject(request.headers.toList().associate { (name, value) -> name to JsonPrimitive(value) }))
        }
    }.getOrNull()

    private fun written(manga: SManga): JsonObject = buildJsonObject {
        put("url", manga.url)
        put("title", manga.title)
        put("cover", manga.thumbnail_url)
        put("author", manga.author)
        put("artist", manga.artist)
        put("status", manga.status)
        put("about", manga.description)
        put("genres", JsonArray(manga.genres.map(::JsonPrimitive)))
        put("otherNames", JsonArray(manga.altTitles.map(::JsonPrimitive)))
        put("memo", manga.memo)
        put("ready", manga.initialized)
    }

    private fun mangaOf(from: JsonObject): SManga = SManga.create().apply {
        fun text(name: String) = from[name]?.jsonPrimitive?.takeIf { it.isString }?.content
        url = text("url").orEmpty()
        title = text("title").orEmpty()
        thumbnail_url = text("cover")
        author = text("author")
        artist = text("artist")
        description = text("about")
        from["status"]?.let { status = it.jsonPrimitive.content.toInt() }
        from["genres"]?.let { list -> genres = list.jsonArray.map { it.jsonPrimitive.content } }
        from["memo"]?.let { memo = it.jsonObject }
        initialized = from["ready"]?.jsonPrimitive?.content == "true"
    }

    private fun written(chapter: SChapter): JsonObject = buildJsonObject {
        put("url", chapter.url)
        put("name", chapter.name)
        put("at", chapter.date_upload)
        put("number", chapter.number ?: chapter.chapter_number.takeIf { it >= 0 }?.toString()?.removeSuffix(".0"))
        put("volume", chapter.volume)
        put("group", chapter.scanlator)
        put("lang", chapter.language)
        put("locked", chapter.contentAccess is SChapter.ContentAccess.Locked || chapter.contentAccess is SChapter.ContentAccess.Scheduled)
        put("memo", chapter.memo)
    }

    private fun chapterOf(from: JsonObject): SChapter = SChapter.create().apply {
        fun text(name: String) = from[name]?.jsonPrimitive?.takeIf { it.isString }?.content
        url = text("url").orEmpty()
        name = text("name").orEmpty()
        date_upload = from["at"]?.jsonPrimitive?.content?.toLongOrNull() ?: 0
        number = text("number")
        chapter_number = number?.toFloatOrNull() ?: -1f
        volume = text("volume")
        scanlator = text("group")
        language = text("lang")
        from["memo"]?.let { memo = it.jsonObject }
    }
}
