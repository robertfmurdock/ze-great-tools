import com.zegreatrob.tools.plugins.archive
import com.zegreatrob.tools.npm.ApprovedNpmPackage
import com.zegreatrob.tools.npm.deliverApprovedNpmPackages
import com.zegreatrob.tools.npm.recoverApprovedNpmPackages
import com.zegreatrob.tools.plugins.stagedNpmPackages
import com.zegreatrob.tools.plugins.prepareDashboard
import com.zegreatrob.tools.plugins.prepareCliPlan
import com.zegreatrob.tools.plugins.CliNpmPackage
import com.zegreatrob.tools.includedPublicationManifest
import com.zegreatrob.tools.plugins.CliAssets
import com.zegreatrob.tools.plugins.Destination
import com.zegreatrob.tools.plugins.cliAssets
import com.zegreatrob.tools.plugins.nativeCliSelection
import com.zegreatrob.tools.plugins.plannedPublication
import com.zegreatrob.tools.plugins.registerStage
import com.zegreatrob.tools.plugins.releaseNotes
import com.zegreatrob.tools.workcards.gradleWorkCardsSkill

plugins {
    id("com.zegreatrob.tools.dashboard-test-summary")
    id("com.zegreatrob.tools.github-checks")
    id("com.zegreatrob.tools.tagger")
    id("com.zegreatrob.tools.digger")
    id("com.zegreatrob.tools.plugins.lint")
    id("com.zegreatrob.tools.plugins.publication-versions")
    id("com.zegreatrob.tools.plugins.markdown-links")
    id("com.zegreatrob.tools.fingerprint")
    id("com.zegreatrob.tools.deliverer")
    id("com.zegreatrob.tools.work-cards")
    id("com.zegreatrob.tools.npm-package") apply false
    base
}

workCards {
    exampleFile.set("agents.d/context/WORK_CARD_EXAMPLE.md")
    warningsAsErrors.set(true)
}

val checkWorkCardsSkill = tasks.register("checkWorkCardsSkill") {
    group = "verification"
    description = "Checks that the repository's Work Cards skill matches the Gradle export."
    val path = ".agents/skills/work-cards/SKILL.md"
    val skill = layout.projectDirectory.file(path).asFile
    inputs.files(skill).withPathSensitivity(PathSensitivity.RELATIVE)
    mustRunAfter(tasks.named("installWorkCardsSkill"))
    doLast {
        if (!skill.isFile || skill.readText() != gradleWorkCardsSkill() + "\n") {
            throw GradleException(
                "$path is missing or out of date. Review ./gradlew showWorkCardsSkill -q --console=plain " +
                    "and refresh with ./gradlew installWorkCardsSkill --force.",
            )
        }
    }
}

dashboardTestSummary {
    listOf("tools", "tools-tests", "command-line-tools").forEach { name ->
        val participant = gradle.includedBuild(name)
        includedCounts.from(
            files(participant.projectDir.resolve("build/dashboard/build-test-counts.json"))
                .builtBy(participant.task(":dashboardTestSummaryCounts")),
        )
    }
}

val generatedConventionSchemas = files(
    gradle.includedBuild("tools").projectDir.resolve("convention-schema/build/schemas"),
).builtBy(gradle.includedBuild("tools").task(":convention-schema:generateConventionSchemas"))
val publishedConventionSchemas = layout.projectDirectory.dir("schemas")
val publishedConventionSchemaFiles = fileTree(publishedConventionSchemas) { include("*.schema.json") }

val cliBuild = gradle.includedBuild("command-line-tools")
val deployment = plannedPublication(rootDir)
val cliCommands = cliAssets(rootDir, version.toString(), deployment)

fun cliDownloads(archiveTask: String, filename: (CliAssets) -> String) = files(cliCommands.flatMap { cli ->
    val build = cliBuild.projectDir.resolve("${cli.command}-cli/build")
    val archive = filename(cli)
    listOf(build.resolve("distributions/$archive"), build.resolve("cli-checksums/$archiveTask/$archive.sha256"))
})

val jvmDownloads = cliDownloads("jvmDistZip", CliAssets::jvm)
    .builtBy(cliCommands.map { cliBuild.task(":${it.command}-cli:jvmDistZipChecksum") })

val linuxDownloads = cliDownloads("nativeZip", CliAssets::linux)
if (providers.gradleProperty("nativeCli").orNull == "linuxX64") {
    linuxDownloads.builtBy(cliCommands.map { cliBuild.task(":${it.command}-cli:nativeDistributionTest") })
}

