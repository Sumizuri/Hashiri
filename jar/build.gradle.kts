import java.io.ByteArrayOutputStream
import java.util.zip.Deflater
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream
import javax.inject.Inject
import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.plugin.KotlinPlatformType
import org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile
import org.objectweb.asm.ClassReader
import org.objectweb.asm.ClassWriter
import org.objectweb.asm.tree.ClassNode

buildscript {
    dependencies {
        classpath(libs.asm.tree)
    }
}

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
}

// What the steps below need while they run is in classes of its own, as Gradle can not keep a step that reaches back into this file.
class Letters {
    // A letter the way Kotlin source writes it.
    fun written(letter: Char): String = when (letter) {
        '\\', '"', '$' -> "\\$letter"
        in ' '..'~' -> letter.toString()
        else -> "\\u" + letter.code.toString(16).padStart(4, '0')
    }
}

interface Archives {
    @get:Inject
    val operations: ArchiveOperations
}

// Writes the scripts of this part as Kotlin text for iPhone, in pieces, as one very long text is hard on the compiler.
val writeEngineText = tasks.register("writeEngineText") {
    val from = layout.projectDirectory.dir("src/jvmSharedMain/resources/hashiri")
    val into = layout.buildDirectory.dir("generated/engineText")
    inputs.dir(from)
    outputs.dir(into)
    doLast {
        val letters = Letters()
        val files = from.asFile.listFiles { file -> file.extension == "js" }.orEmpty().sortedBy { it.name }
        val text = files.joinToString(",\n") { file ->
            val pieces = file.readText().replace("\r\n", "\n").chunked(8000) { piece ->
                "        \"" + piece.map(letters::written).joinToString("") + "\""
            }
            "    \"${file.name}\" to listOf(\n${pieces.joinToString(",\n")},\n    )"
        }
        val out = into.get().file("com/notakari/hashiri/jar/JarText.kt").asFile
        out.parentFile.mkdirs()
        out.writeText("package com.notakari.hashiri.jar\n\ninternal val JarText: Map<String, List<String>> = mapOf(\n$text,\n)\n")
    }
}

// The small Java library written here, compiled as if it were part of Java itself.
val compileJavaBase = tasks.register<JavaCompile>("compileJavaBase") {
    val from = layout.projectDirectory.dir("javaBase/java")
    source(from)
    classpath = files()
    destinationDirectory = layout.buildDirectory.dir("javaBase")
    javaCompiler = javaToolchains.compilerFor { languageVersion = JavaLanguageVersion.of(21) }
    options.encoding = "UTF-8"
    options.compilerArgs.addAll(listOf("--patch-module", "java.base=${from.asFile.path}", "-g:none", "-nowarn"))
}

// The kit and the open source libraries extensions are built on.
val javaParts = configurations.create("javaParts") {
    isCanBeConsumed = false
    attributes {
        attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_RUNTIME))
        attribute(Category.CATEGORY_ATTRIBUTE, objects.named(Category.LIBRARY))
        attribute(LibraryElements.LIBRARY_ELEMENTS_ATTRIBUTE, objects.named(LibraryElements.JAR))
        attribute(KotlinPlatformType.attribute, KotlinPlatformType.jvm)
    }
}

dependencies {
    javaParts(project(":hashiri-jar:kit"))
}

// Puts all of it in one file. The kit and our own classes come first, and the first of two with the same name stays.
val packJavaParts = tasks.register<Zip>("packJavaParts") {
    archiveFileName = "all-parts.zip"
    destinationDirectory = layout.buildDirectory.dir("javaParts")
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    isPreserveFileTimestamps = false
    isReproducibleFileOrder = false
    includeEmptyDirs = false
    val own = project(":hashiri-jar:kit").tasks.named<Jar>("jar").flatMap { it.archiveFile }
    from(zipTree(own))
    from(compileJavaBase)
    val archives = objects.newInstance<Archives>().operations
    from(javaParts.elements.map { all -> all.map { archives.zipTree(it) } })
    include("**/*.class", "**/*.list")
    exclude("META-INF/**", "**/module-info.class")
}

