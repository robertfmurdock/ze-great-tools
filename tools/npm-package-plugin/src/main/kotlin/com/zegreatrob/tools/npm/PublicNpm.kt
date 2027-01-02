package com.zegreatrob.tools.npm

import java.nio.file.Files

internal const val PUBLIC_NPM = "https://registry.npmjs.org"

/** Fresh release only. The caller has already selected every target across its distribution channels. */
fun deliverApprovedNpmPackages(packages: List<ApprovedNpmPackage>): Map<String, String> = NpmRegistry(PUBLIC_NPM).deliverApproved(packages, ::publishPublic)

/** Check an interrupted release. Only independently cleared name@version targets can be submitted again. */
fun recoverApprovedNpmPackages(packages: List<ApprovedNpmPackage>, cleared: Set<String> = emptySet()): Map<String, String> = NpmRegistry(PUBLIC_NPM).recover(packages, cleared, ::publishPublic)

internal fun publishPublic(bytes: ByteArray) = publishUsing("npm", bytes)

internal fun publishUsing(executable: String, bytes: ByteArray) {
    val directory = Files.createTempDirectory("npm-delivery").toFile()
    try {
        val archive = directory.resolve("verified.tgz").apply { writeBytes(bytes) }
        val user = directory.resolve("user.npmrc").apply { writeText("") }
        val global = directory.resolve("global.npmrc").apply { writeText("") }
        val command = ProcessBuilder(
            executable, "publish", archive.absolutePath,
            "--access=public", "--provenance", "--ignore-scripts", "--tag=latest", "--fetch-retries=0",
            "--registry=$PUBLIC_NPM", "--userconfig=$user", "--globalconfig=$global",
        ).directory(directory)
        command.environment().keys.removeIf {
            it in setOf("GH_TOKEN", "GITHUB_TOKEN", "NODE_AUTH_TOKEN", "NPM_TOKEN", "NODE_OPTIONS") ||
                it.startsWith("npm_config_", ignoreCase = true) || it.startsWith("SONATYPE_") ||
                it.startsWith("GRADLE_PUBLISH_") || it.startsWith("ORG_GRADLE_PROJECT_signing")
        }
        check(command.inheritIO().start().waitFor() == 0) { "Unconfirmed npm upload. Verify the exact target before retrying." }
    } finally {
        directory.deleteRecursively()
    }
}
