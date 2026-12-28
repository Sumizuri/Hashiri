package com.notakari.hashiri.source

import com.notakari.hashiri.nowMillis
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

// Turns what a source says about chapters and what is in them into the models of the API.
public object ChapterReader {
    private val LockNote = Regex("""\s*\(Locked, unlocks in ([^)]*)\)\s*$""", RegexOption.IGNORE_CASE)
    private val LockWord = Regex("""\blocked\b""", RegexOption.IGNORE_CASE)
    private val AnyNumber = Regex("""\d+(?:\.\d+)?""")
    private val Stretch = Regex("""(\d+)\s*([dhm])""", RegexOption.IGNORE_CASE)
    private val Address = Regex("^(https?:|data:)", RegexOption.IGNORE_CASE)

    public fun chapters(reply: JsonElement?, now: Long = nowMillis()): List<Chapter> {
        val list = reply as? JsonArray ?: unreadable("The source gave no list of chapters")
        return list.mapNotNull { chapter(it, now) }.distinctBy { it.id }
    }

    public fun dates(reply: JsonElement?): ChapterDates {
        if (reply !is JsonObject) unreadable("The source gave no chapter dates")
        // An older form is the list of dates alone.
        val dates = reply.at("dates") as? JsonObject ?: JsonObject(reply - "remaining")
        val read = dates.mapNotNull { (id, time) -> time.time()?.let { id to it } }.toMap()
        return ChapterDates(read, reply.number("remaining")?.toInt()?.coerceAtLeast(0) ?: 0)
    }

    // What a chapter holds. A page without an address stays without a picture, as the source hands it out alone.
    public fun content(reply: JsonElement?): Content {
        if (reply !is JsonObject) unreadable("The source gave no chapter")
        reply.at("book")?.let { book -> book.text("url")?.let { return Content.Book(it, book.headersOfPictures()) } }
        val given = reply.at("pages").items()
        val headers = reply.headersOfPictures()
        val pages = given.mapIndexed { index, page ->
            Page(index, address(page)?.let { Picture(it, headers + page.headersOfPictures()) }, descramble(page.at("descramble")))
        }
        if (given.isEmpty()) {
            val text = reply.at("text")
            val parts = if (text is JsonArray) text.mapNotNull { it.asText() } else listOfNotNull(text.asText())
            if (parts.isNotEmpty()) return Content.Prose(parts)
        }
        return Content.Pages(pages)
    }

    // One page asked for alone, given as an address or as the bytes of the picture.
    public fun picture(reply: JsonElement?): Picture {
        reply.text("base64")?.let { return Picture("data:${reply.text("mimeType") ?: "image/jpeg"};base64,$it") }
        val url = reply?.let(::address) ?: unreadable("The source gave no picture for the page")
        return Picture(url, reply.headersOfPictures())
    }

    public fun videos(reply: JsonElement?): List<Video> {
        val list = reply as? JsonArray ?: unreadable("The source gave no list of videos")
        return list.mapNotNull { item ->
            Video(
                url = item.text("url") ?: return@mapNotNull null,
                quality = item.text("quality"),
                headers = item.at("headers").headers(),
                server = item.text("server"),
                type = item.text("type")?.lowercase(),
                subtitles = tracks(item.at("subtitles")),
                audio = tracks(item.at("audio")),
                intro = span(item.at("intro")),
                outro = span(item.at("outro")),
                hlsKey = item.text("hlsKey"),
            )
        }
    }

    private fun chapter(item: JsonElement, now: Long): Chapter? {
        val id = item.text("id", "chapterId") ?: return null
        val given = plain(item.text("name", "title").orEmpty())
        // The format writes a lock at the end of the name, which is a fact about the chapter and not part of its name.
        val note = LockNote.find(given)
        val name = if (note == null) given else given.removeRange(note.range).trim()
        return Chapter(
            id = id,
            name = name,
            number = item.number("number") ?: item.number("chapNum") ?: AnyNumber.find(name)?.value?.toDoubleOrNull(),
            volume = item.text("volume"),
            group = item.text("group")?.let(::plain),
            language = item.text("language"),
            time = item.at("time").time(),
            locked = note != null || item.flag("isLocked") || item.flag("locked") || LockWord.containsMatchIn(name),
            opensAt = item.at("unlockAt").time() ?: item.at("unlocksAt").time() ?: note?.let { wait(it.groupValues[1]) }?.let { now + it },
            season = item.text("season"),
            seasonName = item.text("seasonName")?.let(::plain),
            seasonCover = item.text("seasonCover"),
            picture = item.text("thumbnail")?.takeIf { Address.containsMatchIn(it) },
        )
    }

    // How long the words of a lock mean, such as 5h 3m, in milliseconds.
    private fun wait(words: String): Long? {
        if (words.trim().equals("moments", ignoreCase = true)) return 0
        val parts = Stretch.findAll(words).toList().ifEmpty { return null }
        return parts.sumOf { part ->
            val minutes = when (part.groupValues[2].lowercase()) {
                "d" -> 24 * 60L
                "h" -> 60L
                else -> 1L
            }
            (part.groupValues[1].toLongOrNull() ?: 0) * minutes * 60_000
        }
    }

    private fun address(page: JsonElement): String? {
        val given = if (page is JsonPrimitive) page.asText()?.takeIf { page.isString } else page.text("url", "uri")
        return given?.takeIf { Address.containsMatchIn(it) }
    }

    private fun descramble(rule: JsonElement?): Descramble? {
        val columns = rule.number("cols")?.toInt() ?: return null
        val rows = rule.number("rows")?.toInt() ?: return null
        val order = rule.at("order").items().mapNotNull { it.asText()?.toDoubleOrNull()?.toInt() }
        return Descramble(columns, rows, order).takeIf { columns > 0 && rows > 0 && order.size == columns * rows }
    }

    private fun tracks(given: JsonElement?): List<Track> = given.items().mapNotNull { item ->
        val url = item.text("url") ?: return@mapNotNull null
        val language = item.text("language")
        Track(url, item.text("label") ?: language.orEmpty(), language, item.text("format")?.lowercase(), item.number("offset")?.toLong() ?: 0)
    }

    private fun span(given: JsonElement?): Span? {
        val start = given.number("start")?.toLong() ?: return null
        val end = given.number("end")?.toLong() ?: return null
        return Span(start, end).takeIf { end > start }
    }
}
