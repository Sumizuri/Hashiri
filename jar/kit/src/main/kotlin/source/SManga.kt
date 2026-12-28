@file:Suppress("PackageDirectoryMismatch", "PropertyName")

package eu.kanade.tachiyomi.source.model

import kotlinx.serialization.json.JsonObject

public interface SManga {
    public var url: String
    public var title: String
    public var altTitles: List<String>
    public var thumbnail_url: String?
    public var banner: String?
    public var artist: String?
    public var author: String?
    public var status: Int
    public var language: String?
    public var originalLanguage: String?
    public var contentRating: ContentRating?
    public var rating: Rating?
    public var description: String?
    public var genre: String?
    public var genres: List<String>
    public var externalLinks: List<ExternalLink>
    public var extraInfo: List<ExtraInfo>
    public var trackers: Map<Tracker, String>
    public var stats: Stats
    public var readingMode: ReadingMode?
    public var update_strategy: UpdateStrategy
    public var memo: JsonObject
    public var initialized: Boolean

    public class Rating(public val score: Int, public val votes: Int? = null)

    public class ExternalLink(public val label: String, public val url: String, public val language: String? = null)

    public class ExtraInfo(public val label: String, public val value: String)

    public enum class Tracker {
        AniList, Bangumi, Comick, Hikka, Kitsu, MangaBaka, MangaUpdates, MyAnimeList, Shikimori, AnimePlanet, NovelUpdates,
    }

    public data class Stats(val views: Long? = null, val likes: Long? = null, val followers: Long? = null)

    public enum class ContentRating { Everyone, Teen, Mature, Adults }

    public enum class ReadingMode { RightToLeft, LeftToRight, LongStrip }

    public companion object {
        public const val UNKNOWN: Int = 0
        public const val ONGOING: Int = 1
        public const val COMPLETED: Int = 2
        public const val LICENSED: Int = 3
        public const val PUBLISHING_FINISHED: Int = 4
        public const val CANCELLED: Int = 5
        public const val ON_HIATUS: Int = 6
        public const val DROPPED: Int = 7
        public const val UPCOMING: Int = 8

        public fun create(): SManga = KitManga()
    }
}

internal class KitManga : SManga {
    override var url: String = ""
    override var title: String = ""
    override var altTitles: List<String> = emptyList()
    override var thumbnail_url: String? = null
    override var banner: String? = null
    override var artist: String? = null
    override var author: String? = null
    override var status: Int = 0
    override var language: String? = null
    override var originalLanguage: String? = null
    override var contentRating: SManga.ContentRating? = null
    override var rating: SManga.Rating? = null
    override var description: String? = null
    override var genres: List<String> = emptyList()
    override var genre: String?
        get() = genres.takeIf { it.isNotEmpty() }?.joinToString(", ")
        set(value) {
            genres = value.orEmpty().split(",").map { it.trim() }.filter { it.isNotEmpty() }
        }
    override var externalLinks: List<SManga.ExternalLink> = emptyList()
    override var extraInfo: List<SManga.ExtraInfo> = emptyList()
    override var trackers: Map<SManga.Tracker, String> = emptyMap()
    override var stats: SManga.Stats = SManga.Stats()
    override var readingMode: SManga.ReadingMode? = null
    override var update_strategy: UpdateStrategy = UpdateStrategy.ALWAYS_UPDATE
    override var memo: JsonObject = JsonObject(emptyMap())
    override var initialized: Boolean = false
}
