package com.notakari.hashiri.source

import com.notakari.hashiri.repo.SettingField
import com.notakari.hashiri.repo.SourceEntry

// What a source can do beyond lists, details and chapters.
public data class Abilities(
    val tags: Boolean = false,
    val orders: Boolean = false,
    val videos: Boolean = false,
    val lateDates: Boolean = false,
    // Comics and novels are asked for apart.
    val bothMediums: Boolean = false,
    // A search can leave tags out.
    val leavesOut: Boolean = false,
)

// One setting of a source with the value it has now, as text.
public data class SourceSetting(val field: SettingField, val value: String?)

// What an app talks to. Hashiri makes these from Inkstone files, and an app can add its own kind beside them.
public interface Source : AutoCloseable {
    public val entry: SourceEntry
    public val abilities: Abilities

    // The lists to browse, never empty.
    public suspend fun feeds(): Answer<List<Feed>>

    // One page of a list. The key is the next one of the page before, or null for the first page.
    public suspend fun browse(feed: Feed, after: PageKey? = null, medium: Medium? = null): Answer<TitlePage>

    public suspend fun search(search: Search, after: PageKey? = null, medium: Medium? = null): Answer<TitlePage>

    public suspend fun filters(): Answer<Filters>

    public suspend fun details(titleId: String): Answer<Title>

    public suspend fun chapters(titleId: String): Answer<List<Chapter>>

    // One round of dates for chapters listed without them. It is asked again while some are left.
    public suspend fun dates(titleId: String): Answer<ChapterDates>

    public suspend fun read(titleId: String, chapterId: String): Answer<Content>

    // The picture of a page that came without one.
    public suspend fun picture(titleId: String, chapterId: String, page: Page): Answer<Picture>

    public suspend fun videos(titleId: String, chapterId: String): Answer<List<Video>>

    public fun settings(): List<SourceSetting>
}