val toolsManifest = includedPublicationManifest("tools")
// Mapping elements resolves included-build tasks again during input finalization, while Tools waits for publication.
// Schedule the producer through buildDependencies and read only its file here.
val publicationManifestFile = layout.file(providers.provider { toolsManifest.singleFile })
val previousAssets = layout.dir(providers.environmentVariable("PREVIOUS_ASSETS").map { File(it) })
val previousVersion = providers.environmentVariable("PREVIOUS_VERSION")
val absenceReason = providers.environmentVariable("PUBLICATION_ABSENCE")
val candidateAssets = layout.buildDirectory.dir("candidate")
val plannedInputs = layout.buildDirectory.dir("planned")
val combinedRelease = gradle.extensions.findByName("publishBeforeDistribution") == true
val fingerprintAssets = files(tasks.aggregateFingerprints, toolsManifest)
val releaseSources = fileTree(rootDir) {
    include("LICENSE", "command-line-tools/LICENSE", "command-line-tools/*/README.md", "tools/javadocs/**", "**/src/**", "**/*.gradle.kts", "**/gradle.properties", "**/gradle/**", "**/kotlin-js-store/**")
    exclude("**/build/**", "**/.gradle/**", "**/node_modules/**", "**/.kotlin/**", ".git/**")
}
val checkout = rootDir
val portalBuild = gradle.includedBuild("tools-plugins")
val dashboardInputs = files(portalBuild.projectDir.resolve("dashboard-test-summary/build/dashboard-publication"))
    .builtBy(portalBuild.task(":dashboard-test-summary:dashboardPublicationInputs"))
val dashboardRecord = layout.buildDirectory.file("dashboard-publication.tsv")
val saveCandidate = tasks.register<Sync>("saveCandidateFingerprints") {
    group = "publishing"
    description = "Preserve the uniform candidate fingerprints for subsequent release comparisons"
    from(fingerprintAssets)
    into(candidateAssets)
    inputs.files(releaseSources).withPathSensitivity(PathSensitivity.RELATIVE)
    val savedAssets = candidateAssets
    val dashboardFiles = dashboardInputs
    val saved = dashboardRecord
    val candidate = project.version.toString()
    inputs.files(dashboardFiles).withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.property("candidate", candidate)
    outputs.file(saved)
    doLast {
        val expected = setOf("publication-fingerprints.tsv", "aggregate-fingerprint.txt", "aggregate-fingerprint-manifest.log", "project-fingerprints.tsv")
        require(savedAssets.get().asFile.list().orEmpty().toSet() == expected) { "Missing or unexpected candidate fingerprints" }
        com.zegreatrob.tools.plugins.saveDashboardPublication(candidate, dashboardFiles.singleFile, saved.get().asFile)
    }
}

tasks.generatePublicationVersions {
    if (deployment != null) {
        dependsOn("verifyArchivePublication")
        record.set(layout.buildDirectory.file("verified/publication-versions.tsv"))
        manifest.set(plannedInputs.map { it.file("publication-fingerprints.tsv") })
        plan.set(layout.buildDirectory.file("publication-plan.tsv"))
    }
}

tasks.comparePublicationFingerprints {
    dependsOn(toolsManifest.buildDependencies)
    candidate.convention(publicationManifestFile)
    baseline.convention(previousAssets.map { it.file("publication-fingerprints.tsv") })
}

tasks.previewPublication {
    if (previousAssets.isPresent) {
        dependsOn(requireListing.map { required -> if (required) listOf("stageDistributionHistory") else emptyList() })
    }
    dependsOn(toolsManifest.buildDependencies)
    manifest.set(publicationManifestFile)
    assets.set(previousAssets)
    toolsDirectory.set(layout.projectDirectory.dir("tools"))
    absence.convention(absenceReason)
}

fun List<CliNpmPackage>.approvedPackages() = map { ApprovedNpmPackage(it.name, it.version, it.archive, it.sha256) }

