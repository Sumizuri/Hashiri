package com.notakari.hashiri.runtime

import kotlinx.serialization.json.JsonElement

// The methods of a source by their names in the Inkstone format, whatever the source is made of.
public interface SourceMethods : AutoCloseable {
    public val methods: List<String>

    public val closed: Boolean

    // Calls one method with JSON arguments and reports what came back.
    public suspend fun call(method: String, args: List<JsonElement> = emptyList()): CallResult

    // Runs a line of JavaScript beside the source, for a console.
    public suspend fun evaluate(line: String): EvalResult
}
