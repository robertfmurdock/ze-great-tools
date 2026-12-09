plugins {
    id("com.zegreatrob.tools.dashboard-test-summary")
    id("com.zegreatrob.tools.tagger")
    id("com.zegreatrob.tools.digger")
    id("com.zegreatrob.tools.plugins.lint")
    id("com.zegreatrob.tools.fingerprint")
    base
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

tasks.register<ExplainWorkCard>("explainWorkCard") {
    group = "help"
    description = "Prints a work card and its local references. Use -Pcard=TOOL-65."
    cardId.set(providers.gradleProperty("card"))
    repository.set(layout.projectDirectory)
    cards.from(fileTree("agents.d") { include("work/TOOL-*.md", "work_completed/TOOL-*.md") })
}

@org.gradle.work.DisableCachingByDefault(because = "The task prints to the console")
abstract class ExplainWorkCard : DefaultTask() {
    @get:Input
    @get:Optional
    abstract val cardId: Property<String>

    @get:Internal
    abstract val repository: DirectoryProperty

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val cards: ConfigurableFileCollection

    @TaskAction
    fun explain() {
        val id = Regex("TOOLS?-([1-9][0-9]*)", RegexOption.IGNORE_CASE)
            .matchEntire(cardId.orNull?.trim().orEmpty())
            ?.groupValues?.get(1)
            ?.let { "TOOL-$it" }
            ?: throw GradleException("Supply a work card ID, for example -Pcard=TOOL-65.")
        val root = repository.get().asFile
        val card = findCard(id, root)
        val lines = card.readLines()
        val status = if (card.parentFile.name == "work") "active" else "archived"
        logger.quiet("$id ($status) — ${card.relativeTo(root).invariantSeparatorsPath}")
        lines.forEachIndexed { index, line -> logger.quiet("${index + 1} | $line") }
        val references = localReferences(card, lines, root)
        if (references.isNotEmpty()) {
            logger.quiet("\nLocal references (card line → target)")
            references.forEach { logger.quiet(it) }
        }
        logger.quiet("\nRepo guidance: agents.d/context/index.md and agents.d/context/WORK_CHECKLIST.md. Validation entries reflect what the card records.")
    }

    private fun findCard(id: String, root: File): File {
        val matches = cards.files.filter { it.name.startsWith("$id-") }.sorted()
        return when (matches.size) {
            0 -> throw GradleException("No work card $id in agents.d/work or agents.d/work_completed.")
            1 -> matches.single()
            else -> throw GradleException("Multiple work cards match $id: ${matches.joinToString { it.relativeTo(root).invariantSeparatorsPath }}")
        }
    }

    private fun localReferences(card: File, lines: List<String>, root: File): List<String> {
        val link = Regex("""\]\(<?([^\s>)]+)>?\)""")
        return lines.flatMapIndexed { index, line ->
            link.findAll(line).mapNotNull { match ->
                val destination = match.groupValues[1]
                val path = destination.substringBefore('#')
                if (path.isBlank() || ':' in path || path.startsWith('/')) return@mapNotNull null
                val target = card.parentFile.resolve(path).normalize()
                if (!target.startsWith(root)) return@mapNotNull null
                val anchor = destination.substring(path.length)
                "${index + 1} → ${target.relativeTo(root).invariantSeparatorsPath}$anchor"
            }.toList()
        }
    }
}

val generatedConventionSchemas = files(
    gradle.includedBuild("tools").projectDir.resolve("convention-schema/build/schemas"),
).builtBy(gradle.includedBuild("tools").task(":convention-schema:generateConventionSchemas"))
val publishedConventionSchemas = layout.projectDirectory.dir("schemas")
val publishedConventionSchemaFiles = fileTree(publishedConventionSchemas) { include("*.schema.json") }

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
    val fingerprintAssets = files(
        layout.buildDirectory.file("aggregate-fingerprint.txt"),
        layout.buildDirectory.file("aggregate-fingerprint-manifest.log"),
    ).builtBy(tasks.aggregateFingerprints)
    githubReleaseAssets.from(
        fingerprintAssets,
        publishedConventionSchemaFiles,
        taggerCliAssets,
        diggerCliAssets,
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
    named("validateGithubReleaseAssets") {
        enabled = false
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
