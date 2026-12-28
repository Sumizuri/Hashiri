@file:Suppress("PackageDirectoryMismatch", "UNCHECKED_CAST")

package uy.kohesive.injekt.api

import android.app.Application
import android.content.Context
import eu.kanade.tachiyomi.network.JavaScriptEngine
import eu.kanade.tachiyomi.network.NetworkHelper
import java.lang.reflect.Type
import kotlinx.serialization.json.Json
import kotlinx.serialization.protobuf.ProtoBuf

public interface TypeReference<T> {
    public val type: Type
}

// The machine fills in the type by reading the class that extends this one.
public abstract class FullTypeReference<T> protected constructor() : TypeReference<T> {
    override val type: Type get() = throw IllegalStateException()
}

public interface InjektFactory {
    public fun <R : Any> getInstance(forType: Type): R

    public fun <R : Any> getInstanceOrNull(forType: Type): R?

    public fun <R : Any> getInstanceOrElse(forType: Type, default: R): R

    public fun <R : Any> getInstanceOrElse(forType: Type, default: () -> R): R
}

@OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
public class InjektScope : InjektFactory {
    private val app by lazy { Application() }
    private val network by lazy { NetworkHelper(app) }
    private val json by lazy {
        Json {
            ignoreUnknownKeys = true
            explicitNulls = false
        }
    }

    override fun <R : Any> getInstance(forType: Type): R =
        getInstanceOrNull(forType) ?: throw IllegalStateException("No registered instance or factory for type $forType")

    override fun <R : Any> getInstanceOrNull(forType: Type): R? = when (forType) {
        Application::class.java, Context::class.java -> app
        NetworkHelper::class.java -> network
        Json::class.java -> json
        ProtoBuf::class.java -> ProtoBuf
        JavaScriptEngine::class.java -> JavaScriptEngine(app)
        else -> null
    } as R?

    override fun <R : Any> getInstanceOrElse(forType: Type, default: R): R = getInstanceOrNull(forType) ?: default

    override fun <R : Any> getInstanceOrElse(forType: Type, default: () -> R): R = getInstanceOrNull(forType) ?: default()
}
