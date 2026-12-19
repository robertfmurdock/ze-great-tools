import com.zegreatrob.tools.workcards.gradleWorkCardsSkill

plugins {
    id("com.zegreatrob.tools.dashboard-test-summary")
    id("com.zegreatrob.tools.github-checks")
    id("com.zegreatrob.tools.tagger")
    id("com.zegreatrob.tools.digger")
    id("com.zegreatrob.tools.plugins.lint")
    id("com.zegreatrob.tools.plugins.markdown-links")
    id("com.zegreatrob.tools.fingerprint")
    id("com.zegreatrob.tools.work-cards")
    base
}

workCards {
    exampleFile.set("agents.d/context/WORK_CARD_EXAMPLE.md")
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
    includedCounts.from(
        layout.projectDirectory.file("tools/build/dashboard/build-test-counts.json"),
        layout.projectDirectory.file("tools-tests/build/dashboard/build-test-counts.json"),
        layout.projectDirectory.file("command-line-tools/build/dashboard/build-test-counts.json"),
    )
}

tasks.named("dashboardTestSummary") {
    dependsOn(
        gradle.includedBuild("tools").task(":dashboardTestSummaryCounts"),
        gradle.includedBuild("tools-tests").task(":dashboardTestSummaryCounts"),
        gradle.includedBuild("command-line-tools").task(":dashboardTestSummaryCounts"),
    )
}

val generatedConventionSchemas = files(
    gradle.includedBuild("tools").projectDir.resolve("convention-schema/build/schemas"),
).builtBy(gradle.includedBuild("tools").task(":convention-schema:generateConventionSchemas"))
val publishedConventionSchemas = layout.projectDirectory.dir("schemas")
val publishedConventionSchemaFiles = fileTree(publishedConventionSchemas) { include("*.schema.json") }

val nativeCommands = listOf("tagger", "digger", "work-cards")
val linuxDownloads = files(nativeCommands.flatMap { command ->
    val build = gradle.includedBuild("command-line-tools").projectDir.resolve("$command-cli/build")
    val archive = "$command-${project.version}-linux-x64.zip"
    listOf(build.resolve("distributions/$archive"), build.resolve("native-checksums/$archive.sha256"))
})

tagger {
    releaseBranch = "main"
    githubReleaseEnabled.set(true)
    githubReleaseDraft.set(true)
    userName = "github-actions[bot]"
    userEmail = "6215634+robertfmurdock@users.noreply.github.com"
    val commandLineToolsDir = gradle.includedBuild("command-line-tools").projectDir
    val taggerCliDist = commandLineToolsDir.resolve("tagger-cli/build/distributions")
    val diggerCliDist = commandLineToolsDir.resolve("digger-cli/build/distributions")
    val taggerCliAssets = files(
        taggerCliDist.resolve("tagger-cli-${project.version}-jvm.zip"),
        taggerCliDist.resolve("tagger-cli-${project.version}-jvm.zip.sha256"),
    ).builtBy(
        gradle.includedBuild("command-line-tools").task(":tagger-cli:jvmDistZip"),
        gradle.includedBuild("command-line-tools").task(":tagger-cli:jvmDistZipChecksum"),
    )
    val diggerCliAssets = files(
        diggerCliDist.resolve("digger-cli-${project.version}-jvm.zip"),
        diggerCliDist.resolve("digger-cli-${project.version}-jvm.zip.sha256"),
    ).builtBy(
        gradle.includedBuild("command-line-tools").task(":digger-cli:jvmDistZip"),
        gradle.includedBuild("command-line-tools").task(":digger-cli:jvmDistZipChecksum"),
    )
    val workCardsBuild = commandLineToolsDir.resolve("work-cards-cli/build")
    val workCardsZip = "work-cards-${project.version}.zip"
    val workCardsAssets = files(
        workCardsBuild.resolve("distributions/$workCardsZip"),
        workCardsBuild.resolve("checksums/$workCardsZip.sha256"),
    ).builtBy(gradle.includedBuild("command-line-tools").task(":work-cards-cli:distZipChecksum"))
    val fingerprintAssets = files(
        layout.buildDirectory.file("aggregate-fingerprint.txt"),
        layout.buildDirectory.file("aggregate-fingerprint-manifest.log"),
    ).builtBy(tasks.aggregateFingerprints)
    if (!project.version.toString().contains("SNAPSHOT")) githubReleaseAssets.from(linuxDownloads)
    githubReleaseAssets.from(
        fingerprintAssets,
        publishedConventionSchemaFiles,
        taggerCliAssets,
        diggerCliAssets,
        workCardsAssets,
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

fingerprintConfig {
    includedBuilds = listOf("command-line-tools", "tools", "tools-plugins")
}

tasks {
    assemble {
        dependsOn(aggregateFingerprints)
        dependsOn(provider { gradle.includedBuilds.map { it.task(":assemble") }.toList() })
    }
    if (providers.gradleProperty("nativeCli").orNull == "linuxX64") {
        register("verifyLinuxCliDownloads") {
            group = "verification"
            description = "Run Linux x64 specs and compare all three extracted commands with JVM distributions"
            val cli = gradle.includedBuild("command-line-tools")
            nativeCommands.forEach { command ->
                dependsOn(cli.task(":$command-cli:linuxX64Test"), cli.task(":$command-cli:nativeDistributionTest"))
            }
            dependsOn(gradle.includedBuild("tools").task(":git-adapter:linuxX64Test"))
            dependsOn(gradle.includedBuild("tools").task(":tagger-core:linuxX64Test"))
            dependsOn(gradle.includedBuild("tools-tests").task(":work-cards-test:linuxX64Test"))
        }
    }
    named("tag") {
        dependsOn("validateGithubReleaseAssets")
    }
    release {
        dependsOn("check")
        // Temporarily pause snapshot publication through Sunday, November 15, 2026.
        // Keeping the date gate here lets snapshot builds and checks continue to run.
        val snapshotPublishingPaused = version.contains("SNAPSHOT") &&
            java.time.LocalDate.now() < java.time.LocalDate.of(2026, 11, 16)
        if (!snapshotPublishingPaused) {
            dependsOn(provider { gradle.includedBuild("command-line-tools").task(":release") })
            dependsOn(provider { gradle.includedBuild("tools").task(":release") })
        }
        if (!version.contains("SNAPSHOT")) {
            dependsOn(provider {
                listOf(
                    gradle.includedBuild("tools").task(":closeAndReleaseSonatypeStagingRepository"),
                    gradle.includedBuild("command-line-tools").task(":tagger-cli:jsPublish"),
                    gradle.includedBuild("tools-plugins").task(":release"),
                )
            })
        }
        finalizedBy(currentContributionData)
    }
    check {
        dependsOn(checkConventionSchemas)
        dependsOn(checkWorkCardsSkill)
        dependsOn(provider { gradle.includedBuilds.map { it.task(":check") }.toList() })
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
