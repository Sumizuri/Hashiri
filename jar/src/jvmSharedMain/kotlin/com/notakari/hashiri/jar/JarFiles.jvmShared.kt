package com.notakari.hashiri.jar

internal actual fun readJarFile(name: String): String {
    val stream = JarBody::class.java.getResourceAsStream("/hashiri/$name") ?: error("$name is missing from the build")
    return stream.use { it.readBytes().decodeToString() }
}
