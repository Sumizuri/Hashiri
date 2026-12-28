package com.notakari.hashiri.source

import com.notakari.hashiri.repo.SourceEntry
import com.notakari.hashiri.runtime.EngineOptions
import com.notakari.hashiri.runtime.SourceMethods
import com.notakari.hashiri.runtime.SourceRuntime

// What a source is made of. Whatever it is, once started it answers in the Inkstone format.
public interface SourceBody {
    // Whether its entry comes from a repository, with the hosts and settings the source should keep to.
    public val hasEntry: Boolean get() = true

    // Starts it, or throws a SourceLoadException with the reason.
    public suspend fun start(entry: SourceEntry, options: EngineOptions): SourceMethods
}

// The text of an Inkstone file.
public class ScriptBody(public val code: String) : SourceBody {
    override suspend fun start(entry: SourceEntry, options: EngineOptions): SourceMethods = SourceRuntime.load(entry.id, code, entry.hosts, options)
}
