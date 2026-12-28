package com.notakari.hashiri.kit

import android.content.Context
import androidx.preference.EditTextPreference
import androidx.preference.ListPreference
import androidx.preference.MultiSelectListPreference
import androidx.preference.Preference
import androidx.preference.PreferenceScreen
import androidx.preference.TwoStatePreference
import eu.kanade.tachiyomi.source.ConfigurableSource
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.InjektFactory

// The settings a source describes for its screen, as the fields an app shows.
internal object SettingsList {
    fun written(source: ConfigurableSource): JsonArray {
        val context = (Injekt as InjektFactory).getInstance<Context>(Context::class.java)
        val screen = PreferenceScreen(context)
        source.setupPreferenceScreen(screen)
        return JsonArray(screen.all.filter { it.visible && it.getKey() != null }.mapNotNull(::field))
    }

    private fun field(from: Preference): JsonObject? {
        val kind = when (from) {
            is ListPreference -> "select"
            is MultiSelectListPreference -> "multiSelect"
            is TwoStatePreference -> "toggle"
            is EditTextPreference -> "text"
            else -> return null
        }
        return buildJsonObject {
            put("type", kind)
            put("key", from.getKey())
            put("label", from.getTitle()?.toString() ?: from.getKey())
            value(from.default)?.let { put("default", it) }
            when (from) {
                is ListPreference -> put("options", options(from.getEntryValues(), from.getEntries()))
                is MultiSelectListPreference -> put("options", options(from.getEntryValues(), from.getEntries()))
                is EditTextPreference -> from.getSummary()?.let { put("placeholder", it.toString()) }
            }
        }
    }

    private fun value(given: Any?): JsonElement? = when (given) {
        null -> null
        is Boolean -> JsonPrimitive(given)
        is Set<*> -> JsonArray(given.map { JsonPrimitive(it.toString()) })
        else -> JsonPrimitive(given.toString())
    }

    private fun options(values: Array<CharSequence>, names: Array<CharSequence>) = JsonArray(
        values.mapIndexed { at, value ->
            buildJsonObject {
                put("value", value.toString())
                put("label", (names.getOrNull(at) ?: value).toString())
            }
        },
    )
}
