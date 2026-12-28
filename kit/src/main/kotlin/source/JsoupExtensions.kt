@file:JvmName("JsoupExtensionsKt")
@file:Suppress("PackageDirectoryMismatch")

package eu.kanade.tachiyomi.util

import okhttp3.Response
import org.jsoup.Jsoup
import org.jsoup.nodes.Document

public fun Response.asJsoup(html: String? = null): Document = Jsoup.parse(html ?: body.string(), request.url.toString())
