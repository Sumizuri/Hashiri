@file:Suppress("PackageDirectoryMismatch")

package eu.kanade.tachiyomi.source.model

import android.net.Uri

public class MangasPage(public val mangas: List<SManga>, public val hasNextPage: Boolean) {
    public operator fun component1(): List<SManga> = mangas

    public operator fun component2(): Boolean = hasNextPage
}

public class Page(public val index: Int, public val url: String = "", public var imageUrl: String? = null, public var uri: Uri? = null) {
    public constructor() : this(0)

    public constructor(url: String, imageUrl: String?, musicKey: String?) : this(0, url, imageUrl) {
        this.musicKey = musicKey
    }

    public var musicKey: String? = null
}

public enum class UpdateStrategy {
    ALWAYS_UPDATE,
    ONLY_FETCH_ONCE,
}

// The answer may still have to be asked for, so each part is a question.
public class SMangaUpdate(
    public val manga: suspend () -> SManga,
    public val chapters: suspend () -> List<SChapter>,
    public val related: (suspend () -> List<SManga>)? = null,
) {
    public constructor(manga: SManga, chapters: List<SChapter>, related: List<SManga>? = null) :
        this({ manga }, { chapters }, related?.let { list -> suspend { list } })

    public constructor(manga: SManga, chapters: suspend () -> List<SChapter>, related: (suspend () -> List<SManga>)? = null) :
        this({ manga }, chapters, related)

    public constructor(manga: SManga, chapters: List<SChapter>) : this({ manga }, { chapters })
}
