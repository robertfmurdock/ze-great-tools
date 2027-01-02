package com.zegreatrob.tools.fingerprint

import org.gradle.api.DefaultTask
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.options.Option
import org.gradle.work.DisableCachingByDefault

@DisableCachingByDefault(because = "Prints the comparison on every invocation")
abstract class CompareProjectFingerprintsTask : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val current: RegularFileProperty

    @get:Option(option = "baseline", description = "Previous project-fingerprints.tsv")
    @get:Optional
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val baseline: RegularFileProperty

    @TaskAction
    fun compare() {
        val previous = baseline.orNull?.asFile?.takeIf { it.isFile }?.readLines()
        logger.quiet(compareProjects(current.get().asFile.readLines(), previous))
    }
}

private data class Owner(val build: String, val path: String)
private data class Input(val kind: String, val name: String)

internal fun compareProjects(current: List<String>, previous: List<String>?): String {
    val unavailable = "Project comparison unavailable"
    if (current.firstOrNull() == "incomplete") return "$unavailable: incomplete current manifest"
    if (previous == null) return "$unavailable: missing baseline"
    val after = current.projects() ?: return "$unavailable: invalid current manifest"
    if (previous.firstOrNull() != current.first()) return "$unavailable: incompatible format, version or target selection (expected ${current.first()})"
    val before = previous.projects() ?: return "$unavailable: invalid baseline"
    return (before.keys + after.keys).sortedWith(compareBy(Owner::build, Owner::path)).joinToString("\n") { owner ->
        "${owner.build} ${owner.path} ${changes(before[owner], after[owner])}"
    }
}

internal fun List<String>.producerNames(): Set<String> = requireNotNull(projects()) {
    "Restore the complete project fingerprint manifest and retry"
}.keys.map { it.build }.toSet()

private fun List<String>.projects(): Map<Owner, Map<Input, List<String>>>? {
    val rows = drop(1).map { it.split('\t') }
    if (rows.isEmpty() || rows.any { !it.validRow() }) return null
    return rows.groupBy { Owner(it[0], it[1]) }.mapValues { (_, entries) ->
        entries.filter { it.size == 5 }.groupBy({ Input(it[2], it[3]) }, { it[4] })
    }
}

private val sha256 = Regex("[0-9a-f]{64}")
private val inputKinds = setOf("source", "artifact", "classpath")

private fun List<String>.validRow() = (size == 3 && this[2] == "project") ||
    (size == 5 && this[2] in inputKinds && this[4].matches(sha256))

private fun changes(before: Map<Input, List<String>>?, after: Map<Input, List<String>>?): String {
    if (before == null) return "added"
    if (after == null) return "removed"
    val changed = (before.keys + after.keys).filter { before[it] != after[it] }
    if (changed.isEmpty()) return "unchanged"
    val reasons = buildList {
        if (changed.any { it.kind != "classpath" }) add("directly-changed")
        if (changed.any { it.kind == "classpath" }) add("dependency-affected")
    }
    return reasons.joinToString(" ") + changed.joinToString("") {
        val action = when (it) {
            !in before -> "added"
            !in after -> "removed"
            else -> "changed"
        }
        " | $action ${it.kind} ${it.name}"
    }
}
