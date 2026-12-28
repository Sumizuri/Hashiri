package com.notakari.hashiri.jar

// A library cannot carry loose files on iPhone, so the build writes them into the code.
internal actual fun readJarFile(name: String): String = JarText[name]?.joinToString("") ?: error("$name is missing from the build")
