package com.notakari.hashiri.source

import com.notakari.hashiri.repo.SourceEntry
import com.notakari.hashiri.runtime.CallResult
import com.notakari.hashiri.runtime.EngineHost
import com.notakari.hashiri.runtime.EngineOptions
import com.notakari.hashiri.runtime.SourceLoadException
import com.notakari.hashiri.runtime.SourceMethods
import com.notakari.hashiri.runtime.WithDefaults
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

// A source that answers in the Inkstone format, from a file or an extension. It asks the methods of the file and turns their answers into the models of the API.
public class InkstoneSource private constructor(
    override val entry: SourceEntry,
    // The engine below, for tools that want the answers as the source gave them.
    public val runtime: SourceMethods,
    private val host: EngineHost,
    private val finder: TroubleFinder,
) : Source {
    private val asking = Mutex()

    override val abilities: Abilities = Abilities(
        tags = "getSearchTags" in runtime.methods,
        orders = "getSortOptions" in runtime.methods,
        videos = "getVideos" in runtime.methods,
        lateDates = "getChapterDates" in runtime.methods,
        bothMediums = entry.medium == "both",
    )

    override suspend fun feeds(): Answer<List<Feed>> =
        if ("getSourceFeeds" in runtime.methods) ask("getSourceFeeds") { TitleReader.feeds(it) } else Answer.Ok(TitleReader.feeds(null))

    override suspend fun browse(feed: Feed, after: PageKey?, medium: Medium?): Answer<TitlePage> = titles(after, medium) { put("feed", feed.id) }

    override suspend fun search(search: Search, after: PageKey?, medium: Medium?): Answer<TitlePage> = titles(after, medium) {
        if (search.text.isNotBlank()) put("title", search.text.trim())
        put("feed", "recent")
        putTags("includedTags", search.tags)
        putTags("excludedTags", search.without)
        search.order?.let { put("sortId", it) }
    }

    override suspend fun filters(): Answer<Filters> {
        val orders = if (abilities.orders) ask("getSortOptions") { TitleReader.orders(it) } else Answer.Ok(emptyList())
        val groups = if (abilities.tags) ask("getSearchTags") { TitleReader.groups(it) } else Answer.Ok(emptyList())
        // One half is still of use when the other fails.
        if (groups is Answer.Problem && orders.valueOrNull().isNullOrEmpty()) return groups
        if (orders is Answer.Problem && groups.valueOrNull().isNullOrEmpty()) return orders
        return Answer.Ok(Filters(orders.valueOrNull().orEmpty(), groups.valueOrNull().orEmpty()))
    }

    override suspend fun details(titleId: String): Answer<Title> = ask("getMangaDetails", titleId) { TitleReader.details(it, titleId) }

    override suspend fun chapters(titleId: String): Answer<List<Chapter>> = ask("getChapters", titleId) { ChapterReader.chapters(it) }

    override suspend fun dates(titleId: String): Answer<ChapterDates> = ask("getChapterDates", titleId) { ChapterReader.dates(it) }

    override suspend fun read(titleId: String, chapterId: String): Answer<Content> = ask("getChapterDetails", titleId, chapterId) { ChapterReader.content(it) }

    override suspend fun picture(titleId: String, chapterId: String, page: Page): Answer<Picture> {
        page.picture?.let { return Answer.Ok(it) }
        return ask("getPageData", listOf(JsonPrimitive(titleId), JsonPrimitive(chapterId), JsonPrimitive(page.index))) { ChapterReader.picture(it) }
    }

    override suspend fun videos(titleId: String, chapterId: String): Answer<List<Video>> = ask("getVideos", titleId, chapterId) { ChapterReader.videos(it) }

    override fun settings(): List<SourceSetting> = entry.settingsSchema.map { field ->
        SourceSetting(field, field.key?.let { host.setting(entry.id, it) })
    }

    override fun close(): Unit = runtime.close()

    // Calls a method by its name and gives the answer as the source wrote it, for tools.
    public suspend fun call(method: String, args: List<JsonElement> = emptyList()): CallResult = asking.withLock {
        finder.forget()
        runtime.call(method, args)
    }

    // What went wrong in the last call, told from the requests it made.
    public fun explain(failure: CallResult.Failure): Answer.Problem = finder.explain(failure)

    private suspend fun titles(after: PageKey?, medium: Medium?, fill: JsonObjectBuilder.() -> Unit): Answer<TitlePage> {
        val request = buildJsonObject {
            fill()
            if (abilities.bothMediums) medium?.let { put("medium", it.key) }
        }
        val answer = ask("getSearchResults", listOfNotNull(request, after?.value)) { TitleReader.page(it) }
        // A key that leads back to the same page would never end.
        return answer.map { page -> if (page.next != null && page.next == after) page.copy(next = null) else page }
    }

    private suspend fun <T> ask(method: String, vararg ids: String, read: (JsonElement) -> T): Answer<T> = ask(method, ids.map(::JsonPrimitive), read)

    private suspend fun <T> ask(method: String, args: List<JsonElement>, read: (JsonElement) -> T): Answer<T> = asking.withLock {
        finder.forget()
        when (val result = runtime.call(method, args)) {
            is CallResult.Missing -> Answer.Problem(Trouble.NotOffered, "This source has no $method")
            is CallResult.Failure -> finder.explain(result)
            is CallResult.Value -> try {
                Answer.Ok(read(result.value))
            } catch (error: UnreadableReply) {
                Answer.Problem(Trouble.Unreadable, error.message.orEmpty())
            }
        }
    }

    private fun JsonObjectBuilder.putTags(key: String, tags: List<Tag>) {
        if (tags.isEmpty()) return
        putJsonArray(key) {
            tags.forEach { tag ->
                addJsonObject {
                    put("id", tag.id)
                    put("label", tag.label)
                }
            }
        }
    }

    public companion object {
        // Starts the file of a source. The entry gives its name, its hosts and the defaults of its settings.
        public suspend fun open(entry: SourceEntry, code: String, options: EngineOptions): Answer<InkstoneSource> =
            open(entry, SourceBody.Script(code), options)

        // Starts a source from whatever it is made of.
        public suspend fun open(entry: SourceEntry, body: SourceBody, options: EngineOptions): Answer<InkstoneSource> {
            val host = WithDefaults(options.host, entry.settingsSchema)
            val finder = TroubleFinder(options.listener)
            return try {
                val runtime = body.start(entry, options.copy(host = host, listener = finder))
                Answer.Ok(InkstoneSource(entry, runtime, host, finder))
            } catch (error: SourceLoadException) {
                Answer.Problem(Trouble.NotLoaded, error.message ?: "The file did not load", stack = error.stack)
            }
        }
    }
}
