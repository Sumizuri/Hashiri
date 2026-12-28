rootProject.name = "hashiri"

pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
        google()
    }
}

// Lets Gradle fetch the Java 21 the build asks for.
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
        google()
    }
}

// The part that runs extensions made of Java code. An app that does not want it leaves it out and carries none of it.
include(":hashiri-jar", ":hashiri-jar:kit")
project(":hashiri-jar").projectDir = file("jar")
project(":hashiri-jar:kit").projectDir = file("jar/kit")
