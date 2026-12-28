package com.notakari.hashiri.source

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

// An answer that does not have the shape of the format.
public class UnreadableReply(message: String) : Exception(message)

internal fun unreadable(message: String): Nothing = throw UnreadableReply(message)

// Turns what a source says about its lists and titles into the models of the API. It can be used alone on any JSON in the format.
public object TitleReader {
    private const val MostNames = 30
    private const val MostPeople = 40

    // The feeds with the part each plays. A source can say it with a role, and otherwise its name tells.
    public fun feeds(reply: JsonElement?): List<Feed> {
        val given = reply.items().mapNotNull { item ->
            // An empty id is a real one, as some sites have no word for their main list.
            val id = item.id() ?: return@mapNotNull null
            Triple(id, item.text("name", "label") ?: id, item.text("role")?.lowercase())
        }.distinctBy { it.first }
        if (given.isEmpty()) return listOf(Feed("recent", "Recent", FeedRole.Popular))
        val told = given.any { it.third == "popular" || it.third == "latest" }
        val popular = given.firstOrNull { it.third == "popular" } ?: if (told) null else given.firstOrNull { it.reads(PopularWords) } ?: given.firstOrNull { !it.reads(LatestWords) } ?: given.first()
        val latest = given.firstOrNull { it.third == "latest" } ?: if (told) null else given.firstOrNull { it != popular && it.reads(LatestWords) }
        return given.map { feed ->
            val role = when (feed) {
                popular -> FeedRole.Popular
                latest -> FeedRole.Latest
                else -> FeedRole.Other
            }
            Feed(feed.first, plain(feed.second), role)
        }
    }

    // One page of a list. A title that cannot be read is left out, so it never takes the others with it.
    public fun page(reply: JsonElement?): TitlePage {
        val results = reply.at("results") as? JsonArray ?: unreadable("The source gave no list of results")
        val next = reply.at("metadata")
        return TitlePage(results.mapNotNull(::listed).distinctBy { it.id }, if (next.means()) PageKey(next!!) else null)
    }

    public fun details(reply: JsonElement?, titleId: String): Title {
        val info = reply.at("mangaInfo") as? JsonObject ?: reply as? JsonObject ?: unreadable("The source gave no details")
        return title(info, titleId, info.headersOfPictures() + reply.headersOfPictures())
    }

    // Tags come alone or in named groups, and a list may have both.
    public fun groups(reply: JsonElement?): List<TagGroup> {
        val loose = reply.items().filter { it.at("tags") !is JsonArray }.mapNotNull(::tag)
        val named = reply.items().filter { it.at("tags") is JsonArray }.mapIndexed { index, group ->
            val name = group.text("label", "title", "name") ?: group.text("id").orEmpty()
            TagGroup(group.text("id") ?: name.ifEmpty { "group$index" }, plain(name), group.at("tags").items().mapNotNull(::tag), group.flag("single"))
        }
        return (listOfNotNull(TagGroup("tags", "", loose).takeIf { loose.isNotEmpty() }) + named).filter { it.tags.isNotEmpty() }
    }

    public fun orders(reply: JsonElement?): List<Tag> = reply.items().mapNotNull(::tag)

    private fun listed(item: JsonElement): Title? {
        val id = item.text("mangaId", "id") ?: return null
        return title(item, id, item.headersOfPictures())
    }

    private fun title(info: JsonElement, id: String, headers: Map<String, String>): Title {
        val name = info.text("title")?.let(::plain) ?: id
        return Title(
            id = id,
            name = name,
            cover = info.text("image", "coverURL")?.let { Picture(it, headers) },
            banner = info.text("banner")?.let { Picture(it, headers) },
            otherNames = otherNames(info.at("altTitles"), name),
            author = info.text("author")?.let(::plain),
            about = info.text("desc", "summary"),
            status = status(info.text("status")),
            rating = info.number("rating"),
            age = info.number("ageRating")?.toInt()?.takeIf { it > 0 },
            tags = info.at("tags").items().mapNotNull(::tag),
            webUrl = info.text("webURL"),
            medium = when (info.text("medium")?.lowercase()) {
                "novel" -> Medium.Novel
                "comics" -> Medium.Comics
                else -> null
            },
            volumesId = info.text("volumesId"),
            cast = info.at("cast").items().take(MostPeople).mapNotNull { person(it, headers) },
            related = info.at("related").items().mapNotNull(::listed),
        )
    }

    private fun otherNames(given: JsonElement?, own: String): List<OtherName> = given.items().mapNotNull { item ->
        val name = (item.asText() ?: item.text("title", "name"))?.trim() ?: return@mapNotNull null
        OtherName(plain(name), item.text("lang", "language"))
    }.filter { !it.name.equals(own, ignoreCase = true) }.distinctBy { it.name.lowercase() }.take(MostNames)

    private fun person(item: JsonElement, headers: Map<String, String>): Person? {
        val name = item.text("name")?.let(::plain) ?: return null
        return Person(name, item.text("image")?.let { Picture(it, headers) }, item.text("role")?.let(::plain), item.text("feed")?.let { Feed(it, name) })
    }

    // A tag is a word, or an id with a label.
    private fun tag(item: JsonElement): Tag? {
        if (item is JsonPrimitive) return item.asText()?.let { Tag(it, plain(it)) }
        val label = item.text("label", "title", "name")
        val id = item.id() ?: label ?: return null
        return Tag(id, plain(label ?: id)).takeIf { it.label.isNotBlank() }
    }

    private fun status(word: String?): Status = when (word?.trim()?.uppercase()) {
        "ONGOING" -> Status.Ongoing
        "COMPLETED" -> Status.Completed
        "HIATUS" -> Status.Hiatus
        "CANCELLED" -> Status.Cancelled
        else -> Status.Unknown
    }

    private val PopularWords = Regex("popular|trending|\\bhot\\b|\\btop\\b", RegexOption.IGNORE_CASE)
    private val LatestWords = Regex("latest|recent|\\bnew|update", RegexOption.IGNORE_CASE)

    private fun Triple<String, String, String?>.reads(words: Regex) = words.containsMatchIn(first) || words.containsMatchIn(second)
}

// The headers the pictures of a title or a chapter want: a referer and any others, where the others win.
internal fun JsonElement?.headersOfPictures(): Map<String, String> {
    val given = at("headers").headers()
    val referer = text("referer") ?: return given
    return if (given.keys.any { it.equals("Referer", ignoreCase = true) }) given else mapOf("Referer" to referer) + given
}
