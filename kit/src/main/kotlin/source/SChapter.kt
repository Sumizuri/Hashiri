@file:Suppress("PackageDirectoryMismatch", "PropertyName")

package eu.kanade.tachiyomi.source.model

import kotlin.time.Instant
import kotlinx.serialization.json.JsonObject

public interface SChapter {
    public var url: String
    public var name: String
    public var date_upload: Long
    public var chapter_number: Float
    public var number: String?
    public var volume: String?
    public var language: String?
    public var scanlator: String?
    public var scanlators: List<String>
    public var note: String?
    public var thumbnail: Thumbnail?
    public var contentAccess: ContentAccess
    public var stats: Stats
    public var hasMusic: Boolean
    public var memo: JsonObject

    public class Thumbnail(public val url: String, public val aspectRatio: Double)

    public data class Stats(val views: Long? = null, val likes: Long? = null)

    public sealed interface ContentAccess {
        public data object Open : ContentAccess

        public data object Unlocked : ContentAccess

        public data object Locked : ContentAccess

        public data class Scheduled(val unlockAt: Instant) : ContentAccess
    }

    public companion object {
        public fun create(): SChapter = KitChapter()
    }
}

internal class KitChapter : SChapter {
    override var url: String = ""
    override var name: String = ""
    override var date_upload: Long = 0
    override var chapter_number: Float = -1f
    override var number: String? = null
    override var volume: String? = null
    override var language: String? = null
    override var scanlators: List<String> = emptyList()
    override var scanlator: String?
        get() = scanlators.takeIf { it.isNotEmpty() }?.joinToString(", ")
        set(value) {
            scanlators = listOfNotNull(value?.takeIf { it.isNotBlank() })
        }
    override var note: String? = null
    override var thumbnail: SChapter.Thumbnail? = null
    override var contentAccess: SChapter.ContentAccess = SChapter.ContentAccess.Open
    override var stats: SChapter.Stats = SChapter.Stats()
    override var hasMusic: Boolean = false
    override var memo: JsonObject = JsonObject(emptyMap())
}
