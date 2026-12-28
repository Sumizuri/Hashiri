package com.notakari.hashiri.kit

import eu.kanade.tachiyomi.source.model.Filter
import eu.kanade.tachiyomi.source.model.FilterList
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

// Tells the app what a search can be narrowed by, and sets what the person picked. Each choice is named by its place in the list.
internal object Choices {
    fun written(filters: FilterList): JsonObject {
        val groups = ArrayList<JsonObject>()
        val loose = ArrayList<JsonObject>()
        val orders = ArrayList<JsonObject>()
        filters.forEachIndexed { at, filter ->
            when (filter) {
                is Filter.Group<*> -> {
                    val tags = filter.state.mapIndexedNotNull { inner, one -> (one as? Filter<*>)?.takeIf(::ticks)?.let { tag("$at.$inner", it.name) } }
                    if (tags.isNotEmpty()) groups += group("$at", filter.name, tags, false)
                }
                is Filter.Select<*> -> groups += group("$at", filter.name, filter.values.mapIndexed { value, name -> tag("$at=$value", name.toString()) }, true)
                is Filter.Sort -> filter.values.forEachIndexed { value, name ->
                    orders += tag("$at=$value", name)
                    orders += tag("$at=$value up", "$name, other way round")
                }
                else -> if (ticks(filter)) loose += tag("$at", filter.name)
            }
        }
        return buildJsonObject {
            put("tags", JsonArray(loose + groups))
            put("orders", JsonArray(orders))
        }
    }

    fun pick(filters: FilterList, wanted: List<String>, unwanted: List<String>, order: String?) {
        for (id in wanted) set(filters, id, true)
        for (id in unwanted) set(filters, id, false)
        if (!order.isNullOrEmpty()) set(filters, order, true)
    }

    private fun ticks(filter: Filter<*>) = filter is Filter.CheckBox || filter is Filter.TriState

    private fun set(filters: FilterList, id: String, on: Boolean) {
        val place = id.substringBefore('=').split('.')
        val outer = place[0].toIntOrNull()?.let(filters::getOrNull) ?: return
        val filter = if (place.size == 1) outer else (outer as? Filter.Group<*>)?.state?.getOrNull(place[1].toIntOrNull() ?: return) ?: return
        val value = id.substringAfter('=', "").removeSuffix(" up").toIntOrNull()
        when (filter) {
            is Filter.CheckBox -> filter.state = on
            is Filter.TriState -> filter.state = if (on) Filter.TriState.STATE_INCLUDE else Filter.TriState.STATE_EXCLUDE
            is Filter.Select<*> -> if (on && value != null && value in filter.values.indices) filter.state = value
            is Filter.Sort -> if (value != null && value in filter.values.indices) filter.state = Filter.Sort.Selection(value, id.endsWith(" up"))
            else -> {}
        }
    }

    private fun tag(id: String, label: String) = buildJsonObject {
        put("id", id)
        put("label", label)
    }

    private fun group(id: String, name: String, tags: List<JsonObject>, single: Boolean) = buildJsonObject {
        put("id", id)
        put("label", name)
        put("single", JsonPrimitive(single))
        put("tags", JsonArray(tags))
    }
}