val stableVersion = version.toString()
val cliInputs = checkout.resolve("command-line-tools/build/cli-inputs.tsv")
val cliRecord = plannedInputs.map { it.file("cli-versions.tsv") }
val cliChecksums = plannedInputs.map { it.dir("cli-checksums") }
val cliDownloadsFile = plannedInputs.map { it.file("cli-downloads.md") }
deliverer.githubArchive(
    archive, "robertfmurdock/ze-great-tools",
    releaseSources,
    accompanyingFiles = files(fileTree(candidateAssets), dashboardRecord, cliInputs, cliRecord, cliDownloadsFile, fileTree(cliChecksums)),
) { candidate, previous, temp ->
    val cli = prepareCliPlan(checkout, candidate, previousVersion.getOrElse("0.0.0"), previousAssets.orNull?.asFile, temp)
    logger.quiet(cli.save(recoverApprovedNpmPackages(cli.retained.approvedPackages())))
    prepareDashboard(candidate, previous, dashboardRecord.get().asFile, temp)
}.configure {
    inputs.files(saveCandidate, cliInputs).withPathSensitivity(PathSensitivity.RELATIVE)
    outputs.files(cliRecord, cliDownloadsFile)
    outputs.dir(cliChecksums)
}
val stagedRelease = rootDir.resolve("build/distribution/$stableVersion")
tasks.register<com.zegreatrob.tools.plugins.StageDistributionHistory>("stageDistributionHistory") {
    group = "publishing"
    description = "Read GitHub delivery statuses for previous publication origins"
    assets.set(previousAssets)
    previous.set(previousVersion)
}
tasks.register("stageCentral") {
    group = "publishing"
    description = "Verify and download Central assets from the published GitHub release"
    dependsOn(gradle.includedBuild("tools").task(":stageCentral"))
}
registerStage(Destination.Portal, stagedRelease)
registerStage(Destination.Dashboard, stagedRelease)
val stageNpm = registerStage(Destination.Npm, stagedRelease)
val promotedRelease = objects.property<Long>()
val distributeNpm = tasks.register<com.zegreatrob.tools.plugins.DistributeNpm>("distributeNpm") {
    group = "publishing"
    description = "Publish missing CLI packages from the staged GitHub release"
    candidate.set(stableVersion)
    staged.set(stageNpm.flatMap { it.destination })
    val githubOutput = providers.environmentVariable("GITHUB_OUTPUT")
    val promotion = promotedRelease
    val directory = staged
    val releaseVersion = candidate
    val clearance = cleared
    doLast {
        val stagedRelease = stagedNpmPackages(directory.get().asFile, releaseVersion.get())
        val packages = stagedRelease.packages.approvedPackages()
        if (stagedRelease.newlyPublished(promotion.orNull)) {
            require(clearance.get().isEmpty()) { "Retry clearance requires a standalone distribution" }
            deliverApprovedNpmPackages(packages)
        } else {
            recoverApprovedNpmPackages(packages, clearance.get().toSet())
        }
        githubOutput.orNull?.let { File(it).appendText("npm=success\n") }
    }
}
tasks.register("catchUpTools") {
    group = "publishing"
    description = "Deliver deferred Tools from an existing GitHub release after stagePortal"
    val tools = gradle.includedBuild("tools")
    dependsOn(tools.task(":distributeCentral"), tools.task(":distributePortal"))
}

tasks.register("distributeRelease") {
    group = "publishing"
    description = "Distribute the verified release from this checkout to all channels with --continue"
    val tools = gradle.includedBuild("tools")
    dependsOn(distributeNpm, tools.task(":distributeCentral"), tools.task(":distributePortal"), gradle.includedBuild("tools-plugins").task(":release"))
}

tasks.register("releaseAndDistribute") {
    group = "publishing"
    description = "Publish a verified stable GitHub release and distribute it to all registries with --continue"
    dependsOn("distributeRelease")
}

if (combinedRelease) {
    tasks.named("tag") { dependsOn("check", "assemble") }
    tasks.named("githubRelease") { dependsOn("release") }
    tasks.named<com.zegreatrob.tools.tagger.GithubAssetsTask>("githubReleasePublish") {
        val promotion = promotedRelease
        val publication = promotedReleaseId
        val output = providers.environmentVariable("GITHUB_OUTPUT")
        doLast {
            promotion.set(publication.orNull)
            output.orNull?.let { File(it).appendText("published=true\n") }
        }
    }
    // Export the verified record with its producer so each build can stage independently.
    val record = files(tasks.generatePublicationVersions.flatMap { it.record }).builtBy(tasks.named("githubReleasePublish"))
    gradle.extensions.add("publishedReleaseRecord", record)
    gradle.extensions.add("selectDashboard", deployment?.selectsDashboard == true)
    stageNpm.configure { published.from(record) }
}

