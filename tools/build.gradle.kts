import com.zegreatrob.tools.plugins.Destination
import com.zegreatrob.tools.plugins.RehearsePublication
import com.zegreatrob.tools.plugins.VerifyPublication
import com.zegreatrob.tools.plugins.assignPublicationVersions
import com.zegreatrob.tools.plugins.configurePortalDistribution
import com.zegreatrob.tools.plugins.configureReleasePortal
import com.zegreatrob.tools.plugins.plannedPublication
import com.zegreatrob.tools.plugins.publicationArtifacts
import com.zegreatrob.tools.plugins.registerStage
import nl.littlerobots.vcu.plugin.versionSelector
import org.gradle.api.publish.maven.tasks.PublishToMavenRepository

plugins {
    id("com.zegreatrob.tools.dashboard-test-summary")
    id("com.zegreatrob.tools.plugins.yarn-lock")
    id("com.zegreatrob.tools.plugins.lint")
    id("com.zegreatrob.tools.plugins.versioning")
    id("com.zegreatrob.tools.fingerprint-bootstrap")
    alias(libs.plugins.nl.littlerobots.version.catalog.update)
    alias(libs.plugins.io.github.gradle.nexus.publish.plugin)
    base
}

group = "com.zegreatrob.tools"

// Keep the existing digest prefix when bootstrapping Fingerprint locally.
tasks.generateFingerprint { pluginVersion.set("1.8.74") }

fingerprintConfig {
    includedProjects = setOf(
        "certifier-plugin",
        "convention-config",
        "convention-schema",
        "dashboard-test-summary",
        "digger-core",
        "digger-json",
        "digger-model",
        "digger-plugin",
        "digger-gradle",
        "fingerprint-plugin",
        "github-checks-plugin",
        "tagger-plugin",
        "tagger-gradle",
        "tools-annotations",
        "work-cards-core",
        "work-cards-plugin",
    )
    publicationProjects.set(emptySet())
}

tasks.generatePublicationFingerprints {
    targetSelection.set(providers.gradleProperty("nativeCli").orElse("default"))
}

val releaseRoot = rootDir.parentFile
val requestedTasks = (gradle.parent ?: gradle).startParameter.taskNames.map { it.removePrefix(":") }
val stagedRelease = releaseRoot.resolve("build/distribution/$version")
val releaseBuild = gradle.parent?.extensions
val publishBeforeDistribution = releaseBuild?.findByName("publishBeforeDistribution") as Boolean?
val distributingRelease = publishBeforeDistribution != null
val deployment = plannedPublication(releaseRoot)
if (publishBeforeDistribution == true) {
    val publishedRecord = files(provider { requireNotNull(releaseBuild).getByName("publishedReleaseRecord") })

    configureReleasePortal(stagedRelease.resolve("Portal"), deployment)
    tasks.withType<com.zegreatrob.tools.plugins.StageDistribution>().configureEach {
        published.from(publishedRecord)
    }
} else if (distributingRelease) {
    val inventory = if (providers.environmentVariable("PLANNED_PUBLICATION").orNull == "true") {
        releaseRoot.resolve("build/candidate/publication-fingerprints.tsv")
    } else {
        rootDir.resolve("build/publication-fingerprints.tsv")
    }
    configurePortalDistribution(stagedRelease.resolve("Portal"), releaseRoot.resolve("build/publication-versions.tsv"), inventory)
} else if ("tools:distributePortal" in requestedTasks) {
    configurePortalDistribution(stagedRelease.resolve("Portal"))
}
val verifyDeployment = deployment?.let { planned ->
    planned.assign(project)
    val candidateVersion = version.toString()
    tasks.register<VerifyPublication>("verifyPlannedPublication") {
        group = "verification"
        description = "Check the generated publication graph against the stable release plan"
        candidate.set(candidateVersion)
        plan.set(releaseRoot.resolve("build/publication-plan.tsv"))
        preview.set(releaseRoot.resolve("build/planned/publication-fingerprints.tsv"))
        generated.set(tasks.generatePublicationFingerprints.flatMap { it.manifest })
        toolsDirectory.set(layout.projectDirectory)
    }
}