class Slimmer {
    // The same class with only what the translator reads: no line numbers, notes, frames or lists of inner classes.
    fun slim(bytes: ByteArray): ByteArray {
        val node = ClassNode()
        ClassReader(bytes).accept(node, ClassReader.SKIP_DEBUG or ClassReader.SKIP_FRAMES)
        node.visibleAnnotations = null
        node.invisibleAnnotations = null
        node.visibleTypeAnnotations = null
        node.invisibleTypeAnnotations = null
        node.attrs = null
        node.innerClasses.clear()
        node.outerClass = null
        node.nestHostClass = null
        node.nestMembers = null
        node.permittedSubclasses = null
        for (field in node.fields) {
            field.signature = null
            field.visibleAnnotations = null
            field.invisibleAnnotations = null
            field.visibleTypeAnnotations = null
            field.invisibleTypeAnnotations = null
        }
        for (method in node.methods) {
            method.signature = null
            method.exceptions.clear()
            method.parameters = null
            method.annotationDefault = null
            method.visibleAnnotations = null
            method.invisibleAnnotations = null
            method.visibleTypeAnnotations = null
            method.invisibleTypeAnnotations = null
            method.visibleParameterAnnotations = null
            method.invisibleParameterAnnotations = null
            method.visibleLocalVariableAnnotations = null
            method.invisibleLocalVariableAnnotations = null
        }
        return ClassWriter(0).also(node::accept).toByteArray()
    }
}

// Puts files that look alike in blocks and packs each block as one, which makes the whole about a third of the size.
val slimJavaParts = tasks.register("slimJavaParts") {
    val from = packJavaParts.flatMap { it.archiveFile }
    val into = layout.buildDirectory.dir("generated/javaParts")
    val blockSize = 128 * 1024
    inputs.file(from)
    inputs.property("blockSize", blockSize)
    outputs.dir(into)
    doLast {
        val files = ZipFile(from.get().asFile).use { zip ->
            zip.entries().asSequence().sortedBy { it.name }.map { it.name to zip.getInputStream(it).readBytes() }.toList()
        }
        val slimmer = Slimmer()
        val names = ArrayList<String>()
        val blocks = ArrayList<ByteArrayOutputStream>()
        for ((name, bytes) in files) {
            val slim = if (name.endsWith(".class")) slimmer.slim(bytes) else bytes
            if (blocks.isEmpty() || blocks.last().size() > blockSize) blocks += ByteArrayOutputStream()
            names += "$name ${blocks.lastIndex} ${blocks.last().size()} ${slim.size}"
            blocks.last().write(slim)
        }
        val out = into.get().file("hashiri/java-parts.zip").asFile
        out.parentFile.mkdirs()
        ZipOutputStream(out.outputStream()).use { zip ->
            zip.setLevel(Deflater.BEST_COMPRESSION)
            fun put(name: String, bytes: ByteArray) {
                zip.putNextEntry(ZipEntry(name).apply { time = 0 })
                zip.write(bytes)
            }
            put("names", names.joinToString("\n").encodeToByteArray())
            blocks.forEachIndexed { at, block -> put("$at", block.toByteArray()) }
        }
    }
}

kotlin {
    jvmToolchain(21)
    // Turns the code nearly every extension uses into JavaScript that is ready to run, with the engine itself.
    jvm()
    val makeStarter = tasks.register<JavaExec>("makeStarter") {
        val main = jvm().compilations.getByName("main")
        val list = layout.projectDirectory.file("starter.txt")
        val out = layout.buildDirectory.file("generated/javaStarter/hashiri/java-starter.bin")
        val text = layout.projectDirectory.dir("src/jvmSharedMain/resources")
        val packed = slimJavaParts.map { it.outputs.files.singleFile }
        inputs.file(list)
        outputs.file(out)
        classpath(tasks.named<KotlinJvmCompile>("compileKotlinJvm").map { it.destinationDirectory }, main.compileDependencyFiles, text, packed)
        mainClass = "com.notakari.hashiri.jar.StarterKt"
        args(list.asFile.path, out.get().asFile.path)
    }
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
        namespace = "com.notakari.hashiri.jar"
        compileSdk {
            version = release(libs.versions.android.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
            }
        }
        minSdk = libs.versions.android.jarMinSdk.get().toInt()
        compilerOptions {
            jvmTarget = JvmTarget.JVM_11
        }
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":"))
            implementation(libs.quickjs)
        }
        getByName("jvmSharedMain") {
            resources.srcDir(slimJavaParts)
            resources.srcDir(makeStarter.map { layout.buildDirectory.dir("generated/javaStarter") })
            dependencies {
                implementation(libs.jsoup)
            }
        }
        jvmMain.dependencies {
            compileOnly(libs.skiko)
        }
        iosMain {
            kotlin.srcDir(writeEngineText)
            dependencies {
                implementation(libs.ksoup)
            }
        }
    }
}