val npmDownloads = files(cliCommands.map {
    cliBuild.projectDir.resolve("${it.command}-cli/build/distributions/${it.npm}")
}).builtBy(cliCommands.map { cliBuild.task(":${it.command}-cli:jsCliTar") })
val dashboardJar = files(portalBuild.projectDir.resolve("dashboard-test-summary/build/libs/dashboard-test-summary-$version.jar"))
    .builtBy(portalBuild.task(":dashboard-test-summary:jar"))
tagger {
    githubReleaseEnabled.set(true)
    githubReleaseDraft.set(true)
    userName = "github-actions[bot]"
    userEmail = "6215634+robertfmurdock@users.noreply.github.com"
    if (!project.version.toString().contains("SNAPSHOT")) {
        requireGithubAssetDigests.set(true)
        if (combinedRelease || gradle.startParameter.taskNames.singleOrNull()?.removePrefix(":") == "release") {
            val sha = providers.environmentVariable("GITHUB_SHA").orNull
            require(sha != null && sha.matches(Regex("[0-9a-f]{40}"))) { "Set GITHUB_SHA to the approved release commit" }
            verifyGithubRelease(sha, layout.buildDirectory.file("github-release-$stableVersion.json").get().asFile)
            verifiedGithubReleaseNotes.set(githubReleaseAssets.elements.map { assets ->
                releaseNotes(stableVersion, assets.map { it.asFile })
            })
        }
        githubReleaseAssets.from(linuxDownloads, npmDownloads)
        if (deployment?.selectsDashboard == true) githubReleaseAssets.from(dashboardJar, dashboardRecord)
        if (deployment != null) githubReleaseAssets.from(
            if (deployment.checking) layout.buildDirectory.file("publication-versions.tsv") else tasks.generatePublicationVersions,
            plannedInputs.map { it.file("cli-versions.tsv") },
            plannedInputs.map { it.file("cli-downloads.md") },
        )
        if (deployment?.hasAdditions == true && !deployment.checking) {
            val tools = gradle.includedBuild("tools")
            val archive = files(tools.projectDir.resolve("build/recovery/central.zip")).builtBy(tools.task(":prepareMavenArchive"))
            githubReleaseAssets.from(archive)
        }
    }
    githubReleaseAssets.from(
        if (deployment == null) fingerprintAssets else fileTree(candidateAssets),
        publishedConventionSchemaFiles,
        jvmDownloads,
    )
}

val updateConventionSchemas = tasks.register<Sync>("updateConventionSchemas") {
    group = "build"
    description = "Rewrites the published convention-file JSON schemas in schemas/ from the Tagger and Digger settings"
    from(generatedConventionSchemas)
    into(publishedConventionSchemas)
}

val checkConventionSchemas = tasks.register<CheckConventionSchemas>("checkConventionSchemas") {
    group = "verification"
    description = "Fails when the published convention-file JSON schemas in schemas/ differ from generated output"
    mustRunAfter(updateConventionSchemas)
    generatedSchemas.from(generatedConventionSchemas)
    publishedSchemas.from(publishedConventionSchemaFiles)
}

abstract class CheckConventionSchemas : DefaultTask() {
    @get:InputFiles
    abstract val generatedSchemas: ConfigurableFileCollection

    @get:InputFiles
    abstract val publishedSchemas: ConfigurableFileCollection

    @TaskAction
    fun compare() {
        val generated = generatedSchemas.asFileTree.associate { it.name to it.readText() }
        val published = publishedSchemas.associate { it.name to it.readText() }
        val stale = (generated.keys + published.keys).sorted().filter { generated[it] != published[it] }
        if (stale.isNotEmpty()) {
            throw GradleException("Convention schemas in schemas/ are out of date: ${stale.joinToString()}. Run ./gradlew updateConventionSchemas.")
        }
    }
}

tasks.named<com.zegreatrob.tools.tagger.ValidateGithubReleaseAssets>("validateGithubReleaseAssets") {
    val manifest = if (deployment == null) tasks.aggregateFingerprints.flatMap { it.projectManifest }
    else candidateAssets.map { it.file("project-fingerprints.tsv") }
    doLast {
        val selected = assets.files.singleOrNull { it == manifest.get().asFile }
            ?: error("Missing project fingerprint manifest in GitHub release assets")
        check(selected.useLines { it.firstOrNull()?.startsWith("fingerprint-v1\t") == true }) {
            "An included build did not supply project fingerprints"
        }
    }
}

val nativeTarget = nativeCliSelection()

tasks.aggregateFingerprints {
    dependsOn(toolsManifest.buildDependencies)
    publicationManifest.set(publicationManifestFile)
    targetSelection.set(nativeTarget ?: "default")
}

