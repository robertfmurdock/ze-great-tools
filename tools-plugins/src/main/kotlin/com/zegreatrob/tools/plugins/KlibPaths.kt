package com.zegreatrob.tools.plugins

import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import org.gradle.api.Project
import org.gradle.api.artifacts.component.ProjectComponentIdentifier
import org.gradle.api.file.Directory
import org.gradle.api.provider.Provider
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.tasks.Kotlin2JsCompile
import java.io.File

fun Project.configureRelativeKlibPaths() {
    val base = layout.projectDirectory.asFile
    tasks.withType<Kotlin2JsCompile>().configureEach {
        compilerOptions.freeCompilerArgs.add("-Xklib-relative-path-base=$base")
    }
}

internal fun Project.configureLocalSourceMaps(npmProject: Provider<Directory>) {
    val cli = projectDir
    val tools = rootDir.resolve("../tools").normalize()
    val producers = configurations.named("jsRuntimeClasspath")
        .flatMap { it.incoming.artifacts.resolvedArtifacts }
        .map { artifacts ->
            val libraries = artifacts.mapNotNull { it.id.componentIdentifier as? ProjectComponentIdentifier }
                .filter { it.build.buildPath == ":tools" }
                .map { tools.resolve(it.projectName) }
            libraries + cli
        }
    tasks.withType<Kotlin2JsCompile>().named { it == "compileProductionExecutableKotlinJs" }.configureEach {
        inputs.property("sourceModules", producers.map { files -> files.map { it.name }.sorted() })
        doLast {
            destinationDirectory.get().asFile.rebaseSources(producers.get()) { path, prefix ->
                if (path.isLocalSource()) prefix + path else path
            }
        }
    }
    // Kotlin adjusts relative paths during sync. Keep the original module paths for npm.
    tasks.named { it == "jsProductionExecutableCompileSync" }.configureEach {
        doLast {
            npmProject.get().dir("kotlin").asFile.rebaseSources(producers.get()) { path, prefix ->
                path.removePrefix(prefix)
            }
        }
    }
}

private fun String.isLocalSource() = startsWith("src/commonMain/") ||
    startsWith("src/jsMain/") ||
    startsWith("build/generated-sources/")

// Kotlin emits one map per module, with local KLIB paths still relative to the producer.
private fun File.rebaseSources(producers: List<File>, transform: (String, String) -> String) {
    producers.forEach { producer ->
        val map = resolve("${producer.parentFile.name}-${producer.name}.js.map")
        if (!map.isFile) return@forEach
        val prefix = producer.relativeTo(this).invariantSeparatorsPath + "/"
        val data = JsonSlurper().parse(map) as Map<*, *>
        val sources = data["sources"] as List<*>
        val rebased = sources.map { transform(it as String, prefix) }
        if (rebased != sources) map.writeText(JsonOutput.toJson(data + ("sources" to rebased)))
    }
}
