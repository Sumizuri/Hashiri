@file:Suppress("PackageDirectoryMismatch")

package eu.kanade.tachiyomi.source.online

import eu.kanade.tachiyomi.network.GET
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.source.CatalogueSource
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import java.security.MessageDigest
import okhttp3.Headers
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import uy.kohesive.injekt.Injekt

public abstract class HttpSource : CatalogueSource {
    protected val network: NetworkHelper by lazy { Injekt.getInstance(NetworkHelper::class.java) }

    public abstract val baseUrl: String

    public open fun getHomeUrl(): String = baseUrl

    public open val versionId: Int get() = 1

    // Every app makes the same number from the name, the language and the version, so libraries can move between them.
    override val id: Long by lazy {
        val sum = MessageDigest.getInstance("MD5").digest("${name.lowercase()}/$language/$versionId".toByteArray())
        (0..7).fold(0L) { all, i -> all shl 8 or (sum[i].toLong() and 0xff) } and Long.MAX_VALUE
    }

    public val headers: Headers by lazy { headersBuilder().build() }

    public open val client: OkHttpClient get() = network.client

    protected open fun headersBuilder(): Headers.Builder = Headers.Builder().add("User-Agent", network.defaultUserAgentProvider())

    override fun toString(): String = "$name (${language.uppercase()})"

    public open suspend fun getImageUrl(page: Page): String = throw UnsupportedOperationException("This source gives no address for a page")

    protected open fun imageRequest(page: Page): Request = GET(page.imageUrl!!, headers)

    protected open suspend fun musicRequest(page: Page): Request = GET(page.musicKey!!, headers)

    public fun SChapter.setUrlWithoutDomain(url: String) {
        this.url = pathOf(url)
    }

    public fun SManga.setUrlWithoutDomain(url: String) {
        this.url = pathOf(url)
    }

    private fun pathOf(address: String): String {
        val url = address.replace(" ", "%20").toHttpUrlOrNull() ?: return address
        return url.encodedPath + (url.encodedQuery?.let { "?$it" } ?: "") + (url.encodedFragment?.let { "#$it" } ?: "")
    }

    public open fun getMangaUrl(manga: SManga): String = baseUrl + manga.url

    public open fun getChapterUrl(chapter: SChapter): String = baseUrl + chapter.url

    override fun getFilterList(): FilterList = FilterList()

    // The app asks for pictures through here, as the two methods above are closed to it.
    internal fun pictureRequest(page: Page): Request = imageRequest(page)
}
