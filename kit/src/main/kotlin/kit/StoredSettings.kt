package com.notakari.hashiri.kit

import android.content.SharedPreferences
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

// The settings of a source, kept by the app as one text for each name.
internal class StoredSettings private constructor(private val name: String) : SharedPreferences {
    private val values = LinkedHashMap<String, JsonElement>()
    private val listeners = ArrayList<SharedPreferences.OnSharedPreferenceChangeListener>()

    init {
        val saved = Host.setting(name)?.let { text -> runCatching { Json.parseToJsonElement(text).jsonObject }.getOrNull() }
        if (saved != null) values.putAll(saved)
    }

    override fun getAll(): Map<String, *> = values.mapValues { (_, value) ->
        when {
            value is JsonArray -> value.map { it.jsonPrimitive.content }.toSet()
            value !is JsonPrimitive -> null
            value.isString -> value.content
            else -> value.booleanOrNull ?: value.longOrNull ?: value.doubleOrNull
        }
    }

    // What the person picked in the app comes before what the extension kept by itself.
    private fun picked(key: String): String? = Host.setting("pick:$key")

    private fun plain(key: String) = values[key] as? JsonPrimitive

    override fun getString(key: String, default: String?): String? = picked(key) ?: plain(key)?.contentOrNull ?: default

    override fun getStringSet(key: String, default: Set<String>?): Set<String>? =
        picked(key)?.let(::several) ?: (values[key] as? JsonArray)?.map { it.jsonPrimitive.content }?.toSet() ?: default

    override fun getInt(key: String, default: Int): Int = picked(key)?.toIntOrNull() ?: plain(key)?.longOrNull?.toInt() ?: default

    override fun getLong(key: String, default: Long): Long = picked(key)?.toLongOrNull() ?: plain(key)?.longOrNull ?: default

    override fun getFloat(key: String, default: Float): Float = picked(key)?.toFloatOrNull() ?: plain(key)?.doubleOrNull?.toFloat() ?: default

    override fun getBoolean(key: String, default: Boolean): Boolean = picked(key)?.toBooleanStrictOrNull() ?: plain(key)?.booleanOrNull ?: default

    override fun contains(key: String): Boolean = key in values || picked(key) != null

    // An app hands several values over as a JSON list or with commas between them.
    private fun several(text: String): Set<String> =
        if (text.startsWith("[")) Json.parseToJsonElement(text).jsonArray.map { it.jsonPrimitive.content }.toSet()
        else text.split(",").filter { it.isNotEmpty() }.toSet()

    override fun edit(): SharedPreferences.Editor = Changes()

    override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        listeners += listener
    }

    override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        listeners -= listener
    }

    private inner class Changes : SharedPreferences.Editor {
        private val waiting = LinkedHashMap<String, JsonElement?>()
        private var empty = false

        private fun put(key: String, value: JsonElement?): SharedPreferences.Editor = apply { waiting[key] = value }

        override fun putString(key: String, value: String?): SharedPreferences.Editor = put(key, value?.let(::JsonPrimitive))

        override fun putStringSet(key: String, value: Set<String>?): SharedPreferences.Editor =
            put(key, value?.let { set -> JsonArray(set.map(::JsonPrimitive)) })

        override fun putInt(key: String, value: Int): SharedPreferences.Editor = put(key, JsonPrimitive(value))

        override fun putLong(key: String, value: Long): SharedPreferences.Editor = put(key, JsonPrimitive(value))

        override fun putFloat(key: String, value: Float): SharedPreferences.Editor = put(key, JsonPrimitive(value))

        override fun putBoolean(key: String, value: Boolean): SharedPreferences.Editor = put(key, JsonPrimitive(value))

        override fun remove(key: String): SharedPreferences.Editor = put(key, null)

        override fun clear(): SharedPreferences.Editor = apply { empty = true }

        override fun commit(): Boolean {
            if (empty) values.clear()
            for ((key, value) in waiting) if (value == null) values.remove(key) else values[key] = value
            Host.keep(name, JsonObject(values).toString())
            for (listener in listeners.toList()) waiting.keys.forEach { listener.onSharedPreferenceChanged(this@StoredSettings, it) }
            waiting.clear()
            empty = false
            return true
        }

        override fun apply() {
            commit()
        }
    }

    companion object {
        private val open = HashMap<String, StoredSettings>()

        fun of(name: String): StoredSettings = open.getOrPut(name) { StoredSettings(name) }
    }
}
