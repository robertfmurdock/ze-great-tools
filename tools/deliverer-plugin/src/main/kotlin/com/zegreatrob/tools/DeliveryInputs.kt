package com.zegreatrob.tools

import org.gradle.api.Project
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.MapProperty
import org.gradle.api.provider.SetProperty
import java.util.function.Supplier

interface DeliveryInputs {
    val includedBuilds: SetProperty<String>
    val assignedVersions: MapProperty<String, String>
}

interface PublicationInventory {
    val manifest: RegularFileProperty
}

fun Project.deliveryInventory(buildName: String) = gradle.includedBuild(buildName).let { build ->
    files(build.projectDir.resolve("build/publication-fingerprints.tsv")).builtBy(build.task(":generatePublicationFingerprints"))
}

fun selectiveInputKey(build: String) = "fingerprint.selectiveInputs:$build"

internal fun Project.selectiveInputs(builds: Set<String>): List<String> = builds.sorted().flatMap { build ->
    val inputs = gradle.extensions.extraProperties.get(selectiveInputKey(":$build")) as Supplier<*>
    (inputs.get() as List<*>).map { it as String }.sorted()
}

internal fun verifySelectiveInputs(saved: List<String>, current: List<String>) {
    val planned = saved.toSet()
    val actual = current.toSet()
    val changed = planned.firstOrNull { it !in actual } ?: actual.firstOrNull { it !in planned } ?: return
    error("Stale selective publication plan: ${changed.substringBefore('\t')}. Run planSelectivePublication again.")
}
