import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.plugin.KotlinPlatformType

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.kotlinJvm) apply false
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.kotlinSerialization)
}

allprojects {
    group = "com.notakari"
    version = "0.2.0"
}

// Writes the engine files as Kotlin text for iPhone, in pieces, as one very long text is hard on the compiler.
val writeEngineText = tasks.register("writeEngineText") {
    val from = layout.projectDirectory.dir("src/jvmSharedMain/resources/hashiri")
    val into = layout.buildDirectory.dir("generated/engineText")
    inputs.dir(from)
    outputs.dir(into)
    doLast {
        // A letter the way Kotlin source writes it. It is made in here, as a build that is kept for the next time can not hold a function of this file.
        val written = { letter: Char ->
            when (letter) {
                '\\', '"', '$' -> "\\$letter"
                in ' '..'~' -> letter.toString()
                else -> "\\u" + letter.code.toString(16).padStart(4, '0')
            }
        }
        val files = from.asFile.listFiles { file -> file.extension == "js" }.orEmpty().sortedBy { it.name }
        val text = files.joinToString(",\n") { file ->
            val pieces = file.readText().replace("\r\n", "\n").chunked(8000) { piece ->
                "        \"" + piece.map(written).joinToString("") + "\""
            }
            "    \"${file.name}\" to listOf(\n${pieces.joinToString(",\n")},\n    )"
        }
        val out = into.get().file("com/notakari/hashiri/runtime/EngineText.kt").asFile
        out.parentFile.mkdirs()
        out.writeText("package com.notakari.hashiri.runtime\n\ninternal val EngineText: Map<String, List<String>> = mapOf(\n$text,\n)\n")
    }
}

kotlin {
    jvmToolchain(21)
    jvm()
    iosArm64()
    iosSimulatorArm64()
    explicitApi()
    compilerOptions {
        freeCompilerArgs.add("-Xexpect-actual-classes")
        optIn.add("com.notakari.hashiri.HashiriParts")
    }

    // The desktop and Android both run on Java, so files, network and text reading are written once in jvmSharedMain.
    @OptIn(ExperimentalKotlinGradlePluginApi::class)
    applyDefaultHierarchyTemplate {
        common {
            group("jvmShared") {
                withJvm()
                withCompilations { it.target.platformType == KotlinPlatformType.androidJvm }
            }
        }
    }

    android {
        namespace = "com.notakari.hashiri"
        compileSdk {
            version = release(libs.versions.android.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
            }
        }
        minSdk = libs.versions.android.minSdk.get().toInt()
        compilerOptions {
            jvmTarget = JvmTarget.JVM_11
        }
    }

    sourceSets {
        commonMain.dependencies {
            api(libs.kotlinx.coroutinesCore)
            api(libs.kotlinx.serialization.json)
            api(libs.ktor.client.core)
            implementation(libs.quickjs)
        }
        getByName("jvmSharedMain").dependencies {
            implementation(libs.ktor.client.okhttp)
        }
        iosMain {
            kotlin.srcDir(writeEngineText)
            dependencies {
                implementation(libs.ktor.client.darwin)
            }
        }
        androidMain.dependencies {
            implementation(libs.androidx.webkit)
            implementation(libs.kotlinx.coroutinesAndroid)
        }
    }
}
