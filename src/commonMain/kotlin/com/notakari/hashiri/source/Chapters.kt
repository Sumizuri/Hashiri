package com.notakari.hashiri.source

// A chapter of a title, or an episode. Times are in milliseconds.
public data class Chapter(
    val id: String,
    val name: String,
    val number: Double? = null,
    val volume: String? = null,
    val group: String? = null,
    val language: String? = null,
    val time: Long? = null,
    val locked: Boolean = false,
    // When a locked chapter opens by itself, if the source says so.
    val opensAt: Long? = null,
    val season: String? = null,
    val seasonName: String? = null,
    val seasonCover: String? = null,
    val picture: String? = null,
)

// Dates that came after the chapter list, by chapter id, and how many the source still has to look up.
public data class ChapterDates(val dates: Map<String, Long>, val left: Int)

// How the pieces of a mixed up page go back in order.
public data class Descramble(val columns: Int, val rows: Int, val order: List<Int>)

// One page, by its place in the chapter. Without a picture the source hands it out alone, and the app asks for it when it is needed.
public data class Page(val index: Int, val picture: Picture?, val descramble: Descramble? = null)

// What a chapter holds: pictures, words, or one file that is the whole book.
public sealed interface Content {
    public data class Pages(val pages: List<Page>) : Content

    // The words as the source gave them, which may be HTML.
    public data class Prose(val parts: List<String>) : Content

    public data class Book(val url: String, val headers: Map<String, String> = emptyMap()) : Content
}

// Subtitles or a sound track. The offset is in milliseconds.
public data class Track(
    val url: String,
    val label: String = "",
    val language: String? = null,
    val format: String? = null,
    val offset: Long = 0,
)

// A stretch of a video, such as its intro.
public data class Span(val start: Long, val end: Long)

public data class Video(
    val url: String,
    val quality: String? = null,
    val headers: Map<String, String> = emptyMap(),
    val server: String? = null,
    val type: String? = null,
    val subtitles: List<Track> = emptyList(),
    val audio: List<Track> = emptyList(),
    val intro: Span? = null,
    val outro: Span? = null,
    val hlsKey: String? = null,
) {
    // The address is a page with a player on it and not the video itself.
    val isPlayerPage: Boolean get() = type == "embed"
}