tasks {
    val nativeDependencies = register<WriteProperties>("nativeCliDependencies") {
        group = "build"
        description = "Record Linux CLI dependencies absent from the publication classpath"
        destinationFile.set(layout.buildDirectory.file("native-cli-dependencies.properties"))
        property("okio", libs.okio.map { it.toString() })
    }
    generateFingerprint {
        sources.from(nativeDependencies)
        // Publication runs without the opt-in Kotlin/Native targets.
        sources.from(fileTree(projectDir) {
            include("*/src/nativeMain/**", "*/src/linuxX64Main/**", "*/src/nativeInterop/**")
            exclude("git-test/**")
        })
    }
    assemble { dependsOn(provider { (getTasksByName("assemble", true) - this).toList() }) }
    check { dependsOn(provider { (getTasksByName("check", true) - this).toList() }) }
    clean { dependsOn(provider { (getTasksByName("clean", true) - this).toList() }) }
    register("collectResults") {
        group = "verification"
        description = "Collects test results from tool modules"
        dependsOn(provider { (getTasksByName("collectResults", true) - this).toList() })
    }
    register("formatKotlin") {
        group = "formatting"
        description = "Applies Kotlin code formatting across all modules"
        dependsOn(provider { (getTasksByName("formatKotlin", true) - this).toList() })
    }
    register("release") {
        group = "publishing"
        description = "Orchestrates publishing of all modules and plugins"
        mustRunAfter(check)
        if (isSnapshot()) finalizedBy(provider { (getTasksByName("publish", true)).toList() })
        else doFirst { error("Run the root release and stage the selected channel before distributing stable versions") }
    }
}

nexusPublishing {
    repositories {
        sonatype {
            username.set(System.getenv("SONATYPE_USERNAME"))
            password.set(System.getenv("SONATYPE_PASSWORD"))
            nexusUrl.set(uri("https://ossrh-staging-api.central.sonatype.com/service/local/"))
            snapshotRepositoryUrl.set(uri("https://central.sonatype.com/repository/maven-snapshots/"))
            stagingProfileId.set("59331990bed4c")
        }
    }
}

fun Project.isSnapshot() = version.toString().contains("SNAPSHOT")

versionCatalogUpdate {
    val rejectRegex = "^[0-9.]+[0-9](-RC|-M[0-9]*|-RC[0-9]*.*|-beta.*|-Beta.*|-alpha.*|-dev.*|.*-compat.*|-rc[0-9]*)$".toRegex()
    versionSelector { versionCandidate ->
        !rejectRegex.matches(versionCandidate.candidate.version)
    }
}

val rehearsalInputs = providers.gradleProperty("rehearsalInputs").map { file(it) }
rehearsalInputs.orNull?.let { inputs ->
    val requested = (gradle.parent ?: gradle).startParameter.taskNames
    require(requested.firstOrNull() in setOf(":tools:rehearsePublication", "tools:rehearsePublication") &&
        requested.drop(1).all { it.startsWith("--repository=") }) {
        "Use -PrehearsalInputs only with :tools:rehearsePublication --repository=<path>, got $requested"
    }
    assignPublicationVersions(inputs)
    tasks.generatePublicationFingerprints {
        manifest.set(layout.buildDirectory.file("rehearsal-fingerprints.tsv"))
    }
}

val rehearsalArtifacts = provider { publicationArtifacts() }
val releaseCandidate = version.toString()
tasks.register<RehearsePublication>("rehearsePublication") {
    group = "verification"
    description = "Validate and stage the saved -PrehearsalInputs preview in an isolated file repository"
    candidate.set(releaseCandidate)
    plan.set(layout.file(rehearsalInputs.map { it.resolve("publication-plan.tsv") }))
    preview.set(layout.file(rehearsalInputs.map { it.resolve("publication-fingerprints.tsv") }))
    generated.set(tasks.generatePublicationFingerprints.flatMap { it.manifest })
    toolsDirectory.set(layout.projectDirectory)
    artifacts.from(rehearsalArtifacts)
}

if (verifyDeployment != null) {
    tasks.named("initializeSonatypeStagingRepository") { dependsOn(verifyDeployment) }
    tasks.named("closeAndReleaseSonatypeStagingRepository") { dependsOn(verifyDeployment) }
    subprojects {
        tasks.matching { it.name == "publishPlugins" || it is PublishToMavenRepository }.configureEach {
            dependsOn(verifyDeployment)
        }
    }
}