fingerprintConfig {
    includedBuilds = listOf("command-line-tools", "tools", "tools-plugins")
    warningsAsErrors.set(true)
}

tasks {
    assemble {
        dependsOn(aggregateFingerprints)
        dependsOn(provider { gradle.includedBuilds.map { it.task(":assemble") }.toList() })
    }
    named("tag") {
        if (!stableVersion.contains("SNAPSHOT")) {
            dependsOn("generatePublicationVersions")
            doFirst { require(deployment != null) { "Use the prepared stable release graph" } }
        }
        dependsOn("validateGithubReleaseAssets")
    }
    release {
        dependsOn("check")
        if (stableVersion.contains("SNAPSHOT")) {
            dependsOn(gradle.includedBuild("command-line-tools").task(":release"))
            dependsOn(gradle.includedBuild("tools").task(":release"))
        }
        finalizedBy(currentContributionData)
    }
    check {
        if (nativeTarget == null) {
            doLast { logger.quiet("Native CLI distribution and Kotlin/Native tests were not selected for this build.") }
        }
        if (deployment?.checking == true) dependsOn("verifyPublicationPreview")
        if (project.version != Project.DEFAULT_VERSION && !project.version.toString().contains("SNAPSHOT")) {
            dependsOn("validateGithubReleaseAssets")
        }
        dependsOn(checkConventionSchemas)
        dependsOn(checkWorkCardsSkill)
        dependsOn(provider { gradle.includedBuilds.map { it.task(":check") }.toList() })
    }
    register("checkRelease") {
        group = "verification"
        description = "Check the planned release packages and report test results before publication"
        dependsOn(check, named("dashboardTestSummary"))
        if (stableVersion.contains("SNAPSHOT")) dependsOn(currentContributionData)
    }
    clean {
        dependsOn(provider { gradle.includedBuilds.map { it.task(":clean") }.toList() })
    }
    register("versionCatalogUpdate") {
        group = "dependencies"
        description = "Updates version catalog entries across all included builds"
        dependsOn(provider { gradle.includedBuilds.map { it.task(":versionCatalogUpdate") }.toList() })
    }
    register("formatKotlin") {
        group = "formatting"
        description = "Applies Kotlin code formatting across all included builds"
        dependsOn(provider { gradle.includedBuilds.map { it.task(":formatKotlin") }.toList() })
    }
    register("resetYarnLock") {
        group = "build setup"
        description = "Deletes all kotlin-js-store/yarn.lock files to force fresh transitive dependency resolution"
        dependsOn(provider {
            listOf(
                gradle.includedBuild("command-line-tools").task(":resetYarnLock"),
                gradle.includedBuild("tools").task(":resetYarnLock"),
                gradle.includedBuild("tools-tests").task(":resetYarnLock"),
            )
        })
    }
    register("refreshYarnLock") {
        group = "dependencies"
        description = "Re-resolves every npm dependency to the newest version its declared range allows, across all included builds"
        dependsOn(provider {
            listOf(
                gradle.includedBuild("command-line-tools").task(":refreshYarnLock"),
                gradle.includedBuild("tools").task(":refreshYarnLock"),
                gradle.includedBuild("tools-tests").task(":refreshYarnLock"),
            )
        })
    }
    register("kotlinUpgradeYarnLock") {
        group = "build setup"
        description = "Upgrades Yarn lock files for Kotlin/JS dependencies across all included builds"
        mustRunAfter("resetYarnLock")
        dependsOn(provider {
            listOf(
                gradle.includedBuild("command-line-tools").task(":kotlinUpgradeYarnLock"),
                gradle.includedBuild("tools").task(":kotlinUpgradeYarnLock"),
                gradle.includedBuild("tools-tests").task(":kotlinUpgradeYarnLock"),
            )
        })
    }
    val testBuilds = listOf(
        gradle.includedBuild("tools"),
        gradle.includedBuild("tools-tests"),
    )
    register<Sync>("collectResults") {
        group = "verification"
        description = "Collects test results from all test builds into root build directory"
        dependsOn(provider { (getTasksByName("collectResults", true) - this).toList() })
        dependsOn(provider { testBuilds.map { it.task(":collectResults") } })
        testBuilds.forEach { build ->
            from(build.projectDir.resolve("build/test-output")) {
                include("**/results/reports/**", "**/results/test-results/**")
                into(build.name)
            }
        }
        into(rootProject.layout.buildDirectory.file("test-output/${project.path}".replace(":", "/")))
    }
}
