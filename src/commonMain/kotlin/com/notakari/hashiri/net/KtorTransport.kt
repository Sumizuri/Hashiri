package com.notakari.hashiri.net

import io.ktor.client.HttpClient
import io.ktor.client.request.headers
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.statement.readRawBytes
import io.ktor.http.HttpMethod
import io.ktor.http.content.ByteArrayContent
import io.ktor.http.content.TextContent
import io.ktor.http.ContentType

// The default network: one hop per request, cookies kept per transport, no redirects followed.
public class KtorTransport(private val client: HttpClient = defaultClient()) : Transport, AutoCloseable {
    override suspend fun send(request: HttpRequest): RawResponse {
        val response = client.request(request.url) {
            method = HttpMethod.parse(request.method)
            headers {
                request.headers.forEach { (name, value) ->
                    if (!name.equals("content-type", true) && !name.equals("content-length", true)) append(name, value)
                }
            }
            val type = request.headers.entries.firstOrNull { it.key.equals("content-type", true) }?.value
                ?.let { runCatching { ContentType.parse(it) }.getOrNull() }
            when {
                request.bytes != null -> setBody(ByteArrayContent(request.bytes, type))
                request.body != null -> setBody(TextContent(request.body, type ?: ContentType.Text.Plain))
            }
        }
        val headers = response.headers.entries().associate { (name, values) -> name.lowercase() to values.joinToString(", ") }
        return RawResponse(response.status.value, headers, response.readRawBytes())
    }

    override fun close() {
        client.close()
    }

    public companion object {
        public fun defaultClient(): HttpClient = platformClient()
    }
}

// The client of the system, which follows no redirects by itself and keeps cookies while it lives.
internal expect fun platformClient(): HttpClient
