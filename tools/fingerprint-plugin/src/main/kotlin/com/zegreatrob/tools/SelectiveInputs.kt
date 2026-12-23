package com.zegreatrob.tools

import com.zegreatrob.tools.fingerprint.FingerprintExtension
import com.zegreatrob.tools.fingerprint.row
import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.file.FileCollection
import org.gradle.api.invocation.Gradle
import org.gradle.api.tasks.Copy
import org.gradle.api.tasks.SourceSetContainer
import org.gradle.api.tasks.bundling.Jar
import java.io.File
import java.io.IOException
import java.util.function.Supplier

private fun key(build: String) = "fingerprint.selectiveInputs:$build"

internal fun Project.exposeSelectiveInputs(parent: Gradle) {
    // Included builds can load their own copy of the plugin. Exchange only JDK types.
    parent.extensions.extraProperties.set(
        key(buildTreePath),
        Supplier {
            val selected = extensions.getByType(FingerprintExtension::class.java).publicationProjects.get()
            (listOf(this) + selectedPaths(selected).map { project(it) }).flatMap { it.authoredInputs() }
        },
    )
}

private fun Project.authoredInputs(): List<String> {
    if (selectedPublications().isEmpty()) return emptyList()
    val main = extensions.findByType(SourceSetContainer::class.java)?.findByName("main")
    val jar = tasks.findByName("jar") as? Jar
    val templates = jar?.taskDependencies?.getDependencies(jar).orEmpty().filterIsInstance<Copy>().flatMap { it.source.files }
    val output = layout.buildDirectory.get().asFile
    val discovered = (main?.resources?.files.orEmpty() + templates).filterNot { it.startsWith(output) }
    return (discovered + additionalFiles()).distinct().map { inputRow(it) }
}

private fun Project.additionalFiles(): Set<File> {
    val extra = extensions.extraProperties
    val name = "selectivePublicationInputs"
    if (!extra.has(name)) return emptySet()
    val declared = extra.get(name)
    require(declared is FileCollection) { "Set $buildTreePath $name with files(...) or fileTree(...). Run planSelectivePublication again." }
    return declared.asFileTree.files
}

private fun Project.inputRow(file: File): String {
    val input = "$buildTreePath ${file.relativeTo(projectDir).path}"
    try {
        val digest = file.fileDigest()
        if (digest == "-") throw IOException("Missing file")
        return row(input, digest)
    } catch (failure: IOException) {
        throw GradleException("Cannot verify $input. Restore read access. Run planSelectivePublication again.", failure)
    }
}

internal fun Project.selectiveInputs(builds: Set<String>): List<String> = builds.sorted().flatMap { build ->
    val inputs = gradle.extensions.extraProperties.get(key(":$build")) as Supplier<*>
    (inputs.get() as List<*>).map { it as String }.sorted()
}

internal fun verifySelectiveInputs(saved: List<String>, current: List<String>) {
    val planned = saved.toSet()
    val actual = current.toSet()
    val changed = planned.firstOrNull { it !in actual } ?: actual.firstOrNull { it !in planned } ?: return
    error("Stale selective publication plan: ${changed.substringBefore('\t')}. Run planSelectivePublication again.")
}
