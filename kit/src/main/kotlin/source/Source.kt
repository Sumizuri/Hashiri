@file:Suppress("PackageDirectoryMismatch")

package eu.kanade.tachiyomi.source

import androidx.preference.PreferenceScreen
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.MangasPage
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.source.model.SMangaUpdate

public interface Source {
    public val id: Long
    public val name: String
    public val language: String
    public val supportsLatest: Boolean

    public fun getFilterList(): FilterList = FilterList()

    public suspend fun getPopularManga(page: Int): MangasPage

    public suspend fun getLatestUpdates(page: Int): MangasPage

    public suspend fun getSearchManga(page: Int, query: String, filters: FilterList): MangasPage

    public suspend fun getMangaUpdate(manga: SManga, chapters: List<SChapter>, fetchDetails: Boolean, fetchChapters: Boolean): SMangaUpdate

    public suspend fun getPageList(chapter: SChapter): List<Page>
}

public interface CatalogueSource : Source {
    public val lang: String
    override val language: String get() = lang
}

public interface SourceFactory {
    public fun createSources(): List<Source>
}

public interface ConfigurableSource {
    public fun setupPreferenceScreen(screen: PreferenceScreen)
}

public interface UnmeteredSource

public interface ResolvableSource {
    public fun isResolvable(url: String): Boolean

    public suspend fun resolve(url: String): Resource?

    public sealed interface Resource {
        public class Manga(public val manga: SManga, public val chapter: SChapter? = null) : Resource
    }
}

public interface SourceMigrator {
    public val sourceId: Long
    public val fromSourceIds: Set<Long> get() = emptySet()
    public val version: Int

    public suspend fun migrate(entries: List<Entry>): List<Entry>

    public class Entry(public val sourceId: Long, public val manga: SManga)
}

public interface SourceMigrators {
    public operator fun invoke(): List<SourceMigrator>
}