if (releaseCandidate.matches(Regex("""\d+\.\d+\.\d+"""))) {
    val mirror = layout.buildDirectory.dir("maven-recovery/$releaseCandidate")
    val cleanMirror = tasks.register<Delete>("cleanMavenMirror") { delete(mirror) }
    subprojects {
        pluginManager.withPlugin("maven-publish") {
            extensions.configure<PublishingExtension> {
                repositories.maven {
                    name = "recovery"
                    url = uri(mirror)
                }
            }
            tasks.withType<PublishToMavenRepository>().configureEach {
                if (name.endsWith("ToRecoveryRepository")) dependsOn(cleanMirror)
            }
        }
    }
    val sourceRevision = providers.environmentVariable("GITHUB_SHA")
    tasks.register<com.zegreatrob.tools.plugins.PrepareMavenArchive>("prepareMavenArchive") {
        group = "publishing"
        description = "Package signed candidate publications in a local recovery archive"
        candidate.set(releaseCandidate)
        revision.set(sourceRevision)
        inventory.set(tasks.generatePublicationFingerprints.flatMap { it.manifest })
        repository.set(mirror)
        archive.set(layout.buildDirectory.file("recovery/central.zip"))
        dependsOn(provider {
            subprojects.flatMap { child ->
                child.tasks.withType<PublishToMavenRepository>().filter {
                    it.repository.name == "recovery" && it.publication.version == releaseCandidate
                }
            }
        })
    }
}

val recoverySession = gradle.sharedServices.registerIfAbsent("mavenRecovery", com.zegreatrob.tools.plugins.RecoverySession::class.java) {}
val recoveryPreview = tasks.register<com.zegreatrob.tools.plugins.PreviewMavenRecovery>("previewMavenRecovery") {
    group = "publishing"
    description = "Compare a published Tools BOM and its dependency graph with verified published releases"
    stagingClear.convention(false)
    session.set(recoverySession)
}
val stageCentral = registerStage(Destination.Central, stagedRelease)
val centralDistribution = distributingRelease ||
    requestedTasks == listOf("tools:distributeCentral") ||
    requestedTasks == listOf("tools:prepareCentralDistribution", "--staging-clear", "tools:distributeCentral")
if ("tools:retryMaven" in requestedTasks || centralDistribution) {
    require((gradle.parent ?: gradle).startParameter.excludedTaskNames.isEmpty()) { "Cannot exclude Maven distribution tasks" }
    val preflight = if (centralDistribution) {
        require(releaseCandidate.matches(Regex("""\d+\.\d+\.\d+""")))
        tasks.register<com.zegreatrob.tools.plugins.PrepareCentralDistribution>("prepareCentralDistribution") {
            group = "publishing"
            description = "Verify staged Central artifacts and identify missing coordinates"
            session.set(recoverySession)
            versionName.set(releaseCandidate)
            stagingClear.convention(false)
            staged.set(stageCentral.flatMap { it.destination })
        }
    } else {
        require(requestedTasks.filterNot { it.startsWith("--") } == listOf("tools:previewMavenRecovery", "tools:retryMaven") &&
            releaseCandidate == Project.DEFAULT_VERSION) { "Run :tools:previewMavenRecovery --bom=X.Y.Z --staging-clear :tools:retryMaven alone without -Pversion" }
        recoveryPreview
    }
    nexusPublishing.useStaging.set(true)
    val initialize = tasks.named<io.github.gradlenexus.publishplugin.InitializeNexusStagingRepository>("initializeSonatypeStagingRepository") {
        dependsOn(preflight)
        onlyIf { recoverySession.get().verifiedFiles().isNotEmpty() }
    }
    val upload = tasks.register<com.zegreatrob.tools.plugins.UploadMavenRecovery>("uploadMavenRecovery") {
        group = "publishing"
        description = "Upload missing Maven artifacts to the verified staging repository"
        dependsOn(initialize)
        session.set(recoverySession)
        destination.set(initialize.flatMap { it.registry }.map { it.registry["sonatype"].stagingRepositoryUrl })
    }
    listOf("closeSonatypeStagingRepository", "releaseSonatypeStagingRepository").forEach { name ->
        tasks.named(name) {
            dependsOn(upload)
            onlyIf { recoverySession.get().verifiedFiles().isNotEmpty() }
        }
    }
    tasks.register(if (centralDistribution) "distributeCentral" else "retryMaven") {
        group = "publishing"
        description = "Deliver verified GitHub assets to Central"
        if (centralDistribution) doLast { recoverySession.get().delivered() }
        dependsOn(tasks.named("closeAndReleaseSonatypeStagingRepository"))
    }
}

tasks.register<com.zegreatrob.tools.plugins.PreviewCatchUp>("previewCatchUp") {
    group = "publishing"
    description = "Inspect required Tools versions and their GitHub delivery history without uploading"
}
