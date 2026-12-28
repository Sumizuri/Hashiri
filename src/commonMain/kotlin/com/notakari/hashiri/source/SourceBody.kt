package com.notakari.hashiri.source

import com.notakari.hashiri.jar.JarMethods
import com.notakari.hashiri.repo.SourceEntry
import com.notakari.hashiri.runtime.EngineOptions
import com.notakari.hashiri.runtime.SourceMethods
import com.notakari.hashiri.runtime.SourceRuntime

// What a source is made of.
public sealed interface SourceBody {
    // The text of an Inkstone file.
    public class Script(public val code: String) : SourceBody

    // An extension in a JAR, with the fingerprints it may be signed with. It answers in the Inkstone format too.
    public class Extension(public val jar: ByteArray, public val signers: Set<String>) : SourceBody
}

// Starts a source, or throws a SourceLoadException with the reason.
internal suspend fun SourceBody.start(entry: SourceEntry, options: EngineOptions): SourceMethods = when (this) {
    is SourceBody.Script -> SourceRuntime.load(entry.id, code, entry.hosts, options)
    is SourceBody.Extension -> JarMethods.start(entry, this, options)
}
