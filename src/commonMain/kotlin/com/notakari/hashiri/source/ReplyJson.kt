package com.notakari.hashiri.source

import com.notakari.hashiri.HashiriParts
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlin.time.Instant

// Small readers for the loose JSON sources give, where a number may be text and a field may be missing.
@HashiriParts
public fun JsonElement?.at(key: String): JsonElement? = (this as? JsonObject)?.get(key)?.takeIf { it !is JsonNull }

@HashiriParts
public fun JsonElement?.items(): List<JsonElement> = (this as? JsonArray).orEmpty()

internal fun JsonElement?.asText(): String? = (this as? JsonPrimitive)?.takeIf { it !is JsonNull }?.content?.takeIf { it.isNotBlank() }

@HashiriParts
public fun JsonElement?.text(vararg keys: String): String? = keys.firstNotNullOfOrNull { at(it).asText() }

internal fun JsonElement?.id(): String? = (at("id") as? JsonPrimitive)?.content

@HashiriParts
public fun JsonElement?.number(key: String): Double? = (at(key) as? JsonPrimitive)?.let { it.doubleOrNull ?: it.content.trim().toDoubleOrNull() }?.takeIf { it.isFinite() }

@HashiriParts
public fun JsonElement?.flag(key: String): Boolean = (at(key) as? JsonPrimitive)?.booleanOrNull == true

internal fun JsonElement?.headers(): Map<String, String> = (this as? JsonObject).orEmpty().mapNotNull { (name, value) -> value.asText()?.let { name to it } }.toMap()

// A time in milliseconds, given as a number or as a written date.
internal fun JsonElement?.time(): Long? {
    val value = asText() ?: return null
    value.toDoubleOrNull()?.let { return it.toLong().takeIf { time -> time > 0 } }
    return runCatching { Instant.parse(value).toEpochMilliseconds() }.getOrNull()
}

// Whether a source handed back something to ask the next page with. Nothing, false, 0 and an empty text all mean the end.
internal fun JsonElement?.means(): Boolean = when (this) {
    null, is JsonNull -> false
    is JsonPrimitive -> if (isString) content.isNotEmpty() else content != "false" && doubleOrNull != 0.0
    else -> true
}
