package com.notakari.hashiri.runtime

import com.notakari.hashiri.repo.SettingField
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

// Gives a source the default of a setting nobody has changed.
internal class WithDefaults(private val under: EngineHost, schema: List<SettingField>) : EngineHost by under {
    private val defaults = schema.mapNotNull { field -> field.key?.let { key -> text(field.default)?.let { key to it } } }.toMap()

    override fun setting(sourceId: String, key: String): String? = under.setting(sourceId, key) ?: defaults[key]

    private fun text(value: JsonElement?): String? = when (value) {
        null, is JsonNull -> null
        is JsonPrimitive -> value.contentOrNull
        else -> value.toString()
    }
}
