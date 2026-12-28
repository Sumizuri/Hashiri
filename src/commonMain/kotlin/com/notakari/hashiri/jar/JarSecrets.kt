package com.notakari.hashiri.jar

// Work with keys, done by what the system has built in. The parts that go in depend on the job.
internal expect object JarSecrets {
    // A failure is thrown as SecretFailure, with the Java failure it stands for.
    fun run(job: String, name: String, parts: List<ByteArray?>): ByteArray
}

internal class SecretFailure(val kind: String, message: String) : Exception(message)
