package com.notakari.hashiri.runtime

// A library cannot carry loose files on iPhone, so the build writes them into the code.
internal actual fun readEngineFile(name: String): String =
    EngineText[name]?.joinToString("") ?: error("The engine file $name is missing from the build")
