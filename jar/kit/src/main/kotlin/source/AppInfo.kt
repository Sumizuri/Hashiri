@file:Suppress("PackageDirectoryMismatch")

package eu.kanade.tachiyomi

import eu.kanade.tachiyomi.source.model.SManga

public object AppInfo {
    public fun getVersionCode(): Int = 1

    public fun getVersionName(): String = "0.1.0"

    public fun getMaxContentRating(): SManga.ContentRating = SManga.ContentRating.Adults
}
