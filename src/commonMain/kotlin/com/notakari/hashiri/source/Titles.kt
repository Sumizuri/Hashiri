package com.notakari.hashiri.source

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

// A picture with the headers its site wants, so an app never has to look them up elsewhere.
public data class Picture(val url: String, val headers: Map<String, String> = emptyMap())

public enum class Status { Ongoing, Completed, Hiatus, Cancelled, Unknown }

// The half of a source that has both comics and novels.
public enum class Medium(public val key: String) { Comics("comics"), Novel("novel") }

// Another name of a title, with its language when the source says it.
public data class OtherName(val name: String, val language: String? = null)

// A genre or another label titles are found by.
public data class Tag(val id: String, val label: String)

// One person of a title. The feed is the list of their other titles, when the source has one.
public data class Person(
    val name: String,
    val picture: Picture? = null,
    val role: String? = null,
    val feed: Feed? = null,
)

// A title, as a list shows it or with all its details. What the source did not say is null or empty.
public data class Title(
    val id: String,
    val name: String,
    val cover: Picture? = null,
    val banner: Picture? = null,
    val otherNames: List<OtherName> = emptyList(),
    val author: String? = null,
    val about: String? = null,
    val status: Status = Status.Unknown,
    val rating: Double? = null,
    // The youngest age it is for, when the source rates each title.
    val age: Int? = null,
    val tags: List<Tag> = emptyList(),
    val webUrl: String? = null,
    val medium: Medium? = null,
    // The id the same title has when listed by volume.
    val volumesId: String? = null,
    val cast: List<Person> = emptyList(),
    val related: List<Title> = emptyList(),
)

public enum class FeedRole { Popular, Latest, Other }

// A list a source offers to browse.
public data class Feed(val id: String, val name: String, val role: FeedRole = FeedRole.Other)

// Where the next page of a list starts. Only the source knows what is in it, but it can be kept as text.
public class PageKey internal constructor(internal val value: JsonElement) {
    public val text: String get() = value.toString()

    override fun equals(other: Any?): Boolean = other is PageKey && other.value == value

    override fun hashCode(): Int = value.hashCode()

    override fun toString(): String = text

    public companion object {
        // Takes back a key that was kept as text, or null when the text is damaged.
        public fun of(text: String): PageKey? = runCatching { PageKey(Json.parseToJsonElement(text)) }.getOrNull()
    }
}

// One page of titles. Without a next key it is the last one.
public data class TitlePage(val titles: List<Title>, val next: PageKey? = null)

// What to look for. Tags are given by id.
public data class Search(
    val text: String = "",
    val tags: List<Tag> = emptyList(),
    val without: List<Tag> = emptyList(),
    val order: String? = null,
)

// A named group of tags. In a single one only one can be picked.
public data class TagGroup(val id: String, val name: String, val tags: List<Tag>, val single: Boolean = false)

// What a search can be narrowed by.
public data class Filters(val orders: List<Tag> = emptyList(), val groups: List<TagGroup> = emptyList())
