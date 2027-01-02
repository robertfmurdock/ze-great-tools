
import nl.littlerobots.vcu.plugin.versionSelector
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    `kotlin-dsl`
    id("java-gradle-plugin")
    id("com.zegreatrob.tools.fingerprint-bootstrap")
    alias(libs.plugins.nl.littlerobots.version.catalog.update)
    id("com.zegreatrob.tools.plugins.lint")
}

group = "com.zegreatrob.tools"
subprojects {
    group = rootProject.group
}

// Keep the existing digest prefix when bootstrapping Fingerprint locally.
tasks.generateFingerprint { pluginVersion.set("3.9.13") }

fingerprintConfig {
    includedProjects = setOf("dashboard-test-summary")
    publicationProjects.set(emptySet())
    warningsAsErrors.set(true)
}

tasks.aggregateFingerprints {
    publicationManifest.set(tasks.generatePublicationFingerprints.flatMap { it.manifest })
}

gradlePlugin {
    plugins {
        register("npm-cli") {
            id = "com.zegreatrob.tools.plugins.npm-cli"
            implementationClass = "com.zegreatrob.tools.plugins.NpmCliPlugin"
        }
    }
}

// Use the already loaded bootstrap classpath without scheduling verification tasks again.
// The root supplies the actual Fingerprint plugin when it runs the preview.
val fingerprintBootstrap = files(
    buildscript.configurations.getByName("classpath").incoming.artifactView {
        componentFilter { it is ProjectComponentIdentifier && it.projectPath == ":fingerprint-bootstrap" }
    }.files.files,
)
tasks.pluginUnderTestMetadata { pluginClasspath.from(fingerprintBootstrap) }

dependencies {
    compileOnly(fingerprintBootstrap)
    testImplementation(fingerprintBootstrap)
    implementation(kotlin("gradle-plugin", embeddedKotlinVersion))
    constraints {
        implementation("org.jetbrains.kotlin:kotlin-stdlib:$embeddedKotlinVersion")
    }
    testImplementation(gradleTestKit())
    testImplementation(kotlin("test-junit5"))
    testImplementation("com.zegreatrob.testmints:standard:12.7.0")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:1.13.4")
}

val releaseBuild = gradle.parent?.extensions
val publishBeforeDistribution = releaseBuild?.findByName("publishBeforeDistribution") as Boolean?
val distributingRelease = publishBeforeDistribution != null
val candidate = version.toString()
val directory = rootDir.parentFile.resolve("build/distribution/$candidate/Dashboard")
val dashboardStage = if (distributingRelease) {
    val publishedRecord = files(provider { requireNotNull(releaseBuild).getByName("publishedReleaseRecord") })
    tasks.register<JavaExec>("stageDashboard") {
        group = "publishing"
        description = "Verify and download Dashboard from the published GitHub release"
        classpath = files(sourceSets.main.map { it.output }, configurations.compileClasspath)
        mainClass.set("com.zegreatrob.tools.plugins.StageDashboard")
        args(candidate, directory)
        outputs.dir(directory)
        outputs.upToDateWhen { false }
        if (publishBeforeDistribution == true) {
            inputs.files(publishedRecord).withPathSensitivity(PathSensitivity.NONE)
            argumentProviders.add(CommandLineArgumentProvider { listOf(publishedRecord.singleFile.absolutePath) })
        }
        environment.keys.removeAll { it.startsWith("SONATYPE_") || it.startsWith("GRADLE_PUBLISH_") || it.startsWith("ORG_GRADLE_PROJECT_signing") }
    }
} else {
    null
}

// Combined releases have a verified plan. Standalone retries have a previously staged tag.
// A fresh distributeRelease stages during execution, so publishPlugins also checks the verified result.
val scheduleDashboard = providers.provider {
    when (publishBeforeDistribution) {
        true -> requireNotNull(releaseBuild).getByName("selectDashboard") as Boolean
        false -> true
        null -> directory.resolve("dashboard-origin").takeIf { it.isFile }?.readText()?.let { it == candidate } ?: true
    }
}
val dashboardSelection = layout.buildDirectory.file("distribution/$candidate/dashboard-version.txt")
val verifyDashboard = tasks.register<JavaExec>("verifyDashboard") {
    group = "publishing"
    description = "Check the staged Dashboard assignment and any selected JAR before Portal delivery"
    classpath = files(sourceSets.main.map { it.output }, configurations.compileClasspath)
    mainClass.set("com.zegreatrob.tools.plugins.VerifyDashboard")
    inputs.files(dashboardStage ?: directory).withPathSensitivity(PathSensitivity.RELATIVE)
    outputs.file(dashboardSelection)
    outputs.upToDateWhen { false }
    args(candidate, directory)
    argumentProviders.add(CommandLineArgumentProvider { listOf(dashboardSelection.get().asFile.absolutePath) })
    environment.keys.removeAll { it.startsWith("SONATYPE_") || it.startsWith("GRADLE_PUBLISH_") || it.startsWith("ORG_GRADLE_PROJECT_signing") }
}

tasks {
    test {
        useJUnitPlatform()
        inputs.file("../.github/workflows/main.yml").withPathSensitivity(PathSensitivity.NONE)
    }
    register("release") {
        group = "publishing"
        description = "Deliver the selected Dashboard version to the Gradle Plugin Portal"
        if (!project.version.toString().contains("SNAPSHOT")) {
            dependsOn(scheduleDashboard.map { if (it) listOf(":dashboard-test-summary:publishPlugins") else emptyList() })
            inputs.files(verifyDashboard).withPathSensitivity(PathSensitivity.NONE)
            inputs.property("scheduleDashboard", scheduleDashboard)
            val output = providers.environmentVariable("GITHUB_OUTPUT")
            doLast {
                val origin = dashboardSelection.get().asFile.readText()
                require(origin != candidate || scheduleDashboard.get()) { "Dashboard selection changed. Stage again." }
                if (distributingRelease) {
                    val result = if (origin == candidate) "Dashboard=success" else "DashboardRetained=$origin"
                    output.orNull?.let { File(it).appendText("$result\n") }
                }
            }
        }
    }
    assemble { dependsOn(provider { (getTasksByName("assemble", true) - this).toList() }) }
    clean { dependsOn(provider { (getTasksByName("clean", true) - this).toList() }) }
    withType<KotlinCompile> {
        compilerOptions.allWarningsAsErrors.set(true)
    }
}

versionCatalogUpdate {
    val rejectRegex = "^[0-9.]+[0-9](-RC|-M[0-9]*|-RC[0-9]*.*|-beta.*|-Beta.*|-alpha.*|-dev.*|.*-compat.*|-rc[0-9]*)$".toRegex()
    versionSelector { versionCandidate ->
        !rejectRegex.matches(versionCandidate.candidate.version)
    }
}
