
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
}

gradlePlugin {
    plugins {
        register("npm-cli") {
            id = "com.zegreatrob.tools.plugins.npm-cli"
            implementationClass = "com.zegreatrob.tools.plugins.NpmCliPlugin"
        }
    }
}

dependencies {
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
if (distributingRelease) {
    val publishedRecord = files(provider { requireNotNull(releaseBuild).getByName("publishedReleaseRecord") })
    val candidate = version.toString()
    val directory = rootDir.parentFile.resolve("build/distribution/$candidate/Dashboard")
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
}

tasks {
    test { useJUnitPlatform() }
    register("release") {
        group = "publishing"
        description = "Publishes every Gradle plugin in this build to the Gradle Plugin Portal"
        if (!project.version.toString().contains("SNAPSHOT")) {
            dependsOn(provider { getTasksByName("publishPlugins", true) })
            if (distributingRelease) {
                val output = providers.environmentVariable("GITHUB_OUTPUT")
                doLast { output.orNull?.let { File(it).appendText("Dashboard=success\n") } }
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
