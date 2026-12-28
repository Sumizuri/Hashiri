package com.notakari.hashiri.jar

import com.notakari.hashiri.repo.SourceEntry
import com.notakari.hashiri.runtime.EngineOptions
import com.notakari.hashiri.runtime.SourceMethods
import com.notakari.hashiri.source.SourceBody

// A place for things that are quick to read and slow to make, such as extensions that are already translated.
// What comes back runs as code, so it has to be a place only the app itself can write to.
public interface Shelf {
    public suspend fun read(name: String): ByteArray?

    public suspend fun write(name: String, bytes: ByteArray)
}

// How extensions run, beside the options every source has.
public data class JarOptions(
    // Opens their pictures. Null means what the system has.
    val pictures: PictureTool? = null,
    // Keeps translated code for the next start. Null means it is translated again every time.
    val shelf: Shelf? = null,
    // Refuses a JAR that is not signed by a key the app trusts, or that was changed since. Off runs any JAR, so only the user should turn it off.
    val check: Boolean = true,
)

// An extension made of Java code, with the fingerprints it may be signed with.
public class JarBody(
    public val jar: ByteArray,
    public val signers: Set<String>,
    public val how: JarOptions = JarOptions(),
) : SourceBody {
    override val hasEntry: Boolean get() = false

    override suspend fun start(entry: SourceEntry, options: EngineOptions): SourceMethods = JarMethods.start(entry, this, options)
}
