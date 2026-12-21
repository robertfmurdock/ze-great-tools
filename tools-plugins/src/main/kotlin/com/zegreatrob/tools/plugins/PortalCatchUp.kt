package com.zegreatrob.tools.plugins

import java.io.File
import java.nio.file.Files

internal fun portalDue(selected: Set<String>, history: DeliveryHistory, fresh: Boolean) = selected.filterTo(linkedSetOf()) { id ->
    when (val state = history.state(Channel.Portal, id)) {
        "success" -> false

        "deferred", "cleared" -> true

        null -> {
            require(fresh) { "Missing Portal history for $id. Inspect the plugin before retry." }
            true
        }

        else -> error("Inspect $state Portal delivery of $id before retry.")
    }
}

internal fun StagedRelease.catchUpPortal(temp: File, root: File) {
    required(temp).filter { it.origin != version && it.plugin != null }.groupBy { it.archive }.forEach { (archive, items) ->
        val plugins = items.mapNotNull { it.plugin }.toSet()
        val due = portalDue(plugins, deliveryHistory(archive.version), fresh = false)
        if (due.isNotEmpty()) archive.publishFromTag(root, due)
    }
}

private fun MavenArchive.publishFromTag(root: File, plugins: Set<String>) {
    val checkout = Files.createTempDirectory("tools-portal-").toFile()
    fun git(vararg args: String) {
        val command = ProcessBuilder("git", "worktree", *args).directory(root).inheritIO()
        check(command.startDistributionProcess().waitFor() == 0) { "Check Portal worktree $checkout" }
    }
    git("add", "--detach", checkout.path, sha)
    try {
        val directory = checkout.resolve("build/distribution/$version/Portal")
        stageRelease(version, directory, Destination.Portal, null)
        val command = ProcessBuilder(
            "./gradlew", ":tools:distributePortal", "-Pversion=$version", "-PportalSubset=${plugins.joinToString(",")}",
            "-Pgradle.publish.key=${requireNotNull(System.getenv("GRADLE_PUBLISH_KEY"))}",
            "-Pgradle.publish.secret=${requireNotNull(System.getenv("GRADLE_PUBLISH_SECRET"))}",
            "-I", "gradle/release.init.gradle.kts", "--no-configuration-cache",
        ).directory(checkout).inheritIO()
        val env = command.environment()
        env.keys.removeAll { it.startsWith("SONATYPE_") }
        check(command.start().waitFor() == 0) { "Inspect Portal delivery at $version" }
    } finally {
        git("remove", checkout.path)
    }
}
